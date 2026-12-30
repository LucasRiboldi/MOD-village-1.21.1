package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.coordination.WorkCost;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.coordination.TickBudget;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.world.ColonyDay;
import com.villagecolony.fabric.world.TickCost;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * O Zelador, dono do chão da vila — Regra 330, ADR-059. A Regra 481 permite ajuda no nivelamento.
 *
 * <p>O dia dele, na ordem do que mais atrapalha quem anda:
 * <ol>
 *   <li>a frente da porta e a escada da mina tapadas ({@link DoorClearing}, {@link MineStairClearing}, Regra 356)
 *       e o arbusto que fere encostado em casa ou rua ({@link ThornBushes}, Regra 792);</li>
 *   <li>a linha do grafo a calçar, com o fardo de feno no caminho tirado para os baús ({@link PathPaving}, que tem a
 *       vez enquanto há trecho a calçar, sem parar o resto desta lista — Regra 358);</li>
 *   <li>o caminho sem o grafo por cima vira relva, ou arenito no deserto ({@link PathTrim}, só ele, Regra 514);</li>
 *   <li>entre as construções: o lote da obra aberta, o vão sob a peça da vila, o vão entre as bases e a volta das
 *       casas, na altura da rua da construção e com o excesso limpo;</li>
 *   <li>o plano de alturas da vila inteira, com degrau de até 1 ({@link GradeWork}, Regra 357, ADR-063);</li>
 *   <li>a neve que a obra pede ({@link SnowShovel}).</li>
 * </ol>
 * No fim do expediente, a linha {@code VC_KEEPER} conta o que falta e o que ele fez no dia ({@link TerrainReport}).
 */
public final class GroundKeeper {

    /** Uma passada a cada dez segundos. */
    static final int EVERY = 200;

    /** A cada quantos tiques o Zelador que chegou ao lado da coluna trabalha, sem esperar a passada (Regra 458). */
    static final int ARRIVAL = 20;

    /** Colônia → [dia, calçados, devolvidos ao solo, nivelados]. */
    private static final Map<UUID, long[]> DAY = new HashMap<>();

    /** Colônia → [trechos a calçar, caminho fora da linha], da última leitura do grafo. */
    private static final Map<UUID, long[]> GRAPH = new HashMap<>();

    /** Se a passada inteira ainda não coube em tique nenhum. */
    private static boolean wholePassDue;

    static {
        ServerMemory.register(GroundKeeper.class, GroundKeeper::clearAll);
    }

    private GroundKeeper() {
    }

    public static void register() {
        TickCost.onServerTick(GroundKeeper.class, server -> {
            ServerWorld world = server.getOverworld();
            long now = world.getTime();

            boolean full = now % EVERY == EVERY / 2;

            if (full) {
                wholePassDue = true; // sem tempo neste tique, a passada inteira fica para o seguinte (Regra 777)
            }

            if (!wholePassDue && now % ARRIVAL != 0) {
                return;
            }

            boolean whole = wholePassDue;

            if (TickBudget.run(now, "GroundKeeper", System::nanoTime, () -> passAll(world, now, whole))) {
                wholePassDue = false;
            }
        });
    }

    private static void passAll(ServerWorld world, long now, boolean full) {
        for (Colony colony : List.copyOf(VillageColonyMod.COLONIES.all())) {
            if (colony.isActive() && colony.isAttended(now)) {
                pass(world, colony, full);
            }
        }
    }

    /** Se este trabalhador é o Zelador. */
    static boolean isKeeper(Worker worker) {
        return worker.profession().filter(ProfessionType.GROUNDSKEEPER::equals).isPresent();
    }

    /**
     * Se o Zelador pode fazer o dia dele agora. Calçar não tira a vez: a porta tapada, a escada da mina e o plano de
     * alturas andam junto com a calçada, no mesmo dia (Regra 358).
     */
    static boolean mayWork(ServerWorld world, VillagerEntity keeper) {
        return IdleWorkers.isFree(world, keeper, IdleWorkers.Help.PATH);
    }

    static void pass(ServerWorld world, Colony colony) {
        pass(world, colony, true);
    }

