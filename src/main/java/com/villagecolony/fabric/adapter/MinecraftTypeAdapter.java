package com.villagecolony.fabric.adapter;

import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.type.Side;
import com.villagecolony.core.worker.model.ToolType;
import com.villagecolony.core.type.ColonyPos;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.Locale;
import java.util.Optional;

/**
 * Converte tipos do Minecraft para tipos do Core e vice-versa.
 *
 * <p>Esta é a fronteira. Nenhuma classe do Core conhece {@code BlockPos};
 * nenhuma conversão acontece fora daqui. Ver ADR-005 §4.
 *
 * <p>{@code Identifier <-> ResourceId} e
 * {@code BlockRotation <-> ColonyRotation} entram quando houver uso.
 */
public final class MinecraftTypeAdapter {

    private MinecraftTypeAdapter() {
    }

    public static ColonyPos toColonyPos(BlockPos pos) {
        return new ColonyPos(pos.getX(), pos.getY(), pos.getZ());
    }

    public static BlockPos toBlockPos(ColonyPos pos) {
        return new BlockPos(pos.x(), pos.y(), pos.z());
    }

    /**
     * O recurso correspondente a um item, se a colônia acompanha algum.
     *
     * <p>Vazio para a esmagadora maioria dos itens, e isso é normal: a
     * colônia conta três coisas, não o inventário inteiro. Ver
     * {@link ResourceType}.
     *
     * <p>Comparação por identidade porque {@code Items.OAK_LOG} é
     * singleton no registro — é a mesma instância para todo stack de
     * carvalho do servidor.
     */
    public static Optional<ResourceType> toResourceType(Item item) {
        if (item == Items.COBBLESTONE) {
            return Optional.of(ResourceType.COBBLESTONE);
        }

        // As matérias que a cadeia de produção de 2026-08-20 acrescentou.
        // Areia vermelha conta como areia: as duas fundem em vidro, e a
        // colônia não distingue o que a fornalha não distingue.
        if (item == Items.SANDSTONE) {
            return Optional.of(ResourceType.SANDSTONE);
        }

        if (item == Items.SAND || item == Items.RED_SAND) {
            return Optional.of(ResourceType.SAND);
        }

        if (item == Items.GRASS_BLOCK) {
            return Optional.of(ResourceType.GRASS_BLOCK);
        }

        if (item == Items.DIRT) {
            return Optional.of(ResourceType.DIRT);
        }

        if (item == Items.GLASS) {
            return Optional.of(ResourceType.GLASS);
        }

        // A parede da vila de deserto — 2026-08-22. Sai da fornalha, e
        // é o que a casa de deserto do catálogo pede aos sessenta.
        if (item == Items.STONE) {
            return Optional.of(ResourceType.STONE);
        }

        if (item == Items.SMOOTH_STONE) {
            return Optional.of(ResourceType.SMOOTH_STONE);
        }

        if (item == Items.SMOOTH_STONE_SLAB) {
            return Optional.of(ResourceType.SMOOTH_STONE_SLAB);
        }

        if (item == Items.STONE_BRICKS) {
            return Optional.of(ResourceType.STONE_BRICKS);
        }

        if (item == Items.SMOOTH_SANDSTONE) {
            return Optional.of(ResourceType.SMOOTH_SANDSTONE);
        }

        if (item == Items.WHITE_WOOL) {
            return Optional.of(ResourceType.WHITE_WOOL);
        }

        // A lavoura — 2026-08-27. Sem estas quatro linhas o fazendeiro
        // colhia, replantava, guardava no baú, e a colônia lia zero: o
        // estoque só conta o que este adaptador sabe nomear, e a meta de
        // comida nunca cairia. O trabalho acontecia e não valia nada.
        if (item == Items.WHEAT) {
            return Optional.of(ResourceType.WHEAT);
        }

        if (item == Items.CARROT) {
            return Optional.of(ResourceType.CARROT);
        }

        if (item == Items.POTATO) {
            return Optional.of(ResourceType.POTATO);
        }

        if (item == Items.BEETROOT) {
            return Optional.of(ResourceType.BEETROOT);
        }

        // O que a mina passou a dar em 2026-08-21. Carvão vegetal conta
        // como carvão pela mesma razão da areia vermelha: a receita da
        // tocha aceita os dois, e a colônia não distingue o que o jogo
        // não distingue.
        if (item == Items.COAL || item == Items.CHARCOAL) {
            return Optional.of(ResourceType.COAL);
        }

        if (item == Items.RAW_IRON) {
            return Optional.of(ResourceType.RAW_IRON);
        }

        if (item == Items.IRON_INGOT) {
            return Optional.of(ResourceType.IRON_INGOT);
        }

        // <b>E o resto pelo nome</b> — 2026-09-19. A cadeia acima é uma
        // linha por material, e foi ela que deixou o arenito cortado de
        // fora: {@code CUT_SANDSTONE} podia ser declarado no
        // {@code ResourceType} e continuar <b>invisível</b>, porque nada
        // o ligava ao item do jogo. Declaração sem mapeamento é pior que
        // ausência — parece conserto e não é.
        //
        // A convenção é a do próprio registro: {@code cut_sandstone} é
        // {@code CUT_SANDSTONE}. Um material novo cujo nome siga a
        // convenção passa a contar sozinho, que é o que a cadeia acima
        // pedia a cada vez.
        //
        // Por último de propósito: as linhas acima são as exceções em que
        // o nome NÃO decide — areia vermelha contando como areia, por
        // exemplo —, e elas têm de ganhar da convenção.
        return byName(item);
    }

