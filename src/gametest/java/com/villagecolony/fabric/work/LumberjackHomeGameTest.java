package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.TreeSpecies;
import com.villagecolony.fabric.integration.VillageBiomes;
import com.villagecolony.fabric.integration.VillageForest;
import com.villagecolony.fabric.integration.VillageTrees;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Regras 409 e 410 (ADR-067, autor 03-12: "a casa do lenhador deve nascer junto com a vila e as árvores em volta dela
 * também, e o lenhador nasce ali com a cama dele e baú"; "as 12 árvores podem ser dentro e fora, várias ao redor, longe
 * só o suficiente para suas copas não se tocarem e longe da casa para não se tocarem, o mínimo"). Longe das arenas,
 * numa plataforma no alto, para a casa e o bosque caberem.
 */
public class LumberjackHomeGameTest implements FabricGameTest {

    /** A altura do chão da plataforma. */
    private static final int FLOOR = 200;

    /** Metade do lado da plataforma. */
    private static final int HALF = 40;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumberjack_home", tickLimit = 40)
    public void theGroveCanopiesTouchNeitherEachOtherNorTheHouse(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos middle = new BlockPos(2_000_000, FLOOR, 2_000_000);
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(middle.up());
        Colony colony = fixture.colony();
        Building house = new Building(UUID.randomUUID(), colony.id(),
                new ResourceId("villagecolony", "colony/plains/majest_lumberjack"),
                new ColonyPos(middle.getX() - 3, FLOOR + 1, middle.getZ() - 3),
                new ColonyPos(middle.getX() + 3, FLOOR + 6, middle.getZ() + 3), true);

        try {
            platform(world, middle);
            int canopy = LumberjackGrove.canopyOf(TreeSpecies.BIRCH);
            List<BlockPos> trees = VillageForest.plantGrove(world, colony, List.of(TreeSpecies.BIRCH),
                    LumberjackGrove.places(house, canopy, 3), LumberjackGrove.TREES,
                    LumberjackGrove.spacingFor(canopy), canopy);

            context.assertTrue(trees.size() == 17,
                    "Regra 473: o bosque teve " + trees.size() + " árvores, e não 17");

            Map<BlockPos, BlockPos> owner = new HashMap<>();
            for (BlockPos leaf : BlockPos.iterate(middle.add(-HALF, 1, -HALF), middle.add(HALF, 16, HALF))) {
                if (world.getBlockState(leaf).isIn(BlockTags.LEAVES)) {
                    owner.put(leaf.toImmutable(), nearest(trees, leaf));
                }
            }

            for (Map.Entry<BlockPos, BlockPos> leaf : owner.entrySet()) {
                BlockPos at = leaf.getKey();
                context.assertTrue(!touchesHouse(house, at), "Regra 409: a folha em " + at + " encosta na casa");

                for (BlockPos side : List.of(at.east(), at.west(), at.north(), at.south(), at.up(), at.down())) {
                    BlockPos other = owner.get(side);
                    context.assertTrue(other == null || other.equals(leaf.getValue()),
                            "Regra 409: as copas de " + leaf.getValue() + " e " + other + " se tocam em " + at);
                }
            }
        } finally {
            clear(world, middle);
            fixture.cleanUp();
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumberjack_home", tickLimit = 40)
    public void theLumberjackHomeGoesOnTheEdgeBandWhenTheInsideHasNoLot(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos middle = new BlockPos(2_000_200, FLOOR, 2_000_000);
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(middle);
        Colony colony = fixture.colony();
        VillageBounds box = boxAround(middle);

        try {
            platform(world, middle);
            pave(world, middle, true);
            colony.restoreBounds(box);

            context.assertTrue(LumberjackHomeFoundation.ensure(world, colony),
                    "Regra 411: com a vila toda calçada, a fundação não pôs a casa do lenhador na faixa da borda");
            Building house = LumberjackGrove.homeOf(colony.id()).orElseThrow();
            context.assertTrue(withinBand(box, house), "Regra 411: a casa do lenhador passou de "
                    + EDGE_OUTSIDE + " blocos fora da borda: " + house.min() + " a " + house.max());
            context.assertTrue(house.min().x() < box.minX() || house.max().x() > box.maxX()
                            || house.min().z() < box.minZ() || house.max().z() > box.maxZ(),
                    "Regra 411: a casa do lenhador não saiu da borda: " + house.min() + " a " + house.max());

            boolean bed = false;
            boolean chest = false;
            for (BlockPos at : BlockPos.iterate(house.min().x(), house.min().y(), house.min().z(),
                    house.max().x(), house.max().y(), house.max().z())) {
                Block block = world.getBlockState(at).getBlock();
                bed |= block instanceof BedBlock;
                chest |= block instanceof ChestBlock;
            }
            context.assertTrue(bed && chest, "Regra 409: a casa sem cama (" + bed + ") ou sem baú (" + chest + ")");
            context.assertTrue(!LumberjackHomeFoundation.ensure(world, colony),
                    "Regra 409: a fundação pôs uma segunda casa do lenhador");
        } finally {
            VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
            clear(world, middle);
            fixture.cleanUp();
        }

        context.complete();
    }

    /**
     * Regra 519: a borda debaixo d'água não é lote. A areia do fundo é chão natural e a água é substituível, e a casa
     * nascia dentro do lago (jogo da 0.4.252 no deserto).
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumberjack_home", tickLimit = 40)
    public void theLumberjackHomeNeverStandsInWater(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos middle = new BlockPos(2_001_000, FLOOR, 2_000_000);
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(middle);
        Colony colony = fixture.colony();
        VillageBounds box = boxAround(middle);

        try {
            platform(world, middle);
            pave(world, middle, true);
            lake(world, middle);
            colony.restoreBounds(box);

            if (LumberjackHomeFoundation.ensure(world, colony)) {
                Building house = LumberjackGrove.homeOf(colony.id()).orElseThrow();

                for (BlockPos at : BlockPos.iterate(house.min().x(), house.min().y() - 1, house.min().z(),
                        house.max().x(), house.max().y(), house.max().z())) {
                    context.assertTrue(world.getFluidState(at).isEmpty(), "Regra 519: a casa do lenhador nasceu na água, "
                            + "com água em " + at.toShortString() + " (casa " + house.min() + " a " + house.max() + ")");
                }
            }
        } finally {
            VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
            clear(world, middle);
            fixture.cleanUp();
        }

        context.complete();
    }

    /**
     * Regra 542: a outra margem não é lote. A água fecha a vila inteira, e do lado de fora não se chega a pé (jogo da
     * 0.4.268 na taiga: a casa do lenhador e o curral nasceram em ilhas).
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumberjack_home", tickLimit = 40)
    public void theLumberjackHomeNeverStandsAcrossTheWater(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos middle = new BlockPos(2_001_408, FLOOR, 2_000_000);
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(middle);
        Colony colony = fixture.colony();

        try {
            platform(world, middle);
            pave(world, middle, true);
            for (int x = -BOX_HALF; x <= BOX_HALF; x++) {
                for (int z = -BOX_HALF; z <= BOX_HALF; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) > BOX_HALF / 2) {
                        world.setBlockState(middle.add(x, 0, z), Blocks.WATER.getDefaultState(), Block.NOTIFY_LISTENERS);
                    }
                }
            }
            colony.restoreBounds(boxAround(middle));

            context.assertTrue(!LumberjackHomeFoundation.ensure(world, colony),
                    "Regra 542: a casa do lenhador nasceu do outro lado da água, sem caminho até a vila");
        } finally {
            VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
            clear(world, middle);
            fixture.cleanUp();
        }

        context.complete();
    }

    /** O lado de fora da caixa vira lago raso: areia no fundo, água em cima, e vidro na beira para a água não cair. */
    private static void lake(ServerWorld world, BlockPos middle) {
        for (int x = -HALF; x <= HALF; x++) {
            for (int z = -HALF; z <= HALF; z++) {
                if (Math.abs(x) <= BOX_HALF && Math.abs(z) <= BOX_HALF) {
                    continue;
                }
                boolean rim = Math.abs(x) == HALF || Math.abs(z) == HALF;
                world.setBlockState(middle.add(x, -1, z), Blocks.SAND.getDefaultState(), Block.NOTIFY_LISTENERS);
                world.setBlockState(middle.add(x, 0, z), rim ? Blocks.GLASS.getDefaultState()
                        : Blocks.WATER.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumberjack_home", tickLimit = 40)
    public void withoutTheEdgeBandTheLumberjackHomeGoesInwardButNeverToTheCenter(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos middle = new BlockPos(2_000_600, FLOOR, 2_000_000);
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(middle);
        Colony colony = fixture.colony();
        VillageBounds box = boxAround(middle);

        try {
            platform(world, middle);
            pave(world, middle, false);
            colony.restoreBounds(box);

            context.assertTrue(LumberjackHomeFoundation.ensure(world, colony),
                    "Regra 411: sem lugar na faixa da borda, a fundação não pôs a casa do lenhador para dentro");
            Building house = LumberjackGrove.homeOf(colony.id()).orElseThrow();
            int halfX = box.sizeX() / 4;
            int halfZ = box.sizeZ() / 4;
            boolean center = house.min().x() <= box.centerX() + halfX && house.max().x() >= box.centerX() - halfX
                    && house.min().z() <= box.centerZ() + halfZ && house.max().z() >= box.centerZ() - halfZ;
            context.assertTrue(!center, "Regra 411: a casa do lenhador entrou no centro: " + house.min() + " a "
                    + house.max());
        } finally {
            VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
            clear(world, middle);
            fixture.cleanUp();
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumberjack_home", tickLimit = 40)
    public void theCoastalDesertGroveGrowsOnDrySand(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos middle = new BlockPos(2_000_800, FLOOR, 2_000_000);
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(middle);
        Colony colony = fixture.colony();
        String biomeBox = (middle.getX() - 4) + " " + (FLOOR - 4) + " " + (middle.getZ() - 4) + " "
                + (middle.getX() + 4) + " " + (FLOOR + 4) + " " + (middle.getZ() + 4);
        var server = world.getServer();
        var source = server.getCommandSource().withSilent();
        try {
            platform(world, middle);
            for (BlockPos at : BlockPos.iterate(middle.add(-HALF, 0, -HALF), middle.add(HALF, 0, HALF))) {
                Block block = at.getZ() < middle.getZ() - 23 ? Blocks.WATER : Blocks.SAND;
                world.setBlockState(at, block.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
            server.getCommandManager().executeWithPrefix(source, "fillbiome " + biomeBox + " minecraft:desert");
            colony.restoreBounds(boxAround(middle));

            context.assertTrue(LumberjackHomeFoundation.ensure(world, colony), "a margem seca cabe a casa e o bosque");
            int trees = 0;
            for (BlockPos at : BlockPos.iterate(middle.add(-HALF, 0, -HALF), middle.add(HALF, 0, HALF))) {
                if (world.getBlockState(at).isOf(Blocks.ROOTED_DIRT)
                        && world.getBlockState(at.up()).isIn(BlockTags.LOGS)) {
                    trees++;
                }
            }
            context.assertTrue(trees == LumberjackGrove.TREES, "bosque na areia: " + trees + " de 12 árvores");
            context.assertTrue(world.getBlockState(middle.north(30)).isOf(Blocks.WATER), "o bosque aterrou a margem");
        } finally {
            server.getCommandManager().executeWithPrefix(source, "fillbiome " + biomeBox + " minecraft:plains");
            clear(world, middle);
            fixture.cleanUp();
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumberjack_home", tickLimit = 40)
    public void anOldEmptyGroveRecoversWithoutMovingTheHouse(TestContext context) {
        assertGroveRecovery(context, false, (world, middle) -> { });
    }

    /** Regra 712: a terra enraizada que o bosque deixou na areia recebe árvore de novo depois do corte. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumberjack_home", tickLimit = 40)
    public void theGroveGrowsAgainWhereItsTreesWereCut(TestContext context) {
        assertGroveRecovery(context, false, (world, middle) -> BlockPos.iterate(middle.add(-HALF, 0, -HALF),
                middle.add(HALF, 0, HALF)).forEach(at ->
                world.setBlockState(at, Blocks.ROOTED_DIRT.getDefaultState(), Block.NOTIFY_LISTENERS)));
    }

    /** Regra 712: um degrau de 1 na volta do tronco não tira o lugar da árvore. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumberjack_home", tickLimit = 40)
    public void theGroveGrowsBesideAStepOfOne(TestContext context) {
        assertGroveRecovery(context, false, (world, middle) -> {
            Building house = homeAt(UUID.randomUUID(), middle);
            int canopy = LumberjackGrove.canopyOf(VillageBiomes.forestSpeciesAt(world,
                    MinecraftTypeAdapter.toColonyPos(middle.up())).orElseThrow());
            LumberjackHomeFoundation.grovePlaces(house, canopy).forEach(place -> world.setBlockState(
                    new BlockPos(place.getX() + canopy, FLOOR + 1, place.getZ()), Blocks.GRASS_BLOCK.getDefaultState(),
                    Block.NOTIFY_LISTENERS));
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumberjack_home", tickLimit = 40)
    public void aPartialGroveRecoversWithoutReplacingItsTree(TestContext context) {
        assertGroveRecovery(context, true, (world, middle) -> { });
    }

    private static Building homeAt(UUID colonyId, BlockPos middle) {
        return new Building(UUID.randomUUID(), colonyId,
                new ResourceId("villagecolony", "colony/plains/majest_lumberjack"),
                new ColonyPos(middle.getX() - 3, FLOOR + 1, middle.getZ() - 3),
                new ColonyPos(middle.getX() + 3, FLOOR + 6, middle.getZ() + 3), true);
    }

    private static void assertGroveRecovery(TestContext context, boolean partial,
                                            java.util.function.BiConsumer<ServerWorld, BlockPos> ground) {
        ServerWorld world = context.getWorld();
        BlockPos middle = new BlockPos(2_001_000, FLOOR, 2_000_000);
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(middle.up());
        Colony colony = fixture.colony();
        Building house = homeAt(colony.id(), middle);

        try {
            platform(world, middle);
            ground.accept(world, middle);
            world.setBlockState(middle.up(), Blocks.SANDSTONE.getDefaultState());
            VillageColonyMod.BUILDINGS.register(house);
            context.assertTrue(LumberjackGrove.treeFor(world, colony.id(), middle, log -> true).isEmpty(),
                    "o bosque antigo deve começar vazio");
            BlockPos existing = null;
            if (partial) {
                List<TreeSpecies> species = VillageBiomes.forestSpeciesAt(world, colony.center()).orElseThrow();
                int canopy = LumberjackGrove.canopyOf(species);
                existing = VillageForest.plantGrove(world, colony, species,
                        LumberjackHomeFoundation.grovePlaces(house, canopy), 1,
                        LumberjackGrove.spacingFor(canopy), canopy).getFirst();
                context.assertTrue(LumberjackGrove.treeFor(world, colony.id(), middle, log -> true).isPresent(),
                        "o cenário precisa de uma árvore madura no bosque parcial");
            }

            LumberjackHomeFoundation.recoverGrove(world, colony);
            LumberjackHomeFoundation.recoverGrove(world, colony);

            long trees = BlockPos.stream(middle.add(-HALF, 1, -HALF), middle.add(HALF, 1, HALF))
                    .map(world::getBlockState)
                    .filter(state -> state.isIn(BlockTags.LOGS) || (partial && state.isIn(BlockTags.SAPLINGS))).count();
            context.assertTrue(trees == LumberjackGrove.TREES,
                    "a recuperação ficou com " + trees + " de " + LumberjackGrove.TREES + " árvores");
            context.assertTrue(existing == null || world.getBlockState(existing).isIn(BlockTags.LOGS),
                    "a recuperação substituiu a árvore existente");
            context.assertTrue(world.getBlockState(middle.up()).isOf(Blocks.SANDSTONE),
                    "a recuperação alterou o bloco da casa");
            context.assertTrue(LumberjackGrove.homeOf(colony.id()).filter(house::equals).isPresent(),
                    "a recuperação mudou o registro da casa");
        } finally {
            clear(world, middle);
            fixture.cleanUp();
        }
        context.complete();
    }

    /** Até quantos blocos para fora da borda a casa pode ir (Regra 411). */
    private static final int EDGE_OUTSIDE = 10;

    /** Metade do lado da caixa da vila de teste. */
    private static final int BOX_HALF = 20;

    private static VillageBounds boxAround(BlockPos middle) {
        return new VillageBounds(middle.getX() - BOX_HALF, FLOOR - 5, middle.getZ() - BOX_HALF,
                middle.getX() + BOX_HALF, FLOOR + 20, middle.getZ() + BOX_HALF);
    }

    private static boolean withinBand(VillageBounds box, Building house) {
        return house.min().x() >= box.minX() - EDGE_OUTSIDE && house.min().z() >= box.minZ() - EDGE_OUTSIDE
                && house.max().x() <= box.maxX() + EDGE_OUTSIDE && house.max().z() <= box.maxZ() + EDGE_OUTSIDE;
    }

    /** Calça com tábuas (chão que não é natural) o lado de dentro da caixa, ou o de fora. */
    private static void pave(ServerWorld world, BlockPos middle, boolean inside) {
        BlockState planks = Blocks.OAK_PLANKS.getDefaultState();
        for (int x = -HALF; x <= HALF; x++) {
            for (int z = -HALF; z <= HALF; z++) {
                boolean in = Math.abs(x) <= BOX_HALF && Math.abs(z) <= BOX_HALF;
                if (in == inside) {
                    world.setBlockState(middle.add(x, 0, z), planks, Block.NOTIFY_LISTENERS);
                }
            }
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumberjack_home", tickLimit = 40)
    public void theLumberjackCutsHisGroveFirstAndSleepsBesideIt(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos middle = new BlockPos(2_000_400, FLOOR, 2_000_000);
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(middle.up());
        Colony colony = fixture.colony();
        BlockPos grove = middle.add(LumberjackGrove.REACH - 4, 1, 0);
        BlockPos nearHim = middle.add(-LumberjackGrove.REACH - 10, 1, 0);
        BlockPos here = middle.add(-LumberjackGrove.REACH - 8, 1, 0);
        Worker lumberjack = fixture.emptyHandedWorker(context, ProfessionType.LUMBERJACK, new BlockPos(1, 2, 1));

        try {
            platform(world, middle);
            for (BlockPos log : List.of(grove, nearHim)) {
                for (int dy = 0; dy < 4; dy++) {
                    world.setBlockState(log.up(dy), Blocks.OAK_LOG.getDefaultState());
                }
                VillageTrees.rememberTree(colony.id(), log);
            }

            context.assertTrue(LumberjackGrove.treeFor(world, colony.id(), here, log -> true).isEmpty(),
                    "sem casa do lenhador, o bosque dele já mandou");

            VillageColonyMod.BUILDINGS.register(new Building(UUID.randomUUID(), colony.id(),
                    new ResourceId("villagecolony", "colony/plains/majest_lumberjack"),
                    new ColonyPos(middle.getX() - 3, FLOOR + 1, middle.getZ() - 3),
                    new ColonyPos(middle.getX() + 3, FLOOR + 6, middle.getZ() + 3), true));

            Optional<BlockPos> tree = LumberjackGrove.treeFor(world, colony.id(), here, log -> true);
            context.assertTrue(tree.filter(grove::equals).isPresent(),
                    "Regra 410: o lenhador não foi ao bosque da casa, e sim a " + tree);
            context.assertTrue(BedChoice.workFor(lumberjack, colony)
                            .filter(work -> work.x() == middle.getX() && work.z() == middle.getZ()).isPresent(),
                    "Regra 409: a casa do lenhador não conta como o trabalho dele na troca de cama");
        } finally {
            VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
            clear(world, middle);
            fixture.cleanUp();
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumberjack_nearby_grove", tickLimit = 40)
    public void theHomeGroveLooksNearbyBeforeWalkingToAnOldTree(TestContext context) {
        var world = context.getWorld();
        var middle = context.getAbsolutePos(new BlockPos(4, FLOOR - 64, 1));
        var here = middle.west(8).up();
        var nearby = here.west(3);
        var known = middle.east(10).up();
        var fixture = ColonyFixture.colonyAtWorld(middle.up());
        UUID colony = fixture.colony().id();
        try {
            for (var base : List.of(nearby, known)) {
                world.setBlockState(base.down(), Blocks.GRASS_BLOCK.getDefaultState());
                for (int y = 0; y < 4; y++) world.setBlockState(base.up(y), Blocks.OAK_LOG.getDefaultState());
                world.setBlockState(base.up(4), Blocks.OAK_LEAVES.getDefaultState());
            }
            VillageTrees.rememberTree(colony, known);
            VillageColonyMod.BUILDINGS.register(new Building(UUID.randomUUID(), colony,
                    new ResourceId("villagecolony", "colony/plains/majest_lumberjack"),
                    MinecraftTypeAdapter.toColonyPos(middle.add(-3, 1, -3)),
                    MinecraftTypeAdapter.toColonyPos(middle.add(3, 6, 3)), true));

            context.assertTrue(LumberjackGrove.treeFor(world, colony, here, log -> true)
                            .filter(nearby::equals).isPresent(),
                    "uma árvore madura próxima do bosque deve passar na frente da conhecida mais longe");
        } finally {
            VillageColonyMod.BUILDINGS.removeOfColony(colony);
            for (var base : List.of(nearby, known)) {
                for (int y = -1; y <= 4; y++) world.setBlockState(base.up(y), Blocks.AIR.getDefaultState());
            }
            fixture.cleanUp();
        }
        context.complete();
    }

    /**
     * Regras 472 e 473: a casa nasce primeiro, mesmo sem lugar para o bosque, e o lenhador começa dentro dela. O lado de
     * dentro da caixa é tábua; o de fora é grama sob um teto de vidro alto, que cabe a casa e não cabe copa de árvore.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumberjack_home", tickLimit = 40)
    public void theLumberjackHomeStandsFirstAndHeStartsInIt(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos middle = new BlockPos(2_001_200, FLOOR, 2_000_000);
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(middle);
        Colony colony = fixture.colony();
        VillageBounds box = boxAround(middle);
        Worker lumberjack = fixture.emptyHandedWorker(context, ProfessionType.LUMBERJACK, new BlockPos(1, 2, 1));
        VillagerEntity villager = (VillagerEntity) world.getEntity(lumberjack.villagerId());

        try {
            platform(world, middle);
            pave(world, middle, true);
            for (int x = -HALF; x <= HALF; x++) {
                for (int z = -HALF; z <= HALF; z++) {
                    if (Math.abs(x) > BOX_HALF || Math.abs(z) > BOX_HALF) {
                        world.setBlockState(middle.add(x, 12, z), Blocks.GLASS.getDefaultState(), Block.NOTIFY_LISTENERS);
                    }
                }
            }
            colony.restoreBounds(box);

            context.assertTrue(LumberjackHomeFoundation.ensure(world, colony),
                    "Regra 473: sem lugar para o bosque, a casa do lenhador não nasceu; a casa vem antes do bosque");
            Building house = LumberjackGrove.homeOf(colony.id()).orElseThrow();
            BlockPos at = villager.getBlockPos();
            context.assertTrue(at.getX() >= house.min().x() && at.getX() <= house.max().x()
                            && at.getZ() >= house.min().z() && at.getZ() <= house.max().z(),
                    "Regra 472: o lenhador começou em " + at.toShortString() + ", fora da casa " + house.min() + " a "
                            + house.max());
        } finally {
            VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
            clear(world, middle);
            fixture.cleanUp();
        }

        context.complete();
    }

    /** Regra 474: a muda de cada sete dias cabe adulta sem tocar a casa nem as árvores do bosque. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumberjack_home", tickLimit = 40)
    public void theWeeklySaplingKeepsClearOfTheHouseAndTheTrees(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos middle = new BlockPos(2_001_400, FLOOR, 2_000_000);
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(middle.up());
        Colony colony = fixture.colony();
        Building house = new Building(UUID.randomUUID(), colony.id(),
                new ResourceId("villagecolony", "colony/plains/majest_lumberjack"),
                new ColonyPos(middle.getX() - 3, FLOOR + 1, middle.getZ() - 3),
                new ColonyPos(middle.getX() + 3, FLOOR + 6, middle.getZ() + 3), true);

        try {
            context.assertTrue(LumberjackGroveSapling.isPlantingDay(7) && LumberjackGroveSapling.isPlantingDay(14)
                            && !LumberjackGroveSapling.isPlantingDay(0) && !LumberjackGroveSapling.isPlantingDay(6),
                    "Regra 474: o plantio é a cada sete dias");
            platform(world, middle);
            VillageColonyMod.BUILDINGS.register(house);
            List<TreeSpecies> species = VillageBiomes.forestSpeciesAt(world, colony.center()).orElseThrow();
            int canopy = LumberjackGrove.canopyOf(species);
            int spacing = LumberjackGrove.spacingFor(canopy);
            List<BlockPos> trees = VillageForest.plantGrove(world, colony, species,
                    LumberjackGrove.places(house, canopy, 3), 6, spacing, canopy);

            Optional<BlockPos> sapling = LumberjackGroveSapling.plantOne(world, colony, house, Random.create(7));

            context.assertTrue(sapling.isPresent(), "Regra 474: com lugar no bosque, o lenhador não plantou a muda");
            BlockPos at = sapling.get();
            context.assertTrue(world.getBlockState(at).isIn(BlockTags.SAPLINGS), "Regra 474: não há muda em " + at);
            for (BlockPos trunk : trees) {
                int apart = Math.max(Math.abs(trunk.getX() - at.getX()), Math.abs(trunk.getZ() - at.getZ()));
                context.assertTrue(apart >= spacing, "Regra 474: a muda em " + at.toShortString() + " fica a " + apart
                        + " do tronco " + trunk.toShortString() + "; as copas se tocariam");
            }
            int gap = Math.max(Math.max(house.min().x() - at.getX(), at.getX() - house.max().x()),
                    Math.max(house.min().z() - at.getZ(), at.getZ() - house.max().z()));
            context.assertTrue(gap > canopy + 1, "Regra 474: a copa da muda em " + at.toShortString()
                    + " alcançaria a casa (" + gap + " blocos)");
        } finally {
            VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
            clear(world, middle);
            fixture.cleanUp();
        }

        context.complete();
    }

    private static BlockPos nearest(List<BlockPos> trunks, BlockPos at) {
        BlockPos best = trunks.getFirst();
        for (BlockPos trunk : trunks) {
            if (flat(trunk, at) < flat(best, at)) {
                best = trunk;
            }
        }
        return best;
    }

    private static long flat(BlockPos a, BlockPos b) {
        long dx = (long) a.getX() - b.getX();
        long dz = (long) a.getZ() - b.getZ();
        return dx * dx + dz * dz;
    }

    /** A folha a até um bloco da caixa da casa, de qualquer lado. */
    private static boolean touchesHouse(Building house, BlockPos at) {
        return at.getX() >= house.min().x() - 1 && at.getX() <= house.max().x() + 1
                && at.getZ() >= house.min().z() - 1 && at.getZ() <= house.max().z() + 1
                && at.getY() <= house.max().y() + 1;
    }

    /** Uma plataforma de grama sobre terra, com ar em cima. */
    private static void platform(ServerWorld world, BlockPos middle) {
        BlockState grass = Blocks.GRASS_BLOCK.getDefaultState();
        BlockState dirt = Blocks.DIRT.getDefaultState();
        for (int x = -HALF; x <= HALF; x++) {
            for (int z = -HALF; z <= HALF; z++) {
                world.setBlockState(middle.add(x, -1, z), dirt, Block.NOTIFY_LISTENERS);
                world.setBlockState(middle.add(x, 0, z), grass, Block.NOTIFY_LISTENERS);
            }
        }
    }

    private static void clear(ServerWorld world, BlockPos middle) {
        BlockState air = Blocks.AIR.getDefaultState();
        for (BlockPos at : BlockPos.iterate(middle.add(-HALF, -1, -HALF), middle.add(HALF, 24, HALF))) {
            if (!world.getBlockState(at).isAir()) {
                world.setBlockState(at, air, Block.NOTIFY_LISTENERS);
            }
        }
    }
}
