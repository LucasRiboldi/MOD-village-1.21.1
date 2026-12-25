package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.PublicChests;
import net.minecraft.block.Blocks;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.item.Item;
import net.minecraft.server.world.ServerWorld;

import java.util.UUID;

/** A lã da tosquia: a cor de cada ovelha e onde ela é guardada. */
final class ShepherdWool {

    private ShepherdWool() {
    }

    /**
     * Guarda a lã no baú do pastor e, sem lugar ali, nos baús da vila (Regra 678), como o lenhador faz com a tora.
     *
     * @return quanto não coube em nenhum
     */
    static int store(ServerWorld world, UUID colonyId, ColonyPos chest, Item wool, int amount) {
        int left = PublicChests.store(world, colonyId, MinecraftTypeAdapter.toBlockPos(chest), wool,
                ChestDepositor.deposit(world, chest, wool, amount));

        if (left > 0) {
            VillageColonyMod.LOGGER.warn(
                    "Chest of shepherd at {} and the village chests filled up — {} of {} lost", chest, left, amount);
        }

        return left;
    }

    /**
     * A lã da cor desta ovelha. A tabela é a do jogo: contar só a branca ignoraria o rebanho preto, e a meta nunca
     * fecharia.
     */
    static Item of(SheepEntity sheep) {
        return switch (sheep.getColor()) {
            case WHITE -> Blocks.WHITE_WOOL.asItem();
            case ORANGE -> Blocks.ORANGE_WOOL.asItem();
            case MAGENTA -> Blocks.MAGENTA_WOOL.asItem();
            case LIGHT_BLUE -> Blocks.LIGHT_BLUE_WOOL.asItem();
            case YELLOW -> Blocks.YELLOW_WOOL.asItem();
            case LIME -> Blocks.LIME_WOOL.asItem();
            case PINK -> Blocks.PINK_WOOL.asItem();
            case GRAY -> Blocks.GRAY_WOOL.asItem();
            case LIGHT_GRAY -> Blocks.LIGHT_GRAY_WOOL.asItem();
            case CYAN -> Blocks.CYAN_WOOL.asItem();
            case PURPLE -> Blocks.PURPLE_WOOL.asItem();
            case BLUE -> Blocks.BLUE_WOOL.asItem();
            case BROWN -> Blocks.BROWN_WOOL.asItem();
            case GREEN -> Blocks.GREEN_WOOL.asItem();
            case RED -> Blocks.RED_WOOL.asItem();
            case BLACK -> Blocks.BLACK_WOOL.asItem();
        };
    }
}
