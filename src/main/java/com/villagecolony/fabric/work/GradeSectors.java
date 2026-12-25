package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.LevelledSides;
import com.villagecolony.core.coordination.WorkSectors;
import com.villagecolony.core.coordination.WorkSectors.Craft;

import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Qual coluna do plano de alturas cada trabalhador pega, um lado de construção por trabalhador — Regra 689, ADR-095. A ordem do
 * centro para fora continua valendo (Regra 597), e a frente de porta e a linha que espera a calçada vêm antes de tudo, a
 * {@value WorkSectors#SPACING} blocos dos outros. Depois ele termina o lado dele ({@link GradeSideJobs}); sem lado, pega um livre no
 * anel aberto e, sem nenhum, num anel de fora. A coluna longe das construções, que é só de rua, segue o setor de
 * {@value WorkSectors#SIDE} blocos (Regra 611).
 */
final class GradeSectors {

    private GradeSectors() {
    }

    /**
     * A posição na fila da coluna deste trabalhador, ou -1 sem nenhuma longe dos outros.
     *
     * @param first a primeira da fila que se pode pegar: o anel dela é o aberto
     */
    static int choose(UUID colony, UUID worker, GradeSurvey.Survey survey, GradeQueue queue, int first, BlockPos from, long now,
                      Predicate<int[]> waitsForPaving, Predicate<int[]> takeable) {
        List<int[]> items = queue.items();
        int open = GradeOrder.ringOf(items.get(first)[3]);
        Predicate<int[]> inRing = item -> GradeOrder.ringOf(item[3]) == open;
        Predicate<int[]> apart = item -> WorkSectors.isApart(colony, Craft.GRADE, worker, item[0], item[1], now);
        LevelledSides.Side mine = GradeSideJobs.sideOf(colony, worker, now);
        Predicate<int[]> free = item -> {
            LevelledSides.Side side = survey.sideAt(item[0], item[1]);

            return side == null ? WorkSectors.isFree(colony, Craft.GRADE, worker, item[0], item[1], now)
                    : apart.test(item) && !GradeSideJobs.isTaken(colony, worker, side, now);
        };

        for (Predicate<int[]> near : List.<Predicate<int[]>>of(
                item -> item[3] == GradeOrder.FRONT && apart.test(item),
                inRing.and(waitsForPaving).and(free),
                item -> mine != null && mine.equals(survey.sideAt(item[0], item[1])),
                inRing.and(item -> survey.sideAt(item[0], item[1]) == null
                        && WorkSectors.isMine(colony, Craft.GRADE, worker, item[0], item[1], now)),
                inRing.and(free),
                inRing.and(item -> survey.sideAt(item[0], item[1]) == null).and(apart),
                free)) {
            // O setor é uma conta; se a coluna pode ser pegada, o mundo responde: a conta vem antes.
            Predicate<int[]> his = near.and(takeable);
            int start = queue.first(his);

            if (start >= 0) {
                return GradePick.nearest(items, start, from.getX(), from.getZ(), waitsForPaving, his);
            }
        }

        return -1;
    }

    /** Se a coluna ao alcance da mão é do lado dele ou, longe das construções, fica longe dos outros trabalhadores. */
    static boolean allows(UUID colony, UUID worker, GradeSurvey.Survey survey, int[] item, long now) {
        LevelledSides.Side side = survey.sideAt(item[0], item[1]);

        if (side != null) {
            return side.equals(GradeSideJobs.sideOf(colony, worker, now));
        }

        return WorkSectors.isFree(colony, Craft.GRADE, worker, item[0], item[1], now)
                || WorkSectors.isMine(colony, Craft.GRADE, worker, item[0], item[1], now);
    }
}
