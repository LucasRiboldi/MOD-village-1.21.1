package com.villagecolony.gametest;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.core.worker.service.ProfessionAssigner;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.event.VillageDetectionHandler;
import com.villagecolony.fabric.integration.VillageFoundation;
import com.villagecolony.fabric.integration.StructureBlueprintReader;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;

import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Prova a fundação física e profissional de uma vila recém-detectada. */
public class VillageFoundationGameTest implements FabricGameTest {

    /** Sem uma casa pronta a fundação aguarda: nunca semeia camas ou moradores ao relento. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE,
            batchId = "aaa_village_foundation", tickLimit = 120)
    public void aVillageWithoutItsBigHouseDoesNotReceiveOutdoorBeds(TestContext context) {
        BlockPos anchor = context.getAbsolutePos(new BlockPos(1, 1, 1))
                .add(1000000, 0, 1009000);
        Colony colony = Colony.create(
                UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(anchor));
        VillageColonyMod.COLONIES.register(colony);
        prepareFoundationTerrain(context.getWorld(), anchor);

        try {
            VillageFoundation.Result result = VillageFoundation.ensure(
                    context.getWorld(), colony, colony.center(), VillageColonyMod.WORKERS, false);

            context.assertFalse(result.changed(),
                    "sem BigHouseMOD a fundação criou cama ou morador: " + result);
            context.assertTrue(countBlocks(context.getWorld(), anchor, 20, Blocks.WHITE_BED) == 0,
                    "sem BigHouseMOD nasceram camas ao ar livre");
        } finally {
            cleanUp(context.getWorld(), colony, anchor);
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE,
            batchId = "aaa_village_foundation", tickLimit = 120)
    public void aNewVillageReceivesEveryProfessionHomeAndChest(TestContext context) {
        BlockPos anchor = context.getAbsolutePos(new BlockPos(1, 1, 1))
                .add(1000000, 0, 1000000);
        Colony colony = Colony.create(
                UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(anchor));
        VillageColonyMod.COLONIES.register(colony);
        prepareFoundationTerrain(context.getWorld(), anchor);

        // O mineiro e o lenhador vão para a casa do ofício (Regra 472), que pode ficar num pedaço não carregado.
        ColonyVillagers.afterHolding(context, anchor, () -> {
            try {
                VillageDetectionHandler.runFoundationNow(context.getWorld(), colony);
                checkFoundation(context, colony);
            } finally {
                cleanUpFoundation(context, colony);
            }
            context.complete();
        });
    }

    private static void checkFoundation(TestContext context, Colony colony) {
        Building house = VillageColonyMod.BUILDINGS.ofColony(colony.id()).stream()
                .filter(building -> building.blueprint().equals(
                        StructureBlueprintReader.BIG_HOUSE_MOD))
                .findFirst()
                .orElseThrow(() -> new AssertionError("BigHouseMOD nao foi registrada"));

        List<Worker> crew = VillageColonyMod.WORKERS.ofColony(colony.id());
        context.assertTrue(
                crew.size() >= ProfessionAssigner.FOUNDATION_ORDER.size(),
                "a fundacao registrou " + crew.size() + " trabalhadores");

        Set<ColonyPos> assignedChests = new HashSet<>();
        for (ProfessionType role : ProfessionAssigner.FOUNDATION_ORDER) {
            Worker worker = workerWith(crew, role);
            VillagerEntity villager = ColonyVillagers.find(context.getWorld(), worker.villagerId());

            context.assertTrue(
                    villager != null && villager.isAlive(),
                    role + " nao tem aldeao vivo");
            context.assertTrue(
                    hasBedHome(context.getWorld(), villager),
                    role + " nao recebeu cama vinculada");
            context.assertTrue(
                    VillageColonyMod.STORAGES.hasStorage(worker.villagerId()),
                    role + " nao recebeu bau proprio");

            assertStorageInsideHouse(context, house, worker.villagerId());
            ColonyPos chest = VillageColonyMod.STORAGES.of(worker.villagerId())
                    .orElseThrow(() -> new AssertionError("bau ausente"))
                    .chestPosition();
            context.assertTrue(
                    assignedChests.add(chest),
                    role + " compartilhou o bau " + chest);
        }

        context.assertTrue(
                assignedChests.size() == ProfessionAssigner.FOUNDATION_ORDER.size(),
                "a BigHouseMOD nao reservou sete baus distintos");

        context.assertTrue(
                countBlocks(context, house, Blocks.WHITE_BED) == 14,
                "BigHouseMOD deveria conter 7 camas completas");
        context.assertTrue(
                countBlocks(context, house, Blocks.CHEST) == 7,
                "BigHouseMOD deveria conter 7 baus");
        context.assertTrue(
                countBlocks(context, house, Blocks.JIGSAW) == 0
                        && countBlocks(context, house, Blocks.STRUCTURE_BLOCK) == 0
                        && countBlocks(context, house, Blocks.STRUCTURE_VOID) == 0,
                "BigHouseMOD nao pode colocar blocos de geracao no mundo");
    }

    private static void cleanUpFoundation(TestContext context, Colony colony) {
        List<UUID> workerIds = VillageColonyMod.WORKERS.ofColony(colony.id())
                .stream()
                .map(Worker::villagerId)
                .toList();

        for (UUID workerId : workerIds) {
            VillagerEntity worker = ColonyVillagers.find(context.getWorld(), workerId);
            if (worker != null) {
                worker.discard();
            }
        }

        ColonyFixture fixture = ColonyFixture.create().owning(colony);
        workerIds.forEach(fixture::owning);
        fixture.cleanUp();
    }

    /**
     * Regra 298: a fundação conta os adultos da vila primeiro e só faz nascer o que falta para os 8 ofícios e o Zelador
     * (Regra 439) — com 3 na vila, nascem 6, cada um numa cama da BigHouseMOD com o bilhete tomado; a cama que sobra pode
     * ir a um titular da vila.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE,
            batchId = "aaa_village_foundation", tickLimit = 120)
    public void theFoundationOnlyFillsUpToEightAdults(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos anchor = context.getAbsolutePos(new BlockPos(1, 1, 1))
                .add(1000000, 0, 1003000);
        Colony colony = Colony.create(
                UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(anchor));
        VillageColonyMod.COLONIES.register(colony);
        prepareFoundationTerrain(world, anchor);
        spawnLocals(world, anchor, 3);

        try {
            VillageDetectionHandler.runFoundationNow(world, colony);

            Building house = houseOf(colony);
            List<BlockPos> beds = bedHeads(world, house);
            long taken = beds.stream().filter(bed -> world.getPointOfInterestStorage().getType(bed).isPresent()
                    && world.getPointOfInterestStorage().getFreeTickets(bed) == 0).count();

            context.assertTrue(beds.size() == 7,
                    "a BigHouseMOD deveria ter 7 camas, tem " + beds.size());
            context.assertTrue(VillageColonyMod.WORKERS.ofColony(colony.id()).size() == 9,
                    "os 3 adultos da vila e os nascidos deviam somar 9 (Regra 439), somam "
                            + VillageColonyMod.WORKERS.ofColony(colony.id()).size());
            int residents = residents(world, house).size();

            context.assertTrue(residents >= 5 && residents <= beds.size() && taken == residents,
                    "deviam morar de 5 a 7 nas camas, cada um com a cama tomada: moram " + residents
                            + " com " + taken + " camas tomadas");
        } finally {
            cleanUp(world, colony, anchor);
        }

        context.complete();
    }

    /** Regra 298: a vila que já tem 9 adultos não ganha ninguém na fundação. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE,
            batchId = "aaa_village_foundation", tickLimit = 120)
    public void aVillageWithEightAdultsGetsNoNewborn(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos anchor = context.getAbsolutePos(new BlockPos(1, 1, 1))
                .add(1000000, 0, 1006000);
        Colony colony = Colony.create(
                UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(anchor));
        VillageColonyMod.COLONIES.register(colony);
        prepareFoundationTerrain(world, anchor);
        spawnLocals(world, anchor, 9);

        try {
            VillageDetectionHandler.runFoundationNow(world, colony);

            context.assertTrue(VillageColonyMod.WORKERS.ofColony(colony.id()).size() == 9,
                    "a vila de 9 adultos ganhou gente na fundação: "
                            + VillageColonyMod.WORKERS.ofColony(colony.id()).size() + " aldeões");
        } finally {
            cleanUp(world, colony, anchor);
        }

        context.complete();
    }

    /** Adultos da vila, longe da casa e uns ao lado dos outros. */
    private static void spawnLocals(ServerWorld world, BlockPos anchor, int count) {
        for (int index = 0; index < count; index++) {
            VillagerEntity local = net.minecraft.entity.EntityType.VILLAGER.create(world);
            local.refreshPositionAndAngles(anchor.add(-18 + index, 0, -18), 0.0F, 0.0F);
            world.spawnEntity(local);
        }
    }

