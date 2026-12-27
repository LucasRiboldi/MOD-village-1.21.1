package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.task.model.Task;
import net.minecraft.server.world.ServerWorld;

import java.util.UUID;

/**
 * Nenhuma ovelha com lã no raio — playtest de 2026-10-03.
 *
 * <p>O pastor segurou a tarefa de lã por meia hora — 0% de trabalho, 58% de
 * espera — sem tosquiar e sem uma linha no log: {@code ShepherdWork.findSheep}
 * voltava calado e a tarefa nunca era solta. Agora um ciclo inteiro sem
 * ovelha é uma busca vazia: a tarefa volta à fila com o castigo do
 * {@link EmptySweeps}, e o rebanho em falta cresce. A lã não aparece no baú: ela
 * só vem da ovelha (Regra 769).
 */
final class EmptyFlock {

    /** Quanto tempo sem ovelha com lã conta como uma busca vazia: um ciclo da colônia. */
    static final int SEARCH = 600;

    private EmptyFlock() {
    }

    /** Fecha a busca vazia: conta e solta a tarefa. */
    static void endSearch(ServerWorld world, Task task, UUID workerId, int radius) {
        // Antes de esperar, o rebanho em déficit cresce — E7.
        ShepherdFlock.breedForWool(world, task.colonyId());

        EmptySweeps.foundNothing(task.colonyId(), task.targetResource(), world.getTime());

        VillageColonyMod.LOGGER.info("Shepherd {} found no sheep with wool within {} blocks for {} ticks — task back to the queue",
                workerId, radius, SEARCH);
        task.release("no sheep with wool within the radius");
    }
}
