package com.villagecolony.fabric.work;

import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.world.TickCost;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * O pulo e o nado do golem de ferro — Regra 500. As técnicas são as do aldeão:
 *
 * <ul>
 *   <li><b>Pulo:</b> o caminho dele aceita o degrau de 2 blocos ({@code ColonyPathing.stepFor}) e o pulo é o maior
 *   quando ele bate no obstáculo ({@link VillagerMoves}). A cerca continua fechada: quem tira o golem da vila do curral
 *   é o {@link PenGolems}, e o do jogador fica onde foi preso.</li>
 *   <li><b>Água:</b> no jogo ele afunda e anda no fundo. Aqui ele sobe à tona, como todo aldeão, e o
 *   {@link WaterRescue} o leva à margem e depois põe o gelo embaixo dele.</li>
 * </ul>
 *
 * <p>Os objetivos dele (guarda, passeio e combate) são os do jogo, sem nenhum a mais.
 */
public final class GolemMoves {

    /** A chance por tique de bater os braços para subir, a mesma do nado do jogo ({@code SwimGoal}). */
    private static final float SWIM_CHANCE = 0.8F;

    /** Os golens carregados: olhar todos os bichos do mundo a cada tique custaria caro. */
    private static final Set<IronGolemEntity> LOADED = new HashSet<>();

    static {
        ServerMemory.register(GolemMoves.class, LOADED::clear);
    }

    private GolemMoves() {
    }

    public static void register() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof IronGolemEntity golem) {
                golem.getNavigation().setCanSwim(true);
                LOADED.add(golem);
            }
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (entity instanceof IronGolemEntity golem && LOADED.remove(golem)) {
                WaterRescue.forget(golem.getUuid());
            }
        });
        TickCost.onWorldTick(GolemMoves.class, GolemMoves::tick);
    }

    private static void tick(ServerWorld world) {
        for (IronGolemEntity golem : List.copyOf(LOADED)) {
            if (golem.getWorld() != world || !golem.isAlive() || golem.isAiDisabled()) {
                continue;
            }

            VillagerMoves.setJump(golem, golem.horizontalCollision);

            if (golem.getFluidHeight(FluidTags.WATER) > golem.getSwimHeight()
                    && golem.getRandom().nextFloat() < SWIM_CHANCE) {
                golem.getJumpControl().setActive();
            }

            WaterRescue.watch(world, golem);
            GolemGuard.watch(world, golem); // Regra 831
        }
    }
}
