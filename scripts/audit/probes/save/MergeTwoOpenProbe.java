package com.villagecolony.audit.save;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.service.ColonyService;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.construction.model.ConstructionState;
import com.villagecolony.core.construction.service.BuildingRegistry;
import com.villagecolony.core.construction.service.ConstructionService;
import com.villagecolony.core.construction.service.MineRegistry;
import com.villagecolony.core.coordination.ColonyMerge;
import com.villagecolony.core.task.service.TaskService;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.worker.service.WorkerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Sonda VC-CONFLICT-0012 — ESPERA FALHAR (as duas).
 *
 * <p>Duas colônias, cada uma com uma obra aberta. {@code ConstructionService.register}
 * proíbe duas obras abertas na mesma colônia, mas {@code ColonyMerge.merge} move
 * as obras com {@code joinColony} sem checar: a sobrevivente fica com duas
 * abertas, e {@code openOf} só enxerga uma. A segunda sonda cobre a obra
 * <i>pendente</i> (esperando o mundo): o registro guarda uma por colônia, e a
 * da absorvida é descartada em silêncio quando a sobrevivente já tem uma.
 */
class MergeTwoOpenProbe {

    private ColonyService colonies;
    private WorkerService workers;
    private TaskService tasks;
    private ConstructionService constructions;
    private BuildingRegistry buildings;
    private MineRegistry mines;

    @BeforeEach
    void setUp() {
        colonies = new ColonyService();
        workers = new WorkerService();
        tasks = new TaskService();
        constructions = new ConstructionService();
        buildings = new BuildingRegistry();
        mines = new MineRegistry();
    }

    private Colony colonyWithBeds(int x, int beds) {
        Colony colony = colonies.createColony(new ColonyPos(x, 64, 0));
        colony.observe(new ColonyPos(x, 64, 0), beds, true);
        return colony;
    }

    private static ConstructionProject project(UUID colonyId, int x) {
        return ConstructionProject.plan(colonyId,
                Blueprint.of(ResourceId.vanilla("hut"),
                        List.of(new BlueprintBlock(new ColonyPos(0, 0, 0), ResourceId.vanilla("oak_planks")))),
                new ColonyPos(x, 64, 0));
    }

    private ColonyMerge.Result merge(Colony a, Colony b) {
        return ColonyMerge.merge(a, b, colonies, workers, tasks, constructions, buildings, mines);
    }

    @Test
    void survivorEndsWithAtMostOneOpenProject() {
        Colony small = colonyWithBeds(0, 3);
        Colony big = colonyWithBeds(40, 10);
        constructions.register(project(small.id(), 0));
        constructions.register(project(big.id(), 40));

        merge(small, big);

        long open = constructions.ofColony(big.id()).stream()
                .filter(p -> p.state().isOpen()).count();

        assertTrue(open <= 1, "a sobrevivente ficou com " + open + " obras abertas; register() proíbe mais de 1");
    }

    @Test
    void noPendingProjectIsSilentlyLost() {
        Colony small = colonyWithBeds(0, 3);
        Colony big = colonyWithBeds(40, 10);
        constructions.registerPending(new ConstructionService.Pending(
                UUID.randomUUID(), small.id(), ResourceId.vanilla("hut"),
                new ColonyPos(0, 64, 0), ConstructionState.BUILDING));
        constructions.registerPending(new ConstructionService.Pending(
                UUID.randomUUID(), big.id(), ResourceId.vanilla("hut"),
                new ColonyPos(40, 64, 0), ConstructionState.BUILDING));

        merge(small, big);

        assertEquals(2, constructions.allPending().size(),
                "uma obra pendente sumiu na fusão sem registro nem aviso");
    }
}