    /**
     * O recurso de mesmo nome que este item, se existir.
     *
     * <p>Silencioso quando não há: a esmagadora maioria dos itens do jogo
     * não é recurso que a colônia acompanhe, e isso é o normal.
     */
    private static Optional<ResourceType> byName(Item item) {
        return Optional.ofNullable(RESOURCES_BY_PATH.get(Registries.ITEM.getId(item).getPath()));
    }

    /** Pelo nome do item, sem converter letra a cada pergunta: o mineiro pergunta por todo bloco que quebra (Regra 830). */
    private static final java.util.Map<String, ResourceType> RESOURCES_BY_PATH = java.util.Arrays.stream(ResourceType.values())
            .collect(java.util.stream.Collectors.toUnmodifiableMap(type -> type.name().toLowerCase(Locale.ROOT), type -> type));

    /**
     * O lado do horizonte do jogo, no vocabulário do Core.
     *
     * <p>Cima e baixo não são lado de casa e não chegam aqui: quem
     * pergunta é a escolha de lote, que só percorre
     * {@code Direction.Type.HORIZONTAL}.
     *
     * @throws IllegalArgumentException se vier UP ou DOWN, que seria
     *     defeito de quem chamou e não caso a tratar
     */
    public static Side toSide(Direction direction) {
        return switch (direction) {
            case NORTH -> Side.NORTH;
            case SOUTH -> Side.SOUTH;
            case EAST -> Side.EAST;
            case WEST -> Side.WEST;
            default -> throw new IllegalArgumentException("not a horizontal side: " + direction);
        };
    }

    /** O caminho de volta: o lado do Core na direção do jogo. */
    public static Direction toDirection(Side side) {
        return switch (side) {
            case NORTH -> Direction.NORTH;
            case SOUTH -> Direction.SOUTH;
            case EAST -> Direction.EAST;
            case WEST -> Direction.WEST;
        };
    }

    /**
     * O nome do jogo, como {@code Identifier}.
     *
     * <p>{@code Identifier.of} valida os caracteres e estoura se o nome
     * for impossível. Deixar estourar é o certo: um id malformado só
     * chega aqui vindo de código, e {@link ResourceId} de propósito não
     * valida o que o jogo aceita — quem sabe disso é o jogo.
     */
    public static Identifier toIdentifier(ResourceId id) {
        return Identifier.of(id.namespace(), id.path());
    }

    public static ResourceId toResourceId(Identifier id) {
        return new ResourceId(id.getNamespace(), id.getPath());
    }

    /**
     * O nome com que o jogo registra este bloco.
     *
     * <p>Todo bloco tem entrada no registro, inclusive os de outros
     * mods: é assim que o jogo o salva em disco.
     */
    public static ResourceId toResourceId(Block block) {
        return toResourceId(Registries.BLOCK.getId(block));
    }

