package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.UUID;

/** Uma casa registrada com porta: a entrada de que o grafo planejado nasce (ADR-065, Regra 436). */
final class TestHouse {

    private TestHouse() {
    }

    /** Registra a casa de {@code min} a {@code max} e põe a porta em {@code door}, de frente para o norte (z − 1). */
    static Building north(ServerWorld world, UUID colonyId, BlockPos min, BlockPos max, BlockPos door) {
        Building building = new Building(UUID.randomUUID(), colonyId, ResourceId.vanilla("village/plains/houses/test_house"),
                MinecraftTypeAdapter.toColonyPos(min), MinecraftTypeAdapter.toColonyPos(max), true);
        var lower = Blocks.OAK_DOOR.getDefaultState().with(DoorBlock.FACING, Direction.SOUTH);

        VillageColonyMod.BUILDINGS.register(building);
        world.setBlockState(door, lower.with(DoorBlock.HALF, DoubleBlockHalf.LOWER), 18);
        world.setBlockState(door.up(), lower.with(DoorBlock.HALF, DoubleBlockHalf.UPPER), 18);

        return building;
    }
}
