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

    /** Se o que falta nesta colônia mudou desde a última vez; guarda o de agora. */
    public static boolean changed(UUID colonyId, List<ProfessionType> missing) {
        Set<ProfessionType> now = missing.isEmpty() ? EnumSet.noneOf(ProfessionType.class) : EnumSet.copyOf(missing);
        Set<ProfessionType> before = LAST.put(colonyId, now);

        return before == null ? !now.isEmpty() : !before.equals(now);
    }
}
