package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * O volume planejado de uma mina — Regra 467, ADR-079 item 9.
 *
 * <p>Na mina circular o plano é fixo pela boca: a descida reta, a escadaria e os quatro salões de cada nível, da boca
 * até o último nível acima do fundo ({@link MineShaft#mayDeepen}). Todo nível entra com os salões, mesmo o que vai
 * ficar sem eles por falta de rocha por cima (Regra 465): o volume só pode sobrar, nunca faltar. Uma posição está no
 * volume se é uma dessas células ou a casca de 1 bloco em volta delas (os seis vizinhos de face).
 */
public final class MineVolume {

    /** O volume de cada mina circular pelo primeiro nível dela: o plano é fixo pela boca. */
    private static final Map<MineShaft, MineVolume> CIRCLES = new WeakHashMap<>();

    static {
        ServerMemory.register(MineVolume.class, CIRCLES::clear);
    }

    private final Set<ColonyPos> cells;

    private final int minX;

    private final int minY;

    private final int minZ;

    private final int maxX;

    private final int maxY;

    private final int maxZ;

    private MineVolume(Set<ColonyPos> cells) {
        this.cells = cells;
        int lowX = Integer.MAX_VALUE;
        int lowY = Integer.MAX_VALUE;
        int lowZ = Integer.MAX_VALUE;
        int highX = Integer.MIN_VALUE;
        int highY = Integer.MIN_VALUE;
        int highZ = Integer.MIN_VALUE;

        for (ColonyPos cell : cells) {
            lowX = Math.min(lowX, cell.x());
            lowY = Math.min(lowY, cell.y());
            lowZ = Math.min(lowZ, cell.z());
            highX = Math.max(highX, cell.x());
            highY = Math.max(highY, cell.y());
            highZ = Math.max(highZ, cell.z());
        }

        minX = lowX;
        minY = lowY;
        minZ = lowZ;
        maxX = highX;
        maxY = highY;
        maxZ = highZ;
    }

    /** O volume da mina circular cujo primeiro nível é {@code top}: todos os níveis, cada um com os quatro salões. */
    public static MineVolume circle(MineShaft top) {
        Set<ColonyPos> cells = new HashSet<>();
        MineShaft level = top;

        while (true) {
            MineShaft arm = level;

            for (int side = 0; side < Mine.ARMS; side++) {
                for (int index = 0; index < arm.armEnd(); index++) {
                    cells.add(arm.positionAt(index));
                }
                arm = arm.turned();
            }

            if (!level.mayDeepen()) {
                return new MineVolume(cells);
            }

            level = level.deepened();
        }
    }

    /**
     * O volume da mina: o plano circular inteiro quando ela tem nível circular ({@link #circleTop}), guardado; senão as
     * células planejadas dos níveis conhecidos do caracol que o save trouxe, até a etapa 4 da ADR-079.
     */
    public static MineVolume of(Mine mine) {
        Optional<MineShaft> top = circleTop(mine);

        if (top.isPresent()) {
            return CIRCLES.computeIfAbsent(top.get(), MineVolume::circle);
        }

        Set<ColonyPos> cells = new HashSet<>(mine.plannedCells());
        mine.graph().previousStages().forEach(stage -> cells.addAll(stage.plannedCells()));

        return new MineVolume(cells);
    }

    /** O primeiro nível circular da mina, o de entrada mais alta; vazio na mina do caracol. */
    public static Optional<MineShaft> circleTop(Mine mine) {
        List<MineShaft> stages = new ArrayList<>(mine.graph().previousStages());
        stages.add(mine.shaft());

        return stages.stream().filter(MineShaft::isCircle).max(Comparator.comparingInt(stage -> stage.entry().y()));
    }

    /** O volume de células já conhecidas: o caracol das minas que o save trouxe, até a etapa 4 da ADR-079. */
    public static MineVolume of(Collection<ColonyPos> cells) {
        return new MineVolume(new HashSet<>(cells));
    }

    /** Se {@code at} é célula do plano ou casca dela. */
    public boolean contains(ColonyPos at) {
        if (at.x() < minX - 1 || at.x() > maxX + 1 || at.y() < minY - 1 || at.y() > maxY + 1
                || at.z() < minZ - 1 || at.z() > maxZ + 1) {
            return false;
        }

        return cells.contains(at)
                || cells.contains(new ColonyPos(at.x() + 1, at.y(), at.z()))
                || cells.contains(new ColonyPos(at.x() - 1, at.y(), at.z()))
                || cells.contains(new ColonyPos(at.x(), at.y() + 1, at.z()))
                || cells.contains(new ColonyPos(at.x(), at.y() - 1, at.z()))
                || cells.contains(new ColonyPos(at.x(), at.y(), at.z() + 1))
                || cells.contains(new ColonyPos(at.x(), at.y(), at.z() - 1));
    }

    /** Se {@code at} é célula do plano, sem a casca: o que a mina cava. */
    public boolean isPlanned(ColonyPos at) {
        return cells.contains(at);
    }

    /** O canto de baixo da área da mina: a caixa de todas as células do plano (Regra 558). */
    public ColonyPos low() {
        return new ColonyPos(minX, minY, minZ);
    }

    /** O canto de cima da área da mina. */
    public ColonyPos high() {
        return new ColonyPos(maxX, maxY, maxZ);
    }

    /** Quantas células o plano tem, sem a casca. */
    public int size() {
        return cells.size();
    }
}
