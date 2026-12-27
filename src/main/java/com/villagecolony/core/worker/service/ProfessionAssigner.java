package com.villagecolony.core.worker.service;

import org.jspecify.annotations.Nullable;

import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.ProfessionPolicySet;
import com.villagecolony.core.worker.model.Worker;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Dá função aos trabalhadores que ainda não têm nenhuma.
 *
 * <p>Responde à pergunta "de quem esta colônia mais precisa agora?" e
 * atribui. Ver Profession-System.md §"Seleção de Profissão" e
 * §"Nascimento de Novos Aldeões".
 *
 * <p>Lógica pura: recebe o registro, não lê o mundo. Quem descobre que há
 * aldeão novo é {@code fabric.integration.VillagerScanner}.
 *
 * <p>Não decide prioridade de tarefa nem realoca quem já trabalha —
 * apenas preenche vaga. Realocação conforme a necessidade muda é da
 * colônia, e não pertence ao MVP.
 */
public final class ProfessionAssigner {

    /** Ordem de crescimento definida para as sete profissões produtoras. */
    public static final List<ProfessionType> PRODUCER_ORDER = List.of(
            ProfessionType.MINER,
            ProfessionType.LUMBERJACK,
            ProfessionType.MASON,
            ProfessionType.SMELTER,
            ProfessionType.CARPENTER,
            ProfessionType.FARMER,
            ProfessionType.SHEPHERD);

    /**
     * Ordem de vagas permanentes conforme a população adulta.
     *
     * <p>O construtor não entra na escolha de necessidade de recursos, pois
     * não produz uma cadeia material. Ele entra aqui para receber as mesmas
     * vagas de crescimento que os produtores, sempre depois do Pastor.
     */
    public static final List<ProfessionType> GROWTH_ORDER = List.of(
            ProfessionType.MINER,
            ProfessionType.LUMBERJACK,
            ProfessionType.MASON,
            ProfessionType.SMELTER,
            ProfessionType.CARPENTER,
            ProfessionType.FARMER,
            ProfessionType.SHEPHERD,
            ProfessionType.BUILDER);

    /** Os adultos da primeira leva: um de cada ofício da {@link #GROWTH_ORDER} e o Zelador (Regra 439). */
    public static final int FIRST_BATCH_ADULTS = 9;

    /** O ofício da primeira leva que cede a vez ao Zelador quando a vila tem só oito adultos (Regra 439). */
    static final ProfessionType YIELDS_TO_THE_KEEPER = ProfessionType.SHEPHERD;

    /** Regra 439: toda função da primeira leva ocupada (ou desligada), menos a que cede a vez ao Zelador. */
    static boolean firstBatchHasRoomForTheKeeper(Map<ProfessionType, Integer> counts, ProfessionPolicySet policies) {
        return GROWTH_ORDER.stream().filter(type -> type != YIELDS_TO_THE_KEEPER)
                .allMatch(type -> !policies.policyOf(type).enabled() || counts.getOrDefault(type, 0) > 0);
    }

    /**
     * Piso da casa fundacional: uma função ativa de cada tipo alojado nela.
     *
     * <p><b>O carpinteiro é titular desde 2026-09-30</b>, decisão do autor:
     * sem ele não há tábua nem peça de obra, e a primeira casa dependia de
     * uma contratação que a fundação não garantia. Ele vem logo depois do
     * lenhador, que lhe traz o tronco; a cama e o baú dele ficam à direita
     * da porta da {@code BigHouseMOD}.
     *
     * <p>{@link ProfessionType#FARMER} segue disponível no registro, na
     * atribuição, nas tarefas e no crescimento normal, sem cama nem baú
     * reservados na casa fundacional.
     */
    public static final List<ProfessionType> FOUNDATION_ORDER = List.of(
            ProfessionType.MINER,
            ProfessionType.LUMBERJACK,
            ProfessionType.CARPENTER,
            ProfessionType.MASON,
            ProfessionType.SMELTER,
            ProfessionType.SHEPHERD,
            ProfessionType.BUILDER);

    static final int ADULTS_PER_BATCH = 15;

    private ProfessionAssigner() {
    }

