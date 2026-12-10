package com.villagecolony.core.type;

import java.util.Objects;

/**
 * Um recurso que a colônia sabe contar.
 *
 * <p>Recursos acompanhados pela colônia, conforme TASK-017. Não é a lista de tudo que existe no
 * Minecraft: é a lista do que a colônia acompanha. Um item fora dela
 * continua no baú, apenas não é contado.
 *
 * <p>Tipo próprio do Core: nenhuma classe daqui conhece {@code Item}. A
 * conversão a partir do item Vanilla mora em
 * {@code fabric.adapter.MinecraftTypeAdapter}. Ver ADR-005.
 *
 * <p>O modelo de Resource-System.md §"Modelo de Recurso" também prevê
 * {@code quantity} e {@code locations}. Eles não estão aqui de
 * propósito: isto é o tipo do recurso, que é fixo, e não o estoque, que
 * muda. A quantidade vive em {@code ResourceTally}.
 */
public enum ResourceType {

    OAK_LOG(ResourceCategory.NATURAL, ResourceGroup.WOOD, Production.HARVESTED),

    BIRCH_LOG(ResourceCategory.NATURAL, ResourceGroup.WOOD, Production.HARVESTED),

    SPRUCE_LOG(ResourceCategory.NATURAL, ResourceGroup.WOOD, Production.HARVESTED),

    JUNGLE_LOG(ResourceCategory.NATURAL, ResourceGroup.WOOD, Production.HARVESTED),

    ACACIA_LOG(ResourceCategory.NATURAL, ResourceGroup.WOOD, Production.HARVESTED),

    DARK_OAK_LOG(ResourceCategory.NATURAL, ResourceGroup.WOOD, Production.HARVESTED),

    CHERRY_LOG(ResourceCategory.NATURAL, ResourceGroup.WOOD, Production.HARVESTED),

    MANGROVE_LOG(ResourceCategory.NATURAL, ResourceGroup.WOOD, Production.HARVESTED),

    OAK_PLANKS(ResourceCategory.PROCESSED, ResourceGroup.PLANKS, Production.CRAFTED_WOOD),

    BIRCH_PLANKS(ResourceCategory.PROCESSED, ResourceGroup.PLANKS, Production.CRAFTED_WOOD),

    SPRUCE_PLANKS(ResourceCategory.PROCESSED, ResourceGroup.PLANKS, Production.CRAFTED_WOOD),

    JUNGLE_PLANKS(ResourceCategory.PROCESSED, ResourceGroup.PLANKS, Production.CRAFTED_WOOD),

    ACACIA_PLANKS(ResourceCategory.PROCESSED, ResourceGroup.PLANKS, Production.CRAFTED_WOOD),

    DARK_OAK_PLANKS(ResourceCategory.PROCESSED, ResourceGroup.PLANKS, Production.CRAFTED_WOOD),

    CHERRY_PLANKS(ResourceCategory.PROCESSED, ResourceGroup.PLANKS, Production.CRAFTED_WOOD),

    MANGROVE_PLANKS(ResourceCategory.PROCESSED, ResourceGroup.PLANKS, Production.CRAFTED_WOOD),

    COBBLESTONE(ResourceCategory.NATURAL, ResourceGroup.STONE, Production.MINED),

    /** A pedra da vila de deserto, e a parede dela — 2026-08-20. */
    SANDSTONE(ResourceCategory.NATURAL, ResourceGroup.STONE, Production.MINED),

    /** Calcita natural pedida diretamente por algumas estruturas. */
    CALCITE(ResourceCategory.NATURAL, ResourceGroup.NONE, Production.MINED),

    /** O que o fundidor recebe para dar vidro. */
    SAND(ResourceCategory.NATURAL, ResourceGroup.SAND, Production.SURFACE_GATHERED),

    /** Terra recolhida longe da zona habitada pelo fazendeiro. */
    DIRT(ResourceCategory.NATURAL, ResourceGroup.NONE, Production.SOIL_GATHERED),

    /** Terra com grama retirada fora da zona protegida da vila. */
    GRASS_BLOCK(ResourceCategory.NATURAL, ResourceGroup.NONE, Production.SURFACE_GATHERED),

