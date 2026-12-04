package com.villagecolony.fabric.integration;

import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.type.ColonyPos;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 411 (ADR-068): a faixa da borda vem antes, até dez blocos para fora; para dentro, até a metade do caminho. */
class EdgeLotSearchTest {

    /** Uma caixa de 81 por 81, com o centro na origem. */
    private static final VillageBounds BOX = new VillageBounds(-40, 60, -40, 40, 90, 40);

    private static final ColonyPos HOUSE = new ColonyPos(7, 6, 7);

    @Test
    @DisplayName("Regra 411: a busca anda da borda até dez blocos para fora antes de entrar na vila")
    void theEdgeBandComesFirstAndGoesTenBlocksOut() {
        List<Integer> rings = EdgeLotSearch.rings(BOX);

        assertEquals(0, rings.getFirst(), "a busca não começa na borda");
        int firstInward = rings.indexOf(rings.stream().filter(ring -> ring < 0).findFirst().orElseThrow());
        assertEquals(EdgeLotSearch.OUTSIDE, rings.get(firstInward - 1), "a faixa da borda não chega a dez blocos");
        assertTrue(rings.subList(0, firstInward).stream().allMatch(ring -> ring >= 0), "entrou antes da hora");
        assertTrue(rings.stream().allMatch(ring -> ring >= -EdgeLotSearch.innermost(BOX)),
                "a busca passou da metade do caminho até o centro");
        assertEquals(20, EdgeLotSearch.innermost(BOX));
    }

    @Test
    @DisplayName("Regra 411: o lote pode sair até dez blocos da borda, e não mais")
    void theLotMayGoTenBlocksOutsideAndNoFurther() {
        assertTrue(EdgeLotSearch.withinReach(BOX, new ColonyPos(-50, 64, 0), HOUSE), "dez blocos fora foi recusado");
        assertTrue(EdgeLotSearch.withinReach(BOX, new ColonyPos(36, 64, 0), HOUSE), "cruzar a borda foi recusado");
        assertFalse(EdgeLotSearch.withinReach(BOX, new ColonyPos(-51, 64, 0), HOUSE), "onze blocos fora passou");
        assertFalse(EdgeLotSearch.withinReach(BOX, new ColonyPos(45, 64, 0), HOUSE), "onze blocos fora passou");
    }

    @Test
    @DisplayName("Regra 411: o centro da vila nunca recebe o lote")
    void theCenterNeverTakesTheLot() {
        assertTrue(EdgeLotSearch.inCenter(BOX, new ColonyPos(-3, 64, -3), HOUSE), "o meio não é centro");
        assertTrue(EdgeLotSearch.inCenter(BOX, new ColonyPos(14, 64, 14), HOUSE), "a beira do centro não é centro");
        assertFalse(EdgeLotSearch.inCenter(BOX, new ColonyPos(21, 64, 0), HOUSE), "fora do centro virou centro");
        assertFalse(EdgeLotSearch.inCenter(BOX, new ColonyPos(-40, 64, -40), HOUSE), "o canto virou centro");
    }

    @Test
    @DisplayName("Regra 411: cada anel começa pelo ponto escolhido, o meio do lado mais longe da mina")
    void eachRingStartsAtTheChosenSide() {
        List<ColonyPos> path = EdgeLotSearch.path(BOX, 4, new ColonyPos(0, 64, -40));

        assertEquals(-44, path.getFirst().z(), "o anel não começou pelo lado norte");
        assertTrue(Math.abs(path.getFirst().x()) <= EdgeLotSearch.PATH_STEP, "o anel não começou pelo meio do lado");
        assertTrue(path.stream().allMatch(column -> Math.abs(column.x()) == 44 || Math.abs(column.z()) == 44),
                "o anel saiu do contorno");
    }
}
