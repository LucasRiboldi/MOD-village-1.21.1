package com.villagecolony.core.coordination;

import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.task.service.TaskService;
import com.villagecolony.core.type.ResourceType;

import java.util.List;
import java.util.UUID;

/**
 * O pedido de pedra da obra passa à frente do que o Mineiro já segura (Regra 821). A prioridade sozinha só vale na hora de
 * distribuir: um pedido de 16 ferros dura até três dias, e o arenito da obra esperava na fila por todos eles.
 */
final class OrderYield {

    private OrderYield() {
    }

    /**
     * Um Mineiro por ciclo larga o ferro quando a obra espera arenito e nenhum outro o está buscando. O ferro volta à
     * fila, e o que ele já entregou continua contando para o próximo.
     *
     * @param sandstoneHands quantos Mineiros a falta da obra pede
     */
    static void ironToSandstone(UUID colonyId, int sandstoneHands, TaskService tasks) {
        List<Task> mining = tasks.ofColony(colonyId).stream()
                .filter(task -> task.type() == TaskType.COLLECT_STONE).toList();
        long fetching = mining.stream()
                .filter(task -> task.targetResource() == ResourceType.SANDSTONE && task.isHeld()).count();
        boolean waiting = mining.stream()
                .anyMatch(task -> task.targetResource() == ResourceType.SANDSTONE && task.isOpen() && !task.isHeld());

        if (!waiting || fetching >= sandstoneHands) {
            return;
        }

        mining.stream()
                .filter(task -> task.targetResource() == ResourceType.RAW_IRON && task.isHeld())
                .findFirst()
                .ifPresent(task -> task.release("the open build waits for sandstone"));
    }

    /** O pedido de pedra parado na fila com menos da metade do que falta agora sai dela, e o ciclo abre outro do tamanho certo. */
    static void dropOutgrown(UUID colonyId, ResourceType resource, int share, TaskService tasks) {
        for (Task task : tasks.availableFor(colonyId)) {
            if (task.type() == TaskType.COLLECT_STONE && task.targetResource() == resource && task.amount() * 2 <= share) {
                task.cancel();
            }
        }
    }
}
