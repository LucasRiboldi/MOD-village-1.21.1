package com.villagecolony.gametest;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ChunkTicketType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Acha um aldeão pelo UUID mesmo quando ele foi levado a um pedaço do mundo que não estava carregado.
 *
 * <p>O titular levado à casa do ofício na fundação (Regra 472) pode parar num pedaço que ninguém deixou carregado. O
 * Vanilla tira da busca por UUID a entidade que entra num pedaço assim ({@code ServerEntityManager
 * .updateEntityPosition} chama {@code stopTracking}, que faz {@code index.remove}), e a vila de teste, longe de todo
 * jogador, descarrega sozinha em poucos tiques. Por isso o teste segura a área carregada <b>antes</b> da fundação e
 * espera {@link #SETTLE_TICKS}: a volta do rastreio é agendada para depois ({@code ChunkHolder.increaseLevel} usa
 * {@code thenRunAsync}).
 */
final class ColonyVillagers {

    /** Tiques entre segurar os pedaços e começar o teste. */
    static final int SETTLE_TICKS = 5;

    /** Raio, em pedaços, da área segura em volta da vila: a casa do ofício nasce a uns 35 blocos da casa grande. */
    static final int HOLD_RADIUS = 6;

    private static final ChunkTicketType<ChunkPos> HOLD = ChunkTicketType.create(
            "villagecolony_gametest_hold", Comparator.comparingLong(ChunkPos::toLong), 100);

    private ColonyVillagers() {
    }

    /** Segura carregada a área em volta de {@code center} e roda {@code body} depois de {@link #SETTLE_TICKS}. */
    static void afterHolding(TestContext context, BlockPos center, Runnable body) {
        hold(context.getWorld(), new ChunkPos(center));
        // Fora do corpo do teste, só GameTestException vira falha; um AssertionError derrubaria o servidor de testes.
        context.waitAndRun(SETTLE_TICKS, () -> {
            try {
                body.run();
            } catch (AssertionError failure) {
                throw new GameTestException(String.valueOf(failure.getMessage()));
            }
        });
    }

    /** Segura carregado cada pedaço a até {@link #HOLD_RADIUS} de {@code center} e carrega todos agora. */
    static void hold(ServerWorld world, ChunkPos center) {
        world.getChunkManager().addTicket(HOLD, center, HOLD_RADIUS, center);
        for (int x = -HOLD_RADIUS; x <= HOLD_RADIUS; x++) {
            for (int z = -HOLD_RADIUS; z <= HOLD_RADIUS; z++) {
                world.getChunk(center.x + x, center.z + z);
            }
        }
    }

    /** O aldeão, se a busca por UUID o acha. */
    static VillagerEntity find(ServerWorld world, UUID villagerId) {
        Entity entity = world.getEntity(villagerId);
        return entity instanceof VillagerEntity villager ? villager : null;
    }

    /** Aldeões vivos cuja cama fica numa construção da colônia: a casa grande ou a casa do ofício (Regra 472). */
    static List<VillagerEntity> residents(ServerWorld world, UUID colonyId, Building house) {
        List<Building> homes = VillageColonyMod.BUILDINGS.ofColony(colonyId);
        Box area = new Box(MinecraftTypeAdapter.toBlockPos(house.min()).toCenterPos(),
                MinecraftTypeAdapter.toBlockPos(house.max()).toCenterPos()).expand(80.0);

        return world.getEntitiesByClass(VillagerEntity.class, area, VillagerEntity::isAlive).stream()
                .filter(villager -> villager.getBrain().getOptionalRegisteredMemory(MemoryModuleType.HOME)
                        .map(home -> homes.stream().anyMatch(
                                building -> building.contains(MinecraftTypeAdapter.toColonyPos(home.pos()))))
                        .orElse(false))
                .toList();
    }
}
