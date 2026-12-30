package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.brain.WorkHours;
import com.villagecolony.fabric.integration.ColonyChests;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.DyeColor;
import net.minecraft.util.Hand;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * A lã branca que o rebanho não dá — Regra 791. Enquanto a vila a procura, o Pastor no expediente tinge de branco a lã de outra cor
 * dos baús, um corante por lã, sem gastar a que a obra aberta vai pôr. E pinta a ovelha de cor a até {@value #REACH} blocos dele, uma
 * vez cada uma, até metade do rebanho ser branca. O corante branco guardado vai primeiro; depois, uma farinha de osso faz um, como na
 * bancada do jogo. Ele não sai do serviço para isso.
 */
final class ShepherdWhitening {

    static final int REACH = 4;

    /** Quantas lãs saem brancas por passagem. */
    static final int WOOL_PER_PASS = 4;

    private ShepherdWhitening() {
    }

    /** Se a vila procura lã branca agora: há um pedido dela em aberto. */
    static boolean isWanted(UUID colonyId) {
        return VillageColonyMod.TASKS.ofColony(colonyId).stream().anyMatch(task -> task.type() == TaskType.COLLECT_WOOL
                && task.isOpen());
    }

    /** Uma passagem na vila. */
    static void pass(ServerWorld world, Colony colony) {
        List<VillagerEntity> shepherds = VillageColonyMod.WORKERS.ofColony(colony.id()).stream()
                .filter(worker -> worker.profession().filter(ProfessionType.SHEPHERD::equals).isPresent())
                .map(worker -> world.getEntity(worker.villagerId()))
                .filter(VillagerEntity.class::isInstance).map(VillagerEntity.class::cast)
                .filter(shepherd -> shepherd.isAlive() && !shepherd.isSleeping() && WorkHours.isWorkTime(world, shepherd)).toList();

        if (shepherds.isEmpty()) {
            return;
        }

        List<ColonyPos> chests = ColonyChests.nearestFirst(world, colony.id(), colony.center());

        dyeWool(world, colony, shepherds.getFirst(), chests);
        shepherds.forEach(shepherd -> paintSheep(world, colony, shepherd, chests));
    }

    /**
     * Tinge de branco a lã de cor que sobra da obra, a cor mais guardada primeiro.
     *
     * @return quantas lãs saíram brancas
     */
    static int dyeWool(ServerWorld world, Colony colony, VillagerEntity shepherd, List<ColonyPos> chests) {
        if (!isWanted(colony.id())) {
            return 0;
        }

        Optional<Item> most = Arrays.stream(DyeColor.values()).filter(color -> color != DyeColor.WHITE)
                .map(color -> ShepherdWoolGoods.item(color, "wool"))
                .max(Comparator.comparingInt(wool -> spare(world, colony, chests, wool)));
        int amount = most.map(wool -> Math.min(WOOL_PER_PASS, spare(world, colony, chests, wool))).orElse(0);
        int dyes = amount > 0 ? takeWhiteDye(world, chests, amount) : 0;

        if (dyes == 0) {
            return 0;
        }

        Item wool = most.orElseThrow();
        ColonyChests.withdraw(world, chests, wool, dyes);

        int unplaced = ColonyChests.deposit(world, chests, Items.WHITE_WOOL, dyes);

        if (unplaced > 0) {
            ColonyChests.deposit(world, chests, wool, unplaced);
            ColonyChests.deposit(world, chests, Items.WHITE_DYE, unplaced);
        }

        int made = dyes - unplaced;

        if (made > 0) {
            shepherd.swingHand(Hand.MAIN_HAND);
            ActionJournal.action(shepherd.getUuid(), "CRAFTED", "white_wool", made, shepherd.getBlockPos(),
                    "dyed from " + ActionJournal.idOf(wool));
            VillageColonyMod.LOGGER.info("VC_WHITE_WOOL colony={} dyed={} from={} rule=791", colony.id().toString().substring(0, 8),
                    made, ActionJournal.idOf(wool));
        }

        return made;
    }

    /**
     * Pinta de branco uma ovelha ao lado dele, com menos de metade do rebanho branca. A de nome próprio é do jogador e fica como está.
     *
     * @return se pintou uma
     */
    static boolean paintSheep(ServerWorld world, Colony colony, VillagerEntity shepherd, List<ColonyPos> chests) {
        List<SheepEntity> flock = world.getEntitiesByClass(SheepEntity.class, ShepherdFlock.areaOf(colony), SheepEntity::isAlive);
        long white = flock.stream().filter(sheep -> sheep.getColor() == DyeColor.WHITE).count();

        if (white * 2 >= flock.size()) {
            return false;
        }

        Optional<SheepEntity> near = flock.stream()
                .filter(sheep -> sheep.getColor() != DyeColor.WHITE && !sheep.hasCustomName()
                        && shepherd.getBoundingBox().expand(REACH).intersects(sheep.getBoundingBox()))
                .min(Comparator.comparingDouble(shepherd::squaredDistanceTo));

        if (near.isEmpty() || takeWhiteDye(world, chests, 1) == 0) {
            return false;
        }

        DyeColor before = near.get().getColor();

        near.get().setColor(DyeColor.WHITE);
        shepherd.swingHand(Hand.MAIN_HAND);
        ActionJournal.action(shepherd.getUuid(), "PAINTED", "sheep", 1, near.get().getBlockPos(), before.getName() + " to white");
        VillageColonyMod.LOGGER.info("VC_WHITE_WOOL colony={} painted=1 from={} white={} flock={} rule=791",
                colony.id().toString().substring(0, 8), before.getName(), white + 1, flock.size());

        return true;
    }

    private static int spare(ServerWorld world, Colony colony, List<ColonyPos> chests, Item wool) {
        return ColonyChests.countIn(world, chests, wool) - BuildReserve.buildNeedOf(colony, wool);
    }

    /** Tira dos baús até {@code amount} corantes brancos, contando cada farinha de osso como um. */
    private static int takeWhiteDye(ServerWorld world, List<ColonyPos> chests, int amount) {
        int dyes = ColonyChests.withdraw(world, chests, Items.WHITE_DYE, amount);

        return dyes + (dyes < amount ? ColonyChests.withdraw(world, chests, Items.BONE_MEAL, amount - dyes) : 0);
    }
}
