package com.villagecolony.fabric.work;

import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.telemetry.model.ActivityKind;
import com.villagecolony.core.telemetry.model.ActivityState;
import com.villagecolony.core.telemetry.model.ActivityTraceEvent;
import com.villagecolony.core.telemetry.model.ControlledReason;
import com.villagecolony.core.telemetry.model.TargetKind;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Quem ficou preso onde a navegação não o tira — E47, 2026-09-24.
 *
 * <p><b>O defeito, medido no playtest de 24-09.</b> Um pedreiro ficou parado
 * em {@code -202, 62, -937} das 03:10 às 06:47, dez blocos abaixo da vila, e
 * a colônia o escalou para construir de novo a cada volta. Três construtores
 * diferentes caíram no mesmo ponto em {@code -211, 66, -954}, quatro em
 * {@code -196, 66, -949}. O guarda de imobilidade disparava e devolvia a
 * tarefa, mas nada tirava o aldeão do buraco — e a obra nunca terminava.
 *
 * <p><b>Dois congelamentos no mesmo lugar marcam o encalhado.</b> O primeiro
 * pode ser porta fechada ou outro aldeão no caminho; o segundo no mesmo
 * ponto é o terreno. A marca sai da escala de trabalho — ver
 * {@code Worker.strand} — e o {@link StrandedEscape} cava a saída.
 *
 * <p>Estado de sessão, esquecido ao parar o servidor. Um aldeão que continue
 * preso depois de recarregar é marcado de novo em dois congelamentos.
 */
public final class StrandedWorkers {

    static {
        ServerMemory.register(StrandedWorkers.class, StrandedWorkers::clearAll);
    }

    /** Até quantos blocos de distância dois congelamentos são "o mesmo lugar". */
    private static final int SAME_SPOT = 2;

    /** Onde cada trabalhador congelou da última vez, antes de ser marcado. */
    private static final Map<UUID, BlockPos> LAST_FREEZE = new HashMap<>();

    /** Os encalhados, e quantos degraus cada um já cavou nesta fuga. */
    private static final Map<UUID, Integer> STRANDED = new HashMap<>();

    /** Marcados cujo trabalho ainda não foi largado — ver {@link #dropMarkedJobs}. */
    private static final Set<UUID> DROP_JOBS = new HashSet<>();

    /**
     * Para onde ia quem encalhou abaixo do caminho, e por isso a altura que ele precisa alcançar —
     * deserto jogado, 2026-10-21: o mineiro que mora na casa baixa da vila (y63) ficava 20 abaixo da
     * boca da mina, a fuga o via no nível do chão em volta e o soltava "after 0 steps", nove vezes.
     */
    private static final Map<UUID, BlockPos> WAYS = new HashMap<>();

    /** Onde encalhou quem estava abaixo do caminho: a régua do prazo da subida. */
    private static final Map<UUID, BlockPos> STARTS = new HashMap<>();

    /** Quando encalhou abaixo do caminho, para a subida que não sobe ter prazo. */
    private static final Map<UUID, Long> SINCE = new HashMap<>();

    /** Até quando quem largou a subida não é marcado de novo abaixo do caminho. */
    private static final Map<UUID, Long> RESTING = new HashMap<>();

    /**
     * O prazo da subida abaixo do caminho — bancada do deserto, 2026-10-21: o construtor encalhou
     * abaixo do lote, a escada não ganhou altura ali ("no height gained", 129 vezes em 13 minutos)
     * e, pela regra da fuga que não desiste, ele perdeu a obra. Quem em dois minutos não sobe dois
     * blocos larga a subida e volta ao trabalho, e descansa dela por cinco minutos.
     */
    static final long CLIMB_DEADLINE = 2_400;

    static final long CLIMB_REST = 6_000;

    /** Onde a fuga soltou cada um sem ele ter cavado nem andado: "fora" só pela altura do terreno. */
    private static final Map<UUID, BlockPos> LEFT_IN_PLACE = new HashMap<>();

    /**
     * O ponto onde ele congelou duas vezes — E47, Regra 279. A altura do terreno em volta não prova que
     * ele anda; enquanto estiver ali, a fuga não o solta e o {@code ClimbOut} age, até o prazo de
     * tentativas levá-lo a um lugar seguro ({@code BedTeleport.toSafety}).
     */
    private static final Map<UUID, BlockPos> PINNED = new HashMap<>();

    private StrandedWorkers() {
    }

