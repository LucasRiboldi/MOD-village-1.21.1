package com.villagecolony.fabric.integration;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceGroup;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.WorldChunk;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Tira do baú o que o trabalhador vai consumir — Fase 9.
 *
 * <p>É a primeira coisa que este mod faz que **diminui** o que o jogador
 * tem. Até aqui a colônia só somava: contava o baú, punha madeira dentro,
 * e nada nunca saía. Fabricar é transformar, e transformar começa em
 * tirar.
 *
 * <p>Por isso as regras aqui são estreitas:
 *
 * <ul>
 *   <li>só o que a colônia sabe contar — item fora de
 *       {@link ResourceType} continua no baú, e não é tocado. O baú da
 *       colônia costuma ser um baú que o jogador também usa;
 *   <li>nunca força carregamento de chunk, como o resto desta camada;
 *   <li>devolve o que de fato saiu, e não o que foi pedido. Quem chama
 *       precisa saber com o que ficou na mão — a receita depende da
 *       espécie do tronco.
 * </ul>
 *
 * <p>O par simétrico é {@link ChestDepositor}, e os dois compartilham a
 * forma: pergunta ao chunk carregado, mexe no inventário, marca sujo.
 */
public final class ChestWithdrawer {

    private ChestWithdrawer() {
    }

    /**
     * Tira até {@code amount} itens deste tipo, e diz quantos saíram.
     *
     * <p>Menos que o pedido não é erro: o baú pode ter menos, ou nada. O
     * chamador decide o que fazer com a diferença.
     */
    public static int withdraw(ServerWorld world, ColonyPos chest, Item item, int amount) {
        if (amount <= 0) {
            return 0;
        }

        Inventory inventory = inventoryAt(world, chest);

        if (inventory == null) {
            return 0;
        }

        int taken = takeFrom(inventory, stack -> stack.isOf(item), amount, new ArrayList<>());

        if (taken > 0) {
            inventory.markDirty();
            ChestCounts.forget();
            ItemFlow.out(item, taken); // o balanço do dia (Regra 344)
        }

        return taken;
    }

    /** Tudo o que o baú guarda, por item (Regra 342, o registro de blocos). */
    public static java.util.Map<Item, Integer> contents(ServerWorld world, ColonyPos chest) {
        java.util.Map<Item, Integer> found = new java.util.HashMap<>();
        Inventory inventory = inventoryAt(world, chest);

        if (inventory == null) {
            return found;
        }

        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);

