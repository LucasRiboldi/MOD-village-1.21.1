package com.villagecolony.core.worker.model;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 552: quem não tem ofício da colônia tem nome brasileiro curto, sempre o mesmo. */
class ShortNamesTest {

    @Test
    void theSameVillagerAlwaysHasTheSameShortName() {
        UUID villager = UUID.fromString("16caf493-d0f2-441e-9dcc-0c67f05bd991");

        assertEquals(ShortNames.of(villager), ShortNames.of(villager));
        assertTrue(ShortNames.NAMES.contains(ShortNames.of(villager)));
    }

    @Test
    void theNamesAreShortAndNeverRepeat() {
        Set<String> seen = new HashSet<>();

        for (String name : ShortNames.NAMES) {
            assertTrue(name.length() <= 6, name + " é comprido demais para a placa");
            assertTrue(seen.add(name), name + " está duas vezes na lista");
        }
    }

    @Test
    void differentVillagersSpreadOverTheList() {
        Set<String> seen = new HashSet<>();

        for (int i = 0; i < 400; i++) {
            seen.add(ShortNames.of(new UUID(i * 7_919L, i * 104_729L)));
        }

        assertTrue(seen.size() > ShortNames.NAMES.size() / 2, "só " + seen.size() + " nomes saíram");
    }
}
