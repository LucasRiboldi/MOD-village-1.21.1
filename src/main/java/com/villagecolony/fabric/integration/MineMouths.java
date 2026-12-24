package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A boca da mina na superfície — Regra 356: nenhum caminho e nenhum nivelamento aterra o buraco da escada. A folga em volta
 * da entrada do nível atual fica com quem já a media; esta guarda cada boca da superfície vista pelo arco de pé, porque
 * depois que a mina desce por um ramal a entrada do nível atual pode ficar longe da boca.
 */
public final class MineMouths {

    /** Colônia → boca da superfície → rumo da descida. Memória do servidor: o arco e a escada a mostram de novo. */
    private static final Map<UUID, Map<BlockPos, Direction>> KNOWN = new ConcurrentHashMap<>();

    static {
        ServerMemory.register(MineMouths.class, KNOWN::clear);
    }

    private MineMouths() {
    }

    /** Esta colônia tem uma boca de mina na superfície em {@code mouth}, descendo para {@code descent}. */
    public static void remember(UUID colonyId, BlockPos mouth, Direction descent) {
        KNOWN.computeIfAbsent(colonyId, ignored -> new ConcurrentHashMap<>()).put(mouth.toImmutable(), descent);
    }

    public static void forget(UUID colonyId) {
        KNOWN.remove(colonyId);
    }

    /** As bocas da superfície já vistas desta colônia, com o rumo da descida. */
    public static Map<BlockPos, Direction> of(UUID colonyId) {
        return Map.copyOf(KNOWN.getOrDefault(colonyId, Map.of()));
    }

    /**
     * Se a coluna fica na folga de alguma boca da superfície ({@link WorldPathTerrain#MINE_CLEARANCE}). Só vale a boca de
     * colônia que ainda tem mina: a de mina desfeita não protege mais nada.
     */
    public static boolean isNear(int x, int z) {
        for (Map.Entry<UUID, Map<BlockPos, Direction>> colony : KNOWN.entrySet()) {
            if (nearAny(colony.getKey(), colony.getValue(), x, z)) {
                return true;
            }
        }

        return false;
    }

    /** As bocas de colônia que tem mina, em ordem fixa: em volta de cada uma nenhum lote nasce (Regra 562). */
    static List<BlockPos> standing() {
        return KNOWN.entrySet().stream().filter(colony -> !VillageColonyMod.MINES.of(colony.getKey()).isEmpty())
                .flatMap(colony -> colony.getValue().keySet().stream()).sorted().toList();
    }

    /**
     * Se a coluna na folga da boca pode descer de {@code top} até {@code target}: só corte, e nunca abaixo do piso da boca.
     * A casa do mineiro fica colada no arco, e o chão encostado nela acima da base sai (Regra 544).
     */
    public static boolean mayCut(int x, int z, int top, int target) {
        return target < top && KNOWN.values().stream().flatMap(mouths -> mouths.keySet().stream())
                .filter(mouth -> near(x, z, mouth.getX(), mouth.getZ())).allMatch(mouth -> target >= mouth.getY() - 1);
    }

    /** O mesmo, só com as bocas desta colônia. */
    public static boolean isNear(UUID colonyId, int x, int z) {
        return nearAny(colonyId, KNOWN.getOrDefault(colonyId, Map.of()), x, z);
    }

    /**
     * Se a coluna é da faixa de chegada de uma boca desta colônia: os 3 blocos do vão do arco, do lado oposto à descida,
     * até sair da folga. A escada desce para o outro lado, e é por aqui que a rua chega ao arco (Regra 508). Só com o pátio
     * assentado: antes dele a entrada fica fora da folga (Regra 210).
     */
    static boolean isApproach(net.minecraft.server.world.ServerWorld world, UUID colonyId, int x, int z) {
        for (Map.Entry<BlockPos, Direction> mouth : KNOWN.getOrDefault(colonyId, Map.of()).entrySet()) {
            BlockPos center = MineYard.centerOf(mouth.getKey(), mouth.getValue());
            Direction out = mouth.getValue().getOpposite();
            int dx = x - center.getX();
            int dz = z - center.getZ();
            int ahead = dx * out.getOffsetX() + dz * out.getOffsetZ();
            int aside = dx * out.getOffsetZ() + dz * out.getOffsetX();

            if (ahead > 0 && ahead <= WorldPathTerrain.MINE_CLEARANCE + 1 && Math.abs(aside) <= 1
                    && MineYard.isYardColumn(world, center.getX() + 3 * out.getOffsetX(), center.getZ() + 3 * out.getOffsetZ())) {
                return true;
            }
        }

        return false;
    }

