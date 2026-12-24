package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.DoorAccess;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.work.TerrainChronicleCapture.Column;
import com.villagecolony.fabric.work.TerrainChronicleCapture.Layout;
import net.minecraft.util.math.Direction;

/** Os números de um quadro do histórico de terreno — Regra 618, ADR-090. */
final class TerrainChronicleSummary {

    /**
     * O resumo de um quadro.
     *
     * @param steps pares de colunas vizinhas fora das estruturas com chão a mais de 1 bloco de diferença
     * @param closedDoors entradas sem caminho a pé desde a rua
     * @param water colunas com água
     * @param pending colunas sem leitura
     */
    record Summary(int steps, int closedDoors, int water, int pending) {
    }

    private TerrainChronicleSummary() {
    }

    static Summary of(Layout layout, Column[] columns) {
        int depth = layout.depth();
        int width = columns.length / depth;
        int[][] today = new int[width][depth];
        boolean[][] walked = new boolean[width][depth];
        boolean[][] streets = new boolean[width][depth];
        boolean[][] fronts = new boolean[width][depth];
        int water = 0;
        int pending = 0;

        for (Column column : columns) {
            int x = column.index() / depth;
            int z = column.index() % depth;

            pending += column.known() ? 0 : 1;
            water += column.fluids().stream().anyMatch(fluid -> "water".equals(fluid.type())) ? 1 : 0;

            if (!column.floors().isEmpty() && !covered(layout, x, z)) {
                walked[x][z] = true;
                today[x][z] = Math.floorDiv(column.floors().getLast().y16() - 1, 16);
            }
        }

        for (ColonyPos at : layout.road()) {
            streets[at.x() - layout.bounds().minX()][at.z() - layout.bounds().minZ()] = true;
        }

        int blocked = 0;

        for (Column column : columns) {
            for (TerrainChronicleCapture.Entrance entrance : column.entrances()) {
                blocked += front(layout, column, entrance, today, walked, fronts) ? 0 : 1;
            }
        }

        // Sem plano: só interessa o que se alcança no chão de hoje.
        int closed = new DoorAccess(today, today, walked, new boolean[width][depth]).read(streets, fronts).closed().size();

        return new Summary(steps(today, walked), closed + blocked, water, pending);
    }

    /** Marca a coluna de fora desta entrada; falso quando há um lado de fora e não se pisa nele. A porta interna não conta. */
    private static boolean front(Layout layout, Column column, TerrainChronicleCapture.Entrance entrance, int[][] today,
                                 boolean[][] walked, boolean[][] fronts) {
        Direction facing = Direction.byName(entrance.facing());
        boolean outside = false;

        for (Direction side : facing == null ? new Direction[0] : new Direction[] {facing.getOpposite(), facing}) {
            int x = column.index() / layout.depth() + side.getOffsetX();
            int z = column.index() % layout.depth() + side.getOffsetZ();

            if (x < 0 || z < 0 || x >= walked.length || z >= walked[0].length || covered(layout, x, z)) {
                continue;
            }

            outside = true;

            if (walked[x][z] && Math.abs(today[x][z] + 1 - entrance.y()) <= 1) {
                fronts[x][z] = true;

                return true;
            }
        }

        return !outside;
    }

    private static int steps(int[][] today, boolean[][] walked) {
        int steps = 0;

        for (int x = 0; x < today.length; x++) {
            for (int z = 0; z < today[0].length; z++) {
                steps += walked[x][z] && x + 1 < today.length && walked[x + 1][z] && Math.abs(today[x + 1][z] - today[x][z]) > 1
                        ? 1 : 0;
                steps += walked[x][z] && z + 1 < today[0].length && walked[x][z + 1]
                        && Math.abs(today[x][z + 1] - today[x][z]) > 1 ? 1 : 0;
            }
        }

        return steps;
    }

    private static boolean covered(Layout layout, int x, int z) {
        return layout.structures().stream().anyMatch(box -> box.covers(x + layout.bounds().minX(), z + layout.bounds().minZ()));
    }
}
