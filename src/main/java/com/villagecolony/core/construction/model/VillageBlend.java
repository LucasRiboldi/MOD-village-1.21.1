package com.villagecolony.core.construction.model;

/**
 * O chão da vila e em volta dela, na geração — autor, 2026-10-29, depois do jogo da 0.3.108 ("quebrou uma montanha
 * no meio e deixou partes voando"; escolhas: mistura suave larga, faixa de 4 vezes o desnível de {@link #MIN_WIDTH}
 * a {@link #MAX_WIDTH}). Estudo: {@code docs/research/2026-10-29-solo-fora-da-vila.md}.
 *
 * <ul>
 *   <li><b>Na vila</b> (o miolo): a superfície de degrau 1 ({@link VillageSurface}) — buraco tampado, calombo
 *   cortado, casa no próprio piso.</li>
 *   <li><b>Em volta</b>: {@code (1 − w)·natural + w·nível da vila}, com o nível da vila tirado da coluna do miolo
 *   mais perto; entre duas partes dela em alturas diferentes, o nível passa de uma à outra aos poucos ({@link #levels},
 *   Regra 766). O peso {@code w} cai em curva suave (smoothstep) de 1, colado na vila, a 0, à distância de 4 vezes o
 *   desnível daquela coluna; e o campo de pesos passa por um desfoque gaussiano, para a faixa não mudar de largura
 *   aos saltos. O relevo natural continua lá, só achatado na proporção do peso — a montanha vira encosta larga,
 *   não escada nem paredão.</li>
 *   <li><b>Água</b> não se move e a margem dela fica natural ({@link #WATER_FADE}); o que a vila não alcança na
 *   geração fica natural, e a mistura amacia até essa beira em {@link #EDGE_FADE} blocos.</li>
 *   <li>A conta parte do <b>topo de verdade</b> de cada coluna ({@link Shape#target}): a altura natural da grade é
 *   lida de longe em longe pelo gerador e só serve à vila e à largura da faixa.</li>
 * </ul>
 *
 * <p>Puro e determinístico: a mesma vila dá a mesma conta em todos os chunks dela.
 */
public final class VillageBlend {

    /** A faixa mais estreita em volta da vila. */
    public static final int MIN_WIDTH = 16;

    /** A faixa mais larga em volta da vila: o quanto a geração alcança além das peças. */
    public static final int MAX_WIDTH = 64;

    /** Blocos de faixa por bloco de desnível. */
    static final int PER_STEP = 4;

    /** Em quantos blocos a mistura amacia até a beira do que a vila alcança. */
    static final int EDGE_FADE = 8;

    /** Em quantos blocos a mistura amacia até a água: a margem natural fica. */
    static final int WATER_FADE = 8;

    /** O raio do desfoque gaussiano do campo de pesos. */
    static final int BLUR = 2;

    /** Até quantos blocos para cada lado o nível da vila é uma média, fora do miolo. */
    static final int LEVEL_BLUR = 8;

    private static final double[][] KERNEL = kernel();

    /** Um retângulo de colunas, inclusivo, nas coordenadas da grade. */
    public record Area(int minX, int minZ, int maxX, int maxZ) {

        public boolean contains(int x, int z) {
            return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
        }

        /** A distância em linha reta da coluna até o retângulo; zero dentro dele. */
        double distance(int x, int z) {
            int dx = Math.max(0, Math.max(minX - x, x - maxX));
            int dz = Math.max(0, Math.max(minZ - z, z - maxZ));

            return Math.sqrt((double) dx * dx + (double) dz * dz);
        }

        /** Quantas colunas a coluna de dentro está da beira do retângulo. */
        int inset(int x, int z) {
            return Math.min(Math.min(x - minX, maxX - x), Math.min(z - minZ, maxZ - z));
        }
    }

    private VillageBlend() {
    }

    /** A conta de uma vila: a superfície do miolo e o peso de cada coluna em volta. */
    public static final class Shape {
        private final VillageCore core;
        private final int[][] village;
        private final double[][] weight;
        private final double[][] levels;

        Shape(VillageCore core, int[][] village, double[][] weight) {
            this.core = core;
            this.village = village;
            this.weight = weight;
            this.levels = levels(core, village, weight.length, weight[0].length);
        }

        /** Se a coluna muda: o miolo, ou em volta com peso. */
        public boolean shapes(int x, int z) {
            return core.contains(x, z) || weight[x][z] > 0;
        }

        /**
         * A altura nova da coluna, partindo do topo de verdade: no miolo, a superfície de degrau 1; em volta,
         * {@code (1 − w)·topo + w·nível da vila} — colada na vila encontra o nível dela, longe não muda.
         */
        public int target(int x, int z, int top) {
            if (core.contains(x, z)) {
                return levelNear(core, village, x, z);
            }

            return (int) Math.round((1 - weight[x][z]) * top + weight[x][z] * levels[x][z]);
        }
    }

