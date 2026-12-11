package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BlockFace;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.UUID;

/**
 * A régua da base só vale antes da primeira peça — Regra 471 (jogos da 0.4.182, 0.4.199, 0.4.209 e 0.4.225, casa de
 * ferramenteiro do deserto): o botão de selva da planta, posto como botão de carvalho, fazia a obra já começada recusar a
 * própria base, e as peças que faltavam surgiam no fim.
 */
public class StartedBuildBaseGameTest implements FabricGameTest {

    private static final BlockPos ORIGIN = new BlockPos(4, 2, 4);

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "started_build_base", tickLimit = 20)
    public void aStartedBuildIsNotRefusedForItsOwnSubstitutePiece(TestContext context) {
        ServerWorld world = context.getWorld();
        for (int x = 0; x <= 9; x++) {
            for (int z = 0; z <= 9; z++) {
                context.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
                context.setBlockState(new BlockPos(x, 2, z), Blocks.STONE);
            }
        }

        context.setBlockState(ORIGIN, Blocks.SMOOTH_SANDSTONE);
        context.setBlockState(ORIGIN.south(), Blocks.SMOOTH_SANDSTONE);
        context.setBlockState(ORIGIN.east().south(), Blocks.SMOOTH_SANDSTONE);
        world.setBlockState(context.getAbsolutePos(ORIGIN.east()), Blocks.OAK_BUTTON.getDefaultState()
                .with(Properties.BLOCK_FACE, BlockFace.FLOOR), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);

        BlueprintBlock top = piece(0, 1, 0, "smooth_sandstone");
        Blueprint house = Blueprint.of(ResourceId.vanilla("village/desert/houses/desert_tool_smith_1"), List.of(
                        piece(0, 0, 0, "smooth_sandstone"), piece(1, 0, 0, "jungle_button"),
                        piece(0, 0, 1, "smooth_sandstone"), piece(1, 0, 1, "smooth_sandstone"),
                        top, piece(0, 1, 1, "smooth_sandstone")))
                .withStreetLayer(0);
        ConstructionProject project = ConstructionProject.plan(UUID.randomUUID(), house,
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(ORIGIN)));

        context.assertTrue(BuildSiteGate.refusal(world, project).isPresent(),
                "antes da primeira peça a régua da base continua: o botão de outra madeira não é a peça da planta");

        project.blueprint().blocks().stream().filter(block -> block.offset().y() == 0).forEach(project::markPlaced);
        context.setBlockState(ORIGIN.up(), Blocks.SMOOTH_SANDSTONE);
        project.markPlaced(top);

        context.assertTrue(BuildSiteGate.refusal(world, project).isEmpty(),
                "Regra 471: a obra começada não volta a ser julgada pela base; foi recusada: "
                        + BuildSiteGate.refusal(world, project).orElse(""));
        context.assertTrue(BuildSiteGate.admits(world, project), "Regra 471: a obra começada devia aceitar construtor");
        context.complete();
    }

    private static BlueprintBlock piece(int x, int y, int z, String path) {
        return new BlueprintBlock(new ColonyPos(x, y, z), ResourceId.vanilla(path));
    }
}
