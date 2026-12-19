package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * A malha de cidade do grafo planejado — Regras 389 e 442 (ADR-065, emendas de 27-11 e 09-12). Quatro braços retos saem
 * do centro nos eixos leste, oeste, sul e norte, até a entrada mais distante daquele lado; a ponta de cada um anda
 * {@value #DAILY} bloco por dia, sempre, e mais {@value #GROWTH} quando a busca de lote fecha a volta sem lote daquele lado.
 * A entrada a mais de {@value #SPUR_REACH} blocos de toda rua faz nascer a rua paralela na linha múltipla de {@value #BLOCK}
 * mais perto dela, do braço que a cruza até a entrada: os quarteirões. Cada entrada, da mais perto do centro para a mais
 * longe, liga em reta à linha mais perto na mesma coluna ou linha dela; sem reta, ao ponto mais perto da rede. Cada ligação
 * tem traçado e estado ({@link RoadLink}, Regra 388). Puro.
 */
final class CityStreets {

    /** Quantos blocos o corredor da rua reta tem de cada lado do eixo. */
    static final int CORRIDOR = 2;

    /** Quanto o braço cresce numa volta sem lote. */
    static final int GROWTH = 16;

    /** Quanto a ponta de cada braço anda por dia, sempre (Regra 442). */
    static final int DAILY = 1;

    /** A largura do quarteirão: as ruas paralelas ficam nas linhas múltiplas dela, contadas do centro (Regra 442). */
    static final int BLOCK = 24;

    /** O ramal mais longo antes de nascer a rua paralela: meio quarteirão (Regra 442). */
    static final int SPUR_REACH = BLOCK / 2;

    /** O ramal reto mais longo que se procura. */
    static final int MAX_SPUR = 64;

    /** A folga da busca em volta dos dois pontos, quando não há reta. */
    static final int SEARCH_MARGIN = 16;

    /** De quanto em quanto o braço que não passa encurta. */
    static final int ARM_STEP = 8;

    /** Leste, oeste, sul e norte. */
    static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private final NeighborhoodRoutes routes;

    private final Map<Long, Integer> physical;

    private final PathTerrain terrain;

    private final Set<Long> dirty;

    private final Map<Long, Integer> network = new LinkedHashMap<>();

    private final Set<List<Long>> considered = new HashSet<>();

    private final Set<Long> queuedFronts = new HashSet<>();

    /** As pontas dos braços que chegaram à borda: o único fim de braço que fica (Regra 454). */
    private final Set<Long> tips = new HashSet<>();

    /** As colunas das entradas: a falha do braço que acaba numa delas não vale pelo ramal dela (Regra 436). */
    private final Set<Long> frontColumns = new HashSet<>();

    /** As entradas em que um braço desta montagem acabou de falhar: o ramal delas traça de novo com a busca larga. */
    private final Set<Long> armFailures = new HashSet<>();

    private CityStreets(NeighborhoodRoutes routes, Map<Long, Integer> physical, PathTerrain terrain, Set<Long> dirty) {
        this.routes = routes;
        this.physical = physical;
        this.terrain = terrain;
        this.dirty = dirty;
    }

    /** A malha montada: as colunas da rede e as entradas que ficaram na fila. */
    record Grid(Map<Long, Integer> columns, Set<Long> queued, Set<Long> tips) {
    }

    static Grid build(ColonyPos hub, Collection<ColonyPos> fronts, Map<Long, Integer> physical, PathTerrain terrain,
                      NeighborhoodRoutes routes, Set<Long> dirty, int[] limit, long today, boolean[] grow,
                      int @org.jspecify.annotations.Nullable [] edge, Optional<MineHomeWay.Ends> mineHome) {
        CityStreets city = new CityStreets(routes, physical, terrain, dirty);

        fronts.forEach(front -> city.frontColumns.add(ColonyRoads.column(front.x(), front.z())));

        routes.startAttempt(today);
        city.network.put(ColonyRoads.column(hub.x(), hub.z()), hub.y());

        int[] need = new int[SIDES.length];
        Map<List<Integer>, int[]> parallels = parallelsFor(hub, fronts, need);

        for (int side = 0; side < SIDES.length; side++) {
            // A ponta de cada lado fica no extremo da vila, não no fim curto perto do centro (Regra 444).
            int reach = edge == null || fronts.isEmpty() ? 0 : roomTo(edge, hub, side);

            city.arm(hub, side, Math.max(need[side], reach), reach, limit, fronts.isEmpty() ? Long.MIN_VALUE : today, grow[side]);
        }

        parallels.forEach((line, span) -> city.parallel(hub, line.get(0), line.get(1), span));

        nearestFirst(hub, fronts).forEach(city::spur);
        mineHome.ifPresent(city::mineHome);

        // A falha fica guardada enquanto o par for tentado: só um bloco mudado perto a traça de novo (Regra 388).
        routes.byPair.keySet().retainAll(city.considered);
        // A coluna que é só passagem conta como calçada (Regra 437).
        routes.byPair.replaceAll((pair, link) -> link.paved(link.columns().stream().allMatch(at ->
                physical.containsKey(ColonyRoads.column(at.x(), at.z())) || !terrain.takesPaving(at.x(), at.z()))));

        return new Grid(city.network, city.queuedFronts, city.tips);
    }

    /** Regra 386. Liga a casa ao arco depois de ligar pelo menos uma das duas entradas à malha. */
    private void mineHome(MineHomeWay.Ends ends) {
        long house = ColonyRoads.column(ends.house().x(), ends.house().z());
        long gate = ColonyRoads.column(ends.gate().x(), ends.gate().z());
        if (house == gate || (!network.containsKey(house) && !network.containsKey(gate))) {
            return;
        }
        ColonyPos from = network.containsKey(gate) ? ends.house() : ends.gate();
        ColonyPos to = from.equals(ends.house()) ? ends.gate() : ends.house();
        long front = ColonyRoads.column(from.x(), from.z());
        if (network.containsKey(front) && considered.contains(pairOf(house, gate))) {
            return;
        }
        link(from, to, List.of(StreetRouter.Box.around(from, to, CORRIDOR),
                StreetRouter.Box.around(from, to, SEARCH_MARGIN)), front);
    }

    /** O lado do eixo mais perto: leste ou oeste se a entrada está mais longe na x, sul ou norte na z; -1 no centro. */
    static int sideOf(int dx, int dz) {
        if (dx == 0 && dz == 0) {
            return -1;
        }

        if (Math.abs(dz) <= Math.abs(dx)) {
            return dx > 0 ? 0 : 1;
        }

        return dz > 0 ? 2 : 3;
    }

    /**
     * As ruas paralelas que nascem e o comprimento que cada braço precisa ter. Cada entrada, da mais perto do centro para a
     * mais longe, fica com a linha mais perto: um braço, ou uma paralela já nascida. A mais de {@value #SPUR_REACH} blocos
     * de todas, nasce a paralela na linha múltipla de {@value #BLOCK} mais perto dela, e o braço que a cruza vai até ela.
     *
     * @return por linha ({eixo, deslocamento}: eixo 0 corre ao longo da x, eixo 1 ao longo da z), o trecho {de, até}
     *         ao longo dela, contado do braço que a cruza
     */
    static Map<List<Integer>, int[]> parallelsFor(ColonyPos hub, Collection<ColonyPos> fronts, int[] need) {
        Map<List<Integer>, int[]> parallels = new java.util.TreeMap<>(Comparator.comparing((List<Integer> line) -> line.get(0))
                .thenComparing(line -> line.get(1)));

        for (ColonyPos front : nearestFirst(hub, fronts)) {
            int dx = front.x() - hub.x();
            int dz = front.z() - hub.z();

            if (dx == 0 && dz == 0) {
                continue;
            }

            List<Integer> best = null;
            int gap = Math.min(Math.abs(dx), Math.abs(dz));

            for (List<Integer> line : parallels.keySet()) {
                int off = Math.abs((line.get(0) == 0 ? dz : dx) - line.get(1));

                if (off < gap) {
                    gap = off;
                    best = line;
                }
            }

            if (best == null && gap > SPUR_REACH) {
                best = nearestGridLine(dx, dz);
            }

            if (best == null) {
                int side = sideOf(dx, dz);

                need[side] = Math.max(need[side], along(side, dx, dz));
                continue;
            }

            int offset = best.get(1);
            int[] span = parallels.computeIfAbsent(best, ignored -> new int[2]);
            int at = best.get(0) == 0 ? dx : dz;

            span[0] = Math.min(span[0], at);
            span[1] = Math.max(span[1], at);

            int cross = best.get(0) == 0 ? (offset > 0 ? 2 : 3) : (offset > 0 ? 0 : 1);

            need[cross] = Math.max(need[cross], Math.abs(offset));
        }

        return parallels;
    }

    /** A linha múltipla de {@value #BLOCK} mais perto, fora dos braços; no empate, a que corre ao longo da x. */
    private static List<Integer> nearestGridLine(int dx, int dz) {
        int alongX = Math.round((float) dz / BLOCK) * BLOCK;
        int alongZ = Math.round((float) dx / BLOCK) * BLOCK;
        int offX = alongX == 0 ? Integer.MAX_VALUE : Math.abs(dz - alongX);
        int offZ = alongZ == 0 ? Integer.MAX_VALUE : Math.abs(dx - alongZ);

        return offX <= offZ ? List.of(0, alongX) : List.of(1, alongZ);
    }

    /** A rua paralela, do braço que a cruza até cada ponta do trecho; não nasce se o braço não chegou até ela. */
    private void parallel(ColonyPos hub, int axis, int offset, int[] span) {
        ColonyPos cross = pointAt(hub, axis == 0 ? 0 : offset, axis == 0 ? offset : 0);

        if (!network.containsKey(ColonyRoads.column(cross.x(), cross.z()))) {
            return;
        }

        for (int end : new int[] {span[0], span[1]}) {
            if (end == 0) {
                continue;
            }

            ColonyPos tip = pointAt(hub, axis == 0 ? end : offset, axis == 0 ? offset : end);

            if (StreetRouter.groundOf(physical, network, terrain, tip.x(), tip.z(), hub.y()).isEmpty()) {
                continue;
            }

            StreetRouter.Box box = StreetRouter.Box.around(cross, tip, 0);
            StreetRouter.Box corridor = new StreetRouter.Box(box.minX() - (axis == 1 ? CORRIDOR : 0),
                    box.minZ() - (axis == 0 ? CORRIDOR : 0), box.maxX() + (axis == 1 ? CORRIDOR : 0),
                    box.maxZ() + (axis == 0 ? CORRIDOR : 0));

            link(cross, tip, List.of(box, corridor), -1);
        }
    }

    private ColonyPos pointAt(ColonyPos hub, int dx, int dz) {
        int x = hub.x() + dx;
        int z = hub.z() + dz;

        return new ColonyPos(x, terrain.groundY(x, z, hub.y()).orElse(hub.y()), z);
    }

    private static int along(int side, int dx, int dz) {
        return Math.abs(SIDES[side][0] != 0 ? dx : dz);
    }

    /**
     * O braço deste lado, do comprimento pedido ou do guardado, mais o passo do dia, até o limite da vila; o que não passa
     * encurta. Sem entrada nenhuma, {@code today} chega como {@link Long#MIN_VALUE} e a ponta não anda.
     */
    private void arm(ColonyPos hub, int side, int need, int edge, int[] limit, long today, boolean grows) {
        ColonyPos stored = routes.lastEdge.get(side);
        int length = Math.max(need, stored == null ? 0 : along(side, stored.x() - hub.x(), stored.z() - hub.z()));

        if (today > routes.lastDay.getOrDefault(side, Long.MIN_VALUE)) {
            int room = roomTo(limit, hub, side);

            length = Math.max(length, Math.min(length + DAILY + (grows ? GROWTH : 0), room));
            routes.lastDay.put(side, today);
        }

        if (length <= 0) {
            return;
        }

        routes.lastEdge.put(side, endOf(hub, side, length));

        for (int reach = length; reach > 0; reach = nextReach(reach, edge)) {
            ColonyPos end = armEnd(hub, side, reach, edge > 0 && reach >= edge);

            if (end != null) {
                if (reach == length || (edge > 0 && reach >= edge)) {
                    tips.add(ColonyRoads.column(end.x(), end.z()));
                }
                return;
            }
        }
    }

    private static int nextReach(int reach, int edge) {
        // No encurtamento, mede também a própria borda antes de tentar um trecho interno (Regra 454).
        return reach > edge ? Math.max(edge, reach - ARM_STEP) : reach - ARM_STEP;
    }

    private @org.jspecify.annotations.Nullable ColonyPos armEnd(ColonyPos hub, int side, int reach, boolean outer) {
        ColonyPos axis = endOf(hub, side, reach);
        int dx = SIDES[side][1];
        int dz = SIDES[side][0];
        StreetRouter.Box box = new StreetRouter.Box(Math.min(hub.x(), axis.x()) - Math.abs(dx) * CORRIDOR,
                Math.min(hub.z(), axis.z()) - Math.abs(dz) * CORRIDOR,
                Math.max(hub.x(), axis.x()) + Math.abs(dx) * CORRIDOR,
                Math.max(hub.z(), axis.z()) + Math.abs(dz) * CORRIDOR);

        if (linkArm(hub, axis, box)) {
            return axis;
        }

        // A ponta pode desviar no mesmo corredor sem recuar para dentro da vila (Regras 444 e 454).
        if (outer) {
            for (int distance = 1; distance <= CORRIDOR; distance++) {
                for (int offset : new int[] {-distance, distance}) {
                    ColonyPos end = pointAt(hub, axis.x() - hub.x() + offset * dx, axis.z() - hub.z() + offset * dz);

                    if (!terrain.blocked(end.x(), end.z()) && linkArm(hub, end, box)) {
                        return end;
                    }
                }
            }
        }

        return null;
    }

    /** A reta exata primeiro (Regra 518); antes de encurtar, o braço contorna o que fecha o corredor (Regras 177, 264 e 454). */
    private boolean linkArm(ColonyPos hub, ColonyPos end, StreetRouter.Box box) {
        return StreetRouter.groundOf(physical, network, terrain, end.x(), end.z(), hub.y()).isPresent()
                && link(hub, end, List.of(StreetRouter.Box.around(hub, end, 0), box,
                        StreetRouter.Box.around(hub, end, SEARCH_MARGIN)), -1);
    }

    /** Do centro até a borda da caixa {minX, minZ, maxX, maxZ} deste lado. */
    private static int roomTo(int[] box, ColonyPos hub, int side) {
        return switch (side) {
            case 0 -> box[2] - hub.x();
            case 1 -> hub.x() - box[0];
            case 2 -> box[3] - hub.z();
            default -> hub.z() - box[1];
        };
    }

    private ColonyPos endOf(ColonyPos hub, int side, int length) {
        int x = hub.x() + SIDES[side][0] * length;
        int z = hub.z() + SIDES[side][1] * length;

        return new ColonyPos(x, terrain.groundY(x, z, hub.y()).orElse(hub.y()), z);
    }

    /** O ramal desta entrada: em reta à linha mais perto na mesma coluna ou linha; sem reta, ao ponto mais perto. */
    private void spur(ColonyPos front) {
        long column = ColonyRoads.column(front.x(), front.z());

        if (network.containsKey(column)) {
            return;
        }

        Optional<ColonyPos> straight = straightTarget(front);

        // A reta exata, depois o corredor (Regra 518); se nada passa, o desvio largo até o mesmo ponto, antes de dar a falha.
        if (straight.isPresent() && link(front, straight.get(), List.of(StreetRouter.Box.around(front, straight.get(), 0),
                StreetRouter.Box.around(front, straight.get(), CORRIDOR),
                StreetRouter.Box.around(front, straight.get(), SEARCH_MARGIN)), column)) {
            return;
        }

        nearestOnTheNetwork(front).filter(target -> !straight.equals(Optional.of(target))).ifPresent(target ->
                link(front, target, List.of(StreetRouter.Box.around(front, target, SEARCH_MARGIN)), column));
    }

    private Optional<ColonyPos> straightTarget(ColonyPos front) {
        for (int k = 1; k <= MAX_SPUR; k++) {
            for (int[] side : SIDES) {
                long at = ColonyRoads.column(front.x() + side[0] * k, front.z() + side[1] * k);
                Integer y = network.get(at);

                if (y != null) {
                    return Optional.of(new ColonyPos(ColonyRoads.xOf(at), y, ColonyRoads.zOf(at)));
                }
            }
        }

        return Optional.empty();
    }

    private Optional<ColonyPos> nearestOnTheNetwork(ColonyPos front) {
        return network.entrySet().stream()
                .min(Comparator.comparingInt((Map.Entry<Long, Integer> e) -> Math.abs(ColonyRoads.xOf(e.getKey()) - front.x())
                        + Math.abs(ColonyRoads.zOf(e.getKey()) - front.z())).thenComparingLong(Map.Entry::getKey))
                .map(e -> new ColonyPos(ColonyRoads.xOf(e.getKey()), e.getValue(), ColonyRoads.zOf(e.getKey())));
    }

    /**
     * Uma ligação: a guardada, se nenhum quadrado sujo a cruza, ou uma nova pelo A*; diz se ligou. A guardada que se repete
     * conta mais uma montagem igual e trava na terceira; a que falha fica guardada com o motivo e só volta a ser traçada
     * com um quadrado sujo dentro da busca; a que não tem vez nem traçado guardado entra na fila (Regra 388).
     *
     * @param boxes as caixas da busca, da mais estreita para a mais larga: a primeira que passa vale
     * @param front a coluna da entrada que espera esta ligação, ou -1 no braço
     */
    private boolean link(ColonyPos from, ColonyPos to, List<StreetRouter.Box> boxes, long front) {
        long a = ColonyRoads.column(from.x(), from.z());
        long b = ColonyRoads.column(to.x(), to.z());
        List<Long> pair = pairOf(a, b);

        considered.add(pair);

        RoadLink stored = routes.byPair.get(pair);
        boolean stale = stored == null || (stored.state() == RoadEdgeState.FAILED
                ? RoadRegions.intersectsSearch(dirty, StreetRouter.Box.around(from, to, SEARCH_MARGIN)) || armFailures.contains(front)
                : stored.columns().stream().anyMatch(at -> dirty.contains(RoadRegions.regionOf(at.x(), at.z()))));
        RoadLink link;

        if (stale && routes.takeRoute()) {
            String[] why = {""};
            Optional<List<ColonyPos>> traced = Optional.empty();

            for (int i = 0; i < boxes.size() && traced.isEmpty(); i++) {
                traced = StreetRouter.route(from, to, physical, terrain, network, boxes.get(i), why, false, front == -1);
            }

            // A saída pela caixa da construção só quando nenhuma busca achou o caminho que já existe (Regra 223).
            for (int i = 0; i < boxes.size() && traced.isEmpty() && terrain.insideABuilding(from.x(), from.z()); i++) {
                traced = StreetRouter.route(from, to, physical, terrain, network, boxes.get(i), why, true, front == -1);
            }

            // A entrada atrás de um rio dá a volta, longe da reta (Regra 508).
            if (traced.isEmpty() && front != -1 && routes.takeWideSearch(pair)) {
                traced = StreetRouter.wide(from, to, physical, terrain, network, why);
            }

            link = traced.map(path -> stored != null && path.equals(stored.columns()) ? stored.reused() : RoadLink.planned(path))
                    .orElseGet(() -> RoadLink.failed(why[0]));
            routes.traced(pair, stored, link);

            // O braço só busca no corredor: a falha dele até uma entrada deixa o ramal dela tentar com a busca larga.
            if (traced.isEmpty() && front == -1) {
                java.util.stream.LongStream.of(a, b).filter(frontColumns::contains).forEach(armFailures::add);
            }
        } else if (stored == null) {
            routes.queued++;

            if (front == -1) {
                return false;
            }
            queuedFronts.add(front);

            // A entrada que existe não perde a ligação: sem vez para o ramal novo, fica o guardado (Regra 453, ADR-078).
            return keptLinkOf(front).map(kept -> {
                considered.add(kept.getKey());
                kept.getValue().columns().forEach(at -> network.putIfAbsent(ColonyRoads.column(at.x(), at.z()), at.y()));
                return true;
            }).orElse(false);
        } else {
            // Sem vez, a guardada fica como está até a próxima montagem; sem sujo, conta mais uma igual.
            link = stale ? stored : stored.reused();
        }

        routes.byPair.put(pair, link);

        if (link.state() == RoadEdgeState.FAILED) {
            return false;
        }

        link.columns().forEach(at -> network.putIfAbsent(ColonyRoads.column(at.x(), at.z()), at.y()));

        return true;
    }

    private static List<Long> pairOf(long a, long b) {
        return List.of(Math.min(a, b), Math.max(a, b));
    }

    /** O ramal guardado desta entrada que ainda passa: traçado, com a entrada numa ponta e sem coluna fechada (Regra 453). */
    private Optional<Map.Entry<List<Long>, RoadLink>> keptLinkOf(long front) {
        return routes.byPair.entrySet().stream()
                .filter(entry -> entry.getKey().contains(front) && entry.getValue().state() != RoadEdgeState.FAILED)
                .filter(entry -> entry.getValue().columns().stream().noneMatch(at -> terrain.blocked(at.x(), at.z())))
                .min(Comparator.comparing((Map.Entry<List<Long>, RoadLink> entry) -> entry.getKey().get(0))
                        .thenComparing(entry -> entry.getKey().get(1)));
    }

    /** As entradas da mais perto do centro para a mais longe; no empate, pela coluna. */
    static List<ColonyPos> nearestFirst(ColonyPos hub, Collection<ColonyPos> fronts) {
        List<ColonyPos> ordered = new ArrayList<>(fronts);

        ordered.sort(Comparator.comparingLong((ColonyPos at) -> squared(at, hub))
                .thenComparingLong(at -> ColonyRoads.column(at.x(), at.z())));

        return ordered;
    }

    static long squared(ColonyPos a, ColonyPos b) {
        long dx = (long) a.x() - b.x();
        long dz = (long) a.z() - b.z();

        return dx * dx + dz * dz;
    }
}
