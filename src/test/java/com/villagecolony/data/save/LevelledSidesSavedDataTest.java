package com.villagecolony.data.save;

import com.villagecolony.core.construction.model.GradeSides;
import com.villagecolony.core.construction.model.LevelledSides;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 690 (ADR-095): o lado nivelado sobrevive ao carregar o mundo. */
class LevelledSidesSavedDataTest {

    private static final LevelledSides.Side SIDE = new LevelledSides.Side(-12, 40, -6, 47, 71, GradeSides.Face.WEST);

    @Test
    void theFinishedSidesComeBackWithTheWorld() {
        UUID colony = UUID.randomUUID();
        LevelledSidesSavedData data = new LevelledSidesSavedData();

        data.sides().finish(colony, SIDE, 12);

        LevelledSidesSavedData read = LevelledSidesSavedData.readNbt(data.writeNbt(new NbtCompound(), null), null);

        assertEquals(Map.of(colony, Map.of(SIDE, 12L)), read.sides().all());
    }

    @Test
    void aBrokenEntryIsDropped() {
        LevelledSidesSavedData data = new LevelledSidesSavedData();

        data.sides().finish(UUID.randomUUID(), SIDE, 12);

        NbtCompound nbt = data.writeNbt(new NbtCompound(), null);

        nbt.getList(LevelledSidesSavedData.SIDES, NbtElement.COMPOUND_TYPE).getCompound(0).putString("face", "UP");

        assertTrue(LevelledSidesSavedData.readNbt(nbt, null).sides().all().isEmpty());
    }
}
