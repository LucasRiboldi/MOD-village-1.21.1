package com.villagecolony.fabric.world;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.JigsawBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureStart;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.function.Predicate;

/**
 * Onde a planta de uma casa encontra a rua — Regra 731, ADR-103. Toda casa de vila do jogo traz o encaixe
 * {@code building_entrance} ({@code JigsawBlock}), virado para a rua e um acima do chão. A casa cuja porta fica dois ou mais
 * acima dele traz a própria escada, e a de porta abaixo dele desce ao porão: nas duas o chão em volta é o do pé da escada, e
 * a porta não diz a altura da rua.
 */
public final class OwnStairs {

    private static final String ENTRANCE = "minecraft:building_entrance";

    /** Quanto a porta fica acima do encaixe na planta que traz a própria escada. */
    private static final int RAISED = 2;

    private static final List<Block> DOORS = Registries.BLOCK.stream().filter(DoorBlock.class::isInstance).toList();

    /** O pé da escada das casas de cada vila gerada, pela caixa da peça: a vila pronta não muda. */
    private static final Map<StructureStart, Map<BlockBox, BlockPos>> FEET = Collections.synchronizedMap(new WeakHashMap<>());

    static {
        ServerMemory.register(OwnStairs.class, FEET::clear);
    }

    /**
     * A rua na planta posta.
     *
     * @param connector a camada do encaixe, a partir da base da planta
     * @param foot o bloco de chão à frente do encaixe, na altura em que a casa pede a rua
     * @param raised se a casa sobe da rua até a porta por escada própria
     * @param sunken se a porta mais baixa fica abaixo da rua
     * @param doorstep se o encaixe vira degrau, escada ou laje, no piso logo abaixo da porta (Regra 824)
     */
    public record Street(int connector, BlockPos foot, boolean raised, boolean sunken, boolean doorstep) {

        /** Se a altura da rua vem do encaixe, e não da porta. */
        public boolean hasOwnStairs() {
            return raised || sunken;
        }
    }

    private OwnStairs() {
    }

    /** A rua desta planta, posta em {@code pos} com este giro; vazio sem encaixe de entrada. */
    public static Optional<Street> of(StructureTemplate template, StructurePlacementData placement, BlockPos pos) {
        StructureTemplate.StructureBlockInfo lowest = null;

        for (StructureTemplate.StructureBlockInfo info : template.getInfosForBlock(pos, placement, Blocks.JIGSAW)) {
            if (info.nbt() != null && info.nbt().getString("name").equals(ENTRANCE)
                    && JigsawBlock.getFacing(info.state()).getAxis() != Direction.Axis.Y
                    && (lowest == null || info.pos().getY() < lowest.pos().getY())) {
                lowest = info;
            }
        }

        if (lowest == null) {
            return Optional.empty();
        }

        int connector = lowest.pos().getY() - pos.getY();
        int door = doorsOf(template, placement, pos).stream().mapToInt(at -> at.getY() - pos.getY()).min().orElse(connector);
        BlockPos foot = lowest.pos().offset(JigsawBlock.getFacing(lowest.state()))
                .withY(pos.getY() + Math.max(0, connector - 1)).toImmutable();

        return Optional.of(new Street(connector, foot, door - connector >= RAISED, door < connector,
                door == connector + 1 && isStep(lowest.nbt().getString("final_state"))));
    }

    /** Se o bloco deste nome, com ou sem as propriedades dele, é degrau: escada ou laje. */
    public static boolean isStep(String name) {
        String id = name.split("\\[", 2)[0];

        return id.endsWith("_stairs") || id.endsWith("_slab");
    }

    /**
     * O pé da escada da construção com esta caixa — peça da vila gerada ou obra pronta da colônia; vazio quando ela não traz
     * escada própria.
     */
    public static Optional<BlockPos> footAt(ServerWorld world, BlockPos min, BlockPos max) {
        if (!world.isChunkLoaded(min.getX() >> 4, min.getZ() >> 4)) {
            return Optional.empty();
        }

        BlockBox box = BlockBox.create(min, max);

        for (StructureStart start : GeneratedVillages.villagesReaching(world, min.getX() >> 4, min.getZ() >> 4)) {
            BlockPos foot = FEET.computeIfAbsent(start, village -> feetOf(world, village)).get(box);

            if (foot != null) {
                return Optional.of(foot);
            }
        }

        ColonyPos corner = MinecraftTypeAdapter.toColonyPos(min);

        return VillageColonyMod.BUILDINGS.at(corner)
                .filter(building -> building.min().equals(corner)
                        && building.max().equals(MinecraftTypeAdapter.toColonyPos(max)))
                .flatMap(building -> footOf(world, building));
    }