    /**
     * A passada dos Zeladores. Fora da passada inteira de {@value #EVERY} tiques, só quem já chegou ao lado da coluna dele
     * trabalha, a cada {@value #ARRIVAL} tiques: ele não fica parado esperando a próxima passada (Regra 458).
     */
    static void pass(ServerWorld world, Colony colony, boolean full) {
        for (Worker worker : VillageColonyMod.WORKERS.ofColony(colony.id())) {
            if (!(world.getEntity(worker.villagerId()) instanceof VillagerEntity keeper)) continue;
            if (!isKeeper(worker)) {
                LevelingShift.pass(world, colony, keeper, full);
                continue;
            }
            if ((!full && !GradeWork.arrived(world, colony.id(), keeper) && !PathTrim.arrived(colony.id(), keeper))) {
                nextLeg(world, colony, keeper);
                continue;
            }

            if (!mayWork(world, keeper)) {
                if (full) {
                    IdleWorkers.busyWith(world, keeper).ifPresent(
                            what -> KeeperLog.idle(colony.id(), keeper, "busy_" + what, world.getTime()));
                }
                continue;
            }

            KeeperLog.begins(keeper.getUuid());
            int done = day(world, colony, keeper);

            if (done > 0) {
                keeper.swingHand(Hand.MAIN_HAND);
                WorkTime.groundWork(keeper.getUuid(), world.getTime());
            } else if (GradeWork.targetOf(colony.id(), keeper.getUuid()).isEmpty() && !PathTrim.isWalking(colony.id(), keeper.getUuid())
                    && !StrayBlocks.isTendingGround(keeper.getUuid())) {
                // Nada a fazer no chão agora: a vez volta à calçada (Regra 441).
                KeeperShift.nothingLeft(colony.id());
                KeeperLog.idle(colony.id(), keeper, idleReason(world, colony, keeper), world.getTime());
            }
        }
    }

    /** No fim de um trecho da caminhada longa ele já recebe o seguinte, sem esperar a passada inteira (Regra 770). */
    private static void nextLeg(ServerWorld world, Colony colony, VillagerEntity keeper) {
        if (PathTrim.endedTheLeg(colony.id(), keeper) && mayWork(world, keeper)) {
            PathTrim.work(world, colony, keeper, ARRIVAL);
        } else if (GradeWork.endedTheLeg(colony.id(), keeper) && mayWork(world, keeper)) {
            GradeWork.walk(world, colony, keeper, ARRIVAL);
        }
    }

    /**
     * Se nivelar vem antes de trocar caminho: ele já tem a coluna dele, ou há uma ao lado e nenhum caminho a trocar ao lado
     * (Regra 770).
     */
    private static boolean levelsFirst(ServerWorld world, Colony colony, VillagerEntity keeper) {
        if (PathTrim.isWalking(colony.id(), keeper.getUuid())) {
            return false;
        }

        return GradeWork.targetOf(colony.id(), keeper.getUuid()).isPresent()
                || (GradeWork.hasPendingBeside(world, colony.id(), keeper.getBlockPos(), KeeperShift.BESIDE)
                        && !PathTrim.hasPendingBeside(world, colony, keeper, KeeperShift.BESIDE));
    }

    /** Por que ele parou agora (Regra 570): calça a rua, largou uma coluna nesta passada, ou o que falta no nivelamento. */
    static String idleReason(ServerWorld world, Colony colony, VillagerEntity keeper) {
        return PathPaving.isPaving(keeper.getUuid()) ? "paving"
                : KeeperLog.gaveUpNow(keeper.getUuid()).orElseGet(() -> GradeWork.idleReason(world, colony));
    }