    /** O que o fundidor devolve. A vidraça sai daqui. */
    GLASS(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.SMELTED),

    /** O que o pastor traz. A cama sai daqui. */
    WHITE_WOOL(ResourceCategory.NATURAL, ResourceGroup.WOOL, Production.SHEARED),

    /**
     * A lavoura — 2026-08-27.
     *
     * <p>Das sete profissões, o fazendeiro era a única sem trabalho: a
     * colônia lhe dava enxada, baú e placa com o nome, e nunca mais
     * falava com ele. Faltava a corrente inteira, e ela começa aqui —
     * sem um recurso de lavoura não há meta, sem meta não há tarefa, e
     * sem tarefa ele fica parado como o mineiro das 21:06.
     *
     * <p>As quatro do jogo que se plantam em terra arada e se replantam
     * com a própria colheita. Ver {@code FarmerWork}.
     */
    WHEAT(ResourceCategory.NATURAL, ResourceGroup.CROPS, Production.FARMED),

    CARROT(ResourceCategory.NATURAL, ResourceGroup.CROPS, Production.FARMED),

    POTATO(ResourceCategory.NATURAL, ResourceGroup.CROPS, Production.FARMED),

    BEETROOT(ResourceCategory.NATURAL, ResourceGroup.CROPS, Production.FARMED),

    /** O que o mineiro acha na galeria. A tocha sai daqui — 2026-08-21. */
    COAL(ResourceCategory.NATURAL, ResourceGroup.COAL, Production.MINED),

    /** O minério de ferro, como sai da pedra: cru, e ainda não serve. */
    RAW_IRON(ResourceCategory.NATURAL, ResourceGroup.IRON, Production.MINED),

    /** O que o fundidor devolve do ferro cru. O lampião sai daqui. */
    IRON_INGOT(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.SMELTED),

    /**
     * A parede da vila de deserto — 2026-08-22.
     *
     * <p>Sai da <b>fornalha</b>, e não da bancada: arenito liso é arenito
     * assado. Entrou porque a casa de deserto do catálogo é feita dele —
     * sessenta blocos — e a colônia só sabia cavar o arenito cru.
     */
    SMOOTH_SANDSTONE(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.SMELTED),

    /**
     * A pedra assada, e o degrau do meio da cadeia do pedreiro —
     * 2026-09-09.
     *
     * <p>Sai da <b>fornalha</b>, como o arenito liso: pedregulho assado é
     * pedra. Entrou com a divisão do fabricante, porque o tijolo que o
     * pedreiro lavra é feito dela e não do pedregulho cru — é a receita
     * do jogo, e o mod não inventa receita.
     *
     * <p><b>Grupo {@code NONE} de propósito</b>, como todo processado
     * daqui. Pô-la no grupo da pedra faria pedra contar como pedregulho
     * na meta do mineiro, e a conta da parede é da paleta do bioma, por
     * nome — ver {@code ResourceSubstitution} e a discordância de
     * 2026-08-22.
     */
    STONE(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.SMELTED),

    /** Pedra lisa, produzida pelo fundidor para receitas de alvenaria. */
    SMOOTH_STONE(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.SMELTED),

    /** Laje usada por plantas de vila; a receita final é do pedreiro. */
    SMOOTH_STONE_SLAB(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.CRAFTED_STONE),

    /**
     * O que o pedreiro lavra, e a razão de ele não nascer decorativo —
     * 2026-09-09.
     *
     * <p>Profissão sem material declarado nunca recebe pedido: o aldeão
     * ganharia placa, baú e ferramenta e nunca trabalharia, que foi o
     * estado do fazendeiro até 2026-08-27. {@code MASON} nasceu com esta
     * linha no mesmo commit, e é ela que
     * {@code ProfessionResponsibilityTest.everyProfessionAnswersForSomeMaterial}
     * encontra.
     *
     * <p>A cadeia inteira é do jogo: o mineiro traz <b>pedregulho</b>, o
     * fundidor o assa em <b>pedra</b>, e o pedreiro lavra quatro delas
     * em quatro <b>tijolos</b>. A casa de planície do catálogo os usa.
     */
    STONE_BRICKS(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.CRAFTED_STONE),

