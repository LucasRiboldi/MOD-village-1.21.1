package com.villagecolony.fabric.work;

import com.villagecolony.fabric.work.FarmerWork.Chore;
import com.villagecolony.fabric.work.FarmerWork.Job;
import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.coordination.IdleReason;
import com.villagecolony.core.coordination.WorkAssignment;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskState;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.telemetry.model.FoodBook;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkHours;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ChestWithdrawer;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.CropPatch;
import com.villagecolony.fabric.integration.ItemCeiling;
import com.villagecolony.fabric.integration.StemFruit;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * As tarefas do fazendeiro no canteiro: achar o que fazer, colher, semear e
 * guardar — separado de {@link FarmerWork} em 2026-09-24, quando ele passou de
 * 500 linhas.
 *
 * <p>O {@code FarmerWork} cuida do ciclo do trabalhador (tarefa, passo,
 * guarda de travamento); esta classe é o que ele faz com as mãos. Os
 * comentários vieram junto sem mudança.
 */
final class FarmerChores {

    private static final int HARVEST_RETRY_TICKS = 20;

    /** Até onde o serviço está ao lado dele, e vem antes do que pede caminhada (Regra 741). */
    static final int BESIDE = 16;

    private FarmerChores() {
    }

    /**
     * O próximo serviço dele: o que está ao lado, se ele está longe da roça dele; a roça dele (Regra 52); a roça da vila. Em cada
     * uma, o mais perto de onde ele está, e o canteiro ao lado antes da lavoura longe (Regra 741). Quem separa dois
     * fazendeiros no mesmo campo são as Regras 734 e 735.
     */
    static void findWork(
            ServerWorld world, UUID workerId, Job job, WorkerStorage storage) {

        UUID colonyId = job.task.colonyId();

        BlockPos from = world.getEntity(workerId) instanceof VillagerEntity farmer ? farmer.getBlockPos() : job.center;

        // Longe da roça dele, termina o que está ao lado antes de voltar (Regra 741). Depois a roça dele — Regra 52 — e, sem
        // trabalho nela, a da vila.
        if (besideHim(world, workerId, job, storage, from) || fromOwnFarm(world, workerId, job, storage, from)) {
            return;
        }

        // <b>Volta inteira sem nada compra silêncio</b> — P1.5, 2026-09-11.
        // O motivo já foi dito quando a volta fechou; aqui não se fala de
        // novo, senão o descanso vira a enxurrada que ele evita. Ver
        // FieldRest para por que ele existe e por que é curto.
        if (FieldRest.isResting(colonyId, world.getTime())) {
            return;
        }

        int searchRadius = FarmerWork.searchRadius(world);
        long now = world.getTime();
        boolean hasRefusal = FarmerSetAside.hasRefusal(workerId, now);
        Predicate<BlockPos> open = FarmShares.openTo(workerId, now); // Regras 289, 734 e 735
        boolean[] held = {false};
        Predicate<BlockPos> eligible = at -> {
            boolean isOpen = open.test(at);
            held[0] |= !isOpen;
            return isOpen && !FarmerSetAside.isSetAside(workerId, at, now);
        };
        CropPatch.Field field = CropPatch.survey(world, colonyId, job.center, searchRadius, eligible, from, hasRefusal);
        boolean hasSeed = seedChest(world, colonyId, storage.chestPosition()).isPresent();
        // O canteiro ao lado vem antes da lavoura madura longe (Regra 741).
        boolean plotFirst = hasSeed && field.ripe().filter(at -> isBeside(from, at)).isEmpty()
                && field.emptyPlot().filter(at -> isBeside(from, at)).isPresent();
        Optional<BlockPos> found = plotFirst ? Optional.empty() : field.ripe();
        Chore chore = Chore.HARVEST;

        if (found.isEmpty()) {
            // <b>Sem semente não há o que semear nem por que arar</b> —
            // 2026-09-05, e é este gate que dá teto ao campo sem uma
            // constante inventada. Os dois trabalhos gastam semente, e a
            // semente só sobra quando a colheita sobra: a roça cresce no
            // ritmo em que a lavoura paga por ela, e para de crescer
            // quando o baú seca. A semente vale de qualquer baú da colônia,
            // o dele primeiro (seedChest).
            if (hasSeed) {
                found = field.emptyPlot();
                chore = Chore.SOW;
            }
        }

        if (found.isEmpty()) {
            // <b>Pelo recordAt, e não pelo record</b> — o molde do P0.6.
            // Este método roda por tique e os dois motivos alternam por
            // construção: toda volta termina em NO_TARGET e a seguinte
            // recomeça em SWEEP_INCOMPLETE. A regra de transição sozinha
            // deixou 4.389 linhas num log de 6.117 na areia.
            //
            // E são dois motivos, não um: até 2026-09-11 esta linha saía
            // sempre como NO_TARGET, cujo texto é <i>"nothing to work on
            // in the whole radius"</i> — e o raio inteiro nunca tinha
            // sido olhado. O enum afirmava a cobertura que a varredura
            // truncada não entregava. Ver CropPatch#survey.
            IdleLog.recordAt(
                    colonyId,
                    FarmerWork.SUBJECT,
                    field.incomplete() ? IdleReason.SWEEP_INCOMPLETE : IdleReason.NO_TARGET,
                    hasSeed ? "nothing ripe and no empty plot within " + searchRadius + " blocks of the village"
                            : "nothing ripe within " + searchRadius + " blocks of the village, and no seed in any"
                            + " chest to sow",
                    world.getTime());

            // A roça que está com outro fazendeiro não é "nada a fazer": o descanso pararia os dois.
            if (!field.incomplete() && !hasRefusal && !held[0]) {
                // O viveiro de árvores era plantado aqui até 2026-09-30;
                // o autor o passou ao lenhador, que é quem cuida da
                // floresta. Ver LumberjackNursery.
                FieldRest.sweptAndFoundNothing(colonyId, world.getTime());
            }

            return;
        }

        take(world, workerId, job, found.get(), chore);
    }

