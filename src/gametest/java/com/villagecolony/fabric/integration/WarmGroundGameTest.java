package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.content.ModContent;
import com.villagecolony.gametest.Arena;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.BiomeKeys;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** O frio fica fora do curral, da plantação, do calor da tocha da colônia e de dentro das casas (Regras 671 e 672). */
public class WarmGroundGameTest implements FabricGameTest {

    private static final int FLOOR = 180;

    private static final int HALF = 4;

    /** O poço congela e a neve assenta no chão comum; dentro da plantação grande e do curral grande, não. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "warm_ground_shelter", tickLimit = 40)
    public void neitherIceNorSnowSettlesOnTheFarmAndThePen(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos open = new BlockPos(2_600_000, FLOOR, 2_000_000);
        BlockPos farm = open.add(200, 0, 0);
        BlockPos pen = open.add(400, 0, 0);
        List<Building> built = List.of(shelter(farm, "colony/large_farm"), shelter(pen, "colony/large_animal_pen"));

        try {
            for (BlockPos middle : List.of(open, farm, pen)) {
                coldGround(world, middle);
            }

            built.forEach(VillageColonyMod.BUILDINGS::register);
            WarmGround.clearAll();
            freeze(world, open);
            freeze(world, farm);
            freeze(world, pen);

            context.assertTrue(world.getBlockState(open).isOf(Blocks.ICE), "controle: o poço do campo devia congelar");
            context.assertTrue(world.getBlockState(open.add(2, 1, 0)).isOf(Blocks.SNOW), "controle: devia nevar no campo");

            for (BlockPos middle : List.of(farm, pen)) {
                context.assertTrue(world.getBlockState(middle).isOf(Blocks.WATER),
                        "Regra 671: a água protegida virou " + world.getBlockState(middle));
                context.assertTrue(world.isAir(middle.add(2, 1, 0)), "Regra 671: nevou no lugar protegido");
            }
        } finally {
            built.forEach(building -> VillageColonyMod.BUILDINGS.remove(building.id()));
            WarmGround.clearAll();
            clean(world, List.of(open, farm, pen));
        }

        context.complete();
    }

    /** A tocha da colônia aquece por igual até onde a luz dela chega; um passo além, o frio volta. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "warm_ground_torch", tickLimit = 40)
    public void theColonyTorchWarmsAllItLights(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos torch = new BlockPos(2_601_000, FLOOR + 1, 2_000_000);
        // Entre dois pontos do anel, onde a luz do bloco já é fraca, e fora do alcance.
        BlockPos lit = torch.add(19, -1, 9);
        BlockPos dark = torch.add(40, -1, 0);

        try {
            for (BlockPos middle : List.of(torch.down(), lit, dark)) {
                coldGround(world, middle);
            }

            world.setBlockState(torch.down(), Blocks.STONE.getDefaultState());
            world.setBlockState(torch, ModContent.COLONY_TORCH.getDefaultState());
            layer(world, lit);
            layer(world, dark);

            WarmGround.thawAround(world, torch);

            context.assertTrue(world.getBlockState(lit).isOf(Blocks.WATER) && world.isAir(lit.add(2, 1, 0)),
                    "Regra 671: o que já estava gelado perto da tocha não derreteu");
            context.assertTrue(world.getBlockState(dark).isOf(Blocks.ICE) && world.getBlockState(dark.add(2, 1, 0)).isOf(Blocks.SNOW),
                    "Regra 671: derreteu longe da tocha");

            freeze(world, lit);
            context.assertTrue(world.getBlockState(lit).isOf(Blocks.WATER) && world.isAir(lit.add(2, 1, 0)),
                    "Regra 671: o frio voltou para perto da tocha");
        } finally {
            world.setBlockState(torch, Blocks.AIR.getDefaultState());
            clean(world, List.of(torch.down(), lit, dark));
        }

        context.complete();
    }

    /** O gelo e a neve que já estavam na plantação saem; os de fora dela ficam. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "warm_ground_thaw", tickLimit = 40)
    public void theFrozenFarmThaws(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos farm = new BlockPos(2_602_000, FLOOR, 2_000_000);
        BlockPos open = farm.add(200, 0, 0);
        Building building = shelter(farm, "colony/large_farm");

        try {
            coldGround(world, farm);
            coldGround(world, open);
            layer(world, farm);
            layer(world, open);

            WarmGround.thaw(world, building);

            context.assertTrue(world.getBlockState(farm).isOf(Blocks.WATER) && world.isAir(farm.add(2, 1, 0)),
                    "Regra 671: a plantação continuou gelada");
            context.assertTrue(world.getBlockState(open).isOf(Blocks.ICE) && world.getBlockState(open.add(2, 1, 0)).isOf(Blocks.SNOW),
                    "Regra 671: derreteu fora da plantação");
        } finally {
            clean(world, List.of(farm, open));
        }

        context.complete();
    }

    /** A casa que já estava pronta passa pela mesma limpeza, com a neve do molde lida da planta dela. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "warm_ground_indoors", tickLimit = 20)
    public void theStandingHouseKeepsOnlyTheSnowOfItsPlan(TestContext context) {
        ServerWorld world = context.getWorld();
        ColonyPos origin = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(0, 40, 0)));
        ResourceId id = ResourceId.vanilla("village/snowy/houses/snowy_armorer_house_1");
        Blueprint plan = StructureBlueprintReader.read(world, id).orElseThrow();
        Building house = new Building(UUID.randomUUID(), UUID.randomUUID(), id, origin, new ColonyPos(
                origin.x() + plan.size().x() - 1, origin.y() + plan.size().y() - 1, origin.z() + plan.size().z() - 1));
        long expected = plan.blocks().stream().filter(block -> block.block().path().equals("snow")).count();
        Set<BlockPos> snow = WarmGround.snowOfThePlan(world, house);

        context.assertTrue(expected > 0 && snow.size() == expected,
                "Regra 672: a planta tem " + expected + " camadas de neve e foram lidas " + snow.size());
        context.complete();
    }

    /** Um terreno de 9 por 9 no bioma nevado, com um poço de um bloco no meio. */
    private static void coldGround(ServerWorld world, BlockPos middle) {
        Arena.biomeAround(world, middle, BiomeKeys.SNOWY_PLAINS);

        for (BlockPos at : BlockPos.iterate(middle.add(-HALF, 0, -HALF), middle.add(HALF, 0, HALF))) {
            world.setBlockState(at.down(), Blocks.STONE.getDefaultState(), Block.NOTIFY_LISTENERS);
            world.setBlockState(at, Blocks.DIRT.getDefaultState(), Block.NOTIFY_LISTENERS);
        }

        world.setBlockState(middle, Blocks.WATER.getDefaultState(), Block.NOTIFY_LISTENERS);
    }

