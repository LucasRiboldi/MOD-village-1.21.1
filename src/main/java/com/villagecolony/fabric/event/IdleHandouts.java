package com.villagecolony.fabric.event;

import com.villagecolony.core.colony.service.VillageDetector;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskState;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * O que a entrega entre ciclos já deu a quem — E49, 2026-09-30.
 *
 * <p><b>O defeito.</b> Quem solta a tarefa sem fazê-la (o fundidor sem
 * areia, o artesão sem ingrediente) fica ocioso com a tarefa aberta. A
 * entrega de {@link IdleHands}, uma vez por segundo, dava a mesma tarefa ao
 * mesmo aldeão, e ele a soltava de novo: no playtest de 30-09 foram 6.324
 * paradas de seis fundidores em 18 minutos. Antes do F10 essa volta era a do
 * ciclo, a cada 30 s — e é essa cadência que este registro devolve.
 *
 * <p><b>Só o par se lembra.</b> A mesma tarefa vai a outro aldeão livre na
 * hora, que é para isso que o F10 existe; e quem soltou recebe outro pedido do
 * ofício, se houver um diferente (Regra 484). Não é descanso nem castigo — não passa pelo
 * {@code Worker.rest}, que conta desistência e tira o ofício.
 */
final class IdleHandouts {

    /** Quanto o par espera: um ciclo da colônia. */
    static final long WINDOW_TICKS = VillageDetector.CYCLE_TICKS;

    private record Handout(Task task, long tick) {
    }

    /** As entregas de cada trabalhador no último ciclo. */
    private final Map<UUID, Map<UUID, Handout>> last = new HashMap<>();

    /**
     * Se a entrega entre ciclos pode dar esta tarefa a este trabalhador agora. Nem a que ele soltou, nem outra igual a
     * ela: a fila passa do pedido travado para o de trás (Regra 484), e dois pedidos iguais virariam a mesma volta.
     */
    boolean mayHand(UUID workerId, Task task, long now) {
        return last.getOrDefault(workerId, Map.of()).values().stream()
                .filter(handout -> isRecent(handout, now))
                .noneMatch(handout -> handout.task().id().equals(task.id())
                        || (handout.task().state() == TaskState.AVAILABLE
                                && handout.task().type() == task.type()
                                && handout.task().targetResource() == task.targetResource()));
    }

    /** A entrega entre ciclos deu esta tarefa a este trabalhador. */
    void handed(UUID workerId, Task task, long now) {
        last.computeIfAbsent(workerId, ignored -> new HashMap<>()).put(task.id(), new Handout(task, now));
    }

    /** Esquece as entregas de mais de um ciclo: o registro fica do tamanho da vila. */
    void forgetExpired(long now) {
        last.values().forEach(handouts -> handouts.values().removeIf(handout -> !isRecent(handout, now)));
        last.values().removeIf(Map::isEmpty);
    }

    int size() {
        return last.values().stream().mapToInt(Map::size).sum();
    }

    void clear() {
        last.clear();
    }

    // Relógio que voltou (/time set) não prende o par: conta como antiga.
    private static boolean isRecent(Handout handout, long now) {
        long elapsed = now - handout.tick();

        return elapsed >= 0 && elapsed < WINDOW_TICKS;
    }
}
