package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.ConstructionOutcome;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.construction.model.ConstructionState;
import com.villagecolony.core.construction.model.SkipReason;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.UUID;

/**
 * A última peça que o construtor não alcança surge no lugar depois de {@link UnreachablePieces#TRIES}
 * vezes de lado — autor, 2026-10-20: na taiga a casa ficou 44 ciclos em "1 blocks left".
 */
public class UnreachablePiecesGameTest implements FabricGameTest {

    /**
     * Regra 446: longe da obra, com todo lugar de pé perto da peça já recusado pela navegação, o construtor vai à borda da
     * zona da obra, e a peça não fica de lado.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "unreachable_zone", tickLimit = 20)
    public void farFromTheSiteTheBuilderHeadsForTheZone(TestContext context) {
        net.minecraft.server.world.ServerWorld world = context.getWorld();
        BlockPos floor = context.getAbsolutePos(new BlockPos(0, 1, 0));
        ColonyPos origin = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(2, 2, 2)));
        List<BlueprintBlock> blocks = new java.util.ArrayList<>();

        for (int x = 0; x < 9; x++) {
            blocks.add(new BlueprintBlock(new ColonyPos(x, 0, 0), ResourceId.vanilla("oak_planks")));
        }

        ConstructionProject project = ConstructionProject.plan(UUID.randomUUID(),
                Blueprint.of(ResourceId.parse("minecraft:village/plains/houses/plains_small_house_1"), blocks), origin);
        BlockPos target = MinecraftTypeAdapter.toBlockPos(origin);
        java.util.Set<BlockPos> refused = new java.util.HashSet<>();

        for (BlockPos at : BlockPos.iterate(floor, floor.add(30, 0, 12))) {
            world.setBlockState(at, Blocks.STONE.getDefaultState());
        }

        // Todo lugar de pé no alcance da peça, em qualquer altura que a busca olha.
        for (BlockPos at : BlockPos.iterate(target.add(-5, -4, -5), target.add(5, 4, 5))) {
            refused.add(at.toImmutable());
        }

        net.minecraft.entity.passive.VillagerEntity builder = context.spawnEntity(net.minecraft.entity.EntityType.VILLAGER,
                new BlockPos(26, 2, 2));

        try {
            builder.setAiDisabled(true);
            context.assertTrue(BuilderApproach.footOf(world, project, target, builder.getBlockPos(), refused).isEmpty(),
                    "o cenário não recusou os lugares perto da peça: o teste não mede nada");

            java.util.Optional<BlockPos> foot = BuilderZone.footOrZone(world, project, target, builder, refused);

            context.assertTrue(foot.isPresent() && BuilderZone.isInsideZone(project, net.minecraft.util.math.Vec3d.ofBottomCenter(foot.get())),
                    "Regra 446: o construtor longe pôs a peça de lado em vez de ir à zona da obra: " + foot);
            refused.add(foot.orElseThrow());
            context.assertTrue(BuilderZone.footOrZone(world, project, target, builder, refused)
                            .filter(spot -> !refused.contains(spot)).isPresent(),
                    "recusar a primeira entrada da zona não deve descartar as entradas vizinhas");
        } finally {
            builder.discard();

            for (BlockPos at : BlockPos.iterate(floor, floor.add(30, 0, 12))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState());
            }
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "unreachable_pieces", tickLimit = 20)
    public void theLastPieceSurgesAfterTheTries(TestContext context) {
        ConstructionProject project = windowAt(context);
        BlueprintBlock piece = project.nextBlock().orElseThrow();
        BlockPos at = MinecraftTypeAdapter.toBlockPos(project.worldPositionOf(piece));

        try {
            context.getWorld().setBlockState(at, Blocks.AIR.getDefaultState());
            setAside(context, project, piece, UnreachablePieces.TRIES);

            BuilderPlacement.reconsiderDeferredPieces(context.getWorld(), project);

            context.assertTrue(context.getWorld().getBlockState(at).isOf(Blocks.GLASS_PANE),
                    "a peça inalcançável devia ter surgido no lugar: " + context.getWorld().getBlockState(at));
            context.assertTrue(project.isFinished(), "com a última peça no lugar a obra devia ter terminado");
        } finally {
            context.getWorld().setBlockState(at, Blocks.AIR.getDefaultState());
        }

        context.complete();
    }

    /** Controle: com menos tentativas ela só volta à fila, sem surgir. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "unreachable_pieces", tickLimit = 20)
    public void beforeTheTriesThePieceOnlyComesBack(TestContext context) {
        ConstructionProject project = windowAt(context);
        BlueprintBlock piece = project.nextBlock().orElseThrow();
        BlockPos at = MinecraftTypeAdapter.toBlockPos(project.worldPositionOf(piece));

        try {
            context.getWorld().setBlockState(at, Blocks.AIR.getDefaultState());
            setAside(context, project, piece, UnreachablePieces.TRIES - 1);

            BuilderPlacement.reconsiderDeferredPieces(context.getWorld(), project);

            context.assertTrue(context.getWorld().getBlockState(at).isAir(),
                    "antes das tentativas a peça não devia surgir: " + context.getWorld().getBlockState(at));
            context.assertTrue(project.nextBlock().isPresent(), "a peça devia ter voltado à fila");
        } finally {
            context.getWorld().setBlockState(at, Blocks.AIR.getDefaultState());
        }

        context.complete();
    }

    /** O bloco que já está no lugar não é sobrescrito (Regra 3): a peça só é riscada. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "unreachable_pieces", tickLimit = 20)
    public void aSolidBlockInThePlaceIsKept(TestContext context) {
        ConstructionProject project = windowAt(context);
        BlueprintBlock piece = project.nextBlock().orElseThrow();
        BlockPos at = MinecraftTypeAdapter.toBlockPos(project.worldPositionOf(piece));

        try {
            context.getWorld().setBlockState(at, Blocks.STONE.getDefaultState());
            setAside(context, project, piece, UnreachablePieces.TRIES);

            BuilderPlacement.reconsiderDeferredPieces(context.getWorld(), project);

            context.assertTrue(context.getWorld().getBlockState(at).isOf(Blocks.STONE),
                    "a pedra no lugar da peça foi sobrescrita");
            context.assertTrue(project.isFinished(), "a peça riscada devia ter fechado a obra");
        } finally {
            context.getWorld().setBlockState(at, Blocks.AIR.getDefaultState());
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "unreachable_pieces", tickLimit = 20)
    public void fittingPieceStaysAsideWhileOtherWorkRemains(TestContext context) {
        BlueprintBlock blocked = new BlueprintBlock(new ColonyPos(0, 0, 0), ResourceId.vanilla("glass_pane"));
        BlueprintBlock ready = new BlueprintBlock(new ColonyPos(1, 0, 0), ResourceId.vanilla("stone"));
        ConstructionProject project = ConstructionProject.plan(UUID.randomUUID(),
                Blueprint.of(ResourceId.vanilla("test_wall"), List.of(blocked, ready)),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(2, 2, 2))));
        project.moveTo(ConstructionState.PREPARING);
        project.moveTo(ConstructionState.BUILDING);
        setAside(context, project, blocked, 1);

        BuilderPlacement.reconsiderDeferredPieces(context.getWorld(), project);

        context.assertTrue(project.nextBlock().filter(ready::equals).isPresent(), "a outra peça precisa avançar");
        context.assertTrue(project.deferredPieces().size() == 1, "caber não comprova que o construtor consegue chegar");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "unreachable_pieces", tickLimit = 20)
    public void aDeferredPieceAlreadyInTheWorldClosesTheProject(TestContext context) {
        ConstructionProject project = windowAt(context);
        BlueprintBlock piece = project.nextBlock().orElseThrow();
        BlockPos at = MinecraftTypeAdapter.toBlockPos(project.worldPositionOf(piece));
        project.deferForMaterial(piece);
        context.getWorld().setBlockState(at, Blocks.GLASS_PANE.getDefaultState());

        try {
            BuilderPlacement.reconsiderDeferredPieces(context.getWorld(), project);

            context.assertTrue(project.isFinished() && project.deferredPieces().isEmpty(),
                    "a peça já assentada continuou pendente por falta de material");
        } finally {
            context.getWorld().setBlockState(at, Blocks.AIR.getDefaultState());
        }
        context.complete();
    }

    private static void setAside(TestContext context, ConstructionProject project, BlueprintBlock piece, int times) {
        for (int time = 0; time < times; time++) {
            project.defer(piece, ConstructionOutcome.skipped(project.worldPositionOf(piece), SkipReason.UNREACHABLE),
                    BuilderPlacement.supportFingerprint(context.getWorld(),
                            MinecraftTypeAdapter.toBlockPos(project.worldPositionOf(piece))));
        }
    }

    private static ConstructionProject windowAt(TestContext context) {
        ConstructionProject project = ConstructionProject.plan(UUID.randomUUID(),
                Blueprint.of(ResourceId.vanilla("test_window"),
                        List.of(new BlueprintBlock(new ColonyPos(0, 0, 0), ResourceId.vanilla("glass_pane")))),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(2, 2, 2))));
        project.moveTo(ConstructionState.PREPARING);
        project.moveTo(ConstructionState.BUILDING);

        return project;
    }
}
