package com.villagecolony.client;

import com.villagecolony.fabric.overlay.OverlaySnapshotPayload;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Cache exclusivamente cliente; é substituído atomically quando chega um snapshot do servidor. */
public final class ClientOverlayState {

    private static volatile Map<UUID, String> professions = Map.of();
    private static volatile Map<UUID, String> states = Map.of();
    private static volatile Map<UUID, String> reasons = Map.of();
    private static volatile Map<UUID, OverlaySnapshotPayload.ConstructionEntry> constructions = Map.of();

    private ClientOverlayState() {
    }

    public static void replace(OverlaySnapshotPayload payload) {
        Map<UUID, String> next = new ConcurrentHashMap<>();
        payload.workers().forEach(worker -> next.put(worker.id(), worker.profession()));
        professions = Map.copyOf(next);
        Map<UUID, String> nextStates = new ConcurrentHashMap<>();
        Map<UUID, String> nextReasons = new ConcurrentHashMap<>();
        payload.workers().forEach(worker -> {
            nextStates.put(worker.id(), worker.state());
            nextReasons.put(worker.id(), worker.reason());
        });
        states = Map.copyOf(nextStates);
        reasons = Map.copyOf(nextReasons);
        Map<UUID, OverlaySnapshotPayload.ConstructionEntry> nextConstructions = new ConcurrentHashMap<>();
        payload.constructions().forEach(construction -> nextConstructions.put(construction.id(), construction));
        constructions = Map.copyOf(nextConstructions);
    }

    public static String professionOf(UUID id) {
        return professions.get(id);
    }

    /** O estado do aldeão na última amostra do servidor ({@code ShownState}, Regra 463), ou vazio. */
    public static String stateOf(UUID id) {
        return states.getOrDefault(id, "");
    }

    /** O motivo curto do estado, em código ({@code wait:minecraft:oak_planks}), ou vazio. */
    public static String reasonOf(UUID id) {
        return reasons.getOrDefault(id, "");
    }

    /**
     * Se o painel da profissão desenha o nome deste aldeão — e então a
     * plaquinha Vanilla sobre a cabeça dele não é desenhada. O texto do
     * painel é sempre visível desde a P0.7 (09-10), que tirou a opção de
     * escondê-lo.
     */
    public static boolean drawsNameOf(UUID id) {
        return professions.containsKey(id);
    }

    public static Iterable<OverlaySnapshotPayload.ConstructionEntry> constructions() {
        return constructions.values();
    }

    public static void clear() {
        professions = Map.of();
        states = Map.of();
        reasons = Map.of();
        constructions = Map.of();
    }
}
