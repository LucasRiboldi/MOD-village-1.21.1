package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.brain.WorkHours;
import com.villagecolony.fabric.brain.WorkTargets;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.WalkTarget;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Regra 580, ADR-089. A mudança guarda a escada que ainda pode ter mineiros dentro. */
final class MineRelocation {
    private static final int RAMP_LEG = 6;
    private static final float SPEED = 0.5F;
    /** Por quanto tempo o degrau escolhido vale antes de ser procurado de novo; sem degrau, de quanto em quanto procurar. */
    private static final long LEG_FOR = 100;
    private static final long LOOK_AGAIN = 20;
    private static final Map<UUID, Leg> LEGS = new HashMap<>();

    static {
        ServerMemory.register(MineRelocation.class, LEGS::clear);
    }

    /** O degrau para onde o mineiro sobe fora do expediente; vazio quando não há para onde subir. */
    private record Leg(Optional<BlockPos> to, long until) { }

    private MineRelocation() {
    }

    static Mine move(ServerWorld world, Mine mine, MineShaft next) {
        Mine fresh = replaceLayout(world, mine, next);
        MineEntrance.opened(fresh.id(), fresh.entry());
        return fresh;
    }

    static Mine replaceLayout(ServerWorld world, Mine mine, MineShaft next) {
        List<BlockPos> route = oldExit(world, mine);
        MineBunkers.leave(world, mine); // Regra 670
        return VillageColonyMod.MINES.replace(mine, next,
                route.stream().map(MinecraftTypeAdapter::toColonyPos).toList());
    }

    private static List<BlockPos> oldExit(ServerWorld world, Mine mine) {
        MineShaft shaft = mine.shaft();
        if (shaft.isRamp()) {
            BlockPos opening = rampStep(shaft, shaft.ascent());
            if (MineWalk.open(world, opening) && world.isSkyVisible(opening)) {
                List<BlockPos> route = new ArrayList<>();
                route.add(opening);
                for (int step = shaft.ascent() - RAMP_LEG; step > 0; step -= RAMP_LEG) {
                    route.add(rampStep(shaft, step).down());
                }
                return route;
            }
        }

        List<BlockPos> route = new ArrayList<>(MineEntrance.route(world, mine.id(), mine));
        ColonyPos mouth = MineEntrance.rememberedMouth(mine.id())
                .orElseGet(() -> MineEntrance.surfaceOf(world, mine.id(), mine));
        route.set(0, MinecraftTypeAdapter.toBlockPos(mouth));
        return route;
    }

    private static BlockPos rampStep(MineShaft shaft, int step) {
        return MinecraftTypeAdapter.toBlockPos(shaft.positionAt((step - 1) * MineShaft.STAIR_STEP_BLOCKS));
    }

    /** Regra 670. Fora do expediente, quem ainda está na mina velha também sobe: lá embaixo ele não tem mais cama. */
    static void climbAtRest(ServerWorld world, UUID colonyId) {
        if (VillageColonyMod.MINES.inColony(colonyId).stream().allMatch(mine -> mine.retired().isEmpty())) {
            return;
        }
        for (Worker worker : VillageColonyMod.WORKERS.ofColony(colonyId)) {
            if (worker.profession().filter(ProfessionType.MINER::equals).isPresent()
                    && world.getEntity(worker.villagerId()) instanceof VillagerEntity miner && miner.isAlive()
                    && !miner.isSleeping() && !WorkHours.isWorkTime(world, miner) && WorkHours.isCalm(miner)) {
                climb(world, miner, colonyId);
            }
        }
    }

    /**
     * O degrau vira o destino do cérebro, reposto a cada tique: o passeio do jogo, que corre nessa hora, tomava o caminho
     * pedido direto à navegação e o mineiro ficava rodando no salão.
     */
    private static void climb(ServerWorld world, VillagerEntity miner, UUID colonyId) {
        long now = world.getTime();
        Leg leg = LEGS.get(miner.getUuid());

        if (leg == null || now >= leg.until() || leg.to().filter(miner.getBlockPos()::equals).isPresent()) {
            Optional<BlockPos> next = wayOut(world, miner, colonyId).map(BlockPos::toImmutable);
            leg = new Leg(next, now + (next.isPresent() ? LEG_FOR : LOOK_AGAIN));
            LEGS.put(miner.getUuid(), leg);
        }

        leg.to().filter(to -> !to.equals(miner.getBlockPos())).ifPresent(to -> {
            var brain = miner.getBrain();
            if (brain.getOptionalRegisteredMemory(MemoryModuleType.WALK_TARGET)
                    .filter(walk -> walk.getLookTarget().getBlockPos().equals(to)).isEmpty()) {
                brain.remember(MemoryModuleType.WALK_TARGET, new WalkTarget(to, SPEED, 0));
            }
        });
    }

    static boolean guide(ServerWorld world, VillagerEntity miner, UUID colonyId) {
        Optional<BlockPos> next = wayOut(world, miner, colonyId);
        next.filter(at -> !at.equals(miner.getBlockPos())).ifPresent(at -> WorkTargets.set(miner.getUuid(), at, 0));
        return next.isPresent();
    }

    /** O próximo passo para fora da mina velha; a própria posição enquanto ele está entre dois degraus. */
    private static Optional<BlockPos> wayOut(ServerWorld world, VillagerEntity miner, UUID colonyId) {
        BlockPos here = miner.getBlockPos();
        List<Mine> active = VillageColonyMod.MINES.inColony(colonyId);
        if (active.stream().noneMatch(mine -> !mine.retired().isEmpty())
                || active.stream().anyMatch(mine -> MineWalk.inside(mine, here))) {
            return Optional.empty();
        }
        for (Mine mine : active) {
            for (Mine.Retired site : mine.retired().reversed()) {
                boolean onOldStair = MineWalk.inside(site.layout(), here)
                        || MineWalk.inside(site.layout(), here.down());
                BlockPos mouth = MinecraftTypeAdapter.toBlockPos(site.exitRoute().getFirst());
                if (!onOldStair || (here.getY() >= mouth.getY() && here.isWithinDistance(mouth, 2))) {
                    continue;
                }
                // Regra 580. Entre degraus o ponto central pode ficar fora do piso que já sustenta o aldeão.
                if (!miner.isOnGround() || !MineWalk.open(world, here)) {
                    return Optional.of(here);
                }
                List<BlockPos> route = site.exitRoute().stream().map(MinecraftTypeAdapter::toBlockPos).toList();
                Optional<BlockPos> next = MineCircleLegs.up(world, site.layout(), route, here);
                if (next.isPresent()) {
                    return next;
                }
            }
        }
        return Optional.empty();
    }
}
