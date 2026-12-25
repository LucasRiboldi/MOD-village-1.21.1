package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;

import java.util.HashMap;
import java.util.Map;

/**
 * A altura do chão a partir do centro — Regra 664: anda coluna a coluna, primeiro na x e depois na z, e procura cada chão em
 * volta da altura do anterior. Assim a ponta da rua acompanha a encosta que sobe ou desce mais que a janela de busca do
 * {@link PathTerrain}. Sobre água e construção, vale a última altura. Puro.
 */
final class StreetHeights {

    private final ColonyPos hub;

    private final PathTerrain terrain;

    private final Map<Long, Integer> known = new HashMap<>();

    StreetHeights(ColonyPos hub, PathTerrain terrain) {
        this.hub = hub;
        this.terrain = terrain;
    }

    /** O chão a {@code dx} e {@code dz} do centro. */
    ColonyPos at(int dx, int dz) {
        int y = hub.y();

        for (int x = 0; x != dx; ) {
            x += Integer.signum(dx);
            y = next(x, 0, y);
        }

        for (int z = 0; z != dz; ) {
            z += Integer.signum(dz);
            y = next(dx, z, y);
        }

        return new ColonyPos(hub.x() + dx, y, hub.z() + dz);
    }

    private int next(int dx, int dz, int from) {
        int x = hub.x() + dx;
        int z = hub.z() + dz;

        return known.computeIfAbsent(ColonyRoads.column(x, z), ignored -> terrain.groundY(x, z, from).orElse(from));
    }
}
