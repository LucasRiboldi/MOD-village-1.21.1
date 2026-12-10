package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineBunker;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.type.Side;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.VillageFoundation;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.WallTorchBlock;
import net.minecraft.block.enums.BedPart;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * O bunker da mina — Regra 434, ADR-077. No salão principal de cada terceiro nível, uma parede ganha a sala escondida
 * em vez da espinha da rede; a sala é aberta e mobiliada de uma vez, com itens que aparecem (como o arco da boca). O
 * mineiro dentro da mina se vincula à cama livre do bunker mais perto dele, fora das regras das camas da vila.
 */
public final class MineBunkers {

    /** De quanto em quanto tempo o vínculo das camas é conferido. */
    static final int CHECK_EVERY = 600;

    /** Quanto abaixo da boca o mineiro precisa estar para contar como dentro da mina. */
    static final int INSIDE = 6;

    /** Até onde do mineiro um bunker serve. */
    static final double REACH = 96;

    /** Salões já decididos nesta sessão: com bunker, sem bunker no nível ou sem parede livre. */
    private static final Set<ColonyPos> DECIDED = new HashSet<>();

    private static long lastCheck = Long.MIN_VALUE;

    static {
        ServerMemory.register(MineBunkers.class, MineBunkers::clearAll);
    }

    private MineBunkers() {
    }

    /** O salão principal aberto de um nível: abre o bunker se o nível tem e ainda não abriu (Regra 434). */
    static void atMainHall(ServerWorld world, Mine mine, ColonyPos center) {
        if (DECIDED.contains(center)) {
            return;
        }
        if (mine.graph().bunkers().stream().anyMatch(bunker -> bunker.wall().equals(MineRounds.atWall(center,
                bunker.side())))) {
            DECIDED.add(center);
            return;
        }
        if (!MineBunker.atLevel(MineEntrance.levelsDown(world, mine.colonyId(), mine))) {
            DECIDED.add(center);
            return;
        }
        for (Side side : Side.values()) {
            ColonyPos wall = MineRounds.atWall(center, side);
            if (mine.graph().roundAt(wall).isPresent()
                    || !MineRounds.fits(mine, center, side, MineBunker.ROWS)) {
                continue;
            }
            MineBunker bunker = new MineBunker(wall, side);
            if (!loaded(world, bunker)) {
                return;
            }
            open(world, bunker);
            placeBed(world, bunker, 0);
            mine.graph().recordRound(new MineRound(wall, List.of(), true));
            mine.graph().recordBunker(bunker);
            DECIDED.add(center);
            VillageColonyMod.LOGGER.info("VC_MINE_BUNKER mine={} at={} side={} rule=434", mine.id(), wall, side);
            return;
        }
        DECIDED.add(center);
        VillageColonyMod.LOGGER.info("VC_MINE_BUNKER mine={} hall={} status=no_wall rule=434", mine.id(), center);
    }

