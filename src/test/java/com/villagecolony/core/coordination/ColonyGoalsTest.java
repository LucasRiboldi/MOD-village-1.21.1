package com.villagecolony.core.coordination;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.resource.model.ResourceTally;
import com.villagecolony.core.resource.service.ResourceDemand;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.ResourceType;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A Regra 1 de 2026-08-08: colher até os baús encherem.
 *
 * <p>O que estes testes guardam é a equivalência que a regra criou —
 * déficit e espaço livre passaram a ser o mesmo número. Enquanto isso
 * valer, a colônia para de pedir sozinha quando não há mais onde
 * guardar.
 */
class ColonyGoalsTest {

    private static Colony colony() {
        return Colony.create(UUID.randomUUID(), new ColonyPos(0, 64, 0));
    }

    private static ResourceTally owned(ResourceType type, int amount) {
        Map<ResourceType, Integer> counts = new EnumMap<>(ResourceType.class);
        counts.put(type, amount);

        return ResourceTally.of(counts);
    }

    private static ResourceTally owned(
            ResourceType first, int firstAmount, ResourceType second, int secondAmount) {

        Map<ResourceType, Integer> counts = new EnumMap<>(ResourceType.class);
        counts.put(first, firstAmount);
        counts.put(second, secondAmount);

        return ResourceTally.of(counts);
    }

    /**
     * <b>Metade da madeira fica em tora</b> — a regra do autor de
     * 2026-09-05, com o exemplo que ele deu: <i>"20 troncos → converter
     * aproximadamente 10; manter aproximadamente 10"</i>.
     *
     * <p>Dez conversões são quarenta tábuas, e é isso que a meta pede.
     * Antes ela pedia metade da capacidade dos baús — {@code plankRoom}
     * inteiro — e o fabricante moía as vinte.
     */
    @Test
    void onlyTwoThirdsOfTheLogsAreAskedToBecomePlanks() {
        ResourceTally stock = owned(ResourceType.OAK_LOG, 20);

        Map<ResourceType, Integer> goal = ColonyGoals.of(colony(), stock, 0, 1000);

        assertEquals(48, goal.get(ResourceType.OAK_PLANKS), "Regra 340: vinte toras dão só as 48 tábuas da reserva");
    }

    /**
     * E a reserva não escorre ciclo a ciclo.
     *
     * <p>É o defeito que a conta ingênua teria: "metade do que há agora"
     * transforma vinte em dez, depois dez em cinco, e o baú esvazia em
     * degraus. Aqui o estado <b>seguinte</b> ao teste de cima — sete toras
     * e as 52 tábuas que saíram das outras treze — já está em equilíbrio,
     * e a meta para de pedir.
     */
    @Test
    void theReserveDoesNotDrainCycleAfterCycle() {
        ResourceTally after = owned(
                ResourceType.OAK_LOG, 7, ResourceType.OAK_PLANKS, 52);

        Map<ResourceType, Integer> goal = ColonyGoals.of(colony(), after, 0, 1000);

        assertEquals(
                52,
                goal.get(ResourceType.OAK_PLANKS),
                "a meta voltou a pedir tábua, e as sete toras reservadas vão embora");

        assertFalse(
                ResourceDemand.deficit(goal, after).containsKey(ResourceType.OAK_PLANKS),
                "com a meta igual ao estoque nao pode sobrar deficit");
    }

    /**
     * A colônia da sessão de 2026-09-04, com os números dela.
     *
     * <p>1.257 tábuas de cerejeira e 135 toras: a madeira já está muito
     * mais em tábua do que em tora, e nenhuma conversão é pedida. É o
     * caso que o autor viu — o fabricante moendo o estoque inteiro com a
     * colônia afogada em tábua.
     */
    @Test
    void aColonyDrowningInPlanksConvertsNothing() {
        ResourceTally stock = owned(
                ResourceType.CHERRY_LOG, 135, ResourceType.CHERRY_PLANKS, 1257);

        Map<ResourceType, Integer> goal = ColonyGoals.of(colony(), stock, 0, 1000);

        assertFalse(
                ResourceDemand.deficit(goal, stock).containsKey(ResourceType.OAK_PLANKS),
                "a colonia pediu mais tabua com 1257 delas no bau e 135 toras");
    }

    /**
     * A obra usa toda a madeira — A-1, decisão do autor de 2026-10-02:
     * <i>"permitindo que as obras utilizem todos os recursos de todos os baús;
     * a reserva de metade é para outras profissões"</i>.
     *
     * <p>Até 02-10 a obra recebia só as quarenta tábuas que a metade rendia e
     * esperava o resto. Agora as vinte toras viram as oitenta tábuas da obra.
     */
    @Test
    void theWorkDemandUsesAllTheWood() {
        ResourceTally stock = owned(ResourceType.OAK_LOG, 20);

        Map<ResourceType, Integer> goal = ColonyGoals.of(colony(), stock, 0, 0, 400);

        assertEquals(80, goal.get(ResourceType.OAK_PLANKS));
    }

    /** Sem obra, a tora vira tábua só até a reserva da tábua (Regra 340). */
    @Test
    void withoutAWorkOnlyThePlankReserveIsConverted() {
        assertEquals(12, StockRules.logsThatMayBeConverted(20, 0, 0, 0));
    }

    /** A obra converte o que precisa, além da metade — mas não a tora que ela pede bruta (A-1). */
    @Test
    void theWorkConvertsPastTheHalfButKeepsItsRawLogs() {
        assertEquals(15, StockRules.logsThatMayBeConverted(20, 0, 0, 60), "60 tábuas pedem 15 toras");
        assertEquals(4, StockRules.logsThatMayBeConverted(20, 0, 16, 60), "16 toras brutas da obra ficam toras");
        assertEquals(12, StockRules.logsThatMayBeConverted(20, 0, 0, 8), "pedido pequeno: vale a reserva da tábua (Regra 340)");
    }

