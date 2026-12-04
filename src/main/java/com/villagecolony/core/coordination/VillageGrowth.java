package com.villagecolony.core.coordination;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.colony.service.ColonyService;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ColonyPos;

import java.util.Collection;
import java.util.Iterator;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * O que faz a vila crescer — decisão do autor, 2026-09-30, ADR-003 Emenda 6.
 *
 * <p>Só o que a colônia constrói ou abre: construção registrada, obra aberta
 * (o lote), rua assentada e estrutura de superfície que nasce com a vila, como
 * o arco da mina e o pátio dele (Regra 413). O túnel da mina, a escada de
 * fuga, o bosque e a cama solta não entram — um túnel de mineiro arrastaria a
 * vila para o lado.
 */
public final class VillageGrowth {

    private VillageGrowth() {
    }

    /**
     * Construção ou lote: a borda fica a reivindicação do tipo além da caixa da peça
     * ({@link VillageExpansion#claimOf}, Regra 56).
     *
     * @return a caixa nova, quando a vila cresceu
     */
    public static Optional<VillageBounds> byPiece(ColonyService colonies, Building piece) {
        Objects.requireNonNull(piece, "piece");

        return grow(colonies, piece.colonyId(), VillageBounds.aroundPiece(
                piece.min(), piece.max(), VillageExpansion.claimOf(piece.blueprint())));
    }

    /**
     * A faixa anexada quando a vila enche (Regra 56).
     *
     * @return a caixa nova, quando a vila cresceu
     */
    public static Optional<VillageBounds> byStrip(ColonyService colonies, UUID colonyId, VillageBounds strip) {
        Objects.requireNonNull(strip, "strip");

        return grow(colonies, colonyId, strip);
    }

    /**
     * Estrutura de superfície que nasceu na vila, sem folga: a caixa passa a conter a área dela (Regra 413).
     *
     * @return a caixa nova, quando a vila cresceu
     */
    public static Optional<VillageBounds> byStructure(ColonyService colonies, UUID colonyId, VillageBounds area) {
        Objects.requireNonNull(area, "area");

        return grow(colonies, colonyId, area);
    }

    /**
     * Rua: a caixa passa a conter cada bloco assentado.
     *
     * @return a caixa nova, quando a vila cresceu
     */
    public static Optional<VillageBounds> byRoad(
            ColonyService colonies, UUID colonyId, Collection<ColonyPos> laid) {

        Objects.requireNonNull(laid, "laid");

        if (laid.isEmpty()) {
            return Optional.empty();
        }

        // Uma vez só, pela caixa da corrente inteira: bloco a bloco, o acerto
        // de lado ímpar (VillageBounds.grownBy) somaria uma linha por passo.
        Iterator<ColonyPos> blocks = laid.iterator();
        VillageBounds chain = VillageBounds.block(blocks.next());

        while (blocks.hasNext()) {
            chain = chain.union(VillageBounds.block(blocks.next()));
        }

        return grow(colonies, colonyId, chain);
    }

    private static Optional<VillageBounds> grow(
            ColonyService colonies, UUID colonyId, VillageBounds piece) {

        Objects.requireNonNull(colonies, "colonies");

        Optional<Colony> colony = colonies.find(colonyId);

        if (colony.isEmpty() || !colony.get().grow(piece)) {
            return Optional.empty();
        }

        return colony.get().bounds();
    }
}
