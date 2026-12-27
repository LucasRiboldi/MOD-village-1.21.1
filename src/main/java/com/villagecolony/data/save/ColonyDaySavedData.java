package com.villagecolony.data.save;

import com.villagecolony.core.coordination.DayCount;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;

/**
 * Grava com o mundo os dias que a conta da colônia somou aos do jogo — Regra 724, ADR-102. Sem o arquivo a conta recomeça no
 * dia do jogo.
 */
public final class ColonyDaySavedData extends PersistentState {

    public static final String KEY = "villagecolony_colony_day";

    private static final String ADDED = "added";

    public static final PersistentState.Type<ColonyDaySavedData> TYPE = new PersistentState.Type<>(
            () -> new ColonyDaySavedData(0), ColonyDaySavedData::readNbt, null);

    private final DayCount count;

    private ColonyDaySavedData(long added) {
        this.count = new DayCount(added);
    }

    public static ColonyDaySavedData get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE, KEY);
    }

    /** A conta; quem a muda chama {@link #markDirty()}. */
    public DayCount count() {
        return count;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        nbt.putLong(ADDED, count.added());

        return nbt;
    }

    static ColonyDaySavedData readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        return new ColonyDaySavedData(Math.max(0, nbt.getLong(ADDED)));
    }
}
