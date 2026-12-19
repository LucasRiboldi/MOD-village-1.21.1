package com.villagecolony.fabric.work;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MineFarCostTest {

    private static final BlockPos CENTER = new BlockPos(-413, 64, 135);

    /** Nota 17 do jogo da 0.4.268: a mina mudou para 170 blocos do sino, e o mineiro ficou preso a caminho. */
    @Test
    void theMouthNearTheVillageBeatsTheBestHillFarAway() {
        int far = MineEdge.score(MineEdge.WATER_LOOK, MineEdge.HILL_CAP)
                - MineEdge.farCost(CENTER, new BlockPos(-583, 77, 207));
        int near = MineEdge.score(6, 0) - MineEdge.farCost(CENTER, new BlockPos(-413, 64, 227));

        assertTrue(near > far, "Regra 549: venceu a boca longe (" + far + " contra " + near + ")");
        assertEquals(0, MineEdge.farCost(CENTER, CENTER.add(MineEdge.NEAR_CENTER, 0, 0)));
    }

    @Test
    void nobodyClimbsForMoreThanADay() {
        assertFalse(ClimbOut.isOverdue(1_000, 1_000 + ClimbOut.LONGEST));
        assertTrue(ClimbOut.isOverdue(1_000, 1_001 + ClimbOut.LONGEST), "Regra 548: a fuga passou de um dia");
    }
}
