package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.coordination.KitchenMenu;
import com.villagecolony.core.coordination.KitchenMenu.Dish;
import com.villagecolony.core.coordination.KitchenMenu.Plan;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.telemetry.model.FoodBook.Kind;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ColonyChests;
import net.minecraft.block.SuspiciousStewIngredient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.ToIntFunction;

/**
 * A cozinha do Fazendeiro — Regra 785, ADR-110. De tempos em tempos ele olha o cardápio ({@link KitchenMenu}), escolhe o prato
 * que a vila tem menos entre os que o estoque paga e o prepara no baú dele, em {@value #COOK_TICKS} tiques. A roça vem antes:
 * a mais de {@value #NEAR} blocos do baú ele só vai cozinhar sem nada para colher, semear ou adubar; ao lado dele, prepara até
 * {@value #COURSES} pratos seguidos. Fica cru o que o
 * rebanho, a semeadura e a obra aberta precisam. O que falta vai para a procura ({@link PantrySearch}, Regra 786), e cada prato
 * entra no registro com o tempo que levou, da escolha ao baú ({@link FoodLog}, Regra 787).
 */
final class FarmerKitchen {

    static {
        ServerMemory.register(FarmerKitchen.class, FarmerKitchen::clearAll);
    }

    /** O preparo de um prato: o do defumador do jogo. */
    static final int COOK_TICKS = 100;

    /** Quanto de cada lavoura fica cru: a semeadura e o par do rebanho. */
    static final int CROP_RESERVE = 16;

    /** Entre duas olhadas da vila no cardápio. */
    static final long EVERY = 1_200;

    /** Até quantos blocos do baú ele cozinha antes de olhar a roça. */
    static final int NEAR = 16;

    /** Quantos pratos seguidos, antes de voltar à roça por {@value #EVERY} tiques. */
    static final int COURSES = 6;

    private static final int SWING_EVERY = 20;

    private record Cooking(Dish dish, long since) {
    }

    /** Preparo em curso, por fazendeiro: o prato e quantos tiques ele já trabalhou nele. */
    private static final Map<UUID, Cooking> COOKING = new HashMap<>();

    private static final Map<UUID, Integer> DONE = new HashMap<>();

    private static final Map<UUID, Long> NEXT = new HashMap<>();

    /** O prato escolhido de longe, que espera ele não ter mais nada na roça. */
    private static final Map<UUID, Dish> WAITING = new HashMap<>();

    /** Quantos pratos ele já fez seguidos. */
    private static final Map<UUID, Integer> SERVED = new HashMap<>();

    private FarmerKitchen() {
    }

    /**
     * Põe no trabalho dele o prato da vez, se há um que o estoque paga e o baú está perto. De longe o prato fica à espera.
     *
     * @return se ele vai cozinhar
     */
    static boolean aim(ServerWorld world, VillagerEntity farmer, FarmerWork.Job job, WorkerStorage storage) {
        UUID colonyId = job.task.colonyId();
        long now = world.getTime();
        Colony colony = VillageColonyMod.COLONIES.find(colonyId).orElse(null);

        if (colony == null || now < NEXT.getOrDefault(colonyId, Long.MIN_VALUE)) {
            return false;
        }

        NEXT.put(colonyId, now + EVERY);
        PantrySearch.supply(world, colonyId, storage.chestPosition(), now);

        List<ColonyPos> chests = ColonyChests.ownFirst(world, colonyId, storage.chestPosition());
        ToIntFunction<String> free = freeIn(world, colony, chests);
        Map<String, Map.Entry<Integer, String>> missing = new HashMap<>();
        Dish chosen = null;
        double fullest = 1.0;

        for (Dish dish : KitchenMenu.DISHES) {
            double have = (double) ColonyChests.countIn(world, chests, itemOf(dish.item())) / dish.goal();

            if (have >= 1.0) {
                continue;
            }

            Plan plan = KitchenMenu.plan(dish, 1, free);
            plan.missing().forEach((item, amount) -> missing.merge(item, Map.entry(amount, dish.item()),
                    (known, more) -> known.getKey() >= more.getKey() ? known : more));

            if (plan.ready() && have < fullest && ChestDepositor.freeSpaceFor(world, storage.chestPosition(),
                    itemOf(dish.item())) >= dish.makes()) {
                chosen = dish;
                fullest = have;
            }
        }

        PantrySearch.update(world, colonyId, missing);
        WAITING.remove(farmer.getUuid());

        if (chosen == null) {
            SERVED.remove(farmer.getUuid());
            return false;
        }

        if (!farmer.getBlockPos().isWithinDistance(MinecraftTypeAdapter.toBlockPos(storage.chestPosition()), NEAR)) {
            SERVED.remove(farmer.getUuid());
            WAITING.put(farmer.getUuid(), chosen);
            return false;
        }

        start(farmer, job, storage, chosen, now);

        return true;
    }

