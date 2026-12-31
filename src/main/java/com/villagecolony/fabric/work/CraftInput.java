package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.coordination.ColonyCycle;
import com.villagecolony.core.coordination.CraftFamily;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskState;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceGroup;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.ColonySupply;
import com.villagecolony.fabric.integration.CraftingLookup;
import net.minecraft.item.Item;
import net.minecraft.server.world.ServerWorld;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Se os baús têm o material do pedido de oficina (Regra 484). Sem ele o pedido fica na fila, não passa pela mão do
 * artesão e não segura o de trás; volta sozinho quando o material chega.
 */
final class CraftInput {

    static {
        ServerMemory.register(CraftInput.class, CraftInput::clearAll);
    }

    /** Por quanto tempo o "tem" vale sem reler os baús. */
    static final int READY_FOR = 20;

    /** E o "não tem": cinco segundos depois de o material chegar, o pedido volta. */
    static final int MISSING_FOR = 100;

    private record Key(UUID colonyId, ResourceType target) {
    }

    private record Answer(long at, boolean ready) {

        boolean holds(long now) {
            long elapsed = now - at;

            return elapsed >= 0 && elapsed < (ready ? READY_FOR : MISSING_FOR);
        }
    }

    private static final Map<Key, Answer> ASKED = new HashMap<>();

    private CraftInput() {
    }

    /** Se a oficina consegue fazer este pedido agora. O pedido nominal, a areia e o cru da fornalha passam. */
    static boolean ready(ServerWorld world, Task task) {
        if (!CraftFamily.isCrafting(task.type()) || ColonyCycle.isWorkPieceRequest(task)) {
            return true;
        }

        Key key = new Key(task.colonyId(), task.targetResource());
        Answer known = ASKED.get(key);

        if (known != null && known.holds(world.getTime())) {
            return ActionJournal.craftReadiness(task, known.ready());
        }

        boolean ready = read(world, task);

        if (ASKED.size() > 512) {
            ASKED.clear();
        }

        ASKED.put(key, new Answer(world.getTime(), ready));

        return ActionJournal.craftReadiness(task, ready);
    }

    private static boolean read(ServerWorld world, Task task) {
        Optional<Colony> colony = VillageColonyMod.COLONIES.find(task.colonyId());
        Optional<Item> item = MinecraftTypeAdapter.toItem(task.targetResource());

        if (colony.isEmpty() || item.isEmpty()) {
            return true;
        }

        List<ColonyPos> chests = ColonyChests.nearestFirst(world, task.colonyId(), colony.get().center());
        ResourceGroup group = task.targetResource().group();

        if (group == ResourceGroup.PLANKS) {
            return BuildReserve.mayMakePlanks(world, colony.get(), chests); // Regra 666
        }

        if (group == ResourceGroup.STRIPPED) {
            return ColonyChests.countGroup(world, chests, ResourceGroup.WOOD) > 0;
        }

        return ColonySupply.canCraft(world, task.colonyId(), chests, item.get())
                && BuildReserve.takenFromTheBuild(world, colony.get(), chests, item.get()).isEmpty();
    }

    /**
     * Os ingredientes que os pedidos de oficina sem material desta colônia esperam. A ordem de estoque não os gasta: no
     * jogo de 15-12 o ferro virou alçapão enquanto o alto-forno pedido esperava cinco lingotes.
     */
    static Set<Item> awaited(ServerWorld world, UUID colonyId) {
        Set<Item> awaited = new HashSet<>();

        for (Task task : VillageColonyMod.TASKS.ofColony(colonyId)) {
            if (task.state() == TaskState.AVAILABLE && CraftFamily.isCrafting(task.type()) && !ready(world, task)) {
                MinecraftTypeAdapter.toItem(task.targetResource())
                        .flatMap(item -> CraftingLookup.billFor(world, item, any -> true))
                        .ifPresent(bill -> awaited.addAll(bill.ingredients().keySet()));
            }
        }

        return awaited;
    }

    static void clearAll() {
        ASKED.clear();
    }
}
