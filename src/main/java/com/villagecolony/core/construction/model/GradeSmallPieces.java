package com.villagecolony.core.construction.model;

import java.util.ArrayList;
import java.util.List;

/**
 * O anel reto em volta das peças pequenas da vila — Regra 729, ADR-102: poste, chafariz, monte de feno ou de melão, canteiro de
 * rua e boca da mina. Elas não são construção com entrada e não puxam os lados do {@link GradeSides}; só o bloco colado nelas
 * fica na altura do chão delas, e dali o terreno volta ao dele em degraus de 1. O canteiro com fonte de água leva o anel até
 * {@value #WATERED} blocos dela (Regra 733). Puro, sem Minecraft.
 *
 * <p>A peça que só ficaria reta abrindo um degrau alto em outro lugar fica como está.
 */
public final class GradeSmallPieces {

    /** Até quantos blocos da peça o chão muda para chegar ao anel em degraus de 1. */
    static final int REACH = 6;

    /** Até quantos blocos da fonte sozinha o chão fica na altura da terra arada (Regra 733). */
    static final int WATERED = 3;

    /** Uma peça: {x, z, altura do chão} de cada coluna dela. */
    public record Piece(List<int[]> cells) {

        public Piece {
            cells = List.copyOf(cells);
        }
    }

    private GradeSmallPieces() {
    }

    /** As colunas {@code cells} separadas em peças de colunas encostadas, também na diagonal. */
    public static List<Piece> split(List<int[]> cells) {
        List<int[]> left = new ArrayList<>(cells);
        List<Piece> pieces = new ArrayList<>();

        while (!left.isEmpty()) {
            List<int[]> piece = new ArrayList<>(List.of(left.removeLast()));

            for (int next = 0; next < piece.size(); next++) {
                int[] from = piece.get(next);

                left.removeIf(cell -> Math.abs(cell[0] - from[0]) <= 1 && Math.abs(cell[1] - from[1]) <= 1 && piece.add(cell));
            }

            pieces.add(new Piece(piece));
        }

        return pieces;
    }

    /**
     * O chão em volta de cada fonte sozinha com terra arada ao lado, na altura da terra arada mais perto — Regra 733: até
     * {@value #WATERED} blocos da água o chão é um só com o canteiro. A última faixa é o anel que toda peça tem.
     *
     * @param farmland {x, z, altura} de cada coluna de terra arada
     * @param water {x, z, altura} de cada fonte
     * @return as colunas em volta, sem as do canteiro
     */
    public static List<int[]> watered(List<int[]> farmland, List<int[]> water) {
        List<int[]> around = new ArrayList<>();

        for (int[] source : water) {
            List<int[]> beds = farmland.stream().filter(bed -> away(bed, source) <= WATERED).toList();
            boolean alone = water.stream().filter(other -> away(other, source) <= 1).count() == 1;

            if (!alone || beds.stream().noneMatch(bed -> away(bed, source) <= 1)) {
                continue;
            }

            for (int x = source[0] - WATERED + 1; x <= source[0] + WATERED - 1; x++) {
                for (int z = source[1] - WATERED + 1; z <= source[1] + WATERED - 1; z++) {
                    int[] at = {x, z, 0};

                    if (farmland.stream().noneMatch(bed -> away(bed, at) == 0) && water.stream().noneMatch(other -> away(other, at) == 0)) {
                        at[2] = beds.stream().min(java.util.Comparator.comparingInt((int[] bed) -> away(bed, at))
                                .thenComparingInt(bed -> bed[2])).orElseThrow()[2];
                        around.add(at);
                    }
                }
            }
        }

        return around;
    }

    private static int away(int[] one, int[] other) {
        return Math.max(Math.abs(one[0] - other[0]), Math.abs(one[1] - other[1]));
    }

    /**
     * O alvo com o anel de cada peça na altura dela.
     *
     * @param target a altura decidida até aqui; não muda
     * @param held se a coluna já é de outra regra e não muda: a rua, a faixa das construções e o que o nivelamento não mexe
     */
    public static int[][] flatten(int[][] target, GradePlan.Kind[][] kinds, boolean[][] held, List<Piece> pieces) {
        int[][] settled = new int[target.length][];

        for (int x = 0; x < target.length; x++) {
            settled[x] = target[x].clone();
        }

        for (Piece piece : pieces) {
            flatten(settled, kinds, held, piece);
        }

        return settled;
    }

    private static void flatten(int[][] settled, GradePlan.Kind[][] kinds, boolean[][] held, Piece piece) {
        int minX = Math.max(0, piece.cells().stream().mapToInt(cell -> cell[0]).min().orElse(0) - REACH);
        int minZ = Math.max(0, piece.cells().stream().mapToInt(cell -> cell[1]).min().orElse(0) - REACH);
        int maxX = Math.min(settled.length - 1, piece.cells().stream().mapToInt(cell -> cell[0]).max().orElse(-1) + REACH);
        int maxZ = Math.min(settled[0].length - 1, piece.cells().stream().mapToInt(cell -> cell[1]).max().orElse(-1) + REACH);
        int before = tallSteps(settled, kinds, minX, minZ, maxX, maxZ);
        int[][] old = new int[Math.max(0, maxX - minX + 1)][];

        for (int x = minX; x <= maxX; x++) {
            old[x - minX] = settled[x].clone();

            for (int z = minZ; z <= maxZ; z++) {
                if (kinds[x][z] != GradePlan.Kind.OUT && !held[x][z]) {
                    settled[x][z] = around(piece, x, z, settled[x][z]);
                }
            }
        }

        if (tallSteps(settled, kinds, minX, minZ, maxX, maxZ) > before) {
            for (int x = minX; x <= maxX; x++) {
                settled[x] = old[x - minX];
            }
        }
    }

    /** A altura da coluna, trazida para o que chega à peça em degraus de 1; a mais de {@value #REACH} blocos dela, a de antes. */
    private static int around(Piece piece, int x, int z, int height) {
        int low = Integer.MIN_VALUE;
        int high = Integer.MAX_VALUE;
        int nearest = Integer.MAX_VALUE;

        for (int[] cell : piece.cells()) {
            int away = Math.max(Math.abs(cell[0] - x), Math.abs(cell[1] - z));
            int steps = Math.max(0, away - 1);

            nearest = Math.min(nearest, away);
            low = Math.max(low, cell[2] - steps);
            high = Math.min(high, cell[2] + steps);
        }

        if (nearest > REACH) {
            return height;
        }

        // A peça que desce a encosta tem duas alturas perto da mesma coluna: ela fica no meio das duas.
        return low > high ? Math.floorDiv(low + high, 2) : Math.clamp(height, low, high);
    }

    private static int tallSteps(int[][] height, GradePlan.Kind[][] kinds, int minX, int minZ, int maxX, int maxZ) {
        int steps = 0;

        for (int x = Math.max(0, minX - 1); x <= Math.min(height.length - 1, maxX + 1); x++) {
            for (int z = Math.max(0, minZ - 1); z <= Math.min(height[0].length - 1, maxZ + 1); z++) {
                if (kinds[x][z] == GradePlan.Kind.OUT) {
                    continue;
                }
                if (x + 1 < height.length && kinds[x + 1][z] != GradePlan.Kind.OUT && Math.abs(height[x + 1][z] - height[x][z]) > 1) {
                    steps++;
                }
                if (z + 1 < height[0].length && kinds[x][z + 1] != GradePlan.Kind.OUT && Math.abs(height[x][z + 1] - height[x][z]) > 1) {
                    steps++;
                }
            }
        }

        return steps;
    }
}
