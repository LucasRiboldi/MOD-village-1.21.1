package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.type.ServerMemory;
import net.minecraft.block.BlockState;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.Heightmap;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.UUID;

/**
 * Se de um lugar se volta a pé à vila (Regra 736, ADR-103), e se a pé se chega a ele (Regra 806). O caminho de ida desce até
 * três blocos de uma vez, e a volta sobe menos que isso: o pastor chegava à ovelha no fundo da caverna e não saía mais; e, ao
 * contrário, ia encalhar embaixo da ovelha do telhado.
 *
 * <p>A busca parte do lugar e anda para o centro a pé ({@link WalkCenter}), descendo até {@value #DROP} e subindo
 * {@value #ANIMAL} com o bicho na corda ou {@value #ALONE} sozinho ({@code ColonyPathing.STEP}), com a água como passagem. O
 * lugar sem volta fica guardado por {@value #KEEP} tiques, com tudo o que se alcança dele.
 */
final class WayBack {

    static {
        ServerMemory.register(WayBack.class, WayBack::clearAll);
    }

    /** O degrau que o bicho na corda sobe. */
    static final int ANIMAL = 1;

    /** O degrau que o aldeão da colônia sobe, e com ele a cerca. */
    static final int ALONE = 2;

    /** Quanto se desce de uma vez. */
    static final int DROP = 3;

    /** Quantos lugares a busca visita. */
    static final int LIMIT = 6_000;

    /** Por quanto tempo o lugar sem volta não é conferido de novo. */
    static final long KEEP = 6_000;

    /** A quantos blocos do centro a pé já se está nele. */
    private static final int HOME = 1;

    /** Uma busca: quanto se sobe e quanto se desce de uma vez, no sentido do lugar para o centro. */
    private record Walk(UUID colony, int climb, int drop) {
    }

    private record Lost(Set<BlockPos> cells, long until) {
    }

    private static final Map<Walk, Lost> LOST = new HashMap<>();

    private WayBack() {
    }

    /** Se este aldeão, sozinho, volta deste lugar à vila dele; quem não tem vila não tem aonde voltar. */
    static boolean exists(ServerWorld world, VillagerEntity villager, BlockPos from) {
        return VillageColonyMod.WORKERS.find(villager.getUuid())
                .flatMap(worker -> VillageColonyMod.COLONIES.find(worker.colonyId()))
                .map(colony -> exists(world, colony, from, ALONE)).orElse(true);
    }

    /**
     * Se este aldeão, sozinho, chega da vila a este lugar — Regra 806: a ida é a mesma busca do lugar para o centro, com a
     * subida e a descida trocadas. Do telhado se desce, e a ele não se sobe.
     */
    static boolean isReached(ServerWorld world, VillagerEntity villager, BlockPos place) {
        return VillageColonyMod.WORKERS.find(villager.getUuid())
                .flatMap(worker -> VillageColonyMod.COLONIES.find(worker.colonyId()))
                .map(colony -> isReached(world, colony, place)).orElse(true);
    }

    private static boolean isReached(ServerWorld world, Colony colony, BlockPos place) {
        return leads(world, new Walk(colony.id(), DROP, ALONE), colony, place);
    }

    /** Se o pastor pode ir buscar este animal; sem ida ou sem volta a pé, o animal fica de lado (Regras 328, 736 e 806). */
    static boolean orSetAside(ServerWorld world, Colony colony, VillagerEntity shepherd, AnimalEntity animal) {
        boolean back = exists(world, colony, PenFeet.of(animal), ANIMAL);

        if (back && isReached(world, colony, PenFeet.of(animal))) {
            return true;
        }

        HerdPatience.setAside(world, shepherd.getUuid(), animal.getUuid(), back ? "no way to it on foot (Regra 806)"
                : "no way back to the village on foot (Regra 736)");

        return false;
    }

    /**
     * Falso quando não há volta a pé. Sem centro a pé, ou com chunk descarregado na beira, não se sabe, e o "não sei" não barra.
     * No teto de {@value #LIMIT} lugares vale onde a busca andou: quase toda debaixo da terra, é caverna.
     */
    static boolean exists(ServerWorld world, Colony colony, BlockPos from, int climb) {
        return leads(world, new Walk(colony.id(), climb, DROP), colony, from);
    }

