package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.ColonyEdits;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * O encalhado sobe até a superfície, e nunca desiste — 2026-10-01.
 *
 * <p><b>O que falhou.</b> Na sessão das 09:16 o mineiro 199ad062 cavou os 32
 * degraus da fuga e parou a y=56, quinze abaixo da superfície, "until someone
 * frees it". Os degraus eram contados ao cavar, não ao subir: o aldeão
 * dependia da navegação Vanilla para pisar em cada degrau, e o trabalho de
 * mineiro, que seguia correndo ao lado, o puxava de volta (ver
 * {@link WorkerJobs}). Metade dos degraus foi cavada sem ele sair do lugar.
 *
 * <p><b>Dois jeitos de subir, um depois do outro</b>, trocando quando o atual
 * passa {@link #NO_GAIN_PASSES} passagens sem ganhar altura:
 *
 * <ol>
 *   <li><b>escada</b> — o degrau do {@link StrandedEscape#planStep}, na direção
 *       da vila, e ele pisa nele;
 *   <li><b>túnel</b> (só o mineiro) — quando não há degrau, abre
 *       {@link #TUNNEL_LENGTH} blocos para o lado e tenta subir dali.
 * </ol>
 *
 * <p>Na escada e no túnel ninguém põe bloco debaixo dos pés (o pilar saiu por decisão do autor, 2026-10-21).
 *
 * <p><b>Nunca desiste, e ninguém fica preso mais de um dia</b> ({@link #LONGEST}, Regra 548): vencido o dia, ele vai para
 * o centro da vila. Esgotados os dois, recomeça pela escada. Só o que
 * a {@code BlockProtection} protege não é quebrado (Regra 3). Cada troca de
 * jeito é uma tentativa; {@link BedTeleport#STUCK_ATTEMPTS} tentativas sem sair
 * do lugar levam o aldeão para a cama dele (ADR-036 item 15), e o mineiro para a
 * subida rumo à borda da vila, que põe bloco onde falta piso ({@link ClimbOutward}, Regra 312).
 *
 * <p><b>Os movimentos são dele, não da navegação.</b> Pisar no degrau e
 * entrar no túnel vão pelo controle de movimento; a navegação Vanilla fica
 * parada enquanto ele sobe — ela dava "não alcança" para o bloco ao lado.
 */
final class ClimbOut {

    static {
        ServerMemory.register(ClimbOut.class, ClimbOut::clearAll);
    }

    /**
     * Os jeitos de subir: o degrau (natural, ou cavado pelo mineiro) e o túnel do mineiro. O pilar —
     * pôr bloco debaixo dos pés e subir na vertical — saiu por decisão do autor, 2026-10-21: "a
     * movimentação precisa ser a mais natural possível". A subida rumo à borda ({@link ClimbOutward}, Regra 312) é a
     * do mineiro depois de {@link BedTeleport#STUCK_ATTEMPTS} tentativas, e põe bloco onde falta piso.
     */
    enum Mode { STAIRS, TUNNEL, OUTWARD }

    /** Passagens (uma por segundo) sem subir antes de trocar de jeito. */
    static final int NO_GAIN_PASSES = 6;

    /** Quantos blocos o túnel anda para o lado antes de tentar subir de novo. */
    static final int TUNNEL_LENGTH = 3;

    /**
     * Quanto o túnel tem antes de dar lugar a outro jeito: até três passagens
     * por bloco (cavar os pés, cavar a cabeça, entrar). Com o prazo da escada
     * (6), o túnel era cortado no segundo bloco e nunca saía de baixo da vila
     * — sessão de 01-10, 23:36, 1.246 trocas de jeito em 41 minutos.
     */
    static final int TUNNEL_PASSES = TUNNEL_LENGTH * 3 + 2;

    /** Quantos blocos ele carrega para pôr debaixo dos pés. */
    private static final int POCKET_MAX = 16;

    /** Quanto tempo ele tem para pisar no degrau ou entrar no túnel. */
    private static final int MOVE_TICKS = 40;

    private static final double MOVE_SPEED = 0.6;


    /** O tempo máximo de uma fuga: um dia do jogo (Regra 548). */
    static final long LONGEST = com.villagecolony.core.coordination.WorkClock.DAY;

    /** Uma subida em andamento. */
    static final class Climb {

        Mode mode = Mode.STAIRS;

        int bestY;

        int startY;

        final long since;

        int noGain;

        Item pocketItem;

        int pocket;

        BlockPos moveTo;

        long moveSince;

        Direction tunnelWay;

        int tunnelLeft;

        long warnedAt = Long.MIN_VALUE / 2;

        long toldPlayersAt = Long.MIN_VALUE / 2;

        /** Fechado por blocos protegidos: pode atravessar peça da colônia (§9b-A). */
        boolean breakPieces;

        ColonyPos chest;

        /** Para onde a subida rumo à borda mira (Regra 312). */
        BlockPos outward;

        /** Quantos níveis cada jeito subiu, na ordem de {@link Mode}. */
        final Map<Mode, Integer> upBy = new EnumMap<>(Mode.class);

        Climb(int y, long now) {
            this.since = now;
            this.bestY = y;
            this.startY = y;
        }
    }

    private static final Map<UUID, Climb> CLIMBS = new HashMap<>();

    private ClimbOut() {
    }

    /** Se a fuga começada em {@code since} já passou de um dia (Regra 548). */
    static boolean isOverdue(long since, long now) {
        return now - since > LONGEST;
    }

    /** A cada tique: o passo para o degrau ou o túnel. */
    static void tick(ServerWorld world) {
        if (CLIMBS.isEmpty()) {
            return;
        }

        long now = world.getTime();

        for (Map.Entry<UUID, Climb> entry : CLIMBS.entrySet()) {
            if (!(world.getEntity(entry.getKey()) instanceof VillagerEntity villager) || !villager.isAlive()
                    || PenEscape.isEscaping(entry.getKey())) {
                continue;
            }

            Climb climb = entry.getValue();

            // Parado enquanto sobe: a navegação Vanilla e este controle
            // disputariam o mesmo aldeão.
            villager.getBrain().forget(MemoryModuleType.WALK_TARGET);
            villager.getNavigation().stop();

            if (MineReturn.isDriving(entry.getKey())) {
                MineReturn.drive(world, villager, entry.getKey(), climb.chest);
            } else if (climb.moveTo != null) {
                step(villager, climb, now);
            }
        }
    }

    /** Uma passagem: escolhe e faz a próxima ação da subida. */
    static void pass(ServerWorld world, VillagerEntity villager, UUID workerId, BlockPos home, ColonyPos chest) {
        BlockPos feet = villager.getBlockPos();
        long now = world.getTime();
        Climb climb = CLIMBS.computeIfAbsent(workerId, id -> new Climb(feet.getY(), now));

        climb.chest = chest;

        if (isOverdue(climb.since, now)
                && (BedTeleport.toVillage(world, villager, workerId, "a whole day stranded")
                        || BedTeleport.toBed(world, villager, workerId, "a whole day stranded"))) {
            return;
        }

        // Quem boia nunca está no chão, e na água corrente ficava ali até o fim do dia (Regra 681).
        if (climb.moveTo != null || (!villager.isOnGround() && !villager.isTouchingWater())) {
            return;
        }

        // Primeiro por onde ele desceu — pedido do autor, 2026-10-02.
        if (MineReturn.pass(world, villager, workerId)) {
            return;
        }

        // Regra 312: o mineiro com 5 tentativas no mesmo lugar sobe rumo à borda da vila, em vez de ir para a cama.
        if (climb.mode != Mode.OUTWARD && ClimbPolicy.mayReshape(workerId)
                && BedTeleport.attempts(workerId) >= BedTeleport.STUCK_ATTEMPTS) {
            ClimbOutward.begin(climb, workerId, feet);
        } else if (climb.mode != Mode.OUTWARD && BedTeleport.tooManyAttempts(world, villager, workerId)) {
            return;
        }

        if (feet.getY() > climb.bestY) {
            climb.upBy.merge(climb.mode, feet.getY() - climb.bestY, Integer::sum);
            climb.bestY = feet.getY();
            climb.noGain = 0;

            VillageColonyMod.LOGGER.info("Stranded worker {} climbed to {} by {} — {} level(s) up",
                    shortId(workerId), feet.toShortString(), climb.mode, climb.bestY - climb.startY);
        } else if (++climb.noGain >= (climb.mode == Mode.TUNNEL ? TUNNEL_PASSES : NO_GAIN_PASSES)
                && climb.mode != Mode.OUTWARD) {
            switchMode(workerId, climb, feet, next(climb.mode, workerId),
                    "no height gained in " + climb.noGain + " s");
        }

        switch (climb.mode) {
            case STAIRS -> stairs(world, villager, climb, workerId, feet, home, now);
            case TUNNEL -> ClimbReshape.tunnel(world, villager, climb, workerId, feet, home, now);
            case OUTWARD -> ClimbOutward.pass(world, villager, climb, workerId, feet, now);
        }
    }

    /**
     * O que sai do buraco e serve de bloco fica com ele, e vai para o baú quando ele sai ({@link #finish}).
     * Chamado pelo {@link StrandedEscape} ao cavar; devolve o que vai para o baú agora.
     */
    static ItemStack keep(UUID digger, ItemStack drop) {
        Climb climb = digger == null ? null : CLIMBS.get(digger);

        if (climb == null || !ClimbTerrain.isBuildingBlock(drop.getItem())
                || (climb.pocket > 0 && climb.pocketItem != drop.getItem())) {
            return drop;
        }

        int take = Math.min(drop.getCount(), POCKET_MAX - climb.pocket);

        if (take <= 0) {
            return drop;
        }

        climb.pocketItem = drop.getItem();
        climb.pocket += take;

        return drop.copyWithCount(drop.getCount() - take);
    }

    /** Em que pé está a subida, para o teste dizer onde parou. */
    static String stateOf(UUID workerId) {
        Climb climb = CLIMBS.get(workerId);

        return climb == null ? "none"
                : climb.mode + " best y " + climb.bestY + ", pocket " + climb.pocket + ", no gain " + climb.noGain
                        + ", up by stairs/tunnel " + climb.upBy.getOrDefault(Mode.STAIRS, 0) + "/"
                        + climb.upBy.getOrDefault(Mode.TUNNEL, 0);
    }

    /** Ele saiu: o que sobrou no bolso cai a seus pés, e a subida acaba. */
    static void finish(ServerWorld world, VillagerEntity villager, UUID workerId) {
        Climb climb = CLIMBS.remove(workerId);

        if (climb != null && climb.pocket > 0) {
            world.spawnEntity(new ItemEntity(world, villager.getX(), villager.getY() + 0.5, villager.getZ(),
                    new ItemStack(climb.pocketItem, climb.pocket)));
        }
    }

    static void forget(UUID workerId) {
        CLIMBS.remove(workerId);
        BedTeleport.forgetAttempts(workerId);
        MineReturn.forget(workerId);
    }

    static void clearAll() {
        CLIMBS.clear();
    }

    private static void stairs(ServerWorld world, VillagerEntity villager, Climb climb, UUID workerId,
            BlockPos feet, BlockPos home, long now) {

        boolean mayReshape = ClimbPolicy.mayReshape(workerId);
        Optional<StrandedEscape.Step> step = StrandedEscape.planStep(world, feet, home);

        // Não-mineiro: só degrau natural (sem quebrar). Se o perto exige quebra, procura num raio maior
        // e, sem nenhum, volta à vila pela cama sem tocar o mundo (regras de 15-10 e 20-10). Ver ClimbPolicy.giveUp.
        if (!mayReshape && step.filter(s -> s.toBreak().isEmpty()).isEmpty()) {
            step = StrandedEscape.naturalStepAround(world, feet, home);
        }

        if (step.isEmpty()) {
            if (mayReshape) {
                switchMode(workerId, climb, feet, Mode.TUNNEL, "no natural, dry step toward the village");
            } else {
                ClimbPolicy.giveUp(world, villager, workerId, feet);
            }

            return;
        }

        if (!step.get().toBreak().isEmpty()) {
            StrandedEscape.dig(world, step.get(), climb.chest, feet, workerId);
            villager.swingHand(Hand.MAIN_HAND);
        }

        moveTo(climb, step.get().standAt(), now);
    }

    private static void step(VillagerEntity villager, Climb climb, long now) {
        Vec3d target = Vec3d.ofBottomCenter(climb.moveTo);
        double dx = target.x - villager.getX();
        double dz = target.z - villager.getZ();

        boolean arrived = dx * dx + dz * dz <= 0.35 * 0.35 && Math.abs(villager.getY() - target.y) < 0.5;

        if (arrived || now - climb.moveSince > MOVE_TICKS) {
            if (!arrived && villager.isTouchingWater() && climb.moveTo.isWithinDistance(villager.getBlockPos(), 1.8)) {
                villager.requestTeleport(target.x, target.y, target.z); // na água ele não pula o degrau (Regra 681)
            }
            climb.moveTo = null;

            return;
        }

        villager.getMoveControl().moveTo(target.x, target.y, target.z, MOVE_SPEED);
    }

    static void moveTo(Climb climb, BlockPos to, long now) {
        climb.moveTo = to.toImmutable();
        climb.moveSince = now;
    }

    static void breakOne(ServerWorld world, VillagerEntity villager, Climb climb, UUID workerId, BlockPos at) {
        StrandedEscape.dig(world, new StrandedEscape.Step(at, List.of(at.toImmutable())), climb.chest,
                villager.getBlockPos(), workerId);
        villager.swingHand(Hand.MAIN_HAND);
    }

    /**
     * Para que modo ir quando o atual não ganha altura. O túnel é só do mineiro
     * — regra do autor, 2026-10-15: as outras profissões sobem apenas por degrau natural e não
     * remodelam o terreno, então ficam em {@code STAIRS}.
     */
    private static Mode next(Mode mode, UUID workerId) {
        if (!ClimbPolicy.mayReshape(workerId)) {
            return Mode.STAIRS;
        }

        return switch (mode) {
            case STAIRS -> Mode.TUNNEL;
            case TUNNEL -> Mode.STAIRS;
            case OUTWARD -> Mode.OUTWARD;
        };
    }

    private static void switchMode(UUID workerId, Climb climb, BlockPos feet, Mode to, String why) {
        VillageColonyMod.LOGGER.info("Stranded worker {} switches from {} to {} at {} — {}",
                shortId(workerId), climb.mode, to, feet.toShortString(), why);

        climb.mode = to;
        climb.noGain = 0;
        climb.tunnelWay = null;
        BedTeleport.attempt(workerId, feet);
    }

    static String shortId(UUID id) {
        return id.toString().substring(0, 8);
    }
}
