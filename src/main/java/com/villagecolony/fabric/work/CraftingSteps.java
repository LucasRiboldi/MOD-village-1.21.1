package com.villagecolony.fabric.work;

import com.villagecolony.fabric.work.CraftingWork.Job;
import com.villagecolony.VillageColonyMod;
import net.minecraft.item.Item;
import net.minecraft.block.Block;
import com.villagecolony.fabric.integration.ColonySupply;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.service.VillageDetector;
import com.villagecolony.core.coordination.ColonyGoals;
import com.villagecolony.core.coordination.StockRules;
import com.villagecolony.core.coordination.IdleReason;
import com.villagecolony.core.coordination.LastShortage;
import com.villagecolony.core.coordination.WorkAssignment;
import com.villagecolony.core.resource.model.ResourceTally;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskState;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceGroup;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.type.Production;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkHours;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ChestInventoryReader;
import com.villagecolony.fabric.integration.ChestWithdrawer;
import com.villagecolony.fabric.integration.CraftingLookup;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * O que a bancada faz de fato: produzir a peça que a obra pede, descascar a
 * tora e converter a madeira — separado de {@link CraftingWork} em
 * 2026-09-24, quando ele passou de 500 linhas.
 *
 * <p>O {@code CraftingWork} cuida do ciclo do trabalhador (tarefa, passo,
 * guarda); estas são as receitas executadas. Os comentários vieram junto sem
 * mudança.
 */
final class CraftingSteps {

    private CraftingSteps() {
    }

    /**
     * Faz a primeira peça que a obra pede e a colônia não tem.
     *
     * <p>Pedido do autor em 2026-08-20: <i>"o fabricante deve descascar
     * stripped_oak, criar tocha e a vidraça, se os materiais necessários
     * existirem nos baús da vila"</i>.
     *
     * <p>São dois caminhos, e a diferença entre eles é do jogo e não do
     * mod:
     *
     * <pre>
     * descascar   não é receita de bancada — é machado no tronco. Sai
     *             de uma conversão nominal: oak_log vira
     *             stripped_oak_log, e o nome basta porque é convenção
     *             do próprio jogo
     *
     * montar      tocha e vidraça são receitas de verdade, e quem as
     *             conhece é o livro do jogo. CraftingLookup.billFor
     *             procura pelo RESULTADO, que é a pergunta certa aqui
     * </pre>
     *
     * @return se fez alguma coisa nesta passagem
     */
    static boolean produceForWork(ServerWorld world, Job job, UUID workerId) {
        Optional<Colony> colony = VillageColonyMod.COLONIES.find(job.task.colonyId());

        if (colony.isEmpty()) {
            return false;
        }

        Optional<ConstructionProject> open =
                VillageColonyMod.CONSTRUCTIONS.openOf(colony.get().id());

        if (open.isEmpty()) {
            return false;
        }

        Colony owner = colony.get();
        ConstructionProject project = open.get();
        List<ColonyPos> chests = ColonyChests.nearestFirst(world, owner.id(), owner.center());

        // A camada em execução tem preferência. Se não der trabalho para esta oficina,
        // a planta inteira ainda pode aproveitar os ingredientes disponíveis.
        return produceFirstMissing(world, job, workerId, owner, chests, project.currentLayerMaterials())
                || produceFirstMissing(world, job, workerId, owner, chests, project.remainingMaterials());
    }

    private static boolean produceFirstMissing(ServerWorld world, Job job, UUID workerId, Colony colony,
            List<ColonyPos> chests, Map<ResourceId, Integer> demand) {
        for (Map.Entry<ResourceId, Integer> remaining : demand.entrySet()) {
            ResourceId wanted = remaining.getKey();

            // Cada oficina lavra a sua família — 2026-09-09. Sem esta
            // linha a divisão do fabricante seria só de nome: os dois
            // percorreriam a mesma lista e fariam a mesma peça, e o
            // segundo chegaria sempre para achar o trabalho feito.
            if (com.villagecolony.core.coordination.CraftFamily.of(wanted.path()) != job.task.type()) {
                continue;
            }

            Optional<Item> item = MinecraftTypeAdapter.toBlock(wanted).map(Block::asItem);

            if (item.isEmpty()) {
                continue;
            }

            if (ColonyChests.countIn(world, chests, item.get()) >= remaining.getValue()) {
                // A colônia já cobre a demanda desta passagem.
                continue;
            }

            if (strip(world, colony, wanted, workerId)) {
                job.delivered++;

                return true;
            }

            ColonySupply.StockResult result = stockFor(world, colony, workerId, item.get(), remaining.getValue());

            if (result.successful()) {
                recordWithBenchBonus(world, job, workerId, item.get(), colony.center(), result.delivered());

                return true;
            }
        }

        return false;
    }

