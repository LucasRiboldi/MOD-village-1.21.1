package com.villagecolony.fabric.integration;

import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.Optional;

/**
 * A ponte entre o namoro do jogo e a escolha de cama da colônia — Regras 696 e 832, ADR-097 e ADR-115. O mixin só conhece esta classe
 * (ADR-004 §4, Regra 3); quem responde é o {@code ChildBeds}, que se inscreve no começo do mod.
 */
public final class ChildBedSearch {

    /** Quem escolhe a cama do filho, dada a que o jogo achou e já reservou. */
    @FunctionalInterface
    public interface Choice {
        Optional<BlockPos> bedFor(ServerWorld world, VillagerEntity parent, Optional<BlockPos> near);
    }

    private static Choice choice = (world, parent, near) -> near;

    private ChildBedSearch() {
    }

    public static void answerWith(Choice answer) {
        choice = answer;
    }

    /** A cama do filho deste morador, já reservada; vazio quando não há cama ou a vila espera para ter mais um. */
    public static Optional<BlockPos> bedFor(ServerWorld world, VillagerEntity parent, Optional<BlockPos> near) {
        return choice.bedFor(world, parent, near);
    }
}
