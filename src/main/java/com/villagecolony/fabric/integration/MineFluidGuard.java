package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.brain.MineArea;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.fluid.Fluid;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/** Regra 580, ADR-089. O líquido consulta a planta publicada antes dos tiques de fluido. */
public final class MineFluidGuard {
    private static List<MineArea.DrySpace> spaces = List.of();

    private MineFluidGuard() {
    }

    public static void register() {
        ServerMemory.register(MineFluidGuard.class, () -> spaces = List.of());
        ServerTickEvents.START_WORLD_TICK.register(world -> {
            if (world.getRegistryKey().equals(World.OVERWORLD)) {
                refresh();
            }
        });
    }

    private static void refresh() {
        List<MineArea.DrySpace> current = new ArrayList<>();
        for (Mine mine : VillageColonyMod.MINES.all()) {
            current.add(MineArea.drySpace(mine));
            for (Mine.Retired site : mine.retired()) {
                current.add(MineArea.drySpace(site.layout()));
            }
        }
        spaces = List.copyOf(current);
    }

    public static boolean blocks(BlockView world, BlockPos destination, Fluid fluid) {
        if (spaces.isEmpty() || !(world instanceof ServerWorld serverWorld)
                || !serverWorld.getRegistryKey().equals(World.OVERWORLD)
                || !(fluid.isIn(FluidTags.WATER) || fluid.isIn(FluidTags.LAVA))) {
            return false;
        }
        for (MineArea.DrySpace space : spaces) {
            if (space.contains(destination)) {
                return true;
            }
        }
        return false;
    }
}
