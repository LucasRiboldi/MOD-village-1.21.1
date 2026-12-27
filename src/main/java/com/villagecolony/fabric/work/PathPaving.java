package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.PathStep;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.core.construction.model.VillagePathPlanner;
import com.villagecolony.fabric.integration.ActiveArea;
import com.villagecolony.fabric.integration.BlockProtection;
import com.villagecolony.fabric.integration.LotGround;
import com.villagecolony.fabric.integration.RoadIndex;
import com.villagecolony.fabric.integration.RoadRegionEvents;
import com.villagecolony.fabric.integration.WorldPathTerrain;
import com.villagecolony.fabric.world.TickCost;
import net.minecraft.block.BlockState;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;

/**
 * Quem assenta a rede de caminhos: somente o Zelador (Regra 330).
 * Os demais ofícios permanecem na própria atividade.
 *
 * <p>Cada passo é uma coluna de caminho ({@link #layStep}, 1 de largura desde 2026-10-28), <b>rente ao chão</b> (autor,
 * 2026-10-28): o bloco de cima vira caminho; o buraco de um bloco ganha o caminho por cima; o corte é de
 * um bloco no máximo; por cima só sai planta, nunca terreno. Nunca nasce bloco acima do chão natural —
 * na 0.3.98 o aterro de até 4 por coluna levantou paredes de terra. Nada que não seja chão natural é
 * tocado (Regra 3): se o mundo mudou e o eixo não serve mais, o traçado sai e é refeito.
 */
public final class PathPaving {

    static {
        ServerMemory.register(PathPaving.class, PathPaving::clearAll);
    }

    /** Só o Zelador calça a linha do grafo (Regra 330); com mais de um, eles se revezam. */
    static final List<Optional<ProfessionType>> PAVERS = List.of(Optional.of(ProfessionType.GROUNDSKEEPER));

    /** Passos que um assenta antes de passar a vez. */
    static final int STEPS_PER_TURN = 8;

    /** A que distância do passo ele assenta. */
    static final int REACH = 3;

    /** Quanto ele anda até um passo antes de largar a vez. */
    static final int GIVE_UP_AFTER = 600;

    /** Quanto ele anda sem chegar mais perto do passo antes de largar o trecho (Regra 546). */
    static final int STALL_AFTER = 200;

    /** Até onde do passo inalcançável o resto do trecho também é largado (Regra 546). */
    static final int STRETCH = 8;

    private static final double NEARBY_COLUMN_SQUARED = 4.0;

    /** A altura livre em cima do piso. */
    static final int CLEAR = 2;

    private static final class Turn {
        final UUID worker;
        int laid;
        BlockPos lastLaid;
        int walked;
        double closest = Double.POSITIVE_INFINITY;
        int stalled;

        Turn(UUID worker) {
            this.worker = worker;
        }
    }

    private static final Map<UUID, Turn> TURNS = new HashMap<>();

    /** Qual profissão teve a última vez, por colônia. */
    private static final Map<UUID, Integer> LAST = new HashMap<>();

    private PathPaving() {
    }

    public static void register() {
        TickCost.onServerTick(PathPaving.class, server -> {
            ServerWorld world = server.getOverworld();

            if (world.getTime() % 10 == 0) {
                tick(world);
            }
        });
    }

    /** Se este aldeão está assentando caminho — conta como trabalho no {@code WorkTime}. */
    public static boolean isPaving(UUID workerId) {
        return TURNS.values().stream().anyMatch(turn -> turn.worker.equals(workerId));
    }

    private static void tick(ServerWorld world) {
        long now = world.getTime();

        for (Colony colony : List.copyOf(VillageColonyMod.COLONIES.all())) {
            if (colony.isActive() && colony.isAttended(now)) {
                pass(world, colony);
            }
        }
    }

    /** Uma passagem desta colônia: segue a vez em curso, ou dá a vez ao próximo do rodízio que está livre. */
    static void pass(ServerWorld world, Colony colony) {
        RoadRegionEvents.expire(colony.id(), world.getTime());
        Optional<PathLinks.Plan> plan = PathLinks.planOf(colony.id());

        if (plan.isEmpty()) {
            endTurn(colony.id());
            return;
        }

        Turn turn = TURNS.get(colony.id());

        if (turn != null && !(world.getEntity(turn.worker) instanceof VillagerEntity paver && isFree(world, paver))) {
            endTurn(colony.id());
            turn = null;
        }

        if (turn == null) {
            Optional<VillagerEntity> next = nextPaver(world, colony.id());

            if (next.isEmpty()) {
                return;
            }

            turn = new Turn(next.get().getUuid());
            TURNS.put(colony.id(), turn);
        }

        if (world.getEntity(turn.worker) instanceof VillagerEntity paver) {
            step(world, colony.id(), paver, turn, plan.get());
        }
    }

