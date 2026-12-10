package com.villagecolony.audit.save;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.ColonyLifecycle;
import com.villagecolony.core.colony.model.ColonyState;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import com.villagecolony.data.save.ColonySavedData;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Sonda de caracterização do {@code SHAPE} da mina — ESPERA PASSAR.
 *
 * <p>Uma mina gravada com fronteiras (cuts) e depois com a chave {@code shape}
 * trocada por um valor diferente da versão atual (9): a mina volta (colônia,
 * boca, lados), mas todas as fronteiras zeram — descarte deliberado do
 * {@code MineSave}. Passa se e somente se o comportamento for esse; o que de
 * fato ocorre é impresso como {@code OBS:}.
 */
class MineShapeProbe {

    @Test
    void anotherShapeKeepsTheMineButZeroesTheCuts() {
        UUID colonyId = UUID.randomUUID();
        ColonyPos center = new ColonyPos(0, 64, 0);
        Mine mine = Mine.restore(colonyId, MineShaft.from(new ColonyPos(40, 63, -8), Side.EAST),
                new int[] {437, 12, 0, 99});

        ColonySavedData data = ColonySavedData.TYPE.constructor().get();
        data.sync(List.of(Colony.restore(colonyId, center, ColonyState.STABLE, ColonyLifecycle.ACTIVE)),
                List.of(), List.of(), List.of(), List.of(mine));

        NbtCompound nbt = data.writeNbt(new NbtCompound(), null);
        System.out.println("OBS: shape gravado = "
                + nbt.getList("mines", NbtElement.COMPOUND_TYPE).getCompound(0).getInt("shape"));

        for (int shape : new int[] {8, 10, 0}) {
            NbtCompound copy = nbt.copy();
            copy.getList("mines", NbtElement.COMPOUND_TYPE).getCompound(0).putInt("shape", shape);

            List<Mine> read = ColonySavedData.TYPE.deserializer().apply(copy, null).mines();

            assertEquals(1, read.size(), "shape " + shape + ": a mina devia voltar");
            Mine back = read.get(0);
            System.out.println("OBS: shape=" + shape + " -> cuts="
                    + java.util.Arrays.toString(back.cuts()) + " cut[chave legada] preservada no NBT="
                    + copy.getList("mines", NbtElement.COMPOUND_TYPE).getCompound(0).getInt("cut"));

            assertEquals(colonyId, back.colonyId());
            assertEquals(mine.shaft().descent(), back.shaft().descent());
            assertEquals(mine.shaft().gallery(), back.shaft().gallery());
            for (int cut : back.cuts()) {
                assertEquals(0, cut, "shape " + shape + ": fronteira devia zerar");
            }
        }
    }
}
