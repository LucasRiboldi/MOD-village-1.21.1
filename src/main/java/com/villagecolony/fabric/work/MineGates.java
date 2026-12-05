package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.integration.MineGate;
import com.villagecolony.fabric.integration.WorldPathTerrain;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;

/**
 * Os portões de mina de pé em volta da vila, lidos do mundo — Regra 210: o portão entra no grafo como uma porta, sem bloco
 * novo e sem estado em disco. O arco da boca da mina da colônia é lido pelas peças (Regra 256); o portão antigo também
 * pelo topo do telhado, na varredura do grafo. Portão derrubado sai sozinho. A entrada é o primeiro chão do lado de onde se
 * chega, fora da folga da escada, que o caminho não pode aterrar.
 */
final class MineGates {

    static {
        ServerMemory.register(MineGates.class, MineGates::clearAll);
    }

    private static final Map<UUID, Set<MineGate.Standing>> KNOWN = new HashMap<>();

    private MineGates() {
    }

    /** Confere o topo de uma coluna. */
    static void look(ServerWorld world, UUID colonyId, BlockPos top, BlockState state) {
        if (MineGate.isPeak(state)) {
            MineGate.standingAt(world, top).ifPresent(gate -> {
                KNOWN.computeIfAbsent(colonyId, ignored -> new HashSet<>()).add(gate);
                // A boca da superfície fica guardada: a folga e a escada valem também depois que a mina desce (Regra 356).
                com.villagecolony.fabric.integration.MineMouths.remember(colonyId, gate.mouth(), gate.descent());
            });
        }
    }

    /** O chão em frente a cada portão de pé; sem portão nenhum (Regra 3), a borda da folga da boca, do lado do centro. */
    static Set<ColonyPos> fronts(ServerWorld world, Colony colony, WorldPathTerrain terrain) {
        UUID colonyId = colony.id();
        Set<ColonyPos> fronts = new HashSet<>();
        Set<MineGate.Standing> known = KNOWN.computeIfAbsent(colonyId, ignored -> new HashSet<>());

        known.removeIf(gate -> !MineGate.stands(world, gate));

        // A boca da mina da colônia é o marcador do arco: ele é lido pelas peças, sem depender do topo (Regra 256).
        Set<MineGate.Standing> gates = new HashSet<>(known);
        for (Mine mine : VillageColonyMod.MINES.inColony(colonyId)) {
            atTheMouth(world, mine).ifPresent(gate -> {
                gates.add(gate);
                com.villagecolony.fabric.integration.MineMouths.remember(colonyId, gate.mouth(), gate.descent());
            });
        }

        for (MineGate.Standing gate : gates) {
            frontOf(world, gate, terrain).ifPresent(fronts::add);
        }

        if (gates.isEmpty()) {
            mouthFront(world, colony, terrain).ifPresent(fronts::add);
        }

        return fronts;
    }

    /** O chão de entrada deste portão de pé. */
    static Optional<ColonyPos> frontOf(ServerWorld world, MineGate.Standing gate, WorldPathTerrain terrain) {
        // Regra 302: com o pátio, a entrada é o chão sob o arco, no meio do vão, com o bloco de caminho.
        BlockPos underTheArch = com.villagecolony.fabric.integration.MineYard.underTheArch(gate.mouth(), gate.descent());

        if (com.villagecolony.fabric.integration.MineYard.isYardAt(underTheArch, world.getBlockState(underTheArch),
                gate.mouth(), gate.descent())) {
            return Optional.of(com.villagecolony.fabric.adapter.MinecraftTypeAdapter.toColonyPos(underTheArch));
        }

        for (int blocks = 1; blocks <= WorldPathTerrain.MINE_CLEARANCE + 2; blocks++) {
            BlockPos out = MineGate.approach(gate.mouth(), gate.descent(), blocks);
            OptionalInt ground = terrain.groundY(out.getX(), out.getZ(), gate.mouth().getY());

            if (ground.isPresent() && !terrain.blocked(out.getX(), out.getZ())) {
                return Optional.of(new ColonyPos(out.getX(), ground.getAsInt(), out.getZ()));
            }
        }

        return Optional.empty();
    }

    /** O arco ou o portão de pé na boca da mina desta colônia, se houver. */
    private static Optional<MineGate.Standing> atTheMouth(ServerWorld world, Mine mine) {
        if (mine.shaft().isRamp()) {
            return Optional.empty();
        }
        Side descent = mine.camp().map(Mine.Camp::descent).orElseGet(() -> mine.shaft().descent());
        return MineGate.standingAtMouth(world,
                com.villagecolony.fabric.adapter.MinecraftTypeAdapter.toBlockPos(
                        MineEntrance.surfaceOf(world, mine.colonyId(), mine)),
                com.villagecolony.fabric.adapter.MinecraftTypeAdapter.toDirection(descent));
    }

    static String entranceLabel(ColonyPos mouth) {
        return "mine entrance " + mouth.x() + "," + mouth.y() + "," + mouth.z();
    }

    private static Optional<ColonyPos> mouthFront(ServerWorld world, Colony colony, WorldPathTerrain terrain) {
        var mine = VillageColonyMod.MINES.of(colony.id());

        if (mine.isEmpty()) {
            return Optional.empty();
        }

        ColonyPos mouth = MineEntrance.surfaceOf(world, colony.id(), mine.get());
        List<Side> sides = new ArrayList<>(List.of(Side.values()));

        sides.sort(Comparator.comparingInt((Side side) -> -(side.offsetX() * (colony.center().x() - mouth.x())
                + side.offsetZ() * (colony.center().z() - mouth.z()))));

        for (Side side : sides) {
            int x = mouth.x() + side.offsetX() * (WorldPathTerrain.MINE_CLEARANCE + 1);
            int z = mouth.z() + side.offsetZ() * (WorldPathTerrain.MINE_CLEARANCE + 1);
            OptionalInt ground = terrain.groundY(x, z, mouth.y());

            if (ground.isPresent() && !terrain.blocked(x, z)) {
                return Optional.of(new ColonyPos(x, ground.getAsInt(), z));
            }
        }

        return Optional.empty();
    }

    static void clearAll() {
        KNOWN.clear();
    }
}
