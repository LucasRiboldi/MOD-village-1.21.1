package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.BedExit;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.GlobalPos;

/** O aldeão preso vai para a cama dele (ADR-036 15). */
public class BedTeleportGameTest implements FabricGameTest {

    private static final BlockPos BED = new BlockPos(6, 2, 6);

    private static final BlockPos STAND = new BlockPos(1, 2, 1);

    /** Cama de duas metades, com o pé em {@code foot} e a cabeceira ao norte. */
    private static BlockPos placeBed(TestContext context, BlockPos foot) {
        BlockState state = Blocks.RED_BED.getDefaultState().with(BedBlock.FACING, Direction.NORTH);

        context.setBlockState(foot, state.with(BedBlock.PART, BedPart.FOOT));
        context.setBlockState(foot.north(), state.with(BedBlock.PART, BedPart.HEAD));

        return context.getAbsolutePos(foot.north());
    }

    /** Caixa de vidro em volta da cama: paredes e teto. */
    private static void enclose(TestContext context, BlockPos foot) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -2; dz <= 1; dz++) {
                for (int dy = 0; dy <= 2; dy++) {
                    BlockPos at = foot.add(dx, dy, dz);
                    boolean inside = dx == 0 && (dz == 0 || dz == -1) && dy < 2;

                    if (!inside) {
                        context.setBlockState(at, Blocks.GLASS.getDefaultState());
                    }
                }
            }
        }
    }

    /** Vidro em volta de quem está em {@link #STAND}: é ele que não tem saída, e não a cama (Regra 779). */
    private static void shutIn(TestContext context) {
        for (Direction side : Direction.Type.HORIZONTAL) {
            context.setBlockState(STAND.offset(side), Blocks.GLASS.getDefaultState());
            context.setBlockState(STAND.offset(side).up(), Blocks.GLASS.getDefaultState());
        }
        context.setBlockState(STAND.up(2), Blocks.GLASS.getDefaultState());
    }

    /** Chão de pedra sob o cenário: o vazio da arena não dá caminho. */
    private static void floor(TestContext context) {
        for (int x = 0; x <= 8; x++) {
            for (int z = 0; z <= 8; z++) {
                context.setBlockState(new BlockPos(x, 1, z), Blocks.STONE.getDefaultState());
            }
        }
    }

    private static VillagerEntity villagerHomedAt(TestContext context, BlockPos bed) {
        floor(context);

        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, STAND);
        ServerWorld world = context.getWorld();

                // A hora do mundo é global: à noite o cérebro o levaria para perto da cama antes da conta de tentativas.
        villager.setAiDisabled(true);
        villager.getBrain().remember(MemoryModuleType.HOME, GlobalPos.create(world.getRegistryKey(), bed));

        return villager;
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bed_teleport", tickLimit = 100)
    public void withNoPathHomeTheVillagerGoesToBed(TestContext context) {
        BlockPos bed = placeBed(context, BED);
        VillagerEntity villager = villagerHomedAt(context, bed);
        shutIn(context);

        context.waitAndRun(20, () -> {
            // Regra 142: a primeira conferência sem caminho só anota onde ele está; parado na segunda, vai.
            boolean first = NightHome.check(context.getWorld(), villager, villager.getUuid());

            context.assertTrue(!first, "foi para a cama na primeira conferência, sem chance de andar");

            boolean went = NightHome.check(context.getWorld(), villager, villager.getUuid());

            context.assertTrue(went, "o aldeão está fechado em vidro e não foi para a cama");
            context.assertTrue(villager.getBlockPos().isWithinDistance(bed, 3),
                    "o aldeão ficou em " + villager.getBlockPos().toShortString() + ", longe da cama");
            context.assertTrue(SafeLanding.fits(context.getWorld(), villager, villager.getPos()),
                    "o aldeão foi posto com o corpo dentro de bloco em " + villager.getPos());
            context.complete();
        });
    }

    /**
     * Regra 779 (jogo da 0.4.343, deserto): a casa inteira soterrada. A cama de que um adulto não sai a pé não recebe ninguém,
     * perde o dono e sai da conta de camas; com a porta livre de novo, volta a valer.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bed_teleport_sealed", tickLimit = 100)
    public void theBedNobodyWalksOutOfLosesItsOwner(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos bed = placeBed(context, BED);
        VillagerEntity child = villagerHomedAt(context, bed);
        child.setBaby(true);
        enclose(context, BED);
        BedExit.clearAll();
        UUID colonyId = UUID.randomUUID();
        Colony colony = Colony.create(colonyId, MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(STAND)));
        VillageColonyMod.WORKERS.register(child.getUuid(), colonyId);

        context.waitAndRun(10, () -> {
            try {
                var box = new com.villagecolony.core.colony.model.VillageBounds(bed.getX() - 1, bed.getY() - 2, bed.getZ() - 1,
                        bed.getX() + 1, bed.getY() + 2, bed.getZ() + 1);

                context.assertFalse(BedTeleport.toBed(world, child, child.getUuid(), "test"),
                        "Regra 779: a criança foi levada para a cama de uma casa fechada");
                context.assertTrue(BoxBeds.count(world, box).orElse(-1) == 0, "Regra 779: a cama sem saída entrou na conta");
                context.assertTrue(BedChoice.freeBeds(world, box).isEmpty(), "Regra 779: a cama sem saída foi oferecida");
                context.assertTrue(SealedBeds.release(world, colony) == 1 && BedTeleport.bedOf(world, child).isEmpty(),
                        "Regra 779: a cama sem saída continua com dono");

                // Uma porta no lugar do vidro ao pé da cama abre a saída.
                BlockPos door = context.getAbsolutePos(BED.south());
                BlockState oak = Blocks.OAK_DOOR.getDefaultState();
                world.setBlockState(door, oak.with(net.minecraft.block.DoorBlock.HALF, net.minecraft.block.enums.DoubleBlockHalf.LOWER), 18);
                world.setBlockState(door.up(), oak.with(net.minecraft.block.DoorBlock.HALF, net.minecraft.block.enums.DoubleBlockHalf.UPPER), 18);
                world.setBlockState(context.getAbsolutePos(BED.up(2)), Blocks.AIR.getDefaultState(), 18);
                world.setBlockState(context.getAbsolutePos(BED.south().up(2)), Blocks.AIR.getDefaultState(), 18);
                BedExit.clearAll();
                context.assertTrue(BoxBeds.count(world, box).orElse(-1) == 1, "com a porta, a cama volta a contar");
            } finally {
                VillageColonyMod.WORKERS.remove(child.getUuid());
                BedExit.clearAll();
                child.discard();
            }
            context.complete();
        });
    }

    /**
     * Teto baixo sobre a cama: ele vai para o lado dela, não para dentro do teto — Regra 114 (neve,
     * 23-10: 12 aldeões morreram sufocados segundos depois de serem levados para a cama).
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bed_teleport", tickLimit = 100)
    public void underALowCeilingTheVillagerStandsBesideTheBed(TestContext context) {
        BlockPos bed = placeBed(context, BED);
        VillagerEntity villager = villagerHomedAt(context, bed);

        context.setBlockState(BED.up(2), Blocks.STONE.getDefaultState());
        context.setBlockState(BED.north().up(2), Blocks.STONE.getDefaultState());

        context.waitAndRun(20, () -> {
            context.assertTrue(BedTeleport.toBed(context.getWorld(), villager, villager.getUuid(), "test"),
                    "havia chão livre ao lado da cama e o aldeão não foi");
            context.assertTrue(SafeLanding.fits(context.getWorld(), villager, villager.getPos()),
                    "o aldeão foi posto com a cabeça no teto em " + villager.getPos());
            context.assertTrue(villager.getBlockPos().isWithinDistance(bed, 3),
                    "o aldeão ficou em " + villager.getBlockPos().toShortString() + ", longe da cama");
            context.complete();
        });
    }

    /** Controle: com espaço até a cabeça, ele fica de pé no colchão, como antes. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bed_teleport", tickLimit = 100)
    public void withRoomOverheadTheVillagerStandsOnTheMattress(TestContext context) {
        BlockPos bed = placeBed(context, BED);
        VillagerEntity villager = villagerHomedAt(context, bed);

        context.waitAndRun(20, () -> {
            BedTeleport.toBed(context.getWorld(), villager, villager.getUuid(), "test");

            context.assertTrue(villager.getBlockPos().equals(bed),
                    "com espaço sobre a cama ele devia ficar nela, ficou em " + villager.getBlockPos().toShortString());
            context.complete();
        });
    }

    /** Sem cama, o preso vai ao chão do centro da vila — Regra 114 (savana, 23-10: 4 h preso). */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bed_teleport", tickLimit = 100)
    public void withNoBedTheStuckVillagerGoesToTheVillageCenter(TestContext context) {
        floor(context);

        BlockPos pit = new BlockPos(1, 2, 1);
        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, pit);
        Colony colony = Colony.create(UUID.randomUUID(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(7, 2, 7))));

        VillageColonyMod.COLONIES.register(colony);
        VillageColonyMod.WORKERS.register(villager.getUuid(), colony.id()).assign(ProfessionType.BUILDER);

        context.waitAndRun(20, () -> {
            try {
                for (int attempt = 0; attempt < BedTeleport.STUCK_ATTEMPTS; attempt++) {
                    BedTeleport.attempt(villager.getUuid(), villager.getBlockPos());
                }

                context.assertTrue(BedTeleport.tooManyAttempts(context.getWorld(), villager, villager.getUuid()),
                        "sem cama, cinco tentativas no mesmo lugar e o aldeão não saiu dali");
                context.assertTrue(villager.getBlockPos().isWithinDistance(context.getAbsolutePos(new BlockPos(7, 2, 7)), 3),
                        "o aldeão foi para " + villager.getBlockPos().toShortString() + ", não para o centro da vila");
            } finally {
                VillageColonyMod.WORKERS.remove(villager.getUuid());
                VillageColonyMod.COLONIES.remove(colony.id());
            }

            context.complete();
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bed_teleport", tickLimit = 100)
    public void withAPathHomeTheVillagerWalks(TestContext context) {
        BlockPos bed = placeBed(context, BED);
        VillagerEntity villager = villagerHomedAt(context, bed);

        // Este precisa pousar: a IA volta.
        villager.setAiDisabled(false);

        context.waitAndRun(20, () -> {
            context.assertTrue(villager.isOnGround(), "o aldeão ainda não pousou; o controle não mediria nada");

            // O cérebro anda sozinho à noite; o caminho em curso dele não é o que se mede.
            villager.getNavigation().stop();

            BlockPos before = villager.getBlockPos();
            boolean went = NightHome.check(context.getWorld(), villager, villager.getUuid());

            context.assertTrue(!went, "havia caminho até a cama e o aldeão foi teletransportado, de "
                    + before.toShortString() + " para a cama em " + bed.toShortString());
            context.assertTrue(villager.getBlockPos().equals(before), "o aldeão mudou de lugar sem andar");
            context.complete();
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bed_teleport", tickLimit = 100)
    public void fiveAttemptsInThePlaceSendTheVillagerToBed(TestContext context) {
        BlockPos bed = placeBed(context, BED);
        VillagerEntity villager = villagerHomedAt(context, bed);

        context.waitAndRun(20, () -> {
            ServerWorld world = context.getWorld();
            BlockPos feet = villager.getBlockPos();

            for (int attempt = 1; attempt < BedTeleport.STUCK_ATTEMPTS; attempt++) {
                BedTeleport.attempt(villager.getUuid(), feet);
            }

            context.assertTrue(!BedTeleport.tooManyAttempts(world, villager, villager.getUuid()),
                    "foi para a cama antes da quinta tentativa");

            // Uma tentativa longe dali recomeça a conta.
            BedTeleport.attempt(villager.getUuid(), feet.add(5, 0, 0));
            context.assertTrue(BedTeleport.attempts(villager.getUuid()) == 1,
                    "tentativa em outro lugar não recomeçou a conta");

            for (int attempt = 1; attempt < BedTeleport.STUCK_ATTEMPTS; attempt++) {
                BedTeleport.attempt(villager.getUuid(), feet.add(5, 0, 0));
            }

            context.assertTrue(BedTeleport.tooManyAttempts(world, villager, villager.getUuid()),
                    "cinco tentativas no mesmo lugar e o aldeão não foi para a cama");
            context.assertTrue(villager.getBlockPos().isWithinDistance(bed, 1.5),
                    "o aldeão ficou em " + villager.getBlockPos().toShortString() + ", longe da cama");
            context.complete();
        });
    }

    /**
     * O vaivém de um túnel para cada lado conta como o mesmo lugar — deserto, 2026-10-21: o mineiro
     * alternava x=110 e x=113, a conta recomeçava a cada troca e ele ficou 12 minutos preso.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bed_teleport", tickLimit = 100)
    public void goingBackAndForthOneTunnelStillSendsTheVillagerToBed(TestContext context) {
        BlockPos bed = placeBed(context, BED);
        VillagerEntity villager = villagerHomedAt(context, bed);


        context.waitAndRun(20, () -> {
            ServerWorld world = context.getWorld();
            BlockPos feet = villager.getBlockPos();
            BlockPos other = feet.add(-ClimbReshape.TUNNEL_LENGTH, 0, 0);

            for (int attempt = 0; attempt < BedTeleport.STUCK_ATTEMPTS; attempt++) {
                BedTeleport.attempt(villager.getUuid(), attempt % 2 == 0 ? feet : other);
            }

            context.assertTrue(BedTeleport.attempts(villager.getUuid()) == BedTeleport.STUCK_ATTEMPTS,
                    "o vaivém de um túnel recomeçou a conta: " + BedTeleport.attempts(villager.getUuid()));
            context.assertTrue(BedTeleport.tooManyAttempts(world, villager, villager.getUuid()),
                    "cinco trocas indo e voltando um túnel e o aldeão não foi para a cama");
            context.assertTrue(villager.getBlockPos().isWithinDistance(bed, 1.5),
                    "o aldeão ficou em " + villager.getBlockPos().toShortString() + ", longe da cama");
            context.complete();
        });
    }

    /** O levado para a cama fecha a porta da casa (ADR-037 V2, C3). */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bed_teleport", tickLimit = 100)
    public void goingToBedClosesTheHouseDoor(TestContext context) {
        BlockPos bed = placeBed(context, BED);
        VillagerEntity villager = villagerHomedAt(context, bed);

        BlockPos near = new BlockPos(BED.getX() + 2, BED.getY(), BED.getZ());

        for (BlockPos door : new BlockPos[] {near}) {
            context.setBlockState(door, Blocks.OAK_DOOR.getDefaultState()
                    .with(net.minecraft.block.DoorBlock.OPEN, true)
                    .with(net.minecraft.block.DoorBlock.HALF, net.minecraft.block.enums.DoubleBlockHalf.LOWER));
            context.setBlockState(door.up(), Blocks.OAK_DOOR.getDefaultState()
                    .with(net.minecraft.block.DoorBlock.OPEN, true)
                    .with(net.minecraft.block.DoorBlock.HALF, net.minecraft.block.enums.DoubleBlockHalf.UPPER));
        }

        context.waitAndRun(20, () -> {
            for (int attempt = 0; attempt < BedTeleport.STUCK_ATTEMPTS; attempt++) {
                BedTeleport.attempt(villager.getUuid(), villager.getBlockPos());
            }

            context.assertTrue(BedTeleport.tooManyAttempts(context.getWorld(), villager, villager.getUuid()),
                    "o aldeão não foi levado para a cama");
            context.assertTrue(!context.getBlockState(near).get(net.minecraft.block.DoorBlock.OPEN),
                    "a porta da casa ficou aberta");
            context.complete();
        });
    }

    /**
     * Regra 403: com um animal na corda, a noite não leva o pastor para a cama — a mesma cama fechada que leva o aldeão
     * comum ({@link #withNoPathHomeTheVillagerGoesToBed}) não o leva enquanto ele conduz, e o leva quando a condução acaba.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bed_teleport_leading", tickLimit = 100)
    public void theShepherdLeadingAnAnimalIsNotTakenToBed(TestContext context) {
        BlockPos bed = placeBed(context, BED);
        VillagerEntity shepherd = villagerHomedAt(context, bed);
        shutIn(context);
        BlockPos stand = shepherd.getBlockPos();

        context.waitAndRun(20, () -> {
            try {
                com.villagecolony.fabric.brain.WorkTargets.setLeadingAnimal(shepherd.getUuid(), stand.east(4), 2);

                boolean first = NightHome.check(context.getWorld(), shepherd, shepherd.getUuid());
                boolean second = NightHome.check(context.getWorld(), shepherd, shepherd.getUuid());

                context.assertTrue(!first && !second && shepherd.getBlockPos().equals(stand),
                        "Regra 403: o pastor com o animal na corda foi levado para a cama, de " + stand.toShortString()
                                + " para " + shepherd.getBlockPos().toShortString());

                com.villagecolony.fabric.brain.WorkTargets.clear(shepherd.getUuid());
                NightHome.check(context.getWorld(), shepherd, shepherd.getUuid());

                context.assertTrue(NightHome.check(context.getWorld(), shepherd, shepherd.getUuid()),
                        "sem o animal, a falta de caminho devia levar o pastor como leva qualquer aldeão");
            } finally {
                com.villagecolony.fabric.brain.WorkTargets.clear(shepherd.getUuid());
            }

            context.complete();
        });
    }
}
