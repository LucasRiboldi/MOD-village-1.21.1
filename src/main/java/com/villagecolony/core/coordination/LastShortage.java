package com.villagecolony.core.coordination;

import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.type.ServerMemory;

import java.util.Map;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * O que faltava a cada colônia no último ciclo — F-2, 2026-10-02.
 *
 * <p>O ciclo da colônia (a cada 30 s) mede a falta e abre os pedidos. Quem
 * concluía um pedido no meio do intervalo ficava parado até o ciclo seguinte
 * abrir o próximo, mesmo com a falta igual. Guardar a falta medida deixa quem
 * conclui abrir o pedido seguinte na hora; o ciclo seguinte continua sendo
 * quem cancela o que perdeu o motivo ({@code ColonyCycle.cancelSatisfied}).
 *
 * <p>Com a falta fica a meta que a pediu: a oficina compara o baú com ela antes de repetir um pedido (Regra 706).
 */
public final class LastShortage {

    static {
        ServerMemory.register(LastShortage.class, LastShortage::clearAll);
    }

    private static final Map<UUID, Map<ResourceType, Integer>> GOALS = new ConcurrentHashMap<>();

    private LastShortage() {
    }

    /** A meta de cada recurso que o ciclo achou em falta. */
    public static void measured(UUID colonyId, Map<ResourceType, Integer> goals) {
        GOALS.put(colonyId, Map.copyOf(goals));
    }

    /** Se este recurso faltava no último ciclo da colônia. */
    public static boolean stillMissing(UUID colonyId, ResourceType resource) {
        return goalOf(colonyId, resource).isPresent();
    }

    /** Quanto a vila quer ter deste recurso; vazio se ele não faltava no último ciclo. */
    public static OptionalInt goalOf(UUID colonyId, ResourceType resource) {
        Integer goal = GOALS.getOrDefault(colonyId, Map.of()).get(resource);

        return goal == null ? OptionalInt.empty() : OptionalInt.of(goal);
    }

    public static void clearAll() {
        GOALS.clear();
    }
}
