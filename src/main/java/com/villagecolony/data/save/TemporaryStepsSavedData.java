package com.villagecolony.data.save;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Os degraus de fuga ainda no mundo e o tique em que cada um foi posto — Regra 395, emenda da Regra 377: o degrau
 * posto antes de fechar o mundo sai depois de um dia também quando o mundo é reaberto. Gravado no Overworld.
 */
public final class TemporaryStepsSavedData extends PersistentState {

    public static final String KEY = "villagecolony_temporary_steps";

    private static final String POSITIONS = "positions";

    private static final String PLACED_AT = "placedAt";

    public static final PersistentState.Type<TemporaryStepsSavedData> TYPE_DATA =
            new PersistentState.Type<>(TemporaryStepsSavedData::new, TemporaryStepsSavedData::readNbt, null);

    /** A posição do degrau ({@code BlockPos.asLong}) → o tique em que foi posto. */
    private final Map<Long, Long> steps = new HashMap<>();

    private TemporaryStepsSavedData() {
    }

    public static TemporaryStepsSavedData get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE_DATA, KEY);
    }

    public Map<Long, Long> steps() {
        return Collections.unmodifiableMap(steps);
    }

    /** Troca a lista gravada pela de agora. */
    public void replace(Map<Long, Long> now) {
        steps.clear();
        steps.putAll(now);
        markDirty();
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        long[] positions = new long[steps.size()];
        long[] placedAt = new long[steps.size()];
        int i = 0;

        for (Map.Entry<Long, Long> step : steps.entrySet()) {
            positions[i] = step.getKey();
            placedAt[i] = step.getValue();
            i++;
        }

        nbt.putLongArray(POSITIONS, positions);
        nbt.putLongArray(PLACED_AT, placedAt);

        return nbt;
    }

    private static TemporaryStepsSavedData readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        TemporaryStepsSavedData data = new TemporaryStepsSavedData();
        long[] positions = nbt.getLongArray(POSITIONS);
        long[] placedAt = nbt.getLongArray(PLACED_AT);

        // Listas de tamanhos diferentes (arquivo mexido): lê o par que existe, sem derrubar o mundo.
        for (int i = 0; i < Math.min(positions.length, placedAt.length); i++) {
            data.steps.put(positions[i], placedAt[i]);
        }

        return data;
    }
}
