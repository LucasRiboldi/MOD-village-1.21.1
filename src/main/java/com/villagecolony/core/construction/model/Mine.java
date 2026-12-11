package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Uma das minas da colônia, com a geometria do poço e os cursores de seus ramais.
 *
 * <p>O save preserva a entrada e o progresso de cada frente. Os ramais de uma mesma mina
 * compartilham o poço, mas cada {@link MineArm} tem rumo e cursor próprios.
 * O segundo acampamento tem geometria e identificação separadas (Regra 419).
 */
public final class Mine {

    /** Quatro ramais por poço, um por rumo. Cada ramal aceita um mineiro por vez. */
    public static final int ARMS = 4;

    private UUID colonyId;
    private final UUID id;
    private final @Nullable Camp camp;
    private final MineGraph graph = new MineGraph();

    /** Acampamento aprovado na borda da vila. A entrada de superfície não muda quando a mina desce. */
    public record Camp(UUID buildingId, ColonyPos mouth, Side descent) {
        public Camp {
            Objects.requireNonNull(buildingId, "buildingId");
            Objects.requireNonNull(mouth, "mouth");
            Objects.requireNonNull(descent, "descent");
        }
    }

    /**
     * O poço: boca, descida, e o rumo do primeiro ramal.
     *
     * <p>Os quatro ramais partilham boca e descida — é a mesma escada — e
     * diferem só no rumo da galeria. Guardar o poço à parte é o que faz
     * {@link #entry()} continuar tendo uma resposta só.
     */
    private MineShaft shaft;

    private final List<MineArm> arms = new ArrayList<>(ARMS);

    /**
     * Se o arco da boca já foi erguido. A mina principal pode construí-lo uma vez, inclusive ao carregar
     * um save antigo sem a chave. O arco do segundo acampamento vem da obra. Quebrar o arco
     * não faz nascer outro. O baú é lido diretamente do mundo (Regra 30 e Regra 419).
     */
    private boolean archRaised;

    /**
     * Quantas vezes o ramal fechou sem uma picareta — E45, 2026-09-16.
     *
     * <p><b>Guarda que o caminho de falha zera não é guarda.</b> O
     * {@code MineArm.blocked} é apagado por {@code finish()} e por
     * {@code restartAt}, isto é, exatamente pelo caminho que o laço
     * percorre — e por isso ele nunca chegou a limite nenhum. Este
     * contador mora na <b>mina</b>, e não no braço, porque o braço é
     * solto e reocupado a cada passagem: só o que sobrevive à passagem
     * consegue contá-las.
     *
     * <p>Quem o zera é a picareta tirando bloco do mundo — ver
     * {@link #pickaxeTook()} —, e <b>só</b> ela. É o mesmo dono adotado
     * em 2026-09-11, pelo mesmo motivo: quem prova progresso é o bloco
     * saindo, não o servir da posição.
     *
     * <p>O playtest de 2026-09-16 fez esta conta chegar a 17.518 em
     * trinta e um minutos, com zero pedra quebrada.
     */
    private int turnsWithoutAPickaxe;

    /**
     * Quantas hélices já foram tentadas neste nível — E45, 2026-09-16.
     *
     * <p>Separado de {@link #turnsWithoutAPickaxe} porque conta outra
     * coisa: aquele mede a paciência com <b>este</b> desenho, e este
     * mede quantos desenhos já se tentou antes de culpar a boca. Girar
     * zera o primeiro e incrementa o segundo.
     *
     * <p>Não é gravado no save: uma sessão nova merece tentar de novo, e
     * a mina que renasce do disco pode ter o mundo mudado em volta.
     */
    private int helicesTried;

    /** De onde a escada deste nível desce: o ponto de agora ou os deslocados ({@link MineStairPoints}). */
    private final MineStairPoints stairPoints = new MineStairPoints();

    /** Nível do topo, de uma descida só: ramais 1 a 3 fechados (Regra 348). Lido do mundo, fora do save. */
    private boolean oneDescent;

    private Mine(UUID colonyId, UUID id, @Nullable Camp camp, MineShaft shaft, int[] cuts) {
        this.colonyId = Objects.requireNonNull(colonyId, "colonyId");
        this.id = Objects.requireNonNull(id, "id");
        this.camp = camp;
        this.shaft = Objects.requireNonNull(shaft, "shaft");

        MineShaft heading = shaft;

        for (int index = 0; index < ARMS; index++) {
            arms.add(new MineArm(graph, heading, index < cuts.length ? cuts[index] : 0));

            heading = heading.turned();
        }
    }

