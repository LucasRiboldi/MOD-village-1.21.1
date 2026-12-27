package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.ColonyEdits;
import com.villagecolony.core.movement.DetourMoves;
import com.villagecolony.core.movement.DetourPlanner;
import com.villagecolony.core.movement.Terrain;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.integration.BlockBreakTime;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.MineFlooding;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Anda um desvio do {@link DetourPlanner}, cavando e pondo bloco — ADR-025,
 * fase 2.
 *
 * <p><b>Um passo de cada vez, e cada passo perguntado de novo.</b> Antes de
 * cada vizinho, as ações vêm do {@link DetourMoves} contra o mundo de agora: o
 * que o planejador viu pode ter mudado (água que chegou, jogador que pôs
 * bloco). Se um passo da rota de trabalho do mineiro fica inviável, o desvio
 * tenta replanejar dos pés atuais antes de encerrar (ADR-025).
 *
 * <p><b>Primeiro abre, depois põe, depois anda.</b> Cavar leva o tempo da
 * ferramenta, como a picareta do mineiro ({@link BlockBreakTime}); pôr é um
 * tique. Andar é a navegação Vanilla, um bloco por vez — o vizinho já aberto e
 * com chão é o caminho mais curto que ela conhece.
 *
 * <p><b>Nada se perde, e o material vem da colônia.</b> O que sai vai para o
 * baú do trabalhador (ou cai no chão, se não couber); o pedregulho que se põe
 * sai do mesmo baú. Sem pedregulho no baú, a pedra é criada e vai para o
 * diário (A-5, Regra 395). O desvio nunca termina num telhado (Regra 395).
 */
public final class DetourWalker {

    /** O que o passo deste tique deu. */
    public enum Status { WALKING, DONE, FAILED }

    /** Quanto se espera o aldeão chegar ao vizinho já aberto e com chão. */
    static final int STEP_TICKS = 100;

    /** Quanto se espera quem boia: na água corrente ele não encosta no chão, não pula, e é posto no passo (Regra 681). */
    private static final int FLOAT_TICKS = 40;

    /** O passo de quem anda pelo controle de movimento, como o das tasks Vanilla. */
    private static final double STEER_SPEED = 0.6;

    private static final ItemStack LOOT_TOOL = new ItemStack(Items.IRON_PICKAXE);

    private final UUID workerId;

    /** Limite compartilhado entre sair da rota e perder um passo da rota de trabalho da mina (ADR-025). */
    static final int MAX_REPLANS = 3;

    private List<ColonyPos> steps;

    private final Set<ColonyPos> keep;

    private final ColonyPos toward;

    private final Predicate<ColonyPos> goal;

    private final boolean partial;

    /** Como o mundo é lido: o de sempre, ou com a casca da vila selada (retorno do encalhado). */
    private final Function<ServerWorld, Terrain> terrain;

    /**
     * Se anda pelo controle de movimento em vez do destino de trabalho: o
     * encalhado não tem a tarefa de andar rodando — 2026-10-02.
     */
    private final boolean steer;

    /** Quanto custa construir para andar: o de sempre, ou o do mineiro (descer antes de ir de lado). */
    private final DetourMoves.Costs costs;

    private boolean reachesGoal;

    private int replans;

    private ColonyPos from;

    private int index;

    private BlockPos breaking;

    private int progress;

    private int required;

    private int ticksOnStep;

    private int dug;

    private int placed;

    private String why = "";

    private DetourWalker(
            UUID workerId, ColonyPos from, DetourPlanner.Detour detour, Set<ColonyPos> keep,
            ColonyPos toward, Predicate<ColonyPos> goal, boolean partial,
            Function<ServerWorld, Terrain> terrain, boolean steer, DetourMoves.Costs costs) {
        this.terrain = terrain;
        this.steer = steer;
        this.costs = costs;
        this.workerId = workerId;
        this.from = from;
        this.steps = detour.steps();
        this.keep = keep;
        this.reachesGoal = detour.reachesGoal();
        this.toward = toward;
        this.goal = goal;
        this.partial = partial;
    }

