package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A cova de alçapões é enchida (Regra 540) e a estrutura sem lavoura não tem água dentro (Regra 541). */
class TemplateRepairsTest {

    private static final ResourceId HOUSE = ResourceId.vanilla("village/taiga/houses/a_house");

    private static final ResourceId GRASS = ResourceId.vanilla("grass_block");

    private static BlueprintBlock block(int x, int y, int z, String name) {
        return new BlueprintBlock(new ColonyPos(x, y, z), ResourceId.vanilla(name));
    }

    private static BlueprintBlock trapdoor(int x, int z, boolean upright) {
        return new BlueprintBlock(new ColonyPos(x, 1, z), ResourceId.vanilla("spruce_trapdoor"), false, Optional.empty(),
                upright ? Map.of("half", "bottom", "open", "true") : Map.of("half", "bottom"));
    }

    private static List<BlueprintBlock> planter(boolean upright) {
        return new ArrayList<>(List.of(block(1, 0, 1, "grass_block"), trapdoor(0, 1, upright), trapdoor(2, 1, upright),
                trapdoor(1, 0, upright), trapdoor(1, 2, upright)));
    }

    @Test
    void aPlanterOfUprightTrapdoorsIsFilledAndItsPlantGoesOnTop() {
        List<BlueprintBlock> planter = planter(true);
        planter.add(block(1, 1, 1, "large_fern"));

        var changes = TemplateRepairs.of(HOUSE, planter, 0);

        assertEquals(Map.of(new ColonyPos(1, 1, 1), Optional.of(GRASS), new ColonyPos(1, 2, 1),
                Optional.of(ResourceId.vanilla("fern"))), changes);
        assertEquals(planter.size() + 1, TemplateRepairs.applied(planter, changes).size());
    }

    @Test
    void flatTrapdoorsAndOpenSidesAreNotATrap() {
        assertTrue(TemplateRepairs.of(HOUSE, planter(false), 0).isEmpty(), "alçapão deitado não prende");
        List<BlueprintBlock> open = planter(true);
        open.remove(open.size() - 1);
        assertTrue(TemplateRepairs.of(HOUSE, open, 0).isEmpty(), "com um lado aberto se sai andando");
    }

    @Test
    void waterBecomesGroundUpToTheGroundLayerAndLeavesAboveIt() {
        List<BlueprintBlock> pond = List.of(block(0, 1, 0, "grass_block"), block(1, 1, 0, "water"),
                block(2, 1, 0, "oak_planks"), block(1, 2, 0, "water"));

        assertEquals(Map.of(new ColonyPos(1, 1, 0), Optional.of(GRASS), new ColonyPos(1, 2, 0), Optional.empty()),
                TemplateRepairs.of(HOUSE, pond, 1));
        assertEquals(Optional.of(ResourceId.vanilla("sandstone")), TemplateRepairs.of(
                ResourceId.vanilla("village/desert/houses/a_house"), pond, 1).get(new ColonyPos(1, 1, 0)));
    }

    @Test
    void theSeaPickleLeavesTheHouse() {
        List<BlueprintBlock> house = List.of(block(0, 1, 0, "cut_sandstone"), block(0, 2, 0, "sea_pickle"));

        assertEquals(Map.of(new ColonyPos(0, 2, 0), Optional.empty()),
                TemplateRepairs.of(ResourceId.vanilla("village/desert/houses/a_house"), house, 0));
    }

    @Test
    void theFarmAndTheWellKeepTheirWater() {
        List<BlueprintBlock> farm = List.of(block(0, 0, 0, "farmland"), block(1, 0, 0, "water"));

        assertTrue(TemplateRepairs.of(HOUSE, farm, 0).isEmpty(), "a roça precisa da água");
        assertTrue(TemplateRepairs.of(ResourceId.vanilla("village/taiga/town_centers/a_well"),
                List.of(block(0, 0, 0, "cobblestone"), block(1, 0, 0, "water")), 0).isEmpty(), "o poço é da praça");
        assertFalse(TemplateRepairs.dries(new ResourceId("villagecolony", "colony/barn_majest"), List.of()));
    }
}