    private static Map<BlockBox, BlockPos> feetOf(ServerWorld world, StructureStart start) {
        Map<BlockBox, BlockPos> feet = new HashMap<>();

        for (var child : start.getChildren()) {
            if (child instanceof PoolStructurePiece piece && GeneratedVillages.isStructure(piece.getPoolElement().toString())) {
                PieceTemplates.templateOf(piece.getPoolElement(), world.getStructureTemplateManager(), world.getRegistryManager())
                        .flatMap(template -> of(template, new StructurePlacementData().setRotation(piece.getRotation()),
                                piece.getPos()))
                        .filter(Street::hasOwnStairs)
                        .ifPresent(street -> feet.put(piece.getBoundingBox(), street.foot()));
            }
        }

        return feet;
    }

    private static Optional<BlockPos> footOf(ServerWorld world, Building building) {
        return placed(world, building, Street::hasOwnStairs).flatMap(plan -> of(plan.template(), plan.placement(), plan.pos()))
                .map(Street::foot);
    }

    /**
     * O vão que a planta da casa rebaixada desenha da rua para baixo — o quarto, o pátio e a escada da entrada (Regra 758). O
     * jogo não o cava ({@code legacy_single_pool_element} ignora o ar da planta). Vazio nas outras casas.
     */
    public static List<BlockPos> roomBelowTheStreet(ServerWorld world, Building building) {
        return placed(world, building, Street::sunken).map(plan -> {
            int street = of(plan.template(), plan.placement(), plan.pos()).orElseThrow().foot().getY();

            return plan.template().getInfosForBlock(plan.pos(), plan.placement(), Blocks.AIR).stream()
                    .map(StructureTemplate.StructureBlockInfo::pos).filter(at -> at.getY() <= street).toList();
        }).orElse(List.of());
    }

    /** A planta de uma obra, com o giro e o ponto em que ela está. */
    private record Placed(StructureTemplate template, StructurePlacementData placement, BlockPos pos) {
    }

    /** A obra da colônia não guarda o giro: vale o que põe uma porta da planta onde há porta no mundo. */
    private static Optional<Placed> placed(ServerWorld world, Building building, Predicate<Street> wanted) {
        Identifier id = Identifier.of(building.blueprint().namespace(), building.blueprint().path());
        StructureTemplate template = world.getStructureTemplateManager().getTemplate(id).orElse(null);

        if (template == null || of(template, new StructurePlacementData(), BlockPos.ORIGIN).filter(wanted).isEmpty()) {
            return Optional.empty();
        }

        for (BlockRotation rotation : BlockRotation.values()) {
            StructurePlacementData placement = new StructurePlacementData().setRotation(rotation);
            BlockBox box = template.calculateBoundingBox(placement, BlockPos.ORIGIN);
            BlockPos pos = new BlockPos(building.min().x() - box.getMinX(), building.min().y() - box.getMinY(),
                    building.min().z() - box.getMinZ());

            if (box.getBlockCountX() == building.max().x() - building.min().x() + 1
                    && box.getBlockCountZ() == building.max().z() - building.min().z() + 1
                    && doorsOf(template, placement, pos).stream()
                    .anyMatch(door -> world.isChunkLoaded(door) && world.getBlockState(door).getBlock() instanceof DoorBlock)) {
                return Optional.of(new Placed(template, placement, pos));
            }
        }

        return Optional.empty();
    }

    /** A metade de baixo de cada porta da planta posta. */
    private static List<BlockPos> doorsOf(StructureTemplate template, StructurePlacementData placement, BlockPos pos) {
        return DOORS.stream().flatMap(door -> template.getInfosForBlock(pos, placement, door).stream())
                .filter(info -> info.state().get(DoorBlock.HALF) == DoubleBlockHalf.LOWER)
                .map(StructureTemplate.StructureBlockInfo::pos).toList();
    }
}
