package com.villagecolony.fabric.integration;

import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.Optional;
import java.util.function.BiFunction;

/**
 * A ponte entre o namoro do jogo e a escolha de cama da colônia — Regra 696, ADR-097. O mixin só conhece esta classe
 * (ADR-004 §4, Regra 3); quem responde é o {@code ChildBeds}, que se inscreve no começo do mod.
 */
public final class ChildBedSearch {

    private static BiFunction<ServerWorld, VillagerEntity, Optional<BlockPos>> search = (world, parent) -> Optional.empty();

    private ChildBedSearch() {
    }

    public static void answerWith(BiFunction<ServerWorld, VillagerEntity, Optional<BlockPos>> answer) {
        search = answer;
    }

    /** A cama livre da vila para o filho deste morador, já reservada; vazio para quem não é da colônia. */
    public static Optional<BlockPos> farther(ServerWorld world, VillagerEntity parent) {
        return search.apply(world, parent);
    }
}
