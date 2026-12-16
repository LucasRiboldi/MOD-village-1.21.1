package com.villagecolony.fabric.work;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.StructureBlueprintReader;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** A plantação grande do mod — Regra 241: 16x16, toda terra arada a até 4 blocos de água, pedida com o fazendeiro parado. */
public class LargeFarmGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "large_farm", tickLimit = 20)
    public void everyFarmlandOfTheLargeFarmIsWet(TestContext context) {
        Blueprint farm = StructureBlueprintReader.read(context.getWorld(), LargeFarmPlans.MODEL).orElse(null);

        context.assertTrue(farm != null, "Regra 241: a planta da plantação grande não foi lida");
        context.assertTrue(farm.size().x() == 16 && farm.size().z() == 16, "Regra 241: a plantação não é 16x16: " + farm.size());

        List<BlueprintBlock> water = farm.blocks().stream().filter(block -> block.block().equals(ResourceId.vanilla("water"))).toList();
        List<BlueprintBlock> farmland = farm.blocks().stream().filter(block -> block.block().equals(ResourceId.vanilla("farmland"))).toList();

        context.assertTrue(farmland.size() == 192 && water.size() == 4,
                "Regra 241: o miolo devia ter 192 terras aradas e 4 buracos de água: " + farmland.size() + " e " + water.size());

        // Regra 496: uma composteira em cima da borda e duas tochas em quinas opostas.
        List<BlueprintBlock> bins = farm.blocks().stream().filter(block -> block.block().equals(ResourceId.vanilla("composter"))).toList();
        List<BlueprintBlock> torches = farm.blocks().stream().filter(block -> block.block().equals(ResourceId.vanilla("torch"))).toList();

        context.assertTrue(bins.size() == 1 && bins.get(0).offset().y() == 1 && bins.get(0).offset().z() == 0,
                "Regra 496: a composteira não está em cima de uma borda: " + bins);
        context.assertTrue(torches.size() == 2 && torches.stream().allMatch(torch -> torch.offset().y() == 1)
                        && Math.abs(torches.get(0).offset().x() - torches.get(1).offset().x()) == 15
                        && Math.abs(torches.get(0).offset().z() - torches.get(1).offset().z()) == 15,
                "Regra 496: as duas tochas não estão em quinas opostas: " + torches);

        for (BlueprintBlock soil : farmland) {
            boolean wet = water.stream().anyMatch(hole -> Math.abs(hole.offset().x() - soil.offset().x()) <= 4
                    && Math.abs(hole.offset().z() - soil.offset().z()) <= 4 && hole.offset().y() == soil.offset().y());

            context.assertTrue(wet, "Regra 241: terra arada seca em " + soil.offset());
        }

        Map<WorkTime.State, Integer> idle = new EnumMap<>(WorkTime.State.class);
        idle.put(WorkTime.State.WORK, 29);
        idle.put(WorkTime.State.WAIT, 71);
        Map<WorkTime.State, Integer> busy = new EnumMap<>(WorkTime.State.class);
        busy.put(WorkTime.State.WORK, 30);
        busy.put(WorkTime.State.WAIT, 70);

        context.assertTrue(LargeFarmPlans.idleEnough(idle), "Regra 241: 71% sem trabalhar não pediu a plantação");
        context.assertFalse(LargeFarmPlans.idleEnough(busy), "Regra 241: 70% sem trabalhar já pediu a plantação");
        context.complete();
    }

    /** Regra 267: o fazendeiro parado pede a plantação grande em qualquer bioma, e não só no deserto. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "large_farm_any_biome", tickLimit = 20)
    public void anIdleFarmerOutsideTheDesertAsksForTheLargeFarm(TestContext context) {
        ServerWorld world = context.getWorld();
        Colony colony = Colony.create(UUID.randomUUID(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(1, 1, 1))));
        Map<WorkTime.State, Integer> idle = Map.of(WorkTime.State.WORK, 10, WorkTime.State.IDLE, 90);

        context.assertFalse(VillageGrove.isDesert(world, colony), "o mundo do teste é deserto: o teste não mede nada");

        LargeFarmPlans.nothingToDo(colony.id(), world.getTime());

        context.assertTrue(LargeFarmPlans.due(world, colony, List.of(), idle),
                "Regra 267: o fazendeiro parado fora do deserto não pediu a plantação grande");

        context.complete();
    }
}
