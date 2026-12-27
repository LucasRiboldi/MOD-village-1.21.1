package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.integration.ActiveArea;
import com.villagecolony.fabric.integration.BlockProtection;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.SiteSurroundings;
import com.villagecolony.fabric.integration.PlayerGround;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.PillarBlock;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.WalkTarget;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A sobra que os ociosos tiram da vila — Regra 294 (autor 15-11, G6 da ADR-056):
 *
 * <ul>
 *   <li><b>Bloco solto:</b> terra, grama, pedra, areia ou cascalho sem vizinho nos quatro lados nem em cima — calombo de
 *   um bloco ou bloco no ar.</li>
 *   <li><b>Toco:</b> de uma a {@value #STUMP} toras naturais em pé sobre chão natural, sem folha a até {@value #LEAVES}
 *   blocos, sem bloco de construção encostado e sem outra tora ao lado, nem na diagonal (Regra 636).</li>
 * </ul>
 *
 * <p>Uma janela da caixa da vila é varrida a cada passada e o achado entra na fila da colônia; o ocioso de qualquer ofício
 * cuida dos tocos. O Zelador cuida do chão (Regras 330 e 364). Quem chegar guarda o que cair no baú mais perto.
 * Peça da vila, obra da colônia e bloco do jogador ficam.
 */
final class StrayBlocks {

    /** Quantas toras um toco tem no máximo. */
    static final int STUMP = 3;

    /** Até onde, em volta do topo do toco, uma folha diz que ele ainda é árvore. */
    static final int LEAVES = 3;

    /** O lado da janela varrida por passada. */
    static final int WINDOW = 16;

    /** A que distância o aldeão quebra a sobra. */
    static final double REACH = 3.0;

    private static final Map<UUID, Deque<BlockPos>> QUEUE = new HashMap<>();
    private static final Map<UUID, Integer> CURSOR = new HashMap<>();
    private record Target(BlockPos at, long deadline) {
    }

    private static final Map<UUID, Target> GROUND_TARGETS = new HashMap<>();
    private static final Map<BlockPos, Long> GROUND_RETRY = new HashMap<>();
    private static final Map<UUID, BlockPos> STUMP_TARGETS = new HashMap<>();

    static {
        ServerMemory.register(StrayBlocks.class, () -> {
            QUEUE.clear();
            CURSOR.clear();
            GROUND_TARGETS.clear();
            GROUND_RETRY.clear();
            STUMP_TARGETS.clear();
        });
    }

    private StrayBlocks() {
    }

    /** Se este é um bloco solto: chão natural sem vizinho dos lados nem em cima, e que se pode tirar. */
    static boolean isLoneBlock(ServerWorld world, BlockPos at) {
        BlockState state = world.getBlockState(at);

        if (!SiteSurroundings.isNaturalGround(state) || PlayerGround.isMarked(at.getX(), at.getZ())
                || !isOpen(world, at.up())
                || !BlockProtection.mayBreak(world, at, state)) {
            return false;
        }

        for (Direction side : Direction.Type.HORIZONTAL) {
            if (!isOpen(world, at.offset(side))) {
                return false;
            }
        }

        return true;
    }

    /** As toras do toco que começa em {@code base}, de baixo para cima; vazia quando não é toco. */
    static List<BlockPos> stumpAt(ServerWorld world, BlockPos base) {
        List<BlockPos> logs = new ArrayList<>();

        if (!SiteSurroundings.isNaturalGround(world.getBlockState(base.down()))) {
            return List.of();
        }

        BlockPos at = base;

        while (isUprightNaturalLog(world.getBlockState(at)) && BlockProtection.mayBreak(world, at, world.getBlockState(at))) {
            if (logs.size() == STUMP) {
                return List.of();
            }

            logs.add(at);
            at = at.up();
        }

        if (logs.isEmpty() || !isOpen(world, at)) {
            return List.of();
        }

        for (BlockPos log : logs) {
            for (Direction side : Direction.Type.HORIZONTAL) {
                if (!isOpen(world, log.offset(side))) {
                    return List.of();
                }
            }
        }

        // A árvore que segue na diagonal (acácia, carvalho-escuro) não é toco: cortar o pé deixa a copa no ar (Regra 636).
        for (BlockPos near : BlockPos.iterate(base.add(-1, -1, -1), base.add(1, logs.size(), 1))) {
            if (!logs.contains(near) && world.getBlockState(near).isIn(BlockTags.LOGS)) {
                return List.of();
            }
        }

        BlockPos top = logs.get(logs.size() - 1);

        for (BlockPos near : BlockPos.iterate(top.add(-LEAVES, -LEAVES, -LEAVES), top.add(LEAVES, LEAVES, LEAVES))) {
            if (world.getBlockState(near).isIn(BlockTags.LEAVES)) {
                return List.of();
            }
        }

        return logs;
    }

    private static boolean isUprightNaturalLog(BlockState state) {
        return state.isIn(BlockTags.LOGS)
                && !net.minecraft.registry.Registries.BLOCK.getId(state.getBlock()).getPath().startsWith("stripped_")
                && state.getOrEmpty(PillarBlock.AXIS).map(axis -> axis == Direction.Axis.Y).orElse(true);
    }

    private static boolean isOpen(ServerWorld world, BlockPos at) {
        BlockState state = world.getBlockState(at);

        return (state.isAir() || state.isReplaceable()) && state.getFluidState().isEmpty();
    }

    /** Varre a próxima janela da caixa da vila e põe na fila o que achar. */
    static void sweep(ServerWorld world, Colony colony) {
        if (colony.bounds().isEmpty()) {
            return;
        }

        GROUND_RETRY.values().removeIf(retryAt -> retryAt <= world.getTime());
        VillageBounds box = colony.bounds().get();
        int across = Math.max(1, (box.maxX() - box.minX()) / WINDOW + 1);
        int down = Math.max(1, (box.maxZ() - box.minZ()) / WINDOW + 1);
        int index = CURSOR.getOrDefault(colony.id(), 0) % (across * down);
        CURSOR.put(colony.id(), index + 1);
        int minX = box.minX() + (index % across) * WINDOW;
        int minZ = box.minZ() + (index / across) * WINDOW;
        Deque<BlockPos> queue = QUEUE.computeIfAbsent(colony.id(), ignored -> new ArrayDeque<>());

        for (int x = minX; x < minX + WINDOW && x <= box.maxX(); x++) {
            for (int z = minZ; z < minZ + WINDOW && z <= box.maxZ(); z++) {
                if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                    continue;
                }

                BlockPos top = new BlockPos(x, world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
                BlockPos base = top;

                while (base.getY() > top.getY() - STUMP && world.getBlockState(base.down()).isIn(BlockTags.LOGS)) {
                    base = base.down();
                }

                if (isLoneBlock(world, top)) {
                    enqueue(queue, top);
                } else if (!stumpAt(world, base).isEmpty()) {
                    enqueue(queue, base);
                }
            }
        }
    }

    private static void enqueue(Deque<BlockPos> queue, BlockPos at) {
        if (!queue.contains(at) && !STUMP_TARGETS.containsValue(at) && !groundClaimed(at)) {
            queue.add(at);
        }
    }

    private static boolean groundClaimed(BlockPos at) {
        return GROUND_TARGETS.values().stream().anyMatch(target -> target.at().equals(at));
    }

    /** O Zelador cuida do ressalto quando termina o trabalho do plano (Regras 294, 330 e 364). */
    static int workGround(ServerWorld world, Colony colony, VillagerEntity keeper) {
        UUID id = keeper.getUuid();
        Target target = GROUND_TARGETS.get(id);

        if (target != null && (world.getTime() >= target.deadline() || !groundCandidate(world, colony, target.at()))) {
            if (world.getTime() >= target.deadline()) {
                GROUND_RETRY.put(target.at(), world.getTime() + GradeWork.GIVE_UP_AFTER);
            }
            GROUND_TARGETS.remove(id);
            WorkTargets.clear(id);
            target = null;
        }

        if (target == null) {
            BlockPos at = next(world, colony, keeper, true);

            if (at == null) {
                return 0;
            }

            target = new Target(at, world.getTime() + GradeWork.GIVE_UP_AFTER);
            GROUND_TARGETS.put(id, target);
        }

        BlockPos at = target.at();
        if (!keeper.getBlockPos().isWithinDistance(at, REACH)) {
            WorkTargets.set(id, at.up(), 1);
            return -1;
        }

        GROUND_TARGETS.remove(id);
        WorkTargets.clear(id);
        return remove(world, colony.id(), keeper, at);
    }

    static boolean isTendingGround(UUID keeperId) {
        return GROUND_TARGETS.containsKey(keeperId);
    }

    private static boolean groundCandidate(ServerWorld world, Colony colony, BlockPos at) {
        return world.isChunkLoaded(at) && isLoneBlock(world, at)
                && (!world.getBlockState(at.down()).isSideSolidFullSquare(world, at.down(), Direction.UP)
                        || !GradeWork.keepsHeight(world, colony, at));
    }

    /**
     * Dá ao ocioso um toco da fila, ou quebra o que ele já alcançou.
     *
     * @return se ele está cuidando de um toco
     */
    static boolean tend(ServerWorld world, Colony colony, VillagerEntity villager) {
        UUID id = villager.getUuid();
        BlockPos target = STUMP_TARGETS.get(id);

        if (target != null && (!world.isChunkLoaded(target) || stumpAt(world, target).isEmpty())) {
            STUMP_TARGETS.remove(id);
            target = null;
        }

        if (target == null) {
            target = next(world, colony, villager, false);

            if (target == null) {
                return false;
            }

            STUMP_TARGETS.put(id, target);
        }

        if (villager.getBlockPos().isWithinDistance(target, REACH)) {
            remove(world, colony.id(), villager, target);
            STUMP_TARGETS.remove(id);
        } else {
            villager.getBrain().remember(MemoryModuleType.WALK_TARGET, new WalkTarget(target, 0.5F, 1));
        }

        return true;
    }

    private static BlockPos next(ServerWorld world, Colony colony, VillagerEntity villager, boolean ground) {
        Deque<BlockPos> queue = QUEUE.get(colony.id());

        if (queue == null) {
            return null;
        }

        for (int remaining = queue.size(); remaining > 0; remaining--) {
            BlockPos candidate = queue.removeFirst();

            if (!world.isChunkLoaded(candidate) || !ActiveArea.covers(world, candidate) || groundClaimed(candidate) || STUMP_TARGETS.containsValue(candidate)) {
                continue;
            }

            boolean bump = isLoneBlock(world, candidate);
            if (!bump && stumpAt(world, candidate).isEmpty()) {
                continue;
            }

            if (ground == bump && candidate.isWithinDistance(villager.getBlockPos(), IdleRoutine.REACH)
                    && (!ground || (GROUND_RETRY.getOrDefault(candidate, 0L) <= world.getTime()
                            && groundCandidate(world, colony, candidate)))) {
                return candidate;
            }

            // O alcance e a profissão são deste aldeão. A sobra continua na fila da colônia (Regra 294).
            queue.addLast(candidate);
        }

        return null;
    }

    /** Quebra a sobra e guarda o que ela der no baú mais perto da colônia. */
    private static int remove(ServerWorld world, UUID colonyId, VillagerEntity villager, BlockPos at) {
        List<BlockPos> blocks = isLoneBlock(world, at) ? List.of(at) : stumpAt(world, at);
        List<ColonyPos> chests = ColonyChests.nearestFirst(world, colonyId,
                com.villagecolony.fabric.adapter.MinecraftTypeAdapter.toColonyPos(at));

        for (BlockPos block : blocks.reversed()) {
            BlockState state = world.getBlockState(block);

            for (ItemStack drop : Block.getDroppedStacks(state, world, block, null)) {
                int left = drop.getCount();

                for (ColonyPos chest : chests) {
                    left = ChestDepositor.deposit(world, chest, drop.getItem(), left);

                    if (left == 0) {
                        break;
                    }
                }

                // O que não coube no baú fica no chão, e não some.
                if (left > 0) {
                    world.spawnEntity(new net.minecraft.entity.ItemEntity(world, block.getX() + 0.5, block.getY() + 0.5,
                            block.getZ() + 0.5, drop.copyWithCount(left)));
                }
            }

            world.setBlockState(block, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
        }

        villager.swingHand(Hand.MAIN_HAND);
        ActionJournal.action(villager.getUuid(), "CLEARED_STRAY", "block", blocks.size(), at, "Regra 294");
        VillageColonyMod.LOGGER.info("VC_STRAY colony={} at={} blocks={} by={}", colonyId.toString().substring(0, 8),
                at.toShortString(), blocks.size(), villager.getUuid().toString().substring(0, 8));
        return blocks.size();
    }
}
