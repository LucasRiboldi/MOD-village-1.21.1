package com.villagecolony.core.coordination;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Os itens que a vila pode criar — Regras 714 e 715, ADR-099: os blocos das vilas do jogo, as peças das estruturas do
 * mod, os ingredientes das receitas deles, a comida e o adubo, e as variações de madeira, pedra e cor das peças. Fora da lista nada se fabrica, funde, tinge nem surge por
 * iniciativa da vila; recolher do mundo e guardar continua livre.
 *
 * <p>A lista mora em {@code data/villagecolony/stock/village_items.json} ({@code scripts/village_items.py}) e usa os
 * nomes da versão mais nova do Minecraft. O nome antigo chega ao novo por {@code renamed}, e o item que a versão do mod
 * ainda não tem fica na lista à espera dela.
 */
public final class VillageItems {

    /** Por que o item está na lista. */
    public enum Use { VILLAGE, STRUCTURE, INGREDIENT, UPKEEP, VARIATION }

    private static final String FILE = "/data/villagecolony/stock/village_items.json";

    private static final Pattern ENTRY = Pattern.compile("\"([a-z0-9_:./-]+)\"\\s*:\\s*\\{\"use\"\\s*:\\s*\"([a-z]+)\"");

    private static final Pattern FAMILY = Pattern.compile("\"([a-z0-9_:./-]+)\"\\s*:\\s*\\{[^{}]*\"family\"");

    private static final Pattern RENAMED = Pattern.compile("\"renamed\"\\s*:\\s*\\{([^}]*)}");

    private static final Pattern PAIR = Pattern.compile("\"([a-z0-9_:./-]+)\"\\s*:\\s*\"([a-z0-9_:./-]+)\"");

    /** O arquivo, lido na primeira consulta e nunca mudado. */
    private static final class Data {

        private static final String JSON = read();

        static final Map<String, String> NEW_NAMES = newNames(JSON);

        static final Map<String, Use> USES = uses(JSON);

        static final Set<String> VARIATIONS = variations(JSON);
    }

    private VillageItems() {
    }

    /** Se a vila pode criar o item deste id completo ({@code minecraft:oak_stairs}), pelo nome antigo ou pelo novo. */
    public static boolean contains(String id) {
        return Data.USES.containsKey(Data.NEW_NAMES.getOrDefault(id, id));
    }

    /** Se o item é uma das variações de madeira, pedra ou cor que as oficinas guardam — Regra 715. */
    public static boolean isVariation(String id) {
        return Data.VARIATIONS.contains(Data.NEW_NAMES.getOrDefault(id, id));
    }

    /** Todos os ids da lista, com os nomes da versão mais nova. */
    public static Set<String> ids() {
        return Data.USES.keySet();
    }

    private static Map<String, String> newNames(String json) {
        Map<String, String> names = new HashMap<>();
        Matcher renamed = RENAMED.matcher(json);

        if (renamed.find()) {
            Matcher pairs = PAIR.matcher(renamed.group(1));

            while (pairs.find()) {
                names.put(pairs.group(1), pairs.group(2));
            }
        }

        return Map.copyOf(names);
    }

    private static Map<String, Use> uses(String json) {
        Map<String, Use> uses = new HashMap<>();
        Matcher entries = ENTRY.matcher(json);

        while (entries.find()) {
            uses.put(entries.group(1), Use.valueOf(entries.group(2).toUpperCase(Locale.ROOT)));
        }

        return Map.copyOf(uses);
    }

    private static Set<String> variations(String json) {
        Set<String> found = new HashSet<>();
        Matcher entries = FAMILY.matcher(json);

        while (entries.find()) {
            found.add(entries.group(1));
        }

        return Set.copyOf(found);
    }

    private static String read() {
        try (InputStream in = VillageItems.class.getResourceAsStream(FILE)) {
            if (in == null) {
                throw new IllegalStateException("missing " + FILE);
            }

            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }
}
