package com.villagecolony.fabric.work;

import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.content.ModContent;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.BlockState;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * O fundidor funde ao lado da forja — Regra 532 (autor, 2026-12-18, revisão das bancadas, fundidor A): havendo a
 * forja do mod ao alcance, ele anda até ela e só funde ali, com o fogo dela aceso enquanto funde. Vale a mesma ida da
 * bancada do artesão ({@link CraftStation.Approach}, Regra 530): segue enquanto chega mais perto e, depois de 10 s sem
 * se aproximar, funde onde está até o fim da tarefa. Sem forja, funde onde está (Regra 263).
 */
final class SmelterForge {

    static {
        ServerMemory.register(SmelterForge.class, SmelterForge::clearAll);
    }

    /** Quanto o fogo fica aceso depois da última peça. */
    static final int GLOW_TICKS = 100;

    private static final Map<UUID, CraftStation.Approach> APPROACHES = new HashMap<>();

    private static final Map<BlockPos, Long> LIT_UNTIL = new HashMap<>();

    private SmelterForge() {
    }

    /** Uma tarefa nova: a forja é procurada de novo. */
    static void start(UUID workerId) {
        APPROACHES.remove(workerId);
    }

    /**
     * Um tique de fundição: se ele funde agora. Com o aldeão fora da memória do mundo, funde onde está.
     *
     * @param near de onde a forja é procurada (o baú dele)
     */
    static boolean atForge(ServerWorld world, UUID workerId, BlockPos near) {
        if (!(world.getEntity(workerId) instanceof VillagerEntity smelter)) {
            return true;
        }

        CraftStation.Approach approach = APPROACHES.computeIfAbsent(workerId, id -> new CraftStation.Approach(
                CraftStation.modBench(world, ProfessionType.SMELTER, near).orElse(null)));
        BlockPos forge = approach.bench();

        if (forge == null) {
            return true;
        }

        boolean here = smelter.getBlockPos().isWithinDistance(forge.toCenterPos(), WorkTargets.DEFAULT_ARRIVAL + 1.0);

        if (approach.craftHere(here, Math.sqrt(smelter.getBlockPos().getSquaredDistance(forge)))) {
            if (here) {
                light(world, forge);
            }

            return true;
        }

        WorkTargets.set(workerId, forge, WorkTargets.DEFAULT_ARRIVAL);

        return false;
    }

    /** Acende o fogo da forja enquanto ele funde. */
    private static void light(ServerWorld world, BlockPos forge) {
        BlockState state = world.getBlockState(forge);

        if (!state.isOf(ModContent.BLACKSMITH_FORGE)) {
            return;
        }

        if (!state.get(AbstractFurnaceBlock.LIT)) {
            world.setBlockState(forge, state.with(AbstractFurnaceBlock.LIT, true));
        }

        LIT_UNTIL.put(forge.toImmutable(), world.getTime() + GLOW_TICKS);
    }

    /** Apaga o fogo das forjas sem peça há {@link #GLOW_TICKS}. */
    static void dim(ServerWorld world) {
        if (LIT_UNTIL.isEmpty()) {
            return;
        }

        LIT_UNTIL.entrySet().removeIf(entry -> {
            if (entry.getValue() > world.getTime()) {
                return false;
            }

            BlockState state = world.isChunkLoaded(entry.getKey()) ? world.getBlockState(entry.getKey()) : null;

            if (state != null && state.isOf(ModContent.BLACKSMITH_FORGE) && state.get(AbstractFurnaceBlock.LIT)) {
                world.setBlockState(entry.getKey(), state.with(AbstractFurnaceBlock.LIT, false));
            }

            return true;
        });
    }

    static void clearAll() {
        APPROACHES.clear();
        LIT_UNTIL.clear();
    }
}
