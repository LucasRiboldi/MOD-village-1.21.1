package com.villagecolony.fabric.brain;

import com.villagecolony.core.coordination.WorkClock;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleFactory;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleRegistry;
import net.minecraft.entity.ai.brain.EntityLookTarget;
import net.minecraft.entity.ai.brain.LookTarget;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.WalkTarget;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.GameRules;
import org.jetbrains.annotations.Nullable;

/**
 * A trava única da Regra 501 (ADR-084): no expediente, o aldeão da colônia não interage com outro aldeão — não olha, não
 * conversa, não namora e não anda até ele.
 *
 * <p><b>O interruptor</b> é a regra de jogo {@value #NAME}, ligada de fábrica e salva no mundo. Toda pergunta sobre
 * interação entre aldeões da colônia passa por {@link #isOn}: desligada, eles voltam a se relacionar a qualquer hora,
 * como no jogo.
 */
public final class WorkFocus {

    public static final String NAME = "villageColonyWorkFocus";

    public static final GameRules.Key<GameRules.BooleanRule> RULE = GameRuleRegistry.register(
            NAME, GameRules.Category.MOBS, GameRuleFactory.createBooleanRule(true));

    private WorkFocus() {
    }

    /** Carrega a classe na partida do mod: a regra de jogo tem de existir antes de o mundo abrir. */
    public static void register() {
    }

    /** Se a trava vale neste mundo. É o único lugar que lê o interruptor. */
    public static boolean isOn(ServerWorld world) {
        return world.getGameRules().getBoolean(RULE);
    }

    /**
     * Se estes dois têm de se ignorar agora: há expediente, a trava está ligada e um deles é adulto da colônia. O de
     * fora também não procura quem trabalha; entre si, os de fora e as crianças seguem o jogo (ADR-004).
     */
    public static boolean keepsApart(ServerWorld world, VillagerEntity one, VillagerEntity other) {
        return WorkClock.isWorkTime(world.getTimeOfDay()) && isOn(world) && (isOnDuty(one) || isOnDuty(other));
    }

    private static boolean isOnDuty(VillagerEntity villager) {
        return !villager.isBaby() && WorkHours.isOfColony(villager);
    }

    /**
     * Antes de o cérebro decidir, larga o que aponta para outro aldeão: olhar, conversa, namoro e caminhada. Roda a
     * cada tique, e por isso vale para qualquer origem — o jogo, este mod ou outro — sem um mixin por tarefa. O que
     * aponta para bloco, jogador ou animal fica.
     */
    public static void beforeBrain(VillagerEntity villager) {
        if (!(villager.getWorld() instanceof ServerWorld world)) {
            return;
        }

        var brain = villager.getBrain();

        if (brain.getOptionalRegisteredMemory(MemoryModuleType.BREED_TARGET).orElse(null) instanceof VillagerEntity other
                && keepsApart(world, villager, other)) {
            WorkHours.endCourtship(villager);
        }

        if (brain.getOptionalRegisteredMemory(MemoryModuleType.INTERACTION_TARGET).orElse(null) instanceof VillagerEntity other
                && keepsApart(world, villager, other)) {
            brain.forget(MemoryModuleType.INTERACTION_TARGET);
        }

        if (pointsAtSomeoneToIgnore(world, villager, brain.getOptionalRegisteredMemory(MemoryModuleType.LOOK_TARGET).orElse(null))) {
            brain.forget(MemoryModuleType.LOOK_TARGET);
        }

        if (pointsAtSomeoneToIgnore(world, villager,
                brain.getOptionalRegisteredMemory(MemoryModuleType.WALK_TARGET).map(WalkTarget::getLookTarget).orElse(null))) {
            brain.forget(MemoryModuleType.WALK_TARGET);
            villager.getNavigation().stop();
        }
    }

    private static boolean pointsAtSomeoneToIgnore(ServerWorld world, VillagerEntity villager, @Nullable LookTarget target) {
        return target instanceof EntityLookTarget look && look.getEntity() instanceof VillagerEntity other
                && keepsApart(world, villager, other);
    }
}