    /**
     * O arenito cortado, e os três que o deserto pede com ele —
     * 2026-09-19.
     *
     * <p><b>O que isto conserta, medido na sessão de 14:01.</b> A obra
     * parou em {@code waiting for minecraft:cut_sandstone} com <b>178
     * blocos</b> por pôr, e o log dizia
     * {@code no mason work: no task open for it — 1 able to}. O pedreiro
     * existia, tinha baú e estava apto; o que faltava era <b>tarefa</b>.
     *
     * <p><b>A causa é a frase que o {@link #STONE_BRICKS} já escreve:</b>
     * <i>profissão sem material declarado nunca recebe pedido</i>. Das
     * dez variantes de arenito que as casas do deserto pedem, só
     * <b>duas</b> eram {@code ResourceType} — {@link #SANDSTONE} e
     * {@link #SMOOTH_SANDSTONE}. As outras oito não tinham entrada, então
     * não havia meta, não havia tarefa, e o pedreiro ficava olhando.
     *
     * <p>Os nove {@code smooth_sandstone_stairs} que saíram naquela
     * sessão vieram do caminho oportunista do fabricante, e não de
     * demanda — é por isso que a produção era fina e irregular enquanto a
     * obra esperava.
     *
     * <p><b>Da bancada, e não da fornalha:</b> arenito cortado é arenito
     * lavrado em quatro, receita do próprio jogo. Mesma família de
     * {@link #STONE_BRICKS}, e por isso mesma produção — o pedreiro.
     */
    CUT_SANDSTONE(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.CRAFTED_STONE),

    /**
     * O cacto, e a cadeia inteira do vaso — 2026-09-19.
     *
     * <p><b>Decisão do autor</b>, depois de perguntar se algum aldeão
     * produzia cacto em vaso: <i>"economia completa do cacto"</i>. A
     * resposta era <b>não</b> nos três pontos — ninguém plantava, ninguém
     * colhia, ninguém fazia o vaso.
     *
     * <p><b>Colhido da superfície</b>, como a areia: o cacto cresce
     * sozinho no deserto, e o que a colônia faz é <b>cortar o topo e
     * deixar a base</b> — que é replantio por construção, do mesmo modo
     * que o fazendeiro replanta a lavoura (Regra 7).
     */
    CACTUS(ResourceCategory.NATURAL, ResourceGroup.NONE, Production.SURFACE_GATHERED),

    /**
     * A argila do fundo do lago, primeira pedra da cadeia do vaso.
     *
     * <p>O vaso é <b>três tijolos</b>, e tijolo é bola de argila
     * <b>assada</b> — receita do jogo, e o mod não inventa receita. Sem
     * esta linha a cadeia começaria no meio.
     */
    CLAY_BALL(ResourceCategory.NATURAL, ResourceGroup.NONE, Production.SURFACE_GATHERED),

    /** O bloco de argila que o fundidor assa em terracota. */
    CLAY(ResourceCategory.NATURAL, ResourceGroup.NONE, Production.SURFACE_GATHERED),

    /**
     * Plantas que as casas da vila pedem (flor, grama, samambaia, bambu, cana): o
     * fazendeiro as colhe em volta da vila e replanta — regra do autor, 2026-10-11
     * ({@code PlantPatch}). Antes eram itens "do mundo", sem dono.
     */
    POPPY(ResourceCategory.NATURAL, ResourceGroup.NONE, Production.SOIL_GATHERED),
    DANDELION(ResourceCategory.NATURAL, ResourceGroup.NONE, Production.SOIL_GATHERED),
    CORNFLOWER(ResourceCategory.NATURAL, ResourceGroup.NONE, Production.SOIL_GATHERED),
    RED_TULIP(ResourceCategory.NATURAL, ResourceGroup.NONE, Production.SOIL_GATHERED),
    OXEYE_DAISY(ResourceCategory.NATURAL, ResourceGroup.NONE, Production.SOIL_GATHERED),
    SHORT_GRASS(ResourceCategory.NATURAL, ResourceGroup.NONE, Production.SOIL_GATHERED),
    FERN(ResourceCategory.NATURAL, ResourceGroup.NONE, Production.SOIL_GATHERED),
    BAMBOO(ResourceCategory.NATURAL, ResourceGroup.NONE, Production.SOIL_GATHERED),
    SUGAR_CANE(ResourceCategory.NATURAL, ResourceGroup.NONE, Production.SOIL_GATHERED),

