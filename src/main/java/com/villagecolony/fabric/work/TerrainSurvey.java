package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.fabric.integration.ColumnChanges;
import com.villagecolony.fabric.work.TerrainChronicleCapture.Column;
import com.villagecolony.fabric.work.TerrainChronicleCapture.Layout;
import com.villagecolony.fabric.work.TerrainChronicleCapture.Structure;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.ChunkPos;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Uma leitura da superfície da vila, em fatias (ADR-090). A primeira lê todas as colunas; as seguintes partem da anterior e
 * leem só as que mudaram, as de construção nova, trocada ou tirada, e as de pedaço do mapa que entrou ou saiu da memória
 * (Regra 828, ADR-114). No fim, as colunas mudadas durante a leitura são lidas de novo.
 */
final class TerrainSurvey {
    private static final int COLUMNS_PER_TICK = 64;
    private static final long READ_BUDGET_NS = 2_000_000L;

    final Colony colony;
    final Layout layout;
    final long firstTick;
    private final Set<Structure> footprints;
    private Column[] columns;
    private IntArrayList left;
    private int cursor;
    private int read;
    private boolean again;
    private boolean stable = true;

    TerrainSurvey(ServerWorld world, Colony colony, Layout layout, @Nullable TerrainSurvey before, long now) {
        this.colony = colony;
        this.layout = layout;
        this.firstTick = now;
        this.footprints = footprints(colony, layout);
        LongSet changed = ColumnChanges.take(colony.id(), layout.bounds());

        if (before == null || changed == null || !before.layout.bounds().equals(layout.bounds())) {
            columns = new Column[(int) layout.size()];
            left = everything(columns.length);
        } else {
            columns = before.columns;
            left = toRead(world, before, changed);
            columns = left.isEmpty() ? columns : columns.clone();
        }
    }

    /** Mais uma fatia; verdadeiro quando a leitura acabou. */
    boolean advance(ServerWorld world, Map<BlockState, String> names) {
        long deadline = System.nanoTime() + READ_BUDGET_NS;

        for (int n = 0; cursor < left.size(); n++) {
            if (n == COLUMNS_PER_TICK || (n > 0 && System.nanoTime() >= deadline)) {
                return false;
            }

            int index = left.getInt(cursor++);
            Column column = TerrainChronicleCapture.read(world, layout, index, names);

            stable &= !again || column.equals(columns[index]);
            columns[index] = column;
            read++;
        }

        if (again) {
            return true;
        }

        again = true;
        LongSet changed = ColumnChanges.take(colony.id(), layout.bounds());

        left = changed == null ? everything(columns.length) : new IntArrayList(indexes(changed));
        cursor = 0;

        if (left.isEmpty()) {
            return true;
        }

        if (read == 0) {
            columns = columns.clone(); // ainda é a da leitura anterior
        }

        return false;
    }

    /** Se nenhuma coluna mudou enquanto era lida. */
    boolean stable() {
        return stable;
    }

    Column[] columns() {
        return columns;
    }

    /** Quantas colunas esta leitura leu. */
    int read() {
        return read;
    }

    /** Quantas colunas faltam nesta passagem. */
    int left() {
        return left.size() - cursor;
    }

    private IntArrayList toRead(ServerWorld world, TerrainSurvey before, LongSet changed) {
        IntLinkedOpenHashSet indexes = indexes(changed);

        for (Structure box : footprints) {
            if (!before.footprints.contains(box)) {
                addFootprint(indexes, box);
            }
        }

        for (Structure box : before.footprints) {
            if (!footprints.contains(box)) {
                addFootprint(indexes, box);
            }
        }

        addLoadedOrUnloaded(world, before.columns, indexes);
        return new IntArrayList(indexes);
    }

    private IntLinkedOpenHashSet indexes(LongSet changed) {
        IntLinkedOpenHashSet indexes = new IntLinkedOpenHashSet(changed.size());

        changed.forEach((long column) -> indexes.add(indexOf(ChunkPos.getPackedX(column), ChunkPos.getPackedZ(column))));
        return indexes;
    }

    private void addFootprint(IntLinkedOpenHashSet indexes, Structure box) {
        VillageBounds bounds = layout.bounds();

        for (int x = Math.max(bounds.minX(), box.min().x()); x <= Math.min(bounds.maxX(), box.max().x()); x++) {
            for (int z = Math.max(bounds.minZ(), box.min().z()); z <= Math.min(bounds.maxZ(), box.max().z()); z++) {
                indexes.add(indexOf(x, z));
            }
        }
    }

    /** O pedaço do mapa que saiu da memória volta a ficar sem leitura, e o que entrou é lido. */
    private void addLoadedOrUnloaded(ServerWorld world, Column[] known, IntLinkedOpenHashSet indexes) {
        VillageBounds bounds = layout.bounds();

        for (int chunkX = bounds.minX() >> 4; chunkX <= bounds.maxX() >> 4; chunkX++) {
            for (int chunkZ = bounds.minZ() >> 4; chunkZ <= bounds.maxZ() >> 4; chunkZ++) {
                boolean loaded = world.getChunkManager().getWorldChunk(chunkX, chunkZ) != null;

                for (int x = Math.max(bounds.minX(), chunkX << 4); x <= Math.min(bounds.maxX(), (chunkX << 4) + 15); x++) {
                    for (int z = Math.max(bounds.minZ(), chunkZ << 4); z <= Math.min(bounds.maxZ(), (chunkZ << 4) + 15); z++) {
                        if (known[indexOf(x, z)].known() != loaded) {
                            indexes.add(indexOf(x, z));
                        }
                    }
                }
            }
        }
    }

    private int indexOf(int x, int z) {
        return (x - layout.bounds().minX()) * layout.depth() + z - layout.bounds().minZ();
    }

    private static IntArrayList everything(int size) {
        IntArrayList all = new IntArrayList(size);

        for (int index = 0; index < size; index++) {
            all.add(index);
        }

        return all;
    }

    /** As construções e as obras abertas: onde uma aparece ou some, a coluna muda sem bloco mudado. */
    private static Set<Structure> footprints(Colony colony, Layout layout) {
        Set<Structure> boxes = new HashSet<>(layout.structures());

        for (ConstructionProject project : VillageColonyMod.CONSTRUCTIONS.ofColony(colony.id())) {
            if (project.state().isOpen()) {
                Building site = Building.of(project);

                boxes.add(new Structure("site:" + project.origin(), "site", site.min(), site.max(), false));
            }
        }

        return Set.copyOf(boxes);
    }
}