    /**
     * O piso de cada peça rígida assentada no solo suavizado — Regra 296: a superfície é calculada como se as peças
     * não existissem (todas livres), e cada peça ganha como piso a mediana dessa superfície sob a pegada dela. Assim
     * a peça desce ou sobe até o terreno da vila, e o terreno em volta não vira pilar nem parede.
     *
     * <p>As peças se assentam da maior para a menor, e cada uma fica na faixa que as já assentadas deixam: no máximo
     * o piso delas mais a subida que cabe entre as pegadas ({@link #climb}, o degrau de 1 de {@link VillageSurface}). Sem a faixa,
     * duas peças chatas numa encosta íngreme ficam mais longe em altura do que o caminho entre elas sobe. A peça presa a
     * outra (o aldeão do molde dentro da casa) anda junto com a menor que a contém. A peça que nasce da rua com a pegada sobre a de uma
     * maior (a casa dentro da caixa da praça) pisa no piso dessa maior, que é a altura do chão ali (Regra 538).
     *
     * @param footprints a pegada de cada peça, nas coordenadas da grade
     * @param floors o piso atual de cada peça, na ordem das pegadas
     * @return o piso novo de cada peça, na ordem das pegadas
     */
    public static int[] settle(int[][] natural, VillageSurface.Kind[][] kinds, Area core, Area reach,
                               java.util.List<Area> footprints, int[] floors) {
        return settle(natural, kinds, VillageCore.of(core, natural.length, natural[0].length), reach, footprints,
                floors);
    }

    /** O mesmo, com o miolo feito das peças (Regra 347) e toda peça sobre outra presa a ela. */
    public static int[] settle(int[][] natural, VillageSurface.Kind[][] kinds, VillageCore core, Area reach,
                               java.util.List<Area> footprints, int[] floors) {
        boolean[] attached = new boolean[floors.length];
        java.util.Arrays.fill(attached, true);

        return settle(natural, kinds, core, reach, footprints, floors, attached, new int[floors.length], VillageTerraces.NONE);
    }

    /**
     * O mesmo, sabendo quais peças são presas a outra peça rígida (Regra 538).
     *
     * @param attached se a peça nasce de outra peça rígida, e não da rua, na ordem das pegadas
     * @param aprons quantas colunas de patamar plano cada peça tem em volta: a rampa entre duas peças só cabe no chão que
     *     sobra entre os patamares (Regra 591)
     * @param terraces as faixas de altura da vila em morro, em que a peça assenta (Regra 747)
     */
    public static int[] settle(int[][] natural, VillageSurface.Kind[][] kinds, VillageCore core, Area reach,
                               java.util.List<Area> footprints, int[] floors, boolean[] attached, int[] aprons, VillageTerraces terraces) {
        VillageSurface.Kind[][] free = new VillageSurface.Kind[kinds.length][];

        for (int x = 0; x < kinds.length; x++) {
            free[x] = kinds[x].clone();

            for (int z = 0; z < free[x].length; z++) {
                if (free[x][z] == VillageSurface.Kind.FIXED) {
                    free[x][z] = VillageSurface.Kind.FREE;
                }
            }
        }

        Shape ground = shape(natural, free, core, reach);
        int[] settledFloors = new int[footprints.size()];
        java.util.List<Integer> order = new java.util.ArrayList<>();

        for (int i = 0; i < footprints.size(); i++) {
            order.add(i);
        }

        order.sort(java.util.Comparator.comparingInt((Integer i) -> -cells(footprints.get(i)))
                .thenComparingInt(i -> i));
        java.util.List<Integer> settled = new java.util.ArrayList<>();

        for (int i : order) {
            Area piece = footprints.get(i);
            java.util.List<Integer> under = settled.stream().filter(j -> crosses(piece, footprints.get(j))).toList();

            if (!under.isEmpty()) {
                // A última assentada é a menor: o aldeão da casa que está na praça segue a casa.
                int holder = under.get(under.size() - 1);

                if (attached[i]) {
                    settledFloors[i] = floors[i] + settledFloors[holder] - floors[holder];
                } else {
                    settledFloors[i] = settledFloors[holder];
                    settled.add(i);
                }

                continue;
            }

            int high = Integer.MAX_VALUE;
            int low = Integer.MIN_VALUE;

            for (int j : settled) {
                int apart = climb(piece, footprints.get(j), aprons[i] + aprons[j]);
                high = Math.min(high, settledFloors[j] + apart);
                low = Math.max(low, settledFloors[j] - apart);
            }

            int wanted = median(ground, natural, piece);
            settledFloors[i] = low > high ? Math.floorDiv(low + high, 2) : terraces.floorFor(wanted, low, high);
            settled.add(i);
        }

        return settledFloors;
    }

