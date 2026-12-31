package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.coordination.SupplyException;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.integration.Supplies;
import com.villagecolony.fabric.work.DesertSupplyGameTest.Village;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** A rocha guardada vira areia, arenito e argila — Regra 823 (autor, 31-12). */
public class RockMillGameTest implements FabricGameTest {

    /** O granito e a pedra também são moídos, acima da reserva de cada um. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "rock_mill_grind", tickLimit = 20)
    public void graniteAndStoneAreGroundAboveTheirReserve(TestContext context) {
        Village village = new Village(context, ProfessionType.MASON);

        try {
            village.put(Items.GRANITE, 52);
            village.put(Items.STONE, 52);
            List<Optional<Item>> steps = new ArrayList<>();
            for (int i = 0; i < 7; i++) {
                steps.add(Crusher.crushOne(village.world, village.colony, village.own));
            }

            context.assertTrue(village.count(Items.SAND) == 2 && steps.getLast().isEmpty(),
                    "Regra 823: quatro granitos e quatro pedras deviam render duas areias: " + steps);
            context.assertTrue(village.count(Items.GRANITE) == 48 && village.count(Items.STONE) == 48,
                    "Regra 823: a reserva foi moída: granito " + village.count(Items.GRANITE) + ", pedra " + village.count(Items.STONE));
        } finally {
            village.cleanUp();
        }

        context.complete();
    }

    /** O arenito da obra sai direto da rocha, quatro para um, sem passar pela areia. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "rock_mill_sandstone", tickLimit = 20)
    public void theSandstoneOfTheBuildIsPressedOutOfRock(TestContext context) {
        Village village = new Village(context, ProfessionType.MASON);

        try {
            village.build("smooth_sandstone", 10);
            village.put(Items.COBBLESTONE, 64);
            context.assertTrue(Crusher.sandShortAhead(village.world, village.colony) <= 0,
                    "Regra 823: a rocha rende os 10 arenitos, e a conta ainda pede areia: "
                            + Crusher.sandShortAhead(village.world, village.colony));
            Crusher.askTheMason(village.world, village.colony);
            Crusher.askTheMason(village.world, village.colony);
            context.assertTrue(village.open(TaskType.CRAFT_STONE_MATERIAL, ResourceType.SANDSTONE).equals(List.of(10)),
                    "Regra 823: devia haver um pedido de 10 arenitos: "
                            + village.open(TaskType.CRAFT_STONE_MATERIAL, ResourceType.SANDSTONE));
            context.assertTrue(village.open(TaskType.CRAFT_STONE_MATERIAL, ResourceType.SAND).isEmpty(),
                    "Regra 823: o pedreiro recebeu também um pedido de areia para o mesmo arenito");
            context.assertTrue(FurnaceFeed.makeOne(village.world, village.colony, Items.SANDSTONE, 1, village.own)
                            && village.count(Items.SANDSTONE) == 1 && village.count(Items.COBBLESTONE) == 60,
                    "Regra 823: quatro rochas deviam render um arenito: " + village.count(Items.SANDSTONE) + " com "
                            + village.count(Items.COBBLESTONE) + " pedregulhos");
        } finally {
            village.cleanUp();
        }

        context.complete();
    }

    /** Com pedreiro e rocha, a argila da obra é feita, e não surge; sem eles, surge como antes (Regra 301). */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "rock_mill_clay", tickLimit = 20)
    public void theClayOfTheBuildIsMadeOutOfRockBeforeItAppears(TestContext context) {
        Village village = new Village(context, ProfessionType.MASON);
        long before = Supplies.sessionCount(village.colony.id(), SupplyException.CLAY_ON_REQUEST);

        try {
            village.put(Items.COBBLESTONE, 32);
            VillageColonyMod.TASKS.create(village.colony.id(), TaskType.SMELT_MATERIAL,
                    TaskPriority.CONSTRUCTION_MATERIAL, ResourceType.TERRACOTTA, 4);
            context.assertFalse(ClayOnRequest.stockIfMissing(village.world, village.colony.id(), village.chests(), village.own,
                    List.of(Items.CLAY), true), "Regra 823: a argila surgiu com pedreiro e rocha na vila");
            context.assertTrue(village.open(TaskType.CRAFT_STONE_MATERIAL, ResourceType.CLAY).size() == 1,
                    "Regra 823: o pedreiro não recebeu o pedido de argila");
            context.assertTrue(FurnaceFeed.makeOne(village.world, village.colony, Items.CLAY, 1, village.own)
                            && village.count(Items.CLAY) == 1 && village.count(Items.COBBLESTONE) == 28,
                    "Regra 823: quatro rochas deviam render um bloco de argila");
            context.assertTrue(FurnaceFeed.makeOne(village.world, village.colony, Items.CLAY_BALL, 1, village.own)
                            && village.count(Items.CLAY_BALL) == 4 && village.count(Items.COBBLESTONE) == 24,
                    "Regra 823: quatro rochas deviam render quatro bolas de argila");
            context.assertTrue(Supplies.sessionCount(village.colony.id(), SupplyException.CLAY_ON_REQUEST) == before,
                    "Regra 823: a argila feita foi registrada como surgida");

            village.chest().clear();
            context.assertTrue(ClayOnRequest.stockIfMissing(village.world, village.colony.id(), village.chests(), village.own,
                    List.of(Items.CLAY), true), "Regra 301: sem rocha para moer, a argila devia surgir");
        } finally {
            village.cleanUp();
        }

        context.complete();
    }
}
