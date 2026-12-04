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
import net.minecraft.block.BlockState;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * O mapa de zonas livres de cada colônia — Regra 415 (ADR-071). Uma varredura em paralelo à busca de lotes lê a caixa
 * da vila coluna a coluna, {@value #COLUMNS_PER_PASS} por chamada, e marca o que não serve para lote: água, falta de
 * chão, chão que não é sólido, rua, o que a colônia construiu. Lida a caixa, as marcas de cima entram numa cópia — as
 * linhas do grafo, cada construção e a obra aberta com a folga da Regra 124, as peças da vila gerada — e a cópia é
 * selada ({@link FreeGround}). Só memória: o mapa nunca é gravado, e o mundo continua a fonte da verdade
 * ({@link LotLevel#flatGroundAt} confere o lote escolhido).
 *
 * <p>Refaz as colunas quando a caixa muda ou o mapa passa de um dia de jogo; refaz só as marcas quando muda o número de
 * construções, a obra aberta ou o tamanho do grafo.
 */
public final class FreeZoneMap {

    /** Colunas lidas por chamada da busca de lotes. */
    static final int COLUMNS_PER_PASS = 2048;

    /** Um dia de jogo: o mapa mais velho que isso é lido de novo. */
    static final long MAX_AGE_TICKS = 24_000L;

    private static final Map<UUID, Scan> SCANS = new HashMap<>();

    static {
        ServerMemory.register(FreeZoneMap.class, SCANS::clear);
    }

    /** A leitura de uma colônia: as colunas, onde parou, e o mapa selado com as marcas. */
    private static final class Scan {
        final VillageBounds box;
        final FreeGround columns;
        final long startedAt;
        int next;
        int passes;
        long nanos;
        @Nullable FreeGround sealed;
        String marks = "";
        boolean logged;

        Scan(VillageBounds box, long startedAt) {
            this.box = box;
            this.columns = new FreeGround(box.minX(), box.minZ(), box.maxX() - box.minX() + 1,
                    box.maxZ() - box.minZ() + 1);
            this.startedAt = startedAt;
        }

        int total() {
            return columns.width() * columns.depth();
        }
    }

    private FreeZoneMap() {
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

        if (scan == null || !scan.box.equals(box) || now - scan.startedAt > MAX_AGE_TICKS) {
            scan = new Scan(box, now);
            SCANS.put(colony.id(), scan);
        }

        if (scan.next < scan.total()) {
            long start = System.nanoTime();
            int aroundY = colony.center().y();
            int end = (int) Math.min((long) scan.next + budget, scan.total());

            for (int index = scan.next; index < end; index++) {
                int x = scan.columns.minX() + index / scan.columns.depth();
                int z = scan.columns.minZ() + index % scan.columns.depth();
                readColumn(world, colony.id(), scan.columns, x, z, aroundY);
            }

            scan.next = end;
            scan.passes++;
            scan.nanos += System.nanoTime() - start;

            if (scan.next < scan.total()) {
                return Optional.ofNullable(scan.sealed);
            }
        }

        String marks = marksSignature(colony.id());

        if (scan.sealed == null || !marks.equals(scan.marks)) {
            scan.sealed = marked(world, colony.id(), scan.columns);
            scan.marks = marks;
            log(colony.id(), scan);
        }

        return Optional.of(scan.sealed);
    }

    /** O motivo de uma coluna, pelo chão que a busca de lotes enxerga ({@link LotGround#groundInColumn}). */
    private static void readColumn(ServerWorld world, UUID colonyId, FreeGround map, int x, int z, int aroundY) {
        if (!world.isChunkLoaded(x >> 4, z >> 4)) {
            map.column(x, z, FreeGround.UNKNOWN, aroundY);
            return;
        }

        Optional<BlockPos> found = LotGround.groundInColumn(world, x, z, aroundY, LotTerraform.MAX_CUT);

        if (found.isEmpty()) {
            map.column(x, z, FreeGround.NO_GROUND, aroundY);
            return;
        }

        BlockPos ground = found.get();
        BlockState state = world.getBlockState(ground);
        int flag;

        if (state.getFluidState().isIn(FluidTags.WATER)) {
            flag = FreeGround.WATER;
        } else if (RoadIndex.isRoadArea(world, colonyId, ground)) {
            flag = FreeGround.ROAD;
        } else if (BlockProtection.isColonyBuilt(ground)) {
            flag = FreeGround.STRUCTURE;
        } else if (!LotGround.isLotGround(world, ground)) {
            flag = FreeGround.NOT_NATURAL;
        } else {
            flag = FreeGround.FREE;
        }

        map.column(x, z, flag, ground.getY());
    }

    /** O que muda as marcas sem mudar as colunas: construções, a obra aberta e o grafo. */
    private static String marksSignature(UUID colonyId) {
        ColonyRoads graph = graphOf(colonyId);
        String open = VillageColonyMod.CONSTRUCTIONS.openOf(colonyId)
                .map(project -> project.origin().toString()).orElse("-");

        return VillageColonyMod.BUILDINGS.all().size() + "|" + open + "|"
                + (graph == null ? -1 : graph.columns().size());
    }

    /** A cópia das colunas com as marcas: o grafo, cada construção e a obra com a folga, e as peças da vila gerada. */
    private static FreeGround marked(ServerWorld world, UUID colonyId, FreeGround columns) {
        FreeGround map = columns.copy();
        int gap = LotSpacing.GAP;
        ColonyRoads graph = graphOf(colonyId);

        if (graph != null) {
            for (long column : graph.columns()) {
                map.block(ColonyRoads.xOf(column), ColonyRoads.zOf(column), FreeGround.GRAPH);
            }
        }

        for (Building building : VillageColonyMod.BUILDINGS.all()) {
            map.blockBox(building.min().x() - gap, building.min().z() - gap,
                    building.max().x() + gap, building.max().z() + gap, FreeGround.STRUCTURE);
        }

        Optional<ConstructionProject> open = VillageColonyMod.CONSTRUCTIONS.openOf(colonyId);

        if (open.isPresent()) {
            ColonyPos origin = open.get().origin();
            ColonyPos size = open.get().blueprint().size();
            map.blockBox(origin.x() - gap, origin.z() - gap, origin.x() + size.x() - 1 + gap,
                    origin.z() + size.z() - 1 + gap, FreeGround.STRUCTURE);
        }

        Set<BlockBox> pieces = new HashSet<>();

        for (int x = map.minX(); x < map.minX() + map.width(); x += 16) {
            for (int z = map.minZ(); z < map.minZ() + map.depth(); z += 16) {
                pieces.addAll(GeneratedVillages.structuresAt(world, x, z));
            }
        }

        for (BlockBox piece : pieces) {
            map.blockBox(piece.getMinX(), piece.getMinZ(), piece.getMaxX(), piece.getMaxZ(), FreeGround.STRUCTURE);
        }

        map.seal();
        return map;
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
                        + " water={} noGround={} notNatural={} unknown={} passes={} ms={} rebuilt={} rule=415",
                colonyId.toString().substring(0, 8), map.width(), map.depth(), scan.total(), map.freeColumns(),
                map.count(FreeGround.GRAPH), map.count(FreeGround.ROAD), map.count(FreeGround.STRUCTURE),
                map.count(FreeGround.WATER), map.count(FreeGround.NO_GROUND), map.count(FreeGround.NOT_NATURAL),
                map.count(FreeGround.UNKNOWN), scan.passes, scan.nanos / 1_000_000, scan.logged);
        scan.logged = true;
    }
}
