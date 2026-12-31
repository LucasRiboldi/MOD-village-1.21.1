package com.villagecolony.fabric.work;

import com.villagecolony.fabric.integration.ChestCounts;
import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.telemetry.model.FoodBook.Kind;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ActiveArea;
import com.villagecolony.fabric.integration.BlockProtection;
import com.villagecolony.fabric.world.ColonyDay;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.EditLedger;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.world.GeneratedVillages;
import net.minecraft.block.BeehiveBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.SweetBerryBushBlock;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * A colheita do mato pelo fazendeiro — Regra 662: sem lavoura madura nem canteiro a semear, ele colhe cacto e bambu acima
 * da base, baga madura e colmeia cheia, dentro da vila e a até {@value #MARGIN} blocos dela, até {@value #KEEP} de cada
 * nos baús; o cogumelo, a cana e a flor que a cozinha procura (Regra 786); e a abóbora e a melancia soltas dentro da vila, inteiras (Regra 673). A base, o arbusto e a colmeia ficam, e as abelhas não se irritam. Só a colmeia
 * que nasceu no mundo conta: a feita na bancada é do jogador. Da colheita sai uma muda para um lugar livre
 * perto, só fora da vila, até {@value #PATCH} plantas no mesmo canto. A mais de {@value #KITCHEN_NEAR} blocos dele, o
 * mato espera a ronda do dia, que colhe tudo de uma vez (Regra 818).
 */
final class WildHarvest {

    static {
        ServerMemory.register(WildHarvest.class, WildHarvest::clearAll);
    }

    /** Até onde da caixa da vila ele procura. */
    static final int MARGIN = 16;

    /** Quanto a vila guarda do cogumelo, da cana e da flor enquanto a cozinha os procura (Regra 786). */
    private static final int KITCHEN_KEEP = 8;

    /** Até quantos blocos dele o ingrediente da cozinha passa na frente do adubo (Regra 786) e o mato não espera a ronda (Regra 818). */
    static final int KITCHEN_NEAR = 16;

    /** Quanto de cada colheita os baús guardam. */
    static final int KEEP = 64;

    /** Quantas plantas iguais um canto tem antes de parar de receber muda. */
    static final int PATCH = 6;

    /** Até onde da planta colhida a muda vai. */
    private static final int PLANT_REACH = 3;

    /** Entre um pedaço da varredura e o seguinte. */
    private static final int SWEEP_EVERY = 20;

    /** Entre o fim de uma varredura e a seguinte: a planta leva tempo para crescer. */
    private static final int SWEEP_REST = 6_000;

    /** Abaixo do topo da coluna, até onde se procura a colmeia pendurada na árvore. */
    private static final int UNDER_TOP = 12;

    private static final int HONEYCOMBS = 3;

    /** Os pés de planta e as colmeias que cada colônia conhece: a planta volta a crescer no mesmo lugar. */
    private static final Map<UUID, Set<BlockPos>> KNOWN = new HashMap<>();

    private static final Map<UUID, Long> NEXT_SWEEP = new HashMap<>();

    /** O dia da última ronda ao mato longe de cada fazendeiro, e quem está nela (Regra 818). */
    private static final Map<UUID, Long> ROUND_DAY = new HashMap<>();

    private static final Set<UUID> ON_ROUND = new HashSet<>();

    /** De quantos em quantos dias a vila colhe o mato mesmo com a roça cheia de trabalho (Regra 838). */
    static final int WEEK = 7;

    /** O dia em que cada colônia deve a próxima colheita do mato. */
    private static final Map<UUID, Long> DUE = new HashMap<>();

    private static UUID sweepOf(UUID colonyId) {
        return new UUID(colonyId.getMostSignificantBits() ^ 662L, colonyId.getLeastSignificantBits());
    }

    private WildHarvest() {
    }

    static void clearAll() {
        KNOWN.clear();
        NEXT_SWEEP.clear();
        ROUND_DAY.clear();
        ON_ROUND.clear();
        DUE.clear();
    }

    /**
     * Põe no trabalho dele a planta madura mais perto, se houver.
     *
     * @return se ele tem o que colher
     */
    static boolean aim(ServerWorld world, VillagerEntity farmer, FarmerWork.Job job, WorkerStorage storage) {
        return aim(world, farmer, job, storage, KITCHEN_NEAR);
    }

    /** Sem nada para colher, semear ou adubar, ele busca também o ingrediente longe (Regra 786). */
    static boolean aimFarther(ServerWorld world, VillagerEntity farmer, FarmerWork.Job job, WorkerStorage storage) {
        return aim(world, farmer, job, storage, Integer.MAX_VALUE);
    }

    /** Em ronda, ele colhe todo o mato maduro antes de voltar à roça (Regra 818); uma por semana sai mesmo com roça a cuidar. */
    static boolean onRound(ServerWorld world, VillagerEntity farmer, FarmerWork.Job job, WorkerStorage storage) {
        if (!ON_ROUND.contains(farmer.getUuid()) && !startsTheWeekly(world, job.task.colonyId(), farmer.getUuid())) {
            return false;
        }

        if (aim(world, farmer, job, storage)) {
            return true;
        }

        ON_ROUND.remove(farmer.getUuid());

        return false;
    }

    /** Se a vila está há uma semana sem colher o mato, e ele sai agora: só com a vila inteira já varrida (Regra 838). */
    private static boolean startsTheWeekly(ServerWorld world, UUID colonyId, UUID farmer) {
        long day = ColonyDay.of(world);
        Optional<Colony> colony = VillageColonyMod.COLONIES.find(colonyId);

        // A vila que acabou de ser conhecida começa a semana amanhã.
        DUE.putIfAbsent(colonyId, day + 1);

        if (day < DUE.get(colonyId) || colony.flatMap(Colony::bounds).isEmpty()) {
            return false;
        }

        sweep(world, colony.get(), colony.get().bounds().get());

        // Sem nada maduro, a pergunta volta amanhã; a ronda que sai conta a semana de novo.
        if (VillageSpiralSweep.pausedAt(sweepOf(colonyId)).isEmpty()) {
            DUE.put(colonyId, day + 1);
            ON_ROUND.add(farmer);
        }
        return ON_ROUND.contains(farmer);
    }

    /** Longe dele, só a ronda do dia: a ida por uma planta só não paga a caminhada (Regra 818). */
    private static boolean mayWalkTo(ServerWorld world, VillagerEntity farmer, BlockPos at) {
        return at.isWithinDistance(farmer.getBlockPos(), KITCHEN_NEAR) || ON_ROUND.contains(farmer.getUuid())
                || ROUND_DAY.getOrDefault(farmer.getUuid(), -1L) != ColonyDay.of(world);
    }

    private static boolean aim(ServerWorld world, VillagerEntity farmer, FarmerWork.Job job, WorkerStorage storage,
                               int kitchenReach) {
        return ChestCounts.counting(() -> search(world, farmer, job, storage, kitchenReach));
    }

    private static boolean search(ServerWorld world, VillagerEntity farmer, FarmerWork.Job job, WorkerStorage storage,
                                  int kitchenReach) {
        Optional<Colony> colony = VillageColonyMod.COLONIES.find(job.task.colonyId());

        if (colony.isEmpty() || colony.get().bounds().isEmpty()) {
            return false;
        }

        sweep(world, colony.get(), colony.get().bounds().get());

        Set<BlockPos> known = KNOWN.getOrDefault(colony.get().id(), Set.of());

        if (known.isEmpty()) {
            return false;
        }

        UUID id = farmer.getUuid();
        long now = world.getTime();
        List<ColonyPos> chests = ColonyChests.nearestFirst(world, colony.get().id(), storage.chestPosition());
        Map<Item, Boolean> full = new HashMap<>();
        UUID colonyId = colony.get().id();
        Optional<BlockPos> target = known.stream()
                .map(foot -> ripeAt(world, foot))
                .flatMap(Optional::stream)
                .filter(at -> !isGourd(world.getBlockState(at)) || colony.get().bounds().get().containsColumn(at.getX(), at.getZ()))
                .filter(at -> !FarmerSetAside.isSetAside(id, at, now) && HomeLeash.within(world, id, at)
                        && ActiveArea.covers(world, at))
                .filter(at -> kitchenReach == Integer.MAX_VALUE || !isForTheKitchen(yieldOf(world.getBlockState(at)))
                        || at.isWithinDistance(farmer.getBlockPos(), kitchenReach))
                .filter(at -> isForTheKitchen(yieldOf(world.getBlockState(at))) || mayWalkTo(world, farmer, at))
                .filter(at -> !full.computeIfAbsent(yieldOf(world.getBlockState(at)),
                        item -> ColonyChests.countIn(world, chests, item) >= (!isForTheKitchen(item) ? KEEP
                                : PantrySearch.wants(colonyId, item) ? KITCHEN_KEEP : 0)))
                .min(Comparator.comparingDouble(at -> at.getSquaredDistance(farmer.getBlockPos())));

        target.ifPresent(at -> {
            if (ON_ROUND.contains(id)) {
                DUE.put(colonyId, ColonyDay.of(world) + WEEK);
            }

            if (!isForTheKitchen(yieldOf(world.getBlockState(at))) && !at.isWithinDistance(farmer.getBlockPos(), KITCHEN_NEAR)) {
                ROUND_DAY.put(id, ColonyDay.of(world));
                ON_ROUND.add(id);
            }

            job.target = at;
            job.chore = FarmerWork.Chore.WILD;
            job.stalled = 0;
        });

        return target.isPresent();
    }

    /** Ele não chegou à planta: ela só volta na próxima varredura, e a tarefa dele continua. */
    static void leave(UUID farmer, FarmerWork.Job job) {
        BlockPos at = job.target;

        KNOWN.getOrDefault(job.task.colonyId(), new HashSet<>()).removeIf(foot -> foot.equals(at) || foot.equals(at.down()));
        ActionJournal.action(farmer, "GAVE_UP", "wild", 0, at, "out of reach");
        job.stall.reset();
        FarmerWork.release(farmer, job);
    }

    /** Um pedaço da varredura da vila, que só anota os pés; acabada a volta, descansa. */
    private static void sweep(ServerWorld world, Colony colony, VillageBounds bounds) {
        long now = world.getTime();

        if (now < NEXT_SWEEP.getOrDefault(colony.id(), Long.MIN_VALUE)) {
            return;
        }

        Set<BlockPos> known = KNOWN.computeIfAbsent(colony.id(), ignored -> new HashSet<>());

        VillageSpiralSweep.next(sweepOf(colony.id()), bounds, colony.center().y(), MARGIN, column -> true, column -> {
            footIn(world, column).filter(foot -> {
                Item item = yieldOf(world.getBlockState(foot));
                return !isForTheKitchen(item) || (PantrySearch.wants(colony.id(), item) && !isOfAStructure(world, foot));
            }).ifPresent(known::add);

            return Optional.empty();
        });

        boolean paused = VillageSpiralSweep.pausedAt(sweepOf(colony.id())).isPresent();

        if (!paused) {
            known.removeIf(foot -> world.isChunkLoaded(foot.getX() >> 4, foot.getZ() >> 4)
                    && yieldOf(world.getBlockState(foot)) == Items.AIR);
        }

        NEXT_SWEEP.put(colony.id(), now + (paused ? SWEEP_EVERY : SWEEP_REST));
    }

    /** O pé de cacto ou bambu, o arbusto de baga ou a colmeia desta coluna. */
    static Optional<BlockPos> footIn(ServerWorld world, BlockPos column) {
        if (!world.isChunkLoaded(column.getX() >> 4, column.getZ() >> 4)) {
            return Optional.empty();
        }

        int top = world.getTopY(Heightmap.Type.WORLD_SURFACE, column.getX(), column.getZ()) - 1;

        for (int y = top; y >= top - UNDER_TOP; y--) {
            BlockPos at = new BlockPos(column.getX(), y, column.getZ());
            BlockState state = world.getBlockState(at);

            if (yieldOf(state) != Items.AIR) {
                return isGourd(state) && isOfAStructure(world, at) ? Optional.empty() : Optional.of(footOf(world, at));
            }

            // Só a copa e o que cresce solto deixam ver o que há embaixo.
            if (state.isOpaqueFullCube(world, at) && !state.isIn(net.minecraft.registry.tag.BlockTags.LOGS)) {
                return Optional.empty();
            }
        }

        return Optional.empty();
    }

    private static BlockPos footOf(ServerWorld world, BlockPos at) {
        BlockPos foot = at;

        while (growsUp(world.getBlockState(foot)) && world.getBlockState(foot.down()).isOf(world.getBlockState(foot).getBlock())) {
            foot = foot.down();
        }

        return foot.toImmutable();
    }

    private static boolean growsUp(BlockState state) {
        return state.isOf(Blocks.CACTUS) || state.isOf(Blocks.BAMBOO) || state.isOf(Blocks.SUGAR_CANE);
    }

    /** O que se colhe deste bloco; ar, se nada. */
    static Item yieldOf(BlockState state) {
        if (state.isOf(Blocks.CACTUS)) {
            return Items.CACTUS;
        }
        if (state.isOf(Blocks.BAMBOO)) {
            return Items.BAMBOO;
        }
        if (state.isOf(Blocks.SWEET_BERRY_BUSH)) {
            return Items.SWEET_BERRIES;
        }

        if (state.isOf(Blocks.PUMPKIN)) {
            return Items.PUMPKIN;
        }
        if (state.isOf(Blocks.MELON)) {
            return Items.MELON_SLICE;
        }

        return state.isOf(Blocks.BEE_NEST) ? Items.HONEYCOMB
                : isForTheKitchen(state.getBlock().asItem()) ? state.getBlock().asItem() : Items.AIR;
    }

    /** O que só se colhe quando a cozinha procura (Regra 786). */
    private static boolean isForTheKitchen(Item item) {
        return item == Items.BROWN_MUSHROOM || item == Items.RED_MUSHROOM || item == Items.SUGAR_CANE
                || PantrySearch.isPotFlower(item);
    }

    /** A cozinha passou a procurar outra coisa: a varredura recomeça já, porque a que ia no meio não anotou o que ela quer. */
    static void lookAgain(UUID colonyId) {
        NEXT_SWEEP.remove(colonyId);
        VillageSpiralSweep.forget(sweepOf(colonyId));
    }

    private static boolean isGourd(BlockState state) {
        return state.isOf(Blocks.PUMPKIN) || state.isOf(Blocks.MELON);
    }

    /** Se a abóbora ou a melancia é de uma casa ou de uma roça da vila gerada. */
    private static boolean isOfAStructure(ServerWorld world, BlockPos at) {
        return GeneratedVillages.structuresAt(world, at.getX(), at.getZ()).stream().anyMatch(box -> box.contains(at))
                || GeneratedVillages.piecesAt(world, at.getX(), at.getZ(), "farm").stream().anyMatch(box -> box.contains(at));
    }

    /**
     * Se a abóbora ou a melancia está solta (Regra 673): sem haste ligada a ela, que é da roça (Regra 478), sem nada
     * apoiado em cima, e nem da colônia nem do jogador.
     */
    private static boolean isLoose(ServerWorld world, BlockPos at, BlockState state) {
        BlockState above = world.getBlockState(at.up());

        if (!(above.isAir() || above.isOf(Blocks.SNOW)) || BlockProtection.isColonyBuilt(at) || EditLedger.isPlayers(at)) {
            return false;
        }

        Block stem = state.isOf(Blocks.MELON) ? Blocks.ATTACHED_MELON_STEM : Blocks.ATTACHED_PUMPKIN_STEM;

        for (Direction side : Direction.Type.HORIZONTAL) {
            if (world.getBlockState(at.offset(side)).isOf(stem)) {
                return false;
            }
        }

        return true;
    }

    /** O bloco a colher neste pé: o segundo do cacto e do bambu, o arbusto maduro ou a colmeia cheia. */
    static Optional<BlockPos> ripeAt(ServerWorld world, BlockPos foot) {
        if (!world.isChunkLoaded(foot.getX() >> 4, foot.getZ() >> 4)) {
            return Optional.empty();
        }

        BlockPos at = growsUp(world.getBlockState(foot)) ? foot.up() : foot;

        return isRipe(world, at) ? Optional.of(at) : Optional.empty();
    }

    /** Se este bloco ainda se colhe: a base do cacto e do bambu nunca. */
    static boolean isRipe(ServerWorld world, BlockPos at) {
        BlockState state = world.getBlockState(at);

        if (growsUp(state)) {
            return world.getBlockState(at.down()).isOf(state.getBlock()) && BlockProtection.mayBreak(world, at, state);
        }
        if (state.isOf(Blocks.SWEET_BERRY_BUSH)) {
            return state.get(SweetBerryBushBlock.AGE) == SweetBerryBushBlock.MAX_AGE;
        }

        if (isGourd(state)) {
            return isLoose(world, at, state);
        }

        if (isForTheKitchen(yieldOf(state))) {
            return !BlockProtection.isColonyBuilt(at) && !EditLedger.isPlayers(at) && BlockProtection.mayBreak(world, at, state);
        }

        return state.isOf(Blocks.BEE_NEST) && state.get(BeehiveBlock.HONEY_LEVEL) == BeehiveBlock.FULL_HONEY_LEVEL;
    }

    /** Colhe, guarda e planta uma muda. Sem lugar nos baús, a planta fica como está. */
    static void harvest(ServerWorld world, VillagerEntity farmer, FarmerWork.Job job, WorkerStorage storage) {
        BlockPos at = job.target;
        BlockState state = world.getBlockState(at);
        Item item = yieldOf(state);
        List<BlockPos> stalk = growsUp(state) ? stalkFrom(world, at) : List.of();
        int amount = growsUp(state) ? stalk.size()
                : item == Items.HONEYCOMB ? HONEYCOMBS : item == Items.PUMPKIN || isForTheKitchen(item) ? 1
                : item == Items.MELON_SLICE ? 3 + world.getRandom().nextInt(5) : 2 + world.getRandom().nextInt(2);
        Optional<BlockPos> spot = item == Items.HONEYCOMB || isGourd(state) || amount < 2 ? Optional.empty()
                : placeFor(world, job.task.colonyId(), at, seedling(item));
        int stored = amount - (spot.isPresent() ? 1 : 0);

        if (!isRipe(world, at) || !ChestDepositor.depositHarvest(world, storage.chestPosition(), job.task.colonyId(), at,
                List.of(new ItemStack(item, stored)))) {
            FarmerSetAside.refuse(farmer.getUuid(), at, world.getTime());
            FarmerWork.release(farmer.getUuid(), job);
            return;
        }

        farmer.swingHand(Hand.MAIN_HAND);

        if (growsUp(state)) {
            stalk.forEach(block -> world.setBlockState(block, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL));
        } else if (isGourd(state) || isForTheKitchen(item)) {
            world.setBlockState(at, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
        } else if (item == Items.HONEYCOMB) {
            world.setBlockState(at, state.with(BeehiveBlock.HONEY_LEVEL, 0), Block.NOTIFY_ALL);
        } else {
            world.setBlockState(at, state.with(SweetBerryBushBlock.AGE, 1), Block.NOTIFY_ALL);
        }

        spot.ifPresent(place -> world.setBlockState(place, seedling(item), Block.NOTIFY_ALL));

        String name = ActionJournal.idOf(item);

        VillageColonyMod.LOGGER.info("Farmer {} gathered {} {} from the wild at {}{} rule=662",
                farmer.getUuid().toString().substring(0, 8), stored, name, at.toShortString(),
                spot.map(place -> ", planted one at " + place.toShortString()).orElse(""));
        ActionJournal.action(farmer.getUuid(), "HARVESTED", name, stored, at, "wild");
        FoodLog.add(job.task.colonyId(), Kind.HARVESTED, item, "wild", stored, 0);
        WorkerStrikes.worked(farmer.getUuid(), job.task);
        FarmerWork.release(farmer.getUuid(), job);
    }

    /** Do topo até este bloco, de cima para baixo: assim nada cai no chão. */
    private static List<BlockPos> stalkFrom(ServerWorld world, BlockPos at) {
        List<BlockPos> stalk = new ArrayList<>();

        for (BlockPos up = at; world.getBlockState(up).isOf(world.getBlockState(at).getBlock()); up = up.up()) {
            stalk.addFirst(up.toImmutable());
        }

        return stalk;
    }

    private static BlockState seedling(Item item) {
        return item == Items.CACTUS ? Blocks.CACTUS.getDefaultState()
                : item == Items.SUGAR_CANE ? Blocks.SUGAR_CANE.getDefaultState()
                : item == Items.BAMBOO ? Blocks.BAMBOO_SAPLING.getDefaultState() : Blocks.SWEET_BERRY_BUSH.getDefaultState();
    }

    /** O lugar livre da muda: fora da vila, no chão natural, com o canto ainda ralo. */
    private static Optional<BlockPos> placeFor(ServerWorld world, UUID colonyId, BlockPos at, BlockState seedling) {
        Optional<VillageBounds> village = VillageColonyMod.COLONIES.find(colonyId).flatMap(Colony::bounds);
        Item kind = yieldOf(world.getBlockState(at));
        long around = 0;

        for (BlockPos near : BlockPos.iterate(at.add(-PLANT_REACH, -2, -PLANT_REACH), at.add(PLANT_REACH, 2, PLANT_REACH))) {
            if (yieldOf(world.getBlockState(near)) == kind && yieldOf(world.getBlockState(near.down())) != kind) {
                around++;
            }
        }

        if (around >= PATCH) {
            return Optional.empty();
        }

        for (BlockPos near : BlockPos.iterateOutwards(at, PLANT_REACH, 2, PLANT_REACH)) {
            if (world.isAir(near) && world.isAir(near.up()) && seedling.canPlaceAt(world, near)
                    && village.filter(box -> box.containsColumn(near.getX(), near.getZ())).isEmpty()
                    && com.villagecolony.fabric.integration.SiteSurroundings.isNaturalGround(world.getBlockState(near.down()))) {
                return Optional.of(near.toImmutable());
            }
        }

        return Optional.empty();
    }
}
