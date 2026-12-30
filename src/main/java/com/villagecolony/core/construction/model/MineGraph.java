package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static com.villagecolony.core.construction.model.MineShaft.HELIX_LANDING_BLOCKS;
import static com.villagecolony.core.construction.model.MineShaft.STAIR_HEADROOM;
import static com.villagecolony.core.construction.model.MineShaft.STAIR_STEP_BLOCKS;
import static com.villagecolony.core.construction.model.MineShaft.floorOf;
import static com.villagecolony.core.construction.model.MineShaft.landing;

/** Traçado persistido das rondas e conexão da rampa com a descida (ADR-042). */
public final class MineGraph {
    private long revision;

    /** Invalida o índice de trajetos quando muda a geometria conhecida (ADR-080). */
    public long revision() {
        return revision;
    }

    private final Map<ColonyPos, MineRound> rounds = new LinkedHashMap<>();
    /** O piso e o teto das peças da rede, com quantas peças usam cada bloco. */
    private final Map<ColonyPos, Integer> roundRock = new HashMap<>();
    private final Map<ColonyPos, MineShaft> stepsTo = new LinkedHashMap<>();
    private final Set<ColonyPos> stairFloors = new HashSet<>();
    private final Map<ColonyPos, StairShift> stairShifts = new LinkedHashMap<>();
    private final Set<ColonyPos> shiftedCells = new HashSet<>();
    private @Nullable MineShaft rampSource;
    private final Map<ColonyPos, MineBunker> bunkers = new LinkedHashMap<>();
    private final Set<MineAnnex> annexes = new LinkedHashSet<>();

    /** Deslocamento lateral de um painel 3 × 3, sem mudar a altura do degrau (ADR-042 D1/D9). */
    public record StairShift(ColonyPos first, Side lanes, int offset) {
        public StairShift {
            if (offset == 0 || offset < -2 || offset > 2) {
                throw new IllegalArgumentException("Invalid stair shift: " + offset);
            }
        }

        ColonyPos translate(ColonyPos position) {
            return new ColonyPos(position.x() + lanes.offsetX() * offset, position.y(),
                    position.z() + lanes.offsetZ() * offset);
        }
    }

    public Collection<StairShift> stairShifts() {
        return Collections.unmodifiableCollection(stairShifts.values());
    }

    public Set<ColonyPos> shiftedCells() {
        return Collections.unmodifiableSet(shiftedCells);
    }

    public boolean hasShift(ColonyPos first) {
        return stairShifts.containsKey(first);
    }

    public void recordShift(StairShift shift) {
        if (stairShifts.putIfAbsent(shift.first(), shift) != null) {
            return;
        }
        revision++;
        ColonyPos first = shift.translate(shift.first());
        for (int lane = 0; lane < MineShaft.STAIR_LANES; lane++) {
            int x = first.x() + shift.lanes().offsetX() * lane;
            int z = first.z() + shift.lanes().offsetZ() * lane;
            stairFloors.add(new ColonyPos(x, first.y() - 1, z));
            for (int height = 0; height < STAIR_HEADROOM; height++) {
                shiftedCells.add(new ColonyPos(x, first.y() + height, z));
            }
        }
    }

    /** Identifica o vão dos degraus de descida entre os salões do nível. */
    public static boolean isStairCut(MineShaft stage, int index) {
        return !stage.isRamp() && index >= 0 && (index < stage.carved()
                || (index >= stage.shared() && index < stage.armStairEnd()));
    }

    public ColonyPos positionAt(MineShaft stage, int index) {
        ColonyPos original = stage.positionAt(index);
        if (stairShifts.isEmpty() || !isStairCut(stage, index)) {
            return original;
        }
        StairShift shift = stairShifts.get(stage.positionAt(index - index % STAIR_STEP_BLOCKS));
        return shift == null ? original : shift.translate(original);
    }

    public List<ColonyPos> stairWaypoints(MineShaft stage) {
        return stage.waypoints().stream().map(this::stairWaypoint).toList();
    }

    private ColonyPos stairWaypoint(ColonyPos floor) {
        StairShift shift = stairShifts.get(new ColonyPos(floor.x(), floor.y() + 1, floor.z()));
        return shift == null ? floor : shift.translate(floor);
    }

    public Collection<MineShaft> previousStages() {
        return Collections.unmodifiableCollection(stepsTo.values());
    }

    /** Se o nível é circular e tem salões: os quatro são da mina, em qualquer altura (Regra 692). */
    public static boolean hasHalls(MineShaft stage) {
        return stage.isCircle() && stage.armEnd() > stage.shared();
    }

