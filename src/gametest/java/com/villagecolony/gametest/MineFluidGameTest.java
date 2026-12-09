package com.villagecolony.gametest;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.MineFlooding;
import com.villagecolony.fabric.work.MineDigging;
import com.villagecolony.fabric.work.MinerWork;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.Optional;
import java.util.UUID;

/**
 * A pedra que segura líquido fica — pedido do autor, 2026-09-25: "não deixar
 * o mineiro quebrar o bloco que tem líquido atrás".
 *
 * <p>Antes, a picareta quebrava e o {@link MineFlooding} vedava a nascente no
 * mesmo tique. Vedação protegida (água da vila) ficava aberta e inundava a
 * galeria. Agora a pedra nem vira alvo.
 */
public class MineFluidGameTest implements FabricGameTest {

    private static final BlockPos ENTRY = new BlockPos(3, 6, 4);

    private static void solidRock(TestContext context) {
        solidRock(context, 9);
    }

    private static void solidRock(TestContext context, int top) {
        for (int x = 0; x <= 9; x++) {
            for (int y = 1; y <= top; y++) {
                for (int z = 0; z <= 8; z++) {
                    context.setBlockState(new BlockPos(x, y, z), Blocks.STONE.getDefaultState());
                }
            }
        }
    }

    private static MineShaft mineOf(TestContext context, Colony colony) {
        return mineOf(context, colony, ENTRY);
    }

    private static MineShaft mineOf(TestContext context, Colony colony, BlockPos entry) {
        MineShaft shaft = MineShaft.from(
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(entry)), Side.EAST);

        VillageColonyMod.MINES.restore(Mine.restore(colony.id(), shaft, 0));

