package com.villagecolony.fabric.integration;

import com.villagecolony.core.type.ColonyPos;
import net.minecraft.item.Item;
import net.minecraft.server.world.ServerWorld;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * A contagem dos baús durante uma procura que só lê — Regra 772.
 *
 * <p>Escolher o que a oficina estoca pergunta por centenas de itens e pelos ingredientes de cada um, e cada pergunta abria
 * todos os baús da vila de novo. Dentro de {@link #during}, cada baú é lido na primeira pergunta e as outras usam a mesma
 * conta. Fora dela nada fica guardado: o mundo continua sendo a fonte da verdade. Quem mexe em baú no meio ({@link
 * ChestWithdrawer} e {@link ChestDepositor}) joga a conta fora com {@link #forget}.
 */
public final class ChestCounts {

    private static @Nullable Map<ColonyPos, Map<Item, Integer>> open;

    private ChestCounts() {
    }

    /** Faz a procura com cada baú lido uma vez; dentro de outra, usa a conta da de fora. */
    public static void during(Runnable search) {
        if (open != null) {
            search.run();
            return;
        }

        open = new HashMap<>();

        try {
            search.run();
        } finally {
            open = null;
        }
    }

    /** O que este baú guarda, por item, ou nulo fora de uma procura. */
    static @Nullable Map<Item, Integer> of(ServerWorld world, ColonyPos chest) {
        Map<ColonyPos, Map<Item, Integer>> counts = open;

        if (counts == null) {
            return null;
        }

        Map<Item, Integer> known = counts.get(chest);

        if (known == null) {
            known = ChestWithdrawer.contents(world, chest);
            counts.put(chest, known);
        }

        return known;
    }

    /** Algum baú mudou: a próxima pergunta lê de novo. */
    static void forget() {
        if (open != null) {
            open.clear();
        }
    }
}
