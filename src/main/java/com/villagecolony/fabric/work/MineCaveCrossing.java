package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.ColonyEdits;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.FallingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.Optional;
import java.util.Set;

/**
 * A galeria que cruza uma caverna ganha piso, teto e paredes — Regra 633. A casca da mina (Regra 427) só vai em volta da
 * célula que o mineiro corta; na caverna não há o que cortar, a fileira ficava sem piso e a galeria parava ali.
 *
 * <p>Fecha uma fileira por vez, a primeira que ainda não está pronta, com a mesma pedra da casca. Líquido dentro da
 * própria galeria continua parando a obra ({@link MineRounds#safeRow}).
 */
final class MineCaveCrossing {

    private MineCaveCrossing() {
    }

    /** Fecha os vãos em volta desta fileira. Devolve se pôs algum bloco. */
    static boolean wall(ServerWorld world, ColonyPos feet, MineRound.Gallery gallery, int row, Set<ColonyPos> protectedFloors) {
        for (int lane = -1; lane <= 1; lane++) {
            for (int height = 0; height < MineShaft.HEADROOM; height++) {
                ColonyPos planned = gallery.cell(feet, row, lane, height);
                BlockPos cell = MinecraftTypeAdapter.toBlockPos(planned);
                // Fluido na passagem, bloco que não se cava ou degrau da escada: a fileira não se abre de jeito nenhum.
                if (protectedFloors.contains(planned) || !MineRounds.loaded(world, cell)
                        || !(MineRounds.open(world, cell) || MineRock.isDiggableRock(world, cell))) {
                    return false;
                }
            }
        }

        int walls = 0;
        for (int lane = -1; lane <= 1; lane++) {
            for (int height = 0; height < MineShaft.HEADROOM; height++) {
                BlockPos cell = MinecraftTypeAdapter.toBlockPos(gallery.cell(feet, row, lane, height));
                for (Direction face : Direction.values()) {
                    walls += close(world, cell.offset(face), face) ? 1 : 0;
                }
            }
        }
        if (walls > 0) {
            VillageColonyMod.LOGGER.info("VC_MINE_CAVE at={} row={} walls={} rule=633", feet, row, walls);
        }
        return walls > 0;
    }

    private static boolean close(ServerWorld world, BlockPos at, Direction face) {
        if (!MineRounds.loaded(world, at)) {
            return false;
        }
        BlockState state = world.getBlockState(at);
        boolean gap = state.isAir() || !state.getFluidState().isEmpty();
        boolean loose = face == Direction.UP && state.getBlock() instanceof FallingBlock;
        if (!gap && !loose) {
            return false;
        }
        Optional<Block> stone = MineShell.wallFor(world, at, state);
        if (stone.isEmpty() || !world.canPlace(stone.get().getDefaultState(), at, ShapeContext.absent())) {
            return false;
        }
        ColonyEdits.remember(MinecraftTypeAdapter.toColonyPos(at));
        return world.setBlockState(at, stone.get().getDefaultState());
    }
}
