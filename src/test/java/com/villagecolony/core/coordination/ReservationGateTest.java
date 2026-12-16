package com.villagecolony.core.coordination;

import com.villagecolony.core.task.model.TaskType;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Quais tarefas têm trava antes da reserva — ADR-035 §4. A decisão é pura; a
 * camada Fabric só responde, lendo o mundo, a trava que este enum aponta.
 */
class ReservationGateTest {

    private static final Set<TaskType> SWEPT =
            EnumSet.of(TaskType.COLLECT_SURFACE_RESOURCE, TaskType.COLLECT_SOIL);

    private static final Set<TaskType> WORKSHOPS = EnumSet.of(
            TaskType.CRAFT_WOOD_MATERIAL, TaskType.CRAFT_STONE_MATERIAL, TaskType.CRAFT_METAL_MATERIAL);

    @Test
    void woolWaitsForASheepWithWool() {
        assertEquals(ReservationGate.WOOL_ON_A_SHEEP, ReservationGate.of(TaskType.COLLECT_WOOL));
    }

    @Test
    void surfaceAndSoilWaitForAnEmptySweepToCoolDown() {
        for (TaskType type : SWEPT) {
            assertEquals(ReservationGate.EMPTY_SWEEP, ReservationGate.of(type), type.name());
        }
    }

    @Test
    void buildingWaitsForAPlaceToStandAtTheNextBlock() {
        assertEquals(ReservationGate.BUILD_SITE, ReservationGate.of(TaskType.BUILD));
    }

    @Test
    void smeltingWaitsForTheRawInAChest() {
        assertEquals(ReservationGate.SMELT_INPUT, ReservationGate.of(TaskType.SMELT_MATERIAL));
    }

    /** Regra 484: a oficina só recebe o pedido com o material nos baús. */
    @Test
    void theWorkshopWaitsForTheMaterialInAChest() {
        for (TaskType type : WORKSHOPS) {
            assertEquals(ReservationGate.CRAFT_INPUT, ReservationGate.of(type), type.name());
        }
    }

    @Test
    void everyOtherTaskHasNoGate() {
        for (TaskType type : TaskType.values()) {
            if (type != TaskType.BUILD && type != TaskType.SMELT_MATERIAL && type != TaskType.COLLECT_WOOL
                    && !SWEPT.contains(type) && !WORKSHOPS.contains(type)) {
                assertEquals(ReservationGate.NONE, ReservationGate.of(type), type.name());
            }
        }
    }
}
