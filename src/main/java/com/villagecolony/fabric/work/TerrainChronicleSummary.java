package com.villagecolony.fabric.work;

import com.villagecolony.fabric.integration.TerrainEdits;
import com.villagecolony.core.construction.model.DoorAccess;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.work.TerrainChronicleCapture.Column;
import com.villagecolony.fabric.work.TerrainChronicleCapture.Layout;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.Comparator;
import java.util.List;
import java.util.OptionalInt;

/** Os números de um quadro do histórico de terreno — Regra 618, ADR-090. */
final class TerrainChronicleSummary {

    /**
     * O resumo de um quadro.
     *
     * @param steps pares de colunas vizinhas fora das estruturas com chão a mais de 1 bloco de diferença
     * @param closedDoors entradas sem caminho a pé desde a rua, as mesmas que o plano de alturas achou (Regra 653)
     * @param water colunas com água
     * @param pending colunas sem leitura
     * @param player colunas em que o jogador mexeu (Regra 701)
     * @param mod colunas em que a vila mexeu desde que o save abriu (Regra 701)
     */
    record Summary(int steps, int closedDoors, int water, int pending, int player, int mod) {
    }

    /** Quanto o chão da porta pode ter mudado desde o plano e ainda ser o mesmo, em blocos. */
    private static final int NEAR = 3;

    private TerrainChronicleSummary() {
    }

    /** @param doors as entradas do último plano de alturas; sem plano, as portas que as colunas têm */
    static Summary of(Layout layout, Column[] columns, @org.jspecify.annotations.Nullable List<DoorFronts.Entrance> doors) {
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
                // O piso de baixo: o de cima pode ser o beiral de uma casa (Regra 653).
                today[x][z] = blockOf(column.floors().getFirst());
            }
        }

        for (ColonyPos at : layout.road()) {
            streets[at.x() - layout.bounds().minX()][at.z() - layout.bounds().minZ()] = true;
        }

        int blocked = 0;

        // Os degraus contam só as colunas de fora: o caminho das portas entra depois.
        int steps = steps(today, walked);
        boolean[][] sunk = new boolean[width][depth];

        if (doors == null) {
            for (Column column : columns) {
                for (TerrainChronicleCapture.Entrance entrance : column.entrances()) {
                    blocked += front(layout, column, entrance, today, walked, fronts) ? 0 : 1;
                }
            }
        } else {
            for (DoorFronts.Entrance door : doors) {
                door.way().forEach(at -> stand(layout, columns, at, today, walked));

                int x = door.front().getX() - layout.bounds().minX();
                int z = door.front().getZ() - layout.bounds().minZ();

                if (!stand(layout, columns, door.front(), today, walked)) {
                    blocked += inside(x, z, walked) ? 1 : 0;
                    continue;
                }

                fronts[x][z] = true;
                sunk[x][z] = door.level() - today[x][z] > 1;
            }
        }

        // Sem alvo: só interessa o que se alcança no chão de hoje.
        int closed = new DoorAccess(today, today, walked, new boolean[width][depth]).read(streets, fronts, sunk).closed().size();

        return new Summary(steps, closed + blocked, water, pending, changedBy(columns, TerrainEdits.PLAYER),
                changedBy(columns, TerrainEdits.MOD));
    }

    private static int changedBy(Column[] columns, int who) {
        return (int) java.util.Arrays.stream(columns).filter(column -> (column.by() & who) != 0).count();
    }

    /** Põe na coluna o piso medido mais perto do que o plano leu; falso quando não há piso a até {@value #NEAR} blocos dele. */
    private static boolean stand(Layout layout, Column[] columns, BlockPos at, int[][] today, boolean[][] walked) {
        int x = at.getX() - layout.bounds().minX();
        int z = at.getZ() - layout.bounds().minZ();

        if (!inside(x, z, walked)) {
            return false;
        }

        OptionalInt floor = columns[x * layout.depth() + z].floors().stream().mapToInt(TerrainChronicleSummary::blockOf)
                .filter(y -> Math.abs(y - at.getY()) <= NEAR).boxed()
                .min(Comparator.comparingInt(y -> Math.abs(y - at.getY()))).map(OptionalInt::of).orElseGet(OptionalInt::empty);

        floor.ifPresent(y -> today[x][z] = y);
        walked[x][z] |= floor.isPresent();

        return floor.isPresent();
    }

    private static boolean inside(int x, int z, boolean[][] grid) {
        return x >= 0 && z >= 0 && x < grid.length && z < grid[0].length;
    }

    /** O bloco em que se pisa. */
    private static int blockOf(TerrainChronicleCapture.Floor floor) {
        return Math.floorDiv(floor.y16() - 1, 16);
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
