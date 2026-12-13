package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.fabric.integration.SnapshotHistory;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.core.construction.model.PathStep;
import com.villagecolony.core.construction.model.PlannedPaths;
import com.villagecolony.core.construction.model.RetiredSpurs;
import com.villagecolony.core.construction.model.RoadCells;
import com.villagecolony.core.construction.model.RoadSettling;
import com.villagecolony.core.construction.model.RoadGraph;
import com.villagecolony.core.construction.model.RoadLines;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.data.save.ColonySavedData;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.PathProposals;
import com.villagecolony.fabric.integration.RoadGraphMigration;
import com.villagecolony.fabric.integration.RoadIndex;
import com.villagecolony.fabric.integration.RoadNetwork;
import com.villagecolony.fabric.integration.RoadPaving;
import com.villagecolony.fabric.integration.RoadRegionEvents;
import com.villagecolony.fabric.integration.VillageRoad;
import com.villagecolony.fabric.integration.WorldPathTerrain;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Relê o caminho da vila de tempos em tempos e refaz o grafo — Regra 177 (autor, 2026-11-05): o jogador pode corrigir
 * o caminho na mão e criar áreas e estruturas novas.
 *
 * <p>A cada {@value #EVERY} tiques varre a caixa da vila aos poucos, junta o que
 * achou ao índice de ruas, lê as entradas das construções e publica o grafo ({@link RoadLines}). O que falta calçar
 * vira um plano para o Zelador, {@value #MAX_REPAIR} colunas por vez (Regra 330).
 */
public final class RoadGraphRefresh {

    static {
        ServerMemory.register(RoadGraphRefresh.class, RoadGraphRefresh::clearAll);
    }

    /** A releitura normal: 5 minutos. */
    static final long EVERY = 6_000;

    /** Com ligação ou calçada pendente: 30 segundos. */
    static final long SOON = 600;

    private static final int COLUMNS_PER_TICK = 2_048;

    private static final int MAX_REPAIR = 64;

    /** Cada ligação entre partes é uma busca cara: uma por releitura. */
    private static final int LINKS_PER_READ = 1;

    /** Até onde, fora da caixa da vila, a varredura procura portão de mina: a boca costuma ficar na borda. */
    private static final int GATE_MARGIN = 32;

    private static final class Scan {
        final UUID colony;
        final VillageBounds box;
        final Set<ColonyPos> cells = new HashSet<>();
        final Set<ColonyPos> outside = new HashSet<>();
        int x;
        int z;

        Scan(UUID colony, VillageBounds box) {
            this.colony = colony;
            this.box = box;
            this.x = box.minX() - GATE_MARGIN;
            this.z = box.minZ() - GATE_MARGIN;
        }

        boolean inTheBox() {
            return x >= box.minX() && x <= box.maxX() && z >= box.minZ() && z <= box.maxZ();
        }
    }

    private static final Map<UUID, Long> NEXT = new HashMap<>();
    private static final Map<UUID, Scan> SCANS = new HashMap<>();
    private static final Map<UUID, PlannedPaths> PLANNED = new HashMap<>();
    private static final Map<UUID, Integer> TURNS = new HashMap<>();
    /** Por colônia: o dia de jogo e quantas vezes o grafo mudou nele (Regra 317). */
    private static final Map<UUID, long[]> CHANGES = new HashMap<>();

    private RoadGraphRefresh() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> tick(server.getOverworld()));
    }

    /** Até onde a ponta do modo 3 anda: a caixa da colônia mais 128 blocos de cada lado (Regras 229 e 320). */
    private static List<Integer> growthLimit(Colony colony) {
        return colony.bounds().map(box -> List.of(box.minX() - 128, box.minZ() - 128, box.maxX() + 128, box.maxZ() + 128))
                .orElse(List.of(0, 0, -1, -1));
    }

    /** Pede a releitura na próxima passada. */
    public static void requestNow(UUID colonyId) {
        NEXT.put(colonyId, Long.MIN_VALUE);
        SCANS.remove(colonyId);
    }

    private static void tick(ServerWorld world) {
        long now = world.getTime();

        for (Colony colony : List.copyOf(VillageColonyMod.COLONIES.all())) {
            if (RoadRegionEvents.takeBuildingPlaced(colony.id())) {
                requestNow(colony.id());
            }

            Scan scan = SCANS.get(colony.id());

            if (scan != null) {
                advance(world, colony, scan, now);
            } else if (now >= NEXT.getOrDefault(colony.id(), Long.MIN_VALUE)) {
                begin(colony, now);
            }
        }
    }

    private static void begin(Colony colony, long now) {
        NEXT.put(colony.id(), now + SOON);

        if (colony.isActive() && colony.isAttended(now) && colony.bounds().isPresent()) {
            SCANS.put(colony.id(), new Scan(colony.id(), colony.bounds().orElseThrow()));
        }
    }

    /** A varredura inteira de uma vez, no lugar da que anda aos poucos: para os testes. */
    static void scanNow(ServerWorld world, Colony colony) {
        Scan scan = new Scan(colony.id(), colony.bounds().orElseThrow());

        SCANS.put(colony.id(), scan);

        while (SCANS.get(colony.id()) == scan) {
            advance(world, colony, scan, world.getTime());
        }
    }

    private static void advance(ServerWorld world, Colony colony, Scan scan, long now) {
        for (int done = 0; done < COLUMNS_PER_TICK; done++) {
            if (scan.x > scan.box.maxX() + GATE_MARGIN) {
                SCANS.remove(colony.id());
                NEXT.put(colony.id(), publish(world, colony, scan.cells, scan.outside, dayOf(world)) ? now + SOON : now + EVERY);
                return;
            }

            read(world, scan);

            if (++scan.z > scan.box.maxZ() + GATE_MARGIN) {
                scan.z = scan.box.minZ() - GATE_MARGIN;
                scan.x++;
            }
        }
    }

    private static void read(ServerWorld world, Scan scan) {
        if (!world.isChunkLoaded(scan.x >> 4, scan.z >> 4)) {
            return;
        }

        BlockPos at = new BlockPos(scan.x, world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, scan.x, scan.z) - 1, scan.z);

        MineGates.look(world, scan.colony, at, world.getBlockState(at));

        // O caminho conta mesmo com bloco por cima, se restarem 2 livres acima dele (Regra 231).
        // Coberto demais, dentro da caixa, vai para a fila de quem arruma o chão: nada muda sozinho (Regra 242).
        Optional<BlockPos> path = pathInColumn(world, at, scan.inTheBox() ? covered -> PathTrim.cover(scan.colony, covered) : null);

        if (path.isEmpty()) {
            return;
        }

        // Fora da caixa só conta o caminho que encosta no de dentro (Regra 224): a escolha é feita ao publicar.
        (scan.inTheBox() ? scan.cells : scan.outside).add(MinecraftTypeAdapter.toColonyPos(path.get()));
    }

    /** Até quantos blocos abaixo do topo da coluna se procura o caminho coberto: laje, telhado e degrau (Regra 231). */
    static final int MAX_OVERHANG = 8;

    /**
     * O caminho desta coluna que serve ao grafo: o primeiro de cima para baixo, até {@value #MAX_OVERHANG} abaixo do topo,
     * com apoio e dois blocos livres em cima (Regra 231). O que tem menos que isso vai a {@code covered}, que o devolve ao
     * solo pelas mãos de um aldeão (Regras 180 e 242); sem {@code covered}, fica como está.
     */
    static Optional<BlockPos> pathInColumn(ServerWorld world, BlockPos top,
                                           java.util.function.@org.jspecify.annotations.Nullable Consumer<BlockPos> covered) {
        boolean underCover = false; // passou por bloco sólido: a tábua abaixo é piso coberto (Regra 398)
        for (int depth = 0; depth <= MAX_OVERHANG; depth++) {
            BlockPos at = top.down(depth);
            BlockState state = world.getBlockState(at);

            boolean path = VillageRoad.isPathBlock(state);
            // Tábua de rua sem sólido acima e fora de telhado (Regras 291 e 398).
            boolean plank = !underCover && VillageRoad.isStreetPlank(world, at, state)
                    && !RoofDescent.onARoof(world, at.up());
            // A pedra do pátio é terreno para o traçado, e o Zelador a calça na ligação com o arco (Regra 386).
            if (!path && !plank && !RoadPaving.isLaidPaving(world, at, state)
                    && !VillageRoad.isNativeBiomeStreet(world, at, state)) {
                underCover |= !state.getCollisionShape(world, at).isEmpty();
                continue;
            }

            // A ponte de tábua da vila tem água embaixo: dela só se pede os dois blocos livres em cima.
            if (plank ? isClearAbove(world, at) : RoadGraphMigration.usable(world, at)) {
                return Optional.of(at);
            }

            if (path && covered != null) {
                covered.accept(at.toImmutable());
            }

            return Optional.empty();
        }

        return Optional.empty();
    }

    /** Dois blocos livres e secos em cima: o aldeão passa por esta coluna (Regra 291). */
    private static boolean isClearAbove(ServerWorld world, BlockPos ground) {
        for (int up = 1; up <= 2; up++) {
            BlockPos at = ground.up(up);

            if (!world.getBlockState(at).getCollisionShape(world, at).isEmpty() || !world.getFluidState(at).isEmpty()) {
                return false;
            }
        }

        return true;
    }

    /** Caminho sem 2 blocos livres em cima deixa de ser caminho — Regras 180 e 231: vira terra, ou areia no deserto. */
    static void coverPath(ServerWorld world, BlockPos on, BlockState top) {
        BlockPos under = on.down();
        BlockState path = world.getBlockState(under);
        boolean blocked = !top.getCollisionShape(world, on).isEmpty() || !world.getFluidState(on).isEmpty() // água: Regra 441
                || !world.getBlockState(on.up()).getCollisionShape(world, on.up()).isEmpty();

        if (VillageRoad.isPathBlock(path) && blocked) {
            world.setBlockState(under, path.isOf(Blocks.DIRT_PATH) ? Blocks.DIRT.getDefaultState() : Blocks.SAND.getDefaultState());
            VillageColonyMod.LOGGER.info("VC_ROAD_COVERED path at {} under {} is ground again", under.toShortString(),
                    net.minecraft.registry.Registries.BLOCK.getId(top.getBlock()));
        }
    }

    /** O dia de jogo, pelo relógio do mundo: dormir conta, como para os aldeões. */
    public static long dayOf(ServerWorld world) {
        return world.getTimeOfDay() / 24_000L;
    }

    /** Publica o grafo; verdadeiro quando ainda há ligação ou calçada por fazer. */
    static boolean publish(ServerWorld world, Colony colony, Set<ColonyPos> found) {
        return publish(world, colony, found, Set.of(), dayOf(world));
    }

    /**
     * O mesmo, com o caminho de fora da caixa e o dia — Regras 224 e 225.
     *
     * @param outside os blocos de caminho lidos fora da caixa; só entram os que encostam no de dentro
     */
    static boolean publish(ServerWorld world, Colony colony, Set<ColonyPos> inside, Set<ColonyPos> outside, long today) {
        UUID id = colony.id();
        Set<ColonyPos> found = new HashSet<>(inside);

        found.addAll(RoadCells.touching(inside, outside));

        Set<Long> known = new HashSet<>(RoadIndex.roadsOf(id).map(ColonyRoads::columns).orElse(List.of()));
        Set<Long> scanned = new HashSet<>();

        for (ColonyPos at : found) {
            long column = ColonyRoads.column(at.x(), at.z());

            scanned.add(column);

            // Caminho novo, do jogador: entra no índice como os outros.
            if (!known.contains(column)) {
                RoadIndex.remember(id, MinecraftTypeAdapter.toBlockPos(at));
            }
        }

        Set<ColonyPos> every = new HashSet<>(found);

        for (long column : known) {
            if (!scanned.contains(column)) {
                int x = ColonyRoads.xOf(column);
                int z = ColonyRoads.zOf(column);

                // Rua conhecida num pedaço do mapa não carregado fica de fora desta leitura, e a montagem segue: o grafo
                // é planejado, não relido do mundo (ADR-065 etapa 4), e a sobra só sai do que foi lido.
                if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                    continue;
                }

                RoadGraphMigration.firstFloor(world, x, z).ifPresent(at -> every.add(MinecraftTypeAdapter.toColonyPos(at)));
            }
        }

        var store = ColonySavedData.get(world.getServer()).roadGraphs();

        if (!store.versionSupported(id)) {
            return false;
        }

        // Acima do teto, os mais perto do centro: o grafo segue, e o corte aparece no log (Regra 224).
        int capped = Math.max(0, every.size() - RoadNetwork.MAX_COLUMNS);

        Set<ColonyPos> cells = new HashSet<>(RoadCells.nearest(every, colony.center(), RoadNetwork.MAX_COLUMNS));

        // O trecho fixo só vale com o caminho de pé; sumiu, a conta recomeça (Regra 225).
        Map<Long, ColonyPos> byColumn = new HashMap<>();

        cells.forEach(at -> byColumn.put(ColonyRoads.column(at.x(), at.z()), at));

        Map<Long, Long> since = new HashMap<>(store.settled(id));
        Set<ColonyPos> fixed = new HashSet<>();

        // Caminho que sumiu do mundo recomeça a conta, fixo ou não; e só a aresta inteira de rosa a rosa fixa (Regra 306).
        since.keySet().removeIf(column -> !byColumn.containsKey(column));

        for (long column : RoadSettling.fixed(since, today, store.graph(id))) {
            ColonyPos at = byColumn.get(column);

            if (at != null) {
                fixed.add(at);
            }
        }

        Set<Long> refused = RoadRegionEvents.refusedColumns(id);
        WorldPathTerrain terrain = new WorldPathTerrain(world, id, refused);
        int turn = TURNS.merge(id, 1, Integer::sum);
        PlannedPaths paths = PLANNED.computeIfAbsent(id, ignored -> new PlannedPaths());

        paths.read(turn, PathProposals.drain(id), at -> false);

        Set<ColonyPos> planned = paths.cells();
        StructureFronts.Reading reading = StructureFronts.read(world, colony, terrain, cells);
        Set<ColonyPos> fronts = reading.fronts();
        terrain.floorAnywhereAt(fronts);
        Set<ColonyPos> retired = reading.retired();

        planned.addAll(reading.planned());
        planned.addAll(RoadShape.rings(world, colony, terrain));
        planned.addAll(RoadShape.pendingGrowth(id, cells, refused));

        if (turn >= RoadShape.CORNER_AFTER_READS) {
            StructureFronts.farmCorners(RoadShape.farmEntrances(world, colony, terrain, cells), store.graph(id), fronts,
                    retired);
        }

        // O mundo do grafo antigo entra no grafo planejado uma vez: o que a colônia calçou fica (ADR-065 §10, etapa 4).
        int kept = store.adoptPlannedGraph(id);

        if (kept >= 0) {
            SnapshotHistory.info(id, "VC_ROAD_GRAPH_ADOPTED colony={} keptPaved={}", id.toString().substring(0, 8), kept);
        }

        RoadLines.Result result = RoadGraphBuilds.build(new RoadGraphBuilds.Input(id, cells, planned, colony.center(),
                fronts, RoadShape.farmRings(world, colony, terrain), terrain, LINKS_PER_READ, turn, fixed, retired,
                store.graph(id), growthLimit(colony), today, reading.far(), store, RoadGraphBuilds.villageEdge(colony),
                reading.mineHome()));
        Set<ColonyPos> read = cells;
        if (RoadGraphHold.holds(id, store.graph(id), result, fronts)) return true; // entrada que existe não perde ligação (453)
        result.graph().ifPresent(graph -> {
            Set<Long> line = new HashSet<>();

            graph.nodes().forEach(node -> line.add(ColonyRoads.column(node.position().x(), node.position().z())));
            graph.edges().forEach(edge -> edge.columns().forEach(at -> line.add(ColonyRoads.column(at.x(), at.z()))));

            long offLine = read.stream().filter(at -> !line.contains(ColonyRoads.column(at.x(), at.z()))).count();

            update(colony, store, graph, result, offLine, capped, fixed.size(), today);
            store.settle(id, RoadSettling.track(since, line, today));
            publishNetwork(colony, graph);
            RoadShape.growTips(world, colony, graph, terrain);
            RoadShape.claimTips(world, colony, graph);
        });

        if (result.graph().isEmpty()) { // Sem grafo, o motivo fica no log (ADR-065 etapa 4).
            SnapshotHistory.info(id, "VC_ROAD_GRAPH_EMPTY colony={} fronts={} queued={} loose={}", id.toString().substring(0, 8),
                    fronts.size(), RoadGraphBuilds.lastQueued(id), String.join(";", result.loose()));
        }

        Set<ColonyPos> surplus = new java.util.LinkedHashSet<>(result.surplus());

        // Degrau e assoalho em frente à porta ficam como estão: a linha só passa (Regra 223).
        Set<Long> atTheDoor = new HashSet<>();

        fronts.forEach(at -> atTheDoor.add(ColonyRoads.column(at.x(), at.z())));
        reading.ways().forEach(at -> atTheDoor.add(ColonyRoads.column(at.x(), at.z())));

        // E o caminho de dentro da caixa sem nenhuma marca do grafo volta ao solo (Regra 242).
        result.graph().ifPresent(graph -> {
            surplus.addAll(RetiredSpurs.of(cells, graph, retired));
            surplus.addAll(PathTrim.unmarked(inside, graph, atTheDoor, result.toPave(), planned));
        });
        PathTrim.offer(id, List.copyOf(surplus));

        // Só a aresta estável é calçada (Regra 322); o resto espera, e a releitura segue curta enquanto houver o que calçar.
        return offerRepair(world, id, RoadGraphBuilds.stableSteps(id, result.graph(), result.toPave()), turn, atTheDoor)
                || !result.toPave().isEmpty() || result.isolated() > 0;
    }

    /** As linhas do grafo viram a rede que os outros sistemas consultam (Regra 216); a entrada solta ainda não é rede. */
    private static void publishNetwork(Colony colony, RoadGraph graph) {
        Set<Long> lines = new java.util.TreeSet<>();

        graph.edges().forEach(edge -> edge.columns().forEach(at -> lines.add(ColonyRoads.column(at.x(), at.z()))));
        RoadNetwork.publish(colony.id(), colony.center(), List.copyOf(lines));
    }

    private static void update(Colony colony, com.villagecolony.data.save.RoadGraphStore store, RoadGraph graph,
                               RoadLines.Result result, long offLine, int capped, int fixed, long today) {
        GroundKeeper.graphRead(colony.id(), result.toPave().size(), offLine); // VC_KEEPER, Regra 330
        try {
            if (!store.graph(colony.id()).equals(Optional.of(graph))) {
                store.update(colony.id(), graph);
                // refused: as colunas que o calçador recusou (Regra 295); changes: as mudanças de hoje (Regra 317); queued: a fila (388).
                SnapshotHistory.info(colony.id(), "VC_ROAD_GRAPH colony={} nodes={} edges={} toPave={} isolated={} offLine={} capped={} fixed={} refused={} changes={} loose={} queued={} dirty={}",
                        colony.id().toString().substring(0, 8), graph.nodes().size(), graph.edges().size(),
                        result.toPave().size(), result.isolated(), offLine, capped, fixed,
                        RoadRegionEvents.refusedColumns(colony.id()).size(), changedOn(colony.id(), today),
                        String.join(";", result.loose()), RoadGraphBuilds.lastQueued(colony.id()),
                        RoadGraphBuilds.lastDirty(colony.id()));
            }
        } catch (IllegalArgumentException refused) {
            // O grafo anterior continua: formato recusado não derruba o servidor nem o save.
            SnapshotHistory.warn(colony.id(), "VC_ROAD_GRAPH colony={} refused by the save format: {}",
                    colony.id().toString().substring(0, 8), refused.getMessage());
        }
    }

    private static boolean offerRepair(ServerWorld world, UUID id, List<PathStep> toPave, int read, Set<Long> atTheDoor) {
        Set<Long> refused = RoadRegionEvents.refusedColumns(id);
        List<PathStep> steps = new ArrayList<>();
        Set<ColonyPos> wanted = new HashSet<>();

        for (PathStep step : toPave) {
            long column = ColonyRoads.column(step.x(), step.z());
            BlockPos at = new BlockPos(step.x(), step.floorY(), step.z());

            if (!refused.contains(column) && !RoadPaving.isAlreadyPaved(world, at)
                    && (!atTheDoor.contains(column) || RoadPaving.takesPath(world, at))) {
                steps.add(step);
                wanted.add(new ColonyPos(step.x(), step.floorY(), step.z()));
            }
        }

        // A ligação traçada continua valendo até ser calçada: a próxima releitura liga outra parte (Regra 214).
        PlannedPaths paths = PLANNED.computeIfAbsent(id, ignored -> new PlannedPaths());

        paths.read(read, wanted, at -> refused.contains(ColonyRoads.column(at.x(), at.z()))
                || RoadPaving.isAlreadyPaved(world, MinecraftTypeAdapter.toBlockPos(at)));
        PathProposals.planned(id, paths.cells());

        if (steps.isEmpty()) {
            return false;
        }

        PathLinks.offerRepair(id, steps.subList(0, Math.min(MAX_REPAIR, steps.size())));

        return true;
    }

    /** Mais uma mudança do grafo desta colônia no dia {@code today}; devolve quantas houve no dia (Regra 317). */
    static long changedOn(UUID colonyId, long today) {
        long[] day = CHANGES.computeIfAbsent(colonyId, ignored -> new long[] {today, 0});

        if (day[0] != today) {
            day[0] = today;
            day[1] = 0;
        }

        return ++day[1];
    }

    private static void clearAll() {
        MineGates.clearAll();
        CHANGES.clear();
        NEXT.clear();
        SCANS.clear();
        PLANNED.clear();
        TURNS.clear();
    }
}