    /**
     * O guarda de imobilidade disparou para este trabalhador aqui.
     *
     * <p>Chamado por {@link WorkStall} no instante em que ele estoura, e só
     * então: é o sinal que as sete profissões já compartilham.
     *
     * @return se esta foi a vez que o marcou como encalhado
     */
    public static boolean frozeAt(UUID workerId, BlockPos where) {
        if (STRANDED.containsKey(workerId)) {
            return false;
        }

        BlockPos before = LAST_FREEZE.put(workerId, where.toImmutable());

        if (before == null || !sameSpot(before, where)) {
            return false;
        }

        BlockPos leftAt = LEFT_IN_PLACE.remove(workerId);
        boolean marked = strand(workerId, where, "frozen twice on the same spot", true);

        if (marked && leftAt != null && sameSpot(leftAt, where)) {
            VillageColonyMod.LOGGER.info("Worker {} is stranded again where it was let go without moving ({})"
                            + " — it stays in the escape until it leaves that spot",
                    workerId.toString().substring(0, 8), leftAt.toShortString());
        }

        // Regra 279: solto é quem saiu do ponto onde congelou, já no primeiro encalhe. A altura do terreno em
        // volta não prova que ele anda; parado ali, a fuga segue até o ClimbOut e o teleporte.
        if (marked) {
            PINNED.put(workerId, where.toImmutable());
        }

        return marked;
    }

    /**
     * Marca encalhado agora, sem esperar dois congelamentos — o curral, que o
     * {@link PenEscape} mede direto. Quem já está marcado fica como está.
     *
     * @return se esta foi a vez que o marcou
     */
    static boolean strandNow(UUID workerId, BlockPos where, String why) {
        return !STRANDED.containsKey(workerId) && strand(workerId, where, why, true);
    }

    /**
     * Marca encalhado sem largar a tarefa: quem cortou caminho por um curral de portão aberto sai
     * pelo portão em segundos e segue no que fazia (Regra 122). Fora da escala até sair, como os outros.
     */
    static boolean strandKeepingWork(UUID workerId, BlockPos where, String why) {
        return !STRANDED.containsKey(workerId) && strand(workerId, where, why, false);
    }

    /** O mesmo, para quem ficou abaixo de {@code way}: só sai ao chegar perto da altura dele. */
    static boolean strandBelow(UUID workerId, BlockPos where, BlockPos way, String why, long now) {
        if (RESTING.getOrDefault(workerId, Long.MIN_VALUE) > now) {
            return false;
        }

        boolean marked = strandNow(workerId, where, why);

        if (marked) {
            WAYS.put(workerId, way.toImmutable());
            STARTS.put(workerId, where.toImmutable());
            SINCE.put(workerId, now);
        }

        return marked;
    }

    /**
     * Se a subida abaixo do caminho venceu o prazo sem subir dois blocos ({@link #CLIMB_DEADLINE}):
     * então ele descansa dela por {@link #CLIMB_REST} e a fuga o solta.
     */
    static boolean climbGaveUp(UUID workerId, BlockPos feet, long now) {
        Long since = SINCE.get(workerId);
        BlockPos start = STARTS.get(workerId);

        if (since == null || start == null || now - since < CLIMB_DEADLINE
                || feet.getY() - start.getY() >= MinerSteps.CLIMB_OUT_BELOW) {
            return false;
        }

        RESTING.put(workerId, now + CLIMB_REST);

        return true;
    }

    /** Para onde ia quem encalhou abaixo do caminho. */
    static Optional<BlockPos> wayOf(UUID workerId) {
        return Optional.ofNullable(WAYS.get(workerId));
    }

    /** Até onde do destino a altura dele ainda diz que falta subir (Regra 548). */
    static final int WAY_NEAR = 32;

    /** Se o destino está longe na horizontal: a pé ele chega a qualquer altura, e subir aqui não ajuda (Regra 548). */
    static boolean isFar(BlockPos way, BlockPos feet) {
        return Math.max(Math.abs(way.getX() - feet.getX()), Math.abs(way.getZ() - feet.getZ())) > WAY_NEAR;
    }

    /**
     * Se já subiu até perto da altura para onde ia ({@code MinerSteps.CLIMB_OUT_BELOW}), ou se o destino está longe
     * ({@link #isFar}); sem destino, sim.
     */
    static boolean reachedTheWay(UUID workerId, BlockPos feet) {
        BlockPos way = WAYS.get(workerId);

        return way == null || isFar(way, feet) || way.getY() - feet.getY() < MinerSteps.CLIMB_OUT_BELOW;
    }

    /**
     * Se a fuga pode soltá-lo aqui, já no nível do terreno: ele alcançou a altura do caminho
     * ({@link #reachedTheWay}) e saiu do ponto onde congelou ({@link #PINNED}, Regra 279). Soltando sem
     * nenhum degrau cavado, guarda o ponto, para o próximo encalhe ali.
     */
    static boolean mayLeaveAt(UUID workerId, BlockPos feet) {
        BlockPos pin = PINNED.get(workerId);

        if (!reachedTheWay(workerId, feet) || (pin != null && sameSpot(pin, feet))) {
            return false;
        }

        if (pin == null && stepsDug(workerId) == 0) {
            LEFT_IN_PLACE.put(workerId, feet.toImmutable());
        }

        return true;
    }

