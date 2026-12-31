package com.villagecolony.fabric.work;

import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import java.util.List;

/** O golem da vila caça raposa, lobo e urso (Regra 831), e a morte do rebanho solto fica no log (Regra 836). */
public class GolemGuardGameTest implements FabricGameTest {

    private static final BlockPos GOLEM = new BlockPos(2, 1, 2);
    private static final BlockPos PREY = new BlockPos(5, 1, 5);

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "golem_guard", tickLimit = 40)
    public void theGolemHuntsFoxesWolvesAndBears(TestContext context) {
        ServerWorld world = context.getWorld();
        ColonyFixture fixture = village(context);
        IronGolemEntity golem = still(context, EntityType.IRON_GOLEM, GOLEM);

        try {
            for (EntityType<? extends AnimalEntity> type : List.of(EntityType.FOX, EntityType.WOLF, EntityType.POLAR_BEAR)) {
                AnimalEntity prey = still(context, type, PREY);

                GolemGuard.look(world, golem);
                context.assertTrue(golem.getTarget() == prey, "Regra 831: o golem deixou em paz " + type.getUntranslatedName());

                golem.setTarget(null);
                prey.setCustomName(Text.literal("do jogador"));
                GolemGuard.look(world, golem);
                context.assertTrue(golem.getTarget() == null, "Regra 831: o golem atacou o bicho com nome");
                prey.discard();
            }

            WolfEntity dog = still(context, EntityType.WOLF, PREY);
            dog.setTamed(true, false);
            AnimalEntity cub = still(context, EntityType.FOX, PREY);
            cub.setBaby(true);
            AnimalEntity cow = still(context, EntityType.COW, PREY);
            GolemGuard.look(world, golem);
            context.assertTrue(golem.getTarget() == null, "Regra 831: o golem atacou " + golem.getTarget());
            List.of(dog, cub, cow).forEach(AnimalEntity::discard);
        } finally {
            golem.discard();
            fixture.cleanUp();
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "loose_flock_death", tickLimit = 40)
    public void theDeathOfALooseAnimalNamesTheKiller(TestContext context) {
        ServerWorld world = context.getWorld();
        ColonyFixture fixture = village(context);
        AnimalEntity hen = still(context, EntityType.CHICKEN, PREY);
        AnimalEntity fox = still(context, EntityType.FOX, GOLEM);

        try {
            PenLog.observe(world, fixture.colony());
            String mine = "colony=" + fixture.colony().id().toString().substring(0, 8);
            List<String> lines = PenLog.deathLines(world, hen, "mob", fox).stream().filter(line -> line.startsWith(mine)).toList();
            context.assertTrue(lines.size() == 1 && lines.getFirst().contains("gate=loose")
                    && lines.getFirst().endsWith("cause=mob killer=minecraft:fox"), "Regra 836: o log da morte saiu " + lines);
            context.assertTrue(PenLog.deathLines(world, fox, "mob", null).stream().filter(line -> line.startsWith(mine))
                    .allMatch(line -> line.endsWith("killer=none")), "Regra 836: sem atacante, o log inventou um");
        } finally {
            hen.discard();
            fox.discard();
            fixture.cleanUp();
        }

        context.complete();
    }

    private static ColonyFixture village(TestContext context) {
        BlockPos a = context.getAbsolutePos(new BlockPos(0, 0, 0));
        BlockPos b = context.getAbsolutePos(new BlockPos(7, 7, 7));
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(context.getAbsolutePos(new BlockPos(3, 1, 3)));

        fixture.colony().measure(new VillageBounds(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()), b.getY(), Math.max(a.getZ(), b.getZ())));

        return fixture;
    }

    private static <T extends MobEntity> T still(TestContext context, EntityType<T> type, BlockPos at) {
        T mob = context.spawnEntity(type, at);
        mob.setAiDisabled(true);

        return mob;
    }
}
