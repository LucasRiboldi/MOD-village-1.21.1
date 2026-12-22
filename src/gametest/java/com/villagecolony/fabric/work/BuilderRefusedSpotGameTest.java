package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.construction.model.ConstructionState;
import com.villagecolony.core.construction.model.SkipReason;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskState;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.gametest.Arena;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.brain.Schedule;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * O construtor larga o lugar de pé que a navegação não alcança — playtest de
 * 2026-10-03, casa do pastor de {@code -292, 65, 386}: o lugar mais perto
 * dele ficava dentro da casa fechada, e ele esperava o guarda de trezentos
 * tiques do lado de fora.
 */
public final class BuilderRefusedSpotGameTest implements FabricGameTest {

    /** O bolsão selado: chão de pedra, vidro dos quatro lados e por cima. */
    private static final BlockPos POCKET = new BlockPos(6, 2, 6);

    private static final BlockPos REACHABLE = new BlockPos(9, 2, 9);

    private static final BlockPos SPAWN = new BlockPos(2, 2, 2);

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "builder_refused_spot")
    public void aRefusedSpotSendsTheBuilderToAnotherOne(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos target = context.getAbsolutePos(new BlockPos(8, 10, 8));
        ConstructionProject project = ConstructionProject.plan(
                UUID.randomUUID(),
                Blueprint.of(
                        ResourceId.vanilla("village/plains/houses/refused_spot"),
                        List.of(new BlueprintBlock(new ColonyPos(0, 0, 0), ResourceId.vanilla("oak_planks")))),
                MinecraftTypeAdapter.toColonyPos(target));

        // Pedra em toda a faixa que a busca lê, e dois lugares de pé abertos.
        for (int x = 3; x <= 13; x++) {
            for (int z = 3; z <= 13; z++) {
                for (int y = 4; y <= 16; y++) {
                    context.setBlockState(new BlockPos(x, y, z), Blocks.STONE.getDefaultState());
                }
            }
        }

        for (BlockPos open : new BlockPos[] {new BlockPos(9, 10, 8), new BlockPos(7, 10, 8)}) {
            context.setBlockState(open, Blocks.AIR.getDefaultState());
            context.setBlockState(open.up(), Blocks.AIR.getDefaultState());
        }

        BlockPos east = context.getAbsolutePos(new BlockPos(9, 10, 8));
        BlockPos west = context.getAbsolutePos(new BlockPos(7, 10, 8));
        BlockPos worker = target.east(12);

        context.assertTrue(
                BuilderApproach.footOf(world, project, target, worker, Set.of()).equals(Optional.of(east)),
                "sem recusa, o lugar devia ser o do lado do construtor");
        context.assertTrue(
                BuilderApproach.footOf(world, project, target, worker, Set.of(east)).equals(Optional.of(west)),
                "recusado o lado leste, o construtor devia ir ao oeste");
        context.assertTrue(
                BuilderApproach.footOf(world, project, target, worker, Set.of(east, west)).isEmpty(),
                "com todo lugar recusado a peça não se alcança daqui, e a resposta é vazia");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "builder_refused_spot", tickLimit = 200)
    public void theNavigationsRefusalStrikesASealedSpot(TestContext context) {
        walkTo(context, POCKET, true);
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "builder_refused_spot_a_spot_the_builder_can_walk_to_is_kept", tickLimit = 200)
    public void aSpotTheBuilderCanWalkToIsKept(TestContext context) {
        walkTo(context, REACHABLE, false);
    }

    /**
     * Um aldeão de verdade andando até {@code spot} pela task do mod, e a
     * pergunta do construtor feita a cada tique, como no {@code step}.
     */
    private static void walkTo(TestContext context, BlockPos spot, boolean sealed) {
        ServerWorld world = context.getWorld();

        Arena.holdWorkTime(context, Schedule.WORK_TIME);

        for (int x = 0; x <= 12; x++) {
            for (int z = 0; z <= 12; z++) {
                context.setBlockState(new BlockPos(x, 1, z), Blocks.STONE.getDefaultState());

                for (int y = 2; y <= 4; y++) {
                    context.setBlockState(new BlockPos(x, y, z), Blocks.AIR.getDefaultState());
                }
            }
        }

        // Vidro, e não pedra: bloco sólido no chão vira base de aterro.
        for (BlockPos side : new BlockPos[] {POCKET.east(), POCKET.west(), POCKET.north(), POCKET.south()}) {
            context.setBlockState(side, Blocks.GLASS.getDefaultState());
            context.setBlockState(side.up(), Blocks.GLASS.getDefaultState());
        }

        context.setBlockState(POCKET.up(2), Blocks.GLASS.getDefaultState());

        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, SPAWN);
        villager.setBreedingAge(0);

        UUID id = villager.getUuid();
        BlockPos destination = context.getAbsolutePos(spot);
        UnreachableSpots spots = new UnreachableSpots();
        int[] tick = {0};
        boolean[] done = {false};

        WorkTargets.set(id, destination, BuilderApproach.ARRIVAL);

        context.runAtEveryTick(() -> {
            if (done[0]) {
                return;
            }

            tick[0]++;

            boolean refused = spots.gaveUp(world, villager, destination);

            if (sealed && refused) {
                done[0] = true;
                forget(villager);
                context.assertTrue(spots.spots().contains(destination), "o lugar recusado não ficou riscado");
                context.complete();

                return;
            }

            if (!sealed && refused) {
                done[0] = true;
                forget(villager);
                context.throwPositionedException("um lugar alcançável foi recusado, aldeão em "
                        + villager.getBlockPos().toShortString(), destination);
            }

            if (tick[0] == 150) {
                done[0] = true;
                forget(villager);

                if (sealed) {
                    context.throwPositionedException("o bolsão selado não foi recusado em 150 tiques; aldeão em "
                            + villager.getBlockPos().toShortString(), destination);
                }

                context.complete();
            }
        });
    }

    /** Regra 446: esgotadas as aproximações, a peça espera e outra pode ser colocada. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "builder_deferred_access")
    public void aPieceWithNoAccessWaitsWhileTheBuilderPlacesAnother(TestContext context) {
        ServerWorld world = context.getWorld();
        Arena.holdWorkTime(context, Schedule.WORK_TIME);

        BlockPos ledge = context.getAbsolutePos(new BlockPos(4, 16, 6));
        BlockPos reachable = ledge.east(5);
        BlockPos blocked = reachable.east();
        BlockPos chestPos = ledge.west();
        world.setBlockState(ledge.down(), Blocks.STONE.getDefaultState());
        world.setBlockState(chestPos, Blocks.CHEST.getDefaultState());
        ((ChestBlockEntity) world.getBlockEntity(chestPos)).setStack(0, new ItemStack(Items.OAK_PLANKS, 2));

        // Deixa a frente da obra sem piso na altura alcançada pela busca de apoio.
        for (BlockPos air : BlockPos.iterate(blocked.add(-4, -7, -4), blocked.add(4, 7, 4))) {
            world.setBlockState(air, Blocks.AIR.getDefaultState());
        }

        // Um patamar oito blocos abaixo da obra não dá acesso ao construtor nesta altura.
        for (BlockPos floor : BlockPos.iterate(reachable.add(-3, -9, -3), blocked.add(3, -9, 3))) {
            world.setBlockState(floor, Blocks.STONE.getDefaultState());
        }

        ColonyFixture fixture = ColonyFixture.colonyAtWorld(ledge);
        VillagerEntity villager = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, ledge);
        villager.setBreedingAge(0);
        UUID worker = villager.getUuid();
        UUID colony = fixture.colony().id();
        fixture.owning(worker);
        VillageColonyMod.WORKERS.register(worker, colony).assign(ProfessionType.BUILDER);
        VillageColonyMod.STORAGES.register(WorkerStorage.of(worker, MinecraftTypeAdapter.toColonyPos(chestPos)));

        ResourceId planks = ResourceId.vanilla("oak_planks");
        BlueprintBlock first = new BlueprintBlock(new ColonyPos(1, 0, 0), planks);
        BlueprintBlock second = new BlueprintBlock(new ColonyPos(0, 0, 0), planks);
        Blueprint plan = Blueprint.of(ResourceId.vanilla("village/plains/houses/deferred_access"),
                List.of(first, second));
        ConstructionProject project = ConstructionProject.plan(colony, plan,
                MinecraftTypeAdapter.toColonyPos(reachable));
        project.moveTo(ConstructionState.PREPARING);
        project.moveTo(ConstructionState.BUILDING);
        VillageColonyMod.CONSTRUCTIONS.register(project);
        Task task = Task.create(colony, TaskType.BUILD, TaskPriority.CONSTRUCTION, ResourceType.OAK_PLANKS, 2);
        task.reserveFor(worker);
        BuilderWork.Job job = new BuilderWork.Job(task, project.id());

        try {
            context.assertTrue(project.nextBlock().orElseThrow().equals(first), "a obra deve começar pela peça sem acesso");
            context.assertTrue(!BuilderZone.isInsideZone(project, villager.getPos())
                            && !BuilderApproach.isWithinReach(villager.getPos(), blocked)
                            && BuilderApproach.isWithinReach(villager.getPos(), reachable),
                    "a primeira peça deve ficar fora do alcance e a segunda deve estar ao alcance");
            context.assertFalse(BuilderApproach.hasStandingSpotWithinReach(world, project, blocked),
                    "a primeira peça não pode ter lugar de pé perto dela");
            // Retoma o passo da obra após a navegação recusar a coluna sem piso e o patamar inferior.
            context.assertTrue(job.unreachable.reject(villager, blocked), "a coluna deve registrar a recusa");
            for (BlockPos column : BlockPos.iterate(reachable.add(-3, 0, -3), blocked.add(3, 0, 3))) {
                BlockPos surface = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, column);
                BuilderApproach.standingSpotNear(world, surface).ifPresent(foot ->
                        context.assertTrue(job.unreachable.reject(villager, foot), "o patamar deve registrar a recusa"));
            }

            context.assertTrue(BuilderWork.step(world, worker, job), "a obra deve continuar com o construtor");
            context.assertTrue(project.deferredPieces().stream().anyMatch(piece ->
                            piece.position().equals(project.worldPositionOf(first))
                                    && piece.reason() == SkipReason.UNREACHABLE),
                    "a primeira peça deve ficar em espera após a recusa dos destinos");
            context.assertTrue(project.nextBlock().orElseThrow().equals(second),
                    "a próxima peça deve ser a alcançável");

            for (int step = 0; step < BuilderWork.TICKS_PER_BLOCK; step++) {
                context.assertTrue(BuilderWork.step(world, worker, job), "o construtor soltou a obra");
            }

            context.assertTrue(world.getBlockState(blocked).isAir(), "a primeira peça deve continuar sem ser colocada");
            context.assertTrue(world.getBlockState(reachable).isOf(Blocks.OAK_PLANKS),
                    "o mesmo construtor deve colocar a peça alcançável");
            context.assertTrue(task.state() == TaskState.EXECUTING && task.executor().filter(worker::equals).isPresent(),
                    "o mesmo construtor deve manter a reserva");
        } finally {
            fixture.cleanUp();
            villager.discard();
            world.setBlockState(reachable, Blocks.AIR.getDefaultState());
            world.setBlockState(chestPos, Blocks.AIR.getDefaultState());
            world.setBlockState(ledge.down(), Blocks.AIR.getDefaultState());
            for (BlockPos floor : BlockPos.iterate(reachable.add(-3, -9, -3), blocked.add(3, -9, 3))) {
                world.setBlockState(floor, Blocks.AIR.getDefaultState());
            }
        }
        context.complete();
    }

    private static void forget(VillagerEntity villager) {
        WorkTargets.clear(villager.getUuid());
        villager.discard();
    }
}
