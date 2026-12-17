package com.villagecolony.fabric.integration;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.service.VillageDetector;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.world.GeneratedVillages;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BedPart;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.poi.PointOfInterest;
import net.minecraft.world.poi.PointOfInterestStorage;
import net.minecraft.world.poi.PointOfInterestTypes;

import java.util.List;

/**
 * Cada estrutura do mod sai na versão do bioma da vila — Regra 262: um arquivo serve todos os biomas, e a madeira e a
 * pedra dele trocam pelas da vila ao erguer. O que já está de pé, de outra madeira, continua reconhecido.
 */
public class BiomeBlueprintsGameTest implements FabricGameTest {

    private static final ResourceId LARGE_PEN = new ResourceId("villagecolony", "colony/large_animal_pen");

    private static final ResourceId PLAINS_STORAGE = new ResourceId("villagecolony", "colony/plains/storage_small");

    /** Regra 352: a planta local troca terracota na falta de argila e preserva peças assentadas. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "biome_blueprints", tickLimit = 40)
    public void aHouseWithoutClayAsksForStoneBricksAndKeepsStandingTerracotta(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 1, 1)).withY(200);
        ResourceId terracotta = ResourceId.vanilla("white_terracotta");
        ResourceId bricks = ResourceId.vanilla("stone_bricks");
        Blueprint house = StructureBlueprintReader.read(
                world, ResourceId.vanilla("village/plains/houses/plains_small_house_2")).orElseThrow();
        ColonyFixture dry = ColonyFixture.colonyAtWorld(origin);
        BlockPos wetOrigin = origin.up(25);
        ColonyFixture wet = ColonyFixture.colonyAtWorld(wetOrigin);
        BlockPos clay = wetOrigin.west(2);
        BlockPos standing = null;

        try {
            ColonyPos at = MinecraftTypeAdapter.toColonyPos(origin);
            Blueprint dryHouse = BlueprintPlacement.blueprintOf(world, dry.colony().id(), house.id(), at)
                    .orElseThrow();
            context.assertTrue(!dryHouse.materials().containsKey(terracotta)
                            && dryHouse.materials().getOrDefault(bricks, 0) >= house.materials().get(terracotta),
                    "sem argila, a obra ainda pede terracota branca: " + dryHouse.materials());

            Blueprint byRoad = house.doorSide().map(door -> house.rotated(door.turnsTo(
                    BlueprintPlacement.roadSideOf(world, dry.colony().id(), at, house)))).orElse(house);
            BlueprintBlock replaced = byRoad.blocks().stream()
                    .filter(block -> block.block().equals(terracotta)).findFirst().orElseThrow();
            standing = origin.add(replaced.offset().x(), replaced.offset().y(), replaced.offset().z());
            world.setBlockState(standing, Blocks.WHITE_TERRACOTTA.getDefaultState());
            Blueprint resumed = BlueprintPlacement.resumedBlueprintOf(world, dry.colony().id(), house.id(), at)
                    .orElseThrow();
            context.assertTrue(resumed.materials().getOrDefault(terracotta, 0) == 1
                            && BlueprintPlacement.standing(world, resumed, at) == 1,
                    "a retomada deveria reconhecer a terracota já assentada");

            world.setBlockState(clay, Blocks.CLAY.getDefaultState());
            Blueprint wetHouse = BlueprintPlacement.blueprintOf(world, wet.colony().id(), house.id(),
                    MinecraftTypeAdapter.toColonyPos(wetOrigin)).orElseThrow();
            context.assertTrue(wetHouse.materials().equals(house.materials()),
                    "argila exposta ao alcance deveria conservar a paleta original");
        } finally {
            if (standing != null) {
                world.removeBlock(standing, false);
            }
            world.removeBlock(clay, false);
            dry.cleanUp();
            wet.cleanUp();
        }

        context.complete();
    }

    /** O arco do deserto sai da madeira da vila do deserto, e não do pinheiro do arquivo; o arco antigo segue de pé. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "biome_blueprints", tickLimit = 40)
    public void theDesertArchIsOfTheVillageWoodAndStillStands(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos mouth = awayFromGeneratedVillages(world,
                context.getAbsolutePos(new BlockPos(1, 1, 1)).add(1_000_000, 0, 3_300_000));

        village(context, mouth, "minecraft:desert");

        context.waitAndRun(3, () -> {
            onlyOwnBeds(world, mouth);

            try {
                desertArch(context, world, mouth);
            } finally {
                clear(world, mouth);
            }

            context.complete();
        });
    }

    private static void desertArch(TestContext context, ServerWorld world, BlockPos mouth) {
        context.assertTrue(BiomeBlueprints.swapAt(world, MinecraftTypeAdapter.toColonyPos(mouth)).stone()
                .equals(com.villagecolony.core.construction.model.VillagePalette.SANDSTONE), "a vila não é de deserto");
        MineGate.raise(world, mouth, Direction.SOUTH);
        List<BlockPos> arch = MineGate.positions(mouth, Direction.SOUTH);

        context.assertTrue(arch.stream().noneMatch(at -> world.getBlockState(at).isOf(Blocks.STRIPPED_SPRUCE_LOG)),
                "o arco do deserto saiu de pinheiro");
        context.assertTrue(arch.stream().anyMatch(at -> world.getBlockState(at).isOf(Blocks.STRIPPED_OAK_LOG)),
                "o arco do deserto não tem a madeira da vila");
        context.assertTrue(MineGate.standingAtMouth(world, mouth, Direction.SOUTH).isPresent(),
                "o arco trocado não é reconhecido");

        // O arco de antes da regra, de pinheiro, continua sendo o arco desta boca.
        for (BlockPos at : arch) {
            BlockState state = world.getBlockState(at);

            if (state.isOf(Blocks.STRIPPED_OAK_LOG)) {
                world.setBlockState(at, Blocks.STRIPPED_SPRUCE_LOG.getStateWithProperties(state), Block.FORCE_STATE);
            }
        }

        context.assertTrue(MineGate.standingAtMouth(world, mouth, Direction.SOUTH).isPresent(),
                "o arco antigo de pinheiro deixou de ser reconhecido");
    }

    /** O curral grande da taiga pede cerca de pinheiro; o curral de carvalho já de pé conta como de pé. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "biome_blueprints", tickLimit = 40)
    public void theTaigaLargePenHasSpruceFencesAndTheOakOneStillStands(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos center = awayFromGeneratedVillages(world,
                context.getAbsolutePos(new BlockPos(1, 1, 1)).add(1_000_000, 0, 3_400_000));

        village(context, center, "minecraft:taiga");

        context.waitAndRun(3, () -> {
            onlyOwnBeds(world, center);

            ColonyFixture fixture = ColonyFixture.colonyAtWorld(center);
            Colony colony = fixture.colony();
            ColonyPos origin = MinecraftTypeAdapter.toColonyPos(center.add(4, 0, 4));

            try {
                Blueprint pen = BlueprintPlacement.blueprintOf(world, colony.id(), LARGE_PEN, origin).orElseThrow();
                List<String> blocks = pen.blocks().stream().map(block -> block.block().path()).toList();

                context.assertTrue(blocks.contains("spruce_fence") && blocks.contains("spruce_fence_gate"),
                        "o curral grande da taiga não tem cerca de pinheiro: " + pen.materials());
                context.assertTrue(blocks.stream().noneMatch(path -> path.startsWith("oak_")),
                        "o curral grande da taiga ainda pede carvalho: " + pen.materials());

                // O arquivo do estilo fica como está: o armazém da planície segue de carvalho na taiga.
                Blueprint storage = BiomeBlueprints.styledAt(world, colony.center(),
                        StructureBlueprintReader.read(world, PLAINS_STORAGE).orElseThrow());
                context.assertTrue(storage.blocks().stream().anyMatch(block -> block.block().path().equals("oak_planks")),
                        "o arquivo do estilo da planície foi trocado");

                // O curral erguido antes, de carvalho: cada cerca dele faz o papel da cerca de pinheiro da planta.
                int fences = 0;
                for (BlueprintBlock block : pen.blocks()) {
                    if (block.block().path().equals("spruce_fence")) {
                        world.setBlockState(MinecraftTypeAdapter.toBlockPos(new ColonyPos(origin.x() + block.offset().x(),
                                origin.y() + block.offset().y(), origin.z() + block.offset().z())),
                                Blocks.OAK_FENCE.getDefaultState(), Block.FORCE_STATE);
                        fences++;
                    }
                }

                int standing = BlueprintPlacement.standing(world, pen, origin);
                context.assertTrue(fences > 0 && standing >= fences,
                        "o curral de carvalho conta " + standing + " de " + fences + " cercas de pé");
            } finally {
                fixture.cleanUp();
                clear(world, center);
            }

            context.complete();
        });
    }

    /**
     * O mundo de teste gera vilas de planície, e a vila gerada no lugar dá o estilo antes das camas (VillageStyle): o
     * centro anda 2.000 blocos para o sul até sair de qualquer vila gerada.
     */
    private static BlockPos awayFromGeneratedVillages(ServerWorld world, BlockPos start) {
        for (int step = 0; step < 16; step++) {
            BlockPos at = start.add(0, 0, step * 2_000);
            world.getChunk(at);

            if (GeneratedVillages.structureAt(world, at.getX(), at.getZ()).isEmpty()) {
                return at;
            }
        }

        throw new AssertionError("16 lugares seguidos dentro de vila gerada a partir de " + start.toShortString());
    }