    /**
     * A peça da própria tarefa, quando a obra não pede nada — ADR-039 D1. A meta
     * de adiantamento pede escada, laje, tijolo; sem este passo a tarefa caía na
     * conversão de tora em tábua e a peça nunca saía. O alvo fica fixo desde a
     * primeira passagem (estoque mais a quantidade da tarefa) e não passa da meta da
     * vila: com ela já no baú, o pedido fecha sem fazer nada (Regra 706).
     *
     * @return vazio quando a tarefa é de tábua, tora ou viga (segue o caminho
     *     antigo); senão, se a peça foi feita ou já está no alvo
     */
    static Optional<Boolean> produceForGoal(ServerWorld world, Job job, UUID workerId) {
        ResourceType piece = job.task.targetResource();
        boolean crafted = piece.production() == Production.CRAFTED_WOOD
                || piece.production() == Production.CRAFTED_STONE
                || piece.production() == Production.CRAFTED_METAL; // bancada do fundidor (Regra 462)

        if (!crafted || piece.group() == ResourceGroup.PLANKS || piece.group() == ResourceGroup.STRIPPED) {
            return Optional.empty();
        }

        Optional<Colony> colony = VillageColonyMod.COLONIES.find(job.task.colonyId());
        Optional<Item> item = MinecraftTypeAdapter.toItem(piece);

        if (colony.isEmpty() || item.isEmpty()) {
            return Optional.empty();
        }

        List<ColonyPos> chests = ColonyChests.nearestFirst(world, colony.get().id(), colony.get().center());
        int have = ColonyChests.countIn(world, chests, item.get());

        if (job.goalTarget < 0) {
            job.goalTarget = Math.min(have + job.task.amount(),
                    LastShortage.goalOf(colony.get().id(), piece).orElse(Integer.MAX_VALUE));
        }

        if (have >= job.goalTarget) {
            CraftingWork.finish(job, workerId, "stock reached the requested amount", ActionJournal.idOf(item.get()),
                    "GOAL_MET");

            return Optional.of(false);
        }

        Optional<Item> reserved = BuildReserve.takenFromTheBuild(world, colony.get(), chests, item.get());

        if (reserved.isPresent()) {
            CraftingWork.finish(job, workerId, "the open build still needs the " + reserved.get(),
                    ActionJournal.idOf(item.get()), "RESERVED_FOR_BUILD");

            return Optional.of(false);
        }

        ColonySupply.StockResult result = stockFor(world, colony.get(), workerId, item.get(), job.goalTarget);

        if (!result.successful()) {
            CraftingWork.finish(job, workerId, "could not make the requested item", ActionJournal.idOf(item.get()),
                    result.status().name());

            return Optional.of(false);
        }

        recordWithBenchBonus(world, job, workerId, item.get(), colony.get().center(), result.delivered());

        job.crafted++;

        return Optional.of(true);
    }

    private static void recordWithBenchBonus(
            ServerWorld world, Job job, UUID workerId, Item item, ColonyPos near, int delivered) {
        // Bancada do mod: a unidade rende o dobro (2026-10-13).
        int bonus = ModBenchBonus.grantExtra(world, workerId, item, near) ? 1 : 0;
        CraftingWork.recordDeposit(workerId, job, item, delivered + bonus);
    }

    /** Faz a peça com material de toda a vila e a guarda no baú da profissão (ADR-038 P3c). */
    private static ColonySupply.StockResult stockFor(
            ServerWorld world, Colony colony, UUID workerId, Item item, int target) {
        Optional<ColonyPos> own = VillageColonyMod.STORAGES.of(workerId).map(WorkerStorage::chestPosition);

        return ColonySupply.stockResult(world, colony.id(), colony.center(), item, target, own);
    }

