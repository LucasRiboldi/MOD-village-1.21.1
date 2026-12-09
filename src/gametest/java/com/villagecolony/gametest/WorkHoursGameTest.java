package com.villagecolony.gametest;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.coordination.WorkClock;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.brain.WorkHours;
import com.villagecolony.fabric.brain.WorkRest;
import com.villagecolony.fabric.brain.WorkTargets;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.brain.BlockPosLookTarget;
import net.minecraft.entity.ai.brain.LivingTargetCache;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.WalkTarget;
import net.minecraft.entity.ai.brain.task.FindEntityTask;
import net.minecraft.entity.ai.brain.task.GatherItemsVillagerTask;
import net.minecraft.entity.ai.brain.task.MeetVillagerTask;
import net.minecraft.entity.ai.brain.task.MultiTickTask;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;

import java.util.List;

/**
 * O expediente da colônia — a Regra 18.
 *
 * <p>Até 2026-08-19 quem respondia "é hora de trabalhar?" era a
 * {@code Schedule} do Vanilla, e a resposta dela é curta: o aldeão
 * comum trabalha do tique 2000 ao 9000 e passa o resto do dia claro em
 * MEET e IDLE. São 7.000 tiques de trabalho num dia de 24.000, e
 * 3.000 tiques de sol em que a colônia inteira para — foi o que a
 * sessão de 2026-08-18 mostrou, com as linhas {@code off hours}
 * alternando com {@code work time} enquanto o sol estava alto.
 *
 * <p>O que estes testes prendem é o que depende do aldeão: manhã cedo e
 * meio da tarde são trabalho, e criança não trabalha em hora nenhuma. A
 * janela em si — onde o expediente começa e acaba — é afirmada em
 * {@code WorkClockTest}, fora do jogo.
 *
 * <p><b>Nenhum caso aqui vira a noite</b>, e é de propósito: a hora do
 * mundo é global e a bateria roda testes concorrentes. A primeira
 * versão desta classe punha o relógio às 14.000 para afirmar "à noite
 * ninguém trabalha", e derrubou três testes de lenhador que rodavam
 * junto. O teste social muda a hora e restaura o valor no mesmo tique.
 *
 * <p><b>Dentro do expediente não é o bastante, e 2026-09-04 mostrou por
 * quê.</b> O relógio continua andando depois daqui: {@link #AFTERNOON}
 * é 9.000 e o {@code WorkClock.WORK_END} é 10.000, então a bateria sai
 * desta classe com mil tiques de pista e cruza para fora do expediente
 * logo adiante — e, mais tarde, vira o dia. Onde cada teste seguinte
 * cai depende de quantos tiques a bateria gastou antes dele, e isso
 * muda quando alguém acrescenta um teste em qualquer lugar.
 *
 * <p>Foi assim que o {@code aFrozenMinerGivesUpLongBeforeTheStallGuard}
 * passou a falhar de vez em quando: ele precisa de 300 tiques
 * consecutivos de expediente e afirma no 360, e caiu em cima da virada
 * do dia. A cura não é escolher hora melhor aqui — é cada teste que
 * depende do relógio fixar o seu, que é o que os quinze expostos passaram
 * a fazer.
 */
public class WorkHoursGameTest implements FabricGameTest {

    /** Onde o aldeão nasce. Qualquer lugar serve: o teste é sobre o relógio. */
    private static final BlockPos STAND = new BlockPos(1, 2, 1);

    /**
     * Início da manhã: o Vanilla ainda chama de IDLE, e a colônia não.
     *
     * <p>Fica antes de {@code Schedule.WORK_TIME}, que é onde a Activity
     * WORK do Vanilla começa.
     */
    private static final int EARLY_MORNING = 1_000;

    /**
     * Meio da tarde: o Vanilla já trocou para MEET, e o sol está alto.
     *
     * <p>É a hora que a sessão de 2026-08-18 flagrou parada, e é o
     * coração desta regra.
     */
    private static final int AFTERNOON = 9_000;

