package com.villagecolony.fabric.integration;

import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.world.OwnStairs;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * A altura da rua dentro de uma planta — separado de
 * {@link StructureBlueprintReader} em 2026-10-02 pelo teto de 500 linhas; o
 * texto veio sem mudança.
 */
final class StreetLayer {

    private StreetLayer() {
    }

    /**
     * A camada que fica na altura da rua — 2026-09-26.
     *
     * <p><b>A porta manda.</b> O pedido do autor é "o chão e a porta na altura
     * da rua": a camada da rua é aquela em que se pisa ao entrar, uma abaixo da
     * porta mais baixa. A primeira versão lia o encaixe (jigsaw) voltado para a
     * rua, e a bateria mostrou que ele não é régua: na
     * {@code plains_shepherds_house_1} e na {@code plains_big_house_1} ele está
     * no andar da porta, e no {@code plains_temple_4} a porta está na camada 0
     * — o piso do templo fica abaixo da planta, e o templo continua como
     * sempre foi.
     *
     * <p>Com o degrau da porta na planta, a rua é uma camada mais baixa, até logo abaixo dela: o degrau e o piso ficam acima do
     * chão, como no jogo (Regra 824). A planta com relva na altura do piso tem quintal, e ele fica rente à rua.
     *
     * <p>A casa que traz a própria escada é a exceção: a porta fica dois ou mais acima do encaixe, e a rua é o pé da escada
     * ({@link OwnStairs}, Regra 731). A de entrada rebaixada também: a porta fica abaixo do encaixe, e a rua é a do alto da
     * escada (Regra 758).
     *
     * <p>Planta sem porta — roça, curral, forja aberta — usa o encaixe de rua
     * ({@code west_up}; os de decoração apontam para cima, {@code up_north}). Ele fica um acima do chão, no andar de
     * quem entra, como a porta: a rua é a camada de baixo dele (Regra 539). Com o encaixe na camada 0, ela mesma.
     * Sem porta e sem encaixe, vale a {@link #sunkenBase camada 0 esparsa}.
     *
     * @return vazio quando não há camada da rua dentro da planta: sem porta,
     *     encaixe nem base enterrada (a BigHouseMOD, as plantas de teste), ou
     *     porta na camada 0
     */
    static OptionalInt of(StructureTemplate template, List<BlueprintBlock> blocks) {
        Optional<OwnStairs.Street> street = OwnStairs.of(template, new StructurePlacementData(), BlockPos.ORIGIN);

        if (street.filter(OwnStairs.Street::hasOwnStairs).isPresent()) {
            return OptionalInt.of(street.get().foot().getY());
        }

        OptionalInt door = blocks.stream()
                .filter(block -> block.block().path().endsWith("_door"))
                .mapToInt(block -> block.offset().y())
                .min();

        if (door.isPresent()) {
            int floor = door.getAsInt() - 1;

            if (floor < 0) {
                return OptionalInt.empty();
            }

            // Só a casa de vila tem encaixe de rua: o modelo do mod, como o armazém, segue com o piso no chão (Regra 115).
            boolean raised = street.isPresent() && !hasYard(blocks, floor)
                    && DoorFronts.hasDoorstep(template, street.get(), floor + 1);

            return OptionalInt.of(raised ? floor - 1 : floor);
        }

        OptionalInt connector = streetConnectorLayerOf(template);

        if (connector.isPresent()) {
            return OptionalInt.of(Math.max(0, connector.getAsInt() - 1));
        }

        // A camada 0 que é só solo é o chão de pisar, não piso enterrado: ela vai no nível
        // da rua, e o que sobe dela (a cerca do curral) fica acima — bug 0.3.52, o animal_pen
        // assentou com o chão de dentro um bloco abaixo da rua, virando uma cova. O sunkenBase
        // não o pegava: a camada de grama é densa (30 peças contra 21 da cerca).
        OptionalInt ground = soilBase(blocks);

        return ground.isPresent() ? ground : sunkenBase(blocks);
    }

    private static boolean hasYard(List<BlueprintBlock> blocks, int layer) {
        return blocks.stream().anyMatch(block -> block.offset().y() == layer && block.block().path().equals("grass_block"));
    }

