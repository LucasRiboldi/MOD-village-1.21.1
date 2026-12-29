package com.villagecolony.fabric.event;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.coordination.TickBudget;
import com.villagecolony.core.coordination.TickSlices;
import com.villagecolony.core.coordination.WorkCost;
import com.villagecolony.fabric.integration.SiteMarker;
import com.villagecolony.fabric.integration.VanillaProfessionGuard;
import com.villagecolony.fabric.integration.VillageFocus;
import com.villagecolony.fabric.integration.VillageMarker;
import com.villagecolony.fabric.work.BuilderWork;
import com.villagecolony.fabric.work.CraftingWork;
import com.villagecolony.fabric.work.FarmerWork;
import com.villagecolony.fabric.work.LumberjackWork;
import com.villagecolony.fabric.work.MinerWork;
import com.villagecolony.fabric.work.ShepherdWork;
import com.villagecolony.fabric.work.SmelterWork;
import com.villagecolony.fabric.work.StrandedEscape;
import com.villagecolony.fabric.work.SurfaceGatheringWork;
import com.villagecolony.fabric.work.VillageMeals;
import net.minecraft.server.world.ServerWorld;

import java.util.List;
import java.util.function.Consumer;

/**
 * O que as colônias fazem a cada tique do servidor, cada trabalho cobrado ao nome da classe dele (Regra 740, {@link WorkCost}):
 * os ofícios, um passo por tique (Regra 2), enquanto o tique tem tempo (Regra 777, {@link TickBudget});
 * a saída de quem ficou preso; a vaga do jogo que sai (Regra 550); a comida do fim do expediente; os contornos; e os pedaços
 * do trabalho grande (Regra 739, {@link TickSlices}).
 */
final class TickWork {

    private record Trade(Class<?> owner, Consumer<ServerWorld> work) {
    }

    private static final List<Trade> TRADES = List.of(new Trade(MinerWork.class, MinerWork::tick),
            new Trade(SmelterWork.class, SmelterWork::tick), new Trade(SurfaceGatheringWork.class, SurfaceGatheringWork::tick),
            new Trade(ShepherdWork.class, ShepherdWork::tick), new Trade(FarmerWork.class, FarmerWork::tick),
            new Trade(LumberjackWork.class, LumberjackWork::tick), new Trade(CraftingWork.class, CraftingWork::tick),
            new Trade(BuilderWork.class, BuilderWork::tick));

    /** Por qual ofício começa o próximo tique. */
    private static int firstTrade;

    private TickWork() {
    }

    static void run(ServerWorld overworld) {
        int first = firstTrade;
        int refused = -1;

        for (int turn = 0; turn < TRADES.size(); turn++) {
            int index = (first + turn) % TRADES.size();

            // O primeiro que ficou sem tempo abre o tique seguinte: a vez não é sempre dos primeiros da lista.
            if (!start(overworld, TRADES.get(index)) && refused < 0) {
                refused = index;
            }
        }

        firstTrade = Math.max(refused, 0);

        charge(overworld, StrandedEscape.class, StrandedEscape::tick);
        charge(overworld, VanillaProfessionGuard.class, VanillaProfessionGuard::tick);
        charge(overworld, VillageMeals.class, VillageMeals::tick);
        charge(overworld, SiteMarker.class, world -> SiteMarker.tick(world, colonyId -> VillageFocus.isWorking(world, colonyId)));
        charge(overworld, VillageMarker.class, VillageMarker::tick);

        TickSlices.tick(System::nanoTime, TickSlices.BUDGET);
        WorkCost.lineIfDue(overworld.getTime(), VillageColonyMod.WORKERS.count()).ifPresent(VillageColonyMod.LOGGER::info);
    }

    /** O ofício só começa enquanto o tique tem tempo; sem ele, espera o seguinte (Regra 777, ADR-108). */
    private static boolean start(ServerWorld world, Trade trade) {
        return TickBudget.run(world.getTime(), trade.owner().getSimpleName(), System::nanoTime,
                () -> charge(world, trade.owner(), trade.work()));
    }

    private static void charge(ServerWorld world, Class<?> owner, Consumer<ServerWorld> work) {
        WorkCost.run(owner.getSimpleName(), () -> work.accept(world));
    }
}
