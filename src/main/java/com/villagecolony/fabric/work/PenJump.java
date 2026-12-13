package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.integration.PenGateGuard;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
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

        return deliver(world, shepherdId, pen, animal);
    }

    /** A passagem falhou: procura primeiro o fundo e depois qualquer pouso seguro dentro do curral. */
    static boolean deliver(ServerWorld world, UUID shepherdId, ShepherdPens.Pen pen, AnimalEntity animal) {
        BlockPos at = animal.getBlockPos();
        BlockPos deeper = ShepherdPens.deeper(pen);
        Optional<Vec3d> landing = pen.reach().stream()
                .sorted(Comparator.comparingDouble(cell -> cell.getSquaredDistance(deeper)))
                .map(cell -> SafeLanding.on(world, animal, cell.down()))
                .flatMap(Optional::stream)
                .filter(feet -> pen.reach().contains(BlockPos.ofFloored(feet)))
                .filter(feet -> !animal.getDimensions(net.minecraft.entity.EntityPose.STANDING).getBoxAt(feet)
                        .intersects(new Box(pen.gate())))
                .findFirst();

        if (landing.isEmpty()) return false;

        Vec3d feet = landing.get();
        BlockPos inside = BlockPos.ofFloored(feet);

        STILL.remove(animal.getUuid());
        PenTether.release(animal);
        animal.detachLeash(true, false);
        animal.getNavigation().stop();
        animal.setVelocity(Vec3d.ZERO);
        animal.velocityModified = true;
        animal.fallDistance = 0;
        animal.refreshPositionAndAngles(feet.x, feet.y, feet.z, animal.getYaw(), animal.getPitch());
        FencedIn.closeWhenClear(pen.gate());
        PenGateGuard.release(world, pen.gate());
        WorkTargets.clear(shepherdId);
        if (animal instanceof SheepEntity) {
            PostGrass.inPen(world, inside);
        }
        VillageColonyMod.LOGGER.info("VC_PEN_JUMP shepherd={} animal={} from={} into={} rule=452",
                shepherdId.toString().substring(0, 8), animal.getType().getUntranslatedName(),
                at.toShortString(), inside.toShortString());
        PenLog.herdEvent(world, shepherdId, animal.getUuid(), pen.gate(), "DELIVER", "jumped_into_pen");

        return true;
    }

    static void forget(UUID animal) {
        STILL.remove(animal);
    }
}