    /** Uma mina que começa agora, com as picaretas no primeiro degrau. */
    public static Mine open(UUID colonyId, MineShaft shaft) {
        return new Mine(colonyId, colonyId, null, shaft, new int[ARMS]);
    }

    /** O acampamento e a escavação compartilham a identidade da construção. */
    public static Mine openCamp(UUID colonyId, Camp camp) {
        return new Mine(colonyId, camp.buildingId(), camp, MineShaft.opening(camp.mouth(), camp.descent()), new int[ARMS]);
    }

    /** Mantém identidade e vínculo com a casa quando a escavação precisa mudar de frente. */
    public Mine replaceShaft(MineShaft next) {
        Mine replacement = new Mine(colonyId, id, camp, next, new int[ARMS]);
        if (camp != null && archRaised) {
            replacement.archIsUp();
        }
        return replacement;
    }

    /**
     * A mina que o save trouxe, com um ramal só.
     *
     * <p>É o caminho do save anterior a 2026-09-04, e o dos testes que
     * falam de uma frente só. Os outros três ramais nascem no primeiro
     * degrau, que é onde estariam se ninguém os tivesse cavado.
     *
     * @param cut a fronteira gravada. Nunca negativa — quem lê o disco
     *     corrige antes de chegar aqui
     */
    public static Mine restore(UUID colonyId, MineShaft shaft, int cut) {
        return restore(colonyId, shaft, new int[] {cut});
    }

    /** A mina que o save trouxe, com a fronteira de cada ramal. */
    public static Mine restore(UUID colonyId, MineShaft shaft, int[] cuts) {
        return restore(colonyId, colonyId, null, shaft, cuts);
    }

    /** Identidade gravada da mina e, quando existe, o vínculo com o acampamento. */
    public static Mine restore(UUID colonyId, UUID id, @Nullable Camp camp, MineShaft shaft, int[] cuts) {
        for (int cut : cuts) {
            if (cut < 0) {
                throw new IllegalArgumentException("cut negativo: " + cut);
            }
        }

        return new Mine(colonyId, id, camp, shaft, cuts);
    }

    /** Passa para a colônia que absorveu a sua — ADR-007 §3. Só o MineRegistry chama. */
    public void joinColony(UUID colonyId) {
        this.colonyId = Objects.requireNonNull(colonyId, "colonyId");
    }

    public UUID id() {
        return id;
    }

    public Optional<Camp> camp() {
        return Optional.ofNullable(camp);
    }

    public UUID colonyId() {
        return colonyId;
    }

    /**
     * O poço da mina.
     *
     * <p>Serve a quem quer a <b>boca</b> ou a <b>descida</b>, que são as
     * mesmas em todos os ramais. Quem vai percorrer a ordem de cavar tem
     * de pedir a forma ao ramal — {@link MineArm#shaft()} —, porque é lá
     * que o rumo da galeria muda.
     */
    public MineShaft shaft() {
        return shaft;
    }

    /** Onde a mina começa: a boca, no fim da vila. */
    public ColonyPos entry() {
        return shaft.entry();
    }

    /** Os quatro ramais, na ordem em que os rumos giram. */
    public List<MineArm> arms() {
        return Collections.unmodifiableList(arms);
    }

    /** As células planejadas do nível atual, somando os quatro ramais — ADR-025. */
    public java.util.Set<ColonyPos> plannedCells() {
        java.util.Set<ColonyPos> cells = new java.util.HashSet<>();

        for (MineArm arm : arms) {
            cells.addAll(arm.shaft().plannedCells());
        }
        cells.addAll(graph.shiftedCells());

        return cells;
    }

    /** O ramal de índice {@code i}. */
    public MineArm arm(int index) {
        return arms.get(index);
    }

    /** Um ramal que ainda aceita picareta, se houver (quem fica com ele é o {@code MineClaims}). */
    public Optional<Integer> firstArmStillOpen() {
        for (int index = 0; index < arms.size(); index++) {
            if (!arms.get(index).isDone()) {
                return Optional.of(index);
            }
        }

        return Optional.empty();
    }

    /**
     * Quantos ramais podem ser repartidos agora: a escada ({@link MineShaft#CARVED}) é de um só; aberta ela, os outros
     * três entram pulando a sala, que fica com o ramal zero ({@link #skipTheSharedHall}, autor 2026-10-11). No nível
     * do topo, só o ramal zero, que leva ao nível seguinte (Regra 348).
     */
    public int branchesOpenNow() {
        if (shaft.isRamp() || oneDescent) {
            return 1;
        }

        // O zero acabado além do trecho comum não fecha os outros três (P6, 2026-10-11).
        MineArm zero = arms.get(0);
        boolean pastShared = zero.isDone() ? zero.cut() > shaft.shared() : zero.cut() >= shaft.shared();
        boolean othersStarted = arms.stream().skip(1)
                .anyMatch(arm -> !arm.isDone() && arm.cut() > shaft.shared());

        return pastShared || othersStarted || (!zero.isDone() && zero.cut() >= shaft.carved()) ? ARMS : 1;
    }

