package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.type.ColonyPos;
import net.minecraft.item.Item;
import net.minecraft.server.world.ServerWorld;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Uma peça de material, tirada ou feita — a Regra 10.
 *
 * <p>Mora aqui, e não em {@code BuilderWork}, porque duas coisas
 * precisam dela: a obra em curso e a mobília que entra na casa já
 * terminada, da Regra 21. As duas fazem a mesma pergunta — "tem isto no
 * baú? e se não tiver, dá para fazer?" — e uma resposta diferente entre
 * elas seria uma casa que a obra diz não poder mobiliar e a mobília diz
 * que sim.
 */
public final class ColonySupply {

    /**
     * Quantos passos de receita a colônia desce atrás do que falta.
     *
     * <p><b>Por que ela não era zero, e por que não é infinita.</b> Até
     * 2026-08-21 a colônia só montava o que pudesse montar com
     * <b>todos</b> os ingredientes já no baú, e isso deixava duas peças
     * da casa presas por um degrau:
     *
     * <pre>
     * tocha     carvão e graveto. O carvão a mina passou a dar; o
     *           graveto cai das folhas por sorteio, e ninguém o fazia
     *           de tábua — a colônia tinha 154 tábuas e nenhuma tocha
     *
     * lampião   pepita e tocha. A pepita sai do lingote, que o fundidor
     *           faz do ferro cru; e a tocha é a de cima. São dois
     *           degraus, e é ele que fixa este número em dois
     * </pre>
     *
     * <p>Não é o {@code ItemRequest} do backlog, e não pretende ser: ali
     * o trabalhador <b>pede</b> o que lhe falta e a colônia decide quem
     * atende. Aqui é só a bancada indo um pouco mais fundo, e o teto
     * existe porque cada degrau custa uma varredura do livro de receitas
     * inteiro.
     */
    private static final int RECIPE_DEPTH = 2;

    private ColonySupply() {
    }

    /**
     * Tira uma peça deste item dos baús da colônia, fabricando se
     * preciso.
     *
     * <p>Os baús são percorridos do mais próximo de {@code near} para o
     * mais longe, e a retirada acumula entre eles — a decisão de
     * 2026-08-15.
     *
     * @param near de onde se mede a distância: a obra, ou a casa
     * @return true quando a peça está em mãos
     */
    public static boolean take(ServerWorld world, UUID colonyId, ColonyPos near, Item item) {
        List<ColonyPos> chests = ColonyChests.nearestFirst(world, colonyId, near);

        if (ColonyChests.withdraw(world, chests, item, 1) > 0) {
            return true;
        }

        if (!CoalReserve.making(colonyId, item, () -> craft(world, chests, item))) {
            return false;
        }

        return ColonyChests.withdraw(world, chests, item, 1) > 0;
    }

    /**
     * Deixa uma peça deste item disponível em algum baú da colônia.
     *
     * <p>É a irmã produtora de {@link #take}: quem chama {@code take}
     * quer consumir a peça agora. Quem chama este método quer que outra
     * profissão a encontre depois, como a carpintaria que faz a
     * composteira da obra para o construtor assentar.
     */
    public static boolean stock(ServerWorld world, UUID colonyId, ColonyPos near, Item item) {
        List<ColonyPos> chests = ColonyChests.nearestFirst(world, colonyId, near);

        return ColonyChests.countIn(world, chests, item) > 0
                || CoalReserve.making(colonyId, item, () -> craft(world, chests, item));
    }

    /**
     * Aproxima o estoque de uma quantidade pedida, fabricando no máximo
     * uma receita nesta passagem.
     *
     * <p>Uma obra pode pedir várias peças iguais. {@link #stock} responde
     * apenas se já existe uma, então a carpintaria alternava entre fabricar
     * um lote e esperar o construtor consumir esse lote. Aqui a quantidade
     * da planta é o alvo, mas o ritmo continua sendo uma ação por ciclo.
     */
    public static boolean stockToward(
            ServerWorld world, UUID colonyId, ColonyPos near, Item item, int target) {

        List<ColonyPos> chests = ColonyChests.nearestFirst(world, colonyId, near);

        return ColonyChests.countIn(world, chests, item) >= target
                || CoalReserve.making(colonyId, item, () -> craft(world, chests, item));
    }

    /**
     * O mesmo, com o produto indo para {@code output} — ADR-038 P3c: carpinteiro
     * e pedreiro usam material de todos os baús da vila e guardam o que fazem no
     * baú da profissão. Cheio, o produto vai ao baú da vila com lugar.
     */
    public static boolean stockToward(
            ServerWorld world, UUID colonyId, ColonyPos near, Item item, int target, ColonyPos output) {

        return stockResult(world, colonyId, near, item, target, Optional.of(output)).successful();
    }

