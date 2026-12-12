package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import net.minecraft.server.world.ServerWorld;

/** Conta as recusas das receitas examinadas, sem reler os baús nem alterar a seleção. */
final class ArtisanStockLog {
    private int noInput;
    private int reservedInput;
    private int stockTarget;
    private int eligible;

    static boolean tracks(ProfessionType trade) {
        return trade == ProfessionType.CARPENTER || trade == ProfessionType.MASON || trade == ProfessionType.SMELTER;
    }

    void candidate(int raw, int required, int reserved, boolean atTarget) {
        if (atTarget) {
            stockTarget++;
        } else if (raw < required) {
            noInput++;
        } else if (raw - reserved < required) {
            reservedInput++;
        } else {
            eligible++;
        }
    }

    void stockResult(ServerWorld world, Colony colony, Worker worker, String routine, boolean noChests, int made) {
        String outcome;
        if (made > 0) {
            outcome = "produced";
        } else if (noChests) {
            outcome = "no_chests";
        } else if (eligible > 0) {
            outcome = "transfer_failed";
        } else if (noInput + reservedInput + stockTarget == 0) {
            outcome = "no_recipe_candidates";
        } else {
            outcome = "no_eligible_recipe";
        }
        report(world, colony, worker, routine, outcome, made);
    }

    void report(ServerWorld world, Colony colony, Worker worker, String routine, String outcome, int made) {
        VillageColonyMod.LOGGER.info(
                "VC_ARTISAN_STOCK colony={} worker={} trade={} tick={} routine={} outcome={} made={} "
                        + "no_input={} reserved_input={} stock_target={} eligible={}",
                colony.id().toString().substring(0, 8), worker.villagerId().toString().substring(0, 8),
                worker.profession().orElseThrow(), world.getTime(), routine, outcome, made,
                noInput, reservedInput, stockTarget, eligible);
    }
}
