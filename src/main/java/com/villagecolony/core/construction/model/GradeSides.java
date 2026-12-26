package com.villagecolony.core.construction.model;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * O plano de alturas por lado de construção — Regras 685 a 688, 708 e 709, ADR-095. Último passo do plano: recebe a altura que ele propõe
 * para cada coluna e decide o que vale. Puro, sem Minecraft.
 *
 * <ul>
 *   <li><b>Até onde (Regra 685):</b> a até {@value #REACH} blocos de uma construção. Mais longe só a rua muda, um bloco por
 *   coluna. O corte e o aterro terminam rentes ao chão de fora.</li>
 *   <li><b>A base inteira (Regra 686):</b> a faixa colada fica na altura da entrada, nos quatro lados, e dali o chão sobe ou desce
 *   no máximo um bloco por coluna. A rua na faixa fica a no máximo um bloco da base.</li>
 *   <li><b>O chão plano (Regra 708):</b> até {@value #FLAT} blocos dela o chão fica na mesma altura, e só depois faz degraus. Na
 *   encosta ela só encolhe o que a escada precisa para caber até {@value #REACH}, e nunca abaixo de {@value #LEAST_FLAT} (Regra 727).
 *   No vão entre duas bases a escada divide o espaço.</li>
 *   <li><b>Quando a escada não cabe (Regra 687):</b> cada base faz a escada dela até o meio do vão, e a diferença que sobra é um
 *   muro ali. O paredão do terreno que a escada não vence fica como é.</li>
 *   <li><b>O chão mantido (Regra 709):</b> a coluna em que se anda e que o plano não mexe, a do jogador, a praça (Regra 753) ou a folga da mina, segura o
 *   terreno ao lado dela: dali o corte e o aterro também seguem em degraus de 1.</li>
 *   <li><b>A frente da porta (Regra 688):</b> as colunas de {@code caps} não passam da altura dada.</li>
 *   <li><b>Nenhum degrau novo (Regra 745):</b> fora da faixa colada, o degrau que o chão de hoje não tem sai do plano
 *   ({@link GradeNewSteps}), e o chão plano encolhe ali.</li>
 * </ul>
 */
public final class GradeSides {

    /** Até quantos blocos de uma construção o chão é nivelado. */
    public static final int REACH = 16;

    /** Até quantos blocos da construção o chão fica na altura dela (Regra 708), e o mínimo na encosta. */
    static final int FLAT = 8;
    static final int LEAST_FLAT = 3;

    /** Um lado da construção; a coluna do canto é do lado de que ela está mais longe. */
    public enum Face {
        NORTH,
        SOUTH,
        WEST,
        EAST
    }

    /** O lado {@code face} da construção de número {@code base} na lista. */
    public record Side(int base, Face face) {
    }

    /**
     * Uma construção no plano.
     *
     * @param ring a largura da faixa colada, em blocos
     * @param strict se nem a rua sai da altura da faixa: o curral (Regra 612)
     * @param fronts a frente de cada porta: {x, z, altura}
     */
    public record Base(GradeCorridors.Room room, int ring, boolean strict, List<int[]> fronts) {
    }

    /** O alvo decidido e a construção dona de cada coluna. */
    public static final class Settled {
        private final int[][] target;
        private final int[][] owner;
        private final List<Base> bases;
        private final boolean[][] ground;
        private final boolean[][] fixed;

        Settled(int[][] target, int[][] owner, List<Base> bases, boolean[][] ground, boolean[][] fixed) {
            this.target = target;
            this.owner = owner;
            this.bases = List.copyOf(bases);
            this.ground = ground;
            this.fixed = fixed;
        }

        /**
         * A última conferência do plano — Regra 759: depois de todos os passos, o degrau de {@value GradeNewSteps#WALL} ou mais que
         * o chão de hoje não tem é recusado, e as colunas dele voltam na direção do chão de hoje.
         */
        public int[][] refuseWalls(int[][] last, int[][] natural, boolean[][] street) {
            return bases.isEmpty() ? last : GradeNewSteps.without(last, natural, ground, fixed, street, GradeNewSteps.WALL);
        }

        /** Quantos degraus de {@value GradeNewSteps#WALL} ou mais o plano ainda cria: o muro entre duas bases sem espaço (Regra 687). */
        public int newWalls(int[][] last, int[][] natural) {
            return GradeNewSteps.count(last, natural, ground, GradeNewSteps.WALL);
        }

        public int[][] target() {
            return target;
        }

        /** Os quatro lados de cada construção, no mundo; {@code minX} e {@code minZ} são o canto da leitura. */
        public List<LevelledSides.Side> sides(int minX, int minZ) {
            List<LevelledSides.Side> sides = new ArrayList<>();

            for (int base = 0; base < bases.size(); base++) {
                for (Face face : Face.values()) {
                    sides.add(inTheWorld(new Side(base, face), minX, minZ));
                }
            }

            return sides;
        }

        /** O lado como o registro o guarda, em colunas do mundo (Regra 690). */
        public LevelledSides.Side inTheWorld(Side side, int minX, int minZ) {
            GradeCorridors.Room room = bases.get(side.base()).room();

            return new LevelledSides.Side(minX + room.minX(), minZ + room.minZ(), minX + room.maxX(), minZ + room.maxZ(), room.level(),
                    side.face());
        }

        /** O lado de que a coluna é; nulo a mais de {@value #REACH} blocos de toda construção e dentro delas. */
        public @Nullable Side sideAt(int x, int z) {
            if (x < 0 || z < 0 || x >= owner.length || z >= owner[0].length || owner[x][z] < 0) {
                return null;
            }

            GradeCorridors.Room room = bases.get(owner[x][z]).room();
            int west = room.minX() - x;
            int east = x - room.maxX();
            int north = room.minZ() - z;
            int south = z - room.maxZ();
            int most = Math.max(Math.max(west, east), Math.max(north, south));

            return most <= 0 ? null : new Side(owner[x][z],
                    most == north ? Face.NORTH : most == south ? Face.SOUTH : most == west ? Face.WEST : Face.EAST);
        }
    }

    private final int[][] target;
    private final int[][] natural;
    private final GradePlan.Kind[][] kinds;
    private final List<Base> bases;
    private final int width;
    private final int depth;
    private final int[][] owner;
    private final int[][] away;

    private GradeSides(int[][] target, int[][] natural, GradePlan.Kind[][] kinds, List<Base> bases) {
        this.target = target;
        this.natural = natural;
        this.kinds = kinds;
        this.bases = bases;
        width = target.length;
        depth = target[0].length;
        owner = new int[width][depth];
        away = CutLimit.noAccess(width, depth);
    }

    /**
     * Decide a altura de cada coluna.
     *
     * @param target a altura que o plano propõe; não muda
     * @param natural o chão de hoje
     * @param street se a coluna é de rua
     * @param held se a coluna não é decidida aqui: ela fica com a altura proposta
     * @param walked se dá para andar na coluna, também na que o plano não mexe
     * @param caps a maior altura da coluna, ou {@link CutLimit#NONE}
     * @param trunks a altura do chão debaixo de cada tronco, ou {@link CutLimit#NONE}
     */
    public static Settled settle(int[][] target, int[][] natural, GradePlan.Kind[][] kinds, boolean[][] street,
                                 boolean[][] held, boolean[][] walked, int[][] caps, int[][] trunks,
                                 List<Base> bases) {
        GradeSides sides = new GradeSides(target, natural, kinds, bases);

        sides.share();

        // Sem construção nenhuma não há lado: vale a altura proposta.
        if (bases.isEmpty()) {
            return new Settled(target, sides.owner, bases, sides.ground(walked), sides.fixed(held, caps));
        }

        int[][] decided = sides.decide(street, held, walked, caps, trunks);
        boolean[][] ground = sides.ground(walked);
        boolean[][] fixed = sides.fixed(held, caps);

        return new Settled(GradeNewSteps.without(decided, natural, ground, fixed, street), sides.owner, bases, ground, fixed);
    }

    /** As colunas cujo degrau conta: a que o plano decide e a mantida em que se anda. */
    private boolean[][] ground(boolean[][] walked) {
        boolean[][] ground = new boolean[width][depth];

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                ground[x][z] = kinds[x][z] != GradePlan.Kind.OUT || walked[x][z];
            }
        }

        return ground;
    }

    /** As colunas que ficam na altura decidida: a que não é decidida aqui, a faixa colada, a frente de porta e a de teto baixo. */
    private boolean[][] fixed(boolean[][] held, int[][] caps) {
        int[][] rings = rings(held);
        boolean[][] fixed = new boolean[width][depth];

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                fixed[x][z] = kinds[x][z] == GradePlan.Kind.OUT || held[x][z] || away[x][z] == 0 || rings[x][z] != CutLimit.NONE
                        || natural[x][z] > caps[x][z];
            }
        }

        return fixed;
    }

    /** A construção mais perto de cada coluna; à mesma distância, a mais baixa. */
    private void share() {
        for (int[] row : owner) {
            java.util.Arrays.fill(row, -1);
        }

        for (int i = 0; i < bases.size(); i++) {
            GradeCorridors.Room room = bases.get(i).room();

            for (int x = Math.max(0, room.minX() - REACH); x <= Math.min(width - 1, room.maxX() + REACH); x++) {
                for (int z = Math.max(0, room.minZ() - REACH); z <= Math.min(depth - 1, room.maxZ() + REACH); z++) {
                    int distance = GradeTerraces.distance(room, x, z);

                    if (distance < away[x][z] || (distance == away[x][z]
                            && room.level() < bases.get(owner[x][z]).room().level())) {
                        away[x][z] = distance;
                        owner[x][z] = i;
                    }
                }
            }
        }
    }

    private int[][] decide(boolean[][] street, boolean[][] held, boolean[][] walked, int[][] caps, int[][] trunks) {
        int[][] rings = rings(held);
        int[][] ceilings = new int[width][depth];
        int[][] outside = CutLimit.noAccess(width, depth);

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                ceilings[x][z] = Math.min(rings[x][z], caps[x][z]);
                outside[x][z] = owner[x][z] < 0 && kinds[x][z] != GradePlan.Kind.OUT ? natural[x][z] : CutLimit.NONE;
            }
        }

        int[][] low = GradeSpread.spread(negated(rings), kinds, -1);
        int[][] high = GradeSpread.spread(ceilings, kinds, 1);
        int[][] lowOutside = GradeSpread.spread(negated(outside), kinds, -1);
        int[][] highOutside = GradeSpread.spread(outside, kinds, 1);
        int[][] lowKept = GradeSpread.spread(besideKept(walked, -1), kinds, -1);
        int[][] highKept = GradeSpread.spread(besideKept(walked, 1), kinds, 1);
        boolean[][] cliff = new boolean[width][depth];

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                cliff[x][z] = low[x][z] <= high[x][z] && (Math.max(low[x][z], lowKept[x][z]) > highOutside[x][z]
                        || Math.min(high[x][z], highKept[x][z]) < lowOutside[x][z]);
            }
        }

        int[][] stairs = stairs(cliff, yard(held, cliff, trunks, lowOutside, highOutside));
        int[][] settled = new int[width][depth];

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                int ground = natural[x][z];

                if (kinds[x][z] == GradePlan.Kind.OUT || held[x][z] || away[x][z] == 0) {
                    settled[x][z] = target[x][z];
                    continue;
                }
                if (owner[x][z] < 0) {
                    settled[x][z] = street[x][z] && Math.abs(target[x][z] - ground) == 1 ? target[x][z] : ground;
                    continue;
                }

                // Nem o aterro nem o corte passam do que chega em degraus de 1 ao chão de fora e ao mantido.
                int wanted = stairs[x][z] > ground
                        ? Math.min(stairs[x][z], Math.max(ground, Math.min(highOutside[x][z], highKept[x][z])))
                        : Math.max(stairs[x][z], Math.min(ground, Math.max(lowOutside[x][z], lowKept[x][z])));

                if (rings[x][z] != CutLimit.NONE) {
                    int loose = street[x][z] && !bases.get(owner[x][z]).strict() ? 1 : 0;

                    settled[x][z] = Math.clamp(wanted, rings[x][z] - loose, rings[x][z] + loose);
                } else if (low[x][z] > high[x][z]) {
                    settled[x][z] = fromTheBase(x, z, Math.floorDiv(low[x][z] + high[x][z], 2));
                } else {
                    settled[x][z] = cliff[x][z] ? ground : Math.clamp(wanted, low[x][z], high[x][z]);
                }

                settled[x][z] = Math.min(settled[x][z], caps[x][z]);
            }
        }

        return settled;
    }

    /**
     * Até onde a coluna ao lado do chão mantido pode ir, um bloco abaixo ({@code step} -1) ou acima (1) dele — Regra 709. Só
     * vale onde se passa de uma para a outra hoje: o bloco solto que o jogador deixou não segura o terreno em volta.
     */
    private int[][] besideKept(boolean[][] walked, int step) {
        int[][] beside = new int[width][depth];

        for (int x = 0; x < width; x++) {
            java.util.Arrays.fill(beside[x], step * CutLimit.NONE);

            for (int z = 0; z < depth; z++) {
                for (int[] side : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    int keptX = x + side[0];
                    int keptZ = z + side[1];

                    if (keptX < 0 || keptZ < 0 || keptX >= width || keptZ >= depth || !walked[keptX][keptZ]
                            || kinds[keptX][keptZ] != GradePlan.Kind.OUT || Math.abs(natural[keptX][keptZ] - natural[x][z]) > 1) {
                        continue;
                    }

                    int reach = natural[keptX][keptZ] + step;

                    beside[x][z] = step < 0 ? Math.max(beside[x][z], reach) : Math.min(beside[x][z], reach);
                }
            }
        }

        return beside;
    }

    /**
     * O chão plano em volta de cada construção, na altura da base dela, e {@link CutLimit#NONE} no resto — Regra 708. São
     * {@value #FLAT} blocos, também na encosta: ela só encolhe quando a escada de degraus de 1 não cabe no que sobra até {@value #REACH},
     * e nunca abaixo de {@value #LEAST_FLAT} (Regra 727). O chão que segura uma árvore mais alta fica fora dela (Regra 589).
     */
    private int[][] yard(boolean[][] held, boolean[][] cliff, int[][] trunks, int[][] lowOutside, int[][] highOutside) {
        int[][] yard = CutLimit.noAccess(width, depth);
        int[][] roots = CutLimit.noAccess(width, depth);

        for (int[] row : roots) {
            java.util.Arrays.fill(row, -CutLimit.NONE);
        }

        GradeRamps.aroundTrees(roots, kinds, trunks);
        roots = GradeSpread.spread(roots, kinds, -1);

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                if (owner[x][z] < 0 || away[x][z] == 0 || kinds[x][z] == GradePlan.Kind.OUT || held[x][z] || cliff[x][z]) {
                    continue;
                }

                int level = bases.get(owner[x][z]).room().level();
                int toTheEdge = REACH + 1 - away[x][z];
                int drop = Math.max(lowOutside[x][z] - level, level - highOutside[x][z]) + toTheEdge;
                int flat = Math.clamp(REACH + 1 - (long) drop, LEAST_FLAT, FLAT);

                if (away[x][z] <= flat && roots[x][z] <= level) {
                    yard[x][z] = level;
                }
            }
        }

        return yard;
    }

    /**
     * A altura proposta, com a faixa plana de {@code yard}, em degraus de 1 dentro dos lados: a média do maior relevo assim
     * abaixo dela e do menor acima.
     */
    private int[][] stairs(boolean[][] cliff, int[][] yard) {
        GradePlan.Kind[][] inside = new GradePlan.Kind[width][depth];

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                inside[x][z] = owner[x][z] < 0 || cliff[x][z] ? GradePlan.Kind.OUT : kinds[x][z];
            }
        }

        int[][] wanted = new int[width][];

        for (int x = 0; x < width; x++) {
            wanted[x] = target[x].clone();
        }

        GradeRamps.between(wanted, inside, yard);

        int[][] cut = GradeSpread.spread(wanted, inside, 1);
        int[][] fill = GradeSpread.spread(wanted, inside, -1);

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                cut[x][z] = Math.floorDiv(cut[x][z] + fill[x][z], 2);
            }
        }

        return cut;
    }

    /** A altura {@code middle} até onde a escada da construção dona chega nesta coluna. */
    private int fromTheBase(int x, int z, int middle) {
        Base base = bases.get(owner[x][z]);
        int steps = Math.max(0, away[x][z] - base.ring());

        return Math.clamp(middle, base.room().level() - steps, base.room().level() + steps);
    }

    /** A altura da faixa colada em cada construção, em degraus até as portas dela, e {@link CutLimit#NONE} no resto. */
    private int[][] rings(boolean[][] held) {
        int[][] rings = CutLimit.noAccess(width, depth);

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                if (owner[x][z] < 0 || away[x][z] == 0 || kinds[x][z] == GradePlan.Kind.OUT || held[x][z]) {
                    continue;
                }

                Base base = bases.get(owner[x][z]);

                if (away[x][z] <= base.ring()) {
                    int height = base.room().level();

                    for (int[] front : base.fronts()) {
                        int steps = Math.abs(front[0] - x) + Math.abs(front[1] - z);

                        height = Math.clamp(height, front[2] - steps, front[2] + steps);
                    }

                    rings[x][z] = height;
                }
            }
        }

        for (Base base : bases) {
            for (int[] front : base.fronts()) {
                if (front[0] >= 0 && front[1] >= 0 && front[0] < width && front[1] < depth) {
                    rings[front[0]][front[1]] = front[2];
                }
            }
        }

        return rings;
    }

    /** A mesma grade com o "sem altura" do lado de baixo, para espalhar o maior. */
    private static int[][] negated(int[][] seeds) {
        int[][] below = new int[seeds.length][seeds[0].length];

        for (int x = 0; x < seeds.length; x++) {
            for (int z = 0; z < seeds[0].length; z++) {
                below[x][z] = seeds[x][z] == CutLimit.NONE ? -CutLimit.NONE : seeds[x][z];
            }
        }

        return below;
    }
}
