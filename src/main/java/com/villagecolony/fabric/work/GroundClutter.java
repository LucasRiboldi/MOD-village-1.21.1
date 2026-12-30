package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.integration.BlockProtection;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.EditLedger;
import com.villagecolony.fabric.integration.PathObstacles;
import com.villagecolony.fabric.integration.PlayerGround;
import com.villagecolony.fabric.integration.SiteSurroundings;
import com.villagecolony.fabric.world.GeneratedVillages;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FlowerPotBlock;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;

import java.util.List;

/**
 * O que está solto no chão da vila sai antes de cada leitura do plano de alturas — Regra 655: o fardo de feno fora das
 * estruturas segura a coluna como se fosse chão, o vaso caído num buraco impede o aterro, e a planta sem apoio fica no ar.
 * O feno e o vaso vão para os baús, e o buraco do vaso vira o chão da vizinha. Ficam a coluna do jogador (Regra 334), o que a
 * colônia construiu e o vaso no nível do chão. O enfeite de alçapão da taiga também sai (Regra 796).
 */
final class GroundClutter {

    private static final String SYSTEM = "limpeza_do_chao";

    /** Quantos fardos empilhados saem de uma coluna. */
    private static final int HAY_HEIGHT = 8;

    /** Quanto acima do chão a planta sem apoio é procurada. */
    private static final int FLOATING = 16;

    /** O buraco do vaso tem no máximo esta fundura. */
    private static final int POT_DEPTH = 2;

    private GroundClutter() {
    }

    /** Uma passada na caixa da vila. Devolve quantos blocos saíram. */
    static int clear(ServerWorld world, Colony colony) {
        return colony.bounds().map(box -> clear(world, colony, box)).orElse(0);
    }

