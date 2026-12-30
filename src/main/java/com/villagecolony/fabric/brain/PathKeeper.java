package com.villagecolony.fabric.brain;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.coordination.WorkClock;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.WalkTarget;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * O caminho do morador da colônia continua indo para onde ia, de dia e de noite — Regra 804, ADR-113. O jogo guarda como
 * destino a última busca que deu caminho ({@link EntityNavigation#findPathTo}), mesmo a que só perguntava se havia um: a de
 * cama e a de ofício. Quando um bloco muda perto do caminho (uma porta basta), ele refaz o caminho até esse destino, e o
 * morador dava meia-volta. As perguntas do próprio mod não chegam aqui: vão por {@link PathQuestion}.
 *
 * <p>Chamado a cada tique da tarefa do jogo que anda até o {@code WALK_TARGET}, pelo {@code MoveToTargetTaskMixin}.
 */
public final class PathKeeper {

    /** A quantos blocos da cama o caminho da noite termina. */
    private static final int AT_HOME = 2;

    private PathKeeper() {
    }

    /**
     * Se o caminho em uso foi refeito para mais longe do {@code WALK_TARGET}, refaz para onde ele ia.
     *
     * @param before o caminho em uso no tique anterior; o jogo o troca por outro objeto quando o refaz
     */
    public static void keep(MobEntity mob, @Nullable Path before) {
        EntityNavigation navigation = mob.getNavigation();
        Path now = navigation.getCurrentPath();

        // Só o refeito no meio da caminhada: o que acabou, parou ou recomeçou é da tarefa do jogo que anda.
        if (now == null || before == null || now == before || before.isFinished()
                || !(mob instanceof VillagerEntity villager) || !isOnHisOwn(villager)) {
            return;
        }

        Optional<WalkTarget> walk = villager.getBrain().getOptionalRegisteredMemory(MemoryModuleType.WALK_TARGET);

        if (walk.isEmpty() || isTheWayHome(villager, now)) {
            return;
        }

        BlockPos goal = walk.get().getLookTarget().getBlockPos();
        BlockPos meant = before.getTarget();

        if (now.getTarget().getSquaredDistance(goal) <= meant.getSquaredDistance(goal)) {
            return;
        }

        Path back = navigation.findPathTo(meant, walk.get().getCompletionRange());

        if (back != null) {
            navigation.startMovingAlong(back, walk.get().getSpeed());
        }
    }

    /** Morador da colônia, fora da água, sem animal na corda e sem ninguém mandando no andar dele. */
    private static boolean isOnHisOwn(VillagerEntity villager) {
        return VillageColonyMod.WORKERS.find(villager.getUuid()).isPresent() && !villager.isTouchingWater()
                && !WorkTargets.isLeadingAnimal(villager.getUuid()) && !WalkOverride.isHeld(villager.getUuid());
    }

    /** À noite o mod põe o morador no caminho longo da cama dele (Regra 513), e esse fica. */
    private static boolean isTheWayHome(VillagerEntity villager, Path now) {
        return WorkClock.isRestTime(villager.getWorld().getTimeOfDay())
                && villager.getBrain().getOptionalRegisteredMemory(MemoryModuleType.HOME)
                        .filter(home -> home.pos().isWithinDistance(now.getTarget(), AT_HOME)).isPresent();
    }
}
