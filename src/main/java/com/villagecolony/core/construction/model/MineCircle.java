package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Um nível da mina em escadaria circular — Regra 468, ADR-079: a ordem de cavar das células do {@link MineShaft} de
 * forma {@link MineShaft.Form#CIRCLE}.
 *
 * <p>O primeiro nível começa pela descida reta da boca: {@code shaft.run()} degraus de 3 de largura por 3 de altura, um
 * bloco para a frente e um para baixo no rumo {@code descent} (Regra 468). O nível começa então no setor 0 da escada, na
 * altura {@link #firstFeet} — o fim da descida reta, no primeiro nível, e o fim do patamar de cima nos outros —, desce os 48 setores do ciclo da {@link MineStair} e termina no patamar. Essa parte é de todos
 * os ramais. Cada ramal tem depois a passagem e o salão do lado {@code gallery} ({@link MinePlan#hallColumns}); o nível
 * sem cobertura ({@link MineShaft.Form#CIRCLE_BARE}) não tem essa parte.
 *
 * <p>A geometria da {@link MineStair} tem o setor 0 ao norte. Aqui ela gira para o setor 0 ficar do lado oposto ao
 * rumo {@code descent}: a boca fica desse lado, e quem entra anda no rumo {@code descent}. A boca é a célula antes do
 * setor 0, a {@value MineStair#OUTER} + 1 blocos do centro; a entrada de um nível de baixo é o piso da ponta de fora
 * do setor 0 no patamar de cima, a {@value MineStair#OUTER} blocos do centro.
 */
public final class MineCircle {

    /**
     * As células da escada de um nível, relativas ao centro e aos pés do setor 0, por giro de um quarto de volta e, dentro
     * dele, por altura do lance, de {@value MineStair#SHORTEST_DROP} a {@value MineStair#LEVEL_DROP} (Regra 692).
     */
    private static final List<List<List<int[]>>> STAIR = List.of(stairs(0), stairs(1), stairs(2), stairs(3));

    /** As colunas da passagem e do salão de cada lado, na ordem de cavar. */
    private static final Map<Side, List<int[]>> HALLS = halls();

    /** De quantos em quantos degraus da descida reta vai um ponto do caminho a pé. */
    private static final int RUN_WAYPOINT = 4;

    /** O raio ao quadrado da faixa do meio do anel. */
    private static final int MIDDLE_SQ = (MineStair.OUTER - 1) * (MineStair.OUTER - 1);

    /** Células da escada de um nível. */
    static final int STAIR_CELLS = STAIR.get(0).get(0).size();

    /** Células da passagem e do salão de um ramal. */
    static final int HALL_CELLS = MinePlan.hallColumns(Side.NORTH).size() * MineShaft.HEADROOM;

    private MineCircle() {
    }

    /** O centro da escada, na altura dos pés do setor 0 deste nível. */
    static ColonyPos center(MineShaft shaft) {
        int away = shaft.straight() ? MineStair.OUTER + 1 + shaft.run() : MineStair.OUTER;
        return new ColonyPos(shaft.entry().x() + shaft.descent().offsetX() * away, firstFeet(shaft),
                shaft.entry().z() + shaft.descent().offsetZ() * away);
    }

    /** Os pés do setor 0 deste nível. */
    static int firstFeet(MineShaft shaft) {
        return shaft.straight() ? shaft.entry().y() - shaft.run() : shaft.entry().y() + 1;
    }

    /** Os pés do patamar deste nível. */
    static int landingFeet(MineShaft shaft) {
        return firstFeet(shaft) - drop(shaft);
    }

    /** Quanto este nível desce: o lance inteiro, ou o último, mais curto (Regra 692). */
    static int drop(MineShaft shaft) {
        int drop = MinePlan.dropFrom(firstFeet(shaft));
        return drop == 0 ? MineStair.LEVEL_DROP : drop;
    }

    /** A entrada do nível de baixo: o piso da ponta de fora do setor 0 no patamar deste nível. */
    static ColonyPos nextEntry(MineShaft shaft) {
        ColonyPos center = center(shaft);
        Side back = shaft.descent().opposite();
        return new ColonyPos(center.x() + back.offsetX() * MineStair.OUTER, landingFeet(shaft) - 1,
                center.z() + back.offsetZ() * MineStair.OUTER);
    }

    /** A célula {@code index} do nível, para o ramal do lado {@code shaft.gallery()}. */
    static ColonyPos positionAt(MineShaft shaft, int index) {
        int run = runCells(shaft);
        if (index < run) {
            return runCell(shaft, index);
        }

        ColonyPos center = center(shaft);
        if (index - run < STAIR_CELLS) {
            int[] cell = STAIR.get(turns(shaft)).get(drop(shaft) - MineStair.SHORTEST_DROP).get(index - run);
            return new ColonyPos(center.x() + cell[0], center.y() + cell[1], center.z() + cell[2]);
        }

        int hall = index - stairCells(shaft);
        int[] column = Objects.requireNonNull(HALLS.get(shaft.gallery())).get(hall / MineShaft.HEADROOM);
        return new ColonyPos(center.x() + column[0], landingFeet(shaft) + hall % MineShaft.HEADROOM,
                center.z() + column[1]);
    }

    /** O piso do meio do salão deste ramal. */
    static ColonyPos hallFloor(MineShaft shaft) {
        ColonyPos center = center(shaft);
        return new ColonyPos(center.x() + shaft.gallery().offsetX() * MinePlan.HALL_DISTANCE, landingFeet(shaft) - 1,
                center.z() + shaft.gallery().offsetZ() * MinePlan.HALL_DISTANCE);
    }

    /** O caminho a pé do nível, em pisos: um ponto a cada 6 setores da escada e a entrada do nível de baixo. */
    static List<ColonyPos> waypoints(MineShaft shaft) {
        ColonyPos center = center(shaft);
        List<MineStair.Step> steps = MineStair.level(firstFeet(shaft), drop(shaft));
        List<ColonyPos> path = new ArrayList<>();
        for (int step = RUN_WAYPOINT; step < shaft.run() + RUN_WAYPOINT; step += RUN_WAYPOINT) {
            ColonyPos feet = runFeet(shaft, Math.min(step, shaft.run()), 0);
            path.add(new ColonyPos(feet.x(), feet.y() - 1, feet.z()));
        }
        for (int index = 6; index < steps.size(); index += 6) {
            MineStair.Step step = steps.get(index);
            int[] column = middle(step.sector(), turns(shaft));
            path.add(new ColonyPos(center.x() + column[0], step.feet() - 1, center.z() + column[1]));
        }
        path.add(nextEntry(shaft));
        return List.copyOf(path);
    }

    /** As quatro tochas de chão do salão do ramal (Regra 353), a 3 blocos do meio nos dois eixos. */
    static List<ColonyPos> lightSpots(MineShaft shaft) {
        ColonyPos floor = hallFloor(shaft);
        List<ColonyPos> spots = new ArrayList<>();
        int off = Math.min(MineShaft.LIGHT_SPACING / 2, MineShaft.HALF - 1);
        for (int a : new int[] {-off, off}) {
            for (int b : new int[] {-off, off}) {
                spots.add(new ColonyPos(floor.x() + a, floor.y() + 1, floor.z() + b));
            }
        }
        return spots;
    }

    /**
     * As tochas de parede da escada (Regra 353): a cada {@value MineShaft#LIGHT_SPACING} setores a partir do terceiro,
     * na coluna de fora do setor, um bloco acima dos pés, presa na rocha de fora do anel. Começar no terceiro deixa as
     * tochas nas diagonais, longe das quatro saídas do patamar.
     */
    public static List<MineShaft.WallLight> stairLights(MineShaft shaft) {
        ColonyPos center = center(shaft);
        List<MineStair.Step> steps = MineStair.level(firstFeet(shaft), drop(shaft));
        List<MineShaft.WallLight> lights = new ArrayList<>();
        Side across = shaft.descent().clockwise();
        for (int step = MineShaft.LIGHT_SPACING / 2; step <= shaft.run(); step += MineShaft.LIGHT_SPACING) {
            ColonyPos feet = runFeet(shaft, step, 1);
            lights.add(new MineShaft.WallLight(new ColonyPos(feet.x(), feet.y() + 1, feet.z()), across));
        }
        for (int index = MineShaft.LIGHT_SPACING / 2; index < steps.size(); index += MineShaft.LIGHT_SPACING) {
            MineStair.Step step = steps.get(index);
            int[] outer = MineStair.columns(step.sector()).stream()
                    .max(Comparator.comparingInt(column -> column[0] * column[0] + column[1] * column[1]))
                    .map(column -> rotate(column[0], column[1], turns(shaft)))
                    .orElseThrow();
            Side wall = Math.abs(outer[0]) >= Math.abs(outer[1]) ? (outer[0] > 0 ? Side.EAST : Side.WEST)
                    : (outer[1] > 0 ? Side.SOUTH : Side.NORTH);
            lights.add(new MineShaft.WallLight(
                    new ColonyPos(center.x() + outer[0], step.feet() + 1, center.z() + outer[1]), wall));
        }
        return lights;
    }

    /** Células da descida reta da boca: {@value MineStair#LANES} pistas por {@value MineStair#HEADROOM} alturas. */
    static int runCells(MineShaft shaft) {
        return shaft.run() * MineStair.LANES * MineStair.HEADROOM;
    }

    /** Fim da escada do nível na ordem de cavar: a descida reta e a escadaria até o patamar. */
    static int stairCells(MineShaft shaft) {
        return runCells(shaft) + STAIR_CELLS;
    }

    /** A célula {@code index} da descida reta: degrau a degrau, cada um pista do meio, esquerda e direita, de baixo. */
    private static ColonyPos runCell(MineShaft shaft, int index) {
        int perStep = MineStair.LANES * MineStair.HEADROOM;
        int lane = index % perStep / MineStair.HEADROOM;
        ColonyPos feet = runFeet(shaft, index / perStep + 1, lane == 0 ? 0 : lane == 1 ? -1 : 1);
        return new ColonyPos(feet.x(), feet.y() + index % MineStair.HEADROOM, feet.z());
    }

    /** Os pés do degrau {@code step} (1 é o primeiro) da descida reta, na pista {@code lane} (-1, 0 ou 1). */
    private static ColonyPos runFeet(MineShaft shaft, int step, int lane) {
        Side descent = shaft.descent();
        Side across = descent.clockwise();
        return new ColonyPos(shaft.entry().x() + descent.offsetX() * step + across.offsetX() * lane,
                shaft.entry().y() - step, shaft.entry().z() + descent.offsetZ() * step + across.offsetZ() * lane);
    }

    /** Quartos de volta, no sentido horário, do norte até o lado da boca. */
    static int turns(MineShaft shaft) {
        return Side.NORTH.turnsTo(shaft.descent().opposite());
    }

    /** Gira {@code (dx, dz)} {@code turns} quartos de volta no sentido horário. */
    static int[] rotate(int dx, int dz, int turns) {
        int x = dx;
        int z = dz;
        for (int turn = 0; turn < turns; turn++) {
            int previous = x;
            x = -z;
            z = previous;
        }
        return new int[] {x, z};
    }

    private static List<List<int[]>> stairs(int turns) {
        List<List<int[]>> byDrop = new ArrayList<>();
        for (int drop = MineStair.SHORTEST_DROP; drop <= MineStair.LEVEL_DROP; drop++) {
            byDrop.add(stair(turns, drop));
        }
        return List.copyOf(byDrop);
    }

    private static List<int[]> stair(int turns, int drop) {
        List<int[]> cells = new ArrayList<>();
        for (MineStair.Step step : MineStair.level(0, drop)) {
            List<int[]> columns = new ArrayList<>(MineStair.columns(step.sector()));
            columns.sort(Comparator.comparingInt((int[] column) -> -(column[0] * column[0] + column[1] * column[1])));
            for (int[] column : columns) {
                int[] turned = rotate(column[0], column[1], turns);
                for (int height = 0; height < MineStair.HEADROOM; height++) {
                    cells.add(new int[] {turned[0], step.feet() + height, turned[1]});
                }
            }
        }
        return List.copyOf(cells);
    }

    /** A coluna do meio do anel no setor, girada: a de raio mais perto de {@code OUTER - 1}. */
    private static int[] middle(int sector, int turns) {
        int[] best = MineStair.columns(sector).stream()
                .min(Comparator.comparingInt(
                        column -> Math.abs(column[0] * column[0] + column[1] * column[1] - MIDDLE_SQ)))
                .orElseThrow();
        return rotate(best[0], best[1], turns);
    }

    private static Map<Side, List<int[]>> halls() {
        Map<Side, List<int[]>> halls = new EnumMap<>(Side.class);
        for (Side side : Side.values()) {
            halls.put(side, hallOrder(side));
        }
        return halls;
    }

    /** As colunas do salão do lado {@code side}, fileira a fileira para fora, cada fileira do meio para os lados. */
    private static List<int[]> hallOrder(Side side) {
        List<int[]> columns = new ArrayList<>(MinePlan.hallColumns(side));
        columns.sort(Comparator.comparingInt((int[] column) -> Math.abs(column[0] * side.offsetX()
                + column[1] * side.offsetZ()))
                .thenComparingInt(column -> Math.abs(column[0] * side.offsetZ() - column[1] * side.offsetX())));
        return List.copyOf(columns);
    }
}
