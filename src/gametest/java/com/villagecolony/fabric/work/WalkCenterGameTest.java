package com.villagecolony.fabric.work;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3i;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Regra 515: o centro a pé da vila é o chão livre mais perto do sino, nunca o telhado sobre ele. No poço da taiga
 * ({@code taiga_meeting_point_2}) o sino fica pendurado sob um telhado de toras, e a rua e o mapa de alcance nasciam lá
 * em cima, sem descida: o grafo ficou vazio e o alcance deu 0 de 18 lugares. Cada peça de centro das vilas Vanilla é
 * posta num gramado plano e as duas partidas têm de estar no chão, ligadas ao gramado.
 */
public class WalkCenterGameTest implements FabricGameTest {

    private static final List<String> CENTERS = List.of(
            "village/plains/town_centers/plains_fountain_01",
            "village/plains/town_centers/plains_meeting_point_1",
            "village/plains/town_centers/plains_meeting_point_2",
            "village/plains/town_centers/plains_meeting_point_3",
            "village/desert/town_centers/desert_meeting_point_1",
            "village/desert/town_centers/desert_meeting_point_2",
            "village/desert/town_centers/desert_meeting_point_3",
            "village/savanna/town_centers/savanna_meeting_point_1",
            "village/savanna/town_centers/savanna_meeting_point_2",
            "village/savanna/town_centers/savanna_meeting_point_3",
            "village/savanna/town_centers/savanna_meeting_point_4",
            "village/snowy/town_centers/snowy_meeting_point_1",
            "village/snowy/town_centers/snowy_meeting_point_2",
            "village/snowy/town_centers/snowy_meeting_point_3",
            "village/taiga/town_centers/taiga_meeting_point_1",
            "village/taiga/town_centers/taiga_meeting_point_2");

    /** O gramado: margem em volta da peça maior (22 por 18). */
    private static final int LAWN = 34;

    /** Altura do gramado na arena, longe do chão das outras. */
    private static final int GRASS_Y = 60;

    /** Colunas que o mapa de alcance tem de achar no gramado em volta da peça. */
    private static final int MIN_REACHED = 200;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "walk_center", tickLimit = 40)
    public void everyVanillaTownCenterStartsOnTheGround(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos corner = context.getAbsolutePos(new BlockPos(-8, GRASS_Y, -8));
        List<String> wrong = new ArrayList<>();

        try {
            for (String name : CENTERS) {
                clear(world, corner);
                lawn(world, corner);

                StructureTemplate template = world.getStructureTemplateManager()
                        .getTemplate(Identifier.ofVanilla(name)).orElseThrow();
                Vec3i size = template.getSize();
                BlockPos origin = corner.add((LAWN - size.getX()) / 2, -1, (LAWN - size.getZ()) / 2);

                template.place(world, origin, origin, new StructurePlacementData(), world.getRandom(),
                        Block.NOTIFY_LISTENERS);

                Optional<BlockPos> bell = bellIn(world, origin, size);

                if (bell.isEmpty()) {
                    wrong.add(name + ": sem sino");
                    continue;
                }

                String problem = check(world, corner, bell.get());

                if (!problem.isEmpty()) {
                    wrong.add(name.substring(name.lastIndexOf('/') + 1) + ": " + problem);
                }
            }
        } finally {
            clear(world, corner);
        }

        context.assertTrue(wrong.isEmpty(), "Regra 515: centro fora do chão em " + wrong);
        context.complete();
    }

    private static String check(ServerWorld world, BlockPos corner, BlockPos bell) {
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(bell));

        colony.measure(new VillageBounds(corner.getX(), corner.getY() - 8, corner.getZ(),
                corner.getX() + LAWN - 1, corner.getY() + 16, corner.getZ() + LAWN - 1));
        colony.anchorAtBell(MinecraftTypeAdapter.toColonyPos(bell)); // a medida recentra; o jogo ancora no sino (Regra 393)

        Optional<BlockPos> start = ReachMap.startOf(world, colony);

        if (start.isEmpty()) {
            return "o alcance não achou partida";
        }
        if (start.get().getY() > bell.getY() + 1 || ReachMap.isRoof(world, start.get())) {
            return "o alcance partiu de cima, em " + start.get().toShortString() + " (sino " + bell.toShortString() + ")";
        }

        int reached = ReachMap.reachableCells(world, colony).size();

        if (reached < MIN_REACHED) {
            return "o alcance achou só " + reached + " posições a partir de " + start.get().toShortString();
        }

        ColonyPos seed = WalkCenter.roadSeed(world, colony);
        BlockPos floor = start.get().down();

        if (seed.x() != floor.getX() || seed.y() != floor.getY() || seed.z() != floor.getZ()) {
            return "a rua nasce em " + seed + ", não no chão do alcance " + floor.toShortString();
        }

        // Regra 663: a rua não nasce na borda do poço.
        if (com.villagecolony.fabric.integration.WellRim.isRim(world, floor)) {
            return "a rua nasce na borda do poço, em " + floor.toShortString();
        }

        return "";
    }

    private static Optional<BlockPos> bellIn(ServerWorld world, BlockPos origin, Vec3i size) {
        for (BlockPos at : BlockPos.iterate(origin, origin.add(size.getX() - 1, size.getY() - 1, size.getZ() - 1))) {
            if (world.getBlockState(at).isOf(Blocks.BELL)) {
                return Optional.of(at.toImmutable());
            }
        }

        return Optional.empty();
    }

    private static void lawn(ServerWorld world, BlockPos corner) {
        for (BlockPos at : BlockPos.iterate(corner.down(), corner.add(LAWN - 1, -1, LAWN - 1))) {
            world.setBlockState(at, Blocks.GRASS_BLOCK.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
    }

    private static void clear(ServerWorld world, BlockPos corner) {
        for (BlockPos at : BlockPos.iterate(corner.down(3), corner.add(LAWN - 1, 12, LAWN - 1))) {
            world.setBlockState(at, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
        }
    }
}