    private static boolean strand(UUID workerId, BlockPos where, String why, boolean dropWork) {
        return VillageColonyMod.WORKERS.find(workerId).map(worker -> {
            worker.strand();
            STRANDED.put(workerId, 0);
            LAST_FREEZE.remove(workerId);

            // O trabalho em curso para: a fuga é o único condutor dele
            // enquanto estiver preso. Ver WorkerJobs. No próximo tique, e não
            // aqui: quem chama é o WorkStall, de dentro do laço do ofício, e
            // tirar o trabalho do mapa que ele percorre o quebraria.
            if (dropWork) {
                DROP_JOBS.add(workerId);
            }

            worker.profession().ifPresent(profession -> VillageColonyMod.ACTIVITY_TRACES.append(
                    worker.colonyId(),
                    new ActivityTraceEvent(
                            workerId,
                            WorkerStrikes.toActivityProfession(profession),
                            ActivityKind.UNKNOWN,
                            ActivityState.WAITING,
                            ControlledReason.WORK_STALLED,
                            TargetKind.NONE,
                            0)));

            VillageColonyMod.LOGGER.info(
                    "Worker {} is stranded at {} — {}; it {}, leaves the work queue and climbs its way out",
                    workerId.toString().substring(0, 8),
                    where.toShortString(),
                    why,
                    dropWork ? "drops its work" : "keeps its work");
            ActionJournal.action(workerId, "STRANDED", "", 0, where, why);

            return true;
        }).orElse(false);
    }

    /** Larga o trabalho de quem foi marcado desde o último tique. Chamado pela fuga, fora dos laços dos ofícios. */
    static void dropMarkedJobs() {
        if (DROP_JOBS.isEmpty()) {
            return;
        }

        for (UUID workerId : List.copyOf(DROP_JOBS)) {
            int released = WorkerJobs.dropAll(workerId, "worker stranded");

            if (released > 0) {
                VillageColonyMod.LOGGER.info("Stranded worker {} dropped its work — {} task(s) requeued",
                        workerId.toString().substring(0, 8), released);
            }
        }

        DROP_JOBS.clear();
    }

    /** Se este trabalhador está marcado como encalhado. */
    public static boolean isStranded(UUID workerId) {
        return STRANDED.containsKey(workerId);
    }

    /** Os encalhados agora. Cópia, para quem percorre poder soltar no meio. */
    static List<UUID> all() {
        return List.copyOf(STRANDED.keySet());
    }

    /** Quantos degraus este encalhado já cavou. */
    static int stepsDug(UUID workerId) {
        return STRANDED.getOrDefault(workerId, 0);
    }

    /** Mais um degrau cavado. */
    static void dugAStep(UUID workerId) {
        STRANDED.computeIfPresent(workerId, (id, steps) -> steps + 1);
    }

    /**
     * Ele saiu: volta à escala. Chamado pela fuga quando o aldeão chega ao
     * nível do terreno em volta.
     */
    static void release(UUID workerId) {
        STRANDED.remove(workerId);
        PINNED.remove(workerId);
        WAYS.remove(workerId);
        STARTS.remove(workerId);
        SINCE.remove(workerId);
        LAST_FREEZE.remove(workerId);
        DROP_JOBS.remove(workerId);

        VillageColonyMod.WORKERS.find(workerId).ifPresent(worker -> {
            worker.free();
            worker.profession().ifPresent(profession -> VillageColonyMod.ACTIVITY_TRACES.append(
                    worker.colonyId(),
                    new ActivityTraceEvent(
                            workerId,
                            WorkerStrikes.toActivityProfession(profession),
                            ActivityKind.UNKNOWN,
                            ActivityState.RECOVERED,
                            ControlledReason.NONE,
                            TargetKind.NONE,
                            0)));
        });
    }

    /** Esquece um trabalhador que saiu do registro. */
    static void forget(UUID workerId) {
        STRANDED.remove(workerId);
        PINNED.remove(workerId);
        LEFT_IN_PLACE.remove(workerId);
        WAYS.remove(workerId);
        STARTS.remove(workerId);
        SINCE.remove(workerId);
        RESTING.remove(workerId);

        DROP_JOBS.remove(workerId);
        LAST_FREEZE.remove(workerId);
    }

    /** Esquece tudo. Chamado ao abrir e ao parar o servidor. */
    public static void clearAll() {
        STRANDED.clear();
        PINNED.clear();
        LEFT_IN_PLACE.clear();
        WAYS.clear();
        STARTS.clear();
        SINCE.clear();
        RESTING.clear();
        DROP_JOBS.clear();
        LAST_FREEZE.clear();
    }

    private static boolean sameSpot(BlockPos a, BlockPos b) {
        return Math.abs(a.getX() - b.getX()) <= SAME_SPOT
                && Math.abs(a.getY() - b.getY()) <= SAME_SPOT
                && Math.abs(a.getZ() - b.getZ()) <= SAME_SPOT;
    }
}
