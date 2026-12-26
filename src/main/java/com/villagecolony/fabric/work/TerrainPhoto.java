package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.BlockProtection;
import com.villagecolony.fabric.integration.MineMouths;
import com.villagecolony.fabric.integration.TerrainEdits;
import com.villagecolony.fabric.integration.VillageRoad;
import com.villagecolony.fabric.world.ColonyDay;
import com.villagecolony.fabric.world.GeneratedVillages;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;

import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.zip.GZIPOutputStream;

/**
 * Uma foto do terreno em construção (Regra 361, ADR-064), lida em pedaços (Regra 739): primeiro as colunas, {@value #ROWS} fileiras
 * por vez; depois o plano de alturas, quando não veio pronto; por fim as construções e as minas. Com tudo lido, o texto e o
 * arquivo ({@link #write}) não tocam o mundo e podem sair em outra linha de execução.
 */
final class TerrainPhoto {

    /** Quantas fileiras de colunas cada pedaço lê. */
    private static final int ROWS = 16;

    private final ServerWorld world;
    private final Colony colony;
    private final VillageBounds box;
    private final String label;
    private final int minX;
    private final int minZ;
    private final int width;
    private final int depth;
    private final BlockPos center;
    private final long day;
    private final long tick;
    private final int[] heights;
    private final int[] kinds;
    private final int[] blocks;
    private final int[] edits;
    private final int[] targets;
    private final Map<String, Integer> palette = new LinkedHashMap<>();
    private final StringBuilder places = new StringBuilder();
    private final Optional<GradeReading> reading;
    private Optional<GradeSurvey.Survey> plan;
    private int row;
    private long nanos;

    TerrainPhoto(ServerWorld world, Colony colony, VillageBounds box, String label, Optional<GradeSurvey.Survey> plan) {
        this.world = world;
        this.colony = colony;
        this.box = box;
        this.label = label;
        this.plan = plan;
        minX = box.minX() - TerrainSnapshot.MARGIN;
        minZ = box.minZ() - TerrainSnapshot.MARGIN;
        width = Math.min(TerrainSnapshot.MAX_SIDE, box.maxX() - box.minX() + 1 + 2 * TerrainSnapshot.MARGIN);
        depth = Math.min(TerrainSnapshot.MAX_SIDE, box.maxZ() - box.minZ() + 1 + 2 * TerrainSnapshot.MARGIN);
        center = MinecraftTypeAdapter.toBlockPos(colony.center());
        day = ColonyDay.of(world);
        tick = world.getTime();
        heights = new int[width * depth];
        kinds = new int[width * depth];
        blocks = new int[width * depth];
        edits = new int[width * depth];
        targets = new int[width * depth];
        reading = plan.isPresent() ? Optional.empty() : GradeReading.of(world, colony);
    }

    /** Todos os pedaços de uma vez. */
    void finish() {
        boolean last = advance();

        while (!last) {
            last = advance();
        }
    }

    /** Lê mais um pedaço; verdadeiro quando era o último. */
    boolean advance() {
        long began = System.nanoTime();
        boolean last = piece();

        nanos += System.nanoTime() - began;

        return last;
    }

    private boolean piece() {
        if (row < width) {
            int until = Math.min(row + ROWS, width);

            for (int dx = row; dx < until; dx++) {
                columns(dx);
            }

            row = until;

            return false;
        }
        if (plan.isEmpty() && reading.isPresent()) {
            plan = reading.get().step(0);

            return false;
        }

        plan.ifPresent(this::targets);
        structures();
        mines();

        return true;
    }

    private void columns(int dx) {
        for (int dz = 0; dz < depth; dz++) {
            int index = dx * depth + dz;
            int x = minX + dx;
            int z = minZ + dz;

            edits[index] = TerrainEdits.of(x, z);
            targets[index] = TerrainSnapshot.NO_HEIGHT;

            if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                heights[index] = TerrainSnapshot.NO_HEIGHT;
                kinds[index] = TerrainSnapshot.KIND_UNKNOWN;
                blocks[index] = palette.computeIfAbsent("?", name -> palette.size());
                continue;
            }

            BlockPos top = new BlockPos(x, world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
            BlockState state = world.getBlockState(top);

            heights[index] = top.getY();
            kinds[index] = kindOf(state, top);
            blocks[index] = palette.computeIfAbsent(Registries.BLOCK.getId(state.getBlock()).toString(), name -> palette.size());
        }
    }

    /** A altura-alvo de cada coluna que o plano cobre. */
    private void targets(GradeSurvey.Survey survey) {
        int[][] planned = survey.targets();

        for (int dx = 0; dx < width; dx++) {
            for (int dz = 0; dz < depth; dz++) {
                int x = minX + dx - survey.minX();
                int z = minZ + dz - survey.minZ();

                if (x >= 0 && z >= 0 && x < planned.length && z < planned[x].length) {
                    targets[dx * depth + dz] = planned[x][z];
                }
            }
        }
    }