    /** O serviço fica com ele: o campo voltou a render, e o descanso não vale mais. */
    private static void take(ServerWorld world, UUID workerId, Job job, BlockPos at, Chore chore) {
        FieldRest.thereIsWorkAgain(job.task.colonyId());
        IdleLog.clear(job.task.colonyId(), FarmerWork.SUBJECT);

        job.target = at;
        job.chore = chore;
        job.stalled = 0;
        FarmShares.hold(workerId, job.target, world.getTime());

        // <b>E o guarda de imobilidade NÃO é zerado aqui</b> — E36,
        // 2026-09-04. A pergunta que ele faz é <i>o aldeão saiu do
        // bloco?</i>, e ela não tem nada a ver com qual é o alvo: quem
        // estava congelado continua congelado depois de a pedra à frente
        // dele sumir. Zerar por alvo novo deixava <b>imune</b> quem troca
        // de alvo com frequência, e foi o que os mineiros travados da
        // sessão de 09-04 exibiram por vinte e cinco minutos com
        // {@code stall 0/2400, still 0/300} e nenhum passo dado.
        //
        // Quem zera é o movimento — o WorkStall vê sozinho — e o ramo em
        // que ele trabalha, que é o que o construtor e o fabricante
        // sempre fizeram. O de 2.400 continua por alvo, porque é isso que
        // ele mede: andei demais até ESTE alvo.

        WorkTargets.set(workerId, job.target);
    }

    private static boolean isBeside(BlockPos from, BlockPos at) {
        return Math.max(Math.abs(from.getX() - at.getX()), Math.abs(from.getZ() - at.getZ())) <= BESIDE;
    }

