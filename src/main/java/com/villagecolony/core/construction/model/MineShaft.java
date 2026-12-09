package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;

import java.util.Objects;

/**
 * A geometria determinística de um nível da mina — Regra 119 (autor, 2026-10-27).
 *
 * <p><b>O ciclo.</b> Cada nível desce por um caracol de {@link #HELIX_FLIGHTS} lances curtos, que dá
 * uma volta inteira e desce um bloco por degrau; ao pé dele abre um salão de
 * {@value #HALL_SIDE} x {@value #HALL_SIDE} x 3. De cada um dos quatro cantos do salão sai um ramal: outro
 * caracol, virado para fora, que termina num salão do mesmo tamanho no quadrante diagonal daquele canto.
 * O nível seguinte começa no meio do salão do ramal zero, e o ciclo se repete.
 *
 * <p><b>O caminho de volta é o da descida.</b> Os degraus são três pistas de largura por três de altura,
 * e cada um fica um bloco abaixo do anterior; do pé do caracol para o salão e do canto do salão para o
 * ramal o passo também é de um bloco. Nenhuma célula planejada é o chão de um degrau ou de um salão do
 * mesmo nível: o caracol fica fora das colunas do salão, e cada ramal fica fora delas e das dos outros.
 * O {@code MineShaftLayoutTest} confere isso para vários níveis seguidos.
 *
 * <p>A ordem não usa sorteio de execução: o cursor salvo sempre volta à mesma posição.
 *
 * <p><b>A rampa</b> ({@code ascent > 0}) é o fim da mina no fundo do mundo — ADR-036 item 17: a partir
 * do piso do salão ({@code entry}), {@code ascent} degraus de três pistas por três alturas, um para a
 * frente e um para cima, no rumo {@code descent} (para longe do centro da vila). Um ramal só.
 *
 * <p><b>O patamar</b> ({@code landings}, Regra 254, ADR-053): em cada dobra do caracol, as duas fileiras de rocha além
 * do último degrau do lance abrem na altura dele, um patamar de 3 x 3 com tocha na parede de fora. Nenhuma célula
 * muda de lugar: o patamar fica no fim da ordem, e o mineiro o abre logo após o lance (Regra 423). Só nível novo o tem;
 * o que já estava sendo cavado termina sem ele.
 *
 * <p><b>A boca</b> ({@code straight}, Regra 426, ADR-076): o primeiro nível desce por uma escada reta de
 * {@value #OPENING_STEPS} degraus no rumo {@code descent}, para longe da vila, e mais duas fileiras planas; o salão fica
 * no fim dela, e os ramais e os níveis de baixo seguem o caracol. Mesmo número de células, sem patamar no lance reto.
 */
public record MineShaft(ColonyPos entry, Side descent, Side gallery, int ascent, boolean landings, boolean straight) {

    /** Quatro lances: o caracol dá uma volta inteira. */
    public static final int HELIX_FLIGHTS = 4;

    /** Degraus de cada lance — poucos, para o caracol ficar curto. */
    public static final int HELIX_SIDE = 3;

    /** Quantos degraus o caracol inteiro desce. */
    public static final int DESCENT = HELIX_FLIGHTS * HELIX_SIDE;

    /** Degraus da escada reta da boca (Regra 426); as fileiras que sobram até {@link #DESCENT} são planas. */
    public static final int OPENING_STEPS = 10;

    /** Altura livre de túneis e áreas de coleta. */
    public static final int HEADROOM = 3;

    /** Altura livre que cada degrau abre. */
    public static final int STAIR_HEADROOM = 3;

    /** As três pistas que deixam toda escada com passagem de três blocos. */
    public static final int STAIR_LANES = 3;

    /** Blocos planejados por degrau: três pistas por três alturas. */
    public static final int STAIR_STEP_BLOCKS = STAIR_HEADROOM * STAIR_LANES;

    /** Blocos do caracol do nível. */
    public static final int CARVED = DESCENT * STAIR_STEP_BLOCKS;

    /**
     * O lado do salão, ímpar para ter meio. Nove (autor, 2026-10-28): com dezessete um nível cavava 4.875 blocos
     * e a mina descia um nível em dez dias; com nove são 1.755. Sete quebraria o traçado: o caracol, de tamanho
     * fixo, cavaria o chão dos degraus ({@code MineShaftLayoutTest}).
     */
    public static final int HALL_SIDE = 9;

    /** Do meio do salão até a borda. */
    static final int HALF = HALL_SIDE / 2;

