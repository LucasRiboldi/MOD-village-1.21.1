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
        // Só o vão cavado: a arena de outro teste fica de fora.
        net.minecraft.util.math.Box shaftBox = cut.stream().map(net.minecraft.util.math.Box::new)
                .reduce(new net.minecraft.util.math.Box(top), net.minecraft.util.math.Box::union).expand(1);
        context.runAtEveryTick(() -> {
            // O fim de cada lote solta todos os chunks forçados do mundo; a descida de 72 blocos precisa dos seus.
            Arena.forceChunks(context, relative.add(-24, 0, -24), relative.add(24, 0, 24), true);
            // Arena fechada: os lotes rodam juntos num mundo só, e o bicho de outro lote que cai no poço empurra o
            // mineiro para a quina do degrau.
            world.getEntitiesByClass(net.minecraft.entity.mob.MobEntity.class, shaftBox, entity -> entity != miner)
                    .forEach(net.minecraft.entity.Entity::discard);
            if (done[0] || !Arena.alive(context, miner) || !miner.isOnGround()) {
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
            if (stuck[0] > 0 && stuck[0] % 20 == 0) {
                // Parado na quina do degrau: refaz o caminho dali, como a navegação Vanilla faria depois de 100 tiques.
                miner.getNavigation().stop();
                last[0] = null;
            }
            if (stuck[0]++ >= 200) {
                // O bloco no destino e sob o aldeão separa a arena vizinha (KF-017) do aldeão preso na beira do degrau.
                context.assertTrue(false, "O aldeao parou na perna " + visited[0] + " de " + down.size() + " em "
                        + miner.getBlockPos() + " indo a " + destination + " (destino: "
                        + world.getBlockState(destination).getBlock() + ", sob o destino: "
                        + world.getBlockState(destination.down()).getBlock() + ", sob o aldeao: "
                        + world.getBlockState(miner.getBlockPos().down()).getBlock() + ", x="
                        + String.format(java.util.Locale.ROOT, "%.2f z=%.2f", miner.getX(), miner.getZ()) + ")");
            }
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

    /**
     * Regra 423: a escada não dá ronda; o salão aberto dá, saindo do meio de uma parede, e nenhuma célula de galeria
     * chega a 2 blocos da escada.
     */
    private static final int RULE_423_CLEARANCE = 2;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_round_hall", tickLimit = 40)
    public void onlyTheOpenHallStartsARoundAwayFromTheStair(TestContext context) {
        var world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 340, 1));
        ColonyPos entry = MinecraftTypeAdapter.toColonyPos(origin);
        MineShaft shaft = MineShaft.from(entry, Side.NORTH);
        Mine mine = Mine.open(UUID.randomUUID(), shaft);
        ColonyPos hall = MineStairZone.hallCenter(shaft, MineShaft.CARVED, MineShaft.SHARED_BLOCKS);
        BlockPos middle = MinecraftTypeAdapter.toBlockPos(hall);
        BlockPos from = middle.add(-16, -4, -16);
        BlockPos to = new BlockPos(middle.getX() + 16, origin.getY() + 3, middle.getZ() + 16);

        try {
            for (BlockPos cell : BlockPos.iterate(from, to)) {
                world.setBlockState(cell, Blocks.STONE.getDefaultState());
            }
            for (int index = 0; index < MineShaft.CARVED; index++) {
                world.setBlockState(MinecraftTypeAdapter.toBlockPos(shaft.positionAt(index)),
                        Blocks.AIR.getDefaultState());
            }
            mine.arm(0).reopenFrom(MineShaft.CARVED);
            context.assertTrue(MineRounds.next(world, mine, mine.arm(0)).isEmpty() && mine.graph().rounds().isEmpty(),
                    "Regra 423: a escada cavada sem salão não dá ronda");

            for (int index = MineShaft.CARVED; index < MineShaft.SHARED_BLOCKS; index++) {
                world.setBlockState(MinecraftTypeAdapter.toBlockPos(shaft.positionAt(index)),
                        Blocks.AIR.getDefaultState());
            }
            mine.arm(0).reopenFrom(MineShaft.SHARED_BLOCKS);
            BlockPos next = MineRounds.next(world, mine, mine.arm(0)).orElseThrow();
            ColonyPos target = MinecraftTypeAdapter.toColonyPos(next);
            MineRound round = mine.graph().rounds().stream().filter(piece -> piece.contains(target))
                    .findFirst().orElseThrow();
            context.assertTrue(Math.abs(round.feet().x() - hall.x()) + Math.abs(round.feet().z() - hall.z())
                            == MineShaft.HALL_SIDE / 2,
                    "Regras 423 e 425: o corredor devia sair do meio de uma parede do salão: " + round);
            context.assertTrue(mine.graph().rounds().stream().filter(piece -> piece.feet().y() == hall.y()).count() > 1,
                    "Regra 425: a rede da parede devia ficar gravada no mapa da mina, várias peças no mesmo piso");
            Set<ColonyPos> stair = MineStairZone.stairCells(mine);
            int longest = 0;
            int branches = 0;
            for (Side wall : Side.values()) {
                java.util.List<MineRound> spine = MineRounds.spineAtWall(world, mine, hall, wall);
                for (int piece = 0; piece < spine.size(); piece++) {
                    MineRound planned = spine.get(piece);
                    for (MineRound.Gallery gallery : planned.galleries()) {
                        assertAwayFromTheStair(context, planned.feet(), gallery, stair);
                        longest = piece == 0 ? Math.max(longest, gallery.length()) : longest;
                        branches += piece > 0 ? 1 : 0;
                    }
                }
            }
            context.assertTrue(longest > 18 && branches > 0,
                    "Regra 425: o salão devia ter corredor de mais de 18 blocos e galerias: " + longest + "/" + branches);
        } finally {
            for (BlockPos cell : BlockPos.iterate(from, to)) {
                world.setBlockState(cell, Blocks.AIR.getDefaultState());
            }
        }
        context.complete();
    }

    private static void assertAwayFromTheStair(TestContext context, ColonyPos feet, MineRound.Gallery gallery,
            Set<ColonyPos> stair) {
        for (int row = 1; row <= gallery.length(); row++) {
            for (int lane = -1; lane <= 1; lane++) {
                for (int height = 0; height < MineShaft.HEADROOM; height++) {
                    ColonyPos cell = gallery.cell(feet, row, lane, height);
                    context.assertTrue(stair.stream().noneMatch(step -> step.y() == cell.y()
                                    && Math.abs(step.x() - cell.x()) <= RULE_423_CLEARANCE
                                    && Math.abs(step.z() - cell.z()) <= RULE_423_CLEARANCE),
                            "Regra 423: a galeria " + gallery + " encosta na escada em " + cell);
                }
            }
        }
    }

    /** Regra 423: a galeria para 2 blocos antes da escada que cruza o rumo dela. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_round_clearance", tickLimit = 20)
    public void aGalleryStopsTwoBlocksShortOfTheStair(TestContext context) {
        var world = context.getWorld();
        BlockPos feet = context.getAbsolutePos(new BlockPos(2, 2, 4));
        ColonyPos start = MinecraftTypeAdapter.toColonyPos(feet);
        for (BlockPos cell : BlockPos.iterate(feet.add(1, -1, -2), feet.add(19, 3, 2))) {
            world.setBlockState(cell, Blocks.STONE.getDefaultState());
        }
        Set<ColonyPos> stair = new HashSet<>();
        for (int lane = -1; lane <= 1; lane++) {
            for (int height = 0; height < MineShaft.STAIR_HEADROOM; height++) {
                stair.add(new ColonyPos(start.x() + 6, start.y() + height, start.z() + lane));
            }
        }
        try {
            List<MineRound.Gallery> galleries = MineGalleryPlanner.plan(world, start, MineStairZone.around(stair),
                    Set.of(), state -> 1, false, 0, EnumSet.of(Side.EAST));
            context.assertTrue(!galleries.isEmpty(), "o rumo leste devia dar uma galeria curta");
            for (MineRound.Gallery gallery : galleries) {
                assertAwayFromTheStair(context, start, gallery, stair);
            }
        } finally {
            for (BlockPos cell : BlockPos.iterate(feet.add(1, -1, -2), feet.add(19, 3, 2))) {
                world.setBlockState(cell, Blocks.AIR.getDefaultState());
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
