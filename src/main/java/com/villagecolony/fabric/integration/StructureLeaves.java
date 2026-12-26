package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.world.TickCost;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.PlantBlock;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.StructureTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Folha natural não encosta em construção da vila — Regra 718 e ADR-100. Vale para obra e casa da colônia e para casa e
 * praça que nasceram com a vila, também debaixo da caixa de uma rua (Regra 756); só a rua não conta. Encostar é estar a um bloco, também na diagonal.
 *
 * <p>A árvore cresce como no jogo. A folha que nasceu é conferida no mesmo tique, e a que encosta sai, sem deixar item. A
 * que já estava lá sai numa varredura, uma construção por ciclo da colônia. Folha posta pelo jogador e folha que faz parte
 * da planta ficam.
 */
public final class StructureLeaves {

    /** As folhas que nasceram e ainda não foram conferidas. */
    private static final Deque<BlockPos> GROWN = new ArrayDeque<>();

    /** Colônia → as construções que faltam nesta volta da varredura. */
    private static final Map<UUID, Deque<BlockBox>> SWEEP = new HashMap<>();

    /** Planta → se ela tem folha. */
    private static final Map<ResourceId, Boolean> LEAFY = new HashMap<>();

    static {
        ServerMemory.register(StructureLeaves.class, () -> {
            GROWN.clear();
            SWEEP.clear();
            LEAFY.clear();
        });
    }

    private StructureLeaves() {
    }

    public static void register() {
        TickCost.onWorldTick(StructureLeaves.class, StructureLeaves::tick);
    }

    /** Um bloco mudou: se nasceu folha natural, ela entra na conferência deste tique. */
    static void changed(BlockPos pos, BlockState before, BlockState after) {
        if (after.getBlock() instanceof LeavesBlock && !(before.getBlock() instanceof LeavesBlock)
                && !BlockProtection.isPlayerPlaced(after)) {
            GROWN.add(pos.toImmutable());
        }
    }

    private static void tick(ServerWorld world) {
        if (GROWN.isEmpty() || !world.getRegistryKey().equals(World.OVERWORLD)) {
            return;
        }

        int removed = 0;

        for (int left = GROWN.size(); left > 0; left--) {
            removed += removeIfTouching(world, GROWN.poll()) ? 1 : 0;
        }

        if (removed > 0) {
            VillageColonyMod.LOGGER.info("VC_STRUCTURE_LEAVES source=growth removed={} rule=718", removed);
        }
    }

    /** Tira as folhas naturais encostadas na próxima construção da volta; a volta recomeça quando acaba. */
    public static int sweepNext(ServerWorld world, Colony colony) {
        Deque<BlockBox> boxes = SWEEP.computeIfAbsent(colony.id(), ignored -> new ArrayDeque<>());

        if (boxes.isEmpty()) {
            fill(world, colony, boxes);
        }

        BlockBox box = boxes.poll();

        if (box == null) {
            return 0;
        }

        int removed = 0;

        for (BlockPos at : BlockPos.iterate(box.getMinX() - 1, box.getMinY() - 1, box.getMinZ() - 1,
                box.getMaxX() + 1, box.getMaxY() + 1, box.getMaxZ() + 1)) {
            removed += removeIfTouching(world, at) ? 1 : 0;
        }

        if (removed > 0) {
            VillageColonyMod.LOGGER.info("VC_STRUCTURE_LEAVES source=sweep colony={} removed={} at={} {} {} rule=718",
                    colony.id().toString().substring(0, 8), removed, box.getMinX(), box.getMinY(), box.getMinZ());
        }

        return removed;
    }

    private static void fill(ServerWorld world, Colony colony, Deque<BlockBox> boxes) {
        for (Building building : VillageColonyMod.BUILDINGS.ofColony(colony.id())) {
            boxes.add(BlockBox.create(MinecraftTypeAdapter.toBlockPos(building.min()),
                    MinecraftTypeAdapter.toBlockPos(building.max())));
        }

        BlockPos center = MinecraftTypeAdapter.toBlockPos(colony.center());

        if (!world.isChunkLoaded(center)) {
            return;
        }

        var structures = world.getRegistryManager().get(RegistryKeys.STRUCTURE);

        for (StructureStart start : world.getStructureAccessor().getStructureStarts(new ChunkPos(center),
                structure -> structures.getEntry(structure).isIn(StructureTags.VILLAGE))) {
            for (StructurePiece piece : start.getChildren()) {
                String plan = VillageFarms.planOf(world, piece).map(ResourceId::path).orElse("");

                if (plan.contains("/houses/") || plan.contains("/town_centers/")) {
                    boxes.add(piece.getBoundingBox());
                }
            }
        }
    }

    private static boolean removeIfTouching(ServerWorld world, BlockPos at) {
        BlockState leaf = TreeShape.stateAt(world, at);

        if (leaf == null || !(leaf.getBlock() instanceof LeavesBlock) || BlockProtection.isPlayerPlaced(leaf)
                || !touchesStructure(world, at) || belongsToAPlan(world, at)) {
            return false;
        }

        world.setBlockState(at, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);

        return true;
    }

    private static boolean touchesStructure(ServerWorld world, BlockPos leaf) {
        for (BlockPos near : BlockPos.iterate(leaf.add(-1, -1, -1), leaf.add(1, 1, 1))) {
            BlockState state = TreeShape.stateAt(world, near);

            if (state != null && isBuilt(state) && (BlockProtection.isColonyBuilt(near)
                    || (BlockProtection.isVillageOriginal(world, near) && BlockProtection.isInVillageStructure(world, near)))) {
                return true;
            }
        }

        return false;
    }

    /** Bloco de construção: o ar, a planta, a folha e o chão natural dentro da caixa de uma casa não são. */
    private static boolean isBuilt(BlockState state) {
        return !state.isAir() && !state.isReplaceable() && !(state.getBlock() instanceof LeavesBlock)
                && !(state.getBlock() instanceof PlantBlock) && !LotGround.isNaturalGround(state);
    }

    /** Se a folha está dentro de uma construção cuja planta tem folha, como a árvore da praça da planície. */
    private static boolean belongsToAPlan(ServerWorld world, BlockPos at) {
        if (VillageColonyMod.BUILDINGS.at(MinecraftTypeAdapter.toColonyPos(at))
                .filter(building -> isLeafy(world, building.blueprint())).isPresent()
                || VillageColonyMod.CONSTRUCTIONS.all().stream().filter(project -> project.state().isOpen())
                        .map(Building::of).filter(open -> open.contains(MinecraftTypeAdapter.toColonyPos(at)))
                        .anyMatch(open -> isLeafy(world, open.blueprint()))) {
            return true;
        }

        if (!BlockProtection.isVillageOriginal(world, at)) {
            return false;
        }

        StructureStart village = world.getStructureAccessor().getStructureContaining(at, StructureTags.VILLAGE);

        return village != null && village.getChildren().stream().filter(piece -> piece.getBoundingBox().contains(at))
                .flatMap(piece -> VillageFarms.planOf(world, piece).stream()).anyMatch(plan -> isLeafy(world, plan));
    }

    private static boolean isLeafy(ServerWorld world, ResourceId plan) {
        return LEAFY.computeIfAbsent(plan, id -> StructureBlueprintReader.read(world, id)
                .filter(read -> read.materials().keySet().stream().anyMatch(block -> block.path().endsWith("_leaves")))
                .isPresent());
    }
}
