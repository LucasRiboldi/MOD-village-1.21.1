package com.villagecolony.gametest;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.fabric.integration.WorkerEquipment;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskState;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.ResourceGroup;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.fabric.work.LumberjackReport;
import com.villagecolony.fabric.work.LumberjackWork;
import com.villagecolony.fabric.work.TreeChoice;
import com.villagecolony.fabric.work.TreeMarks;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.BlockBreakTime;
import com.villagecolony.fabric.work.BuilderApproach;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ChestInventoryReader;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.TreeHarvester;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.integration.TreeScanner;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.Schedule;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * O lenhador derrubando — Fase 8.
 *
 * <p>Primeiro código do mod que escreve no mundo, e por isso o primeiro
 * em que um defeito estraga o save de quem joga. Estes testes correm num
 * mundo descartável: é exatamente o que o item A do §8 comprou.
 *
 * <p>Cada regra decidida pelo autor em 2026-08-08 tem um teste, e os
 * negativos importam mais que os positivos: o que o lenhador **não**
 * pode quebrar é o que protege a construção do jogador.
 */
public class LumberjackGameTest implements FabricGameTest {

    /**
     * Uma árvore de carvalho simples: quatro troncos sobre terra, e uma
     * folha da copa encostada no de cima.
     *
     * <p>A copa não é enfeite do teste. Desde 2026-08-12 tronco sem folha
     * viva não é árvore, é construção — e uma árvore de teste sem copa
     * provaria a regra errada: passaria por não ser tocada, e não por ser
     * colhida direito.
     *
     * <p>Ao lado do tronco, e não acima dele: a coluna acima da base é
     * onde a muda cresce, e três testes desta classe medem justamente o
     * que acontece nela.
     */
    private static BlockPos plantTree(TestContext context, BlockPos base) {
        context.setBlockState(base.down(), Blocks.DIRT.getDefaultState());

        for (int y = 0; y < 4; y++) {
            context.setBlockState(base.up(y), Blocks.OAK_LOG.getDefaultState());
        }

        context.setBlockState(base.up(3).north(), Blocks.OAK_LEAVES.getDefaultState());

        return base;
    }

    /**
     * O destino de caminhada é um lugar de pé, não o bloco de tronco.
     *
     * <p>Na sessão de 2026-09-13 apareceram muitas árvores "fora de
     * alcance". Parte do custo vinha de mandar o Brain para o tronco e
     * deixar a navegação escolher onde parar; quando há chão bom ao
     * lado, a escolha deve ser explícita.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_approach",
            tickLimit = 20)
    public void theTreeTargetIsAStandingSpotBesideTheTrunk(TestContext context) {
        BlockPos tree = new BlockPos(4, 2, 4);

        for (int x = 2; x <= 6; x++) {
            for (int z = 2; z <= 6; z++) {
                context.setBlockState(new BlockPos(x, 1, z), Blocks.DIRT.getDefaultState());
            }
        }

        plantTree(context, tree);

        BlockPos absoluteTree = context.getAbsolutePos(tree);
        BlockPos stand = TreeChoice.approachTo(context.getWorld(), absoluteTree);

        context.assertFalse(
                stand.equals(absoluteTree),
                "o lenhador ainda está sendo enviado para o tronco, não para onde fica de pé");

        context.assertTrue(
                BuilderApproach.standable(context.getWorld(), stand),
                "o alvo escolhido para o lenhador não é caminhável: " + stand.toShortString());

        context.assertTrue(
                stand.isWithinDistance(absoluteTree, 4),
                "o alvo caminhável ficou fora do alcance do machado: " + stand.toShortString());

        context.complete();
    }

    /**
     * O plano leva o tronco inteiro, e não um pedaço dele — 2026-09-12.
     *
     * <p><b>Decisão do autor, vista em jogo:</b> <i>"o lenhador tem que
     * cortar todo o tronco das árvores sem deixar troncos da árvore sem
     * cortar, mesmo que não alcance"</i>. Havia um teto de 24 troncos por
     * colheita, e a árvore maior descia pela base deixando o resto de pé.
     *
     * <p>Este caso mede o que substituiu o teto: <b>todo tronco ligado
     * entra no plano</b>. Mede pela contagem, e não por "o plano não está
     * vazio" — era o que o teste anterior afirmava, e ele passaria
     * inteirinho com o teto de volta cortando o tronco em quatro.
     *
     * <p>Herdeiro de {@code aTreeTallerThanTheHarvestCeilingIsStillATree},
     * de 2026-08-19, que guardava a outra metade disto: a copa é procurada
     * a partir do tronco <b>inteiro</b>, e não do pedaço que a colheita
     * levava. Quando a recusa dizia {@code 24 logs without a living
     * canopy} quatro vezes com o mesmo número, o limite era a causa.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_tall_tree")
    public void thePlanTakesTheWholeTrunk(TestContext context) {
        // Quarenta acima do piso: a detecção de vila funda colônia com os aldeões
        // de outros testes e põe a BigHouseMOD ao lado, e a caixa dela protege o
        // tronco pela Regra 3 (bateria de 2026-10-08, 672 testes). Lá em cima não
        // há casa de ninguém.
        BlockPos base = new BlockPos(3, 42, 3);

        // Seis troncos e a copa no alto — mais alto que o teto que havia.
        context.setBlockState(base.down(), Blocks.DIRT.getDefaultState());

        for (int y = 0; y < 6; y++) {
            context.setBlockState(base.up(y), Blocks.OAK_LOG.getDefaultState());
        }

        context.setBlockState(base.up(5).north(), Blocks.OAK_LEAVES.getDefaultState());
        context.setBlockState(base.up(6), Blocks.OAK_LEAVES.getDefaultState());

        TreeHarvester.Plan plan = TreeHarvester.plan(
                context.getWorld(), context.getAbsolutePos(base));

        context.assertTrue(
                !plan.isEmpty(),
                "o tronco tem copa viva no alto e foi recusado como 'não é árvore' — "
                        + whyProtected(context, base));

        context.assertTrue(
                plan.logs() == 6,
                "o plano levou " + plan.logs() + " dos 6 troncos — o resto fica de pé,"
                        + " e é isso que o autor vê em jogo");

        context.complete();
    }

    /**
     * E o tronco pelado continua não sendo árvore.
     *
     * <p>A outra metade: a correção acima não pode ter afrouxado a
     * regra que protege a construção do jogador. Um pilar de troncos
     * sem copa é casa, e a Regra 3 manda não tocar.
     *
     * <p><b>E desde 2026-09-12 esta é a única defesa que a construção
     * tem.</b> Eram duas — a regra da copa e o teto de 24 troncos —, e o
     * teto saiu para que a árvore deixasse de ficar pela metade. O autor
     * escolheu sabendo o preço: construção de tronco <b>encostada numa
     * árvore viva</b> partilha a copa dela e entra no corte.
     *
     * <p>Não há como fazer melhor lendo o mundo: o Minecraft registra
     * quem pôs uma <b>folha</b> ({@code LeavesBlock.PERSISTENT}, que o
     * {@code BlockProtection.isPlayerPlaced} usa), e não guarda nada
     * equivalente para tronco. Tronco do jogador e tronco nascido ali são
     * o mesmo bloco.
     *
     * <p><b>Em 2026-09-15 a defesa passou a ser o tamanho do grupo.</b> A
     * regra da copa sozinha deixava 114 tocos de floresta de pé — ver
     * {@link #aSmallBareStumpIsFelled} —, e o autor mandou derrubá-los.
     * Sem copa viva, o que separa toco de construção é quantos troncos o
     * grupo tem: o pilar deste caso passa do {@code BARE_TRUNK_LIMIT} e
     * continua intocado.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_tall_tree")
    public void aTallBareTrunkIsStillNotATree(TestContext context) {
        BlockPos base = new BlockPos(5, 2, 5);

        // Acima do limite de troncos pelados, que é onde a Regra 3 passa a
        // valer sozinha. Eram 6 até 2026-09-15, quando 6 deixou de ser
        // construção e passou a ser o toco que o autor quer derrubado.
        raiseLogs(context, base, 12);

        TreeHarvester.Plan plan = TreeHarvester.plan(
                context.getWorld(), context.getAbsolutePos(base));

        context.assertTrue(
                plan.isEmpty(),
                "um pilar de troncos sem copa virou árvore — a Regra 3 caiu junto");

        context.complete();
    }

    /**
     * O toco órfão da floresta cai — 2026-09-15.
     *
     * <p><b>Relato do autor, em jogo:</b> <i>"lenhador está deixando 3 a 4
     * blocos de troncos sem cortar, todos troncos devem ser cortados e
     * replantar"</i>. O log da sessão mostrou o mecanismo em número:
     * <b>114</b> recusas {@code Not a tree}, e a moda exata da distribuição
     * era <b>4 troncos</b> — 34 dos 114 grupos.
     *
     * <p><b>O que acontecia.</b> A regra da copa pergunta por folha viva a
     * até {@link TreeHarvester} {@code LEAF_REACH} do tronco. Quando a
     * colônia derruba uma árvore, a folha da vizinha que ficou no ar decai
     * sozinha; o tronco baixo que dependia daquela copa vira "não é
     * árvore" — e a recusa cresce a cada volta, de modo que o toco fica de
     * pé para sempre. Nunca entrando num plano, ele também nunca é
     * replantado.
     *
     * <p><b>A decisão do autor, 2026-09-15:</b> toco sem copa cai quando o
     * grupo é pequeno e não é protegido. O número saiu do log, e não de
     * chute: os grupos recusados se separam num vale entre 7 e 10 — 93 dos
     * 114 têm de 1 a 7 troncos, tamanho de toco de floresta, e os de 10 a
     * 57 têm cara de construção. Ver {@code BARE_TRUNK_LIMIT}.
     *
     * <p>Este caso é a primeira metade. A segunda é
     * {@link #aTallBareTrunkIsStillNotATree}, que guarda a Regra 3.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_bare_stump")
    public void aSmallBareStumpIsFelled(TestContext context) {
        BlockPos base = new BlockPos(5, 2, 5);

        // Quatro troncos: a moda exata do log do autor.
        raiseLogs(context, base, 4);

        TreeHarvester.Plan plan = TreeHarvester.plan(
                context.getWorld(), context.getAbsolutePos(base));

        context.assertFalse(
                plan.isEmpty(),
                "o toco de 4 troncos foi recusado de novo — é o que o autor vê de pé em jogo");

        context.assertTrue(
                plan.logs() == 4,
                "o plano levou " + plan.logs() + " dos 4 troncos — sobra tronco de pé");

        // "todos troncos devem ser cortados <b>e replantar</b>" — a segunda
        // metade do pedido. A muda vem de `finish`, que roda para todo
        // plano não-vazio; era justamente por não haver plano que o toco
        // nunca era replantado.
        TreeHarvester.Harvest harvest =
                TreeHarvester.fell(context.getWorld(), context.getAbsolutePos(base));

        context.assertTrue(
                harvest.logs() == 4,
                "a colheita levou " + harvest.logs() + " dos 4 troncos");

        for (int y = 0; y < 4; y++) {
            context.expectBlock(Blocks.AIR, base.up(y).up());
        }

        context.expectBlock(Blocks.OAK_SAPLING, base);

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_building_protection")
    public void aTreeWhoseTrunkBelongsToAColonyBuildingIsNotPlanned(TestContext context) {
        BlockPos base = new BlockPos(5, 2, 5);
        plantTree(context, base);
        ServerWorld world = context.getWorld();
        BlockPos absoluteBase = context.getAbsolutePos(base);
        ColonyPos here = MinecraftTypeAdapter.toColonyPos(absoluteBase);
        Colony colony = Colony.create(UUID.randomUUID(), here);
        VillageColonyMod.COLONIES.register(colony);
        ColonyFixture owned = ColonyFixture.create().owning(colony);

        try {
            VillageColonyMod.BUILDINGS.register(new Building(
                    UUID.randomUUID(),
                    colony.id(),
                    new ResourceId("minecraft", "village/plains/houses/plains_small_house_1"),
                    here,
                    new ColonyPos(here.x(), here.y() + 3, here.z())));

            context.assertTrue(
                    TreeHarvester.plan(world, absoluteBase).isEmpty(),
                    "o lenhador planejou cortar troncos pertencentes a uma construção da colônia");
        } finally {
            owned.cleanUp();
        }

        context.complete();
    }

    /**
     * <b>O canteiro em obra também é intocável</b> — 2026-09-16.
     *
     * <p><b>Relato do autor, em jogo:</b> <i>"casa começou e não continuou,
     * mas confundiu colocar tronco com recolher tronco e plantar
     * árvore"</i>. O log de 00:59:51 mostra as duas linhas lado a lado, na
     * <b>mesma coordenada</b>:
     *
     * <pre>
     * lumberjacks: 4661287a walking — tree at 2503, 63, -3035, block 1 of 1
     * builders:    1 working, BUILDING at ColonyPos[x=2503, y=63, z=-3035]
     * </pre>
     *
     * <p>O construtor assentava tronco na parede e o lenhador ia colhê-lo
     * como árvore — {@code block 1 of 1}, um tronco solto. A casa caía
     * enquanto subia. Em seguida vinha
     * <i>"No OAK sapling at 2509,63,-3033 — Block{minecraft:oak_log} is in
     * the way"</i>: ele tentava replantar no meio do canteiro.
     *
     * <p><b>A causa.</b> {@code BlockProtection.isColonyBuilt} pergunta ao
     * registro de {@code Building}, e um {@code Building} só nasce quando a
     * obra <b>termina</b> — ou quando é abandonada. A obra <b>em
     * andamento</b> não estava em lugar nenhum que a proteção consultasse,
     * de modo que o canteiro ficava desprotegido exatamente durante as
     * horas em que há material solto nele.
     *
     * <p>Não é regressão da decisão de 09-15 — o lenhador cortava tronco de
     * canteiro desde sempre. Ficou visível agora porque a casa finalmente
     * chegou a subir.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_building_protection")
    public void aTreeInsideAnOpenConstructionSiteIsNotPlanned(TestContext context) {
        BlockPos base = new BlockPos(5, 2, 5);
        plantTree(context, base);

        ServerWorld world = context.getWorld();
        BlockPos absoluteBase = context.getAbsolutePos(base);
        ColonyPos here = MinecraftTypeAdapter.toColonyPos(absoluteBase);

        Colony colony = Colony.create(UUID.randomUUID(), here);
        VillageColonyMod.COLONIES.register(colony);

        ColonyFixture owned = ColonyFixture.create().owning(colony);

        try {
            // A obra ABERTA, e não uma construção terminada: é o estado em
            // que o canteiro tem tronco solto e ninguém o protegia.
            VillageColonyMod.CONSTRUCTIONS.register(ConstructionProject.plan(
                    colony.id(),
                    Blueprint.of(
                            new ResourceId(
                                    "minecraft", "village/plains/houses/plains_small_house_1"),
                            List.of(new BlueprintBlock(
                                    new ColonyPos(0, 0, 0), ResourceId.vanilla("oak_log")))),
                    here));

            context.assertTrue(
                    TreeHarvester.plan(world, absoluteBase).isEmpty(),
                    "o lenhador planejou cortar o tronco que o construtor acabou de"
                            + " assentar — é a casa caindo enquanto sobe");
        } finally {
            VillageColonyMod.CONSTRUCTIONS.removeOfColony(colony.id());

            owned.cleanUp();
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_building_protection")
    public void aBuildingRegisteredAfterPlanningStillProtectsItsLogs(TestContext context) {
        BlockPos base = new BlockPos(5, 2, 5);
        plantTree(context, base);
        ServerWorld world = context.getWorld();
        BlockPos absoluteBase = context.getAbsolutePos(base);
        TreeHarvester.Plan plan = TreeHarvester.plan(world, absoluteBase);
        ColonyPos here = MinecraftTypeAdapter.toColonyPos(absoluteBase);
        Colony colony = Colony.create(UUID.randomUUID(), here);
        VillageColonyMod.COLONIES.register(colony);
        ColonyFixture owned = ColonyFixture.create().owning(colony);

        try {
            VillageColonyMod.BUILDINGS.register(new Building(
                    UUID.randomUUID(),
                    colony.id(),
                    new ResourceId("minecraft", "village/plains/houses/plains_small_house_1"),
                    here,
                    new ColonyPos(here.x(), here.y() + 3, here.z())));

            List<ItemStack> drops = TreeHarvester.breakOne(world, plan, absoluteBase);

            context.assertTrue(drops.isEmpty(), "um tronco protegido gerou drops");
            context.assertTrue(
                    world.getBlockState(absoluteBase).isOf(Blocks.OAK_LOG),
                    "o tronco da casa foi removido após a construção ser registrada");
        } finally {
            owned.cleanUp();
        }

        context.complete();
    }

    /** Um tronco pelado: o que uma casa de vila tem, e uma árvore não. */
    private static void raiseLogs(TestContext context, BlockPos base, int height) {
        context.setBlockState(base.down(), Blocks.DIRT.getDefaultState());

        for (int y = 0; y < height; y++) {
            context.setBlockState(base.up(y), Blocks.OAK_LOG.getDefaultState());
        }
    }

