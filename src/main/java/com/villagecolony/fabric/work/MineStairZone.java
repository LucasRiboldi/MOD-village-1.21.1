package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * As células da escada da mina e a folga em volta dela (Regra 423): o caracol de cada ramal e os patamares das dobras.
 * O salão não é escada; é onde a escada acaba e de onde as galerias saem.
 */
final class MineStairZone {

    /** Blocos de rocha, para cada lado, entre a escada e qualquer galeria (Regra 423). */
    static final int CLEARANCE = 2;

    private static final int[][] HALLS = {
            {MineShaft.CARVED, MineShaft.SHARED_BLOCKS},
            {MineShaft.SHARED_BLOCKS + MineShaft.ARM_STAIRS * MineShaft.STAIR_STEP_BLOCKS, MineShaft.ARM_END}};

    private MineStairZone() {
    }

    /** Os intervalos de índice {início, fim} dos dois salões de um ramal: o do caracol do nível e o do ramal. */
    static int[][] halls() {
        return HALLS.clone();
    }

    /** O centro do salão no nível dos pés. */
    static ColonyPos hallCenter(MineShaft shaft, int start, int end) {
        int minX = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxZ = Integer.MIN_VALUE;
        int minY = Integer.MAX_VALUE;
        for (int index = start; index < end; index++) {
            ColonyPos cell = shaft.positionAt(index);
            minX = Math.min(minX, cell.x());
            maxX = Math.max(maxX, cell.x());
            minZ = Math.min(minZ, cell.z());
            maxZ = Math.max(maxZ, cell.z());
            minY = Math.min(minY, cell.y());
        }
        return new ColonyPos((minX + maxX) / 2, minY, (minZ + maxZ) / 2);
    }

    /** Os índices de escada de um ramal: o caracol do nível, o do ramal e os patamares. */
    static boolean isStairIndex(MineShaft shaft, int index) {
        if (shaft.isRamp()) {
            return true;
        }
        return index < MineShaft.CARVED
                || (index >= MineShaft.SHARED_BLOCKS && index < HALLS[1][0])
                || index >= MineShaft.ARM_END;
    }

    /** As células de escada dos quatro ramais deste nível e do seguinte. */
    static Set<ColonyPos> stairCells(Mine mine) {
        List<MineShaft> shafts = new ArrayList<>();
        for (int arm = 0; arm < Mine.ARMS; arm++) {
            shafts.add(mine.arm(arm).shaft());
        }
        MineShaft next = mine.shaft().deepened();
        for (int arm = 0; arm < Mine.ARMS; arm++) {
            shafts.add(next);
            next = next.turned();
        }
        Set<ColonyPos> cells = new HashSet<>();
        for (MineShaft shaft : shafts) {
            for (int index = 0; !shaft.beyondTheArm(index); index++) {
                if (isStairIndex(shaft, index)) {
                    cells.add(shaft.positionAt(index));
                }
            }
        }
        return cells;
    }

    /** A escada e a folga de {@link #CLEARANCE} blocos em volta dela, na mesma altura de cada célula. */
    static Set<ColonyPos> around(Mine mine) {
        return around(stairCells(mine));
    }

    /** A folga em volta das células de escada dadas. */
    static Set<ColonyPos> around(Set<ColonyPos> stair) {
        Set<ColonyPos> zone = new HashSet<>();
        for (ColonyPos cell : stair) {
            for (int dx = -CLEARANCE; dx <= CLEARANCE; dx++) {
                for (int dz = -CLEARANCE; dz <= CLEARANCE; dz++) {
                    zone.add(new ColonyPos(cell.x() + dx, cell.y(), cell.z() + dz));
                }
            }
        }
        return zone;
    }
}
