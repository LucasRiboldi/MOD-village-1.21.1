package com.villagecolony.fabric.brain;

import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

/**
 * O caminho do trabalhador continua indo para onde ia — Regra 804. O jogo guarda como destino a última busca que deu caminho
 * ({@link EntityNavigation#findPathTo}), mesmo a que só perguntava se havia um: a busca de cama e de profissão do jogo, a de
 * curral, de árvore e de rua do mod. Quando um bloco muda perto do caminho (uma porta basta), ele refaz o caminho até esse
 * destino, e o trabalhador dava meia-volta. Um por aldeão, dentro da {@link GoToWorkTargetTask}.
 */
final class PathKeeper {

    /** O caminho em uso na última olhada; o jogo o troca por outro objeto quando o refaz. */
    private @Nullable Path known;

    void forget() {
        known = null;
    }

    /**
     * Se o caminho em uso foi refeito para mais longe do trabalho, refaz para onde ele ia.
     *
     * @param goal o destino do trabalho, o mesmo da última olhada
     */
    void keep(VillagerEntity villager, BlockPos goal, float speed, int arrival) {
        EntityNavigation navigation = villager.getNavigation();
        Path now = navigation.getCurrentPath();
        Path before = known;

        known = now;

        // Só o refeito no meio da caminhada: o que acabou, parou ou recomeçou é da tarefa do jogo que anda.
        if (now == null || before == null || now == before || before.isFinished() || villager.isTouchingWater()
                || WorkTargets.isLeadingAnimal(villager.getUuid())) {
            return;
        }

        BlockPos meant = before.getTarget();

        if (now.getTarget().getSquaredDistance(goal) <= meant.getSquaredDistance(goal)) {
            return;
        }

        Path back = navigation.findPathTo(meant, arrival);

        if (back != null) {
            navigation.startMovingAlong(back, speed);
            known = navigation.getCurrentPath();
        }
    }
}
