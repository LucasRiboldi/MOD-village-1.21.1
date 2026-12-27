package com.villagecolony.core.construction.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regras 685 e 765: de que construção é cada coluna em volta delas. */
class GradeOwnersTest {

    private static final int ROW = 12;

    private static final GradeCorridors.Room HIGH = new GradeCorridors.Room(0, 10, 5, 15, 70);
    private static final GradeCorridors.Room LOW = new GradeCorridors.Room(15, 10, 20, 15, 64);

    /** A coluna é da mais perto; no meio exato, da mais baixa, com as construções em qualquer ordem. */
    @Test
    void theNearestOwnsTheColumnAndTheLowestWinsATie() {
        for (List<GradeCorridors.Room> rooms : List.of(List.of(HIGH, LOW), List.of(LOW, HIGH))) {
            int[][] owner = GradeOwners.of(60, 30, rooms).owner();

            assertEquals(HIGH, rooms.get(owner[9][ROW]));
            assertEquals(LOW, rooms.get(owner[10][ROW]), "a coluna do meio é da mais baixa");
            assertEquals(LOW, rooms.get(owner[11][ROW]));
        }
    }

    /** O vão vai até as distâncias às duas construções somarem 49; dali em diante só valem os 16 blocos de cada uma. */
    @Test
    void theGapEndsWhereTheTwoDistancesPassFortyNine() {
        GradeOwners owners = GradeOwners.of(60, 30, List.of(HIGH, LOW));

        assertTrue(owners.gap()[37][ROW]);
        assertEquals(17, owners.away()[37][ROW]);
        assertFalse(owners.gap()[38][ROW]);
        assertEquals(CutLimit.NONE, owners.away()[38][ROW]);
        assertEquals(GradeOwners.NOBODY, owners.owner()[38][ROW]);
    }

    /** Uma construção sozinha não tem vão, e é dona de 16 blocos em volta. */
    @Test
    void aLoneBuildingOwnsSixteenBlocks() {
        GradeOwners owners = GradeOwners.of(60, 30, List.of(HIGH));

        assertEquals(0, owners.owner()[21][ROW]);
        assertEquals(16, owners.away()[21][ROW]);
        assertEquals(0, owners.away()[3][ROW]);
        assertFalse(owners.gap()[10][ROW]);
        assertEquals(GradeOwners.NOBODY, owners.owner()[22][ROW]);
    }
}
