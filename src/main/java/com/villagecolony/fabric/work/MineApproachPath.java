package com.villagecolony.fabric.work;

import com.villagecolony.core.type.ServerMemory;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.ai.pathing.MobNavigation;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * O percurso por etapas até a boca da mina — decisão do autor, 2026-10-14.
 *
 * <p><b>O problema</b> (playtest 14-10, Spark {@code MiIM0AisSh}): numa vila grande o mineiro
 * recebia a boca da mina como alvo único de caminhada a ~95 blocos, e a navegação do jogo não
 * traça um caminho tão longo de uma vez — o aldeão ficava {@code walking to nowhere}, minerando 0%.
 *
 * <p><b>A solução</b>: quando a navegação não alcança a boca inteira, o mineiro anda até o
 * <b>fim do caminho parcial</b> que o pathfinder de fato encontrou ({@link Path#getEnd()}) — uma
 * posição caminhável real no rumo da boca, nunca uma divisão geométrica de uma reta. Ao chegar,
 * recalcula e avança o próximo trecho. A boca e o caracol de descida ({@link MineEntrance},
 * {@link com.villagecolony.core.construction.model.MineShaft}) continuam donos do resto do percurso.
 *
 * <p><b>O que NÃO faz</b>: não decide a falha nem libera a tarefa. Quem mede "não chegou mais perto
 * da pedra nem desceu" e cede a tarefa é o guarda de descida que já existe
 * ({@link MineLease#outOfTimeOnRoute} e Regra 573).
 * Assim não há dois sistemas de travamento (ressalva do autor): este só escolhe o alvo de
 * <b>caminhada</b>; o destino da tarefa ({@code job.target}) não muda.
 *
 * <p>Confirmado no código (Yarn 1.21.1): {@code findPathTo(BlockPos, int)} devolve {@code Path} ou
 * {@code null}. A chegada usa a posição final real em três eixos, como em
 * {@link MinerDirectPath}, pois a navegação pode mudar a altura do alvo (Regra 29).
 */
final class MineApproachPath {

    static {
        ServerMemory.register(MineApproachPath.class, MineApproachPath::clearAll);
    }

    /** De quanto em quanto tempo o caminho até a boca é refeito (rede de segurança). */
    static final int RECHECK_TICKS = 200;

    /** Folga: o caminho pode parar a esta distância da boca e ainda contar como "chega". */
    static final int NEAR = 2;

    /** Quanto o fim de um caminho parcial precisa encurtar até a boca para valer como avanço. */
    static final double PROGRESS_MIN = 2.0;

    private static final class Approach {
        final BlockPos mouth;
        BlockPos origin;
        BlockPos waypoint;
        double closest;
        long at;
        boolean mineRoad;

        Approach(BlockPos mouth, BlockPos origin, BlockPos waypoint, double closest, long at) {
            this.mouth = mouth;
            this.origin = origin;
            this.waypoint = waypoint;
            this.closest = closest;
            this.at = at;
        }
    }

    private static final Map<UUID, Approach> APPROACHES = new HashMap<>();

    private static final long RETRY_AFTER = 600;
    private record BlockedLeg(UUID mine, BlockPos origin, long at) {
    }

    private static final Map<UUID, BlockedLeg> BLOCKED = new HashMap<>();

    private MineApproachPath() {
    }

    /**
     * O alvo de caminhada do mineiro rumo à {@code mouth}: a própria boca quando a navegação a
     * alcança, ou o fim do caminho parcial (um waypoint caminhável) quando não.
     *
     * <p>Nunca devolve posição que não venha de um caminho do jogo. Quando não há caminho nenhum
     * ({@code path == null}), devolve a boca inalterada e deixa o guarda de descida medir a falta
     * de progresso — não reinstala um waypoint inventado.
     */
    static BlockPos toward(ServerWorld world, VillagerEntity villager, BlockPos mouth) {
        return toward(world, villager, mouth, null);
    }

    /** O caminho da vila fornece etapas curtas para a boca no alto (Regra 574). */
    static BlockPos towardMine(ServerWorld world, VillagerEntity villager, BlockPos mouth, UUID colonyId) {
        return toward(world, villager, mouth, colonyId);
    }

    /** A rua no alto já tem um trecho que a navegação confirma (Regra 574). */
    static boolean hasHighRoad(ServerWorld world, VillagerEntity villager, BlockPos mouth, UUID colonyId) {
        UUID worker = villager.getUuid();
        Approach known = APPROACHES.get(worker);
        if (!MineRoadWalk.isHigh(villager.getBlockPos(), mouth)
                && (known == null || !known.mineRoad || !known.mouth.equals(mouth))) {
            return false;
        }
        towardMine(world, villager, mouth, colonyId);
        Approach checked = APPROACHES.get(worker);
        return checked != null && checked.mineRoad && checked.mouth.equals(mouth);
    }

    private static BlockPos toward(ServerWorld world, VillagerEntity villager, BlockPos mouth,
                                   @org.jspecify.annotations.Nullable UUID colonyId) {
        UUID id = villager.getUuid();
        long now = world.getTime();
        Approach known = APPROACHES.get(id);

        // Boca mudou: recomeça o episódio (limpa estado antigo).
        if (known != null && !known.mouth.equals(mouth)) {
            known = null;
            APPROACHES.remove(id);
        }

        BlockPos origin = villager.getBlockPos();
        boolean onMineRoad = colonyId != null && (MineRoadWalk.isHigh(origin, mouth)
                || (known != null && known.mineRoad));
        if (onMineRoad && !villager.isOnGround() && !villager.isInFluid() && !villager.hasVehicle()) {
            return known == null || known.waypoint == null ? mouth : known.waypoint;
        }
        boolean moved = known != null && !origin.equals(known.origin);
        boolean atWaypoint = moved && known.waypoint != null && !known.waypoint.equals(mouth)
                && origin.isWithinDistance(known.waypoint.toCenterPos(), NEAR + 1.0);

        // Recalcula ao chegar no waypoint, ao vencer a janela, ou sem estado ainda.
        boolean recompute = known == null || atWaypoint || (moved && known.waypoint == null)
                || now - known.at >= RECHECK_TICKS;

        if (!recompute) {
            return known.waypoint == null ? mouth : known.waypoint;
        }

        EntityNavigation navigation = onMineRoad ? roadProbe(world, villager) : villager.getNavigation();
        Path path = navigation.findPathTo(mouth, NEAR);
        double toMouth = dist(origin, mouth);
        BlockPos end = path == null || path.getEnd() == null ? null : path.getEnd().getBlockPos();

        // A navegação alcança a boca (inteira ou a NEAR dela): o alvo é a boca.
        if (MinerDirectPath.endReachesApproach(end, mouth)) {
            Approach next = new Approach(mouth.toImmutable(), origin.toImmutable(), mouth.toImmutable(),
                    Math.min(toMouth, known == null ? toMouth : known.closest), now);
            next.mineRoad = onMineRoad;
            APPROACHES.put(id, next);

            return mouth;
        }

        if (onMineRoad && colonyId != null) {
            var street = MineRoadWalk.next(world, navigation, origin, colonyId, mouth);
            if (street.isPresent()) {
                Approach next = new Approach(mouth.toImmutable(), origin.toImmutable(), street.get(),
                        Math.min(toMouth, known == null ? toMouth : known.closest), now);
                next.mineRoad = true;
                APPROACHES.put(id, next);
                return street.get();
            }
        }

        // Caminho parcial: o fim é um waypoint caminhável, se encurta a distância à boca com
        // progresso útil. Sem caminho (path==null) ou sem progresso: mantém o alvo e deixa o
        // guarda de descida contar a falta de avanço.
        if (end != null) {
            double endToMouth = dist(end, mouth);
            double best = known == null ? toMouth : Math.min(toMouth, known.closest);

            if (usefulProgress(endToMouth, best) && !end.equals(villager.getBlockPos())) {
                APPROACHES.put(id, new Approach(mouth.toImmutable(), origin.toImmutable(), end.toImmutable(), endToMouth, now));

                return end;
            }
        }

        double best = known == null ? toMouth : Math.min(toMouth, known.closest);
        APPROACHES.put(id, new Approach(mouth.toImmutable(), origin.toImmutable(), null, best, now));

        return mouth;
    }

    private static EntityNavigation roadProbe(ServerWorld world, VillagerEntity villager) {
        // A busca troca o alvo interno da navegação. A sondagem não deve mexer no caminho em uso (Regra 574).
        MobNavigation navigation = new MobNavigation(villager, world);
        navigation.setCanPathThroughDoors(true);
        navigation.setCanSwim(true);
        return navigation;
    }

    /** Daqui para longe, o fazendeiro e o construtor também andam por etapas. */
    static final int FAR = 24;

    /**
     * O alvo de caminhada de quem não é mineiro: o próprio destino quando perto, ou a etapa do
     * caminho parcial ({@link #toward}) quando longe — deserto jogado, 2026-10-20: na vila da duna à
     * beira d'água o fazendeiro parou a 54 blocos da roça e o construtor a 46 da obra, a navegação do
     * jogo sem traçar o caminho inteiro (541 "the path does not reach it" numa rodada da bancada).
     */
    static BlockPos legToward(ServerWorld world, VillagerEntity villager, BlockPos target) {
        if (villager.getBlockPos().isWithinDistance(target, FAR)) {
            return target;
        }

        // Sem caminho parcial que avance, a perna em linha reta na superfície (WalkLegs): na bancada,
        // o fazendeiro à beira d'água ficava com o próprio alvo e parado a 54 blocos dele.
        BlockPos step = toward(world, villager, target);

        return step.equals(target) ? WalkLegs.towards(world, villager.getBlockPos(), target).orElse(target) : step;
    }

    /**
     * Se o fim de um caminho parcial é progresso útil: encurta a menor distância já atingida à
     * boca por ao menos {@link #PROGRESS_MIN} (tolera pequenas oscilações e waypoint repetido).
     * Lógica pura — exercitada em {@code MineApproachProgressTest}.
     */
    static boolean usefulProgress(double endToMouth, double closest) {
        return endToMouth <= closest - PROGRESS_MIN;
    }

    private static double dist(BlockPos a, BlockPos b) {
        return Math.sqrt(a.getSquaredDistance(b));
    }

    /** Uma descida falhou depois de o mineiro tentar o desvio (Regra 29). */
    static void blocked(long now, UUID workerId, UUID mine, BlockPos origin) {
        BLOCKED.values().removeIf(leg -> now - leg.at() >= RETRY_AFTER);
        BLOCKED.put(workerId, new BlockedLeg(mine, origin.toImmutable(), now));
    }

    static boolean isWaiting(long now, UUID workerId, UUID mine, BlockPos origin) {
        BlockedLeg leg = BLOCKED.get(workerId);

        if (leg == null || !leg.mine().equals(mine)) {
            return false;
        }

        if (now - leg.at() >= RETRY_AFTER || origin.getManhattanDistance(leg.origin()) > NEAR) {
            BLOCKED.remove(workerId);

            return false;
        }

        return true;
    }

    static void forgetWorker(UUID workerId) {
        forget(workerId);
        BLOCKED.remove(workerId);
    }

    /** Esquece o percurso deste mineiro — ao liberar a tarefa ou entrar no nível. */
    static void forget(UUID workerId) {
        APPROACHES.remove(workerId);
    }

    static void clearAll() {
        APPROACHES.clear();
        BLOCKED.clear();
    }
}