    /** Com a escada aberta, os ramais 1 a 3 ainda no trecho comum pulam para a própria galeria. */
    public void skipTheSharedHall() {
        if (branchesOpenNow() < ARMS) {
            return;
        }

        for (int index = 1; index < arms.size(); index++) {
            if (arms.get(index).cut() < shaft.shared()) {
                arms.get(index).rewindTo(shaft.shared());
            }
        }
    }

    /** Se os quatro ramais deste nível acabaram. */
    public boolean everyArmIsDone() {
        return arms.stream().allMatch(MineArm::isDone);
    }

    /** Se todos os ramais entregáveis agora terminaram — o zero fechado na escada não prende a mina. */
    private boolean everyOpenArmIsDone() {
        int open = branchesOpenNow();

        for (int index = 0; index < open; index++) {
            if (!arms.get(index).isDone()) {
                return false;
            }
        }

        return true;
    }

    /**
     * Fechados os quatro ramais, a mina desce um nível; no fundo do mundo,
     * ou ao fim da rampa, devolve {@code EXHAUSTED}.
     *
     * <p>Os cursores voltam a zero porque o poço do nível novo ainda não
     * foi cavado.
     */
    public LevelAdvance advanceIfEveryArmIsDone() {
        if (!everyArmIsDone()) {
            return LevelAdvance.WAITING;
        }

        if (!shaft.mayDeepen()) {
            return LevelAdvance.EXHAUSTED;
        }

        graph.recordStage(shaft);
        restartArmsOn(shaft.deepened());

        return LevelAdvance.DEEPENED;
    }

    /** O nível circular sem cobertura fica sem salões (Regra 465): os ramais recomeçam no mesmo nível, só com a escada. */
    public void bareLevel() {
        if (shaft.form() == MineShaft.Form.CIRCLE) {
            restartArmsOn(shaft.bare());
        }
    }

    /**
     * No fundo, a mina vira rampa — ADR-036 item 17: sobe {@code steps}
     * degraus a partir de {@code floor}, rumo a {@code away}, com um ramal só.
     */
    public void climbOut(ColonyPos floor, Side away, int steps) {
        graph.recordStage(shaft);
        graph.recordRampSource(shaft);
        restartArmsOn(MineShaft.ramp(floor, away, steps));
    }

    public MineGraph graph() {
        return graph;
    }

    private void restartArmsOn(MineShaft next) {
        shaft = next;

        MineShaft heading = shaft;

        for (MineArm arm : arms) {
            arm.restartAt(heading);

            heading = heading.turned();
        }
    }

    /**
     * Desce quando tudo que a reserva pode entregar agora terminou; ramal zero fechado
     * antes do salão é escada não cavada: {@code BLOCKED}, não nível feito (ADR-037 M1).
     */
    public LevelAdvance advanceIfEveryOpenArmIsDone() {
        if (!everyOpenArmIsDone()) {
            return LevelAdvance.WAITING;
        }

        if (!shaft.isRamp() && arms.get(0).cut() < shaft.shared()) {
            return LevelAdvance.BLOCKED;
        }

        if (!everyArmIsDone()) {
            for (MineArm arm : arms) {
                arm.finish();
            }
        }

        return advanceIfEveryArmIsDone();
    }

    /** Compatibilidade para as chamadas que só precisam saber se a mina desceu. */
    public boolean deepenIfEveryArmIsDone() {
        return advanceIfEveryArmIsDone() == LevelAdvance.DEEPENED;
    }

    /** Compatibilidade para as chamadas que só precisam saber se a mina desceu. */
    public boolean deepenIfEveryOpenArmIsDone() {
        return advanceIfEveryOpenArmIsDone() == LevelAdvance.DEEPENED;
    }

    /** Resultado explícito do fim de um nível. */
    public enum LevelAdvance {
        WAITING,
        DEEPENED,
        EXHAUSTED,
        /** A escada do nível fechou sem chegar ao salão. */
        BLOCKED
    }

