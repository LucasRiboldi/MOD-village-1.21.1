package com.villagecolony.fabric.work;

import com.villagecolony.fabric.integration.PublicChests;

import com.villagecolony.core.storage.model.ChestSlotCap;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ChestWithdrawer;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.ItemCeiling;
import com.villagecolony.fabric.integration.ProfessionChestOverflow;
import com.villagecolony.fabric.integration.BenchPresence;
import com.villagecolony.core.worker.model.ProfessionType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Onde vai o que o mineiro cava — a Regra 30.
 *
 * <p>Saiu de {@code MinerWork} em 2026-08-22, quando ele cruzou as
 * quinhentas linhas. É uma pergunta inteira e separada de "o que cavar"
 * e "como cavar".
 *
 * <p>Desde 2026-09-15 o destino primário é o baú do próprio mineiro. Quando
 * ele fica cheio, libera primeiro os dez últimos slots para baús comunitários
 * da mesma vila; nunca usa o baú de outra profissão.
 */
final class MinerHaul {

    /**
     * Quantos de cada tipo, fora o pedido, o baú do mineiro guarda: os três
     * compartimentos de 64 de todo baú da colônia (ADR-036 9, ADR-037 C2).
     */
    static final int TYPE_CAP = ChestSlotCap.MAX_SLOTS_PER_ITEM * 64;

    // Só vale para a mesma encomenda viva. Duas tarefas do mesmo tipo têm saldos independentes.
    private record Delivery(int stored, int wanted, int dug) {
    }

    private static final Map<Task, Delivery> DELIVERED = new java.util.WeakHashMap<>();

    static {
        com.villagecolony.core.type.ServerMemory.register(MinerHaul.class, MinerHaul::clearDeliveries);
    }

    static void credit(MinerWork.Job job, Haul haul) {
        job.collected += haul.stored();
        if (haul.stored() > 0) {
            job.toward += haul.wanted();
        }
        DELIVERED.put(job.task, new Delivery(job.collected, job.toward, job.dug));
    }

    static void resume(MinerWork.Job job) {
        Delivery prior = DELIVERED.get(job.task);
        if (prior != null) {
            job.toward = prior.wanted();
            job.collected = prior.stored();
            job.dug = prior.dug();
        }
    }

    static void clearDeliveries() {
        DELIVERED.clear();
    }

    private MinerHaul() {
    }

    /** O baú cheio de verdade: nada entrou e algo ficou no chão. É o único caso que pausa o mineiro. */
    static boolean chestIsFull(Haul haul) {
        return haul.stored() == 0 && haul.spilled() > 0;
    }

    /**
     * O que entrou no baú, e quanto disso era o que a tarefa pediu.
     *
     * <p><b>São dois números porque são duas perguntas</b>, e confundi-las
     * foi o E3 da sessão de 2026-09-06: o relatório do mineiro dizia
     * <i>"105 of 32 so far"</i> comparando <b>tudo o que ele guardou</b>
     * — pedregulho, terra, carvão, minério — com a meta de <b>um</b>
     * recurso. Os dois lados da frase nem falavam da mesma coisa.
     *
     * @param stored tudo o que coube no baú, de qualquer item
     * @param wanted quanto disso era o recurso que a tarefa pediu
     * @param spilled o que não coube e ficou no chão — o baú cheio de verdade. O
     *     que passou do {@link #TYPE_CAP} sai da galeria de propósito e não conta
     *     aqui: confundir os dois pausava o mineiro que cava pedra atrás de
     *     minério (playtest de 2026-10-08, "chest is full" com o baú com espaço)
     */
    record Haul(int stored, int wanted, int spilled) {
    }

    /**
     * Guarda o que caiu no baú do mineiro. Se ele encher, tenta liberar os
     * slots reservados da profissão antes de deixar o excedente no mundo.
     *
     * @param wanted o item que a tarefa pediu, para a conta sair separada
     *     — nulo quando o pedido não vira item deste jogo, e aí o
     *     {@link Haul#wanted()} sai zero
     * @return o que entrou, separado em tudo e no que foi pedido
     */
    static Haul deposit(
            ServerWorld world,
            UUID colonyId,
            WorkerStorage storage,
            List<ItemStack> drops,
            BlockPos dropPosition,
            Item wanted) {
        return deposit(world, Optional.of(colonyId), storage, drops, dropPosition, wanted);
    }

