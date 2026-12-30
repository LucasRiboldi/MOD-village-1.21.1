package com.villagecolony.fabric.work;

import com.villagecolony.fabric.integration.PublicChests;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ColonyChests;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.UUID;

/**
 * O carreto da boca da mina para os baús públicos (Regra 788) e as ajudas de quem está sem tarefa (Regra 149).
 */
public class VillageHelpersGameTest implements FabricGameTest {

    /**
     * A vila leva o que está no baú da boca da mina para os baús públicos, e o morador sem ofício não trabalha — Regra 788.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_helpers_hauler", tickLimit = 40)
    public void theVillageHaulsTheMineMouthWithoutAResident(TestContext context) {
        BlockPos mouth = new BlockPos(6, 1, 6);
        BlockPos mouthChest = mouth.east();
        BlockPos publicChest = new BlockPos(1, 1, 1);

        context.setBlockState(mouthChest, Blocks.CHEST);
        context.setBlockState(publicChest, Blocks.CHEST);

        UUID colonyId = UUID.randomUUID();
        Colony colony = Colony.create(colonyId, at(context, new BlockPos(4, 1, 4)));
        colony.measure(VillageBounds.aroundPiece(at(context, BlockPos.ORIGIN), at(context, new BlockPos(8, 4, 8)), 0));
        VillageColonyMod.COLONIES.register(colony);
        VillageColonyMod.MINES.restore(Mine.restore(colonyId, MineShaft.from(at(context, mouth), Side.EAST), 0));

        ChestDepositor.deposit(context.getWorld(), at(context, mouthChest), Items.COBBLESTONE, 100);
        VillagerEntity idle = context.spawnEntity(EntityType.VILLAGER, new BlockPos(2, 2, 2));

        try {
            context.assertTrue(VillageHelpers.helps(context.getWorld(), colony, java.util.Optional.empty(), idle) == 0,
                    "Regra 788: o morador sem ofício foi carregar");
            int done = VillageHelpers.haul(context.getWorld(), colony);
            int inThePublic = ColonyChests.countIn(context.getWorld(), List.of(at(context, publicChest)), Items.COBBLESTONE);

            context.assertTrue(done == 100 && inThePublic == 100,
                    "Regra 788: a pedra da boca devia ir toda ao baú público: levou " + done + ", público " + inThePublic);
        } finally {
            VillageColonyMod.MINES.removeOfColony(colonyId);
            VillageColonyMod.COLONIES.remove(colonyId);
        }

        context.complete();
    }

    /**
     * O pastor sem tarefa cuida do rebanho — O3 (autor, 2026-10-28): alimenta duas ovelhas adultas com o trigo do baú
     * e elas cruzam.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_helpers_flock", tickLimit = 40)
    public void theIdleShepherdFeedsTwoSheepToBreed(TestContext context) {
        BlockPos publicChest = new BlockPos(1, 1, 1);

        context.setBlockState(publicChest, Blocks.CHEST);

        UUID colonyId = UUID.randomUUID();
        Colony colony = Colony.create(colonyId, at(context, new BlockPos(4, 1, 4)));
        colony.measure(VillageBounds.aroundPiece(at(context, BlockPos.ORIGIN), at(context, new BlockPos(8, 4, 8)), 0));
        VillageColonyMod.COLONIES.register(colony);

        ChestDepositor.deposit(context.getWorld(), at(context, publicChest), Items.WHEAT, 4);
        VillagerEntity shepherd = context.spawnEntity(EntityType.VILLAGER, new BlockPos(2, 2, 2));
        net.minecraft.entity.passive.SheepEntity first = context.spawnEntity(EntityType.SHEEP, new BlockPos(5, 2, 5));
        net.minecraft.entity.passive.SheepEntity second = context.spawnEntity(EntityType.SHEEP, new BlockPos(6, 2, 5));

        first.setBreedingAge(0);
        second.setBreedingAge(0);

        try {
            int done = VillageHelpers.helps(context.getWorld(), colony,
                    java.util.Optional.of(com.villagecolony.core.worker.model.ProfessionType.SHEPHERD), shepherd);
            int wheat = ColonyChests.countIn(context.getWorld(), List.of(at(context, publicChest)), Items.WHEAT);

            context.assertTrue(done > 0 && first.isInLove() && second.isInLove(),
                    "as duas ovelhas deviam estar no cio: " + first.isInLove() + ", " + second.isInLove());
            context.assertTrue(wheat == 2, "devia gastar 2 trigos, sobraram " + wheat);
        } finally {
            VillageColonyMod.COLONIES.remove(colonyId);
        }

        context.complete();
    }

    private static ColonyPos at(TestContext context, BlockPos relative) {
        return MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(relative));
    }
}
