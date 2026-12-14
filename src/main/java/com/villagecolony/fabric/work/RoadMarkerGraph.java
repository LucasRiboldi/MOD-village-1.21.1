package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.core.construction.model.RoadGraph;
import com.villagecolony.core.construction.model.RoadGraph.Edge;
import com.villagecolony.core.construction.model.RoadGraph.Node;
import com.villagecolony.core.construction.model.RoadGraph.Role;
import com.villagecolony.core.type.ColonyPos;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Aplica ramais físicos ao grafo publicado, preservando as linhas planejadas (ADR-065 §11). */
final class RoadMarkerGraph {
    private final Map<ColonyPos, Node> nodes = new LinkedHashMap<>();
    private final List<Edge> edges;
    private final Set<ColonyPos> primary;
    private final Set<Long> occupied = new HashSet<>();

    RoadMarkerGraph(RoadGraph base, Set<ColonyPos> reachable) {
        primary = new HashSet<>(reachable);
        edges = new ArrayList<>(base.edges());
        for (Node node : base.nodes()) {
            nodes.put(node.position(), node);
            occupy(node.position());
        }
        for (Edge edge : edges) {
            edge.columns().forEach(this::occupy);
        }
    }

    boolean connected(ColonyPos at) {
        return primary.contains(at);
    }

    boolean occupied(ColonyPos at) {
        return occupied.contains(ColonyRoads.column(at.x(), at.z()));
    }

    /** A primeira posição é da rede e a última é o marcador. Uma posição só marca um piso que já é da rede. */
    void attach(List<ColonyPos> path) {
        ColonyPos start = path.getFirst();
        ColonyPos end = path.getLast();
        if (path.size() == 1) {
            anchor(end, Role.ENTRANCE);
            return;
        }
        anchor(start, Role.JUNCTION);
        markPending(end);
        edges.add(new Edge(start, end, path, RoadGraph.RoadClass.PRIMARY));
        primary.addAll(path);
        path.forEach(this::occupy);
    }

    void markPending(ColonyPos at) {
        if (!occupied(at)) {
            nodes.put(at, new Node(at, Set.of(Role.ENDPOINT, Role.ENTRANCE)));
            occupy(at);
        }
    }

    private void occupy(ColonyPos at) {
        occupied.add(ColonyRoads.column(at.x(), at.z()));
    }

    private void anchor(ColonyPos at, Role role) {
        Node node = nodes.get(at);
        Set<Role> roles = EnumSet.of(role);
        if (node == null) {
            split(at);
        } else {
            roles.addAll(node.roles());
            if (role == Role.JUNCTION) {
                int degree = edges.stream().mapToInt(edge -> (edge.from().equals(at) ? 1 : 0)
                        + (edge.to().equals(at) ? 1 : 0)).sum();
                roles.remove(Role.CYCLE_ANCHOR);
                if (degree < 2) {
                    roles.remove(Role.JUNCTION);
                }
                if (degree > 0) {
                    roles.remove(Role.ENDPOINT);
                } else {
                    roles.add(Role.ENDPOINT);
                }
            }
        }
        nodes.put(at, new Node(at, roles));
    }

    private void split(ColonyPos at) {
        for (int i = 0; i < edges.size(); i++) {
            Edge edge = edges.get(i);
            int index = edge.columns().indexOf(at);
            if (index > 0 && index < edge.columns().size() - 1) {
                edges.set(i, new Edge(edge.from(), at, edge.columns().subList(0, index + 1), edge.roadClass()));
                edges.add(new Edge(at, edge.to(), edge.columns().subList(index, edge.columns().size()), edge.roadClass()));
                return;
            }
        }
    }

    RoadGraph build() {
        return new RoadGraph(List.copyOf(nodes.values()), edges);
    }
}
