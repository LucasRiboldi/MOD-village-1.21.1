package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.MineFlooding;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Regra 427: antes de a célula da passagem abrir, o vizinho de fora vira parede de pedra mesclada — a água sai, a
 * caverna fecha, a areia vira arenito, o minério vai para o mineiro — e o baú e a própria passagem ficam.
 */
public class MineShellGameTest implements FabricGameTest {

    private static final List<Block> PLANTED = List.of(
            Blocks.WATER, Blocks.IRON_ORE, Blocks.SAND, Blocks.CHEST, Blocks.AIR);

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_shell")
    public void theShellClosesThePassageBeforeItOpens(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos mouthAt = context.getAbsolutePos(new BlockPos(6, 160, 6));
        MineShaft shaft = MineShaft.from(MinecraftTypeAdapter.toColonyPos(mouthAt), Side.NORTH);
        BlockPos low = mouthAt.add(-7, -16, -7);
        BlockPos high = mouthAt.add(7, 3, 7);

        try {
            VillageColonyMod.MINES.restore(Mine.restore(colonyId, shaft, 0));
            for (BlockPos at : BlockPos.iterate(low, high)) {
                world.setBlockState(at, Blocks.STONE.getDefaultState());
            }

            Map<BlockPos, Block> planted = new LinkedHashMap<>();
            List<BlockPos> cells = new ArrayList<>();
            BlockPos passage = null;
            for (int index = 30; index < 90 && planted.size() < PLANTED.size(); index++) {
                BlockPos cell = MinecraftTypeAdapter.toBlockPos(shaft.positionAt(index));
                cells.add(cell);
                for (Direction face : Direction.values()) {
                    BlockPos at = cell.offset(face);
                    if (MineFlooding.isPassage(at)) {
                        passage = passage == null ? at : passage;
                    } else if (planted.size() < PLANTED.size() && !planted.containsKey(at)) {
                        planted.put(at, PLANTED.get(planted.size()));
                    }
                }
            }
            context.assertTrue(planted.size() == PLANTED.size() && passage != null,
                    "o caracol devia ter vizinhos de fora e de dentro: " + planted + " " + passage);
            planted.forEach((at, block) -> world.setBlockState(at, block.getDefaultState()));
            world.setBlockState(passage, Blocks.DIRT.getDefaultState());

            List<ItemStack> ores = new ArrayList<>();
            for (BlockPos cell : cells) {
                ores.addAll(MineShell.wrap(world, cell));
            }

            for (Map.Entry<BlockPos, Block> spot : planted.entrySet()) {
                BlockPos at = spot.getKey();
                Block now = world.getBlockState(at).getBlock();
                Block expected = spot.getValue() == Blocks.SAND ? Blocks.SANDSTONE
                        : spot.getValue() == Blocks.CHEST ? Blocks.CHEST : MineShell.stoneAt(at);
                context.assertTrue(now == expected && world.getFluidState(at).isEmpty(),
                        "Regra 427: o vizinho de fora com " + spot.getValue() + " em " + at.toShortString()
                                + " devia virar " + expected + ", está " + now);
            }
            context.assertTrue(world.getBlockState(passage).isOf(Blocks.DIRT),
                    "a casca não toca a própria passagem: " + world.getBlockState(passage));
            context.assertTrue(ores.stream().anyMatch(stack -> stack.isOf(Items.RAW_IRON)),
                    "Regra 427: o minério trocado pela parede devia sair para o mineiro: " + ores);
            context.assertTrue(MineShell.wrap(world, mouthAt.add(40, -5, 0)).isEmpty()
                            && world.getBlockState(mouthAt.add(41, -5, 0)).isAir(),
                    "fora da passagem de toda mina, a casca não age");
        } finally {
            for (BlockPos at : BlockPos.iterate(low, high)) {
                world.setBlockState(at, Blocks.AIR.getDefaultState());
            }
            VillageColonyMod.MINES.removeOfColony(colonyId);
        }
        context.complete();
    }

    /** Regra 427 no mineiro: a pedra da passagem com água ao lado não é largada — a casca fecha a água antes do corte. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_shell_miner")
    public void theMinerWallsTheWaterOffInsteadOfLeavingTheStone(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos mouthAt = context.getAbsolutePos(new BlockPos(6, 160, 6));
        MineShaft shaft = MineShaft.from(MinecraftTypeAdapter.toColonyPos(mouthAt), Side.NORTH);
        BlockPos low = mouthAt.add(-7, -16, -7);
        BlockPos high = mouthAt.add(7, 3, 7);
        VillagerEntity miner = EntityType.VILLAGER.create(world);

        try {
            VillageColonyMod.MINES.restore(Mine.restore(colonyId, shaft, 0));
            for (BlockPos at : BlockPos.iterate(low, high)) {
                world.setBlockState(at, Blocks.STONE.getDefaultState());
            }
            BlockPos stone = MinecraftTypeAdapter.toBlockPos(shaft.positionAt(50));
            BlockPos water = null;
            for (Direction face : Direction.values()) {
                if (water == null && !MineFlooding.isPassage(stone.offset(face))) {
                    water = stone.offset(face);
                }
            }
            context.assertTrue(water != null, "a pedra do caracol devia ter um vizinho de fora");
            world.setBlockState(water, Blocks.WATER.getDefaultState());
            miner.setAiDisabled(true);
            miner.refreshPositionAndAngles(high.up(3), 0, 0);
            world.spawnEntity(miner);

            Task task = VillageColonyMod.TASKS.create(
                    colonyId, TaskType.COLLECT_STONE, TaskPriority.PRODUCTION, ResourceType.COBBLESTONE, 4);
            MinerWork.Job job = new MinerWork.Job(task, stone);
            job.target = stone;
            MinerHands.mine(world, miner, job, WorkerStorage.of(miner.getUuid(),
                    MinecraftTypeAdapter.toColonyPos(high.up(2))));

            context.assertTrue(world.getFluidState(water).isEmpty()
                            && world.getBlockState(water).isOf(MineShell.stoneAt(water)),
                    "Regra 427: a água ao lado da passagem devia virar parede: " + world.getBlockState(water));
            context.assertTrue(stone.equals(job.target) && job.progress == 1,
                    "Regra 427: com a água fechada o mineiro devia seguir na pedra, não largá-la: target="
                            + job.target + " progress=" + job.progress);
            VillageColonyMod.TASKS.remove(task.id());
        } finally {
            miner.discard();
            for (BlockPos at : BlockPos.iterate(low, high)) {
                world.setBlockState(at, Blocks.AIR.getDefaultState());
            }
            VillageColonyMod.MINES.removeOfColony(colonyId);
        }
        context.complete();
    }
}
