package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.integration.StructureBlueprintReader;
import com.villagecolony.gametest.GeneratedPiece;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Regra 731, na vila de pé: a entrada da casa que traz a própria escada é o pé dela, na altura da rua, e é essa a altura do
 * nivelamento em volta e o nó do grafo — mesmo com o chão da frente alto ou baixo demais.
 */
public class OwnStairsFrontsGameTest implements FabricGameTest {

    /** O pé da escada na planta sem giro (x, z) e a camada do chão em volta dela. */
    private static final Map<String, int[]> FEET = Map.of("savanna/houses/savanna_cartographer_1", new int[] {-1, 4, 0},
            "savanna/houses/savanna_library_1", new int[] {5, -1, 0}, "savanna/houses/savanna_butchers_shop_2", new int[] {-1, 4, 0},
            "savanna/houses/savanna_fisher_cottage_1", new int[] {3, -1, 1},
            "desert/houses/desert_cartographer_house_1", new int[] {-1, 5, 0},
            "snowy/houses/snowy_masons_house_1", new int[] {4, 9, 0}, "taiga/houses/taiga_medium_house_1", new int[] {5, 7, 2});

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "own_stairs_fronts", tickLimit = 40)
    public void aBuiltHouseWithItsOwnStairsIsEnteredByTheirFoot(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos corner = context.getAbsolutePos(new BlockPos(0, 90, 0));
        StringBuilder wrong = new StringBuilder();

        FEET.forEach((house, foot) -> {
            ResourceId id = ResourceId.vanilla("village/" + house);
            StructureTemplate template = world.getStructureTemplateManager().getTemplate(Identifier.of(id.toString())).orElseThrow();

            for (BlockRotation rotation : BlockRotation.values()) {
                StructurePlacementData placement = new StructurePlacementData().setRotation(rotation);
                BlockBox turned = template.calculateBoundingBox(placement, BlockPos.ORIGIN);
                BlockPos pos = corner.add(-turned.getMinX(), 0, -turned.getMinZ());
                BlockBox box = template.calculateBoundingBox(placement, pos);
                BlockPos at = StructureTemplate.transform(placement, new BlockPos(foot[0], foot[2], foot[1])).add(pos);
                Building building = new Building(UUID.randomUUID(), UUID.randomUUID(), id, at(box.getMinX(), box.getMinY(), box.getMinZ()),
                        at(box.getMaxX(), box.getMaxY(), box.getMaxZ()));

                fill(world, box, box.getMinY() - 1);
                template.place(world, pos, pos, placement, world.getRandom(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
                // O chão da frente ficou um acima da rua: a entrada é a mesma, e a altura pedida é a do pé da escada.
                world.setBlockState(at, Blocks.DIRT.getDefaultState(), Block.NOTIFY_LISTENERS);
                world.setBlockState(at.up(), Blocks.GRASS_BLOCK.getDefaultState(), Block.NOTIFY_LISTENERS);
                VillageColonyMod.BUILDINGS.register(building);

                try {
                    List<DoorFronts.Entrance> entrances = DoorFronts.entrances(world, new BlockPos(box.getMinX(), box.getMinY(),
                            box.getMinZ()), new BlockPos(box.getMaxX(), box.getMaxY(), box.getMaxZ()));

                    if (entrances.size() != 1 || !entrances.getFirst().front().equals(at.up())
                            || entrances.getFirst().level() != at.getY()) {
                        wrong.append(house).append(' ').append(rotation).append(": devia ser ").append(at.toShortString()).append(", leu ")
                                .append(entrances).append("; ");
                    }
                } finally {
                    VillageColonyMod.BUILDINGS.remove(building.id());
                    fill(world, box, Integer.MIN_VALUE);
                }
            }
        });

        context.assertTrue(wrong.length() == 0, "Regra 731: " + wrong);
        context.complete();
    }

    /** A peça da vila gerada, também a que desce ao porão. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "own_stairs_fronts_generated", tickLimit = 20)
    public void aGeneratedHouseWithItsOwnStairsIsEnteredByTheirFoot(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos corner = context.getAbsolutePos(new BlockPos(0, 90, 0));

        Map.of("village/taiga/houses/taiga_medium_house_1", new int[] {5, 7, 2},
                "village/savanna/houses/savanna_fisher_cottage_1", new int[] {3, -1, 1}).forEach((house, foot) -> {
                    BlockBox box = world.getStructureTemplateManager().getTemplate(Identifier.of(house)).orElseThrow()
                            .calculateBoundingBox(new StructurePlacementData(), corner);
                    BlockPos at = corner.add(foot[0], foot[2], foot[1]);

                    fill(world, box, corner.getY() + foot[2]);

                    try (GeneratedPiece ignored = new GeneratedPiece(world, house, box)) {
                        List<DoorFronts.Entrance> entrances = DoorFronts.entrances(world, corner,
                                new BlockPos(box.getMaxX(), box.getMaxY(), box.getMaxZ()));

                        context.assertTrue(entrances.size() == 1 && entrances.getFirst().front().equals(at)
                                && entrances.getFirst().level() == at.getY(), "Regra 731: " + house + " devia entrar por "
                                + at.toShortString() + ", leu " + entrances);
                    } finally {
                        fill(world, box, Integer.MIN_VALUE);
                    }
                });

        context.complete();
    }

    /** A obra da colônia assenta a planta com a rua no pé da escada, e não um abaixo da porta. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "own_stairs_plan", tickLimit = 20)
    public void thePlanWithItsOwnStairsHasTheStreetAtTheirFoot(TestContext context) {
        FEET.forEach((house, foot) -> {
            var plan = StructureBlueprintReader.read(context.getWorld(), ResourceId.vanilla("village/" + house)).orElseThrow();

            context.assertTrue(plan.streetLayer() == foot[2], "Regra 731: " + house + " com a rua na camada " + plan.streetLayer()
                    + ", devia ser " + foot[2]);
        });
        context.complete();
    }

    private static ColonyPos at(int x, int y, int z) {
        return new ColonyPos(x, y, z);
    }

    /** Terra até {@code top} em volta e debaixo da casa, e ar acima. */
    private static void fill(ServerWorld world, BlockBox box, int top) {
        for (BlockPos at : BlockPos.iterate(box.getMinX() - 2, box.getMinY() - 2, box.getMinZ() - 2, box.getMaxX() + 2,
                box.getMaxY() + 1, box.getMaxZ() + 2)) {
            world.setBlockState(at.toImmutable(), at.getY() <= top ? Blocks.DIRT.getDefaultState() : Blocks.AIR.getDefaultState(),
                    Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
        }
    }
}
