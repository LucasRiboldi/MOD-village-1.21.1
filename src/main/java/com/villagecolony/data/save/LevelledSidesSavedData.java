package com.villagecolony.data.save;

import com.villagecolony.core.construction.model.GradeSides;
import com.villagecolony.core.construction.model.LevelledSides;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;

import java.util.Arrays;
import java.util.Optional;

/**
 * Grava com o mundo os lados de construção já nivelados — Regra 690, ADR-095. Arquivo à parte, como o
 * {@link WorkMarksSavedData}: se ele se perder, os lados só são avaliados de novo.
 */
public final class LevelledSidesSavedData extends PersistentState {

    public static final String KEY = "villagecolony_levelled_sides";

    static final String SIDES = "sides";

    public static final PersistentState.Type<LevelledSidesSavedData> TYPE = new PersistentState.Type<>(
            LevelledSidesSavedData::new, LevelledSidesSavedData::readNbt, null);

    private final LevelledSides sides = new LevelledSides();

    LevelledSidesSavedData() {
    }

    public static LevelledSidesSavedData get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE, KEY);
    }

    /** O registro; quem o muda chama {@link #markDirty()}. */
    public LevelledSides sides() {
        return sides;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        NbtList list = new NbtList();

        sides.all().forEach((colony, finished) -> finished.forEach((side, day) -> {
            NbtCompound entry = new NbtCompound();

            entry.putUuid("colony", colony);
            entry.putIntArray("box", new int[] {side.minX(), side.minZ(), side.maxX(), side.maxZ(), side.level()});
            entry.putString("face", side.face().name());
            entry.putLong("day", day);
            list.add(entry);
        }));
        nbt.put(SIDES, list);

        return nbt;
    }

    static LevelledSidesSavedData readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        LevelledSidesSavedData data = new LevelledSidesSavedData();
        NbtList list = nbt.getList(SIDES, NbtElement.COMPOUND_TYPE);

        for (int i = 0; i < list.size(); i++) {
            NbtCompound entry = list.getCompound(i);
            int[] box = entry.getIntArray("box");
            Optional<GradeSides.Face> face = Arrays.stream(GradeSides.Face.values())
                    .filter(known -> known.name().equals(entry.getString("face"))).findFirst();

            // Entrada estragada é descartada: o lado só volta a ser avaliado.
            if (entry.containsUuid("colony") && box.length == 5 && face.isPresent()) {
                data.sides.finish(entry.getUuid("colony"), new LevelledSides.Side(box[0], box[1], box[2], box[3], box[4], face.get()),
                        entry.getLong("day"));
            }
        }

        return data;
    }
}