    /**
     * O dia inteiro é expediente, e não só a fatia que o Vanilla chama
     * de WORK.
     *
     * <p>Rodado contra a regra desligada: às 9.000 o Vanilla responde
     * MEET, {@code isWorkTime} devolvia falso, e a asserção da tarde
     * falha.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "work_hours_the_whole_day_is_work_time")
    public void theWholeDayIsWorkTime(TestContext context) {
        ServerWorld world = context.getWorld();
        VillagerEntity villager = adultAt(context);
        // O relógio é de todos os testes que rodam juntos: a hora deste teste não fica para os outros.
        long before = world.getTimeOfDay();
        boolean morning;
        boolean afternoon;

        try {
            world.setTimeOfDay(EARLY_MORNING);
            morning = WorkHours.isWorkTime(world, villager);
            world.setTimeOfDay(AFTERNOON);
            afternoon = WorkHours.isWorkTime(world, villager);
        } finally {
            world.setTimeOfDay(before);
        }

        context.assertTrue(morning, "manhã cedo devia ser expediente, e a colônia disse que não");
        context.assertTrue(afternoon,
                "meio da tarde com sol alto devia ser expediente — é a hora"
                        + " em que a colônia parava, em 2026-08-18");

        context.complete();
    }

    /**
     * Criança não trabalha, nem no meio da tarde.
     *
     * <p>A pergunta antiga acertava isto de graça: a Schedule do bebê
     * não tem WORK em hora nenhuma. Ao deixar de perguntar à Schedule, a
     * colônia passa a precisar dizer isto ela mesma — e é o tipo de
     * coisa que se perde numa troca de regra sem que nada reclame.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "work_hours_a_child_never_works")
    public void aChildNeverWorks(TestContext context) {
        ServerWorld world = context.getWorld();
        VillagerEntity child = context.spawnEntity(EntityType.VILLAGER, STAND);

        child.setBreedingAge(-24_000);

        long before = world.getTimeOfDay();
        boolean works;

        try {
            world.setTimeOfDay(AFTERNOON);
            works = WorkHours.isWorkTime(world, child);
        } finally {
            world.setTimeOfDay(before);
        }

        context.assertFalse(works, "criança não trabalha, e a colônia pôs uma para trabalhar");

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "work_hours")
    public void restingStopsWorkMovementButKeepsHomeAndThePendingJob(TestContext context) {
        VillagerEntity villager = adultAt(context);
        BlockPos home = context.getAbsolutePos(STAND);
        BlockPos work = home.east(6);
        BlockPosLookTarget look = new BlockPosLookTarget(work);
        villager.getBrain().remember(
                MemoryModuleType.HOME,
                GlobalPos.create(context.getWorld().getRegistryKey(), home));
        villager.getBrain().remember(MemoryModuleType.LOOK_TARGET, look);
        villager.getBrain().remember(MemoryModuleType.WALK_TARGET, new WalkTarget(look, 0.5f, 1));
        WorkTargets.set(villager.getUuid(), work);

        WorkRest.release(villager);

        context.assertFalse(villager.getBrain()
                        .getOptionalRegisteredMemory(MemoryModuleType.WALK_TARGET).isPresent(),
                "a caminhada de trabalho continuou durante o repouso");
        context.assertFalse(villager.getBrain()
                        .getOptionalRegisteredMemory(MemoryModuleType.LOOK_TARGET).isPresent(),
                "o aldeão continuou olhando para o trabalho durante o repouso");
        context.assertTrue(villager.getBrain()
                        .getOptionalRegisteredMemory(MemoryModuleType.HOME).isPresent(),
                "o repouso apagou a memória da cama");
        context.assertTrue(WorkTargets.of(villager.getUuid()).filter(work::equals).isPresent(),
                "o repouso apagou a tarefa que deveria ser retomada de manhã");
        WorkTargets.clear(villager.getUuid());
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "work_hours_villager_social")
    public void workHoursProtectBothSidesOfAVillagerConversation(TestContext context) {
        ServerWorld world = context.getWorld();
        VillagerEntity worker = adultAt(context);
        VillagerEntity neighbor = context.spawnEntity(EntityType.VILLAGER, STAND.east(2));
        ColonyFixture fixture = ColonyFixture.colonyAt(context, STAND);
        fixture.owning(worker.getUuid());
        VillageColonyMod.WORKERS.register(worker.getUuid(), fixture.colony().id()).assign(ProfessionType.SHEPHERD);
        // Regra 429: só dois da colônia conversam entre si, e só na reunião.
        fixture.owning(neighbor.getUuid());
        VillageColonyMod.WORKERS.register(neighbor.getUuid(), fixture.colony().id());
        worker.getBrain().remember(MemoryModuleType.VISIBLE_MOBS, new LivingTargetCache(worker, List.of(neighbor)));
        neighbor.getBrain().remember(MemoryModuleType.VISIBLE_MOBS, new LivingTargetCache(neighbor, List.of(worker)));
        var meetingPoint = GlobalPos.create(world.getRegistryKey(), context.getAbsolutePos(STAND));
        worker.getBrain().remember(MemoryModuleType.MEETING_POINT, meetingPoint);
        neighbor.getBrain().remember(MemoryModuleType.MEETING_POINT, meetingPoint);
        long previousHour = world.getTimeOfDay();
        var find = FindEntityTask.create(EntityType.VILLAGER, 8, MemoryModuleType.INTERACTION_TARGET, 0.5f, 2);
        try {
            world.setTimeOfDay(WorkClock.WORK_END - 1);
            context.assertFalse(find.tryStarting(world, worker, world.getTime()), "o trabalhador iniciou conversa");
            context.assertFalse(find.tryStarting(world, neighbor, world.getTime()), "o vizinho buscou conversa com quem trabalha");
            tryMeeting(world, neighbor);
            context.assertFalse(neighbor.getBrain().hasMemoryModule(MemoryModuleType.INTERACTION_TARGET),
                    "o sino permitiu buscar o trabalhador");
            neighbor.getBrain().remember(MemoryModuleType.INTERACTION_TARGET, worker);
            context.assertFalse(new GatherItemsVillagerTask().tryStarting(world, neighbor, world.getTime()),
                    "um alvo anterior permitiu conversa com quem trabalha");

            world.setTimeOfDay(WorkClock.WORK_END);
            context.assertTrue(find.tryStarting(world, worker, world.getTime()), "o trabalhador não pôde socializar no descanso");
            var conversation = new GatherItemsVillagerTask();
            context.assertTrue(conversation.tryStarting(world, neighbor, world.getTime()), "a conversa não voltou no descanso");

            world.setTimeOfDay(0);
            conversation.tick(world, neighbor, world.getTime());
            context.assertEquals(MultiTickTask.Status.STOPPED, conversation.getStatus(), "a conversa atravessou o expediente");
            context.assertFalse(worker.getBrain().hasMemoryModule(MemoryModuleType.WALK_TARGET),
                    "o trabalhador ficou com o destino social");
            context.assertFalse(neighbor.getBrain().hasMemoryModule(MemoryModuleType.WALK_TARGET),
                    "o vizinho ficou seguindo o trabalhador");

            world.setTimeOfDay(WorkClock.WORK_END);
            tryMeeting(world, neighbor);
            context.assertTrue(neighbor.getBrain().hasMemoryModule(MemoryModuleType.INTERACTION_TARGET),
                    "o sino não permitiu socializar no descanso");
        } finally {
            world.setTimeOfDay(previousHour);
            fixture.cleanUp();
            neighbor.discard();
            worker.discard();
        }
        context.complete();
    }

    /**
     * Regra 429: o aldeão de fora conversa a qualquer hora, mas só com outro de fora; o da colônia nunca conversa com o
     * de fora, nem na reunião, e depois da reunião também não conversa com o da colônia.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "work_hours_two_peoples")
    public void colonyAndOutsideVillagersNeverMeetButOutsidersTalkAnyTime(TestContext context) {
        ServerWorld world = context.getWorld();
        VillagerEntity worker = adultAt(context);
        VillagerEntity mate = context.spawnEntity(EntityType.VILLAGER, STAND.west(2));
        VillagerEntity outsider = context.spawnEntity(EntityType.VILLAGER, STAND.east(2));
        VillagerEntity other = context.spawnEntity(EntityType.VILLAGER, STAND.east(4));
        ColonyFixture fixture = ColonyFixture.colonyAt(context, STAND);
        fixture.owning(worker.getUuid());
        fixture.owning(mate.getUuid());
        VillageColonyMod.WORKERS.register(worker.getUuid(), fixture.colony().id()).assign(ProfessionType.SHEPHERD);
        VillageColonyMod.WORKERS.register(mate.getUuid(), fixture.colony().id());
        long previousHour = world.getTimeOfDay();
        var find = FindEntityTask.create(EntityType.VILLAGER, 8, MemoryModuleType.INTERACTION_TARGET, 0.5f, 2);
        try {
            world.setTimeOfDay(WorkClock.WORK_END);
            sees(worker, outsider);
            context.assertFalse(find.tryStarting(world, worker, world.getTime()),
                    "Regra 429: o da colônia buscou conversa com um de fora na reunião");
            sees(outsider, worker);
            context.assertFalse(find.tryStarting(world, outsider, world.getTime()),
                    "Regra 429: o de fora buscou conversa com um da colônia");
            outsider.getBrain().remember(MemoryModuleType.INTERACTION_TARGET, worker);
            context.assertFalse(new GatherItemsVillagerTask().tryStarting(world, outsider, world.getTime()),
                    "Regra 429: um alvo anterior deixou o de fora conversar com o da colônia");
            outsider.getBrain().forget(MemoryModuleType.INTERACTION_TARGET);

            world.setTimeOfDay(WorkClock.WORK_END - 1);
            sees(outsider, other);
            context.assertTrue(find.tryStarting(world, outsider, world.getTime()),
                    "Regra 429: dois de fora deviam conversar a qualquer hora, como no Vanilla");

            world.setTimeOfDay(WorkClock.DUSK);
            sees(worker, mate);
            context.assertFalse(find.tryStarting(world, worker, world.getTime()),
                    "Regra 429: depois da reunião os da colônia não conversam");
        } finally {
            world.setTimeOfDay(previousHour);
            fixture.cleanUp();
            for (VillagerEntity villager : List.of(worker, mate, outsider, other)) {
                villager.discard();
            }
        }
        context.complete();
    }

    private static void sees(VillagerEntity villager, VillagerEntity only) {
        villager.getBrain().forget(MemoryModuleType.WALK_TARGET);
        villager.getBrain().forget(MemoryModuleType.INTERACTION_TARGET);
        villager.getBrain().remember(MemoryModuleType.VISIBLE_MOBS, new LivingTargetCache(villager, List.of(only)));
    }

    private static void tryMeeting(ServerWorld world, VillagerEntity villager) {
        var meeting = MeetVillagerTask.create();
        // A cada tentativa, a tarefa Vanilla tem 1% de chance de buscar um parceiro.
        for (int attempt = 0; attempt < 3_000 && !meeting.tryStarting(world, villager, world.getTime()); attempt++) {
            // A memória indica se a busca retornou um parceiro disponível.
        }
    }

    private static VillagerEntity adultAt(TestContext context) {
        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, STAND);

        villager.setBreedingAge(0);

        return villager;
    }
}