    /** Terreno natural que é chão de pisar, não piso construído. */
    private static final java.util.Set<String> SOIL = java.util.Set.of(
            "grass_block", "dirt", "coarse_dirt", "rooted_dirt", "podzol", "mycelium",
            "sand", "red_sand", "gravel", "snow_block", "farmland", "dirt_path");

    /**
     * A camada 0 que é só solo natural (grama, terra): é o chão de pisar e fica no nível da
     * rua, com o que sobe dela acima — o curral (animal_pen), cujo piso é uma camada de grama.
     * Decisão do autor, 2026-10-13: nivelar pela camada útil toda estrutura com piso de solo.
     *
     * @return a camada 0, ou vazio quando ela tem peça construída (não é só solo)
     */
    static OptionalInt soilBase(List<BlueprintBlock> blocks) {
        List<BlueprintBlock> bottom = blocks.stream()
                .filter(block -> block.offset().y() == 0)
                .toList();

        if (bottom.isEmpty() || blocks.stream().noneMatch(block -> block.offset().y() >= 1)) {
            return OptionalInt.empty();
        }

        boolean allSoil = bottom.stream().allMatch(block -> SOIL.contains(block.block().path()));

        return allSoil ? OptionalInt.of(0) : OptionalInt.empty();
    }

    /**
     * A camada 0 que é subterrânea: menos peças que metade da camada 1.
     *
     * <p>O {@code barn_majest} tem 5 peças na camada 0 (funis e feno debaixo
     * do piso) e 85 na 1, onde as paredes começam. Posta um acima do chão, a
     * obra ficava suspensa com um vão de um bloco sob as paredes e os alçapões
     * na altura da cabeça, e os lenhadores encalhavam junto dela. Com a rua na
     * camada 0, a camada 0 vai no chão e as paredes saem do nível de andar.
     *
     * @return a camada 0, ou vazio quando ela é piso de verdade
     */
    static OptionalInt sunkenBase(List<BlueprintBlock> blocks) {
        long bottom = blocks.stream().filter(block -> block.offset().y() == 0).count();
        long above = blocks.stream().filter(block -> block.offset().y() == 1).count();

        return bottom * 2 < above ? OptionalInt.of(0) : OptionalInt.empty();
    }

    /** A camada do encaixe voltado para a rua, para a planta sem porta. */
    private static OptionalInt streetConnectorLayerOf(StructureTemplate template) {
        NbtCompound nbt = template.writeNbt(new NbtCompound());

        NbtList palette = nbt.getList(StructureTemplate.PALETTE_KEY, NbtElement.COMPOUND_TYPE);
        NbtList entries = nbt.getList(StructureTemplate.BLOCKS_KEY, NbtElement.COMPOUND_TYPE);

        OptionalInt lowest = OptionalInt.empty();

        for (int i = 0; i < entries.size(); i++) {
            NbtCompound entry = entries.getCompound(i);
            int index = entry.getInt(StructureTemplate.BLOCKS_STATE_KEY);

            if (index < 0 || index >= palette.size()) {
                continue;
            }

            NbtCompound state = palette.getCompound(index);

            ResourceId name = ResourceId.parse(state.getString(StructureBlueprintReader.BLOCK_NAME_KEY));
            String orientation = state.getCompound(StructureBlueprintReader.PROPERTIES_KEY).getString("orientation");

            if (!StructureBlueprintReader.isJigsaw(name) || !facesSideways(orientation)) {
                continue;
            }

            int layer = StructureBlueprintReader.offsetOf(entry).y();

            if (lowest.isEmpty() || layer < lowest.getAsInt()) {
                lowest = OptionalInt.of(layer);
            }
        }

        return lowest;
    }

    /** {@code west_up} sim, {@code up_north} não: a frente do encaixe aponta para o lado. */
    private static boolean facesSideways(String orientation) {
        return orientation.startsWith("north_") || orientation.startsWith("south_")
                || orientation.startsWith("east_") || orientation.startsWith("west_");
    }
}
