package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.UUID;

/** Quem é levado ao centro da vila pousa no chão a pé, e não no telhado sobre o sino (Regra 717). */
public class WellRoofLandingGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "well_roof_landing", tickLimit = 60)
    public void theHomelessVillagerLandsBesideTheWell(TestContext context) {
        BlockPos bell = new BlockPos(4, 5, 4);

        for (int x = 0; x <= 8; x++) {
            for (int z = 0; z <= 8; z++) {
                context.setBlockState(new BlockPos(x, 1, z), Blocks.STONE.getDefaultState());
            }
        }

        // O poço da taiga: água com borda, quatro postes e o telhado de toras logo acima do sino.
        for (int x = 2; x <= 6; x++) {
            for (int z = 2; z <= 6; z++) {
                boolean rim = x == 2 || x == 6 || z == 2 || z == 6;
                context.setBlockState(new BlockPos(x, 2, z), (rim ? Blocks.COBBLESTONE : Blocks.WATER).getDefaultState());
                context.setBlockState(new BlockPos(x, 6, z), Blocks.SPRUCE_LOG.getDefaultState());
            }
        }
        for (int y = 3; y <= 5; y++) {
            for (int x : new int[] {2, 6}) {
                context.setBlockState(new BlockPos(x, y, 2), Blocks.SPRUCE_FENCE.getDefaultState());
                context.setBlockState(new BlockPos(x, y, 6), Blocks.SPRUCE_FENCE.getDefaultState());
            }
        }
        context.setBlockState(bell, Blocks.BELL.getDefaultState());

        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, new BlockPos(0, 2, 0));
        villager.setAiDisabled(true);
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(bell)));
        VillageColonyMod.COLONIES.register(colony);
        VillageColonyMod.WORKERS.register(villager.getUuid(), colony.id()).assign(ProfessionType.BUILDER);

        try {
            boolean moved = BedTeleport.toVillage(context.getWorld(), villager, villager.getUuid(), "test");
            int above = villager.getBlockPos().getY() - context.getAbsolutePos(new BlockPos(0, 2, 0)).getY();

            context.assertTrue(moved, "Regra 717: o aldeão não foi levado ao centro da vila");
            context.assertTrue(above == 0, "Regra 717: o aldeão pousou " + above + " blocos acima do chão");
        } finally {
            VillageColonyMod.WORKERS.remove(villager.getUuid());
            VillageColonyMod.COLONIES.remove(colony.id());
        }

        context.complete();
    }
}
