package com.villagecolony.core.worker.model;

import java.util.List;
import java.util.UUID;

/**
 * O nome de quem não tem ofício da colônia, para a placa da casa (Regra 552): nome brasileiro curto, de homem ou de
 * mulher. Sai do código do aldeão, então é sempre o mesmo e não precisa ser guardado.
 */
public final class ShortNames {

    static final List<String> NAMES = List.of(
            "Ana", "Bia", "Caio", "Davi", "Duda", "Edu", "Elis", "Enzo", "Eva", "Gabi", "Gil", "Guto", "Hugo", "Igor",
            "Iara", "Isa", "Ivan", "Ivo", "Jade", "Joana", "João", "José", "Júlia", "Lara", "Léo", "Lia", "Lívia", "Luan",
            "Lucas", "Luiz", "Luna", "Maria", "Maya", "Mel", "Miguel", "Nair", "Nanda", "Nina", "Noah", "Olga", "Otto",
            "Pedro", "Rafa", "Raul", "Rita", "Rosa", "Rui", "Ruth", "Sara", "Sofia", "Tiago", "Tom", "Vera", "Vítor", "Yan",
            "Zeca", "Zélia");

    private ShortNames() {
    }

    /** O nome deste aldeão. */
    public static String of(UUID villager) {
        return NAMES.get(Math.floorMod(villager.hashCode(), NAMES.size()));
    }
}