    /** Gelo e neve: o fundidor os recolhe como a areia — regra do autor, 2026-10-11. */
    ICE(ResourceCategory.NATURAL, ResourceGroup.NONE, Production.SURFACE_GATHERED),
    SNOWBALL(ResourceCategory.NATURAL, ResourceGroup.NONE, Production.SURFACE_GATHERED),

    /** Terracota neutra, feita pelo fundidor a partir de bloco de argila. */
    TERRACOTTA(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.SMELTED),

    /**
     * Terracota vermelha, tingida pelo pedreiro a partir da terracota neutra.
     *
     * <p>O corante da receita e componente automatico: a colônia o deposita
     * fisicamente no baú de trabalho, sem abrir uma tarefa de coleta ou craft.
     */
    RED_TERRACOTTA(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.CRAFTED_STONE),

    /** O tijolo, que sai da fornalha como o arenito liso. */
    BRICK(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.SMELTED),

    /**
     * O vaso, que o fabricante lavra de três tijolos.
     *
     * <p>É a peça que faltava: a casa do deserto pede
     * {@code potted_cactus}, e esse bloco <b>não tem item</b> — ele nasce
     * de vaso mais cacto, no lugar. Ver {@code PottedPlant}.
     */
    FLOWER_POT(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.CRAFTED_STONE),

    /** A escada de arenito liso, que a casa de deserto usa no telhado. */
    SMOOTH_SANDSTONE_STAIRS(
            ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.CRAFTED_STONE),

    /** A laje de arenito liso, do mesmo telhado. */
    SMOOTH_SANDSTONE_SLAB(
            ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.CRAFTED_STONE),

    /** A escada de arenito cru, da moldura das portas. */
    SANDSTONE_STAIRS(
            ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.CRAFTED_STONE),

    /** A laje de pedregulho, que o pedreiro mantém em estoque — ADR-036 item 8. */
    COBBLESTONE_SLAB(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.CRAFTED_STONE),

    /** A laje de arenito cru. */
    SANDSTONE_SLAB(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.CRAFTED_STONE),

    /** O muro de arenito, das cercas da vila de deserto. */
    SANDSTONE_WALL(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.CRAFTED_STONE),

    /** O arenito cinzelado, da decoração das paredes. */
    CHISELED_SANDSTONE(
            ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.CRAFTED_STONE),

    /** As peças de madeira que o carpinteiro adianta — ADR-039 D1. */
    OAK_STAIRS(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.CRAFTED_WOOD),

    OAK_SLAB(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.CRAFTED_WOOD),

    OAK_FENCE(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.CRAFTED_WOOD),

    /** As mesmas peças nas madeiras das vilas de taiga e de savana — ADR-039 item 4. */
    SPRUCE_STAIRS(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.CRAFTED_WOOD),

    SPRUCE_SLAB(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.CRAFTED_WOOD),

    SPRUCE_FENCE(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.CRAFTED_WOOD),

    ACACIA_STAIRS(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.CRAFTED_WOOD),

    ACACIA_SLAB(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.CRAFTED_WOOD),

    ACACIA_FENCE(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.CRAFTED_WOOD),

