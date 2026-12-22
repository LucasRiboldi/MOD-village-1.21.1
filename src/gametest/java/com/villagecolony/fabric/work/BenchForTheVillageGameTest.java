package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.content.ModContent;
import com.villagecolony.fabric.integration.BenchPresence;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/** Regra 529: as passivas das bancadas valem sem o jogador perto e servem só à vila. */
public class BenchForTheVillageGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bench_village_runs", tickLimit = 20)
    public void thePassivesRunWithoutThePlayer(TestContext context) {
        Colony colony = Colony.create(UUID.randomUUID(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(4, 2, 4))));
        long now = context.getWorld().getTime();

        context.assertFalse(colony.isAttended(now), "a colônia do teste não tem jogador dentro");
        context.assertTrue(BenchPassives.runs(context.getWorld(), colony, now),
                "a bancada devia agir com a vila carregada, mesmo sem o jogador dentro");

        colony.setLifecycle(com.villagecolony.core.colony.model.ColonyLifecycle.DORMANT);
        context.assertFalse(BenchPassives.runs(context.getWorld(), colony, now), "vila dormente não age");

        context.complete();
    }

    // O jogador de teste no mundo só existe por este método, marcado para sair numa versão futura.
    @SuppressWarnings("removal")
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bench_village_mend", tickLimit = 20)
    public void theBenchMendsTheVillagerNotThePlayer(TestContext context) {
        BlockPos bench = new BlockPos(2, 2, 2);
        context.setBlockState(bench, ModContent.CARPENTER_BENCH);
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(bench)));
        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, new BlockPos(3, 2, 3));
        ServerPlayerEntity player = context.createMockCreativeServerPlayerInWorld();

        try {
            villager.setAiDisabled(true);
            ItemStack axe = new ItemStack(Items.IRON_AXE);
            axe.setDamage(10);
            villager.equipStack(EquipmentSlot.MAINHAND, axe);

            BlockPos stand = context.getAbsolutePos(new BlockPos(4, 2, 4));
            player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 0, 0);
            ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
            pickaxe.setDamage(10);
            player.getInventory().setStack(0, pickaxe);
            BenchPresence.forget(colony.id());

            BenchPassives.repair(context.getWorld(), colony, ProfessionType.CARPENTER, false);

            context.assertTrue(villager.getMainHandStack().getDamage() == 9,
                    "o machado do aldeão devia ganhar um ponto, está em " + villager.getMainHandStack().getDamage());
            context.assertTrue(player.getInventory().getStack(0).getDamage() == 10,
                    "a picareta do jogador não é da vila, mas foi consertada");
        } finally {
            BenchPresence.forget(colony.id());
            context.getWorld().getServer().getPlayerManager().remove(player);
            villager.discard();
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bench_village_furnaces", tickLimit = 20)
    public void theForgeSpeedsOnlyTheColonyFurnaces(TestContext context) {
        Colony colony = Colony.create(UUID.randomUUID(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(5, 2, 5))));
        BlockPos forge = new BlockPos(1, 2, 9);
        BlockPos players = new BlockPos(3, 2, 3);
        BlockPos colonys = new BlockPos(7, 2, 7);
        VillageColonyMod.COLONIES.register(colony);

        try {
            context.setBlockState(forge, ModContent.BLACKSMITH_FORGE);
            context.setBlockState(players, Blocks.FURNACE);
            context.setBlockState(colonys, Blocks.FURNACE);
            VillageColonyMod.BUILDINGS.register(new Building(UUID.randomUUID(), colony.id(), ResourceId.vanilla("hut"),
                    MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(colonys.add(-1, -1, -1))),
                    MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(colonys.add(1, 1, 1)))));
            BenchPresence.forget(colony.id());

            List<BlockPos> found = BenchUpkeep.furnacesNear(context.getWorld(), colony);

            context.assertTrue(found.contains(context.getAbsolutePos(colonys)), "a fornalha da casa da vila não foi achada");
            context.assertTrue(found.contains(context.getAbsolutePos(forge)), "a própria forja é fornalha da vila");
            context.assertFalse(found.contains(context.getAbsolutePos(players)),
                    "a fornalha solta, fora das casas da vila, é do jogador e não acelera");
        } finally {
            BenchPresence.forget(colony.id());
            VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
            VillageColonyMod.COLONIES.remove(colony.id());
        }

        context.complete();
    }

    /** Regra 532, emenda: o fogo automático vale também na vila sem bancada do fundidor. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bench_village_fire", tickLimit = 20)
    public void theVillageFurnacesAreFoundWithoutTheForge(TestContext context) {
        Colony colony = Colony.create(UUID.randomUUID(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(5, 2, 5))));
        BlockPos players = new BlockPos(3, 2, 3);
        BlockPos colonys = new BlockPos(7, 2, 7);
        VillageColonyMod.COLONIES.register(colony);

        try {
            context.setBlockState(players, Blocks.FURNACE);
            context.setBlockState(colonys, Blocks.FURNACE);
            VillageColonyMod.BUILDINGS.register(new Building(UUID.randomUUID(), colony.id(), ResourceId.vanilla("hut"),
                    MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(colonys.add(-1, -1, -1))),
                    MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(colonys.add(1, 1, 1)))));

            List<BlockPos> found = BenchUpkeep.villageFurnaces(context.getWorld(), colony);

            context.assertTrue(found.contains(context.getAbsolutePos(colonys)), "a fornalha da casa da vila não foi achada");
            context.assertFalse(found.contains(context.getAbsolutePos(players)),
                    "a fornalha solta é do jogador: segue pedindo combustível");
        } finally {
            VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
            VillageColonyMod.COLONIES.remove(colony.id());
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bench_village_cut", tickLimit = 20)
    public void theMasonBenchCutsTheStoneTheBuildWaitsFor(TestContext context) {
        BlockPos chestAt = new BlockPos(2, 2, 2);
        context.setBlockState(chestAt, Blocks.CHEST);
        var world = context.getWorld();
        List<com.villagecolony.core.type.ColonyPos> chests =
                List.of(MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(chestAt)));
        com.villagecolony.fabric.integration.ChestDepositor.deposit(world, chests.getFirst(), Items.COBBLESTONE, 3);

        context.assertFalse(BenchUpkeep.cutOne(world, chests, java.util.Map.of(Items.OAK_PLANKS, 4)),
                "tábua não sai do cortador");
        context.assertTrue(BenchUpkeep.cutOne(world, chests, java.util.Map.of(Items.COBBLESTONE_STAIRS, 4)),
                "a escada de pedregulho que a obra espera devia sair do cortador (Regra 531)");
        context.assertTrue(com.villagecolony.fabric.integration.ColonyChests.countIn(world, chests, Items.COBBLESTONE_STAIRS) == 1
                        && com.villagecolony.fabric.integration.ColonyChests.countIn(world, chests, Items.COBBLESTONE) == 2,
                "um pedregulho vira uma escada por passagem");

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bench_village_builder", tickLimit = 20)
    public void theBuilderBenchHurriesEveryTwentySeconds(TestContext context) {
        context.assertTrue(BenchPassives.hurriesAt(400) && BenchPassives.hurriesAt(800) && BenchPassives.hurriesAt(1200),
                "a obra devia ganhar um bloco a mais a cada 20 s (Regra 536)");
        context.assertFalse(BenchPassives.hurriesAt(600), "fora do ritmo de 20 s não apressa");

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bench_village_mason_stone", tickLimit = 20)
    public void theMineStoneGoesToTheMasonChest(TestContext context) {
        // Longe das outras arenas: a busca de bancada alcança as vizinhas.
        var world = context.getWorld();
        BlockPos chestAt = context.getAbsolutePos(BlockPos.ORIGIN).add(-4_600_000, 100, 4_600_000);
        BlockPos benchAt = chestAt.add(5, 0, 5);
        world.getChunk(chestAt);
        world.setBlockState(chestAt, Blocks.CHEST.getDefaultState());
        com.villagecolony.core.type.ColonyPos chest = MinecraftTypeAdapter.toColonyPos(chestAt);
        Colony colony = Colony.create(UUID.randomUUID(), chest);
        UUID mason = UUID.randomUUID();
        VillageColonyMod.COLONIES.register(colony);
        VillageColonyMod.WORKERS.register(mason, colony.id()).assign(ProfessionType.MASON);
        VillageColonyMod.STORAGES.register(com.villagecolony.core.storage.model.WorkerStorage.of(mason, chest));
        BenchPresence.forget(colony.id());

        try {
            ItemStack before = MinerHaul.toTheMason(context.getWorld(), colony.id(), new ItemStack(Items.COBBLESTONE, 10));
            context.assertTrue(before.getCount() == 10, "sem a bancada do mineiro a pedra fica com ele");

            world.setBlockState(benchAt, ModContent.MINER_BENCH.getDefaultState());
            BenchPresence.forget(colony.id());

            ItemStack ore = MinerHaul.toTheMason(context.getWorld(), colony.id(), new ItemStack(Items.RAW_IRON, 3));
            ItemStack stone = MinerHaul.toTheMason(context.getWorld(), colony.id(), new ItemStack(Items.COBBLESTONE, 10));

            context.assertTrue(ore.getCount() == 3, "minério não é pedra: fica com o mineiro");
            context.assertTrue(stone.isEmpty() && com.villagecolony.fabric.integration.ColonyChests.countIn(
                            context.getWorld(), List.of(chest), Items.COBBLESTONE) == 10,
                    "a pedra da mina devia ir ao baú do pedreiro (Regra 536)");
        } finally {
            world.setBlockState(benchAt, Blocks.AIR.getDefaultState());
            world.setBlockState(chestAt, Blocks.AIR.getDefaultState());
            BenchPresence.forget(colony.id());
            VillageColonyMod.STORAGES.remove(mason);
            VillageColonyMod.WORKERS.remove(mason);
            VillageColonyMod.COLONIES.remove(colony.id());
        }

        context.complete();
    }
}
