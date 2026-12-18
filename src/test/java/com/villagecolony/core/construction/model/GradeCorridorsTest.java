package com.villagecolony.core.construction.model;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.BiPredicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 527: o corredor reto entre estruturas da mesma altura, nos dois eixos, até {@value GradeCorridors#MAX_GAP}. */
class GradeCorridorsTest {

    private static final int SIDE = 40;

    /** Casas lado a lado, frente a frente no eixo X, também abrem corredor. */
    @Test
    void housesSideBySideOpenACorridorAcrossX() {
        List<GradeCorridors.Room> rooms = List.of(new GradeCorridors.Room(3, 3, 7, 7, 10),
                new GradeCorridors.Room(16, 3, 20, 7, 10));
        int[][] target = scene(rooms, (x, z) -> x >= 9 && x <= 14, true).plan().target();

        for (int x = 9; x <= 14; x++) {
            for (int z = 3; z <= 7; z++) {
                assertEquals(10, target[x][z], "o corredor em X ficou em " + target[x][z] + " em " + x + "," + z);
            }
        }
    }

    /** Vão de 16 colunas é corredor; de 17, não. */
    @Test
    void theGapUpToSixteenColumnsIsACorridor() {
        int[][] sixteen = scene(List.of(new GradeCorridors.Room(3, 3, 7, 7, 10), new GradeCorridors.Room(3, 24, 7, 28, 10)),
                (x, z) -> z >= 10 && z <= 21, true).plan().target();
        int[][] seventeen = scene(List.of(new GradeCorridors.Room(3, 3, 7, 7, 10), new GradeCorridors.Room(3, 25, 7, 29, 10)),
                (x, z) -> z >= 10 && z <= 21, true).plan().target();
        int highest = 0;

        for (int x = 3; x <= 7; x++) {
            for (int z = 10; z <= 21; z++) {
                assertEquals(10, sixteen[x][z], "o vão de 16 ficou em " + sixteen[x][z] + " em " + x + "," + z);
                highest = Math.max(highest, seventeen[x][z]);
            }
        }

        assertTrue(highest > 10, "o vão de 17 abriu corredor");
    }

    /** Vão de 17 no eixo X também não é corredor. */
    @Test
    void theGapOfSeventeenColumnsAcrossXIsNoCorridor() {
        int[][] target = scene(List.of(new GradeCorridors.Room(3, 3, 7, 7, 10), new GradeCorridors.Room(25, 3, 29, 7, 10)),
                (x, z) -> x >= 10 && x <= 21, true).plan().target();
        int highest = 0;

        for (int x = 10; x <= 21; x++) {
            for (int z = 3; z <= 7; z++) {
                highest = Math.max(highest, target[x][z]);
            }
        }

        assertTrue(highest > 10, "o vão de 17 em X abriu corredor");
    }

    /** Três casas da mesma altura em fila: os corredores se sobrepõem na mesma altura e todos valem. */
    @Test
    void overlappingCorridorsOfTheSameLevelAllHold() {
        List<GradeCorridors.Room> rooms = List.of(new GradeCorridors.Room(3, 3, 7, 5, 10),
                new GradeCorridors.Room(3, 10, 7, 12, 10), new GradeCorridors.Room(3, 17, 7, 19, 10));
        int[][] target = scene(rooms, (x, z) -> z == 7 || z == 8 || z == 14 || z == 15, true).plan().target();

        for (int x = 3; x <= 7; x++) {
            for (int z : new int[] {7, 8, 14, 15}) {
                assertEquals(10, target[x][z], "o corredor sobreposto ficou em " + target[x][z] + " em " + x + "," + z);
            }
        }
    }

    /** A altura do corredor fica presa ao envelope das outras âncoras: acima do teto vai ao teto, abaixo do piso ao piso. */
    @Test
    void theCorridorHeightStaysInsideTheEnvelope() {
        int[][] anchors = {{10}, {0}, {0}, {0}, {0}};
        GradePlan.Kind[][] kinds = line();

        assertEquals(1, GradeCorridors.anchor(kinds, anchors, preferring(4, 20)).size());
        assertEquals(14, anchors[4][0], "acima do teto de 10 + 4 passos");
        assertEquals(GradePlan.Kind.ANCHOR, kinds[4][0]);
        assertEquals(GradePlan.Kind.FREE, kinds[1][0]);

        int[][] below = {{10}, {0}, {0}, {0}, {0}};

        GradeCorridors.anchor(line(), below, preferring(2, 0));
        assertEquals(8, below[2][0], "abaixo do piso de 10 - 2 passos");
    }

    /** Corredores que abrem conflito novo entre âncoras não valem: as colunas voltam a ser livres, com a altura de antes. */
    @Test
    void corridorsThatOpenANewConflictAreDropped() {
        int[][] anchors = {{10}, {0}, {3}, {0}, {5}};
        GradePlan.Kind[][] kinds = line();
        int[][] preferred = preferring(4, 20);

        preferred[2][0] = 0;

        assertTrue(GradeCorridors.anchor(kinds, anchors, preferred).isEmpty(), "14 e 8 a 2 passos não cabem juntos");
        assertEquals(GradePlan.Kind.FREE, kinds[4][0]);
        assertEquals(GradePlan.Kind.FREE, kinds[2][0]);
        assertEquals(5, anchors[4][0]);
        assertEquals(3, anchors[2][0]);
    }

    /** Uma âncora de 10 na ponta e quatro colunas livres. */
    private static GradePlan.Kind[][] line() {
        GradePlan.Kind[][] kinds = new GradePlan.Kind[5][1];

        for (int x = 0; x < 5; x++) {
            kinds[x][0] = x == 0 ? GradePlan.Kind.ANCHOR : GradePlan.Kind.FREE;
        }

        return kinds;
    }

    private static int[][] preferring(int x, int y) {
        int[][] preferred = new int[5][1];

        for (int[] row : preferred) {
            row[0] = GradeLevels.NONE;
        }

        preferred[x][0] = y;

        return preferred;
    }

    /** Sem corredor, nada muda. */
    @Test
    void withoutCorridorNothingIsAnchored() {
        GradePlan.Kind[][] kinds = {{GradePlan.Kind.FREE}, {GradePlan.Kind.ANCHOR}};
        int[][] anchors = {{0}, {10}};
        int[][] preferred = {{GradeLevels.NONE}, {GradeLevels.NONE}};

        assertTrue(GradeCorridors.anchor(kinds, anchors, preferred).isEmpty());
        assertEquals(GradePlan.Kind.FREE, kinds[0][0]);
    }

    /**
     * Chão de 10 com lomba de 13 onde {@code ridge} manda, e cada casa com a pegada fora do plano e a faixa de 1 em volta
     * ancorada na altura dela.
     */
    private static GradePlan scene(List<GradeCorridors.Room> rooms, BiPredicate<Integer, Integer> ridge, boolean mark) {
        GradePlan plan = new GradePlan(SIDE, SIDE);

        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                plan.ground(x, z, ridge.test(x, z) ? 13 : 10);
            }
        }

        for (GradeCorridors.Room room : rooms) {
            for (int x = room.minX() - 1; x <= room.maxX() + 1; x++) {
                for (int z = room.minZ() - 1; z <= room.maxZ() + 1; z++) {
                    if (x >= room.minX() && x <= room.maxX() && z >= room.minZ() && z <= room.maxZ()) {
                        plan.out(x, z);
                    } else {
                        plan.anchor(x, z, room.level());
                    }
                }
            }
        }

        if (mark) {
            GradeCorridors.mark(plan, SIDE, SIDE, rooms);
        }

        return plan;
    }
}
