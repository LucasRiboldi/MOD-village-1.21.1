package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.coordination.WorkAssignment;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.worker.model.Profession;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.service.ProfessionRegistry;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.BiomeConstructionSupply;
import net.minecraft.item.Item;
import net.minecraft.server.world.ServerWorld;

import java.util.Optional;
import java.util.UUID;

/**
 * A quarta busca vazia põe o material no baú da profissão que buscou —
 * regra das buscas (2026-10-03), quatro tentativas desde a ADR-036 item 6.
 *
 * <p>Achar no alcance da vila continua sendo trabalho da profissão. Quatro
 * varreduras completas e vazias seguidas querem dizer que o alcance não tem:
 * o material aparece no baú de quem buscou, ou no primeiro baú da vila com
 * espaço, e a linha {@code VC_SUPPLY_ERROR} fica no log. Quem consome tira de
 * qualquer baú da colônia ({@code ColonyChests.nearestFirst}).
 */
final class LocateFallback {

    /** Varreduras vazias seguidas antes de o material aparecer — 4 desde a ADR-036 item 6. */
    static final int ATTEMPTS = BiomeConstructionSupply.ATTEMPTS_BEFORE_STOCKING;

    /**
     * A argila aparece na terceira busca vazia, em todo bioma — Regra 116 (autor, 2026-10-27: na
     * planície sem argila o fundidor passou a sessão parado na fornalha esperando por ela).
     */
    static final int CLAY_ATTEMPTS = 3;

    /** Quantas buscas vazias este recurso espera antes de aparecer. */
    static int attemptsFor(ResourceType resource) {
        return resource == ResourceType.CLAY || resource == ResourceType.CLAY_BALL ? CLAY_ATTEMPTS : ATTEMPTS;
    }

    private LocateFallback() {
    }

    /**
     * Uma varredura completa não achou o recurso da tarefa.
     *
     * @param empty quantas seguidas não acharam, contando esta
     * @return se o material foi posto no baú
     */
    static boolean afterEmptySearch(ServerWorld world, Task task, int empty) {
        if (empty < attemptsFor(task.targetResource())) {
            return false;
        }

        // A lã só vem da ovelha: o rebanho cresce (EmptyFlock) e o pedido espera (Regra 769).
        if (task.type() == TaskType.COLLECT_WOOL) {
            return false;
        }

        // A reserva de areia (StandingWork) é estoque, não obra: a areia só aparece
        // do nada quando a obra aberta espera vidro (regra do autor, 2026-10-11).
        if (task.targetResource() == ResourceType.SAND && !openBuildWantsGlass(task.colonyId())) {
            return false;
        }

        // A areia tem rota de produção — o britador do pedreiro (P2c). Enquanto
        // houver pedreiro e pedra para moer, ela não aparece do nada.
        if (task.targetResource() == ResourceType.SAND
                && WorkAssignment.countCapableOf(task.colonyId(),
                        TaskType.CRAFT_STONE_MATERIAL.required(), VillageColonyMod.WORKERS) > 0
                && VillageColonyMod.COLONIES.find(task.colonyId())
                        .map(colony -> Crusher.canCrush(world, colony)).orElse(false)) {
            return false;
        }

        Optional<Item> item = MinecraftTypeAdapter.toItem(task.targetResource());

        if (item.isEmpty()) {
            return false;
        }

        int amount = Math.clamp(task.amount(), 1, item.get().getMaxCount());
        ProfessionType gatherer = gathererOf(task);
        boolean stocked = VillageColonyMod.COLONIES.find(task.colonyId())
                .map(colony -> BiomeConstructionSupply.stockAfterEmptySearches(
                        world, colony.id(), colony.center(), item.get(), amount, gatherer))
                .orElse(false);

        if (stocked) {
            // A contagem recomeça, e a ausência fica registrada (KnownAbsent, 2026-10-20): o
            // próximo lote vai direto ao baú de quem usa, sem mais quatro buscas inúteis.
            EmptySweeps.found(task.colonyId(), task.targetResource());
            KnownAbsent.register(task.colonyId(), task.targetResource(), world.getTime());
        }

        return stocked;
    }

    /** Se a obra aberta desta colônia ainda pede vidro (bloco ou vidraça). */
    static boolean openBuildWantsGlass(UUID colonyId) {
        return VillageColonyMod.CONSTRUCTIONS.openOf(colonyId)
                .map(project -> project.remainingMaterials().keySet().stream()
                        .anyMatch(id -> id.path().contains("glass")))
                .orElse(false);
    }

    /**
     * Quem buscou e não achou: a profissão da tarefa — fundidor para areia e
     * argila, fazendeiro para terra. O material aparece no baú
     * dela (ADR-036 item 6); quem consome tira de qualquer baú da colônia.
     */
    static ProfessionType gathererOf(Task task) {
        return ProfessionRegistry.withCapability(task.type().required()).stream()
                .map(Profession::type)
                .findFirst()
                .orElse(ProfessionType.BUILDER);
    }
}
