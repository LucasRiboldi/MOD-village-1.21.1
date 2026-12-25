package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.construction.model.FreeGround;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.world.GeneratedVillages;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.BlockState;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * O mapa de zonas livres de cada colônia — Regra 415 (ADR-071). Uma varredura em paralelo à busca de lotes lê a caixa
 * da vila coluna a coluna, {@value #COLUMNS_PER_PASS} por chamada, e marca o que não serve para lote: água, falta de
 * chão, chão que não é sólido, rua, o que a colônia construiu. Lida a caixa, as marcas de cima entram numa cópia — as
 * linhas do grafo, cada construção, a obra aberta e as casas originais com a folga das Regras 124 e 704 — e a cópia é
 * selada ({@link FreeGround}). Só memória: o mapa nunca é gravado, e o mundo continua a fonte da verdade
 * ({@link LotLevel#flatGroundAt} confere o lote escolhido).
 *
 * <p>Conserva as colunas lidas quando a caixa cresce e relê as alteradas ou as de chunks que entram ou saem.
 * A releitura diária cobre alterações que não passaram pelo diário. As marcas usam o conteúdo do grafo e das estruturas.
 */
public final class FreeZoneMap {

    /** Colunas lidas por rodada. */
    static final int COLUMNS_PER_PASS = 2048;

    /** Um dia de jogo: o mapa mais velho que isso é lido de novo. */
    static final long MAX_AGE_TICKS = 24_000L;

    private static final int SCAN_INTERVAL = 20;
    private static final int TRACE_POINTS = 16;

    private static final Map<UUID, Scan> SCANS = new HashMap<>();

    static {
        ServerMemory.register(FreeZoneMap.class, SCANS::clear);
    }

    /** A leitura de uma colônia: as colunas, onde parou, e o mapa selado com as marcas. */
    private static final class Scan {
        final VillageBounds box;
        final FreeGround columns;
        final long startedAt;
        final int aroundY;
        final Set<Long> dirty = new LinkedHashSet<>();
        int next;
        int passes;
        long nanos;
        long lastReadAt = Long.MIN_VALUE;
        long lastSearchReport = -200;
        List<BlockPos> lastColumns = List.of();
        List<Long> graph = List.of();
        @Nullable FreeGround sealed;
        @Nullable Set<BlockBox> pieces;
        @Nullable Marks marks;
        boolean logged;

        Scan(VillageBounds box, int aroundY, long startedAt, @Nullable Scan previous, boolean reuseColumns) {
            this.box = box;
            this.aroundY = aroundY;
            this.startedAt = previous != null && reuseColumns ? previous.startedAt : startedAt;
            int width = box.maxX() - box.minX() + 1;
            int depth = box.maxZ() - box.minZ() + 1;

            if (previous != null && reuseColumns) {
                this.columns = previous.columns.copyInto(box.minX(), box.minZ(), width, depth);
                graph = previous.graph;
                previous.dirty.forEach(this::markColumn);
            } else {
                this.columns = new FreeGround(box.minX(), box.minZ(), width, depth);
            }
        }

        void markColumn(int x, int z) {
            if (box.containsColumn(x, z)) {
                dirty.add(ColonyRoads.column(x, z));
            }
        }

        void markColumn(long column) {
            markColumn(ColonyRoads.xOf(column), ColonyRoads.zOf(column));
        }

        int total() {
            return columns.width() * columns.depth();
        }
    }

    private record Plot(ColonyPos origin, ColonyPos size) {
        static Plot of(ConstructionProject project) {
            return new Plot(project.origin(), project.blueprint().size());
        }
    }

    private record Marks(List<Long> roads, Set<Long> wantedRoads, List<Building> buildings, Optional<Plot> project,
                         List<BlockPos> mines) {
    }

    /** Estado do mapa e amostra das colunas lidas no último lote de trabalho (Regras 408 e 415). */
    public record Progress(int checked, int total, int pending, long lastReadAt, List<BlockPos> lastColumns) {
    }

    private FreeZoneMap() {
    }

    public static void register() {
        ServerChunkEvents.CHUNK_LOAD.register((world, chunk) -> chunkChanged(world, chunk.getPos()));
        ServerChunkEvents.CHUNK_UNLOAD.register((world, chunk) -> chunkChanged(world, chunk.getPos()));
        ServerTickEvents.END_WORLD_TICK.register(FreeZoneMap::tick);
    }

    private static void tick(ServerWorld world) {
        if (world != world.getServer().getOverworld() || world.getTime() % SCAN_INTERVAL != 0) {
            return;
        }

        SCANS.forEach((id, scan) -> {
            if (scan.next < scan.total() || !scan.dirty.isEmpty()) {
                VillageColonyMod.COLONIES.find(id).ifPresent(colony -> ready(world, colony));
            }
        });
    }

    private static void chunkChanged(ServerWorld world, ChunkPos chunk) {
        if (world != world.getServer().getOverworld()) {
            return;
        }

        for (Scan scan : SCANS.values()) {
            int fromX = Math.max(scan.box.minX(), chunk.getStartX());
            int fromZ = Math.max(scan.box.minZ(), chunk.getStartZ());
            int toX = Math.min(scan.box.maxX(), chunk.getEndX());
            int toZ = Math.min(scan.box.maxZ(), chunk.getEndZ());

            if (fromX <= toX && fromZ <= toZ) {
                scan.pieces = null;
            }

            for (int x = fromX; x <= toX; x++) {
                for (int z = fromZ; z <= toZ; z++) {
                    scan.markColumn(x, z);
                }
            }
        }
    }

    /** Reabre apenas a coluna do bloco editado, se houver um mapa naquela área (Regra 415). */
    static void columnChanged(ServerWorld world, BlockPos pos) {
        if (world == world.getServer().getOverworld()) {
            SCANS.values().forEach(scan -> scan.markColumn(pos.getX(), pos.getZ()));
        }
    }

    /** A copa pode classificar o tronco de uma coluna vizinha. A releitura fica nessa cruz (ADR-071, Regra 415). */
    static void treeChanged(BlockPos pos, BlockState before, BlockState after) {
        if (SCANS.isEmpty() || (!LotGrowth.isTreeBlock(before) && !LotGrowth.isTreeBlock(after))
                || (before.getBlock() == after.getBlock()
                    && BlockProtection.isPlayerPlaced(before) == BlockProtection.isPlayerPlaced(after))) {
            return;
        }

        int x = pos.getX();
        int z = pos.getZ();
        for (Scan scan : SCANS.values()) {
            scan.markColumn(x, z);
            scan.markColumn(x - 1, z);
            scan.markColumn(x + 1, z);
            scan.markColumn(x, z - 1);
            scan.markColumn(x, z + 1);
        }
    }

    public static Optional<Progress> progress(UUID colonyId) {
        Scan scan = SCANS.get(colonyId);
        return scan == null ? Optional.empty() : Optional.of(
                new Progress(scan.next, scan.total(), scan.dirty.size(), scan.lastReadAt, scan.lastColumns));
    }

    static void reportSearch(ServerWorld world, UUID id, String result, int shapes, int candidates, int checked) {
        Scan scan = SCANS.get(id);
        long now = world.getTime();

        if (scan != null && now - scan.lastSearchReport >= 200) {
            scan.lastSearchReport = now;
            VillageColonyMod.LOGGER.info("VC_FREE_MAP colony={} search={} shapes={} candidates={} checked={} rule=415",
                    id.toString().substring(0, 8), result, shapes, candidates, checked);
        }
    }

    /**
     * Avança a leitura desta colônia em até {@value #COLUMNS_PER_PASS} colunas e devolve o mapa selado, quando há um em
     * dia. Vazio enquanto a primeira leitura não termina, ou sem caixa medida.
     */
    static Optional<FreeGround> ready(ServerWorld world, Colony colony) {
        return advance(world, colony, COLUMNS_PER_PASS);
    }

    /** Lê a caixa inteira agora — para os testes. */
    static Optional<FreeGround> scanNow(ServerWorld world, Colony colony) {
        return advance(world, colony, Integer.MAX_VALUE);
    }

    /** O mapa selado desta colônia, sem ler nada; vazio se não há. */
    public static Optional<FreeGround> current(UUID colonyId) {
        Scan scan = SCANS.get(colonyId);
        return scan == null ? Optional.empty() : Optional.ofNullable(scan.sealed);
    }

    /** Esquece o mapa da colônia — a próxima chamada lê do zero. */
    static void forget(UUID colonyId) {
        SCANS.remove(colonyId);
    }

    /** Esquece todos os mapas. */
    static void clearAll() {
        SCANS.clear();
    }

    private static Optional<FreeGround> advance(ServerWorld world, Colony colony, int budget) {
        Optional<VillageBounds> measured = colony.bounds();

        if (measured.isEmpty()) {
            return Optional.empty();
        }

        VillageBounds box = measured.get();
        Scan scan = SCANS.get(colony.id());
        long now = world.getTime();

        int aroundY = colony.center().y();
        boolean reuse = scan != null && scan.aroundY == aroundY && now - scan.startedAt <= MAX_AGE_TICKS;

        if (scan == null || !reuse || !scan.box.equals(box)) {
            scan = new Scan(box, aroundY, now, scan, reuse);
            SCANS.put(colony.id(), scan);
        }

        ColonyRoads graph = graphOf(colony.id());
        List<Long> roads = graph == null ? List.of() : graph.columns();
        refreshRoads(scan, roads);

        boolean due = scan.lastReadAt == Long.MIN_VALUE || now - scan.lastReadAt >= SCAN_INTERVAL;
        boolean read = (due || budget == Integer.MAX_VALUE) && readNext(world, colony.id(), scan, budget, now);

        if (scan.next < scan.total()) {
            return Optional.empty();
        }

        Marks marks = marksOf(colony.id(), box, roads);
        boolean changedMarks = !marks.equals(scan.marks);

        if (scan.sealed == null || changedMarks || read || scan.pieces == null) {
            boolean report = scan.sealed == null || changedMarks;
            if (scan.pieces == null) {
                scan.pieces = piecesIn(world, box);
            }
            scan.sealed = marked(scan.columns, marks, scan.pieces);
            scan.marks = marks;
            if (report) {
                log(colony.id(), scan);
            }
        }

        return Optional.of(scan.sealed);
    }

    private static boolean readNext(ServerWorld world, UUID id, Scan scan, int budget, long now) {
        if (scan.next == scan.total() && scan.dirty.isEmpty()) {
            return false;
        }

        long start = System.nanoTime();
        List<BlockPos> points = new ArrayList<>(TRACE_POINTS);
        int count = 0;
        int work = (int) Math.min((long) scan.total() - scan.next + scan.dirty.size(), budget);
        int stride = Math.max(1, work / TRACE_POINTS);
        int end = scan.next + Math.min(budget, scan.total() - scan.next);

        while (scan.next < end) {
            int index = scan.next++;
            int x = scan.columns.minX() + index / scan.columns.depth();
            int z = scan.columns.minZ() + index % scan.columns.depth();
            boolean changed = scan.dirty.remove(ColonyRoads.column(x, z));

            if (changed || scan.columns.flagAt(x, z) == FreeGround.UNKNOWN) {
                readColumn(world, id, scan.columns, x, z, scan.aroundY);
                rememberPoint(points, count++, stride, x, scan.aroundY, z);
            }
        }

        var dirty = scan.dirty.iterator();
        while (count < budget && dirty.hasNext()) {
            long column = dirty.next();
            dirty.remove();
            int x = ColonyRoads.xOf(column);
            int z = ColonyRoads.zOf(column);
            readColumn(world, id, scan.columns, x, z, scan.aroundY);
            rememberPoint(points, count++, stride, x, scan.aroundY, z);
        }

        scan.lastReadAt = now;
        scan.lastColumns = List.copyOf(points);
        scan.passes++;
        scan.nanos += System.nanoTime() - start;
        return count > 0;
    }

    private static void rememberPoint(List<BlockPos> points, int count, int stride, int x, int y, int z) {
        if (count % stride == 0 && points.size() < TRACE_POINTS) {
            points.add(new BlockPos(x, y, z));
        }
    }

    /** O motivo de uma coluna, pelo chão que a busca de lotes enxerga ({@link LotGround#groundInColumn}). */
    private static void readColumn(ServerWorld world, UUID colonyId, FreeGround map, int x, int z, int aroundY) {
        if (!world.isChunkLoaded(x >> 4, z >> 4)) {
            map.column(x, z, FreeGround.UNKNOWN, aroundY);
            return;
        }

        Optional<BlockPos> found = LotGround.groundInColumn(world, x, z, aroundY, LotTerraform.MAX_CUT);

        if (found.isEmpty()) {
            BlockPos top = new BlockPos(x, aroundY + LotTerraform.MAX_CUT + 1, z);
            BlockState topState = world.getBlockState(top);
            int flag = LotGrowth.isTreeBlock(topState) && !LotGrowth.isLooseGrowth(topState)
                    ? FreeGround.PROTECTED_TREE : FreeGround.NO_GROUND;
            map.column(x, z, flag, aroundY);
            return;
        }

        BlockPos ground = found.get();
        BlockState state = world.getBlockState(ground);
        int flag;

        if (state.getFluidState().isIn(FluidTags.WATER) || world.getFluidState(ground.up()).isIn(FluidTags.WATER)) {
            flag = FreeGround.WATER;
        } else if (RoadIndex.isPavedRoadArea(world, colonyId, ground)) {
            flag = FreeGround.ROAD;
        } else if (BlockProtection.isColonyBuilt(ground)) {
            flag = FreeGround.STRUCTURE;
        } else if (LotGrowth.isTreeBlock(state)) {
            flag = FreeGround.PROTECTED_TREE;
        } else if (!LotGround.isLotGround(world, ground)) {
            flag = FreeGround.NOT_NATURAL;
        } else {
            flag = treeFlag(world, ground);
        }

        map.column(x, z, flag, ground.getY());
    }

    private static int treeFlag(ServerWorld world, BlockPos ground) {
        int x = ground.getX();
        int z = ground.getZ();
        int top = Math.min(ground.getY() + BuildSiteScanner.VERTICAL_CLEARANCE,
                world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z) - 1);
        int flag = FreeGround.FREE;

        for (int y = ground.getY() + 1; y <= top; y++) {
            BlockPos at = new BlockPos(x, y, z);
            BlockState state = world.getBlockState(at);
            if (LotGrowth.isTreeBlock(state)) {
                if (!LotGrowth.isClearable(world, at, state) || !BlockProtection.mayBreak(world, at, state)) {
                    return FreeGround.PROTECTED_TREE;
                }
                flag = FreeGround.REMOVABLE_TREE;
            }
        }
        return flag;
    }

    /** Atualiza também o chão das linhas que entraram ou saíram do grafo (Regra 415). */
    private static void refreshRoads(Scan scan, List<Long> roads) {
        if (roads.equals(scan.graph)) {
            return;
        }

        Set<Long> before = new HashSet<>(scan.graph);
        Set<Long> after = new HashSet<>(roads);
        after.stream().filter(column -> !before.contains(column)).forEach(scan::markColumn);
        before.stream().filter(column -> !after.contains(column)).forEach(scan::markColumn);
        scan.graph = roads;
    }

    /** As marcas usam a geometria atual, inclusive quando a quantidade de ruas ou construções não muda. */
    private static Marks marksOf(UUID colonyId, VillageBounds box, List<Long> roads) {
        int gap = LotSpacing.GAP;
        List<Building> buildings = VillageColonyMod.BUILDINGS.all().stream().filter(building ->
                building.max().x() + gap >= box.minX() && building.min().x() - gap <= box.maxX()
                        && building.max().z() + gap >= box.minZ() && building.min().z() - gap <= box.maxZ()).toList();
        return new Marks(roads, PathProposals.wantedColumns(colonyId), buildings,
                VillageColonyMod.CONSTRUCTIONS.openOf(colonyId).map(Plot::of), MineMouths.standing());
    }

    /** A cópia das colunas com as marcas do grafo, das construções, da obra e da vila gerada. */
    private static FreeGround marked(FreeGround columns, Marks marks, Set<BlockBox> pieces) {
        FreeGround map = columns.copy();
        int gap = LotSpacing.GAP;

        for (long column : marks.roads()) {
            map.block(ColonyRoads.xOf(column), ColonyRoads.zOf(column), FreeGround.GRAPH);
        }

        for (long column : marks.wantedRoads()) {
            int x = ColonyRoads.xOf(column);
            int z = ColonyRoads.zOf(column);
            if ((columns.flagAt(x, z) & (FreeGround.WATER | FreeGround.UNKNOWN | FreeGround.NO_GROUND)) == 0) {
                map.block(x, z, FreeGround.ROAD);
            }
        }

        for (Building building : marks.buildings()) {
            map.blockBox(building.min().x() - gap, building.min().z() - gap,
                    building.max().x() + gap, building.max().z() + gap, FreeGround.STRUCTURE);
        }

        marks.project().ifPresent(project -> {
            ColonyPos origin = project.origin();
            ColonyPos size = project.size();
            map.blockBox(origin.x() - gap, origin.z() - gap, origin.x() + size.x() - 1 + gap,
                    origin.z() + size.z() - 1 + gap, FreeGround.STRUCTURE);
        });

        for (BlockPos mouth : marks.mines()) { // Regra 562
            map.blockBox(mouth.getX() - LotSpacing.MINE, mouth.getZ() - LotSpacing.MINE,
                    mouth.getX() + LotSpacing.MINE, mouth.getZ() + LotSpacing.MINE, FreeGround.STRUCTURE);
        }

        for (BlockBox piece : pieces) {
            BlockBox kept = piece.expand(gap); // Regra 704
            map.blockBox(kept.getMinX(), kept.getMinZ(), kept.getMaxX(), kept.getMaxZ(), FreeGround.STRUCTURE);
        }

        map.seal();
        return map;
    }

    private static Set<BlockBox> piecesIn(ServerWorld world, VillageBounds box) {
        Set<BlockBox> pieces = new HashSet<>();

        int gap = LotSpacing.GAP;
        for (int x = (box.minX() - gap) >> 4; x <= ((box.maxX() + gap) >> 4); x++) {
            for (int z = (box.minZ() - gap) >> 4; z <= ((box.maxZ() + gap) >> 4); z++) {
                if (world.isChunkLoaded(x, z)) {
                    pieces.addAll(GeneratedVillages.structuresAt(world, x << 4, z << 4));
                }
            }
        }

        return pieces;
    }

    private static @Nullable ColonyRoads graphOf(UUID colonyId) {
        ColonyRoads network = SweepState.NETWORK.get(colonyId);
        return network != null ? network : SweepState.ROADS.get(colonyId);
    }

    /** {@code VC_FREE_MAP}: quanto da caixa ficou livre e por que o resto não ficou. */
    private static void log(UUID colonyId, Scan scan) {
        FreeGround map = scan.sealed;

        if (map == null) {
            return;
        }

        VillageColonyMod.LOGGER.info("VC_FREE_MAP colony={} box={}x{} columns={} free={} graph={} road={} structure={}"
                        + " water={} noGround={} notNatural={} unknown={} removableTree={} protectedTree={}"
                        + " passes={} ms={} rebuilt={} rule=415",
                colonyId.toString().substring(0, 8), map.width(), map.depth(), scan.total(), map.freeColumns(),
                map.count(FreeGround.GRAPH), map.count(FreeGround.ROAD), map.count(FreeGround.STRUCTURE),
                map.count(FreeGround.WATER), map.count(FreeGround.NO_GROUND), map.count(FreeGround.NOT_NATURAL),
                map.count(FreeGround.UNKNOWN), map.count(FreeGround.REMOVABLE_TREE),
                map.count(FreeGround.PROTECTED_TREE), scan.passes, scan.nanos / 1_000_000, scan.logged);
        scan.logged = true;
    }
}