    /**
     * A meta e o fabricante dizem o mesmo (A-1): se a meta pede tábua além do
     * guardado, o fabricante tem tora para converter. Até 02-10, 14 de 22
     * tarefas fecharam com 0 peça porque a meta não contava a tora bruta da obra.
     */
    @Test
    void theGoalNeverAsksForPlanksTheCrafterWouldRefuse() {
        for (int logs = 0; logs <= 40; logs += 4) {
            for (int raw = 0; raw <= 24; raw += 8) {
                for (int need : new int[] {0, 8, 60, 400}) {
                    WorkDemand work = new WorkDemand(need, ResourceType.COBBLESTONE, 0, 0, 0, 0, 0,
                            Map.of(), Map.of(), raw);
                    int goal = ColonyGoals.of(colony(), owned(ResourceType.OAK_LOG, logs), 0, 1000, 0, work)
                            .get(ResourceType.OAK_PLANKS);

                    if (goal > 0) {
                        assertTrue(StockRules.logsThatMayBeConverted(logs, 0, raw, need) > 0,
                                "a meta pede " + goal + " tábuas e o fabricante recusaria: toras " + logs
                                        + ", brutas da obra " + raw + ", tábuas da obra " + need);
                    }
                }
            }
        }
    }

    /** Sem tora guardada (Regra 340): a tora vira tábua até a reserva da tábua, 48, e o resto fica em tora. */
    @Test
    void logsBecomePlanksOnlyUpToThePlankReserve() {
        assertEquals(12, StockRules.logsToConvert(20, 0), "vinte toras dão as 48 tábuas da reserva com doze");
        assertEquals(0, StockRules.logsToConvert(10, 50), "cinquenta tábuas já passam da reserva");
        assertEquals(0, StockRules.logsToConvert(135, 1257));
        assertEquals(0, StockRules.logsToConvert(0, 0));
    }

    /** Sem obra pedindo, a tábua para na reserva; a obra passa dela. */
    @Test
    void withoutAWorkThePlanksStopAtTheReserve() {
        assertEquals(0, StockRules.logsToConvert(347, 1232), "o estoque do playtest ainda pedia conversão");
        assertEquals(1, StockRules.logsToConvert(400, 46), "falta uma tora até a reserva");
        assertEquals(0, StockRules.logsToConvert(400, 48), "na reserva, nada");
        assertEquals(30, StockRules.logsThatMayBeConverted(400, 12, 0, 132), "a obra passa da reserva");
    }

    @Test
    void keepsTheRawLogsThatTheOpenConstructionStillNeeds() {
        assertEquals(
                0,
                StockRules.logsThatMayBeConverted(
                        3,
                        0,
                        Map.of(ResourceId.vanilla("stripped_oak_log"), 3)),
                "as tres toras da obra nao podem virar tabuas genericas");

        assertEquals(
                1,
                StockRules.logsThatMayBeConverted(
                        4,
                        0,
                        Map.of(ResourceId.vanilla("stripped_oak_log"), 3)),
                "a sobra pode virar tabua sem consumir a reserva da obra");
    }

    /** A meta é o que se tem mais o que ainda cabe. */
    @Test
    void theGoalIsWhatIsStoredPlusWhatFits() {
        ResourceTally stock = owned(ResourceType.OAK_LOG, 20);

        Map<ResourceType, Integer> goal = ColonyGoals.of(colony(), stock, 100);

        assertEquals(120, goal.get(ResourceType.OAK_LOG));
    }

    /**
     * O déficit que sai da meta é exatamente o espaço livre.
     *
     * <p>É a regra inteira em uma linha: a colônia pede o que cabe, nem
     * mais nem menos.
     */
    @Test
    void theDeficitIsTheFreeSpace() {
        ResourceTally stock = owned(ResourceType.OAK_LOG, 20);

        Map<ResourceType, Integer> missing = ResourceDemand.deficit(
                ColonyGoals.of(colony(), stock, 100), stock);

        assertEquals(100, missing.get(ResourceType.OAK_LOG));
    }

    /**
     * Baú cheio não pede mais madeira.
     *
     * <p>É o fim do E1: a meta constante fazia a colônia pedir a cada
     * ciclo enquanto o lenhador não a alcançasse, e a fila crescia mais
     * rápido do que esvaziava.
     *
     * <p><b>Estreitado à madeira em 2026-08-27</b>, quando a pedra ganhou
     * piso. A colônia passou a querer 64 de pedra mesmo de baú cheio, e
     * "não pede nada" deixou de valer no nível da colônia. O que a
     * afirmação sempre quis dizer — a Regra 1, déficit igual a espaço
     * livre — continua inteira, e é da madeira que ela fala.
     *
     * <p>A pedra não é limitada pelo espaço, e nunca foi: o que a obra
     * pedia já ignorava o armazém antes deste ciclo, como a lã, o vidro
     * e o carvão ignoram.
     */
    @Test
    void aFullChestAsksForNoMoreWood() {
        ResourceTally stock = owned(ResourceType.OAK_LOG, 64);

        Map<ResourceType, Integer> goal = ColonyGoals.of(colony(), stock, 0);

        assertFalse(ResourceDemand.deficit(goal, stock).containsKey(ResourceType.OAK_LOG));
    }