    public enum StockStatus {
        GOAL_MET, PRODUCED, NO_RECIPE, SMELTER_RECIPE, INPUT_MISSING, OUTPUT_FULL
    }

    /** Estado da ordem neste passo, com a quantidade que entrou no baú (Regra 344). */
    public record StockResult(StockStatus status, int delivered) {
        public boolean successful() {
            return status == StockStatus.GOAL_MET || status == StockStatus.PRODUCED;
        }
    }

    public static StockResult stockResult(
            ServerWorld world, UUID colonyId, ColonyPos near, Item item, int target, Optional<ColonyPos> output) {
        List<ColonyPos> chests = new java.util.ArrayList<>(ColonyChests.nearestFirst(world, colonyId, near));
        output.ifPresent(chest -> {
            chests.remove(chest);
            chests.add(0, chest);
        });

        if (ColonyChests.countIn(world, chests, item) >= target) {
            return new StockResult(StockStatus.GOAL_MET, 0);
        }

        return CoalReserve.making(colonyId, item, () -> craftResult(world, chests, item, RECIPE_DEPTH));
    }

    /**
     * A colônia tem, ou consegue fazer, este item? Sem tirar nada.
     *
     * <p>Precisa concordar com {@link #take}: uma que dissesse "tem" e
     * outra que não achasse poria a obra a acordar e voltar a dormir
     * todo ciclo.
     */
    public static boolean canProvide(
            ServerWorld world, UUID colonyId, ColonyPos near, Item item) {

        List<ColonyPos> chests = ColonyChests.nearestFirst(world, colonyId, near);

        return ColonyChests.countIn(world, chests, item) > 0
                || CoalReserve.making(colonyId, item, () -> enoughFor(world, chests, item));
    }

    /** A tora ou a madeira de que este item sai descascado (Regra 674); vazio no que não se descasca. */
    public static Optional<Item> strippedFrom(Item item) {
        return SupplyRoutes.unstripped(item);
    }

    /**
     * Quanto carvão falta para esta peça sair sem gastar a reserva (Regra 839); zero quando o que falta não é carvão. O
     * pedido passa um pouco do mínimo, e a oficina não para de novo na peça seguinte.
     */
    public static int coalMissingFor(ServerWorld world, UUID colonyId, List<ColonyPos> chests, Item item) {
        return CoalReserve.making(colonyId, item, () -> enoughFor(world, chests, item) ? 0
                : CraftingLookup.billFor(world, item, any -> true).stream()
                        .flatMap(bill -> bill.ingredients().entrySet().stream())
                        .filter(part -> CoalReserve.isCoal(part.getKey()))
                        .mapToInt(part -> CoalReserve.missing(world, chests, part.getValue())).sum());
    }

    /** Se os baús pagam um pedido desta vila; a peça que a obra aberta espera conta com o carvão guardado (Regra 624). */
    public static boolean canCraft(ServerWorld world, UUID colonyId, List<ColonyPos> chests, Item item) {
        return CoalReserve.making(colonyId, item, () -> enoughFor(world, chests, item));
    }

    /** Se os baús pagam mais uma receita deste item, mesmo já havendo peça guardada (Regra 484). */
    public static boolean canCraft(ServerWorld world, List<ColonyPos> chests, Item item) {
        return enoughFor(world, chests, item);
    }

    /**
     * Fabrica o item com o que os baús têm.
     *
     * <p>O carvão da reserva só conta como material da peça que a obra
     * aberta pede (Regras 584 e 624, {@link CoalReserve}).
     *
     * <p>Três conferências antes de gastar qualquer coisa, e cada uma
     * evita destruir material do jogador: a receita existe com todos os
     * ingredientes em baú; há quantidade inteira de cada um; e o
     * resultado cabe em algum baú. Fabricar pela metade tranca material
     * num item que não serve, e fabricar sem onde guardar gasta o
     * ingrediente à toa.
     */
    private static boolean craft(ServerWorld world, List<ColonyPos> chests, Item item) {
        return craft(world, chests, item, RECIPE_DEPTH);
    }

    private static boolean craft(
            ServerWorld world, List<ColonyPos> chests, Item item, int depth) {

        return craftResult(world, chests, item, depth).successful();
    }

