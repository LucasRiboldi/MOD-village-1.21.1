package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.registry.Registries;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * O estado que o jogador vê sobre a cabeça do aldeão — Regra 463: o estado do {@link WorkTime} na última amostra
 * (ou {@code SLEEP}/{@code OFF} fora do expediente) e o motivo curto, em código que o cliente traduz:
 * {@code wait:<item>}, {@code blocked_for:<item>}, {@code help}, {@code blocked}, {@code idle}, {@code stranded}.
 */
public final class ShownState {

    static {
        ServerMemory.register(ShownState.class, ShownState::clearAll);
    }

    private static final Map<UUID, String> STATES = new HashMap<>();

    private static final Map<UUID, String> REASONS = new HashMap<>();

    private ShownState() {
    }

    static void record(UUID id, String state, String reason) {
        STATES.put(id, state);
        REASONS.put(id, reason);
    }

    /** O estado da última amostra; {@code OFF} para quem ainda não foi amostrado. */
    public static String stateOf(UUID id) {
        return STATES.getOrDefault(id, "OFF");
    }

    /** O motivo da última amostra, ou vazio. */
    public static String reasonOf(UUID id) {
        return REASONS.getOrDefault(id, "");
    }

    /** O motivo deste aldeão agora: o item do pedido que ele segura, quando espera ou está bloqueado. */
    static String reasonFor(Worker worker, WorkTime.State state) {
        List<Task> held = VillageColonyMod.TASKS.assignedTo(worker.villagerId());

        return reasonCode(state, held.isEmpty() ? Optional.empty() : Optional.of(itemOf(held.get(0))));
    }

    /** O código do motivo, puro: {@code held} é o item do pedido que ele segura. */
    static String reasonCode(WorkTime.State state, Optional<String> held) {
        return switch (state) {
            case WAIT -> held.map(item -> "wait:" + item).orElse("help");
            case BLOCKED -> held.map(item -> "blocked_for:" + item).orElse("blocked");
            case IDLE -> "idle";
            case STRANDED -> "stranded";
            case WORK, WALK -> "";
        };
    }

    private static String itemOf(Task task) {
        return MinecraftTypeAdapter.toItem(task.targetResource())
                .map(item -> Registries.ITEM.getId(item).toString())
                .orElse(task.targetResource().name().toLowerCase(Locale.ROOT));
    }

    static void clearAll() {
        STATES.clear();
        REASONS.clear();
    }
}
