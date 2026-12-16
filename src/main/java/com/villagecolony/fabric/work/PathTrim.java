package com.villagecolony.fabric.work;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.integration.EditLedger;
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
 * A rua é uma linha de um bloco — Regras 186, 242, 390 e 495. O caminho de dentro da caixa sem nenhuma marca do grafo
 * (linha, nó, entrada, o que falta calçar e o que está planejado) volta a ser o solo do bioma, relva na maioria e arenito
 * no deserto, depois de {@value #WAIT_DAYS} dias de jogo fora de toda linha, também o da vila gerada (autor, jogo da
 * 0.4.244); só o que o jogador pôs fica ({@link PlayerGround}). O caminho coberto, sem 2 livres em cima, vira terra (Regra
 * 180). Quem troca é o Zelador e quem está no turno de nivelamento ({@link #work}): cada um anda até a coluna dele e troca
 * um bloco por passada, e cada troca vai para o diário dos blocos (Regra 384). Porta e construção ficam.
 */
final class PathTrim {

    private static final int BUDGET = 16;

    /** Quantos dias de jogo o caminho da colônia fica fora de toda linha antes de voltar ao solo (Regra 390). */
    static final int WAIT_DAYS = 2;

    /** A espera em vigor; zerada nos testes da passada. */
    static int waitDays = WAIT_DAYS;

    /** Quanto o Zelador anda até uma coluna antes de desistir dela, em tiques. */
    static final int GIVE_UP_AFTER = 1_200;

    private static final Map<UUID, Set<BlockPos>> SURPLUS = new HashMap<>();

    /** O caminho coberto achado na releitura, à espera de quem o devolva ao solo. */
    private static final Map<UUID, java.util.LinkedHashSet<BlockPos>> COVERED = new HashMap<>();

    /** Colônia → coluna → o dia em que ela apareceu fora de toda linha (Regra 390). */
    private static final Map<UUID, Map<Long, Long>> SINCE = new HashMap<>();

    /** Colônia → quem limpa → a coluna em que ele trabalha agora, e quanto já andou até ela. */
    private static final Map<UUID, Map<UUID, Target>> TARGET = new HashMap<>();

    /** Colônia → as colunas de que o Zelador desistiu nesta leva da releitura. */
    private static final Map<UUID, Set<BlockPos>> GAVE_UP = new HashMap<>();

    /** Teto da fila do coberto: o resto volta na releitura seguinte. */
    static final int MAX_COVERED = 1_024;

    private record Target(BlockPos at, boolean covered, int walked) {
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

    /**
     * O caminho de dentro da caixa sem nenhuma marca do grafo: fora da linha e dos nós, fora da frente das portas, do que
     * falta calçar e do que está planejado (Regra 242).
     */
    static List<ColonyPos> unmarked(java.util.Set<ColonyPos> inside, com.villagecolony.core.construction.model.RoadGraph graph,
                                    java.util.Set<Long> atTheDoor, java.util.Collection<com.villagecolony.core.construction.model.PathStep> toPave,
                                    java.util.Collection<ColonyPos> planned) {
        java.util.Set<Long> marked = new java.util.HashSet<>(atTheDoor);

        graph.nodes().forEach(node -> marked.add(ColonyRoads.column(node.position().x(), node.position().z())));
        graph.edges().forEach(edge -> edge.columns().forEach(at -> marked.add(ColonyRoads.column(at.x(), at.z()))));
        toPave.forEach(step -> marked.add(ColonyRoads.column(step.x(), step.z())));
        planned.forEach(at -> marked.add(ColonyRoads.column(at.x(), at.z())));

        return inside.stream()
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
        GAVE_UP.remove(colonyId);
    }

    /** A passada sem andar, até {@value #BUDGET} colunas: o coberto primeiro; devolve quantas mudaram. */
    static int pass(ServerWorld world, Colony colony) {
        int done = 0;

        while (done < BUDGET) {
            Optional<Target> next = next(world, colony, null);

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

    /** Se há coluna a devolver ao solo agora, para quem está sem serviço assumir o turno (Regra 495). */
    static boolean hasPending(ServerWorld world, Colony colony) {
        return next(world, colony, null).isPresent();
    }

    /** Larga a coluna deste aldeão, se ele tinha uma. */
    static void release(UUID colonyId, UUID workerId) {
        if (TARGET.getOrDefault(colonyId, new HashMap<>()).remove(workerId) != null) {
            WorkTargets.clear(workerId);
        }
    }

    /**
     * Uma passada de quem limpa (Regras 390 e 495): anda até a coluna mais perto dele e, ao lado dela, troca um bloco; a
     * seguinte, se estiver ao alcance, já fica marcada. Devolve 1 com a troca, -1 enquanto anda e 0 sem nada a fazer ou
     * enquanto ele calça.
     */
    static int work(ServerWorld world, Colony colony, VillagerEntity keeper) {
        if (PathPaving.isPaving(keeper.getUuid())) {
            return 0;
        }

        Map<UUID, Target> targets = TARGET.computeIfAbsent(colony.id(), ignored -> new HashMap<>());
        Target target = targets.get(keeper.getUuid());

        if (target == null || !stillDue(world, colony, target)) {
            Optional<Target> next = next(world, colony, keeper);

            if (next.isEmpty()) {
                release(colony.id(), keeper.getUuid());
                return 0;
            }

            target = next.get();
        }

        if (!beside(keeper, target.at())) {
            if (target.walked() > GIVE_UP_AFTER) {
                release(colony.id(), keeper.getUuid());
                GAVE_UP.computeIfAbsent(colony.id(), ignored -> new HashSet<>()).add(target.at());
                return 0;
            }

            targets.put(keeper.getUuid(), new Target(target.at(), target.covered(), target.walked() + GroundKeeper.EVERY));
            WorkTargets.set(keeper.getUuid(), WalkLegs.towards(world, keeper.getBlockPos(), target.at().up())
                    .orElse(target.at().up()), 2);
            return -1;
        }

        targets.remove(keeper.getUuid());
        WorkTargets.clear(keeper.getUuid());

        if (apply(world, colony, target)) {
            next(world, colony, keeper).filter(after -> beside(keeper, after.at()))
                    .ifPresent(after -> targets.put(keeper.getUuid(), after));
            return 1;
        }

        // A coluna que ele não troca ao lado dela não o chama de novo, nem como coberta (Regra 441).
        GAVE_UP.computeIfAbsent(colony.id(), ignored -> new HashSet<>()).add(target.at());

        return 0;
    }

    private static boolean beside(VillagerEntity worker, BlockPos at) {
        return worker.getBlockPos().isWithinDistance(at, PathPaving.REACH + 1);
    }

    /**
     * A próxima coluna a trocar: o coberto primeiro, depois a sobra que já esperou os dias, a mais perto de quem limpa e
     * que ninguém mais está limpando.
     */
    private static Optional<Target> next(ServerWorld world, Colony colony, @org.jspecify.annotations.Nullable VillagerEntity worker) {
        java.util.Iterator<BlockPos> covered = COVERED.getOrDefault(colony.id(), new java.util.LinkedHashSet<>()).iterator();

        while (covered.hasNext()) {
            BlockPos at = covered.next();

            covered.remove();

            if (world.isChunkLoaded(at.getX() >> 4, at.getZ() >> 4) && VillageRoad.isPathBlock(world.getBlockState(at))
                    && !GAVE_UP.getOrDefault(colony.id(), Set.of()).contains(at)) {
                return Optional.of(new Target(at, true, 0));
            }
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
            if (!taken.contains(at) && isDue(world, colony, at)) {
                return Optional.of(new Target(at, false, 0));
            }
        }

        return Optional.empty();
    }

    /** O bloco de caminho e o material da rua da vila gerada (Regra 495). */
    private static boolean isPath(ServerWorld world, BlockPos at) {
        BlockState state = world.getBlockState(at);

        return VillageRoad.isPathBlock(state) || VillageRoad.isNativeBiomeStreet(world, at, state);
    }

    private static boolean stillDue(ServerWorld world, Colony colony, Target target) {
        return target.covered() ? VillageRoad.isPathBlock(world.getBlockState(target.at())) : isDue(world, colony, target.at());
    }

    /** A sobra que pode voltar ao solo agora: caminho ou rua da vila, fora de construção, que não é do jogador e já esperou. */
    private static boolean isDue(ServerWorld world, Colony colony, BlockPos at) {
        if (!world.isChunkLoaded(at.getX() >> 4, at.getZ() >> 4) || !isPath(world, at)
                || BuildingGaps.insideABuilding(world, colony, at.getX(), at.getZ()) || keep.test(world, at)
                || GAVE_UP.getOrDefault(colony.id(), Set.of()).contains(at)) {
            return false;
        }

        long today = RoadGraphRefresh.dayOf(world);
        long since = SINCE.computeIfAbsent(colony.id(), ignored -> new HashMap<>())
                .computeIfAbsent(ColonyRoads.column(at.getX(), at.getZ()), ignored -> today);

        return today - since >= waitDays;
    }

    /** Troca a coluna e registra no diário dos blocos (Regra 384). */
    private static boolean apply(ServerWorld world, Colony colony, Target target) {
        BlockPos at = target.at();

        if (target.covered()) {
            RoadGraphRefresh.coverPath(world, at.up(), world.getBlockState(at.up()));
        } else if (isDue(world, colony, at)) {
            // No deserto a coluna volta como arenito firme, e não areia solta (Regra 440).
            Block ground = VillageBiomes.foundationGroundAt(world, at);

            world.setBlockState(at, (ground == Blocks.SAND ? Blocks.SANDSTONE : ground).getDefaultState());
        }

        if (isPath(world, at)) {
            return false;
        }

        SURPLUS.getOrDefault(colony.id(), new HashSet<>()).remove(at);

        EditLedger.mod(world, at, world.getBlockState(at), "limpeza"); // Regras 384 e 390
        return true;
    }
}
