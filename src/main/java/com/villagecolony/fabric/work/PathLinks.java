package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.PathStep;
import com.villagecolony.core.type.ServerMemory;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * O trecho do grafo que está sendo calçado agora, por colônia — Regra 214: quem decide o caminho é o grafo
 * ({@link RoadGraphRefresh}), e quem assenta é o {@link PathPaving}.
 */
public final class PathLinks {

    static {
        ServerMemory.register(PathLinks.class, PathLinks::clearAll);
    }

    /** Colunas que o Zelador pode consumir antes de outra leitura do grafo (Regra 330). */
    private static final int MAX_REPAIR = 64;

    /** Um trecho em curso: os passos e o próximo a assentar. */
    static final class Plan {
        final List<PathStep> steps;
        int next;

        Plan(List<PathStep> steps) {
            this.steps = new ArrayList<>(steps);
        }

        boolean done() {
            return next >= Math.min(MAX_REPAIR, steps.size());
        }

        /** Seleciona pela posição atual do Zelador antes de iniciar a caminhada (Regras 330 e 386). */
        void startNear(BlockPos feet) {
            startNear(feet, Double.POSITIVE_INFINITY);
        }

        /** Segue pelo mesmo trecho se houver outra coluna dentro do alcance informado. */
        boolean startNear(BlockPos feet, double maximumSquaredDistance) {
            int closest = -1;
            double best = maximumSquaredDistance;
            for (int i = next; i < steps.size(); i++) {
                PathStep step = steps.get(i);
                double distance = feet.getSquaredDistance(step.x(), step.floorY() + 1, step.z());
                if (distance < best) {
                    best = distance;
                    closest = i;
                }
            }
            if (closest < 0) {
                return false;
            }
            Collections.swap(steps, next, closest);
            return true;
        }

        /** Se falta passo a até {@code reach} blocos deste lugar (Regra 741). */
        boolean hasBeside(BlockPos at, int reach) {
            return !done() && steps.subList(next, steps.size()).stream()
                    .anyMatch(step -> Math.max(Math.abs(step.x() - at.getX()), Math.abs(step.z() - at.getZ())) <= reach);
        }

        /** Os passos que faltam a até {@code reach} blocos deste vêm logo depois do passo em curso (Regra 546). */
        void gather(PathStep from, int reach) {
            steps.subList(next + 1, steps.size()).sort(java.util.Comparator.comparing(step -> !near(step, from, reach)));
        }

        static boolean near(PathStep step, PathStep from, int reach) {
            return Math.abs(step.x() - from.x()) <= reach && Math.abs(step.z() - from.z()) <= reach;
        }
    }

    private static final Map<UUID, Plan> PLANS = new HashMap<>();

    private PathLinks() {
    }

    /** O grafo oferece o que falta calçar; só entra quando o trecho anterior acabou. */
    static void offerRepair(UUID colonyId, List<PathStep> steps) {
        if (planOf(colonyId).isEmpty()) {
            PLANS.put(colonyId, new Plan(steps));
        }
    }

    /** O trecho em curso desta colônia, se ainda tem passo por assentar. */
    static Optional<Plan> planOf(UUID colonyId) {
        return Optional.ofNullable(PLANS.get(colonyId)).filter(plan -> !plan.done());
    }

    /** O mundo mudou debaixo do trecho: ele sai, e a próxima releitura oferece outro. */
    static void drop(UUID colonyId) {
        PLANS.remove(colonyId);
    }

    static void clearAll() {
        PLANS.clear();
    }
}
