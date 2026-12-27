package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.CutLimit;
import com.villagecolony.core.construction.model.GradePlan;
import com.villagecolony.core.construction.model.GradeRamps;
import com.villagecolony.core.construction.model.GradeSides;
import com.villagecolony.core.construction.model.GradeSquares;
import com.villagecolony.core.construction.model.GradeTerraces;
import com.villagecolony.core.construction.model.GradeValleys;
import com.villagecolony.core.construction.model.KeptGrade;
import com.villagecolony.fabric.integration.TreeClearing;
import net.minecraft.block.BlockState;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;

import java.util.List;

/**
 * O acabamento do alvo do plano de alturas ({@link GradeSurvey}): o limite de corte (Regra 556, {@link CutLimit}), os
 * patamares entre estruturas (Regra 592, {@link GradeTerraces}) e o fecho em rampa de degrau 1 (Regras 586, 587 e 589,
 * {@link GradeRamps}). Depois, a forma: vales, bordas retas e chão do jogador ({@link #shape}). Guarda o que cada estrutura pede do chão em volta.
 */
final class GradeFinish {

    /** A faixa das estruturas, que corta em degraus de 1 e cede no conflito. */
    private final int[][] soft;

    /** A frente de porta e a faixa do curral, que não cedem. */
    private final int[][] firm;

    /** O que o nivelamento não mexe: a rua presa e a faixa colada na boca da mina. */
    private final boolean[][] held;

    /** As colunas que já estavam no alvo do plano anterior: a forma final não as move (Regra 651). */
    private boolean[][] ready;

    private GradeFinish(int[][] soft, int[][] firm, boolean[][] held) {
        this.soft = soft;
        this.firm = firm;
        this.held = held;
        this.ready = new boolean[held.length][held[0].length];
    }

    static GradePlan.Kind[][] copyOf(GradePlan.Kind[][] kinds) {
        GradePlan.Kind[][] copy = new GradePlan.Kind[kinds.length][];

        for (int x = 0; x < kinds.length; x++) {
            copy[x] = kinds[x].clone();
        }

        return copy;
    }

