package com.villagecolony.core.telemetry.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * O registro de comida de uma vila — Regra 787: o que foi colhido, cozido, comido, o que faltou e por quê, o que chegou e o que
 * surgiu, com a quantidade e o tempo. Soma os fatos iguais até alguém gravar.
 */
public final class FoodBook {

    /** O que aconteceu com a comida. */
    public enum Kind { HARVESTED, COOKED, EATEN, MISSING, ARRIVED, APPEARED }

    private record Key(Kind kind, String item, String detail) {
    }

    /**
     * Um fato somado.
     *
     * @param detail de onde veio, quem fez ou por que faltou
     * @param times quantas vezes aconteceu
     * @param amount quantos itens, ao todo
     * @param ticks quanto tempo levou, ao todo
     */
    public record Row(Kind kind, String item, String detail, int times, int amount, long ticks) {
    }

    private final Map<Key, Row> rows = new LinkedHashMap<>();

    public void add(Kind kind, String item, String detail, int amount, long ticks) {
        if (amount <= 0) {
            return;
        }
        rows.merge(new Key(kind, item, detail), new Row(kind, item, detail, 1, amount, ticks), (old, more) ->
                new Row(kind, item, detail, old.times() + 1, old.amount() + amount, old.ticks() + ticks));
    }

    /** Os fatos ainda não gravados, na ordem em que apareceram. */
    public List<Row> rows() {
        return new ArrayList<>(rows.values());
    }

    /** Os fatos desde a última vez. */
    public List<Row> take() {
        List<Row> taken = rows();
        rows.clear();
        return taken;
    }
}
