package com.villagecolony.core.coordination;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToIntFunction;

/**
 * O cardápio do Fazendeiro — Regra 785, ADR-110: o que ele cozinha além do pão, com as receitas do jogo. O que uma receita pede
 * e se faz ali mesmo (tigela, açúcar, pepita, batata e coelho assados, balde) sai do cru guardado. Puro: quem conta os baús é
 * quem chama. Os nomes são os do jogo, sem o {@code minecraft:}.
 */
public final class KitchenMenu {

    /** Tábua de qualquer madeira. */
    public static final String ANY_PLANKS = "#planks";

    /** Flor pequena de qualquer cor. */
    public static final String ANY_FLOWER = "#small_flowers";

    private static final String BOWL = "bowl";

    /** O que sai da roça: a falta se resolve plantando, e nunca surge. */
    private static final Set<String> GROWN = Set.of("wheat", "carrot", "potato", "beetroot");

    /**
     * Um prato.
     *
     * @param makes quantos saem de uma receita
     * @param goal até quantos a vila guarda
     * @param servings quantos adultos um deles serve na ceia; zero para o que não vai à ceia
     * @param needs o que a receita pede
     * @param returns o que volta vazio
     */
    public record Dish(String item, int makes, int goal, int servings, Map<String, Integer> needs, Map<String, Integer> returns) {

        /** Se quem come devolve a tigela. */
        public boolean inABowl() {
            return needs.containsKey(BOWL);
        }
    }

    /** Um preparo: {@code makes} de {@code made} saem de {@code needs} de {@code raw}. */
    private record Prep(String made, int makes, String raw, int needs) {
    }

    /**
     * O que uma fornada tira dos baús, o que devolve além do prato e o que falta. Com falta, nada é tirado.
     */
    public record Plan(Map<String, Integer> take, Map<String, Integer> give, Map<String, Integer> missing) {

        public boolean ready() {
            return missing.isEmpty();
        }
    }

    public static final List<Dish> DISHES = List.of(
            dish("baked_potato", 1, 16, 2, Map.of("potato", 1)),
            dish("beetroot_soup", 1, 2, 4, Map.of("beetroot", 6, BOWL, 1)),
            dish("mushroom_stew", 1, 2, 4, Map.of("brown_mushroom", 1, "red_mushroom", 1, BOWL, 1)),
            dish("rabbit_stew", 1, 2, 4,
                    Map.of("cooked_rabbit", 1, "carrot", 1, "baked_potato", 1, "brown_mushroom", 1, BOWL, 1)),
            dish("suspicious_stew", 1, 2, 4, Map.of("brown_mushroom", 1, "red_mushroom", 1, BOWL, 1, ANY_FLOWER, 1)),
            dish("cookie", 8, 16, 1, Map.of("wheat", 2, "cocoa_beans", 1)),
            new Dish("cake", 1, 1, 7, Map.of("milk_bucket", 3, "sugar", 2, "egg", 1, "wheat", 3), Map.of("bucket", 3)),
            dish("golden_carrot", 1, 2, 0, Map.of("gold_nugget", 8, "carrot", 1)),
            dish("golden_apple", 1, 1, 0, Map.of("gold_ingot", 8, "apple", 1)));

    private static final Map<String, Prep> PREPS = Map.of(
            BOWL, new Prep(BOWL, 4, ANY_PLANKS, 3),
            "sugar", new Prep("sugar", 1, "sugar_cane", 1),
            "gold_nugget", new Prep("gold_nugget", 9, "gold_ingot", 1),
            "baked_potato", new Prep("baked_potato", 1, "potato", 1),
            "cooked_rabbit", new Prep("cooked_rabbit", 1, "rabbit", 1),
            "bucket", new Prep("bucket", 1, "iron_ingot", 3));

    private KitchenMenu() {
    }

    private static Dish dish(String item, int makes, int goal, int servings, Map<String, Integer> needs) {
        return new Dish(item, makes, goal, servings, needs, Map.of());
    }

    /** Se a falta deste ingrediente se resolve na roça. */
    public static boolean isGrown(String item) {
        return GROWN.contains(item);
    }

    /** Quantos adultos um destes serve na ceia; zero para o que não é prato dela. */
    public static int servingsOf(String item) {
        return DISHES.stream().filter(dish -> dish.item().equals(item)).mapToInt(Dish::servings).findFirst().orElse(0);
    }

    /** Os itens que a vila cozinha para a ceia. */
    public static List<Dish> served() {
        return DISHES.stream().filter(dish -> dish.servings() > 0).toList();
    }

    /**
     * O que {@code batches} receitas tiram e devolvem.
     *
     * @param free quanto deste ingrediente a cozinha pode gastar
     */
    public static Plan plan(Dish dish, int batches, ToIntFunction<String> free) {
        Map<String, Integer> take = new LinkedHashMap<>();
        Map<String, Integer> give = new LinkedHashMap<>();
        Map<String, Integer> missing = new LinkedHashMap<>();

        dish.returns().forEach((item, amount) -> give.merge(item, amount * batches, Integer::sum));
        dish.needs().forEach((item, amount) -> {
            int needed = amount * batches;
            int stored = Math.min(needed, free.applyAsInt(item) - take.getOrDefault(item, 0));

            if (stored > 0) {
                take.merge(item, stored, Integer::sum);
                needed -= stored;
            }
            if (needed > 0) {
                prepare(item, needed, free, take, give, missing);
            }
        });

        return new Plan(take, give, missing);
    }

    private static void prepare(String item, int needed, ToIntFunction<String> free,
            Map<String, Integer> take, Map<String, Integer> give, Map<String, Integer> missing) {
        // A batata assada é prato e é preparo: a do ensopado sai da crua, e a guardada já foi contada.
        Prep prep = PREPS.get(item);
        if (prep == null) {
            missing.merge(item, needed, Integer::sum);
            return;
        }

        int times = Math.ceilDiv(needed, prep.makes());
        int raw = times * prep.needs();
        int spare = Math.max(0, free.applyAsInt(prep.raw()) - take.getOrDefault(prep.raw(), 0));

        if (spare < raw) {
            missing.merge(prep.raw(), raw - spare, Integer::sum);
            return;
        }
        take.merge(prep.raw(), raw, Integer::sum);
        int left = times * prep.makes() - needed;
        if (left > 0) {
            give.merge(item, left, Integer::sum);
        }
    }
}