    private static StockResult craftResult(
            ServerWorld world, List<ColonyPos> chests, Item item, int depth) {
        if (LogStripping.strip(world, chests, item, 1) > 0) {
            return new StockResult(StockStatus.PRODUCED, 1); // Regra 674
        }

        Optional<CraftingLookup.Bill> found = billFor(world, chests, item);

        if (missing(world, chests, found) && depth > 0 && makeWhatIsMissing(
                world, chests, item, depth)) {

            // Alguma coisa entrou no baú. A pergunta muda, e vale
            // repeti-la: a receita que não fechava pode fechar agora.
            found = billFor(world, chests, item);
        }

        if (missing(world, chests, found)) {
            // <b>Por que a peça não saiu</b> — 2026-09-19. Três causas
            // bem diferentes moravam neste silêncio, e elas pedem
            // consertos opostos: <i>o jogo não tem receita</i>,
            // <i>a receita existe e falta ingrediente</i>, e
            // <i>o ingrediente existe e não chega na conta</i>.
            //
            // Do lado de fora eram o mesmo nada. A obra de 16:10 parou 22
            // vezes esperando cut_sandstone com <b>190 arenitos no
            // baú</b>, e não havia uma linha dizendo o que faltava — o
            // mesmo movimento que decidiu o P1.3 e o P1.6 numa leitura.
            return new StockResult(CraftReasons.couldNotMake(item, found, world, chests), 0);
        }

        CraftingLookup.Bill bill = found.get();

        Optional<ColonyPos> room = ColonyChests.firstWithRoomFor(
                world, chests, bill.result(), bill.resultCount());

        if (room.isEmpty()) {
            VillageColonyMod.LOGGER.info(
                    "The colony could make {} and has nowhere to put it — every chest is full",
                    item);

            return new StockResult(StockStatus.OUTPUT_FULL, 0);
        }

        for (Map.Entry<Item, Integer> part : bill.ingredients().entrySet()) {
            ColonyChests.withdraw(world, chests, part.getKey(), part.getValue());
        }

        int delivered = bill.resultCount() - ChestDepositor.deposit(world, room.get(), bill.result(), bill.resultCount());

        VillageColonyMod.LOGGER.info(
                "The colony made {} {} out of {}", delivered, item, bill.ingredients());

        return new StockResult(StockStatus.PRODUCED, delivered);
    }

    private static Optional<CraftingLookup.Bill> billFor(
            ServerWorld world, List<ColonyPos> chests, Item item) {

        return CraftingLookup.billByStock(world, item, ingredient -> CoalReserve.spare(world, chests, ingredient));
    }

    /**
     * A receita do que ainda falta: entre os ingredientes possíveis, o que os baús têm ou fazem num passo só (Regra 716);
     * sem nenhum, o primeiro que o livro dá.
     */
    private static Optional<CraftingLookup.Bill> billWithinReach(
            ServerWorld world, List<ColonyPos> chests, Item item, Predicate<Item> allowed) {
        return CraftingLookup.billByStock(world, item, ingredient -> allowed.test(ingredient)
                        ? withinReach(world, chests, ingredient) : 0)
                .or(() -> CraftingLookup.billFor(world, item, allowed));
    }

    /** Quantos deste item há, contando os que saem de uma receita feita só com o que está nos baús. */
    private static int withinReach(ServerWorld world, List<ColonyPos> chests, Item item) {
        int rounds = billFor(world, chests, item)
                .filter(bill -> !CraftingLookup.isStorageForm(world, item, bill.ingredients().keySet().iterator().next()))
                .map(bill -> bill.resultCount() * bill.ingredients().entrySet().stream()
                        .mapToInt(part -> CoalReserve.spare(world, chests, part.getKey()) / part.getValue()).min().orElse(0))
                .orElse(0);

        return CoalReserve.spare(world, chests, item) + rounds;
    }

