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
import com.villagecolony.fabric.integration.CraftingLookup;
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
 *
 * <p>O pedregulho de ardósia, que é o que a mina dá abaixo de y 0, mói igual e vai antes do comum; e o arenito que a obra
 * ainda pede conta como areia que falta (Regra 641).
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

    /** Quantas areias fazem um arenito. */
    static final int SAND_PER_SANDSTONE = 4;

    /** O pedregulho que o britador aceita, na ordem: o de ardósia serve a menos coisas (Regra 641). */
    private static final List<Item> COBBLES = List.of(Items.COBBLED_DEEPSLATE, Items.COBBLESTONE);

    private static final List<Item> SANDSTONES = List.of(
            Items.SANDSTONE, Items.SMOOTH_SANDSTONE, Items.CUT_SANDSTONE, Items.CHISELED_SANDSTONE);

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
     * pedreiro moía oito sem sair do lugar. A coleta de areia na natureza
     * fica para quando a pedra guardada não rende o que falta ({@link #covers}),
     * e aí os dois trabalham (Regra 713).
     */
    public static void askTheMason(ServerWorld world, Colony colony) {
        UUID colonyId = colony.id();
        // Regra 311: a areia que a obra aberta vai gastar é moída antes de ela pedir, e o pedido cobre a falta.
        int ahead = sandShortAhead(world, colony);

        if (!(ahead > 0 || LastShortage.stillMissing(colonyId, ResourceType.SAND) || buildWaitsForGlass(world, colony))
                || !hasMasonAndStone(world, colony)) {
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
     * o vidro e a areia nos baús. Vidro e vidro tingido gastam uma areia cada; 16 vidraças, 6 vidros; e cada arenito que
     * ainda falta, liso, cortado ou em peça, quatro areias (Regra 641).
     */
    static int sandShortAhead(ServerWorld world, Colony colony) {
        List<ColonyPos> chests = ColonyChests.nearestFirst(world, colony.id(), colony.center());
        int panes = ConstructionDemand.materialNeededBy(id -> id.path().endsWith("glass_pane"), colony);
        int glass = ConstructionDemand.materialNeededBy(id -> id.path().endsWith("glass"), colony)
                + (panes * PANE_GLASS + PANES - 1) / PANES;
        int sand = ConstructionDemand.materialNeededBy(id -> id.path().equals("sand"), colony)
                + Math.max(0, glass - ColonyChests.countIn(world, chests, Items.GLASS));
        int sandstone = ConstructionDemand.materialNeededBy(
                id -> id.path().contains("sandstone") && !id.path().contains("red_"), colony);

        if (sandstone > 0) {
            int stored = SANDSTONES.stream().mapToInt(item -> ColonyChests.countIn(world, chests, item)).sum();
            sand += SAND_PER_SANDSTONE * Math.max(0, sandstone - stored);
        }

        return sand - ColonyChests.countIn(world, chests, Items.SAND);
    }

    /**
     * Regra 644: se esta peça de estoque gasta o pedregulho que ainda vai virar areia para a obra aberta. A fornalha de
     * estoque gastou 824 pedregulhos no jogo da 0.4.304, com a obra parada por arenito.
     */
    static boolean needsTheCobbleOf(ServerWorld world, Colony colony, List<ColonyPos> chests, Item piece) {
        return CraftingLookup.billByStock(world, piece, item -> ColonyChests.countIn(world, chests, item))
                .filter(bill -> bill.ingredients().keySet().stream().anyMatch(COBBLES::contains))
                .isPresent() && BuildReserve.buildNeedOf(colony, piece) == 0 && sandShortAhead(world, colony) > 0;
    }

    /** A mesma espera, para o lote que gasta o pedregulho direto; a peça que a obra pede não espera (Regra 644). */
    static boolean isWaitingFor(ServerWorld world, Colony colony, Item raw, Item piece) {
        return COBBLES.contains(raw) && BuildReserve.buildNeedOf(colony, piece) == 0 && sandShortAhead(world, colony) > 0;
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
     * Se o britador dá conta da areia: há pedreiro na colônia, e a pedra acima da
     * reserva da obra rende toda a areia que ainda falta a ela (Regra 713). Enquanto
     * der, ninguém sai atrás de areia na natureza (trava EMPTY_SWEEP do ciclo) e o
     * fundidor sem areia vai ajudar outro ofício ({@link SmelterGathers}).
     */
    public static boolean covers(ServerWorld world, Colony colony) {
        return hasMasonAndStone(world, colony) && sandFromStone(world, colony) >= sandShortAhead(world, colony);
    }

    /** A areia que o cascalho, a terra de sobra e o pedregulho guardados ainda rendem no britador. */
    private static int sandFromStone(ServerWorld world, Colony colony) {
        List<ColonyPos> chests = ColonyChests.nearestFirst(world, colony.id(), colony.center());
        int gravel = ColonyChests.countIn(world, chests, Items.GRAVEL);

        for (Item cobble : COBBLES) {
            gravel += spareCobble(world, colony, chests, cobble) / RATIO;
        }

        return gravel / RATIO + Math.max(0, spareDirt(world, colony, chests)) / RATIO;
    }

    private static boolean hasMasonAndStone(ServerWorld world, Colony colony) {
        return WorkAssignment.countCapableOf(
                        colony.id(), TaskType.CRAFT_STONE_MATERIAL.required(), VillageColonyMod.WORKERS) > 0
                && canCrush(world, colony);
    }

    /** Se a colônia tem cascalho ou pedregulho acima da reserva da obra para moer. */
    static boolean canCrush(ServerWorld world, Colony colony) {
        List<ColonyPos> chests = ColonyChests.nearestFirst(world, colony.id(), colony.center());

        return ColonyChests.countIn(world, chests, Items.GRAVEL) >= RATIO || spareDirt(world, colony, chests) >= RATIO
                || spareCobble(world, colony, chests).isPresent();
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

        return spareCobble(world, colony, chests).flatMap(cobble -> turn(world, chests, cobble, Items.GRAVEL, into));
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

    /** O pedregulho com sobra acima do que a obra aberta ainda vai pôr (Regra 641). */
    private static Optional<Item> spareCobble(ServerWorld world, Colony colony, List<ColonyPos> chests) {
        return COBBLES.stream()
                .filter(cobble -> spareCobble(world, colony, chests, cobble) >= RATIO)
                .findFirst();
    }

    private static int spareCobble(ServerWorld world, Colony colony, List<ColonyPos> chests, Item cobble) {
        return Math.max(0, ColonyChests.countIn(world, chests, cobble) - BuildReserve.buildNeedOf(colony, cobble));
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
