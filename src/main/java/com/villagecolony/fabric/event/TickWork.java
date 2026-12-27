package com.villagecolony.fabric.event;

import com.villagecolony.VillageColonyMod;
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

import java.util.function.Consumer;

/**
 * O que as colônias fazem a cada tique do servidor, cada trabalho cobrado ao nome da classe dele (Regra 740, {@link WorkCost}):
 * os ofícios, um passo por tique (Regra 2); a saída de quem ficou preso; a vaga do jogo que sai (Regra 550); a comida do fim do
 * expediente; os contornos; e os pedaços do trabalho grande (Regra 739, {@link TickSlices}).
 */
final class TickWork {

    private TickWork() {
    }

    static void run(ServerWorld overworld) {
        charge(overworld, MinerWork.class, MinerWork::tick);
        charge(overworld, SmelterWork.class, SmelterWork::tick);
        charge(overworld, SurfaceGatheringWork.class, SurfaceGatheringWork::tick);
        charge(overworld, ShepherdWork.class, ShepherdWork::tick);
        charge(overworld, FarmerWork.class, FarmerWork::tick);
        charge(overworld, LumberjackWork.class, LumberjackWork::tick);
        charge(overworld, CraftingWork.class, CraftingWork::tick);
        charge(overworld, BuilderWork.class, BuilderWork::tick);
        charge(overworld, StrandedEscape.class, StrandedEscape::tick);
        charge(overworld, VanillaProfessionGuard.class, VanillaProfessionGuard::tick);
        charge(overworld, VillageMeals.class, VillageMeals::tick);
        charge(overworld, SiteMarker.class, world -> SiteMarker.tick(world, colonyId -> VillageFocus.isWorking(world, colonyId)));
        charge(overworld, VillageMarker.class, VillageMarker::tick);

        TickSlices.tick(System::nanoTime, TickSlices.BUDGET);
        WorkCost.lineIfDue(overworld.getTime(), VillageColonyMod.WORKERS.count()).ifPresent(VillageColonyMod.LOGGER::info);
    }

    private static void charge(ServerWorld world, Class<?> owner, Consumer<ServerWorld> work) {
        WorkCost.run(owner.getSimpleName(), () -> work.accept(world));
    }
}
