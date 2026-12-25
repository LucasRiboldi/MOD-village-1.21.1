package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * O plano inteiro da mina, feito na abertura — Regras 465 e 468, ADR-079.
 *
 * <p>A escadaria circular ({@link MineStair}) desce da boca até o último nível acima do fundo, que pode ser um lance
 * mais curto para chegar perto dele ({@link #dropFrom}, Regra 692). Em cada nível, do
 * patamar saem quatro salões, um por lado: uma passagem 3 x 3 de {@value #PASSAGE} blocos a partir da borda do anel e
 * um salão de {@value MineShaft#HALL_SIDE} x {@value MineShaft#HALL_SIDE} com o meio a {@value #HALL_DISTANCE} blocos do
 * centro. Um nível só ganha salões se toda coluna das passagens e dos salões tiver pelo menos {@value #COVER} blocos
 * acima da altura livre até a superfície; senão o patamar fica sem salões e a escada segue. A rede de cada salão
 * (ADR-076) é traçada depois, pelo {@link MineSpine}, e cortada onde a cobertura não chega.
 */
public record MinePlan(ColonyPos center, int mouthFeet, List<Level> levels) {

    /** Blocos de rocha que precisam ficar acima da altura livre. */
    public static final int COVER = 4;

    /** Comprimento da passagem entre o anel e o salão. */
    public static final int PASSAGE = 3;

    /** Do centro da escada ao meio de cada salão. */
    public static final int HALL_DISTANCE = MineStair.OUTER + PASSAGE + MineShaft.HALL_SIDE / 2 + 1;

    /** Os pés mais fundos de um nível: o piso fica acima da rocha-mãe, que vai até y=-60. */
    public static final int LOWEST_FEET = -58;

    /** A descida reta da boca mais curta (Regra 468). */
    public static final int MIN_RUN = 8;

    /** A descida reta da boca mais longa: se nem assim a escadaria fica coberta, ela gira dali. */
    public static final int MAX_RUN = 24;

    /** A altura da superfície em cada coluna: o bloco sólido mais alto, sem contar folhas. */
    @FunctionalInterface
    public interface Surface {
        int topAt(int x, int z);
    }

    /** Um nível: o índice (1 é o primeiro), os pés do patamar e se ele tem salões. */
    public record Level(int index, int feet, boolean halls) {
    }

    public MinePlan {
        levels = List.copyOf(levels);
    }

    /** O plano da mina com a boca em {@code mouth} (o centro da escada, nos pés). */
    public static MinePlan of(ColonyPos mouth, Surface surface) {
        List<Level> levels = new ArrayList<>();
        int above = mouth.y();
        for (int index = 1; dropFrom(above) > 0; index++) {
            int feet = above - dropFrom(above);
            levels.add(new Level(index, feet, covered(mouth, feet, surface)));
            above = feet;
        }
        return new MinePlan(mouth, mouth.y(), levels);
    }

    /**
     * Quanto desce o lance que sai dos pés {@code feet} (Regra 692): {@value MineStair#LEVEL_DROP}, ou o que falta até
     * {@value #LOWEST_FEET} quando isso dá pelo menos {@value MineStair#SHORTEST_DROP}; zero quando não cabe outro nível.
     */
    public static int dropFrom(int feet) {
        int left = feet - LOWEST_FEET;
        return left >= MineStair.LEVEL_DROP ? MineStair.LEVEL_DROP : left >= MineStair.SHORTEST_DROP ? left : 0;
    }

    /** O primeiro nível com salões, se houver. */
    public Optional<Level> firstWithHalls() {
        return levels.stream().filter(Level::halls).findFirst();
    }

    /** Os degraus da boca ao patamar do último nível, na ordem de cavar. */
    public List<MineStair.Step> descent() {
        List<MineStair.Step> steps = new ArrayList<>();
        steps.add(new MineStair.Step(0, mouthFeet, false));
        int above = mouthFeet;
        for (Level level : levels) {
            List<MineStair.Step> leg = MineStair.level(above, above - level.feet());
            steps.addAll(leg.subList(1, leg.size()));
            above = level.feet();
        }
        return List.copyOf(steps);
    }

    /** O meio do salão do lado {@code side} do nível {@code level}, nos pés. */
    public ColonyPos hallCenter(Level level, Side side) {
        return new ColonyPos(center.x() + side.offsetX() * HALL_DISTANCE, level.feet(),
                center.z() + side.offsetZ() * HALL_DISTANCE);
    }

    /** As células abertas da escada inteira. */
    public Set<ColonyPos> stairCells() {
        Set<ColonyPos> cells = new HashSet<>();
        for (MineStair.Step step : descent()) {
            for (int[] column : MineStair.columns(step.sector())) {
                for (int height = 0; height < MineStair.HEADROOM; height++) {
                    cells.add(new ColonyPos(center.x() + column[0], step.feet() + height, center.z() + column[1]));
                }
            }
        }
        return cells;
    }

    /** As células abertas da passagem e do salão do lado {@code side} do nível {@code level}. */
    public Set<ColonyPos> hallCells(Level level, Side side) {
        Set<ColonyPos> cells = new HashSet<>();
        for (int[] column : hallColumns(side)) {
            for (int height = 0; height < MineShaft.HEADROOM; height++) {
                cells.add(new ColonyPos(center.x() + column[0], level.feet() + height, center.z() + column[1]));
            }
        }
        return cells;
    }

    /** Tudo que o plano abre: a escada e os salões dos níveis cobertos. */
    public Set<ColonyPos> plannedCells() {
        Set<ColonyPos> cells = stairCells();
        for (Level level : levels) {
            if (level.halls()) {
                for (Side side : Side.values()) {
                    cells.addAll(hallCells(level, side));
                }
            }
        }
        return cells;
    }

    /** Se os salões do patamar com os pés em {@code feet}, em volta de {@code mouth}, têm a cobertura (Regra 465). */
    public static boolean covered(ColonyPos mouth, int feet, Surface surface) {
        int needed = feet + MineShaft.HEADROOM + COVER - 1;
        for (Side side : Side.values()) {
            for (int[] column : hallColumns(side)) {
                if (surface.topAt(mouth.x() + column[0], mouth.z() + column[1]) < needed) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Quantos degraus a descida reta da boca {@code mouth} faz no rumo {@code descent} antes de girar (Regra 468): o menor
     * número, de {@value #MIN_RUN} a {@value #MAX_RUN}, com que toda coluna do anel da escadaria, no primeiro degrau
     * dela, tem {@value #COVER} blocos de rocha acima da altura livre. Sem nenhum, {@value #MAX_RUN}.
     */
    public static int run(ColonyPos mouth, Side descent, Surface surface) {
        for (int run = MIN_RUN; run < MAX_RUN; run++) {
            int away = MineStair.OUTER + 1 + run;
            int cx = mouth.x() + descent.offsetX() * away;
            int cz = mouth.z() + descent.offsetZ() * away;
            if (ringCovered(cx, cz, mouth.y() - run, surface)) {
                return run;
            }
        }
        return MAX_RUN;
    }

    private static boolean ringCovered(int cx, int cz, int feet, Surface surface) {
        int needed = feet + MineShaft.HEADROOM + COVER - 1;
        for (int dx = -MineStair.OUTER; dx <= MineStair.OUTER; dx++) {
            for (int dz = -MineStair.OUTER; dz <= MineStair.OUTER; dz++) {
                if (MineStair.isRing(dx, dz) && surface.topAt(cx + dx, cz + dz) < needed) {
                    return false;
                }
            }
        }
        return true;
    }

    /** As colunas da passagem e do salão do lado {@code side}, como deslocamentos {@code {dx, dz}} do centro. */
    public static List<int[]> columnsOf(Side side) {
        return hallColumns(side);
    }

    static List<int[]> hallColumns(Side side) {
        List<int[]> columns = new ArrayList<>();
        int half = MineShaft.HALL_SIDE / 2;
        Side across = side.clockwise();
        for (int along = MineStair.OUTER + 1; along <= MineStair.OUTER + PASSAGE; along++) {
            for (int lane = -1; lane <= 1; lane++) {
                columns.add(offset(side, along, across, lane));
            }
        }
        for (int along = HALL_DISTANCE - half; along <= HALL_DISTANCE + half; along++) {
            for (int lane = -half; lane <= half; lane++) {
                columns.add(offset(side, along, across, lane));
            }
        }
        return List.copyOf(columns);
    }

    private static int[] offset(Side side, int along, Side across, int lane) {
        return new int[] {side.offsetX() * along + across.offsetX() * lane,
                side.offsetZ() * along + across.offsetZ() * lane};
    }
}
