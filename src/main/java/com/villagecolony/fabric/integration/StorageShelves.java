package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.coordination.BlockReserve;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.enums.ChestType;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * As prateleiras do armazém — Regras 433 e 648. No armazém pronto, cada baú ganha outro em cima, até {@link #LEVELS} de altura,
 * um por ciclo, com o baú pronto do estoque ou oito tábuas. O quadro na frente mostra o item que o baú mais guarda.
 */
final class StorageShelves {

    /** Alturas de baú no armazém. */
    static final int LEVELS = 5;

    /** O nome que separa o quadro da prateleira do quadro de ofício ({@link ChestMarker}) e do quadro do jogador. */
    private static final String TAG = "villagecolony:shelf";

    private static final int PLANKS_PER_CHEST = 8;

    private static final List<Item> PLANKS = List.of(
            Items.OAK_PLANKS, Items.SPRUCE_PLANKS, Items.BIRCH_PLANKS, Items.JUNGLE_PLANKS, Items.ACACIA_PLANKS,
            Items.DARK_OAK_PLANKS, Items.MANGROVE_PLANKS, Items.CHERRY_PLANKS);

    private StorageShelves() {
    }

    /** Um passo por ciclo: no máximo um baú novo, e os quadros em dia. */
    static void step(ServerWorld world, Colony colony) {
        boolean stacked = false;

        for (Building building : VillageColonyMod.BUILDINGS.ofColony(colony.id())) {
            if (!building.finished() || !isStorage(building.blueprint())) {
                continue;
            }

            for (BlockPos at : BlockPos.iterate(MinecraftTypeAdapter.toBlockPos(building.min()),
                    MinecraftTypeAdapter.toBlockPos(building.max()))) {
                if (!world.isChunkLoaded(at) || !world.getBlockState(at).isOf(Blocks.CHEST)) {
                    continue;
                }

                BlockPos chest = at.toImmutable();
                label(world, chest);

                if (!stacked && mayStack(world, building, chest)) {
                    stacked = stack(world, colony, chest);
                }
            }
        }
    }

    /** Os baús dos armazéns prontos da vila, na ordem deles (Regra 834). */
    static Set<ColonyPos> chestsOf(UUID colonyId, Collection<ColonyPos> chests) {
        List<Building> storages = VillageColonyMod.BUILDINGS.ofColony(colonyId).stream()
                .filter(building -> building.finished() && isStorage(building.blueprint())).toList();
        Set<ColonyPos> inside = new LinkedHashSet<>();
        chests.stream().filter(at -> storages.stream().anyMatch(storage -> storage.contains(at))).forEach(inside::add);

        return inside;
    }

    private static boolean isStorage(ResourceId id) {
        return ColonyModels.isColonyModel(id)
                && (id.path().endsWith("/storage_small") || id.path().endsWith("/storage_majest"));
    }

    /** Se cabe um baú em cima: ar dentro do armazém, abaixo do teto, com menos de {@link #LEVELS} na pilha. */
    private static boolean mayStack(ServerWorld world, Building storage, BlockPos chest) {
        BlockPos above = chest.up();
        int below = 1;

        while (below < LEVELS && world.getBlockState(chest.down(below)).isOf(Blocks.CHEST)) {
            below++;
        }

        return below < LEVELS && above.getY() < storage.max().y() && world.getBlockState(above).isAir();
    }

    private static boolean stack(ServerWorld world, Colony colony, BlockPos chest) {
        List<ColonyPos> chests = ColonyChests.nearestFirst(world, colony.id(), MinecraftTypeAdapter.toColonyPos(chest));

        if (!pay(world, chests)) {
            return false;
        }

        BlockState state = Blocks.CHEST.getDefaultState()
                .with(ChestBlock.FACING, world.getBlockState(chest).get(ChestBlock.FACING))
                .with(ChestBlock.CHEST_TYPE, ChestType.SINGLE);
        world.setBlockState(chest.up(), state, Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
        VillageColonyMod.LOGGER.info("VC_STORAGE_SHELF colony={} at={} rule=433",
                colony.id().toString().substring(0, 8), chest.up().toShortString());

        return true;
    }

    private static boolean pay(ServerWorld world, List<ColonyPos> chests) {
        if (ColonyChests.withdraw(world, chests, Items.CHEST, 1) == 1) {
            return true;
        }

        for (Item planks : PLANKS) {
            // Só com a reserva da tábua (Regra 625) intacta: a prateleira não disputa a tábua da casa.
            if (ColonyChests.countIn(world, chests, planks) >= PLANKS_PER_CHEST + BlockReserve.reserveOf(ResourceType.OAK_PLANKS)) {
                return ColonyChests.withdraw(world, chests, planks, PLANKS_PER_CHEST) == PLANKS_PER_CHEST;
            }
        }

        return false;
    }

    private static void label(ServerWorld world, BlockPos chest) {
        Optional<Item> main = world.getBlockEntity(chest) instanceof Inventory inventory
                ? StockDepots.countOf(inventory).entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey)
                : Optional.empty();

        if (main.isEmpty() || ChestMarker.professionAt(world, chest).isPresent()) {
            return;
        }

        Direction front = world.getBlockState(chest).get(ChestBlock.FACING);
        BlockPos at = chest.offset(front);
        List<ItemFrameEntity> frames = world.getEntitiesByClass(ItemFrameEntity.class, new Box(at),
                frame -> frame.getHorizontalFacing() == front && frame.getAttachedBlockPos().equals(at));
        ItemStack shown = new ItemStack(main.get());

        if (!frames.isEmpty()) {
            ItemFrameEntity frame = frames.getFirst();

            if (isOurs(frame) && !frame.getHeldItemStack().isOf(main.get())) {
                frame.setHeldItemStack(shown);
            }

            return;
        }

        ItemFrameEntity frame = new ItemFrameEntity(world, at, front);

        if (world.getBlockState(at).isAir() && frame.canStayAttached()) {
            frame.setHeldItemStack(shown, false);
            frame.setInvulnerable(true);
            frame.setCustomName(Text.literal(TAG));
            world.spawnEntity(frame);
        }
    }

    private static boolean isOurs(ItemFrameEntity frame) {
        return frame.getCustomName() != null && TAG.equals(frame.getCustomName().getString());
    }
}
