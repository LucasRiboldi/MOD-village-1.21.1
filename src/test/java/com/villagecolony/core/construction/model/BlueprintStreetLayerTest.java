package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A camada da rua — sessão de jogo de 2026-09-26, pedido do autor: "não deve
 * ser construído as camadas de terra na base das construções; o chão da
 * construção e a porta devem estar na altura da rua".
 *
 * <p>Toda casa de vila do jogo marca com o encaixe da rua a altura do caminho.
 * Na {@code plains_small_house_5} ele está na camada 1, e a camada 0 é só
 * terra: fundação enterrada. O mod punha a camada 0 um bloco acima do chão, e
 * a casa saía sobre um monte de terra com a porta três blocos acima da rua.
 */
class BlueprintStreetLayerTest {

    private static final ResourceId DIRT = ResourceId.vanilla("dirt");

    private static final ResourceId GRASS = ResourceId.vanilla("grass_block");

    private static final ResourceId COBBLE = ResourceId.vanilla("cobblestone");

    private static final ResourceId PLANKS = ResourceId.vanilla("oak_planks");

    private static final ResourceId DOOR = ResourceId.vanilla("oak_door");

    /** A casa 5 de planície, em miniatura: terra em 0, piso e degrau em 1, porta em 2. */
    private static Blueprint smallHouseFive() {
        return Blueprint.of(ResourceId.vanilla("village/plains/houses/test_five"), List.of(
                new BlueprintBlock(new ColonyPos(0, 0, 0), DIRT),
                new BlueprintBlock(new ColonyPos(1, 0, 0), DIRT),
                new BlueprintBlock(new ColonyPos(0, 1, 0), COBBLE),
                new BlueprintBlock(new ColonyPos(1, 1, 0), PLANKS),
                new BlueprintBlock(new ColonyPos(2, 1, 0), GRASS),
                new BlueprintBlock(new ColonyPos(1, 2, 0), DOOR))).withStreetLayer(1);
    }

    @Test
    void aPlanReadWithoutAStreetConnectorHasNoStreetLayer() {
        Blueprint plain = Blueprint.of(ResourceId.vanilla("x"), List.of(
                new BlueprintBlock(new ColonyPos(0, 0, 0), DIRT)));

        assertFalse(plain.hasStreetLayer());
        assertFalse(plain.isBuried(plain.blocks().get(0)), "sem camada da rua nada é enterrado");
        assertEquals(new ColonyPos(5, 70, 5), plain.originFor(new ColonyPos(5, 70, 5)),
                "sem camada da rua a origem é a de sempre, um acima do chão");
    }

    /** O que fica abaixo da rua é fundação enterrada; terra e grama na altura da rua, o chão já é. */
    @Test
    void theFoundationBelowTheStreetAndTheSoilOnItAreBuried() {
        Blueprint house = smallHouseFive();

        assertFalse(house.isBuried(house.blocks().get(0)), "terra abaixo da rua é construída desde 03-10");
        assertTrue(house.isBuried(house.blocks().get(4)), "grama na altura da rua");
        assertFalse(house.isBuried(house.blocks().get(2)), "o pedregulho do piso é construído");
        assertFalse(house.isBuried(house.blocks().get(3)), "a tábua do piso é construída");
        assertFalse(house.isBuried(house.blocks().get(5)), "a porta é construída");
    }

    /**
     * A base da planta é construída — pedido do autor, 2026-10-02: o que não é
     * solo abaixo da rua (pedregulho, tábua) não é mais dado como chão.
     */
    @Test
    void theBaseBelowTheStreetIsBuiltUnlessItIsSoil() {
        Blueprint plan = Blueprint.of(ResourceId.vanilla("x"), List.of(
                new BlueprintBlock(new ColonyPos(0, 0, 0), COBBLE),
                new BlueprintBlock(new ColonyPos(1, 0, 0), DIRT),
                new BlueprintBlock(new ColonyPos(0, 1, 0), PLANKS),
                new BlueprintBlock(new ColonyPos(0, 2, 0), DOOR))).withStreetLayer(1);

        assertFalse(plan.isBuried(plan.blocks().get(0)), "o pedregulho da base é construído");
        assertFalse(plan.isBuried(plan.blocks().get(1)), "a terra da base é construída — só a grama fica (03-10)");
        assertTrue(plan.isBase(plan.blocks().get(0)), "abaixo da rua é base");
        assertTrue(plan.isBase(plan.blocks().get(2)), "a camada da rua é base");
        assertFalse(plan.isBase(plan.blocks().get(3)), "a porta não é base");
    }

