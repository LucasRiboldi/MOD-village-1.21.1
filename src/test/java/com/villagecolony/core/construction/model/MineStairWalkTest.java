package com.villagecolony.core.construction.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A escadaria circular se anda a pé em toda a largura — Regra 468, ADR-079: entre duas colunas vizinhas do mesmo
 * trecho, o piso muda no máximo um bloco, e todo corte do centro para fora atravessa três colunas do anel.
 */
class MineStairWalkTest {

    @Test
    void neighbouringColumnsOfTheSameStretchDifferByAtMostOneBlock() {
        List<MineStair.Step> steps = MineStair.descent(0, 2);
        for (int first = 0; first < steps.size(); first++) {
            for (int second = first + 1; second < Math.min(steps.size(), first + MineStair.SECTORS / 2); second++) {
                MineStair.Step a = steps.get(first);
                MineStair.Step b = steps.get(second);
                for (int[] here : MineStair.columns(a.sector())) {
                    for (int[] there : MineStair.columns(b.sector())) {
                        if (Math.abs(here[0] - there[0]) + Math.abs(here[1] - there[1]) == 1) {
                            assertTrue(Math.abs(a.feet() - b.feet()) <= 1, "degrau de " + Math.abs(a.feet() - b.feet())
                                    + " blocos entre " + here[0] + "," + here[1] + " (setor " + a.sector() + ") e "
                                    + there[0] + "," + there[1] + " (setor " + b.sector() + ")");
                        }
                    }
                }
            }
        }
    }

    @Test
    void everyCutFromThePillarOutwardCrossesThreeRingColumns() {
        double inner = Math.sqrt(MineStair.PILLAR_RADIUS_SQ);
        for (int degree = 0; degree < 360; degree++) {
            double angle = Math.toRadians(degree);
            for (int lane = 0; lane < MineStair.LANES; lane++) {
                double radius = inner + 0.5 + lane;
                int dx = (int) Math.round(Math.sin(angle) * radius);
                int dz = (int) Math.round(-Math.cos(angle) * radius);
                assertTrue(MineStair.isRing(dx, dz), "faixa " + lane + " a " + degree + "° fora do anel");
            }
        }
    }
}
