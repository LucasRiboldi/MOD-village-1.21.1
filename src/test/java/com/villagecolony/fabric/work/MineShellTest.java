package com.villagecolony.fabric.work;

import net.minecraft.Bootstrap;
import net.minecraft.SharedConstants;
import net.minecraft.block.Block;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 427: a parede da mina é de pedras mescladas, fixas pela posição, e muda de família em y=0. */
class MineShellTest {

    @BeforeAll
    static void boot() {
        SharedConstants.createGameVersion();
        Bootstrap.initialize();
    }

    @Test
    void theWallMixesThreeStonesAboveZeroAndThreeDeepOnesBelow() {
        Map<Block, Integer> upper = new HashMap<>();
        Map<Block, Integer> deep = new HashMap<>();

        for (int x = 0; x < 12; x++) {
            for (int z = 0; z < 12; z++) {
                upper.merge(MineShell.stoneAt(new BlockPos(x, 20 + z % 3, z)), 1, Integer::sum);
                deep.merge(MineShell.stoneAt(new BlockPos(x, -30 - z % 3, z)), 1, Integer::sum);
            }
        }

        assertEquals(MineShell.UPPER.size(), upper.size(), "acima de y=0 a parede devia usar as três: " + upper);
        assertTrue(MineShell.UPPER.containsAll(upper.keySet()), "acima de y=0 só pedra, pedregulho e andesito");
        assertEquals(MineShell.DEEP.size(), deep.size(), "abaixo de y=0 a parede devia usar as três: " + deep);
        assertTrue(MineShell.DEEP.containsAll(deep.keySet()), "abaixo de y=0 só ardósia, pedregulho dela e tufo");
        upper.values().forEach(count -> assertTrue(count < 144 * 6 / 10, "uma pedra só tomou a parede: " + upper));
        assertTrue(MineShell.UPPER.contains(MineShell.stoneAt(new BlockPos(5, 0, 5))), "y=0 é da família de cima");
        assertTrue(MineShell.DEEP.contains(MineShell.stoneAt(new BlockPos(5, -1, 5))), "y=-1 é da família funda");
    }

    @Test
    void theSamePlaceAlwaysGetsTheSameStone() {
        BlockPos at = new BlockPos(1234, -17, -987);

        assertEquals(MineShell.stoneAt(at), MineShell.stoneAt(new BlockPos(1234, -17, -987)));
    }
}