    /** Se o nível é de rocha comum e tem salões (Regra 564): a circular com o piso do salão em y 0 ou acima. */
    public static boolean isStoneLevel(MineShaft stage) {
        return hasHalls(stage) && stage.hallFloor().y() >= 0;
    }

    /** As células planejadas dos níveis de cima. */
    public Set<ColonyPos> previousCells() {
        Set<ColonyPos> cells = new HashSet<>();
        for (MineShaft stage : stepsTo.values()) {
            cells.addAll(stage.plannedCells());
            MineShaft arm = stage;
            for (int side = 1; side < Mine.ARMS && hasHalls(stage); side++) {
                arm = arm.turned();
                cells.addAll(arm.plannedCells());
            }
        }
        return cells;
    }

    public Optional<MineShaft> stairTo(ColonyPos entry) {
        return Optional.ofNullable(stepsTo.get(entry));
    }

    /** Guardar a forma preserva todos os degraus do lance e a ligação ao piso seguinte (ADR-042 D7). */
    public void recordStage(MineShaft stage) {
        if (stage.isRamp() || stepsTo.putIfAbsent(stage.deepened().entry(), stage) != null) {
            return;
        }
        revision++;
        stairFloors.add(stage.entry());
        stairFloors.addAll(stageFloors(stage));
    }

    /** Piso das duas escadas que ligam este nível ao seguinte (ADR-042 D7). */
    public static Set<ColonyPos> stageFloors(MineShaft stage) {
        Set<ColonyPos> floors = new HashSet<>();
        for (int index = 0; index < stage.carved(); index += STAIR_HEADROOM) {
            floors.add(floorOf(stage.positionAt(index)));
        }
        for (int index = stage.shared(); index < stage.armStairEnd(); index += STAIR_HEADROOM) {
            floors.add(floorOf(stage.positionAt(index)));
        }
        for (int index = 0; stage.landings() && index < HELIX_LANDING_BLOCKS; index += STAIR_HEADROOM) {
            if (!stage.straight()) {
                floors.add(floorOf(landing(stage.entry(), stage.descent(), index)));
            }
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

    /** A peça da rede que sai destes pés (Regra 425): várias por piso, uma por ponto. */
    public Optional<MineRound> roundAt(ColonyPos feet) {
        return Optional.ofNullable(rounds.get(feet));
    }

    public void recordRound(MineRound round) {
        revision++;
        MineRound before = rounds.put(round.feet(), round);
        if (before != null && before.galleries().equals(round.galleries())) {
            return;
        }
        round.supportCells().forEach(cell -> roundRock.merge(cell, 1, Integer::sum));
        if (before != null) {
            before.supportCells().forEach(cell -> roundRock.computeIfPresent(cell, (at, uses) -> uses > 1 ? uses - 1 : null));
        }
    }

    /**
     * Se este bloco é piso ou teto de alguma peça da rede. A lista fica pronta: a busca do mineiro pergunta por milhares de
     * blocos, e a mina velha tem centenas de peças (Regra 776).
     */
    public boolean holdsARound(ColonyPos cell) {
        return roundRock.containsKey(cell);
    }

    public Optional<MineShaft> rampSource() {
        return Optional.ofNullable(rampSource);
    }

    public void recordRampSource(MineShaft source) {
        if (!source.isRamp()) {
            rampSource = source;
        }
    }

    /** Os bunkers abertos (Regra 434, ADR-077), do mais alto ao mais fundo. */
    public Collection<MineBunker> bunkers() {
        return Collections.unmodifiableCollection(bunkers.values());
    }

    /** A sala e o contorno de qualquer bunker desta mina são infraestrutura (Regra 434). */
    public boolean protectsBunker(ColonyPos cell) {
        for (MineBunker bunker : bunkers.values()) {
            if (bunker.protects(cell)) {
                return true;
            }
        }
        return false;
    }

    public void recordBunker(MineBunker bunker) {
        revision++;
        bunkers.put(bunker.wall(), bunker);
    }

    /** Os trechos de estrutura que a mina absorveu (Regra 558, ADR-087), na ordem em que ela os tocou. */
    public Collection<MineAnnex> annexes() {
        return Collections.unmodifiableCollection(annexes);
    }

    /** Se a célula é vão de um trecho absorvido, ou está a até {@code margin} blocos dele. */
    public boolean annexed(int x, int y, int z, int margin) {
        for (MineAnnex annex : annexes) {
            if (annex.reaches(x, y, z, margin)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Guarda um trecho de estrutura absorvido (Regra 558).
     *
     * @return se o trecho é novo
     */
    public boolean recordAnnex(MineAnnex annex) {
        if (!annexes.add(annex)) {
            return false;
        }
        revision++;
        return true;
    }
}
