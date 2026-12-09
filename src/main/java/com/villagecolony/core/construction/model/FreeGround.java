package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.Side;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/**
 * O mapa de zonas livres da vila — Regra 415 (ADR-071). Uma célula por coluna da caixa da vila, com o motivo de ela não
 * servir para lote (água, sem chão, linha do grafo, rua, estrutura com a folga dela, chão que não é natural, coluna não
 * lida) e a altura do chão. Selado, responde em tempo constante se um retângulo inteiro está livre (tabela de somas) e
 * lista os lotes livres com a porta virada para uma rua a até {@code maxSetback} blocos, por um caminho de chão livre.
 * Puro: quem lê o mundo e confere o lote no fim é a integração.
 */
public final class FreeGround {

    /** Coluna livre: chão natural, sem nada que impeça lote. */
    public static final int FREE = 0;
    /** Água no topo da coluna. */
    public static final int WATER = 1;
    /** Sem chão na janela de altura da vila. */
    public static final int NO_GROUND = 2;
    /** Coluna de uma linha do grafo das ruas: nenhum lote a cobre. */
    public static final int GRAPH = 4;
    /** Rua calçada fora do grafo: o lote não a cobre, mas a porta pode dar para ela. */
    public static final int ROAD = 8;
    /** Estrutura da vila ou da colônia, com a folga dela. */
    public static final int STRUCTURE = 16;
    /** O chão do topo não é natural. */
    public static final int NOT_NATURAL = 32;
    /** Coluna que a varredura não leu (chunk descarregado). */
    public static final int UNKNOWN = 64;
    public static final int REMOVABLE_TREE = 128;
    public static final int PROTECTED_TREE = 256;

    /** Um lote livre: o canto, o tamanho, o lado da porta, a coluna de rua a que ela dá e o recuo até lá. */
    public record Candidate(int originX, int originZ, int sizeX, int sizeZ, Side door, int roadX, int roadZ,
                            int setback, int floor, double score) {
    }

    private final int minX;
    private final int minZ;
    private final int width;
    private final int depth;
    private final int[] flags;
    private final int[] heights;
    private int @Nullable [] blockedSums;

    /** A distância pelo chão até a rua de cada coluna (Regra 420), calculada uma vez por mapa selado; -1 sem caminho. */
    private int @Nullable [] roadSteps;

    /** A coluna de rua a que leva o caminho de cada coluna, junto de {@link #roadSteps}. */
    private int @Nullable [] roadSource;

    /** Até quantos passos {@link #roadSteps} foi medido. */
    private int roadStepsCap = -1;

    public FreeGround(int minX, int minZ, int width, int depth) {
        if (width <= 0 || depth <= 0) {
            throw new IllegalArgumentException("empty free ground map: " + width + "x" + depth);
        }

        this.minX = minX;
        this.minZ = minZ;
        this.width = width;
        this.depth = depth;
        this.flags = new int[width * depth];
        this.heights = new int[width * depth];
        Arrays.fill(flags, UNKNOWN);
    }

    public int minX() {
        return minX;
    }

    public int minZ() {
        return minZ;
    }

    public int width() {
        return width;
    }

    public int depth() {
        return depth;
    }

    /** Se o mapa já foi selado e responde perguntas. */
    public boolean sealed() {
        return blockedSums != null;
    }

    /** Lê uma coluna: troca o motivo dela e guarda a altura do chão. */
    public void column(int x, int z, int flag, int height) {
        int index = indexOf(x, z);

        if (index >= 0) {
            flags[index] = flag;
            heights[index] = height;
        }
    }

    /** Soma um motivo a toda coluna do retângulo que cai no mapa (estrutura, folga). */
    public void blockBox(int fromX, int fromZ, int toX, int toZ, int flag) {
        for (int x = Math.max(fromX, minX); x <= Math.min(toX, minX + width - 1); x++) {
            for (int z = Math.max(fromZ, minZ); z <= Math.min(toZ, minZ + depth - 1); z++) {
                flags[(x - minX) * depth + (z - minZ)] |= flag;
            }
        }
    }