    /** Folha pendurada à mão: a mesma folha, com a marca do jogador. */
    private static void hangLeaf(TestContext context, BlockPos pos) {
        context.setBlockState(
                pos, Blocks.OAK_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT, true));
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_fell")
    public void fellingTakesTheWholeTrunk(TestContext context) {
        BlockPos base = new BlockPos(2, 2, 2);

        plantTree(context, base);

        int felled = TreeHarvester.fell(context.getWorld(), context.getAbsolutePos(base)).logs();

        context.assertTrue(felled == 4, "esperava 4 troncos derrubados, foram " + felled);

        for (int y = 1; y < 4; y++) {
            context.expectBlock(Blocks.AIR, base.up(y));
        }

        context.complete();
    }

    /**
     * A muda entra no lugar da base.
     *
     * <p>É o que impede a floresta ao redor da vila de sumir com o tempo,
     * e a única parte da regra que se autocorrige sem o jogador notar.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_replant")
    public void fellingReplantsASapling(TestContext context) {
        BlockPos base = new BlockPos(2, 2, 2);

        plantTree(context, base);

        TreeHarvester.fell(context.getWorld(), context.getAbsolutePos(base));

        context.expectBlock(Blocks.OAK_SAPLING, base);

        context.complete();
    }

    /**
     * A folha em cima da muda sai da frente.
     *
     * <p>Pedido do autor em 2026-08-08. A copa da árvore derrubada fica
     * de pé, e a folha logo acima da base é justamente o que impede a
     * muda de virar árvore: ela ficaria plantada para sempre debaixo da
     * copa da antecessora, e a floresta não se reporia.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_clearance")
    public void replantingOpensTheColumnAbove(TestContext context) {
        BlockPos base = new BlockPos(2, 2, 2);

        plantTree(context, base);
        context.setBlockState(base.up(4), Blocks.OAK_LEAVES.getDefaultState());
        context.setBlockState(base.up(5), Blocks.OAK_LEAVES.getDefaultState());

        TreeHarvester.fell(context.getWorld(), context.getAbsolutePos(base));

        context.expectBlock(Blocks.OAK_SAPLING, base);
        context.expectBlock(Blocks.AIR, base.up(4));
        context.expectBlock(Blocks.AIR, base.up(5));

        context.complete();
    }

    /**
     * A limpeza para no que não é folha.
     *
     * <p>Uma varanda do jogador acima da árvore encerra a limpeza ali. A
     * muda não vai crescer, e isso é problema dela — não licença para
     * abrir buraco em construção alheia.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_ceiling")
    public void theClearanceStopsAtWhatIsNotALeaf(TestContext context) {
        BlockPos base = new BlockPos(2, 2, 2);
        BlockPos floor = base.up(5);
        BlockPos leafAbove = base.up(6);

        plantTree(context, base);
        context.setBlockState(floor, Blocks.OAK_PLANKS.getDefaultState());
        context.setBlockState(leafAbove, Blocks.OAK_LEAVES.getDefaultState());

        TreeHarvester.fell(context.getWorld(), context.getAbsolutePos(base));

        context.expectBlock(Blocks.OAK_PLANKS, floor);
        context.expectBlock(Blocks.OAK_LEAVES, leafAbove);

        context.complete();
    }

    /**
     * Árvore que não cabe no baú fica de pé.
     *
     * <p>O tronco sai do mundo sem drop. Derrubar sem ter onde guardar
     * não seria colher: seria destruir a árvore e não ficar com nada.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_full_chest")
    public void aFullChestLeavesTheTreeStanding(TestContext context) {
        BlockPos base = new BlockPos(2, 2, 2);
        BlockPos chest = new BlockPos(5, 2, 2);

        plantTree(context, base);
        context.setBlockState(chest, Blocks.CHEST.getDefaultState());

        ServerWorld world = context.getWorld();
        ColonyPos chestPos = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(chest));

        int room = ChestDepositor.freeSpaceFor(world, chestPos, Items.OAK_LOG);

        context.assertTrue(room > 0, "baú vazio devia ter espaço, tinha " + room);

        // Enche o baú até não caber mais nenhum tronco.
        int leftOver = ChestDepositor.deposit(world, chestPos, Items.OAK_LOG, room);

        context.assertTrue(leftOver == 0, "não coube o que o próprio baú disse caber");

        context.assertTrue(
                ChestDepositor.freeSpaceFor(world, chestPos, Items.OAK_LOG) == 0,
                "o baú devia estar cheio");

        context.expectBlock(Blocks.OAK_LOG, base);

        context.complete();
    }

    /**
     * A colheita conta só tronco (decisão do autor de 2026-09-15: o lenhador não gasta o expediente quebrando folha a
     * folha), e a copa que ia apodrecer sai de uma vez quando o último tronco cai — Regra 378 (autor 26-11: "o lenhador
     * deve quebrar todas folhas da árvore que ele cortou").
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_canopy")
    public void theCanopyComesDownWithTheTrunk(TestContext context) {
        BlockPos base = new BlockPos(2, 2, 2);
        BlockPos canopy = base.up(3).east();

        // O bosque de outro teste do lote pode cair aqui, e o tronco alheio segura a folha (Regra 378).
        Arena.clear(context, BlockPos.ORIGIN.up(), new BlockPos(7, 8, 7));
        plantTree(context, base);
        context.setBlockState(canopy, Blocks.OAK_LEAVES.getDefaultState());

        TreeHarvester.Harvest harvest =
                TreeHarvester.fell(context.getWorld(), context.getAbsolutePos(base));

        context.assertTrue(
                harvest.leaves() == 0,
                "o lenhador colheu " + harvest.leaves() + " folhas — o autor pediu só tronco");

        context.assertTrue(
                harvest.logs() > 0,
                "não colheu tronco nenhum, e é justamente o que ele deve recolher");

        // A folha da copa sai junto com o tronco: o lenhador quebra a copa que ia apodrecer, sem ela contar como
        // colheita (Regra 378, que emenda a decisão de 2026-09-15).
        context.expectBlock(Blocks.AIR, canopy);

        context.complete();
    }

    /**
     * A folha da árvore de trás fica onde está.
     *
     * <p>Copas encostadas ligariam uma árvore à vizinha, e derrubar uma
     * levaria a copa de meia floresta. A folha longe do tronco que caiu
     * não é copa dele — é o que impede a colheita de virar desmatamento.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_far_leaves")
    public void leavesFarFromTheTrunkStay(TestContext context) {
        BlockPos base = new BlockPos(2, 2, 2);
        BlockPos faraway = base.up(2).east(8);

        plantTree(context, base);
        context.setBlockState(faraway, Blocks.OAK_LEAVES.getDefaultState());

        TreeHarvester.fell(context.getWorld(), context.getAbsolutePos(base));

        context.expectBlock(Blocks.OAK_LEAVES, faraway);

        context.complete();
    }

    /**
     * A folha de outra espécie não é copa desta árvore.
     *
     * <p>Uma parede de folha de bétula encostada num carvalho é parede.
     * A colheita é por espécie, do tronco à muda.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_leaves")
    public void leavesOfAnotherSpeciesStay(TestContext context) {
        BlockPos base = new BlockPos(2, 2, 2);
        BlockPos foreign = base.up(2).east();

        plantTree(context, base);
        context.setBlockState(foreign, Blocks.BIRCH_LEAVES.getDefaultState());

        TreeHarvester.fell(context.getWorld(), context.getAbsolutePos(base));

        context.expectBlock(Blocks.BIRCH_LEAVES, foreign);

        context.complete();
    }

    // ----------------------------------------------------------------
    // A copa é o que separa árvore de construção — 2026-08-12
    // ----------------------------------------------------------------

    /**
     * Tronco sem copa viva não é árvore.
     *
     * <p>Casa de planície é feita de tronco de carvalho, e o carvalho da
     * casa é exatamente o mesmo da floresta: espécie, bloco e drop. A
     * copa é a única diferença que o mundo registra entre uma coisa e a
     * outra, e é nela que a regra se apoia.
     *
     * <p><b>Desde 2026-09-15 a copa não decide sozinha.</b> Ela deixava de
     * pé o toco de floresta que perdeu a copa para o decaimento, e o autor
     * mandou derrubá-lo — ver {@link #aSmallBareStumpIsFelled}. O que a
     * copa ainda decide é o grupo grande, que é onde mora a casa: este
     * caso subiu de 4 para 12 troncos por isso.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_no_canopy")
    public void aTrunkWithoutACanopyIsNotATree(TestContext context) {
        BlockPos base = new BlockPos(2, 2, 2);

        raiseLogs(context, base, 12);

        TreeHarvester.Harvest harvest =
                TreeHarvester.fell(context.getWorld(), context.getAbsolutePos(base));

        context.assertTrue(
                harvest.isEmpty(),
                "colheu " + harvest.logs() + " troncos de uma construção");

        for (int y = 0; y < 12; y++) {
            context.expectBlock(Blocks.OAK_LOG, base.up(y));
        }

        context.complete();
    }

    /**
     * Folha pendurada à mão não faz de um pilar uma árvore.
     *
     * <p>Sem isto a regra seria fácil de burlar sem querer: uma folha
     * decorativa no canto da casa devolveria a casa inteira à colheita. A
     * marca {@code persistent} do Vanilla é o que separa a folha que
     * nasceu ali da que alguém colocou.
     *
     * <p>O pilar tem 12 troncos desde 2026-09-15, pelo mesmo motivo de
     * {@link #aTrunkWithoutACanopyIsNotATree}: abaixo do
     * {@code BARE_TRUNK_LIMIT} ele agora é toco de floresta e cai por
     * decisão do autor, e o que este caso afirma é sobre a folha.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_hung_leaves")
    public void leavesHungByHandAreNotACanopy(TestContext context) {
        BlockPos base = new BlockPos(2, 2, 2);
        BlockPos hung = base.up(3).north();

        raiseLogs(context, base, 12);
        hangLeaf(context, hung);

        TreeHarvester.Harvest harvest =
                TreeHarvester.fell(context.getWorld(), context.getAbsolutePos(base));

        context.assertTrue(
                harvest.isEmpty(),
                "a folha do jogador virou copa: colheu " + harvest.logs() + " troncos");

        context.expectBlock(Blocks.OAK_LOG, base);
        context.expectBlock(Blocks.OAK_LEAVES, hung);

        context.complete();
    }

    /**
     * A construção grande também é olhada.
     *
     * <p>Era o furo da primeira versão da regra: a copa só era procurada
     * quando o tronco cabia no teto de 24, e uma parede de vinte e cinco
     * troncos passava sem nunca ser olhada — justamente a construção que
     * mais dói perder.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_big_wall")
    public void aWallBiggerThanTheCeilingIsNotATree(TestContext context) {
        BlockPos corner = new BlockPos(1, 2, 2);

        for (int x = 0; x < 5; x++) {
            for (int y = 0; y < 5; y++) {
                context.setBlockState(corner.add(x, y, 0), Blocks.OAK_LOG.getDefaultState());
            }
        }

        TreeHarvester.Harvest harvest =
                TreeHarvester.fell(context.getWorld(), context.getAbsolutePos(corner));

        context.assertTrue(
                harvest.isEmpty(),
                "colheu " + harvest.logs() + " troncos de uma parede de 25");

        for (int x = 0; x < 5; x++) {
            for (int y = 0; y < 5; y++) {
                context.expectBlock(Blocks.OAK_LOG, corner.add(x, y, 0));
            }
        }

        context.complete();
    }

    /**
     * A limpeza da coluna para na folha que o jogador pendurou.
     *
     * <p>Mesma regra do telhado de tábua, e pelo mesmo motivo: acima da
     * muda pode estar a decoração de alguém. A folha que nasceu ali sai
     * da frente; a que foi pendurada, não.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_hung_ceiling")
    public void theClearanceStopsAtALeafHungByHand(TestContext context) {
        BlockPos base = new BlockPos(2, 2, 2);
        BlockPos hung = base.up(5);

        plantTree(context, base);
        hangLeaf(context, hung);

        TreeHarvester.fell(context.getWorld(), context.getAbsolutePos(base));

        context.expectBlock(Blocks.OAK_SAPLING, base);
        context.expectBlock(Blocks.OAK_LEAVES, hung);

        context.complete();
    }

    /**
     * Qualquer árvore da tabela, e a muda é da própria espécie.
     *
     * <p>Pedido do autor: o lenhador corta todo tipo de árvore. Bétula
     * aqui vale pelas oito — o caminho é o mesmo para todas, e o que se
     * verifica é que a espécie percorre a colheita inteira, do tronco à
     * muda replantada.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_birch_tree")
    public void anyTreeInTheTableIsFelledAndReplanted(TestContext context) {
        BlockPos base = new BlockPos(2, 2, 2);

        context.setBlockState(base.down(), Blocks.DIRT.getDefaultState());

        for (int y = 0; y < 4; y++) {
            context.setBlockState(base.up(y), Blocks.BIRCH_LOG.getDefaultState());
        }

        // Copa de bétula: a espécie percorre a colheita inteira, e sem
        // folha da própria espécie isto seria uma parede de bétula.
        context.setBlockState(base.up(3).north(), Blocks.BIRCH_LEAVES.getDefaultState());

        TreeHarvester.Harvest harvest =
                TreeHarvester.fell(context.getWorld(), context.getAbsolutePos(base));

        context.assertTrue(
                harvest.logs() == 4, "esperava 4 troncos de bétula, foram " + harvest.logs());

        context.expectBlock(Blocks.BIRCH_SAPLING, base);

        context.complete();
    }

    /**
     * O que a árvore dropa volta como item, e não fica no chão.
     *
     * <p>É o que o baú recebe. Item no chão despawna, cai n'água e é
     * roubado por mob, e a contagem da colônia passaria a mentir.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_drops")
    public void theHarvestComesBackAsItems(TestContext context) {
        BlockPos base = new BlockPos(2, 2, 2);

        plantTree(context, base);

        TreeHarvester.Harvest harvest =
                TreeHarvester.fell(context.getWorld(), context.getAbsolutePos(base));

        int logs = 0;

        for (ItemStack stack : harvest.drops()) {
            if (stack.isOf(Items.OAK_LOG)) {
                logs += stack.getCount();
            }
        }

        context.assertTrue(
                logs == harvest.logs(),
                "derrubou " + harvest.logs() + " troncos e devolveu " + logs + " itens");

        context.complete();
    }

    /**
     * Madeira que não é carvalho fica de pé.
     *
     * <p>A regra é {@code oak_log} e nada mais. Uma casa de bétula
     * encostada numa árvore não pode virar estoque da colônia.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_birch")
    public void fellingIgnoresOtherWoods(TestContext context) {
        BlockPos base = new BlockPos(2, 2, 2);
        BlockPos birch = base.up(1).east();

        plantTree(context, base);
        context.setBlockState(birch, Blocks.BIRCH_LOG.getDefaultState());

        TreeHarvester.fell(context.getWorld(), context.getAbsolutePos(base));

        context.expectBlock(Blocks.BIRCH_LOG, birch);

        context.complete();
    }

    /** A madeira derrubada entra no baú, e a colônia a conta. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_deposit")
    public void theWoodGoesIntoTheChest(TestContext context) {
        BlockPos base = new BlockPos(2, 2, 2);
        BlockPos chest = new BlockPos(5, 2, 2);

        plantTree(context, base);
        context.setBlockState(chest, Blocks.CHEST.getDefaultState());

        ServerWorld world = context.getWorld();

        int felled = TreeHarvester.fell(world, context.getAbsolutePos(base)).logs();

        ColonyPos chestPos =
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(chest));

        int leftOver = ChestDepositor.deposit(world, chestPos, Items.OAK_LOG, felled);

        context.assertTrue(leftOver == 0, "sobrou madeira sem lugar: " + leftOver);

        int stored = ChestInventoryReader
                .read(world, context.getAbsolutePos(chest))
                .amountOf(ResourceType.OAK_LOG);

        context.assertTrue(
                stored == felled,
                "derrubou " + felled + " e o baú guardou " + stored);

        context.complete();
    }

    /**
     * O aldeão anda até onde a colônia mandou.
     *
     * <p>É o bloqueio da Fase 8, e o motivo de existir a task no Brain: a
     * versão que chamava {@code startMovingTo} direto passava por todos os
     * outros testes desta classe e mesmo assim o lenhador nunca chegava à
     * árvore em jogo. Só um teste que **tique o mundo** com um aldeão
     * dentro pega isso — os de derrubada não tocam no cérebro dele.
     *
     * <p>O relógio é posto no horário de trabalho de propósito: fora
     * dele, a task deve mesmo ficar quieta, e o teste passaria por
     * engano.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_walk", tickLimit = 300)
    public void theVillagerWalksToWhereTheColonyAsked(TestContext context) {
        BlockPos start = new BlockPos(1, 2, 1);
        BlockPos target = new BlockPos(7, 2, 5);

        for (int x = 0; x <= 8; x++) {
            for (int z = 0; z <= 6; z++) {
                context.setBlockState(new BlockPos(x, 1, z), Blocks.DIRT.getDefaultState());
            }
        }

        Arena.holdWorkTime(context, Schedule.WORK_TIME);

        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, start);
        BlockPos absoluteTarget = context.getAbsolutePos(target);

        WorkTargets.set(villager.getUuid(), absoluteTarget);

        double startDistance = villager.getBlockPos().getSquaredDistance(absoluteTarget);

        context.runAtTick(200, () -> {
            double now = villager.getBlockPos().getSquaredDistance(absoluteTarget);

            context.assertTrue(
                    villager.getBrain().getOptionalRegisteredMemory(MemoryModuleType.WALK_TARGET)
                            .isPresent(),
                    "o Brain do aldeão não recebeu destino nenhum");

            context.assertTrue(
                    now < startDistance,
                    "o aldeão não se aproximou: saiu a " + startDistance + " e está a " + now);

            WorkTargets.clear(villager.getUuid());

            context.complete();
        });
    }

    // ----------------------------------------------------------------
    // Regra 2 — colher no tempo de um jogador com ferramenta de ferro
    // ----------------------------------------------------------------

    /**
     * O tronco leva meio segundo, que é o que um jogador leva.
     *
     * <p>Dez ticks: dureza 2, machado de ferro com velocidade 6, divisor
     * 30 do Vanilla. O número não está escrito no código — sai da
     * fórmula do jogo — e é aqui que se prova que sai certo.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_break_time")
    public void aLogTakesHalfASecondWithAnIronAxe(TestContext context) {
        BlockPos base = new BlockPos(2, 2, 2);

        plantTree(context, base);

        BlockPos absolute = context.getAbsolutePos(base);

        int ticks = BlockBreakTime.ticksFor(
                context.getWorld(),
                absolute,
                context.getWorld().getBlockState(absolute),
                Items.IRON_AXE);

        context.assertTrue(ticks == 10, "esperava 10 ticks por tronco, deu " + ticks);

        context.complete();
    }

    /**
     * A árvore não cai mais dentro de um tick.
     *
     * <p>É a Regra 2 pelo lado que interessa: nenhum bloco custa zero, e
     * a colheita inteira é uma soma de esperas. Antes de 2026-08-08 uma
     * árvore de seis troncos e oitenta folhas desaparecia no mesmo
     * instante — visível, errado, e um pico de custo dentro de um tick.
     *
     * <p>O piso era {@code >= 5} e caiu para o número de troncos em
     * 2026-09-15: a colheita deixou de levar a copa, por decisão do autor
     * — ver {@link #theCanopyComesDownWithTheTrunk} —, e o
     * cinco contava tronco mais folha. O que este caso afirma é o
     * <b>custo por bloco</b>, e não o tamanho do plano; amarrá-lo a um
     * número que a política mudou faria ele reprovar a decisão em vez do
     * defeito.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_break_cost")
    public void everyBlockOfTheHarvestCostsAtLeastOneTick(TestContext context) {
        BlockPos base = new BlockPos(2, 2, 2);

        plantTree(context, base);
        context.setBlockState(base.up(4), Blocks.OAK_LEAVES.getDefaultState());

        ServerWorld world = context.getWorld();

        TreeHarvester.Plan plan = TreeHarvester.plan(world, context.getAbsolutePos(base));

        context.assertTrue(
                plan.blocks().size() == plan.logs() && plan.logs() > 0,
                "o plano não é o tronco inteiro e só ele: blocos=" + plan.blocks().size()
                        + " troncos=" + plan.logs());

        for (BlockPos pos : plan.blocks()) {
            int ticks = BlockBreakTime.ticksFor(
                    world, pos, world.getBlockState(pos), Items.IRON_AXE);

            context.assertTrue(ticks >= 1, "bloco de graça em " + pos.toShortString());
        }

        context.complete();
    }

    /**
     * Um bloco de cada vez deixa o resto de pé.
     *
     * <p>É o que permite a colheita durar: quebrar o primeiro tronco não
     * pode levar os outros junto, senão a Regra 2 seria só uma espera
     * antes de a árvore sumir inteira.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_one_by_one")
    public void breakingOneBlockLeavesTheRestStanding(TestContext context) {
        BlockPos base = new BlockPos(2, 2, 2);

        plantTree(context, base);

        ServerWorld world = context.getWorld();

        TreeHarvester.Plan plan = TreeHarvester.plan(world, context.getAbsolutePos(base));

        TreeHarvester.breakOne(world, plan, plan.blocks().get(0));

        int standing = 0;

        for (int y = 0; y < 4; y++) {
            if (world.getBlockState(context.getAbsolutePos(base.up(y)))
                    .isOf(Blocks.OAK_LOG)) {

                standing++;
            }
        }

        context.assertTrue(standing == 3, "esperava 3 troncos de pé, ficaram " + standing);

        context.complete();
    }

    /**
     * O bloco que o jogador trocou não é quebrado.
     *
     * <p>Entre planejar e chegar num bloco passam-se dezenas de ticks, e
     * nesse meio-tempo o jogador pode ter posto uma tábua ali. Quebrar o
     * que estiver na posição sem perguntar seria quebrar a construção
     * dele — e o risco só existe porque a colheita passou a demorar.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_changed_world")
    public void aBlockReplacedMidHarvestIsLeftAlone(TestContext context) {
        BlockPos base = new BlockPos(2, 2, 2);
        BlockPos top = base.up(3);

        plantTree(context, base);

        ServerWorld world = context.getWorld();

        TreeHarvester.Plan plan = TreeHarvester.plan(world, context.getAbsolutePos(base));

        // O jogador troca o tronco de cima por tábua depois do plano.
        context.setBlockState(top, Blocks.OAK_PLANKS.getDefaultState());

        List<ItemStack> drops =
                TreeHarvester.breakOne(world, plan, context.getAbsolutePos(top));

        context.assertTrue(drops.isEmpty(), "colheu o que não era da árvore");
        context.expectBlock(Blocks.OAK_PLANKS, top);

        context.complete();
    }

    // ----------------------------------------------------------------
    // Regra 1 — colher até os baús encherem
    // ----------------------------------------------------------------

    /**
     * O espaço é do grupo, e não de um item.
     *
     * <p>Um baú com meia pilha de bétula tem espaço para madeira mesmo
     * que o próximo tronco seja de carvalho. Perguntar por um item só
     * faria a colônia enxergar menos espaço do que tem, e parar de colher
     * antes da hora.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_group_space")
    public void freeSpaceCountsAnyWood(TestContext context) {
        BlockPos chest = new BlockPos(2, 2, 2);

        context.setBlockState(chest, Blocks.CHEST.getDefaultState());

        ServerWorld world = context.getWorld();
        ColonyPos chestPos = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(chest));

        int empty = ChestDepositor.freeSpaceForGroup(world, chestPos, ResourceGroup.WOOD);

        context.assertTrue(empty > 0, "baú vazio devia ter espaço, tinha " + empty);

        // Meia pilha de bétula num slot: o espaço cai, mas o que sobrou
        // naquele slot continua contando como espaço de madeira.
        ChestDepositor.deposit(world, chestPos, Items.BIRCH_LOG, 32);

        int afterBirch = ChestDepositor.freeSpaceForGroup(world, chestPos, ResourceGroup.WOOD);

        context.assertTrue(
                afterBirch == empty - 32,
                "esperava " + (empty - 32) + " de espaço, deu " + afterBirch);

        context.complete();
    }

    /**
     * O que não é recurso da colônia não vira espaço.
     *
     * <p>Um slot ocupado por item do jogador não é espaço da colônia. Se
     * contasse, a meta seria maior que o baú e o lenhador colheria
     * madeira que não caberia — que é exatamente a perda que a Regra 1
     * veio evitar.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_foreign_space")
    public void anotherPlayersItemIsNotFreeSpace(TestContext context) {
        BlockPos chest = new BlockPos(2, 2, 2);

        context.setBlockState(chest, Blocks.CHEST.getDefaultState());

        ServerWorld world = context.getWorld();
        ColonyPos chestPos = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(chest));

        // O teto de três compartimentos por item (ADR-036 9) só aparece com
        // menos de três vazios: deixa-se três, e o diamante ocupa um.
        if (!(world.getBlockEntity(context.getAbsolutePos(chest)) instanceof ChestBlockEntity block)) {
            throw new AssertionError("o baú do cenário não existe");
        }

        for (int slot = 0; slot < block.size() - 3; slot++) {
            block.setStack(slot, new ItemStack(Items.DIRT, 64));
        }

        int empty = ChestDepositor.freeSpaceForGroup(world, chestPos, ResourceGroup.WOOD);

        ChestDepositor.deposit(world, chestPos, Items.DIAMOND, 1);

        int afterDiamond = ChestDepositor.freeSpaceForGroup(world, chestPos, ResourceGroup.WOOD);

        context.assertTrue(
                empty == 3 * 64 && afterDiamond == empty - 64,
                "o slot do jogador continuou contando como espaço: " + afterDiamond);

        context.complete();
    }

    /**
     * As duas regras juntas, num mundo que tica.
     *
     * <p>É o teste que os outros desta seção não substituem. Eles
     * verificam as peças — quanto tempo um bloco pede, um bloco por vez,
     * quanto cabe no baú — e todas podiam estar certas com o lenhador
     * parado, que foi exatamente o que aconteceu no bloqueio da Fase 8:
     * a versão que chamava {@code startMovingTo} passou por todos os
     * testes de derrubada e mesmo assim o aldeão nunca chegava à árvore.
     *
     * <p>Aqui a colônia tem tarefa, o lenhador tem baú, o aldeão está ao
     * pé da árvore e o servidor tica. O que se prova é o ritmo: aos
     * cinco ticks nenhum tronco caiu — porque o tronco pede dez —, e mais
     * adiante a árvore está no baú.
     *
     * <p>O relógio é posto no horário de trabalho de propósito: fora
     * dele o aldeão dorme, e o teste passaria por engano.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_continuous",
            tickLimit = 400)
    public void theHarvestTakesTimeAndEndsInTheChest(TestContext context) {
        assertWholeTreeHarvest(context, 4);
    }

    /** Colheita pela base: a copa fora do alcance não exige outra aproximação. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_continuous_the_lumberjack_finishes_a_tall_tree_without_leaving_its_base",
            tickLimit = 400)
    public void theLumberjackFinishesATallTreeWithoutLeavingItsBase(TestContext context) {
        assertWholeTreeHarvest(context, 8);
    }

    private void assertWholeTreeHarvest(TestContext context, int logCount) {
        BlockPos base = new BlockPos(4, 2, 4);
        BlockPos chest = new BlockPos(2, 2, 2);
        BlockPos stand = new BlockPos(3, 2, 4);

        Arena.floor(context, 8, 1, Blocks.STONE.getDefaultState());
        plantTree(context, base);
        for (int y = 4; y < logCount; y++) {
            context.setBlockState(base.up(y), Blocks.OAK_LOG.getDefaultState());
        }
        context.setBlockState(base.up(logCount - 1).north(), Blocks.OAK_LEAVES.getDefaultState());
        context.setBlockState(chest, Blocks.CHEST.getDefaultState());
        Arena.holdWorkTime(context, Schedule.WORK_TIME);

        ServerWorld world = context.getWorld();

        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, stand);
        villager.setBreedingAge(0);

        Colony colony = Colony.create(
                UUID.randomUUID(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(base)));

        VillageColonyMod.COLONIES.register(colony);

        ColonyFixture owned = ColonyFixture.create()
                .owning(colony)
                .owning(villager.getUuid());

        Worker worker = VillageColonyMod.WORKERS.register(villager.getUuid(), colony.id());
        worker.assign(ProfessionType.LUMBERJACK);

        WorkerEquipment.equip(context.getWorld(), List.of(worker));

        VillageColonyMod.STORAGES.register(WorkerStorage.of(
                villager.getUuid(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(chest))));

        Task task = VillageColonyMod.TASKS.create(
                colony.id(),
                TaskType.COLLECT_WOOD,
                TaskPriority.PRODUCTION,
                ResourceType.OAK_LOG,
                64);

        task.reserveFor(villager.getUuid());

        // Despacho: abre o trabalho. Daqui em diante quem age é o tick do
        // servidor, que é o que este teste quer exercitar.
        LumberjackWork.run(world, colony);

        int[] departuresDuringHarvest = { 0 };
        boolean[] wasOutside = { false };
        context.runAtEveryTick(() -> {
            int remaining = 0;
            for (int y = 0; y < logCount; y++) {
                if (world.getBlockState(context.getAbsolutePos(base.up(y))).isOf(Blocks.OAK_LOG)) {
                    remaining++;
                }
            }
            boolean outside = villager.squaredDistanceTo(
                    context.getAbsolutePos(base).toCenterPos()) > 16;
            if (remaining > 0 && remaining < logCount && outside && !wasOutside[0]) {
                departuresDuringHarvest[0]++;
            }
            wasOutside[0] = outside;
        });

        context.runAtTick(5, () -> {
            int standing = logsStanding(context, base);

            context.assertTrue(
                    standing == 4,
                    "aos 5 ticks o tronco não podia ter caído — de pé: " + standing);
        });

        context.runAtTick(320, () -> {
            int stored = ChestInventoryReader
                    .read(world, context.getAbsolutePos(chest))
                    .amountOf(ResourceType.OAK_LOG);

            try {
                context.assertTrue(logsStanding(context, base) == 0,
                        "o lenhador abandonou toras da árvore iniciada");
                for (int y = 0; y < logCount; y++) {
                    context.assertTrue(!world.getBlockState(context.getAbsolutePos(base.up(y)))
                                    .isOf(Blocks.OAK_LOG),
                            "tora abandonada na altura " + y);
                }
                // Depois da dele, ele pode colher a da arena vizinha, a até 16 blocos (Regra 741).
                context.assertTrue(stored >= logCount,
                        "todas as toras devem chegar ao baú, recebidas: " + stored);
                context.assertTrue(departuresDuringHarvest[0] == 0,
                        "o lenhador saiu do alcance antes de terminar: " + departuresDuringHarvest[0]);
            } finally {
                owned.cleanUp();
            }

            context.complete();
        });
    }

    /**
     * O guarda de travamento, enfim coberto — o E1 do grupo E.
     *
     * <p>Ele existe desde a TASK-050 e nunca teve teste: 2.400 ticks são
     * dois minutos de relógio contra uma bateria que roda em vinte e
     * cinco segundos. O autor autorizou encurtar o limite em 2026-08-15,
     * e é isso que este teste faz.
     *
     * <p>Prova as duas coisas que o guarda faz, e a segunda entrou com a
     * Regra 9: a tarefa volta para a fila, <b>e</b> a árvore é esquecida.
     * Sem a segunda, a busca reescolhe a mesma árvore no ciclo seguinte —
     * ela é a mais próxima, e a busca é determinística — e o lenhador
     * seguinte trava no mesmo lugar.
     *
     * <p>O lenhador começa ao lado da árvore, no alto de uma torre.
     * Depois de reservar o tronco, ele perde o acesso antes de cortar.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_stall_guard_the_stall_guard_returns_the_task_and_forgets_the_tree",
            tickLimit = 400)
    public void theStallGuardReturnsTheTaskAndForgetsTheTree(TestContext context) {
        // Alta o bastante para o pulo de 2 (Regra 159) não pôr o tronco ao alcance (LumberjackWork.REACH) do chão.
        BlockPos marooned = new BlockPos(4, 8, 4);
        BlockPos chest = new BlockPos(2, 2, 2);
        BlockPos stand = marooned.east().south();
        BlockPos below = new BlockPos(3, 2, 6);

        for (int x = 1; x <= 8; x++) {
            for (int z = 1; z <= 8; z++) {
                context.setBlockState(new BlockPos(x, 1, z), Blocks.STONE.getDefaultState());
            }
        }

        // Uma coluna isolada com a árvore e a plataforma de partida no topo.
        for (int y = 2; y <= 7; y++) {
            context.setBlockState(new BlockPos(4, y, 4), Blocks.STONE.getDefaultState());
        }

        context.setBlockState(stand.down(), Blocks.STONE.getDefaultState());
        context.setBlockState(stand, Blocks.AIR.getDefaultState());
        context.setBlockState(stand.up(), Blocks.AIR.getDefaultState());
        plantTree(context, marooned);

        context.setBlockState(chest, Blocks.CHEST.getDefaultState());
        Arena.holdWorkTime(context, Schedule.WORK_TIME);

        ServerWorld world = context.getWorld();

        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, stand);
        villager.setBreedingAge(0);
        BlockPos start = context.getAbsolutePos(stand);
        villager.refreshPositionAndAngles(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 0, 0);
        villager.setAiDisabled(true);

        Colony colony = Colony.create(
                UUID.randomUUID(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(marooned)));

        // A colônia deste teste NÃO entra em COLONIES, e isso é o
        // conserto do E20 — medido em 2026-08-26.
        //
        // O guarda sempre funcionou. A instrumentação de uma rodada
        // vermelha mostrou a tarefa voltando à fila no tique 61 e ficando
        // lá até o 240, com o job encerrado; no 260 ela aparecia RESERVED
        // de novo, com job novo. Quem a reservava era o ciclo longo:
        // `onServerTick` tem contador estático do processo, e a cada 600
        // ticks ele varre TODAS as colônias registradas — a fase em que
        // cada teste pega esse contador é arbitrária, e é daí que vinha a
        // alternância de uma rodada em quatro.
        //
        // A árvore marcada não era o alvo: a marca vale 6.000 ticks e
        // ainda estava de pé. O despacho achava OUTRA árvore — o raio de
        // busca alcança a arena dos testes vizinhos, que rodam
        // concorrentes.
        //
        // Nada aqui precisa do registro: `run` recebe a colônia na mão, e
        // `LumberjackWork` não tem uma única referência a COLONIES — o
        // `tick` percorre o próprio mapa de trabalhos. Registrar só punha
        // um segundo ator mexendo no que o teste mede.
        //
        // Ver Project-State.md §20.

        ColonyFixture owned = ColonyFixture.create()
                .owning(colony)
                .owning(villager.getUuid());

        Worker worker = VillageColonyMod.WORKERS.register(villager.getUuid(), colony.id());
        worker.assign(ProfessionType.LUMBERJACK);

        WorkerEquipment.equip(context.getWorld(), List.of(worker));

        VillageColonyMod.STORAGES.register(WorkerStorage.of(
                villager.getUuid(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(chest))));

        Task task = VillageColonyMod.TASKS.create(
                colony.id(),
                TaskType.COLLECT_WOOD,
                TaskPriority.PRODUCTION,
                ResourceType.OAK_LOG,
                64);

        task.reserveFor(villager.getUuid());

        // Sessenta ticks de horário de trabalho em vez de 2.400.
        TreeChoice.shortenStallLimitTo(60);

        // <b>E o que ele escreve no log entra no que se afirma</b> —
        // 2026-09-09, achado do gauntlet-verifier. Este teste provava que
        // a tarefa volta e que a árvore é esquecida, e nada provava o
        // NÚMERO da linha de desistência: ela imprimia a constante 2.400
        // em desistências separadas por 600 tiques, e a mesma frase saía
        // para os dois guardas.
        //
        // A afirmação tem de ser sobre o texto emitido, e não sobre os
        // construtores dele: o mutante que recria o defeito —
        // `TreeChoice.noProgress(TreeChoice.stallLimit)` nos dois pontos
        // de desistência — passa por cima de qualquer unitário de função
        // pura, porque erra no ARGUMENTO. Medido: com o mutante aplicado,
        // 681 unitários e 274 gametests passaram.
        Captured captured = Captured.attached();

        // Um appender que fica para trás contamina a bateria inteira, e
        // o `finally` lá embaixo só existe depois que o `runAtTick` foi
        // registrado — achado do gauntlet-verifier na iteração 2.
        try {
            LumberjackWork.run(world, colony);
        } catch (RuntimeException | Error failure) {
            captured.detach();

            throw failure;
        }

        boolean[] lostAccess = {false};
        context.runAtEveryTick(() -> {
            if (!lostAccess[0] && task.state() == TaskState.EXECUTING) {
                lostAccess[0] = true;
                context.setBlockState(stand.down(), Blocks.AIR.getDefaultState());
                BlockPos landing = context.getAbsolutePos(below);
                villager.refreshPositionAndAngles(landing.getX() + 0.5, landing.getY(), landing.getZ() + 0.5, 0, 0);
            }
        });

        context.runAtTick(300, () -> {
            TreeChoice.restoreStallLimit();

            try {
                context.assertTrue(lostAccess[0], "o lenhador não reservou a árvore antes de perder o acesso");
                context.assertTrue(
                        task.state() == TaskState.AVAILABLE,
                        "o guarda não devolveu a tarefa à fila — ela está em " + task.state());

                context.assertTrue(
                        task.executor().isEmpty(),
                        "a tarefa voltou à fila e continua com dono");

                // A segunda metade da Regra 9, que o javadoc acima
                // prometia desde sempre e ninguém conferia — 2026-08-26.
                //
                // Sem ela, a tarefa volta para a fila e a busca reescolhe
                // esta mesma árvore: ela é a mais próxima e a busca é
                // determinística. Trocaria de trabalhador, e não de
                // problema. Quem prova o filtro é
                // theTreeMarkedOutOfReachIsSkipped, que marca à mão; o
                // que faltava provar é que o guarda MARCA.
                context.assertTrue(
                        TreeMarks.isOutOfReach(world, context.getAbsolutePos(marooned)),
                        "o guarda devolveu a tarefa e não esqueceu a árvore de "
                                + marooned.toShortString()
                                + " — o substituto vai travar no mesmo lugar");
                // <b>Procurado pelo trabalhador, e não pelo sufixo da
                // frase</b> — achado do gauntlet-verifier na iteração 2.
                // Os lotes de gametest rodam concorrentes, e uma busca por
                // substring solta casaria com a linha de outro teste que
                // desistisse no mesmo instante. O identificador curto é o
                // do LumberjackReport, e não um recorte reescrito aqui.
                String said = captured.lineFor(villager.getUuid());

                context.assertTrue(
                        said != null,
                        "o lenhador desistiu sem escrever a linha de desistência");

                // O guarda que falou aqui é o de travamento, e ele fala
                // no tique seguinte ao limite: `++job.stalled > 60` sai
                // com 61. Sessenta é a CONSTANTE — se ela aparecer, a
                // linha voltou a imprimir o limite em vez do contador.
                context.assertTrue(
                        said.contains("made no progress for 61 work ticks"),
                        "a linha não trouxe o contador do guarda que falou: " + said);

                context.assertFalse(
                        said.contains("for 60 work ticks"),
                        "a linha voltou a imprimir a constante do limite: " + said);
            } finally {
                captured.detach();

                TreeMarks.forgetUnreachable();

                owned.cleanUp();
            }

            context.complete();
        });
    }

    /**
     * Quem está cortando não é expulso pelo guarda — 2026-09-12.
     *
     * <p><b>Relato do autor, em jogo:</b> <i>"o lenhador tem que cortar
     * todo o tronco das árvores sem deixar troncos da árvore sem cortar,
     * mesmo que não alcance"</i>. O log daquela sessão mostrou o mecanismo:
     * <i>"chopping — tree at 2428,67,-2056, 1 blocks away, block 38 of 180,
     * 20 logs so far"</i> e, no tique seguinte, <i>"has not moved a block
     * in 300 work ticks — wood task returned to the queue"</i>.
     *
     * <p><b>O que acontecia.</b> O {@code WorkStall} pergunta "o aldeão
     * saiu do bloco?" e dispara aos 300 tiques — e cortar árvore é ficar
     * parado. O lenhador era a única das seis profissões que não zerava
     * esse guarda ao agir sobre o alvo: construtor, fabricante, fazendeiro,
     * mineiro e pastor sempre zeraram. Ele era expulso no meio da árvore,
     * a desistência marcava o tronco como inalcançável, a copa decaía nos
     * 6.000 tiques de castigo, e o resto virava
     * {@code logs without a living canopy} — recusa definitiva. A madeira
     * da colônia ia embora tora por tora, e o construtor parava por falta
     * de {@code oak_log}.
     *
     * <p><b>O espelho de {@link #theStallGuardReturnsTheTaskAndForgetsTheTree}</b>,
     * e os dois precisam existir: aquele prova que o guarda pega quem está
     * travado, este que ele solta quem está trabalhando. Um guarda que
     * nunca fala e um que fala sempre erram de formas diferentes.
     *
     * <p><b>Ele supõe que esta árvore é um plano só</b>, e isso é
     * acoplamento — achado do {@code gauntlet-verifier} em 09-12. É verdade
     * sob o código de hoje, porque não há teto de colheita: os cinquenta
     * troncos entram num plano e o aldeão corta sem replanejar. Com um teto
     * de volta, a mesma árvore viraria vários planos, o
     * {@code TreeScanner} reancoraria no centro a cada um, e este caso cai
     * por renavegação — não por defeito do guarda. Quem reintroduzir teto de
     * qualquer forma precisa revisitar isto de propósito.
     *
     * <p>A árvore é larga em vez de alta porque a arena tem oito blocos de
     * altura: o tronco é percorrido por vizinhança, inclusive na diagonal,
     * então um bloco de toras com copa em cima é uma árvore de cinquenta
     * troncos que cabe aqui. São blocos suficientes para o corte ainda
     * estar em curso quando o guarda antigo falava.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_stall_guard_the_stall_guard_does_not_evict_a_lumberjack_who_is_chopping",
            tickLimit = 400)
    public void theStallGuardDoesNotEvictALumberjackWhoIsChopping(TestContext context) {
        BlockPos base = new BlockPos(3, 2, 3);
        BlockPos chest = new BlockPos(1, 2, 7);
        BlockPos stand = new BlockPos(2, 2, 2);

        for (int x = 1; x <= 8; x++) {
            for (int z = 1; z <= 8; z++) {
                context.setBlockState(new BlockPos(x, 1, z), Blocks.DIRT.getDefaultState());
            }
        }

        // Cinquenta troncos ligados em dois níveis, e a copa viva em cima:
        // árvore pela regra da copa, e grande o bastante para o corte
        // atravessar os 300 tiques do guarda de imobilidade.
        for (int x = 3; x <= 7; x++) {
            for (int z = 3; z <= 7; z++) {
                context.setBlockState(new BlockPos(x, 2, z), Blocks.OAK_LOG.getDefaultState());
                context.setBlockState(new BlockPos(x, 3, z), Blocks.OAK_LOG.getDefaultState());
                context.setBlockState(new BlockPos(x, 4, z), Blocks.OAK_LEAVES.getDefaultState());
            }
        }

        context.setBlockState(chest, Blocks.CHEST.getDefaultState());
        Arena.holdWorkTime(context, Schedule.WORK_TIME);

        ServerWorld world = context.getWorld();

        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, stand);
        villager.setBreedingAge(0);

        Colony colony = Colony.create(
                UUID.randomUUID(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(base)));

        // Fora de COLONIES, como o teste vizinho — ver o E20 lá.
        ColonyFixture owned = ColonyFixture.create()
                .owning(colony)
                .owning(villager.getUuid());

        Worker worker = VillageColonyMod.WORKERS.register(villager.getUuid(), colony.id());
        worker.assign(ProfessionType.LUMBERJACK);

        WorkerEquipment.equip(world, List.of(worker));

        VillageColonyMod.STORAGES.register(WorkerStorage.of(
                villager.getUuid(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(chest))));

        Task task = VillageColonyMod.TASKS.create(
                colony.id(),
                TaskType.COLLECT_WOOD,
                TaskPriority.PRODUCTION,
                ResourceType.OAK_LOG,
                64);

        task.reserveFor(villager.getUuid());

        LumberjackWork.run(world, colony);

        // Passados os 300 do guarda de imobilidade, com folga.
        context.runAtTick(340, () -> {
            try {
                // <b>A afirmação que pega o defeito.</b> Com o guarda
                // expulsando quem corta, a desistência marca o tronco — e é
                // a marca que condena a árvore, não a tarefa devolvida: ela
                // some da vida da colônia por 6.000 tiques e a copa decai
                // nesse tempo.
                context.assertFalse(
                        TreeMarks.isOutOfReach(world, context.getAbsolutePos(base)),
                        "a árvore que ele estava cortando foi marcada como inalcançável —"
                                + " o guarda expulsou quem estava trabalhando");

                context.assertFalse(
                        task.state() == TaskState.AVAILABLE,
                        "a tarefa voltou para a fila no meio do corte");
            } finally {
                TreeMarks.forgetUnreachable();

                owned.cleanUp();
            }

            context.complete();
        });
    }

    /**
     * O que o mod escreveu no log durante o teste.
     *
     * <p>Existe porque a única afirmação capaz de pegar o defeito de
     * 09-05 é sobre <b>o texto emitido</b>: o número errado entrava como
     * argumento, e argumento errado passa por qualquer teste que
     * exercite só a função que o formata.
     *
     * <p>Anexa-se ao logger do mod e sai no {@code finally} — um
     * appender esquecido acumularia linha de todos os testes seguintes
     * da bateria.
     */
    private static final class Captured extends AbstractAppender {

