package com.villagecolony.fabric.work;

import com.villagecolony.fabric.integration.PlayerGround;
import com.villagecolony.fabric.integration.TerrainEdits;
import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.RoadGraph;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.data.save.ColonySavedData;
import com.villagecolony.fabric.integration.BlockProtection;
import com.villagecolony.fabric.integration.VillageRoad;
import com.villagecolony.fabric.world.GeneratedVillages;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** Leitura de superfície em fatias. ADR-090. */
final class TerrainChronicleCapture {
    private static final int SURFACE_DEPTH = 12;
    private static final int GROUND_SEARCH_DEPTH = 48;
    private static final double BODY_HALF_WIDTH = 0.3;
    private static final double BODY_HEIGHT = 1.95;
    private static final int UNITS = 16;

    record Structure(String id, String type, ColonyPos min, ColonyPos max, boolean finished) {
        boolean covers(int x, int z) {
            return x >= min.x() && x <= max.x() && z >= min.z() && z <= max.z();
        }
    }

    record Layout(VillageBounds bounds, ColonyPos center, List<Structure> structures,
                  boolean roadPublished, List<ColonyPos> road, RoadGraph roadGraph) {
        int depth() {
            return bounds.maxZ() - bounds.minZ() + 1;
        }

        long size() {
            return (bounds.maxX() - (long) bounds.minX() + 1) * depth();
        }
    }

    record Run(int length, String state) {}
    record Fluid(int y, String type) {}
    record Floor(int y16, int rise16, String axis) {}
    record Entrance(int y, String facing, String structure) {}
    record Column(int index, boolean known, int low, Integer ground, Integer top, List<Run> runs,
                  List<Fluid> fluids, List<Floor> floors, List<Entrance> entrances, List<Integer> edits,
                  int by) {}

    private TerrainChronicleCapture() {}

    static Layout layout(ServerWorld world, Colony colony) {
        List<Structure> structures = new ArrayList<>();
        for (var building : VillageColonyMod.BUILDINGS.ofColony(colony.id())) {
            structures.add(new Structure(building.id().toString(), building.blueprint().toString(),
                    building.min(), building.max(), building.finished()));
        }
        var center = colony.center();
        for (var box : GeneratedVillages.structuresAt(world, center.x(), center.z())) {
            var min = new ColonyPos(box.getMinX(), box.getMinY(), box.getMinZ());
            var max = new ColonyPos(box.getMaxX(), box.getMaxY(), box.getMaxZ());
            structures.add(new Structure("village:" + min + ":" + max, "village", min, max, true));
        }
        structures.sort(Comparator.comparing(Structure::id));
        var graph = ColonySavedData.get(world.getServer()).roadGraphs().graph(colony.id());
        var bounds = colony.bounds().orElseThrow();
        List<ColonyPos> road = graph.stream().flatMap(value -> Stream.concat(
                        value.edges().stream().flatMap(edge -> edge.columns().stream()),
                        value.nodes().stream().map(RoadGraph.Node::position)))
                .filter(point -> point.x() >= bounds.minX() && point.x() <= bounds.maxX()
                        && point.z() >= bounds.minZ() && point.z() <= bounds.maxZ())
                .distinct().sorted(Comparator.comparingInt(ColonyPos::x).thenComparingInt(ColonyPos::z)
                        .thenComparingInt(ColonyPos::y)).toList();
        return new Layout(bounds, center, List.copyOf(structures), graph.isPresent(), road, graph.orElse(null));
    }

    static Column read(ServerWorld world, Layout layout, int index, Map<BlockState, String> names) {
        int x = layout.bounds().minX() + index / layout.depth();
        int z = layout.bounds().minZ() + index % layout.depth();
        if (world.getChunkManager().getWorldChunk(x >> 4, z >> 4) == null) {
            return new Column(index, false, 0, null, null, List.of(), List.of(), List.of(), List.of(), List.of(), whoChanged(x, z));
        }

        int bottom = world.getBottomY();
        int top = world.getTopY(Heightmap.Type.WORLD_SURFACE, x, z) - 1;
        int naturalTop = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
        var ground = groundUnderTop(world, x, z, naturalTop, bottom);
        int low = Math.max(bottom, naturalTop - SURFACE_DEPTH);
        if (ground != null) {
            low = Math.min(low, Math.max(bottom, ground - 1));
        }
        int high = Math.min(world.getTopY() - 1, Math.max(bottom, top + 3));
        var structures = layout.structures().stream().filter(box -> box.covers(x, z)).toList();
        for (var box : structures) {
            low = Math.min(low, Math.max(bottom, box.min().y() - 2));
            high = Math.max(high, Math.min(world.getTopY() - 1, box.max().y() + 2));
        }
        return sample(world, index, x, z, low, high, top, naturalTop, ground, structures, names);
    }

