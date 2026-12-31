package com.villagecolony.gametest;

import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.StructureBlueprintReader;
import com.villagecolony.fabric.work.BuriedPieces;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.UUID;

/**
 * A casa na altura da rua — sessão de jogo de 2026-09-26: a
 * {@code plains_small_house_5} saiu sobre um monte de terra, piso em 67, porta
 * em 68, com a rua em 63-65. Pedido do autor: sem camadas de terra na base, chão
 * e porta na altura da rua.
 */
public class StreetLevelGameTest implements FabricGameTest {

    private static final List<String> PLAINS_HOUSES = List.of(
            "plains_small_house_1", "plains_small_house_2", "plains_small_house_3",
            "plains_small_house_4", "plains_small_house_5", "plains_small_house_6",
            "plains_small_house_7", "plains_small_house_8", "plains_medium_house_1",
            "plains_medium_house_2", "plains_big_house_1", "plains_shepherds_house_1",
            "plains_temple_3", "plains_temple_4", "plains_library_1", "plains_fisher_cottage_1");

    private static Blueprint read(TestContext context, String house) {
        return StructureBlueprintReader.read(context.getWorld(),
                ResourceId.vanilla("village/plains/houses/" + house)).orElseThrow();
    }

    /**
     * A camada da rua de cada casa, medida no NBT do jogo: uma abaixo da porta mais baixa, ou duas quando a planta traz o
     * degrau dela (Regra 824) — e aí ela pode ficar logo abaixo da planta, em -1. O templo 4 tem a porta na camada 0 e não
     * tem camada da rua dentro da planta — ele fica como sempre foi.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "street_level", tickLimit = 20)
    public void eachPlainsHouseHasItsStreetOneBelowItsDoor(TestContext context) {
        java.util.Map<String, Integer> expected = java.util.Map.of(
                "plains_small_house_1", -1, "plains_small_house_4", -1,
                "plains_small_house_5", 0, "plains_small_house_6", 0, "plains_medium_house_1", 0,
                "plains_shepherds_house_1", 0, "plains_big_house_1", 0);

        StringBuilder wrong = new StringBuilder();

        expected.forEach((house, layer) -> {
            Blueprint plan = read(context, house);

            if (plan.streetLayer() != layer) {
                wrong.append(house).append(" rua em ").append(plan.streetLayer())
                        .append(", devia ser ").append(layer).append("; ");
            }
        });

        context.assertTrue(wrong.length() == 0, wrong.toString());
        context.assertFalse(read(context, "plains_temple_4").hasStreetLayer(),
                "o templo 4 tem a porta na camada 0: não há camada da rua dentro dele");

        for (String house : PLAINS_HOUSES) {
            Blueprint plan = read(context, house);

            plan.blocks().stream()
                    .filter(block -> block.block().path().endsWith("_door"))
                    .mapToInt(block -> block.offset().y())
                    .min()
                    .ifPresent(door -> context.assertTrue(
                            !plan.hasStreetLayer() || door == plan.streetLayer() + 1 || door == plan.streetLayer() + 2,
                            house + ": porta em " + door + ", rua em " + plan.streetLayer()));
        }

        context.complete();
    }

    /** Regra 824: as casas que nasciam com o degrau da porta enterrado ficam um bloco acima, e as sem degrau não mudam. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "street_level", tickLimit = 20)
    public void aHouseWithItsOwnDoorstepStandsOnTheGround(TestContext context) {
        StringBuilder wrong = new StringBuilder();
        java.util.Map.of("taiga/houses/taiga_small_house_2", -1, "taiga/houses/taiga_small_house_3", -1,
                "taiga/houses/taiga_small_house_5", -1, "plains/houses/plains_small_house_7", -1,
                "plains/houses/plains_weaponsmith_1", -1, "taiga/houses/taiga_small_house_1", 0,
                "desert/houses/desert_small_house_1", 0, "plains/houses/plains_butcher_shop_1", 0).forEach((path, layer) -> {
                    Blueprint plan = StructureBlueprintReader.read(context.getWorld(),
                            ResourceId.vanilla("village/" + path)).orElseThrow();
                    if (!plan.hasStreetLayer() || plan.streetLayer() != layer || plan.rotated(1).streetLayer() != layer) {
                        wrong.append(path).append(" rua em ").append(plan.streetLayer()).append(", devia ser ").append(layer)
                                .append("; ");
                    }
                });
        context.assertTrue(wrong.length() == 0, "Regra 824: " + wrong);
        context.complete();
    }

    /**
     * Regra 539: sem porta, o encaixe da rua fica um acima do chão. Com a rua na camada dele, a forja aberta nascia um
     * bloco enterrada, com relva nos vãos.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "street_level", tickLimit = 20)
    public void aPlanWithoutADoorHasItsStreetOneBelowTheConnector(TestContext context) {
        java.util.Map.of("taiga/houses/taiga_armorer_2", 0, "taiga/houses/taiga_weaponsmith_2", 0,
                "plains/houses/plains_animal_pen_1", 0, "desert/houses/desert_large_farm_1", 1,
                "savanna/houses/savanna_small_farm", 1, "plains/houses/plains_large_farm_1", 0).forEach((path, layer) -> {
                    Blueprint plan = StructureBlueprintReader.read(context.getWorld(),
                            ResourceId.vanilla("village/" + path)).orElseThrow();
                    context.assertTrue(plan.streetLayer() == layer,
                            path + ": rua em " + plan.streetLayer() + ", devia ser " + layer);
                });
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "street_level", tickLimit = 20)
    public void theHouseOfTheSessionHasItsStreetOnItsDirt(TestContext context) {
        context.assertTrue(read(context, "plains_small_house_5").streetLayer() == 0,
                "a casa 5 devia ter a rua na camada 0 (a terra), com o degrau acima dela");
        // A casa grande tem o piso de pedra na camada 0 e a porta na 1: a rua é a camada 0 (Regra 369).
        context.assertTrue(StructureBlueprintReader.read(context.getWorld(),
                        StructureBlueprintReader.BIG_HOUSE_MOD).orElseThrow().streetLayer() == 0,
                "a BigHouseMOD devia ter a rua na camada 0, a do piso");
        context.complete();
    }

    /**
     * O celeiro não tem porta nem encaixe, e a camada 0 dele está debaixo do
     * piso: a rua fica na camada 0, e as paredes saem do nível de andar.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "street_level", tickLimit = 20)
    public void theBarnStandsOnTheGroundAndNotOneAboveIt(TestContext context) {
        Blueprint barn = StructureBlueprintReader.read(context.getWorld(),
                new ResourceId("villagecolony", "colony/barn_majest")).orElseThrow();
        Blueprint storage = StructureBlueprintReader.read(context.getWorld(),
                new ResourceId("villagecolony", "colony/storage_majest")).orElseThrow();

        context.assertTrue(barn.hasStreetLayer() && barn.streetLayer() == 0,
                "o celeiro devia ter a rua na camada 0 (a camada 0 é debaixo do piso)");
        // Regra 115: o piso do armazém vai no nível do chão e o lote é nivelado, como numa casa.
        context.assertTrue(storage.hasStreetLayer() && storage.streetLayer() == 0,
                "o armazém devia pisar na camada 0, no nível do chão");
        context.complete();
    }

    /**
     * A obra aberta num lote de grama: a porta fica dois acima do chão, com o degrau no meio (Regra 824), a grama
     * da base é o chão, e a terra da fundação é construída — autor,
     * 2026-10-03: <i>"retirar as bases das obras que forem exclusivamente
     * grama"</i>. Até então toda terra da base contava como chão.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "street_level_lot", tickLimit = 40)
    public void aHouseOpenedOnGrassHasItsDoorstepOnTheGroundAndOnlyGrassIsLeftToIt(TestContext context) {
        Blueprint plan = read(context, "plains_small_house_5");

        BlockPos corner = context.getAbsolutePos(new BlockPos(0, 1, 0)).add(0, 0, 40);
        int ground = corner.getY() + 1;

        for (int x = 0; x < plan.size().x(); x++) {
            for (int z = 0; z < plan.size().z(); z++) {
                context.getWorld().setBlockState(corner.add(x, 0, z), Blocks.DIRT.getDefaultState());
                context.getWorld().setBlockState(corner.add(x, 1, z), Blocks.GRASS_BLOCK.getDefaultState());
            }
        }

        // O lote responde "piso um acima do chão".
        ColonyPos floor = new ColonyPos(corner.getX(), ground + 1, corner.getZ());
        ConstructionProject project = ConstructionProject.plan(UUID.randomUUID(), plan, plan.originFor(floor));

        BuriedPieces.markHeldByTheGround(context.getWorld(), project);

        int doorY = plan.blocks().stream()
                .filter(block -> block.block().path().endsWith("_door"))
                .mapToInt(block -> project.worldPositionOf(block).y())
                .min().orElseThrow();

        context.assertTrue(doorY == ground + 2,
                "a porta devia ficar em " + (ground + 2) + " (o degrau e ela acima do chão), ficou em " + doorY);

        boolean dirtToBuild = false;

        for (BlueprintBlock left : project.remaining()) {
            String name = left.block().path();

            context.assertFalse(plan.isBase(left) && name.equals("grass_block"),
                    "a grama da base é o chão e não devia sobrar para construir: " + left.offset());
            dirtToBuild |= plan.isBase(left) && name.equals("dirt");
        }

        context.assertTrue(dirtToBuild, "a terra da fundação devia ser construída pela regra de 03-10");
        context.complete();
    }

    /** O piso na altura da rua toma o lugar da grama; um baú ou uma tábua, não. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "street_level", tickLimit = 20)
    public void theStreetFloorReplacesNaturalGroundOnly(TestContext context) {
        Blueprint plan = Blueprint.of(ResourceId.vanilla("test_street_floor"), List.of(
                new BlueprintBlock(new ColonyPos(0, 0, 0), ResourceId.vanilla("cobblestone")),
                new BlueprintBlock(new ColonyPos(0, 1, 0), ResourceId.vanilla("oak_planks"))))
                .withStreetLayer(0);

        BlockPos grass = context.getAbsolutePos(new BlockPos(1, 1, 1));
        BlockPos chest = context.getAbsolutePos(new BlockPos(3, 1, 1));
        BlockPos planks = context.getAbsolutePos(new BlockPos(5, 1, 1));

        context.getWorld().setBlockState(grass, Blocks.GRASS_BLOCK.getDefaultState());
        context.getWorld().setBlockState(chest, Blocks.CHEST.getDefaultState());
        context.getWorld().setBlockState(planks, Blocks.OAK_PLANKS.getDefaultState());

        BlueprintBlock floor = plan.blocks().get(0);
        BlueprintBlock above = plan.blocks().get(1);

        context.assertTrue(BuriedPieces.mayReplaceGround(context.getWorld(), plan, floor, grass),
                "o piso da rua não pôde tomar o lugar da grama");
        context.assertFalse(BuriedPieces.mayReplaceGround(context.getWorld(), plan, floor, chest),
                "o piso tomaria o lugar de um baú");
        context.assertFalse(BuriedPieces.mayReplaceGround(context.getWorld(), plan, floor, planks),
                "o piso tomaria o lugar de uma tábua posta por alguém");
        context.assertFalse(BuriedPieces.mayReplaceGround(context.getWorld(), plan, above, grass),
                "só a camada da rua troca terreno; a de cima não");
        context.complete();
    }

    /**
     * A obra aberta não se protege de si mesma — playtest de 2026-10-02.
     *
     * <p>O teste acima não registrava a obra, e passava. No jogo a obra está
     * aberta, a posição fica dentro dela, e a proteção da obra aberta dizia
     * "não": o piso da casa 58405bf6 foi pulado 90 vezes e ela ficou com grama
     * por chão. Aqui a obra está registrada, e a base abaixo da rua (pedido do
     * autor do mesmo dia) também toma o lugar da pedra.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "street_level", tickLimit = 20)
    public void theBaseReplacesTheGroundInsideItsOwnOpenSite(TestContext context) {
        Blueprint plan = Blueprint.of(ResourceId.vanilla("test_open_site_base"), List.of(
                new BlueprintBlock(new ColonyPos(0, 0, 0), ResourceId.vanilla("cobblestone")),
                new BlueprintBlock(new ColonyPos(0, 1, 0), ResourceId.vanilla("oak_planks")),
                new BlueprintBlock(new ColonyPos(0, 2, 0), ResourceId.vanilla("oak_planks"))))
                .withStreetLayer(1);

        BlockPos stone = context.getAbsolutePos(new BlockPos(1, 1, 1));
        BlockPos grass = stone.up();
        BlockPos dirt = grass.up();

        context.getWorld().setBlockState(stone, Blocks.STONE.getDefaultState());
        context.getWorld().setBlockState(grass, Blocks.GRASS_BLOCK.getDefaultState());
        context.getWorld().setBlockState(dirt, Blocks.DIRT.getDefaultState());

        UUID colonyId = UUID.randomUUID();
        ConstructionProject project = ConstructionProject.plan(
                colonyId, plan, MinecraftTypeAdapter.toColonyPos(stone));

        com.villagecolony.VillageColonyMod.CONSTRUCTIONS.register(project);

        try {
            context.assertTrue(com.villagecolony.fabric.integration.BlockProtection.isColonyBuilt(grass),
                    "a obra registrada devia cobrir a posição — sem isso o teste não mede nada");
            context.assertTrue(BuriedPieces.mayReplaceGround(context.getWorld(), plan, plan.blocks().get(1), grass),
                    "o piso da rua não tomou o lugar da grama dentro da própria obra");
            context.assertTrue(BuriedPieces.mayReplaceGround(context.getWorld(), plan, plan.blocks().get(0), stone),
                    "a base abaixo da rua não tomou o lugar da pedra");
            context.assertFalse(BuriedPieces.mayReplaceGround(context.getWorld(), plan, plan.blocks().get(2), dirt),
                    "acima da rua não se troca terreno");
        } finally {
            com.villagecolony.VillageColonyMod.CONSTRUCTIONS.removeOfColony(colonyId);
        }

        context.complete();
    }

    /** O piso de grama do curral sobre pedra do terreno não é "chão já pronto": a pedra sai e vem a terra (Regra 253). */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "street_level", tickLimit = 20)
    public void aPenFloorOnStoneIsNotHeldByTheGround(TestContext context) {
        List<BlueprintBlock> floor = List.of(new BlueprintBlock(new ColonyPos(0, 0, 0), ResourceId.vanilla("grass_block")));
        Blueprint pen = Blueprint.of(ResourceId.vanilla("large_animal_pen"), floor).withStreetLayer(0);
        Blueprint house = Blueprint.of(ResourceId.vanilla("test_house"), floor).withStreetLayer(0);
        BlockPos stone = context.getAbsolutePos(new BlockPos(1, 1, 1));
        BlockPos grass = context.getAbsolutePos(new BlockPos(3, 1, 1));
        BlueprintBlock piece = pen.blocks().get(0);

        context.getWorld().setBlockState(stone, Blocks.STONE.getDefaultState());
        context.getWorld().setBlockState(grass, Blocks.GRASS_BLOCK.getDefaultState());

        context.assertFalse(BuriedPieces.heldByTheGround(context.getWorld(), pen, piece, stone),
                "a pedra do terreno segurou o piso do curral");
        context.assertTrue(BuriedPieces.mayShapePenFloor(context.getWorld(), pen, piece, stone),
                "o curral não tomou o lugar da pedra");
        context.assertTrue(BuriedPieces.heldByTheGround(context.getWorld(), pen, piece, grass),
                "a grama deixou de segurar o piso do curral");
        context.assertFalse(BuriedPieces.mayShapePenFloor(context.getWorld(), pen, piece, grass),
                "o curral trocou grama por grama");
        context.assertTrue(BuriedPieces.heldByTheGround(context.getWorld(), house, house.blocks().get(0), stone),
                "a regra do curral vazou para a casa");
        context.assertFalse(BuriedPieces.mayShapePenFloor(context.getWorld(), house, house.blocks().get(0), stone),
                "a casa trocou a pedra");
        context.complete();
    }
}
