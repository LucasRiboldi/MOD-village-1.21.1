package com.villagecolony.core.construction.model;

import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * As posições de um bloco que a planta guarda além do {@code facing} —
 * ADR-036 item 19: eixo ({@code axis}), metade ({@code half} de escada e
 * alçapão; {@code type} de laje), formato de escada ({@code shape}),
 * o alçapão em pé ({@code open}) e o lampião pendurado ({@code hanging}).
 *
 * <p>Ficam como texto, nome e valor do Minecraft: o Core não conhece blocos
 * (ADR-005), só carrega o que o arquivo disse até a colocação. Só passam os
 * valores destas famílias — o {@code half} de porta ({@code upper/lower})
 * e o {@code type} de baú ({@code left/right}) têm donos próprios.
 */
public final class ShapeStates {

    private static final Set<String> AXES = Set.of("x", "y", "z");

    private static final Set<String> HALVES = Set.of("top", "bottom");

    private static final Set<String> SLAB_TYPES = Set.of("top", "bottom", "double");

    private static final Set<String> STAIR_SHAPES =
            Set.of("straight", "inner_left", "inner_right", "outer_left", "outer_right");

    private ShapeStates() {
    }

    /** As propriedades que passam, de todas as que o arquivo trouxe. */
    public static Map<String, String> of(Map<String, String> properties) {
        Map<String, String> kept = new TreeMap<>();

        properties.forEach((name, value) -> {
            boolean keep = switch (name) {
                case "axis" -> AXES.contains(value);
                case "half" -> HALVES.contains(value);
                case "type" -> SLAB_TYPES.contains(value);
                case "shape" -> STAIR_SHAPES.contains(value);
                // Sem isto o lampião do teto procura chão embaixo, não acha e a obra o pula (Regra 554).
                case "hanging" -> "true".equals(value);
                default -> false;
            };

            if (keep) {
                kept.put(name, value);
            }
        });

        // O alçapão em pé (só ele tem metade top/bottom e abre): deitado, ele taparia a janela e a passagem (Regra 540).
        if (kept.containsKey("half") && "true".equals(properties.get("open"))) {
            kept.put("open", "true");
        }

        return Map.copyOf(kept);
    }

    /** O mesmo, lendo o estado em texto: {@code minecraft:oak_log[axis=x]}. */
    public static Map<String, String> parse(String state) {
        int opens = state.indexOf('[');
        int closes = state.indexOf(']', opens + 1);

        if (opens < 0 || closes < 0) {
            return Map.of();
        }

        Map<String, String> properties = new TreeMap<>();

        String text = state.substring(opens + 1, closes);
        int start = 0;

        while (start < text.length()) {
            int comma = text.indexOf(',', start);
            int end = comma < 0 ? text.length() : comma;
            int equals = text.indexOf('=', start);

            if (equals > start && equals < end) {
                properties.put(text.substring(start, equals).trim(), text.substring(equals + 1, end).trim());
            }

            start = end + 1;
        }

        return of(properties);
    }

    /** Rotação da planta: eixo, conexões cardinais e orientação em dezesseis passos — ADR-046. */
    public static Map<String, String> turned(Map<String, String> states, int turns) {
        int quarters = Math.floorMod(turns, 4);
        if (quarters == 0 || states.isEmpty()) {
            return states;
        }
        Map<String, String> turned = new TreeMap<>(states);
        String axis = states.get("axis");
        if (quarters % 2 != 0 && ("x".equals(axis) || "z".equals(axis)))
            turned.put("axis", "x".equals(axis) ? "z" : "x");
        String[] sides = {"north", "east", "south", "west"};
        for (String side : sides) turned.remove(side);
        for (int i = 0; i < sides.length; i++) {
            String value = states.get(sides[i]);
            if (value != null) turned.put(sides[(i + quarters) % 4], value);
        }
        if (states.containsKey("rotation")) {
            int rotation = Integer.parseInt(states.get("rotation"));
            if (rotation < 0 || rotation > 15) throw new IllegalArgumentException("invalid_structure_rotation");
            turned.put("rotation", Integer.toString((rotation + 4 * quarters) % 16));
        }
        return Map.copyOf(turned);
    }
}
