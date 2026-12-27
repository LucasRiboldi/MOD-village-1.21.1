package com.villagecolony.fabric.work;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.CutLimit;
import com.villagecolony.core.construction.model.GradePlan;
import com.villagecolony.core.construction.model.LineNetwork;
import com.villagecolony.core.construction.model.RoadGraph;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.data.save.ColonySavedData;
import net.minecraft.server.world.ServerWorld;

import java.util.List;

/**
 * O perfil liso da malha do grafo dentro da caixa do plano de alturas ({@link GradeSurvey}) — Regras 443, 492 e 592. A
 * coluna fora do plano parte a linha em trechos. Só a frente de porta fica presa; a faixa em volta da estrutura entra na
 * linha com a altura dela e perde o calombo. O perfil é lido duas vezes: sobre o chão de hoje, para o plano, e sobre os
 * patamares, para a rua não subir e descer entre um e outro.
 */
final class GradeLine {

    private final List<RoadGraph.Edge> edges;
    private final int minX;
    private final int minZ;

    private GradeLine(List<RoadGraph.Edge> edges, int minX, int minZ) {
        this.edges = edges;
        this.minX = minX;
        this.minZ = minZ;
    }

    static GradeLine of(ServerWorld world, Colony colony, int minX, int minZ) {
        return new GradeLine(ColonySavedData.get(world.getServer()).roadGraphs().plannedGraph(colony.id())
                .map(RoadGraph::edges).orElse(List.of()), minX, minZ);
    }

    /**
     * A altura lisa de cada coluna da linha, ou {@link CutLimit#NONE} fora dela e na frente de porta.
     *
     * @param stuck as colunas que não cedem à rua: a frente de porta e a faixa do curral (Regra 612)
     * @param heights a altura de partida das colunas livres e de caminho
     * @param anchors a altura das que não se discutem
     */
    int[][] smooth(GradePlan.Kind[][] kinds, int[][] heights, int[][] anchors, boolean[][] fronts,
                   boolean[][] stuck) {
        int[][] smooth = CutLimit.noAccess(kinds.length, kinds[0].length);
        LineNetwork network = new LineNetwork();

        for (RoadGraph.Edge edge : edges) {
            long before = -1;

            for (ColonyPos at : edge.columns()) {
                int dx = at.x() - minX;
                int dz = at.z() - minZ;

                if (dx < 0 || dz < 0 || dx >= kinds.length || dz >= kinds[0].length || kinds[dx][dz] == GradePlan.Kind.OUT) {
                    before = -1;
                    continue;
                }

                long column = (long) dx * kinds[0].length + dz;

                network.column(column, kinds[dx][dz] == GradePlan.Kind.ANCHOR ? anchors[dx][dz] : heights[dx][dz],
                        stuck[dx][dz]);
                if (before >= 0) {
                    network.join(before, column);
                }
                before = column;
            }
        }

        network.smooth().forEach((column, height) -> {
            int dx = (int) (column / kinds[0].length);
            int dz = (int) (column % kinds[0].length);

            if (!fronts[dx][dz]) {
                smooth[dx][dz] = height;
            }
        });

        return smooth;
    }
}