        private final List<String> lines = new ArrayList<>();

        /** Se o logger do mod já tinha configuração própria antes de o teste anexar. */
        private boolean ownConfigBefore;

        private Captured() {
            super("village-colony-gametest-capture", null, null, true, Property.EMPTY_ARRAY);
        }

        private static org.apache.logging.log4j.core.Logger modLogger() {
            return (org.apache.logging.log4j.core.Logger) LogManager.getLogger(VillageColonyMod.MOD_ID);
        }

        /**
         * Anexa ao logger do mod. Sem configuração própria, o log4j cria uma ao anexar, e ela não repassa ao
         * logger raiz: o resto da bateria ficava sem nenhuma linha do mod. A nova repassa, e sai no
         * {@link #detach()}.
         */
        static Captured attached() {
            Captured captured = new Captured();
            var logger = modLogger();
            var config = logger.getContext().getConfiguration();

            captured.ownConfigBefore = config.getLoggers().containsKey(VillageColonyMod.MOD_ID);
            captured.start();
            logger.addAppender(captured);
            if (!captured.ownConfigBefore) {
                config.getLoggerConfig(VillageColonyMod.MOD_ID).setAdditive(true);
                logger.getContext().updateLoggers();
            }

            return captured;
        }

        void detach() {
            var logger = modLogger();

            logger.removeAppender(this);
            if (!ownConfigBefore) {
                logger.getContext().getConfiguration().removeLogger(VillageColonyMod.MOD_ID);
                logger.getContext().updateLoggers();
            }
            stop();
        }

