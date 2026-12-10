package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.integration.PenGateGuard;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * O animal na corda que fica parado {@value #STILL_TICKS} tiques perto do curral salta para dentro (Regra 452, escolha 2C
 * do autor): o pastor que não consegue levá-lo até o portão não fica segurando o animal sem fim.
 */
final class PenJump {

    /** Trinta segundos sem sair do bloco. */
    static final int STILL_TICKS = 600;

    /** Só salta quem está a até tantos blocos do portão: o animal não atravessa a vila. */
    static final int NEAR = 16;

    /** Por animal: o bloco onde está e desde quando. */
    private static final Map<UUID, long[]> STILL = new HashMap<>();

    static {
        ServerMemory.register(PenJump.class, STILL::clear);
    }

    private PenJump() {
    }

    /**
     * Conta o tempo parado do animal e, passado o prazo perto do portão, põe o animal dentro do curral, solta a corda e
     * fecha o portão.
     *
     * @return se ele saltou e a coleta acabou
     */
    static boolean jumped(ServerWorld world, UUID shepherdId, ShepherdPens.Pen pen, AnimalEntity animal) {
        long now = world.getTime();
        long at = animal.getBlockPos().asLong();
        long[] seen = STILL.get(animal.getUuid());

        if (seen == null || seen[0] != at) {
            STILL.put(animal.getUuid(), new long[] {at, now});
            return false;
        }
        if (now - seen[1] < STILL_TICKS || !animal.getBlockPos().isWithinDistance(pen.gate(), NEAR)) {
            return false;
        }

        BlockPos inside = ShepherdPens.deeper(pen);

        STILL.remove(animal.getUuid());
        PenTether.release(animal);
        animal.detachLeash(true, false);
        animal.getNavigation().stop();
        animal.refreshPositionAndAngles(inside.getX() + 0.5, inside.getY(), inside.getZ() + 0.5, animal.getYaw(),
                animal.getPitch());
        FencedIn.closeWhenClear(pen.gate());
        PenGateGuard.release(world, pen.gate());
        WorkTargets.clear(shepherdId);
        if (animal instanceof SheepEntity) {
            PostGrass.inPen(world, inside);
        }
        VillageColonyMod.LOGGER.info("VC_PEN_JUMP shepherd={} animal={} from={} into={} rule=452",
                shepherdId.toString().substring(0, 8), animal.getType().getUntranslatedName(),
                BlockPos.fromLong(at).toShortString(), inside.toShortString());
        PenLog.herdEvent(world, shepherdId, animal.getUuid(), pen.gate(), "DELIVER", "jumped_after_still");

        return true;
    }

    static void forget(UUID animal) {
        STILL.remove(animal);
    }
}
