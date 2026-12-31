package com.villagecolony.fabric.integration;

import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.type.ServerMemory;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.util.math.ChunkPos;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * As colunas em que um bloco mudou desde a última leitura — Regra 828, ADR-114. Quem lê a vila inteira pergunta aqui o que
 * mudou e relê só isso. O aviso vem de {@link RoadRegionEvents#changed}, de {@link TerrainEdits} e de {@link PlayerGround};
 * sem ninguém lendo, nada é anotado. A coluna sai em {@code long} com x e z, na ordem de {@link ChunkPos#toLong(int, int)}.
 */
public final class ColumnChanges {
    static {
        ServerMemory.register(ColumnChanges.class, ColumnChanges::clearAll);
    }

    private record Watch(VillageBounds box, LongOpenHashSet columns) {
    }

    private static final Map<UUID, Watch> WATCHED = new HashMap<>();

    private ColumnChanges() {
    }

    /** Um bloco desta coluna mudou, ou a marca de quem mexeu nela. */
    static void changed(int x, int z) {
        for (Watch watch : WATCHED.values()) {
            if (watch.box().containsColumn(x, z)) {
                watch.columns().add(ChunkPos.toLong(x, z));
            }
        }
    }

    /**
     * As colunas mudadas desde a última chamada, que saem da conta com ela.
     *
     * @return nulo na primeira vez ou com a caixa trocada: não se sabe o que mudou, e quem pergunta lê tudo
     */
    public static @Nullable LongSet take(UUID reader, VillageBounds box) {
        Watch before = WATCHED.put(reader, new Watch(box, new LongOpenHashSet()));

        return before == null || !before.box().equals(box) ? null : before.columns();
    }

    /** Esta leitura acabou de vez. */
    public static void stop(UUID reader) {
        WATCHED.remove(reader);
    }

    public static void clearAll() {
        WATCHED.clear();
    }
}
