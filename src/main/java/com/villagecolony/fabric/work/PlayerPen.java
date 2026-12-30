package com.villagecolony.fabric.work;

import com.villagecolony.fabric.integration.BlockProtection;
import com.villagecolony.fabric.integration.EditLedger;
import com.villagecolony.fabric.integration.SiteSurroundings;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * O aldeão preso num cercado do jogador — Regra 810, DEC-107. Preso é não andar {@link FencedIn#RADIUS} blocos, com a
 * porta de madeira contando como saída. O cercado é do jogador quando algum bloco que o fecha foi posto por ele, ou é
 * bloco trabalhado (vidro, tábua, cerca, tijolo) fora das peças da vila e das obras da colônia. Buraco de terra, água e
 * árvore não são cercado: o aldeão da vila que caiu neles é adotado.
 */
public final class PlayerPen {

    private PlayerPen() {
    }

    public static boolean holds(VillagerEntity villager) {
        if (!(villager.getWorld() instanceof ServerWorld world)) {
            return false;
        }

        FencedIn.Result pen = FencedIn.check(world, villager.getBlockPos());
        if (!pen.enclosed()) {
            return false;
        }

        boolean players = false;
        for (BlockPos feet : pen.reach()) {
            for (Direction way : Direction.Type.HORIZONTAL) {
                BlockPos beside = feet.offset(way);
                if (pen.reach().contains(beside)) {
                    continue;
                }
                // O bloco de barreira do modo criativo fecha mapa e arena de teste: a borda é do mapa, e não um cercado.
                if (world.getBlockState(beside).isOf(Blocks.BARRIER)) {
                    return false;
                }
                players |= isPlayersWall(world, beside) || isPlayersWall(world, beside.up());
            }
        }

        return players;
    }

    private static boolean isPlayersWall(ServerWorld world, BlockPos at) {
        BlockState state = world.getBlockState(at);
        if (state.getCollisionShape(world, at).isEmpty()) {
            return false;
        }

        return EditLedger.isPlayers(at)
                || (!SiteSurroundings.isNaturalGround(state) && !state.isIn(BlockTags.LOGS) && !state.isIn(BlockTags.LEAVES)
                        && !BlockProtection.isVillageOriginal(world, at) && !BlockProtection.isColonyBuilt(at));
    }
}
