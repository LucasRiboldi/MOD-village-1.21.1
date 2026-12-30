package com.villagecolony.fabric.work;

import com.villagecolony.gametest.Arena;
import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.pathing.MobNavigation;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.decoration.LeashKnotEntity;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.Optional;

/** O pastor traz o animal solto na corda e o amarra na cerca (ADR-038 P2b). */
public class ShepherdHerdingGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "shepherd_lead_avoids_house")
    public void theShepherdWithACowTakesTheOutsideRoute(TestContext context) {
        for (BlockPos at : BlockPos.iterate(new BlockPos(0, 0, 0), new BlockPos(7, 0, 7))) {
            context.setBlockState(at, Blocks.STONE);
        }
        for (BlockPos at : BlockPos.iterate(new BlockPos(2, 1, 3), new BlockPos(4, 3, 5))) {
            if (at.getY() == 3 || at.getX() == 2 || at.getX() == 4 || at.getZ() == 3 || at.getZ() == 5) {
                context.setBlockState(at, Blocks.STONE);
            }
        }
        BlockPos front = new BlockPos(2, 1, 4);
        BlockPos back = new BlockPos(4, 1, 4);
        putDoor(context, front, true);
        putDoor(context, back, true);
        VillagerEntity shepherd = context.spawnEntity(EntityType.VILLAGER, new BlockPos(1, 1, 4));
        shepherd.setOnGround(true);
        CowEntity cow = context.spawnEntity(EntityType.COW, new BlockPos(1, 1, 5));
        BlockPos goal = context.getAbsolutePos(new BlockPos(6, 1, 4));
        var navigation = (MobNavigation) shepherd.getNavigation();
        navigation.setCanPathThroughDoors(true);
        navigation.setCanEnterOpenDoors(true);
        long previousHour = context.getWorld().getTimeOfDay();
        try {
            context.getWorld().setTimeOfDay(1_000);
            var shortcut = navigation.findPathTo(goal, 0);
            BlockPos absoluteFront = context.getAbsolutePos(front);
            context.assertTrue(shortcut != null && shortcut.reachesTarget() && includes(shortcut, absoluteFront),
                    "o cenário precisa oferecer um atalho pela casa");
            context.assertTrue(navigation.startMovingAlong(shortcut, 0.5), "o atalho precisa estar em uso antes da guia");

            var herd = new ShepherdHerding.Herd(cow.getUuid(), goal, context.getWorld().getTime());
            cow.attachLeash(shepherd, true);
            herd.phase = ShepherdHerding.Phase.LEAD;
            context.assertTrue(ShepherdHerding.step(context.getWorld(), shepherd.getUuid(), herd),
                    "a condução precisa continuar");

            var outsideRoute = navigation.findPathTo(goal, 0);
            context.assertTrue(outsideRoute != null && outsideRoute.reachesTarget(), "faltou uma rota externa");
            context.assertFalse(includes(outsideRoute, absoluteFront) || includes(outsideRoute, context.getAbsolutePos(back)),
                    "o pastor com a vaca cortou caminho pela casa");

            putDoor(context, front, false);
            var withClosedDoor = navigation.findPathTo(goal, 0);
            context.assertTrue(withClosedDoor != null && withClosedDoor.reachesTarget()
                    && !includes(withClosedDoor, absoluteFront), "a condução tentou abrir a porta");

            WorkTargets.clear(shepherd.getUuid());
            var ordinaryRoute = navigation.findPathTo(goal, 0);
            context.assertTrue(ordinaryRoute != null && ordinaryRoute.reachesTarget()
                    && includes(ordinaryRoute, absoluteFront), "a restrição continuou após o fim da condução");
        } finally {
            context.getWorld().setTimeOfDay(previousHour);
            WorkTargets.clear(shepherd.getUuid());
            cow.discard();
            shepherd.discard();
        }
        context.complete();
    }

    private static boolean includes(Path path, BlockPos pos) {
        for (int index = 0; index < path.getLength(); index++) {
            if (path.getNodePos(index).equals(pos)) return true;
        }
        return false;
    }

    private static void putDoor(TestContext context, BlockPos pos, boolean open) {
        var door = Blocks.OAK_DOOR.getDefaultState().with(DoorBlock.FACING, Direction.EAST).with(DoorBlock.OPEN, open);
        context.setBlockState(pos, door);
        context.setBlockState(pos.up(), door.with(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "shepherd_protects_housed_animals", tickLimit = 40)
    public void theShepherdLeavesAnAnimalInsideAHouse(TestContext context) {
        BlockPos door = new BlockPos(4, 1, 2);
        for (BlockPos at : BlockPos.iterate(new BlockPos(2, 0, 2), new BlockPos(6, 3, 6))) {
            if (at.equals(door) || at.equals(door.up())) continue;
            if (at.getY() == 0 || at.getY() == 3 || at.getX() == 2 || at.getX() == 6
                    || at.getZ() == 2 || at.getZ() == 6) {
                context.setBlockState(at, Blocks.STONE.getDefaultState());
            }
        }
        var closed = Blocks.OAK_DOOR.getDefaultState();
        context.setBlockState(door, closed);
        context.setBlockState(door.up(), closed.with(net.minecraft.block.DoorBlock.HALF,
                net.minecraft.block.enums.DoubleBlockHalf.UPPER));

        ColonyFixture fixture = ColonyFixture.colonyAt(context, new BlockPos(4, 1, 4));
        insideTheArena(context, fixture);
        VillagerEntity shepherd = context.spawnEntity(EntityType.VILLAGER, new BlockPos(4, 1, 1));
        CowEntity housed = context.spawnEntity(EntityType.COW, new BlockPos(4, 1, 4));
        CowEntity loose = context.spawnEntity(EntityType.COW, new BlockPos(8, 1, 2));
        context.waitAndRun(5, () -> {
            try {
                var candidates = HerdCandidates.of(context.getWorld(), fixture.colony(), shepherd);
                context.assertFalse(candidates.contains(housed), "o pastor escolheu uma vaca dentro da casa fechada");
                context.assertTrue(candidates.contains(loose), "a vaca do lado de fora deixou de ser candidata");
                context.complete();
            } finally {
                fixture.cleanUp();
                shepherd.discard();
                housed.discard();
                loose.discard();
            }
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "shepherd_herding_the_shepherd_leads_a_loose_cow_to_the_fence", tickLimit = 60)
    public void theShepherdLeadsALooseCowToTheFence(TestContext context) {
        ColonyFixture fixture = ColonyFixture.colonyAt(context, new BlockPos(4, 1, 4));
        insideTheArena(context, fixture);
        BlockPos fence = new BlockPos(1, 1, 1);
        context.setBlockState(fence.down(), Blocks.STONE.getDefaultState());
        context.setBlockState(fence, Blocks.OAK_FENCE.getDefaultState());
        VillagerEntity shepherd = context.spawnEntity(EntityType.VILLAGER, new BlockPos(2, 1, 2));
        CowEntity cow = context.spawnEntity(EntityType.COW, new BlockPos(10, 1, 10));
        context.getWorld().setTimeOfDay(1_000);

        context.waitAndRun(5, () -> {
            try {
                fixture.owning(shepherd.getUuid());
                VillageColonyMod.WORKERS.register(shepherd.getUuid(), fixture.colony().id())
                        .assign(ProfessionType.SHEPHERD);

                Optional<ShepherdHerding.Herd> herd =
                        ShepherdHerding.start(context.getWorld(), fixture.colony(), shepherd);

                context.assertTrue(herd.isPresent() && herd.get().animal.equals(cow.getUuid()),
                        "o pastor não escolheu a vaca solta: kept=" + ShepherdFlock.isKept(context.getWorld(), cow)
                                + " leashed=" + cow.isLeashed() + " can=" + cow.canBeLeashed() + " herd=" + herd.isPresent()
                                + herd.map(chosen -> " escolhido=" + context.getWorld().getEntity(chosen.animal)).orElse(""));
                context.assertTrue(herd.get().fence.equals(context.getAbsolutePos(fence)),
                        "a cerca escolhida não é a mais perto");

                // Chega à vaca: põe a corda.
                shepherd.refreshPositionAndAngles(cow.getX() + 1, cow.getY(), cow.getZ(), 0, 0);
                ShepherdHerding.step(context.getWorld(), shepherd.getUuid(), herd.get());
                context.assertTrue(cow.getLeashHolder() == shepherd, "a vaca não está na corda do pastor");

                // Chega à cerca: amarra.
                BlockPos at = context.getAbsolutePos(new BlockPos(2, 1, 1));
                shepherd.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
                boolean goesOn = ShepherdHerding.step(context.getWorld(), shepherd.getUuid(), herd.get());

                context.assertTrue(!goesOn, "a coleta não terminou na cerca");
                context.assertTrue(cow.getLeashHolder() instanceof LeashKnotEntity knot
                                && knot.getAttachedBlockPos().equals(context.getAbsolutePos(fence)),
                        "a vaca não ficou amarrada na cerca");
                context.assertTrue(ShepherdFlock.isKept(context.getWorld(), cow), "a vaca amarrada não conta como guardada");
            } finally {
                // A vaca e o pastor ficam fora da arena de um bloco: largados, a vaca na corda entra na coleta do vizinho.
                cow.discard();
                shepherd.discard();
                fixture.cleanUp();
            }

            context.complete();
        });
    }

    /**
     * Regra 283: o pastor recolhe só o animal dentro da caixa da vila. O porco fora dela, mais perto do pastor que a
     * vaca de dentro, não é escolhido.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "shepherd_herding_only_inside_the_box", tickLimit = 40)
    public void theShepherdGathersOnlyInsideTheVillageBox(TestContext context) {
        ColonyFixture fixture = ColonyFixture.colonyAt(context, new BlockPos(4, 1, 4));
        insideTheArena(context, fixture);
        BlockPos post = new BlockPos(1, 1, 1);
        context.setBlockState(post.down(), Blocks.STONE.getDefaultState());
        context.setBlockState(post, Blocks.OAK_FENCE.getDefaultState());
        VillagerEntity shepherd = context.spawnEntity(EntityType.VILLAGER, new BlockPos(2, 1, 2));
        CowEntity cow = context.spawnEntity(EntityType.COW, new BlockPos(10, 1, 10));
        PigEntity pig = context.spawnEntity(EntityType.PIG, new BlockPos(2, 1, -3));
        cow.setAiDisabled(true);
        pig.setAiDisabled(true);

        context.waitAndRun(3, () -> {
            Optional<ShepherdHerding.Herd> herd;
            try {
                fixture.owning(shepherd.getUuid());
                VillageColonyMod.WORKERS.register(shepherd.getUuid(), fixture.colony().id())
                        .assign(ProfessionType.SHEPHERD);
                herd = ShepherdHerding.start(context.getWorld(), fixture.colony(), shepherd);
            } finally {
                fixture.cleanUp();
                pig.discard();
                cow.discard();
            }

            context.assertTrue(herd.isPresent() && herd.get().animal.equals(cow.getUuid()),
                    "o pastor não ficou com a vaca de dentro da caixa: "
                            + herd.map(chosen -> chosen.animal.equals(pig.getUuid()) ? "porco de fora" : "outro animal")
                            .orElse("nenhum"));
            context.complete();
        });
    }

    /**
     * A caixa da vila vai de 0 a 10: a vaca a (10, 10) fica longe da cerca, solta, e o bicho de outro teste fica fora
     * (Regra 283). As arenas ficam a 13 blocos uma da outra, e a busca pega o animal cuja borda encosta na caixa: a
     * caixa de 0 a 12 alcançava a galinha do vizinho em x = 13,2.
     */
    private static void insideTheArena(TestContext context, ColonyFixture fixture) {
        BlockPos from = context.getAbsolutePos(BlockPos.ORIGIN);
        BlockPos to = context.getAbsolutePos(new BlockPos(10, 4, 10));
        fixture.colony().restoreBounds(new VillageBounds(Math.min(from.getX(), to.getX()), from.getY(),
                Math.min(from.getZ(), to.getZ()), Math.max(from.getX(), to.getX()), to.getY(),
                Math.max(from.getZ(), to.getZ())));
    }

    /**
     * O pastor anda até a vaca, volta andando com ela na corda e a amarra (B5): sem teletransporte,
     * pela navegação do jogo, com o tique do servidor rodando a coleta.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "shepherd_herding_the_shepherd_walks_the_cow_to_the_fence", tickLimit = 600)
    public void theShepherdWalksTheCowToTheFence(TestContext context) {
        int floorY = 160;
        Arena.floor(context, 11, floorY, Blocks.STONE.getDefaultState());

        ColonyFixture fixture = ColonyFixture.colonyAt(context, new BlockPos(4, floorY + 1, 4));
        // A sete blocos do poste em cada eixo, a vaca não conta como "em curral" (a arena é fechada).
        BlockPos fence = new BlockPos(1, floorY + 1, 1);
        context.setBlockState(fence, Blocks.OAK_FENCE.getDefaultState());
        context.assertTrue(NearbyFences.isTetherPost(context.getWorld(), context.getAbsolutePos(fence)),
                "O poste do teste precisa estar a céu aberto.");
        VillagerEntity shepherd = context.spawnEntity(EntityType.VILLAGER, new BlockPos(2, floorY + 1, 2));
        CowEntity cow = context.spawnEntity(EntityType.COW, new BlockPos(8, floorY + 1, 8));
        cow.setAiDisabled(true);
        Arena.holdWorkTime(context, 1_000);

        context.waitAndRun(5, () -> {
            fixture.owning(shepherd.getUuid());
            VillageColonyMod.WORKERS.register(shepherd.getUuid(), fixture.colony().id())
                    .assign(ProfessionType.SHEPHERD);
            ShepherdHerding.plan(context.getWorld(), fixture.colony(), id -> false);
            context.assertTrue(ShepherdHerding.isHerding(shepherd.getUuid()), "o pastor não começou a coleta");
        });

        StringBuilder trace = new StringBuilder();

        for (int tick = 50; tick <= 550; tick += 50) {
            int at = tick;
            context.runAtTick(at, () -> trace.append(' ').append(at).append(':')
                    .append(ShepherdHerding.phaseOf(shepherd.getUuid()).map(Enum::name).orElse("-"))
                    .append('@').append(context.getRelativePos(shepherd.getBlockPos()).toShortString())
                    .append(cow.isLeashed() ? "+corda" : ""));
        }

        context.runAtTick(560, () -> {
            try {
                context.assertTrue(cow.getLeashHolder() instanceof LeashKnotEntity knot
                                && knot.getAttachedBlockPos().equals(context.getAbsolutePos(fence)),
                        "andando, o pastor não amarrou a vaca na cerca: corda=" + cow.getLeashHolder()
                                + ", fase=" + ShepherdHerding.phaseOf(shepherd.getUuid())
                                + ", trajeto" + trace);
            } finally {
                // A vaca e o pastor ficam fora da arena de um bloco: largados, a vaca na corda entra na coleta do vizinho.
                cow.discard();
                shepherd.discard();
                fixture.cleanUp();
            }

            context.complete();
        });
    }

    /** Regra 269: o prazo cresce com a distância; a 90 blocos do poste, 3.000 tiques ainda não estouram. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "shepherd_deadline_far_post", tickLimit = 40)
    public void aFarPostGivesTheShepherdMoreTime(TestContext context) {
        ColonyFixture fixture = ColonyFixture.colonyAt(context, new BlockPos(4, 1, 4));
        VillagerEntity shepherd = context.spawnEntity(EntityType.VILLAGER, new BlockPos(2, 1, 2));
        CowEntity cow = context.spawnEntity(EntityType.COW, new BlockPos(3, 1, 2));
        context.getWorld().setTimeOfDay(1_000);

        context.waitAndRun(5, () -> {
            try {
                fixture.owning(shepherd.getUuid());
                VillageColonyMod.WORKERS.register(shepherd.getUuid(), fixture.colony().id()).assign(ProfessionType.SHEPHERD);
                cow.attachLeash(shepherd, true);

                BlockPos farPost = context.getAbsolutePos(new BlockPos(2, 1, 2)).add(60, 0, 30);
                ShepherdHerding.Herd herd = new ShepherdHerding.Herd(cow.getUuid(), farPost, context.getWorld().getTime() - 3_000);
                herd.phase = ShepherdHerding.Phase.LEAD;

                context.assertTrue(ShepherdHerding.step(context.getWorld(), shepherd.getUuid(), herd),
                        "Regra 269: a 90 blocos do poste o pastor desistiu com 3.000 tiques");
                context.assertTrue(cow.getLeashHolder() == shepherd, "Regra 269: a vaca saiu da corda");
            } finally {
                fixture.cleanUp();
            }

            context.complete();
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "shepherd_single_claim", tickLimit = 40)
    public void twoShepherdsNeverFetchOrTakeTheSameAnimal(TestContext context) {
        ColonyFixture fixture = ColonyFixture.colonyAt(context, new BlockPos(4, 1, 4));
        insideTheArena(context, fixture);
        BlockPos post = new BlockPos(1, 1, 1);
        context.setBlockState(post.down(), Blocks.STONE.getDefaultState());
        context.setBlockState(post, Blocks.OAK_FENCE.getDefaultState());
        VillagerEntity first = context.spawnEntity(EntityType.VILLAGER, new BlockPos(2, 1, 2));
        VillagerEntity second = context.spawnEntity(EntityType.VILLAGER, new BlockPos(3, 1, 2));
        CowEntity cow = context.spawnEntity(EntityType.COW, new BlockPos(10, 1, 10));
        Arena.holdWorkTime(context, 1_000);

        context.waitAndRun(5, () -> {
            try {
                for (VillagerEntity shepherd : java.util.List.of(first, second)) {
                    fixture.owning(shepherd.getUuid());
                    VillageColonyMod.WORKERS.register(shepherd.getUuid(), fixture.colony().id())
                            .assign(ProfessionType.SHEPHERD);
                }
                var world = context.getWorld();
                ShepherdHerding.plan(world, fixture.colony(), id -> false);
                boolean firstAssigned = ShepherdHerding.isHerding(first.getUuid());
                context.assertTrue(firstAssigned != ShepherdHerding.isHerding(second.getUuid()),
                        "exatamente um pastor deve reservar a vaca antes de pegar a corda");
                VillagerEntity assigned = firstAssigned ? first : second;
                VillagerEntity rival = firstAssigned ? second : first;
                cow.attachLeash(assigned, true);
                rival.refreshPositionAndAngles(cow.getX() + 1, cow.getY(), cow.getZ(), 0, 0);
                var stale = new ShepherdHerding.Herd(cow.getUuid(), context.getAbsolutePos(post), world.getTime());
                context.assertFalse(ShepherdHerding.step(world, rival.getUuid(), stale),
                        "a coleta antiga precisa terminar quando a corda esta com outro pastor");
                context.assertTrue(cow.getLeashHolder() == assigned, "o pastor rival tomou a corda");
            } finally {
                cow.discard();
                first.discard();
                second.discard();
                fixture.cleanUp();
            }
            context.complete();
        });
    }

    /** Regra 269: quando a coleta acaba sem chegar, tenta o poste permitido mais perto. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "shepherd_deadline_tied_animal", tickLimit = 200)
    public void aDroppedAnimalUsesAnOutdoorPostInsteadOfAHouseFence(TestContext context) {
        ColonyFixture fixture = ColonyFixture.colonyAt(context, new BlockPos(4, 1, 4));
        BlockPos fence = new BlockPos(1, 1, 1);
        context.setBlockState(fence.down(), Blocks.STONE.getDefaultState());
        context.setBlockState(fence, Blocks.OAK_FENCE.getDefaultState());
        BlockPos porch = new BlockPos(4, 1, 2);
        context.setBlockState(porch.down(), Blocks.STONE.getDefaultState());
        context.setBlockState(porch, Blocks.OAK_FENCE.getDefaultState());
        context.setBlockState(porch.up(3), Blocks.OAK_PLANKS.getDefaultState());
        VillagerEntity shepherd = context.spawnEntity(EntityType.VILLAGER, new BlockPos(3, 1, 3));
        CowEntity cow = context.spawnEntity(EntityType.COW, new BlockPos(4, 1, 3));
        context.getWorld().setTimeOfDay(1_000);

        // A luz do céu debaixo do telhado novo é calculada à parte, e o prazo depende da máquina.
        int[] ticks = {0};
        context.forEachRemainingTick(() -> {
            ticks[0]++;

            if (cow.isRemoved() || ticks[0] < 5
                    || (ticks[0] < 180 && context.getWorld().isSkyVisible(context.getAbsolutePos(porch).up()))) {
                return;
            }

            try {
                fixture.owning(shepherd.getUuid());
                VillageColonyMod.WORKERS.register(shepherd.getUuid(), fixture.colony().id()).assign(ProfessionType.SHEPHERD);
                cow.attachLeash(shepherd, true);

                BlockPos farPost = context.getAbsolutePos(fence).add(60, 0, 30);
                ShepherdHerding.Herd herd = new ShepherdHerding.Herd(cow.getUuid(), farPost, context.getWorld().getTime() - 100_000);
                herd.phase = ShepherdHerding.Phase.LEAD;

                context.assertFalse(ShepherdHerding.step(context.getWorld(), shepherd.getUuid(), herd),
                        "a coleta vencida não acabou");
                context.assertTrue(cow.getLeashHolder() instanceof LeashKnotEntity knot
                                && knot.getAttachedBlockPos().equals(context.getAbsolutePos(fence)),
                        "Regra 269: a vaca ficou solta em vez de amarrada na cerca: " + cow.getLeashHolder());
            } finally {
                // A vaca e o pastor ficam fora da arena de um bloco: largados, a vaca na corda entra na coleta do vizinho.
                cow.discard();
                shepherd.discard();
                fixture.cleanUp();
            }

            context.complete();
        });
    }

    /**
     * Regra 299: a corda só é solta quando o animal chega ao lado de fora do portão. O pastor que chegou antes, com a
     * vaca ainda a 5 blocos, segue com ela na corda.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "shepherd_leash_until_the_gate", tickLimit = 40)
    public void theLeashStaysAttachedAsTheShepherdEntersAheadOfTheAnimal(TestContext context) {
        ColonyFixture fixture = ColonyFixture.colonyAt(context, new BlockPos(4, 1, 4));
        VillagerEntity shepherd = context.spawnEntity(EntityType.VILLAGER, new BlockPos(1, 1, 1));
        CowEntity cow = context.spawnEntity(EntityType.COW, new BlockPos(6, 1, 1));
        context.getWorld().setTimeOfDay(1_000);

        context.waitAndRun(5, () -> {
            try {
                fixture.owning(shepherd.getUuid());
                VillageColonyMod.WORKERS.register(shepherd.getUuid(), fixture.colony().id()).assign(ProfessionType.SHEPHERD);
                cow.attachLeash(shepherd, true);

                BlockPos outside = shepherd.getBlockPos();
                BlockPos gate = outside.add(0, 0, -1);
                BlockPos inside = outside.add(0, 0, -2);
                context.getWorld().setBlockState(gate, Blocks.OAK_FENCE_GATE.getDefaultState());
                ShepherdPens.Pen pen = new ShepherdPens.Pen(gate, inside, outside, java.util.Set.of(inside), false);
                ShepherdHerding.Herd herd = new ShepherdHerding.Herd(cow.getUuid(), gate, context.getWorld().getTime());
                herd.pen = pen;
                herd.phase = ShepherdHerding.Phase.LEAD;

                context.assertTrue(ShepherdHerding.step(context.getWorld(), shepherd.getUuid(), herd),
                        "a coleta acabou com a vaca longe do portão");
                context.assertTrue(herd.phase == ShepherdHerding.Phase.JUMP_IN && cow.getLeashHolder() == shepherd,
                        "Regras 299 e 479: o pastor deve iniciar a entrada mantendo a vaca na guia");
            } finally {
                fixture.cleanUp();
            }

            context.complete();
        });
    }

    /** Regra 167: o excedente solto continua disponível para coleta, pois o abate exige um curral. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "shepherd_herd_collects_loose_surplus", tickLimit = 40)
    public void theClosestStrayCanBeCollectedEvenWithAnAdultSurplus(TestContext context) {
        ColonyFixture fixture = ColonyFixture.colonyAt(context, new BlockPos(4, 1, 4));
        VillagerEntity shepherd = context.spawnEntity(EntityType.VILLAGER, new BlockPos(0, 1, 0));
        java.util.List<CowEntity> cows = new java.util.ArrayList<>();
        cows.add(context.spawnEntity(EntityType.COW, new BlockPos(1, 1, 0)));

        for (BlockPos far : java.util.List.of(new BlockPos(7, 1, 7), new BlockPos(6, 1, 7), new BlockPos(7, 1, 6),
                new BlockPos(5, 1, 7), new BlockPos(7, 1, 5), new BlockPos(6, 1, 6))) {
            cows.add(context.spawnEntity(EntityType.COW, far));
        }

        cows.forEach(cow -> cow.setBreedingAge(0));
        context.getWorld().setTimeOfDay(1_000);

        context.waitAndRun(5, () -> {
            try {
                fixture.owning(shepherd.getUuid());
                VillageColonyMod.WORKERS.register(shepherd.getUuid(), fixture.colony().id()).assign(ProfessionType.SHEPHERD);

                var picked = HerdCandidates.of(context.getWorld(), fixture.colony(), shepherd);
                context.assertFalse(ShepherdFlock.isPenned(context.getWorld(), cows.getFirst()),
                        "a vaca ao lado do pastor deve estar solta");
                context.assertTrue(!picked.isEmpty() && picked.getFirst().equals(cows.getFirst()),
                        "o pastor deve escolher a vaca solta mais próxima mesmo com excedente");
            } finally {
                cows.forEach(cow -> cow.discard());
                fixture.cleanUp();
            }

            context.complete();
        });
    }

    /**
     * Regras 309 e 572: dentro do prazo, a coleta rumo ao curral continua fora do expediente e refaz a corda que se solta.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "shepherd_pen_after_hours", tickLimit = 40)
    public void aHerdToAPenContinuesAtNightWithinTheDeadline(TestContext context) {
        ColonyFixture fixture = ColonyFixture.colonyAt(context, new BlockPos(4, 1, 4));
        VillagerEntity shepherd = context.spawnEntity(EntityType.VILLAGER, new BlockPos(1, 1, 1));
        CowEntity cow = context.spawnEntity(EntityType.COW, new BlockPos(3, 1, 1));

        context.waitAndRun(5, () -> {
            try {
                fixture.owning(shepherd.getUuid());
                VillageColonyMod.WORKERS.register(shepherd.getUuid(), fixture.colony().id()).assign(ProfessionType.SHEPHERD);
                cow.attachLeash(shepherd, true);

                // O curral a 90 blocos, a coleta ainda dentro do prazo, e de noite.
                BlockPos outside = shepherd.getBlockPos().add(60, 0, 30);
                BlockPos gate = outside.add(0, 0, 1);
                BlockPos inside = outside.add(0, 0, 2);
                ShepherdPens.Pen pen = new ShepherdPens.Pen(gate, inside, outside, java.util.Set.of(inside), true);
                ShepherdHerding.Herd herd = new ShepherdHerding.Herd(cow.getUuid(), gate, context.getWorld().getTime());
                herd.pen = pen;
                herd.phase = ShepherdHerding.Phase.LEAD;
                context.getWorld().setTimeOfDay(18_000);

                context.assertTrue(ShepherdHerding.step(context.getWorld(), shepherd.getUuid(), herd),
                        "Regra 309: a coleta rumo ao curral desistiu por prazo ou fora do expediente");
                context.assertTrue(cow.getLeashHolder() == shepherd, "Regra 309: a vaca foi solta fora do curral");

                cow.detachLeash(true, false);

                context.assertTrue(ShepherdHerding.step(context.getWorld(), shepherd.getUuid(), herd)
                                && herd.phase == ShepherdHerding.Phase.FETCH,
                        "Regra 309: com a corda solta, o pastor não voltou para buscar a vaca (fase " + herd.phase + ")");
            } finally {
                context.getWorld().setTimeOfDay(1_000);
                fixture.cleanUp();
            }

            context.complete();
        });
    }

    /** Regra 572: o prazo libera o pastor para o resgate noturno. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "shepherd_pen_lead_deadline", tickLimit = 40)
    public void anExpiredLeadTiesTheSheepToTheNearbyPost(TestContext context) {
        var world = context.getWorld();
        BlockPos penSide = context.getAbsolutePos(new BlockPos(1, 1, 1));
        BlockPos post = new BlockPos(5, 1, 5);
        context.setBlockState(post.down(), Blocks.STONE);
        context.setBlockState(post, Blocks.OAK_FENCE);
        var shepherd = context.spawnEntity(EntityType.VILLAGER, new BlockPos(2, 1, 2));
        var sheep = context.spawnEntity(EntityType.SHEEP, new BlockPos(4, 1, 5));
        var outside = penSide.add(60, 0, 30);
        var pen = new ShepherdPens.Pen(outside.north(), outside.north(2), outside,
                java.util.Set.of(outside.north(2)), true);
        var herd = new ShepherdHerding.Herd(sheep.getUuid(), pen.gate(), world.getTime() - 100_000);
        herd.pen = pen;
        herd.phase = ShepherdHerding.Phase.LEAD;

        try {
            sheep.attachLeash(shepherd, true);
            WorkTargets.setLeadingAnimal(shepherd.getUuid(), outside, 2);
            context.assertTrue(NearbyFences.isTetherPost(world, context.getAbsolutePos(post)),
                    "o cenário não tem um poste onde amarrar a ovelha");
            context.assertFalse(ShepherdHerding.step(world, shepherd.getUuid(), herd),
                    "a condução ao curral continuou depois do prazo");
            context.assertTrue(sheep.getLeashHolder() instanceof LeashKnotEntity knot
                            && knot.getAttachedBlockPos().equals(context.getAbsolutePos(post)),
                    "a ovelha não ficou amarrada no poste próximo");
            context.assertFalse(WorkTargets.isLeadingAnimal(shepherd.getUuid()),
                    "o destino de condução ainda bloqueia o resgate do pastor");
        } finally {
            WorkTargets.clear(shepherd.getUuid());
            sheep.discard();
            shepherd.discard();
        }
        context.complete();
    }
}