    /**
     * De qual profissão a colônia mais precisa, dado quem ela já tem.
     *
     * <p>Escolhe a de menor contagem, respeitando a ordem dos sete
     * produtores definida pela regra de crescimento da colônia.
     *
     * <p>Empate resolvido por {@link #PRODUCER_ORDER}, que põe o Mineiro
     * primeiro e o Pastor por último.
     */
    public static ProfessionType mostNeeded(Collection<Worker> colonyWorkers) {
        Objects.requireNonNull(colonyWorkers, "colonyWorkers");

        Map<ProfessionType, Integer> counts = new EnumMap<>(ProfessionType.class);

        for (ProfessionType type : PRODUCER_ORDER) {
            counts.put(type, 0);
        }

        for (Worker worker : colonyWorkers) {
            worker.profession()
                    .ifPresent(type -> counts.merge(type, 1, Integer::sum));
        }

        ProfessionType scarcest = PRODUCER_ORDER.get(0);

        for (ProfessionType type : PRODUCER_ORDER) {
            if (counts.getOrDefault(type, 0) < counts.getOrDefault(scarcest, 0)) {
                scarcest = type;
            }
        }

        return scarcest;
    }

    /**
     * Qual profissão ainda tem vaga nesta colônia.
     *
     * <p>Vazio quando todas as vagas abertas pela população adulta estão
     * preenchidas.
     *
     * <p>Os slots crescem em lotes ligados à população adulta: uma vaga
     * inicial de cada função de crescimento e, a cada novo slot, a próxima
     * profissão na ordem declarada. O empate é resolvido por
     * {@link #GROWTH_ORDER}.
     */
    public static Optional<ProfessionType> vacancy(Collection<Worker> colonyWorkers) {
        return vacancy(colonyWorkers, colonyWorkers.size());
    }

    /** Vaga conforme a população adulta observada no scanner Fabric. */
    public static Optional<ProfessionType> vacancy(
            Collection<Worker> colonyWorkers, int adultPopulation) {
        return vacancy(colonyWorkers, adultPopulation, ProfessionPolicySet.defaults());
    }

    /** Vaga conforme a política persistida do mundo. */
    public static Optional<ProfessionType> vacancy(
            Collection<Worker> colonyWorkers, int adultPopulation, ProfessionPolicySet policies) {
        return vacancyFor(null, colonyWorkers, adultPopulation, policies);
    }

    /**
     * A vaga desta colônia que <b>este</b> candidato pode ocupar.
     *
     * <p><b>É o que separa a linha de reserva de um descanso caro</b> —
     * 2026-09-10. Sem o candidato, a escolha é só "de quem a colônia mais
     * precisa", e a resposta para quem acabou de largar o ofício é o
     * ofício que ele largou: devolver o posto <b>abre a própria vaga</b>,
     * e ele passa a ser o mais escasso. O mineiro voltaria a ser mineiro
     * no ciclo seguinte, para o mesmo ramal, e a reavaliação teria custado
     * uma escrita no save para não mudar nada.
     *
     * <p>Ofício de que ele desistiu fica de fora enquanto o castigo
     * corre — ver {@link Worker#giveUpProfession}. Esgotados os que
     * sobram, devolve vazio: ele fica sem função por algumas passagens,
     * que é o <b>piso</b> desta linha e é seguro por construção — sem
     * função não há alvo distante nem material exigido, e portanto não há
     * como falhar de novo. Os castigos andam mesmo assim, porque a
     * distribuição conta ciclo para quem está ocioso.
     *
     * @param candidate quem vai ocupar a vaga, ou {@code null} para a
     *     pergunta sem dono — que é a da contagem da colônia
     */
    public static Optional<ProfessionType> vacancyFor(
            @Nullable Worker candidate, Collection<Worker> colonyWorkers) {

        return vacancyFor(candidate, colonyWorkers, colonyWorkers.size());
    }

    /** Vaga que este candidato pode ocupar na população adulta observada. */
    public static Optional<ProfessionType> vacancyFor(
            @Nullable Worker candidate, Collection<Worker> colonyWorkers, int adultPopulation) {

        return vacancyFor(candidate, colonyWorkers, adultPopulation, ProfessionPolicySet.defaults());
    }

