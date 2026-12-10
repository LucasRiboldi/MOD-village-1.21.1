package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.RoadGraph;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.data.save.ColonySavedData;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.Optional;
import java.util.UUID;

/**
 * O portão de curral longe do pastor só serve se a rua chega a ele (Regra 452, escolha 2C do autor): além do alcance da
 * navegação, o que prova o caminho é a linha do grafo planejado encostada na frente do portão, que o Zelador calça
 * (Regras 178 e 330).
 */
final class PenStreet {

    /** Quão perto da frente do portão a linha do grafo precisa passar. */
    static final int TOUCH = 2;

    private PenStreet() {
    }

    /** Se a rua do grafo da colônia deste pastor chega à frente do portão; sem grafo ainda, vale (vila nascendo). */
    static boolean linked(ServerWorld world, UUID shepherdId, BlockPos outside) {
        Optional<UUID> colony = VillageColonyMod.WORKERS.find(shepherdId).map(worker -> worker.colonyId());
        if (colony.isEmpty()) {
            return true;
        }

        Optional<RoadGraph> graph = ColonySavedData.get(world.getServer()).roadGraphs().graph(colony.get());

        return graph.isEmpty() || touches(graph.get(), outside);
    }

    static boolean touches(RoadGraph graph, BlockPos outside) {
        return graph.nodes().stream().anyMatch(node -> near(node.position(), outside))
                || graph.edges().stream().anyMatch(edge -> edge.columns().stream().anyMatch(at -> near(at, outside)));
    }

    private static boolean near(ColonyPos at, BlockPos outside) {
        return Math.abs(at.x() - outside.getX()) <= TOUCH && Math.abs(at.z() - outside.getZ()) <= TOUCH;
    }
}
