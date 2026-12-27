package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.coordination.TickSlices;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.RoadGraphMigration;
import com.villagecolony.fabric.integration.RoadRegionEvents;
import com.villagecolony.fabric.integration.VillageRoad;
import com.villagecolony.fabric.world.ColonyDay;
import com.villagecolony.fabric.world.TickCost;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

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
 * achou ao índice de ruas e entrega à {@link RoadPublication}, que monta e publica o grafo em pedaços (Regra 772). O que
 * falta calçar vira um plano para o Zelador ({@link PathLinks}, Regra 330).
 */
public final class RoadGraphRefresh {

    static {
        ServerMemory.register(RoadGraphRefresh.class, RoadGraphRefresh::clearAll);
    }

    /** A releitura normal, 5 minutos; com ligação ou calçada pendente, 30 segundos. */
    static final long EVERY = 6_000;
    static final long SOON = 600;
    private static final int COLUMNS_PER_TICK = 2_048;

    /** Até onde, fora da caixa da vila, a varredura procura portão de mina: a boca costuma ficar na borda. */
    private static final int GATE_MARGIN = 32;

    private static final class Scan {
        final UUID colony;
        final VillageBounds box;
        final Set<ColonyPos> cells = new HashSet<>();
        final Set<ColonyPos> outside = new HashSet<>();
        final Set<BlockPos> markers = new HashSet<>();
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
    /** As colônias com a publicação em pedaços por acabar; enquanto isso não há outra releitura dela (Regra 772). */
    private static final Set<UUID> PUBLISHING = new HashSet<>();
    /** Por colônia: o dia de jogo e quantas vezes o grafo mudou nele (Regra 317). */
    private static final Map<UUID, long[]> CHANGES = new HashMap<>();

    private RoadGraphRefresh() {
    }

    public static void register() {
        TickCost.onServerTick(RoadGraphRefresh.class, server -> tick(server.getOverworld()));
    }

    /** Pede a releitura na próxima passada. */
    public static void requestNow(UUID colonyId) {
        NEXT.put(colonyId, Long.MIN_VALUE);
        SCANS.remove(colonyId);
    }

    private static void tick(ServerWorld world) {
        long now = world.getTime();

        for (Colony colony : List.copyOf(VillageColonyMod.COLONIES.all())) {
            step(world, colony, now);
        }
    }

    /** O tique de uma colônia: a varredura anda um pedaço, ou começa outra; com publicação em curso, espera por ela. */
    static void step(ServerWorld world, Colony colony, long now) {
        if (RoadRegionEvents.takeRescanRequest(colony.id())) {
            requestNow(colony.id());
        }
        if (isPublishing(colony.id())) {
            return;
        }

        Scan scan = SCANS.get(colony.id());

        if (scan != null) {
            advance(world, colony, scan);
        } else if (now >= NEXT.getOrDefault(colony.id(), Long.MIN_VALUE)) {
            begin(colony, now);
        }
    }

    static boolean isPublishing(UUID colonyId) {
        return PUBLISHING.contains(colonyId);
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

        while (!readAll(world, scan)) {
            // a varredura inteira, sem esperar o tique seguinte
        }

        SCANS.remove(colony.id());
        boolean soon = publishAll(new RoadPublication(world, colony, scan.cells, scan.outside, dayOf(world), scan.markers));
        settle(colony.id(), scan, soon, world.getTime());
    }

