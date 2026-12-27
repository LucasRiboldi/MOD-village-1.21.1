package com.villagecolony.core.worker.service;

import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfessionAssignerTest {

    private static final UUID COLONY = UUID.randomUUID();
    private static final UUID OTHER_COLONY = UUID.randomUUID();

    private WorkerService workers;

    @BeforeEach
    void setUp() {
        workers = new WorkerService();
    }

    private void addWorkers(UUID colonyId, int count) {
        for (int i = 0; i < count; i++) {
            workers.register(UUID.randomUUID(), colonyId);
        }
    }

    /** Todo mundo apto: o caso de uma vila só de adultos. */
    private Set<UUID> everyone() {
        Set<UUID> ids = new HashSet<>();

        for (Worker worker : workers.all()) {
            ids.add(worker.villagerId());
        }

        return ids;
    }

    /** A fundação vem primeiro; a primeira função de crescimento vem depois. */
    @Test
    void theFirstWorkersCoverFoundationBeforeGrowth() {
        int professions = ProfessionAssigner.FOUNDATION_ORDER.size() + 1;

        addWorkers(COLONY, professions);

        assertEquals(
                professions, ProfessionAssigner.assignMissing(workers, COLONY, everyone()));

        Set<ProfessionType> assigned = EnumSet.noneOf(ProfessionType.class);

        for (Worker worker : workers.ofColony(COLONY)) {
            assigned.add(worker.profession().orElseThrow());
        }

        Set<ProfessionType> expected = EnumSet.copyOf(ProfessionAssigner.FOUNDATION_ORDER);
        // Depois da fundação (que tem o carpinteiro desde 2026-09-30), a
        // primeira vaga de crescimento ainda vazia é o fazendeiro; com oito
        // adultos o Zelador vem antes do pastor (Regra 439).
        expected.add(ProfessionType.FARMER);
        expected.remove(ProfessionType.SHEPHERD);
        expected.add(ProfessionType.GROUNDSKEEPER);

        assertEquals(expected, assigned);
    }

    /**
     * O defeito que a recontagem por atribuição evita: sem ela, um lote
     * inteiro veria a mesma contagem e viraria quatro lenhadores.
     */
    @Test
    void aBatchIsNotAllTheSameProfession() {
        addWorkers(COLONY, 4);

        ProfessionAssigner.assignMissing(workers, COLONY, everyone());

        long lumberjacks = workers.ofColony(COLONY).stream()
                .filter(w -> w.profession().orElseThrow() == ProfessionType.LUMBERJACK)
                .count();

        assertEquals(1, lumberjacks);
    }

    /** Sem madeira nem material, um construtor não teria o que fazer. */
    @Test
    void theFirstWorkerIsAMiner() {
        addWorkers(COLONY, 1);

        ProfessionAssigner.assignMissing(workers, COLONY, everyone());

        assertEquals(
                ProfessionType.MINER,
                workers.ofColony(COLONY).get(0).profession().orElseThrow());
    }

    /**
     * Cobertas as seis vagas fundacionais, o restante segue o crescimento normal.
     *
     * <p>Decisão do autor em 2026-08-13: a vila começa com dois
     * trabalhadores de cada tipo. Antes a vaga era ilimitada, e a vila de
     * quarenta e três aldeões do autor acabou com seis lenhadores
     * disputando tarefa a cada ciclo.
     */
    @Test
    void workersWithoutAQuotaRemainUnassigned() {
        addWorkers(COLONY, 15);

        int assigned = ProfessionAssigner.assignMissing(workers, COLONY, everyone(), 15);

        // As oito da primeira leva e o Zelador (Regra 330).
        assertEquals(9, assigned);
        assertTrue(ProfessionAssigner.vacancy(workers.ofColony(COLONY), 15).isEmpty());
    }

    /**
     * Regra 439: o Zelador é da primeira leva — com oito adultos ele vem antes do pastor, que fica com o nono; sem atraso a
     * vila não tem dois.
     */
    @Test
    void theEighthAdultBecomesTheOnlyGroundskeeper() {
        addWorkers(COLONY, 8);
        ProfessionAssigner.assignMissing(workers, COLONY, everyone(), 8);

        assertEquals(1, workers.ofColony(COLONY).stream()
                .filter(worker -> worker.profession().filter(ProfessionType.GROUNDSKEEPER::equals).isPresent()).count(),
                "Regra 439: com oito adultos a vila não tem Zelador");
        assertTrue(workers.ofColony(COLONY).stream()
                .noneMatch(worker -> worker.profession().filter(ProfessionType.SHEPHERD::equals).isPresent()),
                "Regra 439: o pastor veio antes do Zelador");

        addWorkers(COLONY, 1);
        ProfessionAssigner.assignMissing(workers, COLONY, everyone(), 9);

        assertTrue(workers.ofColony(COLONY).stream()
                .anyMatch(worker -> worker.profession().filter(ProfessionType.SHEPHERD::equals).isPresent()),
                "Regra 439: o nono adulto não virou pastor");

        addWorkers(COLONY, 6);
        ProfessionAssigner.assignMissing(workers, COLONY, everyone(), 15);

        assertEquals(1, workers.ofColony(COLONY).stream()
                .filter(worker -> worker.profession().filter(ProfessionType.GROUNDSKEEPER::equals).isPresent()).count(),
                "Regra 330: a vila de quinze adultos não tem um Zelador só");
    }

    /** Regra 357 (ADR-063): com o chão da vila parado por três dias, a vila contrata o segundo Zelador, e não um terceiro. */
    @Test
    void aStalledGroundOpensTheSecondGroundskeeper() {
        try {
            for (int pending : new int[] {900, 950, 940, 960}) {
                GradeCrew.endOfDay(COLONY, pending);
            }
            addWorkers(COLONY, 16);
            ProfessionAssigner.assignMissing(workers, COLONY, everyone(), 16);

            assertEquals(2, workers.ofColony(COLONY).stream()
                    .filter(worker -> worker.profession().filter(ProfessionType.GROUNDSKEEPER::equals).isPresent()).count(),
                    "Regra 357: o atraso parado não abriu a segunda vaga de Zelador");
        } finally {
            GradeCrew.clearAll();
        }
    }

    /** Regra 768: com muita rua por arrumar, quem está sem ofício vira Zelador, até três; um adulto fica livre. */
    @Test
    void aLongStreetQueueHiresTheIdleAsGroundskeepers() {
        try {
            GradeCrew.measureStreet(COLONY, 1_000);
            addWorkers(COLONY, 11);
            ProfessionAssigner.assignMissing(workers, COLONY, everyone(), 11);
            assertEquals(2, groundskeepers(), "Regra 768: com onze adultos cabem dois Zeladores, e um adulto fica livre");

            addWorkers(COLONY, 3);
            ProfessionAssigner.assignMissing(workers, COLONY, everyone(), 14);
            assertEquals(3, groundskeepers(), "Regra 768: a fila de rua não abriu a terceira vaga, ou passou dela");
        } finally {
            GradeCrew.clearAll();
        }
    }

    private long groundskeepers() {
        return workers.ofColony(COLONY).stream()
                .filter(worker -> worker.profession().filter(ProfessionType.GROUNDSKEEPER::equals).isPresent()).count();
    }

    /** Uma vila grande emprega oito, e só. */
    @Test
    void atFifteenAdultsThereIsOneOfEachProducer() {
        addWorkers(COLONY, 15);
        ProfessionAssigner.assignMissing(workers, COLONY, everyone(), 15);

        for (ProfessionType type : ProfessionAssigner.PRODUCER_ORDER) {
            long count = workers.ofColony(COLONY).stream()
                    .filter(w -> w.profession().filter(type::equals).isPresent())
                    .count();
            assertEquals(1, count, "contagem inesperada: " + type);
        }
    }

    /**
     * O primeiro a dobrar dobra o lenhador, e não o construtor.
     *
     * <p>Com teto de dois, preencher por ordem de declaração daria dois
     * lenhadores antes do primeiro fabricante — uma vila com dois
     * lenhadores e nenhum construtor é pior do que uma com um de cada. A
     * primeira vaga depois de todas cobertas é a primeira que pode
     * dobrar, e dobra a primeira da cadeia produtiva.
     */
    @Test
    void theFirstSpareWorkerDoublesTheFirstOfTheChain() {
        addWorkers(COLONY, 16);

        ProfessionAssigner.assignMissing(workers, COLONY, everyone(), 16);

        long miners = workers.ofColony(COLONY).stream()
                .filter(w -> w.profession().filter(ProfessionType.MINER::equals).isPresent())
                .count();
        assertEquals(2, miners, "o excedente devia ter dobrado o mineiro");

        for (ProfessionType type : ProfessionAssigner.PRODUCER_ORDER) {
            assertTrue(
                    workers.ofColony(COLONY).stream()
                            .anyMatch(w -> w.profession().filter(type::equals).isPresent()),
                    "profissão descoberta: " + type);
        }
    }

    /** Com as sete vagas abertas até 15 adultos preenchidas, não há vaga. */
    @Test
    void thereIsNoVacancyOnceEveryProfessionIsFilled() {
        addWorkers(COLONY, 15);
        ProfessionAssigner.assignMissing(workers, COLONY, everyone(), 15);

        assertTrue(ProfessionAssigner.vacancy(workers.ofColony(COLONY), 15).isEmpty());
    }

    /**
     * A vaga vai para quem consegue baú.
     *
     * <p>O log de 2026-08-13 mostrou o custo de não fazer isso: dois
     * lenhadores sem baú numa vila que tinha baú livre, pegando a tarefa
     * e devolvendo à fila a cada trinta segundos, para sempre. A vaga
     * tinha ido para a cama errada.
     */
    @Test
    void theVacancyPrefersSomeoneWhoCanGetAChest() {
        addWorkers(COLONY, 2);

        List<Worker> all = workers.ofColony(COLONY);
        UUID withChestNearby = all.get(1).villagerId();

        ProfessionAssigner.assignMissing(
                workers, COLONY, everyone(), withChestNearby::equals);

        assertEquals(
                ProfessionType.MINER,
                workers.find(withChestNearby).orElseThrow().profession().orElseThrow(),
                "a primeira vaga não foi para quem consegue baú");
    }

    /**
     * Ninguém consegue baú, e as vagas são preenchidas assim mesmo.
     *
     * <p>É preferência, não exigência: vaga vazia não é melhor que um
     * trabalhador que ainda não tem onde guardar. O jogador pode
     * construir o baú depois.
     */
    @Test
    void withoutAnyChestAroundTheVacanciesAreStillFilled() {
        addWorkers(COLONY, 4);

        int assigned = ProfessionAssigner.assignMissing(
                workers, COLONY, everyone(), villagerId -> false);

        assertEquals(4, assigned);
    }

    /** Quem consegue baú não é atendido duas vezes. */
    @Test
    void thePreferredCandidateIsNotAssignedTwice() {
        addWorkers(COLONY, 3);

        UUID preferred = workers.ofColony(COLONY).get(0).villagerId();

        int assigned = ProfessionAssigner.assignMissing(
                workers, COLONY, everyone(), preferred::equals);

        assertEquals(3, assigned, "cada aldeão devia receber uma função só");

        long employed = workers.ofColony(COLONY).stream()
                .filter(Worker::hasProfession)
                .count();

        assertEquals(3, employed);
    }

    /**
     * Quem não consegue baú perde a vaga para quem consegue.
     *
     * <p>Decisão do autor em 2026-08-13. A vila `c18264c9` passou duas
     * sessões com dois lenhadores sem baú devolvendo a tarefa à fila a
     * cada trinta segundos: a preferência de atribuição não os alcançava,
     * porque ela escolhe quem <b>recebe</b> a função e eles já a tinham
     * do save.
     */
    @Test
    void aChestlessWorkerKeepsTheJobWhenSomeoneElseCanGetAChest() {
        addWorkers(COLONY, 2);

        for (Worker worker : workers.ofColony(COLONY)) {
            worker.assign(ProfessionType.LUMBERJACK);
        }

        Set<UUID> demoted = VacancyEnforcer.enforceVacancies(
                workers, COLONY, villagerId -> false, 1);

        assertTrue(demoted.isEmpty(), "falta de baú não troca profissão");

        long lumberjacks = workers.ofColony(COLONY).stream()
                .filter(w -> w.profession().filter(ProfessionType.LUMBERJACK::equals).isPresent())
                .count();

        assertEquals(2, lumberjacks, "os dois mantêm o próprio ofício");
    }

    /**
     * Sem candidato, ninguém é dispensado.
     *
     * <p>Vaga vazia não é melhor que trabalhador sem baú: o jogador pode
     * construir o baú depois, e aí ele o reivindica no ciclo seguinte.
     */
    @Test
    void withoutAReplacementTheChestlessWorkerKeepsTheJob() {
        addWorkers(COLONY, 2);

        for (Worker worker : workers.ofColony(COLONY)) {
            worker.assign(ProfessionType.LUMBERJACK);
        }

        assertTrue(VacancyEnforcer.enforceVacancies(
                workers, COLONY, villagerId -> false, 0).isEmpty());
    }

    /** Quem tem baú não é trocado, haja candidato ou não. */
    @Test
    void anEquippedWorkerIsNeverSwapped() {
        addWorkers(COLONY, 2);

        for (Worker worker : workers.ofColony(COLONY)) {
            worker.assign(ProfessionType.LUMBERJACK);
        }

        assertTrue(VacancyEnforcer.enforceVacancies(
                workers, COLONY, villagerId -> true, 5).isEmpty());
    }

    /**
     * O save antigo é acertado ao carregar.
     *
     * <p>A colônia do autor chegou com seis lenhadores gravados. Uma
     * regra que só valesse para aldeão novo nunca os desfaria.
     */
    @Test
    void anOldSaveKeepsEveryExistingProfession() {
        addWorkers(COLONY, 6);

        for (Worker worker : workers.ofColony(COLONY)) {
            worker.assign(ProfessionType.LUMBERJACK);
        }

        Set<UUID> demoted = VacancyEnforcer.enforceVacancies(workers, COLONY);

        assertEquals(0, demoted.size());

        long lumberjacks = workers.ofColony(COLONY).stream()
                .filter(w -> w.profession().filter(ProfessionType.LUMBERJACK::equals).isPresent())
                .count();

        assertEquals(6, lumberjacks);
    }

    /**
     * Quem perde a função volta a ser candidato.
     *
     * <p>Não é remoção: ele continua trabalhador da colônia e assume a
     * primeira vaga que abrir — quando o lenhador morrer, por exemplo.
     */
    @Test
    void excessLegacyWorkersAreNotDemotedForQuotaReasons() {
        addWorkers(COLONY, 6);

        for (Worker worker : workers.ofColony(COLONY)) {
            worker.assign(ProfessionType.LUMBERJACK);
        }

        VacancyEnforcer.enforceVacancies(workers, COLONY);

        int assigned = ProfessionAssigner.assignMissing(workers, COLONY, everyone());

        assertEquals(0, assigned, "profissões existentes não devem ser removidas");
    }

    /**
     * Entre dois candidatos, a vaga fica com quem pode trabalhar.
     *
     * <p>O servidor de 2026-08-12 mostrou o custo de não fazer isso: dos
     * treze trabalhadores com baú da vila, a vaga de lenhador ficou com
     * o único sem, e a tarefa voltava para a fila a cada ciclo.
     */
    @Test
    void theVacancyGoesToSomeoneWhoCanWork() {
        addWorkers(COLONY, 4);

        List<Worker> all = workers.ofColony(COLONY);

        for (Worker worker : all) {
            worker.assign(ProfessionType.LUMBERJACK);
        }

        UUID withChest = all.get(3).villagerId();

        VacancyEnforcer.enforceVacancies(workers, COLONY, withChest::equals, 1);

        assertEquals(
                ProfessionType.LUMBERJACK,
                workers.find(withChest).orElseThrow().profession().orElseThrow(),
                "a vaga não ficou com quem tem baú");
    }

    /** Se ninguém tem baú, alguém fica com a vaga assim mesmo. */
    @Test
    void withoutAnyoneEquippedTheVacancyIsStillFilled() {
        addWorkers(COLONY, 3);

        for (Worker worker : workers.ofColony(COLONY)) {
            worker.assign(ProfessionType.LUMBERJACK);
        }

        VacancyEnforcer.enforceVacancies(workers, COLONY, villagerId -> false);

        long lumberjacks = workers.ofColony(COLONY).stream()
                .filter(w -> w.profession().filter(ProfessionType.LUMBERJACK::equals).isPresent())
                .count();

        assertEquals(3, lumberjacks);
    }

    /** Colônia já dentro da regra não perde ninguém. */
    @Test
    void enforcingChangesNothingWhenTheColonyIsAlreadyRight() {
        addWorkers(COLONY, 8);
        ProfessionAssigner.assignMissing(workers, COLONY, everyone());

        assertTrue(VacancyEnforcer.enforceVacancies(workers, COLONY).isEmpty());
    }

    /** Roda a cada ciclo: sem aldeão novo não pode fazer nada. */
    @Test
    void runningAgainAssignsNobody() {
        addWorkers(COLONY, 3);
        ProfessionAssigner.assignMissing(workers, COLONY, everyone());

        assertEquals(0, ProfessionAssigner.assignMissing(workers, COLONY, everyone()));
    }

    /** Realocar quem já trabalha é decisão da colônia, não daqui. */
    @Test
    void anExistingProfessionIsNeverOverwritten() {
        UUID villager = UUID.randomUUID();
        workers.restore(Worker.restore(villager, COLONY, ProfessionType.BUILDER));

        ProfessionAssigner.assignMissing(workers, COLONY, everyone());

        assertEquals(
                ProfessionType.BUILDER,
                workers.find(villager).orElseThrow().profession().orElseThrow());
    }

    /** A colônia vizinha não conta para a necessidade desta. */
    @Test
    void otherColoniesAreNotTouched() {
        addWorkers(COLONY, 2);
        addWorkers(OTHER_COLONY, 2);

        ProfessionAssigner.assignMissing(workers, COLONY, everyone());

        for (Worker worker : workers.ofColony(OTHER_COLONY)) {
            assertTrue(worker.profession().isEmpty());
        }
    }

    @Test
    void anEmptyColonyAssignsNobody() {
        assertEquals(0, ProfessionAssigner.assignMissing(workers, COLONY, everyone()));
    }

    /** Bebê e nitwit são registrados, mas não recebem função. */
    @Test
    void whoCannotWorkGetsNoProfession() {
        UUID adult = UUID.randomUUID();
        UUID baby = UUID.randomUUID();

        workers.register(adult, COLONY);
        workers.register(baby, COLONY);

        assertEquals(1, ProfessionAssigner.assignMissing(workers, COLONY, Set.of(adult)));

        assertTrue(workers.find(adult).orElseThrow().hasProfession());
        assertFalse(workers.find(baby).orElseThrow().hasProfession());
    }

    /** Crescido, ele recebe função no ciclo seguinte, sem nada especial. */
    @Test
    void theBabyIsHiredOnceItCanWork() {
        UUID baby = UUID.randomUUID();
        workers.register(baby, COLONY);

        ProfessionAssigner.assignMissing(workers, COLONY, Set.of());

        assertEquals(1, ProfessionAssigner.assignMissing(workers, COLONY, Set.of(baby)));
        assertTrue(workers.find(baby).orElseThrow().hasProfession());
    }

    /**
     * A vaga aberta por um morto é preenchida pelo próximo: a contagem
     * olha quem está registrado, e o handler de morte já o removeu.
     */
    @Test
    void aFreedProfessionIsFilledAgain() {
        addWorkers(COLONY, 4);
        ProfessionAssigner.assignMissing(workers, COLONY, everyone());

        UUID lumberjack = workers.ofColony(COLONY).stream()
                .filter(w -> w.profession().orElseThrow() == ProfessionType.LUMBERJACK)
                .findFirst()
                .orElseThrow()
                .villagerId();

        workers.remove(lumberjack);

        UUID newcomer = UUID.randomUUID();
        workers.register(newcomer, COLONY);

        ProfessionAssigner.assignMissing(workers, COLONY, Set.of(newcomer));

        assertEquals(
                ProfessionType.LUMBERJACK,
                workers.find(newcomer).orElseThrow().profession().orElseThrow());
    }

    @Test
    void mostNeededOfNobodyIsTheFirstInTheChain() {
        assertEquals(ProfessionType.MINER, ProfessionAssigner.mostNeeded(List.of()));
    }

    @Test
    void rejectsNull() {
        assertThrows(NullPointerException.class,
                () -> ProfessionAssigner.assignMissing(workers, null, everyone()));

        assertThrows(NullPointerException.class,
                () -> ProfessionAssigner.mostNeeded(null));
    }
}