    /** Chão plano e três camas nele: é pelo bioma das camas que a vila sabe o estilo (VillageStyle). */
    private static void village(TestContext context, BlockPos center, String biome) {
        ServerWorld world = context.getWorld();

        // Presos na memória até o fim: no servidor de teste o chunk sem ticket sai e volta com o bioma gerado.
        forced(world, center, true);

        for (BlockPos at : BlockPos.iterate(center.add(-24, -2, -24), center.add(24, 10, 24))) {
            world.setBlockState(at, at.getY() < center.getY() ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState(),
                    Block.FORCE_STATE);
        }

        for (int dx : new int[] {-12, 0, 12}) {
            BlockPos foot = center.add(dx, 0, -14);

            world.setBlockState(foot, Blocks.RED_BED.getDefaultState().with(BedBlock.FACING, Direction.NORTH));
            world.setBlockState(foot.north(), Blocks.RED_BED.getDefaultState()
                    .with(BedBlock.FACING, Direction.NORTH).with(BedBlock.PART, BedPart.HEAD));
        }

        biome(world, center, biome);
    }

    /**
     * Só as camas do teste votam no estilo: o mundo de teste tem semente sorteada, e a vila gerada a até
     * {@link VillageDetector#SEARCH_RADIUS} blocos, fora do centro, votaria planície com mais camas que as três daqui.
     */
    private static void onlyOwnBeds(ServerWorld world, BlockPos center) {
        PointOfInterestStorage beds = world.getPointOfInterestStorage();

        beds.getInSquare(type -> type.matchesKey(PointOfInterestTypes.HOME), center, VillageDetector.SEARCH_RADIUS,
                        PointOfInterestStorage.OccupationStatus.ANY)
                .map(PointOfInterest::getPos)
                .filter(bed -> Math.abs(bed.getX() - center.getX()) > 24 || Math.abs(bed.getZ() - center.getZ()) > 24)
                .toList()
                .forEach(beds::remove);
    }

