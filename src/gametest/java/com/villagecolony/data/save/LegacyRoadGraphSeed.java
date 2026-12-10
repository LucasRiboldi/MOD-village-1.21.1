package com.villagecolony.data.save;

import com.villagecolony.core.construction.model.RoadGraph;
import net.minecraft.nbt.NbtCompound;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Põe no save o grafo de uma colônia como o grafo antigo o gravava, sem as ligações planejadas, e recarrega o save como
 * na abertura do mundo (ADR-065 §10). As outras colônias passam pela mesma ida e volta e ficam iguais.
 */
public final class LegacyRoadGraphSeed {

    private LegacyRoadGraphSeed() {
    }

    public static void put(RoadGraphStore store, UUID colonyId, RoadGraph graph) {
        NbtCompound root = new NbtCompound();

        store.write(root);

        NbtCompound graphs = root.getCompound("roadGraphs");

        graphs.put(colonyId.toString(), RoadGraphSave.encode(graph));
        root.put("roadGraphs", graphs);

        Set<UUID> colonies = new HashSet<>();

        graphs.getKeys().forEach(key -> colonies.add(UUID.fromString(key)));
        root.getCompound("roadLaid").getKeys().forEach(key -> colonies.add(UUID.fromString(key)));
        store.read(root, colonies);
    }
}
