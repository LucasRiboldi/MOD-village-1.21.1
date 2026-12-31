package com.villagecolony.fabric.integration;

import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.fabric.world.OwnStairs;
import com.villagecolony.fabric.world.PieceTemplates;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.structure.StructureTemplateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.chunk.Chunk;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A entrada de cada porta da vila gerada — Regras 303 e 305 (autor, 2026-11-16 e 2026-11-17): na geração, antes de as
 * peças serem postas, as portas são lidas do molde de cada peça (na posição e no giro dela); a primeira coluna à frente de
 * cada porta sem bloco da estrutura fica no piso da porta, ou um abaixo dele depois do degrau do molde (escada ou laje
 * no piso, Regra 313) — o chão é cortado ou aterrado até ali, sem nada acima, com o solo do bioma no topo. É ali que fica
 * o nó de entrada do grafo; o caminho é o que o grafo calça.
 */
final class DoorFronts {

    private static final List<Block> DOORS = Registries.BLOCK.stream()
            .filter(block -> block.getDefaultState().isIn(BlockTags.WOODEN_DOORS)).toList();

    private DoorFronts() {
    }

    /** Até quantas colunas da porta para fora se procura a primeira sem bloco da estrutura. */
    static final int MAX_WALK = 16;

    /** Quantas alturas da peça, a partir de baixo, contam como térreo (Regra 335). */
    static final int GROUND_FLOOR = 3;

    /**
     * A coluna de entrada de cada porta desta peça, com o piso da porta (o bloco de baixo dela) — Regra 305: a primeira
     * coluna à frente da porta sem nenhum bloco da estrutura do piso para cima, mesmo dentro da caixa do molde. Dos dois
     * lados da porta vale o mais curto; no empate, o de fora (o {@code facing} da porta aponta para dentro). Com um degrau do
     * molde no piso da porta, no caminho até ela, a entrada fica um abaixo (Regras 313 e 824). Peça sem molde (enfeite de feature) não tem
     * porta.
     *
     * @return coluna empacotada ({@link ColonyRoads#column}) → altura da entrada
     */
    static Map<Long, Integer> of(PoolStructurePiece piece, StructureTemplateManager templates,
                                 DynamicRegistryManager registries) {
        Optional<StructureTemplate> template = PieceTemplates.templateOf(piece.getPoolElement(), templates, registries);

        if (template.isEmpty()) {
            return new HashMap<>();
        }

        StructurePlacementData placement = new StructurePlacementData().setRotation(piece.getRotation());

        return atTheStreet(byTheDoors(template.get(), placement, piece.getPos(), piece.getBoundingBox().getMinY()),
                OwnStairs.of(template.get(), placement, piece.getPos()));
    }

    /** Se a planta traz o degrau da porta mais baixa: a camada dele fica acima do chão (Regra 824). */
    static boolean hasDoorstep(StructureTemplate template, OwnStairs.Street street, int door) {
        return street.doorstep() || byTheDoors(template, new StructurePlacementData(), BlockPos.ORIGIN, 0).values().stream()
                .anyMatch(level -> level == door - 2);
    }

    /** A entrada de cada porta do molde posto em {@code pos}, pela porta e pelo degrau dela. */
    private static Map<Long, Integer> byTheDoors(StructureTemplate template, StructurePlacementData placement, BlockPos pos,
                                                 int base) {
        Map<Long, Integer> fronts = new HashMap<>();
        Map<BlockPos, String> names = new HashMap<>();
        Map<Long, Integer> highest = highestBlocks(template, placement, pos, names);

        for (Block door : DOORS) {
            for (StructureTemplate.StructureBlockInfo info : template.getInfosForBlock(pos, placement, door)) {
                BlockState state = info.state();

                // O grafo nunca busca porta do andar de cima: na geração, só a porta das 3 primeiras alturas da peça
                // (Regra 335).
                if (!state.contains(DoorBlock.HALF) || state.get(DoorBlock.HALF) != DoubleBlockHalf.LOWER
                        || info.pos().getY() - base > GROUND_FLOOR) {
                    continue;
                }

                int floor = info.pos().getY() - 1;
                Direction inward = state.get(DoorBlock.FACING);
                Optional<BlockPos> out = firstFree(info.pos(), inward.getOpposite(), highest, floor);
                Optional<BlockPos> in = firstFree(info.pos(), inward, highest, floor);
                boolean outside = out.isPresent() && (in.isEmpty()
                        || out.get().getManhattanDistance(info.pos()) <= in.get().getManhattanDistance(info.pos()));
                Optional<BlockPos> entry = outside ? out : in;
                Direction back = outside ? inward : inward.getOpposite();

                entry.ifPresent(at -> fronts.put(ColonyRoads.column(at.getX(), at.getZ()),
                        hasStep(names, at.withY(floor), back, info.pos()) ? floor - 1 : floor));
            }
        }

        return fronts;
    }

