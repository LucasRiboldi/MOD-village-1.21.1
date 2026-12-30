package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.coordination.WorkClock;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.brain.PathQuestion;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.integration.VillageFocus;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * À noite, quem está preso longe da cama vai para ela — ADR-036 item 15, Regra 142 (autor 2026-10-28).
 *
 * <p>Na taiga simulada (10 dias, 0.3.102) todo aldeão era teleportado toda noite: a busca do jogo para em
 * 48 blocos e 768 nós, e quem dormia a mais que isso nunca tinha caminho — 66 dos 114 teleportes — e a
 * conferência teleportava na primeira volta, antes de o aldeão dar um passo. Agora a busca vai a
 * {@link #HOME_RANGE} blocos com {@link #NODE_MULTIPLIER}× os nós, e sem caminho o aldeão só vai à cama se
 * ficou parado (menos de {@link #MOVED} blocos) em {@link #STILL_CHECKS} conferências seguidas. Com caminho, mas parado em
 * {@link #STILL_WITH_PATH} conferências seguidas, ele também vai: o caminho não serve (Regra 551). O pastor com um animal
 * na corda fica fora enquanto a entrega estiver em curso (Regras 403 e 572). Sem cama, quem está parado fora da vila
 * vai para o centro (Regra 572); dentro dela, vai quem passa {@link #STILL_CHECKS} conferências sem caminho até o centro e
 * sem chegar mais perto dele, mesmo andando (Regra 711). Ver {@link BedTeleport}.
 */
final class NightHome {

    static {
        ServerMemory.register(NightHome.class, NightHome::clearAll);
    }

    /** De quanto em quanto tempo cada aldeão tem o caminho de casa conferido. */
    static final int CHECK_EVERY = 600;

    /** Quantos moradores de uma vila procuram caminho por passagem, que é de um segundo (Regra 772). */
    static final int PER_PASS = 2;

    /** Já está em casa: a esta distância da cama não se procura caminho. */
    private static final int AT_HOME = 2;

    /** Até onde a busca do caminho de casa vai — o jogo dá 48 ao aldeão. */
    static final double HOME_RANGE = 128;

    /** Quantas vezes os nós da busca do jogo a busca de casa pode visitar. */
    static final float NODE_MULTIPLIER = 4;

    /** O passo do aldeão na caminhada comum do jogo. */
    private static final double WALK_SPEED = 0.5;

    /** Andou ao menos isto desde a conferência anterior: está indo, não está preso. */
    static final int MOVED = 3;

    /** Quantas conferências seguidas parado e sem caminho levam à cama. */
    static final int STILL_CHECKS = 2;

    /** Quantas conferências seguidas parado, mesmo com caminho, levam à cama (Regra 551). */
    static final int STILL_WITH_PATH = 3;

    private static final Map<UUID, Long> NEXT_CHECK = new HashMap<>();

    /** Onde cada aldeão sem caminho estava na conferência anterior, e quantas seguidas ficou ali. */
    private static final Map<UUID, Still> STILL = new HashMap<>();

    private record Still(BlockPos at, int checks) {
    }

    private NightHome() {
    }

    static void clearAll() {
        NEXT_CHECK.clear();
        STILL.clear();
    }

    /** Uma passagem por todos os trabalhadores das colônias que trabalham. */
    static void pass(ServerWorld world) {
        MineBunkers.pass(world); // o mineiro dentro da mina dorme no bunker (Regra 434, ADR-077)

        if (!WorkClock.isRestTime(world.getTimeOfDay())) {
            STILL.clear();

            return;
        }

        long now = world.getTime();

        for (Colony colony : VillageColonyMod.COLONIES.all()) {
            if (!VillageFocus.isWorking(world, colony.id())) {
                continue;
            }

            passOver(world, colony, now);
        }
    }

    /** Uma passagem pelos trabalhadores desta colônia; devolve quantos tiveram o caminho procurado. */
    static int passOver(ServerWorld world, Colony colony, long now) {
        int searched = 0;

        for (Worker worker : VillageColonyMod.WORKERS.ofColony(colony.id())) {
            UUID id = worker.villagerId();

            // Quem deitou fecha a porta da casa — ADR-037 V2.
            if (world.getEntity(id) instanceof VillagerEntity sleeper && sleeper.isSleeping()) {
                sleeper.getSleepingPosition()
                        .ifPresent(bed -> HouseDoors.closeOnce(world, sleeper, bed));
            }

            if (now < NEXT_CHECK.getOrDefault(id, Long.MIN_VALUE)
                    || !(world.getEntity(id) instanceof VillagerEntity villager)
                    || !villager.isAlive() || villager.isSleeping()) {
                continue;
            }

            if (isHome(villager, BedTeleport.bedOf(world, villager))) {
                NEXT_CHECK.put(id, now + CHECK_EVERY);
                STILL.remove(id);
                continue;
            }

            if (searched == PER_PASS) {
                continue; // a vez dele vem numa das próximas passagens
            }

            NEXT_CHECK.put(id, now + CHECK_EVERY);
            check(world, villager, id);
            searched++;
        }

        return searched;
    }

    /** Confere um aldeão: vai à cama ou, sem cama, ao centro (Regras 142, 572 e 711). */
    static boolean check(ServerWorld world, VillagerEntity villager, UUID workerId) {
        Optional<BlockPos> bed = BedTeleport.bedOf(world, villager);
        BlockPos here = villager.getBlockPos();
        Optional<Colony> colony = bed.isPresent() ? Optional.empty() : colonyWithoutBed(world, villager, workerId);
        boolean inside = colony.isPresent() && isInside(colony.get(), villager);
        Optional<BlockPos> center = inside ? WalkCenter.feet(world, colony.get()) : Optional.empty();

        if (WorkTargets.isLeadingAnimal(workerId)
                || (bed.isPresent() ? isHome(villager, bed) : colony.isEmpty())
                || (inside && (center.isEmpty() || pathTo(villager, center.get(), false)))) {
            STILL.remove(workerId);

            return false;
        }

        boolean path = bed.isPresent() && pathTo(villager, bed.get(), true);
        Still before = STILL.get(workerId);
        // No vale dentro da vila ele anda sem sair de lá: só conta como ida o que o deixa mais perto do centro (Regra 711).
        boolean stuck = before != null && (center.isEmpty() ? before.at().isWithinDistance(here, MOVED)
                : distance(before.at(), center.get()) - distance(here, center.get()) < MOVED);
        int checks = stuck ? before.checks() + 1 : 1;

        if (checks < (path ? STILL_WITH_PATH : STILL_CHECKS)) {
            // Sem caminho inteiro, mas talvez andando: o cérebro do jogo vai por trechos. Espera a próxima.
            STILL.put(workerId, new Still(here, checks));

            return false;
        }

        STILL.remove(workerId);

        if (bed.isEmpty()) {
            return BedTeleport.toSafety(world, villager, workerId, center.isPresent()
                    ? "no bed and no path to the village center at night" : "stuck outside the village without a bed at night");
        }
        return BedTeleport.toBed(world, villager, workerId, path ? "still at night with a path home it does not follow"
                : "stuck with no path home at night");
    }

    /** Se ele já está junto da cama dele. */
    private static boolean isHome(VillagerEntity villager, Optional<BlockPos> bed) {
        return bed.isPresent() && villager.getBlockPos().isWithinDistance(bed.get(), AT_HOME);
    }

    /** A colônia do aldeão sem cama; vazio quando a cama lembrada pode existir ou ele não é de colônia. */
    private static Optional<Colony> colonyWithoutBed(ServerWorld world, VillagerEntity villager, UUID workerId) {
        // Cama lembrada num pedaço descarregado ainda pode existir (Regra 572).
        boolean unverifiedHome = villager.getBrain().getOptionalRegisteredMemory(MemoryModuleType.HOME)
                .filter(home -> home.dimension().equals(world.getRegistryKey()))
                .filter(home -> !world.isChunkLoaded(home.pos())).isPresent();
        return unverifiedHome ? Optional.empty() : VillageColonyMod.WORKERS.find(workerId)
                .flatMap(worker -> VillageColonyMod.COLONIES.find(worker.colonyId()));
    }

    private static double distance(BlockPos from, BlockPos to) {
        return Math.sqrt(from.getSquaredDistance(to));
    }

    private static boolean isInside(Colony colony, VillagerEntity villager) {
        return colony.bounds().map(box -> box.containsColumn(villager.getBlockX(), villager.getBlockZ()))
                .orElseGet(() -> VillageFocus.isInside(colony, villager.getBlockX(), villager.getBlockZ()));
    }

    /**
     * O caminho até {@code target}, buscado até {@link #HOME_RANGE} blocos; o atributo e os nós voltam ao normal. Com
     * {@code walk} o aldeão segue por ele — Regra 513: a busca do jogo visita 768 nós, e a escada da mina pede mais de mil,
     * então sozinho ele só acha meio caminho. Com meio caminho em curso, {@code findPathTo} devolve o próprio meio caminho;
     * por isso ele para antes. Sem {@code walk} é só pergunta, e o caminho em uso não muda ({@link PathQuestion}, Regra 808).
     */
    private static boolean pathTo(VillagerEntity villager, BlockPos target, boolean walk) {
        EntityAttributeInstance follow = villager.getAttributeInstance(EntityAttributes.GENERIC_FOLLOW_RANGE);
        double usual = follow == null ? 0 : follow.getBaseValue();
        EntityNavigation navigation = walk ? villager.getNavigation() : PathQuestion.probe(villager);
        Path before = navigation.getCurrentPath();

        navigation.stop();

        try {
            if (follow != null) {
                follow.setBaseValue(Math.max(usual, HOME_RANGE));
            }
            navigation.setRangeMultiplier(NODE_MULTIPLIER);

            Path path = navigation.findPathTo(target, 1);
            boolean reaches = path != null && path.reachesTarget();

            if (walk) {
                navigation.startMovingAlong(reaches ? path : before, WALK_SPEED);
            }

            return reaches;
        } finally {
            if (follow != null) {
                follow.setBaseValue(usual);
            }
            navigation.resetRangeMultiplier();
        }
    }
}