    /**
     * A viga descascada, e a razão de ela existir — 2026-09-10.
     *
     * <p><b>Ela não era recurso, e é isso que travava a casa.</b> A
     * sessão de 03:49 mediu: a colônia tinha <b>477 toras e 1.911
     * tábuas</b> no baú, a obra parada em doze blocos esperando
     * {@code stripped_oak_log}, e <b>zero descascadas em quatro horas e
     * vinte</b>.
     *
     * <p>A causa não era o descascar: era o <b>veículo</b>. Tarefa de
     * carpintaria só nascia da meta de <b>tábua</b>, e com 1.911 delas a
     * meta estava satisfeita para sempre — o carpinteiro passou a sessão
     * em {@code no carpenter work: no task open for it}, o motivo de
     * ociosidade mais frequente do log. E como a viga não era recurso
     * declarado, a colônia <b>nem sabia que lhe faltava</b>: ela nunca
     * apareceu na linha de estoque.
     *
     * <p>Declarada, a peneira de {@code WorkMaterials} a colhe da
     * demanda da obra, o {@code ColonyCycle.typeFor} a manda ao
     * carpinteiro pela produção, e o veículo existe. Mesmo caminho do
     * tijolo do pedreiro, e sem mecanismo novo.
     *
     * <p><b>Grupo {@link ResourceGroup#STRIPPED}</b>, e ele não é
     * decoração: sem uma família a viga deixaria de se substituir entre
     * espécies, e o carpinteiro pararia de descascar cerejeira para uma
     * planta que pede carvalho — o defeito de 2026-09-05, com 295 toras
     * no baú. A primeira versão desta linha dizia {@code NONE} e a
     * bateria a derrubou.
     */
    STRIPPED_OAK_LOG(ResourceCategory.PROCESSED, ResourceGroup.STRIPPED, Production.CRAFTED_WOOD),

    STRIPPED_BIRCH_LOG(ResourceCategory.PROCESSED, ResourceGroup.STRIPPED, Production.CRAFTED_WOOD),

    STRIPPED_SPRUCE_LOG(ResourceCategory.PROCESSED, ResourceGroup.STRIPPED, Production.CRAFTED_WOOD),

    STRIPPED_JUNGLE_LOG(ResourceCategory.PROCESSED, ResourceGroup.STRIPPED, Production.CRAFTED_WOOD),

    STRIPPED_ACACIA_LOG(ResourceCategory.PROCESSED, ResourceGroup.STRIPPED, Production.CRAFTED_WOOD),

    STRIPPED_DARK_OAK_LOG(ResourceCategory.PROCESSED, ResourceGroup.STRIPPED, Production.CRAFTED_WOOD),

    STRIPPED_CHERRY_LOG(ResourceCategory.PROCESSED, ResourceGroup.STRIPPED, Production.CRAFTED_WOOD),

    STRIPPED_MANGROVE_LOG(ResourceCategory.PROCESSED, ResourceGroup.STRIPPED, Production.CRAFTED_WOOD),

    /**
     * As peças de ofício que a obra pede e que surgiam sem origem (Regra 462): a tocha, o defumador, a mesa de
     * ferraria, a bancada e o baú saem da bancada do carpinteiro.
     */
    TORCH(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.CRAFTED_WOOD),

    SMOKER(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.CRAFTED_WOOD),

    SMITHING_TABLE(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.CRAFTED_WOOD),

    CRAFTING_TABLE(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.CRAFTED_WOOD),

    CHEST(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.CRAFTED_WOOD),

    /** O cortador de pedra, o alto-forno e a fornalha saem da bancada do fundidor (Regra 462). */
    STONECUTTER(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.CRAFTED_METAL),

    BLAST_FURNACE(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.CRAFTED_METAL),

    FURNACE(ResourceCategory.PROCESSED, ResourceGroup.NONE, Production.CRAFTED_METAL);

    private final ResourceCategory category;
    private final ResourceGroup group;
    private final Production production;

    ResourceType(ResourceCategory category, ResourceGroup group, Production production) {
        this.category = Objects.requireNonNull(category);
        this.group = Objects.requireNonNull(group);
        this.production = Objects.requireNonNull(production);
    }

    public ResourceCategory category() {
        return category;
    }

    /**
     * O grupo que soma com este recurso para efeito de meta.
     *
     * <p>Oito madeiras, uma meta. Ver {@link ResourceGroup}.
     */
    public ResourceGroup group() {
        return group;
    }

    /**
     * De onde este recurso vem, e por isso quem o produz.
     *
     * <p>Declarado, e não deduzido: era uma exceção nominal em
     * {@code ColonyCycle.typeFor} até 2026-08-22, e a ADR-009 pede o
     * contrário. Ver {@link Production}.
     */
    public Production production() {
        return production;
    }
}
