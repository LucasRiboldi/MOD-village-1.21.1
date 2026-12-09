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
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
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

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_fluid", tickLimit = 400)
    public void aDryShiftKeepsTheSealAndAdvancesTheStair(TestContext context) {
        checkDryShift(context, Blocks.WATER, 2);
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_fluid", tickLimit = 20)
    public void aDryShiftAlsoWorksAroundLava(TestContext context) {
        checkDryShift(context, Blocks.LAVA, 1);
    }

    private static void checkDryShift(TestContext context, Block fluid, int blockedLane) {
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
        mine.arm(0).rewindTo(blockedPanel);
        BlockPos seal = MinecraftTypeAdapter.toBlockPos(shaft.positionAt(blockedPanel + blockedLane * MineShaft.STAIR_HEADROOM));
        world.setBlockState(seal.down(), fluid.getDefaultState());
        UUID miner = UUID.randomUUID();
        UUID secondMiner = UUID.randomUUID();
        BlockPos entry = context.getAbsolutePos(start);
        BlockPos nextPanel = MinecraftTypeAdapter.toBlockPos(shaft.positionAt(blockedPanel + panel));
        boolean reachedNextPanel = false;
        for (int attempts = 0; attempts <= 2 * panel; attempts++) {
            Optional<BlockPos> target = MineDigging.nextTarget(world, miner, colony.id(), entry);
            context.assertTrue(target.isPresent(), "a descida parou apesar de haver desvio seco");
            BlockPos at = target.orElseThrow();
            context.assertFalse(at.equals(seal), "a frente recebeu a pedra que segura o líquido");
            context.assertTrue(MineDigging.nextTarget(world, secondMiner, colony.id(), entry)
                            .filter(at::equals).isEmpty(),
                    "dois mineiros receberam a mesma frente da escada");
            if (at.equals(nextPanel)) {
                reachedNextPanel = true;
                break;
            }
            world.setBlockState(at, Blocks.AIR.getDefaultState());
        }
        context.assertTrue(reachedNextPanel, "o desvio não voltou ao traçado original");
        context.assertTrue(mine.graph().stairShifts().size() == 1, "a escada não registrou o desvio");
        for (int lane = 0; lane < MineShaft.STAIR_LANES; lane++) {
            BlockPos feet = MinecraftTypeAdapter.toBlockPos(
                    mine.graph().positionAt(shaft, blockedPanel + lane * MineShaft.STAIR_HEADROOM));
            for (int height = 0; height < MineShaft.STAIR_HEADROOM; height++) {
                context.assertTrue(world.isAir(feet.up(height)), "falta espaço de passagem em " + feet.up(height));
            }
            context.assertTrue(world.getBlockState(feet.down()).isOf(Blocks.STONE), "faltou piso no desvio");
        }
        context.assertTrue(world.getBlockState(seal).isOf(Blocks.STONE), "a vedação foi removida");
        context.assertTrue(world.getBlockState(seal.down()).isOf(fluid), "a nascente foi alterada");
        if (fluid == Blocks.WATER) {
            for (int index = blockedPanel + panel; index < blockedPanel + 2 * panel; index++) {
                world.setBlockState(MinecraftTypeAdapter.toBlockPos(shaft.positionAt(index)),
                        Blocks.AIR.getDefaultState());
            }
            BlockPos above = MinecraftTypeAdapter.toBlockPos(shaft.positionAt(blockedPanel - panel));
            walkTheBypass(context, mine, above, nextPanel);
        } else {
            context.complete();
        }
    }

    private static void walkTheBypass(TestContext context, Mine mine, BlockPos above, BlockPos below) {
        VillagerEntity worker = EntityType.VILLAGER.create(context.getWorld());
        worker.refreshPositionAndAngles(above.getX() + 0.5, above.getY(), above.getZ() + 0.5, 0, 0);
        context.getWorld().spawnEntity(worker);
        context.assertTrue(context.getWorld().getBlockState(above.down()).isOf(Blocks.STONE)
                        && context.getWorld().getBlockState(below.down()).isOf(Blocks.STONE),
                "piso faltando nas extremidades do trajeto " + above + " / " + below);
        boolean[] returning = {false};
        boolean[] walkedOnTheShift = {false};
        context.runAtEveryTick(() -> {
            worker.getBrain().forget(MemoryModuleType.WALK_TARGET);
            if (!worker.isOnGround()) {
                return;
            }
            BlockPos here = worker.getBlockPos();
            walkedOnTheShift[0] |= mine.graph().shiftedCells().contains(MinecraftTypeAdapter.toColonyPos(here));
            if (here.equals(below) && !returning[0]) {
                context.assertTrue(walkedOnTheShift[0], "o aldeao nao usou o desvio na descida");
                worker.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.COBBLESTONE, 4));
                returning[0] = true;
                walkedOnTheShift[0] = false;
                worker.getNavigation().stop();
            }
            if (returning[0] && here.equals(above)) {
                context.assertTrue(walkedOnTheShift[0], "o aldeao nao voltou pelo desvio");
                context.assertTrue(worker.getMainHandStack().isOf(Items.COBBLESTONE)
                        && worker.getMainHandStack().getCount() == 4, "a carga da volta foi perdida");
                worker.discard();
                context.complete();
                return;
            }
            if (worker.getNavigation().isIdle()) {
                var path = worker.getNavigation().findPathTo(returning[0] ? above : below, 0);
                context.assertTrue(path != null && path.reachesTarget(), "sem caminho pelo desvio em " + here + " entre " + above + " e " + below);
                worker.getNavigation().startMovingAlong(path, 1);
            }
        });
        context.runAtTick(390, () -> {
            BlockPos here = worker.getBlockPos();
            worker.discard();
            var nav = worker.getNavigation();
            var path = nav.getCurrentPath();
            context.assertTrue(false, "travessia: volta=" + returning[0] + ", pos=" + worker.getPos()
                    + ", bloco=" + here + ", chao=" + worker.isOnGround() + ", inicio=" + above + ", fim=" + below
                    + ", caminho=" + (path == null ? "nenhum" : path.getCurrentNodeIndex() + "/" + path.getLength())
                    + ", velocidade=" + worker.getVelocity());
        });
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