    /** Vaga que este candidato pode ocupar, respeitando a política do mundo. */
    public static Optional<ProfessionType> vacancyFor(
            @Nullable Worker candidate, Collection<Worker> colonyWorkers, int adultPopulation,
            ProfessionPolicySet policies) {

        Objects.requireNonNull(colonyWorkers, "colonyWorkers");
        Objects.requireNonNull(policies, "policies");

        if (adultPopulation < 0) {
            throw new IllegalArgumentException("adultPopulation must not be negative");
        }

        Map<ProfessionType, Integer> counts = VacancyEnforcer.countByProfession(colonyWorkers);

        // <b>Por que cada vaga não saiu</b> — 2026-09-18. As duas recusas
        // abaixo eram silenciosas, e do lado de fora "a conta não abre a
        // vaga" e "a vaga abre e o candidato está de castigo" são o mesmo
        // nada: a vila simplesmente não tem pedreiro. Foi o que custou a
        // investigação do deserto — 28 paradas esperando cut_sandstone,
        // que é do pedreiro, com o pedreiro sendo o TERCEIRO da ordem e o
        // fundidor, que é o quarto, com 109 linhas no log.
        //
        // Só conta quando há candidato: a pergunta sem dono é a contagem
        // da colônia, e ela roda a cada passagem por motivo próprio —
        // registrá-la encheria o relatório de ruído que não é decisão de
        // contratação. Ver HiringLog.
        @Nullable UUID colonyId = candidate == null ? null : candidate.colonyId();

        // <b>Quem acabou de largar um ofício não pega outro agora</b> —
        // 2026-09-19. O castigo do ofício abaixo é por ofício, e a
        // colônia tem sete: numa vila em que tudo trava, largar um é
        // receber o seguinte da ordem na mesma passagem, e o trabalhador
        // atravessa a lista inteira antes de o primeiro castigo vencer.
        // Não é a linha de reserva, é rodízio — ver
        // Worker.BETWEEN_TRADES_CYCLES e a sessão de jogo de 09-19.
        if (candidate != null && candidate.isBetweenTrades()) {
            HiringLog.record(colonyId, PRODUCER_ORDER.get(0), HiringLog.Outcome.BETWEEN_TRADES);

            return Optional.empty();
        }

        // A fundação vem antes do crescimento: enquanto houver adultos
        // suficientes para a próxima função, nenhuma função ativa pode
        // ficar vazia. A camada Fabric cria os adultos e as camas que
        // faltarem; este trecho garante a parte determinística da regra.
        //
        // A ordem da fundação não segue a ordem de contratação da política:
        // o carpinteiro logo depois do lenhador é decisão do autor
        // (2026-09-30), e a política só tira dela a profissão desativada.
        List<ProfessionType> foundationOrder = FOUNDATION_ORDER.stream()
                .filter(type -> policies.policyOf(type).enabled()).toList();
        for (int index = 0; index < foundationOrder.size()
                && index < adultPopulation; index++) {
            ProfessionType type = foundationOrder.get(index);

            if (HiringQuota.atMaximum(type, counts, policies, adultPopulation)
                    || counts.getOrDefault(type, 0) >= 1) {
                continue;
            }

            // Com oito adultos, o pastor espera o Zelador da primeira leva; com nove ou mais cabem os dois (Regra 439).
            if (type == YIELDS_TO_THE_KEEPER && adultPopulation >= GROWTH_ORDER.size()
                    && adultPopulation < FIRST_BATCH_ADULTS
                    && policies.policyOf(ProfessionType.GROUNDSKEEPER).enabled()
                    && counts.getOrDefault(ProfessionType.GROUNDSKEEPER, 0) == 0) {
                continue;
            }

            if (candidate != null && candidate.isShunning(type)) {
                HiringLog.record(colonyId, type, HiringLog.Outcome.SHUNNED);

                continue;
            }

            if (colonyId != null) {
                HiringLog.record(colonyId, type, HiringLog.Outcome.FILLED);
            }

            return Optional.of(type);
        }

        // Profissões desativadas não participam da distribuição dos próximos
        // trabalhadores. Assim, a respectiva vaga é redistribuída para a
        // próxima profissão habilitada, em vez de se perder silenciosamente.
        List<ProfessionType> growthOrder = policies.orderFor(GROWTH_ORDER).stream()
                .filter(type -> policies.policyOf(type).enabled()).toList();

        // <b>A demanda antes da lista</b> — decisão do autor, 2026-09-30.
        // Havendo vaga em aberto na colônia, ela vai primeiro à profissão
        // de que a obra depende agora (ProfessionDemand, a maior falta
        // primeiro), até uma cabeça acima da cota dela; só depois a
        // ordem fixa decide.
        Optional<ProfessionType> demanded =
                HiringQuota.demandedVacancy(
                        candidate, counts, adultPopulation, growthOrder, policies);

        if (demanded.isPresent()) {
            HiringLog.record(colonyId, demanded.get(), HiringLog.Outcome.FILLED);

            return demanded;
        }

        // A vaga de Zelador é da primeira leva: abre quando as funções dela estão ocupadas, menos o pastor, que fica com o
        // adulto seguinte (Regra 439); depois da falta de comida (Regra 330). As outras abrem com o chão
        // parado, na vila grande ou com muita rua por arrumar (ADR-063, Regras 357, 451 e 768).
        if (firstBatchHasRoomForTheKeeper(counts, policies)
                && policies.policyOf(ProfessionType.GROUNDSKEEPER).enabled()
                && GradeCrew.hasVacancy(colonyId, counts.getOrDefault(ProfessionType.GROUNDSKEEPER, 0),
                        adultPopulation - counts.values().stream().mapToInt(Integer::intValue).sum())
                && (candidate == null || !candidate.isShunning(ProfessionType.GROUNDSKEEPER))) {
            if (colonyId != null) {
                HiringLog.record(colonyId, ProfessionType.GROUNDSKEEPER, HiringLog.Outcome.FILLED);
            }

            return Optional.of(ProfessionType.GROUNDSKEEPER);
        }

        for (ProfessionType type : growthOrder) {
            // O ofício que já sobra (Regra 233) ou sem fila (Regra 626) não ganha vaga nova: a vaga passa ao seguinte.
            if (HiringQuota.atMaximum(type, counts, policies, adultPopulation)
                    || ProfessionDemand.awaitsQueue(colonyId, type, counts.getOrDefault(type, 0))
                    || ProfessionDemand.surplusOf(colonyId).contains(type)
                    || ProfessionDemand.atCap(colonyId, type, counts.getOrDefault(type, 0))
                    || counts.getOrDefault(type, 0)
                            >= HiringQuota.targetCount(type, adultPopulation, growthOrder, policies)) {
                if (colonyId != null) {
                    HiringLog.record(colonyId, type, HiringLog.Outcome.AT_TARGET);
                }

                continue;
            }

            if (candidate != null && candidate.isShunning(type)) {
                HiringLog.record(colonyId, type, HiringLog.Outcome.SHUNNED);

                continue;
            }

            if (colonyId != null) {
                HiringLog.record(colonyId, type, HiringLog.Outcome.FILLED);
            }

            return Optional.of(type);
        }

        // Todas na meta: o adulto que sobra fica sem ofício (Regra 298). A vaga a mais só vem pela demanda acima,
        // e quem está sem ofício carrega e pega o machado quando a obra espera madeira (Regra 189); o chão é do Zelador
        // (Regra 330).
        if (colonyId != null) {
            // Nenhuma profissão serviu a este candidato. A conta por
            // profissão acima já disse quais e por quê; esta linha existe
            // para o caso de a ordem ficar vazia, que seria outro defeito.
            HiringLog.record(colonyId, PRODUCER_ORDER.get(0), HiringLog.Outcome.NO_VACANCY);
        }

        return Optional.empty();
    }

