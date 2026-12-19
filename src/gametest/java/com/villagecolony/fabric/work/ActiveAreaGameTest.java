package com.villagecolony.fabric.work;

import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.integration.ActiveArea;
import com.villagecolony.fabric.integration.CropPatch;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Regra 567 (jogo da 0.4.276: pastor, fazendeiro e Zelador parados na borda z 176, com o alvo além dela): o trabalho
 * escolhido fica onde o jogo move entidades. A borda do teste é uma linha de x; o resto do mundo responde como sempre.
 */
public class ActiveAreaGameTest implements FabricGameTest {

    private static void edgeAt(ServerWorld world, int x) {
        ActiveArea.answerWith((in, at) -> in != world || at.getX() < x);
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "active_area", tickLimit = 20)
    public void theAnimalBeyondTheEdgeIsNotFetched(TestContext context) {
        ServerWorld world = context.getWorld();
        ColonyFixture fixture = ColonyFixture.colonyAt(context, new BlockPos(2, 2, 2));
        CowEntity cow = context.spawnEntity(EntityType.COW, new BlockPos(6, 2, 2));

        cow.setAiDisabled(true);

        try {
            context.assertTrue(HerdCandidates.isCandidate(world, fixture.colony(), cow), "o cenário precisa de um desgarrado");
            edgeAt(world, cow.getBlockX());
            context.assertFalse(HerdCandidates.isCandidate(world, fixture.colony(), cow),
                    "Regra 567: o pastor foi buscar o animal além da área ativa");
            context.assertTrue(TreeMarks.isOutOfReach(world, cow.getBlockPos()) && !TreeMarks.isOutOfReach(world,
                    cow.getBlockPos().west()), "Regra 567: a árvore além da área ativa está fora de alcance, e só ela");
        } finally {
            ActiveArea.restore();
            cow.discard();
            fixture.cleanUp();
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "active_area", tickLimit = 20)
    public void theRipeCropInsideTheEdgeIsFoundPastTheOneBeyondIt(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos center = context.getAbsolutePos(new BlockPos(5, 2, 4));
        BlockPos beyond = center.east();
        BlockPos inside = center.west(3);
        var ripe = Blocks.WHEAT.getDefaultState().with(CropBlock.AGE, CropBlock.MAX_AGE);

        for (BlockPos at : List.of(beyond, inside)) {
            world.setBlockState(at.down(), Blocks.FARMLAND.getDefaultState(), 18);
            world.setBlockState(at, ripe, 18);
        }

        try {
            context.assertTrue(CropPatch.ripeNear(world, center, 3).filter(beyond::equals).isPresent(),
                    "o cenário precisa da lavoura de fora mais perto");
            edgeAt(world, beyond.getX());
            context.assertTrue(CropPatch.ripeNear(world, center, 3).filter(inside::equals).isPresent(),
                    "Regra 567: o fazendeiro devia colher a madura de dentro da área ativa: "
                            + CropPatch.ripeNear(world, center, 3));
        } finally {
            ActiveArea.restore();
            List.of(beyond, inside).forEach(at -> world.setBlockState(at, Blocks.AIR.getDefaultState(), 18));
        }

        context.complete();
    }

    /** O caminho além da borda espera na fila do Zelador, sem desistência, e volta a valer quando a área o alcança. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "active_area", tickLimit = 20)
    public void theKeeperLeavesThePathBeyondTheEdgeForLater(TestContext context) {
        ServerWorld world = context.getWorld();
        ColonyFixture fixture = ColonyFixture.colonyAt(context, new BlockPos(1, 2, 1));
        UUID colonyId = fixture.colony().id();
        BlockPos path = context.getAbsolutePos(new BlockPos(6, 2, 6));
        Worker worker = fixture.emptyHandedWorker(context, ProfessionType.GROUNDSKEEPER, new BlockPos(1, 2, 1));
        int wait = PathTrim.waitDays;

        world.setBlockState(path, Blocks.DIRT_PATH.getDefaultState(), 18);

        try {
            PathTrim.waitDays = 0;
            PathTrim.offer(colonyId, List.of(MinecraftTypeAdapter.toColonyPos(path)));
            VillagerEntity keeper = (VillagerEntity) world.getEntity(worker.villagerId());

            if (keeper == null) {
                throw new AssertionError("o Zelador do teste não existe");
            }

            keeper.setAiDisabled(true);
            edgeAt(world, path.getX());
            context.assertTrue(PathTrim.work(world, fixture.colony(), keeper) == 0
                    && PathTrim.targetOf(colonyId, keeper.getUuid()).isEmpty(),
                    "Regra 567: o Zelador foi ao caminho além da área ativa");
            ActiveArea.restore();
            PathTrim.work(world, fixture.colony(), keeper);
            context.assertTrue(PathTrim.targetOf(colonyId, keeper.getUuid()).filter(path::equals).isPresent(),
                    "Regra 567: com a área de volta, o caminho devia voltar a valer: " + Optional.ofNullable(
                            world.getBlockState(path)));
        } finally {
            ActiveArea.restore();
            PathTrim.waitDays = wait;
            WorkTargets.clear(worker.villagerId());
            fixture.cleanUp();
            world.setBlockState(path, Blocks.AIR.getDefaultState(), 18);
        }

        context.complete();
    }
}
