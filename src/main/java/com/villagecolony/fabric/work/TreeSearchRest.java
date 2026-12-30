package com.villagecolony.fabric.work;

/**
 * O descanso da busca de árvore que não deu em nada — Regra 742. Cada busca lê milhares de colunas; sem descanso, o lenhador sem
 * árvore gastava uma por tique. Um descanso por trabalho de lenhador ({@link LumberjackWork.Job}).
 */
final class TreeSearchRest {

    /** O maior descanso enquanto a área não foi toda lida, em tiques: ele cresce um tique por busca vazia, até aqui. */
    static final int SHORT = 20;

    /** Quantas buscas vazias seguidas leem a área inteira da vila. */
    static final int WHOLE_AREA = 40;

    /** Depois da área inteira sem árvore, em tiques: o ritmo do ciclo da colônia. */
    static final int LONG = 600;

    /** Quantas árvores a que não chegou ele deixa de lado, em seguida, sem devolver o pedido (Regra 819). */
    static final int TREES_LEFT = 3;

    private int empty;
    private int left;
    private long until;

    /** Se ainda não é hora de buscar de novo. */
    boolean isResting(long now) {
        return now < until;
    }

    /** A busca acabou sem árvore na mão. */
    void foundNothing(long now) {
        empty++;
        until = now + (empty >= WHOLE_AREA ? LONG : Math.min(empty, SHORT));
    }

    /** Ele tem uma árvore: a conta recomeça. */
    void foundOne() {
        empty = 0;
        until = 0;
    }

    /** Se ele deixa esta árvore e busca outra com o mesmo pedido; a conta recomeça na árvore cortada (Regra 819). */
    boolean leavesTree() {
        return ++left <= TREES_LEFT;
    }

    void felledOne() {
        left = 0;
    }

    /** Quantas buscas seguidas não deram em nada. */
    int emptyInARow() {
        return empty;
    }
}