    /**
     * Um passo do dia do Zelador, depois da calçada: fora da linha, entre as construções, a fila do terreno.
     *
     * @return quanto ele fez
     */
    static int day(ServerWorld world, Colony colony, VillagerEntity keeper) {
        // A porta tapada e a escada da mina tapada vêm antes de tudo: sem elas ninguém entra (Regra 356). A limpeza é feita
        // de onde ele está e não gasta a janela do chão: na mesma passada ele segue para a troca do caminho (Regra 521).
        int doors = WorkCost.count("GroundKeeper_doors", () -> clearings.applyAsInt(world, colony));

        if (doors > 0) {
            ActionJournal.action(keeper.getUuid(), "LEVELLED", "minecraft:air", doors, keeper.getBlockPos(),
                    "the front of a door or the mine stair");
            tally(world, colony.id(), 3, doors);

            int trimmed = KeeperShift.mayTrim(colony.id()) ? PathTrim.work(world, colony, keeper) : 0;

            if (trimmed > 0) {
                ActionJournal.action(keeper.getUuid(), "LEVELLED", net.minecraft.registry.Registries.BLOCK.getId(
                        PathTrim.groundAt(world, keeper.getBlockPos())).toString(), trimmed, keeper.getBlockPos(),
                        "the path beside the line");
                count(world, colony.id(), 2, trimmed);
            }

            return doors + Math.max(0, trimmed);
        }

        // A terra no chão de areia volta ao bloco do bioma (Regra 363).
        int soil = WorkCost.count("GroundKeeper_soil", () -> SoilRestore.pass(world, colony));

        if (soil > 0) {
            ActionJournal.action(keeper.getUuid(), "LEVELLED", "minecraft:sand", soil, keeper.getBlockPos(),
                    "the soil of the biome");
            count(world, colony.id(), 3, soil);
            return soil;
        }

        // O Zelador anda até a coluna e troca um bloco por passada (Regra 390); enquanto anda, o resto espera.
        // A vez do chão entre as de calçar tem um tanto para isto e outro para nivelar (Regra 514).
        if (!KeeperShift.mayTrim(colony.id())) {
            PathTrim.release(colony.id(), keeper.getUuid());
        }

        int trimmed = KeeperShift.mayTrim(colony.id()) && !levelsFirst(world, colony, keeper)
                ? WorkCost.count("GroundKeeper_trim", () -> PathTrim.work(world, colony, keeper)) : 0;

        if (trimmed < 0) {
            return 0;
        }

        if (trimmed > 0) {
            ActionJournal.action(keeper.getUuid(), "LEVELLED", net.minecraft.registry.Registries.BLOCK.getId(
                    PathTrim.groundAt(world, keeper.getBlockPos())).toString(), trimmed, keeper.getBlockPos(),
                    "the path beside the line");
            count(world, colony.id(), 2, trimmed);
            return trimmed;
        }

        int between = WorkCost.count("GroundKeeper_between", () -> betweenBuildings(world, colony, keeper));

        if (between > 0) {
            count(world, colony.id(), 3, between);
            return between;
        }

        // O plano de alturas da vila inteira (Regra 357, ADR-063): substitui a fila de quadrados da Regra 323.
        // O Zelador anda até a coluna e a leva ao alvo, uma por passada (Regra 391); enquanto anda, nada mais.
        int levelled = WorkCost.count("GroundKeeper_level", () -> GradeWork.walk(world, colony, keeper));

        if (levelled < 0) {
            return 0;
        }

        if (levelled > 0) {
            ActionJournal.action(keeper.getUuid(), "LEVELLED", "minecraft:dirt", levelled, keeper.getBlockPos(),
                    "the height plan");
            tally(world, colony.id(), 3, levelled);
            KeeperShift.worked(colony.id(), GradeWork.targetOf(colony.id(), keeper.getUuid()).isPresent(),
                    () -> PathLinks.planOf(colony.id()).filter(plan -> plan.hasBeside(keeper.getBlockPos(), KeeperShift.BESIDE))
                            .isPresent());
            return levelled;
        }

        if (PathPaving.isPaving(keeper.getUuid())) {
            GroundReach.busy(keeper.getUuid());
            return 0;
        }

        int cleared = WorkCost.count("GroundKeeper_stray", () -> StrayBlocks.workGround(world, colony, keeper));
        if (cleared > 0) {
            count(world, colony.id(), 3, cleared);
        } else if (cleared == 0) {
            GroundReach.nothingToDo(keeper.getUuid(), world.getTime());
        }
        return Math.max(0, cleared);
    }

