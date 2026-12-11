package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regra 467, ADR-079 item 9: o volume planejado da mina circular vai da boca ao último nível, com os quatro salões de
 * cada nível e a casca de 1 bloco; a superfície longe da boca fica fora.
 */
class MineVolumeTest {

    private static final ColonyPos MOUTH = new ColonyPos(40, 80, -12);

    private static final int RUN = 10;

    @Test
    void everyLevelWithItsFourHallsIsInside() {
        MineShaft top = MineShaft.opening(MOUTH, Side.SOUTH, RUN);
        MineVolume volume = MineVolume.circle(top);
        MineShaft level = top;
        int levels = 0;

        while (true) {
            levels++;
            for (int index = 0; index < level.carved(); index++) {
                assertTrue(volume.contains(level.positionAt(index)),
                        "nível " + levels + ": falta a escada em " + level.positionAt(index));
            }
            MineShaft arm = level;
            for (int side = 0; side < Mine.ARMS; side++) {
                ColonyPos hall = arm.positionAt(arm.armEnd() - 1);
                assertTrue(volume.contains(hall), "nível " + levels + ": falta o salão " + arm.gallery() + " em " + hall);
                arm = arm.turned();
            }
            if (!level.mayDeepen()) {
                break;
            }
            level = level.deepened();
        }

        assertTrue(levels >= 4, "a mina de y=80 desce só " + levels + " níveis");
    }

    @Test
    void theShellOfOneBlockIsInsideAndTheNextIsNot() {
        MineShaft top = MineShaft.opening(MOUTH, Side.SOUTH, RUN);
        MineVolume volume = MineVolume.circle(top);
        // O primeiro degrau da descida reta: pés um abaixo da boca, três de altura livre.
        ColonyPos step = new ColonyPos(MOUTH.x(), MOUTH.y() - 1, MOUTH.z() + 1);

        assertTrue(volume.contains(step), "o primeiro degrau ficou fora do volume");
        assertTrue(volume.contains(new ColonyPos(step.x(), step.y() + MineStair.HEADROOM, step.z())),
                "a casca acima do primeiro degrau ficou fora");
        assertFalse(volume.contains(new ColonyPos(step.x(), step.y() + MineStair.HEADROOM + 1, step.z())),
                "dois blocos acima do primeiro degrau ainda contam como mina");
    }

    @Test
    void theSurfaceAroundTheMouthIsOutside() {
        MineVolume volume = MineVolume.circle(MineShaft.opening(MOUTH, Side.SOUTH, RUN));

        for (int dx = -30; dx <= 30; dx++) {
            for (int dz = -30; dz <= 60; dz++) {
                ColonyPos surface = new ColonyPos(MOUTH.x() + dx, MOUTH.y() + 3, MOUTH.z() + dz);
                assertFalse(volume.contains(surface), "a superfície em " + surface + " conta como mina");
            }
        }
    }

    @Test
    void knownCellsMakeAVolumeToo() {
        ColonyPos cell = new ColonyPos(0, 30, 0);
        MineVolume volume = MineVolume.of(List.of(cell));

        assertTrue(volume.contains(cell));
        assertTrue(volume.contains(new ColonyPos(1, 30, 0)));
        assertFalse(volume.contains(new ColonyPos(1, 31, 0)), "a diagonal não é casca");
        assertFalse(MineVolume.of(List.of()).contains(cell));
    }
}
