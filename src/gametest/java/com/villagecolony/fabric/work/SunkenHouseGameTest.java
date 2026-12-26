package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.construction.model.ConstructionState;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.StructureBlueprintReader;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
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
 * Regra 758: a casa de entrada rebaixada (a {@code taiga_medium_house_1}, com a porta dois abaixo da rua) é assentada com a rua
 * dela no chão, e o vão que a planta desenha abaixo da rua — o quarto, o pátio e a escada da entrada — sai quando ela fecha.
 */
public class SunkenHouseGameTest implements FabricGameTest {

    private static final ResourceId HOUSE = ResourceId.vanilla("village/taiga/houses/taiga_medium_house_1");

    /** A camada da rua na planta. */
    private static final int STREET = 2;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "sunken_house_plan", tickLimit = 20)
    public void theStreetOfTheSunkenHouseIsAboveItsDoor(TestContext context) {
        Blueprint plan = StructureBlueprintReader.read(context.getWorld(), HOUSE).orElseThrow();

        context.assertTrue(plan.streetLayer() == STREET, "Regra 758: a casa rebaixada ficou com a rua na camada " + plan.streetLayer());
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "sunken_house_room", tickLimit = 40)
    public void theRoomBelowTheStreetIsOpenWhenTheHouseCloses(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos corner = context.getAbsolutePos(new BlockPos(0, 70, 0));
        StructureTemplate template = world.getStructureTemplateManager().getTemplate(Identifier.of(HOUSE.toString())).orElseThrow();

        for (int turns = 0; turns < 4; turns++) {
            Blueprint plan = StructureBlueprintReader.read(world, HOUSE).orElseThrow().rotated(turns);
            StructurePlacementData placement = new StructurePlacementData().setRotation(BlockRotation.values()[turns]);
            BlockBox turned = template.calculateBoundingBox(placement, BlockPos.ORIGIN);
            BlockPos pos = corner.add(-turned.getMinX(), 0, -turned.getMinZ());
            Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(corner));
            ConstructionProject project = ConstructionProject.plan(colony.id(), plan, MinecraftTypeAdapter.toColonyPos(corner));

            fill(world, corner, corner.getY() + STREET);
            project.moveTo(ConstructionState.PREPARING);
            project.moveTo(ConstructionState.BUILDING);

            for (BlueprintBlock piece : List.copyOf(project.remaining())) {
                world.setBlockState(MinecraftTypeAdapter.toBlockPos(project.worldPositionOf(piece)),
                        MinecraftTypeAdapter.toBlock(piece.block()).orElseThrow().getDefaultState(),
                        Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
                project.markPlaced(piece);
            }

            try {
                context.assertTrue(BuildClosing.closeIfDone(world, colony, project), "a casa pronta devia fechar");

                for (var at : Map.of("o pátio", new BlockPos(3, 1, 5), "a escada da entrada", new BlockPos(3, 2, 6), "o quarto",
                        new BlockPos(3, 1, 1), "o vão ao pé da cama", new BlockPos(3, 0, 1)).entrySet()) {
                    BlockPos open = StructureTemplate.transform(placement, at.getValue()).add(pos);

                    context.assertTrue(world.getBlockState(open).isAir(), "Regra 758: com " + turns + " giros, " + at.getKey()
                            + " ficou com " + world.getBlockState(open).getBlock());
                }

                // Onde a planta não desenha nada, o chão fica.
                BlockPos yard = StructureTemplate.transform(placement, new BlockPos(0, STREET, 0)).add(pos);

                context.assertTrue(world.getBlockState(yard).isOf(Blocks.DIRT), "Regra 758: com " + turns + " giros, o quintal foi cavado");
            } finally {
                VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
                fill(world, corner, Integer.MIN_VALUE);
            }
        }

        context.complete();
    }

    /** A porta e a cama ficam abaixo da rua: a metade de cima e a cabeceira também tomam o lugar do terreno. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "sunken_house_halves", tickLimit = 40)
    public void theDoorAndTheBedBelowTheStreetAreWhole(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos corner = context.getAbsolutePos(new BlockPos(0, 70, 0));
        Blueprint plan = StructureBlueprintReader.read(world, HOUSE).orElseThrow();
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(corner));
        ConstructionProject project = ConstructionProject.plan(colony.id(), plan, MinecraftTypeAdapter.toColonyPos(corner));

        fill(world, corner, corner.getY() + STREET);
        project.moveTo(ConstructionState.PREPARING);
        project.moveTo(ConstructionState.BUILDING);

        try {
            BuildClosing.finishBySurging(world, colony, project);

            int doors = 0;
            int beds = 0;

            for (BlueprintBlock piece : plan.blocks()) {
                BlockPos at = MinecraftTypeAdapter.toBlockPos(project.worldPositionOf(piece));
                BlockState state = world.getBlockState(at);
                Block wanted = MinecraftTypeAdapter.toBlock(piece.block()).orElseThrow();

                if (wanted instanceof DoorBlock) {
                    context.assertTrue(state.isOf(wanted) && world.getBlockState(at.up()).isOf(wanted),
                            "Regra 758: a porta ficou " + state.getBlock() + " e " + world.getBlockState(at.up()).getBlock());
                    doors++;
                } else if (wanted instanceof BedBlock) {
                    context.assertTrue(state.isOf(wanted) && world.getBlockState(at.offset(state.get(BedBlock.FACING))).isOf(wanted),
                            "Regra 758: a cama ficou pela metade");
                    beds++;
                }
            }

            context.assertTrue(doors > 0 && beds > 0, "a planta devia ter porta e cama: " + doors + " e " + beds);
        } finally {
            VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
            fill(world, corner, Integer.MIN_VALUE);
        }

        context.complete();
    }

    private static void fill(ServerWorld world, BlockPos corner, int top) {
        for (BlockPos at : BlockPos.iterate(corner.add(-2, -2, -2), corner.add(12, 12, 12))) {
            world.setBlockState(at.toImmutable(), at.getY() <= top ? Blocks.DIRT.getDefaultState() : Blocks.AIR.getDefaultState(),
                    Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
        }
    }
}
