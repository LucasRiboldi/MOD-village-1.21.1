package com.villagecolony.fabric.work;

import java.util.UUID;

/** A porta de teste da Regra 524: a colônia de um teste do replantio não tem centro limpo. */
public final class TreeOrdersTestHooks {

    private TreeOrdersTestHooks() {
    }

    /** A colônia deixa de limpar o centro; sai junto com a colônia ao fim do servidor. */
    public static void withoutCenter(UUID colonyId) {
        TreeOrders.WITHOUT_CENTER.add(colonyId);
    }
}
