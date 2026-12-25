package com.villagecolony.fabric.work;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceGroup;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.CraftingLookup;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.world.ServerWorld;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A obra aberta reserva o cru que ainda vai pôr — P3b, autossuficiência, 2026-10-11.
 *
 * <p>Peça de estoque (a que a obra aberta não pede) e fornalha só gastam o cru
 * acima do que a obra ainda precisa dele. No playtest de 11-10 o pedreiro lavrou
 * 318 lajes e o fundidor assou 186 pedregulhos enquanto a obra deixava o
 * pedregulho de lado 252 vezes.
 */
final class BuildReserve {

    private BuildReserve() {
    }

    /** Quanto deste item a obra aberta da colônia ainda vai pôr como bloco. */
    static int buildNeedOf(Colony colony, Item item) {
        return ConstructionDemand.materialNeededBy(MinecraftTypeAdapter.toResourceId(item), colony);
    }

    /** Com esta sobra de troncos acima da obra, nenhuma peça de estoque chega a eles. */
    private static final int PLENTY = 64;

    /**
     * O ingrediente que esta peça de estoque tiraria da obra aberta, se houver: o da receita dela ou, descendo os degraus que
     * a oficina faria, o tronco que a obra vai pôr, de qualquer madeira (Regra 666).
     *
     * <p>Vazio quando a própria obra pede a peça (fazê-la é trabalhar para a
     * obra) ou quando a receita só gasta o que sobra acima da reserva.
     */
    static Optional<Item> takenFromTheBuild(
            ServerWorld world, Colony colony, List<ColonyPos> chests, Item piece) {

        if (buildNeedOf(colony, piece) > 0) {
            return Optional.empty();
        }

        Optional<CraftingLookup.Bill> bill = CraftingLookup.billFor(
                world, piece, item -> ColonyChests.countIn(world, chests, item) > 0);

        if (bill.isPresent()) {
            for (Map.Entry<Item, Integer> ingredient : bill.get().ingredients().entrySet()) {
                int need = buildNeedOf(colony, ingredient.getKey());

                if (need > 0 && ColonyChests.countIn(world, chests, ingredient.getKey()) - ingredient.getValue() < need) {
                    return Optional.of(ingredient.getKey());
                }
            }
        }

        int rawWood = ConstructionDemand.rawWoodNeededBy(colony);
        int spare = rawWood == 0 ? 0 : ColonyChests.countGroup(world, chests, ResourceGroup.WOOD) - rawWood;

        if (rawWood == 0 || spare >= PLENTY) {
            return Optional.empty();
        }

        int logs = logsSpentOn(world, chests, piece, 1, ItemStock.DEPTH);

        return logs > 0 && logs > spare ? Optional.of(Items.OAK_LOG) : Optional.empty();
    }

    /** Quantos troncos fazer {@code count} desta peça gasta, contando a tábua e o graveto que faltam nos baús. */
    private static int logsSpentOn(ServerWorld world, List<ColonyPos> chests, Item piece, int count, int depth) {
        Optional<CraftingLookup.Bill> bill = CraftingLookup.billFor(
                        world, piece, item -> ColonyChests.countIn(world, chests, item) > 0)
                .or(() -> CraftingLookup.billFor(world, piece, any -> true));

        if (bill.isEmpty()) {
            return 0;
        }

        int rounds = Math.ceilDiv(count, Math.max(1, bill.get().resultCount()));
        int logs = 0;

        for (Map.Entry<Item, Integer> part : bill.get().ingredients().entrySet()) {
            int amount = part.getValue() * rounds;

            if (part.getKey().getDefaultStack().isIn(ItemTags.LOGS)) {
                logs += amount;
                continue;
            }

            int missing = amount - ColonyChests.countIn(world, chests, part.getKey());

            if (missing > 0 && depth > 0) {
                logs += logsSpentOn(world, chests, part.getKey(), missing, depth - 1);
            }
        }

        return logs;
    }

    /**
     * Se há tronco para virar tábua — Regra 666: o que sobra acima do que a obra aberta vai pôr como tronco. A obra que
     * espera tábua, ou peça feita de tábua, libera qualquer tronco.
     */
    static boolean mayMakePlanks(ServerWorld world, Colony colony, List<ColonyPos> chests) {
        int logs = ColonyChests.countGroup(world, chests, ResourceGroup.WOOD);

        return logs > ConstructionDemand.rawWoodNeededBy(colony) || (logs > 0 && buildWaitsForPlanks(world, colony, chests));
    }

    private static boolean buildWaitsForPlanks(ServerWorld world, Colony colony, List<ColonyPos> chests) {
        return ConstructionDemand.materialsNeededBy(colony).entrySet().stream().anyMatch(need -> {
            Item item = MinecraftTypeAdapter.toBlock(need.getKey()).map(Block::asItem).orElse(Items.AIR);

            if (isPlank(item)) {
                return ColonyChests.countGroup(world, chests, ResourceGroup.PLANKS) < need.getValue();
            }

            return ColonyChests.countIn(world, chests, item) < need.getValue()
                    && CraftingLookup.billFor(world, item, any -> true).filter(bill -> bill.ingredients().keySet().stream()
                            .anyMatch(part -> isPlank(part) || part == Items.STICK)).isPresent();
        });
    }

    private static boolean isPlank(Item item) {
        return item.getDefaultStack().isIn(ItemTags.PLANKS);
    }
}
