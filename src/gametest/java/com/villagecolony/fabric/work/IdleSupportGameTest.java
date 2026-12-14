package com.villagecolony.fabric.work;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ChestWithdrawer;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.UUID;

public class IdleSupportGameTest implements FabricGameTest {

    /** Regra 480: o saldo da troca conserva uma unidade de estoque por produto. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "idle_support")
    public void stockExchangeConsumesOnePhysicalItemPerProduct(TestContext context) {
        var world = context.getWorld();
        var pos = context.getAbsolutePos(new BlockPos(2, 2, 2));
        world.setBlockState(pos, Blocks.CHEST.getDefaultState());
        var at = MinecraftTypeAdapter.toColonyPos(pos);
        var colony = Colony.create(UUID.randomUUID(), at);
        var chests = List.of(at);

        ChestDepositor.deposit(world, at, Items.DIRT, 5);
        ChestDepositor.deposit(world, at, Items.STONE, 7);
        context.assertTrue(StockExchange.exchange(world, colony, chests, Items.SANDSTONE, 2) == 2,
                "dois arenitos devem consumir duas terras");
        context.assertTrue(StockExchange.exchange(world, colony, chests, Items.PODZOL, 1) == 1,
                "podzol deve consumir uma terra");
        context.assertTrue(StockExchange.exchange(world, colony, chests, Items.DIRT, 1) == 1,
                "terra deve consumir um bloco de solo");
        context.assertTrue(StockExchange.exchange(world, colony, chests, Items.COBBLESTONE, 2) == 2,
                "dois pedregulhos devem consumir duas pedras");
        context.assertTrue(StockExchange.exchange(world, colony, chests, Items.RAW_COPPER, 3) == 3,
                "três minérios devem consumir três pedras");
        context.assertTrue(ChestWithdrawer.countIn(world, at, Items.DIRT) == 3, "saldo de terra incorreto");
        context.assertTrue(ChestWithdrawer.countIn(world, at, Items.STONE) == 2, "saldo de pedra incorreto");
        context.assertTrue(ChestWithdrawer.countIn(world, at, Items.COBBLESTONE) == 2, "saldo de pedregulho incorreto");
        context.assertTrue(ChestWithdrawer.countIn(world, at, Items.RAW_COPPER) == 3, "saldo de minério incorreto");

        var chest = (ChestBlockEntity) world.getBlockEntity(pos);
        for (int slot = 0; slot < chest.size(); slot++) {
            if (chest.getStack(slot).isEmpty()) chest.setStack(slot, new ItemStack(Items.STICK, 64));
        }
        context.assertTrue(StockExchange.exchange(world, colony, chests, Items.REDSTONE, 1) == 0,
                "não deve trocar se o produto não couber");
        context.assertTrue(ChestWithdrawer.countIn(world, at, Items.STONE)
                + ChestWithdrawer.countIn(world, at, Items.COBBLESTONE) == 4, "baú cheio perdeu rocha");
        context.complete();
    }

    /** Regra 481: o prazo trava a volta ao ofício até completar doze minutos. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "idle_support")
    public void aLevelingShiftReservesTwelveMinutes(TestContext context) {
        var villager = context.spawnEntity(EntityType.VILLAGER, new BlockPos(2, 2, 2));
        long now = context.getWorld().getTime();
        long until = LevelingShift.begin(villager, now);

        context.assertTrue(until - now == 14_400, "doze minutos equivalem a 14.400 tiques");
        context.assertTrue(LevelingShift.isActive(villager, now), "turno deve começar imediatamente");
        context.assertTrue(LevelingShift.isActive(villager, until - 1), "turno não pode liberar o ofício antes do prazo");
        context.assertFalse(LevelingShift.isActive(villager, until), "ofício deve ficar disponível após o prazo");
        context.complete();
    }
}
