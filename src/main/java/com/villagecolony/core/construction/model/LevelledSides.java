package com.villagecolony.core.construction.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * O registro dos lados de construção já nivelados — Regra 690, ADR-095. Guarda, por colônia, o dia em que cada lado ficou
 * pronto. Durante {@value #REST_DAYS} dias ninguém trabalha nele de novo; depois ele é avaliado outra vez. Puro, sem
 * Minecraft; quem o salva é o {@code LevelledSidesSavedData}.
 */
public final class LevelledSides {

    /** Quantos dias um lado pronto fica sem nova avaliação. */
    public static final int REST_DAYS = 3;

    /**
     * O lado {@code face} da construção que ocupa estas colunas do mundo. A que muda de tamanho ou de altura é outra: os lados
     * dela são avaliados de novo.
     *
     * @param level a altura da entrada dela
     */
    public record Side(int minX, int minZ, int maxX, int maxZ, int level, GradeSides.Face face) {

        /** As colunas {x, z} coladas neste lado da construção, sem os cantos. */
        public List<int[]> strip() {
            List<int[]> strip = new ArrayList<>();
            boolean alongX = face == GradeSides.Face.NORTH || face == GradeSides.Face.SOUTH;
            int across = switch (face) {
                case NORTH -> minZ - 1;
                case SOUTH -> maxZ + 1;
                case WEST -> minX - 1;
                case EAST -> maxX + 1;
            };

            for (int along = alongX ? minX : minZ; along <= (alongX ? maxX : maxZ); along++) {
                strip.add(alongX ? new int[] {along, across} : new int[] {across, along});
            }

            return strip;
        }

        /** Se a coluna é de dentro da construção. */
        public boolean covers(int x, int z) {
            return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
        }

        /** Se as duas construções ficam a até {@code reach} blocos uma da outra. */
        boolean isWithin(int reach, Side other) {
            return Math.max(other.minX - maxX, minX - other.maxX) <= reach && Math.max(other.minZ - maxZ, minZ - other.maxZ) <= reach;
        }
    }

    private final Map<UUID, Map<Side, Long>> finished = new HashMap<>();

    /** O lado ficou pronto neste dia. */
    public void finish(UUID colony, Side side, long day) {
        finished.computeIfAbsent(colony, ignored -> new HashMap<>()).put(side, day);
    }

    /** Há quantos dias o lado está pronto, de 0 a {@code REST_DAYS - 1}; -1 quando ele já pode ser avaliado. */
    public int age(UUID colony, Side side, long today) {
        Long day = finished.getOrDefault(colony, Map.of()).get(side);

        return day == null || day > today || today - day >= REST_DAYS ? -1 : (int) (today - day);
    }

    /** Se ninguém deve trabalhar neste lado hoje. */
    public boolean isResting(UUID colony, Side side, long today) {
        return age(colony, side, today) >= 0;
    }

    /**
     * Uma construção apareceu ou mudou: todo lado das que estão a até {@link GradeOwners#GAP} blocos dela volta à fila — Regras 691 e 765.
     *
     * @param built qualquer lado da construção nova
     */
    public void reopenAround(UUID colony, Side built) {
        finished.getOrDefault(colony, new HashMap<>()).keySet().removeIf(side -> side.isWithin(GradeOwners.GAP, built));
    }

    /** O lado volta à fila antes do prazo: o chão dele mudou por fora do nivelamento — Regra 755. */
    public void reopen(UUID colony, Side side) {
        finished.getOrDefault(colony, new HashMap<>()).remove(side);
    }

    /** Esquece os lados de construções que não existem mais. */
    public void keepOnly(UUID colony, Set<Side> standing) {
        finished.getOrDefault(colony, new HashMap<>()).keySet().retainAll(standing);
    }

    /** O dia em que cada lado ficou pronto, por colônia. */
    public Map<UUID, Map<Side, Long>> all() {
        Map<UUID, Map<Side, Long>> copy = new HashMap<>();

        finished.forEach((colony, sides) -> copy.put(colony, Map.copyOf(sides)));

        return copy;
    }

    /** Esquece a colônia. */
    public void forget(UUID colony) {
        finished.remove(colony);
    }
}
