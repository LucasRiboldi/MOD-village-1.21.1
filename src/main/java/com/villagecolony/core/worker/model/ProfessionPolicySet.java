package com.villagecolony.core.worker.model;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Conjunto completo e ordenado das políticas de profissão de um mundo. */
public final class ProfessionPolicySet {

    private final Map<ProfessionType, ProfessionPolicy> policies;
    private final List<ProfessionType> hiringOrder;

    public ProfessionPolicySet(Map<ProfessionType, ProfessionPolicy> policies,
            List<ProfessionType> hiringOrder) {
        Objects.requireNonNull(policies, "policies");
        Objects.requireNonNull(hiringOrder, "hiringOrder");
        EnumMap<ProfessionType, ProfessionPolicy> copy = new EnumMap<>(ProfessionType.class);
        for (ProfessionType type : ProfessionType.values()) {
            ProfessionPolicy policy = Objects.requireNonNull(policies.get(type), "missing policy: " + type);
            if (!supportsSearchRadius(type) && policy.hasConfiguredRadius()) {
                throw new IllegalArgumentException("search radius does not apply to " + type);
            }
            copy.put(type, policy);
        }
        if (hiringOrder.size() != ProfessionType.values().length
                || hiringOrder.stream().distinct().count() != ProfessionType.values().length
                || !hiringOrder.containsAll(List.of(ProfessionType.values()))) {
            throw new IllegalArgumentException("hiringOrder must contain every profession exactly once");
        }
        this.policies = Map.copyOf(copy);
        this.hiringOrder = List.copyOf(hiringOrder);
    }

    public static ProfessionPolicySet defaults() {
        EnumMap<ProfessionType, ProfessionPolicy> defaults = new EnumMap<>(ProfessionType.class);
        for (ProfessionType type : ProfessionType.values()) {
            defaults.put(type, ProfessionPolicy.defaults());
        }

        // Uma obra aberta por vila: um construtor, e o segundo a partir de 40 moradores (Regra 620, HiringQuota).
        ProfessionPolicy builder = ProfessionPolicy.defaults();

        defaults.put(ProfessionType.BUILDER, new ProfessionPolicy(builder.enabled(), 2, builder.searchRadius()));
        return new ProfessionPolicySet(defaults, List.of(
                ProfessionType.MINER, ProfessionType.LUMBERJACK, ProfessionType.MASON,
                ProfessionType.SMELTER, ProfessionType.CARPENTER, ProfessionType.FARMER,
                ProfessionType.SHEPHERD, ProfessionType.BUILDER, ProfessionType.GROUNDSKEEPER));
    }

    public ProfessionPolicy policyOf(ProfessionType type) {
        // O construtor exige uma política para cada profissão.
        return Objects.requireNonNull(
                policies.get(Objects.requireNonNull(type, "type")), "missing policy: " + type);
    }

    public Map<ProfessionType, ProfessionPolicy> policies() {
        return policies;
    }

    public List<ProfessionType> hiringOrder() {
        return hiringOrder;
    }

    /**
     * A política em uma linha, na ordem de contratação — para o log do
     * servidor quando um operador a muda (2026-10-02): sem ela, o playtest do
     * Mod Menu não tinha frase que provasse a mudança.
     *
     * <p>Exemplo: {@code MINER, LUMBERJACK max 2, MASON off, FARMER radius 48}.
     */
    public String summary() {
        List<String> parts = new ArrayList<>();
        for (ProfessionType type : hiringOrder) {
            ProfessionPolicy policy = policyOf(type);
            StringBuilder part = new StringBuilder(type.name());
            if (!policy.enabled()) {
                part.append(" off");
            }
            if (policy.limitsWorkers()) {
                part.append(" max ").append(policy.maximumWorkers());
            }
            if (policy.hasConfiguredRadius()) {
                part.append(" radius ").append(policy.searchRadius());
            }
            parts.add(part.toString());
        }
        return String.join(", ", parts);
    }

    /** Só estes trabalhos procuram alvos no mundo por um raio configurável. */
    public static boolean supportsSearchRadius(ProfessionType type) {
        return switch (Objects.requireNonNull(type, "type")) {
            case LUMBERJACK, FARMER, SHEPHERD -> true;
            default -> false;
        };
    }

    /** Preserva a ordem global, removendo papéis que não participam desta fase. */
    public List<ProfessionType> orderFor(List<ProfessionType> eligible) {
        Objects.requireNonNull(eligible, "eligible");
        List<ProfessionType> ordered = new ArrayList<>();
        for (ProfessionType type : hiringOrder) {
            if (eligible.contains(type)) {
                ordered.add(type);
            }
        }
        return List.copyOf(ordered);
    }
}
