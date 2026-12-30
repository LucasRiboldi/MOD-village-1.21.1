package com.villagecolony.fabric.work;

import com.villagecolony.fabric.brain.WorkHours;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

/**
 * A caminhada até um alvo da superfície — Regra 816. Parado {@value #STILL_LIMIT} tiques de expediente no mesmo bloco, ou
 * {@value #NO_NEARER_LIMIT} sem chegar mais perto, o coletor desiste do alvo: quem vai e volta entre dois blocos sai do
 * lugar a cada passo, e só a distância mostra que ele não anda. Alvo novo começa a conta de novo.
 */
final class WalkProgress {

    static final int STILL_LIMIT = 300;

    /** Trinta segundos: o desvio em volta de um morro afasta por menos tempo que isso. */
    static final int NO_NEARER_LIMIT = 600;

    /** Quanto ele tem de se aproximar para a conta voltar a zero. */
    private static final double NEARER = 1.0;

    private @Nullable BlockPos target;

    private @Nullable BlockPos here;

    private double closest;

    private int still;

    private int noNearer;

    /** Mais um tique longe de {@code goal}. Fora do expediente ou da simulação ele não pode andar, e a conta para. */
    boolean gaveUp(ServerWorld world, VillagerEntity villager, BlockPos goal) {
        BlockPos now = villager.getBlockPos();
        double distance = Math.sqrt(villager.squaredDistanceTo(goal.toCenterPos()));

        if (!goal.equals(target)) {
            target = goal.toImmutable();
            here = now;
            closest = distance;
            still = 0;
            noNearer = 0;
        }

        if (!WorkHours.isWorkTime(world, villager) || !world.shouldTickEntity(now)) {
            return false;
        }

        still = now.equals(here) ? still + 1 : 0;
        here = now;
        noNearer++;

        if (distance <= closest - NEARER) {
            closest = distance;
            noNearer = 0;
        }

        return still >= STILL_LIMIT || noNearer >= NO_NEARER_LIMIT;
    }

    /** Ele chegou ou largou o alvo. */
    void reset() {
        target = null;
    }
}
