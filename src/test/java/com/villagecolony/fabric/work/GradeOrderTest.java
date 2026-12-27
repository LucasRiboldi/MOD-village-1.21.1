package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.GradeCorridors;
import com.villagecolony.core.construction.model.GradeTerraces;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Regra 593: o vão entre as estruturas antes do resto, e a margem distante por último. */
class GradeOrderTest {

    private static final int SIDE = 60;

    @Test
    void theGapComesFirstAndTheFarMarginLast() {
        List<GradeCorridors.Room> rooms = List.of(new GradeCorridors.Room(0, 0, 4, 4, 70), new GradeCorridors.Room(11, 0, 15, 4, 70));
        boolean[][] line = new boolean[SIDE][SIDE];

        line[50][50] = true;

        GradeOrder order = GradeOrder.of(rooms, GradeTerraces.levels(SIDE, SIDE, rooms), line, 0, 0);

        assertEquals(GradeOrder.GAP, order.of(8, 2, false));
        assertEquals(GradeOrder.GAP, order.of(8, 2, true));
        assertEquals(GradeOrder.NEAR, order.of(27, 2, false), "12 blocos da casa ainda é perto");
        assertEquals(GradeOrder.SMALL, order.of(27, 2, true));
        assertEquals(GradeOrder.FAR_REST, order.of(28, 2, false));
        assertEquals(GradeOrder.FAR, order.of(28, 2, true), "o calombo pequeno longe também espera, e vem antes do resto da margem");
        assertEquals(GradeOrder.NEAR, order.of(46, 54, false), "4 blocos da rua é perto");
        assertEquals(GradeOrder.FAR_REST, order.of(45, 50, false));
    }

    /** Regra 597: o anel de 16 blocos em volta do centro vale mais que a ordem dentro dele; a frente de porta vem antes de tudo. */
    @Test
    void theInnerRingComesBeforeTheOuterOne() {
        GradeOrder order = GradeOrder.of(List.of(), GradeTerraces.levels(SIDE, SIDE, List.of()), new boolean[SIDE][SIDE], 30, 30);
        int inside = order.at(30, 45, GradeOrder.FAR_REST);
        int outside = order.at(30, 46, GradeOrder.ROAD);

        assertEquals(0, GradeOrder.ringOf(inside));
        assertEquals(1, GradeOrder.ringOf(outside));
        assertEquals(1, GradeOrder.ringOf(order.at(14, 30, GradeOrder.NEAR)));
        assertEquals(true, inside < outside, "o anel de fora passou na frente");
        assertEquals(GradeOrder.FRONT, order.at(0, 0, GradeOrder.FRONT), "a frente de porta esperou o anel");
    }
}
