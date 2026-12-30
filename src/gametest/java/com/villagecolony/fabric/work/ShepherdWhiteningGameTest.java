package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.text.Text;
import net.minecraft.util.DyeColor;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

/** Regra 791 (autor 2026-12-29): a lã guardada sai branca quando falta, e o Pastor pinta ovelhas até metade do rebanho. */
public class ShepherdWhiteningGameTest implements FabricGameTest {

    /** Acima da arena, onde o pedaço do mundo já está carregado: longe dela a busca não vê o bicho recém-posto. */
    private static final BlockPos MIDDLE = new BlockPos(4, 40, 4);

    private record Site(ServerWorld world, BlockPos middle, ColonyFixture fixture, VillagerEntity shepherd, List<ColonyPos> chests,
                        List<SheepEntity> flock) {

        void store(Item item, int amount) {
            ChestDepositor.deposit(world, chests.getFirst(), item, amount);
        }

        int stored(Item item) {
            return ColonyChests.countIn(world, chests, item);
        }

        boolean paint() {
            return ShepherdWhitening.paintSheep(world, fixture.colony(), shepherd, chests);
        }

        long white() {
            return flock.stream().filter(sheep -> sheep.getColor() == DyeColor.WHITE).count();
        }
    }

    private interface Scene {
        void play(Site site);
    }

    private static void run(TestContext context, int sheep, Scene scene) {
        ServerWorld world = context.getWorld();
        BlockPos middle = context.getAbsolutePos(MIDDLE);
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(middle.up());
        VillagerEntity shepherd = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, middle.up());
        List<SheepEntity> flock = new ArrayList<>();
        BlockPos chest = middle.add(2, 1, 2);

        try {
            for (BlockPos at : BlockPos.iterate(middle.add(-6, 0, -6), middle.add(6, 0, 6))) {
                world.setBlockState(at, Blocks.GRASS_BLOCK.getDefaultState());
            }
            shepherd.setAiDisabled(true);
            fixture.colony().restoreBounds(new VillageBounds(middle.getX() - 5, middle.getY() - 4, middle.getZ() - 5,
                    middle.getX() + 5, middle.getY() + 8, middle.getZ() + 5));
            world.setBlockState(chest, Blocks.CHEST.getDefaultState());
            VillageColonyMod.WORKERS.register(shepherd.getUuid(), fixture.colony().id()).assign(ProfessionType.SHEPHERD);
            fixture.owning(shepherd.getUuid());

            for (int index = 0; index < sheep; index++) {
                SheepEntity one = ColonyFixture.spawnAtWorld(context, EntityType.SHEEP, middle.add(index % 3 - 1, 1, 2 - index / 3));
                one.setAiDisabled(true);
                one.setColor(DyeColor.GRAY);
                flock.add(one);
            }

            scene.play(new Site(world, middle, fixture, shepherd, List.of(MinecraftTypeAdapter.toColonyPos(chest)), flock));
        } finally {
            fixture.cleanUp();
            shepherd.discard();
            flock.forEach(SheepEntity::discard);
            for (BlockPos at : BlockPos.iterate(middle.add(-6, 0, -6), middle.add(6, 2, 6))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState());
            }
        }
        context.complete();
    }

    /** Sem pedido de lã branca nada muda; com ele, cada farinha de osso faz branca uma lã de outra cor. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "shepherd_whitening_wool", tickLimit = 20)
    public void theStoredWoolTurnsWhiteWhenTheVillageLacksIt(TestContext context) {
        run(context, 0, site -> {
            site.store(Items.GRAY_WOOL, 20);
            site.store(Items.RED_WOOL, 2);
            site.store(Items.WHITE_DYE, 1);
            site.store(Items.BONE_MEAL, 6);
            context.assertTrue(ShepherdWhitening.dyeWool(site.world(), site.fixture().colony(), site.shepherd(), site.chests()) == 0,
                    "Regra 791: ninguém procura lã branca, e ele tingiu");

            VillageColonyMod.TASKS.create(site.fixture().colony().id(), TaskType.COLLECT_WOOL, TaskPriority.PRODUCTION,
                    ResourceType.WHITE_WOOL, 8);
            int made = ShepherdWhitening.dyeWool(site.world(), site.fixture().colony(), site.shepherd(), site.chests());

            context.assertTrue(made == ShepherdWhitening.WOOL_PER_PASS && site.stored(Items.WHITE_WOOL) == made
                            && site.stored(Items.GRAY_WOOL) == 20 - made && site.stored(Items.RED_WOOL) == 2,
                    "Regra 791: brancas " + site.stored(Items.WHITE_WOOL) + ", cinza " + site.stored(Items.GRAY_WOOL));
            context.assertTrue(site.stored(Items.WHITE_DYE) == 0 && site.stored(Items.BONE_MEAL) == 6 - (made - 1),
                    "Regra 791: o corante guardado vai antes da farinha; sobraram " + site.stored(Items.WHITE_DYE) + " e "
                            + site.stored(Items.BONE_MEAL));

            ShepherdWhitening.dyeWool(site.world(), site.fixture().colony(), site.shepherd(), site.chests());
            context.assertTrue(site.stored(Items.WHITE_WOOL) == 7 && site.stored(Items.BONE_MEAL) == 0,
                    "Regra 791: sem farinha a lã saiu branca: " + site.stored(Items.WHITE_WOOL));
        });
    }

    /** Uma ovelha por vez e uma farinha cada, até metade do rebanho; a de nome próprio e a longe dele não. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "shepherd_whitening_sheep", tickLimit = 20)
    public void theShepherdPaintsHalfOfTheFlock(TestContext context) {
        run(context, 6, site -> {
            context.assertFalse(site.paint(), "Regra 791: sem farinha de osso ele pintou");
            site.store(Items.BONE_MEAL, 10);

            site.shepherd().setPosition(site.shepherd().getPos().add(0, ShepherdWhitening.REACH + 6, 0));
            context.assertFalse(site.paint(), "Regra 791: ele pintou uma ovelha longe dele");
            site.shepherd().setPosition(site.shepherd().getPos().add(0, -ShepherdWhitening.REACH - 6, 0));

            for (int index = 0; index < 4; index++) {
                site.flock().get(index).setCustomName(Text.literal("minha"));
            }
            boolean first = site.paint();
            boolean second = site.paint();
            context.assertTrue(first && second, "Regra 791: com farinha e ovelha ao lado, ele não pintou: " + first + " " + second
                    + ", brancas " + site.white() + ", farinha " + site.stored(Items.BONE_MEAL) + ", rebanho visto "
                    + site.world().getEntitiesByClass(SheepEntity.class, ShepherdFlock.areaOf(site.fixture().colony()),
                            SheepEntity::isAlive).size());
            context.assertFalse(site.paint(), "Regra 791: ele pintou a ovelha que o jogador nomeou");
            site.flock().forEach(sheep -> sheep.setCustomName(null));
            site.paint();
            context.assertFalse(site.paint(), "Regra 791: ele passou de metade do rebanho");
            context.assertTrue(site.white() == 3 && site.stored(Items.BONE_MEAL) == 7,
                    "Regra 791: brancas " + site.white() + ", farinha " + site.stored(Items.BONE_MEAL));
        });
    }
}
