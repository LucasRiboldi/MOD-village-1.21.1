package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A boca em escada reta (Regra 426) continua ligada ao nível de baixo e inteira dentro do próprio nível. */
class MineOpeningLevelTest {

    private static final ColonyPos MOUTH = new ColonyPos(40, 64, 40);

    @Test
    void theStraightMouthIsFoundAsTheStairToTheNextLevel() {
        for (Side descent : Side.values()) {
            MineShaft opening = MineShaft.straightOpening(MOUTH, descent);

            assertEquals(Optional.of(opening), MineBranchStairs.between(MOUTH, opening.deepened().entry()),
                    descent + ": a escada entre a boca e o nível de baixo devia ser a reta");
            MineShaft spiral = opening.deepened();
            assertEquals(Optional.of(spiral), MineBranchStairs.between(spiral.entry(), spiral.deepened().entry()),
                    descent + ": os níveis de baixo seguem em caracol");
        }
    }

    @Test
    void everyCellOfTheMouthLevelIsInsideTheLevel() {
        int farthest = 0;
        for (Side descent : Side.values()) {
            for (MineShaft level : new MineShaft[] {MineShaft.straightOpening(MOUTH, descent), MineShaft.from(MOUTH, descent)}) {
                BlockPos entry = MinecraftTypeAdapter.toBlockPos(level.entry());
                MineShaft arm = level;
                for (int index = 0; index < Mine.ARMS; index++) {
                    for (ColonyPos cell : arm.plannedCells()) {
                        farthest = Math.max(farthest, Math.max(Math.abs(cell.x() - MOUTH.x()),
                                Math.abs(cell.z() - MOUTH.z())));
                        assertTrue(MineEntrance.insideTheLevel(MinecraftTypeAdapter.toBlockPos(cell), entry),
                                descent + (level.straight() ? " reta" : " caracol") + ": célula fora do nível em "
                                        + cell);
                    }
                    arm = arm.turned();
                }
            }
        }
        assertTrue(farthest <= MineEntrance.LEVEL_REACH, "o alcance do nível cobre a célula mais longe: " + farthest);
    }
}
