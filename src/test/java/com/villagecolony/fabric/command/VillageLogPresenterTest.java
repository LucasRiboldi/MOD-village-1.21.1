package com.villagecolony.fabric.command;

import com.villagecolony.core.construction.model.ConstructionPriority;
import com.villagecolony.core.construction.model.MaterialRequest;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.telemetry.model.ActivityKind;
import com.villagecolony.core.telemetry.model.ActivityProfession;
import com.villagecolony.core.telemetry.model.ActivityState;
import com.villagecolony.core.telemetry.model.ActivityTrace;
import com.villagecolony.core.telemetry.model.ActivityTraceEvent;
import com.villagecolony.core.telemetry.model.ControlledReason;
import com.villagecolony.core.telemetry.model.TargetKind;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Garante que o menu não despeje o traço técnico no chat do jogador. */
class VillageLogPresenterTest {

    @Test
    void explainsWhenTheVillageHasNotReportedAnyActivityYet() {
        assertEquals(
                List.of("Ainda não há atividades registradas nesta vila."),
                VillageLogPresenter.entries(new ActivityTrace(), 8));
    }

    @Test
    void keepsOnlyTheNewestStatusOfEachWorker() {
        UUID miner = UUID.randomUUID();
        ActivityTrace trace = new ActivityTrace();
        trace.append(event(miner, ActivityProfession.MINER, ActivityState.IDLE,
                ControlledReason.NONE, TargetKind.STONE));
        trace.append(event(miner, ActivityProfession.MINER, ActivityState.WAITING,
                ControlledReason.NO_TARGET, TargetKind.STONE));

        assertEquals(
                List.of("[AGUARDANDO] Mineiro: procurando pedra para minerar."),
                VillageLogPresenter.entries(trace, 8));
    }

    @Test
    void marksAnAbandonedTaskAsAProblemThePlayerCanUnderstand() {
        ActivityTrace trace = new ActivityTrace();
        trace.append(event(UUID.randomUUID(), ActivityProfession.LUMBERJACK,
                ActivityState.ABANDONED, ControlledReason.WORK_STALLED, TargetKind.WOOD));

        assertEquals(
                List.of("[TRAVADO] Lenhador: a atividade parou por falta de progresso; a tarefa volta para a fila e ele descansa antes de tentar de novo."),
                VillageLogPresenter.entries(trace, 8));
    }

    @Test
    void explainsThePhysicalRecoveryAndItsReturnToTheWorkQueue() {
        ActivityTrace trace = new ActivityTrace();
        UUID worker = UUID.randomUUID();
        trace.append(event(worker, ActivityProfession.BUILDER,
                ActivityState.WAITING, ControlledReason.WORK_STALLED, TargetKind.NONE));

        assertEquals(
                List.of("[AGUARDANDO] Construtor: preso no terreno; abrindo uma saida segura."),
                VillageLogPresenter.entries(trace, 8));

        trace.append(event(worker, ActivityProfession.BUILDER,
                ActivityState.RECOVERED, ControlledReason.NONE, TargetKind.NONE));

        assertEquals(
                List.of("[ATIVO] Construtor: saiu do ponto preso e voltou a escala."),
                VillageLogPresenter.entries(trace, 8));
    }

    @Test
    void separatesTheCurrentProfessionStateFromItsLastHistoricalBlocker() {
        ActivityTrace trace = new ActivityTrace();
        trace.append(event(UUID.randomUUID(), ActivityProfession.MINER,
                ActivityState.ABANDONED, ControlledReason.WORK_STALLED, TargetKind.STONE));
        trace.append(event(UUID.randomUUID(), ActivityProfession.MINER,
                ActivityState.IDLE, ControlledReason.NONE, TargetKind.STONE));

        assertEquals(
                List.of(
                        "[ATIVO] Mineiro: trabalhando em minerar pedra.",
                        "[ÚLTIMO BLOQUEIO] Mineiro: a atividade parou por falta de progresso; a tarefa volta para a fila e ele descansa antes de tentar de novo."),
                VillageLogPresenter.entries(trace, 8));
    }

    @Test
    void explainsTheHousingDeficitBeforeTheActivityEntries() {
        assertEquals(
                "Próxima obra: moradia; faltam 2 camas para os moradores.",
                VillageLogPresenter.constructionPriority(
                        ConstructionPriority.HOUSING_DEFICIT, 8, 6));
    }

    @Test
    void explainsWhenTheRotationCanOpenInfrastructure() {
        assertEquals(
                "Próxima obra: infraestrutura; as camas já atendem os moradores.",
                VillageLogPresenter.constructionPriority(
                        ConstructionPriority.ROTATION_NON_RESIDENTIAL, 6, 6));
    }

    private static ActivityTraceEvent event(
            UUID workerId,
            ActivityProfession profession,
            ActivityState state,
            ControlledReason reason,
            TargetKind target) {
        return new ActivityTraceEvent(
                workerId, profession, ActivityKind.MINING, state, reason, target, 0);
    }