    /** O salão do nível, ao pé do caracol. */
    public static final int SEARCH_AREA_BLOCKS = HALL_SIDE * HALL_SIDE * HEADROOM;

    /** Tudo que os quatro ramais compartilham antes de se separar. */
    public static final int SHARED_BLOCKS = CARVED + SEARCH_AREA_BLOCKS;

    /** Degraus do caracol de cada ramal. */
    public static final int ARM_STAIRS = DESCENT;

    /** O salão no fim de cada ramal, do mesmo tamanho do salão do nível. */
    public static final int ARM_AREA_BLOCKS = SEARCH_AREA_BLOCKS;

    /** Total de posições exclusivas de cada ramal. */
    public static final int ARM_BLOCKS = ARM_STAIRS * STAIR_STEP_BLOCKS + ARM_AREA_BLOCKS;

    private static final int MINEABLE_BOTTOM = -63;

    /** Fileiras de rocha além do último degrau que o patamar abre: com o degrau, 3 de fundo (Regra 254). */
    public static final int LANDING_ROWS = 2;

    /** Blocos de um patamar. */
    public static final int LANDING_BLOCKS = LANDING_ROWS * STAIR_LANES * STAIR_HEADROOM;

    /** Blocos dos patamares de um caracol: um em cada dobra entre lances. */
    public static final int HELIX_LANDING_BLOCKS = (HELIX_FLIGHTS - 1) * LANDING_BLOCKS;

    /** Onde o ramal sem patamar termina: o caracol, o salão do nível, o caracol do ramal e o salão dele. */
    public static final int ARM_END = SHARED_BLOCKS + ARM_BLOCKS;

    /** A posição da tocha de parede e o lado que a segura (Regras 254 e 353). */
    public record WallLight(ColonyPos at, Side wall) {
    }

    /** A menor altura do piso do salão do nível que ainda deixa o salão dos ramais acima da rocha-mãe. */
    public static final int DEEPEST = MINEABLE_BOTTOM + ARM_STAIRS - 1;

    public MineShaft {
        Objects.requireNonNull(entry, "entry");
        Objects.requireNonNull(descent, "descent");
        Objects.requireNonNull(gallery, "gallery");

        if (ascent < 0) {
            throw new IllegalArgumentException("Ascent must be non-negative: " + ascent);
        }
    }

    /** Em caracol: todo nível abaixo da boca, e a boca que o save já tinha. */
    public MineShaft(ColonyPos entry, Side descent, Side gallery, int ascent, boolean landings) {
        this(entry, descent, gallery, ascent, landings, false);
    }

    /** Sem patamar: a mina que o save já tinha, e a rampa do fundo. */
    public MineShaft(ColonyPos entry, Side descent, Side gallery, int ascent) {
        this(entry, descent, gallery, ascent, false, false);
    }

    /** Um nível que desce, sem patamar. */
    public MineShaft(ColonyPos entry, Side descent, Side gallery) {
        this(entry, descent, gallery, 0, false, false);
    }

    /** A rampa de {@code steps} degraus que sobe do piso {@code floor} rumo a {@code away}. */
    public static MineShaft ramp(ColonyPos floor, Side away, int steps) {
        if (steps <= 0) {
            throw new IllegalArgumentException("A ramp needs at least one step: " + steps);
        }

        return new MineShaft(floor, away, away, steps);
    }

    public boolean isRamp() {
        return ascent > 0;
    }

    /** O piso (o bloco debaixo dos pés) no meio do salão deste nível, de onde a rampa do fundo parte. */
    public ColonyPos hallFloor() {
        return isRamp() ? entry : hallCenter();
    }

    /** Abre o caracol, com patamar, e posiciona o primeiro ramal no canto oposto ao rumo da descida. */
    public static MineShaft from(ColonyPos entry, Side descent) {
        return new MineShaft(entry, descent, descent.clockwise().clockwise(), 0, true);
    }

    /** A boca da mina (Regra 426): escada reta para {@code descent}, salão no fim dela, ramais em caracol. */
    public static MineShaft opening(ColonyPos mouth, Side descent) {
        return new MineShaft(mouth, descent, descent.clockwise().clockwise(), 0, true, true);
    }

    /** O mesmo caracol, com o próximo ramal em sentido horário. */
    public MineShaft turned() {
        return new MineShaft(entry, descent, gallery.clockwise(), ascent, landings, straight);
    }

