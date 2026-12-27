package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.Side;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.UUID;

/** A mina nova tem dono: um morador sem ofício, contratado quando a obra dela começa (Regra 720, ADR-101). */
public final class MineOwnerGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_owner", tickLimit = 120)
    public void theNewMineHiresItsOwnMinerWhenTheWorkBegins(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos center = context.getAbsolutePos(new BlockPos(1, 1, 1)).add(1_000_000, 4, 3_500_000);
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(center);
        Colony colony = fixture.colony();
        UUID id = colony.id();
        colony.restoreBounds(new VillageBounds(center.getX() - 28, center.getY() - 4, center.getZ() - 30,
                center.getX() + 28, center.getY() + 8, center.getZ() + 30));
        SecondMineCampGameTest.plateau(world, center);
        SecondMineCampGameTest.well(world, center);
        Mine primary = VillageColonyMod.MINES.open(id,
                MineShaft.from(MinecraftTypeAdapter.toColonyPos(center.add(-27, 0, 0)), Side.EAST));
        VillagerEntity miner = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, center.east(4));
        VillagerEntity idle = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, center.west(4));
        fixture.owning(miner.getUuid()).owning(idle.getUuid());
        VillageColonyMod.WORKERS.register(miner.getUuid(), id).assign(ProfessionType.MINER);
        VillageColonyMod.WORKERS.register(idle.getUuid(), id);

        try {
            for (int i = 0; i < 26; i++) {
                SecondMineCampGameTest.registerBuilding(colony, i, true);
            }

            MineWorkSites.update(world, colony);
            context.assertTrue(tradeOf(idle).isEmpty(), "controle: sem obra de mina, ninguém é contratado aqui");

            ConstructionProject camp = SecondMineCamp.plan(world, colony, 1).orElseThrow(
                    () -> new AssertionError("26 obras prontas deveriam abrir o segundo canteiro"));
            context.assertTrue(tradeOf(idle).filter(ProfessionType.MINER::equals).isPresent(),
                    "Regra 720: a obra da mina começou e o morador sem ofício não virou mineiro");

            BuildClosing.finishBySurging(world, colony, camp);
            MineWorkSites.update(world, colony);
            Mine secondary = VillageColonyMod.MINES.inColony(id).getLast();
            Building home = VillageColonyMod.BUILDINGS.ofColony(id).stream()
                    .filter(building -> building.id().equals(secondary.camp().orElseThrow().buildingId()))
                    .findFirst().orElseThrow();

            context.assertTrue(secondary != primary
                            && MineWorkSites.forWorker(id, idle.getUuid()).orElseThrow() == secondary,
                    "Regra 720: o dono contratado não ficou com a mina nova");
            context.assertTrue(MineWorkSites.forWorker(id, miner.getUuid()).orElseThrow() == primary,
                    "Regra 720: a mina velha perdeu o mineiro dela");
            context.assertTrue(BedChoice.homeOf(world, idle).map(MinecraftTypeAdapter::toColonyPos)
                    .filter(home::contains).isPresent(), "Regra 720: o dono não mora na casa do arco");
        } finally {
            miner.discard();
            idle.discard();
            fixture.cleanUp();
            MineWorkSites.update(world, colony);
        }

        context.complete();
    }

    /** O dono fora da área carregada continua dono: a vila não contrata outro no lugar dele. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_owner_away", tickLimit = 40)
    public void theOwnerOutOfSightIsNotReplaced(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos center = context.getAbsolutePos(new BlockPos(3, 2, 3));
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(center);
        Colony colony = fixture.colony();
        VillagerEntity owner = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, center);
        fixture.owning(owner.getUuid());
        VillageColonyMod.WORKERS.register(owner.getUuid(), colony.id());
        MineOwners.workBegan(world, colony, center);
        VillagerEntity other = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, center.east());
        fixture.owning(other.getUuid());
        VillageColonyMod.WORKERS.register(other.getUuid(), colony.id());

        try {
            context.assertTrue(tradeOf(owner).isPresent() && tradeOf(other).isEmpty(), "controle: o dono foi contratado");
            owner.setRemoved(net.minecraft.entity.Entity.RemovalReason.UNLOADED_TO_CHUNK);
            context.assertTrue(world.getEntity(owner.getUuid()) == null && tradeOf(owner).isPresent(),
                    "controle: o dono devia estar fora do mundo carregado e ainda registrado");
            MineWorkSites.update(world, colony);
            context.assertTrue(tradeOf(other).isEmpty(), "Regra 720: a vila contratou um segundo dono");
        } finally {
            other.discard();
            fixture.cleanUp();
        }

        context.complete();
    }

    /** O morador que pegou a cama da casa do arco antes do dono dá o lugar a ele. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_owner_bed", tickLimit = 120)
    public void theOwnerTakesTheArchHouseFromWhoeverMovedIn(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos center = context.getAbsolutePos(new BlockPos(1, 1, 1)).add(1_000_000, 4, 3_600_000);
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(center);
        Colony colony = fixture.colony();
        UUID id = colony.id();
        colony.restoreBounds(new VillageBounds(center.getX() - 28, center.getY() - 4, center.getZ() - 30,
                center.getX() + 28, center.getY() + 8, center.getZ() + 30));
        SecondMineCampGameTest.plateau(world, center);
        SecondMineCampGameTest.well(world, center);
        VillageColonyMod.MINES.open(id,
                MineShaft.from(MinecraftTypeAdapter.toColonyPos(center.add(-27, 0, 0)), Side.EAST));
        VillagerEntity owner = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, center.east(4));
        fixture.owning(owner.getUuid());
        VillageColonyMod.WORKERS.register(owner.getUuid(), id);
        java.util.List<VillagerEntity> others = new java.util.ArrayList<>();

        try {
            for (int i = 0; i < 26; i++) {
                SecondMineCampGameTest.registerBuilding(colony, i, true);
            }

            ConstructionProject camp = SecondMineCamp.plan(world, colony, 1).orElseThrow();
            BuildClosing.finishBySurging(world, colony, camp);
            Building home = VillageColonyMod.BUILDINGS.ofColony(id).stream().filter(SecondMineCamp::isCamp)
                    .findFirst().orElseThrow();
            for (int i = 0; i < 4; i++) {
                VillagerEntity other = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, center.west(4 + i));
                others.add(other);
                fixture.owning(other.getUuid());
                VillageColonyMod.WORKERS.register(other.getUuid(), id).assign(ProfessionType.FARMER);
                MineWorkSites.bringHome(world, id, home, other, ProfessionType.FARMER,
                        VillageColonyMod.WORKERS.ofColony(id));
            }
            context.assertTrue(others.stream().anyMatch(other -> livesIn(world, other, home)),
                    "controle: ninguém ocupou a casa do arco");

            MineWorkSites.update(world, colony);
            context.assertTrue(livesIn(world, owner, home), "Regra 720: a casa do arco ficou com quem chegou antes do dono");
        } finally {
            owner.discard();
            others.forEach(VillagerEntity::discard);
            fixture.cleanUp();
            MineWorkSites.update(world, colony);
        }

        context.complete();
    }

    private static boolean livesIn(ServerWorld world, VillagerEntity villager, Building home) {
        return BedChoice.homeOf(world, villager).map(MinecraftTypeAdapter::toColonyPos).filter(home::contains).isPresent();
    }

    private static java.util.Optional<ProfessionType> tradeOf(VillagerEntity villager) {
        return VillageColonyMod.WORKERS.find(villager.getUuid()).flatMap(worker -> worker.profession());
    }
}
