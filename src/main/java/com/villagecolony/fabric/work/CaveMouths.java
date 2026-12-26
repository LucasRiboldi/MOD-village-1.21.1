package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.fabric.brain.MineArea;
import com.villagecolony.fabric.integration.BiomeSoil;
import com.villagecolony.fabric.integration.EditLedger;
import com.villagecolony.fabric.integration.MineMouths;
import com.villagecolony.fabric.integration.PlayerGround;
import com.villagecolony.fabric.integration.SiteSurroundings;
import com.villagecolony.fabric.world.GeneratedVillages;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * A boca de caverna perto das construções é fechada antes de cada leitura do plano de alturas — Regra 737, ADR-103. O pastor
 * descia atrás da ovelha e não voltava, e o plano só tapava a boca dias depois, com quem estivesse dentro.
 *
 * <p>Boca é a passagem do céu aberto para um vão debaixo de chão natural com pelo menos {@value #MIN_CELLS} blocos e
 * {@value #MIN_DEPTH} de fundura. A de até {@value #MAX_WALL} blocos, a até {@value #NEAR} blocos de uma estrutura, recebe uma
 * parede de chão do piso ao teto. Ficam a mina, a obra do jogador e a ravina maior que isso. Com aldeão, jogador, golem ou bicho
 * lá dentro, a parede espera a leitura seguinte.
 */
final class CaveMouths {

    /** A que distância de uma estrutura a boca é fechada. */
    static final int NEAR = 16;

    /** O menor vão que é caverna, e não um recuo do barranco. */
    static final int MIN_CELLS = 24;

    /** Quantos blocos a caverna desce abaixo da boca, no mínimo. */
    static final int MIN_DEPTH = 5;

    /** Os blocos da maior parede. */
    static final int MAX_WALL = 96;

    /** Até onde a caverna é olhada. */
    private static final int LIMIT = 4_096;

    /** Quanto de rocha acima se olha atrás do teto. */
    private static final int ROOF = 48;

    /** Quanto além do trecho olhado se procura quem está dentro. */
    private static final int AROUND = 16;

    private static final String SYSTEM = "boca_de_caverna";

    private CaveMouths() {
    }

    /** Uma passada na caixa da vila. Devolve quantos blocos de parede foram postos. */
    static int close(ServerWorld world, Colony colony) {
        return colony.bounds().map(box -> close(world, colony, box)).orElse(0);
    }

    /** A mesma passada, só nas colunas de {@code box}; a caverna que sai dela é olhada inteira (Regra 739). */
    static int close(ServerWorld world, Colony colony, VillageBounds box) {
        return close(world, colony, box, around -> world.getEntitiesByClass(LivingEntity.class, around, entity -> true));
    }

    /** {@code livingIn} diz quem está numa caixa: a busca do mundo não vê bicho fora dos pedaços que correm. */
    static int close(ServerWorld world, Colony colony, VillageBounds box, Function<Box, List<LivingEntity>> livingIn) {
        List<BlockBox> structures = GradeAnchors.structuresOf(world, colony).stream().map(GradeAnchors.Structure::box).toList();
        List<BlockBox> kept = new ArrayList<>(structures);

        kept.addAll(GeneratedVillages.ornamentsAt(world, colony.center().x(), colony.center().z()));

        Collection<Mine> mines = VillageColonyMod.MINES.all();
        Set<BlockPos> seen = new HashSet<>();
        Set<BlockPos> foreign = new HashSet<>();
        int placed = 0;

        for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
                if (!world.isChunkLoaded(x >> 4, z >> 4) || !isNear(structures, x, z)) {
                    continue;
                }

                BlockPos top = new BlockPos(x, topOf(world, x, z), z);

                for (Direction side : Direction.Type.HORIZONTAL) {
                    // Sem teto acima do vão, a vizinha é céu aberto: é o caso de quase todas.
                    if (topOf(world, x + side.getOffsetX(), z + side.getOffsetZ()) <= top.getY() + 1) {
                        continue;
                    }

                    for (int dy = 0; dy <= 1; dy++) {
                        BlockPos inside = top.offset(side).up(dy);

                        if (!seen.contains(inside) && isCave(world, inside)) {
                            placed += closeFrom(world, colony, inside, kept, mines, livingIn, seen, foreign);
                        }
                    }
                }
            }
        }

        return placed;
    }

    /** {@code foreign} guarda o vão que já se soube ser da casa, da mina ou do jogador: a outra boca dele não o percorre de novo. */
    private static int closeFrom(ServerWorld world, Colony colony, BlockPos mouth, List<BlockBox> kept, Collection<Mine> mines,
                                 Function<Box, List<LivingEntity>> livingIn, Set<BlockPos> seen, Set<BlockPos> foreign) {
        Set<BlockPos> cave = new HashSet<>(Set.of(mouth));
        Deque<BlockPos> open = new ArrayDeque<>(cave);
        Set<BlockPos> wall = new HashSet<>();
        int lowest = mouth.getY();

        while (!open.isEmpty() && cave.size() < LIMIT) {
            BlockPos at = open.removeFirst();

            if (foreign.contains(at) || touches(kept, at) || isMine(mines, at) || EditLedger.isPlayers(at)) {
                seen.addAll(cave);
                foreign.addAll(cave);
                return 0;
            }

            lowest = Math.min(lowest, at.getY());

            for (Direction side : Direction.values()) {
                BlockPos beside = at.offset(side);

                if (cave.contains(beside) || !world.isChunkLoaded(beside.getX() >> 4, beside.getZ() >> 4)
                        || !WayBack.isFree(world, beside)) {
                    continue;
                }

                if (isRoofed(world, beside)) {
                    cave.add(beside);
                    open.add(beside);
                } else if (side.getAxis().isHorizontal()) {
                    wall.add(at);
                }
            }
        }

        if (cave.size() < MIN_CELLS || mouth.getY() - lowest < MIN_DEPTH) {
            seen.addAll(cave);
            return 0;
        }

        Set<BlockPos> own = joinedTo(mouth, wall);

        seen.addAll(own); // A outra entrada da mesma caverna é vista por conta própria.

        if (own.isEmpty() || own.size() > MAX_WALL || own.stream().anyMatch(at -> MineMouths.isNear(at.getX(), at.getZ())
                || PlayerGround.isMarked(at.getX(), at.getZ()))) {
            return 0;
        }

        Optional<LivingEntity> inside = whoIsInside(world, cave, mines, livingIn);

        if (inside.isPresent()) {
            seen.addAll(cave);
            log(colony, mouth, cave.size(), 0, "waits for " + inside.get().getType().getUntranslatedName());
            return 0;
        }

        own.forEach(at -> {
            BlockState ground = groundFor(world, at);
            world.setBlockState(at, ground, Block.NOTIFY_ALL);
            EditLedger.mod(world, at, ground, SYSTEM); // Regra 345
        });
        log(colony, mouth, cave.size(), own.size(), "closed");

        return own.size();
    }

    /** Os blocos desta boca: os da beira ligados a ela, e não os de outra entrada da mesma caverna. */
    private static Set<BlockPos> joinedTo(BlockPos mouth, Set<BlockPos> wall) {
        Set<BlockPos> joined = new HashSet<>();
        Deque<BlockPos> open = new ArrayDeque<>(List.of(mouth));

        while (!open.isEmpty()) {
            BlockPos at = open.removeFirst();

            for (BlockPos near : BlockPos.iterate(at.add(-1, -1, -1), at.add(1, 1, 1))) {
                if (wall.contains(near) && joined.add(near.toImmutable())) {
                    open.add(near.toImmutable());
                }
            }
        }

        return joined;
    }

    /** Quem ficaria preso: aldeão, jogador, golem ou bicho no vão ou debaixo da terra perto dele, fora da mina. */
    private static Optional<LivingEntity> whoIsInside(ServerWorld world, Set<BlockPos> cave, Collection<Mine> mines,
                                                      Function<Box, List<LivingEntity>> livingIn) {
        Box around = cave.stream().map(Box::new).reduce(Box::union).orElseThrow().expand(AROUND);

        return livingIn.apply(around).stream().filter(entity -> entity.isAlive() && isOfTheVillage(entity)
                && isCave(world, entity.getBlockPos()) && !isMine(mines, entity.getBlockPos())).findFirst();
    }

    private static boolean isOfTheVillage(LivingEntity entity) {
        return entity instanceof MerchantEntity || entity instanceof PlayerEntity || entity instanceof IronGolemEntity
                || entity instanceof AnimalEntity;
    }

    /** O vão debaixo de chão natural: por onde se passa, e com terra ou pedra no teto. */
    private static boolean isCave(ServerWorld world, BlockPos at) {
        return topOf(world, at.getX(), at.getZ()) > at.getY() + 1 && WayBack.isFree(world, at) && isRoofed(world, at);
    }

    /** Se o primeiro bloco acima deste vão é terra ou pedra. */
    private static boolean isRoofed(ServerWorld world, BlockPos at) {
        if (topOf(world, at.getX(), at.getZ()) <= at.getY() + 1) {
            return false;
        }

        for (BlockPos roof = at.up(); roof.getY() <= at.getY() + ROOF; roof = roof.up()) {
            if (!WayBack.isFree(world, roof)) {
                return SiteSurroundings.isNaturalOrOre(world.getBlockState(roof));
            }
        }

        return false;
    }

    /** O chão da parede: o do piso ou o do teto do vão, sem deixar areia solta. */
    private static BlockState groundFor(ServerWorld world, BlockPos at) {
        BlockPos floor = at.down();

        while (WayBack.isFree(world, floor) && floor.getY() > at.getY() - ROOF) {
            floor = floor.down();
        }

        BlockState below = world.getBlockState(floor);

        if (below.isIn(BlockTags.DIRT) || !SiteSurroundings.isNaturalGround(below)) {
            return Blocks.DIRT.getDefaultState();
        }

        BlockState firm = BiomeSoil.firmFor(below);

        return firm != null ? firm : below.getBlock().getDefaultState();
    }

    private static int topOf(ServerWorld world, int x, int z) {
        return world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    private static boolean isMine(Collection<Mine> mines, BlockPos at) {
        return mines.stream().anyMatch(mine -> MineArea.inside(mine, at));
    }

    private static boolean isNear(List<BlockBox> boxes, int x, int z) {
        return boxes.stream().anyMatch(box -> x >= box.getMinX() - NEAR && x <= box.getMaxX() + NEAR
                && z >= box.getMinZ() - NEAR && z <= box.getMaxZ() + NEAR);
    }

    /** Se este lugar é de dentro da estrutura ou encosta nela: o porão, e não a caverna que passa por baixo. */
    private static boolean touches(List<BlockBox> boxes, BlockPos at) {
        for (BlockBox box : boxes) {
            if (at.getX() >= box.getMinX() - 1 && at.getX() <= box.getMaxX() + 1 && at.getY() >= box.getMinY() - 1
                    && at.getY() <= box.getMaxY() + 1 && at.getZ() >= box.getMinZ() - 1 && at.getZ() <= box.getMaxZ() + 1) {
                return true;
            }
        }

        return false;
    }

    private static void log(Colony colony, BlockPos mouth, int cells, int blocks, String result) {
        VillageColonyMod.LOGGER.info("VC_CAVE_MOUTH colony={} at={} cave={} wall={} result={} rule=737",
                colony.id().toString().substring(0, 8), mouth.toShortString(), cells, blocks, result);
    }
}
