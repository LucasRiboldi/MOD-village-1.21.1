package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** As linhas das ruas paralelas da malha: a conta pura, sem traçar nenhuma ({@link CityStreets} traça). */
final class StreetParallels {

    private StreetParallels() {
    }

    /**
     * As ruas paralelas que nascem e o comprimento que cada braço precisa ter. Cada entrada, da mais perto do centro para a
     * mais longe, fica com a linha mais perto: um braço, ou uma paralela já nascida. A mais de {@value CityStreets#SPUR_REACH} blocos
     * de todas, nasce a paralela na linha múltipla de {@value CityStreets#BLOCK} mais perto dela, e o braço que a cruza vai até ela.
     *
     * @return por linha ({eixo, deslocamento}: eixo 0 corre ao longo da x, eixo 1 ao longo da z), o trecho {de, até}
     *         ao longo dela, contado do braço que a cruza
     */
    static Map<List<Integer>, int[]> of(ColonyPos hub, Collection<ColonyPos> fronts, int[] need) {
        Map<List<Integer>, int[]> parallels = new java.util.TreeMap<>(Comparator.comparing((List<Integer> line) -> line.get(0))
                .thenComparing(line -> line.get(1)));

        for (ColonyPos front : CityStreets.nearestFirst(hub, fronts)) {
            int dx = front.x() - hub.x();
            int dz = front.z() - hub.z();

            if (dx == 0 && dz == 0) {
                continue;
            }

            List<Integer> best = null;
            int gap = Math.min(Math.abs(dx), Math.abs(dz));

            for (List<Integer> line : parallels.keySet()) {
                int off = Math.abs((line.get(0) == 0 ? dz : dx) - line.get(1));

                if (off < gap) {
                    gap = off;
                    best = line;
                }
            }

            if (best == null && gap > CityStreets.SPUR_REACH) {
                best = nearestGridLine(dx, dz);
            }

            if (best == null) {
                int side = CityStreets.sideOf(dx, dz);

                need[side] = Math.max(need[side], CityStreets.along(side, dx, dz));
                continue;
            }

            int offset = best.get(1);
            int[] span = parallels.computeIfAbsent(best, ignored -> new int[2]);
            int at = best.get(0) == 0 ? dx : dz;

            span[0] = Math.min(span[0], at);
            span[1] = Math.max(span[1], at);

            int cross = best.get(0) == 0 ? (offset > 0 ? 2 : 3) : (offset > 0 ? 0 : 1);

            need[cross] = Math.max(need[cross], Math.abs(offset));
        }

        return parallels;
    }

    /** A linha múltipla de {@value CityStreets#BLOCK} mais perto, fora dos braços; no empate, a que corre ao longo da x. */
    private static List<Integer> nearestGridLine(int dx, int dz) {
        int alongX = Math.round((float) dz / CityStreets.BLOCK) * CityStreets.BLOCK;
        int alongZ = Math.round((float) dx / CityStreets.BLOCK) * CityStreets.BLOCK;
        int offX = alongX == 0 ? Integer.MAX_VALUE : Math.abs(dz - alongX);
        int offZ = alongZ == 0 ? Integer.MAX_VALUE : Math.abs(dx - alongZ);

        return offX <= offZ ? List.of(0, alongX) : List.of(1, alongZ);
    }
}