        @Override
        public void append(LogEvent event) {
            lines.add(event.getMessage().getFormattedMessage());
        }

        String lineFor(java.util.UUID workerId) {
            String who = LumberjackReport.shortId(workerId);

            for (String line : lines) {
                if (line.contains(who) && line.contains("wood task returned to the queue")) {
                    return line;
                }
            }

            return null;
        }
    }

    /**
     * A Regra 9: árvore fora de alcance sai da escolha.
     *
     * <p>O autor decidiu a leitura estreita em 2026-08-15 — só
     * navegação, o lenhador não põe nem tira bloco para chegar. Então a
     * árvore a que ele não chega deixa de ser alvo por um tempo, e ele
     * vai atrás de outra.
     *
     * <p>É o G2: em jogo, dois lenhadores passaram dezesseis minutos a
     * sete e nove blocos de uma árvore sem nunca chegar. A busca é
     * determinística a partir do centro, então a mais próxima era
     * escolhida de novo a cada ciclo — soltar a tarefa sem esquecer a
     * árvore trocava de trabalhador, não de problema.
     *
     * <p>Este teste marca a árvore de perto e prova o <b>filtro</b>: o
     * lenhador pula a marcada e derruba a outra. Quem marca em jogo é
     * {@code giveUp}, e essa metade a bateria não alcança — são 2.400
     * ticks contra vinte e cinco segundos, o E1 do grupo E.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_unreachable",
            tickLimit = 400)
    public void theTreeMarkedOutOfReachIsSkipped(TestContext context) {
        // As duas árvores ao alcance do braço, e o lenhador entre elas.
        // Sem caminhada de propósito: o que este teste mede é a escolha
        // da busca, e uma caminhada de nove blocos mediria a navegação
        // junto — foi assim que a primeira versão dele ficou instável.
        BlockPos near = new BlockPos(4, 2, 4);
        BlockPos far = new BlockPos(6, 2, 4);
        BlockPos chest = new BlockPos(2, 2, 2);
        BlockPos stand = new BlockPos(5, 2, 5);

        for (int x = 1; x <= 8; x++) {
            for (int z = 1; z <= 8; z++) {
                context.setBlockState(new BlockPos(x, 1, z), Blocks.STONE.getDefaultState());
            }
        }

        plantTree(context, near);
        plantTree(context, far);

        context.setBlockState(chest, Blocks.CHEST.getDefaultState());
        Arena.holdWorkTime(context, Schedule.WORK_TIME);

        ServerWorld world = context.getWorld();

        // A de perto está fora de alcance, e a busca tem de pular por
        // cima dela em vez de escolhê-la por ser a mais próxima.
        TreeMarks.markUnreachable(world, context.getAbsolutePos(near));

        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, stand);
        villager.setBreedingAge(0);

        Colony colony = Colony.create(
                UUID.randomUUID(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(near)));

        VillageColonyMod.COLONIES.register(colony);

        ColonyFixture owned = ColonyFixture.create()
                .owning(colony)
                .owning(villager.getUuid());

        Worker worker = VillageColonyMod.WORKERS.register(villager.getUuid(), colony.id());
        worker.assign(ProfessionType.LUMBERJACK);

        WorkerEquipment.equip(context.getWorld(), List.of(worker));

        VillageColonyMod.STORAGES.register(WorkerStorage.of(
                villager.getUuid(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(chest))));

        Task task = VillageColonyMod.TASKS.create(
                colony.id(),
                TaskType.COLLECT_WOOD,
                TaskPriority.PRODUCTION,
                ResourceType.OAK_LOG,
                64);

        task.reserveFor(villager.getUuid());

        LumberjackWork.run(world, colony);

        context.runAtTick(360, () -> {
            try {
                context.assertTrue(
                        logsStanding(context, near) == 4,
                        "a árvore marcada fora de alcance foi derrubada assim mesmo");

                context.assertTrue(
                        logsStanding(context, far) < 4,
                        "o lenhador pulou a marcada e não foi atrás de nenhuma outra");
            } finally {
                // As áreas de teste são reaproveitadas, e a marca dura 6.000
                // ticks: deixá-la aqui faria o teste seguinte encontrar uma
                // árvore boa marcada como fora de alcance.
                TreeMarks.forgetUnreachable();

                owned.cleanUp();
            }

            context.complete();
        });
    }

    /**
     * A regra do autor: o lenhador sempre planta onde cortou.
     *
     * <p>{@code fellingReplantsASapling} já provava a muda, mas pela
     * porta de {@code TreeHarvester.fell} — a que derruba tudo num tick.
     * Em jogo quem derruba é o trabalhador, tick a tick, e o replantio
     * dele mora noutro lugar: em {@code startNextTree}, quando ele vai
     * procurar a árvore seguinte.
     *
     * <p>É a mesma distância entre teste e jogo que custou o E14 — lá o
     * teste criava a tarefa à mão e a colônia nunca a criava. A pergunta
     * não é "o replantio funciona?", é <em>"quem planta esta muda, em
     * jogo?"</em>.
     *
     * <p>Aqui a árvore desce pelas mãos do lenhador, e a muda tem de
     * estar no lugar da base ao fim.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_worker_replant",
            tickLimit = 400)
    public void theLumberjackPlantsWhereHeCut(TestContext context) {
        BlockPos base = new BlockPos(4, 2, 4);
        BlockPos chest = new BlockPos(2, 2, 2);
        BlockPos stand = new BlockPos(3, 2, 4);

        Arena.floor(context, 8, 1, Blocks.STONE.getDefaultState());
        plantTree(context, base);
        context.setBlockState(chest, Blocks.CHEST.getDefaultState());
        Arena.holdWorkTime(context, Schedule.WORK_TIME);

        ServerWorld world = context.getWorld();

        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, stand);
        villager.setBreedingAge(0);

        Colony colony = Colony.create(
                UUID.randomUUID(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(base)));

        VillageColonyMod.COLONIES.register(colony);
        // Este teste prova o replantio, que não vale no centro da vila (Regra 524): a colônia dele não tem centro limpo.
        com.villagecolony.fabric.work.TreeOrdersTestHooks.withoutCenter(colony.id());

        ColonyFixture owned = ColonyFixture.create()
                .owning(colony)
                .owning(villager.getUuid());

        Worker worker = VillageColonyMod.WORKERS.register(villager.getUuid(), colony.id());
        worker.assign(ProfessionType.LUMBERJACK);

        WorkerEquipment.equip(context.getWorld(), List.of(worker));

        VillageColonyMod.STORAGES.register(WorkerStorage.of(
                villager.getUuid(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(chest))));

        Task task = VillageColonyMod.TASKS.create(
                colony.id(),
                TaskType.COLLECT_WOOD,
                TaskPriority.PRODUCTION,
                ResourceType.OAK_LOG,
                64);

        task.reserveFor(villager.getUuid());

        LumberjackWork.run(world, colony);

        context.runAtTick(320, () -> {
            try {
                context.expectBlock(Blocks.OAK_SAPLING, base);
            } finally {
                owned.cleanUp();
            }

            context.complete();
        });
    }

    /**
     * E planta mesmo quando o trabalho acaba junto com a árvore.
     *
     * <p>O replantio é preguiçoso: acontece quando o lenhador procura a
     * próxima árvore, e não quando o último tronco cai. Quem perdesse o
     * trabalho entre uma coisa e outra deixava o toco pelado.
     *
     * <p>Aqui a tarefa é cancelada com a árvore já no chão. O trabalho
     * morre no tick seguinte sem nunca chegar a {@code startNextTree} —
     * e a muda tem de entrar mesmo assim, que é o que
     * {@code closePlan} passou a garantir.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_replant_on_close",
            tickLimit = 400)
    public void theSaplingGoesInEvenWhenTheTaskDiesWithTheTree(TestContext context) {
        BlockPos base = new BlockPos(4, 2, 4);
        BlockPos chest = new BlockPos(2, 2, 2);
        BlockPos stand = new BlockPos(3, 2, 4);

        Arena.floor(context, 8, 1, Blocks.STONE.getDefaultState());
        plantTree(context, base);
        context.setBlockState(chest, Blocks.CHEST.getDefaultState());
        Arena.holdWorkTime(context, Schedule.WORK_TIME);

        ServerWorld world = context.getWorld();

        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, stand);
        villager.setBreedingAge(0);

        Colony colony = Colony.create(
                UUID.randomUUID(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(base)));

        VillageColonyMod.COLONIES.register(colony);
        // Este teste prova o replantio, que não vale no centro da vila (Regra 524): a colônia dele não tem centro limpo.
        com.villagecolony.fabric.work.TreeOrdersTestHooks.withoutCenter(colony.id());

        ColonyFixture owned = ColonyFixture.create()
                .owning(colony)
                .owning(villager.getUuid());

        Worker worker = VillageColonyMod.WORKERS.register(villager.getUuid(), colony.id());
        worker.assign(ProfessionType.LUMBERJACK);

        WorkerEquipment.equip(context.getWorld(), List.of(worker));

        VillageColonyMod.STORAGES.register(WorkerStorage.of(
                villager.getUuid(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(chest))));

        Task task = VillageColonyMod.TASKS.create(
                colony.id(),
                TaskType.COLLECT_WOOD,
                TaskPriority.PRODUCTION,
                ResourceType.OAK_LOG,
                64);

        task.reserveFor(villager.getUuid());

        LumberjackWork.run(world, colony);

        // A janela é de um tick: o último tronco cai num tick e
        // startNextTree replanta no seguinte. Um `runAtTick` fixo cai
        // depois dela — foi assim que a primeira versão deste teste
        // passou com a correção revertida, que é o E2 de novo.
        //
        // Então observa-se todo tick e cancela-se no primeiro em que a
        // árvore está no chão. Aí o trabalho morre sem nunca chegar a
        // startNextTree, que é o caso que closePlan cobre.
        boolean[] cancelled = {false};
        int[] cancelledAt = {0};

        for (int tick = 1; tick <= 320; tick++) {
            int now = tick;

            context.runAtTick(tick, () -> {
                if (cancelled[0] || logsStanding(context, base) > 0) {
                    return;
                }

                task.cancel();

                cancelled[0] = true;
                cancelledAt[0] = now;
            });
        }

        context.runAtTick(340, () -> {
            try {
                context.assertTrue(
                        cancelled[0],
                        "a árvore não chegou ao chão em 320 ticks — o teste não chegou a exercitar"
                                + " o que pretende");

                context.assertTrue(
                        logsStanding(context, base) == 0,
                        "a árvore precisava estar no chão");

                context.expectBlock(Blocks.OAK_SAPLING, base);
            } finally {
                owned.cleanUp();
            }

            context.complete();
        });
    }

    /**
     * Dois lenhadores, duas árvores.
     *
     * <p>A busca parte sempre do centro da colônia e é determinística:
     * sem reserva, os dois recebem a mesma árvore, um só a derruba e o
     * outro fica ao lado de um toco. É o defeito que nasceu no instante
     * em que a colônia passou a abrir uma tarefa por trabalhador.
     *
     * <p>Dois ticks porque a varredura por árvore tem orçamento de uma
     * por tick no servidor inteiro — é o teto que impede o trabalho
     * contínuo de virar varredura contínua.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_two_workers",
            tickLimit = 200)
    public void twoLumberjacksDoNotShareATree(TestContext context) {
        BlockPos first = new BlockPos(2, 2, 2);
        BlockPos second = new BlockPos(6, 2, 6);

        Arena.floor(context, 8, 1, Blocks.STONE.getDefaultState());
        plantTree(context, first);
        plantTree(context, second);
        Arena.holdWorkTime(context, Schedule.WORK_TIME);

        ServerWorld world = context.getWorld();

        Colony colony = Colony.create(
                UUID.randomUUID(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(first)));

        VillageColonyMod.COLONIES.register(colony);

        ColonyFixture owned = ColonyFixture.create().owning(colony);

        for (int i = 0; i < 2; i++) {
            BlockPos chest = new BlockPos(1, 2, 4 + i);

            context.setBlockState(chest, Blocks.CHEST.getDefaultState());

            VillagerEntity villager = context.spawnEntity(
                    EntityType.VILLAGER, new BlockPos(4, 2, 4));
            villager.setBreedingAge(0);
            villager.setOnGround(true);

            owned.owning(villager.getUuid());

            Worker worker = VillageColonyMod.WORKERS.register(villager.getUuid(), colony.id());
            worker.assign(ProfessionType.LUMBERJACK);

            WorkerEquipment.equip(context.getWorld(), List.of(worker));

            VillageColonyMod.STORAGES.register(WorkerStorage.of(
                    villager.getUuid(),
                    MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(chest))));

            Task task = VillageColonyMod.TASKS.create(
                    colony.id(),
                    TaskType.COLLECT_WOOD,
                    TaskPriority.PRODUCTION,
                    ResourceType.OAK_LOG,
                    32);

            task.reserveFor(villager.getUuid());
        }

        LumberjackWork.run(world, colony);

        context.runAtTick(4, () -> {
            List<BlockPos> working = LumberjackWork.blocksInProgress(colony.id());

            try {
                context.assertTrue(
                        working.size() == 2,
                        "esperava dois lenhadores com árvore, foram " + working.size());

                context.assertTrue(
                        !working.get(0).equals(working.get(1)),
                        "os dois pegaram o mesmo tronco: " + working.get(0).toShortString());

                // E são de árvores diferentes, não dois troncos da mesma.
                int firstColumn = 0;

                for (BlockPos pos : working) {
                    if (pos.getX() == context.getAbsolutePos(first).getX()
                            && pos.getZ() == context.getAbsolutePos(first).getZ()) {

                        firstColumn++;
                    }
                }

                context.assertTrue(
                        firstColumn == 1,
                        "os dois foram para a mesma árvore: " + firstColumn + " na primeira");
            } finally {
                owned.cleanUp();
            }

            context.complete();
        });
    }

    /** Quantos troncos da árvore ainda estão de pé. */
    private static int logsStanding(TestContext context, BlockPos base) {
        int standing = 0;

        for (int y = 0; y < 4; y++) {
            if (context.getWorld().getBlockState(context.getAbsolutePos(base.up(y)))
                    .isOf(Blocks.OAK_LOG)) {

                standing++;
            }
        }

        return standing;
    }