    /**
     * Madeira é madeira: o que já está guardado conta pelo grupo.
     *
     * <p>Uma colônia com o baú cheio de abeto e espaço para mais dez não
     * pede sessenta e quatro de carvalho — pede dez.
     */
    @Test
    void anyWoodCountsTowardsTheGoal() {
        ResourceTally spruce = owned(ResourceType.SPRUCE_LOG, 54);

        Map<ResourceType, Integer> missing = ResourceDemand.deficit(
                ColonyGoals.of(colony(), spruce, 10), spruce);

        assertEquals(10, missing.get(ResourceType.OAK_LOG));
    }

    /**
    /**
     * A pedra tem piso, e ele vale mesmo sem obra — decisão do autor,
     * 2026-08-27.
     *
     * <p><b>Isto era o contrário até hoje</b>, e o teste anterior se
     * chamava {@code thereIsNoStoneGoalWhileNobodyMines}. O motivo dele
     * era real e envelheceu: <i>"ninguém minera no MVP, e
     * ColonyCycle.typeFor manda todo recurso NATURAL para coleta — a
     * meta de pedra virava tarefa que só o lenhador podia pegar, e ele
     * derrubava árvore para atendê-la"</i>. Hoje {@code typeFor} decide
     * pela produção declarada: {@code MINED} vira {@code COLLECT_STONE},
     * e quem a pega é o mineiro.
     *
     * <p><b>O que a mudança custou de verdade</b>, medido na sessão das
     * 21:06: dezenove ciclos, dois mineiros capazes, e uma linha só —
     * <i>"no miner work: no task open for it"</i>. A pedra só era meta
     * com obra aberta, a obra dependia de uma varredura que consumiu a
     * sessão inteira, e o mineiro não trabalhou nenhuma vez.
     */
    @Test
    void stoneIsAGoalEvenWithNoWorkOpen() {
        Map<ResourceType, Integer> goal = ColonyGoals.of(
                colony(), ResourceTally.empty(), 64);

        assertEquals(ColonyGoals.STONE_FLOOR, goal.get(ResourceType.COBBLESTONE));
    }

    @Test
    void coalAndIronAreMaintainedWithoutConstructionDemand() {
        Map<ResourceType, Integer> goal = ColonyGoals.of(
                colony(), ResourceTally.empty(), 64);

        assertEquals(64, goal.get(ResourceType.COAL));
        assertEquals(64, goal.get(ResourceType.RAW_IRON));
    }

    @Test
    void mineralTasksStopWhenTheirReservesAreFull() {
        ResourceTally stock = owned(
                ResourceType.COAL, ColonyGoals.MINERAL_FLOOR,
                ResourceType.RAW_IRON, ColonyGoals.MINERAL_FLOOR);

        Map<ResourceType, Integer> missing = ResourceDemand.deficit(
                ColonyGoals.of(colony(), stock, 64), stock);

        assertFalse(missing.containsKey(ResourceType.COAL));
        assertFalse(missing.containsKey(ResourceType.RAW_IRON));
    }

    /**
     * O piso é meta, e não fome sem fim.
     *
     * <p>A objeção que o texto antigo levantava continua de pé —
     * <i>"ninguém quer um baú cheio de pedregulho por gosto"</i> — e é
     * ela que o teto responde: alcançado o piso, o déficit é zero e
     * nenhuma tarefa nova abre.
     */
    @Test
    void aColonyWithItsStoneStopsAsking() {
        ResourceTally stock = owned(ResourceType.COBBLESTONE, ColonyGoals.STONE_FLOOR);

        Map<ResourceType, Integer> missing = ResourceDemand.deficit(
                ColonyGoals.of(colony(), stock, 64), stock);

        assertFalse(missing.containsKey(ResourceType.COBBLESTONE));
    }

    /**
     * A obra manda quando pede mais que o piso.
     *
     * <p>Substitui em vez de somar, pelo mesmo motivo da tábua: somar
     * faria a colônia guardar uma pilha <em>além</em> da casa, e o baú
     * cheio é o que faz o trabalhador parar.
     */
    @Test
    void theWorkWinsWhenItAsksForMoreThanTheFloor() {
        Map<ResourceType, Integer> goal = ColonyGoals.of(
                colony(), ResourceTally.empty(), 64, 0, 0,
                ResourceType.COBBLESTONE, ColonyGoals.STONE_FLOOR + 56, 0);

        assertEquals(ColonyGoals.STONE_FLOOR + 56, goal.get(ResourceType.COBBLESTONE));
    }

    /**
     * Obra pequena não abaixa o piso.
     *
     * <p>Uma casa que ainda pede duas pedras não é motivo para a colônia
     * esvaziar o estoque que ela mantém para a casa seguinte.
     */
    @Test
    void aSmallWorkDoesNotLowerTheFloor() {
        Map<ResourceType, Integer> goal = ColonyGoals.of(
                colony(), ResourceTally.empty(), 64, 0, 0,
                ResourceType.COBBLESTONE, 2, 0);

        assertEquals(ColonyGoals.STONE_FLOOR, goal.get(ResourceType.COBBLESTONE));
    }

    /**
     * O piso é da pedra <b>desta</b> vila.
     *
     * <p>O deserto constrói de arenito, e um piso de pedregulho ali
     * encheria o baú do material errado enquanto a casa continuava
     * parada por falta do certo.
     */
    @Test
    void theFloorIsForTheStoneThisVillageBuildsWith() {
        Map<ResourceType, Integer> goal = ColonyGoals.of(
                colony(), ResourceTally.empty(), 64, 0, 0,
                ResourceType.SANDSTONE, 0, 0);

        assertEquals(ColonyGoals.STONE_FLOOR, goal.get(ResourceType.SANDSTONE));
        assertFalse(goal.containsKey(ResourceType.COBBLESTONE));
    }

