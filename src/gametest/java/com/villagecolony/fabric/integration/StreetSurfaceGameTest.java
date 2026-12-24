package com.villagecolony.fabric.integration;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.UUID;

/**
 * O chão de rua da colônia é só o caminho do chão, e é da vila (autor, 2026-10-28, depois do jogo da 0.3.104: "voltar
 * para utilizar apenas blocos de caminho", Regras 138 e 614): só bloco de caminho conta como calçado, e o bloco de uma coluna que a colônia assentou ninguém minera nem recolhe.
 */
public class StreetSurfaceGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "street_surface", tickLimit = 20)
    public void theColonyStreetIsProtected(TestContext context) {
        var world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos street = context.getAbsolutePos(new BlockPos(2, 1, 2));
        BlockPos wild = context.getAbsolutePos(new BlockPos(6, 1, 6));

        context.setBlockState(new BlockPos(2, 1, 2), Blocks.GRAVEL);
        context.setBlockState(new BlockPos(6, 1, 6), Blocks.GRAVEL);
        SweepState.ROADS.put(colonyId, new com.villagecolony.core.construction.model.ColonyRoads(colonyId,
                com.villagecolony.fabric.adapter.MinecraftTypeAdapter.toColonyPos(street),
                java.util.List.of(com.villagecolony.core.construction.model.ColonyRoads.column(street.getX(), street.getZ()))));

        try {
            context.assertFalse(BlockProtection.mayBreak(world, street, world.getBlockState(street)),
                    "o cascalho da rua da colônia não pode ser recolhido");
            context.assertTrue(BlockProtection.mayBreak(world, wild, world.getBlockState(wild)),
                    "o cascalho fora da rua continua coletável");
        } finally {
            SweepState.ROADS.remove(colonyId);
        }

        context.complete();
    }

    /**
     * Regra 614 (jogo da 0.4.298: 53 colunas da linha com arenito, cascalho, pedra, terra ou areia): na coluna que a colônia
     * assentou, só bloco de caminho conta como calçado, e o Zelador troca o resto.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "street_surface_path_only", tickLimit = 20)
    public void whatIsNotAPathBlockIsPavedAgain(TestContext context) {
        var world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos street = context.getAbsolutePos(new BlockPos(2, 2, 2));
        var graphs = com.villagecolony.data.save.ColonySavedData.get(world.getServer()).roadGraphs();

        world.setBlockState(street.down(), Blocks.STONE.getDefaultState());
        graphs.markLaid(colonyId, street.getX(), street.getZ());

        for (net.minecraft.block.Block old : new net.minecraft.block.Block[] {Blocks.GRAVEL, Blocks.SMOOTH_SANDSTONE,
                Blocks.PACKED_MUD, Blocks.DIRT, Blocks.SAND}) {
            world.setBlockState(street, old.getDefaultState());
            context.assertFalse(RoadPaving.isAlreadyPaved(world, street), "Regra 614: " + old + " conta como rua calçada");
        }

        world.setBlockState(street, Blocks.DIRT_PATH.getDefaultState());
        context.assertTrue(RoadPaving.isAlreadyPaved(world, street), "o caminho de terra não conta como rua calçada");
        context.complete();
    }
}