    private static Integer groundUnderTop(ServerWorld world, int x, int z, int top, int bottom) {
        var at = new BlockPos.Mutable(x, top, z);
        int limit = Math.max(bottom, top - GROUND_SEARCH_DEPTH);
        for (int y = top; y >= limit; y--) {
            if (WorldTerrain.isNaturalGround(world.getBlockState(at.setY(y)))) {
                return y;
            }
        }
        return null;
    }

    private static Column sample(ServerWorld world, int index, int x, int z, int low, int high, int top,
                                 int naturalTop, Integer ground, List<Structure> structures, Map<BlockState, String> names) {
        List<Run> runs = new ArrayList<>();
        List<Fluid> fluids = new ArrayList<>();
        List<Floor> floors = new ArrayList<>();
        List<Entrance> entrances = new ArrayList<>();
        String previous = "";
        int length = 0;
        for (int y = low; y <= high; y++) {
            BlockPos at = new BlockPos(x, y, z);
            BlockState state = world.getBlockState(at);
            String name = names.computeIfAbsent(state, BlockState::toString);
            if (!name.equals(previous)) {
                if (length != 0) {
                    runs.add(new Run(length, previous));
                }
                previous = name;
                length = 0;
            }
            length++;
            var fluid = state.getFluidState();
            if (!fluid.isEmpty()) {
                fluids.add(new Fluid(y, fluid.isIn(FluidTags.WATER) ? "water" :
                        fluid.isIn(FluidTags.LAVA) ? "lava" : "other"));
            }
            if ((ground == null || y > ground) && WorldTerrain.isNaturalGround(state)) {
                ground = y;
            }
            boolean door = state.isIn(BlockTags.DOORS) && state.get(DoorBlock.HALF) == DoubleBlockHalf.LOWER;
            boolean gate = state.isIn(BlockTags.FENCE_GATES);
            if (door || gate) {
                String facing = (door ? state.get(DoorBlock.FACING) : state.get(FenceGateBlock.FACING)).asString();
                for (Structure structure : structures) {
                    if (structure.finished() && y >= structure.min().y() && y <= structure.max().y()) {
                        entrances.add(new Entrance(y, facing, structure.id()));
                    }
                }
            }
            boolean outdoorFloor = (structures.isEmpty() && (y >= naturalTop - 1 || (ground != null && y == ground)))
                    || (VillageRoad.isPathBlock(state) && (structures.isEmpty() || y >= naturalTop - 1));
            boolean structureFloor = !state.isAir() && structures.stream().anyMatch(box -> at.getY() >= box.min().y() - 1
                    && (at.getY() < box.max().y() || box.max().y() - box.min().y() <= 1));
            if (!state.isAir() && (outdoorFloor || structureFloor)) {
                var floor = floor(world, at, state);
                if (floor != null) {
                    floors.add(floor);
                }
            }
        }
        if (length != 0) {
            runs.add(new Run(length, previous));
        }
        List<Integer> edits = editable(world, x, z, ground, naturalTop, structures, fluids, floors);
        return new Column(index, true, low, ground, top, List.copyOf(runs), List.copyOf(fluids),
                List.copyOf(floors), List.copyOf(entrances), edits, whoChanged(x, z));
    }

    /** Quem mexeu nesta coluna, nos bits de {@link TerrainEdits}; a marca do jogador vem também do save (Regra 701). */
    private static int whoChanged(int x, int z) {
        return TerrainEdits.of(x, z) | (PlayerGround.isMarked(x, z) ? TerrainEdits.PLAYER : 0);
    }

