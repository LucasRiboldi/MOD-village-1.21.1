package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;

import java.util.ArrayList;
import java.util.List;

/** As tochas de um ramal da mina: as de parede dos patamares (Regra 254) e as de chão dos salões (Regra 353). */
final class MineShaftLights {

    private MineShaftLights() {
    }

    /**
     * Uma por patamar, na pista do meio, à altura da cabeça, presa na rocha de fora da dobra, que nenhum nível cava
     * ({@code MineShaftLayoutTest}): as do caracol do ramal e, no ramal zero em caracol, as do caracol do nível.
     */
    static List<MineShaft.WallLight> landingLights(MineShaft shaft) {
        List<MineShaft.WallLight> lights = new ArrayList<>();

        if (shaft.landingBlocks() > 0) {
            addLandingLights(shaft.corner(), shaft.gallery(), lights);
        }
        if (shaft.landingBlocks() > MineShaft.HELIX_LANDING_BLOCKS) {
            addLandingLights(shaft.entry(), shaft.descent(), lights);
        }

        return lights;
    }

    private static void addLandingLights(ColonyPos top, Side first, List<MineShaft.WallLight> lights) {
        for (int turn = 0; turn < MineShaft.HELIX_FLIGHTS - 1; turn++) {
            MineShaft.Flight flight = MineShaft.flight(top, first, turn);
            Side sideways = flight.towards().clockwise().opposite();
            int row = MineShaft.HELIX_SIDE + MineShaft.LANDING_ROWS;

            lights.add(new MineShaft.WallLight(new ColonyPos(
                    flight.top().x() + flight.towards().offsetX() * row + sideways.offsetX(),
                    flight.top().y() - MineShaft.HELIX_SIDE + 2,
                    flight.top().z() + flight.towards().offsetZ() * row + sideways.offsetZ()), flight.towards()));
        }
    }

    /**
     * Uma grade de {@link MineShaft#LIGHT_SPACING} no salão do nível e no do ramal, nunca no degrau. A grade fica a
     * metade do espaçamento do meio de cada salão, sem passar da borda dele, longe do caracol do nível seguinte (que
     * desce do meio do salão do ramal) e dos cantos de onde saem os ramais. A rampa do fundo não tem salão.
     */
    static List<ColonyPos> lightSpots(MineShaft shaft) {
        if (shaft.isRamp()) {
            return List.of();
        }

        if (shaft.isCircle()) {
            return shaft.form() == MineShaft.Form.CIRCLE ? MineCircle.lightSpots(shaft) : List.of();
        }

        int off = Math.min(MineShaft.LIGHT_SPACING / 2, MineShaft.HALF - 1);
        Side descent = shaft.descent();
        Side gallery = shaft.gallery();
        Side along = descent.clockwise().opposite();
        Side armAlong = gallery.clockwise().opposite();
        ColonyPos hall = shaft.hallCenter();
        ColonyPos arm = shaft.armHallCenter();
        List<ColonyPos> spots = new ArrayList<>();

        for (int a : new int[] {-off, off}) {
            for (int b : new int[] {-off, off}) {
                spots.add(new ColonyPos(hall.x() + along.offsetX() * a + descent.offsetX() * b, hall.y() + 1,
                        hall.z() + along.offsetZ() * a + descent.offsetZ() * b));
                spots.add(new ColonyPos(arm.x() + armAlong.offsetX() * a + gallery.offsetX() * b, arm.y() + 1,
                        arm.z() + armAlong.offsetZ() * a + gallery.offsetZ() * b));
            }
        }

        return spots;
    }
}
