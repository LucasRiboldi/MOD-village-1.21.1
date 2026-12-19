package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;

import java.util.Optional;

/**
 * O trecho de uma estrutura do jogo que a mina absorveu — Regra 558, ADR-087: a caixa de uma peça (corredor de mina
 * abandonada, sala de fortaleza, masmorra), cortada no limite da área da mina. Os dois cantos fazem parte dela.
 */
public record MineAnnex(ColonyPos min, ColonyPos max) {

    public MineAnnex {
        if (min.x() > max.x() || min.y() > max.y() || min.z() > max.z()) {
            throw new IllegalArgumentException("Empty mine annex: " + min + " " + max);
        }
    }

    /** Se a célula é o vão do trecho, por onde se anda. */
    public boolean contains(int x, int y, int z) {
        return reaches(x, y, z, 0);
    }

    /** Se a célula está no trecho ou a até {@code margin} blocos dele: a casca de 1 bloco tem o piso e o teto. */
    public boolean reaches(int x, int y, int z, int margin) {
        return x >= min.x() - margin && x <= max.x() + margin
                && y >= min.y() - margin && y <= max.y() + margin
                && z >= min.z() - margin && z <= max.z() + margin;
    }

    /** A parte do trecho que cabe entre estes dois cantos, ou vazio quando ele fica todo de fora. */
    public Optional<MineAnnex> within(ColonyPos low, ColonyPos high) {
        int minX = Math.max(min.x(), low.x());
        int minY = Math.max(min.y(), low.y());
        int minZ = Math.max(min.z(), low.z());
        int maxX = Math.min(max.x(), high.x());
        int maxY = Math.min(max.y(), high.y());
        int maxZ = Math.min(max.z(), high.z());
        if (minX > maxX || minY > maxY || minZ > maxZ) {
            return Optional.empty();
        }
        return Optional.of(new MineAnnex(new ColonyPos(minX, minY, minZ), new ColonyPos(maxX, maxY, maxZ)));
    }
}
