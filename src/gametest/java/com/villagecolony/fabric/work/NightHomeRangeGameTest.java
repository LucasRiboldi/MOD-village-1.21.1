package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.world.Heightmap;

/**
 * À noite, quem tem caminho até a cama anda — Regra 142, PROJECT_AUDIT.md T4: a busca do caminho de casa vai a
 * 128 blocos; a do jogo para em 48, e a cama a 60 blocos parecia inalcançável. O cenário fica longe das arenas,
 * numa fileira de chunks carregados um a um, com chão plano entre o aldeão e a cama.
 */
public class NightHomeRangeGameTest implements FabricGameTest {

    private static final int FAR = 30_000;

    /** A distância até a cama: além dos 48 do jogo, dentro dos 128 da regra. */
    private static final int BED_AWAY = 60;

    /** Regra 572: a falta de cama não impede o resgate fora da vila. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "night_home_without_bed", tickLimit = 40)
    public void aVillagerWithoutABedGetsBackToTheVillageAtNight(TestContext context) {
        BlockPos center = new BlockPos(1, 1, 1);
        BlockPos trapped = center.add(12, 0, 0);
        ColonyFixture fixture = ColonyFixture.colonyAt(context, center);
        fixture.colony().restoreBounds(VillageBounds.block(
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(center))));
        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, trapped);
        var world = context.getWorld();

        try {
            fixture.owning(villager.getUuid());
            var worker = VillageColonyMod.WORKERS.register(villager.getUuid(), fixture.colony().id());
            for (Direction side : Direction.Type.HORIZONTAL) {
                context.setBlockState(trapped.offset(side), Blocks.STONE);
                context.setBlockState(trapped.offset(side).up(), Blocks.STONE);
            }
            BlockPos before = villager.getBlockPos();
            var missingBed = GlobalPos.create(world.getRegistryKey(), before.up(3));
            villager.getBrain().remember(MemoryModuleType.HOME, missingBed);
            BedLossLog.sample(world, worker, villager);
            villager.getBrain().forget(MemoryModuleType.HOME);
            BedLossLog.sample(world, worker, villager);
            BedLossLog.sample(world, worker, villager);
            context.assertTrue(BedTeleport.bedOf(world, villager).isEmpty(), "o aldeão do cenário tem cama");
            context.assertFalse(NightHome.check(world, villager, villager.getUuid()),
                    "o aldeão foi movido antes da segunda conferência");
            context.assertTrue(NightHome.check(world, villager, villager.getUuid())
                            && !villager.getBlockPos().equals(before)
                            && villager.getBlockPos().isWithinDistance(context.getAbsolutePos(center), 3),
                    "o aldeão sem cama ficou preso em vez de voltar ao centro");
        } finally {
            villager.discard();
            fixture.cleanUp();
        }
        context.complete();
    }

    /** Regra 772: ao cair a noite a vila inteira tem o caminho conferido aos poucos, e não no mesmo tique. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "night_home_queue", tickLimit = 40)
    public void theVillageIsCheckedAFewVillagersAtATime(TestContext context) {
        BlockPos center = new BlockPos(1, 1, 1);
        ColonyFixture fixture = ColonyFixture.colonyAt(context, center);
        fixture.colony().restoreBounds(VillageBounds.block(
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(center))));
        java.util.List<VillagerEntity> villagers = new java.util.ArrayList<>();
        ServerWorld world = context.getWorld();
        long now = world.getTime();

        try {
            for (int i = 0; i < 5; i++) {
                VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, center.add(2 + i, 0, 2));
                villager.setAiDisabled(true);
                villagers.add(villager);
                fixture.owning(villager.getUuid());
                VillageColonyMod.WORKERS.register(villager.getUuid(), fixture.colony().id());
            }

            int first = NightHome.passOver(world, fixture.colony(), now);
            int rest = 0;

            for (int pass = 1; pass < 5; pass++) {
                rest += NightHome.passOver(world, fixture.colony(), now + pass * 20L);
            }

            context.assertTrue(first == NightHome.PER_PASS,
                    "Regra 772: " + first + " moradores procuraram caminho no mesmo tique");
            context.assertTrue(first + rest == 5, "Regra 772: " + (first + rest) + " de 5 moradores foram conferidos");
        } finally {
            villagers.forEach(VillagerEntity::discard);
            fixture.cleanUp();
        }
        context.complete();
    }

    /** Regra 711: dentro da vila, sem cama e sem caminho até o centro, ele volta mesmo andando pelo fundo do vale. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "night_home_valley", tickLimit = 40)
    public void aVillagerWithoutABedLeavesTheValleyInsideTheVillage(TestContext context) {
        withoutABedInside(context, true);
    }

    /** Regra 711: com caminho até o centro, o morador sem cama fica onde está. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "night_home_valley", tickLimit = 40)
    public void aVillagerWithoutABedStaysWhereItCanWalkToTheCenter(TestContext context) {
        withoutABedInside(context, false);
    }

    /** O centro no alto, a 6 blocos do chão da arena; com {@code valley}, sem escada até ele. */
    private static void withoutABedInside(TestContext context, boolean valley) {
        ServerWorld world = context.getWorld();
        BlockPos center = new BlockPos(1, 7, 1);
        BlockPos floor = new BlockPos(1, 1, 1);
        ColonyFixture fixture = ColonyFixture.colonyAt(context, center);
        BlockPos middle = context.getAbsolutePos(center);
        fixture.colony().restoreBounds(new VillageBounds(middle.getX() - 40, middle.getY() - 20, middle.getZ() - 40,
                middle.getX() + 40, middle.getY() + 20, middle.getZ() + 40));

        for (BlockPos at : BlockPos.iterate(floor.add(-1, -1, -1), floor.add(13, 9, 3))) {
            int x = at.getX() - floor.getX();
            int y = at.getY() - floor.getY();
            // O patamar do centro até x=2; a escada desce de 1 em 1 até o fundo, que vai de x=8 a x=13.
            int ground = x <= 2 ? 5 : valley ? -1 : Math.max(-1, 7 - x);
            context.setBlockState(at, y <= ground ? Blocks.STONE : Blocks.AIR);
        }

        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, floor.add(9, 0, 1));

