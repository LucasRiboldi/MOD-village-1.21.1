package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.BlockProtection;
import com.villagecolony.fabric.integration.Cuttings;
import com.villagecolony.fabric.integration.EditLedger;
import com.villagecolony.fabric.world.OwnStairs;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * O vão da casa de entrada rebaixada — Regra 758. As peças dela que ficam abaixo da rua tomam o lugar do terreno durante a obra
 * ({@link BuriedPieces#mayReplaceGround}); o vão entre elas só é cavado quando a casa fecha, para ninguém cair na cova. A
 * terra vai para os baús públicos.
 */
final class SunkenRooms {

    private SunkenRooms() {
    }

    /** Tira o chão natural do vão desta casa, antes de ela entrar no registro; quantos blocos saíram. */
    static int open(ServerWorld world, Building house) {
        Map<Item, Integer> taken = new LinkedHashMap<>();

        for (BlockPos at : OwnStairs.roomBelowTheStreet(world, house)) {
            BlockState state = world.getBlockState(at);

            if (!state.isAir() && WorldTerrain.isNaturalGround(state) && BlockProtection.mayBuildOver(world, at, state)) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
                EditLedger.mod(world, at, Blocks.AIR.getDefaultState(), "obra"); // Regra 345
                taken.merge(state.isOf(Blocks.GRASS_BLOCK) ? Items.DIRT : state.getBlock().asItem(), 1, Integer::sum);
            }
        }

        if (!taken.isEmpty()) {
            Cuttings.keep(world, house.colonyId(), MinecraftTypeAdapter.toBlockPos(house.min()), taken);
            VillageColonyMod.LOGGER.info("VC_SUNKEN_ROOM colony={} at={} dug={} rule=758", house.colonyId().toString().substring(0, 8),
                    house.min(), taken.values().stream().mapToInt(Integer::intValue).sum());
        }

        return taken.values().stream().mapToInt(Integer::intValue).sum();
    }
}