    private static Haul deposit(
            ServerWorld world,
            Optional<UUID> colonyId,
            WorkerStorage storage,
            List<ItemStack> drops,
            BlockPos dropPosition,
            Item wanted) {

        ColonyPos chest = storage.chestPosition();

        int stored = 0;
        int asked = 0;
        int spilled = 0;

        for (ItemStack drop : drops) {
            boolean isAsked = wanted != null && serves(drop, wanted);
            int before = stored;

            // Regra 642: no teto da vila a pedra sai da galeria, como a que passa do teto por tipo.
            if (!isAsked && colonyId.isPresent() && ItemCeiling.stops(colonyId.get(), drop.getItem())) {
                continue;
            }

            if (!isAsked && colonyId.isPresent()) {
                int mined = drop.getCount();
                drop = toTheMason(world, colonyId.get(), drop);
                stored += mined - drop.getCount();

                if (drop.isEmpty()) {
                    continue;
                }
            }

            if (!isAsked) {
                // Teto por tipo (TYPE_CAP) no baú do mineiro: o que passa dele vai para os
                // baús públicos — pedra crua pode passar dos limites (autor, 2026-10-12).
                int room = Math.max(0, TYPE_CAP
                        - ChestWithdrawer.countIn(world, chest, drop.getItem()));

                if (room < drop.getCount()) {
                    if (colonyId.isPresent()) {
                        PublicChests.store(world, colonyId.get(), dropPosition, drop.getItem(), drop.getCount() - room);
                    }

                    if (room == 0) {
                        continue;
                    }

                    drop = new ItemStack(drop.getItem(), room);
                }
            }

            // Devolve quantos **não** couberam, e não quantos entraram.
            // Ler ao contrário foi o defeito que este mineiro cometeu no
            // primeiro teste dele: todo pedregulho guardado virava uma
            // linha de "filled up" com o baú vazio ao lado.
            //
            int leftOver = ChestDepositor.deposit(
                    world, chest, drop.getItem(), drop.getCount());

            if (leftOver > 0 && colonyId.isPresent()) {
                int relieved = ProfessionChestOverflow.relieve(
                        world,
                        colonyId.get(),
                        ColonyChests.nearestFirst(world, colonyId.get(), chest),
                        professionChests(colonyId.get()));

                if (relieved > 0) {
                    leftOver = ChestDepositor.deposit(world, chest, drop.getItem(), leftOver);
                    VillageColonyMod.LOGGER.info(
                            "Miner chest at {} released {} items to village storage before retrying {}",
                            chest, relieved, drop.getItem());
                }
            }

            if (leftOver > 0 && colonyId.isPresent()) {
                leftOver = PublicChests.store(world, colonyId.get(), dropPosition, drop.getItem(), leftOver);
            }

            stored += drop.getCount() - leftOver;

            spilled += leftOver;

            if (leftOver > 0) {
                world.spawnEntity(new ItemEntity(
                        world,
                        dropPosition.getX() + 0.5,
                        dropPosition.getY() + 0.5,
                        dropPosition.getZ() + 0.5,
                        new ItemStack(drop.getItem(), leftOver)));

                VillageColonyMod.LOGGER.warn(
                        "Miner chest at {} is full — dropped {} of {} at {}",
                        chest,
                        leftOver,
                        drop.getItem(),
                        dropPosition);
            }

            if (isAsked) {
                asked += stored - before;
            }
        }

        return new Haul(stored, asked, spilled);
    }

    /** Se o que caiu atende o pedido: a areia da pedreira conta como arenito, que o pedreiro faz dela (Regra 643). */
    private static boolean serves(ItemStack drop, Item wanted) {
        return drop.isOf(wanted) || (wanted == Items.SANDSTONE && drop.isOf(Items.SAND));
    }

    /** Variante sem colônia para a prova isolada do teto por tipo. */
    static Haul deposit(
            ServerWorld world,
            WorkerStorage storage,
            List<ItemStack> drops,
            BlockPos dropPosition,
            Item wanted) {
        return deposit(world, Optional.empty(), storage, drops, dropPosition, wanted);
    }

    /** A pedra da mina que a bancada do mineiro manda direto ao pedreiro (Regra 536). */
    static final Set<Item> MASON_STONE = Set.of(Items.COBBLESTONE, Items.STONE, Items.COBBLED_DEEPSLATE,
            Items.DEEPSLATE, Items.ANDESITE, Items.DIORITE, Items.GRANITE, Items.TUFF);

    /**
     * Regra 536: com a bancada do mineiro na vila, a pedra que o mineiro não pediu vai ao baú do pedreiro, até o teto
     * por tipo ({@link #TYPE_CAP}) de cada baú; o resto segue o caminho do baú do mineiro.
     *
     * @return o que sobra para o baú do mineiro
     */
    static ItemStack toTheMason(ServerWorld world, UUID colonyId, ItemStack drop) {
        if (!MASON_STONE.contains(drop.getItem())) {
            return drop;
        }

        Optional<com.villagecolony.core.colony.model.Colony> colony = VillageColonyMod.COLONIES.find(colonyId);

        if (colony.isEmpty() || !BenchPresence.has(world, colony.get(), ProfessionType.MINER)) {
            return drop;
        }

        int left = drop.getCount();

        for (var worker : VillageColonyMod.WORKERS.ofColony(colonyId)) {
            if (left <= 0 || worker.profession().filter(ProfessionType.MASON::equals).isEmpty()) {
                continue;
            }

            Optional<ColonyPos> chest = VillageColonyMod.STORAGES.of(worker.villagerId()).map(WorkerStorage::chestPosition);

            if (chest.isEmpty()) {
                continue;
            }

            int room = Math.min(left, Math.max(0, TYPE_CAP - ChestWithdrawer.countIn(world, chest.get(), drop.getItem())));

            if (room > 0) {
                left -= room - ChestDepositor.deposit(world, chest.get(), drop.getItem(), room);
            }
        }

        if (left < drop.getCount()) {
            VillageColonyMod.LOGGER.info("Miner bench sent {} {} from the mine to the mason (Regra 536)",
                    drop.getCount() - left, drop.getItem());
        }

        return left <= 0 ? ItemStack.EMPTY : new ItemStack(drop.getItem(), left);
    }

    /** Baús reservados não são destino do transbordo de outro profissional. */
    private static Set<ColonyPos> professionChests(UUID colonyId) {
        Set<ColonyPos> chests = new LinkedHashSet<>();

        for (var worker : VillageColonyMod.WORKERS.ofColony(colonyId)) {
            VillageColonyMod.STORAGES.of(worker.villagerId())
                    .map(WorkerStorage::chestPosition)
                    .ifPresent(chests::add);
        }

        return chests;
    }
}
