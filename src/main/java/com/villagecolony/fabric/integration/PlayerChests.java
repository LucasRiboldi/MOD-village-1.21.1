package com.villagecolony.fabric.integration;

import com.villagecolony.core.storage.model.VillageChestRule;
import com.villagecolony.core.type.ServerMemory;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.block.entity.SignText;
import net.minecraft.block.enums.ChestType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Os baús e barris que o jogador pôs são dele — Regra 809, DEC-106. A colônia não tira, não guarda e não dá a um
 * trabalhador o baú marcado aqui, a não ser que uma placa encostada nele diga "vila"
 * ({@link VillageChestRule#sharedBy}). A marca sai quando o baú some do mundo, então o que a vila puser depois no mesmo
 * lugar é dela, e vai ao save ({@code WorkMarksSavedData}). O baú duplo só é do jogador com as duas metades postas por
 * ele: a metade encostada num baú da vila aumenta o da vila. Vale no mundo da superfície, onde as vilas vivem.
 */
public final class PlayerChests {

    static {
        ServerMemory.register(PlayerChests.class, PlayerChests::clearAll);
    }

    private static final Set<Long> MARKED = new HashSet<>();

    private PlayerChests() {
    }

    /** O bloco em {@code pos} mudou de {@code before} para {@code after} pela mão do jogador. */
    public static void placed(World world, BlockPos pos, BlockState before, BlockState after) {
        if (isSurface(world) && isStorage(after) && !isStorage(before)) {
            MARKED.add(pos.asLong());
        }
    }

    /** Um bloco mudou no mundo, por quem for: o baú que sumiu perde a marca. */
    static void changed(BlockPos pos, BlockState before, BlockState after) {
        if (!MARKED.isEmpty() && isStorage(before) && !isStorage(after)) {
            MARKED.remove(pos.asLong());
        }
    }

    /** Se o baú ou barril desta posição é do jogador, sem placa que o libere. */
    public static boolean isPlayers(ServerWorld world, BlockPos pos) {
        if (!MARKED.contains(pos.asLong()) || !isSurface(world)) {
            return false;
        }

        if (!world.isChunkLoaded(pos)) {
            return true;
        }

        BlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof ChestBlock && state.get(ChestBlock.CHEST_TYPE) != ChestType.SINGLE) {
            BlockPos half = pos.offset(ChestBlock.getFacing(state));
            return MARKED.contains(half.asLong()) && !isShared(world, pos) && !isShared(world, half);
        }

        return !isShared(world, pos);
    }

    private static boolean isShared(ServerWorld world, BlockPos chest) {
        for (Direction way : Direction.values()) {
            BlockPos beside = chest.offset(way);
            if (world.isChunkLoaded(beside) && world.getBlockEntity(beside) instanceof SignBlockEntity sign
                    && (says(sign.getFrontText()) || says(sign.getBackText()))) {
                return true;
            }
        }
        return false;
    }

    private static boolean says(SignText text) {
        return VillageChestRule.sharedBy(Arrays.stream(text.getMessages(false)).map(Text::getString).toList());
    }

    private static boolean isStorage(BlockState state) {
        return state.getBlock() instanceof ChestBlock || state.getBlock() instanceof BarrelBlock;
    }

    private static boolean isSurface(World world) {
        return world.getRegistryKey().equals(World.OVERWORLD);
    }

    /** As posições marcadas, para o save. */
    public static List<Long> snapshot() {
        return List.copyOf(MARKED);
    }

    /** As posições do save. */
    public static void restore(Collection<Long> positions) {
        MARKED.clear();
        MARKED.addAll(positions);
    }

    public static void clearAll() {
        MARKED.clear();
    }
}
