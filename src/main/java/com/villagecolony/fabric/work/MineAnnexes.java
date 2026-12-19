package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.ColonyEdits;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineAnnex;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.construction.model.MineVolume;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.MineFlooding;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.StructureTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * A mina absorve a estrutura que ela toca — Regra 558, ADR-087. Cada peça gerada pelo jogo (corredor de mina abandonada,
 * sala de fortaleza, câmara) e cada masmorra encostada na passagem vira um trecho do mapa da mina, peça por peça, até o
 * limite da área da mina. O vão do trecho que dá para caverna ou para fora da área fecha com a pedra da casca (Regra 427).
 */
final class MineAnnexes {

    /** O trecho começa a esta distância da altura da boca: estrutura de superfície não é da mina. */
    static final int BELOW_MOUTH = 5;

    /** Do gerador até a parede da masmorra: ela tem 2 ou 3 blocos livres para cada lado. */
    private static final int DUNGEON_WALL = 3;

    /** O vão da masmorra acima do gerador. */
    private static final int DUNGEON_TOP = 3;

    /** Blocos de pedregulho, em cada lado, que bastam para dizer que aquele plano é a parede, com as entradas abertas. */
    private static final int DUNGEON_WALL_BLOCKS = 5;

    private record Area(MineShaft shaft, int stages, ColonyPos low, ColonyPos high) {
    }

    private static final Map<Mine, Area> AREAS = new WeakHashMap<>();

    /** As peças geradas não mudam: cada pedaço do mapa é lido uma vez por sessão. */
    private static final Map<Long, List<MineAnnex>> PIECES = new HashMap<>();

    static {
        ServerMemory.register(MineAnnexes.class, MineAnnexes::clear);
    }

    private MineAnnexes() {
    }

    static void clear() {
        AREAS.clear();
        PIECES.clear();
    }

    /**
     * Absorve toda peça encostada numa destas células.
     *
     * @return quantos trechos novos a mina ganhou
     */
    static int touch(ServerWorld world, Mine mine, Collection<BlockPos> cells) {
        Set<Long> chunks = new HashSet<>();
        for (BlockPos cell : cells) {
            for (int dx = -1; dx <= 1; dx += 2) {
                for (int dz = -1; dz <= 1; dz += 2) {
                    chunks.add(ChunkPos.toLong(ChunkSectionPos.getSectionCoord(cell.getX() + dx),
                            ChunkSectionPos.getSectionCoord(cell.getZ() + dz)));
                }
            }
        }

        Area area = area(mine);
        int absorbed = 0;
        for (long chunk : chunks) {
            ChunkPos at = new ChunkPos(chunk);
            if (!world.isChunkLoaded(at.x, at.z)) {
                continue;
            }
            List<MineAnnex> found = new ArrayList<>(pieces(world, at));
            found.addAll(dungeonsAround(world, at));
            for (MineAnnex piece : found) {
                Optional<MineAnnex> inside = piece.within(area.low(), area.high());
                if (inside.isPresent() && touches(inside.get(), cells) && mine.graph().recordAnnex(inside.get())) {
                    absorbed++;
                    int walls = closeTheEdge(world, area, inside.get());
                    VillageColonyMod.LOGGER.info("VC_MINE_ANNEX mine={} min={} max={} walls={} total={} rule=558",
                            mine.id().toString().substring(0, 8), inside.get().min(), inside.get().max(), walls,
                            mine.graph().annexes().size());
                }
            }
        }
        return absorbed;
    }

    private static boolean touches(MineAnnex piece, Collection<BlockPos> cells) {
        for (BlockPos cell : cells) {
            if (piece.reaches(cell.getX(), cell.getY(), cell.getZ(), 1)) {
                return true;
            }
        }
        return false;
    }

    /** A caixa do plano da mina, só debaixo da terra. */
    private static Area area(Mine mine) {
        int stages = mine.graph().previousStages().size();
        Area known = AREAS.get(mine);
        if (known != null && known.stages() == stages && known.shaft().equals(mine.shaft())) {
            return known;
        }
        MineVolume plan = MineVolume.of(mine);
        int mouth = Math.max(mine.shaft().entry().y(), mine.graph().previousStages().stream()
                .mapToInt(stage -> stage.entry().y()).max().orElse(Integer.MIN_VALUE));
        ColonyPos high = new ColonyPos(plan.high().x(), Math.min(plan.high().y(), mouth - BELOW_MOUTH), plan.high().z());
        Area area = new Area(mine.shaft(), stages, plan.low(), high);
        AREAS.put(mine, area);
        return area;
    }

