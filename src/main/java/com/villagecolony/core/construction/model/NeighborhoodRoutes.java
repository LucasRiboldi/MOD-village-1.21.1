package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * As ligações do grafo planejado, por par de nós (colunas empacotadas, a menor primeiro), com o traçado e o estado de cada
 * uma — ADR-065 §6 e §8: ficam no save, e reabrir o mundo não muda o grafo. Também a última ponta de cada lado (Regra 320)
 * e quantas ligações ficaram na fila na última montagem.
 */
public final class NeighborhoodRoutes {

    final Map<List<Long>, RoadLink> byPair = new HashMap<>();

    /** Por lado, o caminho mais distante da última vez e o dia em que a ponta andou (Regra 320). */
    final Map<Integer, ColonyPos> lastEdge = new HashMap<>();

    final Map<Integer, Long> lastDay = new HashMap<>();

    /** Quantas ligações esperaram a vez na última montagem (ADR-065: fila não é falha). */
    int queued;

    /** O dia em que cada ligação usou a busca larga: ela abre muito mais colunas, e vale uma vez por dia. */
    private final Map<List<Long>, Long> wideDay = new HashMap<>();

    long today;

    /** Se a ligação desta entrada ainda pode usar a busca larga hoje; a pergunta já gasta a vez. */
    boolean takeWideSearch(List<Long> pair) {
        Long before = wideDay.put(pair, today);

        return before == null || before != today;
    }

    /** Até quantos blocos a altura guardada de uma coluna acompanha o chão que mudou embaixo dela (Regra 494). */
    static final int RELEVEL_REACH = 4;

    /**
     * Cada ligação guardada acompanha o chão de hoje — Regra 494 (jogo da 0.4.244: 124 das 1.585 colunas da linha estavam
     * numa altura que o nivelamento já tinha mudado, e o grafo subia e descia no ar). O traçado fica; só a altura muda, e só
     * se a linha continuar andável, um bloco por passo.
     */
    void relevel(Map<Long, Integer> physical, PathTerrain terrain) {
        byPair.replaceAll((pair, link) -> link.relevelled(at -> {
            Integer path = physical.get(ColonyRoads.column(at.x(), at.z()));
            int ground = path != null ? path : terrain.groundY(at.x(), at.z(), at.y()).orElse(at.y());

            return Math.abs(ground - at.y()) <= RELEVEL_REACH ? new ColonyPos(at.x(), ground, at.z()) : at;
        }));
    }

    /** Quantas ligações estão guardadas, com as que falharam. */
    public int size() {
        return byPair.size();
    }

    /** As ligações, só para ler e gravar. */
    public Map<List<Long>, RoadLink> links() {
        return Collections.unmodifiableMap(byPair);
    }

    /** Por lado, o último caminho mais distante. */
    public Map<Integer, ColonyPos> tipEdges() {
        return Collections.unmodifiableMap(lastEdge);
    }

    /** Por lado, o dia em que a ponta andou. */
    public Map<Integer, Long> tipDays() {
        return Collections.unmodifiableMap(lastDay);
    }

    /** Quantas ligações esperaram a vez na última montagem. */
    public int queued() {
        return queued;
    }

    /** As ligações lidas do save. */
    public static NeighborhoodRoutes restore(Map<List<Long>, RoadLink> links, Map<Integer, ColonyPos> tipEdges,
                                             Map<Integer, Long> tipDays) {
        NeighborhoodRoutes routes = new NeighborhoodRoutes();

        routes.byPair.putAll(links);
        routes.lastEdge.putAll(tipEdges);
        routes.lastDay.putAll(tipDays);

        return routes;
    }

    /** O mesmo conteúdo guardado: ligações e pontas (a fila não conta, porque não vai para o save). */
    public boolean sameAs(NeighborhoodRoutes other) {
        return other != null && byPair.equals(other.byPair) && lastEdge.equals(other.lastEdge) && lastDay.equals(other.lastDay);
    }
}
