package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.coordination.LastShortage;
import com.villagecolony.core.coordination.WorkAssignment;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.fabric.integration.ColonyChests;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * O britador do pedreiro — P2c, autossuficiência, 2026-10-11 (escolha do autor).
 *
 * <p>Quando a areia falta, ou antes, quando a obra aberta vai gastar mais do que os baús têm (Regra 311), o pedreiro mói
 * pedregulho em cascalho e cascalho em areia, dois para um em cada passo (a
 * proporção do britador do MineColonies). É uma rota de produção que a vila
 * sustenta em qualquer bioma: a mina traz o pedregulho. Ele não mói o
 * pedregulho que a obra aberta ainda vai pôr ({@link BuildReserve}).
 *
 * <p>Antes do pedregulho, a terra que sobra vira areia, também dois para um (Regra 400): o Zelador corta terra ao
 * nivelar, e {@value #DIRT_RESERVE} terras ficam sempre nos baús para ele aterrar.
 */
public final class Crusher {

    /** Quantos de um degrau fazem um do seguinte. */
    static final int RATIO = 2;

    /** A terra que fica nos baús para o Zelador aterrar: só a de cima disso vira areia (Regra 400). */
    static final int DIRT_RESERVE = 64;

    /** Quanta areia um pedido ao pedreiro pede. */
    static final int ORDER = 8;

    /** O maior pedido de areia de uma vez, o de antes da obra pedir (Regra 311). */
    static final int MAX_ORDER = 64;

    /** A receita da vidraça: 6 vidros fazem 16. */
    private static final int PANE_GLASS = 6;

    private static final int PANES = 16;

    private Crusher() {
    }

    /**
     * Abre o pedido de areia ao pedreiro: falta areia (medida, ou a obra parada
     * esperando vidro), há pedreiro e há pedra para moer.
     *
     * <p><b>O britador vem primeiro</b> — regra do autor, 2026-10-11: no
     * playtest da 0.3.26 o fundidor andava cem blocos por seis areias enquanto o
     * pedreiro moía oito sem sair do lugar. A coleta de areia na natureza só
     * fica para quando não há pedra a moer ({@link #covers}).
     */
    public static void askTheMason(ServerWorld world, Colony colony) {
        UUID colonyId = colony.id();
        // Regra 311: a areia que a obra aberta vai gastar é moída antes de ela pedir, e o pedido cobre a falta.
        int ahead = sandShortAhead(world, colony);

        if (!(ahead > 0 || LastShortage.stillMissing(colonyId, ResourceType.SAND) || buildWaitsForGlass(world, colony))
                || !covers(world, colony)) {
            return;
        }

        for (Task task : VillageColonyMod.TASKS.ofColony(colonyId)) {
            if (task.type() == TaskType.CRAFT_STONE_MATERIAL && task.isOpen()
                    && task.targetResource() == ResourceType.SAND) {
                return;
            }
        }

        int amount = Math.min(MAX_ORDER, Math.max(ORDER, ahead));

        VillageColonyMod.TASKS.create(
                colonyId, TaskType.CRAFT_STONE_MATERIAL, TaskPriority.CONSTRUCTION_MATERIAL, ResourceType.SAND, amount);

        VillageColonyMod.LOGGER.info(
                "Colony {} is short of {} sand for the open build — the mason makes {} out of dirt or stone, {} to 1 a step",
                colonyId, Math.max(0, ahead), amount, RATIO);
    }

    /**
     * A areia que falta guardada para a obra aberta (Regra 311): a peça de areia e o vidro que ela ainda vai pôr, menos
     * o vidro e a areia nos baús. Vidro e vidro tingido gastam uma areia cada; 16 vidraças, 6 vidros.
     */
    static int sandShortAhead(ServerWorld world, Colony colony) {
        List<ColonyPos> chests = ColonyChests.nearestFirst(world, colony.id(), colony.center());
        int panes = ConstructionDemand.materialNeededBy(id -> id.path().endsWith("glass_pane"), colony);
        int glass = ConstructionDemand.materialNeededBy(id -> id.path().endsWith("glass"), colony)
                + (panes * PANE_GLASS + PANES - 1) / PANES;
        int sand = ConstructionDemand.materialNeededBy(id -> id.path().equals("sand"), colony)
                + Math.max(0, glass - ColonyChests.countIn(world, chests, Items.GLASS));

        return sand - ColonyChests.countIn(world, chests, Items.SAND);
    }

    /** A obra aberta espera vidro (bloco ou vidraça) e não há areia em baú nenhum da colônia. */
    static boolean buildWaitsForGlass(ServerWorld world, Colony colony) {
        boolean wantsGlass = VillageColonyMod.CONSTRUCTIONS.openOf(colony.id())
                .map(project -> project.remainingMaterials().keySet().stream()
                        .anyMatch(id -> id.path().contains("glass")))
                .orElse(false);

        return wantsGlass && ColonyChests.countIn(world,
                ColonyChests.nearestFirst(world, colony.id(), colony.center()), Items.SAND) == 0;
    }

    /**
     * Se o britador dá conta da areia: há pedreiro na colônia e pedra acima da
     * reserva da obra para moer. Enquanto der, ninguém sai atrás de areia na
     * natureza (trava EMPTY_SWEEP do ciclo) e o fundidor sem areia vai ajudar
     * outro ofício ({@link SmelterGathers}).
     */
    public static boolean covers(ServerWorld world, Colony colony) {
        return WorkAssignment.countCapableOf(
                        colony.id(), TaskType.CRAFT_STONE_MATERIAL.required(), VillageColonyMod.WORKERS) > 0
                && canCrush(world, colony);
    }

    /** Se a colônia tem cascalho ou pedregulho acima da reserva da obra para moer. */
    static boolean canCrush(ServerWorld world, Colony colony) {
        List<ColonyPos> chests = ColonyChests.nearestFirst(world, colony.id(), colony.center());

        return ColonyChests.countIn(world, chests, Items.GRAVEL) >= RATIO || spareDirt(world, colony, chests) >= RATIO
                || spareCobblestone(world, colony, chests) >= RATIO;
    }

    /**
     * Um passo do britador: dois cascalhos viram uma areia; sem cascalho, duas terras de sobra viram uma areia (Regra
     * 400); sem elas, dois pedregulhos viram um cascalho.
     *
     * @return o que saiu, ou vazio quando não havia o que moer
     */
    static Optional<Item> crushOne(ServerWorld world, Colony colony, ColonyPos into) {
        List<ColonyPos> chests = ColonyChests.nearestFirst(world, colony.id(), colony.center());

        if (ColonyChests.countIn(world, chests, Items.GRAVEL) >= RATIO) {
            return turn(world, chests, Items.GRAVEL, Items.SAND, into);
        }

        if (spareDirt(world, colony, chests) >= RATIO) {
            return turn(world, chests, Items.DIRT, Items.SAND, into);
        }

        if (spareCobblestone(world, colony, chests) >= RATIO) {
            return turn(world, chests, Items.COBBLESTONE, Items.GRAVEL, into);
        }

        return Optional.empty();
    }

    /**
     * Um passo do pedreiro no pedido de areia ({@link CraftingWork#craftOne}).
     *
     * @return false quando o pedido acabou
     */
    static boolean step(ServerWorld world, CraftingWork.Job job, UUID workerId, ColonyPos own) {
        Optional<Colony> colony = VillageColonyMod.COLONIES.find(job.task.colonyId());
        Optional<Item> made = colony.flatMap(found -> crushOne(world, found, own));

        if (made.isEmpty()) {
            CraftingWork.finish(job, workerId, "no stone above what the open build needs is left to crush");

            return false;
        }

        if (made.get() == Items.SAND && ++job.crafted >= job.task.amount()) {
            CraftingWork.finish(job, workerId, "crushed the sand it was asked");

            return false;
        }

        return true;
    }

    /** A terra acima da reserva do Zelador e do que a obra aberta ainda vai pôr (Regra 400). */
    private static int spareDirt(ServerWorld world, Colony colony, List<ColonyPos> chests) {
        return ColonyChests.countIn(world, chests, Items.DIRT) - DIRT_RESERVE - BuildReserve.buildNeedOf(colony, Items.DIRT);
    }

    private static int spareCobblestone(ServerWorld world, Colony colony, List<ColonyPos> chests) {
        return ColonyChests.countIn(world, chests, Items.COBBLESTONE) - BuildReserve.buildNeedOf(colony, Items.COBBLESTONE);
    }

    private static Optional<Item> turn(
            ServerWorld world, List<ColonyPos> chests, Item from, Item to, ColonyPos into) {

        int taken = ColonyChests.withdraw(world, chests, from, RATIO);

        if (taken < RATIO) {
            ColonyChests.deposit(world, List.of(into), from, taken);

            return Optional.empty();
        }

        if (ColonyChests.deposit(world, List.of(into), to, 1) > 0) {
            // Sem lugar para o que saiu: a pedra volta, e nada se perde.
            ColonyChests.deposit(world, chests, from, RATIO);

            return Optional.empty();
        }

        return Optional.of(to);
    }
}