    private static boolean leads(ServerWorld world, Walk walk, Colony colony, BlockPos from) {
        Lost lost = LOST.get(walk);

        if (lost != null && world.getTime() < lost.until() && lost.cells().contains(from)) {
            return false;
        }

        Optional<BlockPos> center = WalkCenter.feet(world, colony);

        if (center.isEmpty()) {
            return true;
        }

        Set<BlockPos> seen = new HashSet<>(Set.of(from));
        PriorityQueue<BlockPos> open = new PriorityQueue<>(Comparator.comparingInt(at -> flat(at, center.get())));
        int covered = 0;

        open.add(from);

        while (!open.isEmpty() && seen.size() < LIMIT) {
            BlockPos at = open.poll();

            if (flat(at, center.get()) <= HOME && Math.abs(at.getY() - center.get().getY()) <= HOME) {
                return true;
            }

            covered += isCovered(world, at) ? 1 : 0;

            for (Direction way : Direction.Type.HORIZONTAL) {
                if (!world.isChunkLoaded(at.offset(way))) {
                    return true;
                }

                step(world, at, way, walk.climb(), walk.drop()).filter(seen::add).ifPresent(open::add);
            }

            // Na água se sobe nadando.
            if (world.getFluidState(at).isIn(FluidTags.WATER) && isFree(world, at.up()) && isFree(world, at.up(2)) && seen.add(at.up())) {
                open.add(at.up());
            }
        }

        if (!open.isEmpty() && covered * 2 < seen.size() - open.size()) {
            return true;
        }

        LOST.put(walk, new Lost(seen, world.getTime() + KEEP));
        VillageColonyMod.LOGGER.info("VC_NO_WAY_BACK colony={} from={} cells={} climb={} drop={} rule={}",
                colony.id().toString().substring(0, 8), from.toShortString(), seen.size(), walk.climb(), walk.drop(),
                walk.climb() > ALONE ? 806 : 736);

        return false;
    }

    /** Onde se pisa andando de {@code at} para este lado; vazio com parede, vão fundo ou lava. */
    static Optional<BlockPos> step(ServerWorld world, BlockPos at, Direction way, int climb) {
        return step(world, at, way, climb, DROP);
    }

    private static Optional<BlockPos> step(ServerWorld world, BlockPos at, Direction way, int climb, int drop) {
        BlockPos beside = at.offset(way);

        for (int up = 1; up <= climb && isFree(world, at.up(up + 1)); up++) {
            BlockPos feet = beside.up(up);

            if (isFree(world, feet) && isFree(world, feet.up()) && isFloor(world, feet.down(), climb)) {
                return Optional.of(feet);
            }
        }

        for (int down = 0; down <= drop && isFree(world, beside.up()) && isFree(world, beside.down(down)); down++) {
            BlockPos feet = beside.down(down);

            if (isFloor(world, feet.down(), climb) || world.getFluidState(feet).isIn(FluidTags.WATER)) {
                return Optional.of(feet);
            }
        }

        return Optional.empty();
    }

    /** Se há chão por cima deste lugar: a caverna, e não o fundo do poço aberto. */
    static boolean isCovered(ServerWorld world, BlockPos at) {
        return world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()) > at.getY() + 2;
    }

    /** Passa um aldeão: sem colisão ou com porta e portão de madeira, e sem lava. */
    static boolean isFree(ServerWorld world, BlockPos at) {
        BlockState state = world.getBlockState(at);

        return !state.getFluidState().isIn(FluidTags.LAVA) && (state.getCollisionShape(world, at).isEmpty()
                || state.isIn(BlockTags.WOODEN_DOORS) || state.isIn(BlockTags.FENCE_GATES));
    }

    /** O bloco em que se pisa; a cerca e o muro só para quem sobe dois. */
    private static boolean isFloor(ServerWorld world, BlockPos at, int climb) {
        VoxelShape shape = world.getBlockState(at).getCollisionShape(world, at);

        return !shape.isEmpty() && shape.getMax(Direction.Axis.Y) <= (climb < ALONE ? 1.0 : 1.5) && !isFree(world, at);
    }

    private static int flat(BlockPos at, BlockPos center) {
        return Math.max(Math.abs(at.getX() - center.getX()), Math.abs(at.getZ() - center.getZ()));
    }

    static void clearAll() {
        LOST.clear();
    }
}
