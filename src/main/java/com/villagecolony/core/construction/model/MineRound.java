package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;

import java.util.List;

/** Galerias horizontais que saem de um degrau marcado a cada 20 blocos (ADR-042). */
public record MineRound(ColonyPos feet, List<Gallery> galleries, boolean closed) {
    public static final int INTERVAL = 20;
    public static final int MAX_LENGTH = 18;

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

    public MineRound finish() {
        return new MineRound(feet, galleries, true);
    }

    /** Primeiro índice após abrir o painel 3×3 no piso indicado. */
    public static int afterStairPanel(MineShaft shaft, int floorY) {
        int step = shaft.entry().y() - floorY;
        if (shaft.isRamp() || step < 1 || step > MineShaft.DESCENT + MineShaft.ARM_STAIRS) {
            return -1;
        }
        int stepBlocks = step * MineShaft.STAIR_STEP_BLOCKS;
        return step <= MineShaft.DESCENT ? stepBlocks : stepBlocks + MineShaft.SEARCH_AREA_BLOCKS;
    }
}
