package com.villagecolony.core.construction.model;

import java.util.ArrayList;
import java.util.List;

/**
 * A escadaria circular da mina — Regra 468, ADR-079.
 *
 * <p>Em volta de um pilar maciço de 7 blocos de diâmetro, um anel de degraus de 3 blocos de largura (13 de diâmetro
 * por fora). É o menor anel em que, com 24 setores por volta, duas colunas vizinhas do mesmo trecho nunca ficam a mais
 * de um bloco de altura uma da outra, nem na faixa de dentro: com o pilar de 5, a faixa de dentro tinha degraus de 2. O anel é dividido em {@value #SECTORS} setores de 15°, contados no sentido horário a partir do norte; a
 * escada desce girando nesse sentido, e todas as células de um setor têm o mesmo piso naquela passagem.
 *
 * <p>Da boca (setor 0, no nível da superfície) cada nível repete 48 setores, duas voltas: 12 descendo um bloco por
 * setor, 4 planos (um descanso), mais 12 descendo e {@value #LANDING_SECTORS} planos — o patamar do nível, de 300°,
 * dos setores {@value #LANDING_FIRST} até 0, por onde passam as quatro saídas (norte, leste, sul e oeste). O vão de 60°
 * sem patamar fica a nordeste. Assim cada nível desce {@value #LEVEL_DROP} blocos e, em toda coluna do anel, duas
 * passagens ficam pelo menos {@value #MIN_GAP} blocos uma da outra: 3 de altura livre e 1 de piso. Um patamar de uma
 * volta inteira não cabe numa escada que gira sem sair do lugar. O último nível pode descer menos, a partir de
 * {@value #SHORTEST_DROP} (Regra 692): os 48 setores são os mesmos, e o descanso do meio fica mais comprido.
 */
public final class MineStair {

    /** Setores de uma volta. */
    public static final int SECTORS = 24;

    /** Quanto a escada desce de um nível ao seguinte. */
    public static final int LEVEL_DROP = 24;

    /** O lance mais curto que ainda vira nível: o último, quando o fundo não comporta um inteiro (Regra 692). */
    public static final int SHORTEST_DROP = 12;

    /** Primeiro setor do patamar; o patamar vai até o setor 0, no sentido horário. */
    public static final int LANDING_FIRST = 5;

    /** Setores do patamar de cada nível. */
    public static final int LANDING_SECTORS = 20;

    /** Largura do anel, em colunas, do pilar para fora. */
    public static final int LANES = 3;

    /** Altura livre de cada degrau. */
    public static final int HEADROOM = MineShaft.STAIR_HEADROOM;

    /** Distância mínima, na mesma coluna, entre os pés de duas passagens: a altura livre e o piso de cima. */
    public static final int MIN_GAP = HEADROOM + 1;

    /** Raio do pilar ao quadrado: 7 de diâmetro. */
    static final int PILLAR_RADIUS_SQ = 12;

    /** Raio de fora do anel ao quadrado: 13 de diâmetro. */
    static final int OUTER_RADIUS_SQ = 42;

    /** Raio de fora do anel, em blocos a partir do centro, nos quatro rumos. */
    public static final int OUTER = 6;

    private MineStair() {
    }

    /** Um degrau: as células do setor {@code sector}, com os pés em {@code feet}. */
    public record Step(int sector, int feet, boolean landing) {
    }

    /** Se a coluna a {@code (dx, dz)} do centro é do pilar. */
    public static boolean isPillar(int dx, int dz) {
        return dx * dx + dz * dz <= PILLAR_RADIUS_SQ;
    }

    /** Se a coluna a {@code (dx, dz)} do centro é do anel de degraus. */
    public static boolean isRing(int dx, int dz) {
        int squared = dx * dx + dz * dz;
        return squared > PILLAR_RADIUS_SQ && squared <= OUTER_RADIUS_SQ;
    }

    /** O setor da coluna a {@code (dx, dz)} do centro: 0 ao norte, 6 a leste, 12 ao sul, 18 a oeste. */
    public static int sectorOf(int dx, int dz) {
        double degrees = Math.toDegrees(Math.atan2(dx, -dz));
        if (degrees < 0) {
            degrees += 360;
        }
        return Math.min(SECTORS - 1, (int) Math.floor(degrees / (360.0 / SECTORS)));
    }

    /** As colunas de cada setor, contadas uma vez: a geometria nunca muda (Regra 830). */
    private static final List<List<int[]>> COLUMNS =
            java.util.stream.IntStream.range(0, SECTORS).mapToObj(MineStair::columnsOf).toList();

    /** As colunas do anel no setor {@code sector}, como deslocamentos {@code {dx, dz}} do centro; ninguém as altera. */
    public static List<int[]> columns(int sector) {
        return COLUMNS.get(sector);
    }

    private static List<int[]> columnsOf(int sector) {
        List<int[]> columns = new ArrayList<>();
        for (int dx = -OUTER; dx <= OUTER; dx++) {
            for (int dz = -OUTER; dz <= OUTER; dz++) {
                if (isRing(dx, dz) && sectorOf(dx, dz) == sector) {
                    columns.add(new int[] {dx, dz});
                }
            }
        }
        return List.copyOf(columns);
    }

    /**
     * Os degraus da boca até o patamar do nível {@code levels}, na ordem de cavar: o setor 0 na boca e, para cada nível,
     * os 48 setores do ciclo. O patamar do nível {@code k} fica em {@code mouthFeet - k * LEVEL_DROP}.
     */
    public static List<Step> descent(int mouthFeet, int levels) {
        List<Step> steps = new ArrayList<>();
        steps.add(new Step(0, mouthFeet, false));
        for (int level = 0; level < levels; level++) {
            List<Step> leg = level(mouthFeet - level * LEVEL_DROP, LEVEL_DROP);
            steps.addAll(leg.subList(1, leg.size()));
        }
        return List.copyOf(steps);
    }

    /**
     * Os degraus de um nível que desce {@code drop} blocos a partir dos pés {@code firstFeet}: o setor 0 de partida e os
     * 48 setores do ciclo. O lance mais curto (Regra 692) tem os mesmos setores e o mesmo patamar; só o descanso do meio
     * cresce.
     */
    public static List<Step> level(int firstFeet, int drop) {
        List<Step> steps = new ArrayList<>();
        steps.add(new Step(0, firstFeet, false));
        int rest = 2 * SECTORS - LANDING_SECTORS - drop;
        int restFrom = (2 * SECTORS - LANDING_SECTORS - rest) / 2;
        int feet = firstFeet;
        for (int index = 0; index < 2 * SECTORS; index++) {
            boolean flat = index >= 2 * SECTORS - LANDING_SECTORS || (index >= restFrom && index < restFrom + rest);
            if (!flat) {
                feet--;
            }
            steps.add(new Step((index + 1) % SECTORS, feet, index >= 2 * SECTORS - LANDING_SECTORS));
        }
        return List.copyOf(steps);
    }

    /** Se o setor fica no patamar: dos setores {@value #LANDING_FIRST} a 23 e o 0. */
    public static boolean inLanding(int sector) {
        return sector == 0 || sector >= LANDING_FIRST;
    }
}
