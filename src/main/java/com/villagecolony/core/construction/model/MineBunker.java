package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;

import java.util.ArrayList;
import java.util.List;

/**
 * O bunker da mina — Regra 434, ADR-077: uma sala escondida atrás de uma parede de salão, com porta no meio, tocha no
 * fundo e lugar para {@value #BEDS} camas, duas de cada lado, com a cabeceira para o fundo.
 *
 * <p>{@code wall} é a última coluna do salão nessa parede (a mesma da espinha, {@link MineSpine}); {@code side} aponta
 * para fora do salão. A fileira 1 é a porta (só a pista do meio, dois de altura); a sala vai da fileira 2 à
 * {@value #ROWS}, três pistas, {@value MineShaft#HEADROOM} de altura.
 */
public record MineBunker(ColonyPos wall, Side side) {

    /** Até onde a sala vai, contando a fileira da porta. */
    public static final int ROWS = 7;

    /** Camas que cabem: uma por ramal da mina. */
    public static final int BEDS = Mine.ARMS;

    /** De quantos em quantos níveis há bunker: o terceiro, o sexto… (36 blocos de descida, Regra 434). */
    public static final int EVERY_LEVELS = 3;

    /** Se o salão principal deste nível (0 é o primeiro) tem bunker. */
    public static boolean atLevel(int levelsDown) {
        return levelsDown >= 0 && (levelsDown + 1) % EVERY_LEVELS == 0;
    }

    /** A sala como galeria reta, para conferir a folga com o mesmo critério da rede. */
    public MineRound.Gallery asGallery() {
        return new MineRound.Gallery(side, ROWS);
    }

    /** As duas células da porta: o pé e a cabeça. */
    public List<ColonyPos> door() {
        return List.of(asGallery().cell(wall, 1, 0, 0), asGallery().cell(wall, 1, 0, 1));
    }

    /** As células abertas da sala, sem a porta. */
    public List<ColonyPos> room() {
        List<ColonyPos> cells = new ArrayList<>();
        for (int row = 2; row <= ROWS; row++) {
            for (int lane = -1; lane <= 1; lane++) {
                for (int height = 0; height < MineShaft.HEADROOM; height++) {
                    cells.add(asGallery().cell(wall, row, lane, height));
                }
            }
        }
        return List.copyOf(cells);
    }

    /** O pé da cama {@code slot} (0 a {@value #BEDS} - 1): a cabeceira fica um bloco adiante, no rumo {@code side}. */
    public ColonyPos bedFoot(int slot) {
        if (slot < 0 || slot >= BEDS) {
            throw new IllegalArgumentException("Bunker bed slot: " + slot);
        }
        int lane = slot % 2 == 0 ? -1 : 1;
        int row = slot < 2 ? ROWS - 1 : ROWS - 3;
        return asGallery().cell(wall, row, lane, 0);
    }

    /** A cabeceira da cama {@code slot}: onde o Vanilla registra a cama. */
    public ColonyPos bedHead(int slot) {
        ColonyPos foot = bedFoot(slot);
        return new ColonyPos(foot.x() + side.offsetX(), foot.y(), foot.z() + side.offsetZ());
    }

    /** A tocha: no meio do fundo, à altura da cabeça, presa na rocha além da última fileira. */
    public ColonyPos torch() {
        return asGallery().cell(wall, ROWS, 0, 1);
    }

    /** Se a posição é da sala, da porta ou de uma cama. */
    public boolean contains(ColonyPos cell) {
        return door().contains(cell) || room().contains(cell);
    }
}