        try {
            fixture.owning(villager.getUuid());
            VillageColonyMod.WORKERS.register(villager.getUuid(), fixture.colony().id());
            villager.setAiDisabled(true);
            villager.setOnGround(true);
            context.assertFalse(NightHome.check(world, villager, villager.getUuid()),
                    "o morador foi levado na primeira conferência");
            BlockPos walked = context.getAbsolutePos(floor.add(13, 0, 1));
            villager.refreshPositionAndAngles(walked.getX() + 0.5, walked.getY(), walked.getZ() + 0.5, 0, 0);
            villager.setOnGround(true);
            boolean taken = NightHome.check(world, villager, villager.getUuid());

            context.assertTrue(taken == valley && (valley ? villager.getBlockPos().isWithinDistance(middle, 4)
                            : villager.getBlockPos().equals(walked)),
                    "Regra 711: " + (valley ? "sem caminho até o centro, ele ficou no vale em "
                            : "com caminho até o centro, ele foi levado para ") + villager.getBlockPos().toShortString());
        } finally {
            villager.discard();
            fixture.cleanUp();
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "night_home_range", tickLimit = 40)
    public void aVillagerFarFromItsBedWalksHomeInsteadOfTeleporting(TestContext context) {
        walksHome(context, 32, false);
    }

    /**
     * Regra 513: o jogo só achou meio caminho até a cama e o aldeão anda por ele. A conferência tem de procurar o caminho
     * inteiro, e não aceitar o meio caminho de volta, e o aldeão segue pelo inteiro.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "night_home_half_path", tickLimit = 40)
    public void theHalfPathOfTheGameDoesNotHideTheWayHome(TestContext context) {
        walksHome(context, 48, true);
    }

    private static void walksHome(TestContext context, int row, boolean halfPath) {
        ServerWorld world = context.getWorld();
        int offset = (int) (Math.abs(context.getAbsolutePos(BlockPos.ORIGIN).asLong()) % 64) * 8;
        ChunkPos start = new ChunkPos(FAR + offset, FAR + row);

        for (int chunk = 0; chunk <= (BED_AWAY + 20) / 16 + 1; chunk++) {
            world.getChunk(start.x + chunk, start.z);
        }

        int z = start.getCenterZ();
        int x = start.getStartX() + 2;
        int feet = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos foot = new BlockPos(x + BED_AWAY, feet, z);
        BlockState bed = Blocks.RED_BED.getDefaultState().with(BedBlock.FACING, Direction.EAST);

        world.setBlockState(foot, bed.with(BedBlock.PART, BedPart.FOOT), Block.NOTIFY_LISTENERS);
        world.setBlockState(foot.east(), bed.with(BedBlock.PART, BedPart.HEAD), Block.NOTIFY_LISTENERS);

        VillagerEntity villager = EntityType.VILLAGER.create(world);
        context.assertTrue(villager != null, "o aldeão não foi criado");
        villager.refreshPositionAndAngles(x + 0.5, feet, z + 0.5, 0, 0);
        world.spawnEntity(villager);
        // O chunk de longe não tem tique: o aldeão não pousa sozinho, e quem não está no chão não busca caminho.
        villager.setOnGround(true);
        villager.getBrain().remember(MemoryModuleType.HOME, GlobalPos.create(world.getRegistryKey(), foot.east()));

        try {
            BlockPos before = villager.getBlockPos();

            if (halfPath) {
                var half = villager.getNavigation().findPathTo(foot.east(), 1);

                context.assertTrue(half != null && !half.reachesTarget()
                        && villager.getNavigation().startMovingAlong(half, 0.5), "o cenário não deu meio caminho: " + half);
            }

            // A regra teleporta na segunda conferência parado sem caminho; com caminho, nenhuma teleporta.
            boolean first = NightHome.check(world, villager, villager.getUuid());
            boolean second = NightHome.check(world, villager, villager.getUuid());

            context.assertTrue(!first && !second && villager.getBlockPos().equals(before),
                    "havia caminho até a cama a " + BED_AWAY + " blocos e o aldeão foi teleportado de "
                            + before.toShortString() + " para " + villager.getBlockPos().toShortString());
            context.assertTrue(villager.getNavigation().getCurrentPath() != null
                    && villager.getNavigation().getCurrentPath().reachesTarget(),
                    "Regra 513: havia caminho inteiro até a cama e o aldeão não saiu por ele");
            context.assertTrue(NightHome.check(world, villager, villager.getUuid())
                            && villager.getBlockPos().isWithinDistance(foot, 3),
                    "Regra 551: parado em três conferências com caminho, ele ficou a noite fora da cama, em "
                            + villager.getBlockPos().toShortString());
        } finally {
            villager.discard();
        }

        context.complete();
    }
}
