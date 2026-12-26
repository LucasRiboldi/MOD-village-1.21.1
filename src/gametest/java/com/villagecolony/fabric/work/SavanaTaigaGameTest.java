package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.KnownFarmland;
import com.villagecolony.fabric.integration.MineFlooding;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.Direction;

import java.util.List;
import java.util.UUID;

/** Recria os sintomas observados na Savana e na Taiga no playtest da 0.4.289. */
public class SavanaTaigaGameTest implements FabricGameTest {

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "taiga_field_outside_build", tickLimit = 30)
    public void aFarmerDoesNotOpenAFieldWithoutAnApprovedWork(TestContext context) throws Exception {
        var world = context.getWorld();
        var base = context.getAbsolutePos(new BlockPos(0, 67, 0));
        var corner = base.add(14, 0, 14);
        var crop = base.south(4).up();
        var fixture = ColonyFixture.colonyAtWorld(crop);
        UUID colony = fixture.colony().id();
        var farmer = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, crop.south());
        fixture.owning(farmer.getUuid());
        BlockPos chest = crop.north();
        var storage = WorkerStorage.of(farmer.getUuid(), pos(chest));
        VillageColonyMod.STORAGES.register(storage);
        try {
            for (BlockPos at : BlockPos.iterate(base, corner)) {
                world.setBlockState(at.down(), Blocks.STONE.getDefaultState());
                world.setBlockState(at, Blocks.GRASS_BLOCK.getDefaultState());
            }
            world.setBlockState(crop.down(), Blocks.FARMLAND.getDefaultState(), Block.NOTIFY_LISTENERS);
            world.setBlockState(crop, Blocks.WHEAT.getDefaultState(), Block.NOTIFY_LISTENERS);
            world.setBlockState(chest, Blocks.CHEST.getDefaultState());
            ChestDepositor.deposit(world, pos(chest), Items.WHEAT_SEEDS, 16);
            KnownFarmland.register(colony, crop.down());

            var step = FarmerWork.class.getDeclaredMethod("step", ServerWorld.class, UUID.class, FarmerWork.Job.class);
            step.setAccessible(true);
            step.invoke(null, world, farmer.getUuid(), farmJob(colony, crop));

            for (BlockPos at : BlockPos.iterate(base, corner)) {
                if (!at.equals(crop.down())) {
                    context.assertTrue(world.getBlockState(at).isOf(Blocks.GRASS_BLOCK),
                            "o fazendeiro abriu terra ou água fora de uma roça aprovada");
                }
            }
        } finally {
            farmer.discard();
            fixture.cleanUp();
            fill(world, base.down(), corner.up(2), Blocks.AIR);
        }
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "taiga_two_farmers_bone_meal", tickLimit = 30)
    public void twoFarmersPickDifferentCropsBeforeEitherArrives(TestContext context) throws ReflectiveOperationException {
        var world = context.getWorld();
        var shared = context.getAbsolutePos(new BlockPos(3, 55, 3));
        var other = shared.east(FarmShares.ZONE + 1); // outra roça solta: a mesma é de um fazendeiro por vez (Regra 735)
        var fixture = ColonyFixture.colonyAtWorld(shared);
        UUID colony = fixture.colony().id();
        var first = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, shared.south());
        var second = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, shared.north());
        try {
            for (BlockPos crop : List.of(shared, other)) {
                world.setBlockState(crop.down(), Blocks.FARMLAND.getDefaultState());
                world.setBlockState(crop, Blocks.WHEAT.getDefaultState());
                KnownFarmland.register(colony, crop.down());
            }
            var a = farmJob(colony, shared);
            var b = farmJob(colony, shared);
            context.assertTrue(BoneMealRound.aim(world, first, a) && shared.equals(a.target),
                    "o primeiro fazendeiro deve escolher a lavoura mais próxima");
            context.assertTrue(BoneMealRound.aim(world, second, b) && other.equals(b.target),
                    "os dois fazendeiros escolheram o mesmo pé antes de aplicar o adubo");
            BoneMealRound.apply(world, first, a, WorkerStorage.of(first.getUuid(), pos(shared.north(3))));
            BoneMealRound.apply(world, second, b, WorkerStorage.of(second.getUuid(), pos(shared.north(3))));
            for (BlockPos crop : List.of(shared, other)) {
                context.assertTrue(world.getBlockState(crop).get(net.minecraft.block.CropBlock.AGE) > 0,
                        "cada pé reservado deve receber adubo");
            }
        } finally {
            first.discard();
            second.discard();
            BoneMealRound.forget(colony);
            fixture.cleanUp();
            fill(world, shared.down(), other, Blocks.AIR);
        }
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "savana_farm_water_downhill", tickLimit = 85)
    public void aNewFarmKeepsItsIrrigationOnTheSlope(TestContext context) {
        var world = context.getWorld();
        var water = context.getAbsolutePos(new BlockPos(3, 68, 3));
        var fixture = ColonyFixture.colonyAtWorld(water);
        var source = new BlueprintBlock(new ColonyPos(0, 0, 0), new ResourceId("minecraft", "water"));
        var bed = new BlueprintBlock(new ColonyPos(-1, 0, 0), new ResourceId("minecraft", "farmland"));
        var blueprint = Blueprint.of(new ResourceId("villagecolony", "colony/savana_test_farm"), List.of(source, bed));
        UUID colony = fixture.colony().id();
        var project = ConstructionProject.plan(colony, blueprint, pos(water));
        var job = new BuilderWork.Job(Task.create(colony, TaskType.BUILD, TaskPriority.CONSTRUCTION,
                ResourceType.GRASS_BLOCK, 1), project.id());
        fill(world, water.add(-2, -1, -1), water.add(3, -1, 1), Blocks.DIRT);
        for (Direction side : List.of(Direction.NORTH, Direction.WEST, Direction.SOUTH)) {
            world.setBlockState(water.offset(side), Blocks.DIRT.getDefaultState());
        }
        world.setBlockState(water.west(), Blocks.FARMLAND.getDefaultState());
        BuilderPlacement.placeOne(world, project, job, UUID.randomUUID(), source, water);
        world.scheduleFluidTick(water, Fluids.WATER, 1);
        UUID farmer = UUID.randomUUID();
        FarmOwners.own(farmer, BlockBox.create(water.west(), water));
        context.runAtTick(35, () -> {
            assertContained(context, world, water);
            world.setBlockState(water.east(), Blocks.AIR.getDefaultState());
            // A versão anterior deixou a roça sem uma borda. A primeira ronda do dia a verifica.
            FarmIrrigation.checkOnFirstRound(world, colony, farmer);
            world.scheduleFluidTick(water, Fluids.WATER, 1);
        });
        context.runAtTick(70, () -> {
            try {
                assertContained(context, world, water);
                context.assertTrue(world.getBlockState(water.east()).isOf(Blocks.DIRT),
                        "a primeira ronda do dia precisa restaurar a borda erodida");
            } finally {
                FarmOwners.forget(farmer);
                fixture.cleanUp();
                fill(world, water.add(-2, -2, -5), water.add(10, 1, 5), Blocks.AIR);
            }
            context.complete();
        });
    }

    private static void assertContained(TestContext context, ServerWorld world, BlockPos water) {
        context.assertTrue(world.getFluidState(water).isStill(), "a fonte de irrigação deve permanecer");
        context.assertTrue(world.getFluidState(water.east()).isEmpty() && world.getFluidState(water.east(2)).isEmpty(),
                "a água da plantação escapou pela borda mais baixa");
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "savana_mine_round_wait", tickLimit = 120)
    public void aBlockedCoalRoundCanResumeWhenItsApproachClears(TestContext context) {
        var world = context.getWorld();
        var center = context.getAbsolutePos(new BlockPos(8, 76, 8));
        var hall = pos(center);
        var mine = Mine.open(UUID.randomUUID(), MineShaft.from(pos(center.up(30).west(50)), Side.NORTH));
        var feet = MineRounds.atWall(hall, Side.EAST);
        var gallery = new MineRound.Gallery(Side.EAST, 1);
        var target = MinecraftTypeAdapter.toBlockPos(gallery.cell(feet, 1, 0, 0));
        var barrier = MinecraftTypeAdapter.toBlockPos(gallery.cell(feet, 1, -1, 0));
        var areaStart = center.add(-5, -1, -5);
        var areaEnd = target.add(2, 3, 5);
        try {
            for (Side side : Side.values()) {
                var wall = MineRounds.atWall(hall, side);
                mine.graph().recordRound(new MineRound(wall, side == Side.EAST ? List.of(gallery) : List.of(), false));
            }
            fill(world, areaStart, new BlockPos(areaEnd.getX(), center.getY() - 1, areaEnd.getZ()), Blocks.STONE);
            fill(world, areaStart.up(4), areaEnd, Blocks.STONE);
            world.setBlockState(target, Blocks.COAL_ORE.getDefaultState());
            context.assertTrue(MineRounds.hallNetwork(world, mine, hall).filter(target::equals).isPresent(),
                    "o veio de carvão tem de ser a frente da ronda antes do bloqueio");
            world.setBlockState(barrier, Blocks.BEDROCK.getDefaultState());
            context.assertTrue(MineRounds.hallNetwork(world, mine, hall).isEmpty(),
                    "a ronda não deve mandar o mineiro entrar com a frente bloqueada");
            world.setBlockState(barrier, Blocks.AIR.getDefaultState());
        } catch (RuntimeException e) {
            fill(world, areaStart, areaEnd, Blocks.AIR);
            throw e;
        }
        context.runAtTick(MineRounds.RETRY_TICKS + 2, () -> {
            try {
                context.assertTrue(MineRounds.hallNetwork(world, mine, hall).filter(target::equals).isPresent(),
                        "o mineiro perdeu a frente de carvão mesmo depois de a passagem voltar");
                // Simula a marca gravada pela 0.4.289 antes de o save ser aberto nesta versão.
                var legacy = Mine.open(mine.colonyId(), mine.shaft());
                for (Side side : Side.values()) {
                    var wall = MineRounds.atWall(hall, side);
                    legacy.graph().recordRound(new MineRound(wall, side == Side.EAST ? List.of(gallery) : List.of(), true));
                }
                context.assertTrue(MineRounds.hallNetwork(world, legacy, hall).filter(target::equals).isPresent(),
                        "a frente bloqueada de um save antigo deve voltar a ser elegível");
            } finally {
                fill(world, areaStart, areaEnd, Blocks.AIR);
            }
            context.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "taiga_mine_open_wall", tickLimit = 35)
    public void theAlreadyOpenStairSealsItsWallAndKeepsThePlannedPassage(TestContext context) {
        var world = context.getWorld();
        var mouth = context.getAbsolutePos(new BlockPos(7, 165, 7));
        var shaft = MineShaft.from(pos(mouth), Side.NORTH);
        var mine = Mine.open(UUID.randomUUID(), shaft);
        var arm = mine.arm(0);
        var from = mouth.add(-10, -19, -10);
        var to = mouth.add(10, 2, 10);
        VillageColonyMod.MINES.restore(mine);
        try {
            fill(world, from, to, Blocks.STONE);
            BlockPos sideGap = null;
            BlockPos inside = null;
            for (int index = 0; index < 108; index++) {
                var cell = MinecraftTypeAdapter.toBlockPos(arm.nextPosition());
                world.setBlockState(cell, Blocks.AIR.getDefaultState());
                if (sideGap == null && index >= 36 && index < 90 && cell.getY() < mouth.getY() - 2
                        && index % MineShaft.STAIR_HEADROOM == 0) {
                    for (Direction side : Direction.Type.HORIZONTAL) {
                        if (!MineFlooding.isPassage(cell.offset(side)) && MineFlooding.isPassage(cell.offset(side.getOpposite()))) {
                            sideGap = cell.offset(side);
                            inside = cell.offset(side.getOpposite());
                            break;
                        }
                    }
                }
            }
            context.assertTrue(sideGap != null && inside != null, "a arena precisa de uma face externa");
            world.setBlockState(sideGap, Blocks.AIR.getDefaultState());
            world.setBlockState(inside, Blocks.AIR.getDefaultState());
            MineStairKeeper.check(world, mine, arm);
            context.assertTrue(world.getBlockState(inside).isAir(), "o reparo fechou a passagem prevista");
            context.assertTrue(world.getBlockState(sideGap).isFullCube(world, sideGap),
                    "a escada já aberta ficou com a face lateral vazia para a caverna");
        } finally {
            VillageColonyMod.MINES.removeOfColony(mine.colonyId());
            fill(world, from, to, Blocks.AIR);
        }
        context.complete();
    }

    private static FarmerWork.Job farmJob(UUID colony, BlockPos center) throws ReflectiveOperationException {
        var constructor = FarmerWork.Job.class.getDeclaredConstructor(Task.class, BlockPos.class);
        constructor.setAccessible(true);
        return constructor.newInstance(Task.create(colony, TaskType.COLLECT_FOOD, TaskPriority.PRODUCTION,
                ResourceType.WHEAT, 2), center);
    }

    private static ColonyPos pos(BlockPos at) {
        return MinecraftTypeAdapter.toColonyPos(at);
    }

    private static void fill(ServerWorld world, BlockPos from, BlockPos to, Block block) {
        for (BlockPos at : BlockPos.iterate(from, to)) {
            world.setBlockState(at, block.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
    }
}