    private static void forced(ServerWorld world, BlockPos center, boolean forced) {
        for (int cx = (center.getX() - 24) >> 4; cx <= (center.getX() + 24) >> 4; cx++) {
            for (int cz = (center.getZ() - 24) >> 4; cz <= (center.getZ() + 24) >> 4; cz++) {
                world.setChunkForced(cx, cz, forced);
            }
        }
    }

    /** O bioma pedido em volta do centro. */
    private static void biome(ServerWorld world, BlockPos center, String biome) {
        // O jogo embaralha a borda do bioma em alguns blocos, conforme a semente: as camas ficam a 9 blocos dela ou mais.
        // Baixa porque o /fillbiome recusa mais de 32.768 blocos.
        BlockPos from = center.add(-24, -4, -24);
        BlockPos to = center.add(24, 4, 24);

        try {
            world.getServer().getCommandManager().getDispatcher().execute(
                    "fillbiome " + from.getX() + " " + from.getY() + " " + from.getZ() + " "
                            + to.getX() + " " + to.getY() + " " + to.getZ() + " " + biome,
                    world.getServer().getCommandSource().withSilent());
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException failed) {
            throw new AssertionError("fillbiome: " + failed.getMessage());
        }
    }

    private static void clear(ServerWorld world, BlockPos center) {
        for (BlockPos at : BlockPos.iterate(center.add(-24, -2, -24), center.add(24, 10, 24))) {
            world.setBlockState(at, Blocks.AIR.getDefaultState(), Block.FORCE_STATE | Block.SKIP_DROPS);
        }

        forced(world, center, false);
    }
}
