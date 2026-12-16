package com.villagecolony.fabric.work;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

/**
 * O pedreiro alisa o chão da vila — autor, 2026-10-29: tira o calombo, tampa o buraco e deixa todo chão com degrau de no
 * máximo 1, pondo e tirando solo; casa, roça e o que não é chão ficam ({@link GroundSmoothing}).
 */
public class GroundSmoothingGameTest implements FabricGameTest {

    private static final int FLOOR = 2;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "ground_smoothing_support", tickLimit = 20)
    public void onlyShallowNaturalGroundVoidsGetSupport(TestContext context) {
        for (int x = 2; x <= 4; x++) {
            context.setBlockState(new BlockPos(x, 0, 2), Blocks.STONE);
            context.setBlockState(new BlockPos(x, 4, 2), Blocks.GRASS_BLOCK);
        }
        context.setBlockState(new BlockPos(2, 3, 2), Blocks.AIR);
        context.setBlockState(new BlockPos(2, 2, 2), Blocks.AIR);
        context.setBlockState(new BlockPos(2, 1, 2), Blocks.AIR);
        context.setBlockState(new BlockPos(3, 3, 2), Blocks.AIR);
        context.setBlockState(new BlockPos(3, 2, 2), Blocks.AIR);
        context.setBlockState(new BlockPos(3, 1, 2), Blocks.AIR);
        context.setBlockState(new BlockPos(4, 0, 2), Blocks.AIR);
        context.setBlockState(new BlockPos(4, 3, 2), Blocks.AIR);
        context.setBlockState(new BlockPos(4, 2, 2), Blocks.AIR);
        context.setBlockState(new BlockPos(4, 1, 2), Blocks.AIR);
        BlockPos base = context.getAbsolutePos(new BlockPos(2, 4, 2));
        context.assertTrue(GroundSmoothing.repairShallowSupport(context.getWorld(), base), "buraco raso não foi reparado");
        context.assertTrue(context.getWorld().getBlockState(base.down(3)).isOf(Blocks.DIRT), "apoio incompleto");
        BlockPos deep = context.getAbsolutePos(new BlockPos(4, 4, 2));
        context.assertFalse(GroundSmoothing.repairShallowSupport(context.getWorld(), deep), "caverna profunda foi preenchida");
        context.complete();
    }

    /** Regra 488 (jogo da 0.4.244: 21 aldeões sufocados pelo aterro): quem está na coluna sobe com ela. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "ground_smoothing_burial", tickLimit = 40)
    public void raisingGroundLiftsWhoStandsOnIt(TestContext context) {
        ServerWorld world = context.getWorld();
        VillagerEntity villager = standingOnAColumn(context);
        BlockPos top = context.getAbsolutePos(new BlockPos(2, 2, 2));

        context.assertTrue(GroundSmoothing.column(world, top.getX(), top.getZ(), top.getY(), top.getY() + 3),
                "a coluna ocupada devia subir com quem está nela");
        context.assertTrue(villager.getY() >= top.getY() + 4, "o aldeão ficou em y " + villager.getY() + ", dentro do aterro");
        context.assertFalse(villager.isInsideWall(), "o aldeão ficou dentro do bloco");
        villager.discard();
        context.complete();
    }

    /** Regra 488: sem altura livre para subir quem está ali, a coluna espera. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "ground_smoothing_burial", tickLimit = 40)
    public void raisingGroundWaitsWhenNobodyFitsAbove(TestContext context) {
        ServerWorld world = context.getWorld();
        VillagerEntity villager = standingOnAColumn(context);
        BlockPos top = context.getAbsolutePos(new BlockPos(2, 2, 2));
        context.setBlockState(new BlockPos(2, 6, 2), Blocks.OAK_PLANKS);

        context.assertFalse(GroundSmoothing.column(world, top.getX(), top.getZ(), top.getY(), top.getY() + 3),
                "o aterro fechou a coluna em cima do aldeão");
        context.assertTrue(world.getBlockState(top.up()).isAir(), "a coluna recusada foi alterada");
        villager.discard();
        context.complete();
    }

    /** Regra 488: o vão raso com alguém dentro não é preenchido. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "ground_smoothing_burial", tickLimit = 40)
    public void theShallowVoidWithSomeoneInsideStays(TestContext context) {
        VillagerEntity villager = standingOnAColumn(context);
        context.setBlockState(new BlockPos(2, 6, 2), Blocks.GRASS_BLOCK);
        BlockPos surface = context.getAbsolutePos(new BlockPos(2, 6, 2));

        context.assertFalse(GroundSmoothing.repairShallowSupport(context.getWorld(), surface),
                "o vão foi preenchido com o aldeão dentro");
        context.assertTrue(context.getWorld().getBlockState(surface.down(2)).isAir(), "o vão ocupado foi alterado");
        villager.discard();
        context.complete();
    }

    private static VillagerEntity standingOnAColumn(TestContext context) {
        context.setBlockState(new BlockPos(2, 1, 2), Blocks.STONE);
        context.setBlockState(new BlockPos(2, 2, 2), Blocks.GRASS_BLOCK);
        for (int y = 3; y <= 8; y++) {
            context.setBlockState(new BlockPos(2, y, 2), Blocks.AIR);
        }
        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, new BlockPos(2, 3, 2));
        villager.setAiDisabled(true);
        return villager;
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "ground_smoothing_safety", tickLimit = 20)
    public void cuttingGroundDoesNotDestroyABuriedChest(TestContext context) {
        context.setBlockState(new BlockPos(2, 1, 2), Blocks.STONE);
        context.setBlockState(new BlockPos(2, 2, 2), Blocks.DIRT);
        context.setBlockState(new BlockPos(2, 3, 2), Blocks.CHEST);
        context.setBlockState(new BlockPos(2, 4, 2), Blocks.GRASS_BLOCK);
        BlockPos top = context.getAbsolutePos(new BlockPos(2, 4, 2));

        GroundSmoothing.column(context.getWorld(), top.getX(), top.getZ(), top.getY(), top.getY() - 2);

        context.assertTrue(context.getWorld().getBlockState(top.down()).isOf(Blocks.CHEST),
                "o corte apagou o baú enterrado sob solo natural");
        context.assertTrue(context.getWorld().getBlockState(top).isOf(Blocks.GRASS_BLOCK),
                "uma coluna recusada foi alterada parcialmente");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "ground_smoothing_safety", tickLimit = 20)
    public void raisingGroundDoesNotCopyABuriedChest(TestContext context) {
        context.setBlockState(new BlockPos(2, 1, 2), Blocks.CHEST);
        context.setBlockState(new BlockPos(2, 2, 2), Blocks.GRASS_BLOCK);
        BlockPos top = context.getAbsolutePos(new BlockPos(2, 2, 2));

        GroundSmoothing.column(context.getWorld(), top.getX(), top.getZ(), top.getY(), top.getY() + 2);

        context.assertTrue(context.getWorld().getBlockState(top.down()).isOf(Blocks.CHEST), "o baú original mudou");
        context.assertFalse(context.getWorld().getBlockState(top).isOf(Blocks.CHEST)
                        || context.getWorld().getBlockState(top.up()).isOf(Blocks.CHEST),
                "o aterro copiou um baú como material de enchimento");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "ground_smoothing_safety", tickLimit = 20)
    public void cuttingGroundDoesNotLeaveAFloatingSurface(TestContext context) {
        context.setBlockState(new BlockPos(2, 1, 2), Blocks.AIR);
        context.setBlockState(new BlockPos(2, 2, 2), Blocks.AIR);
        context.setBlockState(new BlockPos(2, 3, 2), Blocks.DIRT);
        context.setBlockState(new BlockPos(2, 4, 2), Blocks.GRASS_BLOCK);
        BlockPos top = context.getAbsolutePos(new BlockPos(2, 4, 2));

        GroundSmoothing.column(context.getWorld(), top.getX(), top.getZ(), top.getY(), top.getY() - 2);

        context.assertTrue(context.getWorld().getBlockState(top).isOf(Blocks.GRASS_BLOCK),
                "o corte sem apoio deveria manter a coluna original");
        context.assertTrue(context.getWorld().getBlockState(top.down(2)).isAir(),
                "o corte criou chão suspenso sobre o vazio");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "ground_smoothing", tickLimit = 20)
    public void theMasonFlattensBumpsFillsHolesAndLeavesTheRest(TestContext context) {
        ServerWorld world = context.getWorld();

        for (int x = 0; x <= 14; x++) {
            for (int z = 0; z <= 14; z++) {
                context.setBlockState(new BlockPos(x, 1, z), Blocks.DIRT);
                context.setBlockState(new BlockPos(x, FLOOR, z), Blocks.GRASS_BLOCK);

                for (int y = FLOOR + 1; y <= FLOOR + 20; y++) {
                    context.setBlockState(new BlockPos(x, y, z), Blocks.AIR);
                }
            }
        }

        // Calombo de 3, buraco de 2 x 1 com 2 de fundo, um pilar que não é chão e uma terra arada.
        for (int y = FLOOR + 1; y <= FLOOR + 3; y++) {
            context.setBlockState(new BlockPos(4, y, 4), Blocks.DIRT);
        }

        context.setBlockState(new BlockPos(4, FLOOR + 3, 4), Blocks.GRASS_BLOCK);

        for (int z = 10; z <= 11; z++) {
            context.setBlockState(new BlockPos(10, FLOOR, z), Blocks.AIR);
            context.setBlockState(new BlockPos(10, FLOOR - 1, z), Blocks.AIR);
            context.setBlockState(new BlockPos(10, FLOOR - 2, z), Blocks.DIRT);
        }

        for (int y = FLOOR + 1; y <= FLOOR + 3; y++) {
            context.setBlockState(new BlockPos(7, y, 7), Blocks.COBBLESTONE);
        }

        context.setBlockState(new BlockPos(12, FLOOR, 3), Blocks.FARMLAND);

        BlockPos a = context.getAbsolutePos(new BlockPos(0, 0, 0));
        BlockPos b = context.getAbsolutePos(new BlockPos(14, 0, 14));
        int minX = Math.min(a.getX(), b.getX());
        int minZ = Math.min(a.getZ(), b.getZ());

        for (int round = 0; round < 10 && GroundSmoothing.smoothWindow(world, null, minX, minZ, 15, 64) > 0; round++) {
            // Até não sobrar o que alisar.
        }

        int floorY = context.getAbsolutePos(new BlockPos(0, FLOOR, 0)).getY();

        context.assertTrue(top(context, 4, 4) == floorY, "o calombo não desceu: topo em " + top(context, 4, 4));
        context.assertTrue(top(context, 10, 10) == floorY && top(context, 10, 11) == floorY,
                "o buraco não foi tampado: " + top(context, 10, 10) + ", " + top(context, 10, 11));
        context.assertTrue(world.getBlockState(context.getAbsolutePos(new BlockPos(7, FLOOR + 3, 7))).isOf(Blocks.COBBLESTONE),
                "o pilar, que não é chão, foi mexido");
        context.assertTrue(world.getBlockState(context.getAbsolutePos(new BlockPos(12, FLOOR, 3))).isOf(Blocks.FARMLAND),
                "a terra arada foi mexida");
        context.complete();
    }

    /**
     * O2 (autor, 2026-10-29): o construtor com a obra parada limpa e nivela o lote — sem tarefa, ele alisa o chão em
     * volta da obra aberta.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "ground_smoothing_builder", tickLimit = 20)
    public void theIdleMasonLevelsTheGroundAroundTheOpenBuild(TestContext context) {
        ServerWorld world = context.getWorld();

        for (int x = 0; x <= 14; x++) {
            for (int z = 0; z <= 14; z++) {
                context.setBlockState(new BlockPos(x, 1, z), Blocks.DIRT);
                context.setBlockState(new BlockPos(x, FLOOR, z), Blocks.GRASS_BLOCK);

                for (int y = FLOOR + 1; y <= FLOOR + 20; y++) {
                    context.setBlockState(new BlockPos(x, y, z), Blocks.AIR);
                }
            }
        }

        for (int y = FLOOR + 1; y <= FLOOR + 3; y++) {
            context.setBlockState(new BlockPos(4, y, 4), Blocks.DIRT);
        }

        BlockPos site = context.getAbsolutePos(new BlockPos(7, FLOOR + 1, 7));
        com.villagecolony.core.colony.model.Colony colony = com.villagecolony.core.colony.model.Colony.create(
                java.util.UUID.randomUUID(), com.villagecolony.fabric.adapter.MinecraftTypeAdapter.toColonyPos(site));
        com.villagecolony.VillageColonyMod.COLONIES.register(colony);
        com.villagecolony.core.construction.model.ConstructionProject project =
                com.villagecolony.core.construction.model.ConstructionProject.plan(colony.id(),
                        com.villagecolony.core.construction.model.Blueprint.of(
                                com.villagecolony.core.type.ResourceId.vanilla("o2_test"),
                                java.util.List.of(new com.villagecolony.core.construction.model.BlueprintBlock(
                                        new com.villagecolony.core.type.ColonyPos(0, 0, 0),
                                        com.villagecolony.fabric.adapter.MinecraftTypeAdapter.toResourceId(Blocks.OAK_PLANKS)))),
                        com.villagecolony.fabric.adapter.MinecraftTypeAdapter.toColonyPos(site));
        project.moveTo(com.villagecolony.core.construction.model.ConstructionState.PREPARING);
        project.moveTo(com.villagecolony.core.construction.model.ConstructionState.BUILDING);
        com.villagecolony.VillageColonyMod.CONSTRUCTIONS.register(project);
        net.minecraft.entity.passive.VillagerEntity builder =
                context.spawnEntity(net.minecraft.entity.EntityType.VILLAGER, new BlockPos(10, FLOOR + 1, 10));

        try {
            for (int round = 0; round < 10; round++) {
                GroundKeeper.day(world, colony, builder); // o Zelador arruma o lote da obra (Regra 330)
            }

            int floorY = context.getAbsolutePos(new BlockPos(0, FLOOR, 0)).getY();

            context.assertTrue(top(context, 4, 4) == floorY,
                    "o Zelador não nivelou o lote da obra: o calombo ficou com topo em " + top(context, 4, 4));
        } finally {
            com.villagecolony.VillageColonyMod.CONSTRUCTIONS.forget(project.id(),
                    com.villagecolony.core.construction.service.RemovalAudit.playerCancellation());
            com.villagecolony.VillageColonyMod.COLONIES.remove(colony.id());
        }

        context.complete();
    }

    private static int top(TestContext context, int x, int z) {
        BlockPos at = context.getAbsolutePos(new BlockPos(x, 0, z));

        return context.getWorld().getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()) - 1;
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "ground_smoothing_no_build", tickLimit = 20)
    public void theMasonRepairsVillageGroundWithoutAnOpenBuild(TestContext context) {
        for (int x = 0; x < 24; x++) {
            for (int z = 0; z < 24; z++) {
                context.setBlockState(new BlockPos(x, 1, z), Blocks.DIRT);
                context.setBlockState(new BlockPos(x, FLOOR, z), Blocks.GRASS_BLOCK);
                for (int y = FLOOR + 1; y <= FLOOR + 20; y++) {
                    context.setBlockState(new BlockPos(x, y, z), Blocks.AIR);
                }
            }
        }
        for (int y = FLOOR + 1; y <= FLOOR + 3; y++) {
            context.setBlockState(new BlockPos(4, y, 4), Blocks.DIRT);
        }
        BlockPos origin = context.getAbsolutePos(new BlockPos(0, FLOOR, 0));
        var colony = com.villagecolony.core.colony.model.Colony.create(java.util.UUID.randomUUID(),
                com.villagecolony.fabric.adapter.MinecraftTypeAdapter.toColonyPos(origin));
        colony.measure(new com.villagecolony.core.colony.model.VillageBounds(origin.getX(), origin.getY(), origin.getZ(),
                origin.getX() + 14, origin.getY() + 5, origin.getZ() + 14));
        var builder = context.spawnEntity(net.minecraft.entity.EntityType.VILLAGER, new BlockPos(8, FLOOR + 1, 8));

        try {
            int done = levelOnce(context.getWorld(), colony, builder);
            context.assertTrue(done > 0, "sem obra aberta, o Zelador ignorou o terreno danificado; chunk final carregado="
                    + context.getWorld().isChunkLoaded((origin.getX() + 23) >> 4, (origin.getZ() + 23) >> 4));
            context.assertTrue(top(context, 4, 4) == origin.getY(), "o Zelador deixou o calombo");
        } finally {
            builder.discard();
            GroundSmoothing.clearAll();
        }
        context.complete();
    }

    /** O construtor sem obra não nivela: o chão é do Zelador (Regra 330, fim da Regra 247). */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "ground_smoothing_idle_builder", tickLimit = 20)
    public void theIdleBuilderLevelsTheVillageGround(TestContext context) {
        for (int x = 0; x < 24; x++) {
            for (int z = 0; z < 24; z++) {
                context.setBlockState(new BlockPos(x, 1, z), Blocks.DIRT);
                context.setBlockState(new BlockPos(x, FLOOR, z), Blocks.GRASS_BLOCK);
                for (int y = FLOOR + 1; y <= FLOOR + 20; y++) {
                    context.setBlockState(new BlockPos(x, y, z), Blocks.AIR);
                }
            }
        }
        for (int y = FLOOR + 1; y <= FLOOR + 3; y++) {
            context.setBlockState(new BlockPos(4, y, 4), Blocks.DIRT);
        }
        BlockPos origin = context.getAbsolutePos(new BlockPos(0, FLOOR, 0));
        var colony = com.villagecolony.core.colony.model.Colony.create(java.util.UUID.randomUUID(),
                com.villagecolony.fabric.adapter.MinecraftTypeAdapter.toColonyPos(origin));
        colony.measure(new com.villagecolony.core.colony.model.VillageBounds(origin.getX(), origin.getY(), origin.getZ(),
                origin.getX() + 14, origin.getY() + 5, origin.getZ() + 14));
        var builder = context.spawnEntity(net.minecraft.entity.EntityType.VILLAGER, new BlockPos(8, FLOOR + 1, 8));

        try {
            int done = VillageHelpers.helps(context.getWorld(), colony,
                    java.util.Optional.of(com.villagecolony.core.worker.model.ProfessionType.BUILDER), builder);
            context.assertTrue(done == 0, "Regra 330: o construtor sem obra ainda nivela o chão da vila; chunk final carregado="
                    + context.getWorld().isChunkLoaded((origin.getX() + 23) >> 4, (origin.getZ() + 23) >> 4));
            context.assertTrue(top(context, 4, 4) > origin.getY(), "Regra 330: o construtor tirou o calombo");
        } finally {
            builder.discard();
            GroundSmoothing.clearAll();
        }
        context.complete();
    }

    /**
     * Uma passada do Zelador como no jogo, mas sem esperar ele andar: se ele saiu andando até a coluna do plano (Regra 391),
     * o teste o põe ao lado dela e repete a passada.
     */
    private static int levelOnce(net.minecraft.server.world.ServerWorld world, com.villagecolony.core.colony.model.Colony colony,
                                 net.minecraft.entity.passive.VillagerEntity keeper) {
        int done = GroundKeeper.day(world, colony, keeper);
        java.util.Optional<int[]> target = GradeWork.targetOf(colony.id());

        if (done == 0 && target.isPresent()) {
            int x = target.get()[0];
            int z = target.get()[1];

            keeper.refreshPositionAndAngles(x + 1.5, world.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                    x + 1, z), z + 0.5, 0, 0);
            done = GroundKeeper.day(world, colony, keeper);
        }

        return done;
    }
}