    /** Soma um motivo a uma coluna. */
    public void block(int x, int z, int flag) {
        int index = indexOf(x, z);

        if (index >= 0) {
            flags[index] |= flag;
        }
    }

    /** A coluna entra na busca se estiver livre ou se bastar tirar uma árvore natural (ADR-071). */
    private static boolean isBuildable(int flag) {
        return (flag & ~REMOVABLE_TREE) == FREE;
    }

    /** O motivo da coluna; {@link #UNKNOWN} fora do mapa. */
    public int flagAt(int x, int z) {
        int index = indexOf(x, z);

        return index < 0 ? UNKNOWN : flags[index];
    }

    /** Fecha a leitura e monta a tabela de somas das colunas impedidas. */
    public void seal() {
        int[] sums = new int[(width + 1) * (depth + 1)];

        for (int dx = 0; dx < width; dx++) {
            for (int dz = 0; dz < depth; dz++) {
                int blocked = isBuildable(flags[dx * depth + dz]) ? 0 : 1;
                sums[(dx + 1) * (depth + 1) + dz + 1] = blocked + sums[dx * (depth + 1) + dz + 1]
                        + sums[(dx + 1) * (depth + 1) + dz] - sums[dx * (depth + 1) + dz];
            }
        }

        blockedSums = sums;
        roadSteps = null;
        roadSource = null;
        roadStepsCap = -1;
    }

    /** Se todo o retângulo está no mapa e livre — em tempo constante. */
    public boolean isFree(int originX, int originZ, int sizeX, int sizeZ) {
        int[] sums = blockedSums;

        if (sums == null) {
            throw new IllegalStateException("free ground map not sealed");
        }

        int fromX = originX - minX;
        int fromZ = originZ - minZ;

        if (fromX < 0 || fromZ < 0 || fromX + sizeX > width || fromZ + sizeZ > depth) {
            return false;
        }

        int toX = fromX + sizeX;
        int toZ = fromZ + sizeZ;
        int blocked = sums[toX * (depth + 1) + toZ] - sums[fromX * (depth + 1) + toZ]
                - sums[toX * (depth + 1) + fromZ] + sums[fromX * (depth + 1) + fromZ];

        return blocked == 0;
    }

    /** Quantas colunas do mapa estão livres. */
    public int freeColumns() {
        return count(FREE);
    }

    /**
     * Os lotes livres deste tamanho com a porta do lado {@code door}: o retângulo inteiro livre, o desnível até
     * {@code maxSpread}, e diante do meio da porta, a até {@code maxSetback} blocos, uma coluna de rua ou do grafo,
     * com só chão livre no caminho. Na ordem da nota de {@link LotScore}: perto do centro e com caminho curto primeiro.
     *
     * @param limit quantos devolver no máximo
     */
    public List<Candidate> candidates(int sizeX, int sizeZ, Side door, int maxSetback, int maxSpread,
                                      int centerX, int centerZ, int limit) {
        return candidates(sizeX, sizeZ, door, maxSetback, maxSpread, centerX, centerZ, limit, candidate -> true);
    }

    /** Aplica as regras de posição antes de limitar os candidatos mais bem classificados. */
    public List<Candidate> candidates(int sizeX, int sizeZ, Side door, int maxSetback, int maxSpread,
                                      int centerX, int centerZ, int limit, Predicate<Candidate> allowed) {
        List<Candidate> found = new ArrayList<>();

        for (int originX = minX; originX + sizeX <= minX + width; originX++) {
            for (int originZ = minZ; originZ + sizeZ <= minZ + depth; originZ++) {
                if (!isFree(originX, originZ, sizeX, sizeZ)) {
                    continue;
                }

                Candidate candidate = facingAStreet(originX, originZ, sizeX, sizeZ, door, maxSetback, maxSpread,
                        centerX, centerZ);

                if (candidate != null && allowed.test(candidate)) {
                    found.add(candidate);
                }
            }
        }

        found.sort(Comparator.comparingDouble(Candidate::score));
        return found.size() > limit ? List.copyOf(found.subList(0, limit)) : found;
    }

