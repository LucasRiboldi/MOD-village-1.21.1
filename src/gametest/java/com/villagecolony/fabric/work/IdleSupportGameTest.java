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

    /** Regra 625: a ajuda começa com trinta segundos sem pedido e para enquanto o trabalhador tem um. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "leveling_shift_ends", tickLimit = 20)
    public void theLevelingShiftEndsWithAnOrder(TestContext context) {
        var world = context.getWorld();
        var villager = context.spawnEntity(EntityType.VILLAGER, new BlockPos(2, 2, 2));
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(villager.getBlockPos()));
        var order = com.villagecolony.VillageColonyMod.TASKS.create(colony.id(),
                com.villagecolony.core.task.model.TaskType.COLLECT_WOOD,
                com.villagecolony.core.task.model.TaskPriority.PRODUCTION,
                com.villagecolony.core.type.ResourceType.OAK_LOG, 4);

        try {
            context.assertTrue(LevelingShift.IDLE_BEFORE_SHIFT == 600, "trinta segundos equivalem a 600 tiques");
            LevelingShift.begin(villager, world.getTime());
            order.reserveFor(villager.getUuid());
            LevelingShift.pass(world, colony, villager, false);
            context.assertFalse(LevelingShift.isActive(villager, world.getTime()), "com pedido na mão o turno para");
        } finally {
            com.villagecolony.VillageColonyMod.TASKS.remove(order.id());
            villager.discard();
        }
        context.complete();
    }

    /** Regra 763: o pedido rápido só interrompe o turno; terminado ele, o profissional volta ao chão sem esperar trinta segundos. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "leveling_shift_ends", tickLimit = 20)
    public void theLevelingShiftComesBackAfterAShortOrder(TestContext context) {
        var world = context.getWorld();
        var villager = context.spawnEntity(EntityType.VILLAGER, new BlockPos(2, 2, 2));
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(villager.getBlockPos()));
        var order = com.villagecolony.VillageColonyMod.TASKS.create(colony.id(),
                com.villagecolony.core.task.model.TaskType.CRAFT_STONE_MATERIAL,
                com.villagecolony.core.task.model.TaskPriority.PRODUCTION,
                com.villagecolony.core.type.ResourceType.DIRT, 1);

        try {
            LevelingShift.begin(villager, world.getTime());
            order.reserveFor(villager.getUuid());
            LevelingShift.pass(world, colony, villager, false);
            context.assertFalse(LevelingShift.isActive(villager, world.getTime()), "com pedido na mão ele é do ofício");
            com.villagecolony.VillageColonyMod.TASKS.remove(order.id());
            context.assertTrue(LevelingShift.isActive(villager, world.getTime()),
                    "Regra 763: o pedido de uma peça acabou com o turno de doze minutos");
        } finally {
            com.villagecolony.VillageColonyMod.TASKS.remove(order.id());
            villager.discard();
        }
        context.complete();
    }

    /** Regra 763: o pedido de poucos segundos não zera a espera de trinta segundos antes do turno; o demorado zera. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "leveling_shift_ends", tickLimit = 20)
    public void aShortOrderDoesNotRestartTheIdleWait(TestContext context) {
        UUID mason = UUID.randomUUID();

        for (long now = 1_000; now <= 1_300; now += 20) {
            LevelingShift.idleAt(mason, now);
        }
        for (long now = 1_300 + LevelingShift.SHORT_ORDER; now <= 1_640 + LevelingShift.SHORT_ORDER; now += 20) {
            LevelingShift.idleAt(mason, now);
        }
        context.assertTrue(LevelingShift.idleFor(mason) >= LevelingShift.IDLE_BEFORE_SHIFT,
                "Regra 763: o pedido rápido zerou a espera, contada em " + LevelingShift.idleFor(mason));

        LevelingShift.idleAt(mason, 9_000);
        context.assertTrue(LevelingShift.idleFor(mason) == 0, "o trabalho demorado devia recomeçar a espera");
        context.complete();
    }

    /** Regra 481: o prazo vale enquanto não abre pedido do ofício (Regra 625). */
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
