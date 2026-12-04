package com.villagecolony.fabric.event;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.UUID;

/**
 * A primeira medida da vila parte do sino — Regra 413 (autor 03-12: "a área da vila deve incorporar no mínimo todas
 * as estruturas que nasceram na vila"; o sino é o centro, Regra 393).
 */
public class VillageMeasureGameTest implements FabricGameTest {

    /** A casa grande a 100 blocos do sino, como no jogo de 03-12 (sino em 103,-427, casa em 205,-526). */
    private static final int FAR = 100;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_measure", tickLimit = 20)
    public void theFirstMeasureHoldsTheBellAndTheFarBuilding(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos bell = context.getAbsolutePos(new BlockPos(1, 1, 1)).add(1_000_000, 0, 3_600_000);
        BlockPos house = bell.add(FAR, 0, -FAR);
        forced(world, bell, house, true);

        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(bell));
        colony.anchorAtBell(MinecraftTypeAdapter.toColonyPos(bell));
        VillageColonyMod.COLONIES.register(colony);

        try {
            Building big = new Building(UUID.randomUUID(), colony.id(), ResourceId.vanilla("big_house"),
                    MinecraftTypeAdapter.toColonyPos(house), MinecraftTypeAdapter.toColonyPos(house.add(10, 8, 10)));
            VillageColonyMod.BUILDINGS.register(big);

            VillageMeasure.measure(world, colony, List.of());

            VillageBounds box = colony.bounds().orElseThrow();
            context.assertTrue(box.containsColumn(bell.getX(), bell.getZ()),
                    "Regra 413: o sino " + bell.toShortString() + " ficou fora da primeira medida " + box);

            for (ColonyPos corner : List.of(big.min(), big.max())) {
                context.assertTrue(box.containsColumn(corner.x(), corner.z()),
                        "Regra 413: a casa grande em " + corner + " ficou fora da primeira medida " + box);
            }
        } finally {
            VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
            ColonyFixture.create().owning(colony).cleanUp();
            forced(world, bell, house, false);
        }

        context.complete();
    }

    /** Os chunks do sino e da casa inteira: a medida só acontece com o chunk do meio das construções carregado. */
    private static void forced(ServerWorld world, BlockPos bell, BlockPos house, boolean on) {
        world.setChunkForced(bell.getX() >> 4, bell.getZ() >> 4, on);

        for (int cx = house.getX() >> 4; cx <= (house.getX() + 10) >> 4; cx++) {
            for (int cz = house.getZ() >> 4; cz <= (house.getZ() + 10) >> 4; cz++) {
                world.setChunkForced(cx, cz, on);
            }
        }
    }
}
