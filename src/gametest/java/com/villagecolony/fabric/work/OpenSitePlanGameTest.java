package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.BuildSiteScanner;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.List;
import java.util.UUID;

/**
 * Regra 616 (jogo da 0.4.298: 1.329 blocos trocaram de mão quatro vezes ou mais): o chão em volta da obra que abre vai direto à
 * altura do plano da vila, e o alisamento da obra aberta não o tira dela.
 */
public class OpenSitePlanGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "open_site_plan", tickLimit = 60)
    public void theGroundAroundTheOpeningSiteGoesStraightToThePlan(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        // Chão plano na pegada, e em volta ondas de até 3 blocos.
        BlockPos base = GradeRampGameTest.arena(context, 2_460_000, (x, z) -> x >= 11 && x <= 19 && z >= 11 && z <= 19 ? 10
                : 11 + (int) Math.round(2 * Math.sin(x / 1.7) + Math.cos(z / 1.3)));
        Colony colony = GradeRampGameTest.colony(colonyId, base);
        ColonyPos lot = MinecraftTypeAdapter.toColonyPos(base.add(13, 11, 13));
        Blueprint house = Blueprint.of(ResourceId.vanilla("village/plains/houses/test_open_plan"), List.of(
                new BlueprintBlock(new ColonyPos(0, 0, 0), ResourceId.vanilla("cobblestone")),
                new BlueprintBlock(new ColonyPos(4, 3, 4), ResourceId.vanilla("cobblestone"))));
        ConstructionProject project = ConstructionProject.plan(colonyId, house, lot);
        BuildSiteScanner.Site site = new BuildSiteScanner.Site(lot, Direction.NORTH, house.size(), List.of());

        context.waitAndRun(2, () -> {
            VillagerEntity builder = EntityType.VILLAGER.create(world);

            try {
                context.assertTrue(SiteOpening.openPlanned(world, colony, site, project, 1, "test").isPresent(),
                        "a obra do teste não abriu");

                GradeSurvey.Survey plan = GradeSurvey.read(world, colony).orElseThrow();
                List<int[]> left = plan.work().stream().filter(item -> GradeColumns.doable(world, plan, item)
                        && within(item, base, 13 - 6, 17 + 6)).toList();

                context.assertTrue(left.isEmpty(), "Regra 616: aberta a obra, " + left.size()
                        + " colunas a até 6 blocos dela ainda estão fora da altura do plano");
                context.assertTrue(builder != null && GroundSmoothing.aroundTheOpenBuild(world, colony, builder) == 0,
                        "Regra 616: o alisamento da obra aberta mexeu no chão que o plano já acertou");
            } finally {
                VillageColonyMod.CONSTRUCTIONS.removeOfColony(colonyId);
                GradeWork.forget(colonyId);
                GradeRampGameTest.force(world, base, false);
            }

            context.complete();
        });
    }

    private static boolean within(int[] item, BlockPos base, int from, int to) {
        int x = item[0] - base.getX();
        int z = item[1] - base.getZ();

        return x >= from && x <= to && z >= from && z <= to;
    }
}
