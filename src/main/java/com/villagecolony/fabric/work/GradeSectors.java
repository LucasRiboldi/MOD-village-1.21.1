package com.villagecolony.fabric.work;

import com.villagecolony.core.coordination.WorkSectors;
import com.villagecolony.core.coordination.WorkSectors.Craft;

import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Qual coluna do plano de alturas cada trabalhador pega, um setor por trabalhador — Regra 611, ADR-091. A ordem do centro para
 * fora continua valendo (Regra 597), e a frente de porta e a linha que espera a calçada vêm antes de tudo, a
 * {@value WorkSectors#SPACING} blocos dos outros. Depois, no anel aberto, ele fica no setor dele, depois num setor livre, depois num setor de
 * outro a {@value WorkSectors#SPACING} blocos do dono. Só sem nada disso ele abre um setor livre num anel de fora.
 */
final class GradeSectors {

    private GradeSectors() {
    }

    /**
     * A posição na fila da coluna deste trabalhador, ou -1 sem nenhuma longe dos outros.
     *
     * @param first a primeira da fila que se pode pegar: o anel dela é o aberto
     */
    static int choose(UUID colony, UUID worker, GradeQueue queue, int first, BlockPos from, long now,
                      Predicate<int[]> waitsForPaving, Predicate<int[]> takeable) {
        List<int[]> items = queue.items();
        int open = GradeOrder.ringOf(items.get(first)[3]);
        Predicate<int[]> inRing = item -> GradeOrder.ringOf(item[3]) == open;
        Predicate<int[]> free = item -> WorkSectors.isFree(colony, Craft.GRADE, worker, item[0], item[1], now);

        Predicate<int[]> apart = item -> WorkSectors.isApart(colony, Craft.GRADE, worker, item[0], item[1], now);

        for (Predicate<int[]> near : List.<Predicate<int[]>>of(
                item -> item[3] == GradeOrder.FRONT && apart.test(item),
                inRing.and(waitsForPaving).and(apart),
                inRing.and(item -> WorkSectors.isMine(colony, Craft.GRADE, worker, item[0], item[1], now)),
                inRing.and(free),
                inRing.and(apart),
                free)) {
            // O setor é uma conta; se a coluna pode ser pegada, o mundo responde: a conta vem antes.
            Predicate<int[]> mine = near.and(takeable);
            int start = queue.first(mine);

            if (start >= 0) {
                return GradePick.nearest(items, start, from.getX(), from.getZ(), waitsForPaving, mine);
            }
        }

        return -1;
    }

    /** Se a coluna ao alcance da mão fica longe dos outros trabalhadores. */
    static boolean allows(UUID colony, UUID worker, int[] item, long now) {
        return WorkSectors.isFree(colony, Craft.GRADE, worker, item[0], item[1], now)
                || WorkSectors.isMine(colony, Craft.GRADE, worker, item[0], item[1], now);
    }
}