    /** Tenta a mesma boca com o caracol orientado para o próximo lado, no mesmo formato. */
    public MineShaft rerouted() {
        return isRamp() ? ramp(entry, descent.clockwise(), ascent)
                : new MineShaft(entry, descent.clockwise(), descent.clockwise().clockwise().clockwise(), 0, landings,
                        straight);
    }

    /** O próximo nível começa no meio do salão do ramal zero, o do canto de {@code gallery}, já com patamar. */
    public MineShaft deepened() {
        return new MineShaft(armHallCenter(), descent, gallery, 0, true);
    }

    /** Se este é o ramal zero, o que abre o caracol do nível: o patamar do caracol do nível é dele. */
    public boolean isArmZero() {
        return gallery == descent.clockwise().clockwise();
    }

    /** Se este ramal abre os patamares do caracol do nível: o ramal zero, fora da escada reta da boca. */
    public boolean levelLandings() {
        return landings && !isRamp() && !straight && isArmZero();
    }

    /** Blocos de patamar no fim deste ramal: o do caracol dele e, no ramal zero, o do caracol do nível. */
    public int landingBlocks() {
        if (!landings || isRamp()) {
            return 0;
        }

        return levelLandings() ? 2 * HELIX_LANDING_BLOCKS : HELIX_LANDING_BLOCKS;
    }

    /**
     * O caminho a pé da entrada deste nível até a do seguinte, em pisos (o bloco debaixo dos pés): o fim
     * de cada lance do caracol, a borda do salão, o canto do ramal zero, o fim de cada lance do caracol
     * dele, a borda do salão dele e o meio, de onde o próximo nível desce. Cada trecho é curto para a
     * navegação Vanilla — Regra 119.
     */
    public java.util.List<ColonyPos> waypoints() {
        java.util.List<ColonyPos> path = new java.util.ArrayList<>();
        int flight = HELIX_SIDE * STAIR_STEP_BLOCKS;

        for (int end = flight; end <= CARVED; end += flight) {
            path.add(floorOf(positionAt(end - STAIR_STEP_BLOCKS)));
        }

        path.add(floorOf(positionAt(CARVED)));
        path.add(corner());

        for (int end = flight; end <= ARM_STAIRS * STAIR_STEP_BLOCKS; end += flight) {
            path.add(floorOf(positionAt(SHARED_BLOCKS + end - STAIR_STEP_BLOCKS)));
        }

        path.add(floorOf(positionAt(SHARED_BLOCKS + ARM_STAIRS * STAIR_STEP_BLOCKS)));
        path.add(armHallCenter());

        return path;
    }

    static ColonyPos floorOf(ColonyPos feet) {
        return new ColonyPos(feet.x(), feet.y() - 1, feet.z());
    }

    /** Não propõe posições abaixo da faixa minerável do mundo. */
    public boolean mayDeepen() {
        return !isRamp() && deepened().lowestPlannedY() >= MINEABLE_BOTTOM;
    }

    /** A posição da ordem de escavação. */
    public ColonyPos positionAt(int index) {
        if (index < 0) {
            throw new IllegalArgumentException("Index must be non-negative: " + index);
        }

        if (isRamp()) {
            return rampCell(index);
        }

        if (beyondTheArm(index)) {
            throw new IllegalArgumentException("Index past the end of the arm: " + index);
        }

        if (index >= ARM_END) {
            return landingCell(index - ARM_END);
        }

        if (index < CARVED) {
            return straight ? straightCell(index) : helix(entry, descent, index);
        }

        if (index < SHARED_BLOCKS) {
            return hall(index - CARVED);
        }

        int armIndex = index - SHARED_BLOCKS;

        if (armIndex < ARM_STAIRS * STAIR_STEP_BLOCKS) {
            return helix(corner(), gallery, armIndex);
        }

        return armHall(armIndex - ARM_STAIRS * STAIR_STEP_BLOCKS);
    }

    /**
     * Todas as células que este nível e este ramal planejam abrir — 2026-09-25, ADR-025.
     *
     * <p>É o que separa o vão de caverna da célula que a própria mina ainda vai cavar: o bloco sob a
     * sala comum é piso, e o sob a camada de cima da sala é a camada de baixo. Quem remenda o piso
     * pergunta aqui.
     */
    public java.util.Set<ColonyPos> plannedCells() {
        java.util.Set<ColonyPos> cells = new java.util.HashSet<>();
        int planned = isRamp() ? ascent * STAIR_STEP_BLOCKS : ARM_END + landingBlocks();

        for (int index = 0; index < planned; index++) {
            cells.add(positionAt(index));
        }

        return cells;
    }

