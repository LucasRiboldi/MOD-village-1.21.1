package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.UUID;

/**
 * Regra 285: o aldeão preso na água a céu aberto, com a margem dois blocos acima da água (alta demais para o pulo),
 * sai: primeiro a ida à margem, depois o gelo sob o pulo.
 */
public class WaterRescueGameTest implements FabricGameTest {

    /**
     * Poço de 3 × 3 (x e z de 3 a 5) com água em y 1 e 2; em volta, pedra até y 3, então o chão seco fica dois blocos
     * acima da superfície.
     */
    private static void pool(TestContext context) {
        for (int x = 0; x <= 8; x++) {
            for (int z = 0; z <= 8; z++) {
                boolean water = x >= 3 && x <= 5 && z >= 3 && z <= 5;
                context.setBlockState(new BlockPos(x, 0, z), Blocks.STONE.getDefaultState());
                for (int y = 1; y <= 3; y++) {
                    context.setBlockState(new BlockPos(x, y, z),
                            water ? (y <= 2 ? Blocks.WATER.getDefaultState() : Blocks.AIR.getDefaultState())
                                    : Blocks.STONE.getDefaultState());
                }
                for (int y = 4; y <= 6; y++) {
                    context.setBlockState(new BlockPos(x, y, z), Blocks.AIR.getDefaultState());
                }
            }
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "water_rescue_ice", tickLimit = 700)
    public void aVillagerStuckInWaterGetsOut(TestContext context) {
        pool(context);
        // Os testes rodam juntos num mundo só: este não mexe no relógio (a vigia não depende do expediente), o aldeão
        // fica sem ofício e a colônia, fora do ciclo global, para nada dele alcançar a arena vizinha. A vigia trata
        // colônia desconhecida como vila que trabalha (VillageFocus.isWorking).
        UUID colonyId = UUID.randomUUID();
        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, new BlockPos(4, 2, 4));
        boolean[] registered = {false};
        boolean[] done = {false};

        context.runAtEveryTick(() -> {
            if (done[0]) {
                return;
            }
            if (!registered[0]) {
                registered[0] = true;
                VillageColonyMod.WORKERS.register(villager.getUuid(), colonyId);
            }
            BlockPos at = context.getRelativePos(villager.getBlockPos());
            // Saiu: de pé em chão firme, fora d'água (o pulo acima da superfície não conta).
            boolean out = !villager.isTouchingWater() && villager.isOnGround()
                    && context.getWorld().getFluidState(villager.getBlockPos().down()).isEmpty() && at.getY() >= 3;
            if (out) {
                done[0] = true;
                VillageColonyMod.WORKERS.remove(villager.getUuid());
                WaterRescue.forget(villager.getUuid());
                villager.discard();
                context.complete();
            }
        });

        context.runAtTick(650, () -> {
            if (done[0]) {
                return;
            }
            done[0] = true;
            BlockPos at = context.getRelativePos(villager.getBlockPos());
            int ticks = WaterRescue.ticksInWater(villager.getUuid());
            VillageColonyMod.WORKERS.remove(villager.getUuid());
            WaterRescue.forget(villager.getUuid());
            villager.discard();
            context.assertTrue(false, "Regra 285: o aldeão continua na água: em " + at.toShortString()
                    + ", " + ticks + " tiques na água");
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "water_rescue_shore", tickLimit = 20)
    public void theShoreIsTheNearestDryFloor(TestContext context) {
        pool(context);
        context.waitAndRun(1, () -> {
            var shore = WaterRescue.shoreNear(context.getWorld(), context.getAbsolutePos(new BlockPos(4, 2, 4)));
            context.assertTrue(shore.isPresent() && context.getRelativePos(shore.get()).getY() == 4,
                    "Regra 285: a margem achada não é o chão seco em y 4: " + shore.map(context::getRelativePos));
            context.complete();
        });
    }

    /** Regra 547: debaixo de uma beirada de terra ele não sai do resgate nem se afoga (jogo da 0.4.268, 3 afogados). */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "water_rescue_ledge", tickLimit = 700)
    public void aVillagerUnderALedgeDoesNotDrown(TestContext context) {
        pool(context);
        for (BlockPos lid : BlockPos.iterate(3, 3, 3, 5, 3, 5)) {
            context.setBlockState(lid, Blocks.DIRT.getDefaultState());
        }
        UUID colonyId = UUID.randomUUID();
        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, new BlockPos(4, 1, 4));
        VillageColonyMod.WORKERS.register(villager.getUuid(), colonyId);

        Runnable end = () -> {
            VillageColonyMod.WORKERS.remove(villager.getUuid());
            WaterRescue.forget(villager.getUuid());
            villager.discard();
        };

        context.runAtTick(60, () -> {
            boolean counted = WaterRescue.ticksInWater(villager.getUuid()) > 0;
            if (!counted) {
                end.run();
            }
            context.assertTrue(counted, "Regra 547: a vigia esqueceu o aldeão na água debaixo da beirada");
        });
        context.runAtTick(600, () -> {
            boolean dry = villager.isAlive() && !villager.isTouchingWater();
            String how = (villager.isAlive() ? "vivo" : "morto") + " em "
                    + context.getRelativePos(villager.getBlockPos()).toShortString() + ", ar " + villager.getAir();
            end.run();
            context.assertTrue(dry, "Regra 547: o aldeão debaixo da beirada não saiu da água: " + how);
            context.complete();
        });
    }

    /** Regra 699: dois resgates no mesmo lugar em um minuto dizem que o destino dele fica além da água. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "water_rescue_again", tickLimit = 260)
    public void theSecondFallInTheSamePlaceIsSeen(TestContext context) {
        pool(context);
        UUID colonyId = UUID.randomUUID();
        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, new BlockPos(4, 1, 4));
        villager.setAiDisabled(true);
        villager.setNoGravity(true);
        UUID id = villager.getUuid();
        UUID other = UUID.randomUUID();
        VillageColonyMod.WORKERS.register(id, colonyId);

        context.runAtTick(WaterRescue.STUCK_AFTER + 20, () -> {
            try {
                BlockPos at = villager.getBlockPos();
                long now = context.getWorld().getTime();
                context.assertFalse(WaterRescue.fallsAgain(id), "um resgate só não é laço");
                WaterRescue.fell(id, at.add(2, 0, 1), now + 400);
                context.assertTrue(WaterRescue.fallsAgain(id), "Regra 699: o segundo resgate no mesmo lugar não foi visto");
                context.assertFalse(WaterRescue.fallsAgain(id), "a resposta vale uma vez: o destino novo começa limpo");

                WaterRescue.fell(other, at, now);
                WaterRescue.fell(other, at.add(20, 0, 0), now + 400);
                context.assertFalse(WaterRescue.fallsAgain(other), "longe dali é outra queda");
                WaterRescue.fell(other, at.add(20, 0, 0), now + 400 + WaterRescue.AGAIN_WITHIN + 1);
                context.assertFalse(WaterRescue.fallsAgain(other), "muito depois é outra queda");
            } finally {
                WaterRescue.fallsAgain(id);
                WaterRescue.fallsAgain(other);
                VillageColonyMod.WORKERS.remove(id);
                WaterRescue.forget(id);
                villager.discard();
            }
            context.complete();
        });
    }
}
