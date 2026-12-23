package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.CutLimit;
import com.villagecolony.core.construction.model.GradePlan;
import com.villagecolony.core.construction.model.GradeRamps;
import com.villagecolony.core.construction.model.GradeTerraces;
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
 * {@link GradeRamps}). Guarda o que cada estrutura pede do chão em volta.
 */
final class GradeFinish {

    /** A faixa das estruturas, que corta em degraus de 1 e cede no conflito. */
    private final int[][] soft;

    /** A frente de porta e a faixa do curral, que não cedem. */
    private final int[][] firm;

    /** O que o nivelamento não mexe: a rua presa e a faixa colada na boca da mina. */
    private final boolean[][] held;

    private GradeFinish(int[][] soft, int[][] firm, boolean[][] held) {
        this.soft = soft;
        this.firm = firm;
        this.held = held;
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

        // A rua do grafo encostada na estrutura segue o perfil dela, e não a faixa (Regra 492).
        for (int x = 0; x < kinds.length; x++) {
            for (int z = 0; z < kinds[0].length; z++) {
                soft[x][z] = line[x][z] ? CutLimit.NONE : soft[x][z];
                firm[x][z] = line[x][z] ? CutLimit.NONE : firm[x][z];
            }
        }

        // Os patamares dos vãos entram só no alvo novo (Regra 592).
        // O alvo já planejado fica onde nada mudou de papel (Regra 588); a árvore segura o chão ao lado dela (Regra 589).
        int[][] settled = road.apply(GradeTerraces.settle(target, natural, kinds, held, terraces));
        int[][] standing = kept == null ? settled : kept.over(settled, roles, minX, minZ);

        GradeRamps.aroundTrees(standing, kinds, trunks);

        return GradeRamps.close(standing, kinds, soft, firm, held);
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