    /** Cada ramal tem exatamente seu caracol e seu salão finitos. */
    public boolean beyondTheArm(int index) {
        return index >= (isRamp() ? ascent * STAIR_STEP_BLOCKS : ARM_END + landingBlocks());
    }

    /** O degrau da rampa: pés em {@code entry.y + degrau}, um à frente por degrau. */
    private ColonyPos rampCell(int index) {
        int step = index / STAIR_STEP_BLOCKS + 1;
        int within = index % STAIR_STEP_BLOCKS;
        int lane = within / STAIR_HEADROOM;
        int layer = within % STAIR_HEADROOM;
        Side sideways = descent.clockwise().opposite();

        return new ColonyPos(
                entry.x() + descent.offsetX() * step + sideways.offsetX() * lane,
                entry.y() + step + layer,
                entry.z() + descent.offsetZ() * step + sideways.offsetZ() * lane);
    }

    /**
     * Um caracol de {@link #HELIX_FLIGHTS} lances a partir de {@code top}: cada lance anda
     * {@link #HELIX_SIDE} degraus e vira à direita. As pistas ficam à esquerda de quem desce, para fora
     * da volta, e o miolo do caracol fica de rocha. O último degrau cai na coluna de {@code top}.
     */
    private static ColonyPos helix(ColonyPos top, Side first, int index) {
        Flight flight = flight(top, first, index / (HELIX_SIDE * STAIR_STEP_BLOCKS));

        return stair(flight.top(), flight.towards(), index % (HELIX_SIDE * STAIR_STEP_BLOCKS));
    }

    /** O topo de um lance do caracol e o rumo em que ele desce. */
    record Flight(ColonyPos top, Side towards) {
    }

    static Flight flight(ColonyPos top, Side first, int flight) {
        Side towards = first;
        int x = top.x();
        int z = top.z();

        for (int prior = 0; prior < flight; prior++) {
            x += towards.offsetX() * HELIX_SIDE;
            z += towards.offsetZ() * HELIX_SIDE;
            towards = towards.clockwise();
        }

        return new Flight(new ColonyPos(x, top.y() - flight * HELIX_SIDE, z), towards);
    }

    /** A célula {@code index} dos patamares deste ramal: os do caracol do nível (ramal zero) e depois os do dele. */
    private ColonyPos landingCell(int index) {
        if (levelLandings() && index < HELIX_LANDING_BLOCKS) {
            return landing(entry, descent, index);
        }

        return landing(corner(), gallery, levelLandings() ? index - HELIX_LANDING_BLOCKS : index);
    }

    /**
     * O patamar da dobra depois do lance {@code index / LANDING_BLOCKS} do caracol que começa em {@code top}: as
     * {@link #LANDING_ROWS} fileiras além do último degrau, nas mesmas três pistas e na altura dele.
     */
    static ColonyPos landing(ColonyPos top, Side first, int index) {
        Flight flight = flight(top, first, index / LANDING_BLOCKS);
        int within = index % LANDING_BLOCKS;
        int row = HELIX_SIDE + 1 + within / STAIR_STEP_BLOCKS;
        int lane = within % STAIR_STEP_BLOCKS / STAIR_HEADROOM;
        int layer = within % STAIR_HEADROOM;
        Side sideways = flight.towards().clockwise().opposite();

        return new ColonyPos(
                flight.top().x() + flight.towards().offsetX() * row + sideways.offsetX() * lane,
                flight.top().y() - HELIX_SIDE + 1 + layer,
                flight.top().z() + flight.towards().offsetZ() * row + sideways.offsetZ() * lane);
    }

    /** As tochas de parede dos patamares deste ramal (Regra 254), presas na rocha que nenhum nível cava. */
    public java.util.List<WallLight> landingLights() {
        return MineShaftLights.landingLights(this);
    }

    private static ColonyPos stair(ColonyPos top, Side towards, int index) {
        int step = index / STAIR_STEP_BLOCKS + 1;
        int within = index % STAIR_STEP_BLOCKS;
        int lane = within / STAIR_HEADROOM;
        int layer = within % STAIR_HEADROOM;
        Side sideways = towards.clockwise().opposite();

        return new ColonyPos(
                top.x() + towards.offsetX() * step + sideways.offsetX() * lane,
                top.y() - step + 1 + layer,
                top.z() + towards.offsetZ() * step + sideways.offsetZ() * lane);
    }

