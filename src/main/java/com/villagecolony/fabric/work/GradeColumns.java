package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.GradePlan;
import com.villagecolony.core.construction.model.GradeSteps;
import com.villagecolony.fabric.integration.ActiveArea;
import com.villagecolony.fabric.world.ColonyDay;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

/**
 * Uma coluna da fila do plano de alturas no mundo: se ainda está fora do alvo, se o terreno a recusa e até onde ela vai
 * agora sem criar degrau maior que o do plano ao lado de chão em que se anda (Regras 600 e 687). Cada item é {x, z, alvo, ordem, linha}.
 */
final class GradeColumns {

    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private GradeColumns() {
    }

    static int topOf(ServerWorld world, int x, int z) {
        return world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
    }

    static boolean pending(ServerWorld world, int[] item) {
        return world.isChunkLoaded(item[0] >> 4, item[1] >> 4) && topOf(world, item[0], item[1]) != item[2];
    }

    /** Se o item da fila é coluna de rua, que anda com o caminho em cima (Regras 443 e 543). */
    static boolean onLine(int[] item) {
        return item.length > 4 && item[4] == 1;
    }

    /**
     * Se a coluna fora do alvo não pode ser nivelada hoje: além da área ativa (Regra 567), topo que não é chão natural ou
     * uma recusa da Regra 156. A frente de porta marcada na parede e a coluna que ganhou um bloco depois da leitura ficam de
     * fora antes de o Zelador andar (Regra 441).
     */
    static boolean refused(ServerWorld world, GradeSurvey.Survey survey, int[] item) {
        if (!ActiveArea.covers(world, item[0], item[1])) {
            return true;
        }

        int top = topOf(world, item[0], item[1]);

        return !GroundSmoothing.movable(world.getBlockState(new BlockPos(item[0], top, item[1])), onLine(item))
                || GroundSmoothing.refusal(world, item[0], item[1], top, item[2],
                        survey.opensPassage(item[0], item[1])) != null;
    }

    /** Se um Zelador pode mexer na coluna agora: fora do alvo, aceita pelo terreno e sem esperar as vizinhas (Regra 600). */
    static boolean doable(ServerWorld world, GradeSurvey.Survey survey, int[] item) {
        return pending(world, item) && !refused(world, survey, item)
                && reach(world, survey, item) != topOf(world, item[0], item[1]);
    }

    /** A altura a que a coluna vai agora; a de hoje quando ela espera as vizinhas (Regra 600). */
    static int reach(ServerWorld world, GradeSurvey.Survey survey, int[] item) {
        int[] heights = new int[SIDES.length];
        int count = 0;
        int most = 1;

        for (int[] side : SIDES) {
            int x = item[0] + side[0];
            int z = item[1] + side[1];

            if (!survey.isWalked(x, z) || !world.isChunkLoaded(x >> 4, z >> 4)) {
                continue;
            }

            heights[count++] = topOf(world, x, z);

            // O degrau que o próprio plano pede pode nascer: o muro no meio do vão (Regra 687) e a frente de porta, que fica na
            // altura da porta mesmo ao lado do que o nivelamento não mexe.
            if (survey.kind(x, z) != GradePlan.Kind.OUT) {
                most = Math.max(most, Math.abs(item[2] - survey.target(x, z)));
            } else if (survey.isFront(item[0], item[1])) {
                most = Math.max(most, Math.abs(item[2] - heights[count - 1]));
            }
        }

        return GradeSteps.reach(topOf(world, item[0], item[1]), item[2], Arrays.copyOf(heights, count), most);
    }

    /** Leva a coluna até onde ela vai agora; falso quando nada mudou. */
    static boolean step(ServerWorld world, GradeSurvey.Survey survey, int[] item) {
        int top = topOf(world, item[0], item[1]);

        GradeReadings.changed(item[0], item[1]);

        return GroundSmoothing.column(world, item[0], item[1], top, reach(world, survey, item), "plano_alturas", onLine(item),
                survey.opensPassage(item[0], item[1]));
    }

    /** A coluna que chegou ao alvo sai da fila e descansa (Regra 790); a que espera as vizinhas continua nela (Regra 600). */
    static void finish(ServerWorld world, GradeQueue queue, int[] item) {
        if (!pending(world, item)) {
            GradeNotes.settled(queue.colonyId(), item[0], item[1], item[2], ColonyDay.of(world));
            queue.finish(item[0], item[1]);
        }
    }

    /** Voltas na fila até {@code columns} colunas mexidas ou até nada mais andar: uma camada libera a seguinte (Regra 600). */
    static int apply(ServerWorld world, GradeSurvey.Survey survey, GradeQueue queue, int columns, Predicate<int[]> wanted) {
        int done = 0;
        boolean moved = true;

        while (moved && done < columns) {
            moved = false;

            for (int[] item : List.copyOf(queue.items().subList(queue.next(), queue.items().size()))) {
                if (done >= columns) {
                    break;
                }
                if (wanted.test(item) && pending(world, item) && step(world, survey, item)) {
                    finish(world, queue, item);
                    done++;
                    moved = true;
                }
            }
        }

        return done;
    }
}
