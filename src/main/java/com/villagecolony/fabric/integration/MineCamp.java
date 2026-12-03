package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3i;
import net.minecraft.util.math.random.Random;

import java.util.Optional;

/**
 * O arco da mina e a casa do mineiro num molde só — Regra 412 (ADR-068). O molde {@code mine_camp} de cada estilo
 * ({@code scripts/compose_mine_camp.py}) tem o arco nas colunas 0 a 7 e a casa nas seguintes, do lado oposto ao baú, com
 * o piso no nível do chão do arco e a porta na fileira dele. O arco continua erguido por {@link MineGate} (madeira da
 * vila, Regra 262; Regra 3); daqui sai a casa, do mesmo molde, recortada na caixa dela, com o chão de baixo aplainado
 * até o nível do arco.
 */
public final class MineCamp {

    /** As colunas do arco no molde; a casa começa na seguinte. */
    static final int ARCH_WIDTH = 8;

    /** O nome do molde ao lado de cada {@code miner_house}. */
    static final String MODEL = "mine_camp";

    private MineCamp() {
    }

    /** O molde do estilo da casa do mineiro: o mesmo caminho, com {@code mine_camp} no lugar de {@code miner_house}. */
    public static Optional<StructureTemplate> templateFor(ServerWorld world, ResourceId minerHouse) {
        String path = minerHouse.path();
        String camp = path.substring(0, path.lastIndexOf('/') + 1) + MODEL;

        return world.getStructureTemplateManager()
                .getTemplate(MinecraftTypeAdapter.toIdentifier(new ResourceId(minerHouse.namespace(), camp)));
    }

    /** Onde fica, no mundo, o canto {@code (0, 0, 0)} do molde nesta boca: o piso da casa é o chão do arco. */
    static BlockPos corner(BlockPos mouth, Direction descent) {
        return MineGate.at(mouth, descent, 0, -1, MineGate.CENTER_Z);
    }

    /**
     * A caixa da casa no mundo, para o molde deste tamanho. O arco é a peça mais alta do molde (um bloco acima do piso
     * da casa), e a casa vai do piso até um bloco abaixo do topo do molde; o {@code y} de {@link MineGate#at} conta a
     * partir do chão do arco, um acima do piso.
     */
    public static BlockBox houseBox(BlockPos mouth, Direction descent, Vec3i campSize) {
        BlockPos near = MineGate.at(mouth, descent, ARCH_WIDTH, -1, MineGate.CENTER_Z);
        BlockPos far = MineGate.at(mouth, descent, campSize.getX() - 1, campSize.getY() - 3,
                MineGate.CENTER_Z + campSize.getZ() - 1);

        return BlockBox.create(near, far);
    }

    /**
     * Se a casa cabe ao lado do arco nesta boca: cada coluna aplainável até o chão do arco (o corte e o aterro de
     * {@link LotTerraform#columnLevels}), e nada no volume dela que a Regra 3 proteja ou que seja peça da vila.
     */
    public static boolean fits(ServerWorld world, BlockPos mouth, Direction descent, Vec3i campSize) {
        BlockBox box = houseBox(mouth, descent, campSize);
        int floor = mouth.getY() - 1;

        if (LotClearance.overlapsVillageStructure(world, new ColonyPos(box.getMinX(), box.getMinY(), box.getMinZ()),
                new ColonyPos(box.getMaxX(), box.getMaxY(), box.getMaxZ()))) {
            return false;
        }

        for (int x = box.getMinX(); x <= box.getMaxX(); x++) {
            for (int z = box.getMinZ(); z <= box.getMaxZ(); z++) {
                if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                    return false;
                }

                Optional<BlockPos> ground = LotGround.groundInColumn(world, x, z, floor + 1, LotTerraform.MAX_CUT);

                if (ground.isEmpty() || !LotTerraform.columnLevels(world, x, z, ground.get().getY(), floor)) {
                    return false;
                }
            }
        }

        for (BlockPos at : BlockPos.iterate(box.getMinX(), floor + 1, box.getMinZ(), box.getMaxX(), box.getMaxY(),
                box.getMaxZ())) {
            BlockState state = world.getBlockState(at);
            boolean clearable = state.isReplaceable() || state.isIn(BlockTags.LOGS) || state.isIn(BlockTags.LEAVES)
                    || LotGround.isNaturalGround(state);

            if (!state.isAir() && (!clearable || !BlockProtection.mayBreak(world, at, state))) {
                return false;
            }
        }

        return true;
    }

    /** Aplaina o chão e põe a casa do molde ao lado do arco; a caixa dela, ou vazio quando o molde não pôs nada. */
    public static Optional<BlockBox> placeHouse(ServerWorld world, BlockPos mouth, Direction descent,
                                                StructureTemplate camp) {
        BlockBox box = houseBox(mouth, descent, camp.getSize());
        ColonyPos origin = new ColonyPos(box.getMinX(), box.getMinY(), box.getMinZ());

        LotClearance.clearLightDecor(world, origin,
                new ColonyPos(box.getBlockCountX(), box.getBlockCountY(), box.getBlockCountZ()));
        LotTerraform.levelFootprint(world, box.getMinX(), box.getMinZ(), box.getBlockCountX(), box.getBlockCountZ(),
                mouth.getY() - 1);

        BlockPos corner = corner(mouth, descent);
        StructurePlacementData placement = new StructurePlacementData()
                .setRotation(MineGate.rotationFor(descent))
                .setPosition(BlockPos.ORIGIN)
                .setBoundingBox(box)
                .setIgnoreEntities(true)
                .setInitializeMobs(false);

        if (!camp.place(world, corner, corner, placement, Random.create(world.getSeed() ^ corner.asLong()),
                Block.NOTIFY_ALL)) {
            return Optional.empty();
        }

        PlacedLogs.scan(world, box, "miner_home");
        DoorPaths.pave(world, box);
        VillageColonyMod.LOGGER.info("VC_MINE_CAMP mouth={} descent={} house={}..{} rule=412", mouth.toShortString(),
                descent, box.getMinX() + "," + box.getMinY() + "," + box.getMinZ(),
                box.getMaxX() + "," + box.getMaxY() + "," + box.getMaxZ());
        return Optional.of(box);
    }
}
