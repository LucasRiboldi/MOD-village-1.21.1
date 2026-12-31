package com.villagecolony.fabric.integration;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import net.minecraft.item.Item;
import net.minecraft.server.world.ServerWorld;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * A contagem dos baús durante uma procura que só lê — Regra 772.
 *
 * <p>Escolher o que a oficina estoca pergunta por centenas de itens e pelos ingredientes de cada um, e cada pergunta abria
 * todos os baús da vila de novo. Dentro de {@link #during}, cada baú é lido na primeira pergunta e as outras usam a mesma
 * conta. Fora dela nada fica guardado: o mundo continua sendo a fonte da verdade. Quem mexe em baú no meio ({@link
 * ChestWithdrawer} e {@link ChestDepositor}) joga a conta fora com {@link #forget}.
 */
public final class ChestCounts {

    static {
        ServerMemory.register(ChestCounts.class, ChestCounts::forget);
    }

    private static @Nullable Map<ColonyPos, Map<Item, Integer>> open;

    /** As respostas já dadas nesta procura ({@link #once}). */
    private static final Map<Object, Object> ANSWERS = new HashMap<>();

    private ChestCounts() {
    }

    /** Faz a procura com cada baú lido uma vez; dentro de outra, usa a conta da de fora. */
    public static void during(Runnable search) {
        counting(() -> {
            search.run();
            return true;
        });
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

    /** O mesmo, para a procura que devolve uma resposta. */
    public static <T> T counting(Supplier<T> search) {
        if (open != null) {
            return search.get();
        }

        open = new HashMap<>();

        try {
            return search.get();
        } finally {
            open = null;
            ANSWERS.clear();
        }
    }

    /** A resposta desta pergunta sobre os baús, feita uma vez por procura (Regra 830); fora de uma procura, sempre feita. */
    @SuppressWarnings("unchecked") // a chave é da pergunta, e cada pergunta tem um só tipo de resposta
    public static <T> T once(Object question, Supplier<T> answer) {
        if (open == null) {
            return answer.get();
        }

        Object known = ANSWERS.get(question);

        if (known == null) {
            known = answer.get();
            ANSWERS.put(question, known);
        }

        return (T) known;
    }

    /** Algum baú mudou: a próxima pergunta lê de novo. */
    static void forget() {
        if (open != null) {
            open.clear();
            ANSWERS.clear();
        }
    }
}