    /** A vila nova nasce com um aldeão de cada profissão e o Zelador: o que falta para os 9 nasce adulto (Regras 259 e 439). */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE,
            batchId = "aaa_village_foundation", tickLimit = 120)
    public void aNewVillageGetsOneVillagerOfEveryProfession(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos anchor = context.getAbsolutePos(new BlockPos(1, 1, 1))
                .add(1000000, 0, 1009000);
        Colony colony = Colony.create(
                UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(anchor));
        VillageColonyMod.COLONIES.register(colony);
        prepareFoundationTerrain(world, anchor);

        try {
            VillageDetectionHandler.runFoundationNow(world, colony);

            java.util.Set<com.villagecolony.core.worker.model.ProfessionType> trades =
                    java.util.EnumSet.noneOf(com.villagecolony.core.worker.model.ProfessionType.class);

            VillageColonyMod.WORKERS.ofColony(colony.id())
                    .forEach(worker -> worker.profession().ifPresent(trades::add));

            // Os oito ofícios da primeira leva e o Zelador (Regra 439).
            for (com.villagecolony.core.worker.model.ProfessionType type
                    : com.villagecolony.core.worker.service.ProfessionAssigner.GROWTH_ORDER) {
                context.assertTrue(trades.contains(type), "a vila nova nasceu sem " + type + ": " + trades
                        + " em " + VillageColonyMod.WORKERS.ofColony(colony.id()).size() + " aldeões");
            }

            context.assertTrue(trades.contains(com.villagecolony.core.worker.model.ProfessionType.GROUNDSKEEPER),
                    "Regra 439: a vila nova nasceu sem Zelador: " + trades);
        } finally {
            cleanUp(world, colony, anchor);
        }

        context.complete();
    }

    /** Regra 396: o nitwit não conta como adulto da fundação; a vila de 6 com 2 nitwits ganha construtor e fazendeiro. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE,
            batchId = "aaa_village_foundation", tickLimit = 120)
    public void nitwitsDoNotCountForTheFirstBatch(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos anchor = context.getAbsolutePos(new BlockPos(1, 1, 1)).add(1000000, 0, 1012000);
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(anchor));
        VillageColonyMod.COLONIES.register(colony);
        prepareFoundationTerrain(world, anchor);
        spawnLocals(world, anchor, 6);
        world.getEntitiesByClass(VillagerEntity.class, new net.minecraft.util.math.Box(anchor).expand(24),
                        VillagerEntity::isAlive).stream().limit(2)
                .forEach(local -> local.setVillagerData(
                        local.getVillagerData().withProfession(net.minecraft.village.VillagerProfession.NITWIT)));

        try {
            VillageDetectionHandler.runFoundationNow(world, colony);
            Set<ProfessionType> trades = java.util.EnumSet.noneOf(ProfessionType.class);
            VillageColonyMod.WORKERS.ofColony(colony.id()).forEach(worker -> worker.profession().ifPresent(trades::add));

            for (ProfessionType type : ProfessionAssigner.GROWTH_ORDER) {
                context.assertTrue(trades.contains(type), "a vila com 2 nitwits nasceu sem " + type + ": " + trades);
            }
        } finally {
            cleanUp(world, colony, anchor);
        }

        context.complete();
    }

    /** N1, 2026-09-24: quem morre não é reposto pela passagem seguinte. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE,
            batchId = "aaa_village_foundation", tickLimit = 120)
    public void aDeadResidentIsNotReplacedByTheNextPass(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos anchor = context.getAbsolutePos(new BlockPos(1, 1, 1))
                .add(1000000, 0, 1006000);
        Colony colony = Colony.create(
                UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(anchor));
        VillageColonyMod.COLONIES.register(colony);
        prepareFoundationTerrain(world, anchor);

        ColonyVillagers.afterHolding(context, anchor, () -> {
            try {
                VillageDetectionHandler.runFoundationNow(world, colony);

                Building house = houseOf(colony);
                List<VillagerEntity> before = ColonyVillagers.residents(world, colony.id(), house);

                // Os 7 moram nas casas da colônia: o mineiro, na casa dele (Regra 472).
                context.assertTrue(before.size() == 7,
                        "a fundacao deveria criar 7 moradores, criou " + before.size());

                VillagerEntity victim = before.get(0);
                BlockPos victimBed = victim.getBrain()
                        .getOptionalRegisteredMemory(MemoryModuleType.HOME)
                        .orElseThrow()
                        .pos();

                java.util.Set<UUID> alive = new java.util.HashSet<>();

                allVillagers(world, house).forEach(villager -> alive.add(villager.getUuid()));
                victim.kill();
                VillageDetectionHandler.runFoundationNow(world, colony);

                // Ninguém nasce no lugar do morto. A cama dele fica livre, ou vai para um aldeão que já morava na vila sem
                // cama (o fazendeiro, na casa grande da Regra 369, que tem baú ao lado de cada cama).
                List<VillagerEntity> after = allVillagers(world, house);

                context.assertTrue(after.size() == alive.size() - 1
                                && after.stream().allMatch(villager -> alive.contains(villager.getUuid())),
                        "a segunda passagem repos o morto: " + after.size() + " vivos, eram " + alive.size());
                context.assertTrue(
                        world.getPointOfInterestStorage().getFreeTickets(victimBed) == 1
                                || after.stream().anyMatch(villager -> villager.getBrain()
                                        .getOptionalRegisteredMemory(MemoryModuleType.HOME)
                                        .filter(home -> home.pos().equals(victimBed)).isPresent()),
                        "a cama do morto nao ficou livre nem com um morador da vila");
            } finally {
                cleanUp(world, colony, anchor);
            }
            context.complete();
        });
    }

    /**
     * Regra 506: com cama vaga na casa grande, a passagem seguinte não tira da casa do ofício o titular que dorme nela.
     * A casa é posta pelo teste, porque a do mineiro depende de o sorteio achar lugar para o arco.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE,
            batchId = "aaa_village_foundation", tickLimit = 120)
    public void theTradeHomeResidentStaysWhenABedOfTheBigHouseIsFree(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos anchor = context.getAbsolutePos(new BlockPos(1, 1, 1)).add(1000000, 0, 1012000);
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(anchor));
        VillageColonyMod.COLONIES.register(colony);
        prepareFoundationTerrain(world, anchor);

        ColonyVillagers.afterHolding(context, anchor, () -> {
            try {
                VillageDetectionHandler.runFoundationNow(world, colony);

                Building house = houseOf(colony);
                VillagerEntity resident = residents(world, house).getFirst();
                com.villagecolony.core.worker.model.ProfessionType trade = VillageColonyMod.WORKERS.find(resident.getUuid())
                        .flatMap(Worker::profession).orElseThrow();
                // A casa do ofício fica acima do chão, longe de qualquer casa posta pela fundação.
                BlockPos foot = anchor.add(0, 40, 0);
                net.minecraft.block.BlockState bed = net.minecraft.block.Blocks.RED_BED.getDefaultState()
                        .with(BedBlock.FACING, net.minecraft.util.math.Direction.NORTH);
                world.setBlockState(foot, bed.with(BedBlock.PART, net.minecraft.block.enums.BedPart.FOOT), 2);
                world.setBlockState(foot.north(), bed.with(BedBlock.PART, net.minecraft.block.enums.BedPart.HEAD), 2);
                VillageColonyMod.BUILDINGS.register(new Building(UUID.randomUUID(), colony.id(),
                        new com.villagecolony.core.type.ResourceId("villagecolony", "colony/plains/majest_"
                                + trade.name().toLowerCase(java.util.Locale.ROOT)),
                        MinecraftTypeAdapter.toColonyPos(foot.add(-2, -1, -2)),
                        MinecraftTypeAdapter.toColonyPos(foot.add(2, 3, 2)), true));
                // Sobram camas na casa grande: a que ele deixa e as de três mortos, mais do que os moradores de fora dela.
                VillageFoundation.giveHome(world, resident, foot);
                residents(world, house).stream().limit(3).forEach(VillagerEntity::kill);

                VillageDetectionHandler.runFoundationNow(world, colony);

                BlockPos home = resident.getBrain().getOptionalRegisteredMemory(MemoryModuleType.HOME).orElseThrow().pos();
                context.assertTrue(home.equals(foot.north()), "Regra 506: o titular (" + trade
                        + ") saiu da casa do ofício para " + home.toShortString());
            } finally {
                world.setBlockState(anchor.add(0, 40, -1), net.minecraft.block.Blocks.AIR.getDefaultState(), 2);
                world.setBlockState(anchor.add(0, 40, 0), net.minecraft.block.Blocks.AIR.getDefaultState(), 2);
                cleanUp(world, colony, anchor);
            }
            context.complete();
        });
    }

    private static Building houseOf(Colony colony) {
        return VillageColonyMod.BUILDINGS.ofColony(colony.id()).stream()
                .filter(building -> building.blueprint().equals(
                        StructureBlueprintReader.BIG_HOUSE_MOD))
                .findFirst()
                .orElseThrow(() -> new AssertionError("BigHouseMOD nao foi registrada"));
    }

    /** A cabeça de cada cama: é onde o Vanilla registra o ponto de interesse. */
    private static List<BlockPos> bedHeads(ServerWorld world, Building house) {
        List<BlockPos> feet = new java.util.ArrayList<>();

        for (int x = house.min().x(); x <= house.max().x(); x++) {
            for (int y = house.min().y(); y <= house.max().y(); y++) {
                for (int z = house.min().z(); z <= house.max().z(); z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    net.minecraft.block.BlockState state = world.getBlockState(pos);

                    if (state.getBlock() instanceof BedBlock
                            && state.get(net.minecraft.state.property.Properties.BED_PART)
                            == net.minecraft.block.enums.BedPart.HEAD) {
                        feet.add(pos);
                    }
                }
            }
        }

        return feet;
    }

    /** Todos os aldeões vivos em volta da casa, com cama ou sem, até a casa do ofício do mineiro (Regra 472), a uns 50 blocos. */
    private static List<VillagerEntity> allVillagers(ServerWorld world, Building house) {
        return world.getEntitiesByClass(VillagerEntity.class, new net.minecraft.util.math.Box(
                MinecraftTypeAdapter.toBlockPos(house.min()).toCenterPos(),
                MinecraftTypeAdapter.toBlockPos(house.max()).toCenterPos()).expand(80.0), VillagerEntity::isAlive);
    }

    /** Aldeões vivos cuja cama fica dentro da casa. */
    private static List<VillagerEntity> residents(ServerWorld world, Building house) {
        return allVillagers(world, house).stream()
                .filter(villager -> villager.getBrain().getOptionalRegisteredMemory(MemoryModuleType.HOME)
                        .map(home -> house.contains(MinecraftTypeAdapter.toColonyPos(home.pos()))).orElse(false))
                .toList();
    }

    private static void cleanUp(ServerWorld world, Colony colony, BlockPos anchor) {
        List<UUID> workerIds = VillageColonyMod.WORKERS.ofColony(colony.id())
                .stream()
                .map(Worker::villagerId)
                .toList();

        world.getEntitiesByClass(VillagerEntity.class,
                        net.minecraft.util.math.Box.of(anchor.toCenterPos(), 90.0, 40.0, 90.0),
                        villager -> true)
                .forEach(VillagerEntity::discard);

        ColonyFixture fixture = ColonyFixture.create().owning(colony);
        workerIds.forEach(fixture::owning);
        fixture.cleanUp();
    }

    private static void prepareFoundationTerrain(ServerWorld world, BlockPos anchor) {
        world.getChunk(anchor);

        for (int dx = -20; dx <= 20; dx++) {
            for (int dz = -20; dz <= 20; dz++) {
                BlockPos floor = anchor.add(dx, -1, dz);
                world.setBlockState(floor, net.minecraft.block.Blocks.STONE.getDefaultState());

                for (int dy = 0; dy <= 12; dy++) {
                    world.setBlockState(
                            anchor.add(dx, dy, dz),
                            net.minecraft.block.Blocks.AIR.getDefaultState());
                }
            }
        }
    }

    private static Worker workerWith(List<Worker> workers, ProfessionType role) {
        return workers.stream()
                .filter(worker -> worker.profession().filter(role::equals).isPresent())
                .findFirst()
                .orElseThrow(() -> new AssertionError("funcao ausente: " + role));
    }

    private static boolean hasBedHome(ServerWorld world, VillagerEntity villager) {
        return villager.getBrain()
                .getOptionalRegisteredMemory(MemoryModuleType.HOME)
                .filter(home -> home.dimension().equals(world.getRegistryKey()))
                .map(GlobalPos::pos)
                .map(world::getBlockState)
                .map(state -> state.getBlock() instanceof BedBlock)
                .orElse(false);
    }

    private static int countBlocks(
            TestContext context, Building house, net.minecraft.block.Block target) {
        int count = 0;

        for (int x = house.min().x(); x <= house.max().x(); x++) {
            for (int y = house.min().y(); y <= house.max().y(); y++) {
                for (int z = house.min().z(); z <= house.max().z(); z++) {
                    if (context.getWorld().getBlockState(new BlockPos(x, y, z))
                            .isOf(target)) {
                        count++;
                    }
                }
            }
        }

        return count;
    }

    private static int countBlocks(ServerWorld world, BlockPos center, int radius, net.minecraft.block.Block target) {
        int count = 0;
        for (int x = center.getX() - radius; x <= center.getX() + radius; x++) {
            for (int y = center.getY(); y <= center.getY() + 4; y++) {
                for (int z = center.getZ() - radius; z <= center.getZ() + radius; z++) {
                    if (world.getBlockState(new BlockPos(x, y, z)).isOf(target)) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    private static void assertStorageInsideHouse(
            TestContext context, Building house, UUID workerId) {
        ColonyPos storage = VillageColonyMod.STORAGES.of(workerId)
                .orElseThrow(() -> new AssertionError("bau ausente"))
                .chestPosition();

        context.assertTrue(
                house.contains(storage),
                "o bau do aldeao " + workerId + " ficou fora da BigHouseMOD");
    }
}
