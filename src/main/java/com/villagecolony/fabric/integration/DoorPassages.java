package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineBunker;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * Onde nenhum aldeão põe bloco — Regra 557: a sala e a porta do bunker da mina, a frente dela, e os dois lados de
 * qualquer porta, na altura do pé e da cabeça. O vão do arco da mina também (Regra 604).
 */
public final class DoorPassages {

    private DoorPassages() {
    }

    /** Se um bloco nesta posição taparia uma porta, o bunker ou o arco da mina. */
    public static boolean keepsClear(ServerWorld world, BlockPos at) {
        for (Direction side : Direction.Type.HORIZONTAL) {
            BlockState state = world.getBlockState(at.offset(side));

            if (state.getBlock() instanceof DoorBlock && state.get(DoorBlock.FACING).getAxis() == side.getAxis()) {
                return true;
            }
        }

        if (MineMouths.isArchway(at)) {
            return true;
        }

        ColonyPos cell = MinecraftTypeAdapter.toColonyPos(at);

        for (Mine mine : VillageColonyMod.MINES.all()) {
            for (MineBunker bunker : mine.graph().bunkers()) {
                if (bunker.protects(cell) ? bunker.contains(cell) : isFront(bunker, cell)) {
                    return true;
                }
            }
        }

        return false;
    }

    /** A frente da porta do bunker, do lado do salão: vale mesmo sem a porta no lugar. */
    private static boolean isFront(MineBunker bunker, ColonyPos cell) {
        ColonyPos wall = bunker.wall();

        return cell.x() == wall.x() && cell.z() == wall.z() && (cell.y() == wall.y() || cell.y() == wall.y() + 1);
    }

    /** O mesmo, para o aterro que sobe uma coluna de {@code low} a {@code high}, inclusive. */
    static boolean keepsClear(ServerWorld world, int x, int low, int high, int z) {
        for (int y = low; y <= high; y++) {
            if (keepsClear(world, new BlockPos(x, y, z))) {
                return true;
            }
        }

        return false;
    }
}