    private static void start(VillagerEntity farmer, FarmerWork.Job job, WorkerStorage storage, Dish dish, long now) {
        COOKING.put(farmer.getUuid(), new Cooking(dish, now));
        DONE.remove(farmer.getUuid());
        job.target = MinecraftTypeAdapter.toBlockPos(storage.chestPosition());
        job.chore = FarmerWork.Chore.COOK;
        job.stalled = 0;
    }

    /** Sem nada na roça, ele volta ao baú para o prato que esperava. */
    static boolean aimWithNothingElse(VillagerEntity farmer, FarmerWork.Job job, WorkerStorage storage, long now) {
        Dish dish = WAITING.remove(farmer.getUuid());

        if (dish == null) {
            return false;
        }

        start(farmer, job, storage, dish, now);

        return true;
    }

    static boolean isCooking(UUID farmer) {
        return COOKING.containsKey(farmer);
    }

    /** Um tique de preparo, ao lado do baú; no último, o prato entra nele. */
    static void cook(ServerWorld world, VillagerEntity farmer, FarmerWork.Job job, WorkerStorage storage) {
        UUID id = farmer.getUuid();
        Cooking cooking = COOKING.get(id);

        if (cooking == null) {
            FarmerWork.release(id, job);
            return;
        }

        int done = DONE.merge(id, 1, Integer::sum);

        if (done % SWING_EVERY == 1) {
            farmer.swingHand(Hand.MAIN_HAND);
        }

        if (done >= COOK_TICKS) {
            serve(world, farmer, job, storage, cooking, done);
            FarmerWork.release(id, job);
        }
    }

    private static void serve(ServerWorld world, VillagerEntity farmer, FarmerWork.Job job, WorkerStorage storage,
            Cooking cooking, int worked) {
        UUID colonyId = job.task.colonyId();
        Colony colony = VillageColonyMod.COLONIES.find(colonyId).orElse(null);
        Dish dish = cooking.dish();
        ColonyPos own = storage.chestPosition();

        if (colony == null) {
            return;
        }

        List<ColonyPos> chests = ColonyChests.ownFirst(world, colonyId, own);
        Plan plan = KitchenMenu.plan(dish, 1, freeIn(world, colony, chests));

        // O estoque pode ter mudado durante o preparo: sem tudo, ou sem lugar, nada sai do baú.
        if (!plan.ready() || ChestDepositor.freeSpaceFor(world, own, itemOf(dish.item())) < dish.makes()) {
            FoodLog.add(colonyId, Kind.MISSING, dish.item(), plan.ready() ? "no room in the farmer's chest"
                    : "used by another job while cooking", 1, worked);
            return;
        }

        ItemStack served = new ItemStack(itemOf(dish.item()), dish.makes());

        for (Map.Entry<String, Integer> raw : plan.take().entrySet()) {
            int left = raw.getValue();

            for (Item item : itemsOf(raw.getKey())) {
                int taken = left > 0 ? ColonyChests.withdraw(world, chests, item, left) : 0;

                if (taken > 0 && raw.getKey().equals(KitchenMenu.ANY_FLOWER)) {
                    flavour(served, item);
                }
                left -= taken;
            }
        }

        plan.give().forEach((item, amount) -> ColonyChests.deposit(world, chests, itemOf(item), amount));

        if (served.getMaxCount() == 1 && served.getCount() == 1) {
            ChestDepositor.depositExact(world, own, served);
        } else {
            ChestDepositor.deposit(world, own, served.getItem(), served.getCount());
        }

        long ticks = Math.max(worked, world.getTime() - cooking.since());
        FoodLog.add(colonyId, Kind.COOKED, served.getItem(), farmer.getUuid().toString().substring(0, 8), dish.makes(), ticks);
        ActionJournal.action(farmer.getUuid(), "COOKED", dish.item(), dish.makes(), job.target, ticks + " ticks");
        VillageColonyMod.LOGGER.info("Farmer {} cooked {} {} in {} ticks rule=785",
                farmer.getUuid().toString().substring(0, 8), dish.makes(), dish.item(), ticks);
        WorkerStrikes.worked(farmer.getUuid(), job.task);

        // O prato seguinte sai já, enquanto ele está ao lado do baú.
        if (SERVED.merge(farmer.getUuid(), 1, Integer::sum) < COURSES) {
            NEXT.remove(colonyId);
        } else {
            SERVED.remove(farmer.getUuid());
        }
    }

