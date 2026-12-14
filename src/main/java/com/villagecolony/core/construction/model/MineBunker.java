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
 * última fileira da planta, com três pistas e {@value MineShaft#HEADROOM} blocos de altura.
 */
public record MineBunker(ColonyPos wall, Side side, Plan plan) {

    /** Planta local da Regra 434. O nome identifica a versão no registro da mina. */
    public enum Plan {
        ROOM_V1(7, 1, 3);

        public final int lastRow;
        public final int halfWidth;
        public final int height;

        Plan(int lastRow, int halfWidth, int height) {
            this.lastRow = lastRow;
            this.halfWidth = halfWidth;
            this.height = height;
        }
    }

    public MineBunker(ColonyPos wall, Side side) {
        this(wall, side, Plan.ROOM_V1);
    }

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
        return new MineRound.Gallery(side, plan.lastRow);
    }

    /** As duas células da porta: o pé e a cabeça. */
    public List<ColonyPos> door() {
        return List.of(asGallery().cell(wall, 1, 0, 0), asGallery().cell(wall, 1, 0, 1));
    }

    /** As células abertas da sala, sem a porta. */
    public List<ColonyPos> room() {
        List<ColonyPos> cells = new ArrayList<>();
        for (int row = 2; row <= plan.lastRow; row++) {
            for (int lane = -plan.halfWidth; lane <= plan.halfWidth; lane++) {
                for (int height = 0; height < plan.height; height++) {
                    cells.add(asGallery().cell(wall, row, lane, height));
                }
            }
        }
        return List.copyOf(cells);
    }

    /** Contorno completo, incluindo cantos, piso, teto e moldura da porta (ADR-077). */
    public List<ColonyPos> shell() {
        List<ColonyPos> blocks = new ArrayList<>();
        MineRound.Gallery axis = asGallery();
        int edge = plan.halfWidth + 1;
        for (int row = 1; row <= plan.lastRow + 1; row++) {
            for (int lane = -edge; lane <= edge; lane++) {
                for (int height = -1; height <= plan.height; height++) {
                    boolean boundary = row == 1 || row == plan.lastRow + 1 || Math.abs(lane) == edge
                            || height == -1 || height == plan.height;
                    boolean doorway = row == 1 && lane == 0 && (height == 0 || height == 1);
                    if (boundary && !doorway) {
                        blocks.add(axis.cell(wall, row, lane, height));
                    }
                }
            }
        }
        return blocks;
    }

    /** Todas as células ocupadas pela planta, para confrontar com outras obras da mina. */
    public List<ColonyPos> volume() {
        List<ColonyPos> cells = new ArrayList<>(shell());
        cells.addAll(door());
        cells.addAll(room());
        return cells;
    }

    /** Volume reservado à sala e ao contorno. Consultado a cada alvo de mineração (Regra 434). */
    public boolean protects(ColonyPos cell) {
        int dx = cell.x() - wall.x();
        int dz = cell.z() - wall.z();
        int row = dx * side.offsetX() + dz * side.offsetZ();
        int lane = dz * side.offsetX() - dx * side.offsetZ();
        int height = cell.y() - wall.y();
        return row >= 1 && row <= plan.lastRow + 1 && Math.abs(lane) <= plan.halfWidth + 1
                && height >= -1 && height <= plan.height;
    }

    /** O pé da cama {@code slot} (0 a {@value #BEDS} - 1): a cabeceira fica um bloco adiante, no rumo {@code side}. */
    public ColonyPos bedFoot(int slot) {
        if (slot < 0 || slot >= BEDS) {
            throw new IllegalArgumentException("Bunker bed slot: " + slot);
        }
        int lane = slot % 2 == 0 ? -1 : 1;
        int row = slot < 2 ? plan.lastRow - 1 : plan.lastRow - 3;
        return asGallery().cell(wall, row, lane, 0);
    }

    /** A cabeceira da cama {@code slot}: onde o Vanilla registra a cama. */
    public ColonyPos bedHead(int slot) {
        ColonyPos foot = bedFoot(slot);
        return new ColonyPos(foot.x() + side.offsetX(), foot.y(), foot.z() + side.offsetZ());
    }

    /** A tocha: no meio do fundo, à altura da cabeça, presa na rocha além da última fileira. */
    public ColonyPos torch() {
        return asGallery().cell(wall, plan.lastRow, 0, 1);
    }

    /** Se a posição é da sala, da porta ou de uma cama. */
    public boolean contains(ColonyPos cell) {
        return door().contains(cell) || room().contains(cell);
    }
}
