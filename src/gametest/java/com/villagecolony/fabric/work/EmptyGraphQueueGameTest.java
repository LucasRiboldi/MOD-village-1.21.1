package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.PathTerrain;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.data.save.ColonySavedData;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;

/**
 * Sem grafo ainda, a fila anda (Regra 388, ADR-065 etapa 4): a ligação que falhou fica guardada e não é traçada de novo a
 * cada releitura, e as entradas que esperavam a vez são tentadas nas releituras seguintes.
 */
public class EmptyGraphQueueGameTest implements FabricGameTest {

    private static final int Y = 64;

    /**
     * O centro cercado, sem chão livre até 9 blocos em volta: nenhuma ligação passa, a rua não acha chão fora da ilha
     * (Regra 516), e o grafo nunca nasce.
     */
    private static final PathTerrain ENCLOSED = new PathTerrain() {
        @Override
        public OptionalInt groundY(int x, int z, int nearY) {
            return OptionalInt.of(Y);
        }

        @Override
        public boolean blocked(int x, int z) {
            int ring = Math.max(Math.abs(x), Math.abs(z));

            return ring >= 1 && ring <= 9;
        }
    };

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "empty_graph_queue", tickLimit = 20)
    public void theQueueMovesWhileTheGraphIsEmpty(TestContext context) {
        UUID id = UUID.randomUUID();
        var store = ColonySavedData.get(context.getWorld().getServer()).roadGraphs();
        Set<ColonyPos> fronts = new HashSet<>();

        for (int i = 0; i < 24; i++) {
            fronts.add(new ColonyPos(10 + 3 * i, Y, 10 + (i % 4) * 5));
        }

        int queued = -1;

        for (int read = 0; read < 6; read++) {
            var result = RoadGraphBuilds.build(new RoadGraphBuilds.Input(id, Set.of(), Set.of(), new ColonyPos(0, Y, 0), fronts,
                    Set.of(), ENCLOSED, 0, read, Set.of(), Set.of(), Optional.empty(), List.of(-500, -500, 500, 500), 0,
                    Set.of(), store, List.of(), Optional.empty()));

            context.assertTrue(result.graph().isEmpty(), "o centro cercado não devia ter grafo: o teste não mede nada");
            queued = RoadGraphBuilds.lastQueued(id);
        }

        context.assertTrue(queued == 0, "Regra 388: sem grafo, a fila não andou; ainda esperam " + queued);
        context.complete();
    }
}
