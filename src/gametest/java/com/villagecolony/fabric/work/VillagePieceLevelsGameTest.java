package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.EditLedger;
import com.villagecolony.gametest.GeneratedPiece;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.structure.processor.JigsawReplacementStructureProcessor;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.List;
import java.util.UUID;

/** O chão das peças da vila — Regras 794 a 796, achados 3 a 5 do jogo da 0.4.347: plantação, abóbora na porta e enfeite de alçapão. */
public class VillagePieceLevelsGameTest implements FabricGameTest {

    /** Regra 794: a plantação num morro de 4 fica com o chão em volta na altura dela, e dali ele desce em degraus de 1. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_farm_level", tickLimit = 80)
    public void theGroundReachesTheVillageFarmInSteps(TestContext context) {
        GradeSettledGameTest.Scene scene = new GradeSettledGameTest.Scene(context, 4_010_000,
                (x, z) -> Math.max(10, 14 - Math.max(0, Math.max(Math.max(14 - x, x - 20), Math.max(12 - z, z - 19)) - 1)));
        ServerWorld world = scene.world;
        UUID house = scene.house(3, 3, 10);

        for (BlockPos at : BlockPos.iterate(scene.base.add(14, 15, 12), scene.base.add(20, 15, 19))) {
            boolean edge = at.getX() == scene.base.getX() + 14 || at.getX() == scene.base.getX() + 20
                    || at.getZ() == scene.base.getZ() + 12 || at.getZ() == scene.base.getZ() + 19;

            world.setBlockState(at, (edge ? Blocks.MOSSY_COBBLESTONE : Blocks.FARMLAND).getDefaultState());
        }

        GeneratedPiece farm = new GeneratedPiece(world, "village/taiga/houses/taiga_small_farm_1",
                BlockBox.create(scene.base.add(14, 14, 12), scene.base.add(20, 20, 19)));

        scene.run(() -> {
            try {
                scene.apply();

                for (int x = 13; x <= 21; x++) {
                    for (int z = 11; z <= 20; z++) {
                        boolean inside = x >= 14 && x <= 20 && z >= 12 && z <= 19;
                        int height = GradeRampGameTest.top(world, scene.base.getX() + x, scene.base.getZ() + z) - scene.base.getY();

                        context.assertTrue(height == (inside ? 15 : 14),
                                "Regra 794: em " + x + ", " + z + " a altura ficou em " + height + (inside ? ", dentro" : ", colado") + " da plantação");
                    }
                }

                String wall = GradeRampGameTest.wall(world, scene.read(), scene.base);

                context.assertTrue(wall == null, "Regra 794: sobrou " + wall);
            } finally {
                farm.close();
            }
        }, house);
    }

    /** Regra 795: a abóbora na frente da porta não é o chão dela. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_pumpkin_door", tickLimit = 60)
    public void thePumpkinAtTheDoorIsNotTheGround(TestContext context) {
        GradeSettledGameTest.Scene scene = new GradeSettledGameTest.Scene(context, 4_040_000, 10);
        UUID house = steppedHouse(scene);
        BlockPos front = scene.base.add(14, 11, 18);

        scene.world.setBlockState(front, Blocks.PUMPKIN.getDefaultState());

        scene.run(() -> {
            List<DoorFronts.Entrance> doors = DoorFronts.entrances(scene.world, scene.base.add(12, 10, 12), scene.base.add(16, 14, 17));

            context.assertTrue(doors.size() == 1, "a casa devia ter uma entrada: " + doors);
            context.assertTrue(doors.getFirst().level() == scene.base.getY() + 10,
                    "Regra 795: a entrada ficou em cima da abóbora: " + doors.getFirst());
        }, house);
    }

    /** Regra 795: a altura medida em cima de um objeto é refeita quando ele sai. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_provisional_door", tickLimit = 60)
    public void theHeightMeasuredOnAnObjectIsMeasuredAgain(TestContext context) {
        GradeSettledGameTest.Scene scene = new GradeSettledGameTest.Scene(context, 4_070_000, 10);
        UUID house = steppedHouse(scene);
        BlockPos front = scene.base.add(14, 11, 18);

        scene.world.setBlockState(front, Blocks.BOOKSHELF.getDefaultState());

        scene.run(() -> {
            BlockPos side = scene.base.add(11, 10, 14);

            GradeMemory.keep(scene.id, scene.read());
            context.assertTrue(scene.read().anchor(side.getX(), side.getZ()) == scene.base.getY() + 11,
                    "a estante não enganou a altura: o teste não mede nada");
            scene.world.setBlockState(front, Blocks.AIR.getDefaultState());
            context.assertTrue(scene.read().anchor(side.getX(), side.getZ()) == scene.base.getY() + 10,
                    "Regra 795: a estante saiu e a casa continua um bloco acima");
        }, house);
    }

    /** Regra 797: a casa da vila gerada tem a altura da rua do molde, e o que está na frente da porta não a muda. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_template_street", tickLimit = 60)
    public void theVillageHouseKeepsTheStreetOfItsTemplate(TestContext context) {
        GradeSettledGameTest.Scene scene = new GradeSettledGameTest.Scene(context, 4_130_000, 10);
        ServerWorld world = scene.world;
        String name = "village/savanna/houses/savanna_small_house_7";
        BlockPos corner = scene.base.add(11, 10, 11);
        StructureTemplate template = world.getStructureTemplateManager().getTemplateOrBlank(Identifier.ofVanilla(name));
        BlockPos far = corner.add(template.getSize()).add(-1, -1, -1);

        template.place(world, corner, corner, new StructurePlacementData().addProcessor(JigsawReplacementStructureProcessor.INSTANCE),
                world.getRandom(), Block.NOTIFY_LISTENERS);

        GeneratedPiece house = new GeneratedPiece(world, name, BlockBox.create(corner, far));

        scene.run(() -> {
            try {
                BlockPos side = new BlockPos(corner.getX() - 1, corner.getY(), corner.getZ() + 2);
                int street = lowestEntrance(world, corner, far);

                // A terra entra antes da primeira leitura: a altura já lida fica guardada, e esconderia o erro.
                for (BlockPos at : BlockPos.iterate(corner.add(-2, 0, -2), far.add(2, 0, 2))) {
                    boolean around = at.getX() < corner.getX() || at.getX() > far.getX() || at.getZ() < corner.getZ()
                            || at.getZ() > far.getZ();

                    if (around && at.getY() == corner.getY()) {
                        world.setBlockState(at.withY(street + 1), Blocks.DIRT.getDefaultState());
                    }
                }

                context.assertTrue(lowestEntrance(world, corner, far) > street,
                        "o cenário: a terra em volta não enganou a medida, que deu " + lowestEntrance(world, corner, far)
                                + " com a rua em " + street);

                int planned = scene.read().anchor(side.getX(), side.getZ());

                context.assertTrue(planned == street,
                        "Regra 797: com um bloco de terra em volta, a casa foi de " + street + " para " + planned);
            } finally {
                house.close();
            }
        }, scene.house(2, 2, 10));
    }

    /** Regra 796: o enfeite de alçapão da taiga sai e o chão dele é nivelado; o alçapão do jogador fica. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_trapdoor_ornament", tickLimit = 80)
    public void theTrapdoorOrnamentLeavesAndItsGroundIsLevelled(TestContext context) {
        GradeSettledGameTest.Scene scene = new GradeSettledGameTest.Scene(context, 4_100_000,
                (x, z) -> x >= 14 && x <= 16 && z >= 12 && z <= 17 ? 12 : 10);
        ServerWorld world = scene.world;
        UUID house = scene.house(6, 12, 10);
        BlockPos players = scene.base.add(14, 14, 17);

        for (int z = 13; z <= 16; z++) {
            world.setBlockState(scene.base.add(15, 13, z), Blocks.SPRUCE_PLANKS.getDefaultState());
            world.setBlockState(scene.base.add(14, 14, z), Blocks.SPRUCE_TRAPDOOR.getDefaultState().with(TrapdoorBlock.OPEN, true), Block.NOTIFY_LISTENERS);
        }

        world.setBlockState(players, Blocks.SPRUCE_TRAPDOOR.getDefaultState(), Block.NOTIFY_LISTENERS);
        EditLedger.player(world, players, Blocks.AIR.getDefaultState(), world.getBlockState(players));

        GeneratedPiece ornament = new GeneratedPiece(world, "village/taiga/taiga_decoration_1",
                BlockBox.create(scene.base.add(14, 13, 12), scene.base.add(16, 14, 17)));

        scene.run(() -> {
            try {
                scene.apply();

                for (int z = 13; z <= 16; z++) {
                    int height = GradeRampGameTest.top(world, scene.base.getX() + 15, scene.base.getZ() + z) - scene.base.getY();

                    context.assertTrue(height == 10, "Regra 796: em " + z + " o enfeite ficou em " + height);
                }

                context.assertTrue(world.getBlockState(players).isOf(Blocks.SPRUCE_TRAPDOOR), "Regra 796: o alçapão do jogador saiu");
            } finally {
                ornament.close();
            }
        }, house);
    }

    /** Uma casa com o piso um acima do chão, a porta para o sul e uma escada dela no lado de fora. */
    private static int lowestEntrance(ServerWorld world, BlockPos corner, BlockPos far) {
        return DoorFronts.entrances(world, corner, far).stream().mapToInt(DoorFronts.Entrance::level).min().orElse(-99);
    }

    private static UUID steppedHouse(GradeSettledGameTest.Scene scene) {
        BlockPos base = scene.base;

        for (BlockPos at : BlockPos.iterate(base.add(12, 11, 12), base.add(16, 14, 16))) {
            scene.world.setBlockState(at, Blocks.BRICKS.getDefaultState());
        }

        BlockPos door = base.add(14, 12, 16);

        scene.world.setBlockState(door, Blocks.OAK_DOOR.getDefaultState().with(DoorBlock.FACING, Direction.NORTH)
                .with(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        scene.world.setBlockState(door.up(), Blocks.OAK_DOOR.getDefaultState().with(DoorBlock.FACING, Direction.NORTH)
                .with(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        scene.world.setBlockState(base.add(14, 11, 17), Blocks.BRICK_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.NORTH));

        UUID id = UUID.randomUUID();

        VillageColonyMod.BUILDINGS.register(new Building(id, scene.id, ResourceId.vanilla("house"),
                MinecraftTypeAdapter.toColonyPos(base.add(12, 10, 12)), MinecraftTypeAdapter.toColonyPos(base.add(16, 14, 17))));

        return id;
    }
}
