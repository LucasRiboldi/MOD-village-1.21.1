package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Uma peça da rede da mina: galerias que saem de um mesmo ponto, longe da escada (ADR-042, Regras 423 e 425). A rede de
 * cada parede de salão é a {@link MineSpine}.
 */
public record MineRound(ColonyPos feet, List<Gallery> galleries, boolean closed) {
    public static final int MAX_LENGTH = MineSpine.MAIN_LENGTH;

    /** A primeira tocha da galeria fica na metade do espaçamento: longe da boca, onde a galeria vizinha abre. */
    static final int FIRST_LIGHT = MineShaft.LIGHT_SPACING / 2;

    public MineRound {
        galleries = List.copyOf(galleries);
    }

    /** Pecas 3 x 3. A curva tem patamar antes do primeiro degrau (ADR-042 D2). */
    public enum Shape {
        STRAIGHT(0, 0, 0, 1),
        TURN_LEFT(-1, 4, 0, 8),
        TURN_RIGHT(1, 4, 0, 8),
        DOWN_LEFT(-1, 5, 8, 14),
        DOWN_RIGHT(1, 6, 9, 16);

        private final int turn;
        private final int corner;
        private final int firstDrop;
        private final int minLength;

        Shape(int turn, int corner, int firstDrop, int minLength) {
            this.turn = turn;
            this.corner = corner;
            this.firstDrop = firstDrop;
            this.minLength = minLength;
        }

        public int minLength() {
            return minLength;
        }

        public boolean descends() {
            return firstDrop > 0;
        }

        private int dropAt(int row) {
            return descends() ? Math.max(0, row - firstDrop + 1) : 0;
        }

        private Side afterTurn(Side direction) {
            return turn > 0 ? direction.clockwise() : direction.clockwise().clockwise().clockwise();
        }
    }

    public record Gallery(Side direction, int length, Shape shape) {
        public Gallery(Side direction, int length) {
            this(direction, length, Shape.STRAIGHT);
        }

        public Gallery {
            if (length < shape.minLength() || length > MAX_LENGTH) {
                throw new IllegalArgumentException("Gallery length: " + length + " for " + shape);
            }
        }

        public ColonyPos cell(ColonyPos feet, int row, int lane, int height) {
            boolean pastCorner = shape != Shape.STRAIGHT && row > shape.corner;
            Side onward = pastCorner ? shape.afterTurn(direction) : direction;
            Side sideways = onward.clockwise();
            int beforeTurn = pastCorner ? shape.corner : 0;
            return new ColonyPos(
                    feet.x() + beforeTurn * direction.offsetX() + (row - beforeTurn) * onward.offsetX()
                            + lane * sideways.offsetX(),
                    feet.y() + height - shape.dropAt(row),
                    feet.z() + beforeTurn * direction.offsetZ() + (row - beforeTurn) * onward.offsetZ()
                            + lane * sideways.offsetZ());
        }

        private boolean includes(ColonyPos feet, ColonyPos cell, int low, int high) {
            int x = cell.x() - feet.x();
            int z = cell.z() - feet.z();
            int y = cell.y() - feet.y();
            int straightLength = shape == Shape.STRAIGHT ? length : shape.corner;
            if (includesLeg(x, y, z, direction, 0, straightLength, low, high)) {
                return true;
            }
            return shape != Shape.STRAIGHT && includesLeg(x - shape.corner * direction.offsetX(), y,
                    z - shape.corner * direction.offsetZ(), shape.afterTurn(direction), shape.corner,
                    length - shape.corner, low, high);
        }

        private boolean includesLeg(int x, int y, int z, Side side, int before, int size, int low, int high) {
            int row = x * side.offsetX() + z * side.offsetZ();
            int height = y + shape.dropAt(before + row);
            return row >= 1 && row <= size && Math.abs(x * side.offsetZ() - z * side.offsetX()) <= 1
                    && height >= low && height <= high;
        }
    }

    public boolean contains(ColonyPos cell) {
        return galleries.stream().anyMatch(gallery -> gallery.includes(feet, cell, 0, MineShaft.HEADROOM - 1));
    }

    public boolean supports(ColonyPos cell) {
        return !contains(cell) && galleries.stream().anyMatch(gallery -> gallery.includes(feet, cell, -1, -1)
                || gallery.includes(feet, cell, MineShaft.HEADROOM, MineShaft.HEADROOM));
    }

    /** O piso e o teto que seguram a peça: as mesmas células de {@link #supports} (Regra 776). */
    Set<ColonyPos> supportCells() {
        Set<ColonyPos> cells = new HashSet<>();
        for (Gallery gallery : galleries) {
            for (int row = 1; row <= gallery.length(); row++) {
                for (int lane = -1; lane <= 1; lane++) {
                    cells.add(gallery.cell(feet, row, lane, -1));
                    cells.add(gallery.cell(feet, row, lane, MineShaft.HEADROOM));
                }
            }
        }
        cells.removeIf(this::contains);
        return cells;
    }

    /**
     * As tochas de parede da peça (Regra 448): em cada galeria, de {@link MineShaft#LIGHT_SPACING} em
     * {@link MineShaft#LIGHT_SPACING} fileiras a partir de {@value #FIRST_LIGHT}, na pista da direita, à altura da
     * cabeça, presas na rocha de fora da galeria. As fileiras 3, 9, 15... ficam entre as bocas das galerias da espinha,
     * que abrem de 6 em 6 ({@link MineSpine#BRANCH_EVERY}).
     */
    public List<MineShaft.WallLight> lights() {
        List<MineShaft.WallLight> lights = new ArrayList<>();

        for (Gallery gallery : galleries) {
            for (int row = FIRST_LIGHT; row <= gallery.length(); row += MineShaft.LIGHT_SPACING) {
                lights.add(lightAt(gallery, row, 1));
            }
        }

        return List.copyOf(lights);
    }

    /**
     * As outras paredes de cada tocha de {@link #lights}, na mesma ordem (Regra 827): quando um minério ou outra galeria
     * abriu a rocha do lugar dela, a tocha vai para a parede da frente ou para a fileira ao lado, nas duas paredes.
     */
    public List<List<MineShaft.WallLight>> spareLights() {
        List<List<MineShaft.WallLight>> spares = new ArrayList<>();

        for (Gallery gallery : galleries) {
            for (int row = FIRST_LIGHT; row <= gallery.length(); row += MineShaft.LIGHT_SPACING) {
                List<MineShaft.WallLight> others = new ArrayList<>();
                others.add(lightAt(gallery, row, -1));

                for (int near : new int[] {row - 1, row + 1}) {
                    if (near <= gallery.length()) {
                        others.add(lightAt(gallery, near, 1));
                        others.add(lightAt(gallery, near, -1));
                    }
                }

                spares.add(List.copyOf(others));
            }
        }

        return List.copyOf(spares);
    }

    private MineShaft.WallLight lightAt(Gallery gallery, int row, int lane) {
        ColonyPos at = gallery.cell(feet, row, lane, 1);

        return new MineShaft.WallLight(at, Side.awayFrom(at, gallery.cell(feet, row, 2 * lane, 1), gallery.direction()));
    }

    public MineRound finish() {
        return new MineRound(feet, galleries, true);
    }
}