    /** O nome com que este item está registrado, inclusive itens de outros mods. */
    public static ResourceId toResourceId(Item item) {
        return toResourceId(Registries.ITEM.getId(item));
    }

    /**
     * O bloco que este nome designa, se o jogo o conhece.
     *
     * <p>Vazio para nome que o registro não tem — um projeto lido de um
     * datapack que depois saiu, por exemplo. O registro devolve
     * {@code AIR} para desconhecido, e "ar" é uma resposta que quem
     * constrói não pode confundir com um bloco de verdade. Nome com caractere
     * que o jogo não aceita também volta vazio.
     */
    public static Optional<Block> toBlock(ResourceId id) {
        // Nome que o jogo não aceita (maiúscula, espaço) também é desconhecido:
        // ele pode vir do save, e lançar aqui derrubaria quem lê — AUD-02.
        Identifier identifier = Identifier.tryParse(id.namespace(), id.path());

        if (identifier == null || !Registries.BLOCK.containsId(identifier)) {
            return Optional.empty();
        }

        return Optional.of(Registries.BLOCK.get(identifier));
    }

    /**
     * O item deste recurso — 2026-08-22.
     *
     * <p>O inverso de {@link #toResourceType}, e ele existe porque o
     * fundidor passou a perguntar ao livro de receitas do jogo o que
     * entra na fornalha para sair o que a tarefa pede. A pergunta é sobre
     * um item, e a tarefa fala de {@link ResourceType}.
     *
     * <p><b>Um representante, e não o grupo.</b> Uma meta de madeira é
     * satisfeita por qualquer tronco, mas a fornalha recebe um item de
     * cada vez — e quem decide o que substitui o quê é
     * {@code ResourceSubstitution}, e não esta conversão.
     *
     * <p>Vazio quando este jogo não tem o bloco: datapack que o tirou,
     * versão que o renomeou.
     */
    public static Optional<Item> toItem(ResourceType resource) {
        // Quase sempre é o item de mesmo nome; a procura no registro inteiro fica para os outros (Regra 830).
        Item named = Registries.ITEM.get(net.minecraft.util.Identifier.ofVanilla(resource.name().toLowerCase(Locale.ROOT)));

        if (toResourceType(named).filter(resource::equals).isPresent()) {
            return Optional.of(named);
        }

        for (Item candidate : Registries.ITEM) {
            if (toResourceType(candidate).filter(resource::equals).isPresent()) {
                return Optional.of(candidate);
            }
        }

        return Optional.empty();
    }

    /**
     * O item correspondente à ferramenta de uma profissão.
     *
     * <p>Profession-System.md §"Ferramentas das Profissões" diz que o
     * trabalhador recebe a ferramenta inicial ao assumir a função.
     * {@link ToolType} existia e a profissão já a declarava desde a Fase
     * 4; o que faltava era esta conversão, e por isso nada chegava à mão
     * de ninguém.
     *
     * <p>{@link ToolType#NONE} devolve vazio, e não um item vazio: o
     * fabricante e o construtor trabalham de mãos livres por decisão do
     * MVP, e um {@code ItemStack.EMPTY} circulando obrigaria todo mundo a
     * checá-lo.
     *
     * <p>A evolução madeira → pedra → ferro não pertence ao MVP. Quando
     * pertencer, é este método que ganha o nível, não quem o chama.
     */
    public static Optional<Item> toItem(ToolType tool) {
        return switch (tool) {
            case NONE -> Optional.empty();
            case WOODEN_AXE -> Optional.of(Items.WOODEN_AXE);
            case WOODEN_PICKAXE -> Optional.of(Items.WOODEN_PICKAXE);
            case DIAMOND_PICKAXE -> Optional.of(Items.DIAMOND_PICKAXE);
            case SHEARS -> Optional.of(Items.SHEARS);
            case WOODEN_HOE -> Optional.of(Items.WOODEN_HOE);
            case IRON_AXE -> Optional.of(Items.IRON_AXE);
            case IRON_PICKAXE -> Optional.of(Items.IRON_PICKAXE);
            case IRON_HOE -> Optional.of(Items.IRON_HOE);
            case SILK_TOUCH_IRON_SHOVEL -> Optional.of(Items.IRON_SHOVEL);
        };
    }
}
