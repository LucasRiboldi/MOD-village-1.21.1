package com.villagecolony.fabric.event;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.integration.VillagerScanner;
import com.villagecolony.gametest.Arena;
import com.villagecolony.gametest.ColonyFixture;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.List;
import java.util.UUID;

/** A colônia não adota o aldeão do jogador (Regra 810, DEC-107). */
public class PlayerVillagersGameTest implements FabricGameTest {

    private static VillagerEntity villager(TestContext context, BlockPos at) {
        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, at);
        villager.setAiDisabled(true);
        return villager;
    }

    private static boolean registered(VillagerEntity villager) {
        return VillageColonyMod.WORKERS.isRegistered(villager.getUuid());
    }

    /** Uma cela de um bloco: quatro lados de dois de altura. */
    private static void cell(TestContext context, BlockPos feet, Block wall) {
        for (Direction way : Direction.Type.HORIZONTAL) {
            context.setBlockState(feet.offset(way), wall);
            context.setBlockState(feet.offset(way).up(), wall);
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "player_villagers_adoption", tickLimit = 20)
    public void theColonyLeavesThePlayersVillagersAlone(TestContext context) {
        ServerWorld world = context.getWorld();
        for (int x = 0; x < 8; x++) {
            for (int z = 0; z < 8; z++) {
                context.setBlockState(x, 1, z, Blocks.STONE);
            }
        }
        VillagerEntity common = villager(context, new BlockPos(0, 2, 0));
        VillagerEntity named = villager(context, new BlockPos(0, 2, 2));
        VillagerEntity trader = villager(context, new BlockPos(0, 2, 4));
        VillagerEntity penned = villager(context, new BlockPos(3, 2, 3));
        VillagerEntity trapped = villager(context, new BlockPos(6, 2, 6));
        named.setCustomName(Text.literal("Ana"));
        trader.setExperience(5);
        cell(context, new BlockPos(3, 2, 3), Blocks.GLASS);
        cell(context, new BlockPos(6, 2, 6), Blocks.DIRT);

        BlockPos centre = context.getAbsolutePos(new BlockPos(3, 2, 3));
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(centre));
        VillageColonyMod.COLONIES.register(colony);
        ColonyFixture owned = ColonyFixture.create().owning(colony);
        List<VillagerEntity> all = List.of(common, named, trader, penned, trapped);

        try {
            VillageColonyMod.WORKERS.register(trader.getUuid(), colony.id());
            VillageColonyMod.WORKERS.register(named.getUuid(), colony.id());
            VillageColonyMod.WORKERS.find(named.getUuid()).orElseThrow().assign(ProfessionType.FARMER);
            VillagerRegistration.registerVillagers(world, colony, colony.center());

            context.assertTrue(registered(common), "o aldeão comum da vila não foi adotado");
            context.assertTrue(registered(trapped), "um buraco de terra virou cercado do jogador");
            context.assertFalse(registered(penned), "Regra 810: a colônia adotou o aldeão da cela do jogador");
            context.assertFalse(registered(trader),
                    "Regra 810: o morador sem ofício com quem o jogador já trocou continuou na colônia");
            context.assertTrue(registered(named), "o trabalhador que ganhou nome perdeu o ofício");

            VillageColonyMod.WORKERS.remove(named.getUuid());
            VillagerRegistration.registerVillagers(world, colony, colony.center());
            context.assertFalse(registered(named), "Regra 810: a colônia adotou o aldeão com nome");

            int before = VillagerScanner.livingAdultPopulation(world, colony);
            named.setCustomName(null);
            context.assertEquals(VillagerScanner.livingAdultPopulation(world, colony), before + 1,
                    "habitantes da vila sem o aldeão do jogador");
        } finally {
            all.forEach(one -> VillageColonyMod.WORKERS.remove(one.getUuid()));
            all.forEach(VillagerEntity::discard);
            owned.cleanUp();
            Arena.clear(context, new BlockPos(0, 1, 0), new BlockPos(8, 5, 8));
        }
        context.complete();
    }
}