    /** As peças de estrutura gerada que passam por este pedaço do mapa. A vila não conta: é a casa deles. */
    private static List<MineAnnex> pieces(ServerWorld world, ChunkPos chunk) {
        List<MineAnnex> known = PIECES.get(chunk.toLong());
        if (known != null) {
            return known;
        }
        List<MineAnnex> boxes = new ArrayList<>();
        var registry = world.getRegistryManager().get(RegistryKeys.STRUCTURE);
        for (StructureStart start : world.getStructureAccessor().getStructureStarts(chunk,
                structure -> !registry.getEntry(structure).isIn(StructureTags.VILLAGE))) {
            for (StructurePiece piece : start.getChildren()) {
                BlockBox box = piece.getBoundingBox();
                if (box.intersectsXZ(chunk.getStartX(), chunk.getStartZ(), chunk.getEndX(), chunk.getEndZ())) {
                    boxes.add(new MineAnnex(new ColonyPos(box.getMinX(), box.getMinY(), box.getMinZ()),
                            new ColonyPos(box.getMaxX(), box.getMaxY(), box.getMaxZ())));
                }
            }
        }
        List<MineAnnex> found = List.copyOf(boxes);
        PIECES.put(chunk.toLong(), found);
        return found;
    }

    /** A masmorra não é estrutura registrada pelo jogo: ela se acha pelo gerador de monstros, fora de qualquer peça. */
    private static List<MineAnnex> dungeonsAround(ServerWorld world, ChunkPos chunk) {
        List<MineAnnex> rooms = new ArrayList<>();
        for (ChunkPos near : ChunkPos.stream(chunk, 1).toList()) {
            if (!world.isChunkLoaded(near.x, near.z)) {
                continue;
            }
            for (BlockEntity entity : world.getChunk(near.x, near.z).getBlockEntities().values()) {
                BlockPos at = entity.getPos();
                if (entity instanceof MobSpawnerBlockEntity && pieces(world, near).stream()
                        .noneMatch(piece -> piece.contains(at.getX(), at.getY(), at.getZ()))) {
                    int alongX = dungeonHalf(world, at, Direction.EAST);
                    int alongZ = dungeonHalf(world, at, Direction.SOUTH);
                    rooms.add(new MineAnnex(MinecraftTypeAdapter.toColonyPos(at.add(-alongX, 0, -alongZ)),
                            MinecraftTypeAdapter.toColonyPos(at.add(alongX, DUNGEON_TOP, alongZ))));
                }
            }
        }
        return rooms;
    }

    /** Quantos blocos livres a masmorra tem do gerador até a parede, neste eixo. */
    private static int dungeonHalf(ServerWorld world, BlockPos spawner, Direction along) {
        int wall = 0;
        for (Direction side : List.of(along, along.getOpposite())) {
            for (int across = -2; across <= 2; across++) {
                for (int up = 0; up < DUNGEON_TOP; up++) {
                    BlockState state = world.getBlockState(spawner.offset(side, DUNGEON_WALL)
                            .offset(along.rotateYClockwise(), across).up(up));
                    if (state.isOf(Blocks.COBBLESTONE) || state.isOf(Blocks.MOSSY_COBBLESTONE)) {
                        wall++;
                    }
                }
            }
        }
        return wall >= 2 * DUNGEON_WALL_BLOCKS ? DUNGEON_WALL - 1 : DUNGEON_WALL;
    }

    /** Fecha o vão do trecho que dá para caverna, líquido ou peça fora da área da mina. */
    private static int closeTheEdge(ServerWorld world, Area area, MineAnnex annex) {
        int walls = 0;
        for (BlockPos cell : BlockPos.iterate(MinecraftTypeAdapter.toBlockPos(annex.min()),
                MinecraftTypeAdapter.toBlockPos(annex.max()))) {
            if (world.getBlockState(cell).isOpaqueFullCube(world, cell)) {
                continue; // o trilho e a cerca deixam passar, o cubo cheio já fecha
            }
            for (Direction face : Direction.values()) {
                BlockPos out = cell.offset(face);
                if (annex.contains(out.getX(), out.getY(), out.getZ()) || !isOpen(world, out)
                        || MineFlooding.isPassage(out) || isOtherPiece(world, area, out)) {
                    continue;
                }
                var stone = MineShell.wallOutsidePassage(world, out, world.getBlockState(out));
                if (stone.isPresent()) {
                    ColonyEdits.remember(MinecraftTypeAdapter.toColonyPos(out));
                    world.setBlockState(out, stone.get().getDefaultState());
                    walls++;
                }
            }
        }
        return walls;
    }

    /** Se aqui continua a estrutura, dentro da área da mina: ela será absorvida quando o mineiro chegar. */
    private static boolean isOtherPiece(ServerWorld world, Area area, BlockPos at) {
        return at.getX() >= area.low().x() && at.getX() <= area.high().x()
                && at.getY() >= area.low().y() && at.getY() <= area.high().y()
                && at.getZ() >= area.low().z() && at.getZ() <= area.high().z()
                && pieces(world, new ChunkPos(at)).stream()
                        .anyMatch(piece -> piece.contains(at.getX(), at.getY(), at.getZ()));
    }

    private static boolean isOpen(ServerWorld world, BlockPos at) {
        if (!world.isInBuildLimit(at) || !world.isChunkLoaded(at)) {
            return false;
        }
        BlockState state = world.getBlockState(at);
        return state.isAir() || state.isReplaceable() || !state.getFluidState().isEmpty();
    }
}