    /**
     * Regra 280: a árvore (tronco ou folha natural) acima da coluna do caminho, até a altura de passagem, sai inteira,
     * de onde o calçador estiver. Sem isso a coluna da mata, que ele não alcança, saía do traçado de vez — o ramal da
     * mina da vila de taiga do jogo da 0.4.75 parou na mata.
     *
     * @return quantos blocos saíram; 0 sem árvore na coluna
     */
    static int clearTreeOver(ServerWorld world, PathStep step, List<com.villagecolony.core.type.ColonyPos> chests) {
        for (int up = 1; up <= com.villagecolony.fabric.integration.TreeClearing.HEADROOM; up++) {
            net.minecraft.block.BlockState state = world.getBlockState(
                    new BlockPos(step.x(), step.floorY() + up, step.z()));

            if (com.villagecolony.fabric.integration.TreeClearing.isTree(state)
                    || state.isIn(net.minecraft.registry.tag.BlockTags.LEAVES)) {
                return com.villagecolony.fabric.integration.TreeClearing.openColumn(
                        world, step.x(), step.z(), step.floorY(), chests);
            }
        }

        return 0;
    }

    private static void step(ServerWorld world, UUID colonyId, VillagerEntity paver, Turn turn, PathLinks.Plan plan) {
        if (turn.walked == 0 && (turn.lastLaid == null
                || !plan.startNear(turn.lastLaid, NEARBY_COLUMN_SQUARED))) {
            plan.startNear(paver.getBlockPos());
        }
        PathStep step = plan.steps.get(plan.next);
        BlockPos floor = new BlockPos(step.x(), step.floorY(), step.z());

        // No deserto a coluna da linha fora da altura do plano espera o nivelamento; a releitura a oferece de novo (Regra 441).
        // A coluna além da área ativa também espera (Regra 567).
        if (!ActiveArea.covers(world, floor) || GradeWork.awaitsGrade(world, colonyId, step.x(), step.z())) {
            plan.next++;
            turn.walked = 0;

            if (plan.done()) {
                KeeperShift.pavingTurnEnded(world, colonyId, floor, false);
                endTurn(colonyId);
            }

            return;
        }

        if (!paver.getBlockPos().isWithinDistance(floor, REACH + 1)) {
            // Regra 280: árvore no caminho não tira a coluna do traçado — ele a derruba de onde estiver e segue.
            clearTreeOver(world, step, com.villagecolony.fabric.integration.ColonyChests.nearestFirst(world, colonyId,
                    new com.villagecolony.core.type.ColonyPos(step.x(), step.floorY(), step.z())));

            turn.walked += 10;

            if (turn.walked > GIVE_UP_AFTER || stalls(turn, paver.getBlockPos().getSquaredDistance(floor))) {
                // A coluna inalcançável sai do trecho até o dia seguinte, e as vizinhas dela também: uma tentativa por trecho,
                // e não uma por coluna (Regras 546 e 614).
                skipStretch(world, colonyId, turn, plan, step);

                endTurn(colonyId);
                return;
            }

            BlockPos feet = floor.up();
            WorkTargets.set(paver.getUuid(), MineApproachPath.toward(world, paver, feet), 2);
            return;
        }

        // Nada se calça sobre a água (Regra 264): a coluna é recusada e sai do grafo na releitura.
        if (isOverWater(world, floor)) {
            skipStep(colonyId, turn, plan, step, "water under path");
            return;
        }

        List<com.villagecolony.core.type.ColonyPos> chests = com.villagecolony.fabric.integration.ColonyChests.nearestFirst(
                world, colonyId, new com.villagecolony.core.type.ColonyPos(step.x(), step.floorY(), step.z()));

        com.villagecolony.fabric.integration.TreeClearing.openColumn(world, step.x(), step.z(), step.floorY(), chests);
        // Regra 331: o fardo de feno na coluna vai para os baús.
        com.villagecolony.fabric.integration.PathObstacles.clearAbove(world, step.x(), step.z(), step.floorY(),
                com.villagecolony.fabric.integration.TreeClearing.HEADROOM, chests);

        if (!layAndRecord(world, colonyId, paver.getUuid(), step)) {
            skipStep(colonyId, turn, plan, step, "terrain changed or protected");
            return;
        }

        paver.swingHand(Hand.MAIN_HAND);
        turn.lastLaid = floor.up();
        plan.next++;
        turn.walked = 0;

        if (++turn.laid >= STEPS_PER_TURN || plan.done()) {
            if (plan.done()) {
                VillageColonyMod.LOGGER.info("Colony {} finished a path of {} steps (Regra 123)",
                        colonyId.toString().substring(0, 8), plan.next);
            }

            // Entre uma vez e outra de calçar, o chão (Regra 441).
            KeeperShift.pavingTurnEnded(world, colonyId, floor, plan.hasBeside(floor, KeeperShift.BESIDE));
            endTurn(colonyId);
        }
    }