    /** A mesma passada, só nas colunas de {@code box} (Regra 739). */
    static int clear(ServerWorld world, Colony colony, VillageBounds box) {
        List<BlockBox> structures = GradeAnchors.structuresOf(world, colony).stream().map(GradeAnchors.Structure::box).toList();
        List<ColonyPos> chests = ColonyChests.nearestFirst(world, colony.id(), colony.center());
        int hay = 0;
        int pots = 0;
        int plants = 0;
        int ornaments = clearOrnaments(world, colony, box, chests);

        for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
                if (!world.isChunkLoaded(x >> 4, z >> 4) || PlayerGround.isMarked(x, z)) {
                    continue;
                }

                plants += clearFloating(world, x, z);
                hay += clearHay(world, x, z, structures, chests);
                pots += clearPot(world, x, z, chests) ? 1 : 0;
            }
        }

        if (hay + pots + plants + ornaments > 0) {
            VillageColonyMod.LOGGER.info("VC_GROUND_CLUTTER colony={} hay={} pots={} plants={} ornaments={} rule=655",
                    colony.id().toString().substring(0, 8), hay, pots, plants, ornaments);
        }

        return hay + pots + plants + ornaments;
    }

    /** O enfeite de alçapão da taiga é desmontado, e os blocos dele vão para os baús (Regra 796). */
    private static int clearOrnaments(ServerWorld world, Colony colony, VillageBounds strip, List<ColonyPos> chests) {
        int cleared = 0;

        for (BlockBox box : GeneratedVillages.piecesAt(world, colony.center().x(), colony.center().z(), "taiga_decoration")) {
            for (BlockPos at : BlockPos.iterate(box.getMinX(), box.getMinY(), box.getMinZ(), box.getMaxX(), box.getMaxY(), box.getMaxZ())) {
                if (at.getX() >= strip.minX() && at.getX() <= strip.maxX() && world.isChunkLoaded(at.getX() >> 4, at.getZ() >> 4)
                        && isOrnamentBlock(world.getBlockState(at)) && BlockProtection.isTrapdoorOrnament(world, at)
                        && !PlayerGround.isMarked(at.getX(), at.getZ()) && !EditLedger.isPlayers(at) && !BlockProtection.isColonyBuilt(at)) {
                    BlockPos gone = at.toImmutable();

                    PathObstacles.take(world, gone, chests);
                    EditLedger.mod(world, gone, Blocks.AIR.getDefaultState(), SYSTEM); // Regra 345
                    cleared++;
                }
            }
        }

        return cleared;
    }

    private static boolean isOrnamentBlock(BlockState state) {
        return state.isIn(BlockTags.TRAPDOORS) || state.isIn(BlockTags.PLANKS) || state.isIn(BlockTags.CAMPFIRES)
                || state.isOf(Blocks.HAY_BLOCK);
    }

    private static int clearHay(ServerWorld world, int x, int z, List<BlockBox> structures, List<ColonyPos> chests) {
        int top = topOf(world, x, z);

        if (!PathObstacles.isCrossable(new BlockPos(x, top, z), world.getBlockState(new BlockPos(x, top, z)))
                || structures.stream().anyMatch(box -> x >= box.getMinX() && x <= box.getMaxX() && z >= box.getMinZ()
                        && z <= box.getMaxZ())) {
            return 0;
        }

        int cleared = 0;

        for (BlockPos at = new BlockPos(x, top, z); cleared < HAY_HEIGHT
                && PathObstacles.isCrossable(at, world.getBlockState(at)); at = at.down()) {
            PathObstacles.take(world, at, chests);
            EditLedger.mod(world, at, Blocks.AIR.getDefaultState(), SYSTEM); // Regra 345
            cleared++;
        }

        return cleared;
    }

    /** A planta que ficou no ar depois que o chão dela desceu. */
    private static int clearFloating(ServerWorld world, int x, int z) {
        int ground = topOf(world, x, z);
        int highest = Math.min(world.getTopY(Heightmap.Type.WORLD_SURFACE, x, z) - 1, ground + FLOATING);
        int cleared = 0;

        for (int y = ground + 1; y <= highest; y++) {
            BlockPos at = new BlockPos(x, y, z);
            BlockState state = world.getBlockState(at);

            if (GroundPlants.isLoose(state) && !state.canPlaceAt(world, at)) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
                EditLedger.mod(world, at, Blocks.AIR.getDefaultState(), SYSTEM); // Regra 345
                cleared++;
            }
        }

        return cleared;
    }

    /** O vaso num buraco: com 3 das 4 vizinhas mais altas, 2 delas de chão natural, ele sai e o buraco vira o chão delas. */
    private static boolean clearPot(ServerWorld world, int x, int z, List<ColonyPos> chests) {
        BlockPos pot = new BlockPos(x, topOf(world, x, z) + 1, z);

        if (!(world.getBlockState(pot).getBlock() instanceof FlowerPotBlock) || BlockProtection.isColonyBuilt(pot)) {
            return false;
        }

        int higher = 0;
        int natural = 0;
        int level = Integer.MAX_VALUE;
        BlockState surface = Blocks.AIR.getDefaultState();

        for (Direction side : Direction.Type.HORIZONTAL) {
            BlockPos beside = pot.offset(side);

            if (!world.isChunkLoaded(beside.getX() >> 4, beside.getZ() >> 4)) {
                return false;
            }

            BlockPos ground = beside.withY(topOf(world, beside.getX(), beside.getZ()));

            if (ground.getY() < pot.getY()) {
                continue;
            }

            higher++;

            if (SiteSurroundings.isNaturalGround(world.getBlockState(ground))) {
                natural++;

                if (ground.getY() < level) {
                    level = ground.getY();
                    surface = world.getBlockState(ground);
                }
            }
        }

        if (higher < 3 || natural < 2 || level - pot.getY() >= POT_DEPTH) {
            return false;
        }

        PathObstacles.take(world, pot, chests);

        for (int y = pot.getY(); y <= level; y++) {
            BlockPos at = pot.withY(y);
            BlockState fill = y == level ? surface
                    : com.villagecolony.fabric.integration.BiomeSoil.fillUnder(world, at, surface, world.getBlockState(at.down()));

            world.setBlockState(at, fill, Block.NOTIFY_ALL);
            EditLedger.mod(world, at, fill, SYSTEM); // Regra 345
        }

        return true;
    }

    private static int topOf(ServerWorld world, int x, int z) {
        return world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
    }
}
