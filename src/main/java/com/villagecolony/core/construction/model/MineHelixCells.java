package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;

import java.util.ArrayList;
import java.util.List;

/** As células do caracol, da escada reta da boca e da rampa do fundo de um {@link MineShaft} (Regras 119, 426). */
final class MineHelixCells {

    private MineHelixCells() {
    }

    /** O degrau da rampa: pés em {@code entry.y + degrau}, um à frente por degrau. */
    static ColonyPos rampCell(MineShaft shaft, int index) {
        int step = index / MineShaft.STAIR_STEP_BLOCKS + 1;
        int within = index % MineShaft.STAIR_STEP_BLOCKS;
        int lane = within / MineShaft.STAIR_HEADROOM;
        int layer = within % MineShaft.STAIR_HEADROOM;
        Side sideways = shaft.descent().clockwise().opposite();

        return new ColonyPos(
                shaft.entry().x() + shaft.descent().offsetX() * step + sideways.offsetX() * lane,
                shaft.entry().y() + step + layer,
                shaft.entry().z() + shaft.descent().offsetZ() * step + sideways.offsetZ() * lane);
    }

static ColonyPos stair(ColonyPos top, Side towards, int index) {
        int step = index / MineShaft.STAIR_STEP_BLOCKS + 1;
        int within = index % MineShaft.STAIR_STEP_BLOCKS;
        int lane = within / MineShaft.STAIR_HEADROOM;
        int layer = within % MineShaft.STAIR_HEADROOM;
        Side sideways = towards.clockwise().opposite();

        return new ColonyPos(
                top.x() + towards.offsetX() * step + sideways.offsetX() * lane,
                top.y() - step + 1 + layer,
                top.z() + towards.offsetZ() * step + sideways.offsetZ() * lane);
    }

    /** A célula {@code index} da escada reta: fileira a fileira no rumo da descida, um degrau abaixo até o último. */
    static ColonyPos straightCell(MineShaft shaft, int index) {
        int row = index / MineShaft.STAIR_STEP_BLOCKS + 1;
        int lane = index % MineShaft.STAIR_STEP_BLOCKS / MineShaft.STAIR_HEADROOM;
        Side sideways = shaft.descent().clockwise().opposite();

        return new ColonyPos(
                shaft.entry().x() + shaft.descent().offsetX() * row + sideways.offsetX() * lane,
                shaft.entry().y() - Math.min(row, MineShaft.OPENING_STEPS) + 1 + index % MineShaft.STAIR_HEADROOM,
                shaft.entry().z() + shaft.descent().offsetZ() * row + sideways.offsetZ() * lane);
    }

    /**
     * O salão do nível, fileira por fileira a partir da que encosta no caracol, e em cada fileira do
     * meio para os lados — o mineiro abre a área sem perder o caminho físico de volta.
     */
    static ColonyPos hall(MineShaft shaft, int index) {
        Side along = shaft.straight() ? shaft.descent() : shaft.descent().clockwise().opposite();
        Side across = shaft.straight() ? shaft.descent().clockwise().opposite() : shaft.descent();
        int column = index / MineShaft.HEADROOM;
        int layer = index % MineShaft.HEADROOM;
        int row = column / MineShaft.HALL_SIDE - MineShaft.HALF;
        int withinRow = column % MineShaft.HALL_SIDE;
        int offset = withinRow == 0 ? 0 : (withinRow % 2 == 1 ? (withinRow + 1) / 2 : -withinRow / 2);
        ColonyPos center = shaft.hallCenter();

        return new ColonyPos(
                center.x() + along.offsetX() * row + across.offsetX() * offset,
                center.y() + 1 + layer,
                center.z() + along.offsetZ() * row + across.offsetZ() * offset);
    }

    /**
     * O salão do ramal, no quadrante diagonal do canto: fileiras para a esquerda de {@code gallery} a
     * partir do pé do caracol do ramal, e colunas no rumo {@code gallery}, ambas para fora do salão do
     * nível.
     */
    static ColonyPos armHall(MineShaft shaft, int index) {
        Side along = shaft.gallery().clockwise().opposite();
        int column = index / MineShaft.HEADROOM;
        int layer = index % MineShaft.HEADROOM;
        int row = column / MineShaft.HALL_SIDE + 1;
        int sideways = column % MineShaft.HALL_SIDE;
        ColonyPos corner = shaft.corner();
        int floorY = MineShaft.bottomFloorY(corner);

        return new ColonyPos(
                corner.x() + along.offsetX() * row + shaft.gallery().offsetX() * sideways,
                floorY + 1 + layer,
                corner.z() + along.offsetZ() * row + shaft.gallery().offsetZ() * sideways);
    }

    /** O caminho a pé do nível em caracol: os pisos do fim de cada lance, das bordas e do meio do salão. */
    static List<ColonyPos> waypoints(MineShaft shaft) {
        List<ColonyPos> path = new ArrayList<>();
        int step = MineShaft.STAIR_STEP_BLOCKS;
        int flight = MineShaft.HELIX_SIDE * step;
        int armStair = MineShaft.ARM_STAIRS * step;

        for (int end = flight; end <= MineShaft.CARVED; end += flight) {
            path.add(MineShaft.floorOf(shaft.positionAt(end - step)));
        }

        path.add(MineShaft.floorOf(shaft.positionAt(MineShaft.CARVED)));
        path.add(shaft.corner());

        for (int end = flight; end <= armStair; end += flight) {
            path.add(MineShaft.floorOf(shaft.positionAt(MineShaft.SHARED_BLOCKS + end - step)));
        }

        path.add(MineShaft.floorOf(shaft.positionAt(MineShaft.SHARED_BLOCKS + armStair)));
        path.add(shaft.armHallCenter());

        return path;
    }
}