    /**
     * O lote diz "o piso vai em y = 70" (um acima do chão, que está em 69). A
     * camada da rua tem de cair no chão — 69 —, e para isso a origem desce a
     * altura da camada mais um.
     */
    @Test
    void theStreetLayerLandsOnTheGround() {
        Blueprint house = smallHouseFive();

        ColonyPos origin = house.originFor(new ColonyPos(5, 70, 5));

        assertEquals(new ColonyPos(5, 68, 5), origin);
        assertEquals(69, origin.y() + house.streetLayer(), "a camada da rua no chão");
        assertEquals(70, origin.y() + 2, "a porta um acima do chão, na altura de quem anda na rua");
    }

    @Test
    void aStreetLayerAtTheBottomSinksTheOriginByOne() {
        Blueprint floorAtZero = Blueprint.of(ResourceId.vanilla("x"), List.of(
                new BlueprintBlock(new ColonyPos(0, 0, 0), COBBLE))).withStreetLayer(0);

        assertEquals(new ColonyPos(1, 69, 1), floorAtZero.originFor(new ColonyPos(1, 70, 1)));
        assertFalse(floorAtZero.isBuried(floorAtZero.blocks().get(0)), "o piso na camada 0 é construído");
    }

    /** Regra 824: a casa com degrau próprio pisa toda acima do chão, e a rua é a camada logo abaixo da planta. */
    @Test
    void theStreetMayBeRightBelowThePlan() {
        Blueprint raised = Blueprint.of(ResourceId.vanilla("x"), List.of(
                new BlueprintBlock(new ColonyPos(0, 0, 0), COBBLE))).withStreetLayer(Blueprint.BELOW_THE_PLAN);

        assertTrue(raised.hasStreetLayer());
        assertEquals(new ColonyPos(1, 70, 1), raised.originFor(new ColonyPos(1, 70, 1)));
        assertFalse(raised.isBase(raised.blocks().get(0)), "o piso fica acima do chão, e não no lugar dele");
        assertTrue(raised.rotated(1).hasStreetLayer());
        assertThrows(IllegalArgumentException.class, () -> raised.withStreetLayer(-2));
    }

    @Test
    void turningThePlanKeepsItsStreetLayer() {
        assertEquals(1, smallHouseFive().rotated(1).streetLayer());
        assertTrue(smallHouseFive().rotated(3).hasStreetLayer());
    }

    @Test
    void onlyGrassIsLeftToTheGround() {
        Blueprint grass = Blueprint.of(ResourceId.vanilla("x"), List.of(
                new BlueprintBlock(new ColonyPos(0, 0, 0), GRASS))).withStreetLayer(0);

        assertTrue(grass.isBuried(grass.blocks().get(0)), "grama na altura da rua é o chão");

        for (String built : List.of("dirt", "coarse_dirt", "podzol", "sand", "red_sand", "snow_block", "mud",
                "dirt_path", "farmland", "gravel", "cobblestone", "oak_stairs")) {
            Blueprint plan = Blueprint.of(ResourceId.vanilla("x"), List.of(
                    new BlueprintBlock(new ColonyPos(0, 0, 0), ResourceId.vanilla(built)))).withStreetLayer(0);

            assertFalse(plan.isBuried(plan.blocks().get(0)), built + " na altura da rua é construído");
        }
    }

    /** A plantação constrói a base inteira, grama inclusive — autor, 2026-10-03. */
    @Test
    void aPlantationBuildsItsWholeBase() {
        Blueprint farm = Blueprint.of(ResourceId.vanilla("village/plains/houses/plains_small_farm_1"), List.of(
                new BlueprintBlock(new ColonyPos(0, 0, 0), GRASS))).withStreetLayer(0);

        assertTrue(farm.isPlantation());
        assertFalse(farm.isBuried(farm.blocks().get(0)), "na roça até a grama da base é construída");
    }
}
