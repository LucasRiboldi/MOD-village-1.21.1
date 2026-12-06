package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static com.villagecolony.core.construction.model.MineShaft.ARM_STAIRS;
import static com.villagecolony.core.construction.model.MineShaft.CARVED;
import static com.villagecolony.core.construction.model.MineShaft.HELIX_LANDING_BLOCKS;
import static com.villagecolony.core.construction.model.MineShaft.SHARED_BLOCKS;
import static com.villagecolony.core.construction.model.MineShaft.STAIR_HEADROOM;
import static com.villagecolony.core.construction.model.MineShaft.STAIR_STEP_BLOCKS;
import static com.villagecolony.core.construction.model.MineShaft.floorOf;
import static com.villagecolony.core.construction.model.MineShaft.landing;

/** Traçado persistido das rondas e conexão da rampa com a descida (ADR-042). */
public final class MineGraph {
    private final Map<Integer, MineRound> rounds = new LinkedHashMap<>();
    private final Map<ColonyPos, MineShaft> stepsTo = new LinkedHashMap<>();
    private final Set<ColonyPos> stairFloors = new HashSet<>();
    private @Nullable MineShaft rampSource;

    public Collection<MineShaft> previousStages() {
        return Collections.unmodifiableCollection(stepsTo.values());
    }

    public Optional<MineShaft> stairTo(ColonyPos entry) {
        return Optional.ofNullable(stepsTo.get(entry));
    }

    /** Guardar a forma preserva todos os degraus do lance e a ligação ao piso seguinte (ADR-042 D7). */
    public void recordStage(MineShaft stage) {
        if (stage.isRamp() || stepsTo.putIfAbsent(stage.deepened().entry(), stage) != null) {
            return;
        }
        stairFloors.add(stage.entry());
        stairFloors.addAll(stageFloors(stage));
    }

    /** Piso das duas escadas que ligam este nível ao seguinte (ADR-042 D7). */
    public static Set<ColonyPos> stageFloors(MineShaft stage) {
        Set<ColonyPos> floors = new HashSet<>();
        for (int index = 0; index < CARVED; index += STAIR_HEADROOM) {
            floors.add(floorOf(stage.positionAt(index)));
        }
        for (int index = SHARED_BLOCKS; index < SHARED_BLOCKS + ARM_STAIRS * STAIR_STEP_BLOCKS;
                index += STAIR_HEADROOM) {
            floors.add(floorOf(stage.positionAt(index)));
        }
        for (int index = 0; stage.landings() && index < HELIX_LANDING_BLOCKS; index += STAIR_HEADROOM) {
            floors.add(floorOf(landing(stage.entry(), stage.descent(), index)));
            floors.add(floorOf(landing(stage.corner(), stage.gallery(), index)));
        }
        MineShaft arm = stage;
        for (int index = 0; index < Mine.ARMS; index++) {
            floors.removeAll(arm.plannedCells());
            arm = arm.turned();
        }
        return floors;
    }

    public Set<ColonyPos> stairFloors() {
        return Collections.unmodifiableSet(stairFloors);
    }

    public Collection<MineRound> rounds() {
        return Collections.unmodifiableCollection(rounds.values());
    }

    public Optional<MineRound> roundAt(int floorY) {
        return Optional.ofNullable(rounds.get(floorY));
    }

    public void recordRound(MineRound round) {
        rounds.put(round.feet().y() - 1, round);
    }

    public Optional<MineShaft> rampSource() {
        return Optional.ofNullable(rampSource);
    }

    public void recordRampSource(MineShaft source) {
        if (!source.isRamp()) {
            rampSource = source;
        }
    }
}
