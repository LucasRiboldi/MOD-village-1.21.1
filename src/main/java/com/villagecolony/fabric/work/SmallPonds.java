package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.fabric.integration.EditLedger;
import com.villagecolony.fabric.integration.MineMouths;
import com.villagecolony.fabric.integration.PlayerGround;
import com.villagecolony.fabric.integration.VillageWater;
import com.villagecolony.fabric.world.GeneratedVillages;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A poça pequena perto das construções vira chão antes de cada leitura do plano de alturas — Regra 723 (ADR-102; emenda a
 * Regra 545). O plano não mexe em coluna com água, e a poça que ficava no meio do chão erguido em volta virava buraco. É enchida
 * a água parada de até {@value #MAX_AREA} colunas e {@value #MAX_DEPTH} de fundo, cercada de chão, a até
 * {@link GradeHoles#NEAR} blocos de uma estrutura. Ficam a água dos canteiros, a das peças da vila (poço, chafariz, casa), a que
 * passa do tamanho, a da boca da mina e a que tem coluna do jogador dentro ou na beira (Regra 334).
 */
final class SmallPonds {

    /** Quantas colunas tem a maior poça que vira chão. */
    static final int MAX_AREA = 40;

    /** Quantos blocos de fundo, no máximo. */
    static final int MAX_DEPTH = 4;

    private static final String SYSTEM = "poca_da_vila";

    private SmallPonds() {
    }

    /** Uma passada na caixa da vila. Devolve quantos blocos de água viraram chão. */
    static int fill(ServerWorld world, Colony colony) {
        return colony.bounds().map(box -> fill(world, colony, box)).orElse(0);
    }

    /** A mesma passada, só nas colunas de {@code box}; a poça que sai dela é olhada inteira (Regra 739). */
    static int fill(ServerWorld world, Colony colony, VillageBounds box) {
        List<BlockBox> structures = new ArrayList<>(GradeAnchors.structuresOf(world, colony).stream()
                .map(GradeAnchors.Structure::box).toList());
        List<BlockBox> kept = new ArrayList<>(structures);

        kept.addAll(GeneratedVillages.ornamentsAt(world, colony.center().x(), colony.center().z()));

        Set<BlockPos> seen = new HashSet<>();
        int filled = 0;

        for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
                if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                    continue;
                }

                BlockPos top = surfaceOf(world, x, z);

                if (isWater(world, top) && !seen.contains(top) && touches(structures, top, GradeHoles.NEAR)) {
                    filled += fillPond(world, top, kept, seen);
                }
            }
        }

        if (filled > 0) {
            VillageColonyMod.LOGGER.info("VC_SMALL_POND colony={} blocks={} rule=723", colony.id().toString().substring(0, 8),
                    filled);
        }

        return filled;
    }

    private static int fillPond(ServerWorld world, BlockPos start, List<BlockBox> kept, Set<BlockPos> seen) {
        Set<BlockPos> pond = new HashSet<>(Set.of(start));
        Deque<BlockPos> open = new ArrayDeque<>(pond);
        boolean fits = true;
        boolean source = false;

        // A água grande é marcada só até o limite; o resto dela é visto, e largado, de novo.
        while (!open.isEmpty() && pond.size() <= MAX_AREA) {
            BlockPos at = open.removeFirst();

            source |= world.getFluidState(at).isStill();
            fits &= mayFill(world, at, kept);

            for (Direction side : Direction.Type.HORIZONTAL) {
                BlockPos beside = at.offset(side);

                if (!world.isChunkLoaded(beside.getX() >> 4, beside.getZ() >> 4)) {
                    fits = false;
                } else if (isWater(world, beside)) {
                    if (pond.add(beside)) {
                        open.add(beside);
                    }
                } else {
                    fits &= world.getBlockState(beside).isSideSolidFullSquare(world, beside, side.getOpposite())
                            && !PlayerGround.isMarked(beside.getX(), beside.getZ());
                }
            }
        }

        seen.addAll(pond);

        if (!fits || !source || pond.size() > MAX_AREA) {
            return 0;
        }

        int filled = 0;

        for (BlockPos at : pond) {
            for (BlockPos deep = at.down(); isWater(world, deep); deep = deep.down()) {
                filled += set(world, deep, Blocks.DIRT.getDefaultState());
            }
            filled += set(world, at, PathTrim.groundAt(world, at).getDefaultState());
        }

        return filled;
    }

    /** Regra 725: se o corte tiraria um bloco que segura a água da coluna ao lado. */
    static boolean isHeldBack(ServerWorld world, int x, int z, int top, int target) {
        BlockPos.Mutable at = new BlockPos.Mutable();

        for (int y = target + 1; y <= top; y++) {
            for (Direction side : Direction.Type.HORIZONTAL) {
                at.set(x + side.getOffsetX(), y, z + side.getOffsetZ());

                if (world.isChunkLoaded(at.getX() >> 4, at.getZ() >> 4) && !world.getFluidState(at).isEmpty()) {
                    return true;
                }
            }
        }

        return false;
    }

    /** Se esta coluna de água pode virar chão. */
    private static boolean mayFill(ServerWorld world, BlockPos at, List<BlockBox> kept) {
        return world.getFluidState(at.up()).isEmpty() && !isWater(world, at.down(MAX_DEPTH))
                && !VillageWater.irrigates(world, at) && !touches(kept, at, 0) && !MineMouths.isNear(at.getX(), at.getZ())
                && !PlayerGround.isMarked(at.getX(), at.getZ()) && !EditLedger.isPlayers(at);
    }

    private static int set(ServerWorld world, BlockPos at, BlockState state) {
        world.setBlockState(at, state, Block.NOTIFY_ALL);
        EditLedger.mod(world, at, state, SYSTEM); // Regra 345

        return 1;
    }

    /** Água e a planta que vive nela; a escada ou a cerca encharcada é construção. */
    private static boolean isWater(ServerWorld world, BlockPos at) {
        BlockState state = world.getBlockState(at);

        return state.getFluidState().isIn(FluidTags.WATER) && !state.blocksMovement()
                && !state.contains(net.minecraft.state.property.Properties.WATERLOGGED);
    }

    private static BlockPos surfaceOf(ServerWorld world, int x, int z) {
        return new BlockPos(x, world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
    }

    private static boolean touches(List<BlockBox> boxes, BlockPos at, int margin) {
        return boxes.stream().anyMatch(box -> at.getX() >= box.getMinX() - margin && at.getX() <= box.getMaxX() + margin
                && at.getZ() >= box.getMinZ() - margin && at.getZ() <= box.getMaxZ() + margin);
    }
}
