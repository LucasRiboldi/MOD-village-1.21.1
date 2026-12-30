package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Regra 357 (ADR-063, fase 3): o Zelador executa o plano de alturas, e um aldeão anda a pé, com degrau de no máximo 1, do
 * alto de um paredão de 3 até a porta da casa embaixo.
 */
public class GradeWorkGameTest implements FabricGameTest {

    private static final int SIDE = 24;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_work_access", tickLimit = 60)
    public void afterThePlanEveryDoorIsReachedOnFoot(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        UUID houseId = UUID.randomUUID();
        // Longe da arena: a barreira que a cerca seria o topo das colunas.
        BlockPos base = context.getAbsolutePos(BlockPos.ORIGIN).add(2_700_000, 20, 2_700_000);

        force(world, base, true);

        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                world.setBlockState(base.add(x, 0, z), Blocks.STONE.getDefaultState());
                world.setBlockState(base.add(x, 1, z), Blocks.GRASS_BLOCK.getDefaultState());
                for (int y = 2; y <= 4 && x >= 14; y++) {
                    world.setBlockState(base.add(x, y, z), y == 4 ? Blocks.GRASS_BLOCK.getDefaultState()
                            : Blocks.DIRT.getDefaultState());
                }
            }
        }

        for (int y = 2; y <= 4; y++) {
            for (int x = 4; x <= 8; x++) {
                world.setBlockState(base.add(x, y, 4), Blocks.SANDSTONE.getDefaultState());
                world.setBlockState(base.add(x, y, 6), Blocks.SANDSTONE.getDefaultState());
            }
            world.setBlockState(base.add(4, y, 5), Blocks.SANDSTONE.getDefaultState());
            world.setBlockState(base.add(8, y, 5), Blocks.SANDSTONE.getDefaultState());
        }
        world.setBlockState(base.add(6, 2, 6), Blocks.OAK_DOOR.getDefaultState().with(DoorBlock.FACING, Direction.NORTH)
                .with(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        world.setBlockState(base.add(6, 3, 6), Blocks.OAK_DOOR.getDefaultState().with(DoorBlock.FACING, Direction.NORTH)
                .with(DoorBlock.HALF, DoubleBlockHalf.UPPER));

        BlockPos min = base.add(2, 0, 2);
        BlockPos max = base.add(21, 4, 21);
        Colony colony = Colony.create(colonyId, MinecraftTypeAdapter.toColonyPos(base.add(12, 1, 12)));
        colony.restoreBounds(new VillageBounds(min.getX(), min.getY(), min.getZ(), max.getX(), max.getY(), max.getZ()));
        VillageColonyMod.BUILDINGS.register(new Building(houseId, colonyId, ResourceId.vanilla("house"),
                MinecraftTypeAdapter.toColonyPos(base.add(4, 1, 4)), MinecraftTypeAdapter.toColonyPos(base.add(8, 4, 6))));

        context.waitAndRun(2, () -> {
            try {
                BlockPos top = base.add(20, 0, 12);
                BlockPos door = base.add(6, 0, 7);

                context.assertFalse(walks(world, base, top, door), "o paredão já dava passagem: o teste não mede nada");

                int done = 0;

                for (int round = 0; round < 40; round++) {
                    done += GradeWork.apply(world, colony, 64);
                }

                context.assertTrue(walks(world, base, top, door),
                        "Regra 357: depois do plano a porta não é alcançada a pé (" + done + " colunas mexidas)");
            } catch (RuntimeException failed) {
                VillageColonyMod.LOGGER.error("VC_TEST_FAIL GradeWorkGameTest: {}", failed.getMessage());
                throw failed;
            } finally {
                VillageColonyMod.BUILDINGS.remove(houseId);
                GradeWork.forget(colonyId);
                force(world, base, false);
            }

            context.complete();
        });
    }

    /**
     * Regra 391 (L3 do jogo da 0.4.150, com o pedido do K3: "o Zelador fica ao lado do bloco e põe ou tira um por um"): longe
     * da coluna, o Zelador anda até ela e nada muda; ao lado dela, ele a leva ao alvo, uma por passada.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_work_walk", tickLimit = 60)
    public void theKeeperWalksToTheColumnAndLevelsOne(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = context.getAbsolutePos(BlockPos.ORIGIN).add(2_950_000, 20, 2_950_000);

        force(world, base, true);

        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                world.setBlockState(base.add(x, 0, z), Blocks.STONE.getDefaultState());
                world.setBlockState(base.add(x, 1, z), Blocks.GRASS_BLOCK.getDefaultState());
                for (int y = 2; y <= 4 && x >= 14; y++) {
                    world.setBlockState(base.add(x, y, z), y == 4 ? Blocks.GRASS_BLOCK.getDefaultState()
                            : Blocks.DIRT.getDefaultState());
                }
            }
        }

        BlockPos min = base.add(2, 0, 2);
        BlockPos max = base.add(21, 4, 21);
        Colony colony = Colony.create(colonyId, MinecraftTypeAdapter.toColonyPos(base.add(12, 1, 12)));
        colony.restoreBounds(new VillageBounds(min.getX(), min.getY(), min.getZ(), max.getX(), max.getY(), max.getZ()));
        net.minecraft.entity.passive.VillagerEntity keeper = net.minecraft.entity.EntityType.VILLAGER.create(world);

        if (keeper == null) {
            throw new AssertionError("o Zelador do teste não nasceu");
        }

        keeper.setAiDisabled(true);
        keeper.setNoGravity(true);
        keeper.refreshPositionAndAngles(base.add(-12, 30, -12), 0, 0);
        world.spawnEntity(keeper);

        context.waitAndRun(2, () -> {
            try {
                int[] before = tops(world, base);

                context.assertTrue(GradeWork.walk(world, colony, keeper) == -1, "Regra 391: o Zelador longe não foi andar até a coluna");
                context.assertTrue(java.util.Arrays.equals(before, tops(world, base)), "Regra 391: o chão mudou com o Zelador longe");

                int[] target = GradeWork.targetOf(colonyId).orElseThrow();

                var marks = com.villagecolony.fabric.integration.PlayerGround.snapshot();
                try {
                    com.villagecolony.fabric.integration.PlayerGround.broke(new BlockPos(target[0], base.getY(), target[1]),
                            Blocks.DIRT.getDefaultState());
                    GradeWork.walk(world, colony, keeper);
                    int[] next = GradeWork.targetOf(colonyId).orElse(new int[] {Integer.MIN_VALUE, Integer.MIN_VALUE});
                    context.assertFalse(next[0] == target[0] && next[1] == target[1],
                            "o Zelador manteve a coluna que o jogador protegeu");
                } finally {
                    com.villagecolony.fabric.integration.PlayerGround.restore(marks);
                }
                target = GradeWork.targetOf(colonyId).orElseThrow();

                keeper.refreshPositionAndAngles(target[0] + 1, world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, target[0] + 1,
                        target[1]), target[1], 0, 0);

                int result = GradeWork.walk(world, colony, keeper);

                context.assertTrue(result == 1, "Regra 391: o Zelador ao lado não levou a coluna ao alvo: " + result + " em "
                        + java.util.Arrays.toString(target) + ", ele em " + keeper.getBlockPos() + ", topo "
                        + world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, target[0], target[1]));

                int[] after = tops(world, base);
                int changed = 0;

                for (int i = 0; i < before.length; i++) {
                    changed += before[i] != after[i] ? 1 : 0;
                }

                context.assertTrue(changed == 1, "Regra 391: o Zelador mexeu em " + changed + " colunas de uma vez");
            } finally {
                keeper.discard();
                GradeWork.forget(colonyId);
                force(world, base, false);
            }

            context.complete();
        });
    }

    /**
     * Regra 726: o nivelamento não tem cota do dia. Um Zelador ao lado das colunas leva mais de 356 ao alvo no mesmo dia,
     * que era a cota de um dia inteiro com 400 colunas na fila.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_work_no_quota", tickLimit = 100)
    public void theKeeperKeepsLevellingWhileThereIsWork(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        int side = 40;
        BlockPos base = context.getAbsolutePos(BlockPos.ORIGIN).add(2_951_600, 20, 2_951_600);

        for (int x = -1; x <= 3; x++) {
            for (int z = -1; z <= 3; z++) {
                world.setChunkForced((base.getX() >> 4) + x, (base.getZ() >> 4) + z, true);
            }
        }
        for (int x = 0; x < side; x++) {
            for (int z = 0; z < side; z++) {
                boolean high = x % 2 == 0 && z % 2 == 0;
                for (int y = 0; y <= (high ? 3 : 1); y++) {
                    world.setBlockState(base.add(x, y, z), Blocks.DIRT.getDefaultState());
                }
            }
        }

        Colony colony = Colony.create(colonyId, MinecraftTypeAdapter.toColonyPos(base.add(20, 2, 20)));
        colony.restoreBounds(new VillageBounds(base.getX(), base.getY(), base.getZ(), base.getX() + side - 1,
                base.getY() + 4, base.getZ() + side - 1));
        net.minecraft.entity.passive.VillagerEntity keeper = idler(world, base.add(20, 4, 20), false);

        context.waitAndRun(2, () -> {
            try {
                long day = com.villagecolony.fabric.world.ColonyDay.of(world);
                int done = 0;

                for (int pass = 0; pass < 2_000 && done <= 370; pass++) {
                    int result = GradeWork.walk(world, colony, keeper);
                    done += Math.max(0, result);
                    GradeWork.targetOf(colonyId, keeper.getUuid()).ifPresent(target -> keeper.refreshPositionAndAngles(
                            target[0] + 0.5, GradeColumns.topOf(world, target[0], target[1]) + 1, target[1] + 0.5, 0, 0));
                    if (result == 0 && GradeWork.targetOf(colonyId, keeper.getUuid()).isEmpty()) {
                        break;
                    }
                }

                context.assertTrue(done > 370, "Regra 726: o Zelador parou em " + done + " colunas, "
                        + GradeWork.idleReason(world, colony));
                context.assertTrue(GradeWork.doneToday(colonyId, day) == done, "a conta do dia não bate");
            } finally {
                keeper.discard();
                GradeWork.forget(colonyId);
                for (int x = -1; x <= 3; x++) {
                    for (int z = -1; z <= 3; z++) {
                        world.setChunkForced((base.getX() >> 4) + x, (base.getZ() >> 4) + z, false);
                    }
                }
            }
            context.complete();
        });
    }

    /**
     * Regra 458 (G3 B do jogo da 0.4.209: 2 Zeladores, 67% do tempo andando): cada Zelador tem a coluna dele e não anda
     * atrás da coluna do outro; o que chegou ao lado da dele trabalha sem esperar a passada.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_work_two_keepers", tickLimit = 60)
    public void twoKeepersEachWalkToTheirOwnColumn(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = context.getAbsolutePos(BlockPos.ORIGIN).add(2_950_400, 20, 2_950_400);

        force(world, base, true);

        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                world.setBlockState(base.add(x, 0, z), Blocks.STONE.getDefaultState());
                world.setBlockState(base.add(x, 1, z), Blocks.GRASS_BLOCK.getDefaultState());
                for (int y = 2; y <= 4 && (x < 4 || x >= 20); y++) {
                    world.setBlockState(base.add(x, y, z), y == 4 ? Blocks.GRASS_BLOCK.getDefaultState()
                            : Blocks.DIRT.getDefaultState());
                }
            }
        }

        BlockPos min = base.add(0, 0, 0);
        BlockPos max = base.add(SIDE - 1, 4, SIDE - 1);
        Colony colony = Colony.create(colonyId, MinecraftTypeAdapter.toColonyPos(base.add(12, 1, 12)));
        colony.restoreBounds(new VillageBounds(min.getX(), min.getY(), min.getZ(), max.getX(), max.getY(), max.getZ()));
        net.minecraft.entity.passive.VillagerEntity west = net.minecraft.entity.EntityType.VILLAGER.create(world);
        net.minecraft.entity.passive.VillagerEntity east = net.minecraft.entity.EntityType.VILLAGER.create(world);

        if (west == null || east == null) {
            throw new AssertionError("os Zeladores do teste não nasceram");
        }

        for (net.minecraft.entity.passive.VillagerEntity keeper : java.util.List.of(west, east)) {
            keeper.setAiDisabled(true);
            keeper.setNoGravity(true);
            world.spawnEntity(keeper);
        }
        west.refreshPositionAndAngles(base.add(-10, 30, 12), 0, 0);
        east.refreshPositionAndAngles(base.add(SIDE + 10, 30, 12), 0, 0);

        context.waitAndRun(2, () -> {
            try {
                context.assertTrue(GradeWork.walk(world, colony, west) == -1, "o Zelador do oeste não foi andar");
                context.assertTrue(GradeWork.walk(world, colony, east) == -1, "o Zelador do leste não foi andar");

                int[] mineWest = GradeWork.targetOf(colonyId, west.getUuid()).orElseThrow();
                int[] mineEast = GradeWork.targetOf(colonyId, east.getUuid()).orElseThrow();

                context.assertTrue(mineWest[0] != mineEast[0] || mineWest[1] != mineEast[1],
                        "Regra 458: os dois Zeladores andam atrás da mesma coluna " + java.util.Arrays.toString(mineWest));
                context.assertTrue(!GradeWork.arrived(world, colonyId, east), "o Zelador longe contou como chegado");

                // Do lado de dentro: a coluna pode ser a última da arena.
                east.refreshPositionAndAngles(mineEast[0] - 1, world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                        mineEast[0] - 1, mineEast[1]), mineEast[1], 0, 0);
                context.assertTrue(GradeWork.arrived(world, colonyId, east),
                        "Regra 458: o Zelador ao lado da coluna dele não contou como chegado");
            } finally {
                west.discard();
                east.discard();
                GradeWork.forget(colonyId);
                force(world, base, false);
            }

            context.complete();
        });
    }

    /** A altura do topo de cada coluna do chão do teste. */
    private static int[] tops(ServerWorld world, BlockPos base) {
        int[] tops = new int[SIDE * SIDE];

        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                tops[x * SIDE + z] = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, base.getX() + x, base.getZ() + z);
            }
        }

        return tops;
    }

    /** Se dá para ir a pé de uma coluna à outra, com degrau de no máximo 1 e fora da pegada da casa. */
    private static boolean walks(ServerWorld world, BlockPos base, BlockPos from, BlockPos to) {
        Set<Long> seen = new HashSet<>();
        Deque<int[]> open = new ArrayDeque<>();

        open.add(new int[] {from.getX(), from.getZ()});
        seen.add(BlockPos.asLong(from.getX(), 0, from.getZ()));

        while (!open.isEmpty()) {
            int[] at = open.poll();

            if (at[0] == to.getX() && at[1] == to.getZ()) {
                return true;
            }

            int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, at[0], at[1]);

            for (Direction side : Direction.Type.HORIZONTAL) {
                int x = at[0] + side.getOffsetX();
                int z = at[1] + side.getOffsetZ();
                boolean house = x >= base.getX() + 4 && x <= base.getX() + 8 && z >= base.getZ() + 4 && z <= base.getZ() + 6;

                if (x < base.getX() || z < base.getZ() || x >= base.getX() + SIDE || z >= base.getZ() + SIDE || house
                        || Math.abs(world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) - y) > 1
                        || !seen.add(BlockPos.asLong(x, 0, z))) {
                    continue;
                }

                open.add(new int[] {x, z});
            }
        }

        return false;
    }

    private static void force(ServerWorld world, BlockPos base, boolean forced) {
        for (int cx = (base.getX() >> 4) - 1; cx <= ((base.getX() + SIDE) >> 4) + 1; cx++) {
            for (int cz = (base.getZ() >> 4) - 1; cz <= ((base.getZ() + SIDE) >> 4) + 1; cz++) {
                world.setChunkForced(cx, cz, forced);
            }
        }
    }

    /** Regra 778: com quatro ajudantes no chão da vila, o quinto espera; quando um termina, ele entra. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_work_helpers", tickLimit = 700)
    public void theFifthHelperWaitsForAPlace(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos base = new BlockPos(2_900_000, 120, 2_900_000);

        force(world, base, true);
        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                world.setBlockState(base.add(x, 0, z), Blocks.STONE.getDefaultState());
                world.setBlockState(base.add(x, 1, z), Blocks.GRASS_BLOCK.getDefaultState());
                for (int y = 2; y <= 4 && x >= 14; y++) {
                    world.setBlockState(base.add(x, y, z), y == 4 ? Blocks.GRASS_BLOCK.getDefaultState()
                            : Blocks.DIRT.getDefaultState());
                }
            }
        }

        UUID colonyId = UUID.randomUUID();
        Colony colony = Colony.create(colonyId, MinecraftTypeAdapter.toColonyPos(base.add(12, 1, 12)));
        colony.restoreBounds(new VillageBounds(base.getX() + 2, base.getY(), base.getZ() + 2,
                base.getX() + 21, base.getY() + 4, base.getZ() + 21));
        java.util.List<net.minecraft.entity.passive.VillagerEntity> people = new java.util.ArrayList<>();
        for (int i = 0; i <= LevelingShift.MOST_HELPERS; i++) {
            people.add(idler(world, base.add(4 + i, 2, 5), false));
        }
        net.minecraft.entity.passive.VillagerEntity fifth = people.getLast();
        var worker = com.villagecolony.core.worker.model.Worker.register(fifth.getUuid(), colonyId);
        worker.assign(com.villagecolony.core.worker.model.ProfessionType.BUILDER);

        for (int tick = 10; tick <= LevelingShift.IDLE_BEFORE_SHIFT + 20; tick += 10) {
            context.runAtTick(tick, () -> atWork(world, () -> LevelingShift.observe(world, worker, fifth, WorkTime.State.IDLE)));
        }

        context.runAtTick(LevelingShift.IDLE_BEFORE_SHIFT + 25, () -> {
            try {
                com.villagecolony.VillageColonyMod.COLONIES.register(colony);
                people.forEach(one -> com.villagecolony.VillageColonyMod.WORKERS.register(one.getUuid(), colonyId)
                        .assign(com.villagecolony.core.worker.model.ProfessionType.BUILDER));
                people.subList(0, LevelingShift.MOST_HELPERS).forEach(one -> LevelingShift.begin(one, world.getTime()));

                atWork(world, () -> LevelingShift.pass(world, colony, fifth, true));
                context.assertFalse(LevelingShift.isActive(fifth, world.getTime()),
                        "Regra 778: o quinto ajudante entrou com quatro no chão");

                java.util.Set.copyOf(people.getFirst().getCommandTags()).forEach(people.getFirst()::removeCommandTag);
                atWork(world, () -> LevelingShift.pass(world, colony, fifth, true));
                context.assertTrue(LevelingShift.isActive(fifth, world.getTime()),
                        "Regra 778: com um lugar livre e chão por nivelar, ele continuou parado");
            } finally {
                com.villagecolony.VillageColonyMod.COLONIES.remove(colonyId);
                people.forEach(one -> {
                    com.villagecolony.VillageColonyMod.WORKERS.remove(one.getUuid());
                    com.villagecolony.fabric.brain.WorkTargets.clear(one.getUuid());
                    one.discard();
                });
                GradeWork.forget(colonyId);
                force(world, base, false);
            }

            context.complete();
        });
    }

    /** Regras 481 e 788: o adulto com ofício assume o turno de nivelamento depois de 30 segundos parado; o morador e a criança, não. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_work_no_trade", tickLimit = 700)
    public void theResidentWithoutATradeNeverTakesTheLevelingShift(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos base = new BlockPos(2_800_000, 120, 2_800_000);

        force(world, base, true);
        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                world.setBlockState(base.add(x, 0, z), Blocks.STONE.getDefaultState());
                world.setBlockState(base.add(x, 1, z), Blocks.GRASS_BLOCK.getDefaultState());
                for (int y = 2; y <= 4 && x >= 14; y++) {
                    world.setBlockState(base.add(x, y, z), y == 4 ? Blocks.GRASS_BLOCK.getDefaultState()
                            : Blocks.DIRT.getDefaultState());
                }
            }
        }

        UUID colonyId = UUID.randomUUID();
        Colony colony = Colony.create(colonyId, MinecraftTypeAdapter.toColonyPos(base.add(12, 1, 12)));
        colony.restoreBounds(new VillageBounds(base.getX() + 2, base.getY(), base.getZ() + 2,
                base.getX() + 21, base.getY() + 4, base.getZ() + 21));
        net.minecraft.entity.passive.VillagerEntity adult = idler(world, base.add(5, 2, 5), false);
        net.minecraft.entity.passive.VillagerEntity resident = idler(world, base.add(9, 2, 5), false);
        net.minecraft.entity.passive.VillagerEntity child = idler(world, base.add(7, 2, 5), true);
        // Fora do registro: a contratação da vila não pode dar um ofício a eles no meio do teste.
        var adultWorker = com.villagecolony.core.worker.model.Worker.register(adult.getUuid(), colonyId);
        var residentWorker = com.villagecolony.core.worker.model.Worker.register(resident.getUuid(), colonyId);
        var childWorker = com.villagecolony.core.worker.model.Worker.register(child.getUuid(), colonyId);
        adultWorker.assign(com.villagecolony.core.worker.model.ProfessionType.BUILDER);
        childWorker.assign(com.villagecolony.core.worker.model.ProfessionType.BUILDER);

        for (int tick = 10; tick <= LevelingShift.IDLE_BEFORE_SHIFT + 20; tick += 10) {
            context.runAtTick(tick, () -> atWork(world, () -> {
                LevelingShift.observe(world, adultWorker, adult, WorkTime.State.IDLE);
                LevelingShift.observe(world, residentWorker, resident, WorkTime.State.IDLE);
                LevelingShift.observe(world, childWorker, child, WorkTime.State.IDLE);
            }));
        }

        context.runAtTick(LevelingShift.IDLE_BEFORE_SHIFT + 25, () -> {
            try {
                com.villagecolony.VillageColonyMod.COLONIES.register(colony);
                atWork(world, () -> {
                    LevelingShift.pass(world, colony, adult, true);
                    LevelingShift.pass(world, colony, resident, true);
                    LevelingShift.pass(world, colony, child, true);
                });
                context.assertTrue(GradeWork.hasPending(world, colonyId), "o cenário precisa de chão por nivelar");
                context.assertTrue(LevelingShift.isActive(adult, world.getTime()),
                        "Regra 481: o adulto com ofício ficou parado com chão por nivelar");
                context.assertFalse(LevelingShift.isActive(resident, world.getTime()), "Regra 788: o morador sem ofício foi nivelar");
                context.assertFalse(LevelingShift.isActive(child, world.getTime()), "a criança não trabalha");
                context.assertFalse(LevelingShift.rests(adult.getUuid(), world.getTime()), "quem recebeu coluna não descansa");

                // Regra 764: no fim de um trecho da caminhada o seguinte sai no segundo, sem esperar a passada de 10 s.
                BlockPos here = adult.getBlockPos();
                com.villagecolony.fabric.brain.WorkTargets.set(adult.getUuid(), here, 2);
                atWork(world, () -> LevelingShift.pass(world, colony, adult, false));
                context.assertFalse(com.villagecolony.fabric.brain.WorkTargets.of(adult.getUuid()).filter(here::equals).isPresent(),
                        "Regra 764: ele parou no fim do trecho à espera da passada inteira");
            } finally {
                com.villagecolony.VillageColonyMod.COLONIES.remove(colonyId);
                com.villagecolony.fabric.brain.WorkTargets.clear(adult.getUuid());
                com.villagecolony.fabric.brain.WorkTargets.clear(child.getUuid());
                adult.discard();
                resident.discard();
                child.discard();
                GradeWork.forget(colonyId);
                force(world, base, false);
            }

            context.complete();
        });
    }

    /** Com o relógio no expediente só enquanto {@code act} roda: ele é de todos os testes. */
    private static void atWork(ServerWorld world, Runnable act) {
        long clock = world.getTimeOfDay();
        world.setTimeOfDay(Math.floorDiv(clock, 24_000L) * 24_000L + 3_000L);
        try {
            act.run();
        } finally {
            world.setTimeOfDay(clock);
        }
    }

    private static net.minecraft.entity.passive.VillagerEntity idler(ServerWorld world, BlockPos at, boolean baby) {
        net.minecraft.entity.passive.VillagerEntity villager = net.minecraft.entity.EntityType.VILLAGER.create(world);
        villager.setAiDisabled(true);
        villager.setNoGravity(true);
        villager.setBaby(baby);
        villager.refreshPositionAndAngles(at, 0, 0);
        world.spawnEntity(villager);
        return villager;
    }
}