    /** Mais um pedaço da varredura; acabada, a publicação entra na fila dos pedaços e o tique segue (Regras 739 e 772). */
    private static void advance(ServerWorld world, Colony colony, Scan scan) {
        if (!readAll(world, scan)) {
            return;
        }

        UUID id = colony.id();
        RoadPublication publication = new RoadPublication(world, colony, scan.cells, scan.outside, dayOf(world), scan.markers);

        SCANS.remove(id);
        PUBLISHING.add(id);
        NEXT.put(id, Long.MAX_VALUE); // o pedido que chegar durante a publicação troca isto e vale logo depois dela
        TickSlices.add(RoadGraphRefresh.class.getSimpleName(), () -> {
            boolean gone = VillageColonyMod.COLONIES.find(id).isEmpty();
            boolean done = true;

            try {
                done = gone || publication.advance();
            } finally {
                if (done) {
                    PUBLISHING.remove(id); // também quando um pedaço falha: a colônia não fica sem releitura
                }
            }
            if (!done) {
                return false;
            }

            if (!gone && NEXT.getOrDefault(id, Long.MAX_VALUE) == Long.MAX_VALUE) {
                settle(id, scan, publication.soon(), world.getTime());
            }

            return true;
        });
    }

    private static boolean publishAll(RoadPublication publication) {
        while (!publication.advance()) {
            // de uma vez: cada volta é uma das partes da publicação
        }

        return publication.soon();
    }

    /** Quando é a releitura seguinte. */
    private static void settle(UUID id, Scan scan, boolean soon, long now) {
        NEXT.put(id, soon || !scan.markers.isEmpty() ? now + SOON : now + EVERY);
    }

    /** As colunas de um tique; verdadeiro quando a varredura chegou ao fim. */
    private static boolean readAll(ServerWorld world, Scan scan) {
        for (int done = 0; done < COLUMNS_PER_TICK; done++) {
            if (scan.x > scan.box.maxX() + GATE_MARGIN) {
                return true;
            }

            read(world, scan);

            if (++scan.z > scan.box.maxZ() + GATE_MARGIN) {
                scan.z = scan.box.minZ() - GATE_MARGIN;
                scan.x++;
            }
        }

        return false;
    }

    private static void read(ServerWorld world, Scan scan) {
        if (!world.isChunkLoaded(scan.x >> 4, scan.z >> 4)) {
            return;
        }

        BlockPos at = new BlockPos(scan.x, world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, scan.x, scan.z) - 1, scan.z);

        MineGates.look(world, scan.colony, at, world.getBlockState(at));
        if (scan.inTheBox()) {
            RoadMarkers.readColumn(world, at, scan.markers);
        }

        // Coberto demais, dentro da caixa, vai para a fila do Zelador: nada muda sozinho (Regra 242).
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
     * solo pelas mãos de um aldeão (Regras 180 e 242); sem {@code covered}, fica como está. Debaixo de terra não há rua
     * (Regra 560).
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
            if (!path && !plank && !VillageRoad.isNativeBiomeStreet(world, at, state)) {
                if (RoadGraphMigration.buries(state)) {
                    return Optional.empty();
                }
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

    /** Caminho sem 2 blocos livres em cima deixa de ser caminho — Regras 180 e 231: vira o solo da Regra 514. */
    static void coverPath(ServerWorld world, BlockPos on, BlockState top) {
        BlockPos under = on.down();
        BlockState path = world.getBlockState(under);
        boolean blocked = !top.getCollisionShape(world, on).isEmpty() || !world.getFluidState(on).isEmpty() // água: Regra 441
                || !world.getBlockState(on.up()).getCollisionShape(world, on.up()).isEmpty();

        if (VillageRoad.isPathBlock(path) && blocked) {
            world.setBlockState(under, PathTrim.groundUnder(world, on, top));
            VillageColonyMod.LOGGER.info("VC_ROAD_COVERED path at {} under {} is ground again", under.toShortString(),
                    net.minecraft.registry.Registries.BLOCK.getId(top.getBlock()));
        }
    }

    /** O dia de jogo, pelo relógio do mundo: dormir conta, como para os aldeões. */
    public static long dayOf(ServerWorld world) {
        return ColonyDay.of(world);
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
        return publishAll(new RoadPublication(world, colony, inside, outside, today, Set.of()));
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
        PUBLISHING.clear();
    }
}