        return shaft;
    }

    private static Colony colony(TestContext context) {
        Colony colony = Colony.create(
                UUID.randomUUID(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(6, 2, 6))));

        VillageColonyMod.COLONIES.register(colony);

        return colony;
    }

    /** Regra 423: diante da água, a escada única não desvia de lado; veda a nascente e segue reta. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_fluid", tickLimit = 20)
    public void theStairSealsWaterInPlaceInsteadOfShifting(TestContext context) {
        checkStraightStair(context, Blocks.WATER, 2);
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_fluid", tickLimit = 20)
    public void theStairSealsLavaInPlaceInsteadOfShifting(TestContext context) {
        checkStraightStair(context, Blocks.LAVA, 1);
    }

    private static void checkStraightStair(TestContext context, Block fluid, int blockedLane) {
        BlockPos start = ENTRY.up(10);
        solidRock(context, start.getY() + 3);
        Colony colony = colony(context);
        MineShaft shaft = mineOf(context, colony, start);
        Mine mine = VillageColonyMod.MINES.of(colony.id()).orElseThrow();
        var world = context.getWorld();
        int panel = MineShaft.STAIR_STEP_BLOCKS;
        int blockedPanel = 10 * panel;
        for (int index = 0; index < blockedPanel; index++) {
            world.setBlockState(MinecraftTypeAdapter.toBlockPos(shaft.positionAt(index)),
                    Blocks.AIR.getDefaultState());
        }
        for (int index = MineShaft.ARM_END; index < MineShaft.ARM_END + MineShaft.HELIX_LANDING_BLOCKS; index++) {
            world.setBlockState(MinecraftTypeAdapter.toBlockPos(shaft.positionAt(index)),
                    Blocks.AIR.getDefaultState());
        }
        mine.arm(0).rewindTo(blockedPanel);
        BlockPos seal = MinecraftTypeAdapter.toBlockPos(
                shaft.positionAt(blockedPanel + blockedLane * MineShaft.STAIR_HEADROOM));
        world.setBlockState(seal.down(), fluid.getDefaultState());
        UUID miner = UUID.randomUUID();
        BlockPos entry = context.getAbsolutePos(start);
        BlockPos nextPanel = MinecraftTypeAdapter.toBlockPos(shaft.positionAt(blockedPanel + panel));
        boolean reachedNextPanel = false;
        try {
            for (int attempts = 0; attempts <= 3 * panel; attempts++) {
                Optional<BlockPos> target = MineDigging.nextTarget(world, miner, colony.id(), entry);
                context.assertTrue(target.isPresent(), "Regra 423: a descida parou diante do líquido");
                BlockPos at = target.orElseThrow();
                if (at.equals(nextPanel)) {
                    reachedNextPanel = true;
                    break;
                }
                world.setBlockState(at, Blocks.AIR.getDefaultState());
            }
            context.assertTrue(reachedNextPanel, "Regra 423: a escada não seguiu reta até o painel seguinte");
            context.assertTrue(mine.graph().stairShifts().isEmpty(), "Regra 423: a escada desviou de lado");
            context.assertTrue(world.getFluidState(seal.down()).isEmpty(), "Regra 421: a nascente não foi vedada");
            for (int lane = 0; lane < MineShaft.STAIR_LANES; lane++) {
                BlockPos feet = MinecraftTypeAdapter.toBlockPos(
                        shaft.positionAt(blockedPanel + lane * MineShaft.STAIR_HEADROOM));
                for (int height = 0; height < MineShaft.STAIR_HEADROOM; height++) {
                    context.assertTrue(world.isAir(feet.up(height)), "falta passagem em " + feet.up(height));
                }
                context.assertTrue(world.getBlockState(feet.down()).isSolidBlock(world, feet.down()),
                        "faltou piso no degrau " + feet);
            }
        } finally {
            MinerWork.forget(miner);
        }
        context.complete();
    }

    /**
     * Regra 421: sem desvio seco, a escada única veda a nascente e corta a pedra. A vedação usa o enchimento da mina,
     * e a água deixa de encostar no corte.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_fluid", tickLimit = 20)
    public void theFirstCutWithWaterBehindItIsSealedAndServed(TestContext context) {
        solidRock(context);

        Colony colony = colony(context);
        BlockPos first = MinecraftTypeAdapter.toBlockPos(mineOf(context, colony).positionAt(0));
        BlockPos spring = first.down();

        context.getWorld().setBlockState(spring, Blocks.WATER.getDefaultState());
        context.assertTrue(MineFlooding.holdsBackFluid(context.getWorld(), first),
                "o cenário não pôs água encostada no primeiro corte");

        Optional<BlockPos> target = MineDigging.nextTarget(
                context.getWorld(), UUID.randomUUID(), colony.id(), context.getAbsolutePos(ENTRY));

        context.assertTrue(target.filter(first::equals).isPresent(),
                "Regra 421: a escada devia vedar a nascente e servir o corte: " + target);
        context.assertTrue(context.getWorld().getFluidState(spring).isEmpty()
                        && context.getWorld().getBlockState(spring).isFullCube(context.getWorld(), spring),
                "Regra 421: a nascente devia virar enchimento da mina, e está " + context.getWorld().getBlockState(spring));
        context.assertFalse(MineFlooding.holdsBackFluid(context.getWorld(), first),
                "Regra 421: a pedra cortada ainda segura líquido");
        context.complete();
    }

    /** Água da colônia não se veda (Regra 3): a escada única espera, e a fila não oferece a frente bloqueada. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_fluid", tickLimit = 20)
    public void theFirstCutWithColonyWaterBehindItWaits(TestContext context) {
        solidRock(context);

        Colony colony = colony(context);
        BlockPos first = MinecraftTypeAdapter.toBlockPos(mineOf(context, colony).positionAt(0));
        BlockPos spring = first.down();

        context.getWorld().setBlockState(spring, Blocks.WATER.getDefaultState());
        VillageColonyMod.BUILDINGS.register(new com.villagecolony.core.construction.model.Building(UUID.randomUUID(),
                colony.id(), com.villagecolony.core.type.ResourceId.vanilla("colony_well"),
                MinecraftTypeAdapter.toColonyPos(spring), MinecraftTypeAdapter.toColonyPos(spring)));

        // O controle: a pedra está de fato encostada na água.
        context.assertTrue(MineFlooding.holdsBackFluid(context.getWorld(), first),
                "o cenário não pôs água encostada no primeiro corte");

        Optional<BlockPos> target = MineDigging.nextTarget(
                context.getWorld(), UUID.randomUUID(), colony.id(), context.getAbsolutePos(ENTRY));

        context.assertFalse(target.isPresent() && target.get().equals(first),
                "o mineiro recebeu a pedra que segura a água em " + first.toShortString());
        context.assertTrue(target.isEmpty(),
                "com a escada única bloqueada, o mineiro deve aguardar neste corte: " + target);
        Mine mine = VillageColonyMod.MINES.of(colony.id()).orElseThrow();
        context.assertTrue(mine.arm(0).cut() == 0, "a escada pulou o corte que segura a água");
        Task task = Task.create(colony.id(), TaskType.COLLECT_STONE, TaskPriority.PRODUCTION,
                ResourceType.COBBLESTONE, 1);
        UUID other = UUID.randomUUID();
        context.assertFalse(MinerWork.accessAllows(context.getWorld(), other, task),
                "a fila ofereceu de novo uma frente bloqueada");
        VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
        context.getWorld().setBlockState(spring, Blocks.STONE.getDefaultState());
        context.assertTrue(MinerWork.accessAllows(context.getWorld(), other, task),
                "a fila manteve a coleta suspensa depois da remoção da água");
        Optional<BlockPos> resumed = MineDigging.nextTarget(
                context.getWorld(), UUID.randomUUID(), colony.id(), context.getAbsolutePos(ENTRY));
        context.assertTrue(resumed.filter(first::equals).isPresent(), "o corte seguro devia voltar: " + resumed);
        context.complete();
    }

    /** Sem líquido em volta, o mesmo corte é servido — prova que o teste acima mede a água. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_fluid", tickLimit = 20)
    public void theSameCutWithoutWaterIsServed(TestContext context) {
        solidRock(context);

        Colony colony = colony(context);
        BlockPos first = MinecraftTypeAdapter.toBlockPos(mineOf(context, colony).positionAt(0));

        Optional<BlockPos> target = MineDigging.nextTarget(
                context.getWorld(), UUID.randomUUID(), colony.id(), context.getAbsolutePos(ENTRY));

        context.assertTrue(target.isPresent() && target.get().equals(first),
                "sem água, o primeiro corte devia ser servido: " + target.map(BlockPos::toShortString));
        context.complete();
    }

    /** Lava conta igual, e líquido a dois blocos não conta. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_fluid", tickLimit = 20)
    public void onlyATouchingFluidHoldsTheStone(TestContext context) {
        solidRock(context);

        BlockPos stone = context.getAbsolutePos(new BlockPos(4, 4, 4));

        context.getWorld().setBlockState(stone.east(2), Blocks.WATER.getDefaultState());
        context.assertFalse(MineFlooding.holdsBackFluid(context.getWorld(), stone),
                "água a dois blocos segurou a pedra");

        context.getWorld().setBlockState(stone.up(), Blocks.LAVA.getDefaultState());
        context.assertTrue(MineFlooding.holdsBackFluid(context.getWorld(), stone),
                "lava encostada não segurou a pedra");
        context.complete();
    }
}
