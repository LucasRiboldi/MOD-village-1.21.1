package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.coordination.SupplyException;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.world.PieceTemplates;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FallingBlock;
import net.minecraft.registry.tag.StructureTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructureStart;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Casa da vila não fica sem solo — Regra 304 (autor, 2026-11-16, jogo da 0.4.89: "casas não podem nascer sem solo, se
 * precisar preencha-o com blocos de solo do bioma"). No mundo já gerado, o Zelador (Regra 330) pega uma peça rígida da
 * vila ou uma construção pronta da colônia (Regra 356) por vez e preenche o vão logo abaixo da camada mais baixa dela,
 * coluna a coluna e de baixo para cima, com o chão firme do bioma, até o chão que já existe (no máximo {@link #DEPTH}
 * blocos). A geração faz o mesmo antes de pôr a peça ({@link PieceGround#found}).
 *
 * <p>O piso das casas do deserto é areia no molde: com um buraco embaixo ele cai, e a casa fica sem chão. Esse piso volta
 * em arenito, segurado por três camadas quando o buraco é fundo (Regra 639).
 */
public final class UnderPieceFill {

    /** Até quantos blocos abaixo da peça o vão é preenchido; mais fundo é buraco de verdade, e fica. */
    static final int DEPTH = 8;

    /** Quantos blocos o pedreiro põe por passada. */
    static final int BUDGET = 64;

    static {
        com.villagecolony.core.type.ServerMemory.register(UnderPieceFill.class, UnderPieceFill::clearAll);
    }

    private static final Map<UUID, Integer> NEXT = new HashMap<>();

    /** Por molde e camada, as posições do piso que são chão solto (a areia das casas do deserto) — Regra 639. */
    private static final Map<String, Map<ColonyPos, BlockState>> LOOSE_FLOORS = new HashMap<>();

    private UnderPieceFill() {
    }

    static void clearAll() {
        NEXT.clear();
        LOOSE_FLOORS.clear();
    }

    /**
     * Uma passada do Zelador: a próxima peça da vila ou construção pronta da colônia (Regra 356); diz quantos blocos pôs.
     */
    public static int pass(ServerWorld world, Colony colony) {
        List<PoolStructurePiece> pieces = rigidPiecesOf(world, colony);
        List<Building> buildings = VillageColonyMod.BUILDINGS.ofColony(colony.id()).stream().filter(Building::finished)
                .toList();
        int total = pieces.size() + buildings.size();

        for (int tries = 0; tries < total; tries++) {
            int next = NEXT.merge(colony.id(), 1, Integer::sum) % total;
            boolean piece = next < pieces.size();
            int filled = piece ? fill(world, pieces.get(next), BUDGET) : fillBuilding(world, buildings.get(next - pieces.size()),
                    BUDGET);

            if (filled > 0) {
                String where = piece ? pieces.get(next).getBoundingBox().getCenter().toShortString()
                        : buildings.get(next - pieces.size()).min().toString();

                Supplies.record(SupplyException.FOUNDATION_GROUND, colony.id(), "under the building", filled);
                VillageColonyMod.LOGGER.info("Colony {} filled {} blocks under the {} at {} (Regras 304 e 356)",
                        colony.id().toString().substring(0, 8), filled, piece ? "village piece" : "colony building", where);

                return filled;
            }
        }

        return 0;
    }

    /** As peças rígidas das vilas que o chunk do centro da colônia referencia. */
    private static List<PoolStructurePiece> rigidPiecesOf(ServerWorld world, Colony colony) {
        BlockPos center = MinecraftTypeAdapter.toBlockPos(colony.center());
        var registry = world.getRegistryManager().get(net.minecraft.registry.RegistryKeys.STRUCTURE);
        List<PoolStructurePiece> pieces = new ArrayList<>();

        for (StructureStart start : world.getStructureAccessor().getStructureStarts(new ChunkPos(center),
                structure -> registry.getEntry(structure).isIn(StructureTags.VILLAGE))) {
            for (StructurePiece piece : start.getChildren()) {
                if (piece instanceof PoolStructurePiece pool
                        && pool.getPoolElement().getProjection() == StructurePool.Projection.RIGID) {
                    pieces.add(pool);
                }
            }
        }

        return pieces;
    }

    /**
     * O vão sob a construção pronta da colônia: a fazenda posta em encosta não fica voando (Regra 356). Diz quantos blocos
     * pôs, até {@code budget}.
     */
    public static int fillBuilding(ServerWorld world, Building building, int budget) {
        BlockBox box = BlockBox.create(MinecraftTypeAdapter.toBlockPos(building.min()),
                MinecraftTypeAdapter.toBlockPos(building.max()));

        return fillUnder(world, box, box.getMinY(), Map.of(), budget);
    }

    /**
     * Preenche o vão sob a camada mais baixa desta peça, nas colunas em que ela tem bloco; diz quantos blocos pôs, até
     * {@code budget}.
     */
    static int fill(ServerWorld world, PoolStructurePiece piece, int budget) {
        BlockBox box = piece.getBoundingBox();

        return fillUnder(world, box, box.getMinY() + piece.getGroundLevelDelta() - 1, looseFloorOf(world, piece), budget);
    }

    /** As colunas em que o piso desta peça é chão solto no molde, com o bloco dele: caiu, tem de voltar (Regra 639). */
    private static Map<Long, BlockState> looseFloorOf(ServerWorld world, PoolStructurePiece piece) {
        int layer = piece.getGroundLevelDelta() - 1;
        Optional<Identifier> id = PieceTemplates.locationOf(piece.getPoolElement(), world.getRegistryManager());

        if (id.isEmpty()) {
            return Map.of();
        }

        Map<ColonyPos, BlockState> loose = LOOSE_FLOORS.computeIfAbsent(id.get() + "@" + layer, key -> {
            Map<ColonyPos, BlockState> found = new HashMap<>();
            world.getStructureTemplateManager().getTemplate(id.get()).ifPresent(template -> {
                for (BlueprintBlock block : StructureBlueprintReader.blocksOf(template)) {
                    if (block.offset().y() == layer) {
                        MinecraftTypeAdapter.toBlock(block.block()).filter(FallingBlock.class::isInstance)
                                .ifPresent(sand -> found.put(block.offset(), sand.getDefaultState()));
                    }
                }
            });

            return found;
        });

        StructurePlacementData placement = new StructurePlacementData().setRotation(piece.getRotation());
        Map<Long, BlockState> columns = new HashMap<>();
        loose.forEach((offset, state) -> {
            BlockPos at = StructureTemplate.transform(placement, MinecraftTypeAdapter.toBlockPos(offset)).add(piece.getPos());
            columns.put(ChunkPos.toLong(at.getX(), at.getZ()), state);
        });

        return columns;
    }

    /**
     * Preenche, de baixo para cima, o vão sob a camada {@code floor} da caixa nas colunas em que ela tem bloco ou perdeu o
     * piso de areia, com o bloco do bioma que não cai (Regra 363). Sobre um buraco fundo, o piso solto ganha só as camadas
     * que o seguram (Regra 639).
     */
    private static int fillUnder(ServerWorld world, BlockBox box, int floor, Map<Long, BlockState> loose, int budget) {
        int filled = 0;

        for (int x = box.getMinX(); x <= box.getMaxX() && filled < budget; x++) {
            for (int z = box.getMinZ(); z <= box.getMaxZ() && filled < budget; z++) {
                // O buraco do jogador fica (Regra 334).
                if (world.isChunkLoaded(x >> 4, z >> 4) && !PlayerGround.isMarked(x, z)) {
                    filled += fillColumn(world, new BlockPos(x, floor, z), loose.get(ChunkPos.toLong(x, z)));
                }
            }
        }

        return filled;
    }

    private static int fillColumn(ServerWorld world, BlockPos floor, @Nullable BlockState loose) {
        BlockState now = world.getBlockState(floor);
        boolean fallen = loose != null && isOpen(now);

        if (now.isAir() && !fallen) {
            return 0;
        }

        List<BlockPos> gap = new ArrayList<>();

        while (gap.size() < DEPTH && isOpen(world.getBlockState(floor.down(gap.size() + 1)))) {
            gap.add(floor.down(gap.size() + 1));
        }

        // Sem chão firme ao alcance, é buraco de verdade (mina, ravina) e fica; só o piso que cairia nele é segurado. O vão
        // da escada e da galeria da mina fica aberto (Regra 489), e o com alguém dentro espera (Regra 488).
        if (gap.size() == DEPTH || gap.stream().anyMatch(MineFlooding::isPassage)) {
            boolean falls = fallen || now.getBlock() instanceof FallingBlock;
            gap = falls ? gap.subList(0, Math.min(gap.size(), BiomeSoil.FIRM_LAYERS)) : List.of();
        }

        List<BlockPos> column = new ArrayList<>(gap.reversed());

        if (fallen) {
            column.add(floor);
        }

        if (column.isEmpty() || column.stream().anyMatch(MineFlooding::isPassage)
                || FillRoom.isOccupied(world, floor.getX(), column.getFirst().getY(), column.getLast().getY(), floor.getZ())) {
            return 0;
        }

        BlockState fill = BiomeSoil.fillUnder(world, floor, fallen ? loose : now, Blocks.AIR.getDefaultState());

        for (BlockPos at : column) {
            world.setBlockState(at, fill, Block.NOTIFY_LISTENERS);
            EditLedger.mod(world, at, fill, "vao_casas"); // Regra 345
        }

        return column.size();
    }

    private static boolean isOpen(BlockState state) {
        return (state.isAir() || state.isReplaceable()) && state.getFluidState().isEmpty();
    }
}
