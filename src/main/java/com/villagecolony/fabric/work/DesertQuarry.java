package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.integration.BlockProtection;
import com.villagecolony.fabric.integration.VillageRoad;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * A pedreira de superfície do deserto — Regra 236 (autor, 2026-11-11, opção M1): na vila de deserto, o mineiro sem ramal
 * livre, ou com pedido de arenito (Regra 643), tira areia e arenito da superfície, de {@value #FIRST_RING} a {@value #BAND}
 * blocos da caixa da vila, em vez de esperar a escada. Só raspa a coluna que não fica abaixo das vizinhas, uma camada
 * por vez, até {@value #DEPTH} blocos abaixo do centro da vila: o chão baixa por igual, sem poço onde o aldeão fique
 * preso. Nunca toca vila gerada, construção da colônia, caminho ou bloco junto de água.
 */
final class DesertQuarry {

    /** A distância da borda da vila em que a pedreira começa: o chão em volta das casas não desce (Regra 643). */
    static final int FIRST_RING = 12;

    /** Até quantos blocos fora da caixa a pedreira vai. */
    static final int BAND = 32;

    /** Quanto abaixo do centro da vila o chão pode baixar. */
    static final int DEPTH = 4;

    /** Colunas olhadas por pedido, para a busca não pesar no tique. */
    static final int BUDGET = 512;

    private static final Set<Block> SAND = Set.of(Blocks.SAND, Blocks.SANDSTONE, Blocks.RED_SAND, Blocks.RED_SANDSTONE);

    /** Até quantos blocos da última coluna cavada o mineiro procura antes de seguir o anel em volta da vila (Regra 813). */
    static final int NEAR = 8;

    /** A última coluna dada, por colônia: a posição, e não o número dela, que muda quando a caixa da vila cresce (Regra 803). */
    private static final Map<UUID, BlockPos> CURSOR = new HashMap<>();

    static {
        ServerMemory.register(DesertQuarry.class, CURSOR::clear);
    }

    private DesertQuarry() {
    }

    /** Se este pedido sai da superfície nesta vila: arenito, no deserto (Regra 643). */
    static boolean serves(ServerWorld world, UUID colonyId, ResourceType wanted) {
        return wanted == ResourceType.SANDSTONE && VillageColonyMod.COLONIES.find(colonyId)
                .filter(colony -> colony.bounds().isPresent() && VillageGrove.isDesert(world, colony)).isPresent();
    }

    static Optional<BlockPos> forOrder(ServerWorld world, UUID colonyId, ResourceType wanted) {
        return VillageColonyMod.COLONIES.find(colonyId).flatMap(colony -> forOrder(world, colony, wanted));
    }

    /**
     * Regra 780: até a pedreira, longe da vila, o mineiro anda por trechos ({@link MineApproachPath#legToward}). A navegação do
     * jogo não traça o caminho inteiro.
     *
     * @return se este trecho é da superfície e o destino dele foi dado
     */
    static boolean walk(ServerWorld world, VillagerEntity miner, MinerWork.Job job) {
        BlockPos here = miner.getBlockPos();
        if (here.isWithinDistance(job.approach, MineApproachPath.FAR) || !serves(world, job.task.colonyId(), job.wanted)
                || MinerWork.mineOf(job).filter(mine -> MineWalk.hasToClimbOut(world, mine, here) || MineWalk.inside(mine, job.target)
                        || MineWalk.isLost(world, mine, here)).isPresent()) {
            return false;
        }
        WorkTargets.set(miner.getUuid(), MineApproachPath.legToward(world, miner, job.approach), MinerReach.ARRIVAL);
        return true;
    }

    /** Regra 643: o pedido de arenito é cavado na superfície do deserto, e não na mina, que não o dá. */
    static Optional<BlockPos> forOrder(ServerWorld world, Colony colony, ResourceType wanted) {
        return wanted == ResourceType.SANDSTONE ? next(world, colony) : Optional.empty();
    }

    /** O próximo bloco da pedreira desta vila; vazio fora do deserto, sem caixa ou sem bloco que sirva. */
    static Optional<BlockPos> next(ServerWorld world, Colony colony) {
        if (colony.bounds().isEmpty() || !VillageGrove.isDesert(world, colony)) {
            return Optional.empty();
        }

        return pick(world, colony.id(), colony.bounds().get(), colony.center().y());
    }

    /**
     * O próximo bloco da pedreira: primeiro perto do último, para o mineiro esgotar o trecho, camada por camada, em vez de dar a
     * volta na vila (Regra 813); depois em anéis em volta da caixa, de dentro para fora, de onde a colônia parou.
     */
    static Optional<BlockPos> pick(ServerWorld world, UUID colonyId, VillageBounds box, int centerY) {
        BlockPos last = CURSOR.get(colonyId);
        Optional<BlockPos> near = last == null ? Optional.empty() : nearby(world, box, last, centerY);

        if (near.isPresent()) {
            CURSOR.put(colonyId, new BlockPos(near.get().getX(), 0, near.get().getZ()));

            return near;
        }

        int total = 0;

        for (int ring = FIRST_RING; ring <= BAND; ring++) {
            total += perimeter(box, ring);
        }

        int start = startAt(box, total, last);

        for (int step = 0; step < Math.min(BUDGET, total); step++) {
            int index = (start + step) % total;
            BlockPos column = columnAt(box, index);
            Optional<BlockPos> found = shavable(world, column, centerY)
                    .filter(at -> !MineMarks.isOutOfReach(world, at));

            if (found.isPresent()) {
                CURSOR.put(colonyId, column);

                return found;
            }
        }

        CURSOR.put(colonyId, columnAt(box, (start + BUDGET) % total));

        return Optional.empty();
    }

    /** O bloco que serve mais perto da última coluna, menos ela: outro mineiro pode ainda estar a cavá-la (Regra 813). */
    private static Optional<BlockPos> nearby(ServerWorld world, VillageBounds box, BlockPos last, int centerY) {
        for (int radius = 1; radius <= NEAR; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockPos column = new BlockPos(last.getX() + dx, 0, last.getZ() + dz);

                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius || !isInBand(box, column)) {
                        continue;
                    }

                    Optional<BlockPos> found = shavable(world, column, centerY).filter(at -> !MineMarks.isOutOfReach(world, at));

                    if (found.isPresent()) {
                        return found;
                    }
                }
            }
        }

        return Optional.empty();
    }

    /** Se esta coluna fica entre {@value #FIRST_RING} e {@value #BAND} blocos da caixa da vila. */
    private static boolean isInBand(VillageBounds box, BlockPos column) {
        int outX = Math.max(box.minX() - column.getX(), column.getX() - box.maxX());
        int outZ = Math.max(box.minZ() - column.getZ(), column.getZ() - box.maxZ());
        int ring = Math.max(outX, outZ);

        return ring >= FIRST_RING && ring <= BAND;
    }

    /** O número, nesta caixa, da coluna mais perto de onde a busca parou; a primeira, se ela ainda não começou. */
    private static int startAt(VillageBounds box, int total, @Nullable BlockPos last) {
        if (last == null) {
            return 0;
        }

        int best = 0;
        double nearest = Double.MAX_VALUE;

        for (int index = 0; index < total && nearest > 0; index++) {
            double distance = columnAt(box, index).getSquaredDistance(last);

            if (distance < nearest) {
                nearest = distance;
                best = index;
            }
        }

        return best;
    }

    /** O bloco do topo desta coluna, se ele pode sair sem deixar buraco nem tocar o que é da vila. */
    static Optional<BlockPos> shavable(ServerWorld world, BlockPos column, int centerY) {
        if (!world.isChunkLoaded(column.getX() >> 4, column.getZ() >> 4)) {
            return Optional.empty();
        }

        int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ()) - 1;
        BlockPos at = new BlockPos(column.getX(), top, column.getZ());
        BlockState state = world.getBlockState(at);

        if (!SAND.contains(state.getBlock()) || top - 1 < centerY - DEPTH || !world.getFluidState(at.up()).isEmpty()
                || VillageRoad.isPathBlock(state) || BlockProtection.isVillageOriginal(world, at) || BlockProtection.isColonyBuilt(at)) {
            return Optional.empty();
        }

        for (Direction side : Direction.Type.HORIZONTAL) {
            BlockPos next = at.offset(side);

            if (!world.isChunkLoaded(next.getX() >> 4, next.getZ() >> 4) || !world.getFluidState(next).isEmpty()
                    || !world.getFluidState(next.down()).isEmpty()
                    || world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, next.getX(), next.getZ()) - 1 > top) {
                return Optional.empty();
            }
        }

        return Optional.of(at);
    }

    private static int perimeter(VillageBounds box, int ring) {
        int width = box.maxX() - box.minX() + 1 + 2 * ring;
        int depth = box.maxZ() - box.minZ() + 1 + 2 * ring;

        return 2 * width + 2 * depth - 4;
    }

    /** A coluna de número {@code index}, contando os anéis de dentro para fora e cada anel em volta. */
    static BlockPos columnAt(VillageBounds box, int index) {
        int ring = FIRST_RING;
        int left = index;

        while (left >= perimeter(box, ring)) {
            left -= perimeter(box, ring);
            ring++;
        }

        int minX = box.minX() - ring;
        int minZ = box.minZ() - ring;
        int width = box.maxX() - box.minX() + 1 + 2 * ring;
        int depth = box.maxZ() - box.minZ() + 1 + 2 * ring;

        if (left < width) {
            return new BlockPos(minX + left, 0, minZ);
        }

        left -= width;

        if (left < depth - 1) {
            return new BlockPos(minX + width - 1, 0, minZ + 1 + left);
        }

        left -= depth - 1;

        if (left < width - 1) {
            return new BlockPos(minX + width - 2 - left, 0, minZ + depth - 1);
        }

        left -= width - 1;

        return new BlockPos(minX, 0, minZ + depth - 2 - left);
    }
}