    /**
     * Lê o que {@link GradeAnchors} pôs no plano.
     *
     * @param before o papel das colunas antes das estruturas
     * @param guarded a folga da boca da mina, onde só se corta (Regra 544)
     * @param pens os currais, com a faixa que não cede: chão mais alto na cerca deixa o animal e o aldeão pularem
     */
    static GradeFinish of(GradePlan.Kind[][] before, GradePlan.Kind[][] kinds, int[][] anchors, boolean[][] fronts,
                          boolean[][] guarded, List<BlockBox> pens, int minX, int minZ) {
        int width = kinds.length;
        int depth = kinds[0].length;
        int[][] soft = GradeRamps.none(width, depth);
        int[][] firm = GradeRamps.none(width, depth);
        boolean[][] held = new boolean[width][depth];

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                boolean anchor = kinds[x][z] == GradePlan.Kind.ANCHOR;

                held[x][z] = anchor && !fronts[x][z] && (before[x][z] == GradePlan.Kind.ANCHOR || guarded[x][z]);

                if (fronts[x][z] || (anchor && before[x][z] != GradePlan.Kind.ANCHOR)) {
                    soft[x][z] = anchors[x][z];
                }
                if (fronts[x][z] || (soft[x][z] != CutLimit.NONE && beside(pens, x + minX, z + minZ))) {
                    firm[x][z] = anchors[x][z];
                }
            }
        }

        return new GradeFinish(soft, firm, held);
    }

    /** As colunas que o passo dos lados não decide (ADR-095): o que o nivelamento não mexe e o chão do jogador. */
    boolean[][] fixed(boolean[][] opened) {
        boolean[][] fixed = new boolean[held.length][held[0].length];

        for (int x = 0; x < held.length; x++) {
            for (int z = 0; z < held[0].length; z++) {
                fixed[x][z] = held[x][z] || opened[x][z];
            }
        }

        return fixed;
    }

    /** As colunas que não cedem à rua do grafo: a frente de porta e a faixa do curral (Regra 612). */
    boolean[][] stuck() {
        boolean[][] stuck = new boolean[firm.length][firm[0].length];

        for (int x = 0; x < firm.length; x++) {
            for (int z = 0; z < firm[0].length; z++) {
                stuck[x][z] = firm[x][z] != CutLimit.NONE;
            }
        }

        return stuck;
    }

    /**
     * Põe a faixa plana das estruturas ({@link GradeTerraces#yard}) no que elas pedem — Regra 613: ela cede no conflito, não
     * sobe chão mais de {@value GradeTerraces#MOST} blocos, e a rua do grafo passa por ela no perfil dela.
     */
    void flatten(int[][] yard, int[][] natural, GradePlan.Kind[][] kinds, boolean[][] line) {
        for (int x = 0; x < yard.length; x++) {
            for (int z = 0; z < yard[0].length; z++) {
                if (yard[x][z] != GradeTerraces.NONE && soft[x][z] == CutLimit.NONE && kinds[x][z] != GradePlan.Kind.OUT
                        && !line[x][z] && !held[x][z] && natural[x][z] >= yard[x][z] - GradeTerraces.MOST) {
                    soft[x][z] = yard[x][z];
                }
            }
        }
    }

    private static boolean beside(List<BlockBox> pens, int x, int z) {
        int ring = GradeAnchors.LARGE_PEN_RING;

        return pens.stream().anyMatch(pen -> x >= pen.getMinX() - ring && x <= pen.getMaxX() + ring
                && z >= pen.getMinZ() - ring && z <= pen.getMaxZ() + ring);
    }

    /**
     * O alvo sem corte abaixo do chão em volta, menos na encosta que leva a uma estrutura ou a um corredor, e em rampa.
     *
     * @param kept o plano anterior, ou nulo na primeira leitura
     * @param trunks a altura do chão debaixo de cada tronco ({@link #trunks})
     * @param roles recebe o papel de cada coluna, para a leitura seguinte
     * @param road alisa a rua do grafo sobre os patamares
     * @param terraces a altura do patamar de cada coluna de vão ({@link GradeTerraces#levels})
     */
    int[][] finish(int[][] target, int[][] natural, GradePlan.Kind[][] kinds, boolean[][] line, GradePlan plan,
                   @org.jspecify.annotations.Nullable KeptGrade kept, int[][] roles, int[][] trunks, int minX, int minZ,
                   java.util.function.UnaryOperator<int[][]> road, int[][] terraces) {
        boolean[][] soil = new boolean[kinds.length][kinds[0].length];

        for (int x = 0; x < kinds.length; x++) {
            for (int z = 0; z < kinds[0].length; z++) {
                soil[x][z] = kinds[x][z] != GradePlan.Kind.OUT;
                roles[x][z] = soil[x][z] && !held[x][z] ? KeptGrade.role(soft[x][z], line[x][z]) : KeptGrade.OUT;
                soft[x][z] = Math.min(soft[x][z], plan.corridor(x, z));
            }
        }

        CutLimit.apply(natural, target, soil, CutLimit.access(soft, kinds));

        // A rua do grafo encostada na estrutura segue o perfil dela, e não a faixa (Regra 492); a do curral desce a ele (Regra 612).
        for (int x = 0; x < kinds.length; x++) {
            for (int z = 0; z < kinds[0].length; z++) {
                soft[x][z] = line[x][z] ? CutLimit.NONE : soft[x][z];
            }
        }

        // Os patamares dos vãos entram só no alvo novo (Regra 592).
        // O alvo já planejado fica onde nada mudou de papel (Regra 588); a árvore segura o chão ao lado dela (Regra 589).
        int[][] settled = road.apply(GradeTerraces.settle(target, natural, kinds, held, terraces));
        int[][] standing = kept == null ? settled : kept.over(settled, roles, natural, minX, minZ);

        ready = kept == null ? ready : kept.ready(roles, natural, minX, minZ);

        GradeRamps.aroundTrees(standing, kinds, trunks);

        return GradeRamps.close(standing, kinds, soft, firm, held);
    }

    /**
     * A forma final do alvo já em rampa: o vale longe das casas fica como é (Regra 598), as bordas seguem a grade de 4 em 4
     * (Regra 599) e o chão do jogador muda só até dar passagem (Regra 603). Chamado depois de {@link #finish}.
     *
     * @param near se a coluna está a até {@link GradeSides#REACH} blocos de uma estrutura
     * @param small se a coluna é de buraco ou calombo pequeno
     * @param opened as colunas do jogador que o plano mexe
     * @param terraces a altura do patamar de cada coluna de vão ({@link GradeTerraces#levels})
     */
    int[][] shape(int[][] closed, int[][] natural, GradePlan.Kind[][] kinds, boolean[][] line, int[][] trunks,
                  boolean[][] near, boolean[][] small, boolean[][] opened, int[][] terraces, int minX, int minZ) {
        int width = kinds.length;
        int depth = kinds[0].length;
        int[][] target = GradeValleys.leave(closed, natural, kinds, near, small);
        int[][] low = new int[width][depth];
        int[][] high = new int[width][depth];
        int[][] beside = GradeRamps.none(width, depth);

        for (int[] row : beside) {
            java.util.Arrays.fill(row, Integer.MIN_VALUE);
        }
        GradeRamps.aroundTrees(beside, kinds, trunks);

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                boolean kept = held[x][z] || ready[x][z] || line[x][z] || opened[x][z] || soft[x][z] != CutLimit.NONE
                        || firm[x][z] != CutLimit.NONE;

                low[x][z] = kept ? target[x][z] : beside[x][z];
                high[x][z] = kept ? target[x][z] : near[x][z] || small[x][z] ? Integer.MAX_VALUE
                        : Math.max(target[x][z], natural[x][z] + GradeValleys.MOST_FILL);
            }
        }

        int[][] shaped = GradeSquares.straighten(target, kinds, low, high, terraces, minX, minZ);

        GradePlayerColumns.least(shaped, natural, kinds, opened);

        return shaped;
    }

    /** As colunas a até {@link GradeSides#REACH} blocos de uma estrutura (Regra 685). */
    static boolean[][] near(List<BlockBox> structures, int width, int depth, int minX, int minZ) {
        boolean[][] near = new boolean[width][depth];

        for (BlockBox box : structures) {
            GradeOrder.mark(near, box.getMinX() - minX - GradeSides.REACH, box.getMinZ() - minZ - GradeSides.REACH,
                    box.getMaxX() - minX + GradeSides.REACH, box.getMaxZ() - minZ + GradeSides.REACH);
        }

        return near;
    }

    /** A altura do chão debaixo do tronco de cada árvore da caixa, ou {@link CutLimit#NONE} (Regra 589). */
    static int[][] trunks(ServerWorld world, GradePlan.Kind[][] kinds, int[][] natural, int minX, int minZ) {
        int[][] trunks = GradeRamps.none(kinds.length, kinds[0].length);

        for (int x = 0; x < kinds.length; x++) {
            for (int z = 0; z < kinds[0].length; z++) {
                BlockPos top = new BlockPos(x + minX, natural[x][z], z + minZ);

                if (kinds[x][z] == GradePlan.Kind.OUT && world.isChunkLoaded(top.getX() >> 4, top.getZ() >> 4)
                        && TreeClearing.isTree(world.getBlockState(top))) {
                    trunks[x][z] = under(world, top);
                }
            }
        }

        return trunks;
    }

    private static int under(ServerWorld world, BlockPos top) {
        for (int depth = 1; depth <= TreeClearing.TALL; depth++) {
            BlockPos at = top.down(depth);
            BlockState state = world.getBlockState(at);

            if (GroundSmoothing.isGround(world, at, state)) {
                return at.getY();
            }
            if (!TreeClearing.isTree(state) && !state.isIn(BlockTags.LEAVES) && !state.isReplaceable()) {
                return CutLimit.NONE;
            }
        }

        return CutLimit.NONE;
    }
}
