package com.villagecolony.data.save;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.DynamicRegistryManager;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Regra 724: os dias somados voltam com o mundo. */
class ColonyDaySavedDataTest {

    @Test
    void theAddedDaysComeBackWithTheWorld() {
        ColonyDaySavedData before = ColonyDaySavedData.readNbt(new NbtCompound(), DynamicRegistryManager.EMPTY);

        before.count().observe(13_000);
        before.count().observe(1_000);

        ColonyDaySavedData after = ColonyDaySavedData.readNbt(before.writeNbt(new NbtCompound(), DynamicRegistryManager.EMPTY),
                DynamicRegistryManager.EMPTY);

        assertEquals(1, after.count().dayOf(1_000));
    }

    @Test
    void aBrokenFileStartsAtTheDayOfTheGame() {
        NbtCompound broken = new NbtCompound();
        broken.putLong("added", -5);

        assertEquals(2, ColonyDaySavedData.readNbt(broken, DynamicRegistryManager.EMPTY).count().dayOf(48_000));
    }
}