    private @Nullable Candidate facingAStreet(int originX, int originZ, int sizeX, int sizeZ, Side door, int maxSetback,
                                              int maxSpread, int centerX, int centerZ) {
        // O meio da porta, no lado dela; a rua vem primeiro porque custa no máximo maxSetback + 1 leituras.
        int doorX = door.offsetX() > 0 ? originX + sizeX - 1 : door.offsetX() < 0 ? originX : originX + sizeX / 2;
        int doorZ = door.offsetZ() > 0 ? originZ + sizeZ - 1 : door.offsetZ() < 0 ? originZ : originZ + sizeZ / 2;
        int setback = -1;
        int roadX = 0;
        int roadZ = 0;

        for (int step = 0; step <= maxSetback; step++) {
            int x = doorX + door.offsetX() * (step + 1);
            int z = doorZ + door.offsetZ() * (step + 1);
            int flag = flagAt(x, z);

            if ((flag & (GRAPH | ROAD)) != 0) {
                setback = step;
                roadX = x;
                roadZ = z;
                break;
            }

            if (!isBuildable(flag)) {
                return null;
            }
        }

        if (setback < 0) {
            return null;
        }

        return withFloor(originX, originZ, sizeX, sizeZ, door, roadX, roadZ, setback, maxSpread, centerX, centerZ);
    }

    /** O candidato com o chão do lote, se o desnível dentro dele cabe em {@code maxSpread}. */
    private @Nullable Candidate withFloor(int originX, int originZ, int sizeX, int sizeZ, Side door, int roadX, int roadZ,
                                          int setback, int maxSpread, int centerX, int centerZ) {
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        int[] floors = new int[sizeX * sizeZ];
        int at = 0;

        for (int x = originX; x < originX + sizeX; x++) {
            for (int z = originZ; z < originZ + sizeZ; z++) {
                int height = heights[(x - minX) * depth + (z - minZ)];
                low = Math.min(low, height);
                high = Math.max(high, height);
                floors[at++] = height;
            }
        }

        if (high - low > maxSpread) {
            return null;
        }

        Arrays.sort(floors);
        int floor = floors[floors.length / 2];
        double score = LotScore.of(centerX, floor, centerZ, originX, floor, originZ, sizeX, sizeZ, setback);

        return new Candidate(originX, originZ, sizeX, sizeZ, door, roadX, roadZ, setback, floor, score);
    }

    /**
     * Os lotes livres longe da rua — Regra 420 (ADR-072): o retângulo inteiro livre, o desnível até {@code maxSpread}, e a
     * coluna diante do meio da porta chega a uma coluna de rua ou do grafo andando até {@code maxSteps} passos pelo chão
     * onde se pode construir, com degrau de até 1 bloco. Na ordem da nota de {@link LotScore}.
     */
    public List<Candidate> farCandidates(int sizeX, int sizeZ, Side door, int maxSteps, int maxSpread,
                                         int centerX, int centerZ, int limit, Predicate<Candidate> allowed) {
        measureRoadSteps(maxSteps);
        int[] steps = roadSteps;
        int[] source = roadSource;
        List<Candidate> found = new ArrayList<>();

        if (steps == null || source == null) {
            return found;
        }

        for (int originX = minX; originX + sizeX <= minX + width; originX++) {
            for (int originZ = minZ; originZ + sizeZ <= minZ + depth; originZ++) {
                if (!isFree(originX, originZ, sizeX, sizeZ)) {
                    continue;
                }

                int frontX = (door.offsetX() > 0 ? originX + sizeX - 1 : door.offsetX() < 0 ? originX
                        : originX + sizeX / 2) + door.offsetX();
                int frontZ = (door.offsetZ() > 0 ? originZ + sizeZ - 1 : door.offsetZ() < 0 ? originZ
                        : originZ + sizeZ / 2) + door.offsetZ();
                int front = indexOf(frontX, frontZ);

                if (front < 0 || steps[front] < 0 || steps[front] > maxSteps) {
                    continue;
                }

                int road = source[front];
                Candidate candidate = withFloor(originX, originZ, sizeX, sizeZ, door, minX + road / depth,
                        minZ + road % depth, steps[front], maxSpread, centerX, centerZ);

                if (candidate != null && allowed.test(candidate)) {
                    found.add(candidate);
                }
            }
        }

        found.sort(Comparator.comparingDouble(Candidate::score));
        return found.size() > limit ? List.copyOf(found.subList(0, limit)) : found;
    }

