package com.villagecolony.audit.save;

import com.villagecolony.data.save.DemandRetrySave;
import com.villagecolony.data.save.GraphModeSavedData;
import com.villagecolony.data.save.ProfessionPolicySavedData;
import com.villagecolony.data.save.WorkMarksSavedData;
import com.villagecolony.data.save.WorkMemorySavedData;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.world.PersistentState;
import org.junit.jupiter.api.Test;

import java.util.function.BiFunction;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Sonda VC-SAVE-0001 — caracterização, ESPERA PASSAR.
 *
 * <p>Os cinco estados sem {@code saveVersion} ({@code WorkMarksSavedData},
 * {@code ProfessionPolicySavedData}, {@code GraphModeSavedData},
 * {@code DemandRetrySave}, {@code WorkMemorySavedData}) são lidos com: (a) NBT
 * vazio, (b) chave desconhecida, (c) tipo errado numa chave conhecida.
 * Afirma só "não lança" e que nenhum grava {@code saveVersion}; o que se perde
 * é impresso como {@code OBS:} na saída padrão (vai para o XML do teste).
 *
 * <p>Tudo via {@code TYPE.deserializer()} / {@code TYPE.constructor()}
 * públicos; nenhuma reflexão. Nada ficou NÃO VERIFICADO.
 */
class UnversionedStatesProbe {

    private static <T extends PersistentState> void probe(
            String name, PersistentState.Type<T> type,
            String knownKeyForWrongType, net.minecraft.nbt.NbtElement wrongValue,
            Function<T, String> summary) {

        // (a) vazio
        T empty = assertDoesNotThrow(() -> type.deserializer().apply(new NbtCompound(), null),
                name + ": NBT vazio lançou");
        System.out.println("OBS: " + name + " vazio -> " + summary.apply(empty));

        // (b) chave desconhecida, e o que acontece ao regravar
        NbtCompound unknown = new NbtCompound();
        unknown.putString("chaveDesconhecida", "x");
        T withUnknown = assertDoesNotThrow(() -> type.deserializer().apply(unknown, null),
                name + ": chave desconhecida lançou");
        NbtCompound rewritten = withUnknown.writeNbt(new NbtCompound(), null);
        System.out.println("OBS: " + name + " chave desconhecida regravada preservada="
                + rewritten.contains("chaveDesconhecida")
                + " saveVersion=" + rewritten.contains("saveVersion"));
        assertFalse(rewritten.contains("saveVersion"), name + " passou a gravar saveVersion; atualizar a sonda");

        // (c) tipo errado na chave conhecida
        NbtCompound wrong = new NbtCompound();
        wrong.put(knownKeyForWrongType, wrongValue);
        T withWrong = assertDoesNotThrow(() -> type.deserializer().apply(wrong, null),
                name + ": tipo errado lançou");
        System.out.println("OBS: " + name + " tipo errado em '" + knownKeyForWrongType + "' -> "
                + summary.apply(withWrong));

        // (c2) elemento de lista com tipo errado dentro da lista conhecida
        NbtCompound badElement = new NbtCompound();
        NbtList list = new NbtList();
        list.add(NbtString.of("nao-sou-compound"));
        badElement.put(knownKeyForWrongType, list);
        T withBadElement = assertDoesNotThrow(() -> type.deserializer().apply(badElement, null),
                name + ": lista com elemento de tipo errado lançou");
        System.out.println("OBS: " + name + " lista de strings em '" + knownKeyForWrongType + "' -> "
                + summary.apply(withBadElement));
    }

    @Test
    void workMarks() {
        probe("WorkMarksSavedData", WorkMarksSavedData.TYPE, "mineRefusals",
                net.minecraft.nbt.NbtInt.of(7),
                d -> "refusals=" + d.mineRefusals().size() + " chests=" + d.workerChests().size()
                        + " trails=" + d.mineTrails().size() + " attempts=" + d.supplyAttempts().size());
    }

    @Test
    void professionPolicy() {
        probe("ProfessionPolicySavedData", ProfessionPolicySavedData.TYPE_DATA, "policies",
                net.minecraft.nbt.NbtInt.of(7),
                d -> "order=" + d.policies().hiringOrder() + " maxMiner="
                        + d.policies().policyOf(com.villagecolony.core.worker.model.ProfessionType.MINER).maximumWorkers());
    }

    @Test
    void graphMode() {
        probe("GraphModeSavedData", GraphModeSavedData.TYPE_DATA, "mode",
                net.minecraft.nbt.NbtInt.of(7),
                d -> "mode=" + d.mode());
    }

    @Test
    void demandRetries() {
        probe("DemandRetrySave", DemandRetrySave.TYPE, "retries",
                net.minecraft.nbt.NbtInt.of(7),
                d -> "retries=" + d.retries().size());
    }

    @Test
    void workMemory() {
        probe("WorkMemorySavedData", WorkMemorySavedData.TYPE, "memory",
                net.minecraft.nbt.NbtInt.of(7),
                d -> "memoryKeys=" + d.memory().getKeys());
    }
}