    /** A mediana da superfície livre sob a pegada. */
    private static int median(Shape ground, int[][] natural, Area piece) {
        java.util.List<Integer> under = new java.util.ArrayList<>();

        for (int x = Math.max(0, piece.minX()); x <= Math.min(natural.length - 1, piece.maxX()); x++) {
            for (int z = Math.max(0, piece.minZ()); z <= Math.min(natural[x].length - 1, piece.maxZ()); z++) {
                under.add(ground.target(x, z, natural[x][z]));
            }
        }

        java.util.Collections.sort(under);

        return under.isEmpty() ? 0 : under.get(under.size() / 2);
    }

    /**
     * Quantos blocos a rampa de 1 em 1 sobe entre as duas pegadas: um por passo, menos as {@code flat} colunas de patamar
     * que as duas têm em cada lado. As que ficam coladas diferem no máximo 1.
     */
    static int climb(Area one, Area other, int flat) {
        int dx = Math.max(one.minX() - other.maxX(), other.minX() - one.maxX()) - flat;
        int dz = Math.max(one.minZ() - other.maxZ(), other.minZ() - one.maxZ()) - flat;

        return Math.max(1, Math.max(0, dx) + Math.max(0, dz));
    }

    /** Se as duas pegadas têm alguma coluna em comum. */
    static boolean crosses(Area one, Area other) {
        return one.minX() <= other.maxX() && other.minX() <= one.maxX()
                && one.minZ() <= other.maxZ() && other.minZ() <= one.maxZ();
    }

    private static int cells(Area piece) {
        return (piece.maxX() - piece.minX() + 1) * (piece.maxZ() - piece.minZ() + 1);
    }

    /**
     * A conta da vila sobre a altura natural {@code natural} ({@code [x][z]}).
     *
     * @param core a vila — o miolo de degrau 1, dentro da grade
     * @param reach o que a geração alcança; fora dele nada muda
     */
    public static Shape shape(int[][] natural, VillageSurface.Kind[][] kinds, Area core, Area reach) {
        return shape(natural, kinds, VillageCore.of(core, natural.length, natural[0].length), reach);
    }

