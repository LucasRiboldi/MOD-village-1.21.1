package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.fabric.integration.BlockProtection;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/**
 * O que a obra tira do lugar da peça — Regra 416.
 *
 * <ul>
 *   <li>Planta natural (folha que não é do jogador, flor, cogumelo pequeno) nunca segura uma peça: a peça entra no
 *       lugar dela. Grama baixa e samambaia já são substituíveis pelo jogo.</li>
 *   <li>Cerca e porteira de curral também tiram o chão natural (terra, areia, arenito, pedra) do caminho: o curral só
 *       guarda animal com a cerca inteira.</li>
 * </ul>
 *
 * <p>Nada disso vale para bloco do jogador, bloco com conteúdo, peça da vila gerada ou infraestrutura da colônia
 * ({@link BlockProtection#mayBuildOver}): a Regra 3 continua valendo.
 */
final class WayClearing {

    private WayClearing() {
    }

    /** Se a peça pode entrar no lugar do que está em {@code target}, sem a Regra 3 impedir. */
    static boolean mayTakeTheSpot(ServerWorld world, Blueprint blueprint, Block material, BlockPos target) {
        BlockState there = world.getBlockState(target);

        if (world.getBlockEntity(target) != null || !BlockProtection.mayBuildOver(world, target, there)) {
            return false;
        }

        return isNaturalGrowth(there) || (isPenWall(blueprint, material) && WorldTerrain.isNaturalGround(there));
    }

    /** Folha natural, flor ou cogumelo pequeno: planta que cresce sozinha e não é peça de nada. */
    static boolean isNaturalGrowth(BlockState state) {
        return (state.isIn(BlockTags.LEAVES) && !BlockProtection.isPlayerPlaced(state))
                || state.isIn(BlockTags.FLOWERS)
                || state.isOf(Blocks.BROWN_MUSHROOM)
                || state.isOf(Blocks.RED_MUSHROOM);
    }

    /** Cerca ou porteira de um curral: a peça que segura os animais (Regra 416). */
    static boolean isPenWall(Blueprint blueprint, Block material) {
        BlockState state = material.getDefaultState();

        return blueprint.isPen() && (state.isIn(BlockTags.FENCES) || state.isIn(BlockTags.FENCE_GATES));
    }
}