    /** O que a roça conhecida tem ao lado dele, quando a dele está longe (Regra 741). */
    private static boolean besideHim(ServerWorld world, UUID workerId, Job job, WorkerStorage storage, BlockPos from) {
        if (FarmShares.shareOf(workerId).filter(share -> !share.expand(BESIDE).contains(from)).isEmpty()) {
            return false;
        }

        UUID colonyId = job.task.colonyId();
        long now = world.getTime();
        Predicate<BlockPos> open = FarmShares.openTo(workerId, now);
        CropPatch.Field field = CropPatch.nearestKnown(world, colonyId, from,
                at -> isBeside(from, at) && open.test(at) && !FarmerSetAside.isSetAside(workerId, at, now));

        if (field.ripe().isPresent()) {
            take(world, workerId, job, field.ripe().get(), Chore.HARVEST);
            return true;
        }

        if (field.emptyPlot().isPresent() && seedChest(world, colonyId, storage.chestPosition()).isPresent()) {
            take(world, workerId, job, field.emptyPlot().get(), Chore.SOW);
            return true;
        }

        return false;
    }

    /** O trabalho na roça deste fazendeiro, se ele tem roça e ela tem trabalho. */
    private static boolean fromOwnFarm(ServerWorld world, UUID workerId, Job job, WorkerStorage storage, BlockPos from) {

        if (world.getTime() < job.ownFarmQuietUntil) {
            return false;
        }

        // Regra 289: sem semente em baú nenhum, ela surge no baú de quem tem canteiro vazio na roça.
        LargeFarmSeeds.surgeIfOut(world, job.task.colonyId(), workerId, storage.chestPosition());

        UUID colonyId = job.task.colonyId();
        var own = storage.chestPosition();
        Optional<OwnFarm.Found> found = FarmOwners.farmOf(workerId).flatMap(farm -> {
            boolean ordinary = seedChest(world, colonyId, own).isPresent();
            boolean stem = !ordinary && seedChest(world, colonyId, own, true).isPresent();
            long now = world.getTime();
            return OwnFarm.work(world, FarmShares.shareOf(workerId).orElse(farm), // Regra 734
                    plot -> !FarmerSetAside.isSetAside(workerId, plot, now)
                            && (ordinary || (stem && StemFruit.hasRoom(world, farm, plot))),
                    at -> !FarmerSetAside.isSetAside(workerId, at, now) && StemFruit.canHarvest(world, colonyId, at), from);
        });

        if (found.isEmpty()) {
            job.ownFarmQuietUntil = world.getTime() + OwnFarm.QUIET_TICKS;

            return false;
        }

        take(world, workerId, job, found.get().at(), found.get().chore());

        return true;
    }

    /**
     * O baú com semente: o do fazendeiro primeiro, depois os da colônia pela
     * distância. A semente que a colheita ou o {@code GroundPickup} deixou em
     * outro baú da colônia também planta.
     */
    static Optional<ColonyPos> seedChest(ServerWorld world, UUID colonyId, ColonyPos own) {
        return seedChest(world, colonyId, own, false);
    }

    static Optional<ColonyPos> seedChest(ServerWorld world, UUID colonyId, ColonyPos own, boolean allowStem) {
        if (ChestWithdrawer.seedIn(world, own, allowStem).isPresent()) {
            return Optional.of(own);
        }

        for (ColonyPos chest : ColonyChests.nearestFirst(world, colonyId, own)) {
            if (ChestWithdrawer.seedIn(world, chest, allowStem).isPresent()) {
                return Optional.of(chest);
            }
        }

        return Optional.empty();
    }

    /**
     * A semente deste baú cuja lavoura a vila tem menos — decisão do autor de 2026-10-22 ("mais
     * trigo para o rebanho").
     *
     * <p>Era a primeira semente do baú: no deserto (0.3.86) o fazendeiro semeou beterraba 27 vezes e
     * trigo 4, com o trigo da vila em 1 e ovelha e vaca sem comida. A lavoura de cada semente sai do
     * nome ({@code wheat_seeds} → {@code wheat}); cenoura e batata são a própria semente.
     */
    static Optional<Item> scarcestSeed(ServerWorld world, UUID colonyId, ColonyPos chest) {
        return scarcestSeed(world, colonyId, chest, false);
    }

    private static Optional<Item> scarcestSeed(ServerWorld world, UUID colonyId, ColonyPos chest, boolean allowStem) {
        List<ColonyPos> chests = ColonyChests.nearestFirst(world, colonyId, chest);
        Item best = null;
        int fewest = Integer.MAX_VALUE;

        for (Item seed : ChestWithdrawer.seedsIn(world, chest, allowStem)) {
            int have = ColonyChests.countIn(world, chests, cropOf(seed));

            if (have < fewest) {
                best = seed;
                fewest = have;
            }
        }

        return Optional.ofNullable(best);
    }