    /** B-5 (10-02): a espera de mais de dois minutos aparece com motivo e tempo, a curta não. */
    @Test
    void longWaitsShowTheReasonAndHowLong() {
        long now = 10 * 60_000L;
        List<String> lines = VillageLogPresenter.longWaits(List.of(
                new com.villagecolony.fabric.work.IdleLog.Waiting("smelter",
                        com.villagecolony.core.coordination.IdleReason.NO_TARGET, "sand", 0L),
                new com.villagecolony.fabric.work.IdleLog.Waiting("farmer",
                        com.villagecolony.core.coordination.IdleReason.SWEEP_INCOMPLETE, "", now - 30_000L)),
                now);

        org.junit.jupiter.api.Assertions.assertEquals(
                List.of("[ESPERANDO] Fundidor: nada a fazer no raio inteiro (sand) — há 10 min"), lines);
    }

    /** O que a obra espera, em uma linha — ADR-035 §3. */
    @Test
    void theOpenWorkSaysWhatItWaitsForWhyAndForHowLong() {
        MaterialRequest request = MaterialRequest.start(new ResourceId("minecraft", "white_terracotta"),
                MaterialRequest.State.RESOLVING, MaterialRequest.Source.STOCKED, 1_000);

        assertEquals("[OBRA] small_house_1 pede white_terracotta — em resolução: sem rota no bioma;"
                        + " aparece no baú na quarta tentativa — há 3 min",
                VillageLogPresenter.materialRequest("village/plains/houses/small_house_1", request, 4_600));
    }

    @org.junit.jupiter.api.Test
    void theHappinessLineSaysTheMoodAndTheThreeMeasures() {
        String line = VillageLogPresenter.happiness(
                com.villagecolony.core.colony.model.VillageHappiness.measure(10 * 12, 10, 12, 3));

        org.junit.jupiter.api.Assertions.assertEquals(
                "Felicidade: feliz (mais filhos) — 12 de comida por adulto, 2 camas sobrando, 3 obras concluídas.",
                line);
    }

    /** O alcance a pé da vila — M2, 2026-10-08. */
    @Test
    void theReachLineNamesWhatIsOutOfReach() {
        assertEquals("[ALCANCE] 2 de 4 lugares a pé desde o centro da vila;"
                        + " fora: baú 1,70,2, boca da mina -775,68,-922",
                VillageLogPresenter.reach(2, 4, List.of("chest 1,70,2", "mine entrance -775,68,-922")));
        assertEquals("[ALCANCE] 3 de 3 lugares a pé desde o centro da vila",
                VillageLogPresenter.reach(3, 3, List.of()));
    }

    /** O mesmo ofício esperando pelo mesmo motivo sai uma vez — 2026-10-08. */
    @Test
    void theSameProfessionWaitingForTheSameReasonIsOneLine() {
        long now = 30 * 60_000L;
        List<String> lines = VillageLogPresenter.longWaits(List.of(
                new com.villagecolony.fabric.work.IdleLog.Waiting(
                        "smelter", com.villagecolony.core.coordination.IdleReason.NO_TASK, "", 0),
                new com.villagecolony.fabric.work.IdleLog.Waiting(
                        "surface gathering", com.villagecolony.core.coordination.IdleReason.NO_TASK,
                        "3 able to smelt", 60_000)), now);

        assertEquals(1, lines.size(), lines.toString());
    }

    /** O tempo de cada ofício, com a marca da regra do ócio acima do teto da Regra 51 — ADR-041 #4. */
    @Test
    void showsTheTimeOfEachTradeAndMarksTheIdleRule() {
        java.util.Map<String, java.util.Map<com.villagecolony.fabric.work.WorkTime.State, Integer>> window =
                new java.util.TreeMap<>();
        java.util.EnumMap<com.villagecolony.fabric.work.WorkTime.State, Integer> smelter =
                new java.util.EnumMap<>(com.villagecolony.fabric.work.WorkTime.State.class);
        smelter.put(com.villagecolony.fabric.work.WorkTime.State.WORK, 5);
        smelter.put(com.villagecolony.fabric.work.WorkTime.State.IDLE, 95);
        java.util.EnumMap<com.villagecolony.fabric.work.WorkTime.State, Integer> lumberjack =
                new java.util.EnumMap<>(com.villagecolony.fabric.work.WorkTime.State.class);
        lumberjack.put(com.villagecolony.fabric.work.WorkTime.State.WORK, 60);
        lumberjack.put(com.villagecolony.fabric.work.WorkTime.State.WALK, 30);
        lumberjack.put(com.villagecolony.fabric.work.WorkTime.State.IDLE, 10);
        window.put("SMELTER", smelter);
        window.put("LUMBERJACK", lumberjack);
        window.put("NONE", smelter);

        assertEquals(List.of(
                        "Lenhador: trabalho 60% · caminhada 30% · espera 0% · bloqueio 0% · ócio 10% · encalhe 0%",
                        "Fundidor: trabalho 5% · caminhada 0% · espera 0% · bloqueio 0% · ócio 95% · encalhe 0%"
                                + " — regra do ócio: 95% (teto 30%)"),
                VillageLogPresenter.tradeTime(window));
    }

    @Test
    void anEmptyWindowSaysThereIsNoMeasureYet() {
        assertEquals(List.of("Ainda sem medida de tempo: a primeira janela fecha em até 5 minutos de expediente."),
                VillageLogPresenter.tradeTime(java.util.Map.of()));
    }
}