    /**
     * Descasca um tronco, se a colônia tiver um e a obra quiser o pelado.
     *
     * <p>Não passa pelo livro de receitas porque não é receita: no jogo,
     * descascar é passar o machado. O que se aproveita é o nome —
     * {@code stripped_oak_log} sai de {@code oak_log} —, e essa
     * convenção vale para as nove madeiras.
     */
    static boolean strip(
            ServerWorld world, Colony colony, ResourceId wanted, UUID workerId) {

        if (!wanted.path().startsWith("stripped_")) {
            return false;
        }

        Optional<Block> asked = MinecraftTypeAdapter.toBlock(wanted);

        if (asked.isEmpty()) {
            return false;
        }

        // <b>A espécie que a colônia tem, e não a que a planta escreveu</b>
        // — 2026-09-05. Era {@code oak_log} pelo nome, e a queixa do autor
        // foi <i>"na construção da casa não está sendo utilizado tronco e
        // está ficando vazio"</i>: a sessão de 09-05 riscou dezessete
        // {@code stripped_oak_log} tendo <b>295 toras de cerejeira</b> no
        // baú, e não descascou uma única vez.
        //
        // A ordem é a do MaterialChoice, então a preferida continua sendo
        // a da planta — o carvalho primeiro, e a cerejeira quando não há
        // carvalho. É a mesma lista que o construtor vai consultar na
        // hora de assentar, e as duas têm de concordar: descascar uma
        // espécie que a parede recusasse seria gastar tora à toa.
        for (Item naked : MaterialChoice.forBlock(asked.get())) {
            if (stripOne(world, colony, naked, workerId)) {
                return true;
            }
        }

        return false;
    }

    /** Descasca a tora desta espécie, se ela estiver em algum baú. */
    static boolean stripOne(
            ServerWorld world, Colony colony, Item naked, UUID workerId) {

        ResourceId id = MinecraftTypeAdapter.toResourceId(Block.getBlockFromItem(naked));

        String path = id.path();

        if (!path.startsWith("stripped_")) {
            return false;
        }

        ResourceId bark = new ResourceId(
                id.namespace(), path.substring("stripped_".length()));

        Optional<Item> log = MinecraftTypeAdapter.toBlock(bark).map(Block::asItem);

        if (log.isEmpty()) {
            return false;
        }

        List<ColonyPos> chests = ColonyChests.nearestFirst(world, colony.id(), colony.center());

        Optional<ColonyPos> output = VillageColonyMod.STORAGES.of(workerId)
                .map(WorkerStorage::chestPosition);

        if (output.isEmpty()) {
            return false;
        }

        ColonyPos source = null;

        for (ColonyPos chest : chests) {
            if (ChestWithdrawer.withdraw(world, chest, log.get(), 1) > 0) {
                source = chest;

                break;
            }
        }

        if (source == null) {
            return false;
        }

        if (ChestDepositor.freeSpaceFor(world, output.get(), naked) < 1) {
            ChestDepositor.deposit(world, source, log.get(), 1);

            return false;
        }

        ChestDepositor.deposit(world, output.get(), naked, 1);

        VillageColonyMod.LOGGER.info(
                "Carpenter {} stripped a {} into {}", workerId, bark.path(), path);

        return true;
    }

