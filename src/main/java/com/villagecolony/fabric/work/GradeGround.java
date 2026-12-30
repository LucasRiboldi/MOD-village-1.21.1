package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.GradePlan;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.MineMouths;
import com.villagecolony.fabric.integration.PlayerGround;
import com.villagecolony.fabric.integration.SiteSurroundings;
import com.villagecolony.fabric.integration.StreetSurface;
import com.villagecolony.fabric.integration.VillageRoad;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** A leitura do chão de cada coluna da caixa da vila para o plano de alturas ({@link GradeSurvey}, ADR-063). */
final class GradeGround {

    private final ServerWorld world;
    private final Colony colony;
    private final int minX;
    private final int minZ;
    private final GradePlan.Kind[][] kinds;
    private final GradePlan.Kind[][] marked;
    private final boolean[][] covered;
    private final Optional<BlockPos> mine;

    GradeGround(ServerWorld world, Colony colony, int minX, int minZ, GradePlan.Kind[][] kinds, List<GradeAnchors.Structure> structures) {
        this.world = world;
        this.colony = colony;
        this.minX = minX;
        this.minZ = minZ;
        this.kinds = kinds;
        marked = new GradePlan.Kind[kinds.length][kinds[0].length];
        covered = footprints(minX, minZ, kinds.length, kinds[0].length, structures);
        mine = VillageColonyMod.MINES.of(colony.id()).map(found -> MinecraftTypeAdapter.toBlockPos(found.shaft().entry()));
    }

    /** Lê as colunas das fileiras {@code from} até antes de {@code to}. */
    void read(int from, int to, int[][] anchors, int[][] natural, boolean[][] path, boolean[][] guarded, boolean[][] walked) {
        for (int dx = from; dx < to; dx++) {
            for (int dz = 0; dz < kinds[0].length; dz++) {
                int x = minX + dx;
                int z = minZ + dz;

                if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                    kinds[dx][dz] = GradePlan.Kind.OUT;
                    continue;
                }

                int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
                BlockPos at = new BlockPos(x, top, z);
                BlockState state = world.getBlockState(at);

                natural[dx][dz] = top;
                anchors[dx][dz] = top;
                kinds[dx][dz] = covered[dx][dz] ? GradePlan.Kind.OUT : kindOf(world, at, state);
                // O chão da praça, que a proteção não deixa mexer, segura o terreno ao lado dele (Regra 753).
                walked[dx][dz] = kinds[dx][dz] != GradePlan.Kind.OUT || (!covered[dx][dz] && isSoil(state));

                boolean player = PlayerGround.isMarked(x, z);

                path[dx][dz] = kinds[dx][dz] == GradePlan.Kind.PATH && !player;

                if (walked[dx][dz] && nearMine(colony.id(), x, z, mine)) {
                    guarded[dx][dz] = kinds[dx][dz] == GradePlan.Kind.FREE && !player;
                    kinds[dx][dz] = GradePlan.Kind.OUT;
                } else if (player) {
                    marked[dx][dz] = kinds[dx][dz] == GradePlan.Kind.FREE || kinds[dx][dz] == GradePlan.Kind.PATH
                            ? kinds[dx][dz] : null;
                    kinds[dx][dz] = GradePlan.Kind.OUT;
                }
            }
        }
    }

    /** Depois de todas as fileiras, as colunas do jogador que o plano mexe para dar passagem (Regra 603). */
    boolean[][] opened(int[][] natural, boolean[][] path, boolean[][] walked) {
        boolean[][] opened = GradePlayerColumns.open(marked, walked, natural, kinds);

        for (int dx = 0; dx < kinds.length; dx++) {
            for (int dz = 0; dz < kinds[0].length; dz++) {
                path[dx][dz] |= opened[dx][dz] && kinds[dx][dz] == GradePlan.Kind.PATH;
            }
        }

        return opened;
    }

    /** As colunas dentro de alguma estrutura, marcadas de uma vez: perguntar por coluna a cada estrutura custava o plano. */
    private static boolean[][] footprints(int minX, int minZ, int width, int depth, List<GradeAnchors.Structure> structures) {
        boolean[][] covered = new boolean[width][depth];

        for (GradeAnchors.Structure structure : structures) {
            // Na plantação da vila gerada só a peça fica fora: o chão solto dentro da caixa é nivelado (Regra 794).
            if (structure.farm()) {
                continue;
            }

            BlockBox box = structure.box();

            for (int x = Math.max(box.getMinX(), minX); x <= Math.min(box.getMaxX(), minX + width - 1); x++) {
                for (int z = Math.max(box.getMinZ(), minZ); z <= Math.min(box.getMaxZ(), minZ + depth - 1); z++) {
                    covered[x - minX][z - minZ] = true;
                }
            }
        }

        return covered;
    }

    private static boolean nearMine(UUID colonyId, int x, int z, Optional<BlockPos> mine) {
        return mine.filter(entry -> Math.abs(entry.getX() - x) <= GroundSmoothing.MINE_GUARD
                && Math.abs(entry.getZ() - z) <= GroundSmoothing.MINE_GUARD).isPresent()
                || MineMouths.isNear(colonyId, x, z);
    }

    /** Se a superfície é de andar: chão natural, caminho ou calçamento, também o que é protegido. */
    static boolean isSoil(BlockState state) {
        return state.getFluidState().isEmpty() && (SiteSurroundings.isNaturalGround(state) || VillageRoad.isPathBlock(state)
                || StreetSurface.isStreetMaterial(state));
    }

    private static GradePlan.Kind kindOf(ServerWorld world, BlockPos at, BlockState state) {
        if (!state.getFluidState().isEmpty()) {
            return GradePlan.Kind.OUT;
        }

        boolean ground = GroundSmoothing.isGround(world, at, state);

        if (VillageRoad.isPathBlock(state) || StreetSurface.isStreetMaterial(state)) {
            return ground ? GradePlan.Kind.PATH : GradePlan.Kind.ANCHOR;
        }

        return ground ? GradePlan.Kind.FREE : GradePlan.Kind.OUT;
    }
}
