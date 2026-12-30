package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.telemetry.model.FoodBook.Kind;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.integration.ColonyChests;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;

import java.util.List;

/**
 * O leite da cozinha — Regra 786: quando ela o procura, o Pastor ordenha a vaca adulta a até {@value #REACH} blocos dele. Usa um
 * balde guardado ou, sem balde, o de três barras de ferro que a obra não pede. Ele não sai do serviço para isso.
 */
final class ShepherdMilk {

    static final int REACH = 4;

    private static final int IRON_PER_BUCKET = 3;

    private ShepherdMilk() {
    }

    /**
     * Uma passagem na vila.
     *
     * @return quantos baldes de leite foram para os baús
     */
    static int milk(ServerWorld world, Colony colony) {
        int wanted = PantrySearch.amountOf(colony.id(), Items.MILK_BUCKET);

        if (wanted == 0) {
            return 0;
        }

        List<ColonyPos> chests = ColonyChests.nearestFirst(world, colony.id(), colony.center());

        if (ColonyChests.countIn(world, chests, Items.MILK_BUCKET) >= wanted) {
            return 0;
        }

        for (var worker : VillageColonyMod.WORKERS.ofColony(colony.id())) {
            if (worker.profession().filter(ProfessionType.SHEPHERD::equals).isEmpty()
                    || !(world.getEntity(worker.villagerId()) instanceof VillagerEntity shepherd) || !shepherd.isAlive() || shepherd.isSleeping()
                    || world.getEntitiesByClass(CowEntity.class, shepherd.getBoundingBox().expand(REACH),
                            cow -> cow.isAlive() && !cow.isBaby()).isEmpty()) {
                continue;
            }

            if (!takeBucket(world, colony, chests)) {
                return 0;
            }

            if (ColonyChests.deposit(world, chests, Items.MILK_BUCKET, 1) > 0) {
                ColonyChests.deposit(world, chests, Items.BUCKET, 1);
                return 0;
            }

            shepherd.swingHand(Hand.MAIN_HAND);
            FoodLog.add(colony.id(), Kind.HARVESTED, Items.MILK_BUCKET, "cow", 1, 0);
            ActionJournal.action(shepherd.getUuid(), "MILKED", "milk_bucket", 1, shepherd.getBlockPos(), "rule=786");
            return 1;
        }

        return 0;
    }

    private static boolean takeBucket(ServerWorld world, Colony colony, List<ColonyPos> chests) {
        if (ColonyChests.withdraw(world, chests, Items.BUCKET, 1) == 1) {
            return true;
        }

        int spare = ColonyChests.countIn(world, chests, Items.IRON_INGOT) - BuildReserve.buildNeedOf(colony, Items.IRON_INGOT);

        return spare >= IRON_PER_BUCKET
                && ColonyChests.withdraw(world, chests, Items.IRON_INGOT, IRON_PER_BUCKET) == IRON_PER_BUCKET;
    }
}
