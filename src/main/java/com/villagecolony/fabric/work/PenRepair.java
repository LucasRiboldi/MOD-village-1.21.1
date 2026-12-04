package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.BlueprintPlacement;
import com.villagecolony.fabric.integration.ColonySupply;
import com.villagecolony.fabric.integration.EditLedger;
import com.villagecolony.fabric.integration.PlacedLogs;
import com.villagecolony.fabric.integration.SupplyGapLedger;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * O pastor conserta a cerca do curral pronto — Regra 416. Na ronda do dia (Regra 329), cada cerca e porteira da planta
 * de um curral da colônia que não está de pé volta ao lugar, se o lugar está livre ou só tem planta ou chão natural
 * ({@link WayClearing}). A peça sai dos baús da colônia; sem ela, surge e vai para o registro de faltas
 * ({@value #PEN_REPAIR}), porque curral aberto não guarda animal. Bloco do jogador continua onde está (Regra 3).
 */
final class PenRepair {

    /** O motivo no registro de faltas: a cerca surgiu para fechar o curral. */
    static final String PEN_REPAIR = "PEN_REPAIR";

    private PenRepair() {
    }

    /** Conserta os currais prontos desta colônia; diz quantas peças voltaram. */
    static int repairAll(ServerWorld world, Colony colony, UUID shepherd) {
        int repaired = 0;

        for (Building pen : VillageColonyMod.BUILDINGS.ofColony(colony.id())) {
            if (pen.finished() && PenPlans.isPen(pen.blueprint())) {
                repaired += repair(world, colony, pen, shepherd);
            }
        }

        if (repaired > 0) {
            ShepherdPens.clearAll(); // relê os currais: uma cerca mudou
        }

        return repaired;
    }

    /** Põe de volta cada cerca e porteira que falta neste curral. */
    static int repair(ServerWorld world, Colony colony, Building pen, UUID shepherd) {
        Optional<Blueprint> plan = BlueprintPlacement.blueprintOf(world, colony.id(), pen.blueprint(), pen.min());

        if (plan.isEmpty()) {
            return 0;
        }

        Map<BlueprintBlock, Block> walls = new LinkedHashMap<>();
        int standing = 0;

        for (BlueprintBlock piece : plan.get().blocks()) {
            Optional<Block> material = MinecraftTypeAdapter.toBlock(piece.block());

            if (material.isPresent() && WayClearing.isPenWall(plan.get(), material.get())) {
                walls.put(piece, material.get());
                standing += isHole(world, at(pen, piece)) ? 0 : 1;
            }
        }

        // A planta relida tem de casar com o curral de pé: com menos de três quartos da cerca no lugar, o giro ou o
        // curral mudaram, e a cerca iria para onde não é.
        if (walls.isEmpty() || standing * 4 < walls.size() * 3) {
            return 0;
        }

        int repaired = 0;

        for (Map.Entry<BlueprintBlock, Block> wall : walls.entrySet()) {
            BlockPos at = at(pen, wall.getKey());

            if (isHole(world, at) && isFreeForTheFence(world, at)) {
                place(world, colony, pen, shepherd, wall.getKey(), wall.getValue(), at);
                repaired++;
            }
        }

        return repaired;
    }

    private static BlockPos at(Building pen, BlueprintBlock piece) {
        return MinecraftTypeAdapter.toBlockPos(pen.min()).add(piece.offset().x(), piece.offset().y(), piece.offset().z());
    }

    /** O lugar da cerca sem cerca, muro nem porteira de pé. */
    static boolean isHole(ServerWorld world, BlockPos at) {
        if (!world.isChunkLoaded(at)) {
            return false;
        }

        BlockState there = world.getBlockState(at);

        return !there.isIn(BlockTags.FENCES) && !there.isIn(BlockTags.FENCE_GATES) && !there.isIn(BlockTags.WALLS);
    }

    /**
     * O lugar livre para a cerca: vazio, planta natural ou chão natural, sem conteúdo. A caixa é do próprio curral, então
     * a guarda da infraestrutura da colônia ({@link com.villagecolony.fabric.integration.BlockProtection#mayBuildOver})
     * não vale aqui; a folha do jogador continua.
     */
    static boolean isFreeForTheFence(ServerWorld world, BlockPos at) {
        BlockState there = world.getBlockState(at);

        return world.getBlockEntity(at) == null
                && (there.isReplaceable() || WayClearing.isNaturalGrowth(there) || WorldTerrain.isNaturalGround(there));
    }

    private static void place(ServerWorld world, Colony colony, Building pen, UUID shepherd, BlueprintBlock piece,
                              Block material, BlockPos at) {
        boolean fromChest = ColonySupply.take(world, colony.id(), MinecraftTypeAdapter.toColonyPos(at),
                material.asItem());
        BlockState state = BlockShaping.withPlanStates(piece, material.getDefaultState());

        world.setBlockState(at, state, Block.NOTIFY_ALL);
        EditLedger.mod(world, at.toImmutable(), state, "pastor"); // Regra 345
        PlacedLogs.note(at, state, "pen_repair:" + pen.blueprint());
        ActionJournal.action(shepherd, "PLACED", piece.block().path(), 1, at, "pen repair");

        if (!fromChest) {
            SupplyGapLedger.record(world, colony.id(), material.asItem(), 1, ProfessionType.SHEPHERD, PEN_REPAIR,
                    "the pen fence had a hole and no piece in the chests; it surged so the pen holds (Regra 416)");
        }

        VillageColonyMod.LOGGER.info("VC_PEN_REPAIR version=1 colony={} worker={} pen={} at={} piece={} source={} rule=416",
                colony.id().toString().substring(0, 8), shepherd.toString().substring(0, 8), pen.blueprint(),
                at.toShortString(), piece.block().path(), fromChest ? "chest" : "surged");
    }
}
