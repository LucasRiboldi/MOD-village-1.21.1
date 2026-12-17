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
import com.villagecolony.fabric.integration.BlockProtection;
import com.villagecolony.fabric.integration.VillageFoundation;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FallingBlock;
import net.minecraft.block.FluidBlock;
import net.minecraft.block.WallTorchBlock;
import net.minecraft.block.enums.BedPart;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * O bunker da mina — Regras 434 e 435, ADR-077. No salão principal do primeiro nível e de cada terceiro depois dele (Regra 507), uma parede ganha a sala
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

    private static final Set<BlockPos> RESERVED = new HashSet<>();

    private static long lastCheck = Long.MIN_VALUE;

    static {
        ServerMemory.register(MineBunkers.class, MineBunkers::clearAll);
    }

    private MineBunkers() {
    }

    /** Tenta abrir o bunker do salão. Retorna falso quando falta carregar uma parede candidata (Regra 434). */
    static boolean atMainHall(ServerWorld world, Mine mine, ColonyPos center) {
        if (DECIDED.contains(center)) {
            return true;
        }
        if (mine.graph().bunkers().stream().anyMatch(bunker -> bunker.wall().equals(MineRounds.atWall(center,
                bunker.side())))) {
            DECIDED.add(center);
            return true;
        }
        if (!MineBunker.atLevel(MineEntrance.levelsDown(world, mine.colonyId(), mine))) {
            DECIDED.add(center);
            return true;
        }
        boolean awaitingChunk = false;
        for (Side side : Side.values()) {
            ColonyPos wall = MineRounds.atWall(center, side);
            MineBunker bunker = new MineBunker(wall, side);
            if (mine.graph().roundAt(wall).isPresent()
                    || !MineRounds.fits(mine, bunker)) {
                continue;
            }
            if (!loaded(world, bunker)) {
                awaitingChunk = true;
                continue;
            }
            if (!open(world, bunker)) {
                continue;
            }
            mine.graph().recordRound(new MineRound(wall, List.of(), true));
            carryBeds(world, mine, bunker);
            mine.graph().recordBunker(bunker);
            reserveBeds(world, bunker);
            DECIDED.add(center);
            VillageColonyMod.LOGGER.info("VC_MINE_BUNKER mine={} at={} side={} rule=434", mine.id(), wall, side);
            return true;
        }
        if (awaitingChunk) {
            return false;
        }
        DECIDED.add(center);
        VillageColonyMod.LOGGER.info("VC_MINE_BUNKER mine={} hall={} status=no_wall rule=434", mine.id(), center);
        return true;
    }

    /** Valida a planta inteira antes de tocar no terreno. Uma parede recusada deixa a próxima livre (Regra 434). */
    static boolean open(ServerWorld world, MineBunker bunker) {
        List<ColonyPos> interior = new ArrayList<>(bunker.room());
        interior.addAll(bunker.door());
        Set<ColonyPos> cuts = new HashSet<>();
        List<MineRound> rounds = new ArrayList<>();
        for (Mine mine : VillageColonyMod.MINES.all()) {
            cuts.addAll(mine.plannedCells());
            rounds.addAll(mine.graph().rounds());
        }
        Map<BlockPos, Block> fill = new LinkedHashMap<>();
        for (ColonyPos cell : bunker.shell()) {
            BlockPos at = MinecraftTypeAdapter.toBlockPos(cell);
            if (!available(world, at, cell, cuts, rounds)) {
                return false;
            }
            BlockState state = world.getBlockState(at);
            if (state.isOpaqueFullCube(world, at) && !(state.getBlock() instanceof FallingBlock)
                    && state.getFluidState().isEmpty()) {
                continue;
            }
            if (!state.isAir() && !state.isReplaceable() && !(state.getBlock() instanceof FluidBlock)
                    && !(state.getBlock() instanceof FallingBlock)) {
                return false;
            }
            Optional<Block> stone = MineShell.wallOutsidePassage(world, at, state);
            if (stone.isEmpty()) {
                return false;
            }
            fill.put(at, stone.get());
        }
        for (ColonyPos cell : interior) {
            BlockPos at = MinecraftTypeAdapter.toBlockPos(cell);
            if (!available(world, at, cell, cuts, rounds)) {
                return false;
            }
            BlockState state = world.getBlockState(at);
            if (!(state.isAir() || state.isReplaceable() || state.getBlock() instanceof FluidBlock
                    || MineRock.isRock(world, at, state))) {
                return false;
            }
        }
        for (var entry : fill.entrySet()) {
            world.setBlockState(entry.getKey(), entry.getValue().getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        for (ColonyPos cell : interior) {
            world.setBlockState(MinecraftTypeAdapter.toBlockPos(cell), Blocks.AIR.getDefaultState(),
                    Block.NOTIFY_LISTENERS);
        }
        Direction out = MinecraftTypeAdapter.toDirection(bunker.side());
        BlockPos lower = MinecraftTypeAdapter.toBlockPos(bunker.door().get(0));
        BlockState door = Blocks.OAK_DOOR.getDefaultState().with(DoorBlock.FACING, out);
        world.setBlockState(lower, door.with(DoorBlock.HALF, DoubleBlockHalf.LOWER), Block.NOTIFY_LISTENERS);
        world.setBlockState(lower.up(), door.with(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.NOTIFY_LISTENERS);
        world.setBlockState(MinecraftTypeAdapter.toBlockPos(bunker.torch()),
                Blocks.WALL_TORCH.getDefaultState().with(WallTorchBlock.FACING, out.getOpposite()), Block.NOTIFY_ALL);
        return true;
    }

    private static boolean available(ServerWorld world, BlockPos at, ColonyPos cell, Set<ColonyPos> cuts,
            List<MineRound> rounds) {
        return world.isInBuildLimit(at) && world.isChunkLoaded(at) && world.getBlockEntity(at) == null
                && !cuts.contains(cell) && rounds.stream().noneMatch(round -> round.contains(cell) || round.supports(cell))
                && !MineReturn.isVillageShell(world, at)
                && world.getBlockState(at).getHardness(world, at) >= 0
                && BlockProtection.mayBreak(world, at, world.getBlockState(at));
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
                if (world.isChunkLoaded(foot) && world.isChunkLoaded(head)
                        && matchesBed(world, old, slot)) {
                    world.setBlockState(head, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
                    world.setBlockState(foot, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
                    RESERVED.remove(head);
                    heads.add(head);
                    carried++;
                }
            }
        }
        if (heads.isEmpty()) {
            return 0;
        }
        for (Worker worker : VillageColonyMod.WORKERS.ofColony(mine.colonyId())) {
            if (world.getEntity(worker.villagerId()) instanceof VillagerEntity villager
                    && BedChoice.homeOf(world, villager).filter(heads::contains).isPresent()) {
                villager.getBrain().forget(net.minecraft.entity.ai.brain.MemoryModuleType.HOME);
            }
        }
        VillageColonyMod.LOGGER.info("VC_MINE_BUNKER_MOVE mine={} to={} beds={} rule=435", mine.id(),
                    deeper.wall(), carried);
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
        MineRefuge.guideChildren(world);
        long now = world.getTime();
        boolean check = lastCheck == Long.MIN_VALUE || now < lastCheck || now - lastCheck >= CHECK_EVERY;
        if (check) {
            lastCheck = now;
        }
        for (Mine mine : VillageColonyMod.MINES.all()) {
            if (mine.graph().bunkers().isEmpty()) {
                continue;
            }
            Optional<MineBunker> front = active(mine).filter(room -> loaded(world, room));
            if (check) {
                front.ifPresent(room -> carryBeds(world, mine, room));
            }
            front.ifPresent(room -> reserveBeds(world, room));
            for (MineBunker room : mine.graph().bunkers()) {
                if (loaded(world, room)) {
                    MineRefuge.closeDoor(world, room);
                }
            }
            int mouthY = MineEntrance.surfaceOf(world, mine.colonyId(), mine).y();
            for (Worker worker : VillageColonyMod.WORKERS.ofColony(mine.colonyId())) {
                if (worker.profession().filter(ProfessionType.MINER::equals).isPresent()
                        && world.getEntity(worker.villagerId()) instanceof VillagerEntity miner
                        && miner.isAlive() && !miner.isBaby() && !miner.isSleeping()
                        && MineWorkSites.idOf(mine.colonyId(), miner.getUuid()).equals(mine.id())) {
                    onShift(world, mine, miner, mouthY, check);
                }
            }
        }
    }

    private static void onShift(ServerWorld world, Mine mine, VillagerEntity miner, int mouthY, boolean check) {
        boolean inside = MineWalk.inside(mine, miner.getBlockPos());
        if (inside && MineRefuge.flee(world, mine, miner)) {
            return;
        }
        if (com.villagecolony.fabric.brain.WorkHours.isDayOff(world, miner)) {
            if (check) {
                MinerDayOff.goUp(world, mine, miner, mouthY);
            }
        } else if (inside && miner.getBlockY() <= mouthY - INSIDE
                && (check || BedChoice.homeOf(world, miner).filter(MineBunkers::isBunkerBed).isEmpty())) {
            bind(world, mine, miner);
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
        Optional<Integer> slot = freeSlot(world, mine, bunker);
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

    private static boolean matchesBed(ServerWorld world, MineBunker room, int slot) {
        BlockState head = world.getBlockState(MinecraftTypeAdapter.toBlockPos(room.bedHead(slot)));
        BlockState foot = world.getBlockState(MinecraftTypeAdapter.toBlockPos(room.bedFoot(slot)));
        Direction facing = MinecraftTypeAdapter.toDirection(room.side());
        return head.isOf(Blocks.RED_BED) && foot.isOf(Blocks.RED_BED)
                && head.get(BedBlock.PART) == BedPart.HEAD && foot.get(BedBlock.PART) == BedPart.FOOT
                && head.get(BedBlock.FACING) == facing && foot.get(BedBlock.FACING) == facing;
    }

    /** Reserva inclusive os lugares vagos contra a busca HOME do jogo (ADR-080). */
    private static void reserveBeds(ServerWorld world, MineBunker bunker) {
        var storage = world.getPointOfInterestStorage();
        for (int slot = 0; slot < MineBunker.BEDS; slot++) {
            BlockPos head = MinecraftTypeAdapter.toBlockPos(bunker.bedHead(slot));
            BlockPos foot = MinecraftTypeAdapter.toBlockPos(bunker.bedFoot(slot));
            if (world.getBlockState(head).isAir() && world.getBlockState(foot).isAir()
                    && world.getBlockState(head.down()).isSolidBlock(world, head.down())
                    && world.getBlockState(foot.down()).isSolidBlock(world, foot.down())) {
                placeBed(world, bunker, slot);
            }
            if (!matchesBed(world, bunker, slot)) {
                RESERVED.remove(head);
                continue;
            }
            RESERVED.add(head);
            if (storage.getFreeTickets(head) > 0) {
                storage.getPosition(type -> type.matchesKey(net.minecraft.world.poi.PointOfInterestTypes.HOME),
                        (type, at) -> at.equals(head), head, 1);
            }
        }
    }

    /** A primeira cama livre do bunker; sem nenhuma, o primeiro lugar vazio. */
    private static Optional<Integer> freeSlot(ServerWorld world, Mine mine, MineBunker bunker) {
        Set<BlockPos> occupied = new HashSet<>();
        for (Worker worker : VillageColonyMod.WORKERS.ofColony(mine.colonyId())) {
            if (world.getEntity(worker.villagerId()) instanceof VillagerEntity other) {
                BedChoice.homeOf(world, other).ifPresent(occupied::add);
            }
        }
        Optional<Integer> empty = Optional.empty();
        for (int slot = 0; slot < MineBunker.BEDS; slot++) {
            BlockPos head = MinecraftTypeAdapter.toBlockPos(bunker.bedHead(slot));
            BlockState state = world.getBlockState(head);
            if (matchesBed(world, bunker, slot)) {
                if (!occupied.contains(head) && (world.getPointOfInterestStorage().getFreeTickets(head) > 0
                        || RESERVED.contains(head))) {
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
        return com.villagecolony.fabric.brain.MineArea.isBunkerBed(pos);
    }

    private static boolean loaded(ServerWorld world, MineBunker bunker) {
        var axis = bunker.asGallery();
        int edge = bunker.plan().halfWidth + 1;
        for (int lane = -edge; lane <= edge; lane += edge * 2) {
            for (int row = 1; row <= bunker.plan().lastRow + 1; row += bunker.plan().lastRow) {
                if (!world.isChunkLoaded(MinecraftTypeAdapter.toBlockPos(axis.cell(bunker.wall(), row, lane, 0)))) {
                    return false;
                }
            }
        }
        return true;
    }

    static void clearAll() {
        DECIDED.clear();
        RESERVED.clear();
        lastCheck = Long.MIN_VALUE;
    }
}