    /** A busca em largura a partir de toda coluna de rua e do grafo, pelo chão onde se pode construir (Regra 420). */
    private void measureRoadSteps(int cap) {
        if (roadSteps != null && roadStepsCap >= cap) {
            return;
        }

        int[] steps = new int[width * depth];
        int[] source = new int[width * depth];
        int[] queue = new int[width * depth];
        int head = 0;
        int tail = 0;

        Arrays.fill(steps, -1);
        for (int index = 0; index < flags.length; index++) {
            if ((flags[index] & (GRAPH | ROAD)) != 0) {
                steps[index] = 0;
                source[index] = index;
                queue[tail++] = index;
            }
        }

        while (head < tail) {
            int at = queue[head++];

            if (steps[at] >= cap) {
                continue;
            }

            int dx = at / depth;
            int dz = at % depth;
            int[][] around = {{dx + 1, dz}, {dx - 1, dz}, {dx, dz + 1}, {dx, dz - 1}};

            for (int[] next : around) {
                if (next[0] < 0 || next[1] < 0 || next[0] >= width || next[1] >= depth) {
                    continue;
                }

                int index = next[0] * depth + next[1];

                if (steps[index] < 0 && isBuildable(flags[index]) && Math.abs(heights[index] - heights[at]) <= 1) {
                    steps[index] = steps[at] + 1;
                    source[index] = source[at];
                    queue[tail++] = index;
                }
            }
        }

        roadSteps = steps;
        roadSource = source;
        roadStepsCap = cap;
    }

    /** Uma cópia não selada, com as mesmas colunas: as marcas de estrutura e do grafo se refazem nela. */
    public FreeGround copy() {
        return copyInto(minX, minZ, width, depth);
    }

    /** Uma caixa nova que conserva as leituras na interseção. */
    public FreeGround copyInto(int newX, int newZ, int newWidth, int newDepth) {
        FreeGround copy = new FreeGround(newX, newZ, newWidth, newDepth);
        int fromZ = Math.max(minZ, newZ);
        int toZ = Math.min(minZ + depth, newZ + newDepth);

        if (fromZ < toZ) {
            for (int x = Math.max(minX, newX); x < Math.min(minX + width, newX + newWidth); x++) {
                int from = indexOf(x, fromZ);
                int to = copy.indexOf(x, fromZ);
                System.arraycopy(flags, from, copy.flags, to, toZ - fromZ);
                System.arraycopy(heights, from, copy.heights, to, toZ - fromZ);
            }
        }

        return copy;
    }

    /** Quantas colunas têm este motivo; {@link #FREE} conta as livres. */
    public int count(int flag) {
        int count = 0;

        for (int value : flags) {
            if (flag == FREE ? isBuildable(value) : (value & flag) != 0) {
                count++;
            }
        }

        return count;
    }

    private int indexOf(int x, int z) {
        int dx = x - minX;
        int dz = z - minZ;

        return dx < 0 || dz < 0 || dx >= width || dz >= depth ? -1 : dx * depth + dz;
    }
}
