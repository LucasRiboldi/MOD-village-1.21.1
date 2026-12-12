package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.Side;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.MineCamp;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.UUID;

public final class SecondMineCampGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "second_mine_camp", tickLimit = 120)
    public void aFinishedVillageBuildsOneCampAndItsMinerUsesIt(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos center = context.getAbsolutePos(new BlockPos(1, 1, 1)).add(1_000_000, 4, 3_300_000);
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(center);
        Colony colony = fixture.colony();
        UUID id = colony.id();
        VillageBounds bounds = new VillageBounds(center.getX() - 28, center.getY() - 4, center.getZ() - 30,
                center.getX() + 28, center.getY() + 8, center.getZ() + 30);
        colony.restoreBounds(bounds);
        plateau(world, center);
        Mine primary = VillageColonyMod.MINES.open(id,
                MineShaft.from(MinecraftTypeAdapter.toColonyPos(center.add(-27, 0, 0)), Side.EAST));
        VillagerEntity miner = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, center);
        fixture.owning(miner.getUuid());
        VillageColonyMod.WORKERS.register(miner.getUuid(), id).assign(ProfessionType.MINER);

        try {
            for (int i = 0; i < 25; i++) {
                registerBuilding(colony, i, true);
            }
            registerBuilding(colony, 25, false);

            context.assertTrue(SecondMineCamp.plan(world, colony, 1).isEmpty(), "25 obras prontas ainda não bastam");
            registerBuilding(colony, 26, true);
            ConstructionProject camp = SecondMineCamp.plan(world, colony, 1).orElseThrow(
                    () -> new AssertionError("26 obras prontas deveriam abrir o segundo canteiro"));
            context.assertTrue(SecondMineCamp.activate(world, colony).isEmpty(), "a mina não abre com a obra em curso");

            BuildClosing.finishBySurging(world, colony, camp);
            MineWorkSites.update(world, colony);
            context.assertTrue(VillageColonyMod.MINES.inColony(id).size() == 2,
                    "o segundo local de escavação não foi registrado");
            Mine secondary = VillageColonyMod.MINES.inColony(id).getLast();
            Mine.Camp site = secondary.camp().orElseThrow();
            BlockPos mouth = MinecraftTypeAdapter.toBlockPos(site.mouth());
            Direction descent = MinecraftTypeAdapter.toDirection(site.descent());

            context.assertTrue(MineEdge.nearTheEdge(bounds, mouth), "a entrada ficou fora da borda da vila");
            context.assertTrue(MineCamp.hasArchFloor(world, mouth, descent), "a fileira sob o arco tem um buraco");
            context.assertTrue(world.getBlockState(mouth).getCollisionShape(world, mouth).isEmpty(),
                    "o vão do arco está fechado");
            Building home = VillageColonyMod.BUILDINGS.ofColony(id).stream()
                    .filter(building -> building.id().equals(site.buildingId())).findFirst().orElseThrow();
            context.assertTrue(BedChoice.homeOf(world, miner).map(MinecraftTypeAdapter::toColonyPos)
                    .filter(home::contains).isPresent(), "o mineiro não recebeu a cama da segunda mina");
            context.assertTrue(MineWorkSites.forWorker(id, miner.getUuid()).orElseThrow() == secondary,
                    "o morador ainda cava na mina principal");
            context.assertTrue(VillageColonyMod.MINES.of(id).orElseThrow() == primary, "a mina principal mudou");
            context.assertTrue(SecondMineCamp.plan(world, colony, 1).isEmpty(), "a segunda mina abriu outra obra");

            var bunker = new com.villagecolony.core.construction.model.MineBunker(
                    MinecraftTypeAdapter.toColonyPos(mouth.down(10)), com.villagecolony.core.type.Side.SOUTH);
            secondary.graph().recordBunker(bunker);
            BlockPos head = MinecraftTypeAdapter.toBlockPos(bunker.bedHead(0));
            miner.getBrain().remember(net.minecraft.entity.ai.brain.MemoryModuleType.HOME,
                    net.minecraft.util.math.GlobalPos.create(world.getRegistryKey(), head));
            MineWorkSites.update(world, colony);
            context.assertTrue(MineWorkSites.forWorker(id, miner.getUuid()).orElseThrow() == secondary
                    && BedChoice.homeOf(world, miner).filter(head::equals).isPresent(),
                    "o despacho trocou o titular ou a cama do bunker da segunda mina");

            world.setBlockState(mouth.down(), Blocks.AIR.getDefaultState());
            context.assertFalse(MineCamp.hasArchFloor(world, mouth, descent), "o buraco sob o vão não foi detectado");
        } finally {
            miner.discard();
            fixture.cleanUp();
            MineWorkSites.update(world, colony);
        }

        context.complete();
    }

    private static void registerBuilding(Colony colony, int offset, boolean finished) {
        ColonyPos center = colony.center();
        ColonyPos at = new ColonyPos(center.x() + offset % 7 - 3, center.y(), center.z() + offset / 7 - 2);
        VillageColonyMod.BUILDINGS.register(new Building(UUID.randomUUID(), colony.id(),
                new ResourceId("villagecolony", "test_house"), at, at, finished));
    }

    private static void plateau(ServerWorld world, BlockPos center) {
        for (int x = -42; x <= 42; x++) {
            for (int z = -42; z <= 42; z++) {
                world.setBlockState(center.add(x, -3, z), Blocks.STONE.getDefaultState());
                world.setBlockState(center.add(x, -2, z), Blocks.DIRT.getDefaultState());
                world.setBlockState(center.add(x, -1, z), Blocks.GRASS_BLOCK.getDefaultState());
                for (int y = 0; y < 8; y++) {
                    world.setBlockState(center.add(x, y, z), Blocks.AIR.getDefaultState());
                }
            }
        }
    }
}
