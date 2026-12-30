package com.villagecolony.core.storage.model;

/**
 * O teto de um item na vila inteira — Regra 432: {@link #MAX_SLOTS} espaços somando todos os baús. No teto, ninguém
 * guarda mais desse item, até sobrar menos de uma pilha nos baús. O resto de uma pilha é o que as reservas dos ofícios e da
 * ceia seguram: esperar o zero pararia o item para sempre. O que sai da roça volta mais cedo, com metade do teto (Regra 784).
 */
public final class VillageItemCap {

    /** Espaços que um item ocupa, no máximo, somando os baús da vila. */
    public static final int MAX_SLOTS = 10;

    private VillageItemCap() {
    }

    /** O teto em itens: a bola de neve, que empilha 16, para em 160. */
    public static int of(int maxStack) {
        return MAX_SLOTS * maxStack;
    }

    /**
     * Se o item fica parado depois desta leitura.
     *
     * @param stopped se já estava parado
     * @param stored quanto há nos baús da vila
     * @param maxStack o tamanho da pilha dele
     */
    public static boolean stops(boolean stopped, int stored, int maxStack) {
        return stored >= (stopped ? maxStack : of(maxStack));
    }

    /** O mesmo para a lavoura, que volta a ser colhida com metade do teto: ela leva dias para crescer (Regra 784). */
    public static boolean stopsCrop(boolean stopped, int stored, int maxStack) {
        return stored >= (stopped ? of(maxStack) / 2 : of(maxStack));
    }
}
