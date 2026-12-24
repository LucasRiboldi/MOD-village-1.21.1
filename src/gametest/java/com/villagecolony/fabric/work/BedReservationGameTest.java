package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.Side;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.VillageFoundation;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.brain.Activity;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.Schedule;
import net.minecraft.entity.ai.brain.ScheduleBuilder;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.GlobalPos;

import java.util.UUID;

/** Regras 609 e 610: a cama tem um dono só, e a folga do mineiro acaba ao anoitecer. */
public class BedReservationGameTest implements FabricGameTest {

    /** Quem chega à cama de outro esquece a cama, mas não solta a reserva de quem dorme nela. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bed_reservation", tickLimit = 20)
    public void theNewcomerNeverReleasesTheSleepersBed(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos foot = context.getAbsolutePos(new BlockPos(3, 2, 3));
        BlockPos head = bed(world, foot);
        UUID colony = UUID.randomUUID();
        VillagerEntity owner = villager(world, head.up(), colony);
        VillagerEntity newcomer = villager(world, head.east(2), colony);
        var pois = world.getPointOfInterestStorage();
        try {
            VillageFoundation.giveHome(world, owner, foot);
            owner.sleep(head);
            // O estado do jogo da 0.4.298: a reserva de quem dorme se perdeu, e outro aldeão ficou com ela.
            newcomer.getBrain().remember(MemoryModuleType.HOME, GlobalPos.create(world.getRegistryKey(), head));

            newcomer.getBrain().tick(world, newcomer);

            context.assertTrue(BedChoice.homeOf(world, newcomer).isEmpty(), "ele ficou com a cama de quem dorme");
            context.assertTrue(pois.getFreeTickets(head) == 0,
                    "Regra 610: quem chegou soltou a reserva de quem dorme");
            context.assertTrue(BedChoice.homeOf(world, owner).filter(head::equals).isPresent(), "o dono perdeu a cama");
        } finally {
            end(world, foot, owner, newcomer);
        }
        context.complete();
    }

    /** A cama que já tem dono não entra na memória de outro. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bed_reservation_taken", tickLimit = 20)
    public void aTakenBedIsNeverGivenTwice(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos foot = context.getAbsolutePos(new BlockPos(3, 2, 3));
        BlockPos other = foot.east(3);
        BlockPos head = bed(world, foot);
        BlockPos otherHead = bed(world, other);
        UUID colony = UUID.randomUUID();
        VillagerEntity owner = villager(world, head.up(), colony);
        VillagerEntity second = villager(world, head.up(2), colony);
        try {
            VillageFoundation.giveHome(world, owner, foot);
            VillageFoundation.giveHome(world, second, other);
            VillageFoundation.giveHome(world, second, foot);

            context.assertTrue(BedChoice.homeOf(world, second).filter(otherHead::equals).isPresent(),
                    "Regra 610: a cama ocupada foi para um segundo dono: " + BedChoice.homeOf(world, second));
            context.assertTrue(world.getPointOfInterestStorage().getFreeTickets(otherHead) == 0,
                    "Regra 610: ele perdeu a reserva da cama que já tinha");
        } finally {
            end(world, foot, owner, second);
            end(world, other);
        }
        context.complete();
    }

    /** De noite a folga não manda mais: o mineiro segue a rotina normal de dormir. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "miner_day_off_night", tickLimit = 20)
    public void theDayOffEndsAtDusk(TestContext context) {
        ServerWorld world = context.getWorld();
        long before = world.getTimeOfDay();
        BlockPos foot = context.getAbsolutePos(new BlockPos(3, 2, 3));
        BlockPos head = bed(world, foot);
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(foot);
        UUID colony = fixture.colony().id();
        fixture.colony().restoreBounds(new VillageBounds(foot.getX() - 4, foot.getY() - 3, foot.getZ() - 4,
                foot.getX() + 4, foot.getY() + 5, foot.getZ() + 4));
        VillagerEntity miner = villager(world, head.up(), colony);
        VillageColonyMod.WORKERS.find(miner.getUuid()).orElseThrow().assign(ProfessionType.MINER);
        Mine mine = Mine.open(colony, MineShaft.from(MinecraftTypeAdapter.toColonyPos(foot.west(40)), Side.WEST));
        long day = Math.floorDiv(before, 24_000L) * 24_000L;
        try {
            world.setTimeOfDay(day + 13_000);
            MinerDayOff.goUp(world, mine, miner, foot.getY());
            context.assertTrue(BedChoice.homeOf(world, miner).isEmpty(), "Regra 609: a folga trocou a cama de noite");

            world.setTimeOfDay(day + 2_000);
            MinerDayOff.goUp(world, mine, miner, foot.getY());
            context.assertTrue(BedChoice.homeOf(world, miner).filter(head::equals).isPresent(),
                    "Regra 435: de dia a folga dá a cama da superfície");
        } finally {
            world.setTimeOfDay(before);
            end(world, foot, miner);
            fixture.cleanUp();
        }
        context.complete();
    }

    /** Põe a cama com o pé em {@code foot} e devolve a cabeceira. */
    private static BlockPos bed(ServerWorld world, BlockPos foot) {
        var bed = Blocks.RED_BED.getDefaultState().with(BedBlock.FACING, Direction.SOUTH);
        world.setBlockState(foot.down(), Blocks.STONE.getDefaultState());
        world.setBlockState(foot.south().down(), Blocks.STONE.getDefaultState());
        world.setBlockState(foot, bed.with(BedBlock.PART, BedPart.FOOT), Block.NOTIFY_ALL);
        world.setBlockState(foot.south(), bed.with(BedBlock.PART, BedPart.HEAD), Block.NOTIFY_ALL);
        return foot.south();
    }

    private static VillagerEntity villager(ServerWorld world, BlockPos at, UUID colony) {
        VillagerEntity villager = EntityType.VILLAGER.create(world);
        villager.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        villager.setAiDisabled(true);
        var brain = villager.getBrain();
        brain.setSchedule(new ScheduleBuilder(new Schedule()).withActivity(0, Activity.REST).build());
        brain.doExclusively(Activity.REST);
        world.spawnEntity(villager);
        VillageColonyMod.WORKERS.register(villager.getUuid(), colony);
        return villager;
    }

    private static void end(ServerWorld world, BlockPos foot, VillagerEntity... villagers) {
        for (VillagerEntity villager : villagers) {
            VillageColonyMod.WORKERS.remove(villager.getUuid());
            villager.discard();
        }
        for (BlockPos at : BlockPos.iterate(foot.down(), foot.south())) {
            world.setBlockState(at, Blocks.AIR.getDefaultState(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
        }
    }
}
