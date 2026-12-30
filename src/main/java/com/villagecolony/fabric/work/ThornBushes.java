package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.EditLedger;
import com.villagecolony.fabric.integration.VillageRoad;
import com.villagecolony.fabric.world.GeneratedVillages;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * O arbusto de fruta doce que fere quem mora na vila — Regra 792. O Zelador tira o que encosta em construção ou rua. O que
 * prende um aldeão, filhote ou adulto, sai na mesma hora. O arbusto que o jogador plantou fica.
 */
final class ThornBushes {

    /** Quanto uma varredura espera depois de dar a volta na vila. */
    static final int REST = 6_000;

    /** Quantos arbustos saem por passada. */
    static final int BUDGET = 8;

    /** A distância que conta como encostado. */
    private static final int TOUCH = 1;

    private static final Map<UUID, Long> NEXT = new HashMap<>();

    static {
        ServerMemory.register(ThornBushes.class, NEXT::clear);
    }

    private ThornBushes() {
    }

    /** Um pedaço da volta na vila; diz quantos arbustos saíram. */
    static int pass(ServerWorld world, Colony colony) {
        Optional<VillageBounds> bounds = colony.bounds();
        long now = world.getTime();

        if (bounds.isEmpty() || now < NEXT.getOrDefault(colony.id(), Long.MIN_VALUE)) {
            return 0;
        }

        UUID sweep = new UUID(colony.id().getMostSignificantBits() ^ 792L, colony.id().getLeastSignificantBits());
        List<BlockBox> boxes = boxesOf(world, colony);
        List<BlockPos> found = new ArrayList<>();

        VillageSpiralSweep.next(sweep, bounds.get(), colony.center().y(), TOUCH, column -> true, column -> {
            WildHarvest.footIn(world, column).filter(at -> touches(world, boxes, at)).ifPresent(found::add);

            return found.size() >= BUDGET ? Optional.of(column) : Optional.empty();
        });

        if (VillageSpiralSweep.pausedAt(sweep).isEmpty()) {
            NEXT.put(colony.id(), now + REST);
        }

        int removed = 0;

        for (BlockPos at : found) {
            removed += remove(world, at, "wall or street") ? 1 : 0;
        }

        return removed;
    }

    /** O arbusto em volta de cada aldeão desta colônia que está dentro de um. */
    static int freeTheCaught(ServerWorld world, Colony colony) {
        int removed = 0;

        for (VillagerEntity villager : colony.bounds().map(bounds -> world.getEntitiesByClass(VillagerEntity.class,
                new Box(bounds.minX(), world.getBottomY(), bounds.minZ(), bounds.maxX() + 1, world.getTopY(), bounds.maxZ() + 1),
                VillagerEntity::isAlive)).orElse(List.of())) {
            Box body = villager.getBoundingBox();

            for (BlockPos at : BlockPos.iterate(BlockPos.ofFloored(body.minX, body.minY, body.minZ),
                    BlockPos.ofFloored(body.maxX, body.maxY, body.maxZ))) {
                removed += remove(world, at.toImmutable(), "villager inside") ? 1 : 0;
            }
        }

        return removed;
    }

    static boolean touches(ServerWorld world, List<BlockBox> boxes, BlockPos at) {
        if (!world.getBlockState(at).isOf(Blocks.SWEET_BERRY_BUSH)) {
            return false;
        }

        for (BlockBox box : boxes) {
            if (at.getX() >= box.getMinX() - TOUCH && at.getX() <= box.getMaxX() + TOUCH
                    && at.getZ() >= box.getMinZ() - TOUCH && at.getZ() <= box.getMaxZ() + TOUCH) {
                return true;
            }
        }

        for (BlockPos near : BlockPos.iterate(at.add(-TOUCH, -2, -TOUCH), at.add(TOUCH, 0, TOUCH))) {
            if (VillageRoad.isPathBlock(world.getBlockState(near))) {
                return true;
            }
        }

        return false;
    }

    private static boolean remove(ServerWorld world, BlockPos at, String why) {
        if (!world.getBlockState(at).isOf(Blocks.SWEET_BERRY_BUSH) || EditLedger.isPlayers(at)) {
            return false;
        }

        world.setBlockState(at, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
        EditLedger.mod(world, at, Blocks.AIR.getDefaultState(), "arbusto"); // Regra 345
        VillageColonyMod.LOGGER.info("VC_THORN_BUSH at={} why={} rule=792", at.toShortString().replace(" ", ""),
                why.replace(' ', '_'));

        return true;
    }

    private static List<BlockBox> boxesOf(ServerWorld world, Colony colony) {
        BlockPos hub = MinecraftTypeAdapter.toBlockPos(colony.center());
        List<BlockBox> boxes = new ArrayList<>(GeneratedVillages.structuresAt(world, hub.getX(), hub.getZ()));

        for (Building building : VillageColonyMod.BUILDINGS.ofColony(colony.id())) {
            boxes.add(BlockBox.create(MinecraftTypeAdapter.toBlockPos(building.min()),
                    MinecraftTypeAdapter.toBlockPos(building.max())));
        }

        return boxes;
    }
}
