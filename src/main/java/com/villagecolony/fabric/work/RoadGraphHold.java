package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.core.construction.model.RoadGraph;
import com.villagecolony.core.construction.model.RoadLines;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.integration.SnapshotHistory;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * O grafo novo só troca o guardado quando nenhuma entrada que existe perde a ligação por falta de vez (Regra 453, ADR-078):
 * a montagem que ficou no meio da fila não é gravada, nem calçada, nem usada pela sobra, pelos lotes ou pelas pontas; o
 * grafo guardado segue valendo até a montagem inteira. A entrada que falhou de verdade (sem passagem, com o motivo em
 * {@code loose}) não segura o grafo: segurar por ela o congelaria.
 */
final class RoadGraphHold {

    private RoadGraphHold() {
    }

    /** Se a montagem fica de fora desta vez; diz no log quantas entradas ela perderia. */
    static boolean holds(UUID colonyId, Optional<RoadGraph> stored, RoadLines.Result result, Set<ColonyPos> fronts) {
        if (stored.isEmpty() || result.graph().isEmpty()) {
            return false;
        }

        List<ColonyPos> lost = lostDoors(stored.get(), result.graph().get(), fronts).stream()
                .filter(front -> !failed(result, front))
                .toList();

        if (lost.isEmpty()) {
            return false;
        }
        SnapshotHistory.info(colonyId, "VC_ROAD_GRAPH_HELD colony={} lost={} first={},{} queued={} rule=453",
                colonyId.toString().substring(0, 8), lost.size(), lost.getFirst().x(), lost.getFirst().z(),
                RoadGraphBuilds.lastQueued(colonyId));

        return true;
    }

    /** As entradas de agora ligadas no grafo guardado e soltas no novo. */
    static List<ColonyPos> lostDoors(RoadGraph stored, RoadGraph next, Set<ColonyPos> fronts) {
        Set<Long> before = linked(stored);
        Set<Long> after = linked(next);

        return fronts.stream()
                .filter(front -> {
                    long column = ColonyRoads.column(front.x(), front.z());
                    return before.contains(column) && !after.contains(column);
                })
                .sorted(java.util.Comparator.comparingInt(ColonyPos::x).thenComparingInt(ColonyPos::z))
                .toList();
    }

    /** Se a entrada saiu da montagem com falha e motivo, e não por esperar a vez ({@code door@x,y,z:motivo}). */
    static boolean failed(RoadLines.Result result, ColonyPos front) {
        String door = "door@" + front.x() + "," + front.y() + "," + front.z() + ":";
        return result.loose().stream().anyMatch(loose -> loose.startsWith(door));
    }

    private static Set<Long> linked(RoadGraph graph) {
        Set<Long> columns = new HashSet<>();

        graph.edges().forEach(edge -> edge.columns().forEach(at -> columns.add(ColonyRoads.column(at.x(), at.z()))));

        return columns;
    }
}
