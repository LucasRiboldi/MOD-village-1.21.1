package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.BenchPresence;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.world.TickCost;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.block.Fertilizable;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.Heightmap;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * As passivas que a bancada faz só por estar na vila — Regra 132 (autor, 2026-10-27). Uma passagem por
 * segundo, cada efeito no seu ritmo, nas vilas ativas e carregadas, com ou sem jogador perto, e só para a vila
 * ({@link #runs}, Regra 529):
 * <ul>
 *   <li><b>carpinteiro e fundidor:</b> repara, a até {@link #REPAIR_REACH}, a ferramenta (carpinteiro) e a
 *       armadura (fundidor) de quem da vila está perto, um ponto por segundo; a do jogador não;</li>
 *   <li><b>lenhador:</b> as mudas do bosque dele crescem e a folha sem tronco perto da bancada cai
 *       ({@link BenchGrowth}, Regra 533);</li>
 *   <li><b>fazendeiro:</b> a roça a até {@link #FIELD_REACH} e toda plantação da vila crescem um passo a mais; a
 *       sobra dos baús (semente acima da reserva, mudas e folhas) vira farinha de osso, {@link #COMPOST_PER_MEAL} por
 *       uma, que vai direto à plantação ({@link BenchGrowth}, Regra 534);</li>
 *   <li><b>pastor:</b> a ovelha tosquiada recupera a lã mais depressa e o que os animais derrubam
 *       vai aos baús, a lã branca já na cor que falta à obra; o animal solto volta andando ao curral
 *       ({@link ShepherdBench}, Regra 535); alimentar e abater exigem o pastor perto do animal (Regras 43 e 68);</li>
 *   <li><b>construtor:</b> a obra a até {@link #BUILD_REACH} assenta um bloco a mais a cada 20 s (Regra 536)
 *       ({@link #hurry}).</li>
 * </ul>
 */
public final class BenchPassives {

    static final int REPAIR_REACH = 8;
    static final int FIELD_REACH = 24;
    static final int FLOCK_REACH = 36;
    static final int BUILD_REACH = 48;

    /** Quantas sobras viram uma farinha de osso, como na composteira (em média ~7). */
    static final int COMPOST_PER_MEAL = 7;

    /** Colunas sorteadas por passagem, em volta de cada bancada, para crescimento. */
    static final int SAMPLES = 24;

    static final Set<Item> ANIMAL_DROPS = Set.of(Items.FEATHER, Items.EGG, Items.LEATHER, Items.RABBIT_HIDE,
            Items.RABBIT_FOOT, Items.BEEF, Items.PORKCHOP, Items.MUTTON, Items.CHICKEN, Items.RABBIT);

    private BenchPassives() {
    }

    public static void register() {
        TickCost.onServerTick(BenchPassives.class, server -> {
            ServerWorld world = server.getOverworld();
            long now = world.getTime();

            if (now % 20 != 0) {
                return;
            }

            for (Colony colony : List.copyOf(VillageColonyMod.COLONIES.all())) {
                if (runs(world, colony, now)) {
                    pass(world, colony, now);
                }
            }
        });
    }

    /**
     * Se as passivas desta vila agem agora — Regra 529: com a vila ativa e o pedaço do centro carregado, sem esperar o
     * jogador dentro dela (exceção ao ADR-036 item 11). O pedaço carregado limita o custo: a busca de bancada lê o POI
     * do disco quando ele não está em memória.
     */
    static boolean runs(ServerWorld world, Colony colony, long now) {
        BlockPos center = MinecraftTypeAdapter.toBlockPos(colony.center());

        return colony.isActive() && world.isChunkLoaded(center.getX() >> 4, center.getZ() >> 4);
    }

    /** A obra perto da bancada do construtor ganha um bloco a mais a cada 20 s (Regra 536). */
    static boolean hurriesAt(long now) {
        return now % 400 == 0;
    }

    static void pass(ServerWorld world, Colony colony, long now) {
        repair(world, colony, ProfessionType.CARPENTER, false);
        repair(world, colony, ProfessionType.SMELTER, true);

        if (now % 600 == 0) {
            BenchGrowth.growGrove(world, colony);
            grow(world, colony, ProfessionType.FARMER, FIELD_REACH, false);
            BenchGrowth.growFarms(world, colony);
            woolBack(world, colony);
        }

        if (now % 200 == 0) {
            BenchGrowth.dropLooseLeaves(world, colony);
        }

        if (now % 100 == 0) {
            gatherDrops(world, colony);
            ShepherdMilk.milk(world, colony);
            ShepherdWhitening.pass(world, colony);
        }

        if (now % 40 == 0) {
            ShepherdBench.guide(world, colony);
        }

        if (now % 1200 == 0) {
            compost(world, colony);
        }

        if (hurriesAt(now)) {
            hurryTheBuild(world, colony);
        }

    }

    /** Um ponto por segundo na ferramenta (ou na armadura) de quem da vila está perto da bancada; o jogador não (Regra 529). */
    static void repair(ServerWorld world, Colony colony, ProfessionType profession, boolean armor) {
        for (BlockPos bench : BenchPresence.of(world, colony, profession)) {
            for (LivingEntity living : world.getEntitiesByClass(LivingEntity.class, new Box(bench).expand(REPAIR_REACH),
                    living -> living.isAlive() && !(living instanceof net.minecraft.entity.player.PlayerEntity))) {
                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    mend(living.getEquippedStack(slot), armor);
                }
            }
        }
    }

    static void mend(ItemStack stack, boolean armor) {
        if (stack.isEmpty() || !stack.isDamaged() || (stack.getItem() instanceof ArmorItem) != armor) {
            return;
        }

        stack.setDamage(stack.getDamage() - 1);
    }

    /** Um passo de crescimento em mudas (lenhador) ou em plantações (fazendeiro) sorteadas perto da bancada. */
    static int grow(ServerWorld world, Colony colony, ProfessionType profession, int reach, boolean saplings) {
        int grown = 0;

        for (BlockPos bench : BenchPresence.of(world, colony, profession)) {
            for (int sample = 0; sample < SAMPLES; sample++) {
                int x = bench.getX() + world.getRandom().nextBetween(-reach, reach);
                int z = bench.getZ() + world.getRandom().nextBetween(-reach, reach);

                if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                    continue;
                }

                BlockPos top = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));

                for (BlockPos at : List.of(top, top.down())) {
                    if (growAt(world, at, saplings)) {
                        grown++;
                        break;
                    }
                }
            }
        }

        return grown;
    }

    static boolean growAt(ServerWorld world, BlockPos at, boolean saplings) {
        BlockState state = world.getBlockState(at);

        if (saplings && state.isIn(BlockTags.SAPLINGS) && state.getBlock() instanceof Fertilizable plant
                && plant.isFertilizable(world, at, state)) {
            plant.grow(world, world.getRandom(), at, state);
            return true;
        }

        if (!saplings && state.getBlock() instanceof CropBlock crop && !crop.isMature(state)) {
            world.setBlockState(at, crop.withAge(crop.getAge(state) + 1), net.minecraft.block.Block.NOTIFY_LISTENERS);
            return true;
        }

        return false;
    }

    /** A sobra dos baús vira farinha de osso, como na composteira. */
    static int compost(ServerWorld world, Colony colony) {
        if (!BenchPresence.has(world, colony, ProfessionType.FARMER)) {
            return 0;
        }

        List<ColonyPos> chests = ColonyChests.nearestFirst(world, colony.id(), colony.center());
        int spare = 0;

        for (Item seed : List.of(Items.WHEAT_SEEDS, Items.BEETROOT_SEEDS, Items.MELON_SEEDS, Items.PUMPKIN_SEEDS)) {
            int above = ColonyChests.countIn(world, chests, seed) - 4 * ShepherdFlock.SEEDS_FOR_SOWING;

            if (above >= COMPOST_PER_MEAL) {
                spare += ColonyChests.withdraw(world, chests, seed, above / COMPOST_PER_MEAL * COMPOST_PER_MEAL);
            }
        }

        for (Item leaf : net.minecraft.registry.Registries.ITEM) {
            if (leaf.getDefaultStack().isIn(ItemTags.LEAVES)) {
                int have = ColonyChests.countIn(world, chests, leaf);

                if (have >= COMPOST_PER_MEAL) {
                    spare += ColonyChests.withdraw(world, chests, leaf, have / COMPOST_PER_MEAL * COMPOST_PER_MEAL);
                }
            }
        }

        int meal = spare / COMPOST_PER_MEAL;

        int spread = meal > 0 ? BenchGrowth.fertilize(world, colony, meal) : 0;

        if (meal > spread && !chests.isEmpty()) {
            ChestDepositor.deposit(world, chests.getFirst(), Items.BONE_MEAL, meal - spread);
        }

        if (meal > 0) {
            VillageColonyMod.LOGGER.info("Colony {} composted {} spare items into {} bone meal, {} spread on the farms"
                    + " (Regras 132 e 534)", colony.id().toString().substring(0, 8), spare, meal, spread);
        }

        return meal;
    }

    /** A ovelha tosquiada perto da bancada do pastor recupera a lã mais depressa. */
    static void woolBack(ServerWorld world, Colony colony) {
        for (BlockPos bench : BenchPresence.of(world, colony, ProfessionType.SHEPHERD)) {
            for (SheepEntity sheep : world.getEntitiesByClass(SheepEntity.class, new Box(bench).expand(FLOCK_REACH),
                    SheepEntity::isSheared)) {
                if (world.getRandom().nextInt(4) == 0) {
                    sheep.setSheared(false);
                }
            }
        }
    }

    /** O que os animais derrubam perto da bancada do pastor vai para os baús. */
    static void gatherDrops(ServerWorld world, Colony colony) {
        List<BlockPos> benches = BenchPresence.of(world, colony, ProfessionType.SHEPHERD);

        if (benches.isEmpty()) {
            return;
        }

        List<ColonyPos> chests = ColonyChests.nearestFirst(world, colony.id(), colony.center());
        Map<Item, Integer> wool = null;

        for (BlockPos bench : benches) {
            for (ItemEntity drop : world.getEntitiesByClass(ItemEntity.class, new Box(bench).expand(FLOCK_REACH),
                    entity -> entity.isAlive() && isAnimalDrop(entity.getStack()))) {
                ItemStack stack = drop.getStack();
                int left = stack.getCount();

                if (stack.isOf(Items.WHITE_WOOL)) {
                    // A lã branca sai na cor que falta à obra, com o corante do baú (Regra 535).
                    if (wool == null) {
                        wool = ShepherdBench.missingWool(world, colony, chests);
                    }

                    left = ShepherdBench.dyeInto(world, chests, wool, left);
                }

                for (ColonyPos chest : chests) {
                    if (left <= 0) {
                        break;
                    }

                    left = ChestDepositor.deposit(world, chest, stack.getItem(), left);
                }

                if (left <= 0) {
                    drop.discard();
                } else {
                    stack.setCount(left);
                }
            }
        }
    }

    static boolean isAnimalDrop(ItemStack stack) {
        return ANIMAL_DROPS.contains(stack.getItem()) || stack.isIn(ItemTags.WOOL);
    }

    /** Abaixo da meta, o pastor só alimenta um par quando está perto de ambos (Regra 68). */
    static boolean breed(ServerWorld world, Colony colony) {
        PenFlock flock = PenFlock.read(world, colony);
        for (BlockPos bench : BenchPresence.of(world, colony, ProfessionType.SHEPHERD)) {
            for (var species : ShepherdFlock.SPECIES) {
                Box area = new Box(bench).expand(FLOCK_REACH);
                for (List<AnimalEntity> adults : ShepherdFlock.breedingGroups(world, species, area, flock)) {
                    if (adults.size() >= ShepherdFlock.FLOCK_TARGET) {
                        continue;
                    }

                    List<AnimalEntity> ready = adults.stream()
                            .filter(animal -> area.contains(animal.getPos())
                                    && animal.getBreedingAge() == 0 && !animal.isInLove()
                                    && ShepherdFlock.nearbyShepherd(world, colony, animal) != null).limit(2).toList();

                    if (ready.size() == 2 && ShepherdFlock.nearbyShepherd(world, colony, ready.get(0))
                            == ShepherdFlock.nearbyShepherd(world, colony, ready.get(1))) {
                        ready.forEach(animal -> animal.lovePlayer(null));
                        VillageColonyMod.LOGGER.info("Colony {} — a pair of {} bred by the shepherd bench (Regra 132)",
                                colony.id().toString().substring(0, 8), species.getUntranslatedName());
                        return true;
                    }
                }
            }
        }

        return false;
    }

    /** A obra a até {@link #BUILD_REACH} da bancada do construtor assenta um bloco a mais a cada 20 s (Regra 536). */
    static void hurryTheBuild(ServerWorld world, Colony colony) {
        VillageColonyMod.CONSTRUCTIONS.openOf(colony.id()).ifPresent(project -> {
            BlockPos origin = MinecraftTypeAdapter.toBlockPos(project.origin());

            if (BenchPresence.near(world, colony, ProfessionType.BUILDER, origin, BUILD_REACH)) {
                hurry(project.id());
            }
        });
    }

    /** O construtor desta obra põe o bloco da vez no tique seguinte, se estiver ao alcance dele. */
    static void hurry(java.util.UUID projectId) {
        BuilderWork.JOBS.values().stream()
                .filter(job -> job.projectId.equals(projectId))
                .forEach(job -> job.progress = Math.max(job.progress, BuilderWork.TICKS_PER_BLOCK - 1));
    }
}