    /** Cota desta profissão com a política padrão do mundo. */
    static int targetCount(ProfessionType type, int adults) {
        return HiringQuota.targetCount(
                type, adults, GROWTH_ORDER, ProfessionPolicySet.defaults());
    }

    /**
     * Dá função aos trabalhadores sem função que podem trabalhar.
     *
     * <p>Recalcula a cada atribuição, e não uma vez para o lote: atribuir
     * quatro aldeões de uma colônia vazia de uma só vez daria quatro
     * lenhadores, porque a contagem seria a mesma para todos.
     *
     * <p>Chamável a cada ciclo. Quem já tem função é ignorado, então
     * rodar de novo sem aldeão novo não faz nada.
     *
     * @param employable quem pode receber função agora. Quem está fora
     *     é pulado sem virar erro: um bebê ainda vai crescer e um aldeão
     *     que não foi visto neste ciclo continua existindo. Quem decide
     *     isso é a camada fabric, que enxerga a entidade — ver
     *     {@code VillagerScanner}. A contagem de necessidade continua
     *     olhando a colônia inteira, porque um lenhador é um lenhador
     *     esteja ele à vista ou não.
     * @return quantos receberam função agora
     */
    public static int assignMissing(
            WorkerService workers, UUID colonyId, Set<UUID> employable) {

        return assignMissing(workers, colonyId, employable,
                workers.ofColony(colonyId).size(), villagerId -> true);
    }