    /**
     * Planeja o desvio de {@code feet} até algum lugar que satisfaça {@code goal}.
     *
     * @param keep blocos que o desvio não cava nem ocupa
     * @param partial se aceita o trecho que mais se aproxima quando não chega
     */
    public static Optional<DetourWalker> plan(
            ServerWorld world, UUID workerId, BlockPos feet, BlockPos toward,
            Predicate<BlockPos> goal, Set<BlockPos> keep, boolean partial) {

        return plan(world, workerId, feet, toward, goal, keep, partial, WorldTerrain::new, false);
    }

    /**
     * O mesmo, lendo o mundo por {@code terrain} e, com {@code steer}, andando
     * pelo controle de movimento — o retorno do encalhado ({@link MineReturn}).
     */
    static Optional<DetourWalker> plan(
            ServerWorld world, UUID workerId, BlockPos feet, BlockPos toward,
            Predicate<BlockPos> goal, Set<BlockPos> keep, boolean partial,
            Function<ServerWorld, Terrain> terrain, boolean steer) {

        return plan(world, workerId, feet, toward, goal, keep, partial, terrain, steer, DetourMoves.Costs.DEFAULT);
    }

    /** O mesmo, com o custo de construir de {@code costs} — o mineiro desce antes de ir de lado. */
    static Optional<DetourWalker> plan(
            ServerWorld world, UUID workerId, BlockPos feet, BlockPos toward,
            Predicate<BlockPos> goal, Set<BlockPos> keep, boolean partial,
            Function<ServerWorld, Terrain> terrain, boolean steer, DetourMoves.Costs costs) {

        ColonyPos start = MinecraftTypeAdapter.toColonyPos(feet);
        Set<ColonyPos> kept = keep.stream().map(MinecraftTypeAdapter::toColonyPos).collect(Collectors.toSet());
        ColonyPos aim = MinecraftTypeAdapter.toColonyPos(toward);
        Predicate<ColonyPos> reached = at -> goal.test(MinecraftTypeAdapter.toBlockPos(at));

        return DetourPlanner.plan(terrain.apply(world), start, aim, reached, kept, partial, costs)
                .filter(detour -> !detour.steps().isEmpty())
                .filter(detour -> !climbsOntoARoof(world, workerId, feet, detour.steps()))
                .map(detour -> new DetourWalker(
                        workerId, start, detour, kept, aim, reached, partial, terrain, steer, costs));
    }

    /**
     * O desvio que termina num telhado, ou que passa por um saindo do chão, não se anda: o telhado não é destino
     * (Regras 394 e 395). Quem já está no telhado pode passar por ele para descer.
     */
    static boolean climbsOntoARoof(ServerWorld world, UUID workerId, BlockPos feet, List<ColonyPos> steps) {
        BlockPos last = MinecraftTypeAdapter.toBlockPos(steps.get(steps.size() - 1));
        boolean refused = ReachMap.isRoof(world, last)
                || (!ReachMap.isRoof(world, feet)
                && steps.stream().map(MinecraftTypeAdapter::toBlockPos).anyMatch(at -> ReachMap.isRoof(world, at)));

        if (refused) {
            VillageColonyMod.LOGGER.info(
                    "VC_DETOUR_ROOF_REFUSED worker={} from={} to={} rule=395",
                    workerId.toString().substring(0, 8), feet.toShortString(), last.toShortString());
        }

        return refused;
    }

    /** Um tique do desvio. */
    public Status tick(ServerWorld world, VillagerEntity villager, ColonyPos chest) {
        return tick(world, villager, chest, false);
    }

    /** Na rota de trabalho da mina, uma mudança de terreno permite replanejar antes da desistência (ADR-025). */
    Status tickMining(ServerWorld world, VillagerEntity villager, ColonyPos chest) {
        return tick(world, villager, chest, true);
    }