    /**
     * A busca acha a árvore que está ao alcance.
     *
     * <p>O raio de 64 é o do jogo; aqui a árvore está a poucos blocos, e
     * o que se verifica é que a varredura por colunas a encontra.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_search")
    public void theSearchFindsATreeNearby(TestContext context) {
        BlockPos base = new BlockPos(4, 2, 4);
        BlockPos center = new BlockPos(1, 2, 1);

        plantTree(context, base);

        boolean found = TreeScanner.findNearestLog(
                        context.getWorld(), context.getAbsolutePos(center), 16)
                .isPresent();

        context.assertTrue(found, "a árvore ao lado não foi encontrada");

        context.complete();
    }

    /**
     * Construção perto não prende o lenhador.
     *
     * <p>É o defeito que a regra da copa criou e que o log de 2026-08-13
     * mostrou: a vila de {@code 1109,730} passou dezesseis minutos em
     * horário de trabalho, com dois lenhadores, sem derrubar nada — e com
     * floresta ao alcance.
     *
     * <p>A causa é a busca ser determinística a partir do centro. O
     * tronco mais próximo era construção; a regra da copa devolvia plano
     * vazio; a busca recomeçava do centro no ciclo seguinte e achava o
     * mesmo tronco. Para sempre, sem uma linha de log dizendo o quê.
     *
     * <p>O teste põe a construção mais perto que a árvore, que é
     * exatamente a ordem que trava. Sem a correção, nada é derrubado.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_stuck_on_build",
            tickLimit = 400)
    public void aBuildingNearTheCenterDoesNotTrapTheSearch(TestContext context) {
        BlockPos center = new BlockPos(1, 2, 1);
        BlockPos pillar = new BlockPos(2, 2, 2);
        BlockPos tree = new BlockPos(6, 2, 6);

        Arena.floor(context, 8, 1, Blocks.STONE.getDefaultState());

        // O pilar é construção: tronco sem copa, e alto o bastante para
        // continuar recusado depois do BARE_TRUNK_LIMIT de 2026-09-15 —
        // com 3 troncos ele viraria o toco de floresta que o autor mandou
        // derrubar, e o teste deixaria de exercitar a busca travada. Fica
        // entre o centro e a árvore, e a busca chega nele primeiro.
        raiseLogs(context, pillar, 12);

        plantTree(context, tree);

        BlockPos chest = new BlockPos(1, 2, 3);

        context.setBlockState(chest, Blocks.CHEST.getDefaultState());
        Arena.holdWorkTime(context, Schedule.WORK_TIME);

        ServerWorld world = context.getWorld();

        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, new BlockPos(5, 2, 5));
        villager.setBreedingAge(0);

        Colony colony = Colony.create(
                UUID.randomUUID(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(center)));

        VillageColonyMod.COLONIES.register(colony);

        ColonyFixture owned = ColonyFixture.create()
                .owning(colony)
                .owning(villager.getUuid());

        Worker worker = VillageColonyMod.WORKERS.register(villager.getUuid(), colony.id());
        worker.assign(ProfessionType.LUMBERJACK);

        WorkerEquipment.equip(context.getWorld(), List.of(worker));

        VillageColonyMod.STORAGES.register(WorkerStorage.of(
                villager.getUuid(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(chest))));

        Task task = VillageColonyMod.TASKS.create(
                colony.id(),
                TaskType.COLLECT_WOOD,
                TaskPriority.PRODUCTION,
                ResourceType.OAK_LOG,
                32);

        task.reserveFor(villager.getUuid());

        LumberjackWork.run(world, colony);

        context.runAtTick(30, () -> {
            List<BlockPos> working = LumberjackWork.blocksInProgress(colony.id());

            try {
                context.assertTrue(
                        !working.isEmpty(),
                        "o lenhador ficou preso na construção e nunca achou a árvore");

                BlockPos absoluteTree = context.getAbsolutePos(tree);

                context.assertTrue(
                        working.get(0).getX() == absoluteTree.getX()
                                && working.get(0).getZ() == absoluteTree.getZ(),
                        "o lenhador foi para " + working.get(0).toShortString()
                                + ", que não é a árvore");

                // E a construção continua de pé, que é a outra metade.
                for (int y = 0; y < 3; y++) {
                    context.expectBlock(Blocks.OAK_LOG, pillar.up(y));
                }
            } finally {
                owned.cleanUp();
            }

            context.complete();
        });
    }

    /**
     * A busca continua de onde parou, e depois volta ao centro.
     *
     * <p>O teto de mil e vinte e quatro colunas acaba no anel dezesseis.
     * Até 2026-08-12 toda busca recomeçava do centro, então o raio de 64
     * era decorativo: a colônia de {@code 1109,730} passou uma sessão
     * inteira sem achar árvore porque a floresta dela começa depois do
     * décimo sexto bloco, e a busca morria no mesmo lugar todo ciclo.
     *
     * <p>O que este teste exige é a consequência, não o cursor: uma
     * árvore plantada perto **depois** da primeira busca não é vista na
     * segunda — sinal de que ela está longe, continuando — e volta a ser
     * vista quando a varredura completa a volta e o cursor zera.
     *
     * <p>O filtro por coluna existe para que árvore de outra estrutura de
     * teste, dentro do raio, não responda pela nossa.
     */
    /**
     * Uma varredura serve várias árvores — A-2, 2026-10-02 (o lenhador ficava
     * 66% do tempo procurando). Depois da primeira busca, uma tora nova é posta
     * mais perto do centro: a varredura do zero a acharia primeiro, o índice
     * devolve a que já tinha visto.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_search_index_one_sweep_serves_the_next_trees_from_the_index")
    public void oneSweepServesTheNextTreesFromTheIndex(TestContext context) {
        BlockPos center = context.getAbsolutePos(new BlockPos(1, 2, 1));
        BlockPos near = new BlockPos(4, 2, 1);
        BlockPos middle = new BlockPos(7, 2, 1);
        BlockPos closer = new BlockPos(2, 2, 1);
        java.util.Set<BlockPos> ours = new java.util.HashSet<>();
        java.util.Set<BlockPos> given = new java.util.HashSet<>();

        TreeScanner.clearAll();

        for (BlockPos log : new BlockPos[] {near, middle}) {
            context.setBlockState(log, net.minecraft.block.Blocks.OAK_LOG.getDefaultState());
            // Árvore tem folha natural no alto (Regra 256).
            context.setBlockState(log.up(), net.minecraft.block.Blocks.OAK_LEAVES.getDefaultState());
            ours.add(context.getAbsolutePos(log));
        }

        ServerWorld world = context.getWorld();
        java.util.function.Predicate<BlockPos> accepts = pos -> ours.contains(pos) && !given.contains(pos);

        BlockPos first = TreeScanner.findNearestLog(world, center, 12, accepts).orElse(null);

        context.assertTrue(context.getAbsolutePos(near).equals(first), "a primeira devia ser a mais perto: " + first);
        given.add(first);

        // Nova, e mais perto que a do índice.
        context.setBlockState(closer, net.minecraft.block.Blocks.OAK_LOG.getDefaultState());
        context.setBlockState(closer.up(), net.minecraft.block.Blocks.OAK_LEAVES.getDefaultState());
        ours.add(context.getAbsolutePos(closer));

        BlockPos second = TreeScanner.findNearestLog(world, center, 12, accepts).orElse(null);

        context.assertTrue(context.getAbsolutePos(middle).equals(second),
                "a segunda devia sair do índice (a do meio), sem varrer de novo: " + second);
        given.add(second);

        BlockPos third = TreeScanner.findNearestLog(world, center, 12, accepts).orElse(null);

        context.assertTrue(context.getAbsolutePos(closer).equals(third),
                "com o índice vazio a varredura volta e acha a nova: " + third);

        TreeScanner.clearAll();
        context.complete();
    }

    /**
     * Uma floresta densa nao faz a busca gastar o restante do orcamento depois
     * de encher um lote util do indice. O Spark de 2026-10-03 mostrou a busca
     * consumindo 62% do tempo do mod mesmo com o lenhador produtivo.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_search_index_a_dense_forest_stops_the_sweep_after_a_useful_indexed_batch")
    public void aDenseForestStopsTheSweepAfterAUsefulIndexedBatch(TestContext context) {
        BlockPos relativeCenter = new BlockPos(8, 2, 8);
        BlockPos center = context.getAbsolutePos(relativeCenter);
        int planted = 0;

        TreeScanner.clearAll();

        for (int ring = 1; ring <= 4 && planted < 30; ring++) {
            for (int dx = -ring; dx <= ring && planted < 30; dx++) {
                for (int dz = -ring; dz <= ring && planted < 30; dz++) {
                    if (Math.abs(dx) != ring && Math.abs(dz) != ring) {
                        continue;
                    }

                    context.setBlockState(
                            relativeCenter.add(dx, 0, dz),
                            net.minecraft.block.Blocks.OAK_LOG.getDefaultState());
                    // Árvore tem folha natural no alto (Regra 256).
                    context.setBlockState(relativeCenter.add(dx, 1, dz),
                            net.minecraft.block.Blocks.OAK_LEAVES.getDefaultState());
                    planted++;
                }
            }
        }

        int[] accepted = {0};

        BlockPos first = TreeScanner.findNearestLog(
                context.getWorld(), center, 6, log -> {
                    accepted[0]++;
                    return true;
                }).orElse(null);

        context.assertTrue(first != null, "a floresta densa nao devolveu arvore");
        context.assertTrue(
                accepted[0] == 17,
                "a busca continuou depois de separar 16 proximas arvores: viu "
                        + accepted[0]);

        TreeScanner.clearAll();
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_search_cursor")
    public void theSearchMovesOutwardAndComesBack(TestContext context) {
        BlockPos base = new BlockPos(4, 2, 4);
        BlockPos center = context.getAbsolutePos(new BlockPos(2, 2, 2));
        BlockPos trunk = context.getAbsolutePos(base);

        TreeScanner.clearAll();

        java.util.function.Predicate<BlockPos> onlyOurs =
                pos -> pos.getX() == trunk.getX() && pos.getZ() == trunk.getZ();

        ServerWorld world = context.getWorld();

        context.assertTrue(
                TreeScanner.findNearestLog(world, center, 24, onlyOurs).isEmpty(),
                "achou a nossa árvore antes de ela existir");

        plantTree(context, base);

        context.assertTrue(
                TreeScanner.findNearestLog(world, center, 24, onlyOurs).isEmpty(),
                "a busca recomeçou do centro em vez de continuar de onde parou");

        boolean found = false;

        for (int attempt = 0; attempt < 10 && !found; attempt++) {
            found = TreeScanner.findNearestLog(world, center, 24, onlyOurs).isPresent();
        }

        context.assertTrue(found, "a busca deu a volta e não voltou a olhar perto");

        TreeScanner.clearAll();

        context.complete();
    }

    /**
     * Baú assoreado transborda para a colônia — não destrói a colheita.
     *
     * <p>O mundo que a sessão de 2026-09-04 mostrou, e que nenhum teste
     * desta classe modelava. A folha derruba vara, maçã e muda; nenhuma
     * delas é de um {@code ResourceGroup}, e nada no mod as retira de baú
     * nenhum — a muda replantada vem do mundo, não do baú. Cada uma
     * ocupa um slot para sempre, e o espaço do baú do lenhador só desce.
     *
     * <p>Ao chegar a zero o lenhador morre em definitivo. A sessão
     * mediu: cinquenta e nove ciclos seguidos de {@code filled the chest
     * — 0 logs collected, 0 more would fit}, vinte e quatro troncos
     * destruídos no meio da colheita, e a obra parada vinte ciclos
     * esperando a madeira que ele não entregava mais.
     *
     * <p>A regra do conserto é a que a retirada já segue desde
     * 2026-08-14: o baú do próprio primeiro, qualquer baú da colônia
     * depois. Transbordar não muda o assoreamento de lugar porque o
     * tronco tem consumidor em todo baú — o fabricante retira de todos —,
     * e a vara não tem em nenhum.
     *
     * <p>O assoreamento aqui é de vara, que é o que a árvore dá. Assorear
     * com diamante contaria outra história — a do item do jogador, que a
     * Regra 1 trata de propósito de outro jeito, e que
     * {@code anotherPlayersItemIsNotFreeSpace} já fixa.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_silted_chest",
            tickLimit = 400)
    public void theSiltedChestDoesNotFillAnotherProfessionChest(TestContext context) {
        BlockPos base = new BlockPos(4, 2, 4);
        BlockPos own = new BlockPos(2, 2, 2);
        BlockPos spare = new BlockPos(2, 2, 6);
        BlockPos stand = new BlockPos(3, 2, 4);

        plantTree(context, base);
        context.setBlockState(own, Blocks.CHEST.getDefaultState());
        context.setBlockState(spare, Blocks.CHEST.getDefaultState());
        Arena.holdWorkTime(context, Schedule.WORK_TIME);

        ServerWorld world = context.getWorld();

        ColonyPos ownChest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(own));
        ColonyPos spareChest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(spare));

        // Vinte e sete slots de vara: o assoreamento da sessão, no ponto
        // em que ele mata o lenhador.
        TestChests.fillEmptySlots(world, ownChest, Items.STICK);

        context.assertTrue(
                ChestDepositor.freeSpaceForGroup(world, ownChest, ResourceGroup.WOOD) == 0,
                "o baú do lenhador devia estar sem espaço de madeira para o teste valer");

        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, stand);
        villager.setBreedingAge(0);

        Colony colony = Colony.create(
                UUID.randomUUID(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(base)));

        VillageColonyMod.COLONIES.register(colony);

        UUID neighbour = UUID.randomUUID();

        ColonyFixture owned = ColonyFixture.create()
                .owning(colony)
                .owning(villager.getUuid())
                .owning(neighbour);

        VillageColonyMod.WORKERS.register(villager.getUuid(), colony.id())
                .assign(ProfessionType.LUMBERJACK);

                WorkerEquipment.equip(context.getWorld(), List.of());

        VillageColonyMod.STORAGES.register(WorkerStorage.of(villager.getUuid(), ownChest));

        // O vizinho existe para ter baú, e o baú é o ponto: a colônia tem
        // espaço, só não no baú deste lenhador.
        VillageColonyMod.WORKERS.register(neighbour, colony.id())
                .assign(ProfessionType.CARPENTER);

        VillageColonyMod.STORAGES.register(WorkerStorage.of(neighbour, spareChest));

        Task task = VillageColonyMod.TASKS.create(
                colony.id(),
                TaskType.COLLECT_WOOD,
                TaskPriority.PRODUCTION,
                ResourceType.OAK_LOG,
                64);

        task.reserveFor(villager.getUuid());

        LumberjackWork.run(world, colony);

        context.runAtTick(320, () -> {
            int spilled = ChestInventoryReader
                    .read(world, context.getAbsolutePos(spare))
                    .amountOf(ResourceType.OAK_LOG);

            int standing = logsStanding(context, base);

            try {
                context.assertTrue(
                        standing == 4,
                        "o lenhador derrubou a árvore apesar do baú pessoal cheio: " + standing);

                context.assertTrue(
                        spilled == 0,
                        "a produção do lenhador contaminou o baú de outra profissão: " + spilled);
            } finally {
                owned.cleanUp();
            }

            context.complete();
        });
    }

    /**
     * O contrato do transbordo, sem mundo ticando.
     *
     * <p>O teste de cima prova o comportamento; este prova a conta, que é
     * onde um erro de um item se esconde. Baú cheio devolve o que não
     * coube ao próximo da lista, e só o que não couber em nenhum volta
     * como sobra — que é o número que o chamador usa para decidir se
     * houve perda.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_spill_contract")
    public void theColonyChestsTakeWhatTheOwnChestCannot(TestContext context) {
        BlockPos full = new BlockPos(2, 2, 2);
        BlockPos free = new BlockPos(2, 2, 4);

        context.setBlockState(full, Blocks.CHEST.getDefaultState());
        context.setBlockState(free, Blocks.CHEST.getDefaultState());

        ServerWorld world = context.getWorld();

        ColonyPos fullChest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(full));
        ColonyPos freeChest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(free));

        TestChests.fillEmptySlots(world, fullChest, Items.STICK);

        int leftOver = ColonyChests.deposit(
                world, List.of(fullChest, freeChest), Items.OAK_LOG, 10);

        context.assertTrue(leftOver == 0, "sobrou " + leftOver + " com baú livre na lista");

        int stored = ChestInventoryReader
                .read(world, context.getAbsolutePos(free))
                .amountOf(ResourceType.OAK_LOG);

        context.assertTrue(stored == 10, "esperava 10 no baú livre, deu " + stored);

        // Sem baú livre na lista, a sobra é o total: nada some em silêncio.
        int allLost = ColonyChests.deposit(world, List.of(fullChest), Items.OAK_LOG, 7);

        context.assertTrue(allLost == 7, "esperava sobra de 7, deu " + allLost);

        context.complete();
    }

    /**
     * <b>O castigo vale para o tronco inteiro, e não só para a base</b> —
     * 2026-09-05, e é o que fazia a Regra 9 não valer nada em jogo.
     *
     * <p>O filtro da busca pergunta por <b>cada bloco de tronco</b> — o
     * {@code TreeScanner} varre logs, não árvores —, e a marca ficava num
     * bloco só. O scanner achava o log um bloco acima da base, que não
     * estava marcado, e devolvia a mesma árvore: a contagem subia porque
     * a base é a mesma, e o prazo nunca mordia.
     *
     * <p>A sessão de 2026-09-05 mediu o preço. A árvore de
     * {@code 1460, 63, 79} foi recusada <b>sete vezes em três minutos</b>,
     * uma por ciclo da colônia, cada volta custando os 300 tiques do
     * guarda de imobilidade:
     *
     * <pre>
     * 10:01:03  refused 1 times
     * 10:01:30  refused 2 times
     * 10:02:00  refused 3 times
     * </pre>
     *
     * <p>Trinta segundos entre uma e outra, com um castigo de 6.000
     * tiques declarado no log. Os dois lenhadores da vila terminaram
     * cinco árvores em meia hora.
     *
     * <p>O {@code TreeMarks.reject} nunca teve esse defeito — ele sempre
     * marcou o grupo inteiro —, e é de lá que a forma veio.
     *
     * <p>Rodado contra a correção desligada: a base fica marcada e o
     * bloco de cima não, que é o buraco por onde a busca voltava.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_trunk_mark",
            tickLimit = 20)
    public void theWholeTrunkIsHeldOutAndNotOnlyItsBase(TestContext context) {
        BlockPos base = new BlockPos(4, 2, 4);

        plantTree(context, base);

        ServerWorld world = context.getWorld();

        TreeMarks.markUnreachable(world, context.getAbsolutePos(base));

        context.assertTrue(
                TreeMarks.isOutOfReach(world, context.getAbsolutePos(base)),
                "a base da árvore recusada não ficou marcada");

        for (int up = 1; up < 4; up++) {
            context.assertTrue(
                    TreeMarks.isOutOfReach(world, context.getAbsolutePos(base.up(up))),
                    "o tronco " + up + " bloco(s) acima da base não ficou marcado — "
                            + "a busca reencontra a mesma árvore por ele");
        }

        // <b>Lote próprio, e limpeza estreita.</b> Os testes de um mesmo
        // lote correm juntos, e este acaba em vinte tiques enquanto o
        // {@code theTreeMarkedOutOfReachIsSkipped} ainda precisa da marca
        // dele por trezentos e sessenta. Dividir o lote é o que os separa;
        // usar {@code forgetUnreachable} em vez de {@code clearAll} é o que
        // impede esta limpeza de levar junto o que não é dela.
        TreeMarks.forgetUnreachable();

        context.complete();
    }

    /** Qual regra protege o tronco, quando o plano vem vazio: outro teste pode ter deixado obra ou casa ali. */
    private static String whyProtected(TestContext context, BlockPos base) {
        BlockPos at = context.getAbsolutePos(base);
        ColonyPos pos = MinecraftTypeAdapter.toColonyPos(at);

        return "colonyBuilt=" + com.villagecolony.fabric.integration.BlockProtection.isColonyBuilt(at)
                + " infrastructure=" + VillageColonyMod.BUILDINGS.isColonyInfrastructure(pos)
                + " villageOriginal=" + com.villagecolony.fabric.integration.BlockProtection.isVillageOriginal(
                        context.getWorld(), at)
                + " openSites=" + VillageColonyMod.CONSTRUCTIONS.all().stream()
                        .filter(project -> project.state().isOpen()
                                && Building.of(project).contains(pos))
                        .map(project -> project.blueprint().id().path() + "@" + project.origin())
                        .toList()
                + " buildings=" + VillageColonyMod.BUILDINGS.all().stream()
                        .filter(building -> building.contains(pos))
                        .map(building -> building.blueprint().path() + "@" + building.min()
                                + " colony " + building.colonyId().toString().substring(0, 8))
                        .toList();
    }
}