    /** Dá função usando a população adulta observada pela camada Fabric. */
    public static int assignMissing(
            WorkerService workers, UUID colonyId, Set<UUID> employable, int adultPopulation) {

        return assignMissing(workers, colonyId, employable, adultPopulation, villagerId -> true);
    }

    /**
     * Dá função a quem não tem, com a vaga indo primeiro a quem conseguiria um baú.
     *
     * @param equipped diz se este aldeão conseguiria um baú. A vaga vai
     *     primeiro para quem consegue: um trabalhador sem baú pega a
     *     tarefa e a devolve à fila a cada ciclo, para sempre, e do lado
     *     de fora isso se parece com trabalho acontecendo. O log de
     *     2026-08-13 mostrou dois lenhadores assim numa vila que tinha
     *     baú livre — a vaga tinha ido para a cama errada.
     *
     *     <p>É preferência, não exigência: esgotados os candidatos com
     *     baú possível, a vaga vai para quem sobrar. Uma vaga vazia não
     *     é melhor que um trabalhador que ainda não tem onde guardar —
     *     o jogador pode construir o baú depois, e aí ele o reivindica
     *     no ciclo seguinte
     */
    public static int assignMissing(
            WorkerService workers, UUID colonyId, Set<UUID> employable,
            Predicate<UUID> equipped) {

        return assignMissing(workers, colonyId, employable,
                workers.ofColony(colonyId).size(), equipped);
    }

    /** Atribui vagas sem ultrapassar a população adulta informada. */
    public static int assignMissing(
            WorkerService workers, UUID colonyId, Set<UUID> employable,
            int adultPopulation, Predicate<UUID> equipped) {

        return assignMissing(workers, colonyId, employable, adultPopulation, equipped,
                ProfessionPolicySet.defaults());
    }

    /** Atribui apenas vagas permitidas pela política persistida do mundo. */
    public static int assignMissing(
            WorkerService workers, UUID colonyId, Set<UUID> employable,
            int adultPopulation, Predicate<UUID> equipped, ProfessionPolicySet policies) {

        Objects.requireNonNull(workers, "workers");
        Objects.requireNonNull(colonyId, "colonyId");
        Objects.requireNonNull(employable, "employable");
        Objects.requireNonNull(equipped, "equipped");
        Objects.requireNonNull(policies, "policies");

        if (adultPopulation < 0) {
            throw new IllegalArgumentException("adultPopulation must not be negative");
        }

        int assigned = assignPass(workers, colonyId, employable, adultPopulation, equipped, policies);

        return assigned + assignPass(
                workers, colonyId, employable, adultPopulation, villagerId -> true, policies);
    }

    /** Uma passada de atribuição sobre quem o filtro aceitar. */
    private static int assignPass(
            WorkerService workers, UUID colonyId, Set<UUID> employable, int adultPopulation,
            Predicate<UUID> accepts, ProfessionPolicySet policies) {

        int assigned = 0;

        for (Worker worker : workers.ofColony(colonyId)) {
            if (worker.hasProfession() || !employable.contains(worker.villagerId())
                    || !accepts.test(worker.villagerId())) {

                continue;
            }

            // <b>A vaga é perguntada por candidato</b> — 2026-09-10. Ver
            // vacancyFor: quem largou o ofício não pode recebê-lo de
            // volta na passagem seguinte, e é justamente ele o mais
            // escasso depois de abrir a própria vaga.
            Optional<ProfessionType> vacancy = vacancyFor(
                    worker, workers.ofColony(colonyId), adultPopulation, policies);

            if (vacancy.isEmpty()) {
                // <b>Vazio por dois motivos, e eles não se tratam
                // igual</b> — 2026-09-10.
                //
                // Se a colônia inteira está sem vaga, não há o que fazer
                // por ninguém: todos os slots abertos pela população
                // adulta estão preenchidos.
                //
                // Se a vaga existe mas ESTE candidato a está evitando,
                // parar aqui seria deixar sem função todos os que vêm
                // depois dele na fila, por causa do castigo de um. Ele
                // passa a vez, e a vaga fica para o próximo — que é o
                // comportamento que a linha de reserva quer: um
                // trabalhador de molho não pode congelar a contratação da
                // colônia.
                if (vacancy(workers.ofColony(colonyId), adultPopulation, policies).isEmpty()) {
                    break;
                }

                continue;
            }

            worker.assign(vacancy.get());
            assigned++;
        }

        return assigned;
    }
}
