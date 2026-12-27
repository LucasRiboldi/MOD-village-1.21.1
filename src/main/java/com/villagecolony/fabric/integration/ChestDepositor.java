package com.villagecolony.fabric.integration;

import com.villagecolony.core.storage.model.ChestSlotCap;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.storage.service.StorageRegistry;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceGroup;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.block.Block;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.WorldChunk;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Põe no baú o que o trabalhador produziu.
 *
 * <p>O par que faltava de {@link ChestInventoryReader}, que só lê. A
 * madeira derrubada vai direto para cá, sem passar por item no chão —
 * decisão do autor em 2026-08-08, porque item no chão despawna, cai
 * n'água e é roubado por mob, e a contagem da colônia passaria a mentir
 * sem avisar.
 *
 * <p>Nunca força carregamento de chunk, pela mesma razão de
 * {@link ChestInventoryReader#read}: chamar de dentro do ciclo do
 * servidor trava a thread.
 */
public final class ChestDepositor {

    private ChestDepositor() {
    }

    /**
     * Guarda o que couber, e devolve o que não coube.
     *
     * <p>Baú cheio não é erro nem perda: o que sobra volta como número, e
     * quem chamou decide o que fazer. Hoje a colônia registra em log e
     * para a tarefa — o jogador precisa esvaziar o baú, e precisa poder
     * descobrir isso.
     *
     * @return quantos itens não couberam
     */
    public static int deposit(ServerWorld world, ColonyPos chest, Item item, int amount) {
        return deposit(world, chest, item, amount, false);
    }

    /**
     * O mesmo, e {@code uncapped} tira o teto de compartimentos por item ({@link ChestSlotCap}): o baú
     * público da vila enche por inteiro — Regra 143 (autor 2026-10-28).
     */
    public static int deposit(ServerWorld world, ColonyPos chest, Item item, int amount, boolean uncapped) {
        if (amount <= 0) {
            return 0;
        }

        ChestInventories.Handle handle = ChestInventories.at(world, chest).orElse(null);
        if (handle == null || !handle.accepts(item.getDefaultStack())) return amount;

        Inventory inventory = handle.inventory();
        int remaining = fill(inventory, item, amount, handle.named() || handle.foodOnly() || uncapped);

        inventory.markDirty();
        ChestCounts.forget();
        // O balanço do dia (Regra 344): o que entrou e o que não coube.
        ItemFlow.in(item, amount - remaining);
        ItemFlow.refused(item, remaining);

        return remaining;
    }

    /**
     * Guarda toda a colheita, ou deixa os baús intactos para que a planta possa esperar.
     * A comida vai primeiro ao barril (Regra 628); o excedente do baú de ofício, para os baús públicos (Regra 143). O que
     * está no teto da vila fica no chão (Regra 432).
     */
    public static boolean depositHarvest(ServerWorld world, ColonyPos ownChest, UUID colonyId,
            BlockPos crop, List<ItemStack> drops) {
        List<ItemStack> kept = drops.stream()
                .filter(drop -> !drop.isEmpty() && !ItemCeiling.stops(colonyId, drop.getItem())).toList();
        List<ItemStack> remaining = kept.stream().map(ItemStack::copy).toList();

        Map<Inventory, SimpleInventory> staged = new LinkedHashMap<>();
        for (ColonyPos barrel : VillageChests.barrels(world, colonyId)) {
            ChestInventories.at(world, barrel).ifPresent(handle -> stageHarvest(handle, true, remaining, staged));
        }
        ChestInventories.at(world, ownChest)
                .ifPresent(handle -> stageHarvest(handle, handle.named(), remaining, staged));
        if (hasItems(remaining)) {
            Set<ColonyPos> publicChests = new LinkedHashSet<>(PublicChests.of(world, colonyId, crop));
            Set<ColonyPos> seen = new HashSet<>();
            for (ColonyPos chest : publicChests) {
                ChestInventories.at(world, chest)
                        .filter(handle -> publicChests.containsAll(handle.members()) && seen.add(handle.key()))
                        .ifPresent(handle -> stageHarvest(handle, true, remaining, staged));
                if (!hasItems(remaining)) {
                    break;
                }
            }
        }
        if (hasItems(remaining)) {
            return false;
        }

        staged.forEach((inventory, updated) -> {
            for (int slot = 0; slot < inventory.size(); slot++) {
                ItemStack stack = updated.getStack(slot);
                if (!ItemStack.areEqual(inventory.getStack(slot), stack)) {
                    inventory.setStack(slot, stack);
                }
            }
            inventory.markDirty();
            ChestCounts.forget();
        });
        for (ItemStack drop : drops) {
            if (kept.contains(drop)) {
                ItemFlow.in(drop.getItem(), drop.getCount()); // Regra 344: só o que entrou de fato
            } else if (!drop.isEmpty()) {
                Block.dropStack(world, crop, drop.copy());
            }
        }
        return true;
    }

    private static boolean hasItems(List<ItemStack> stacks) {
        return stacks.stream().anyMatch(stack -> !stack.isEmpty());
    }

    private static void stageHarvest(ChestInventories.Handle handle, boolean uncapped,
            List<ItemStack> remaining, Map<Inventory, SimpleInventory> staged) {
        Inventory inventory = handle.inventory();
        SimpleInventory copy = new SimpleInventory(inventory.size());
        for (int slot = 0; slot < inventory.size(); slot++) {
            copy.setStack(slot, inventory.getStack(slot).copy());
        }
        boolean changed = false;
        for (ItemStack stack : remaining) {
            if (!stack.isEmpty() && handle.accepts(stack)) {
                int left = fill(copy, stack.getItem(), stack.getCount(), uncapped);
                changed |= left != stack.getCount();
                stack.setCount(left);
            }
        }
        if (changed) {
            staged.put(inventory, copy);
        }
    }

    private static int fill(Inventory inventory, Item item, int amount, boolean uncapped) {
        int remaining = fillExistingStacks(inventory, item, amount);
        return fillEmptySlots(inventory, item, remaining,
                ChestSlotCap.slotsOpenFor(emptySlots(inventory), slotsHolding(inventory, item), uncapped));
    }

    /**
     * Guarda a pilha como ela é — com encantamento, nome e desgaste —
     * 2026-10-02. O {@link #deposit} guarda "o tipo", e a ferramenta devolvida
     * ao baú perdia o encantamento.
     *
     * @return se coube
     */
    public static boolean depositExact(ServerWorld world, ColonyPos chest, ItemStack stack) {
        ChestInventories.Handle handle = ChestInventories.at(world, chest).orElse(null);

        if (handle == null || !handle.accepts(stack)) {
            return false;
        }

        Inventory inventory = handle.inventory();

        if (ChestSlotCap.slotsOpenFor(emptySlots(inventory),
                slotsHolding(inventory, stack.getItem()), handle.named()) <= 0) {
            return false;
        }

        for (int slot = 0; slot < inventory.size(); slot++) {
            if (inventory.getStack(slot).isEmpty()) {
                inventory.setStack(slot, stack.copy());
                inventory.markDirty();
                ChestCounts.forget();
                ItemFlow.in(stack.getItem(), stack.getCount()); // o balanço do dia (Regra 344)

                return true;
            }
        }

        return false;
    }

    /**
     * Quanto deste item ainda cabe no baú.
     *
     * <p>Existe para poder perguntar <b>antes</b> de derrubar. A madeira
     * é removida do mundo sem drop, então tronco derrubado que não cabe
     * no baú é tronco destruído — a árvore sumiria e a colônia não
     * ficaria com nada. Perguntar primeiro é o que cumpre "recolher
     * todos os recursos da árvore".
     *
     * <p>Devolve zero quando o baú não pode ser lido: chunk descarregado
     * ou baú que o jogador quebrou. Zero faz o chamador não derrubar, que
     * é a resposta segura.
     */
    public static int freeSpaceFor(ServerWorld world, ColonyPos chest, Item item) {
        ChestInventories.Handle handle = ChestInventories.at(world, chest).orElse(null);
        if (handle == null || !handle.accepts(item.getDefaultStack())) return 0;

        Inventory inventory = handle.inventory();
        int room = 0;

        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);

            if (stack.isOf(item)) {
                room += stack.getMaxCount() - stack.getCount();
            }
        }

        int open = ChestSlotCap.slotsOpenFor(emptySlots(inventory), slotsHolding(inventory, item),
                handle.named() || handle.foodOnly());

        return room + open * item.getDefaultStack().getMaxCount();
    }

    /**
     * Quão cheio este baú está, de 0 a 100 — 2026-09-19.
     *
     * <p><b>Conta vaga ocupada, e não item guardado</b>, porque é a vaga
     * que acaba: um baú com vinte e sete pilhas de uma unidade está
     * cheio para todo efeito, e foi assim que o baú do mineiro chegou a
     * jogar 660 itens no chão numa sessão. Medir por item diria que ele
     * estava quase vazio.
     *
     * <p>Devolve 0 quando o baú não existe ou o pedaço de mundo está
     * descarregado: sem leitura não se declara aperto, e o caminho comum
     * segue como sempre.
     */
    public static int howFull(ServerWorld world, ColonyPos chest) {
        Inventory inventory = ChestInventories.at(world, chest)
                .map(ChestInventories.Handle::inventory)
                .orElse(null);
        if (inventory == null) return 0;

        if (inventory.size() <= 0) {
            return 0;
        }

        int used = 0;

        for (int slot = 0; slot < inventory.size(); slot++) {
            if (!inventory.getStack(slot).isEmpty()) {
                used++;
            }
        }

        return used * 100 / inventory.size();
    }

    /**
     * Quanto ainda cabe de um grupo de recursos, num baú só.
     *
     * <p>Difere de {@link #freeSpaceFor} por não perguntar por um item:
     * a meta de madeira é do grupo, e um baú com meia pilha de bétula
     * tem espaço para madeira mesmo que o próximo tronco seja de
     * carvalho. Perguntar por um item só faria a colônia enxergar menos
     * espaço do que tem.
     *
     * <p>Slot vazio conta pilha cheia; slot ocupado por recurso do grupo
     * conta o que falta para completá-lo. Slot com qualquer outra coisa
     * não conta — é do jogador, e o mod não mexe no que ele guardou.
     */
    public static int freeSpaceForGroup(
            ServerWorld world, ColonyPos chest, ResourceGroup group) {

        ChestInventories.Handle handle = ChestInventories.at(world, chest).orElse(null);
        if (handle == null || handle.foodOnly()) return 0; // o barril não promete lugar para o grupo (Regra 628)

        Inventory inventory = handle.inventory();
        Map<Item, Integer> slotsPerItem = new HashMap<>();
        int room = 0;

        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);

            if (!stack.isEmpty() && isOfGroup(stack, group)) {
                room += stack.getMaxCount() - stack.getCount();
                slotsPerItem.merge(stack.getItem(), 1, Integer::sum);
            }
        }

        // O teto é por item, e o próximo do grupo pode ser o que já está no
        // teto: conta-se o pior caso, que nunca promete espaço que não há.
        int fullest = slotsPerItem.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        int open = ChestSlotCap.slotsOpenFor(emptySlots(inventory), fullest, handle.named());

        return room + open * emptySlotCapacity();
    }

    private static int emptySlots(Inventory inventory) {
        int empty = 0;

        for (int slot = 0; slot < inventory.size(); slot++) {
            if (inventory.getStack(slot).isEmpty()) {
                empty++;
            }
        }

        return empty;
    }

    private static int slotsHolding(Inventory inventory, Item item) {
        int holding = 0;

        for (int slot = 0; slot < inventory.size(); slot++) {
            if (inventory.getStack(slot).isOf(item)) {
                holding++;
            }
        }

        return holding;
    }

    /**
     * Se este stack é do grupo em questão.
     *
     * <p>A pergunta passa pelo adaptador, e não por uma lista de itens
     * aqui: a tabela de espécies é quem sabe quais troncos existem, e
     * uma segunda lista divergiria dela no dia em que alguém lembrasse
     * de uma e esquecesse a outra.
     */
    private static boolean isOfGroup(ItemStack stack, ResourceGroup group) {
        return MinecraftTypeAdapter.toResourceType(stack.getItem())
                .filter(type -> type.group() == group)
                .isPresent();
    }

    /**
     * Quanto cabe num slot vazio.
     *
     * <p>Sai do próprio jogo, e não de um 64 escrito aqui. Todo recurso
     * que a colônia acompanha empilha igual, então o tronco de carvalho
     * responde por todos — e quando entrar um recurso que empilhe
     * diferente, é esta linha que precisa saber de qual item se fala.
     */
    private static int emptySlotCapacity() {
        return Items.OAK_LOG.getDefaultStack().getMaxCount();
    }

    /**
     * Completa as pilhas que já existem.
     *
     * <p>Antes de abrir slot novo: um baú com sete pilhas de madeira pela
     * metade e um slot livre deve encher as sete, não criar a oitava.
     */
    private static int fillExistingStacks(Inventory inventory, Item item, int amount) {
        int remaining = amount;

        for (int slot = 0; slot < inventory.size() && remaining > 0; slot++) {
            ItemStack stack = inventory.getStack(slot);

            if (stack.isEmpty() || !stack.isOf(item)) {
                continue;
            }

            int room = stack.getMaxCount() - stack.getCount();

            if (room <= 0) {
                continue;
            }

            int moved = Math.min(room, remaining);

            stack.increment(moved);
            remaining -= moved;
        }

        return remaining;
    }

    private static int fillEmptySlots(Inventory inventory, Item item, int amount, int slotsOpen) {
        int remaining = amount;
        int opened = 0;

        for (int slot = 0; slot < inventory.size() && remaining > 0 && opened < slotsOpen; slot++) {
            if (!inventory.getStack(slot).isEmpty()) {
                continue;
            }

            ItemStack stack = new ItemStack(item);
            int moved = Math.min(stack.getMaxCount(), remaining);

            stack.setCount(moved);
            inventory.setStack(slot, stack);

            remaining -= moved;
            opened++;
        }

        return remaining;
    }
}