    /** A célula {@code index} da escada reta: fileira a fileira no rumo da descida, um degrau abaixo até o último. */
    private ColonyPos straightCell(int index) {
        int row = index / STAIR_STEP_BLOCKS + 1;
        int lane = index % STAIR_STEP_BLOCKS / STAIR_HEADROOM;
        Side sideways = descent.clockwise().opposite();

        return new ColonyPos(
                entry.x() + descent.offsetX() * row + sideways.offsetX() * lane,
                entry.y() - Math.min(row, OPENING_STEPS) + 1 + index % STAIR_HEADROOM,
                entry.z() + descent.offsetZ() * row + sideways.offsetZ() * lane);
    }

    /** O piso no pé do caracol que começa em {@code top}: a coluna de {@code top}, {@link #DESCENT} abaixo. */
    private static int bottomFloorY(ColonyPos top) {
        return top.y() - DESCENT;
    }

    /** O meio do salão do nível: à esquerda do pé do caracol, ou adiante da escada reta, na pista do meio. */
    ColonyPos hallCenter() {
        Side out = descent.clockwise().opposite();

        if (straight) {
            int ahead = DESCENT + HALF + 1;
            return new ColonyPos(entry.x() + descent.offsetX() * ahead + out.offsetX(), entry.y() - OPENING_STEPS,
                    entry.z() + descent.offsetZ() * ahead + out.offsetZ());
        }

        return new ColonyPos(
                entry.x() + out.offsetX() * (HALF + 1),
                bottomFloorY(entry),
                entry.z() + out.offsetZ() * (HALF + 1));
    }

    /**
     * O salão do nível, fileira por fileira a partir da que encosta no caracol, e em cada fileira do
     * meio para os lados — o mineiro abre a área sem perder o caminho físico de volta.
     */
    private ColonyPos hall(int index) {
        Side along = straight ? descent : descent.clockwise().opposite();
        Side across = straight ? descent.clockwise().opposite() : descent;
        int column = index / HEADROOM;
        int layer = index % HEADROOM;
        int row = column / HALL_SIDE - HALF;
        int withinRow = column % HALL_SIDE;
        int offset = withinRow == 0 ? 0 : (withinRow % 2 == 1 ? (withinRow + 1) / 2 : -withinRow / 2);
        ColonyPos center = hallCenter();

        return new ColonyPos(
                center.x() + along.offsetX() * row + across.offsetX() * offset,
                center.y() + 1 + layer,
                center.z() + along.offsetZ() * row + across.offsetZ() * offset);
    }

    /** O canto do salão de onde sai este ramal: o de fora nos rumos {@code gallery} e à esquerda dele. */
    ColonyPos corner() {
        ColonyPos center = hallCenter();
        Side left = gallery.clockwise().opposite();

        return new ColonyPos(
                center.x() + (gallery.offsetX() + left.offsetX()) * HALF,
                center.y(),
                center.z() + (gallery.offsetZ() + left.offsetZ()) * HALF);
    }

    /**
     * O salão do ramal, no quadrante diagonal do canto: fileiras para a esquerda de {@code gallery} a
     * partir do pé do caracol do ramal, e colunas no rumo {@code gallery}, ambas para fora do salão do
     * nível.
     */
    private ColonyPos armHall(int index) {
        Side along = gallery.clockwise().opposite();
        int column = index / HEADROOM;
        int layer = index % HEADROOM;
        int row = column / HALL_SIDE + 1;
        int sideways = column % HALL_SIDE;
        ColonyPos corner = corner();
        int floorY = bottomFloorY(corner);

        return new ColonyPos(
                corner.x() + along.offsetX() * row + gallery.offsetX() * sideways,
                floorY + 1 + layer,
                corner.z() + along.offsetZ() * row + gallery.offsetZ() * sideways);
    }

    /** Espaçamento das tochas da colônia na escada e no salão (Regra 353). */
    public static final int LIGHT_SPACING = 6;

    /** As tochas de chão deste ramal (Regra 353): grade nos dois salões, nunca no degrau; a rampa não tem. */
    public java.util.List<ColonyPos> lightSpots() {
        return MineShaftLights.lightSpots(this);
    }

    /** O meio do salão do ramal, piso: de onde o nível seguinte desce. */
    ColonyPos armHallCenter() {
        Side along = gallery.clockwise().opposite();
        ColonyPos corner = corner();

        return new ColonyPos(
                corner.x() + along.offsetX() * (HALF + 1) + gallery.offsetX() * HALF,
                bottomFloorY(corner),
                corner.z() + along.offsetZ() * (HALF + 1) + gallery.offsetZ() * HALF);
    }

    private int lowestPlannedY() {
        return bottomFloorY(corner()) + 1;
    }
}
