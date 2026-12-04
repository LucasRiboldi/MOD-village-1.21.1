package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.type.ColonyPos;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3i;

import java.util.Optional;

/**
 * As perguntas de segurança do lote da casa grande, com o motivo da recusa para o diário dos lotes (Regras 407 e 414).
 * Lote plano: nada construído nem peça da vila ou obra no volume, apoio no chão do bioma, nada da vila original e, acima
 * do piso, só ar ou vegetação natural (G1). Lote a aplainar: a mesma régua para o chão depois de aplainado — o que se
 * corta é só chão do bioma, o que se aterra é ar ou vegetação ({@link LotGrowth}).
 */
final class BigHouseLotCheck {

    /** Por que o lote não serve: o motivo, a coluna que decidiu e o detalhe. */
    record Refusal(LotRefusals.Reason reason, BlockPos at, String detail) {
    }

    private BigHouseLotCheck() {
    }

    /** O lote de chão plano, com o piso em {@code y}; vazio quando serve. */
    static Optional<Refusal> onFlat(ServerWorld world, Colony colony, int x, int y, int z, Vec3i size) {
        int clearThrough = clearThrough(size);
        Optional<Refusal> occupied = occupied(world, colony, x, y, z,
                x + size.getX() - 1, y + clearThrough, z + size.getZ() - 1);

        if (occupied.isPresent()) {
            return occupied;
        }

        // MOTION_BLOCKING_NO_LEAVES devolve o primeiro espaço acima da superfície. Sem conferir o bloco de apoio, esse
        // espaço pode ser o telhado de uma construção existente.
        for (int dx = 0; dx < size.getX(); dx++) {
            for (int dz = 0; dz < size.getZ(); dz++) {
                BlockPos support = new BlockPos(x + dx, y - 1, z + dz);

                if (!LotGround.isBiomeGround(world, support)) {
                    return refused(world, LotRefusals.Reason.NOT_NATURAL_GROUND, support, "support");
                }
            }
        }

        for (int dx = 0; dx < size.getX(); dx++) {
            for (int dy = 0; dy <= clearThrough; dy++) {
                for (int dz = 0; dz < size.getZ(); dz++) {
                    BlockPos pos = new BlockPos(x + dx, y + dy, z + dz);

                    if (BlockProtection.isVillageOriginal(world, pos)) {
                        return refused(world, LotRefusals.Reason.PROTECTED, pos, "village original");
                    }

                    // Acima do piso, só ar ou vegetação natural (G1): cama, baú, tábua e tronco descascado ou de cabana
                    // continuam recusando.
                    if (dy > 0 && !LotGrowth.isClearable(world, pos, world.getBlockState(pos))) {
                        return refused(world, LotRefusals.Reason.OCCUPIED, pos, "not clearable");
                    }
                }
            }
        }

        return Optional.empty();
    }

    /** O lote de chão irregular depois de aplainado até o piso {@code y}; vazio quando serve. */
    static Optional<Refusal> afterLevelling(ServerWorld world, Colony colony, int x, int y, int z, Vec3i size) {
        int clearThrough = clearThrough(size);
        Optional<Refusal> occupied = occupied(world, colony, x, y - FoundationLotSearch.MAX_SPREAD, z,
                x + size.getX() - 1, y + clearThrough, z + size.getZ() - 1);

        if (occupied.isPresent()) {
            return occupied;
        }

        for (int dx = 0; dx < size.getX(); dx++) {
            for (int dz = 0; dz < size.getZ(); dz++) {
                Optional<Refusal> column = column(world, x + dx, y, z + dz, clearThrough);

                if (column.isPresent()) {
                    return column;
                }
            }
        }

        return Optional.empty();
    }

    /** Uma coluna do lote a aplainar: apoio no chão do bioma, corte só de chão, aterro só sobre ar ou vegetação. */
    static Optional<Refusal> column(ServerWorld world, int x, int y, int z, int clearThrough) {
        int top = LotGrowth.groundTop(world, x, z);
        BlockPos support = new BlockPos(x, Math.min(top, y) - 1, z);

        if (!LotGround.isBiomeGround(world, support)) {
            return refused(world, LotRefusals.Reason.NOT_NATURAL_GROUND, support, "support");
        }

        for (int at = Math.min(top, y); at <= y + clearThrough; at++) {
            BlockPos pos = new BlockPos(x, at, z);
            BlockState state = world.getBlockState(pos);

            if (BlockProtection.isVillageOriginal(world, pos)) {
                return refused(world, LotRefusals.Reason.PROTECTED, pos, "village original");
            }

            if (at < top && !LotGround.isBiomeGround(world, pos)) {
                return refused(world, LotRefusals.Reason.NOT_NATURAL_GROUND, pos, "cut");
            }

            if (at >= top && !LotGrowth.isClearable(world, pos, state)) {
                return refused(world, LotRefusals.Reason.OCCUPIED, pos, "not clearable");
            }
        }

        return Optional.empty();
    }

    /** A folga acima do piso que a casa precisa livre. */
    static int clearThrough(Vec3i size) {
        return Math.max(size.getY() - 1, BuildSiteScanner.VERTICAL_CLEARANCE);
    }

    private static Optional<Refusal> occupied(ServerWorld world, Colony colony, int minX, int minY, int minZ,
                                              int maxX, int maxY, int maxZ) {
        ColonyPos min = new ColonyPos(minX, minY, minZ);
        ColonyPos max = new ColonyPos(maxX, maxY, maxZ);
        BlockPos corner = new BlockPos(minX, minY, minZ);

        if (VillageColonyMod.BUILDINGS.anythingBuiltInside(min, max)) {
            return Optional.of(new Refusal(LotRefusals.Reason.OCCUPIED, corner, "colony building"));
        }

        if (LotClearance.overlapsVillageStructure(world, min, max)) {
            return Optional.of(new Refusal(LotRefusals.Reason.OCCUPIED, corner, "village piece"));
        }

        if (LotClearance.overlapsConstructionSite(world, colony.id(), min, max, null)) {
            return Optional.of(new Refusal(LotRefusals.Reason.OCCUPIED, corner, "construction site"));
        }

        return Optional.empty();
    }

    private static Optional<Refusal> refused(ServerWorld world, LotRefusals.Reason reason, BlockPos at, String what) {
        return Optional.of(new Refusal(reason, at,
                what + " " + Registries.BLOCK.getId(world.getBlockState(at).getBlock()).getPath()));
    }
}
