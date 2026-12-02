package com.villagecolony.audit.save;

import com.villagecolony.data.save.ColonySavedData;
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Sonda VC-SAVE-0004 — ESPERA FALHAR.
 *
 * <p>Um save gravado por uma versão futura do mod (saveVersion maior que a
 * atual, mais um campo que esta versão não conhece) é lido e regravado. Pelo
 * princípio "preservar, nunca truncar" de {@code SaveMigration.migrate}, a
 * versão e o campo desconhecido deviam sobreviver. Hoje {@code writeNbt}
 * monta um compound novo e chama {@code SaveMigration.stamp}, que grava
 * {@code CURRENT}: a versão futura é rebaixada e o campo some.
 */
class SaveVersionProbe {

    private static final int FUTURE = 2;

    private static NbtCompound futureSave() {
        NbtCompound nbt = new NbtCompound();
        nbt.putInt("saveVersion", FUTURE);
        nbt.putString("futureField", "valor-que-so-a-versao-2-conhece");
        return nbt;
    }

    @Test
    void rewritingAFutureSaveKeepsItsVersion() {
        ColonySavedData read = ColonySavedData.TYPE.deserializer().apply(futureSave(), null);

        NbtCompound rewritten = read.writeNbt(new NbtCompound(), null);

        assertEquals(FUTURE, rewritten.getInt("saveVersion"),
                "saveVersion futura foi rebaixada ao regravar");
    }

    @Test
    void rewritingAFutureSaveKeepsUnknownFields() {
        ColonySavedData read = ColonySavedData.TYPE.deserializer().apply(futureSave(), null);

        NbtCompound rewritten = read.writeNbt(new NbtCompound(), null);

        assertTrue(rewritten.contains("futureField"),
                "campo desconhecido foi apagado ao regravar");
    }
}