    /** Espaço negativo é erro de quem mediu, e não meta a menos. */
    @Test
    void negativeRoomIsRefused() {
        assertThrows(
                IllegalArgumentException.class,
                () -> ColonyGoals.of(colony(), ResourceTally.empty(), -1));
    }

    // ----------------------------------------------------------------
    // A Regra 5, de 2026-08-13: quanto fabricar.
    //
    // A conta da Regra 1 não serve. Um tronco vira quatro tábuas, então
    // fabricar aumenta o volume guardado: "fabricar até encher"
    // transformaria toda a madeira da colônia em tábua e pararia a
    // coleta junto, porque é o baú cheio que faz o lenhador parar.
    // ----------------------------------------------------------------

    /**
     * A meta de tábua é metade do que os baús comportam, <b>até onde a
     * reserva de tora deixa</b>.
     *
     * <p>O tronco no estoque é o que abre a meta: sem material não se
     * pede fabricação. Ver {@link #withoutLogsThereIsNoPlankGoal}.
     *
     * <p><b>Eram 100 até 2026-09-05</b> — metade dos duzentos que cabem.
     * Oito toras não fazem cem tábuas, e a meta pedia assim mesmo: quem
     * respondia era o fabricante, moendo as oito e parando em trinta e
     * duas. Agora o teto é a reserva da tábua (Regra 340).
     */
    @Test
    void thePlankGoalIsCappedByTheLogReserve() {
        Map<ResourceType, Integer> goal = ColonyGoals.of(
                colony(), owned(ResourceType.OAK_LOG, 20), 0, 200);

        assertEquals(48, goal.get(ResourceType.OAK_PLANKS), "Regra 340: a reserva da tábua");
    }

    /**
     * A capacidade conta o que já está guardado.
     *
     * <p>Sem isso a meta subiria a cada peça feita: o espaço livre cai
     * quando a tábua entra, e uma meta que só olhasse o espaço livre
     * mandaria fabricar cada vez menos sem nunca se dar por satisfeita.
     */
    @Test
    void whatIsAlreadyStoredCountsTowardTheCapacity() {
        Map<ResourceType, Integer> counts = new EnumMap<>(ResourceType.class);
        counts.put(ResourceType.BIRCH_PLANKS, 60);
        counts.put(ResourceType.OAK_LOG, 8);

        ResourceTally stock = ResourceTally.of(counts);

        Map<ResourceType, Integer> goal = ColonyGoals.of(colony(), stock, 0, 140);

        // Sessenta tábuas valem quinze toras, e há oito: a madeira desta
        // colônia já está mais em tábua do que em tora, e a reserva não
        // libera nenhuma conversão. A meta fica no que ela tem.
        assertEquals(60, goal.get(ResourceType.OAK_PLANKS));

        assertFalse(
                ResourceDemand.deficit(goal, stock).containsKey(ResourceType.OAK_PLANKS),
                "a meta subiu acima do estoque, e ela nao pode subir a cada peca feita");
    }

    /**
     * Na metade, a colônia para de pedir.
     *
     * <p>É o ponto fixo da regra, e o que impede o E1 de voltar por esta
     * porta: cada peça feita sobe o guardado e desce o que cabe, até os
     * dois se encontrarem.
     */
    @Test
    void atHalfTheColonyStopsAsking() {
        Map<ResourceType, Integer> counts = new EnumMap<>(ResourceType.class);
        counts.put(ResourceType.OAK_PLANKS, 100);
        counts.put(ResourceType.OAK_LOG, 8);

        ResourceTally stock = ResourceTally.of(counts);

        Map<ResourceType, Integer> missing = ResourceDemand.deficit(
                ColonyGoals.of(colony(), stock, 0, 100), stock);

        assertFalse(missing.containsKey(ResourceType.OAK_PLANKS));
    }

    /** Tábua de qualquer espécie satisfaz a meta. */
    @Test
    void anyPlankSatisfiesTheGoal() {
        Map<ResourceType, Integer> counts = new EnumMap<>(ResourceType.class);
        counts.put(ResourceType.JUNGLE_PLANKS, 100);
        counts.put(ResourceType.OAK_LOG, 8);

        ResourceTally jungle = ResourceTally.of(counts);

        Map<ResourceType, Integer> missing = ResourceDemand.deficit(
                ColonyGoals.of(colony(), jungle, 0, 100), jungle);

        assertFalse(missing.containsKey(ResourceType.OAK_PLANKS));
    }

    /** Sem baú, nenhuma meta de tábua. */
    @Test
    void withoutChestsThereIsNoPlankGoal() {
        Map<ResourceType, Integer> missing = ResourceDemand.deficit(
                ColonyGoals.of(colony(), ResourceTally.empty(), 0, 0),
                ResourceTally.empty());

        assertFalse(missing.containsKey(ResourceType.OAK_PLANKS));
    }

    /** Espaço de tábua negativo é erro de quem mediu. */
    @Test
    void negativePlankRoomIsRefused() {
        assertThrows(
                IllegalArgumentException.class,
                () -> ColonyGoals.of(colony(), ResourceTally.empty(), 0, -1));
    }

    /**
     * Sem tronco, não se pede tábua.
     *
     * <p>Não se pede o que não há com que fazer. Sem esta regra, uma
     * colônia sem madeira abriria tarefa de fabricação a cada ciclo para
     * o fabricante encerrá-la no tick seguinte — o E1 voltando por outra
     * porta.
     */
    @Test
    void withoutLogsThereIsNoPlankGoal() {
        Map<ResourceType, Integer> missing = ResourceDemand.deficit(
                ColonyGoals.of(colony(), ResourceTally.empty(), 100, 200),
                ResourceTally.empty());

        assertFalse(missing.containsKey(ResourceType.OAK_PLANKS));
    }

