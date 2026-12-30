package com.villagecolony.core.coordination;

import com.villagecolony.core.coordination.KitchenMenu.Dish;
import com.villagecolony.core.coordination.KitchenMenu.Plan;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** O cardápio do Fazendeiro — Regra 785, ADR-110. As receitas são as do jogo. */
class KitchenMenuTest {

    private static Dish dish(String item) {
        return KitchenMenu.DISHES.stream().filter(dish -> dish.item().equals(item)).findFirst().orElseThrow();
    }

    private static Plan plan(String item, int batches, Map<String, Integer> stock) {
        return KitchenMenu.plan(dish(item), batches, name -> stock.getOrDefault(name, 0));
    }

    @Test
    void theMenuHasEveryDishTheAuthorAskedFor() {
        for (String item : new String[] {"cookie", "cake", "mushroom_stew", "beetroot_soup", "rabbit_stew", "suspicious_stew",
                "golden_carrot", "golden_apple", "baked_potato"}) {
            assertTrue(dish(item).goal() > 0, item);
            assertTrue(VillageItems.contains("minecraft:" + item), "Regra 714: " + item + " fora da lista da vila");
        }
    }

    @Test
    void aDishWithEverythingStoredTakesTheRecipe() {
        Plan soup = plan("beetroot_soup", 2, Map.of("beetroot", 20, "bowl", 5));

        assertTrue(soup.ready());
        assertEquals(Map.of("beetroot", 12, "bowl", 2), soup.take());
        assertEquals(Map.of(), soup.give());
    }

    /** O que falta e se faz ali mesmo sai do cru, e a sobra volta ao baú. */
    @Test
    void whatIsMissingIsMadeFromItsRaw() {
        Plan soup = plan("beetroot_soup", 1, Map.of("beetroot", 6, KitchenMenu.ANY_PLANKS, 3));
        assertTrue(soup.ready());
        assertEquals(Map.of("beetroot", 6, KitchenMenu.ANY_PLANKS, 3), soup.take());
        assertEquals(Map.of("bowl", 3), soup.give(), "três tábuas dão quatro tigelas");

        Plan carrot = plan("golden_carrot", 1, Map.of("carrot", 1, "gold_nugget", 2, "gold_ingot", 1));
        assertEquals(Map.of("carrot", 1, "gold_nugget", 2, "gold_ingot", 1), carrot.take());
        assertEquals(Map.of("gold_nugget", 3), carrot.give());
    }

    /** O cru que falta é o que vai para a fila de procura, com a quantidade. */
    @Test
    void whatNobodyHasIsNamedByItsRaw() {
        Plan cake = plan("cake", 1, Map.of("wheat", 3, "egg", 1));

        assertFalse(cake.ready());
        assertEquals(Map.of("milk_bucket", 3, "sugar_cane", 2), cake.missing());
        assertEquals(Map.of("potato", 1), plan("baked_potato", 1, Map.of()).missing());
    }

    /** O mesmo ingrediente não é contado duas vezes. */
    @Test
    void theSameStockIsNotSpentTwice() {
        Plan stew = plan("rabbit_stew", 2, Map.of("cooked_rabbit", 1, "rabbit", 0, "carrot", 2, "potato", 2, "brown_mushroom", 2, "bowl", 2));

        assertEquals(Map.of("rabbit", 1), stew.missing());
    }

    /** O balde do bolo volta vazio, e a tigela volta depois da ceia. */
    @Test
    void theContainersComeBack() {
        Plan cake = plan("cake", 1, Map.of("wheat", 3, "egg", 1, "milk_bucket", 3, "sugar", 2));

        assertTrue(cake.ready());
        assertEquals(Map.of("bucket", 3), cake.give());
        assertTrue(dish("rabbit_stew").inABowl());
        assertFalse(dish("cookie").inABowl());
    }

    @Test
    void onlyWhatTheFarmGrowsNeverAppears() {
        assertTrue(KitchenMenu.isGrown("beetroot"));
        assertFalse(KitchenMenu.isGrown("egg"));
        assertEquals(0, KitchenMenu.servingsOf("golden_apple"), "a comida dourada não vai à ceia");
        assertEquals(4, KitchenMenu.servingsOf("mushroom_stew"));
        assertEquals(0, KitchenMenu.servingsOf("stone"));
    }
}