    private static boolean nearAny(UUID colonyId, Map<BlockPos, Direction> mouths, int x, int z) {
        if (mouths.isEmpty() || VillageColonyMod.MINES.of(colonyId).isEmpty()) {
            return false;
        }

        for (BlockPos mouth : mouths.keySet()) {
            if (near(x, z, mouth.getX(), mouth.getZ())) {
                return true;
            }
        }

        return false;
    }

    /**
     * As células da escada do primeiro nível, da boca para baixo: o buraco que fica aberto (Regra 356). A mina conhecida
     * que nasceu nesta boca dá o desenho dela: a escadaria circular (Regra 468), a escada reta (Regra 426) ou o caracol;
     * a boca sem mina conhecida dá a escadaria circular.
     */
    public static List<BlockPos> stairCells(BlockPos mouth, Direction descent) {
        ColonyPos at = MinecraftTypeAdapter.toColonyPos(mouth);
        Side side = MinecraftTypeAdapter.toSide(descent);
        MineShaft shaft = firstLevelAt(at).orElse(MineShaft.opening(at, side));
        List<BlockPos> cells = new ArrayList<>(shaft.carved());

        for (int index = 0; index < shaft.carved(); index++) {
            cells.add(MinecraftTypeAdapter.toBlockPos(shaft.positionAt(index)));
        }

        return cells;
    }

    /** O primeiro nível da mina conhecida que nasceu nesta boca: no primeiro nível ainda, ou com a escada guardada. */
    static Optional<MineShaft> firstLevelAt(ColonyPos mouth) {
        for (Mine mine : VillageColonyMod.MINES.all()) {
            if (mine.shaft().entry().equals(mouth)) {
                return Optional.of(mine.shaft());
            }
            Optional<MineShaft> stored = mine.graph().previousStages().stream()
                    .filter(stage -> stage.entry().equals(mouth)).findFirst();
            if (stored.isPresent()) {
                return stored;
            }
        }

        return Optional.empty();
    }

    /** O vão do arco: as 3 pistas da boca, na linha dela e uma fileira para fora, na altura de quem passa (Regra 604). */
    public static List<BlockPos> archway(BlockPos mouth, Direction descent) {
        Direction across = descent.rotateYCounterclockwise();
        List<BlockPos> cells = new ArrayList<>();

        for (int lane = 0; lane < 3; lane++) {
            for (int out = 0; out <= 1; out++) {
                for (int height = 0; height < MineShaft.HEADROOM; height++) {
                    cells.add(mouth.offset(across, lane).offset(descent.getOpposite(), out).up(height));
                }
            }
        }

        return cells;
    }

    /** Se a posição é do vão do arco de uma colônia que tem mina: ali ninguém põe bloco (Regra 604). */
    public static boolean isArchway(BlockPos at) {
        for (Map.Entry<UUID, Map<BlockPos, Direction>> colony : KNOWN.entrySet()) {
            for (Map.Entry<BlockPos, Direction> mouth : colony.getValue().entrySet()) {
                if (near(at.getX(), at.getZ(), mouth.getKey().getX(), mouth.getKey().getZ())
                        && archway(mouth.getKey(), mouth.getValue()).contains(at)
                        && !VillageColonyMod.MINES.of(colony.getKey()).isEmpty()) {
                    return true;
                }
            }
        }

        return false;
    }

    private static boolean near(int x, int z, int mouthX, int mouthZ) {
        return Math.abs(x - mouthX) <= WorldPathTerrain.MINE_CLEARANCE
                && Math.abs(z - mouthZ) <= WorldPathTerrain.MINE_CLEARANCE;
    }
}
