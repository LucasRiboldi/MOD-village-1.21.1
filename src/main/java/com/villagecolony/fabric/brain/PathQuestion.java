package com.villagecolony.fabric.brain;

import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.ai.pathing.MobNavigation;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * "Há caminho até lá?", sem mexer em quem anda — Regra 808, ADR-113. A navegação do bicho guarda como destino a última busca
 * que deu caminho e volta a ele quando um bloco muda; e, com um caminho em curso, devolve esse mesmo caminho. Por isso toda
 * pergunta do mod passa por aqui, numa navegação de sondagem com as portas e a água do aldeão. Só quem vai andar pelo caminho
 * achado busca na navegação do próprio bicho.
 */
public final class PathQuestion {

    private PathQuestion() {
    }

    /** O caminho que o jogo faria até {@code target}, parando a até {@code distance} blocos; nulo sem nenhum. */
    public static @Nullable Path to(MobEntity mob, BlockPos target, int distance) {
        return probe(mob).findPathTo(target, distance);
    }

    /** O mesmo para o mais perto destes lugares. */
    public static @Nullable Path to(MobEntity mob, Set<BlockPos> targets, int distance) {
        return probe(mob).findPathTo(targets, distance);
    }

    /** Se o caminho do jogo chega a {@code target}. */
    public static boolean reaches(MobEntity mob, BlockPos target, int distance) {
        Path path = to(mob, target, distance);

        return path != null && path.reachesTarget();
    }

    /** Uma navegação só para perguntar, para quem faz várias perguntas seguidas ou muda o alcance da busca. */
    public static EntityNavigation probe(MobEntity mob) {
        MobNavigation navigation = new MobNavigation(mob, mob.getWorld());

        navigation.setCanPathThroughDoors(mob instanceof VillagerEntity);
        navigation.setCanSwim(true);

        return navigation;
    }
}