    /**
     * Com tronco no baú, a meta de tábua abre.
     *
     * <p>A afirmação é a mesma de sempre e é o par de
     * {@link #withoutLogsThereIsNoPlankGoal}: o que muda com a reserva de
     * 2026-09-05 é o tamanho do pedido, e não o fato de haver um.
     */
    @Test
    void withLogsThePlankGoalOpens() {
        ResourceTally stock = owned(ResourceType.OAK_LOG, 8);

        Map<ResourceType, Integer> missing = ResourceDemand.deficit(
                ColonyGoals.of(colony(), stock, 0, 200), stock);

        assertEquals(32, missing.get(ResourceType.OAK_PLANKS), "oito toras dão 32 tábuas, abaixo da reserva (Regra 340)");
    }

    // --- a segunda metade da Regra 5: a obra manda ---

    /**
     * A obra pede 33 tábuas com 4 guardadas: as 8 toras que faltam viram tábua,
     * além da metade — A-1, decisão do autor de 2026-10-02 (antes a obra ficava
     * presa à reserva e recebia 20).
     */
    @Test
    void theWorkDemandIsNoLongerCappedByTheReserve() {
        Map<ResourceType, Integer> counts = new EnumMap<>(ResourceType.class);
        counts.put(ResourceType.OAK_LOG, 10);
        counts.put(ResourceType.OAK_PLANKS, 4);

        Map<ResourceType, Integer> goal =
                ColonyGoals.of(colony(), ResourceTally.of(counts), 0, 100, 33);

        assertEquals(33, goal.get(ResourceType.OAK_PLANKS));
    }

    /** Sem obra, vale a reserva da tábua (Regra 340). */
    @Test
    void withoutWorkTheReserveStillRules() {
        Map<ResourceType, Integer> counts = new EnumMap<>(ResourceType.class);
        counts.put(ResourceType.OAK_LOG, 10);
        counts.put(ResourceType.OAK_PLANKS, 4);

        Map<ResourceType, Integer> goal =
                ColonyGoals.of(colony(), ResourceTally.of(counts), 0, 100, 0);

        assertEquals(44, goal.get(ResourceType.OAK_PLANKS), "dez toras e quatro tábuas dão 44, abaixo da reserva de 48");
    }

    /**
     * Sem tronco, nem a obra levanta a meta.
     *
     * <p>Pedir tábua sem madeira com que fazê-la abriria uma tarefa por
     * ciclo para o fabricante encerrá-la no tick seguinte — o E1 por
     * outra porta. A obra espera em WAITING_RESOURCES, e quem destrava é
     * a meta de madeira.
     */
    @Test
    void withoutLogsEvenTheWorkWaits() {
        Map<ResourceType, Integer> counts = new EnumMap<>(ResourceType.class);
        counts.put(ResourceType.OAK_PLANKS, 4);

        Map<ResourceType, Integer> goal =
                ColonyGoals.of(colony(), ResourceTally.of(counts), 0, 100, 33);

        assertEquals(4, goal.get(ResourceType.OAK_PLANKS));
    }

    /**
     * O vidro da obra vira meta, e a areia dele junto — 2026-08-20.
     *
     * <p>O elo que faltava na cadeia. Antes desta linha o vidro nunca era
     * meta: a colônia tinha um fundidor que sabia fundir e nunca recebia
     * tarefa, e a areia não tinha para quem ser colhida.
     */
    @Test
    void theGlassTheWorkWantsAsksForSandToo() {
        Map<ResourceType, Integer> goal = withGlassDemand(
                ResourceTally.of(new EnumMap<>(ResourceType.class)), 6);

        assertEquals(6, goal.get(ResourceType.GLASS));
        assertEquals(6, goal.get(ResourceType.SAND));
    }

    /**
     * A areia que se pede é a que falta, e não a que a janela custa.
     *
     * <p>Pedir areia pelo tamanho da obra ignoraria o vidro já fundido, e
     * a colônia continuaria raspando a praia com o baú cheio de vidro.
     */
    @Test
    void theSandGoalDiscountsTheGlassAlreadyMade() {
        Map<ResourceType, Integer> goal = withGlassDemand(owned(ResourceType.GLASS, 4), 6);

        assertEquals(6, goal.get(ResourceType.GLASS));
        assertEquals(2, goal.get(ResourceType.SAND));
    }

    /** Fundido o bastante, a areia sai da lista sozinha. */
    @Test
    void theSandGoalDriesUpWhenTheGlassIsThere() {
        Map<ResourceType, Integer> goal = withGlassDemand(owned(ResourceType.GLASS, 6), 6);

        assertFalse(goal.containsKey(ResourceType.SAND));
        assertEquals(6, goal.get(ResourceType.GLASS));
    }

    /**
     * Sem janela na obra, nem vidro nem areia entram.
     *
     * <p>A cabana de deserto não tem janela, e uma meta de areia ali
     * mandaria o mineiro raspar a duna por nada.
     */
    @Test
    void aWorkWithoutWindowsAsksForNeither() {
        Map<ResourceType, Integer> goal = withGlassDemand(
                ResourceTally.of(new EnumMap<>(ResourceType.class)), 0);

        // Sem janela na obra, o vidro é só o adiantamento do fundidor — ADR-038 P2a.
        assertEquals(Math.min(AdvanceStock.BATCH, BlockReserve.reserveOf(ResourceType.GLASS)),
                goal.get(ResourceType.GLASS));
        assertFalse(goal.containsKey(ResourceType.SAND));
    }

