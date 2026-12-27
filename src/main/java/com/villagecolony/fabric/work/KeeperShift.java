package com.villagecolony.fabric.work;

import com.villagecolony.core.type.ServerMemory;

import com.villagecolony.VillageColonyMod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * O revezamento do Zelador entre a calçada e o chão — Regra 441 (com a Regra 358, que põe os dois no mesmo dia): ao fim de
 * cada vez de calçar, se há chão pendente, ele troca até {@value #TRIMS_PER_SHIFT} caminhos sem o grafo por cima (Regra
 * 514) e nivela até {@value #COLUMNS_PER_SHIFT} colunas do plano de alturas antes de receber outra vez. A
 * janela acaba antes quando não há mais o que fazer no chão (fila vazia, orçamento do dia gasto ou coluna desistida).
 *
 * <p>Com mais do mesmo serviço a até {@value #BESIDE} blocos dele, e nada do outro, ele fica no que está fazendo, até
 * {@value #LONGEST} vezes seguidas (Regra 741): a troca não o manda atravessar a vila.
 */
final class KeeperShift {

    /** Quantas colunas do chão o Zelador faz entre duas vezes de calçar. */
    static final int COLUMNS_PER_SHIFT = 16;

    /** Quantos caminhos sem o grafo por cima ele troca na mesma janela, o dobro do que calça numa vez (Regra 514). */
    static final int TRIMS_PER_SHIFT = 16;

    /** Até onde o serviço está ao lado dele (Regra 741). */
    static final int BESIDE = 16;

    /** Quantas vezes seguidas, no máximo, ele fica no mesmo serviço por estar ao lado (Regra 741). */
    static final int LONGEST = 4;

    /** O que ainda cabe na janela aberta: caminhos a trocar e colunas a nivelar. */
    private record Window(int trims, int columns) {
    }

    private static final Map<UUID, Window> OWED = new HashMap<>();

    /** Quantas vezes seguidas ele já ficou no mesmo serviço. */
    private static final Map<UUID, Integer> STAYED = new HashMap<>();

    static {
        ServerMemory.register(KeeperShift.class, KeeperShift::clearAll);
    }

    private KeeperShift() {
    }

    /**
     * A vez de calçar acabou: abre a janela do chão se há caminho a trocar ou coluna a nivelar.
     *
     * @param pathBeside se ainda há passo da rua ao lado dele
     */
    static void pavingTurnEnded(net.minecraft.server.world.ServerWorld world, UUID colonyId, net.minecraft.util.math.BlockPos at,
                                boolean pathBeside) {
        if (stays(colonyId, pathBeside, () -> GradeWork.hasPendingBeside(world, colonyId, at, BESIDE))) {
            return;
        }

        boolean trims = VillageColonyMod.COLONIES.find(colonyId).filter(colony -> PathTrim.hasPending(world, colony)).isPresent();

        // Com rua ainda a calçar, a janela só abre para a coluna ao lado dele: a longe é dos ajudantes (Regra 770).
        if (trims || (PathLinks.planOf(colonyId).isPresent() ? GradeWork.hasPendingBeside(world, colonyId, at, BESIDE)
                : GradeWork.hasPending(world, colonyId))) {
            open(colonyId, trims);
        }
    }

    /** Se ele fica no que está fazendo por mais uma vez: há mais do mesmo ao lado dele, e nada do outro serviço (Regra 741). */
    static boolean stays(UUID colonyId, boolean moreOfTheSame, java.util.function.BooleanSupplier theOther) {
        int stayed = STAYED.getOrDefault(colonyId, 0);

        if (!moreOfTheSame || stayed + 1 >= LONGEST || theOther.getAsBoolean()) {
            STAYED.remove(colonyId);
            return false;
        }

        STAYED.put(colonyId, stayed + 1);

        return true;
    }

    static void open(UUID colonyId, boolean trims) {
        OWED.put(colonyId, new Window(trims ? TRIMS_PER_SHIFT : 0, COLUMNS_PER_SHIFT));
    }

    /** Se a janela do chão está aberta: o calçamento não dá a vez ao Zelador. */
    static boolean isGroundTurn(UUID colonyId) {
        return OWED.containsKey(colonyId);
    }

    /** Se o Zelador pode trocar caminho agora: sem janela aberta, ou com troca sobrando nela (Regra 514). */
    static boolean mayTrim(UUID colonyId) {
        return !OWED.containsKey(colonyId) || OWED.get(colonyId).trims() > 0;
    }

    /** O mesmo para a troca depois da que ele acabou de fazer, que ainda não foi contada. */
    static boolean mayTrimAnother(UUID colonyId) {
        return !OWED.containsKey(colonyId) || OWED.get(colonyId).trims() > 1;
    }

    /** O Zelador trocou um caminho; as colunas do nivelamento continuam na janela. */
    static void trimmed(UUID colonyId) {
        OWED.computeIfPresent(colonyId, (ignored, left) -> new Window(Math.max(0, left.trims() - 1), left.columns()));
    }

    /** O Zelador fez uma coluna do chão; na última, a janela fecha. */
    static void worked(UUID colonyId) {
        worked(colonyId, false, () -> true);
    }

    /** O mesmo, mas a janela continua com outra coluna ao lado dele e nenhum passo da rua (Regra 741). */
    static void worked(UUID colonyId, boolean columnBeside, java.util.function.BooleanSupplier pathBeside) {
        Window left = OWED.get(colonyId);

        if (left == null) {
            return;
        }

        if (left.columns() > 1) {
            OWED.put(colonyId, new Window(left.trims(), left.columns() - 1));
        } else if (stays(colonyId, columnBeside, pathBeside)) {
            OWED.put(colonyId, new Window(left.trims(), COLUMNS_PER_SHIFT));
        } else {
            OWED.remove(colonyId);
        }
    }

    /** Não há mais o que fazer no chão agora: a vez volta à calçada. */
    static void nothingLeft(UUID colonyId) {
        OWED.remove(colonyId);
    }

    static void clearAll() {
        OWED.clear();
        STAYED.clear();
    }
}
