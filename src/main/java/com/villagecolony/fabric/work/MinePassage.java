package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.ColonyEdits;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.BlockBreakTime;
import com.villagecolony.fabric.integration.BlockProtection;
import com.villagecolony.fabric.integration.MineFlooding;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FallingBlock;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.jetbrains.annotations.Nullable;

/** Regra 573. Desobstrui a passagem imediata sem abrir outra galeria nem tomar um novo prazo. */
final class MinePassage {
    private static final int[] LANDING_HEIGHTS = {0, 1, -1, -2};
    private static final ItemStack LOOT_TOOL = new ItemStack(Items.IRON_PICKAXE);

    @Nullable
    private BlockPos cutting;
    @Nullable
    private BlockState original;
    private int progress;
    private int required;

    boolean clear(ServerWorld world, VillagerEntity miner, MinerWork.Job job, WorkerStorage storage, BlockPos goal) {
        Mine mine = MinerWork.mineOf(job).orElse(null);
        BlockPos here = miner.getBlockPos();
        BlockPos target = mine == null || !MineWalk.inside(mine, here)
                ? null : obstruction(world, miner, mine, here, goal);
        if (target == null) {
            reset();
            return false;
        }

        BlockState state = world.getBlockState(target);
        if (!target.equals(cutting) || state != original) {
            cutting = target;
            original = state;
            progress = 0;
            required = BlockBreakTime.ticksFor(world, target, state, miner);
        }
        if (required == BlockBreakTime.NEVER) {
            return false;
        }
        if (MineSettling.stillFalling(world, target)) {
            return true;
        }
        if (++progress % MinerWork.SWING_INTERVAL == 1) {
            miner.swingHand(Hand.MAIN_HAND);
        }
        if (progress >= required && world.removeBlock(target, false)) {
            ColonyEdits.remember(MinecraftTypeAdapter.toColonyPos(target));
            MinerHaul.deposit(world, job.task.colonyId(), storage,
                    Block.getDroppedStacks(state, world, target, null, null, LOOT_TOOL), target, null);
            ActionJournal.action(miner.getUuid(), "CLEARED_PASSAGE", state.getBlock().getTranslationKey(), 1,
                    target, "opened the way to the mining face");
            MinerDirectPath.forget(miner.getUuid());
            job.nextRoute = 0;
            reset();
        }
        return true;
    }

    @Nullable
    private static BlockPos obstruction(ServerWorld world, VillagerEntity miner, Mine mine, BlockPos here,
                                        BlockPos goal) {
        for (Direction direction : Direction.Type.HORIZONTAL) {
            BlockPos column = here.offset(direction);
            if (column.getSquaredDistance(goal) >= here.getSquaredDistance(goal) || !world.isChunkLoaded(column)) {
                continue;
            }
            for (int height : LANDING_HEIGHTS) {
                BlockPos feet = column.up(height);
                if (!MineWalk.inside(mine, feet) || MineWalk.inRoom(mine, feet)
                        || !world.getBlockState(feet.down()).isSideSolidFullSquare(world, feet.down(), Direction.UP)) {
                    continue;
                }
                BlockPos obstruction = atLanding(world, miner, here, feet, height);
                if (obstruction != null) {
                    return obstruction;
                }
            }
        }
        return null;
    }

    @Nullable
    private static BlockPos atLanding(ServerWorld world, VillagerEntity miner, BlockPos here, BlockPos feet,
                                      int height) {
        BlockPos head = feet.up();
        if (loose(world.getBlockState(head)) && mayClear(world, miner, head)) {
            return head;
        }
        BlockState state = world.getBlockState(feet);
        // Regra 573. O patamar dois blocos acima ganha o degrau intermediário previsto no desenho.
        boolean tallStep = height == MinerWork.CLIMB && state.isIn(BlockTags.BASE_STONE_OVERWORLD)
                && MineWalk.open(world, head) && BuilderApproach.passable(world, here.up(2));
        return (loose(state) || tallStep) && mayClear(world, miner, feet) ? feet : null;
    }

    private static boolean loose(BlockState state) {
        return state.isIn(BlockTags.SAND) || state.isOf(Blocks.GRAVEL);
    }

    private static boolean mayClear(ServerWorld world, VillagerEntity miner, BlockPos at) {
        return MinerWork.isWithinReach(miner, at) && !MineRoute.protects(at)
                && BlockProtection.mayBreak(world, at, world.getBlockState(at))
                && !MineFlooding.holdsBackFluid(world, at) && !MineSettling.looseAbove(world, at)
                && !(world.getBlockState(at.up()).getBlock() instanceof FallingBlock);
    }

    void reset() {
        cutting = null;
        original = null;
        progress = 0;
    }
}