    /** Se há degrau no piso da porta entre ela e a entrada {@code from}: o vaso ou a samambaia depois dele não o esconde. */
    private static boolean hasStep(Map<BlockPos, String> names, BlockPos from, Direction back, BlockPos door) {
        for (BlockPos at = from.offset(back); at.getX() != door.getX() || at.getZ() != door.getZ(); at = at.offset(back)) {
            if (OwnStairs.isStep(names.getOrDefault(at, ""))) {
                return true;
            }
        }

        return false;
    }

    /**
     * As entradas na altura da rua da planta (Regra 731): a casa que traz a própria escada tem uma só, o pé dela; nas outras, a
     * entrada não passa do chão do encaixe, um abaixo dele — o beiral sobre a soleira não a sobe. Com o encaixe na camada 0
     * vale a porta, que dá o piso ou um abaixo dele (Regra 313); o encaixe que vira degrau dá um
     * abaixo quando nenhuma porta o alcança (Regra 824).
     */
    private static Map<Long, Integer> atTheStreet(Map<Long, Integer> fronts, Optional<OwnStairs.Street> street) {
        if (street.isEmpty()) {
            return fronts;
        }

        BlockPos foot = street.get().foot();

        if (street.get().hasOwnStairs()) {
            return Map.of(ColonyRoads.column(foot.getX(), foot.getZ()), foot.getY());
        }

        if (street.get().connector() > 0) {
            fronts.replaceAll((column, level) -> Math.min(level, foot.getY()));
        } else if (street.get().doorstep() && fronts.values().stream().noneMatch(level -> level < foot.getY())) {
            fronts.replaceAll((column, level) -> Math.min(level, foot.getY() - 1));
        }

        return fronts;
    }

    /** A primeira coluna, da porta para {@code side}, sem bloco da estrutura no piso ou acima. */
    private static Optional<BlockPos> firstFree(BlockPos door, Direction side, Map<Long, Integer> highest, int floor) {
        for (int step = 1; step <= MAX_WALK; step++) {
            BlockPos at = door.offset(side, step);
            Integer top = highest.get(ColonyRoads.column(at.getX(), at.getZ()));

            if (top == null || top < floor) {
                return Optional.of(at);
            }
        }

        return Optional.empty();
    }

    /**
     * Coluna a coluna, o bloco de estrutura mais alto do molde: ar e vazio não contam, e o encaixe ({@code jigsaw}) conta
     * pelo bloco que vira ({@code final_state}) — a escada da soleira das casas da planície é um encaixe. Em {@code names},
     * o nome de cada bloco de estrutura na posição dele.
     */
    private static Map<Long, Integer> highestBlocks(StructureTemplate template, StructurePlacementData placement, BlockPos pos,
                                                    Map<BlockPos, String> names) {
        Map<Long, Integer> highest = new HashMap<>();
        net.minecraft.nbt.NbtCompound nbt = template.writeNbt(new net.minecraft.nbt.NbtCompound());
        net.minecraft.nbt.NbtList palette = nbt.contains("palette") ? nbt.getList("palette", 10)
                : nbt.getList("palettes", 9).getList(0);
        net.minecraft.nbt.NbtList blocks = nbt.getList("blocks", 10);

        for (int i = 0; i < blocks.size(); i++) {
            net.minecraft.nbt.NbtCompound block = blocks.getCompound(i);
            String name = palette.getCompound(block.getInt("state")).getString("Name");

            if (name.equals("minecraft:jigsaw")) {
                String become = block.getCompound("nbt").getString("final_state");
                name = become.isEmpty() ? "minecraft:air" : become.split("\\[", 2)[0];
            }

            if (name.equals("minecraft:air") || name.equals("minecraft:structure_void") || name.equals("minecraft:jigsaw")) {
                continue;
            }

            net.minecraft.nbt.NbtList at = block.getList("pos", 3);
            BlockPos world = StructureTemplate.transform(placement, new BlockPos(at.getInt(0), at.getInt(1), at.getInt(2)))
                    .add(pos);

            highest.merge(ColonyRoads.column(world.getX(), world.getZ()), world.getY(), Math::max);
            names.put(world, name);
        }

        return highest;
    }

    /**
     * Leva a coluna da frente da porta à altura da entrada — corta o chão acima e aterra o vão abaixo — com o solo do
     * bioma no topo; sem bloco de caminho, que ficava acima do chão em volta (Regra 313).
     */
    static void shape(StructureWorldAccess world, Chunk chunk, int x, int z, int top, int level, VillageSoil soil) {
        VillageGround.column(world, chunk, x, z, top, level, true, soil);
    }
}
