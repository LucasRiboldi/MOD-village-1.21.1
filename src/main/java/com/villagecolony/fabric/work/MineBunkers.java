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
 * O bunker da mina — Regras 434 e 435, ADR-077. No salão principal de cada terceiro nível, uma parede ganha a sala
 * escondida em vez da espinha da rede; a sala é aberta e mobiliada de uma vez, com itens que aparecem (como o arco da
 * boca). Vale o bunker mais fundo: as camas dos de cima são levadas para ele. O mineiro dentro da mina se vincula à
 * cama livre dele, fora das regras das camas da vila; no dia de folga, sobe ({@link MinerDayOff}).
 */
public final class MineBunkers {

    /** De quanto em quanto tempo o vínculo das camas é conferido. */
    static final int CHECK_EVERY = 600;

    /** Quanto abaixo da boca o mineiro precisa estar para contar como dentro da mina. */
    static final int INSIDE = 6;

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
            int carried = carryBeds(world, mine, bunker);
            mine.graph().recordBunker(bunker);
            for (int slot = 1; slot < Math.min(carried, MineBunker.BEDS); slot++) {
                placeBed(world, bunker, slot);
            }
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

    /**
     * O bunker acompanha a frente (Regra 435): as camas dos bunkers de cima saem, e quem dormia nelas esquece a cama
     * para se vincular ao novo.
     *
     * @return quantas camas foram levadas
     */
    static int carryBeds(ServerWorld world, Mine mine, MineBunker deeper) {
        int carried = 0;
        Set<BlockPos> heads = new HashSet<>();
        for (MineBunker old : mine.graph().bunkers()) {
            if (old.equals(deeper)) {
                continue;
            }
            for (int slot = 0; slot < MineBunker.BEDS; slot++) {
                BlockPos foot = MinecraftTypeAdapter.toBlockPos(old.bedFoot(slot));
                BlockPos head = MinecraftTypeAdapter.toBlockPos(old.bedHead(slot));
                if (world.isChunkLoaded(foot) && world.getBlockState(foot).getBlock() instanceof BedBlock) {
                    world.setBlockState(head, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
                    world.setBlockState(foot, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
                    heads.add(head);
                    carried++;
                }
            }
        }
        for (Worker worker : VillageColonyMod.WORKERS.ofColony(mine.colonyId())) {
            if (world.getEntity(worker.villagerId()) instanceof VillagerEntity villager
                    && BedChoice.homeOf(world, villager).filter(heads::contains).isPresent()) {
                villager.getBrain().forget(net.minecraft.entity.ai.brain.MemoryModuleType.HOME);
            }
        }
        if (carried > 0) {
            VillageColonyMod.LOGGER.info("VC_MINE_BUNKER_MOVE mine={} to={} beds={} rule=435", mine.id(),
                    deeper.wall(), carried);
        }
        return carried;
    }

    /** O bunker que vale: o mais fundo da mina (Regra 435). */
    static Optional<MineBunker> active(Mine mine) {
        return mine.graph().bunkers().stream().min(Comparator.comparingInt(bunker -> bunker.wall().y()));
    }

    /**
     * A cada {@value #CHECK_EVERY} tiques: o mineiro dentro da mina se vincula à cama livre do bunker mais fundo; no dia
     * de folga (Regra 435) ele ganha uma cama livre da superfície e sobe.
     */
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
                        && miner.isAlive() && !miner.isBaby() && !miner.isSleeping()) {
                    if (com.villagecolony.fabric.brain.WorkHours.isDayOff(world, miner)) {
                        MinerDayOff.goUp(world, mine, miner, mouthY);
                    } else if (miner.getBlockY() <= mouthY - INSIDE) {
                        bind(world, mine, miner);
                    }
                }
            }
        }
    }

    /**
     * Vincula o mineiro à cama livre do bunker mais fundo, pondo a cama se o lugar está vazio (Regras 434 e 435).
     *
     * @return se ele ganhou cama de bunker
     */
    static boolean bind(ServerWorld world, Mine mine, VillagerEntity miner) {
        Optional<MineBunker> front = active(mine).filter(bunker -> loaded(world, bunker));
        if (front.isEmpty()) {
            return false;
        }
        MineBunker bunker = front.get();
        Optional<BlockPos> home = BedChoice.homeOf(world, miner);
        for (int slot = 0; slot < MineBunker.BEDS; slot++) {
            if (home.filter(MinecraftTypeAdapter.toBlockPos(bunker.bedHead(slot))::equals).isPresent()
                    && world.getBlockState(home.get()).getBlock() instanceof BedBlock) {
                return false;
            }
        }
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
