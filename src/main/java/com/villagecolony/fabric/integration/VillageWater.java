package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.world.ColonyDay;
import com.villagecolony.fabric.world.GeneratedVillages;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.AbstractSignBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FluidFillable;
import net.minecraft.block.LadderBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructureStart;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.chunk.Chunk;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * A água dos canteiros da vila gerada tem parede em todos os lados — Regra 722 (ADR-102). As peças de rua da savana e alguns
 * quintais trazem a fonte junto da terra arada, e a rua segue o relevo coluna por coluna: na encosta a fonte nasce um bloco
 * acima do vizinho e escorre. O lado aberto ganha chão do bioma, com apoio até {@value #FOOT} blocos abaixo. Onde a parede
 * cairia na rua ou na frente de uma porta, ou ficaria sem apoio, é a fonte que vira terra. A água que já escorreu seca sozinha.
 *
 * <p>A peça é fechada quando nasce, no próprio chunk ({@link #sealAtBirth}), e revista uma vez por dia da colônia
 * ({@link #pass}), o que pega o lado que ficou no chunk vizinho e o que foi aberto depois. A roça que a colônia constrói é da
 * irrigação do fazendeiro (Regra 31). O lado que o jogador abriu fica (Regra 334).
 */
public final class VillageWater {

    private static final String SYSTEM = "agua_da_vila";

    /** De quantos em quantos tiques um tanto das peças é revisto. */
    private static final int EVERY = 20;

    /** Quantas peças por passada. */
    private static final int PIECES = 8;

    /** Quantos blocos de apoio a parede desce, no máximo, até o chão. */
    static final int FOOT = 3;

    /** Quantos blocos abaixo do topo da coluna a fonte da rua é procurada. */
    private static final int BELOW_TOP = 2;

    /** As peças que faltam rever no dia da colônia. */
    private static final class Round {
        private long day = Long.MIN_VALUE;
        private Deque<PoolStructurePiece> left = new ArrayDeque<>();
    }

    private static final Map<UUID, Round> ROUNDS = new HashMap<>();

    static {
        ServerMemory.register(VillageWater.class, ROUNDS::clear);
    }

    private VillageWater() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            ServerWorld world = server.getOverworld();

            if (world.getTime() % EVERY != 0) {
                return;
            }

            for (Colony colony : List.copyOf(VillageColonyMod.COLONIES.all())) {
                if (colony.isActive() && colony.isAttended(world.getTime())) {
                    pass(world, colony);
                }
            }
        });
    }

    /** Uma passada: até {@value #PIECES} peças ainda não revistas hoje; a de chunk não carregado espera na fila. */
    static int pass(ServerWorld world, Colony colony) {
        Round round = ROUNDS.computeIfAbsent(colony.id(), ignored -> new Round());
        long today = ColonyDay.of(world);

        if (round.day != today) {
            round.day = today;
            round.left = new ArrayDeque<>(piecesOf(world, colony));
        }

        int closed = 0;

        for (int i = Math.min(PIECES, round.left.size()); i > 0; i--) {
            PoolStructurePiece piece = round.left.removeFirst();

            if (isLoaded(world, piece.getBoundingBox())) {
                for (BlockPos source : sourcesIn(world, piece.getBoundingBox(), isStreet(piece))) {
                    closed += close(world, source);
                }
            } else {
                round.left.addLast(piece);
            }
        }

        if (closed > 0) {
            VillageColonyMod.LOGGER.info("VC_VILLAGE_WATER colony={} closed={} rule=722", colony.id().toString().substring(0, 8),
                    closed);
        }

        return closed;
    }

    /** No fim da decoração do chunk: fecha as fontes das peças desta vila que caíram nele, sem sair dele. */
    static void sealAtBirth(WorldAccess world, Chunk chunk, StructureStart village) {
        BlockBox inside = new BlockBox(chunk.getPos().getStartX(), world.getBottomY(), chunk.getPos().getStartZ(),
                chunk.getPos().getEndX(), world.getTopY() - 1, chunk.getPos().getEndZ());

        for (var piece : village.getChildren()) {
            if (piece instanceof PoolStructurePiece pool && piece.getBoundingBox().intersects(inside)) {
                BlockBox box = piece.getBoundingBox();
                BlockBox here = new BlockBox(Math.max(box.getMinX(), inside.getMinX()), box.getMinY(),
                        Math.max(box.getMinZ(), inside.getMinZ()), Math.min(box.getMaxX(), inside.getMaxX()), box.getMaxY(),
                        Math.min(box.getMaxZ(), inside.getMaxZ()));

                for (BlockPos source : sourcesIn(world, here, isStreet(pool), inside::contains)) {
                    close(world, source, inside::contains);
                }
            }
        }
    }

    private static List<PoolStructurePiece> piecesOf(ServerWorld world, Colony colony) {
        List<PoolStructurePiece> pieces = new ArrayList<>();

        for (StructureStart start : GeneratedVillages.villagesReaching(world, colony.center().x() >> 4, colony.center().z() >> 4)) {
            for (var piece : start.getChildren()) {
                if (piece instanceof PoolStructurePiece pool) {
                    pieces.add(pool);
                }
            }
        }

        return pieces;
    }

    /** A peça que segue o relevo: a altura dela é a do chão de cada coluna, e não a da caixa. */
    private static boolean isStreet(PoolStructurePiece piece) {
        return piece.getPoolElement().getProjection() == StructurePool.Projection.TERRAIN_MATCHING;
    }

    private static boolean isLoaded(ServerWorld world, BlockBox box) {
        for (int x = (box.getMinX() - 1) >> 4; x <= (box.getMaxX() + 1) >> 4; x++) {
            for (int z = (box.getMinZ() - 1) >> 4; z <= (box.getMaxZ() + 1) >> 4; z++) {
                if (!world.isChunkLoaded(x, z)) {
                    return false;
                }
            }
        }

        return true;
    }

    static List<BlockPos> sourcesIn(ServerWorld world, BlockBox box, boolean surface) {
        return sourcesIn(world, box, surface, world::isChunkLoaded);
    }

    /** As fontes de canteiro da caixa: água parada com terra arada ao lado. Com {@code surface}, no topo de cada coluna. */
    private static List<BlockPos> sourcesIn(WorldAccess world, BlockBox box, boolean surface, Predicate<BlockPos> reach) {
        List<BlockPos> sources = new ArrayList<>();
        BlockPos.Mutable at = new BlockPos.Mutable();

        for (int x = box.getMinX(); x <= box.getMaxX(); x++) {
            for (int z = box.getMinZ(); z <= box.getMaxZ(); z++) {
                int top = surface ? world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z) - 1 : box.getMaxY();
                int bottom = surface ? top - BELOW_TOP : box.getMinY();

                for (int y = bottom; y <= top; y++) {
                    if (isSource(world.getBlockState(at.set(x, y, z))) && irrigates(world, at, reach)) {
                        sources.add(at.toImmutable());
                    }
                }
            }
        }

        return sources;
    }

    private static boolean isSource(BlockState state) {
        return state.isOf(Blocks.WATER) && state.getFluidState().isStill();
    }

    /** Se a água encosta em terra arada. */
    public static boolean irrigates(WorldAccess world, BlockPos water) {
        return irrigates(world, water, at -> true);
    }

    private static boolean irrigates(WorldAccess world, BlockPos water, Predicate<BlockPos> reach) {
        for (Direction side : Direction.Type.HORIZONTAL) {
            BlockPos beside = water.offset(side);

            if (reach.test(beside) && world.getBlockState(beside).isOf(Blocks.FARMLAND)) {
                return true;
            }
        }

        return false;
    }

    static int close(ServerWorld world, BlockPos source) {
        return close(world, source, world::isChunkLoaded);
    }

    /** Fecha os lados abertos desta fonte; devolve quantos blocos mudaram. */
    private static int close(WorldAccess world, BlockPos source, Predicate<BlockPos> reach) {
        Map<BlockPos, BlockState> walls = new LinkedHashMap<>();
        boolean dry = false;

        if (PlayerGround.isMarked(source.getX(), source.getZ())) {
            return 0;
        }

        for (Direction side : Direction.Type.HORIZONTAL) {
            BlockPos at = source.offset(side);

            if (!reach.test(at) || !leaks(world.getBlockState(at))) {
                continue;
            }
            if (PlayerGround.isMarked(at.getX(), at.getZ()) || EditLedger.isPlayers(at)) {
                return 0;
            }

            dry |= !wall(world, at, reach, walls);
        }

        BlockPos under = source.down();

        if (!dry && leaks(world.getBlockState(under))) {
            walls.put(under, Blocks.DIRT.getDefaultState());
        }
        if (dry) {
            walls.clear();
            walls.put(source, Blocks.DIRT.getDefaultState());
        }

        walls.forEach((at, state) -> {
            world.setBlockState(at, state, Block.NOTIFY_ALL);
            if (world instanceof ServerWorld server) {
                EditLedger.mod(server, at, state, SYSTEM); // Regra 345
            }
        });

        return walls.size();
    }

    /** Põe em {@code walls} a parede deste lado, com o apoio dela; falso quando ela não cabe ali. */
    private static boolean wall(WorldAccess world, BlockPos at, Predicate<BlockPos> reach, Map<BlockPos, BlockState> walls) {
        for (Direction side : Direction.Type.HORIZONTAL) {
            if (reach.test(at.offset(side)) && world.getBlockState(at.offset(side)).getBlock() instanceof DoorBlock) {
                return false;
            }
        }

        Block ground = VillageBiomes.foundationGroundAt(world, at);

        walls.put(at, (ground == Blocks.SAND ? Blocks.SANDSTONE : ground).getDefaultState());

        BlockPos foot = at.down();

        for (int depth = 0; leaks(world.getBlockState(foot)); depth++, foot = foot.down()) {
            if (depth == FOOT) {
                return false;
            }
            walls.put(foot, Blocks.DIRT.getDefaultState());
        }

        BlockState base = world.getBlockState(foot);

        // A parede não sobe na rua nem no piso de uma casa: só no chão, na terra arada do canteiro de baixo e na água dele.
        return base.isOf(Blocks.FARMLAND) || isSource(base) || (SiteSurroundings.isNaturalGround(base)
                && !base.isOf(Blocks.DIRT_PATH) && !StreetSurface.isStreetMaterial(base));
    }

    /** Se a água entra neste bloco: ar, planta e a própria água que corre. */
    private static boolean leaks(BlockState state) {
        if (!state.getFluidState().isEmpty()) {
            return !state.getFluidState().isStill() && state.isOf(Blocks.WATER);
        }

        Block block = state.getBlock();

        return !state.blocksMovement() && !(block instanceof FluidFillable) && !(block instanceof DoorBlock)
                && !(block instanceof AbstractSignBlock) && !(block instanceof LadderBlock);
    }
}