    private Status tick(ServerWorld world, VillagerEntity villager, ColonyPos chest, boolean replanBlockedStep) {
        if (index >= steps.size()) {
            return Status.DONE;
        }

        ColonyPos step = steps.get(index);
        ColonyPos here = MinecraftTypeAdapter.toColonyPos(villager.getBlockPos());

        if (here.equals(step)) {
            from = step;
            index++;
            ticksOnStep = 0;

            return index >= steps.size() ? Status.DONE : Status.WALKING;
        }

        // <b>Ele saiu do caminho</b> — 2026-09-26. A um bloco do passo ou de
        // onde partiu é o próprio passo acontecendo (pulo, degrau); mais longe
        // que isso ele caiu ou foi empurrado, e o passo que ficou para trás
        // não se alcança mais. Replaneja de onde ele está.
        if (breaking == null && isAway(here, from) && isAway(here, step)) {
            return replanFrom(world, here, "it left the path");
        }

        Optional<DetourMoves.Actions> actions =
                DetourMoves.actions(terrain.apply(world), from, step, keep, costs);

        if (actions.isEmpty()) {
            String blocked = MinecraftTypeAdapter.toBlockPos(step).toShortString();
            String reason = "the step to " + blocked + " is no longer possible";
            return replanBlockedStep ? recoverBlockedStep(world, villager, here, blocked, reason) : fail(reason);
        }

        if (!actions.get().dig().isEmpty()) {
            return dig(world, villager, MinecraftTypeAdapter.toBlockPos(actions.get().dig().get(0)), chest);
        }

        if (!actions.get().place().isEmpty()) {
            return place(world, villager, MinecraftTypeAdapter.toBlockPos(actions.get().place().get(0)), chest);
        }

        if (++ticksOnStep > STEP_TICKS) {
            return fail("it did not step onto " + step.x() + ", " + step.y() + ", " + step.z()
                    + " in " + STEP_TICKS + " ticks");
        }

        if (ticksOnStep == FLOAT_TICKS && villager.isTouchingWater()) {
            VillageColonyMod.LOGGER.info("VC_DETOUR_FLOAT worker={} from={} to={} rule=681", workerId.toString().substring(0, 8),
                    villager.getBlockPos().toShortString(), MinecraftTypeAdapter.toBlockPos(step).toShortString());
            villager.requestTeleport(step.x() + 0.5, step.y(), step.z() + 0.5);

            return Status.WALKING;
        }

        if (steer) {
            villager.getNavigation().stop();
            villager.getMoveControl().moveTo(step.x() + 0.5, step.y(), step.z() + 0.5, STEER_SPEED);
        } else {
            WorkTargets.set(workerId, MinecraftTypeAdapter.toBlockPos(step), 0);
        }

        return Status.WALKING;
    }

    private static boolean isAway(ColonyPos here, ColonyPos there) {
        return Math.max(Math.abs(here.x() - there.x()),
                Math.max(Math.abs(here.y() - there.y()), Math.abs(here.z() - there.z()))) >= 2;
    }

    private Status recoverBlockedStep(ServerWorld world, VillagerEntity villager, ColonyPos here,
            String blocked, String reason) {
        if (breaking != null) {
            world.setBlockBreakingInfo(villager.getId(), breaking, -1);
            breaking = null;
        }
        villager.getNavigation().stop();

        Status status = replanFrom(world, here, reason);
        if (status != Status.FAILED) {
            WorkTargets.clear(workerId);
            VillageColonyMod.LOGGER.info("VC_MINE_DETOUR_REPLAN worker={} from={} blocked={} to={} attempt={}",
                    workerId.toString().substring(0, 8), villager.getBlockPos().toShortString(), blocked,
                    MinecraftTypeAdapter.toBlockPos(toward).toShortString(), replans);
        }
        return status;
    }

    private Status replanFrom(ServerWorld world, ColonyPos here, String reason) {
        BlockPos feet = MinecraftTypeAdapter.toBlockPos(here);
        if (replans >= MAX_REPLANS) {
            return fail(reason + " — detour replan limit of " + MAX_REPLANS + " reached at " + feet.toShortString());
        }

        replans++;

        Optional<DetourPlanner.Detour> again =
                DetourPlanner.plan(terrain.apply(world), here, toward, goal, keep, partial, costs);

        if (again.isEmpty()) {
            return fail(reason + " — no detour goes on from " + feet.toShortString());
        }

        DetourPlanner.Detour replacement = again.get();
        if (!replacement.steps().isEmpty() && climbsOntoARoof(world, workerId, feet, replacement.steps())) {
            return fail(reason + " — the detour from " + feet.toShortString() + " climbs onto a roof");
        }

        steps = replacement.steps();
        reachesGoal = replacement.reachesGoal();
        index = 0;
        from = here;
        ticksOnStep = 0;

        return steps.isEmpty() ? Status.DONE : Status.WALKING;
    }