    /** Abre a sala e a porta, fecha em pedra o que é aberto em volta e põe porta e tocha. */
    static void open(ServerWorld world, MineBunker bunker) {
        Set<ColonyPos> cells = new HashSet<>(bunker.room());
        cells.addAll(bunker.door());
        for (ColonyPos cell : cells) {
            world.setBlockState(MinecraftTypeAdapter.toBlockPos(cell), Blocks.AIR.getDefaultState(),
                    Block.NOTIFY_LISTENERS);
        }

        Direction out = MinecraftTypeAdapter.toDirection(bunker.side());
        for (ColonyPos cell : cells) {
            BlockPos at = MinecraftTypeAdapter.toBlockPos(cell);
            for (Direction face : Direction.values()) {
                BlockPos next = at.offset(face);
                if (cells.contains(MinecraftTypeAdapter.toColonyPos(next))
                        || (bunker.door().contains(cell) && face == out.getOpposite())) {
                    continue;
                }
                BlockState state = world.getBlockState(next);
                boolean openSpace = state.isAir() || state.isReplaceable() || !state.getFluidState().isEmpty();
                if (openSpace) {
                    MineShell.wallFor(world, next, state).ifPresent(stone ->
                            world.setBlockState(next, stone.getDefaultState(), Block.NOTIFY_ALL));
                }
            }
        }

        BlockPos lower = MinecraftTypeAdapter.toBlockPos(bunker.door().get(0));
        BlockState door = Blocks.OAK_DOOR.getDefaultState().with(DoorBlock.FACING, out);
        world.setBlockState(lower, door.with(DoorBlock.HALF, DoubleBlockHalf.LOWER), Block.NOTIFY_LISTENERS);
        world.setBlockState(lower.up(), door.with(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.NOTIFY_LISTENERS);
        world.setBlockState(MinecraftTypeAdapter.toBlockPos(bunker.torch()),
                Blocks.WALL_TORCH.getDefaultState().with(WallTorchBlock.FACING, out.getOpposite()), Block.NOTIFY_ALL);
    }

    /** Põe a cama {@code slot}, cabeceira para o fundo. */
    static void placeBed(ServerWorld world, MineBunker bunker, int slot) {
        Direction facing = MinecraftTypeAdapter.toDirection(bunker.side());
        BlockState bed = Blocks.RED_BED.getDefaultState().with(BedBlock.FACING, facing);
        world.setBlockState(MinecraftTypeAdapter.toBlockPos(bunker.bedFoot(slot)), bed.with(BedBlock.PART,
                BedPart.FOOT), Block.NOTIFY_ALL);
        world.setBlockState(MinecraftTypeAdapter.toBlockPos(bunker.bedHead(slot)), bed.with(BedBlock.PART,
                BedPart.HEAD), Block.NOTIFY_ALL);
    }

    /** A cada {@value #CHECK_EVERY} tiques: o mineiro dentro da mina se vincula à cama livre do bunker mais perto. */
    static void pass(ServerWorld world) {
        long now = world.getTime();
        if (now - lastCheck < CHECK_EVERY) {
            return;
        }
        lastCheck = now;
        for (Mine mine : VillageColonyMod.MINES.all()) {
            if (mine.graph().bunkers().isEmpty()) {
                continue;
            }
            int mouthY = MineEntrance.surfaceOf(world, mine.colonyId(), mine).y();
            for (Worker worker : VillageColonyMod.WORKERS.ofColony(mine.colonyId())) {
                if (worker.profession().filter(ProfessionType.MINER::equals).isPresent()
                        && world.getEntity(worker.villagerId()) instanceof VillagerEntity miner
                        && miner.isAlive() && !miner.isBaby() && !miner.isSleeping()
                        && miner.getBlockY() <= mouthY - INSIDE) {
                    bind(world, mine, miner);
                }
            }
        }
    }

    /**
     * Vincula o mineiro à cama livre do bunker mais perto dele, pondo a cama se o lugar está vazio.
     *
     * @return se ele ganhou cama de bunker
     */
    static boolean bind(ServerWorld world, Mine mine, VillagerEntity miner) {
        if (BedChoice.homeOf(world, miner).filter(MineBunkers::isBunkerBed).isPresent()) {
            return false;
        }
        Optional<MineBunker> nearest = mine.graph().bunkers().stream()
                .filter(bunker -> loaded(world, bunker))
                .filter(bunker -> distance(miner, bunker) <= REACH * REACH)
                .min(Comparator.comparingDouble(bunker -> distance(miner, bunker)));
        if (nearest.isEmpty()) {
            return false;
        }
        MineBunker bunker = nearest.get();
        Optional<Integer> slot = freeSlot(world, bunker);
        if (slot.isEmpty()) {
            return false;
        }
        BlockPos foot = MinecraftTypeAdapter.toBlockPos(bunker.bedFoot(slot.get()));
        if (!(world.getBlockState(foot).getBlock() instanceof BedBlock)) {
            placeBed(world, bunker, slot.get());
        }
        VillageFoundation.giveHome(world, miner, foot);
        VillageColonyMod.LOGGER.info("VC_MINE_BUNKER_BED miner={} bed={} slot={} rule=434",
                miner.getUuid().toString().substring(0, 8), foot.toShortString(), slot.get());
        return true;
    }

    /** A primeira cama livre do bunker; sem nenhuma, o primeiro lugar vazio. */
    private static Optional<Integer> freeSlot(ServerWorld world, MineBunker bunker) {
        Optional<Integer> empty = Optional.empty();
        for (int slot = 0; slot < MineBunker.BEDS; slot++) {
            BlockPos head = MinecraftTypeAdapter.toBlockPos(bunker.bedHead(slot));
            BlockState state = world.getBlockState(head);
            if (state.getBlock() instanceof BedBlock) {
                if (world.getPointOfInterestStorage().getFreeTickets(head) > 0) {
                    return Optional.of(slot);
                }
            } else if (empty.isEmpty() && state.isAir()
                    && world.getBlockState(MinecraftTypeAdapter.toBlockPos(bunker.bedFoot(slot))).isAir()) {
                empty = Optional.of(slot);
            }
        }
        return empty;
    }

    /** Se a posição é uma cama de bunker de alguma mina: fora das regras das camas da vila (ADR-077). */
    public static boolean isBunkerBed(BlockPos pos) {
        ColonyPos at = MinecraftTypeAdapter.toColonyPos(pos);
        for (Mine mine : VillageColonyMod.MINES.all()) {
            for (MineBunker bunker : mine.graph().bunkers()) {
                for (int slot = 0; slot < MineBunker.BEDS; slot++) {
                    if (bunker.bedHead(slot).equals(at) || bunker.bedFoot(slot).equals(at)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static double distance(VillagerEntity miner, MineBunker bunker) {
        return miner.getBlockPos().getSquaredDistance(MinecraftTypeAdapter.toBlockPos(bunker.bedFoot(0)));
    }

    private static boolean loaded(ServerWorld world, MineBunker bunker) {
        return world.isChunkLoaded(MinecraftTypeAdapter.toBlockPos(bunker.wall()))
                && world.isChunkLoaded(MinecraftTypeAdapter.toBlockPos(bunker.torch()))
                && world.isChunkLoaded(MinecraftTypeAdapter.toBlockPos(bunker.bedFoot(0)))
                && world.isChunkLoaded(MinecraftTypeAdapter.toBlockPos(bunker.bedFoot(1)));
    }

    static void clearAll() {
        DECIDED.clear();
        lastCheck = Long.MIN_VALUE;
    }
}
