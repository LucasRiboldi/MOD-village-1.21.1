package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineBunker;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.EditLedger;
import com.villagecolony.fabric.integration.MineMouths;
import com.villagecolony.fabric.integration.PublicChests;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FluidBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * O bunker fica livre — Regra 557 (autor, 2026-12-19: "não podem ser postos blocos dentro do bunker"). A terra e a pedra
 * bruta que entopem a sala, a porta ou a frente dela saem para os baús da vila; o que é móvel ou bloco trabalhado fica. A
 * porta que sumiu volta, e o furo ou a água na casca vira parede de novo (Regra 607). O vão do arco tem o mesmo cuidado
 * (Regra 604). E o encalhado que acordou lá dentro e tem caminho até o salão é solto, em vez de cavar.
 */
final class MineBunkerCare {

    /** Quem volta a encalhar no bunker antes disto segue pela fuga de sempre. */
    private static final long LET_GO_AGAIN = 1_200;

    private static final Map<UUID, Long> LET_GO = new HashMap<>();

    static {
        ServerMemory.register(MineBunkerCare.class, LET_GO::clear);
    }

    private MineBunkerCare() {
    }

    /** Tira o entulho do vão de cada arco desta colônia (Regra 604). */
    static void keepArchways(ServerWorld world, UUID colonyId) {
        MineMouths.of(colonyId).forEach((mouth, descent) -> {
            for (BlockPos at : MineMouths.archway(mouth, descent)) {
                if (world.isChunkLoaded(at) && isRubble(world.getBlockState(at))) {
                    haulAway(world, colonyId, at, "arco_mina");
                    VillageColonyMod.LOGGER.info("VC_MINE_ARCH colony={} cleared={} rule=604", colonyId, at.toShortString());
                }
            }
        });
    }

    /** Fecha a casca aberta e seca a sala: a água sai depois que a parede está de pé (Regra 607). */
    private static int closeShell(ServerWorld world, MineBunker bunker) {
        int closed = 0;

        for (ColonyPos cell : bunker.shell()) {
            BlockPos at = MinecraftTypeAdapter.toBlockPos(cell);
            BlockState state = world.getBlockState(at);

            if (state.isAir() || state.getBlock() instanceof FluidBlock) {
                BlockState wall = MineShell.stoneAt(at).getDefaultState();
                world.setBlockState(at, wall);
                EditLedger.mod(world, at, wall, "bunker"); // Regra 345
                closed++;
            }
        }
        for (ColonyPos cell : bunker.room()) {
            BlockPos at = MinecraftTypeAdapter.toBlockPos(cell);

            if (world.getBlockState(at).getBlock() instanceof FluidBlock) {
                world.setBlockState(at, Blocks.AIR.getDefaultState());
            }
        }

        return closed;
    }

    /** Tira o entulho, repõe a porta e fecha a casca. Chamado com a sala carregada. */
    static void keep(ServerWorld world, Mine mine, MineBunker bunker) {
        List<ColonyPos> cells = new ArrayList<>(bunker.door());
        cells.addAll(bunker.room());
        cells.add(bunker.wall());
        cells.add(new ColonyPos(bunker.wall().x(), bunker.wall().y() + 1, bunker.wall().z()));
        int cleared = 0;

        for (ColonyPos cell : cells) {
            BlockPos at = MinecraftTypeAdapter.toBlockPos(cell);

            if (world.isChunkLoaded(at) && isRubble(world.getBlockState(at))) {
                haulAway(world, mine.colonyId(), at, "bunker");
                cleared++;
            }
        }

        boolean door = restoreDoor(world, bunker);
        int closed = closeShell(world, bunker);

        if (cleared > 0 || closed > 0 || door) {
            VillageColonyMod.LOGGER.info("VC_MINE_BUNKER_CARE mine={} at={} cleared={} closed={} door={} rule=557",
                    mine.id(), bunker.wall(), cleared, closed, door);
        }
    }

    /** Se o encalhado está no bunker da mina dele e dá para andar até o salão: então ele não está preso. */
    static boolean hasWayOut(ServerWorld world, UUID workerId, BlockPos feet) {
        Long last = LET_GO.get(workerId);

        if (last != null && world.getTime() - last < LET_GO_AGAIN && world.getTime() >= last) {
            return false;
        }

        boolean open = VillageColonyMod.WORKERS.find(workerId)
                .flatMap(worker -> MineWorkSites.forWorker(worker.colonyId(), workerId))
                .filter(mine -> MineWalk.inRoom(mine, feet) && mine.graph().bunkers().stream()
                        .filter(bunker -> bunker.contains(MinecraftTypeAdapter.toColonyPos(feet)))
                        .anyMatch(bunker -> MineWalk.toward(world, mine, feet,
                                MinecraftTypeAdapter.toBlockPos(bunker.wall())).isPresent()))
                .isPresent();

        if (open) {
            LET_GO.put(workerId, world.getTime());
        }

        return open;
    }

    private static boolean isRubble(BlockState state) {
        return WorldTerrain.isNaturalGround(state) || state.isOf(Blocks.COBBLESTONE)
                || state.isOf(Blocks.COBBLED_DEEPSLATE);
    }

    private static void haulAway(ServerWorld world, UUID colonyId, BlockPos at, String system) {
        List<ItemStack> drops = Block.getDroppedStacks(world.getBlockState(at), world, at, null, null, ItemStack.EMPTY);

        world.setBlockState(at, Blocks.AIR.getDefaultState());
        EditLedger.mod(world, at, Blocks.AIR.getDefaultState(), system); // Regra 345

        for (ItemStack drop : drops) {
            int left = PublicChests.store(world, colonyId, at, drop.getItem(), drop.getCount());

            if (left > 0) {
                world.spawnEntity(new ItemEntity(world, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5,
                        drop.copyWithCount(left)));
            }
        }
    }

    private static boolean restoreDoor(ServerWorld world, MineBunker bunker) {
        BlockPos lower = MinecraftTypeAdapter.toBlockPos(bunker.door().get(0));

        if (!world.getBlockState(lower).isAir() || !world.getBlockState(lower.up()).isAir()
                || BuilderApproach.passable(world, lower.down())) {
            return false;
        }

        placeDoor(world, bunker);
        EditLedger.mod(world, lower, world.getBlockState(lower), "bunker"); // Regra 345

        return true;
    }

    /** A porta de carvalho, com as costas para o salão. */
    static void placeDoor(ServerWorld world, MineBunker bunker) {
        BlockPos lower = MinecraftTypeAdapter.toBlockPos(bunker.door().get(0));
        BlockState door = Blocks.OAK_DOOR.getDefaultState()
                .with(DoorBlock.FACING, MinecraftTypeAdapter.toDirection(bunker.side()));

        world.setBlockState(lower, door.with(DoorBlock.HALF, DoubleBlockHalf.LOWER), Block.NOTIFY_LISTENERS);
        world.setBlockState(lower.up(), door.with(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.NOTIFY_LISTENERS);
    }
}
