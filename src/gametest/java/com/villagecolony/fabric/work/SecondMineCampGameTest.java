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
import com.villagecolony.fabric.integration.BlockProtection;
import com.villagecolony.fabric.integration.MineCamp;
import com.villagecolony.fabric.integration.MineMouths;
import com.villagecolony.fabric.integration.UnderPieceFill;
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
        well(world, center);
        Mine primary = VillageColonyMod.MINES.open(id,
                MineShaft.from(MinecraftTypeAdapter.toColonyPos(center.add(-27, 0, 0)), Side.EAST));
        VillagerEntity miner = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, center.east(4));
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
            theCampNeverCoversItsStair(context, world, mouth, descent, site.buildingId(), id);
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

    /**
     * Regra 489 (jogo da 0.4.244: o piso do canteiro tampou a escada e 32 tentativas pararam no mesmo degrau): o degrau
     * que passa por dentro da caixa do canteiro é da mina, e o aterro sob a construção não o preenche.
     */
    private static void theCampNeverCoversItsStair(TestContext context, ServerWorld world, BlockPos mouth,
                                                   Direction descent, UUID campId, UUID colonyId) {
        Building camp = VillageColonyMod.BUILDINGS.ofColony(colonyId).stream()
                .filter(building -> building.id().equals(campId)).findFirst().orElseThrow();
        java.util.List<BlockPos> open = MineMouths.stairCells(mouth, descent).stream()
                .filter(cell -> cell.getY() < mouth.getY() && cell.getY() >= mouth.getY() - 4
                        && cell.getX() >= camp.min().x() && cell.getX() <= camp.max().x()
                        && cell.getZ() >= camp.min().z() && cell.getZ() <= camp.max().z()).toList();

        context.assertTrue(!open.isEmpty(), "o teste precisa de degraus dentro da caixa do canteiro");
        // Regra 703 (jogo da 0.4.318): a areia acima do degrau está na caixa do canteiro, e nem por isso é da casa.
        java.util.Set<BlockPos> stair = java.util.Set.copyOf(MineMouths.stairCells(mouth, descent));
        BlockPos under = open.stream().filter(cell -> !stair.contains(cell.up()) && BlockProtection.isColonyBuilt(cell.up()))
                .findFirst().orElseThrow(() -> new AssertionError("o teste precisa de um degrau sob a caixa do canteiro"));
        world.setBlockState(under, Blocks.SANDSTONE.getDefaultState());
        world.setBlockState(under.up(), Blocks.SAND.getDefaultState());
        context.assertFalse(MineSettling.looseAbove(world, under),
                "Regra 703: o mineiro larga o degrau " + under.toShortString() + " por causa da areia do canteiro");
        context.assertTrue(MineSettling.shoreUp(world, under) && world.getBlockState(under.up()).isOf(Blocks.SANDSTONE),
                "Regra 703: a areia acima do degrau não virou arenito");
        world.setBlockState(under.up(), Blocks.AIR.getDefaultState());

        for (BlockPos cell : open) {
            context.assertFalse(BlockProtection.isColonyBuilt(cell),
                    "o piso do canteiro protege o degrau " + cell.toShortString() + " contra a picareta");
            world.setBlockState(cell.withY(mouth.getY() - 7), Blocks.STONE.getDefaultState());
            for (int y = mouth.getY() - 6; y < mouth.getY() - 1; y++) {
                world.setBlockState(cell.withY(y), Blocks.AIR.getDefaultState());
            }
        }
        // O piso do canteiro ainda de pé em cima do degrau de baixo: era o que o aterro tomava por vão.
        BlockPos lid = open.stream().filter(cell -> cell.getY() == mouth.getY() - 2).findFirst().orElseThrow().up();
        world.setBlockState(lid, Blocks.SANDSTONE.getDefaultState());
        UnderPieceFill.fillBuilding(world, camp, 512);
        context.assertTrue(world.getBlockState(lid.down()).isAir(), "o aterro sob o canteiro fechou a escada da mina");
        world.setBlockState(lid, Blocks.AIR.getDefaultState());
    }

    static void registerBuilding(Colony colony, int offset, boolean finished) {
        ColonyPos center = colony.center();
        ColonyPos at = new ColonyPos(center.x() + offset % 7 - 3, center.y(), center.z() + offset / 7 - 2);
        VillageColonyMod.BUILDINGS.register(new Building(UUID.randomUUID(), colony.id(),
                new ResourceId("villagecolony", "test_house"), at, at, finished));
    }

    /** Regra 605: o centro fica debaixo do telhado do poço, com o sino pendurado na viga. */
    static void well(ServerWorld world, BlockPos center) {
        for (int y = -7; y <= 0; y++) {
            world.setBlockState(center.up(y), Blocks.STONE_BRICKS.getDefaultState());
        }
        world.setBlockState(center.up(), Blocks.OAK_PLANKS.getDefaultState());
        for (BlockPos roof : BlockPos.iterate(center.add(-2, 2, -2), center.add(2, 2, 2))) {
            world.setBlockState(roof, Blocks.OAK_PLANKS.getDefaultState());
        }
    }

    static void plateau(ServerWorld world, BlockPos center) {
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
