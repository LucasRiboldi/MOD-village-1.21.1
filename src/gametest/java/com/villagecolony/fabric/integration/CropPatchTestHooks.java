package com.villagecolony.fabric.integration;

import net.minecraft.util.math.BlockPos;

import java.util.UUID;

/** Para os testes: a roça que a varredura já teria achado. */
public final class CropPatchTestHooks {

    private CropPatchTestHooks() {
    }

    public static void learn(UUID colonyId, BlockPos farmland) {
        CropPatch.learn(colonyId, farmland);
    }
}
