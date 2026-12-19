package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.PathStep;
import com.villagecolony.core.type.Side;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.integration.RoadRegionEvents;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PathPavingTest {

    private static PathStep step(int x, int z) {
        return new PathStep(x, 64, z, Side.NORTH, 0, 0);
    }

    @Test
    void onlyTheGroundskeeperPaves() {
        assertEquals(List.of(Optional.of(ProfessionType.GROUNDSKEEPER)), PathPaving.PAVERS, "Regra 330");
    }

    /** Regra 546: o trecho inalcançável vem inteiro depois do passo tentado, para sair de uma vez. */
    @Test
    void theUnreachableStretchIsGathered() {
        PathStep tried = step(100, 0);
        PathLinks.Plan plan = new PathLinks.Plan(List.of(tried, step(0, 0), step(103, 2),
                step(1, 0), step(108, 0)));

        plan.gather(tried, PathPaving.STRETCH);

        assertEquals(List.of(100, 103, 108, 0, 1), plan.steps.stream().map(PathStep::x).toList());
    }

    @Test
    void theStretchSetAsideComesBackTheNextDay() {
        UUID colony = UUID.randomUUID();

        RoadRegionEvents.asideUntil(colony, step(5, 7), 1_000);
        RoadRegionEvents.expire(colony, 999);
        assertEquals(1, RoadRegionEvents.refusedColumns(colony).size(), "o trecho voltou antes da hora");
        RoadRegionEvents.expire(colony, 1_000);
        assertEquals(0, RoadRegionEvents.refusedColumns(colony).size(), "Regra 546: o trecho não voltou no dia seguinte");
    }
}
