package com.villagecolony.fabric.work;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.GradePlan;
import com.villagecolony.core.construction.model.GradeSmallPieces;
import com.villagecolony.fabric.integration.MineMouths;
import com.villagecolony.fabric.world.GeneratedVillages;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

/**
 * As peças pequenas da vila no plano de alturas — Regra 729, ADR-102: o enfeite da vila gerada (poste, chafariz, poço), o monte
 * de feno, melão ou abóbora, o canteiro das ruas (com fonte de água, até três blocos dela, Regra 733) e a boca da mina. A conta é
 * do {@link GradeSmallPieces}.
 */
final class SmallPieceGround {

    /** Até quantos blocos da origem dele o monte se espalha. */
    private static final int PILE = 3;

    /** Quanto a beira da folga da mina pode estar acima ou abaixo da boca para o chão de fora encostar nela. */
    private static final int RIM = 6;

    /** A coluna que não é da peça. */
    private static final int NONE = Integer.MIN_VALUE;

    private SmallPieceGround() {
    }

    /**
     * O alvo com o chão colado nas peças pequenas na altura delas.
     *
     * @param street a rua, que segue o perfil dela (Regra 443)
     * @param held o que o nivelamento não mexe
     * @param fronts a frente de cada porta
     * @param walked se dá para andar na coluna, também na que o plano não mexe
     */
    static int[][] flatten(ServerWorld world, Colony colony, List<GradeAnchors.Structure> structures, int minX, int minZ,
                           int[][] natural, int[][] target, GradePlan.Kind[][] kinds, boolean[][] street, boolean[][] held,
                           boolean[][] fronts, boolean[][] walked) {
        boolean[][] kept = new boolean[kinds.length][kinds[0].length];

        for (int x = 0; x < kinds.length; x++) {
            for (int z = 0; z < kinds[0].length; z++) {
                kept[x][z] = street[x][z] || held[x][z] || fronts[x][z];
            }
        }

        for (GradeAnchors.Structure structure : structures) {
            BlockBox box = structure.box();
            int ring = structure.largePen() ? GradeAnchors.LARGE_PEN_RING : GradeAnchors.RING;

            for (int x = Math.max(0, box.getMinX() - ring - minX); x <= Math.min(kinds.length - 1, box.getMaxX() + ring - minX); x++) {
                for (int z = Math.max(0, box.getMinZ() - ring - minZ); z <= Math.min(kinds[0].length - 1, box.getMaxZ() + ring - minZ); z++) {
                    kept[x][z] = true;
                }
            }
        }

        return GradeSmallPieces.flatten(target, kinds, kept, piecesOf(world, colony, minX, minZ, natural, target, kinds, walked));
    }

    private static List<GradeSmallPieces.Piece> piecesOf(ServerWorld world, Colony colony, int minX, int minZ, int[][] natural,
                                                          int[][] target, GradePlan.Kind[][] kinds, boolean[][] walked) {
        List<GradeSmallPieces.Piece> pieces = new ArrayList<>();
        int hubX = colony.center().x();
        int hubZ = colony.center().z();

        for (GeneratedVillages.Ground ornament : GeneratedVillages.ornamentGroundsAt(world, hubX, hubZ)) {
            // A praça desce a encosta com o chão dela: onde se anda, a altura é a da coluna (Regra 753).
            add(pieces, columns(ornament.box(), 0, minX, minZ, natural, (x, z) -> walked[x - minX][z - minZ]
                    && kinds[x - minX][z - minZ] != GradePlan.Kind.FREE ? natural[x - minX][z - minZ] : ornament.floor()));
        }

        for (BlockBox pile : GeneratedVillages.pilesAt(world, hubX, hubZ)) {
            add(pieces, columns(pile, PILE, minX, minZ, natural, (x, z) -> underThePile(world, new BlockPos(x, natural[x - minX][z - minZ], z))));
        }

        for (BlockBox street : GeneratedVillages.piecesAt(world, hubX, hubZ, "/streets/")) {
            List<int[]> farmland = columns(street, 0, minX, minZ, natural,
                    (x, z) -> bed(world, new BlockPos(x, natural[x - minX][z - minZ], z), Blocks.FARMLAND));
            List<int[]> water = columns(street, 0, minX, minZ, natural,
                    (x, z) -> bed(world, new BlockPos(x, natural[x - minX][z - minZ], z), Blocks.WATER));
            List<int[]> bed = new ArrayList<>(farmland);

            bed.addAll(water);
            bed.addAll(GradeSmallPieces.watered(farmland, water));
            add(pieces, bed);
        }

        for (BlockPos mouth : MineMouths.of(colony.id()).keySet()) {
            // A boca de mina desfeita não pede mais nada do chão.
            if (!MineMouths.isNear(colony.id(), mouth.getX(), mouth.getZ())) {
                continue;
            }

            // A folga da boca só muda no corte junto da casa (Regras 356 e 754): o chão de fora encosta na beira dela, na altura
            // que ela vai ter.
            add(pieces, columns(new BlockBox(mouth), GroundSmoothing.MINE_GUARD, minX, minZ, natural, (x, z) -> {
                int ground = kinds[x - minX][z - minZ] == GradePlan.Kind.OUT ? natural[x - minX][z - minZ] : target[x - minX][z - minZ];
                boolean rim = Math.max(Math.abs(x - mouth.getX()), Math.abs(z - mouth.getZ())) == GroundSmoothing.MINE_GUARD;

                return rim && Math.abs(ground - mouth.getY() + 1) <= RIM ? ground : NONE;
            }));
        }

        return pieces;
    }

    /** A altura do chão da peça na coluna, ou {@link #NONE} na que não é dela. */
    private interface Floor {
        int at(int x, int z);
    }

    private static void add(List<GradeSmallPieces.Piece> pieces, List<int[]> cells) {
        pieces.addAll(GradeSmallPieces.split(cells));
    }

    private static List<int[]> columns(BlockBox box, int grow, int minX, int minZ, int[][] natural, Floor floor) {
        List<int[]> cells = new ArrayList<>();

        for (int x = Math.max(minX, box.getMinX() - grow); x <= Math.min(minX + natural.length - 1, box.getMaxX() + grow); x++) {
            for (int z = Math.max(minZ, box.getMinZ() - grow); z <= Math.min(minZ + natural[0].length - 1, box.getMaxZ() + grow); z++) {
                int height = floor.at(x, z);

                if (height != NONE) {
                    cells.add(new int[] {x - minX, z - minZ, height});
                }
            }
        }

        return cells;
    }

    private static int bed(ServerWorld world, BlockPos top, Block block) {
        return world.isChunkLoaded(top.getX() >> 4, top.getZ() >> 4) && world.getBlockState(top).isOf(block) ? top.getY() : NONE;
    }

    private static int underThePile(ServerWorld world, BlockPos top) {
        if (!world.isChunkLoaded(top.getX() >> 4, top.getZ() >> 4)) {
            return NONE;
        }

        int y = top.getY();

        while (isPile(world.getBlockState(new BlockPos(top.getX(), y, top.getZ())))) {
            y--;
        }

        return y == top.getY() ? NONE : y;
    }

    private static boolean isPile(BlockState state) {
        return state.isOf(Blocks.HAY_BLOCK) || state.isOf(Blocks.MELON) || state.isOf(Blocks.PUMPKIN)
                || state.isOf(Blocks.JACK_O_LANTERN) || state.isOf(Blocks.PACKED_ICE) || state.isOf(Blocks.BLUE_ICE);
    }
}
