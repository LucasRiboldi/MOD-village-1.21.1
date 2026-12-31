package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.core.construction.model.PathStep;
import com.villagecolony.core.construction.model.RoadRegions;
import com.villagecolony.core.construction.model.VillagePathPlanner;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.content.RoadMarkerBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * O aviso de bloco mudado do modo 2 do grafo — ADR-057: o quadrado de {@value RoadRegions#SIZE} × {@value RoadRegions#SIZE}
 * em que um bloco mudou, dentro da caixa de uma colônia, fica sujo até a próxima montagem do grafo. Assim o chão nivelado,
 * a casa nova e a edição do jogador refazem a região, sem esperar a impressão digital. As mudanças de terreno também
 * liberam a busca nas colunas recusadas afetadas (Regras 177 e 295).
 */
public final class RoadRegionEvents {

    static {
        ServerMemory.register(RoadRegionEvents.class, RoadRegionEvents::clearAll);
    }

    /** Por colônia, os quadrados marcados desde a última montagem. */
    private static final Map<UUID, Set<Long>> MARKED = new HashMap<>();
    private static final Map<UUID, Map<Long, Integer>> REFUSED = new HashMap<>();
    private static final Set<UUID> RESCAN_REQUESTS = new HashSet<>();

    /** Colônia → coluna → até que tique ela fica fora da busca (Regra 546). */
    private static final Map<UUID, Map<Long, Long>> ASIDE = new HashMap<>();

    private RoadRegionEvents() {
    }

    /** Uma construção foi colocada inteira na fundação. As entradas já podem ser lidas (Regra 223). */
    public static void buildingPlaced(UUID colonyId) {
        RESCAN_REQUESTS.add(colonyId);
    }

    /** Consome o pedido de releitura de uma entrada nova ou retirada (Regras 223 e 482). */
    public static boolean takeRescanRequest(UUID colonyId) {
        return RESCAN_REQUESTS.remove(colonyId);
    }

    /** Exclui o passo da busca até mudar seu piso, apoio ou passagem (Regra 295). */
    public static void refused(UUID colonyId, PathStep step) {
        REFUSED.computeIfAbsent(colonyId, ignored -> new HashMap<>())
                .put(ColonyRoads.column(step.x(), step.z()), step.floorY());
    }

    public static Set<Long> refusedColumns(UUID colonyId) {
        Set<Long> refused = REFUSED.getOrDefault(colonyId, Map.of()).keySet();
        Set<Long> aside = ASIDE.getOrDefault(colonyId, Map.of()).keySet();

        if (aside.isEmpty()) {
            return refused;
        }

        Set<Long> both = new HashSet<>(refused);
        both.addAll(aside);

        return both;
    }

    /** O passo vizinho do inalcançável fica fora da busca até {@code until}, e depois volta a ser oferecido (Regra 546). */
    public static void asideUntil(UUID colonyId, PathStep step, long until) {
        ASIDE.computeIfAbsent(colonyId, ignored -> new HashMap<>()).put(ColonyRoads.column(step.x(), step.z()), until);
    }

    /** Devolve à busca os passos cujo prazo venceu (Regra 546). */
    public static void expire(UUID colonyId, long now) {
        Map<Long, Long> aside = ASIDE.get(colonyId);

        if (aside != null && aside.entrySet().removeIf(entry -> {
            if (entry.getValue() > now) {
                return false;
            }
            mark(colonyId, ColonyRoads.xOf(entry.getKey()), ColonyRoads.zOf(entry.getKey()));
            return true;
        }) && aside.isEmpty()) {
            ASIDE.remove(colonyId);
        }
    }

    /**
     * Um bloco mudou no mundo: o quadrado dele fica sujo para a colônia cuja caixa o contém, se a mudança importa ao grafo
     * ({@link #matters}). A vegetação que muda a disponibilidade de um lote também avisa o mapa (ADR-071).
     */
    public static void changed(World world, BlockPos pos, BlockState before, BlockState after) {
        if (!(world instanceof ServerWorld server) || !server.getServer().isOnThread()
                || !world.getRegistryKey().equals(World.OVERWORLD)) {
            return;
        }

        ColumnChanges.changed(pos.getX(), pos.getZ()); // Regra 828
        FreeZoneMap.treeChanged(pos, before, after);
        StructureLeaves.changed(pos, before, after);
        PlayerChests.changed(pos, before, after);
        boolean markerChange = (before.getBlock() instanceof RoadMarkerBlock) != (after.getBlock() instanceof RoadMarkerBlock);
        boolean roadChange = markerChange || matters(world, pos, before, after);
        // Dois blocos sólidos podem ter apoio e proteção diferentes, sem alterar a presença de colisão.
        if (!roadChange && (REFUSED.isEmpty() || before.getBlock() == after.getBlock())) {
            return;
        }

        int x = pos.getX();
        int z = pos.getZ();
        for (Colony colony : VillageColonyMod.COLONIES.all()) {
            UUID id = colony.id();
            reconsiderNearby(id, pos);

            Optional<VillageBounds> box = colony.bounds();
            if (roadChange && box.isPresent() && box.get().containsColumn(x, z)) {
                mark(id, x, z);
                if (markerChange) {
                    RESCAN_REQUESTS.add(id);
                }
            }
        }
    }

    private static void reconsiderNearby(UUID id, BlockPos changed) {
        Map<Long, Integer> refused = REFUSED.get(id);
        if (refused == null) {
            return;
        }
        int x = changed.getX();
        int z = changed.getZ();
        reconsider(id, refused, changed, x, z);
        for (Direction direction : Direction.Type.HORIZONTAL) {
            reconsider(id, refused, changed, x + direction.getOffsetX(), z + direction.getOffsetZ());
        }
        if (refused.isEmpty()) {
            REFUSED.remove(id);
        }
    }

    /** Marca também a região do passo liberado, que pode ser a vizinha da região editada. */
    private static void reconsider(UUID id, Map<Long, Integer> refused, BlockPos changed, int x, int z) {
        long column = ColonyRoads.column(x, z);
        Integer floor = refused.get(column);
        if (floor != null && changed.getY() >= floor - VillagePathPlanner.MAX_FILL - 1
                && changed.getY() <= floor + TreeClearing.HEADROOM + 1) {
            refused.remove(column);
            mark(id, x, z);
        }
    }

    private static void mark(UUID id, int x, int z) {
        MARKED.computeIfAbsent(id, ignored -> new HashSet<>()).add(RoadRegions.regionOf(x, z));
    }

    /** Mudança em caminho, porta, fluido ou na presença de colisão. */
    static boolean matters(World world, BlockPos pos, BlockState before, BlockState after) {
        return VillageRoad.isPathBlock(before) || VillageRoad.isPathBlock(after)
                || before.getBlock() instanceof DoorBlock || after.getBlock() instanceof DoorBlock
                || before.getFluidState().getFluid() != after.getFluidState().getFluid()
                || before.getCollisionShape(world, pos).isEmpty() != after.getCollisionShape(world, pos).isEmpty();
    }

    /** Os quadrados marcados desta colônia; a marca sai com a leitura. */
    public static Set<Long> drain(UUID colonyId) {
        Set<Long> marked = MARKED.remove(colonyId);

        return marked == null ? Set.of() : marked;
    }

    public static void clearAll() {
        MARKED.clear();
        REFUSED.clear();
        ASIDE.clear();
        RESCAN_REQUESTS.clear();
    }
}
