package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.core.construction.model.PathStep;
import com.villagecolony.core.construction.model.RoadGraph;
import com.villagecolony.core.coordination.WorkClock;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.Side;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.data.save.ColonySavedData;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.MineMouth;
import com.villagecolony.fabric.integration.MineYard;
import com.villagecolony.fabric.integration.VillageRoad;
import com.villagecolony.fabric.integration.WorldPathTerrain;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Regra 386 (nota do jogo da 0.4.148, K5 🅱️: "o caminho do arco da mina até a casa do mineiro tem que ter um caminho que
 * una os dois e esse caminho deve ser unido até o grafo mais perto existente"): a leitura das entradas traz o caminho
 * entre a porta da casa do mineiro e a entrada da mina, e as duas pontas buscam a linha de mais longe.
 */
public class MineHomeWayGameTest implements FabricGameTest {

    private static final int SIZE = 40;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_home_way", tickLimit = 20)
    public void theMinerHomeAndTheMineAreJoined(TestContext context) {
        ServerWorld world = context.getWorld();
        // Longe da bateria: a plataforma de 40 e a mina invadiam a arena do pastor ao lado (ShepherdRoundGameTest).
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 96, 1)).add(2_750_000, 0, 2_750_000);

        chunks(world, origin, true);

        for (BlockPos at : BlockPos.iterate(origin, origin.add(SIZE, 0, SIZE))) {
            world.setBlockState(at, Blocks.GRASS_BLOCK.getDefaultState(), 18);
        }

        // As duas entradas ficam em braços diferentes para testar a ligação entre elas.
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(origin.add(20, 1, 25));
        Colony colony = fixture.colony();
        // A casa do mineiro: uma caixa de 5 por 5 com a porta no lado sul, virada para a mina.
        BlockPos door = origin.add(7, 1, 24);
        Building house = new Building(UUID.randomUUID(), colony.id(),
                new ResourceId("villagecolony", "colony/plains/" + MineHomePlans.MODEL),
                MinecraftTypeAdapter.toColonyPos(origin.add(5, 1, 20)), MinecraftTypeAdapter.toColonyPos(origin.add(9, 4, 24)),
                true);

        try {
            world.setBlockState(door, Blocks.OAK_DOOR.getDefaultState().with(DoorBlock.FACING, Direction.NORTH), 18);
            world.setBlockState(door.up(), Blocks.OAK_DOOR.getDefaultState().with(DoorBlock.FACING, Direction.NORTH)
                    .with(DoorBlock.HALF, DoubleBlockHalf.UPPER), 18);
            VillageColonyMod.BUILDINGS.register(house);

            BlockPos mouth = origin.add(20, 1, 30);

            VillageColonyMod.MINES.open(colony.id(), com.villagecolony.core.construction.model.MineShaft.from(
                    MinecraftTypeAdapter.toColonyPos(mouth), com.villagecolony.core.type.Side.SOUTH));
            MineMouth.furnish(world, mouth, Direction.SOUTH, false);

            WorldPathTerrain terrain = new WorldPathTerrain(world, colony.id());
            StructureFronts.Reading reading = StructureFronts.read(world, colony, terrain, Set.of());
            Set<ColonyPos> mine = MineGates.fronts(world, colony, terrain);
            ColonyPos gate = mine.stream().findFirst().orElseThrow();

            context.assertTrue(reading.mineWay().contains(gate),
                    "Regra 386: o caminho da casa do mineiro não chega à entrada da mina " + gate + ": " + reading.mineWay());
            context.assertTrue(reading.planned().containsAll(reading.mineWay()),
                    "Regra 386: o caminho da mina não entrou no grafo como planejado");
            context.assertTrue(reading.far().contains(gate), "Regra 386: a entrada da mina não busca a linha de longe");
            context.assertTrue(reading.far().stream().anyMatch(at -> Math.abs(at.x() - door.getX()) <= 1
                    && Math.abs(at.z() - door.getZ()) <= 2 && !at.equals(gate)),
                    "Regra 386: a porta da casa do mineiro não busca a linha de longe: " + reading.far());

            ColonyPos front = reading.far().stream().filter(at -> !at.equals(gate)).findFirst().orElseThrow();
            long houseColumn = ColonyRoads.column(front.x(), front.z());
            long gateColumn = ColonyRoads.column(gate.x(), gate.z());
            var pair = List.of(Math.min(houseColumn, gateColumn), Math.max(houseColumn, gateColumn));
            var store = ColonySavedData.get(world.getServer()).roadGraphs();
            terrain.floorAnywhereAt(reading.fronts());
            List<Integer> limits = List.of(origin.getX(), origin.getZ(), origin.getX() + SIZE, origin.getZ() + SIZE);
            for (int turn = 1; turn <= 3; turn++) {
                var result = RoadGraphBuilds.build(new RoadGraphBuilds.Input(colony.id(), Set.of(), reading.planned(),
                        colony.center(), reading.fronts(), Set.of(), terrain, 16, turn, Set.of(), Set.of(),
                        store.graph(colony.id()), limits, 0, reading.far(), store, List.of(), reading.mineHome()));
                var built = result.graph().orElseThrow();
                store.update(colony.id(), built);
            }
            var link = store.routes(colony.id()).links().get(pair);
            context.assertTrue(link != null && !link.columns().isEmpty(),
                    "Regra 386: o grafo descartou a ligação entre a casa e o arco: " + link);
            var primary = store.graph(colony.id()).orElseThrow().edges().stream()
                    .filter(edge -> edge.roadClass() == RoadGraph.RoadClass.PRIMARY)
                    .flatMap(edge -> edge.columns().stream())
                    .collect(java.util.stream.Collectors.toSet());
            context.assertTrue(primary.contains(front) && primary.contains(gate) && primary.containsAll(link.columns()),
                    "Regra 386: a ligação entre a casa e o arco ficou sem acesso pela rede");
        } finally {
            VillageColonyMod.MINES.removeOfColony(colony.id());
            VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
            fixture.cleanUp();

            for (BlockPos at : BlockPos.iterate(origin, origin.add(SIZE, 9, SIZE))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), 18);
            }

            chunks(world, origin, false);
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_home_way_paving", tickLimit = 20)
    public void theYardOnlyCountsAsRoadAfterPaving(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos mouth = context.getAbsolutePos(new BlockPos(3, 50, 3));
        BlockPos arch = MineYard.underTheArch(mouth, Direction.SOUTH);
        BlockPos street = arch.north(MineYard.RADIUS + 1);
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(street.up());
        UUID colonyId = fixture.colony().id();
        BlockPos isolated = street.west(12).up(8);
        VillagerEntity keeper = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, street.up());
        VillageColonyMod.WORKERS.register(keeper.getUuid(), colonyId).assign(ProfessionType.GROUNDSKEEPER);
        fixture.owning(keeper.getUuid());
        long time = world.getTimeOfDay();

        try {
            world.setTimeOfDay(Math.floorDiv(time, WorkClock.DAY) * WorkClock.DAY + 1_000);
            VillageColonyMod.MINES.open(colonyId, com.villagecolony.core.construction.model.MineShaft.from(
                    MinecraftTypeAdapter.toColonyPos(mouth), Side.SOUTH));
            world.setBlockState(arch, Blocks.DIRT_PATH.getDefaultState(), 18);
            world.setBlockState(street, Blocks.DIRT_PATH.getDefaultState(), 18);
            world.setBlockState(isolated, Blocks.STONE.getDefaultState(), 18);
            for (BlockPos at : BlockPos.iterate(street, arch)) {
                world.setBlockState(at.down(), Blocks.DIRT.getDefaultState(), 18);
            }
            List<PathStep> queued = new ArrayList<>();
            for (int i = 0; i < 64; i++) {
                queued.add(new PathStep(isolated.getX() - i, isolated.getY(), isolated.getZ(), Side.SOUTH, 0, 0));
            }
            for (int gap = 1; gap <= MineYard.RADIUS; gap++) {
                BlockPos floor = arch.north(gap);
                world.setBlockState(floor, Blocks.STONE.getDefaultState(), 18);
                context.assertTrue(RoadGraphRefresh.pathInColumn(world, floor, null).isEmpty(),
                        "Regra 386: a pedra do pátio entrou como rua pronta em " + floor);
                queued.add(new PathStep(floor.getX(), floor.getY(), floor.getZ(), Side.SOUTH, 0, 0));
            }
            PathLinks.offerRepair(colonyId, queued);
            for (int gap = 1; gap <= MineYard.RADIUS; gap++) {
                BlockPos floor = street.south(gap);
                PathPaving.pass(world, fixture.colony());
                context.assertTrue(VillageRoad.isPaving(world, floor)
                                && RoadGraphRefresh.pathInColumn(world, floor, null).filter(floor::equals).isPresent(),
                        "o Zelador precisa prolongar a rua antes da coluna isolada: " + floor);
                context.assertFalse(new WorldPathTerrain(world, colonyId).blocked(floor.getX(), floor.getZ()),
                        "o calçamento não pode bloquear a coluna do pátio em " + floor);
                keeper.refreshPositionAndAngles(floor.up(), 0, 0);
            }
            for (BlockPos at : BlockPos.iterate(street, arch)) {
                context.assertTrue(RoadGraphRefresh.pathInColumn(world, at, null).filter(at::equals).isPresent(),
                        "faltou pavimento entre a rua e o arco em " + at);
            }
            context.assertTrue(world.getBlockState(isolated).isOf(Blocks.STONE),
                    "a coluna distante deve esperar o calçamento do ramal acessível");
        } finally {
            world.setTimeOfDay(time);
            PathPaving.takeTurn(colonyId);
            PathLinks.drop(colonyId);
            keeper.discard();
            world.setBlockState(isolated, Blocks.AIR.getDefaultState(), 18);
            VillageColonyMod.MINES.removeOfColony(colonyId);
            fixture.cleanUp();
            for (BlockPos at : BlockPos.iterate(street.down(), arch)) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), 18);
            }
        }

        context.complete();
    }

    private static void chunks(ServerWorld world, BlockPos origin, boolean forced) {
        for (int x = origin.getX() >> 4; x <= (origin.getX() + SIZE) >> 4; x++) {
            for (int z = origin.getZ() >> 4; z <= (origin.getZ() + SIZE) >> 4; z++) {
                world.setChunkForced(x, z, forced);
            }
        }
    }
}
