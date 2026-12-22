package com.villagecolony.fabric.brain;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineAnnex;
import com.villagecolony.core.construction.model.MineBunker;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/** ADR-080. Área comum à navegação, à proteção das camas e ao cortejo. Guarda apenas geometria. */
public final class MineArea {
    private static final Map<Mine, Layout> LAYOUTS = new WeakHashMap<>();
    private static final Set<UUID> CHILDREN = new HashSet<>();

    static {
        ServerMemory.register(MineArea.class, () -> {
            LAYOUTS.clear();
            CHILDREN.clear();
        });
    }

    private MineArea() {
    }

    /** ADR-089. Coordenadas já planejadas, prontas para consulta sem visitar o grafo. */
    public record DrySpace(Set<BlockPos> cells, List<MineAnnex> annexes) {
        public boolean contains(BlockPos at) {
            return cells.contains(at) || annexes.stream()
                    .anyMatch(annex -> annex.contains(at.getX(), at.getY(), at.getZ()));
        }
    }

    private record Layout(MineShaft shaft, long revision, Set<BlockPos> cells, Set<BlockPos> rooms, DrySpace dry) {
        static Layout index(Mine mine) {
            Set<BlockPos> cells = new HashSet<>();
            Set<BlockPos> rooms = new HashSet<>();
            cells.add(MinecraftTypeAdapter.toBlockPos(mine.shaft().entry()));
            mine.plannedCells().forEach(cell -> cells.add(MinecraftTypeAdapter.toBlockPos(cell)));
            for (MineShaft stage : mine.graph().previousStages()) {
                cells.add(MinecraftTypeAdapter.toBlockPos(stage.entry()));
            }
            mine.graph().previousCells().forEach(cell -> cells.add(MinecraftTypeAdapter.toBlockPos(cell)));
            Set<BlockPos> dry = new HashSet<>(cells);
            for (MineRound round : mine.graph().rounds()) {
                cells.add(MinecraftTypeAdapter.toBlockPos(round.feet()));
                for (int height = 0; height < MineShaft.HEADROOM; height++) {
                    dry.add(MinecraftTypeAdapter.toBlockPos(round.feet()).up(height));
                }
                for (MineRound.Gallery gallery : round.galleries()) {
                    for (int row = 1; row <= gallery.length(); row++) {
                        for (int lane = -1; lane <= 1; lane++) {
                            cells.add(MinecraftTypeAdapter.toBlockPos(gallery.cell(round.feet(), row, lane, 0)));
                            for (int height = 0; height < MineShaft.HEADROOM; height++) {
                                dry.add(MinecraftTypeAdapter.toBlockPos(gallery.cell(round.feet(), row, lane, height)));
                            }
                        }
                    }
                }
            }
            for (MineBunker bunker : mine.graph().bunkers()) {
                rooms.add(MinecraftTypeAdapter.toBlockPos(bunker.door().get(0)));
                bunker.room().forEach(cell -> rooms.add(MinecraftTypeAdapter.toBlockPos(cell)));
                bunker.door().forEach(cell -> dry.add(MinecraftTypeAdapter.toBlockPos(cell)));
                cells.add(MinecraftTypeAdapter.toBlockPos(bunker.wall()));
            }
            cells.addAll(rooms);
            dry.addAll(rooms);
            return new Layout(mine.shaft(), mine.graph().revision(), cells, rooms,
                    new DrySpace(Set.copyOf(dry), List.copyOf(mine.graph().annexes())));
        }
    }

    private static Layout layout(Mine mine) {
        Layout layout = LAYOUTS.get(mine);
        if (layout == null || layout.revision() != mine.graph().revision() || !layout.shaft().equals(mine.shaft())) {
            layout = Layout.index(mine);
            LAYOUTS.put(mine, layout);
        }
        return layout;
    }

    public static boolean inside(Mine mine, BlockPos at) {
        return layout(mine).cells().contains(at)
                || mine.graph().annexed(at.getX(), at.getY(), at.getZ(), 0); // Regra 558: o trecho absorvido é mina
    }

    public static DrySpace drySpace(Mine mine) {
        return layout(mine).dry();
    }

    public static boolean inRoom(Mine mine, BlockPos at) {
        return layout(mine).rooms().contains(at);
    }

    public static boolean isBunkerBed(BlockPos pos) {
        ColonyPos at = MinecraftTypeAdapter.toColonyPos(pos);
        for (Mine mine : VillageColonyMod.MINES.all()) {
            for (MineBunker bunker : mine.graph().bunkers()) {
                for (int slot = 0; slot < MineBunker.BEDS; slot++) {
                    if (bunker.bedHead(slot).equals(at) || bunker.bedFoot(slot).equals(at)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public static boolean inside(VillagerEntity villager) {
        return villager.getWorld().getRegistryKey().equals(World.OVERWORLD)
                && VillageColonyMod.MINES.all().stream().anyMatch(mine -> inside(mine, villager.getBlockPos()));
    }

    public static boolean blocksEntry(VillagerEntity child, BlockPos at) {
        if (!child.getWorld().getRegistryKey().equals(World.OVERWORLD)) {
            return false;
        }
        for (Mine mine : VillageColonyMod.MINES.all()) {
            if (inside(mine, at) && !inside(mine, child.getBlockPos())) {
                return true;
            }
        }
        return false;
    }

    public static void beforeBrain(VillagerEntity villager) {
        if (!(villager.getWorld() instanceof ServerWorld world) || !world.getRegistryKey().equals(World.OVERWORLD)) {
            return;
        }
        var brain = villager.getBrain();
        brain.getOptionalRegisteredMemory(MemoryModuleType.BREED_TARGET).ifPresent(partner -> {
            if (inside(villager) || (partner instanceof VillagerEntity other && inside(other))) {
                WorkHours.endCourtship(villager);
            }
        });
        if (villager.age % 20 != 0) {
            return;
        }
        brain.getOptionalRegisteredMemory(MemoryModuleType.HOME)
                .filter(home -> home.dimension().equals(world.getRegistryKey()))
                .map(net.minecraft.util.math.GlobalPos::pos).filter(MineArea::isBunkerBed).ifPresent(head -> {
            if (villager.isBaby() || VillageColonyMod.WORKERS.find(villager.getUuid())
                    .flatMap(worker -> worker.profession()).filter(ProfessionType.MINER::equals).isEmpty()) {
                brain.forget(MemoryModuleType.HOME);
            }
        });
        if (villager.isBaby() && inside(villager)) {
            CHILDREN.add(villager.getUuid());
        }
    }

    /** Só as crianças já encontradas dentro da mina precisam de uma rota de saída no próximo turno. */
    public static Set<UUID> childrenToGuide() {
        if (CHILDREN.isEmpty()) {
            return Set.of();
        }
        Set<UUID> result = Set.copyOf(CHILDREN);
        CHILDREN.clear();
        return result;
    }
}
