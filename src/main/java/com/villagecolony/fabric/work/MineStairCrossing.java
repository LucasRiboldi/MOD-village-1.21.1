package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.ColonyEdits;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A escada e o salão que cruzam uma caverna ganham piso, teto e paredes antes de o mineiro seguir — Regra 748. A casca da
 * mina (Regra 427) vai em volta da célula que ele corta; a célula que já era vão não é cortada, e é aqui que ela a recebe,
 * quando a ordem de cavar passa por ela.
 *
 * <p>Na descida reta da boca, que pode ser a céu aberto, o teto fica como está. No salão, só vira parede o vão que dá numa
 * caverna ({@link MineHallWalls}): o que foi alargado de propósito continua aberto (Regra 193). Perto de um aldeão perdido
 * que ainda volta a pé, a parede e o teto esperam (Regra 565). O piso não espera: é por ele que se anda, e quem está ao lado
 * da escada entra nela por cima.
 *
 * <p>Vale por uma busca do próximo corte: os aldeões perdidos são procurados uma vez só.
 */
final class MineStairCrossing {

    private final ServerWorld world;
    private final Mine mine;
    private final MineHallWalls walls;
    private @Nullable List<? extends VillagerEntity> lost;
    private @Nullable BlockPos first;
    private int closed;

    MineStairCrossing(ServerWorld world, Mine mine) {
        this.world = world;
        this.mine = mine;
        this.walls = new MineHallWalls(world, mine);
    }

    /** Fecha os vãos em volta desta célula já aberta da ordem de cavar. */
    void close(MineShaft shaft, int index, BlockPos cell) {
        if (shaft.isRamp() || !world.getFluidState(cell).isEmpty()) {
            return;
        }

        List<BlockPos> holes = new ArrayList<>();
        boolean stair = MineStairZone.isStairIndex(shaft, index);
        boolean openSky = shaft.isCircle() && index < shaft.run() * MineShaft.STAIR_STEP_BLOCKS;

        for (Direction face : Direction.values()) {
            if (face == Direction.DOWN || (face == Direction.UP ? !openSky : stair)) {
                BlockPos at = cell.offset(face);
                if (isGap(at)) {
                    holes.add(at);
                }
            }
        }
        if (!stair && shaft.isCircle()) {
            walls.collect(cell, shaft.hallFloor(), holes);
        }
        if (holes.isEmpty()) {
            return;
        }

        MineAnnexes.touch(world, mine, holes); // a estrutura encostada entra no mapa, e a casca não a tapa (Regra 558)
        for (BlockPos at : holes) {
            Optional<Block> wall = MineShell.wallFor(world, at, world.getBlockState(at));
            if (wall.isPresent() && (at.equals(cell.down()) || !MineCeilings.isNear(lost(), at))
                    && world.canPlace(wall.get().getDefaultState(), at, ShapeContext.absent())) {
                ColonyEdits.remember(MinecraftTypeAdapter.toColonyPos(at));
                world.setBlockState(at, wall.get().getDefaultState());
                first = first == null ? at : first;
                closed++;
            }
        }
    }

    /** Uma linha por busca que fechou alguma coisa. */
    void log() {
        if (first != null) {
            VillageColonyMod.LOGGER.info("VC_MINE_CAVE mine={} stair=true closed={} first={} rule=748",
                    mine.id().toString().substring(0, 8), closed, first.toShortString());
        }
    }

    private boolean isGap(BlockPos at) {
        if (!MineRounds.loaded(world, at)) {
            return false;
        }
        BlockState state = world.getBlockState(at);
        return state.isAir() || !state.getFluidState().isEmpty();
    }

    private List<? extends VillagerEntity> lost() {
        if (lost == null) {
            lost = MineCeilings.lostOf(world, mine);
        }
        return lost;
    }
}
