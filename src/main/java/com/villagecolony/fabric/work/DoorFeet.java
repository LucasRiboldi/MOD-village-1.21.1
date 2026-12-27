package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.DoorAccess;
import com.villagecolony.core.construction.model.GradePlan;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.List;
import java.util.OptionalInt;

/**
 * O chão em que se pisa para chegar às portas — Regra 653, ADR-093. A altura de cada coluna do plano é a do bloco mais alto; em
 * volta da porta esse bloco pode ser o beiral, e o caminho da porta passa por dentro da caixa da casa. Aqui essas colunas
 * ganham a altura do piso debaixo da cobertura, só para a conta de quais portas têm caminho a pé.
 */
final class DoorFeet {

    /** Até quantos blocos da frente da porta o chão pode estar debaixo de um beiral. */
    private static final int EAVE = 3;

    /** Quanto o chão debaixo do beiral varia em volta da altura da frente. */
    private static final int SLOPE = 2;

    private final int minX;
    private final int minZ;
    private final int[][] height;
    private final boolean[][] standing;

    private DoorFeet(int minX, int minZ, int[][] height, boolean[][] standing) {
        this.minX = minX;
        this.minZ = minZ;
        this.height = height;
        this.standing = standing;
    }

    /**
     * As portas sem caminho a pé até a rua e o chão que as liga (Regra 617).
     *
     * @param doors as entradas que o plano achou; a frente de que não se sobe à porta conta como sem caminho (Regras 652 e 743)
     */
    static DoorAccess.Reading access(ServerWorld world, List<DoorFronts.Entrance> doors, int minX, int minZ, int[][] natural,
                                     int[][] target, boolean[][] walked, GradePlan.Kind[][] kinds, boolean[][] line,
                                     boolean[][] path, boolean[][] fronts) {
        int width = kinds.length;
        int depth = kinds[0].length;
        boolean[][] planned = new boolean[width][depth];
        boolean[][] standing = new boolean[width][depth];
        boolean[][] streets = new boolean[width][depth];
        int[][] height = new int[width][];

        for (int x = 0; x < width; x++) {
            height[x] = natural[x].clone();

            for (int z = 0; z < depth; z++) {
                planned[x][z] = kinds[x][z] != GradePlan.Kind.OUT;
                standing[x][z] = walked[x][z] || planned[x][z];
                streets[x][z] = line[x][z] || path[x][z];
            }
        }

        DoorFeet feet = new DoorFeet(minX, minZ, height, standing);
        boolean[][] sunk = new boolean[width][depth];

        for (DoorFronts.Entrance door : doors) {
            door.way().forEach(at -> feet.stand(at.getX(), at.getZ(), at.getY()));
            feet.underTheEave(world, door.front());

            if (door.sunk() && feet.inside(door.front().getX(), door.front().getZ())) {
                sunk[door.front().getX() - minX][door.front().getZ() - minZ] = true;
            }
        }

        return new DoorAccess(height, target, standing, planned).read(streets, fronts, sunk);
    }

    private void underTheEave(ServerWorld world, BlockPos front) {
        for (int x = front.getX() - EAVE; x <= front.getX() + EAVE; x++) {
            for (int z = front.getZ() - EAVE; z <= front.getZ() + EAVE; z++) {
                if (inside(x, z) && !standing[x - minX][z - minZ] && isDry(world, x, front.getY(), z)) {
                    int atX = x;
                    int atZ = z;

                    floor(world, x, front.getY(), z).ifPresent(y -> stand(atX, atZ, y));
                }
            }
        }
    }

    private static boolean isDry(ServerWorld world, int x, int y, int z) {
        return world.isChunkLoaded(x >> 4, z >> 4) && world.getBlockState(new BlockPos(x, y + 1, z)).getFluidState().isEmpty();
    }

    /** O piso com dois blocos livres em cima, perto da altura da frente. */
    private static OptionalInt floor(ServerWorld world, int x, int y, int z) {
        for (int at = y + SLOPE; at >= y - SLOPE; at--) {
            BlockPos floor = new BlockPos(x, at, z);

            if (world.getBlockState(floor).isSideSolidFullSquare(world, floor, Direction.UP) && DoorFronts.hasRoom(world, floor)) {
                return OptionalInt.of(at);
            }
        }

        return OptionalInt.empty();
    }

    /** Põe o piso {@code y} na coluna que o plano não mexe: a dele fica na altura que ele leu. */
    private void stand(int x, int z, int y) {
        if (inside(x, z) && !standing[x - minX][z - minZ]) {
            height[x - minX][z - minZ] = y;
            standing[x - minX][z - minZ] = true;
        }
    }

    private boolean inside(int x, int z) {
        return x >= minX && z >= minZ && x - minX < height.length && z - minZ < height[0].length;
    }
}