    /** O corpo tem folga também no lado mais baixo de um degrau. Portas de madeira têm eixo de passagem. */
    private static Floor floor(ServerWorld world, BlockPos at, BlockState support) {
        if (hazard(support) || support.isIn(BlockTags.LEAVES) || support.isIn(BlockTags.LOGS)
                || support.isIn(BlockTags.DOORS) || support.isIn(BlockTags.FENCE_GATES) || support.isOf(Blocks.BELL)) {
            return null;
        }
        double surface = 0;
        for (Box box : support.getCollisionShape(world, at).getBoundingBoxes()) {
            if (box.minX <= 0.5 - BODY_HALF_WIDTH && box.maxX >= 0.5 + BODY_HALF_WIDTH
                    && box.minZ <= 0.5 - BODY_HALF_WIDTH && box.maxZ >= 0.5 + BODY_HALF_WIDTH
                    && box.maxY <= 1) {
                surface = Math.max(surface, box.maxY);
            }
        }
        if (surface == 0) {
            return null;
        }
        int feet = at.getY() * UNITS + (int) Math.ceil(surface * UNITS);
        double bottom = feet / (double) UNITS;
        double limit = bottom + BODY_HEIGHT + 1;
        String axis = "";
        for (int y = Math.max(world.getBottomY(), (int) Math.floor(bottom)); y < limit; y++) {
            if (y >= world.getTopY()) {
                limit = y;
                break;
            }
            var pos = at.withY(y);
            var state = world.getBlockState(pos);
            if (hazard(state)) {
                limit = y;
                break;
            }
            if (state.isIn(BlockTags.WOODEN_DOORS) || state.isIn(BlockTags.FENCE_GATES)) {
                if (axis.isEmpty()) {
                    axis = (state.isIn(BlockTags.WOODEN_DOORS) ? state.get(DoorBlock.FACING)
                            : state.get(FenceGateBlock.FACING)).getAxis().asString();
                }
                continue;
            }
            for (Box box : state.getCollisionShape(world, pos).getBoundingBoxes()) {
                if (box.maxY + y > bottom && box.maxX > 0.5 - BODY_HALF_WIDTH && box.minX < 0.5 + BODY_HALF_WIDTH
                        && box.maxZ > 0.5 - BODY_HALF_WIDTH && box.minZ < 0.5 + BODY_HALF_WIDTH) {
                    limit = Math.min(limit, y + box.minY);
                }
            }
        }
        int rise = (int) Math.floor((limit - bottom - BODY_HEIGHT) * UNITS + 1e-8);
        return rise < 0 ? null : new Floor(feet, Math.min(rise, UNITS), axis);
    }

    private static boolean hazard(BlockState state) {
        return !state.getFluidState().isEmpty() || state.isIn(BlockTags.FIRE) || state.isOf(Blocks.CACTUS)
                || state.isOf(Blocks.POWDER_SNOW) || state.isOf(Blocks.MAGMA_BLOCK)
                || state.isOf(Blocks.CAMPFIRE) || state.isOf(Blocks.SOUL_CAMPFIRE)
                || state.isOf(Blocks.SWEET_BERRY_BUSH) || state.isOf(Blocks.WITHER_ROSE);
    }

    private static List<Integer> editable(ServerWorld world, int x, int z, Integer ground, int top,
                                          List<Structure> structures, List<Fluid> fluids, List<Floor> floors) {
        if (ground == null || ground != top || !structures.isEmpty() || !fluids.isEmpty()
                || floors.size() != 1 || floors.getFirst().y16() != (ground + 1) * UNITS
                || !floors.getFirst().axis().isEmpty()) {
            return List.of();
        }
        boolean cut = floors.getFirst().rise16() == UNITS;
        boolean fill = true;
        List<Integer> edits = new ArrayList<>();
        for (int amount = 1; amount <= 2; amount++) {
            var removed = new BlockPos(x, ground - amount + 1, z);
            var support = removed.down();
            var removedState = world.getBlockState(removed);
            var below = world.getBlockState(support);
            cut &= WorldTerrain.isNaturalGround(removedState) && !hazard(removedState)
                    && BlockProtection.mayDigOut(world, removed, removedState)
                    && WorldTerrain.isNaturalGround(below) && !hazard(below) && below.isFullCube(world, support);
            var added = new BlockPos(x, ground + amount, z);
            var addedState = world.getBlockState(added);
            fill &= addedState.isAir() && !BlockProtection.isColonyBuilt(added)
                    && !BlockProtection.isVillageOriginal(world, added);
            if (cut) {
                edits.add(-amount);
            }
            if (fill && world.getBlockState(added.up()).isAir() && world.getBlockState(added.up(2)).isAir()
                    && world.getBlockState(added.up(3)).isAir()) {
                edits.add(amount);
            }
        }
        return List.copyOf(edits);
    }
}