    /**
     * Tira um tronco dos baús da colônia, faz a tábua, devolve ao baú de
     * onde o tronco saiu.
     *
     * <p>Nesta ordem e no mesmo tick. A conferência de espaço vem antes
     * da retirada: tirar o tronco e descobrir depois que a tábua não cabe
     * seria destruir o tronco do jogador, que é exatamente o defeito que
     * o E3 registra do outro lado.
     *
     * <p><b>De qualquer baú da colônia, e não só do próprio.</b> Até
     * 2026-08-14 era só do próprio, por uma intenção que o mundo não
     * sustenta: quem colhe deposita no baú <em>dele</em>, e nada nunca põe
     * tronco no baú de um fabricante. A sessão daquele dia mostrou o
     * resultado — dezessete tarefas encerradas com "no logs left in the
     * chest", zero tábuas, e 134 troncos guardados na colônia. A meta da
     * Regra 5 se mede na colônia inteira ({@code ColonyGoals} soma o
     * {@code ResourceTally} dela); o executor media um baú só, e a
     * discordância entre os dois é que abria tarefa por ciclo para
     * encerrá-la no tick seguinte.
     *
     * <p>A tábua volta para o baú de onde o tronco veio <b>quando cabe</b>,
     * e para o mais próximo que couber quando não — 2026-09-05.
     *
     * <p><b>Esta linha dizia outra coisa, e a outra coisa era falsa.</b>
     * Ela garantia que <i>"o lugar aberto pela retirada é o lugar onde a
     * peça cabe"</i>, e o mundo não sustenta isso: tirar uma tora de uma
     * pilha de quarenta <b>não abre slot nenhum</b>, e quatro tábuas
     * voltam. Com o baú cheio a peça era destruída e só sobrava um WARN.
     *
     * <p><b>A sessão de 2026-09-05, às 20:03, contou 118 delas em quinze
     * minutos</b> — cento e dezoito toras moídas e jogadas fora, com o
     * estoque de tábua subindo cento e trinta e oito no mesmo período.
     * Perdeu-se perto de metade da produção do fabricante.
     *
     * <p>Agora ele pergunta <b>antes</b> de moer, como o descascar ao
     * lado já perguntava: sem lugar para a tábua, a tora volta inteira e
     * a tarefa encerra dizendo por quê. É o mesmo E3 do lenhador, e a
     * mesma resposta.
     */
    static boolean convertOne(ServerWorld world, Job job, UUID workerId) {
        if (job.planks >= job.task.amount()) {
            CraftingWork.finish(job, workerId, "stock reached the requested amount", "planks", "GOAL_MET");

            return false;
        }

        Optional<ColonyPos> output = VillageColonyMod.STORAGES.of(workerId)
                .map(WorkerStorage::chestPosition);

        if (output.isEmpty()) {
            CraftingWork.finish(job, workerId, "no personal chest for crafted output");

            return false;
        }

        ColonyPos chest = null;
        List<ItemStack> logs = List.of();
        List<ColonyPos> chests = ColonyChests.nearestFirst(world, job.task.colonyId(), output.get());

        // Regra 666: o tronco que a obra vai pôr não vira tábua de estoque.
        if (job.task.targetResource().group() == ResourceGroup.PLANKS && VillageColonyMod.COLONIES.find(job.task.colonyId())
                .filter(colony -> ColonyChests.countGroup(world, chests, ResourceGroup.WOOD) > 0
                        && !BuildReserve.mayMakePlanks(world, colony, chests)).isPresent()) {
            CraftingWork.finish(job, workerId, "the open build still needs the logs", "planks", "RESERVED_FOR_BUILD");

            return false;
        }

        // Regra 497: a tora de qualquer baú da vila, também a do armazém — os mesmos baús que a meta de madeira conta.
        for (ColonyPos candidate : chests) {
            logs = ChestWithdrawer.withdrawGroup(world, candidate, ResourceGroup.WOOD, 1);

            if (!logs.isEmpty()) {
                chest = candidate;

                break;
            }
        }

        if (logs.isEmpty()) {
            CraftingWork.finish(job, workerId, CraftBarrier.NO_LOGS);

            return false;
        }

        ItemStack log = logs.get(0);

        Optional<ItemStack> planks = CraftingLookup.resultOfOne(world, log);

        if (planks.isEmpty()) {
            // O jogo não conhece receita para este tronco sozinho. Devolve
            // o que tirou: o item é do jogador, e some se ninguém o puser
            // de volta.
            ChestDepositor.deposit(world, chest, log.getItem(), log.getCount());

            CraftingWork.finish(job, workerId, "nothing to make out of " + log.getItem());

            return false;
        }

        ItemStack result = planks.get();

        if (ChestDepositor.freeSpaceFor(world, output.get(), result.getItem()) < result.getCount()) {
            ChestDepositor.deposit(world, chest, log.getItem(), log.getCount());

            CraftingWork.finish(job, workerId, "no room in the personal chest for " + result.getItem());

            return false;
        }

        ChestDepositor.deposit(world, output.get(), result.getItem(), result.getCount());

        job.planks += result.getCount();
        job.crafted++;

        return true;
    }
}
