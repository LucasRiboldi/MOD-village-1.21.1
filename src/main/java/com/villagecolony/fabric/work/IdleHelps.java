package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.coordination.TickBudget;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.world.TickCost;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * As ajudas de quem está sem tarefa do ofício — item 8 das escolhas do autor (2026-10-27), cada ajuda com
 * um ofício fixo:
 * <ul>
 *   <li><b>o lenhador cuida do bosque</b>: vai até ele e repõe a muda que falta e põe farinha de osso,
 *       sem esperar o relógio do bosque, no máximo uma vez a cada {@link #GROVE_EVERY}; antes disso, derruba o tronco
 *       que ficou pendurado no ar ({@link LeftTrunks}) e poda a folha baixa em cima da rua ({@link LowBranches}).</li>
 * </ul>
 */
public final class IdleHelps {

    static {
        ServerMemory.register(IdleHelps.class, IdleHelps::clearAll);
    }

    /** Quanto ele anda até a lavoura antes de largar. */
    static final int GIVE_UP_AFTER = 600;

    /** Quanto o lenhador anda até o tronco que sobrou antes de largar: ele pode estar do outro lado da vila. */
    static final int TRUNK_GIVE_UP_AFTER = 2_400;

    /** Quanto o lenhador anda sem chegar mais perto do tronco antes de largá-lo, em tiques (Regra 595). */
    static final int TRUNK_STALL_AFTER = 400;

    /** Ajuda comum só começa depois de um turno sem tarefa do ofício. */
    static final long HELP_AFTER_IDLE = 1_200;

    /** O avanço até o tronco: a menor distância até agora e há quantos tiques ela não diminui (Regra 595). */
    static final class Approach {
        private double closest = Double.MAX_VALUE;
        private int stuck;

        /** Conta mais {@code every} tiques; verdadeiro quando ele parou de chegar mais perto. */
        boolean stalled(double squaredDistance, int every) {
            if (squaredDistance < closest) {
                closest = squaredDistance;
                stuck = 0;
            } else {
                stuck += every;
            }

            return stuck >= TRUNK_STALL_AFTER;
        }
    }

    private static final class Help {
        final UUID worker;
        final BlockPos target;
        /** O tronco pendurado que ele vai derrubar, ou nulo quando a ajuda é o bosque. */
        final @Nullable BlockPos trunk;
        /** Se a ajuda é podar a rua (Regra 801). */
        final boolean branches;
        final Approach approach = new Approach();
        int walked;

        Help(UUID worker, BlockPos target, @Nullable BlockPos trunk, boolean branches) {
            this.worker = worker;
            this.target = target;
            this.trunk = trunk;
            this.branches = branches;
        }
    }

    private static final Map<UUID, Long> IDLE_SINCE = new HashMap<>();

    /** De quanto em quanto tempo o lenhador sem tarefa cuida do bosque: meio minuto. */
    static final long GROVE_EVERY = 600;

    private static final Map<UUID, Help> GROVE = new HashMap<>();

    private static final Map<UUID, Long> GROVE_DONE = new HashMap<>();


    private IdleHelps() {
    }

    public static void register() {
        TickCost.onServerTick(IdleHelps.class, server -> {
            ServerWorld world = server.getOverworld();

            if (world.getTime() % 10 == 5) {
                TickBudget.run(world.getTime(), "IdleHelps", System::nanoTime, () -> tick(world)); // Regra 777
            }
        });
    }

    /** Se este aldeão está numa ajuda agora — conta como trabalho no {@code WorkTime}. */
    public static boolean isHelping(UUID workerId) {
        return GROVE.values().stream().anyMatch(help -> help.worker.equals(workerId));
    }

    private static void tick(ServerWorld world) {
        long now = world.getTime();

        for (Colony colony : List.copyOf(VillageColonyMod.COLONIES.all())) {
            if (colony.isActive() && colony.isAttended(now)) {
                lumberjackInTheGrove(world, colony);
            }
        }
    }

    /** O lenhador sem tarefa derruba o tronco que ficou pendurado (Regra 498); sem nenhum, vai ao bosque e cuida dele. */
    static void lumberjackInTheGrove(ServerWorld world, Colony colony) {
        long now = world.getTime();
        Help help = GROVE.get(colony.id());

        if (help != null && !(world.getEntity(help.worker) instanceof VillagerEntity helper && isFree(world, helper, IdleWorkers.Help.GROVE))) {
            stopGrove(colony.id());
            help = null;
        }

        if (help == null) {
            if (now - GROVE_DONE.getOrDefault(colony.id(), Long.MIN_VALUE / 2) < GROVE_EVERY) {
                return;
            }

            for (Worker worker : VillageColonyMod.WORKERS.ofColony(colony.id())) {
                if (worker.profession().filter(ProfessionType.LUMBERJACK::equals).isPresent()
                        && world.getEntity(worker.villagerId()) instanceof VillagerEntity lumberjack
                        && isFree(world, lumberjack, IdleWorkers.Help.GROVE)) {
                    help = newHelp(world, colony, lumberjack);
                    GROVE.put(colony.id(), help);
                    break;
                }
            }
        }

        if (help == null || !(world.getEntity(help.worker) instanceof VillagerEntity lumberjack)) {
            return;
        }

        if (!lumberjack.getBlockPos().isWithinDistance(help.target, 4)) {
            help.walked += 10;

            boolean stalled = help.trunk != null
                    && help.approach.stalled(lumberjack.getBlockPos().getSquaredDistance(help.target), 10);

            if (stalled || help.walked > (help.trunk == null ? GIVE_UP_AFTER : TRUNK_GIVE_UP_AFTER)) {
                if (help.trunk != null) {
                    TreeMarks.markUnreachable(world, help.trunk);
                }
                stopGrove(colony.id());
                GROVE_DONE.put(colony.id(), now);
                return;
            }

            WorkTargets.set(lumberjack.getUuid(), help.trunk == null ? help.target.up()
                    : WalkLegs.towards(world, lumberjack.getBlockPos(), help.target.up()).orElse(help.target.up()), 2);
            return;
        }

        lumberjack.swingHand(Hand.MAIN_HAND);

        if (help.trunk != null) {
            LeftTrunks.fell(world, lumberjack, help.trunk);
            stopGrove(colony.id());
            return; // sem esperar meio minuto: o tronco seguinte, se houver
        }

        if (help.branches) {
            LowBranches.prune(world, colony, lumberjack, help.target);
            stopGrove(colony.id());
            return; // sem esperar meio minuto: o trecho de rua seguinte, se houver
        }

        int planted = VillageGrove.tendNow(world, colony);

        VillageColonyMod.LOGGER.info("Lumberjack {} tended the grove — {} sapling(s) planted, bone meal on the rest",
                lumberjack.getUuid().toString().substring(0, 8), planted);
        stopGrove(colony.id());
        GROVE_DONE.put(colony.id(), now);
    }

    /** O tronco pendurado primeiro, com o chão embaixo dele como destino; depois a folha baixa na rua; sem nada, o bosque. */
    private static Help newHelp(ServerWorld world, Colony colony, VillagerEntity lumberjack) {
        Optional<BlockPos> trunk = LeftTrunks.find(world, colony);

        if (trunk.isPresent()) {
            BlockPos ground = trunk.get().down();

            while (ground.getY() > world.getBottomY() && world.getBlockState(ground).isReplaceable()) {
                ground = ground.down();
            }

            return new Help(lumberjack.getUuid(), ground, trunk.get(), false);
        }

        Optional<BlockPos> branches = LowBranches.nearest(world, colony, lumberjack);

        if (branches.isPresent()) {
            return new Help(lumberjack.getUuid(), branches.get(), null, true);
        }

        List<BlockPos> grove = VillageGrove.of(colony.id());

        return new Help(lumberjack.getUuid(),
                grove.isEmpty() ? MinecraftTypeAdapter.toBlockPos(colony.center()) : grove.getFirst(), null, false);
    }

    private static void stopGrove(UUID colonyId) {
        Help help = GROVE.remove(colonyId);

        if (help != null) {
            WorkTargets.clear(help.worker);
        }
    }

    static boolean isFree(ServerWorld world, VillagerEntity villager, IdleWorkers.Help own) {
        UUID id = villager.getUuid();

        if (!IdleWorkers.isIdle(world, villager, own)) {
            IDLE_SINCE.remove(id);
            return false;
        }

        long since = IDLE_SINCE.computeIfAbsent(id, ignored -> world.getTime());
        return world.getTime() - since >= HELP_AFTER_IDLE;
    }

    /** Para o teste: há quanto tempo ele está sem tarefa. */
    static void idleSince(UUID id, long tick) {
        IDLE_SINCE.put(id, tick);
    }

    static void clearAll() {
        IDLE_SINCE.clear();
        GROVE.clear();
        GROVE_DONE.clear();

    }
}
