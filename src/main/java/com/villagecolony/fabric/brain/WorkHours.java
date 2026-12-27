package com.villagecolony.fabric.brain;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.coordination.DayOff;
import com.villagecolony.core.coordination.WorkClock;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.world.ColonyDay;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.Activity;
import net.minecraft.entity.ai.brain.EntityLookTarget;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.WalkTarget;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Quando a colônia pode mandar no aldeão.
 *
 * <p>Uma regra só, em um lugar só, porque três pessoas perguntam: a
 * {@link GoToWorkTargetTask}, para decidir se age; o guarda de
 * travamento do lenhador, para não acusar de preso quem apenas não
 * pode andar; e o log, para dizer por que nada aconteceu. Se as
 * respostas pudessem divergir, o log passaria a mentir justamente no
 * caso que ele existe para explicar.
 */
public final class WorkHours {

    private WorkHours() {
    }

    /**
     * É hora de trabalhar, e nada mais urgente está acontecendo?
     *
     * <p><b>O dia inteiro é expediente</b>, e não a fatia que o Vanilla
     * chama de WORK — a janela é do {@link WorkClock}, e o porquê dela
     * está lá. Esta camada acrescenta só o que depende do aldeão.
     *
     * <p>Foi o que a sessão de 2026-08-18 mostrou: as linhas
     * {@code off hours} e {@code work time} alternando no relatório do
     * lenhador com o sol alto, e o relógio de travamento congelando em
     * 2.282 de 2.400 porque o expediente acabava antes de o guarda
     * fechar. A árvore inalcançável nunca era marcada, e o lenhador
     * voltava a ela no dia seguinte.
     *
     * <p>O que a Schedule dava de graça e agora é dito aqui: <b>criança
     * não trabalha</b>. A Schedule do bebê não tem WORK em hora alguma,
     * e ao deixar de perguntar a ela a colônia precisa perguntar isso
     * por conta própria.
     *
     * <p>Pânico e esconderijo continuam vindo antes: quando o sino toca
     * ou a incursão começa, o Brain torna essas Activities possíveis e o
     * trabalho espera.
     */
    public static boolean isWorkTime(ServerWorld world, VillagerEntity villager) {
        return isCalm(villager) && WorkClock.isWorkTime(world.getTimeOfDay()) && !isDayOff(world, villager);
    }

    /** A posição de cada mineiro na colônia, pela ordem do id, refeita a cada dia (Regra 435). */
    private static final Map<UUID, Integer> MINER_INDEX = new HashMap<>();

    private static long minerIndexDay = Long.MIN_VALUE;

    /**
     * Se este aldeão é mineiro da colônia e está de folga hoje (Regra 435, ADR-077): um dia em sete, escalonado pela
     * posição dele entre os mineiros da colônia ({@link DayOff}).
     */
    public static boolean isDayOff(ServerWorld world, VillagerEntity villager) {
        long day = ColonyDay.of(world);
        if (day != minerIndexDay) {
            MINER_INDEX.clear();
            minerIndexDay = day;
        }
        Integer index = MINER_INDEX.get(villager.getUuid());
        if (index == null) {
            Optional<Worker> worker = VillageColonyMod.WORKERS.find(villager.getUuid())
                    .filter(found -> found.profession().filter(ProfessionType.MINER::equals).isPresent());
            if (worker.isEmpty()) {
                return false;
            }
            List<UUID> miners = VillageColonyMod.WORKERS.ofColony(worker.get().colonyId()).stream()
                    .filter(other -> other.profession().filter(ProfessionType.MINER::equals).isPresent())
                    .map(Worker::villagerId).sorted().toList();
            for (int i = 0; i < miners.size(); i++) {
                MINER_INDEX.put(miners.get(i), i);
            }
            index = MINER_INDEX.getOrDefault(villager.getUuid(), 0);
        }
        return DayOff.isDayOff(ColonyDay.time(world), index);
    }

    /** Adulto, sem pânico e sem esconderijo: a colônia pode mandar nele, seja qual for a hora. */
    public static boolean isCalm(VillagerEntity villager) {
        return !villager.isBaby()
                && !villager.getBrain().hasActivity(Activity.PANIC)
                && !villager.getBrain().hasActivity(Activity.HIDE);
    }

    /** Quem está procurando parceiro agora: o Vanilla testa quem procura antes dos parceiros, no mesmo tique. */
    private static LivingEntity seeker;

    static {
        ServerMemory.register(WorkHours.class, () -> {
            seeker = null;
            MINER_INDEX.clear();
            minerIndexDay = Long.MIN_VALUE;
        });
    }

    /**
     * Se o aldeão pode conversar agora (Regra 429): o da colônia só na reunião da praça, das {@value WorkClock#WORK_END}
     * às {@value WorkClock#DUSK}; o que não é do mod, sempre (ADR-004). Com a trava desligada ({@link WorkFocus#isOn},
     * Regra 501), a qualquer hora.
     */
    public static boolean canSocialize(LivingEntity entity) {
        return !(entity instanceof VillagerEntity villager && villager.getWorld() instanceof ServerWorld world)
                || mayMeetNow(world, isOfColony(villager), isOfColony(villager));
    }

