package com.villagecolony.fabric.integration;

import com.villagecolony.core.construction.model.FreeGround;
import com.villagecolony.core.type.Side;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Regra 456 (G5 B do jogo da 0.4.209 no deserto): a distância do sino decide antes da rua. */
class FreeZoneOrderTest {

    private static FreeZoneSearch.Choice lot(int x, boolean far, double score) {
        return new FreeZoneSearch.Choice(List.of(),
                new FreeGround.Candidate(x, 0, 8, 8, Side.SOUTH, x, 9, far ? 20 : 1, 64, score), far);
    }

    @Test
    void aFreeLotNearTheBellComesBeforeARoadsideLotFarAway() {
        FreeZoneSearch.Choice roadsideFar = lot(110, false, 115);
        FreeZoneSearch.Choice freeNear = lot(16, true, 40);

        assertEquals(List.of(freeNear, roadsideFar), FreeZoneSearch.nearestFirst(List.of(roadsideFar, freeNear), 0, 0),
                "Regra 456: o lote de frente para a rua a 114 blocos venceu o lote livre a 20 do sino");
    }

    @Test
    void inTheSameBandTheRoadsideLotWins() {
        FreeZoneSearch.Choice roadside = lot(20, false, 30);
        FreeZoneSearch.Choice free = lot(18, true, 25);

        assertEquals(List.of(roadside, free), FreeZoneSearch.nearestFirst(List.of(free, roadside), 0, 0),
                "Regra 456: na mesma faixa de distância, o lote de frente para a rua vem primeiro");
    }
}