    /** O tique de frio do jogo no poço e no chão, nevando. */
    private static void freeze(ServerWorld world, BlockPos middle) {
        float before = world.getRainGradient(1.0F);

        world.setRainGradient(1.0F);

        try {
            world.tickIceAndSnow(middle);
            world.tickIceAndSnow(middle.add(2, 0, 0));
        } finally {
            world.setRainGradient(before);
        }
    }

    private static void layer(ServerWorld world, BlockPos middle) {
        world.setBlockState(middle, Blocks.ICE.getDefaultState(), Block.NOTIFY_LISTENERS);
        world.setBlockState(middle.add(2, 1, 0), Blocks.SNOW.getDefaultState(), Block.NOTIFY_LISTENERS);
    }

    private static Building shelter(BlockPos middle, String path) {
        return new Building(UUID.randomUUID(), UUID.randomUUID(), new ResourceId("villagecolony", path),
                MinecraftTypeAdapter.toColonyPos(middle.add(-HALF, 0, -HALF)),
                MinecraftTypeAdapter.toColonyPos(middle.add(HALF, 4, HALF)));
    }

    private static void clean(ServerWorld world, List<BlockPos> middles) {
        for (BlockPos middle : middles) {
            for (BlockPos at : BlockPos.iterate(middle.add(-HALF, -1, -HALF), middle.add(HALF, 2, HALF))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
        }
    }
}
