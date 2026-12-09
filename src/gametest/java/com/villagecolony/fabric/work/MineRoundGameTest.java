package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineArm;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.gametest.Arena;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class MineRoundGameTest implements FabricGameTest {
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_archived_stair", tickLimit = 20)
    public void expandingThreeTimesKeepsTheOriginalStairProtected(TestContext context) {
        ColonyPos mouth = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(3, 98, 3)));
        MineShaft initial = MineShaft.from(mouth, Side.NORTH);
        Mine mine = Mine.open(UUID.randomUUID(), initial);
        BlockPos tread = MinecraftTypeAdapter.toBlockPos(initial.positionAt(MineShaft.STAIR_HEADROOM)).down();
        context.assertTrue(MineRoute.protects(mine, tread), "A escada ativa deve proteger este degrau.");

        for (int level = 0; level < 3; level++) {
            mine.arms().forEach(MineArm::finish);
            context.assertTrue(mine.advanceIfEveryArmIsDone() == Mine.LevelAdvance.DEEPENED,
                    "A mina deve abrir o proximo nivel.");
        }

        context.assertTrue(MineRoute.protects(mine, tread), "A terceira expansao perdeu o degrau do primeiro nivel.");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_three_levels", tickLimit = 3600)
    public void aVillagerWalksDownAndBackAfterThreeExpansions(TestContext context) {
        BlockPos relative = new BlockPos(12, 98, 12);
        Arena.forceChunks(context, relative.add(-24, 0, -24), relative.add(24, 0, 24), true);
        var world = context.getWorld();
        ColonyPos mouth = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(relative));
        Mine mine = Mine.open(UUID.randomUUID(), MineShaft.from(mouth, Side.NORTH));
        Set<BlockPos> cut = new HashSet<>();
        for (int level = 0; level < 3; level++) {
            mine.plannedCells().stream().map(MinecraftTypeAdapter::toBlockPos).forEach(cut::add);
            mine.arms().forEach(MineArm::finish);
            context.assertTrue(mine.advanceIfEveryArmIsDone() == Mine.LevelAdvance.DEEPENED, "Esperava novo nivel.");
        }
        Set<BlockPos> solid = new HashSet<>();
        for (BlockPos open : cut) {
            for (var face : net.minecraft.util.math.Direction.values()) {
                BlockPos neighbor = open.offset(face);
                if (!cut.contains(neighbor)) {
                    solid.add(neighbor);
                }
            }
        }
        BlockPos top = MinecraftTypeAdapter.toBlockPos(mouth).up();
        solid.add(top.down());
        solid.remove(top);
        solid.remove(top.up());
        for (BlockPos support : solid) {
            world.setBlockState(support, Blocks.STONE.getDefaultState());
        }
        for (BlockPos open : cut) {
            world.setBlockState(open, Blocks.AIR.getDefaultState());
        }
        List<BlockPos> down = MineEntrance.route(world, mine.id(), mine).stream()
                .map(point -> MineEntrance.footing(world, point.up())).distinct().toList();
        context.assertTrue(down.getFirst().equals(top) && down.getLast().getY() == top.getY() - 72,
                "O grafo precisa ligar a boca ao terceiro nivel.");
        VillageColonyMod.MINES.restore(mine);
        BlockPos target = down.getLast().down();
        context.assertTrue(MineEntrance.legDown(world, mine.id(), top, target).filter(down.get(1)::equals).isPresent(),
                "A descida do mineiro tem que mirar os pes acima do piso do grafo: esperado " + down.get(1)
                        + ", recebido " + MineEntrance.legDown(world, mine.id(), top, target));
        VillagerEntity miner = EntityType.VILLAGER.create(world);
        miner.refreshPositionAndAngles(top.getX() + 0.5, top.getY(), top.getZ() + 0.5, 0, 0);
        // O teste fornece os destinos e usa a navegação Vanilla para percorrê-los.
        miner.getBrain().clear();
        world.spawnEntity(miner);
        UUID worker = miner.getUuid();
        int[] visited = {0};
        boolean[] done = {false};
        Runnable cleanup = () -> {
            MineReturn.forget(worker);
            VillageColonyMod.MINES.removeOfColony(mine.colonyId());
            VillageColonyMod.WORKERS.remove(worker);
            MineEntrance.forget(mine.id());
            miner.discard();
            for (BlockPos at : solid) {
                world.setBlockState(at, Blocks.AIR.getDefaultState());
            }
            Arena.forceChunks(context, relative.add(-24, 0, -24), relative.add(24, 0, 24), false);
        };
        BlockPos[] last = {null};
        int[] stuck = {0};
        context.runAtEveryTick(() -> {
            if (done[0] || !miner.isOnGround()) {
                return;
            }
            if (visited[0] == down.size()) {
                if (miner.getBlockPos().equals(top)) {
                    boolean intact = mine.graph().stairFloors().stream().map(MinecraftTypeAdapter::toBlockPos)
                            .allMatch(at -> solid.contains(at) && MineRounds.solid(world, at));
                    done[0] = true;
                    cleanup.run();
                    context.assertTrue(intact, "A ida e a volta devem manter os degraus registrados.");
                    context.complete();
                    return;
                }
                context.assertTrue(MineReturn.pass(world, miner, worker),
                        "A volta sem rastro deve usar o grafo: " + MineReturn.stateOf(worker));
                MineReturn.drive(world, miner, worker, mouth);
                return;
            }
            BlockPos destination = down.get(visited[0]);
            if (miner.getBlockPos().equals(destination)) {
                visited[0]++;
                stuck[0] = 0;
                if (visited[0] == down.size()) {
                    VillageColonyMod.WORKERS.register(worker, mine.colonyId()).assign(ProfessionType.MINER);
                }
                return;
            }
            context.assertTrue(stuck[0]++ < 65, "O aldeao parou na perna " + visited[0] + " de "
                    + down.size() + " em " + miner.getBlockPos() + " indo a " + destination);
            if (!destination.equals(last[0]) || miner.getNavigation().isIdle()) {
                var path = miner.getNavigation().findPathTo(destination, 0);
                context.assertTrue(path != null && path.reachesTarget(),
                        "Trecho sem passagem " + visited[0] + " de " + miner.getBlockPos() + " ate " + destination
                                + " (fim calculado: " + (path == null ? "nenhum" : path.getEnd()) + ")");
                miner.getNavigation().startMovingAlong(path, 1);
                last[0] = destination;
            }
        });
        context.runAtTick(3_550, () -> {
            if (!done[0]) {
                String state = MineReturn.stateOf(worker) + " @ " + miner.getBlockPos();
                cleanup.run();
                context.assertTrue(false, "O aldeao nao completou a ida e a volta: " + state);
            }
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_round_panel", tickLimit = 20)
    public void anOpenStairPanelStartsTheRoundBeforeTheNextDescent(TestContext context) {
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 3, 1));
        ColonyPos entry = MinecraftTypeAdapter.toColonyPos(origin.up(20));
        MineShaft shaft = MineShaft.from(entry, Side.NORTH);
        Mine mine = Mine.open(UUID.randomUUID(), shaft);
        int floorY = entry.y() - 20;
        int after = MineRound.afterStairPanel(shaft, floorY);
        BlockPos feet = MinecraftTypeAdapter.toBlockPos(shaft.positionAt(after - MineShaft.STAIR_STEP_BLOCKS));
        BlockPos from = feet.add(-15, -1, -15);
        BlockPos to = feet.add(15, 3, 15);

        try {
            for (BlockPos cell : BlockPos.iterate(from, to)) {
                context.getWorld().setBlockState(cell, Blocks.STONE.getDefaultState());
            }
            for (int index = after - MineShaft.STAIR_STEP_BLOCKS; index < after; index++) {
                context.getWorld().setBlockState(MinecraftTypeAdapter.toBlockPos(shaft.positionAt(index)),
                        Blocks.AIR.getDefaultState());
            }

            mine.arm(0).reopenFrom(after - 1);
            context.assertTrue(MineRounds.next(context.getWorld(), mine, mine.arm(0), entry.y()).isEmpty()
                            && mine.graph().roundAt(floorY).isEmpty(),
                    "O cursor ainda não chegou ao fim do painel de 20 blocos.");

            mine.arm(0).reopenFrom(after);
            BlockPos next = MineRounds.next(context.getWorld(), mine, mine.arm(0), entry.y()).orElseThrow();
            MineRound round = mine.graph().roundAt(floorY).orElseThrow();
            context.assertTrue(round.contains(MinecraftTypeAdapter.toColonyPos(next)) && mine.arm(0).cut() == after,
                    "A ronda deve devolver um alvo lateral antes de avançar para outro degrau.");
        } finally {
            for (BlockPos cell : BlockPos.iterate(from, to)) {
                context.getWorld().setBlockState(cell, Blocks.AIR.getDefaultState());
            }
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_round", tickLimit = 20)
    public void aVeinExtendsTheGalleryAndLavaShortensIt(TestContext context) {
        BlockPos feet = context.getAbsolutePos(new BlockPos(2, 2, 4));
        ColonyPos start = MinecraftTypeAdapter.toColonyPos(feet);
        for (BlockPos cell : BlockPos.iterate(feet.add(1, -1, -2), feet.add(19, 3, 2))) {
            context.getWorld().setBlockState(cell, Blocks.STONE.getDefaultState());
        }

        try {
            context.assertTrue(MineRounds.plan(context.getWorld(), start, Set.of()).stream()
                    .anyMatch(gallery -> gallery.direction() == Side.EAST && gallery.length() == 10),
                    "Um rumo seco sem minério deve aceitar a galeria de 10 blocos.");
            BlockPos ore = feet.east(12).up();
            context.getWorld().setBlockState(ore, Blocks.IRON_ORE.getDefaultState());
            context.assertTrue(MineRounds.plan(context.getWorld(), start, Set.of()).stream()
                    .anyMatch(gallery -> gallery.direction() == Side.EAST && gallery.length() >= 12),
                    "Minério no rumo deve estender a galeria.");
            context.getWorld().setBlockState(feet.east(17).up(), Blocks.IRON_ORE.getDefaultState());
            context.assertTrue(MineRounds.plan(context.getWorld(), start, Set.of()).stream()
                    .anyMatch(gallery -> gallery.direction() == Side.EAST && gallery.length() == 18),
                    "O veio seguro na fileira 17 deve caber na galeria longa.");
            context.getWorld().setBlockState(feet.east(8).up(), Blocks.LAVA.getDefaultState());
            int length = MineRounds.plan(context.getWorld(), start, Set.of()).stream()
                    .filter(gallery -> gallery.direction() == Side.EAST)
                    .mapToInt(MineRound.Gallery::length).findFirst().orElse(0);
            context.assertTrue(length == 6, "A galeria deve terminar antes da parede que segura lava.");
        } finally {
            for (BlockPos cell : BlockPos.iterate(feet.add(1, -1, -2), feet.add(19, 3, 2))) {
                context.getWorld().setBlockState(cell, Blocks.AIR.getDefaultState());
            }
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_round_pieces", tickLimit = 60)
    public void wideRoundsVaryTheWallAndFavorOreWithoutCuttingStairs(TestContext context) {
        BlockPos origin = context.getAbsolutePos(new BlockPos(8, 27, 8));
        ColonyPos feet = MinecraftTypeAdapter.toColonyPos(origin);
        var world = context.getWorld();
        var from = origin.add(-18, -13, -18);
        var to = origin.add(18, 3, 18);
        Arena.forceChunks(context, new BlockPos(-12, 0, -12), new BlockPos(29, 0, 29), true);
        try {
            for (BlockPos at : BlockPos.iterate(from, to)) {
                world.setBlockState(at, Blocks.STONE.getDefaultState());
            }
            // A ronda sai de uma passagem aberta de 3 × 3 (Regra 422).
            for (BlockPos at : BlockPos.iterate(origin.add(-1, 0, -1), origin.add(1, 2, 1))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState());
            }
            Set<Side> walls = EnumSet.noneOf(Side.class);
            Set<MineRound.Shape> shapes = EnumSet.noneOf(MineRound.Shape.class);
            int eastWithoutOre = 0;
            for (int seed = 0; seed < 24; seed++) {
                var galleries = MineGalleryPlanner.plan(world, feet, Set.of(), Set.of(), state -> 4, true, seed);
                var descent = galleries.stream().filter(gallery -> gallery.shape().descends()).findFirst().orElseThrow();
                walls.add(descent.direction());
                galleries.forEach(gallery -> shapes.add(gallery.shape()));
                if (descent.direction() == Side.EAST) {
                    eastWithoutOre++;
                }
            }
            context.assertTrue(walls.size() >= 2 && shapes.containsAll(EnumSet.of(MineRound.Shape.TURN_LEFT,
                    MineRound.Shape.TURN_RIGHT, MineRound.Shape.DOWN_LEFT, MineRound.Shape.DOWN_RIGHT)),
                    "As quatro curvas devem aparecer em mais de uma parede: " + walls + " / " + shapes);
            for (BlockPos at : BlockPos.iterate(origin.add(2, 0, -1), origin.add(5, 2, 1))) {
                world.setBlockState(at, Blocks.IRON_ORE.getDefaultState());
            }
            int eastWithOre = 0;
            for (int seed = 0; seed < 24; seed++) {
                var galleries = MineGalleryPlanner.plan(world, feet, Set.of(), Set.of(), state -> 4, true, seed);
                if (galleries.stream().anyMatch(gallery -> gallery.shape().descends()
                        && gallery.direction() == Side.EAST)) {
                    eastWithOre++;
                }
            }
            context.assertTrue(eastWithOre > eastWithoutOre, "Minerio deve favorecer a descida pela parede leste.");
            ColonyPos oldTread = MinecraftTypeAdapter.toColonyPos(origin.east(3).up());
            world.setBlockState(origin.west(3).up(), Blocks.LAVA.getDefaultState());
            var galleries = MineGalleryPlanner.plan(world, feet, Set.of(oldTread), Set.of(), state -> 4, true, 0);
            context.assertTrue(galleries.stream().noneMatch(gallery -> gallery.direction() == Side.EAST
                            || gallery.direction() == Side.WEST),
                    "O pilar de lava e o degrau guardado devem impedir galerias nesses rumos.");
        } finally {
            for (BlockPos at : BlockPos.iterate(from, to)) {
                world.setBlockState(at, Blocks.AIR.getDefaultState());
            }
            Arena.forceChunks(context, new BlockPos(-12, 0, -12), new BlockPos(29, 0, 29), false);
        }
        context.complete();
    }

}