    /** A {@link #mayMeet regra pura} com o interruptor da Regra 501: desligado, a hora não conta, o povo conta. */
    private static boolean mayMeetNow(ServerWorld world, boolean seekerOfColony, boolean partnerOfColony) {
        return mayMeet(seekerOfColony, partnerOfColony, world.getTimeOfDay())
                || (seekerOfColony && partnerOfColony && !WorkFocus.isOn(world));
    }

    /**
     * A regra pura (Regra 429): os dois do mesmo povo — os dois da colônia ou os dois de fora — e, se forem da colônia,
     * só na hora da reunião.
     */
    public static boolean mayMeet(boolean seekerOfColony, boolean partnerOfColony, long timeOfDay) {
        return seekerOfColony == partnerOfColony && (!seekerOfColony || WorkClock.isGatheringTime(timeOfDay));
    }

    /** Se estes dois podem conversar agora (Regra 429). */
    public static boolean mayPair(LivingEntity one, LivingEntity other) {
        return canSocialize(one) && canSocialize(other) && !(one instanceof VillagerEntity a
                && other instanceof VillagerEntity b && isOfColony(a) != isOfColony(b));
    }

    /** O critério de quem procura parceiro: guarda quem é, para o critério do parceiro comparar. */
    public static boolean canSeek(LivingEntity entity) {
        seeker = entity;
        return canSocialize(entity);
    }

    /** O critério do parceiro: pode conversar agora e é do mesmo povo de quem procura. */
    public static boolean canBeSought(LivingEntity partner) {
        return seeker == null ? canSocialize(partner) : mayPair(seeker, partner);
    }

    /** Reavalia também conversas que já estavam em curso quando a hora ou o par deixou de valer. */
    public static boolean canTalkToCurrentTarget(VillagerEntity villager) {
        var target = villager.getBrain().getOptionalRegisteredMemory(MemoryModuleType.INTERACTION_TARGET);
        if (target.orElse(null) instanceof VillagerEntity partner && villager.getWorld() instanceof ServerWorld world
                && !mayMeetNow(world, isOfColony(villager), isOfColony(partner))) {
            dropSocialWalk(villager, partner);
            dropSocialWalk(partner, villager);
            return false;
        }
        return true;
    }

    /**
     * Se o aldeão pode namorar agora (Regra 464): o da colônia não procura par nem é procurado no expediente
     * ({@link WorkClock#isWorkTime}), salvo com a trava desligada ({@link WorkFocus#isOn}, Regra 501); o que não é do
     * mod, sempre (ADR-004). Na mina, nunca (Regra 475).
     */
    public static boolean mayCourt(LivingEntity entity) {
        return !(entity instanceof VillagerEntity villager && villager.getWorld() instanceof ServerWorld world)
                || ((mayCourt(isOfColony(villager), world.getTimeOfDay()) || !WorkFocus.isOn(world))
                && !MineArea.inside(villager));
    }

    /** A regra pura (Regra 464): o de fora sempre; o da colônia só fora do expediente. */
    public static boolean mayCourt(boolean ofColony, long timeOfDay) {
        return !ofColony || !WorkClock.isWorkTime(timeOfDay);
    }

    /**
     * O namoro em curso acaba no expediente (Regra 464): os dois esquecem o par e param de andar um para o outro.
     *
     * @return se havia par
     */
    public static boolean endCourtship(VillagerEntity villager) {
        var partner = villager.getBrain().getOptionalRegisteredMemory(MemoryModuleType.BREED_TARGET);

        if (partner.isEmpty()) {
            return false;
        }

        villager.getBrain().forget(MemoryModuleType.BREED_TARGET);

        if (partner.get() instanceof VillagerEntity other) {
            other.getBrain().forget(MemoryModuleType.BREED_TARGET);
            dropSocialWalk(villager, other);
            dropSocialWalk(other, villager);
        }

        return true;
    }

    /** Se o aldeão é da colônia (registrado como trabalhador do mod). */
    public static boolean isOfColony(VillagerEntity villager) {
        return VillageColonyMod.WORKERS.find(villager.getUuid()).isPresent();
    }

    private static void dropSocialWalk(VillagerEntity villager, VillagerEntity partner) {
        var brain = villager.getBrain();
        var target = brain.getOptionalRegisteredMemory(MemoryModuleType.WALK_TARGET).map(WalkTarget::getLookTarget);
        if (target.orElse(null) instanceof EntityLookTarget look && look.getEntity() == partner
                && brain.getOptionalRegisteredMemory(MemoryModuleType.BREED_TARGET).orElse(null) != partner) {
            brain.forget(MemoryModuleType.WALK_TARGET);
            villager.getNavigation().stop();
        }
    }
}
