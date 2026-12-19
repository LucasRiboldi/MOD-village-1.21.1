package com.villagecolony.fabric.work;

import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** O rastro de quem desce e a volta por ele, os dois estados do {@link MineReturn}. */
final class MineTrail {

    /** O tamanho máximo do rastro guardado. */
    static final int MAX_TRAIL = 2_048;

    private MineTrail() {
    }

    /** As pisadas, da superfície até onde ele está. */
    static final class Trail {

        final List<BlockPos> cells = new ArrayList<>();

        final Map<BlockPos, Integer> index = new HashMap<>();

        boolean fromSurface;
        boolean fromGraph;

        /** Recomeça nesta pisada. */
        void reset(BlockPos entrance, boolean atTheSurface) {
            fromSurface = atTheSurface;
            cells.clear();
            index.clear();
            add(entrance);
        }

        void add(BlockPos cell) {
            Integer seen = index.get(cell);

            if (seen != null) {
                // Voltou a um lugar já pisado: o laço some do rastro.
                for (int i = cells.size() - 1; i > seen; i--) {
                    index.remove(cells.remove(i));
                }

                return;
            }

            if (cells.size() < MAX_TRAIL) {
                index.put(cell, cells.size());
                cells.add(cell);
            }
        }
    }

    /** A volta em curso pelo rastro. */
    static final class Retrace {

        final List<BlockPos> cells;

        final Map<BlockPos, Integer> index;

        /** A pisada do rastro mais perto da boca já alcançada. */
        int at;

        final boolean fromGraph;

        DetourWalker walker;

        int stalls;

        int cooldown;

        int fails;

        /** O retorno acabou nesta fuga: ficou abaixo dele ou falhou demais (Regra 548). */
        boolean over;

        Retrace(Trail trail) {
            this.cells = List.copyOf(trail.cells);
            this.index = Map.copyOf(trail.index);
            this.at = cells.size() - 1;
            this.fromGraph = trail.fromGraph;
        }
    }
}
