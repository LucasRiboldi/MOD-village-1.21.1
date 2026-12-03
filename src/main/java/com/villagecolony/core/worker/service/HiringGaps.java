package com.villagecolony.core.worker.service;

import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;

import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Os ofícios da primeira leva que a colônia ainda não tem — Regra 396. O {@link HiringLog} só fala quando há
 * candidato; quando não sobra ninguém para contratar (todos empregados, ou só nitwits), a falta ficava muda. A linha
 * {@code VC_HIRING} sai quando o conjunto que falta muda, e não a cada passagem.
 */
public final class HiringGaps {

    private static final Map<UUID, Set<ProfessionType>> LAST = new HashMap<>();

    static {
        ServerMemory.register(HiringGaps.class, LAST::clear);
    }

    private HiringGaps() {
    }

    /** Os ofícios de {@code order} que nenhum trabalhador tem, na ordem dela. */
    public static List<ProfessionType> missing(Collection<Worker> workers, List<ProfessionType> order) {
        Objects.requireNonNull(workers, "workers");
        Set<ProfessionType> held = EnumSet.noneOf(ProfessionType.class);
        workers.forEach(worker -> worker.profession().ifPresent(held::add));

        return order.stream().filter(type -> !held.contains(type)).toList();
    }

    /** O ofício de cada trabalhador agora, para comparar depois da contratação (Regra 401). */
    public static Map<UUID, Optional<ProfessionType>> snapshot(Collection<Worker> workers) {
        Map<UUID, Optional<ProfessionType>> now = new HashMap<>();
        workers.forEach(worker -> now.put(worker.villagerId(), worker.profession()));

        return now;
    }

    /** Quem passou a ter ofício desde {@code before}, e qual — Regra 401. */
    public static Map<UUID, ProfessionType> hired(Map<UUID, Optional<ProfessionType>> before, Collection<Worker> after) {
        Map<UUID, ProfessionType> hired = new java.util.LinkedHashMap<>();

        for (Worker worker : after) {
            Optional<ProfessionType> now = worker.profession();

            if (now.isPresent() && !before.getOrDefault(worker.villagerId(), Optional.empty()).equals(now)) {
                hired.put(worker.villagerId(), now.get());
            }
        }

        return hired;
    }

    /** Se o que falta nesta colônia mudou desde a última vez; guarda o de agora. */
    public static boolean changed(UUID colonyId, List<ProfessionType> missing) {
        Set<ProfessionType> now = missing.isEmpty() ? EnumSet.noneOf(ProfessionType.class) : EnumSet.copyOf(missing);
        Set<ProfessionType> before = LAST.put(colonyId, now);

        return before == null ? !now.isEmpty() : !before.equals(now);
    }
}