    /** O mesmo, com o miolo feito das peças (Regra 347). */
    public static Shape shape(int[][] natural, VillageSurface.Kind[][] kinds, VillageCore core, Area reach) {
        int width = natural.length;
        int depth = natural[0].length;
        int[][] village = coreSurface(natural, kinds, core);
        int[][] water = waterDistance(kinds);
        double[][] raw = new double[width][depth];

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                raw[x][z] = core.contains(x, z) ? 1
                        : reach.contains(x, z) ? rawWeight(natural, village, core, reach, x, z)
                                * smoothstep((double) water[x][z] / WATER_FADE) : 0;
            }
        }

        double[][] weight = new double[width][depth];

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                boolean free = reach.contains(x, z) && kinds[x][z] != VillageSurface.Kind.WATER;
                weight[x][z] = core.contains(x, z) ? 1 : free ? blurred(raw, x, z) : 0;
            }
        }

        return new Shape(core, village, weight);
    }

    /** Quanto cada coluna sobe (positivo) ou desce, se o topo de verdade for o natural. */
    public static int[][] offsets(int[][] natural, VillageSurface.Kind[][] kinds, Area core, Area reach) {
        return offsets(natural, kinds, VillageCore.of(core, natural.length, natural[0].length), reach);
    }

    /** O mesmo, com o miolo feito das peças (Regra 347). */
    public static int[][] offsets(int[][] natural, VillageSurface.Kind[][] kinds, VillageCore core, Area reach) {
        Shape shape = shape(natural, kinds, core, reach);
        int[][] offsets = new int[natural.length][natural[0].length];

        for (int x = 0; x < natural.length; x++) {
            for (int z = 0; z < natural[0].length; z++) {
                offsets[x][z] = shape.target(x, z, natural[x][z]) - natural[x][z];
            }
        }

        return offsets;
    }

    /** A distância, em colunas (8 vizinhas), até a água mais perto; longe sem água, a largura da grade. */
    static int[][] waterDistance(VillageSurface.Kind[][] kinds) {
        int width = kinds.length;
        int depth = kinds[0].length;
        int far = width + depth;
        int[][] distance = new int[width][depth];

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                distance[x][z] = kinds[x][z] == VillageSurface.Kind.WATER ? 0 : far;
            }
        }

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                for (int dx = -1; dx <= 0; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if ((dx < 0 || dz < 0) && x + dx >= 0 && z + dz >= 0 && z + dz < depth) {
                            distance[x][z] = Math.min(distance[x][z], distance[x + dx][z + dz] + 1);
                        }
                    }
                }
            }
        }

        for (int x = width - 1; x >= 0; x--) {
            for (int z = depth - 1; z >= 0; z--) {
                for (int dx = 0; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if ((dx > 0 || dz > 0) && x + dx < width && z + dz >= 0 && z + dz < depth) {
                            distance[x][z] = Math.min(distance[x][z], distance[x + dx][z + dz] + 1);
                        }
                    }
                }
            }
        }

        return distance;
    }

    /** A superfície de degrau 1 do retângulo que cerca o miolo, nas coordenadas desse retângulo. */
    private static int[][] coreSurface(int[][] natural, VillageSurface.Kind[][] kinds, VillageCore core) {
        Area bounds = core.bounds();
        int width = bounds.maxX() - bounds.minX() + 1;
        int depth = bounds.maxZ() - bounds.minZ() + 1;
        int[][] subNatural = new int[width][depth];
        VillageSurface.Kind[][] subKinds = new VillageSurface.Kind[width][depth];

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                subNatural[x][z] = natural[bounds.minX() + x][bounds.minZ() + z];
                subKinds[x][z] = kinds[bounds.minX() + x][bounds.minZ() + z];
            }
        }

        return VillageSurface.smooth(subNatural, subKinds);
    }

    /** O nível da vila na coluna do miolo mais perto, menos o natural desta coluna. */
    private static int delta(int[][] natural, int[][] village, VillageCore core, int x, int z) {
        return levelNear(core, village, x, z) - natural[x][z];
    }

    /** O nível da vila na coluna do miolo mais perto. */
    private static int levelNear(VillageCore core, int[][] village, int x, int z) {
        Area bounds = core.bounds();

        return village[core.nearX(x, z) - bounds.minX()][core.nearZ(x, z) - bounds.minZ()];
    }

    /**
     * O nível da vila visto de cada coluna: a média do nível mais perto num quadrado que cresce com a distância até o miolo, de até
     * {@value #LEVEL_BLUR} blocos para cada lado. Sem ela, no meio do caminho entre duas partes da vila o nível salta de uma altura
     * para a outra numa coluna só, e o chão ganha um paredão ali (Regra 766).
     */
    private static double[][] levels(VillageCore core, int[][] village, int width, int depth) {
        long[][] sums = new long[width + 1][depth + 1];

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                sums[x + 1][z + 1] = levelNear(core, village, x, z) + sums[x][z + 1] + sums[x + 1][z] - sums[x][z];
            }
        }

        double[][] levels = new double[width][depth];

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                int side = (int) Math.min(LEVEL_BLUR, core.distance(x, z));
                int fromX = Math.max(0, x - side);
                int fromZ = Math.max(0, z - side);
                int toX = Math.min(width, x + side + 1);
                int toZ = Math.min(depth, z + side + 1);
                long sum = sums[toX][toZ] - sums[fromX][toZ] - sums[toX][fromZ] + sums[fromX][fromZ];
                levels[x][z] = (double) sum / ((toX - fromX) * (toZ - fromZ));
            }
        }

        return levels;
    }

    /** O peso desta coluna antes do desfoque: a curva da faixa vezes o amaciamento até a beira do alcance. */
    private static double rawWeight(int[][] natural, int[][] village, VillageCore core, Area reach, int x, int z) {
        int band = Math.max(MIN_WIDTH, Math.min(MAX_WIDTH, PER_STEP * Math.abs(delta(natural, village, core, x, z))));

        return (1 - smoothstep(core.distance(x, z) / band)) * smoothstep((double) reach.inset(x, z) / EDGE_FADE);
    }

    /** A curva suave de 0 a 1, achatada nas duas pontas. */
    static double smoothstep(double t) {
        double clamped = Math.max(0, Math.min(1, t));

        return clamped * clamped * (3 - 2 * clamped);
    }

    /** O peso da coluna depois do desfoque gaussiano, renormalizado onde a grade acaba. */
    private static double blurred(double[][] weight, int x, int z) {
        double sum = 0;
        double total = 0;

        for (int dx = -BLUR; dx <= BLUR; dx++) {
            for (int dz = -BLUR; dz <= BLUR; dz++) {
                int nx = x + dx;
                int nz = z + dz;

                if (nx >= 0 && nz >= 0 && nx < weight.length && nz < weight[0].length) {
                    double k = KERNEL[dx + BLUR][dz + BLUR];
                    sum += k * weight[nx][nz];
                    total += k;
                }
            }
        }

        return sum / total;
    }

    private static double[][] kernel() {
        double[][] kernel = new double[2 * BLUR + 1][2 * BLUR + 1];

        for (int dx = -BLUR; dx <= BLUR; dx++) {
            for (int dz = -BLUR; dz <= BLUR; dz++) {
                kernel[dx + BLUR][dz + BLUR] = Math.exp(-(dx * dx + dz * dz) / 2.0);
            }
        }

        return kernel;
    }
}