    /** O que esta semente rende: o item sem o "_seeds", ou ela mesma (cenoura, batata). */
    static Item cropOf(Item seed) {
        if (seed == Items.MELON_SEEDS) {
            return Items.MELON_SLICE;
        }

        Identifier id = Registries.ITEM.getId(seed);

        if (!id.getPath().endsWith("_seeds")) {
            return seed;
        }

        Identifier crop = Identifier.of(id.getNamespace(), id.getPath().substring(0, id.getPath().length() - "_seeds".length()));

        return Registries.ITEM.getOrEmpty(crop).orElse(seed);
    }

    private static boolean canSowStem(ServerWorld world, UUID workerId, BlockPos plot) {
        return FarmOwners.farmOf(workerId).filter(farm -> StemFruit.hasRoom(world, farm, plot)).isPresent();
    }

    static Optional<ColonyPos> seedChestFor(ServerWorld world, UUID workerId, Job job, WorkerStorage storage) {
        return seedChest(world, job.task.colonyId(), storage.chestPosition(), canSowStem(world, workerId, job.target));
    }

    /**
     * Planta a semente do baú no canteiro — 2026-09-05.
     *
     * <p><b>A semente sai antes de a muda entrar, e volta se não
     * entrar.</b> É a mesma conta do fundidor: tirar do baú e não
     * entregar nada seria a colônia destruindo material do jogador.
     */
    static void sow(
            ServerWorld world, VillagerEntity villager, Job job, WorkerStorage storage) {

        boolean allowStem = canSowStem(world, villager.getUuid(), job.target);
        Optional<ColonyPos> chest = seedChest(world, job.task.colonyId(), storage.chestPosition(), allowStem);
        Optional<Item> seed = chest.flatMap(at -> scarcestSeed(world, job.task.colonyId(), at, allowStem));
        // Regra 496: na plantação grande, cada quarto volta a receber a lavoura dele, do baú mais perto que a tem.
        Optional<Item> planned = LargeFarmSeeds.plannedSeed(job.target)
                .filter(item -> !ItemCeiling.stops(job.task.colonyId(), cropOf(item))); // Regra 784
        Optional<ColonyPos> plannedChest = planned.flatMap(item -> ColonyChests.ownFirst(world, job.task.colonyId(),
                storage.chestPosition()).stream().filter(at -> ColonyChests.countIn(world, List.of(at), item) > 0).findFirst());

        if (plannedChest.isPresent()) {
            chest = plannedChest;
            seed = planned;
        }

        if (seed.isEmpty() || !ChestWithdrawer.takeSeed(world, chest.get(), seed.get())) {

            FarmerWork.release(villager.getUuid(), job);

            return;
        }

        villager.swingHand(Hand.MAIN_HAND);
        // Regra 289: a terra comum entre os canteiros da roça é arada antes de receber a semente.
        OwnFarm.tillIfDirt(world, job.target);

        boolean planted = StemFruit.isSeed(seed.get())
                ? allowStem && StemFruit.sow(world, job.target, seed.get())
                : CropPatch.sow(world, job.target, seed.get());
        if (planted) {
            VillageColonyMod.LOGGER.info(
                    "Farmer {} sowed {} at {}",
                    villager.getUuid(),
                    seed.get(),
                    job.target.toShortString());
            WorkerStrikes.worked(villager.getUuid(), job.task);
        } else {
            ChestDepositor.deposit(world, chest.get(), seed.get(), 1);
        }

        FarmerWork.release(villager.getUuid(), job);
    }