    /** Grava a foto pronta em {@code dir}. Não lê o mundo. */
    Optional<Path> write(Path dir) {
        long began = System.nanoTime();
        Path file = TerrainSnapshot.fileOf(dir, colony, label);

        try {
            Files.createDirectories(dir);

            try (Writer out = new OutputStreamWriter(new GZIPOutputStream(Files.newOutputStream(file)), StandardCharsets.UTF_8)) {
                out.write(json());
            }
        } catch (IOException failure) {
            VillageColonyMod.LOGGER.warn("VC_TERRAIN_SNAPSHOT could not write {}: {}", file, failure.toString());
            return Optional.empty();
        }

        VillageColonyMod.LOGGER.info("VC_TERRAIN_SNAPSHOT version={} colony={} label={} columns={} ms={} file={} writeMs={}",
                TerrainSnapshot.VERSION, colony.id().toString().substring(0, 8), label, width * depth, nanos / 1_000_000,
                file.getFileName(), (System.nanoTime() - began) / 1_000_000);

        return Optional.of(file);
    }

    private String json() {
        StringBuilder text = new StringBuilder(width * depth * 16);

        text.append("{\"version\":").append(TerrainSnapshot.VERSION)
                .append(",\"mod\":\"").append(modVersion()).append('"')
                .append(",\"colony\":\"").append(colony.id()).append('"')
                .append(",\"label\":\"").append(label).append('"')
                .append(",\"day\":").append(day)
                .append(",\"tick\":").append(tick)
                .append(",\"center\":[").append(center.getX()).append(',').append(center.getY()).append(',')
                .append(center.getZ()).append(']')
                .append(",\"box\":[").append(box.minX()).append(',').append(box.minY()).append(',').append(box.minZ())
                .append(',').append(box.maxX()).append(',').append(box.maxY()).append(',').append(box.maxZ()).append(']')
                .append(",\"minX\":").append(minX).append(",\"minZ\":").append(minZ)
                .append(",\"width\":").append(width).append(",\"depth\":").append(depth);
        array(text, "y", heights);
        array(text, "kind", kinds);
        array(text, "block", blocks);
        array(text, "edit", edits);
        array(text, "target", targets);
        text.append(",\"palette\":[");
        appendStrings(text, new ArrayList<>(palette.keySet()));
        text.append(']');
        text.append(places);

        return text.append('}').toString();
    }

    private static int kindOf(BlockState state, BlockPos top) {
        if (!state.getFluidState().isEmpty()) {
            return TerrainSnapshot.KIND_WATER;
        }

        if (VillageRoad.isPathBlock(state)) {
            return TerrainSnapshot.KIND_PATH;
        }

        if (BlockProtection.isColonyBuilt(top)) {
            return TerrainSnapshot.KIND_COLONY;
        }

        return WorldTerrain.isNaturalGround(state) ? TerrainSnapshot.KIND_NATURAL : TerrainSnapshot.KIND_OTHER;
    }

    /** As caixas das construções da colônia e das peças da vila gerada, com a frente de cada porta. */
    private void structures() {
        List<String> boxes = new ArrayList<>();
        List<String> doors = new ArrayList<>();

        for (Building building : VillageColonyMod.BUILDINGS.ofColony(colony.id())) {
            BlockPos min = MinecraftTypeAdapter.toBlockPos(building.min());
            BlockPos max = MinecraftTypeAdapter.toBlockPos(building.max());

            structure(world, boxes, doors, min, max, "colony", building.blueprint().path(), building.finished());
        }

        for (BlockBox piece : GeneratedVillages.structuresAt(world, center.getX(), center.getZ())) {
            structure(world, boxes, doors, new BlockPos(piece.getMinX(), piece.getMinY(), piece.getMinZ()),
                    new BlockPos(piece.getMaxX(), piece.getMaxY(), piece.getMaxZ()), "village", "", true);
        }

        places.append(",\"structures\":[").append(String.join(",", boxes)).append(']');
        places.append(",\"doors\":[").append(String.join(",", doors)).append(']');
    }

    private static void structure(ServerWorld world, List<String> boxes, List<String> doors, BlockPos min, BlockPos max,
                                  String source, String blueprint, boolean finished) {
        int index = boxes.size();

        boxes.add("{\"min\":[" + min.getX() + "," + min.getY() + "," + min.getZ() + "],\"max\":[" + max.getX() + ","
                + max.getY() + "," + max.getZ() + "],\"source\":\"" + source + "\",\"blueprint\":\"" + blueprint
                + "\",\"finished\":" + finished + "}");

        if (!finished) {
            return;
        }

        for (BlockPos front : DoorFronts.of(world, min, max)) {
            doors.add("[" + front.getX() + "," + front.getY() + "," + front.getZ() + "," + index + "]");
        }
    }

    private void mines() {
        List<String> mouths = new ArrayList<>();

        for (Map.Entry<BlockPos, Direction> mouth : MineMouths.of(colony.id()).entrySet()) {
            mouths.add("[" + mouth.getKey().getX() + "," + mouth.getKey().getY() + "," + mouth.getKey().getZ() + ",\""
                    + mouth.getValue().asString() + "\"]");
        }

        places.append(",\"mines\":[").append(String.join(",", mouths)).append(']');
    }

    private static void array(StringBuilder text, String name, int[] values) {
        text.append(",\"").append(name).append("\":[");

        for (int index = 0; index < values.length; index++) {
            if (index > 0) {
                text.append(',');
            }

            text.append(values[index]);
        }

        text.append(']');
    }

    private static void appendStrings(StringBuilder text, List<String> values) {
        for (int index = 0; index < values.size(); index++) {
            if (index > 0) {
                text.append(',');
            }

            text.append('"').append(values.get(index).replace("\"", "")).append('"');
        }
    }

    private static String modVersion() {
        return FabricLoader.getInstance().getModContainer(VillageColonyMod.MOD_ID)
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse("?");
    }
}