    /** O piso deste passo fica na água ou logo acima dela. */
    static boolean isOverWater(ServerWorld world, BlockPos floor) {
        return !world.getFluidState(floor).isEmpty()
                || (world.getBlockState(floor).isAir() && !world.getFluidState(floor.down()).isEmpty());
    }

    /** Se ele está há {@link #STALL_AFTER} tiques sem chegar mais perto do passo (Regra 546). */
    private static boolean stalls(Turn turn, double distance) {
        if (turn.walked <= 10 || distance < turn.closest) {
            turn.closest = distance;
            turn.stalled = 0;
        } else {
            turn.stalled += 10;
        }

        return turn.stalled >= STALL_AFTER;
    }

    /**
     * Larga até o dia seguinte o passo inalcançável e os que faltam a até {@link #STRETCH} blocos dele (Regras 546 e 614): o chão que o segura
     * pode mudar longe dele.
     */
    private static void skipStretch(ServerWorld world, UUID colonyId, Turn turn, PathLinks.Plan plan, PathStep step) {
        long tomorrow = world.getTime() + com.villagecolony.core.coordination.WorkClock.DAY;

        plan.gather(step, STRETCH);
        ActionJournal.action(turn.worker, "SET_ASIDE", "path_column", 1,
                new BlockPos(step.x(), step.floorY(), step.z()), "path unreachable");
        RoadRegionEvents.asideUntil(colonyId, step, tomorrow);
        plan.next++;
        turn.walked = 0;

        while (!plan.done() && PathLinks.Plan.near(plan.steps.get(plan.next), step, STRETCH)) {
            RoadRegionEvents.asideUntil(colonyId, plan.steps.get(plan.next), tomorrow);
            plan.next++;
        }
    }

    private static void skipStep(UUID colonyId, Turn turn, PathLinks.Plan plan, PathStep step, String reason) {
        ActionJournal.action(turn.worker, "SET_ASIDE", "path_column", 1,
                new BlockPos(step.x(), step.floorY(), step.z()), reason);
        RoadRegionEvents.refused(colonyId, step);
        plan.next++;
        turn.walked = 0;

        if (plan.done()) {
            endTurn(colonyId);
        }
    }

    /** O diário conta apenas o piso realmente alterado, uma vez por coluna — ADR-043. */
    static boolean layAndRecord(ServerWorld world, UUID colonyId, UUID workerId, PathStep step) {
        BlockPos floor = new BlockPos(step.x(), step.floorY(), step.z());
        BlockState before = world.getBlockState(floor);
        if (!layStep(world, colonyId, step)) {
            return false;
        }
        BlockState after = world.getBlockState(floor);
        if (!before.equals(after)) {
            ActionJournal.action(workerId, "PAVED", Registries.BLOCK.getId(after.getBlock()).getPath(), 1,
                    floor, "path network");
            GroundKeeper.paved(world, colonyId, 1);
        }
        return true;
    }

    /**
     * Assenta o passo: só o eixo — o caminho da porta até a rua tem 1 bloco de largura (autor, 2026-10-28, depois
     * do jogo da 0.3.104). A rua de 3 é a da Regra 140 ({@code RoadPaving}).
     *
     * @return se o eixo coube; falso quando o mundo mudou e ele não é mais chão a no máximo um bloco do piso
     */
    static boolean layStep(ServerWorld world, UUID colonyId, PathStep step) {
        WorldPathTerrain terrain = new WorldPathTerrain(world, colonyId);
        OptionalInt axis = terrain.groundY(step.x(), step.z(), step.floorY());

        if (axis.isEmpty() || terrain.blocked(step.x(), step.z())
                || step.floorY() - axis.getAsInt() > VillagePathPlanner.MAX_FILL
                || axis.getAsInt() - step.floorY() > VillagePathPlanner.MAX_CUT) {
            return false;
        }

        return pave(world, colonyId, step.x(), step.z(), axis.getAsInt(), step.floorY());
    }