    /**
     * Faz primeiro o que falta para esta receita — 2026-08-21.
     *
     * <p>A receita é perguntada ao livro <b>sem</b> filtrar pelo baú: é
     * assim que se descobre o que falta, e não só que alguma coisa falta.
     * Depois, cada ingrediente que o baú não cobre é tentado pela mesma
     * porta, um degrau mais raso.
     *
     * <p>Falhar num ingrediente não desiste dos outros: uma receita de
     * duas casas pode ter uma que a colônia sabe fazer e outra que não, e
     * fazer a primeira aproxima a segunda de valer a pena — na volta
     * seguinte o material dela pode ter chegado.
     *
     * @return se alguma coisa foi realmente feita
     */
    private static boolean makeWhatIsMissing(
            ServerWorld world, List<ColonyPos> chests, Item item, int depth) {

        // Fazer o que falta não passa pela forma guardada — E6: fazer o bloco de
        // ferro para desfazê-lo em lingote pedia os mesmos nove lingotes.
        Optional<CraftingLookup.Bill> recipe =
                billWithinReach(world, chests, item, CraftingLookup.producing(world, item));

        if (recipe.isEmpty()) {
            return false;
        }

        boolean made = false;

        for (Map.Entry<Item, Integer> part : recipe.get().ingredients().entrySet()) {
            int have = CoalReserve.spare(world, chests, part.getKey());

            if (have >= part.getValue()) {
                continue;
            }

            if (DropIngredients.isAutomatic(part.getKey())) {
                // Corante, linha, pó de osso e drop de bicho aparecem no
                // baú — 2026-09-30, ver DropIngredients.
                if (appear(world, chests, part.getKey(), part.getValue() - have)) {
                    made = true;
                }

                continue;
            }

            // A peça pede a tora descascada toda de uma vez: uma por passagem nunca fechava a receita (Regra 674).
            if (LogStripping.strip(world, chests, part.getKey(), part.getValue() - have) > 0) {
                made = true;

                continue;
            }

            // Todas as vezes que a peça pede, e não uma: feita uma só, o material virava um item que não fechava a
            // receita, e a ordem de estoque desistia por uma hora (Regra 762).
            while (CoalReserve.spare(world, chests, part.getKey()) < part.getValue()
                    && craft(world, chests, part.getKey(), depth - 1)) {
                VillageColonyMod.LOGGER.info(
                        "The colony made {} because {} needs it", part.getKey(), item);

                made = true;
            }
        }

        return made;
    }

    /** Deposita o ingrediente automático que falta no primeiro baú com lugar. */
    private static boolean appear(
            ServerWorld world, List<ColonyPos> chests, Item item, int amount) {

        Optional<ColonyPos> chest = ColonyChests.firstWithRoomFor(world, chests, item, amount);

        if (chest.isEmpty() || ChestDepositor.deposit(world, chest.get(), item, amount) != 0) {
            return false;
        }

        VillageColonyMod.LOGGER.info(
                "The colony received {} x{} — drop ingredients appear on their own", item, amount);
        Supplies.record(com.villagecolony.core.coordination.SupplyException.AUTOMATIC_DROP, null,
                net.minecraft.registry.Registries.ITEM.getId(item).getPath(), amount);

        return true;
    }

    /** Não há receita, ou há e falta ingrediente para ela. */
    private static boolean missing(
            ServerWorld world, List<ColonyPos> chests, Optional<CraftingLookup.Bill> bill) {

        return bill.isEmpty() || !enough(world, chests, bill.get());
    }

    private static boolean enoughFor(ServerWorld world, List<ColonyPos> chests, Item item) {
        return enoughFor(world, chests, item, RECIPE_DEPTH);
    }

    /**
     * A colônia conseguiria fazer isto, sem tirar nada do baú?
     *
     * <p>Anda pelos mesmos degraus que {@link #craft}, e tem de andar:
     * uma resposta que dissesse "não" onde o {@code craft} faria poria a
     * obra a esperar por peça que a colônia sabe montar, e uma que
     * dissesse "sim" onde ele falha a poria a acordar e voltar a dormir
     * todo ciclo.
     *
     * <p><b>É uma aproximação, e a mesma dos dois lados:</b> conta o que
     * falta, e não quantas feituras cada falta custaria. Uma receita que
     * pedisse trinta gravetos diria "sim" com tábua para dez — e o
     * {@code craft} faria os dez e pararia, que é o mesmo engano na mesma
     * direção. O que não pode é os dois discordarem.
     */
    private static boolean enoughFor(
            ServerWorld world, List<ColonyPos> chests, Item item, int depth) {

        if (LogStripping.canStrip(world, chests, item) || !missing(world, chests, billFor(world, chests, item))) {
            return true;
        }

        if (depth <= 0) {
            return false;
        }

        Optional<CraftingLookup.Bill> recipe =
                billWithinReach(world, chests, item, anything -> true);

        if (recipe.isEmpty()) {
            return false;
        }

        for (Map.Entry<Item, Integer> part : recipe.get().ingredients().entrySet()) {
            if (CoalReserve.spare(world, chests, part.getKey()) >= part.getValue()
                    || DropIngredients.isAutomatic(part.getKey())) {
                continue;
            }

            if (!enoughFor(world, chests, part.getKey(), depth - 1)) {
                return false;
            }
        }

        return true;
    }

    private static boolean enough(
            ServerWorld world, List<ColonyPos> chests, CraftingLookup.Bill bill) {

        for (Map.Entry<Item, Integer> part : bill.ingredients().entrySet()) {
            if (CoalReserve.spare(world, chests, part.getKey()) < part.getValue()) {
                return false;
            }
        }

        return true;
    }
}
