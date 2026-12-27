package com.villagecolony.fabric.work;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.integration.ActiveArea;
import com.villagecolony.fabric.integration.BlockProtection;
import com.villagecolony.fabric.integration.EditLedger;
import com.villagecolony.fabric.integration.MineYard;
import com.villagecolony.fabric.integration.PlayerGround;
import com.villagecolony.fabric.integration.VillageBiomes;
import com.villagecolony.fabric.integration.VillageRoad;
import net.minecraft.block.Blocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * A rua é uma linha de um bloco — Regras 186, 242, 390, 495 e 514. O caminho da vila sem o grafo por cima (linha, nó,
 * entrada e o que falta calçar) vira relva em todo bioma, e arenito no deserto ({@link #groundAt}). O da vila gerada sai
 * logo; o que a colônia calçou espera {@value #WAIT_DAYS} dias de jogo fora de toda linha, para a rua que muda de lugar não
 * ser tirada e calçada de novo. O que o jogador pôs fica ({@link PlayerGround}), e porta e construção também. O caminho
 * coberto, sem 2 livres em cima, sai do mesmo jeito (Regra 180). Só o Zelador troca ({@link #work}): ele anda até a coluna,
 * troca um bloco por vez, e cada troca vai para o diário dos blocos (Regra 384).
 */
final class PathTrim {

    private static final int BUDGET = 16;

    /** Quantos dias de jogo o caminho da colônia fica fora de toda linha antes de voltar ao solo (Regra 390). */
    static final int WAIT_DAYS = 2;

    /** A espera em vigor; zerada nos testes da passada. */
    static int waitDays = WAIT_DAYS;

    /** Quanto o Zelador anda até uma coluna antes de desistir dela, em tiques. */
    static final int GIVE_UP_AFTER = 1_200;

    /** Quanto ele anda sem chegar mais perto da coluna antes de desistir dela, em tiques (Regra 561). */
    static final int STALL_AFTER = 200;

    private static final Map<UUID, Set<BlockPos>> SURPLUS = new HashMap<>();

    /** O caminho coberto achado na releitura, à espera de quem o devolva ao solo. */
    private static final Map<UUID, java.util.LinkedHashSet<BlockPos>> COVERED = new HashMap<>();

    /** Colônia → coluna → o dia em que ela apareceu fora de toda linha (Regra 390). */
    private static final Map<UUID, Map<Long, Long>> SINCE = new HashMap<>();

    /** Colônia → quem limpa → a coluna em que ele trabalha agora, e quanto já andou até ela. */
    private static final Map<UUID, Map<UUID, Target>> TARGET = new HashMap<>();

    /** Colônia → a coluna de que o Zelador desistiu → o dia: ela só volta no dia seguinte (Regra 561). */
    private static final Map<UUID, Map<BlockPos, Long>> GAVE_UP = new HashMap<>();

    /** Teto da fila do coberto: o resto volta na releitura seguinte. */
    static final int MAX_COVERED = 1_024;

    private record Target(BlockPos at, boolean covered, int walked, double closest, int stalled) {

        Target(BlockPos at, boolean covered) {
            this(at, covered, 0, Double.POSITIVE_INFINITY, 0);
        }

        /** Mais uma passada andando: o tempo parado recomeça quando ele chega mais perto (Regra 561). */
        Target walkedOnceMore(double distance, int elapsed) {
            boolean closer = distance < closest;

            return new Target(at, covered, walked + elapsed, closer ? distance : closest, closer ? 0 : stalled + elapsed);
        }

        boolean isOutOfReach() {
            return walked > GIVE_UP_AFTER || stalled >= STALL_AFTER;
        }
    }

    static {
        ServerMemory.register(PathTrim.class, () -> {
            SURPLUS.clear();
            COVERED.clear();
            SINCE.clear();
            TARGET.clear();
            GAVE_UP.clear();
        });
    }

    /** Guarda o caminho coberto desta colônia para a próxima passada (Regras 180 e 242). */
    static void cover(UUID colonyId, BlockPos path) {
        java.util.LinkedHashSet<BlockPos> covered = COVERED.computeIfAbsent(colonyId, ignored -> new java.util.LinkedHashSet<>());

        if (covered.size() < MAX_COVERED) {
            covered.add(path.toImmutable());
        }
    }

    /** O caminho coberto à espera, para o teste. */
    static java.util.Set<BlockPos> coveredOf(UUID colonyId) {
        return java.util.Collections.unmodifiableSet(COVERED.getOrDefault(colonyId, new java.util.LinkedHashSet<>()));
    }

    /** O que o caminho vira: arenito no deserto, relva em todo outro bioma (Regra 514). */
    static Block groundAt(ServerWorld world, BlockPos at) {
        return VillageBiomes.foundationGroundAt(world, at) == Blocks.SAND ? Blocks.SANDSTONE : Blocks.GRASS_BLOCK;
    }

    /** O mesmo com {@code top} em cima: a relva morre debaixo de bloco cheio ou de água, e ali fica terra (Regra 180). */
    static BlockState groundUnder(ServerWorld world, BlockPos on, BlockState top) {
        Block ground = groundAt(world, on.down());
        boolean dark = top.isOpaqueFullCube(world, on) || !top.getFluidState().isEmpty();

        return (dark && ground == Blocks.GRASS_BLOCK ? Blocks.DIRT : ground).getDefaultState();
    }

    /**
     * O caminho que é da vila: o de dentro da caixa, e o de fora encostado nele que é rua da vila gerada ou que a colônia
     * calçou (Regra 514).
     */
    static Set<ColonyPos> ofTheVillage(ServerWorld world, Set<ColonyPos> inside, Set<ColonyPos> found) {
        Set<ColonyPos> village = new HashSet<>(inside);

        found.stream().filter(at -> !inside.contains(at)).filter(at -> isLaid(world, at.x(), at.z())
                || BlockProtection.isVillageStreet(world, MinecraftTypeAdapter.toBlockPos(at))).forEach(village::add);

        return village;
    }

    private static boolean isLaid(ServerWorld world, int x, int z) {
        return com.villagecolony.data.save.ColonySavedData.get(world.getServer()).roadGraphs().laidByAColony(x, z);
    }

    /** O caminho sem o grafo por cima: fora da linha e dos nós, da frente das portas e do que falta calçar (Regra 514). */
    static List<ColonyPos> unmarked(java.util.Set<ColonyPos> paths, com.villagecolony.core.construction.model.RoadGraph graph,
                                    java.util.Set<Long> atTheDoor, java.util.Collection<com.villagecolony.core.construction.model.PathStep> toPave) {
        java.util.Set<Long> marked = new java.util.HashSet<>(atTheDoor);

        graph.nodes().forEach(node -> marked.add(ColonyRoads.column(node.position().x(), node.position().z())));
        graph.edges().forEach(edge -> edge.columns().forEach(at -> marked.add(ColonyRoads.column(at.x(), at.z()))));
        toPave.forEach(step -> marked.add(ColonyRoads.column(step.x(), step.z())));

        return paths.stream()
                .filter(at -> !marked.contains(ColonyRoads.column(at.x(), at.z())))
                .toList();
    }

    /** A sobra que fica: só a que o jogador pôs (Regra 495). O teste troca a pergunta. */
    static java.util.function.BiPredicate<ServerWorld, BlockPos> keep = (world, at) -> PlayerGround.isMarked(at.getX(), at.getZ());

    private PathTrim() {
    }

    /** O que sobrou na última releitura do grafo; a coluna que voltou à linha recomeça a espera (Regra 390). */
    static void offer(UUID colonyId, List<ColonyPos> surplus) {
        Set<BlockPos> left = new java.util.LinkedHashSet<>();

        surplus.forEach(at -> left.add(MinecraftTypeAdapter.toBlockPos(at)));
        SURPLUS.put(colonyId, left);

        Set<Long> columns = new HashSet<>();

        surplus.forEach(at -> columns.add(ColonyRoads.column(at.x(), at.z())));
        SINCE.computeIfAbsent(colonyId, ignored -> new HashMap<>()).keySet().retainAll(columns);
    }

    /** A passada sem andar, até {@value #BUDGET} colunas: o coberto primeiro; devolve quantas mudaram. */
    static int pass(ServerWorld world, Colony colony) {
        int done = 0;

        while (done < BUDGET) {
            Optional<Target> next = next(world, colony, null, true);

            if (next.isEmpty()) {
                break;
            }

            done += apply(world, colony, next.get()) ? 1 : 0;
        }

        return done;
    }

    /** Se este aldeão anda até uma coluna desta colônia para devolver ao solo. */
    static boolean isWalking(UUID colonyId, UUID workerId) {
        return TARGET.getOrDefault(colonyId, Map.of()).containsKey(workerId);
    }

    /** Se ele já está ao lado da coluna dele: a passada não espera os 10 s (Regras 458 e 495). */
    static boolean arrived(UUID colonyId, VillagerEntity worker) {
        Target target = TARGET.getOrDefault(colonyId, Map.of()).get(worker.getUuid());

        return target != null && beside(worker, target.at());
    }

    /** Se ele chegou ao fim de um trecho da caminhada longa ({@link WalkLegs}) e a coluna ainda está à frente (Regra 770). */
    static boolean endedTheLeg(UUID colonyId, VillagerEntity worker) {
        return isWalking(colonyId, worker.getUuid()) && WorkTargets.of(worker.getUuid())
                .filter(leg -> leg.isWithinDistance(worker.getPos(), 3)).isPresent();
    }

    /** Se há coluna a trocar agora a até {@code reach} blocos deste aldeão (Regra 770). */
    static boolean hasPendingBeside(ServerWorld world, Colony colony, VillagerEntity worker, int reach) {
        return next(world, colony, worker, false).filter(target -> Math.max(Math.abs(target.at().getX() - worker.getBlockX()),
                Math.abs(target.at().getZ() - worker.getBlockZ())) <= reach).isPresent();
    }

    /** A coluna em que este aldeão trabalha agora, para o teste. */
    static Optional<BlockPos> targetOf(UUID colonyId, UUID workerId) {
        return Optional.ofNullable(TARGET.getOrDefault(colonyId, Map.of()).get(workerId)).map(Target::at);
    }

    /** Se há coluna a trocar agora, para o Zelador ganhar a vez do chão entre as de calçar (Regra 514). */
    static boolean hasPending(ServerWorld world, Colony colony) {
        return next(world, colony, null, false).isPresent();
    }

    /** Larga a coluna deste aldeão, se ele tinha uma. */
    static void release(UUID colonyId, UUID workerId) {
        if (TARGET.getOrDefault(colonyId, new HashMap<>()).remove(workerId) != null) {
            WorkTargets.clear(workerId);
        }
    }

    /**
     * Uma passada do Zelador (Regras 390 e 514): anda até a coluna mais perto dele e, ao lado dela, troca um bloco e já
     * segue para a próxima, enquanto a vez do chão durar ({@link KeeperShift}). Devolve 1 com a troca,
     * -1 enquanto anda e 0 sem nada a fazer ou enquanto ele calça.
     */
    static int work(ServerWorld world, Colony colony, VillagerEntity keeper) {
        return work(world, colony, keeper, GroundKeeper.EVERY);
    }

    /** O mesmo, com os tiques desde a passada anterior dele: é o que conta para largar a coluna longe. */
    static int work(ServerWorld world, Colony colony, VillagerEntity keeper, int elapsed) {
        if (PathPaving.isPaving(keeper.getUuid())) {
            return 0;
        }

        Map<UUID, Target> targets = TARGET.computeIfAbsent(colony.id(), ignored -> new HashMap<>());
        Target target = targets.get(keeper.getUuid());

        if (target == null || !stillDue(world, colony, target)) {
            Optional<Target> next = next(world, colony, keeper, true);

            if (next.isEmpty()) {
                release(colony.id(), keeper.getUuid());
                return 0;
            }

            target = next.get();
        }

        if (!beside(keeper, target.at())) {
            if (target.isOutOfReach()) {
                release(colony.id(), keeper.getUuid());
                giveUp(world, colony.id(), target.at());
                GroundReach.leave(RoadGraphRefresh.dayOf(world), keeper.getUuid(), target.at().getX(), target.at().getZ());
                KeeperLog.gaveUp(keeper.getUuid(), "trim_out_of_reach");
                return 0;
            }

            walkTo(world, colony, keeper, target.walkedOnceMore(keeper.getBlockPos().getSquaredDistance(target.at()), elapsed));
            return -1;
        }

        targets.remove(keeper.getUuid());
        WorkTargets.clear(keeper.getUuid());

        if (apply(world, colony, target)) {
            if (KeeperShift.mayTrimAnother(colony.id())) {
                next(world, colony, keeper, true).ifPresent(after -> walkTo(world, colony, keeper, after));
            }

            return 1;
        }

        // A coluna que ele não troca ao lado dela não o chama de novo, nem como coberta (Regra 441).
        giveUp(world, colony.id(), target.at());
        KeeperLog.gaveUp(keeper.getUuid(), "trim_refused");

        return 0;
    }

    private static void giveUp(ServerWorld world, UUID colonyId, BlockPos at) {
        GAVE_UP.computeIfAbsent(colonyId, ignored -> new HashMap<>()).put(at.toImmutable(), RoadGraphRefresh.dayOf(world));
    }

    /** Se alguém já desistiu desta coluna hoje (Regras 441 e 561). */
    private static boolean gaveUp(ServerWorld world, UUID colonyId, BlockPos at) {
        return GAVE_UP.getOrDefault(colonyId, Map.of()).getOrDefault(at, -1L) == RoadGraphRefresh.dayOf(world);
    }

    /** Marca a coluna como a dele; longe dela, ele já sai andando. */
    private static void walkTo(ServerWorld world, Colony colony, VillagerEntity keeper, Target target) {
        TARGET.computeIfAbsent(colony.id(), ignored -> new HashMap<>()).put(keeper.getUuid(), target);

        if (!beside(keeper, target.at())) {
            WorkTargets.set(keeper.getUuid(), WalkLegs.towards(world, keeper.getBlockPos(), target.at().up())
                    .orElse(target.at().up()), 2);
        }
    }

    private static boolean beside(VillagerEntity worker, BlockPos at) {
        return worker.getBlockPos().isWithinDistance(at, PathPaving.REACH + 1);
    }

    /**
     * A próxima coluna a trocar: a mais perto de quem limpa, entre o caminho coberto e a sobra que já esperou os dias
     * (Regra 770), fora da região a que ele não chegou hoje e que ninguém mais está limpando. Sem ninguém, o coberto primeiro.
     * Só quem vai trocar a coluna coberta a tira da fila ({@code take}).
     */
    private static Optional<Target> next(ServerWorld world, Colony colony, @org.jspecify.annotations.Nullable VillagerEntity worker,
                                         boolean take) {
        Optional<BlockPos> covered = nearestCovered(world, colony, worker, take);

        if (covered.isPresent() && worker == null) {
            return covered.map(at -> new Target(at, true));
        }

        Set<BlockPos> left = SURPLUS.getOrDefault(colony.id(), new HashSet<>());
        Set<BlockPos> taken = new HashSet<>();
        long today = RoadGraphRefresh.dayOf(world);
        Map<Long, Long> since = SINCE.computeIfAbsent(colony.id(), ignored -> new HashMap<>());

        TARGET.getOrDefault(colony.id(), Map.of()).forEach((id, target) -> {
            if (worker == null || !id.equals(worker.getUuid())) {
                taken.add(target.at());
            }
        });
        // A espera de todas começa agora, e não quando a vez de cada uma chega.
        left.forEach(at -> since.putIfAbsent(ColonyRoads.column(at.getX(), at.getZ()), today));

        List<BlockPos> order = new java.util.ArrayList<>(left);

        if (worker != null) {
            order.sort(java.util.Comparator.comparingDouble(at -> at.getSquaredDistance(worker.getBlockPos())));
        }

        for (BlockPos at : order) {
            if (covered.isPresent() && worker != null
                    && covered.get().getSquaredDistance(worker.getBlockPos()) <= at.getSquaredDistance(worker.getBlockPos())) {
                break;
            }
            if (!taken.contains(at) && !isLeft(world, worker, at) && isDue(world, colony, at)) {
                return Optional.of(new Target(at, false));
            }
        }

        if (take) {
            covered.ifPresent(at -> COVERED.get(colony.id()).remove(at));
        }

        return covered.map(at -> new Target(at, true));
    }

    /** O caminho coberto mais perto de quem limpa; {@code clean} tira da fila o que não é mais caminho ou foi largado hoje. */
    private static Optional<BlockPos> nearestCovered(ServerWorld world, Colony colony,
                                                     @org.jspecify.annotations.Nullable VillagerEntity worker, boolean clean) {
        java.util.Iterator<BlockPos> covered = COVERED.getOrDefault(colony.id(), new java.util.LinkedHashSet<>()).iterator();
        BlockPos best = null;

        while (covered.hasNext()) {
            BlockPos at = covered.next();

            if (!ActiveArea.covers(world, at)) {
                continue; // Regra 567: ela espera na fila
            }

            if (!world.isChunkLoaded(at.getX() >> 4, at.getZ() >> 4) || !VillageRoad.isPathBlock(world.getBlockState(at))
                    || gaveUp(world, colony.id(), at)) {
                if (clean) {
                    covered.remove();
                }
            } else if (worker == null) {
                if (clean) {
                    covered.remove();
                }
                return Optional.of(at);
            } else if (!isLeft(world, worker, at) && (best == null
                    || at.getSquaredDistance(worker.getBlockPos()) < best.getSquaredDistance(worker.getBlockPos()))) {
                best = at;
            }
        }

        return Optional.ofNullable(best);
    }

    private static boolean isLeft(ServerWorld world, @org.jspecify.annotations.Nullable VillagerEntity worker, BlockPos at) {
        return worker != null && GroundReach.isLeft(RoadGraphRefresh.dayOf(world), worker.getUuid(), at.getX(), at.getZ());
    }

    /** O bloco de caminho e o material da rua da vila gerada (Regra 495). */
    private static boolean isPath(ServerWorld world, BlockPos at) {
        BlockState state = world.getBlockState(at);

        return VillageRoad.isPathBlock(state) || VillageRoad.isNativeBiomeStreet(world, at, state);
    }

    private static boolean stillDue(ServerWorld world, Colony colony, Target target) {
        return target.covered() ? VillageRoad.isPathBlock(world.getBlockState(target.at())) : isDue(world, colony, target.at());
    }

    /** A sobra que pode sair agora: caminho ou rua da vila, fora de construção, que não é do jogador e já esperou o que devia. */
    private static boolean isDue(ServerWorld world, Colony colony, BlockPos at) {
        if (!world.isChunkLoaded(at.getX() >> 4, at.getZ() >> 4) || !isPath(world, at) || !ActiveArea.covers(world, at)
                || BuildingGaps.insideABuilding(world, colony, at.getX(), at.getZ()) || keep.test(world, at)
                || MineYard.isYard(at, world.getBlockState(at)) // o caminho sob o arco é da mina (Regra 302)
                || gaveUp(world, colony.id(), at)) {
            return false;
        }

        long today = RoadGraphRefresh.dayOf(world);
        long since = SINCE.computeIfAbsent(colony.id(), ignored -> new HashMap<>())
                .computeIfAbsent(ColonyRoads.column(at.getX(), at.getZ()), ignored -> today);

        // Com entrada à espera de ligação (Regra 388), a linha ainda vai mudar: o caminho que está lá também espera.
        boolean waits = isLaid(world, at.getX(), at.getZ()) || RoadGraphBuilds.lastQueued(colony.id()) > 0;

        return !waits || today - since >= waitDays;
    }

    /** Troca a coluna e registra no diário dos blocos (Regra 384). */
    private static boolean apply(ServerWorld world, Colony colony, Target target) {
        BlockPos at = target.at();

        if (target.covered()) {
            RoadGraphRefresh.coverPath(world, at.up(), world.getBlockState(at.up()));
        } else if (isDue(world, colony, at)) {
            world.setBlockState(at, groundUnder(world, at.up(), world.getBlockState(at.up())));
        }

        if (isPath(world, at)) {
            return false;
        }

        SURPLUS.getOrDefault(colony.id(), new HashSet<>()).remove(at);

        EditLedger.mod(world, at, world.getBlockState(at), "limpeza"); // Regras 384 e 390
        return true;
    }
}