    /**
     * Uma coluna de caminho com o piso em {@code floorY} sobre o chão em {@code ground}: no chão, o bloco de
     * cima vira caminho; um abaixo, o bloco de cima sai (o corte); um acima, o caminho vai por cima do
     * buraco. Por cima do piso só sai planta.
     */
    static boolean pave(ServerWorld world, UUID colonyId, int x, int z, int ground, int floorY) {
        BlockPos top = new BlockPos(x, ground, z);
        BlockState surface = world.getBlockState(top);
        BlockPos floor = new BlockPos(x, floorY, z);

        // Toda recusa precede a primeira escrita; caminho exige apoio físico — ADR-043. No chão que o jogador mexeu, o
        // caminho fica no nível em que está, sem corte nem aterro (Regra 334).
        BlockPos support = floor.down();
        if ((floorY != ground && com.villagecolony.fabric.integration.PlayerGround.isMarked(x, z))
                || !world.getBlockState(support).isSideSolidFullSquare(world, support, net.minecraft.util.math.Direction.UP)
                || !(BlockProtection.mayBuildOver(world, floor, world.getBlockState(floor))
                        || com.villagecolony.fabric.integration.VillageRoad.takesDesertPath(world, floor, world.getBlockState(floor)))
                || (floorY < ground && !BlockProtection.mayDigOut(world, top, surface))
                || (floorY > ground && !LotGround.isNothing(world.getBlockState(floor)))) {
            return false;
        }
        for (int y = floorY + 1; y <= floorY + CLEAR; y++) {
            BlockPos above = new BlockPos(x, y, z);
            BlockState state = world.getBlockState(above);
            if (!state.getFluidState().isEmpty()
                    || (!state.isAir() && !LotGround.isNothing(state)
                    && !(floorY < ground && above.equals(top) && BlockProtection.mayDigOut(world, top, surface)))) {
                return false;
            }
        }

        if (floorY < ground) {
            world.breakBlock(top, false);
            com.villagecolony.fabric.integration.EditLedger.mod(world, top, net.minecraft.block.Blocks.AIR.getDefaultState(), "calcada"); // Regra 345
        }

        for (int y = floorY + 1; y <= floorY + CLEAR; y++) {
            BlockPos above = new BlockPos(x, y, z);
            BlockState state = world.getBlockState(above);

            if (!state.isAir() && LotGround.isNothing(state) && state.getFluidState().isEmpty()) {
                world.breakBlock(above, false);
                com.villagecolony.fabric.integration.EditLedger.mod(world, above, net.minecraft.block.Blocks.AIR.getDefaultState(), "calcada"); // Regra 345
            }
        }

        // Só bloco de caminho, qualquer que seja o chão (Regra 614).
        BlockState paving = com.villagecolony.fabric.integration.VillageRoad.pavingOn(world, floor).getDefaultState();
        if (!world.getBlockState(floor).equals(paving) && !world.setBlockState(floor, paving)) {
            return false;
        }
        RoadIndex.remember(colonyId, floor);
        // Só o caminho que a colônia calçou pode voltar ao solo pela limpeza (Regra 390).
        com.villagecolony.data.save.ColonySavedData.get(world.getServer()).roadGraphs().markLaid(colonyId, x, z);
        com.villagecolony.fabric.integration.EditLedger.mod(world, floor, paving, "calcada"); // Regra 345
        return true;
    }

    /** O construtor livre recebe a próxima etapa da rua. */
    private static Optional<VillagerEntity> nextPaver(ServerWorld world, UUID colonyId) {
        int last = LAST.getOrDefault(colonyId, PAVERS.size() - 1);

        for (int turn = 1; turn <= PAVERS.size(); turn++) {
            int index = (last + turn) % PAVERS.size();
            Optional<ProfessionType> profession = PAVERS.get(index);

            for (Worker worker : VillageColonyMod.WORKERS.ofColony(colonyId)) {
                if (!worker.profession().equals(profession)
                        || (GroundKeeper.isKeeper(worker) && KeeperShift.isGroundTurn(colonyId))) {
                    continue;
                }

                if (world.getEntity(worker.villagerId()) instanceof VillagerEntity villager && isFree(world, villager)) {
                    LAST.put(colonyId, index);
                    return Optional.of(villager);
                }
            }
        }

        return Optional.empty();
    }

    private static boolean isFree(ServerWorld world, VillagerEntity villager) {
        return IdleWorkers.isFree(world, villager, IdleWorkers.Help.PATH);
    }

    private static void endTurn(UUID colonyId) {
        Turn turn = TURNS.remove(colonyId);

        if (turn != null) {
            WorkTargets.clear(turn.worker);
        }
    }

    /** Dá a vez de calçar desta colônia a este aldeão, como o rodízio faria. */
    static void giveTurn(UUID colonyId, UUID workerId) {
        TURNS.put(colonyId, new Turn(workerId));
    }

    /** Encerra a vez de calçar desta colônia. */
    static void takeTurn(UUID colonyId) {
        endTurn(colonyId);
    }

    static void clearAll() {
        TURNS.clear();
        LAST.clear();
    }
}