    /**
     * Quantas partidas de descida a mina tenta antes de culpar a boca — E45, e a decisão do autor de
     * 2026-10-22: os quatro rumos em cada um dos pontos da escada ({@link MineStairPoints}). Eram dez,
     * todas no mesmo ponto.
     */
    public static final int HELICES_BEFORE_BLAMING_THE_MOUTH = MineStairPoints.TURNS * (MineStairPoints.SHIFTS + 1);

    /**
     * Quantas voltas sem picareta bastam para desconfiar do desenho.
     *
     * <p>Três, e o número é folgado de propósito. Uma volta sem picareta
     * é normal — o ramal pode ter acabado num vão, e o
     * {@code BLOCKED_BEFORE_TURNING} já absorve oito recusas antes de
     * fechar. Três voltas <b>seguidas</b> sem um bloco sair do mundo é
     * outra coisa: é o desenho que não se cava.
     *
     * <p>O playtest de 2026-09-16 passaria deste limite em menos de um
     * segundo, contra os 16.657 segundos que ele de fato girou.
     */
    public static final int TURNS_BEFORE_REROUTING = 3;

    /**
     * O ramal fechou e nenhuma pedra saiu — E45, 2026-09-16.
     *
     * <p>Chamado por quem fecha o ramal, uma vez por passagem. Ver
     * {@link #turnsWithoutAPickaxe} para por que a conta mora aqui.
     *
     * @return se esta foi a volta que encheu a conta
     */
    public boolean turnedWithoutAPickaxe() {
        return ++turnsWithoutAPickaxe >= TURNS_BEFORE_REROUTING;
    }

    /**
     * A picareta tirou um bloco: a mina está progredindo.
     *
     * <p>É o <b>único</b> jeito de zerar a conta, e é o ponto inteiro do
     * E45 — ver {@link #turnsWithoutAPickaxe}.
     */
    public void pickaxeTook() {
        turnsWithoutAPickaxe = 0;
    }

    /** Quantas voltas seguidas sem picareta a mina acumulou. */
    public int turnsWithoutAPickaxe() {
        return turnsWithoutAPickaxe;
    }

    /** Marca se este nível é do topo, de uma descida só (Regra 348). */
    public void keepOneDescent(boolean topLevel) {
        oneDescent = topLevel;
    }

    /** Recomeça os ramais na mesma escada, sem girar e sem contar hélice (Regra 348). */
    public void retryTheStair() {
        turnsWithoutAPickaxe = 0;
        restartArmsOn(shaft);
    }

    /**
     * Gira a hélice ou muda a escada de ponto e recomeça os ramais nela (E45, {@link MineStairPoints}); esgotadas as
     * partidas, {@link #mouthIsHopeless()} culpa a boca. Zera a conta de voltas. Só abaixo do topo (Regra 348).
     */
    public void reroute() {
        helicesTried++;

        turnsWithoutAPickaxe = 0;
        restartArmsOn(stairPoints.next(shaft, helicesTried, graph.stairTo(shaft.entry()).isPresent()));
    }

    /**
     * Se todas as partidas da escada já falharam e a boca é que está ruim — E45.
     *
     * <p>Quem pergunta é quem pode trocar a boca: a decisão de abandonar
     * o poço iniciado não é da mina, é de quem a plantou no mundo.
     */
    public boolean mouthIsHopeless() {
        return helicesTried >= HELICES_BEFORE_BLAMING_THE_MOUTH;
    }

    /** Quantas vezes a escada deste nível mudou de ponto. */
    public int stairShifts() {
        return stairPoints.shifts();
    }

    /** Quantas hélices esta mina já tentou neste nível. */
    public int helicesTried() {
        return helicesTried;
    }

    /**
     * Se o arco da boca já foi erguido alguma vez — 2026-09-11.
     *
     * <p>Quem põe o arco pergunta isto antes, e <b>não</b> pergunta ao
     * mundo: o mundo não sabe a diferença entre pedra que nunca subiu e
     * pedra que o jogador derrubou. Ver {@link #archRaised}.
     */
    public boolean archRaised() {
        return archRaised;
    }

    /**
     * Marca o arco como erguido, de uma vez por todas.
     *
     * <p>Chamado na passagem em que o arco sobe, e não na que o confere:
     * marcar sem ter tentado faria uma boca em chunk descarregado perder
     * o arco para sempre — é o mesmo motivo por que {@code furnish} sai
     * mudo quando o chunk não está carregado.
     */
    public void archIsUp() {
        this.archRaised = true;
    }

    /** A fronteira de cada ramal, na ordem, para o disco. */
    public int[] cuts() {
        int[] cuts = new int[arms.size()];

        for (int index = 0; index < arms.size(); index++) {
            cuts[index] = arms.get(index).cut();
        }

        return cuts;
    }
}