    /** A areia é meta de coleta, e o vidro é de fundição. */
    @Test
    void theSandIsStillMissingWhileNoOneBroughtIt() {
        ResourceTally stock = owned(ResourceType.SAND, 2);

        Map<ResourceType, Integer> missing = ResourceDemand.deficit(
                withGlassDemand(stock, 6), stock);

        assertEquals(4, missing.get(ResourceType.SAND));
    }

    private static Map<ResourceType, Integer> withGlassDemand(
            ResourceTally stock, int glassForWork) {

        return ColonyGoals.of(
                colony(), stock, 0, 0, 0,
                ResourceType.COBBLESTONE, 0, 0, glassForWork);
    }

    /**
     * O carvão da tocha vira meta — 2026-08-21.
     *
     * <p>Direto, e sem o passo do meio que o vidro tem: entre a mina e a
     * tocha não há fornalha. O mineiro traz o carvão pronto.
     */
    @Test
    void theCoalTheTorchesCostBecomesAGoal() {
        Map<ResourceType, Integer> goal = ColonyGoals.of(
                colony(),
                ResourceTally.of(new EnumMap<>(ResourceType.class)),
                0,
                0,
                new WorkDemand(0, ResourceType.COBBLESTONE, 0, 0, 0, 2, 0, Map.of()));

        assertEquals(ColonyGoals.MINERAL_FLOOR + 2, goal.get(ResourceType.COAL));
        assertFalse(goal.containsKey(ResourceType.SAND));
    }

    /**
     * O lampião pede lingote, e o lingote pede minério — 2026-08-21.
     *
     * <p>Duas metas, como o vidro: o lingote é da fornalha e o cru é da
     * mina. Sem as duas o fundidor sabia fundir ferro e nenhuma tarefa
     * lhe chegava.
     */
    @Test
    void theLanternAsksForTheIngotAndForTheOre() {
        Map<ResourceType, Integer> goal = ColonyGoals.of(
                colony(),
                ResourceTally.of(new EnumMap<>(ResourceType.class)),
                0,
                0,
                new WorkDemand(0, ResourceType.COBBLESTONE, 0, 0, 0, 0, 2, Map.of()));

        assertEquals(2, goal.get(ResourceType.IRON_INGOT));
        assertEquals(ColonyGoals.MINERAL_FLOOR + 2, goal.get(ResourceType.RAW_IRON));
    }

    /** O piso de minério continua mesmo quando a obra já tem seus lingotes. */
    @Test
    void theOreGoalDriesUpWhenTheIngotsAreThere() {
        Map<ResourceType, Integer> goal = ColonyGoals.of(
                colony(),
                owned(ResourceType.IRON_INGOT, 2),
                0,
                0,
                new WorkDemand(0, ResourceType.COBBLESTONE, 0, 0, 0, 0, 2, Map.of()));

        assertEquals(2, goal.get(ResourceType.IRON_INGOT));
        assertEquals(ColonyGoals.MINERAL_FLOOR, goal.get(ResourceType.RAW_IRON));
    }

    /** Sem tocha, permanece apenas a reserva mineral da colônia. */
    @Test
    void aWorkWithoutTorchesAsksForNoCoal() {
        Map<ResourceType, Integer> goal = ColonyGoals.of(
                colony(),
                ResourceTally.of(new EnumMap<>(ResourceType.class)),
                0,
                0,
                WorkDemand.none());

        assertEquals(ColonyGoals.MINERAL_FLOOR, goal.get(ResourceType.COAL));
    }

