package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.NeighborhoodRoads;
import com.villagecolony.core.construction.model.NeighborhoodRoutes;
import com.villagecolony.core.construction.model.PathTerrain;
import com.villagecolony.core.construction.model.RoadLines;
import com.villagecolony.core.construction.model.RoadRegions;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.integration.WorldPathTerrain;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;

/** Regra 575: uma obra longe da falha não manda a vila procurar a mesma rua. */
public class BlockedStreetRetryGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "blocked_street_retry", tickLimit = 20)
    public void onlyTheChangedObstructionReopensTheStreetSearch(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(0, 4, 0));
        Map<BlockPos, BlockState> before = new HashMap<>();
        int wall = 9;
        int distantWork = 25;
        BlockPos obstruction = origin.east(wall);
        BlockPos nearbyWork = Math.floorMod(obstruction.getX(), 16) <= 1 ? obstruction.east(2) : obstruction.west(2);
        BlockPos farWork = origin.east(distantWork).south(2);

        try {
            for (BlockPos at : BlockPos.iterate(origin.add(-2, -4, -2), origin.add(32, 3, 2))) {
                int rise = at.getY() - origin.getY();
                boolean solid = rise <= 0 || at.getX() == origin.getX() + wall;
                place(world, before, at.toImmutable(), solid ? Blocks.DIRT.getDefaultState() : Blocks.AIR.getDefaultState());
            }

            ColonyPos hub = at(origin);
            ColonyPos tip = at(origin.east(32));
            Set<ColonyPos> fronts = Set.of(at(origin.west(2)));
            Set<ColonyPos> readGround = Set.of(at(obstruction), at(nearbyWork), at(farWork));
            NeighborhoodRoutes routes = new NeighborhoodRoutes();
            RoadRegions.Memory regions = new RoadRegions.Memory();
            UUID colonyId = UUID.randomUUID();

            build(world, colonyId, hub, fronts, readGround, routes, regions, 0, true);
            context.assertTrue(routes.outcome(NeighborhoodRoutes.Trace.FAILED) >= 5,
                    "o muro deve impedir a rua reta e os desvios de lado");

            place(world, before, farWork.up(), Blocks.DIRT.getDefaultState());
            build(world, colonyId, hub, fronts, readGround, routes, regions, 0, false);
            build(world, colonyId, hub, fronts, readGround, routes, regions, 0, false);
            context.assertTrue(routes.routed() == 0,
                    "uma obra distante disparou " + routes.routed() + " buscas de rua, com "
                            + routes.outcome(NeighborhoodRoutes.Trace.FAILED) + " falhas");

            place(world, before, nearbyWork.up(), Blocks.DIRT.getDefaultState());
            build(world, colonyId, hub, fronts, readGround, routes, regions, 0, false);
            build(world, colonyId, hub, fronts, readGround, routes, regions, 0, false);
            context.assertTrue(routes.outcome(NeighborhoodRoutes.Trace.FAILED) == 0,
                    "mexer no mesmo quadrado sem abrir o muro não deve repetir buscas falhas");

            build(world, colonyId, hub, fronts, readGround, routes, regions, 1, false);
            context.assertTrue(routes.outcome(NeighborhoodRoutes.Trace.FAILED) > 0,
                    "a vila deve conferir o muro de novo no dia seguinte");
            build(world, colonyId, hub, fronts, readGround, routes, regions, 1, false);
            context.assertTrue(routes.routed() == 0, "a conferência diária não deve se repetir no mesmo dia");

            for (int rise = 1; rise <= 3; rise++) {
                place(world, before, obstruction.up(rise), Blocks.AIR.getDefaultState());
            }
            build(world, colonyId, hub, fronts, readGround, routes, regions, 1, false);
            RoadLines.Result opened = build(world, colonyId, hub, fronts, readGround, routes, regions, 1, false);
            context.assertTrue(routes.routed() > 0, "abrir o muro deve liberar outra busca no mesmo dia");
            Set<ColonyPos> street = opened.graph().map(RoadRegions::columnsOf).orElse(Set.of());
            context.assertTrue(street.contains(tip), "a rua deve chegar à ponta depois de abrir o muro");
        } finally {
            before.forEach((pos, state) -> world.setBlockState(pos, state, 18));
        }

        context.complete();
    }

    private static void place(ServerWorld world, Map<BlockPos, BlockState> before, BlockPos at, BlockState state) {
        before.putIfAbsent(at, world.getBlockState(at));
        world.setBlockState(at, state, 18);
    }

    private static ColonyPos at(BlockPos pos) {
        return new ColonyPos(pos.getX(), pos.getY(), pos.getZ());
    }

    private static RoadLines.Result build(ServerWorld world, UUID colonyId, ColonyPos hub, Set<ColonyPos> fronts,
                                          Set<ColonyPos> readGround, NeighborhoodRoutes routes, RoadRegions.Memory regions,
                                          long day, boolean first) {
        WorldPathTerrain terrain = new WorldPathTerrain(world, colonyId);
        PathTerrain strip = new PathTerrain() {
            @Override
            public OptionalInt groundY(int x, int z, int nearY) {
                return terrain.groundY(x, z, nearY);
            }

            @Override
            public boolean blocked(int x, int z) {
                return x < hub.x() - 2 || x > hub.x() + 32 || Math.abs(z - hub.z()) > 2 || terrain.blocked(x, z);
            }
        };
        int[] edge = {hub.x() - 2, hub.z(), hub.x() + 32, hub.z()};
        Set<Long> dirty = RoadRegions.confirm(regions, RoadRegions.fingerprints(Set.of(), readGround, fronts, strip),
                Set.of(), first);

        return NeighborhoodRoads.build(Set.of(), hub, fronts, strip, routes, dirty, edge, day, new boolean[4], edge);
    }
}