    /** O chão entre as construções: o lote da obra aberta, o vão sob a peça, o miolo do curral e o vão entre as bases. */
    private static int betweenBuildings(ServerWorld world, Colony colony, VillagerEntity keeper) {
        int repaired = GroundSmoothing.aroundTheOpenBuild(world, colony, keeper);

        if (repaired > 0) {
            return repaired;
        }

        int under = com.villagecolony.fabric.integration.UnderPieceFill.pass(world, colony);

        if (under > 0) {
            ActionJournal.action(keeper.getUuid(), "LEVELLED", "village piece", under, null, "under the building");
            return under;
        }

        int pens = GroundSmoothing.clearPens(world, colony.id());

        if (pens > 0) {
            ActionJournal.action(keeper.getUuid(), "LEVELLED", "minecraft:grass_block", pens, keeper.getBlockPos(),
                    "the inside of a pen");
            return pens;
        }

        int gaps = BuildingGaps.pass(world, colony);

        if (gaps > 0) {
            ActionJournal.action(keeper.getUuid(), "LEVELLED", "minecraft:dirt", gaps, keeper.getBlockPos(),
                    "around the buildings");
            return gaps;
        }

        // A volta da casa pronta não é mais alisada aqui: o plano de alturas manda nela (Regra 357, ADR-063).
        return 0;
    }

    /** O Zelador calçou {@code blocks} da linha do grafo. */
    static void paved(ServerWorld world, UUID colonyId, int blocks) {
        count(world, colonyId, 1, blocks);
    }

    /** A leitura do grafo de hoje: quanto falta calçar e quanto caminho está fora da linha. */
    static void graphRead(UUID colonyId, int toPave, long offLine) {
        GRAPH.put(colonyId, new long[] {toPave, offLine});
    }

    /** Quantas colunas de rua faltam na última leitura do grafo: a calçar e a devolver ao solo (Regra 768). */
    public static int streetToDo(UUID colonyId) {
        long[] graph = GRAPH.getOrDefault(colonyId, new long[2]);
        return (int) (graph[0] + graph[1]);
    }

    /** A última leitura do grafo já encontrou serviço para o Zelador. */
    static boolean hasRoadDemand(UUID colonyId) {
        long[] graph = GRAPH.get(colonyId);
        return graph != null && (graph[0] > 0 || graph[1] > 0);
    }

    /** A limpeza de porta e de escada: entra na linha do dia e fica fora da janela do chão (Regra 521). */
    static java.util.function.ToIntBiFunction<ServerWorld, Colony> clearings =
            (world, colony) -> DoorClearing.pass(world, colony) + MineStairClearing.pass(world, colony)
                    + ThornBushes.pass(world, colony);

    private static void tally(ServerWorld world, UUID colonyId, int slot, int amount) {
        long today = ColonyDay.of(world);
        long[] day = DAY.computeIfAbsent(colonyId, ignored -> new long[4]);

        if (day[0] != today) {
            java.util.Arrays.fill(day, 0);
            day[0] = today;
        }

        day[slot] += amount;
    }

    private static void count(ServerWorld world, UUID colonyId, int slot, int amount) {
        long today = ColonyDay.of(world);
        long[] day = DAY.computeIfAbsent(colonyId, ignored -> new long[4]);

        if (day[0] != today) {
            java.util.Arrays.fill(day, 0);
            day[0] = today;
        }

        day[slot] += amount;

        // A janela do chão desconta o que ele fez nela; calçar é fora dela (Regras 441 e 514).
        if (slot == 2) {
            KeeperShift.trimmed(colonyId);
        } else if (slot == 3) {
            KeeperShift.worked(colonyId);
        }
    }

    /**
     * A linha do dia: quantos Zeladores, o que falta (trechos a calçar, caminho fora da linha, degraus maiores que 1) e
     * o que ele fez (calçou, devolveu ao solo, nivelou).
     */
    static void report(ServerWorld world, Colony colony, long day, int steps) {
        long[] done = Optional.ofNullable(DAY.get(colony.id())).filter(counts -> counts[0] == day).orElse(new long[4]);
        long[] graph = GRAPH.getOrDefault(colony.id(), new long[2]);
        long keepers = VillageColonyMod.WORKERS.ofColony(colony.id()).stream().filter(GroundKeeper::isKeeper).count();

        VillageColonyMod.LOGGER.info("VC_KEEPER version=1 colony={} day={} keepers={} toPave={} offLine={} steps={} "
                        + "paved={} trimmed={} levelled={}", colony.id().toString().substring(0, 8), day, keepers,
                graph[0], graph[1], steps, done[1], done[2], done[3]);
    }

    static void clearAll() {
        DAY.clear();
        GRAPH.clear();
    }
}
