package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.WalkTarget;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * A coleira — Regras 372 e 399. Fora o mineiro, o lenhador e os que trabalham pela vila toda (o Zelador, o pastor e o
 * construtor), ninguém busca alvo além de {@value #OUTSIDE} blocos fora da área da vila (a caixa com {@value #AREA_MARGIN}
 * de margem), e quem fica além disso larga a tarefa e anda de volta para a cama. Dentro da vila não há coleira, por longe
 * que a cama fique. Colônia ainda sem caixa usa o raio de {@value #RANGE} blocos da cama. Ninguém é teletransportado
 * ({@code VC_LEASH}).
 */
public final class HomeLeash {

    /** O raio, em blocos na horizontal, a partir da cama. */
    static final int RANGE = 48;

    /** A margem em volta da caixa da vila que ainda conta como dentro dela (Regra 399). */
    static final int AREA_MARGIN = 8;

    /** Quantos blocos além da margem o aldeão vai antes de ser chamado de volta (Regra 399). */
    static final int OUTSIDE = 16;

    /** Quantas passadas o teste roda: a caminhada de volta é pedida em cada uma. */
    static final int TRIES = 3;

    /** Uma passada a cada dez segundos. */
    static final int EVERY = 200;

    private static final float SPEED = 0.6F;

    private HomeLeash() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            ServerWorld world = server.getOverworld();
            long now = world.getTime();

            if (now % EVERY != EVERY / 4) {
                return;
            }

            for (Colony colony : List.copyOf(VillageColonyMod.COLONIES.all())) {
                if (colony.isActive() && colony.isAttended(now)) {
                    pass(world, colony);
                }
            }
        });
    }

    /** Fora da coleira: o mineiro e o lenhador, que trabalham longe, e o Zelador, o pastor e o construtor (K1 🅰️). */
    static boolean isFree(Optional<ProfessionType> profession) {
        return profession.filter(trade -> trade == ProfessionType.MINER || trade == ProfessionType.LUMBERJACK
                || trade == ProfessionType.GROUNDSKEEPER || trade == ProfessionType.SHEPHERD
                || trade == ProfessionType.BUILDER).isPresent();
    }

    /**
     * Se o alvo fica dentro da coleira deste aldeão: a até {@value #OUTSIDE} blocos além da área da vila (Regra 399), ou,
     * sem caixa, a até {@value #RANGE} blocos da cama. Sem cama, ou com ofício livre, sempre.
     */
    public static boolean within(ServerWorld world, UUID villagerId, BlockPos target) {
        Optional<Worker> worker = VillageColonyMod.WORKERS.find(villagerId);

        if (worker.isEmpty() || isFree(worker.get().profession())
                || !(world.getEntity(villagerId) instanceof VillagerEntity villager)) {
            return true;
        }

        Optional<VillageBounds> area = areaOf(worker.get());

        if (area.isPresent()) {
            return inside(area.get(), target);
        }

        return home(world, villager).map(bed -> squared(bed, target) <= (long) RANGE * RANGE).orElse(true);
    }

    /** A caixa da colônia deste trabalhador, se já foi medida. */
    private static Optional<VillageBounds> areaOf(Worker worker) {
        return VillageColonyMod.COLONIES.find(worker.colonyId()).flatMap(Colony::bounds);
    }

    /** Se a coluna fica a até {@value #OUTSIDE} blocos além da área da vila — Regra 399. */
    static boolean inside(VillageBounds area, BlockPos at) {
        return area.containsColumn(at.getX(), at.getZ(), AREA_MARGIN + OUTSIDE);
    }

    /** Uma passada nesta colônia: quem está longe da cama volta. Diz quantos foram mandados ou levados de volta. */
    static int pass(ServerWorld world, Colony colony) {
        int recalled = 0;

        for (Worker worker : VillageColonyMod.WORKERS.ofColony(colony.id())) {
            if (isFree(worker.profession()) || !(world.getEntity(worker.villagerId()) instanceof VillagerEntity villager)) {
                continue;
            }

            Optional<BlockPos> bed = home(world, villager);
            Optional<VillageBounds> area = colony.bounds();

            if (bed.isEmpty() || (area.isPresent() ? inside(area.get(), villager.getBlockPos())
                    : squared(bed.get(), villager.getBlockPos()) <= (long) RANGE * RANGE)) {
                continue;
            }

            recalled += bringBack(villager, bed.get(), area.isPresent());
        }

        return recalled;
    }

    private static int bringBack(VillagerEntity villager, BlockPos bed, boolean byArea) {
        long distance = squared(bed, villager.getBlockPos());
        String why = byArea ? "more than " + OUTSIDE + " blocks outside the village (Regra 399)"
                : "more than " + RANGE + " blocks from its bed (Regra 372)";

        List.copyOf(VillageColonyMod.TASKS.assignedTo(villager.getUuid())).forEach(task -> task.release(why));
        villager.getBrain().remember(MemoryModuleType.WALK_TARGET, new WalkTarget(bed, SPEED, 1));
        VillageColonyMod.LOGGER.info("VC_LEASH worker={} walks back to its bed at {}, {} blocks away rule={}",
                villager.getUuid().toString().substring(0, 8), bed.toShortString(), (int) Math.sqrt((double) distance),
                byArea ? 399 : 372);
        return 1;
    }

    private static Optional<BlockPos> home(ServerWorld world, VillagerEntity villager) {
        return villager.getBrain().getOptionalRegisteredMemory(MemoryModuleType.HOME)
                .filter(home -> home.dimension().equals(world.getRegistryKey()))
                .map(GlobalPos::pos);
    }

    private static long squared(BlockPos a, BlockPos b) {
        long dx = (long) a.getX() - b.getX();
        long dz = (long) a.getZ() - b.getZ();

        return dx * dx + dz * dz;
    }
}
