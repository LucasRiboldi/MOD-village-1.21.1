package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;

/** O pastor não vai aonde não há volta a pé — Regra 736, ADR-103. */
public class WayBackGameTest implements FabricGameTest {

    /** Onde se pisa na beira. */
    private static final int TOP = 5;

    private static final BlockPos BELL = new BlockPos(1, TOP, 1);

    /** O fundo do buraco de três blocos: dá para cair nele, e não para subir dele. */
    private static final BlockPos PIT = new BlockPos(5, TOP - 3, 5);

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "way_back_pit", tickLimit = 20)
    public void thePitOfThreeBlocksHasNoWayBackUntilItGetsSteps(TestContext context) {
        ground(context);
        ColonyFixture fixture = ColonyFixture.colonyAt(context, BELL);
        var world = context.getWorld();

        try {
            context.assertTrue(WayBack.exists(world, fixture.colony(), context.getAbsolutePos(new BlockPos(5, TOP, 2)), WayBack.ALONE),
                    "Regra 736: do chão da vila se volta à vila");
            context.assertFalse(WayBack.exists(world, fixture.colony(), context.getAbsolutePos(PIT), WayBack.ALONE),
                    "Regra 736: do fundo do buraco não se sobe três blocos");

            WayBack.clearAll();
            context.setBlockState(PIT.north(), Blocks.STONE); // um degrau no fundo: dali faltam dois blocos
            context.assertTrue(WayBack.exists(world, fixture.colony(), context.getAbsolutePos(PIT), WayBack.ALONE),
                    "Regra 736: o aldeão sozinho sobe dois blocos");
            context.assertFalse(WayBack.exists(world, fixture.colony(), context.getAbsolutePos(PIT), WayBack.ANIMAL),
                    "Regra 736: com o bicho na corda se sobe um bloco por vez");

            WayBack.clearAll();
            context.setBlockState(PIT.north().west(), Blocks.STONE);
            context.setBlockState(PIT.north().west().up(), Blocks.STONE);
            context.assertTrue(WayBack.exists(world, fixture.colony(), context.getAbsolutePos(PIT), WayBack.ANIMAL),
                    "Regra 736: com degraus de um bloco o bicho volta");
        } finally {
            WayBack.clearAll();
            fixture.cleanUp();
        }

        context.complete();
    }

    /** A água sobe quem está nela: o buraco alagado até a borda tem volta. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "way_back_water", tickLimit = 20)
    public void thePitFullOfWaterHasAWayBack(TestContext context) {
        ground(context);
        ColonyFixture fixture = ColonyFixture.colonyAt(context, BELL);

        try {
            for (BlockPos at : BlockPos.iterate(PIT.add(-1, 0, -1), PIT.add(0, 2, 0))) {
                context.getWorld().setBlockState(context.getAbsolutePos(at), Blocks.WATER.getDefaultState(), Block.NOTIFY_LISTENERS);
            }

            context.assertTrue(WayBack.exists(context.getWorld(), fixture.colony(), context.getAbsolutePos(PIT), WayBack.ALONE),
                    "Regra 736: nadando se sai do buraco cheio");
        } finally {
            BlockPos.iterate(PIT.add(-1, 0, -1), PIT.add(0, 2, 0)).forEach(at -> context.setBlockState(at, Blocks.AIR));
            WayBack.clearAll();
            fixture.cleanUp();
        }

        context.complete();
    }

    /** A ovelha do buraco é a mais perto e é deixada; a do chão da vila é a coletada e a tosquiada. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "way_back_shepherd", tickLimit = 40)
    public void theShepherdLeavesTheSheepInThePit(TestContext context) {
        ground(context);
        ColonyFixture fixture = ColonyFixture.colonyAt(context, BELL);
        var world = context.getWorld();
        BlockPos low = context.getAbsolutePos(new BlockPos(0, 0, 0));
        BlockPos high = context.getAbsolutePos(new BlockPos(7, 7, 7));
        fixture.colony().restoreBounds(new VillageBounds(low.getX(), low.getY(), low.getZ(), high.getX(), high.getY(), high.getZ()));

        VillagerEntity shepherd = context.spawnEntity(EntityType.VILLAGER, new BlockPos(6, TOP, 6));
        SheepEntity lost = context.spawnEntity(EntityType.SHEEP, PIT);
        SheepEntity near = context.spawnEntity(EntityType.SHEEP, new BlockPos(1, TOP, 4));
        shepherd.setAiDisabled(true);
        lost.setAiDisabled(true);
        near.setAiDisabled(true);
        fixture.owning(shepherd.getUuid());
        VillageColonyMod.WORKERS.register(shepherd.getUuid(), fixture.colony().id()).assign(ProfessionType.SHEPHERD);

        context.waitAndRun(5, () -> {
            try {
                List<SheepEntity> flock = List.of(lost, near);
                SheepEntity shorn = new ShepherdShearingTargets().nearest(world, shepherd, flock);

                context.assertTrue(near.equals(shorn), "Regra 736: o pastor foi tosquiar a ovelha do buraco sem volta");
                context.assertTrue(HerdCandidates.of(world, fixture.colony(), shepherd).contains(lost),
                        "o exemplo perdeu a força: a ovelha do buraco não era candidata à coleta");
                ShepherdHerding.start(world, fixture.colony(), shepherd);
                context.assertFalse(HerdCandidates.of(world, fixture.colony(), shepherd).contains(lost),
                        "Regra 736: a ovelha do buraco sem volta continuou candidata à coleta");
            } finally {
                WayBack.clearAll();
                HerdPatience.clearAll();
                List.of(shepherd, lost, near).forEach(entity -> entity.discard());
                fixture.cleanUp();
            }

            context.complete();
        });
    }

    /** Regra 806: do telhado se desce, mas não se sobe até ele. A ovelha de lá é a mais perto e fica; a do chão é a tosquiada. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "way_back_roof", tickLimit = 40)
    public void theShepherdLeavesTheSheepOnTheRoof(TestContext context) {
        for (BlockPos at : BlockPos.iterate(new BlockPos(0, 0, 0), new BlockPos(7, 1, 7))) {
            context.setBlockState(at, Blocks.STONE);
        }
        BlockPos roof = new BlockPos(5, 5, 5);
        BlockPos.iterate(new BlockPos(4, 2, 4), new BlockPos(6, 4, 6)).forEach(at -> context.setBlockState(at, Blocks.STONE));

        ColonyFixture fixture = ColonyFixture.colonyAt(context, new BlockPos(1, 2, 1));
        var world = context.getWorld();
        VillagerEntity shepherd = context.spawnEntity(EntityType.VILLAGER, new BlockPos(5, 2, 2));
        SheepEntity high = context.spawnEntity(EntityType.SHEEP, roof);
        SheepEntity low = context.spawnEntity(EntityType.SHEEP, new BlockPos(1, 2, 6));
        List.of(shepherd, high, low).forEach(entity -> entity.setAiDisabled(true));
        fixture.owning(shepherd.getUuid());
        VillageColonyMod.WORKERS.register(shepherd.getUuid(), fixture.colony().id()).assign(ProfessionType.SHEPHERD);

        context.waitAndRun(5, () -> {
            try {
                context.assertTrue(WayBack.exists(world, shepherd, PenFeet.of(high)), "o exemplo perdeu a força: do telhado não se descia");
                context.assertTrue(low.equals(new ShepherdShearingTargets().nearest(world, shepherd, List.of(high, low))),
                        "Regra 806: o pastor foi tosquiar a ovelha do telhado, aonde não se sobe a pé");
                context.setBlockState(new BlockPos(5, 2, 3), Blocks.STONE); // o degrau: dali faltam dois blocos
                WayBack.clearAll();
                context.assertTrue(high.equals(new ShepherdShearingTargets().nearest(world, shepherd, List.of(high, low))),
                        "Regra 806: com o degrau se chega ao telhado");
            } finally {
                WayBack.clearAll();
                List.of(shepherd, high, low).forEach(entity -> entity.discard());
                BlockPos.iterate(new BlockPos(0, 0, 0), new BlockPos(7, 5, 7)).forEach(at -> context.setBlockState(at, Blocks.AIR));
                fixture.cleanUp();
            }

            context.complete();
        });
    }

    /** Chão de pedra de {@value #TOP} de altura com um buraco de 2 por 2 e três de fundo. */
    private static void ground(TestContext context) {
        for (BlockPos at : BlockPos.iterate(new BlockPos(0, 0, 0), new BlockPos(7, TOP - 1, 7))) {
            context.setBlockState(at, Blocks.STONE);
        }

        for (BlockPos at : BlockPos.iterate(PIT.add(-1, 0, -1), PIT.add(0, 2, 0))) {
            context.setBlockState(at, Blocks.AIR);
        }
    }
}
