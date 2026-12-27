package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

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

    /** Os lados do centro que ficaram sem rua na última montagem, com o motivo (Regra 664). */
    final Map<Integer, String> closedSides = new java.util.TreeMap<>();

    /** Os lados (0 leste, 1 oeste, 2 sul, 3 norte) que ficaram sem rua na última montagem, com o motivo (Regra 664). */
    public Map<Integer, String> closedSides() {
        return Collections.unmodifiableMap(closedSides);
    }

    /** Quantas ligações esperaram a vez na última montagem (ADR-065: fila não é falha). */
    int queued;

    /** O dia em que cada ligação usou a busca larga: ela abre muito mais colunas, e vale uma vez por dia. */
    private final Map<List<Long>, Long> wideDay = new HashMap<>();

    /** Regra 575: a observação do terreno que barrou a tentativa, refeita na primeira busca de cada sessão. */
    private final Map<List<Long>, Retry> failures = new HashMap<>();

    long today;

    /** Onde a rua nasceu na última montagem, quando o chão mais perto do centro era ilha (Regra 516); senão nulo. */
    @org.jspecify.annotations.Nullable ColonyPos movedHub;

    /** O teto da vez de traçar por montagem, quando a fila não anda (Regra 517). */
    static final int MAX_ROUTES_PER_BUILD = 48;

    /** Quantas ligações esta montagem pode traçar (Regra 517). */
    private int budget = NeighborhoodRoads.ROUTES_PER_BUILD;

    /** Quantas ligações a tentativa em curso já traçou. */
    private int routed;

    /**
     * A vez desta montagem — Regra 517: a montagem que deixou ligação na fila dobra a vez da seguinte, até
     * {@value #MAX_ROUTES_PER_BUILD}; sem fila, a vez volta a {@value NeighborhoodRoads#ROUTES_PER_BUILD}. Lê a fila da
     * montagem anterior, então vem antes de {@link #startAttempt}.
     */
    void planBudget() {
        budget = queued > 0 ? Math.min(budget * 2, MAX_ROUTES_PER_BUILD) : NeighborhoodRoads.ROUTES_PER_BUILD;
    }

    /** Começa uma montagem da malha: a fila e a vez gasta voltam a zero. */
    void startAttempt(long day) {
        queued = 0;
        routed = 0;
        outcomes.clear();
        closedSides.clear();
        settled.clear();
        armFailures.clear();
        today = day;
        pauseAt = Integer.MAX_VALUE;
        paused = false;
    }

    /** As ligações que esta montagem já resolveu, por par e por quem pediu: o pedaço seguinte as usa como estão (Regra 772). */
    private final Map<List<Long>, RoadLink> settled = new HashMap<>();

    /** As entradas em que um braço desta montagem falhou: o ramal delas traça de novo com a busca larga. */
    final Set<Long> armFailures = new java.util.HashSet<>();

    /** Com quantas ligações traçadas o pedaço em curso para. */
    private int pauseAt = Integer.MAX_VALUE;

    private boolean paused;

    /** Mais um pedaço da mesma montagem: a malha é refeita do começo, e só até {@code links} ligações são traçadas agora. */
    void resume(int links) {
        queued = 0;
        closedSides.clear();
        pauseAt = links >= Integer.MAX_VALUE - routed ? Integer.MAX_VALUE : routed + links;
        paused = false;
    }

    /** Se o pedaço parou à espera do próximo tique; a malha dele está incompleta e não vale. */
    boolean paused() {
        return paused;
    }

    /** A ligação a traçar agora passa do pedaço, e a montagem ainda tem vez: o pedaço para aqui. */
    boolean mustPause() {
        paused |= routed < budget && routed >= pauseAt;

        return paused;
    }

    /** O que esta montagem já decidiu para esta ligação, ou nulo; {@code front} é quem pediu, -1 no braço. */
    @Nullable RoadLink settledFor(List<Long> pair, long front) {
        return settled.get(List.of(pair.get(0), pair.get(1), front));
    }

    /** Esta montagem resolveu a ligação: os pedaços seguintes não a traçam nem a contam de novo. */
    void settle(List<Long> pair, long front, RoadLink link) {
        settled.put(List.of(pair.get(0), pair.get(1), front), link);
    }

    /** Se ainda há vez para traçar uma ligação nesta tentativa; a pergunta gasta a vez. */
    boolean takeRoute() {
        if (routed >= budget) {
            return false;
        }
        routed++;

        return true;
    }

    /** Quantas vezes cada ligação foi traçada desde que o mundo abriu, para achar a que se repete (Regra 571). */
    private final Map<List<Long>, Integer> timesTraced = new HashMap<>();

    /** O que os traçados da tentativa em curso deram: novo, igual ao guardado, outro traçado ou falha. */
    private final Map<Trace, Integer> outcomes = new java.util.EnumMap<>(Trace.class);

    /** O resultado de um traçado, comparado com a ligação guardada. */
    public enum Trace { NEW, SAME, CHANGED, FAILED }

    /** Anota o traçado que a ligação acabou de ganhar; {@code stored} é a guardada antes dele, ou nulo. */
    void traced(List<Long> pair, @org.jspecify.annotations.Nullable RoadLink stored, RoadLink link) {
        timesTraced.merge(pair, 1, Integer::sum);
        outcomes.merge(link.state() == RoadEdgeState.FAILED ? Trace.FAILED : stored == null ? Trace.NEW
                : link.columns().equals(stored.columns()) ? Trace.SAME : Trace.CHANGED, 1, Integer::sum);
    }

    /** Quantos traçados da última tentativa deram este resultado. */
    public int outcome(Trace trace) {
        return outcomes.getOrDefault(trace, 0);
    }

    /** As {@code limit} ligações mais traçadas desde que o mundo abriu, só as que se repetiram, da maior conta para a menor. */
    public List<Map.Entry<List<Long>, Integer>> mostTraced(int limit) {
        return timesTraced.entrySet().stream().filter(entry -> entry.getValue() > 1)
                .sorted(java.util.Comparator.comparingInt((Map.Entry<List<Long>, Integer> entry) -> -entry.getValue())
                        .thenComparing(entry -> entry.getKey().toString()))
                .limit(limit).map(entry -> Map.entry(entry.getKey(), entry.getValue())).toList();
    }

    /** A vez da última montagem (Regra 517). */
    public int budget() {
        return budget;
    }

    /** Onde a rua nasceu fora da ilha do centro na última montagem, ou vazio (Regra 516). */
    public Optional<ColonyPos> movedHub() {
        return Optional.ofNullable(movedHub);
    }

    /** Quantas ligações a última tentativa traçou. */
    public int routed() {
        return routed;
    }

    /** Se a ligação desta entrada ainda pode usar a busca larga hoje; a pergunta já gasta a vez. */
    boolean takeWideSearch(List<Long> pair) {
        Long before = wideDay.put(pair, today);

        return before == null || before != today;
    }

    /** Ao liberar a busca, mantém a vez pendente se o orçamento desta montagem acabar (Regra 575). */
    boolean retryFailure(List<Long> pair, Set<Long> dirty, PathTerrain terrain) {
        Retry retry = failures.get(pair);

        if (retry == null || retry.day() != today || (retry.column() != null && retry.column().changed(dirty, terrain))) {
            failures.remove(pair);
            return true;
        }

        return false;
    }

    void rememberFailure(List<Long> pair, RoadLink link, StreetDeadEnd stop) {
        if (link.state() == RoadEdgeState.FAILED) {
            failures.put(pair, new Retry(today, stop.column()));
        } else {
            failures.remove(pair);
        }
    }

    /** Por que esta ligação não passou; {@code queued} quando ela ainda espera a vez (Regra 664). */
    String whyFailed(List<Long> pair) {
        RoadLink link = byPair.get(pair);

        return link == null || link.reason().isEmpty() ? "queued" : link.reason();
    }

    void retainConsidered(Set<List<Long>> considered) {
        byPair.keySet().retainAll(considered);
        failures.keySet().retainAll(considered);
    }

    private record Retry(long day, StreetDeadEnd.@Nullable Column column) {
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
