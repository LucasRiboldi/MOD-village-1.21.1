package com.villagecolony.core.construction.model;

import com.villagecolony.core.construction.model.ConstructionProject.DeferredPiece;
import com.villagecolony.core.type.ResourceId;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/** Conta o material que a obra ainda precisa produzir na ordem da planta. */
final class ProjectMaterials {
    private ProjectMaterials() {
    }

    static Map<ResourceId, Integer> tally(Iterable<BlueprintBlock> remaining,
            Function<BlueprintBlock, DeferredPiece> deferred, boolean currentLayerOnly) {
        Map<ResourceId, Integer> tally = new LinkedHashMap<>();
        int currentLayer = 0;

        for (BlueprintBlock block : remaining) {
            DeferredPiece aside = deferred.apply(block);

            // A peça adiada por apoio ou alcance não gera demanda (ADR-023). A
            // que espera material gera: é ela que a colônia precisa produzir, e
            // sem ela a falta de vidraça zerava a meta de vidro e de areia.
            if (aside != null && aside.reason() != SkipReason.WAITING_MATERIAL) {
                continue;
            }

            if (currentLayerOnly) {
                if (tally.isEmpty()) {
                    currentLayer = block.offset().y();
                } else if (block.offset().y() != currentLayer) {
                    continue;
                }
            }
            tally.merge(block.block(), 1, Integer::sum);
        }

        // A ordem da planta é contrato: o CraftingWork para no primeiro material
        // que consegue produzir, então ela é a prioridade dele. Map.copyOf a
        // embaralhava a cada execução (sessão de 2026-09-09).
        return Collections.unmodifiableMap(tally);
    }
}
