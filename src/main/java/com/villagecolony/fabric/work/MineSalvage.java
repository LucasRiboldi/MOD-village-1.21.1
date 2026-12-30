package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.ColonyEdits;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.BlockBreakTime;
import com.villagecolony.fabric.integration.BlockProtection;
import com.villagecolony.fabric.integration.EditLedger;
import com.villagecolony.fabric.integration.PlayerChests;
import com.villagecolony.fabric.integration.MineFlooding;
import com.villagecolony.fabric.integration.MineLighting;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.LightType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * O mineiro desmonta a estrutura que a mina absorveu e leva tudo aos baús da vila — Regra 558, ADR-087.
 *
 * <p>O gerador de monstros sai primeiro, depois baús e barris com o que têm dentro, depois o mais perto, de baixo para
 * cima. Bloco que serve de chão vira pedra da casca no ato, para ninguém perder o caminho. O que o jogador, a colônia ou
 * a vila puseram fica (Regra 3). Cada tarefa recolhe até {@value #PER_TASK} blocos, para a pedra pedida não parar.
 */
final class MineSalvage {

    static final int PER_TASK = 32;

    /** Quantas posições de pé a busca percorre a partir do mineiro. */
    private static final int WALK = 768;

    /** A busca compara os achados de um grupo de posições de cada vez, do mais perto para o mais longe. */
    private static final int SLICE = 96;

    /** Sem achado ou sem lugar nos baús, a mina espera isto para procurar de novo. */
    private static final int PAUSE = 600;

    /** De quanto em quanto tempo a mina sem trecho absorvido confere se encosta numa estrutura. */
    private static final int LOOK_EVERY = 100;

    /** O alcance do mineiro em blocos inteiros. */
    static final int HAND = 4;

    private record Rest(long until, long revision) {
    }

    private static final Map<Mine, Rest> RESTS = new WeakHashMap<>();

    private static final Map<Task, Integer> TAKEN = new WeakHashMap<>();

    static {
        ServerMemory.register(MineSalvage.class, () -> {
            RESTS.clear();
            TAKEN.clear();
        });
    }

    private MineSalvage() {
    }

    /** O próximo bloco a recolher, alcançável a pé de onde o mineiro está; vazio quando não há. */
    static Optional<BlockPos> next(ServerWorld world, Mine mine, UUID workerId) {
        MinerWork.Job job = MinerWork.JOBS.get(workerId);
        Rest rest = RESTS.get(mine);
        if (job == null || TAKEN.getOrDefault(job.task, 0) >= PER_TASK
                || (rest != null && world.getTime() < rest.until() && rest.revision() == mine.graph().revision())
                || !(world.getEntity(workerId) instanceof VillagerEntity miner)
                || !MineWalk.inside(mine, miner.getBlockPos())) {
            return Optional.empty();
        }

        BlockPos here = miner.getBlockPos();
        List<BlockPos> walk = walkFrom(world, mine, here, WALK);
        if (MineAnnexes.touch(world, mine, bodies(walk)) > 0) {
            walk = walkFrom(world, mine, here, WALK);
        }
        if (mine.graph().annexes().isEmpty()) {
            RESTS.put(mine, new Rest(world.getTime() + LOOK_EVERY, mine.graph().revision()));
            return Optional.empty();
        }

        light(world, mine, walk);
        Optional<BlockPos> found = nearest(world, mine, job, walk);
        if (found.isEmpty()) {
            RESTS.put(mine, new Rest(world.getTime() + PAUSE, mine.graph().revision()));
        }
        return found;
    }

    /** Zera a conta desta tarefa. Só os testes precisam disso. */
    static void forgetQuota(Task task) {
        TAKEN.remove(task);
    }

    private static List<BlockPos> walkFrom(ServerWorld world, Mine mine, BlockPos here, int limit) {
        return List.copyOf(MineWalk.reachable(world, mine, here, here, limit).keySet());
    }

    /** Os pés e a altura da cabeça com o vão de cima: o que pode encostar numa peça. */
    private static List<BlockPos> bodies(List<BlockPos> walk) {
        List<BlockPos> cells = new ArrayList<>(walk);
        walk.forEach(feet -> cells.add(feet.up(2)));
        return cells;
    }

    private static Optional<BlockPos> nearest(ServerWorld world, Mine mine, MinerWork.Job job, List<BlockPos> walk) {
        Set<Long> seen = new HashSet<>();
        for (int from = 0; from < walk.size(); from += SLICE) {
            BlockPos best = null;
            int bestRank = Integer.MAX_VALUE;
            for (BlockPos feet : walk.subList(from, Math.min(walk.size(), from + SLICE))) {
                if (!mine.graph().annexed(feet.getX(), feet.getY(), feet.getZ(), HAND)) {
                    continue;
                }
                for (BlockPos at : BlockPos.iterate(feet.add(-HAND, -1, -HAND), feet.add(HAND, HAND, HAND))) {
                    if (!MinerReach.isWithinReach(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, at)
                            || !seen.add(at.asLong()) || !mayCollect(world, mine, at)
                            || MineMarks.isOutOfReach(world, at) || MineProspecting.taken(job, at)
                            || MineFlooding.holdsBackFluid(world, at) || MineSettling.looseAbove(world, at)
                            || !isExposed(world, at)) {
                        continue;
                    }
                    int rank = rankOf(world, at);
                    if (rank < bestRank) {
                        best = at.toImmutable();
                        bestRank = rank;
                    }
                }
            }
            if (best != null) {
                return Optional.of(best);
            }
        }
        return Optional.empty();
    }

    /** O gerador, depois o que guarda itens, depois o resto na ordem da caminhada. */
    private static int rankOf(ServerWorld world, BlockPos at) {
        if (MineFinds.isSpawner(world.getBlockState(at))) {
            return 0;
        }
        return world.getBlockEntity(at) instanceof Inventory ? 1 : 2;
    }

    private static boolean isExposed(ServerWorld world, BlockPos at) {
        for (Direction face : Direction.values()) {
            BlockPos near = at.offset(face);
            if (!world.getBlockState(near).isOpaqueFullCube(world, near)) {
                return true;
            }
        }
        return false;
    }

    /** Se este bloco é achado de um trecho absorvido, e não é do jogador, da colônia nem da vila (Regra 3). */
    static boolean mayCollect(ServerWorld world, Mine mine, BlockPos at) {
        if (!mine.graph().annexed(at.getX(), at.getY(), at.getZ(), 1) || !world.isChunkLoaded(at)) {
            return false;
        }
        BlockState state = world.getBlockState(at);
        return MineFinds.isFind(world, at, state)
                && !mine.graph().protectsBunker(MinecraftTypeAdapter.toColonyPos(at))
                && !EditLedger.isPlayers(at) && !PlayerChests.isPlayers(world, at) && BlockProtection.mayBreak(world, at, state);
    }

    /** Uma tocha por passagem no primeiro ponto escuro do trecho: monstro não nasce onde eles trabalham (Regra 353). */
    private static void light(ServerWorld world, Mine mine, List<BlockPos> walk) {
        for (BlockPos feet : walk) {
            if (mine.graph().annexed(feet.getX(), feet.getY(), feet.getZ(), 0)
                    && world.getLightLevel(LightType.BLOCK, feet) == 0 && MineLighting.placeTorch(world, feet)) {
                return;
            }
        }
    }

    /**
     * Um tique do mineiro batendo num achado.
     *
     * @return se o alvo é achado; senão, é pedra, e quem cava é o {@link MinerHands}
     */
    static boolean work(ServerWorld world, VillagerEntity villager, MinerWork.Job job, WorkerStorage storage) {
        Mine mine = MinerWork.mineOf(job).orElse(null);
        BlockPos at = job.target;
        if (mine == null || !mayCollect(world, mine, at)) {
            return false;
        }
        BlockState state = world.getBlockState(at);
        if (job.progress == 0) {
            // A peça vizinha entra no mapa antes da casca, senão a parede taparia a passagem para ela (Regra 427).
            MineAnnexes.touch(world, mine, List.of(at));
            MineLoot.store(world, job, storage, MineShell.wrap(world, at), at);
            if (MineFlooding.holdsBackFluid(world, at) || MineSettling.looseAbove(world, at)) {
                MineMarks.refuse(world, at);
                MinerHands.release(villager.getUuid(), job);
                return true;
            }
            job.required = BlockBreakTime.ticksFor(world, at, state, villager);
        }
        job.progress++;
        if (job.progress % MinerWork.SWING_INTERVAL == 1) {
            villager.swingHand(Hand.MAIN_HAND);
        }
        if (job.progress < job.required) {
            world.setBlockBreakingInfo(villager.getId(), at, job.progress * MinerWork.BREAKING_STAGES / job.required);
            return true;
        }
        world.setBlockBreakingInfo(villager.getId(), at, -1);
        collect(world, mine, villager, job, storage, at, state);
        return true;
    }

    /** O bloco sai do mundo, e ele, o que guardava e os carrinhos ao lado vão para os baús. */
    private static void collect(ServerWorld world, Mine mine, VillagerEntity villager, MinerWork.Job job,
            WorkerStorage storage, BlockPos at, BlockState state) {
        BlockEntity entity = world.getBlockEntity(at);
        List<ItemStack> items = new ArrayList<>(Block.getDroppedStacks(state, world, at, entity));
        if (entity instanceof Inventory chest) {
            items.addAll(MineLoot.emptied(chest));
        }
        items.addAll(MineLoot.carts(world, mine, villager));

        boolean floor = isFloor(world, mine, villager.getBlockPos(), at, state);
        BlockState after = floor ? MineShell.stoneAt(at).getDefaultState() : Blocks.AIR.getDefaultState();
        ColonyEdits.remember(MinecraftTypeAdapter.toColonyPos(at));
        if (!floor) {
            MineSettling.shoreUp(world, at, 1)
                    .ifPresent(firm -> ColonyEdits.remember(MinecraftTypeAdapter.toColonyPos(firm)));
        }
        world.setBlockState(at, after);
        EditLedger.mod(world, at, after, "recolhe_mina"); // Regra 351
        MineMarks.dug(at);
        TaskProgressWatch.progressed(job.task);
        MineTrouble.pickaxeTook(job.task.colonyId(), villager.getUuid());
        TAKEN.merge(job.task, 1, Integer::sum);

        MinerHaul.Haul haul = MineLoot.store(world, job, storage, items, at);
        ActionJournal.action(villager.getUuid(), "MINED", "SALVAGE", haul.stored(), at,
                "rule 558 block=" + Registries.BLOCK.getId(state.getBlock()).getPath()
                        + " floor=" + floor + " spilled=" + haul.spilled());
        if (haul.spilled() > 0) {
            RESTS.put(mine, new Rest(world.getTime() + PAUSE, mine.graph().revision()));
        }
        if (job.toward >= job.task.amount()) {
            MinerHands.finishTask(villager.getUuid(), job);
        } else {
            MinerHands.release(villager.getUuid(), job);
        }
    }

    /**
     * Se este bloco é chão de passagem: fora do vão do trecho (o piso e o teto da casca), apoio do plano da mina, ou
     * bloco cheio, degrau ou laje que tem, ao lado, gente andando na altura de cima.
     */
    private static boolean isFloor(ServerWorld world, Mine mine, BlockPos here, BlockPos at, BlockState state) {
        if (!mine.graph().annexed(at.getX(), at.getY(), at.getZ(), 0) || MineRoute.protects(at)) {
            return true;
        }
        if (!MineFinds.isFooting(world, at, state)) {
            return false;
        }
        Set<BlockPos> walk = MineWalk.reachable(world, mine, here, here, SLICE).keySet();
        for (Direction side : Direction.Type.HORIZONTAL) {
            BlockPos beside = at.offset(side);
            if (walk.contains(beside.up()) || walk.contains(beside.up(2))) {
                return true;
            }
        }
        return false;
    }
}