    /** O ensopado suspeito leva o efeito da flor, como na bancada do jogo. */
    private static void flavour(ItemStack stew, Item flower) {
        SuspiciousStewIngredient ingredient = SuspiciousStewIngredient.of(flower);

        if (ingredient != null) {
            stew.set(DataComponentTypes.SUSPICIOUS_STEW_EFFECTS, ingredient.getStewEffects());
        }
    }

    /** Quanto de cada ingrediente a cozinha pode gastar: o que passa da reserva da roça, do rebanho e da obra aberta. */
    private static ToIntFunction<String> freeIn(ServerWorld world, Colony colony, List<ColonyPos> chests) {
        Map<Item, Integer> flock = ShepherdFlock.breedingFoodToKeep(world, colony);
        Map<String, Integer> known = new HashMap<>();

        return name -> known.computeIfAbsent(name, asked -> {
            int free = 0;

            for (Item item : itemsOf(asked)) {
                int kept = asked.equals("wheat") ? FarmerBakery.WHEAT_RESERVE : KitchenMenu.isGrown(asked) ? CROP_RESERVE : 0;
                int keep = Math.max(kept, flock.getOrDefault(item, 0)) + BuildReserve.buildNeedOf(colony, item);
                free += Math.max(0, ColonyChests.countIn(world, chests, item) - keep);
            }

            return free;
        });
    }

    private static List<Item> itemsOf(String name) {
        if (name.equals(KitchenMenu.ANY_PLANKS)) {
            return Registries.ITEM.stream().filter(item -> item.getDefaultStack().isIn(ItemTags.PLANKS)).toList();
        }
        if (name.equals(KitchenMenu.ANY_FLOWER)) {
            return Registries.ITEM.stream().filter(PantrySearch::isPotFlower).toList();
        }

        return List.of(itemOf(name));
    }

    static Item itemOf(String name) {
        return Registries.ITEM.get(Identifier.ofVanilla(name));
    }

    /**
     * Os pratos da ceia, com quantos adultos cada um serve, na ordem do cardápio.
     */
    static Map<Item, Integer> supper() {
        Map<Item, Integer> supper = new LinkedHashMap<>();
        KitchenMenu.served().forEach(dish -> supper.put(itemOf(dish.item()), dish.servings()));

        return supper;
    }

    /** O pote que volta de um prato comido, se há. */
    static boolean leavesABowl(Item eaten) {
        String name = Registries.ITEM.getId(eaten).getPath();

        return KitchenMenu.DISHES.stream().anyMatch(dish -> dish.item().equals(name) && dish.inABowl());
    }

    /** Ele não chegou ao baú, ou largou o serviço: o prato fica para outra vez. */
    static void drop(UUID farmer) {
        COOKING.remove(farmer);
        DONE.remove(farmer);
    }

    static void forget(UUID colonyId) {
        NEXT.remove(colonyId);
        PantrySearch.forget(colonyId);
    }

    static void clearAll() {
        COOKING.clear();
        WAITING.clear();
        SERVED.clear();
        DONE.clear();
        NEXT.clear();
    }
}
