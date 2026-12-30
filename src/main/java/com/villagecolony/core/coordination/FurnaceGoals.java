package com.villagecolony.core.coordination;

import com.villagecolony.core.resource.model.ResourceTally;
import com.villagecolony.core.type.ResourceType;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * As metas da fornalha — o que se funde e o ferro —, a última parte de
 * {@link ColonyGoals#of}. Separada em 2026-10-02 pelo teto de 500 linhas; o
 * texto e a ordem das entradas vieram sem mudança, e a ordem importa: as
 * metas são um {@code LinkedHashMap}, e quem já entrou antes (a areia do
 * vidro, a pedra da obra) decide se o produto tem cadeia.
 */
final class FurnaceGoals {

    private FurnaceGoals() {
    }

    static void addTo(Map<ResourceType, Integer> goals, ResourceTally owned, WorkDemand work) {

        for (ResourceType made : StockRules.everythingTheFurnaceMakes()) {
            int asked = work.smelted().getOrDefault(made, 0);
            // O cru que ninguém busca só abre a reserva quando paga metade dela: um resto não rende a ordem e prende o
            // fundidor (Regra 675).
            boolean chained = StockRules.rawOf(made)
                    .map(raw -> goals.containsKey(raw) || owned.amountOf(raw) >= ColonyGoals.SMELTED_FLOOR / 2)
                    .orElse(true);

            if (chained) {
                int floor = made == ResourceType.SMOOTH_SANDSTONE && work.stone() == ResourceType.SANDSTONE
                        ? StockCeiling.DESERT_SMOOTH_SANDSTONE : ColonyGoals.SMELTED_FLOOR; // Regra 783
                goals.put(made, Math.max(floor, asked));
            } else if (asked > 0) {
                goals.put(made, asked);
            }
        }

        // E o que a obra pede e a fornalha NÃO faz — um material cuja
        // produção declarada mudou, ou que chegou por datapack — continua
        // entrando pela lista da obra. O laço acima cobre o catálogo do
        // jogo; esta linha cobre o que a obra sabe e ele não. O pedido da obra passa do adiantamento já posto (Regra 340).
        work.smelted().forEach((made, amount) -> {
            if (amount > 0) {
                goals.merge(made, amount, Math::max);
            }
        });

        // O ferro do lampião — 2026-08-21, e com o passo do meio de volta:
        // o lingote é da fornalha, e o cru é da mina. Sem as duas metas o
        // fundidor sabia fundir ferro e nenhuma tarefa lhe chegava.
        if (work.iron() > 0) {
            goals.put(ResourceType.IRON_INGOT, work.iron());

            int ingotsMissing = work.iron() - owned.amountOf(ResourceType.IRON_INGOT);

            goals.put(ResourceType.RAW_IRON, ColonyGoals.MINERAL_FLOOR + Math.max(0, ingotsMissing));
        } else {
            goals.put(ResourceType.RAW_IRON, ColonyGoals.MINERAL_FLOOR);
        }
    }
}
