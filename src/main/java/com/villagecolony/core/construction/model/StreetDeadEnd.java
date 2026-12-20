package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import org.jspecify.annotations.Nullable;

import java.util.OptionalInt;
import java.util.Set;

/** O chão recusado mais perto da chegada é o ponto de nova tentativa (Regra 575). */
final class StreetDeadEnd {
    private int distance = Integer.MAX_VALUE;
    private @Nullable Column column;
    private final String[] reason = {""};

    void rejected(int x, int z, int nearY, ColonyPos goal, PathTerrain terrain) {
        int remaining = Math.abs(goal.x() - x) + Math.abs(goal.z() - z);

        if (remaining < distance) {
            distance = remaining;
            column = new Column(x, z, nearY, ground(terrain, x, z, nearY));
        }
    }

    String[] reason() {
        return reason;
    }

    @Nullable Column column() {
        return column;
    }

    private static OptionalInt ground(PathTerrain terrain, int x, int z, int nearY) {
        return terrain.blocked(x, z) ? OptionalInt.empty() : terrain.groundY(x, z, nearY);
    }

    record Column(int x, int z, int nearY, OptionalInt before) {
        boolean changed(Set<Long> dirty, PathTerrain terrain) {
            return dirty.contains(RoadRegions.regionOf(x, z)) && !before.equals(ground(terrain, x, z, nearY));
        }
    }
}
