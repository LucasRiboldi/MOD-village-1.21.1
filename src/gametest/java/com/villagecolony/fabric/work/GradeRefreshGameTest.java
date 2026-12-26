package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.construction.model.ConstructionState;
import com.villagecolony.core.coordination.TickSlices;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.UUID;

/**
 * Regra 739 (jogo da 0.4.329: pausas de 265 a 566 ms quando uma obra abria): o plano de alturas já lido vale até a leitura nova
 * ficar pronta, em pedaços, e a volta da obra vai à altura do plano que a conhece.
 */
public class GradeRefreshGameTest implements FabricGameTest {

    private static final int MARGIN = 4;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_refresh_slices", tickLimit = 200)
    public void theOpenedSiteDoesNotReadThePlanAtOnce(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        // Um degrau de 2 no meio do lote: a volta da obra tem coluna a mexer.
        BlockPos base = GradeRampGameTest.arena(context, 9_300_000, (x, z) -> x >= 14 ? 22 : 20);
        Colony colony = GradeRampGameTest.colony(colonyId, base);
        UUID house = GradeRampGameTest.house(world, colonyId, base, 4, 12, 20);
        ConstructionProject project = ConstructionProject.plan(colonyId, Blueprint.of(
                ResourceId.parse("minecraft:village/desert/houses/desert_tool_smith_1"),
                List.of(new BlueprintBlock(new ColonyPos(0, 0, 0), ResourceId.vanilla("sandstone")),
                        new BlueprintBlock(new ColonyPos(3, 3, 3), ResourceId.vanilla("sandstone")))),
                MinecraftTypeAdapter.toColonyPos(base.add(12, 20, 20)));

        project.moveTo(ConstructionState.PREPARING);
        project.moveTo(ConstructionState.BUILDING);

        context.waitAndRun(2, () -> {
            try {
                // O chão já está como o plano sem a obra pede: o que mudar depois é por causa dela.
                GradeRampGameTest.apply(world, colony);
                VillageColonyMod.CONSTRUCTIONS.register(project);

                String before = heights(world, base);

                context.assertTrue(GradeWork.levelOpened(world, colony, project, MARGIN), "a colônia ficou sem plano");
                context.assertTrue(GradeRefresh.isReading(colonyId), "Regra 739: o plano foi relido de uma vez quando a obra abriu");
                context.assertTrue(before.equals(heights(world, base)), "a volta da obra seguiu o plano que não a conhece");

                int slices = 0;

                while (GradeRefresh.isReading(colonyId) && slices++ < 500) {
                    TickSlices.tick(System::nanoTime, 0);
                }

                context.assertTrue(slices > 10 && slices < 500, "a leitura foi feita em " + slices + " pedaços");
                TickSlices.tick(() -> 0L, 1L); // Sem relógio, faz tudo o que está na fila.
                context.assertFalse(before.equals(heights(world, base)), "Regra 616: a volta da obra ficou como estava");

                String wall = GradeRampGameTest.wall(world, GradeSurvey.read(world, colony).orElseThrow(), base, 17, 26);

                context.assertTrue(wall == null, "Regra 616: a volta da obra ficou com " + wall);
            } finally {
                VillageColonyMod.CONSTRUCTIONS.removeOfColony(colonyId);
                VillageColonyMod.BUILDINGS.remove(house);
                GradeWork.forget(colonyId);
                GradeRampGameTest.force(world, base, false);
            }

            context.complete();
        });
    }

    private static String heights(ServerWorld world, BlockPos base) {
        StringBuilder text = new StringBuilder();

        for (int x = 12 - MARGIN; x < 16 + MARGIN; x++) {
            for (int z = 20 - MARGIN; z < 24 + MARGIN; z++) {
                text.append(GradeRampGameTest.top(world, base.getX() + x, base.getZ() + z)).append(' ');
            }
        }

        return text.toString();
    }
}