    /**
     * Guarda a colheita antes de trocar a planta madura pela muda.
     *
     * <p>A semente sai da própria colheita (Regra 7). Se o restante não
     * couber nos baús, a planta madura fica disponível para nova tentativa.
     */
    static void harvest(
            ServerWorld world, VillagerEntity villager, Job job, WorkerStorage storage) {

        if (world.getTime() < job.harvestRetryAt) {
            return;
        }

        UUID colonyId = job.task.colonyId();
        if (!StemFruit.canHarvest(world, colonyId, job.target)) {
            FarmerWork.release(villager.getUuid(), job);
            return;
        }

        BlockState state = world.getBlockState(job.target);
        List<ItemStack> drops = new ArrayList<>(
                Block.getDroppedStacks(state, world, job.target, null, null, ItemStack.EMPTY));
        BlockState replacement = reserveSeed(state, drops);
        if (!ChestDepositor.depositHarvest(world, storage.chestPosition(), colonyId, job.target, drops)) {
            job.harvestRetryAt = world.getTime() + HARVEST_RETRY_TICKS;
            IdleLog.recordAt(colonyId, FarmerWork.SUBJECT, IdleReason.STORAGE_FULL,
                    "ripe crop left in place", world.getTime());
            return;
        }

        villager.swingHand(Hand.MAIN_HAND);
        world.setBlockState(job.target, replacement, Block.NOTIFY_ALL);
        IdleLog.clear(colonyId, FarmerWork.SUBJECT);
        int took = drops.stream().filter(drop -> !drop.isEmpty()).mapToInt(ItemStack::getCount).sum();
        job.collected += took;

        // O trigo que passa da reserva vira pão — 2026-09-30.
        FoodLog.add(colonyId, FoodBook.Kind.COOKED, Items.BREAD, "after the harvest",
                FarmerBakery.bakeSurplus(world, storage.chestPosition()), 0);

        VillageColonyMod.LOGGER.info(
                "Farmer {} harvested {} at {} — {} this task, {}",
                villager.getUuid(),
                took,
                job.target.toShortString(),
                job.collected,
                replacement.isAir() ? "nothing left to replant" : "replanted");
        drops.stream().filter(drop -> !drop.isEmpty()).forEach(drop ->
                FoodLog.add(colonyId, FoodBook.Kind.HARVESTED, drop.getItem(), "farm", drop.getCount(), 0));
        String harvest = StemFruit.isFruit(state) ? Registries.BLOCK.getId(state.getBlock()).toString() : "crop";
        ActionJournal.action(villager.getUuid(), "HARVESTED", harvest, took, job.target, "");
        WorkerStrikes.worked(villager.getUuid(), job.task);
        if (took > 0) {
            TaskProgressWatch.progressed(job.task); // colheita guardada é progresso útil, como no lenhador
        }

        FarmerWork.release(villager.getUuid(), job);
    }

    /**
     * Reserva a muda da própria colheita, conforme a Regra 7.
     *
     * <p>A muda sai de {@code drops} antes de verificar espaço nos baús.
     * O chamador só aplica o estado resultante após guardar a colheita.
     *
     * @param drops o que a colheita devolveu
     * @return a muda a plantar ou ar quando a colheita não trouxe semente
     */
    private static BlockState reserveSeed(BlockState harvested, List<ItemStack> drops) {
        if (StemFruit.isFruit(harvested)) {
            // O fruto sai inteiro da planta. A atualização Vanilla conserva a haste (Regra 478).
            return Blocks.AIR.getDefaultState();
        }

        Block crop = harvested.getBlock();

        for (ItemStack dropped : drops) {
            if (!(dropped.getItem() instanceof BlockItem item) || item.getBlock() != crop) {
                continue;
            }

            if (dropped.isEmpty()) {
                continue;
            }

            dropped.decrement(1);
            return crop.getDefaultState();
        }

        // Trigo devolve semente, que não é o próprio bloco: a semente é
        // um item cuja colocação dá o bloco de trigo. Quem sabe disso é
        // o item, e é a ele que se pergunta.
        for (ItemStack dropped : drops) {
            if (dropped.isEmpty() || !(dropped.getItem() instanceof BlockItem item)) {
                continue;
            }

            if (!(item.getBlock() instanceof CropBlock)) {
                continue;
            }

            dropped.decrement(1);
            return item.getBlock().getDefaultState();
        }

        return Blocks.AIR.getDefaultState();
    }
}
