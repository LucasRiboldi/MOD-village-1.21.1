package com.villagecolony.audit.save;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.ColonyLifecycle;
import com.villagecolony.core.colony.model.ColonyState;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.construction.model.ConstructionState;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.construction.model.SkipReason;
import com.villagecolony.core.construction.service.ConstructionService;
import com.villagecolony.core.telemetry.model.ActivityKind;
import com.villagecolony.core.telemetry.model.ActivityProfession;
import com.villagecolony.core.telemetry.model.ActivityState;
import com.villagecolony.core.telemetry.model.ActivityTrace;
import com.villagecolony.core.telemetry.model.ActivityTraceEvent;
import com.villagecolony.core.telemetry.model.ControlledReason;
import com.villagecolony.core.telemetry.model.TargetKind;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.Side;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.data.save.ColonySavedData;
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Sonda de caracterização do round-trip completo de {@code ColonySavedData}
 * (VC-SAVE-0001 / persistência) — ESPERA PASSAR.
 *
 * <p>Monta duas colônias, trabalhadores com e sem ofício, uma obra pendente com
 * peça adiada, construções terminada e inacabada, mina com cortes e arco, e
 * traço de atividade; grava, lê e compara campo a campo. Todo campo que não
 * volta igual é impresso como {@code DIFF:} na saída padrão (vai para o XML
 * do teste) e <b>só</b> as diferenças fora da lista conhecida reprovam.
 *
 * <p>Diferença conhecida e documentada: o ciclo de vida da colônia
 * ({@code ColonyLifecycle}) não é gravado; {@code readColony} restaura sempre
 * como DORMANT.
 */
class RoundTripProbe {

    private static final ResourceId HOUSE = ResourceId.vanilla("village/plains/houses/plains_small_house_1");

    @Test
    void everythingComesBackEqual() {
        UUID aId = UUID.randomUUID();
        UUID bId = UUID.randomUUID();

        Colony a = Colony.restore(aId, new ColonyPos(10, 64, 10), ColonyState.EXPANSION, ColonyLifecycle.ACTIVE);
        a.observe(new ColonyPos(10, 64, 10), 7);
        a.markForestPopulationMilestone(20);
        a.measure(new VillageBounds(0, 60, 0, 100, 80, 100));
        Colony b = Colony.restore(bId, new ColonyPos(-300, 70, 40), ColonyState.STABLE, ColonyLifecycle.DORMANT);

        List<Worker> workers = List.of(
                Worker.restore(UUID.randomUUID(), aId, ProfessionType.MINER),
                Worker.restore(UUID.randomUUID(), aId, ProfessionType.SHEPHERD),
                Worker.restore(UUID.randomUUID(), aId, null),
                Worker.restore(UUID.randomUUID(), bId, null));

        ConstructionProject.DeferredPiece deferred = new ConstructionProject.DeferredPiece(
                new ColonyPos(-4, 63, 200), ResourceId.vanilla("wall_torch"),
                SkipReason.UNSUPPORTED, "target=minecraft:air;down=minecraft:air");
        ConstructionService.Pending pending = new ConstructionService.Pending(
                UUID.randomUUID(), aId, HOUSE, new ColonyPos(-5, 63, 200),
                ConstructionState.WAITING_RESOURCES, List.of(deferred));

        Building finished = new Building(UUID.randomUUID(), aId, HOUSE,
                new ColonyPos(10, 64, -20), new ColonyPos(16, 70, -14), true);
        Building unfinished = new Building(UUID.randomUUID(), aId, HOUSE,
                new ColonyPos(30, 64, -20), new ColonyPos(36, 70, -14), false);

        Mine mine = Mine.restore(aId, MineShaft.from(new ColonyPos(40, 63, -8), Side.EAST), new int[] {5, 0, 12, 99});
        mine.archIsUp();

        ActivityTrace trace = new ActivityTrace();
        for (int i = 1; i <= 3; i++) {
            trace.append(new ActivityTraceEvent(workers.get(0).villagerId(), ActivityProfession.MINER,
                    ActivityKind.MINING, ActivityState.ABANDONED, ControlledReason.WORK_STALLED,
                    TargetKind.STONE, i));
        }

        ColonySavedData data = ColonySavedData.TYPE.constructor().get();
        data.sync(List.of(a, b), workers, List.of(pending), List.of(finished, unfinished),
                List.of(mine), List.of(), List.of(), Map.of(aId, trace));

        NbtCompound nbt = data.writeNbt(new NbtCompound(), null);
        ColonySavedData back = ColonySavedData.TYPE.deserializer().apply(nbt, null);

        List<String> diffs = new ArrayList<>();

        // Colônias
        assertEquals(2, back.colonies().size());
        for (Colony original : List.of(a, b)) {
            Colony r = back.colonies().stream().filter(c -> c.id().equals(original.id())).findFirst().orElseThrow();
            compare(diffs, "colony.center", original.center(), r.center());
            compare(diffs, "colony.state", original.state(), r.state());
            compare(diffs, "colony.observedBeds", original.observedBeds(), r.observedBeds());
            compare(diffs, "colony.forestMilestone", original.forestPopulationMilestone(), r.forestPopulationMilestone());
            compare(diffs, "colony.bounds", original.bounds(), r.bounds());
            compare(diffs, "colony.lifecycle", original.lifecycle(), r.lifecycle());
        }

        // Trabalhadores
        assertEquals(workers.size(), back.workers().size());
        for (Worker w : workers) {
            Worker r = back.workers().stream().filter(x -> x.villagerId().equals(w.villagerId())).findFirst().orElseThrow();
            compare(diffs, "worker.colony", w.colonyId(), r.colonyId());
            compare(diffs, "worker.profession", w.profession(), r.profession());
        }

        // Obra pendente com peça adiada
        compare(diffs, "projects", List.of(pending), back.projects());

        // Construções
        compare(diffs, "buildings", List.of(finished, unfinished), back.buildings());

        // Mina
        assertEquals(1, back.mines().size());
        Mine rm = back.mines().get(0);
        compare(diffs, "mine.colony", mine.colonyId(), rm.colonyId());
        compare(diffs, "mine.shaft", mine.shaft(), rm.shaft());
        compare(diffs, "mine.cuts", java.util.Arrays.toString(mine.cuts()), java.util.Arrays.toString(rm.cuts()));
        compare(diffs, "mine.arch", mine.archRaised(), rm.archRaised());

        // Traço
        ActivityTrace rt = back.activityTraces().get(aId);
        compare(diffs, "trace.size", trace.size(), rt == null ? -1 : rt.size());
        if (rt != null) {
            compare(diffs, "trace.events", trace.newestFirst(10), rt.newestFirst(10));
        }

        diffs.forEach(d -> System.out.println("DIFF: " + d));

        List<String> unexpected = diffs.stream().filter(d -> !d.startsWith("colony.lifecycle")).toList();

        assertTrue(unexpected.isEmpty(), "campos que não voltaram iguais: " + unexpected);
    }

    private static void compare(List<String> diffs, String field, Object expected, Object actual) {
        if (!java.util.Objects.equals(expected, actual)) {
            diffs.add(field + " gravado=" + expected + " lido=" + actual);
        }
    }
}