            if (!stack.isEmpty()) {
                found.merge(stack.getItem(), stack.getCount(), Integer::sum);
            }
        }

        return found;
    }

    /**
     * Quantos itens deste tipo o baú tem, sem tirar nenhum.
     *
     * <p>A pergunta que {@link #withdraw} responde tirando. Existe para
     * quem precisa saber antes de decidir — a obra parada em
     * {@code WAITING_RESOURCES} perguntando se já pode acordar.
     *
     * <p>Mesma leitura de {@code withdraw}: o mesmo baú, o mesmo teste de
     * item. As duas têm de concordar, senão a obra acorda e volta a
     * dormir no mesmo ciclo.
     */
    public static int countIn(ServerWorld world, ColonyPos chest, Item item) {
        java.util.Map<Item, Integer> counted = ChestCounts.of(world, chest);

        if (counted != null) {
            return counted.getOrDefault(item, 0);
        }

        Inventory inventory = inventoryAt(world, chest);

        if (inventory == null) {
            return 0;
        }

        int found = 0;

        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);

            if (stack.isOf(item)) {
                found += stack.getCount();
            }
        }

        return found;
    }

    /** Quantos itens deste grupo há no baú, seja qual for a espécie. */
    public static int countGroup(ServerWorld world, ColonyPos chest, ResourceGroup group) {
        java.util.Map<Item, Integer> counted = ChestCounts.of(world, chest);

        if (counted != null) {
            return counted.entrySet().stream().filter(entry -> isOfGroup(entry.getKey(), group))
                    .mapToInt(java.util.Map.Entry::getValue).sum();
        }

        Inventory inventory = inventoryAt(world, chest);

        if (inventory == null) {
            return 0;
        }

        int found = 0;

        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);

            if (!stack.isEmpty() && isOfGroup(stack, group)) {
                found += stack.getCount();
            }
        }

        return found;
    }

    /**
     * Tira até {@code amount} itens deste grupo, seja qual for a espécie.
     *
     * <p>É o que a fabricação precisa: o fabricante pega madeira, não
     * carvalho. Qual espécie ele pegou decide qual receita se aplica, e
     * por isso o que volta são os itens, e não um número.
     *
     * <p>Vai do primeiro slot ao último, que é a ordem em que o jogador
     * vê o baú. Escolher por espécie mais abundante, ou pela que rende
     * mais, seria uma decisão de regra que ninguém tomou.
     *
     * @return os itens retirados, já somados por tipo. Vazio quando não
     *     havia nada do grupo, ou quando o baú não pôde ser lido
     */
    public static List<ItemStack> withdrawGroup(
            ServerWorld world, ColonyPos chest, ResourceGroup group, int amount) {

        if (amount <= 0 || group == ResourceGroup.NONE) {
            return List.of();
        }

        Inventory inventory = inventoryAt(world, chest);

        if (inventory == null) {
            return List.of();
        }

        List<ItemStack> taken = new ArrayList<>();

        int count = takeFrom(inventory, stack -> isOfGroup(stack, group), amount, taken);

        if (count > 0) {
            inventory.markDirty();
            ChestCounts.forget();
            taken.forEach(stack -> ItemFlow.out(stack.getItem(), stack.getCount())); // o balanço do dia (Regra 344)
        }

        return List.copyOf(taken);
    }

    /**
     * Tira do inventário o que o filtro aceitar, até o limite.
     *
     * <p>Guarda em {@code taken} o que saiu, somado por item — quem pede
     * um grupo precisa saber de que espécie era cada peça.
     */
    private static int takeFrom(
            Inventory inventory,
            java.util.function.Predicate<ItemStack> accepts,
            int amount,
            List<ItemStack> taken) {

        int remaining = amount;

        for (int slot = 0; slot < inventory.size() && remaining > 0; slot++) {
            ItemStack stack = inventory.getStack(slot);

            if (stack.isEmpty() || !accepts.test(stack)) {
                continue;
            }

            // O item antes de mexer na pilha: pilha que zera devolve AR
            // em getItem, e o chamador ficaria sem saber o que pegou.
            Item item = stack.getItem();

            int fromThisSlot = Math.min(remaining, stack.getCount());

            stack.decrement(fromThisSlot);

            if (stack.isEmpty()) {
                inventory.setStack(slot, ItemStack.EMPTY);
            }

            add(taken, item, fromThisSlot);

            remaining -= fromThisSlot;
        }

        return amount - remaining;
    }

    /**
     * Se este item é da colônia e do grupo pedido.
     *
     * <p>Passa por {@link ResourceType}: o que a colônia não conta, ela
     * não tira. Um item do jogador guardado no mesmo baú fica onde está.
     */
    private static boolean isOfGroup(ItemStack stack, ResourceGroup group) {
        return isOfGroup(stack.getItem(), group);
    }

    private static boolean isOfGroup(Item item, ResourceGroup group) {
        return MinecraftTypeAdapter.toResourceType(item)
                .filter(type -> type.group() == group)
                .isPresent();
    }

    /** Soma no que já saiu, para não devolver gota a gota. */
    private static void add(List<ItemStack> taken, Item item, int count) {
        for (ItemStack existing : taken) {
            if (existing.isOf(item)) {
                existing.increment(count);

                return;
            }
        }

        taken.add(new ItemStack(item, count));
    }

    /**
     * Tira do baú exatamente esta pilha — item e componentes (encantamento,
     * nome, desgaste) — 2026-10-02. O {@link #takeOne} tira "uma do tipo", e
     * com uma picareta encantada e outra lisa no mesmo baú a troca podia tirar
     * a lisa e pôr a encantada na mão: a encantada ficava duplicada.
     */
    static int takeExact(ServerWorld world, ColonyPos chest, ItemStack wanted) {
        Inventory inventory = inventoryAt(world, chest);

        if (inventory == null) {
            return 0;
        }

        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);

            if (!ItemStack.areItemsAndComponentsEqual(stack, wanted)) {
                continue;
            }

            stack.decrement(1);

            if (stack.isEmpty()) {
                inventory.setStack(slot, ItemStack.EMPTY);
            }

            inventory.markDirty();
            ChestCounts.forget();

            return 1;
        }

        return 0;
    }

    /**
     * Tira uma unidade deste item do baú, seja ele recurso ou não —
     * 2026-09-04.
     *
     * <p>Par do {@link #chestAt} logo abaixo, e pelo mesmo motivo: a
     * ferramenta que o {@link ToolUpgrade} escolheu não é
     * {@link ResourceType}, e as portas públicas desta classe recusam o
     * que a colônia não conta. Recusam <b>certo</b> — é o que impede o
     * fabricante de comer a espada do jogador —, e por isso a exceção
     * fica aqui, estreita e no pacote, em vez de virar um parâmetro
     * "pode pegar qualquer coisa" nas portas de todo mundo.
     *
     * @return quantas tirou: 1 ou 0
     */
    static int takeOne(ServerWorld world, ColonyPos chest, Item item) {
        Inventory inventory = inventoryAt(world, chest);

        if (inventory == null) {
            return 0;
        }

        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);

            if (!stack.isOf(item)) {
                continue;
            }

            stack.decrement(1);

            if (stack.isEmpty()) {
                inventory.setStack(slot, ItemStack.EMPTY);
            }

            inventory.markDirty();
            ChestCounts.forget();
            ItemFlow.out(item, 1); // o balanço do dia (Regra 344)

            return 1;
        }

        return 0;
    }

    /**
     * A semente que houver neste baú, sem tirá-la — 2026-09-05.
     *
     * <p>Porta estreita, e de propósito: as públicas desta classe
     * recusam o que não é {@link ResourceType}, e semente de trigo não é
     * — a colônia conta o trigo, não a semente dele. Esta pergunta serve
     * a um caso só, o do fazendeiro que vai semear, e é por isso que ela
     * pergunta por <i>semente</i> em vez de por <i>item qualquer</i>: um
     * parâmetro livre aqui seria o fabricante comendo a espada do
     * jogador pela porta dos fundos.
     */
    public static Optional<Item> seedIn(ServerWorld world, ColonyPos chest) {
        return seedIn(world, chest, false);
    }

    /** Semente de haste só entra na busca feita para um canteiro de fazenda (Regra 478). */
    public static Optional<Item> seedIn(ServerWorld world, ColonyPos chest, boolean allowStem) {
        Inventory inventory = inventoryAt(world, chest);

        if (inventory == null) {
            return Optional.empty();
        }

        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);

            if (!stack.isEmpty() && isSeed(stack.getItem(), allowStem)) {
                return Optional.of(stack.getItem());
            }
        }

        return Optional.empty();
    }

    /** Toda semente diferente que houver neste baú, na ordem dos slots, sem tirá-las. */
    public static List<Item> seedsIn(ServerWorld world, ColonyPos chest, boolean allowStem) {
        Inventory inventory = inventoryAt(world, chest);
        List<Item> seeds = new ArrayList<>();

        if (inventory == null) {
            return seeds;
        }

        for (int slot = 0; slot < inventory.size(); slot++) {
            Item item = inventory.getStack(slot).getItem();

            if (!inventory.getStack(slot).isEmpty() && isSeed(item, allowStem) && !seeds.contains(item)) {
                seeds.add(item);
            }
        }

        return seeds;
    }

    /**
     * Tira uma semente do baú — o par de {@link #seedIn}.
     *
     * @return se ela saiu
     */
    public static boolean takeSeed(ServerWorld world, ColonyPos chest, Item seed) {
        return isSeed(seed, true) && takeOne(world, chest, seed) == 1;
    }

    private static boolean isSeed(Item item, boolean allowStem) {
        return CropPatch.isSeed(item) || (allowStem && StemFruit.isSeed(item));
    }

    /**
     * O baú, ou {@code null} se o chunk não está carregado.
     *
     * <p><b>Visível ao pacote desde 2026-09-04</b>, e para um caso só: o
     * {@link ToolUpgrade}. As portas públicas daqui recusam o que não é
     * {@link ResourceType} — é a regra estreita do topo desta classe, e
     * ela está certa —, mas <b>ferramenta não é recurso</b>: a colônia
     * não a conta, não a produz e não a consome. Trocar a picareta do
     * mineiro pela melhor do baú dele não cabe naquela porta sem alargá-la
     * para todo o resto junto.
     *
     * <p>Fica no pacote, e não pública, porque é exatamente esse o
     * alcance do caso.
     */
    static ChestBlockEntity chestAt(ServerWorld world, ColonyPos chest) {
        BlockPos position = MinecraftTypeAdapter.toBlockPos(chest);

        WorldChunk chunk = world.getChunkManager()
                .getWorldChunk(position.getX() >> 4, position.getZ() >> 4);

        if (chunk == null) {
            return null;
        }

        return chunk.getBlockEntity(position) instanceof ChestBlockEntity inventory
                ? inventory
                : null;
    }

    private static Inventory inventoryAt(ServerWorld world, ColonyPos chest) {
        return ChestInventories.at(world, chest)
                .map(ChestInventories.Handle::inventory)
                .orElse(null);
    }
}