    /**
     * Demanda negativa não passa, e agora com o nome do material.
     *
     * <p>Nove parâmetros posicionais, quatro do mesmo tipo, era a
     * assinatura onde trocar dois de lugar não dá erro de compilação. O
     * {@link WorkDemand} deu nome a cada um e juntou a validação.
     */
    @Test
    void aNegativeDemandIsRefusedByName() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new WorkDemand(0, ResourceType.COBBLESTONE, 0, 0, -1, 0, 0, Map.of()));

        assertThrows(
                IllegalArgumentException.class,
                () -> new WorkDemand(0, ResourceType.COBBLESTONE, 0, 0, 0, -1, 0, Map.of()));
    }

    @Test
    void aNegativeWorkDemandIsRefused() {
        assertThrows(IllegalArgumentException.class,
                () -> ColonyGoals.of(colony(), ResourceTally.of(new EnumMap<>(ResourceType.class)), 0, 0, -1));
    }

    /**
     * O que a obra pede e sai de fornalha vira meta — 2026-08-22.
     *
     * <p>É o elo que faltava para a vila de deserto: a casa do catálogo
     * é feita de arenito <b>liso</b>, a colônia só sabia cavar o cru, e a
     * obra ficava em {@code WAITING_RESOURCES} com o baú cheio de
     * arenito. Visto em jogo sete vezes numa sessão.
     *
     * <p>Genérico de propósito: o que entra é todo material da obra cuja
     * produção declarada é {@code SMELTED}, e não uma lista de nomes.
     */
    @Test
    void whatTheWorkNeedsFromTheFurnaceBecomesAGoal() {
        Map<ResourceType, Integer> goal = ColonyGoals.of(
                colony(),
                ResourceTally.empty(),
                0,
                0,
                new WorkDemand(
                        0, ResourceType.SANDSTONE, 93, 0, 0, 0, 0,
                        Map.of(ResourceType.SMOOTH_SANDSTONE, 160)));

        assertEquals(160, goal.get(ResourceType.SMOOTH_SANDSTONE));

        // E o cru continua vindo da meta de pedra: é dele que o mineiro
        // tira o que a fornalha vai assar.
        assertEquals(93, goal.get(ResourceType.SANDSTONE));
    }

    /**
     * Sem obra pedindo, a fornalha mantém <b>um pouco de cada</b> —
     * 2026-09-19.
     *
     * <p><b>Esta afirmação era o contrário até hoje</b>, e a mudança é
     * decisão do autor: <i>"o fundidor deve assar um pouco de cada para
     * ter todos tipos de blocos, e focar em um quando solicitado pela
     * obra"</i>.
     *
     * <p>O nome antigo era {@code nothingToSmeltOpensNoGoal} e ele
     * protegia o desenho velho — meta de fornalha só nascia de obra
     * aberta. O custo disso apareceu em 17:15: sem obra, o fundidor não
     * assava nada, e a primeira casa a pedir arenito liso esperava a
     * fornalha começar do zero.
     *
     * <p>O piso é pequeno de propósito — {@link ColonyGoals#SMELTED_FLOOR}
     * —, e a obra passa por cima dele quando pede mais.
     */
    @Test
    void theFurnaceKeepsALittleOfEachWithoutAnyWork() {
        Map<ResourceType, Integer> goal = ColonyGoals.of(
                colony(),
                ResourceTally.empty(),
                0,
                0,
                new WorkDemand(
                        0, ResourceType.COBBLESTONE, 0, 0, 0, 0, 0,
                        Map.of(ResourceType.SMOOTH_SANDSTONE, 0)));

        // <b>Contra um número, e não contra a própria constante</b> — a
        // mutação cobrou isto: comparar com {@code SMELTED_FLOOR} fazia a
        // afirmação passar com o piso em ZERO, porque os dois lados se
        // moviam juntos. Um teste assim não mede nada.
        //
        // <b>Pedra lisa, e não arenito liso</b> — 2026-09-30: o piso só
        // vale com cadeia, e esta vila é de pedregulho (pedregulho →
        // pedra → pedra lisa). O arenito liso não tem cru aqui.
        assertTrue(
                goal.getOrDefault(ResourceType.SMOOTH_STONE, 0) > 0,
                "sem obra a fornalha parou de manter estoque — a casa seguinte espera"
                        + " ela comecar do zero");

        assertEquals(
                ColonyGoals.SMELTED_FLOOR,
                goal.get(ResourceType.SMOOTH_STONE),
                "o piso deixou de ser o que a constante diz");

        assertFalse(goal.containsKey(ResourceType.SMOOTH_SANDSTONE),
                "piso de arenito liso numa vila sem arenito: tarefa sem cru possivel");

        // E o foco continua sendo da obra: quando ela pede mais, manda.
        Map<ResourceType, Integer> asked = ColonyGoals.of(
                colony(),
                ResourceTally.empty(),
                0,
                0,
                new WorkDemand(
                        0, ResourceType.COBBLESTONE, 0, 0, 0, 0, 0,
                        Map.of(ResourceType.SMOOTH_SANDSTONE, 60)));

        assertEquals(
                60,
                asked.get(ResourceType.SMOOTH_SANDSTONE),
                "a obra pediu 60 e o piso ganhou dela — o foco deixou de ser da obra");
    }

    /** Um resto de arenito não abre a reserva de arenito liso: ele acaba na primeira fornada e o fundidor fica preso à ordem. */
    @Test
    void aCrumbOfRawDoesNotOpenTheFurnaceReserve() {
        Map<ResourceType, Integer> crumb = ColonyGoals.of(
                colony(), owned(ResourceType.SANDSTONE, ColonyGoals.SMELTED_FLOOR / 2 - 1), 0, 0, WorkDemand.none());
        Map<ResourceType, Integer> batch = ColonyGoals.of(
                colony(), owned(ResourceType.SANDSTONE, ColonyGoals.SMELTED_FLOOR / 2), 0, 0, WorkDemand.none());

        assertFalse(crumb.containsKey(ResourceType.SMOOTH_SANDSTONE), "Regra 675: um resto de arenito abriu uma reserva de 16");
        assertEquals(ColonyGoals.SMELTED_FLOOR, batch.get(ResourceType.SMOOTH_SANDSTONE));
    }

    // --- valores exatos da meta, 2026-09-25 (sobreviventes do PIT) ---

    /** Regra 783: na vila de arenito a meta do liso é 128, sem obra nenhuma aberta. */
    @Test
    void theDesertAsksForAReserveOfSmoothSandstone() {
        WorkDemand desert = new WorkDemand(0, ResourceType.SANDSTONE, 0, 0, 0, 0, 0, Map.of(), Map.of());

        assertEquals(128, goalFor(desert).get(ResourceType.SMOOTH_SANDSTONE));
        assertFalse(goalFor(work(0, 0, Map.of(), Map.of())).containsKey(ResourceType.SMOOTH_SANDSTONE));
    }

    private static WorkDemand work(int wool, int iron,
            Map<ResourceType, Integer> smelted, Map<ResourceType, Integer> gathered) {
        return new WorkDemand(0, ResourceType.COBBLESTONE, 0, wool, 0, 0, iron, smelted, gathered);
    }

    private static Map<ResourceType, Integer> goalFor(WorkDemand work) {
        return ColonyGoals.of(colony(), owned(ResourceType.OAK_LOG, 100), 0, 0, work);
    }

    /**
     * Sem obra, a tábua pedida é a metade do que cabe mais o que já há:
     * nenhuma tábua e espaço para 40 pedem 20, com tora de sobra.
     */
    @Test
    void withoutWorkThePlankGoalIsHalfOfTheRoom() {
        Map<ResourceType, Integer> goal = ColonyGoals.of(
                colony(), owned(ResourceType.OAK_LOG, 100), 0, 40, WorkDemand.none());

        assertEquals(20, goal.get(ResourceType.OAK_PLANKS), "a metade do espaço, abaixo da reserva da tábua");
    }

    /** Lã só vira meta quando alguma casa está sem cama. */
    @Test
    void woolIsAGoalOnlyWhenABedIsMissing() {
        assertFalse(goalFor(work(0, 0, Map.of(), Map.of())).containsKey(ResourceType.WHITE_WOOL));
        assertEquals(3, goalFor(work(3, 0, Map.of(), Map.of())).get(ResourceType.WHITE_WOOL));
    }

    /** Sem lampião na obra, o lingote não é meta — só o minério de piso. */
    @Test
    void ironIngotsAreAGoalOnlyWhenTheWorkAsksForThem() {
        Map<ResourceType, Integer> goal = goalFor(work(0, 0, Map.of(), Map.of()));

        assertFalse(goal.containsKey(ResourceType.IRON_INGOT));
        assertEquals(ColonyGoals.MINERAL_FLOOR, goal.get(ResourceType.RAW_IRON));
    }

    /** A obra pede calcita exata; pedregulho no baú não a substitui. */
    @Test
    void constructionCalciteCreatesItsOwnMiningGoal() {
        Map<ResourceType, Integer> goal = ColonyGoals.of(
                colony(),
                owned(ResourceType.COBBLESTONE, 64),
                0,
                0,
                new WorkDemand(
                        0,
                        ResourceType.COBBLESTONE,
                        0,
                        0,
                        0,
                        0,
                        0,
                        Map.of(),
                        Map.of(),
                        Map.of(ResourceType.CALCITE, 7),
                        0));

        assertEquals(7, goal.get(ResourceType.CALCITE));
    }

    /**
     * O que a obra pede de fornalha fora do catálogo entra pela lista da
     * obra — o vidro fica de fora do catálogo de propósito. Pedido zero
     * não vira meta.
     */
    @Test
    void aSmeltedMaterialOutsideTheCatalogueComesFromTheWork() {
        assertEquals(5, goalFor(work(0, 0, Map.of(ResourceType.GLASS, 5), Map.of()))
                .get(ResourceType.GLASS));
        // Sem pedido, o adiantamento do fundidor, cinco — ADR-038 P2a.
        AdvanceStock.clearAll();
        assertEquals(Math.min(AdvanceStock.BATCH, BlockReserve.reserveOf(ResourceType.GLASS)),
                goalFor(work(0, 0, Map.of(ResourceType.GLASS, 0), Map.of())).get(ResourceType.GLASS),
                "Regra 340: o adiantamento para na reserva do vidro");
    }

    /** Obra pequena não abaixa o piso do que o catálogo da fornalha já pede. */
    @Test
    void aSmallAskDoesNotLowerTheFurnaceFloor() {
        Map<ResourceType, Integer> goal =
                goalFor(work(0, 0, Map.of(ResourceType.SMOOTH_STONE, 3), Map.of()));

        assertEquals(ColonyGoals.SMELTED_FLOOR, goal.get(ResourceType.SMOOTH_STONE));
    }

    /**
     * Piso de fundido só com cadeia — 2026-09-30. Terracota sem argila
     * não tem piso; com argila no baú, tem. A obra pede sempre.
     */
    @Test
    void theFurnaceFloorNeedsARawMaterialChain() {
        Map<ResourceType, Integer> noClay = goalFor(work(0, 0, Map.of(), Map.of()));

        assertFalse(noClay.containsKey(ResourceType.TERRACOTTA));
        assertFalse(noClay.containsKey(ResourceType.BRICK));

        Map<ResourceType, Integer> withClay = ColonyGoals.of(
                colony(), owned(ResourceType.CLAY, 10), 0, 0, work(0, 0, Map.of(), Map.of()));

        assertEquals(ColonyGoals.SMELTED_FLOOR, withClay.get(ResourceType.TERRACOTTA));

        Map<ResourceType, Integer> asked =
                goalFor(work(0, 0, Map.of(ResourceType.TERRACOTTA, 5), Map.of()));

        assertEquals(5, asked.get(ResourceType.TERRACOTTA));
    }

    /** O que se colhe no chão entra na meta pelo que a obra pede. */
    @Test
    void surfaceGatheredMaterialComesFromTheWork() {
        assertEquals(7, goalFor(work(0, 0, Map.of(), Map.of(ResourceType.SAND, 7)))
                .get(ResourceType.SAND));
        assertFalse(goalFor(work(0, 0, Map.of(), Map.of(ResourceType.SAND, 0)))
                .containsKey(ResourceType.SAND), "pedido zero não vira meta");
    }

    // --- a Regra 1 da pedra, 2026-09-25 (decisão do autor) ---
    //
    // "Galerias novas sem parar": sem obra pedindo, o mineiro continua
    // cavando enquanto os baús dele tiverem espaço — a mesma forma da
    // madeira, em que a meta é o guardado mais o que ainda cabe.

    /** Com espaço no baú do mineiro, a meta de pedra é o guardado mais o espaço. */
    @Test
    void roomInTheMinersChestsKeepsTheMinerDigging() {
        Map<ResourceType, Integer> goal = ColonyGoals.of(
                colony(), owned(ResourceType.COBBLESTONE, 100), 0, 0, 500, WorkDemand.none());

        assertEquals(600, goal.get(ResourceType.COBBLESTONE));
    }

    /** Sem espaço, a meta de pedra é a de antes: o piso, ou o que a obra pede. */
    @Test
    void withNoRoomTheStoneGoalIsTheFloor() {
        Map<ResourceType, Integer> goal = ColonyGoals.of(
                colony(), owned(ResourceType.COBBLESTONE, 100), 0, 0, 0, WorkDemand.none());

        assertEquals(ColonyGoals.STONE_FLOOR, goal.get(ResourceType.COBBLESTONE));
    }
}
