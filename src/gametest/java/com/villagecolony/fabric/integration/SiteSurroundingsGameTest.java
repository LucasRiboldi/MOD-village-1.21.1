package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.List;
import java.util.UUID;

/**
 * Regra 297: o chão em volta da obra nova é suavizado como o da vila gerada, numa janela de
 * {@link SiteSmoothing#WINDOW} blocos — o morro colado no lote vira encosta de degraus de 1, sem parede, e o caminho
 * calçado fica.
 */
public class SiteSurroundingsGameTest implements FabricGameTest {

    /** Até onde o teste confere: a borda da janela fica no chão natural e pode guardar o degrau dele. */
    private static final int CHECKED = SiteSmoothing.WINDOW - 2;

    /** Metade da arena, em volta da obra de 2 × 2. */
    private static final int HALF = SiteSmoothing.WINDOW + 2;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "site_surroundings", tickLimit = 20)
    public void theHillBesideTheBuildBecomesASlopeWithoutAWall(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(BlockPos.ORIGIN).add(4_400_000, 60, 4_400_000);
        int roadY = origin.getY();
        BlockPos path = origin.add(2, 0, 0);

        try {
            // Chão na altura da rua a oeste; a partir de 2 blocos a leste da obra, um morro de 4 (o curral da 0.4.88).
            for (int dx = -HALF; dx <= HALF + 1; dx++) {
                for (int dz = -HALF; dz <= HALF + 1; dz++) {
                    column(world, origin.add(dx, 0, dz), dx >= 3 ? roadY + 4 : roadY);
                }
            }

            world.setBlockState(path.withY(roadY), Blocks.DIRT_PATH.getDefaultState());

            Blueprint house = Blueprint.of(ResourceId.vanilla("surroundings_house"), List.of(
                    new BlueprintBlock(new ColonyPos(0, 0, 0), ResourceId.vanilla("cobblestone")),
                    new BlueprintBlock(new ColonyPos(1, 0, 1), ResourceId.vanilla("cobblestone")))).withStreetLayer(0);
            ConstructionProject project = ConstructionProject.plan(UUID.randomUUID(), house,
                    new ColonyPos(origin.getX(), origin.getY(), origin.getZ()));

            BlockPos cut = origin.add(3, 4, 0);
            EditLedger.player(world, cut, Blocks.AIR.getDefaultState(), Blocks.GRASS_BLOCK.getDefaultState());
            SiteSurroundings.level(world, project);
            var redo = EditLedger.player(world, cut, world.getBlockState(cut), Blocks.GRASS_BLOCK.getDefaultState());
            context.assertTrue(redo.stream().anyMatch(event -> event.startsWith("VC_PLAYER_INSIST")
                            && event.contains("system=entorno_obra ")),
                    "Regra 351: o corte ao lado da obra perdeu o sistema: " + redo);

            context.assertTrue(world.getBlockState(path.withY(roadY)).isOf(Blocks.DIRT_PATH),
                    "o caminho calçado não pode ser cortado");
            context.assertTrue(topOf(world, origin.add(3, 0, 0), roadY) <= roadY + 2,
                    "o morro a 2 blocos da obra devia descer a no máximo rua+2, ficou "
                            + (topOf(world, origin.add(3, 0, 0), roadY) - roadY));

            for (int dx = -CHECKED; dx <= CHECKED; dx++) {
                for (int dz = -CHECKED; dz <= CHECKED; dz++) {
                    int here = topOf(world, origin.add(dx, 0, dz), roadY);
                    int east = topOf(world, origin.add(dx + 1, 0, dz), roadY);
                    int south = topOf(world, origin.add(dx, 0, dz + 1), roadY);

                    context.assertTrue(Math.abs(here - east) <= 1 && Math.abs(here - south) <= 1,
                            "parede em volta da obra em " + dx + "," + dz + ": " + (here - roadY) + " ao lado de "
                                    + (east - roadY) + " e " + (south - roadY));
                }
            }
        } finally {
            for (BlockPos at : BlockPos.iterate(origin.add(-HALF, -9, -HALF), origin.add(HALF + 1, 9, HALF + 1))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), net.minecraft.block.Block.NOTIFY_LISTENERS);
            }
        }

        context.complete();
    }

    /** Regra 556 (jogo da 0.4.273: crateras de até 8 de fundo): a ravina perto da obra não faz o preparo cavar o chão em volta. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "site_surroundings", tickLimit = 20)
    public void theRavineBesideTheBuildDoesNotDigTheGroundDown(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(BlockPos.ORIGIN).add(4_700_000, 60, 4_700_000);
        int roadY = origin.getY();

        try {
            for (int dx = -HALF; dx <= HALF + 1; dx++) {
                for (int dz = -HALF; dz <= HALF + 1; dz++) {
                    column(world, origin.add(dx, 0, dz), dx >= 6 && dx <= 8 ? roadY - 8 : roadY);
                }
            }

            Blueprint house = Blueprint.of(ResourceId.vanilla("surroundings_house"), List.of(
                    new BlueprintBlock(new ColonyPos(0, 0, 0), ResourceId.vanilla("cobblestone")),
                    new BlueprintBlock(new ColonyPos(1, 0, 1), ResourceId.vanilla("cobblestone")))).withStreetLayer(0);

            SiteSurroundings.level(world, ConstructionProject.plan(UUID.randomUUID(), house,
                    new ColonyPos(origin.getX(), origin.getY(), origin.getZ())));

            for (int dx = -CHECKED; dx <= CHECKED; dx++) {
                for (int dz = -CHECKED; dz <= CHECKED; dz++) {
                    if ((dx >= 6 && dx <= 8) || (dx >= 0 && dx <= 1 && dz >= 0 && dz <= 1)) {
                        continue;
                    }

                    int top = topOf(world, origin.add(dx, 0, dz), roadY);

                    context.assertTrue(top >= roadY, "Regra 556: o preparo da obra cavou " + (roadY - top) + " blocos em "
                            + dx + "," + dz + " por causa da ravina");
                }
            }
        } finally {
            for (BlockPos at : BlockPos.iterate(origin.add(-HALF, -12, -HALF), origin.add(HALF + 1, 9, HALF + 1))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), net.minecraft.block.Block.NOTIFY_LISTENERS);
            }
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "site_surroundings", tickLimit = 20)
    public void theBuildDoesNotFillTheMineMouth(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(BlockPos.ORIGIN).add(4_500_000, 60, 4_500_000);
        BlockPos mouth = origin.add(2, -1, 0);
        UUID colonyId = UUID.randomUUID();

        try {
            for (int dx = -HALF; dx <= HALF + 1; dx++) {
                for (int dz = -HALF; dz <= HALF + 11; dz++) {
                    int ground = dx >= 2 ? origin.getY() - 4 : origin.getY();
                    column(world, origin.add(dx, 0, dz), ground);
                }
            }

            VillageColonyMod.MINES.open(colonyId, MineShaft.from(MinecraftTypeAdapter.toColonyPos(mouth), Side.EAST));
            MineMouths.remember(colonyId, mouth, Direction.EAST);
            Blueprint plan = Blueprint.of(ResourceId.vanilla("surroundings_near_mine"), List.of(
                    new BlueprintBlock(new ColonyPos(0, 0, 0), ResourceId.vanilla("cobblestone")),
                    new BlueprintBlock(new ColonyPos(1, 0, 11), ResourceId.vanilla("cobblestone")))).withStreetLayer(0);
            SiteSurroundings.level(world, ConstructionProject.plan(colonyId, plan,
                    MinecraftTypeAdapter.toColonyPos(origin)));

            context.assertTrue(world.getBlockState(mouth).isAir() && world.getBlockState(mouth.up()).isAir(),
                    "O aterro da obra tapou a boca da mina");
            context.assertTrue(topOf(world, origin.add(2, 0, 10), origin.getY()) > origin.getY() - 4,
                    "A obra ainda precisa suavizar o terreno fora da passagem da mina");
        } finally {
            MineMouths.forget(colonyId);
            VillageColonyMod.MINES.removeOfColony(colonyId);
            for (BlockPos at : BlockPos.iterate(origin.add(-HALF, -9, -HALF), origin.add(HALF + 1, 9, HALF + 11))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), net.minecraft.block.Block.NOTIFY_LISTENERS);
            }
        }

        context.complete();
    }

    /** Regra 297: ao abrir a obra, o aterro respeita todo o corpo de quem está na depressão. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "site_surroundings_desert", tickLimit = 100)
    public void theFillKeepsTheVillagerClearAcrossTwoColumns(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(BlockPos.ORIGIN).add(4_600_000, 60, 4_600_000);
        chunks(world, origin, true);
        BlockPos feet = origin.add(0, -2, -1);
        // O pedaço só rastreia o aldeão com os vizinhos a até 2 pedaços prontos. Carregados agora, e não em segundo plano:
        // a bateria gasta os tiques de espera antes de o carregamento acabar.
        for (int x = ((origin.getX() - HALF) >> 4) - 2; x <= ((origin.getX() + HALF + 1) >> 4) + 2; x++) {
            for (int z = ((origin.getZ() - HALF) >> 4) - 2; z <= ((origin.getZ() + HALF + 1) >> 4) + 2; z++) {
                world.getChunk(x, z);
            }
        }
        VillagerEntity villager = EntityType.VILLAGER.create(world);
        villager.setAiDisabled(true);
        villager.setNoGravity(true);
        villager.refreshPositionAndAngles(feet.getX() + 0.9, feet.getY(), feet.getZ() + 0.5, 0, 0);
        if (!world.spawnEntity(villager)) {
            chunks(world, origin, false);
            context.throwGameTestException("O aldeão precisa nascer antes da obra");
        }
        checkOccupiedFill(context, origin, villager, 80);
    }

    private static void checkOccupiedFill(TestContext context, BlockPos origin, VillagerEntity villager, int remaining) {
        ServerWorld world = context.getWorld();
        BlockPos feet = origin.add(0, -2, -1);
        // O servidor pode carregar o chunk remoto antes de começar a rastrear o aldeão.
        if (world.getEntity(villager.getUuid()) != villager && remaining > 0) {
            context.waitAndRun(1, () -> checkOccupiedFill(context, origin, villager, remaining - 1));
            return;
        }

        try {
            desert(world, origin);
            for (int dx = -HALF; dx <= HALF + 1; dx++) {
                for (int dz = -HALF; dz <= HALF + 1; dz++) {
                    boolean pit = dz == -1 && dx >= -1 && dx <= 1;
                    column(world, origin.add(dx, 0, dz), origin.getY() - (pit ? 3 : 0));
                }
            }

            context.assertTrue(world.getEntitiesByClass(VillagerEntity.class, villager.getBoundingBox(),
                    entity -> entity == villager).contains(villager), "O servidor precisa localizar o aldeão antes da obra: "
                    + "tiques restantes " + remaining + ", por UUID " + world.getEntity(villager.getUuid())
                    + ", saída " + villager.getRemovalReason() + ", pedaço tica " + world.shouldTickEntity(feet)
                    + ", pés " + feet.toShortString() + ", caixa " + villager.getBoundingBox());
            Blueprint house = Blueprint.of(ResourceId.vanilla("surroundings_house"), List.of(
                    new BlueprintBlock(new ColonyPos(0, 0, 0), ResourceId.vanilla("cobblestone")),
                    new BlueprintBlock(new ColonyPos(1, 0, 1), ResourceId.vanilla("cobblestone")))).withStreetLayer(0);
            ConstructionProject project = ConstructionProject.plan(UUID.randomUUID(), house,
                    MinecraftTypeAdapter.toColonyPos(origin));

            SiteSurroundings.level(world, project);

            context.assertTrue(world.getBlockState(feet.west()).isOf(Blocks.SAND),
                    "A coluna livre ao lado do aldeão precisa receber areia");
            for (BlockPos at : List.of(feet, feet.east())) {
                context.assertTrue(world.getBlockState(at).isAir() && world.getBlockState(at.up()).isAir()
                                && world.getBlockState(at.up(2)).isAir(),
                        "O aterro cobriu o aldeão em " + at.toShortString() + ": " + world.getBlockState(at));
            }

            villager.discard();
            SiteSurroundings.level(world, project);
            context.assertTrue(world.getBlockState(feet).isOf(Blocks.SAND)
                            && world.getBlockState(feet.east()).isOf(Blocks.SAND),
                    "Uma nova passagem deve aterrar as duas colunas depois que o aldeão sair");
        } finally {
            villager.discard();
            for (BlockPos at : BlockPos.iterate(origin.add(-HALF, -9, -HALF), origin.add(HALF + 1, 9, HALF + 1))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), net.minecraft.block.Block.NOTIFY_LISTENERS);
            }
            chunks(world, origin, false);
        }

        context.complete();
    }

    private static void desert(ServerWorld world, BlockPos origin) {
        int roadY = origin.getY();
        world.getServer().getCommandManager().executeWithPrefix(world.getServer().getCommandSource().withSilent(),
                "fillbiome " + (origin.getX() - HALF) + " " + (roadY - 9) + " " + (origin.getZ() - HALF) + " "
                        + (origin.getX() + HALF + 1) + " " + (roadY + 9) + " " + (origin.getZ() + HALF + 1)
                        + " minecraft:desert");
    }

    /** Regra 447: no deserto, o buraco ao lado da obra aterrado não ganha grama no topo novo, mesmo com grama no fundo. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "site_surroundings_desert", tickLimit = 20)
    public void theDesertFillGetsNoGrass(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(BlockPos.ORIGIN).add(4_500_000, 60, 4_500_000);
        int roadY = origin.getY();
        BlockPos pit = origin.add(3, 0, 0);

        chunks(world, origin, true);

        try {
            desert(world, origin);

            for (int dx = -HALF; dx <= HALF + 1; dx++) {
                for (int dz = -HALF; dz <= HALF + 1; dz++) {
                    column(world, origin.add(dx, 0, dz), roadY);
                }
            }

            // Um buraco de 2 com grama no fundo, colado na obra.
            for (BlockPos at : BlockPos.iterate(pit.add(0, 0, -1), pit.add(1, 0, 1))) {
                column(world, at, roadY - 2);
            }

            Blueprint house = Blueprint.of(ResourceId.vanilla("surroundings_house"), List.of(
                    new BlueprintBlock(new ColonyPos(0, 0, 0), ResourceId.vanilla("cobblestone")),
                    new BlueprintBlock(new ColonyPos(1, 0, 1), ResourceId.vanilla("cobblestone")))).withStreetLayer(0);
            ConstructionProject project = ConstructionProject.plan(UUID.randomUUID(), house,
                    new ColonyPos(origin.getX(), origin.getY(), origin.getZ()));

            SiteSurroundings.level(world, project);

            int top = topOf(world, pit, roadY);

            context.assertTrue(top > roadY - 2, "o buraco ao lado da obra não foi aterrado: o teste não mede nada");
            context.assertFalse(world.getBlockState(pit.withY(top)).isOf(Blocks.GRASS_BLOCK),
                    "Regra 447: o aterro do deserto ganhou grama no topo, em " + pit.withY(top).toShortString());
        } finally {
            for (BlockPos at : BlockPos.iterate(origin.add(-HALF, -9, -HALF), origin.add(HALF + 1, 9, HALF + 1))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), net.minecraft.block.Block.NOTIFY_LISTENERS);
            }

            chunks(world, origin, false);
        }

        context.complete();
    }

    private static void chunks(ServerWorld world, BlockPos origin, boolean forced) {
        for (int x = (origin.getX() - HALF) >> 4; x <= (origin.getX() + HALF + 1) >> 4; x++) {
            for (int z = (origin.getZ() - HALF) >> 4; z <= (origin.getZ() + HALF + 1) >> 4; z++) {
                world.setChunkForced(x, z, forced);
            }
        }
    }

    /** Uma coluna de pedra com grama em {@code top} e ar em cima. */
    private static void column(ServerWorld world, BlockPos at, int top) {
        world.getChunk(at);
        for (int y = at.getY() - 8; y <= at.getY() + 8; y++) {
            BlockPos here = new BlockPos(at.getX(), y, at.getZ());
            world.setBlockState(here, y < top ? Blocks.STONE.getDefaultState()
                    : y == top ? Blocks.GRASS_BLOCK.getDefaultState() : Blocks.AIR.getDefaultState(),
                    net.minecraft.block.Block.NOTIFY_LISTENERS);
        }
    }

    /** O topo da coluna: a obra de 2 × 2 em si fica na altura da rua. */
    private static int topOf(ServerWorld world, BlockPos at, int roadY) {
        for (int y = roadY + 8; y >= roadY - 8; y--) {
            if (!world.getBlockState(new BlockPos(at.getX(), y, at.getZ())).isAir()) {
                return y;
            }
        }

        return Integer.MIN_VALUE;
    }
}
