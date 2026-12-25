package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3i;
import net.minecraft.util.math.random.Random;

import java.util.Optional;
import java.util.UUID;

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

    /** A coluna da porta, na fileira 0 do molde composto (Regra 412). */
    private static final int HOUSE_DOOR_X = 10;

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

    /** A identificação da obra guarda o rumo fixo da escada também antes de a primeira peça ser colocada. */
    public static ResourceId orientedModel(ResourceId model, Direction descent) {
        return new ResourceId(model.namespace(), model.path() + "_" + descent.asString());
    }

    public static Optional<Direction> descentOf(ResourceId id) {
        if (!ColonyModels.isColonyModel(id)) {
            return Optional.empty();
        }

        for (Direction descent : Direction.Type.HORIZONTAL) {
            if (id.path().endsWith("/" + MODEL + "_" + descent.asString())) {
                return Optional.of(descent);
            }
        }
        return Optional.empty();
    }

    /** Se a posição é um degrau da mina que nasce no arco deste canteiro: a caixa da obra alcança o começo da escada. */
    static boolean isItsStair(Building building, BlockPos at) {
        if (descentOf(building.blueprint()).isEmpty()) {
            return false;
        }

        return VillageColonyMod.MINES.inColony(building.colonyId()).stream()
                .flatMap(mine -> mine.camp().stream())
                .filter(camp -> camp.buildingId().equals(building.id()))
                .anyMatch(camp -> MineMouths.stairCells(MinecraftTypeAdapter.toBlockPos(camp.mouth()),
                        MinecraftTypeAdapter.toDirection(camp.descent())).contains(at));
    }

    /** Se a posição está na caixa do arco e da casa de uma mina pronta. */
    public static boolean covers(BlockPos at) {
        return VillageColonyMod.BUILDINGS.at(MinecraftTypeAdapter.toColonyPos(at))
                .filter(building -> descentOf(building.blueprint()).isPresent()).isPresent();
    }

    static ResourceId templateOf(ResourceId model, Direction descent) {
        return new ResourceId(model.namespace(), model.path().substring(0, model.path().length()
                - descent.asString().length() - 1));
    }

    public static int turns(Direction descent) {
        return switch (descent) {
            case WEST -> 1;
            case NORTH -> 2;
            case EAST -> 3;
            default -> 0;
        };
    }

    public static BlockPos mouthAt(BlockPos corner, Direction descent) {
        return corner.subtract(corner(BlockPos.ORIGIN, descent));
    }

    /** Onde fica, no mundo, o canto {@code (0, 0, 0)} do molde nesta boca: o piso da casa é o chão do arco. */
    public static BlockPos corner(BlockPos mouth, Direction descent) {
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

        if (!fitsHouseApproach(world, mouth, descent)
                || LotClearance.overlapsVillageStructure(world, new ColonyPos(box.getMinX(), box.getMinY(), box.getMinZ()),
                new ColonyPos(box.getMaxX(), box.getMaxY(), box.getMaxZ()))) {
            return false;
        }

        for (int x = box.getMinX(); x <= box.getMaxX(); x++) {
            for (int z = box.getMinZ(); z <= box.getMaxZ(); z++) {
                if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                    return false;
                }

                BlockPos support = new BlockPos(x, floor, z);
                Optional<BlockPos> ground = LotGround.groundInColumn(world, x, z, floor, LotTerraform.MAX_CUT);
                if (ground.isEmpty() || !LotTerraform.columnLevels(world, x, z, ground.get().getY(), floor)
                        || (ground.get().getY() >= floor && !LotGround.isLotGround(world, support))
                        || BlockProtection.isColonyBuilt(support)) {
                    return false;
                }

                for (int y = Math.max(floor, ground.get().getY()) + 1; y <= box.getMaxY(); y++) {
                    BlockPos at = new BlockPos(x, y, z);
                    BlockState state = world.getBlockState(at);
                    if (!state.isAir() && (!state.getFluidState().isEmpty()
                            || !BlockProtection.mayBreak(world, at, state)
                            || !(LotGround.isLightDecor(state) || LotGrowth.isClearableOnSite(world, at, state)))) {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    /** A frente da porta admite o mesmo corte de solo natural do lote, até um bloco (Regra 412). */
    public static boolean fitsHouseApproach(ServerWorld world, BlockPos mouth, Direction descent) {
        BlockPos feet = houseApproach(mouth, descent);
        if (!world.isChunkLoaded(feet)) {
            return false;
        }

        BlockPos floor = feet.down();
        BlockState support = world.getBlockState(floor);
        if (!(support.isSideSolidFullSquare(world, floor, Direction.UP) || support.isOf(Blocks.DIRT_PATH))
                || !support.getFluidState().isEmpty() || !isOpen(world, feet.up())) {
            return false;
        }

        return isOpen(world, feet) || (LotGround.isBiomeGround(world, feet)
                && BlockProtection.mayBreak(world, feet, world.getBlockState(feet))
                && LotTerraform.cutAbove(world, floor, 1).orElse(0) == 1
                && LotGround.groundInColumn(world, feet.getX(), feet.getZ(), floor.getY(), LotTerraform.MAX_CUT)
                        .filter(feet::equals).isPresent());
    }

    private static BlockPos houseApproach(BlockPos mouth, Direction descent) {
        return MineGate.at(mouth, descent, HOUSE_DOOR_X, 0, MineGate.CENTER_Z).offset(descent.getOpposite());
    }

    private static boolean isOpen(ServerWorld world, BlockPos at) {
        BlockState state = world.getBlockState(at);
        return state.getFluidState().isEmpty() && state.getCollisionShape(world, at).isEmpty();
    }

    /** Aplaina o único degrau da frente da porta que a vistoria já aprovou (Regras 412 e 419). */
    public static void prepareHouseApproach(ServerWorld world, BlockPos mouth, Direction descent) {
        BlockPos feet = houseApproach(mouth, descent);
        if (!isOpen(world, feet) && fitsHouseApproach(world, mouth, descent)) {
            LotTerraform.levelFootprint(world, feet.getX(), feet.getZ(), 1, 1, feet.getY() - 1);
        }
    }

    /** O canteiro inteiro, incluindo uma camada sólida na altura do piso, embaixo do arco. */
    public static boolean fitsConstruction(ServerWorld world, Building lot) {
        ColonyPos floor = lot.min();
        ColonyPos top = lot.max();

        for (int x = floor.x(); x <= top.x(); x++) {
            for (int z = floor.z(); z <= top.z(); z++) {
                if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                    return false;
                }

                BlockPos support = new BlockPos(x, floor.y(), z);
                Optional<BlockPos> ground = LotGround.groundInColumn(world, x, z, floor.y(), LotTerraform.MAX_CUT);
                if (ground.isEmpty() || !LotTerraform.columnLevels(world, x, z, ground.get().getY(), floor.y())
                        || (ground.get().getY() >= floor.y() && !LotGround.isLotGround(world, support))
                        || BlockProtection.isColonyBuilt(support)
                        || !LotClearance.isClearAbove(world, x, z, Math.max(floor.y(), ground.get().getY()) + 1,
                                top.y() - Math.max(floor.y(), ground.get().getY()))) {
                    return false;
                }
            }
        }

        return !LotClearance.overlapsFoundationFootprint(floor, top)
                && !LotClearance.overlapsVillageStructure(world, floor, top);
    }

    /** A camada de apoio ocupa toda a fileira do arco, inclusive debaixo da passagem. */
    public static boolean hasArchFloor(ServerWorld world, BlockPos mouth, Direction descent) {
        for (int column = 0; column < ARCH_WIDTH; column++) {
            BlockPos floor = MineGate.at(mouth, descent, column, -1, MineGate.CENTER_Z);
            if (!world.isChunkLoaded(floor) || !LotGround.isLotGround(world, floor)) {
                return false;
            }
        }
        return true;
    }

    /** Aplaina o chão e põe a casa do molde ao lado do arco; a caixa dela, ou vazio quando o molde não pôs nada. */
    public static Optional<BlockBox> placeHouse(ServerWorld world, BlockPos mouth, Direction descent,
                                                StructureTemplate camp, UUID colonyId, Blueprint house) {
        if (!fits(world, mouth, descent, camp.getSize())) {
            return Optional.empty();
        }

        BlockBox box = houseBox(mouth, descent, camp.getSize());
        ColonyPos origin = new ColonyPos(box.getMinX(), box.getMinY(), box.getMinZ());

        LotClearance.clearLightDecor(world, origin,
                new ColonyPos(box.getBlockCountX(), box.getBlockCountY(), box.getBlockCountZ()));
        LotTerraform.levelFootprint(world, box.getMinX(), box.getMinZ(), box.getBlockCountX(), box.getBlockCountZ(),
                mouth.getY() - 1);
        SitePreparation.clear(world, ConstructionProject.plan(colonyId, house.rotated(turns(descent) + 2), origin));

        for (BlockPos at : BlockPos.iterate(box.getMinX(), box.getMinY() + 1, box.getMinZ(),
                box.getMaxX(), box.getMaxY(), box.getMaxZ())) {
            if (!world.getBlockState(at).isAir()) {
                return Optional.empty();
            }
        }

        prepareHouseApproach(world, mouth, descent);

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