    private Status dig(ServerWorld world, VillagerEntity villager, BlockPos at, ColonyPos chest) {
        BlockState state = world.getBlockState(at);

        if (!at.equals(breaking)) {
            breaking = at.toImmutable();
            progress = 0;
            required = BlockBreakTime.ticksFor(world, at, state, villager);
        }

        if (required == BlockBreakTime.NEVER) {
            return fail("it cannot break " + at.toShortString() + " with what it holds");
        }

        progress++;

        if (progress % MinerWork.SWING_INTERVAL == 1) {
            villager.swingHand(Hand.MAIN_HAND);
        }

        if (progress < required) {
            world.setBlockBreakingInfo(villager.getId(), at, progress * MinerWork.BREAKING_STAGES / required);

            return Status.WALKING;
        }

        world.setBlockBreakingInfo(villager.getId(), at, -1);

        List<ItemStack> drops = Block.getDroppedStacks(state, world, at, null, null, LOOT_TOOL);

        ColonyEdits.remember(MinecraftTypeAdapter.toColonyPos(at));
        world.removeBlock(at, false);

        // A rede do MineFlooding: o passo só cava o que não encosta em líquido,
        // mas a água pode ter chegado entre a pergunta e a última batida.
        MineFlooding.seal(world, at);

        for (ItemStack drop : drops) {
            int left = chest == null
                    ? drop.getCount()
                    : ChestDepositor.deposit(world, chest, drop.getItem(), drop.getCount());

            if (left > 0) {
                world.spawnEntity(new ItemEntity(
                        world, villager.getX(), villager.getY() + 0.5, villager.getZ(),
                        new ItemStack(drop.getItem(), left)));
            }
        }

        breaking = null;
        ticksOnStep = 0;
        dug++;

        return Status.WALKING;
    }

    private Status place(ServerWorld world, VillagerEntity villager, BlockPos at, ColonyPos chest) {
        BlockState block = Blocks.COBBLESTONE.getDefaultState();

        if (!world.canPlace(block, at, ShapeContext.absent())
                && villager.getBoundingBox().intersects(new Box(at))) {
            // <b>É ele mesmo</b> — 2026-09-26: "something stood in -412, 39,
            // 3570" com o mineiro em -411: parado na beira do bloco, o corpo
            // dele (0,6 de largura) invadia a célula do degrau. Volta ao meio
            // do bloco de onde parte, e o bloco é posto no tique seguinte.
            villager.requestTeleport(from.x() + 0.5, villager.getY(), from.z() + 0.5);

            return ++ticksOnStep > STEP_TICKS
                    ? fail("it could not step clear of " + at.toShortString())
                    : Status.WALKING;
        }

        if (!world.canPlace(block, at, ShapeContext.absent())) {
            // Alguém de pé no vão. Espera, no mesmo prazo de quem espera andar.
            return ++ticksOnStep > STEP_TICKS
                    ? fail("something stood in " + at.toShortString() + " for " + STEP_TICKS + " ticks")
                    : Status.WALKING;
        }

        // Do baú quando há; sem ele, a pedra é criada e vai para o diário (A-5, Regra 395).
        StoneCreated.take(world, chest, at, workerId, "degrau_de_fuga");

        ColonyEdits.remember(MinecraftTypeAdapter.toColonyPos(at));
        world.setBlockState(at, block);
        // O degrau de fuga sai depois de um dia (Regra 377).
        TemporarySteps.placed(at, world.getTime());
        villager.swingHand(Hand.MAIN_HAND);

        ticksOnStep = 0;
        placed++;

        return Status.WALKING;
    }

    private Status fail(String reason) {
        why = reason;

        return Status.FAILED;
    }

    /** Por que o desvio parou, quando parou. */
    public String why() {
        return why;
    }

    public int steps() {
        return steps.size();
    }

    /** Os pés planejados, como posições — para o teste. */
    List<ColonyPos> cells() {
        return steps;
    }

    /** Os pés planejados, passo a passo — para o log e para o teste. */
    public String path() {
        return steps.stream().map(step -> step.x() + "," + step.y() + "," + step.z())
                .collect(Collectors.joining(" > "));
    }

    public boolean reachesGoal() {
        return reachesGoal;
    }

    public int dug() {
        return dug;
    }

    public int placed() {
        return placed;
    }
}
