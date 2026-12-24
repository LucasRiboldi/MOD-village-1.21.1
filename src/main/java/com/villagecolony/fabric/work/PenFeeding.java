package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.CropPatch;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A comida do curral grande — Regra 461. Na ronda do dia (Regra 329), em cada curral grande, o pastor colhe o trigo
 * maduro do chão de dentro e replanta no mesmo lugar, e semeia a terra arada vazia. Depois dá comida a todo filhote de
 * dentro, que cresce, e a um par de adultos de cada espécie abaixo da meta do curral (Regra 380), que procria; adulto
 * de espécie já na meta não come. A comida sai primeiro do que ele colheu e depois dos baús da vila; o que sobra da
 * colheita vai para o baú, e sem lugar no baú fica no chão da porteira. Uma linha {@code VC_PEN_FEED} por curral.
 *
 * <p>A comida é dada da frente da porteira, onde a ronda para: a Regra 68 (pastor a até cinco blocos do animal) vale
 * para a cria ao longo do dia, e não para esta volta diária.
 */
final class PenFeeding {

    /** O que a colheita de um pé de trigo maduro dá: um trigo e uma semente, além da que volta para a terra. */
    static final int WHEAT_PER_CROP = 1;
    static final int SEEDS_PER_CROP = 1;

    /** O resultado da volta num curral, para o log e para o teste. */
    record Fed(int harvested, int sown, int young, int bred, int fromPen, int fromChests) {
    }

    private PenFeeding() {
    }

    /** Colhe, replanta e dá a comida do dia neste curral grande. */
    static Fed feed(ServerWorld world, UUID colonyId, ShepherdPens.Pen pen, List<ColonyPos> chests) {
        Box area = ShepherdPens.areaOf(pen).expand(0, 1, 0);
        Map<Item, Integer> pool = new LinkedHashMap<>();
        int[] crops = tendCrops(world, area, pool, chests);
        Counter counter = new Counter(pool, world, chests);
        int young = 0;
        int bred = 0;
        Map<EntityType<?>, List<AnimalEntity>> bySpecies = new LinkedHashMap<>();

        for (AnimalEntity animal : world.getEntitiesByClass(AnimalEntity.class, area,
                animal -> animal.isAlive() && PenFlock.isLivestock(animal))) {
            bySpecies.computeIfAbsent(animal.getType(), type -> new ArrayList<>()).add(animal);
        }

        for (List<AnimalEntity> animals : bySpecies.values()) {
            List<Item> foods = ShepherdFlock.foodOf(animals.get(0).getType(), animals.get(0));

            for (AnimalEntity baby : animals.stream().filter(PassiveEntity::isBaby).toList()) {
                if (counter.take(foods, 1)) {
                    baby.growUp(PassiveEntity.toGrowUpAge(-baby.getBreedingAge()), true);
                    young++;
                }
            }

            List<AnimalEntity> adults = animals.stream().filter(animal -> !animal.isBaby()).toList();
            List<AnimalEntity> ready = adults.stream()
                    .filter(animal -> animal.getBreedingAge() == 0 && !animal.isInLove()).toList();

            if (adults.size() < ShepherdFlock.FLOCK_TARGET && ready.size() >= 2
                    && counter.take(foods, ShepherdFlock.PAIR_FOOD)) {
                ready.get(0).lovePlayer(null);
                ready.get(1).lovePlayer(null);
                bred++;
            }
        }

        int left = putAway(world, pen, pool, chests);
        Fed fed = new Fed(crops[0], crops[1], young, bred, counter.fromPen, counter.fromChests);

        VillageColonyMod.LOGGER.info(
                "VC_PEN_FEED version=1 colony={} pen={} harvested={} sown={} young={} bred={} from_pen={} from_chests={} left_on_ground={}",
                colonyId.toString().substring(0, 8), pen.gate().toShortString().replace(" ", ""), fed.harvested(),
                fed.sown(), young, bred, fed.fromPen(), fed.fromChests(), left);

        return fed;
    }

    /**
     * Colhe o trigo maduro e replanta no mesmo lugar; semeia a terra arada vazia com a semente colhida ou do baú.
     *
     * @return {colhidos, semeados}
     */
    private static int[] tendCrops(ServerWorld world, Box area, Map<Item, Integer> pool, List<ColonyPos> chests) {
        int harvested = 0;
        int sown = 0;
        List<BlockPos> bare = new ArrayList<>();

        for (BlockPos at : BlockPos.iterate((int) area.minX, (int) area.minY, (int) area.minZ,
                (int) area.maxX - 1, (int) area.maxY - 1, (int) area.maxZ - 1)) {
            if (!world.isChunkLoaded(at)) {
                continue;
            }

            BlockState state = world.getBlockState(at);

            if (state.isOf(Blocks.WHEAT) && state.getBlock() instanceof CropBlock crop && crop.isMature(state)) {
                world.setBlockState(at, crop.withAge(0));
                pool.merge(Items.WHEAT, WHEAT_PER_CROP, Integer::sum);
                pool.merge(Items.WHEAT_SEEDS, SEEDS_PER_CROP, Integer::sum);
                harvested++;
            } else if (state.isAir() && world.getBlockState(at.down()).isOf(Blocks.FARMLAND)) {
                bare.add(at.toImmutable());
            }
        }

        for (BlockPos at : bare) {
            boolean seed = pool.getOrDefault(Items.WHEAT_SEEDS, 0) > 0;

            if (seed) {
                pool.merge(Items.WHEAT_SEEDS, -1, Integer::sum);
            } else if (ColonyChests.withdraw(world, chests, Items.WHEAT_SEEDS, 1) != 1) {
                continue;
            }

            world.setBlockState(at, Blocks.WHEAT.getDefaultState());
            sown++;
        }

        return new int[] {harvested, sown};
    }

    /** O que sobrou da colheita vai para o baú; sem lugar, fica no chão da porteira. @return quantos ficaram no chão */
    private static int putAway(ServerWorld world, ShepherdPens.Pen pen, Map<Item, Integer> pool, List<ColonyPos> chests) {
        int onGround = 0;

        for (Map.Entry<Item, Integer> entry : pool.entrySet()) {
            int left = entry.getValue() <= 0 ? 0 : ColonyChests.deposit(world, chests, entry.getKey(), entry.getValue());

            if (left > 0) {
                Block.dropStack(world, pen.outside(), new ItemStack(entry.getKey(), left));
                onGround += left;
            }
        }

        return onGround;
    }

    /** A comida da volta: primeiro a colhida no curral, depois a dos baús. */
    private static final class Counter {
        private final Map<Item, Integer> pool;
        private final ServerWorld world;
        private final List<ColonyPos> chests;
        int fromPen;
        int fromChests;

        Counter(Map<Item, Integer> pool, ServerWorld world, List<ColonyPos> chests) {
            this.pool = pool;
            this.world = world;
            this.chests = chests;
        }

        /** Tira {@code amount} de uma comida que a espécie aceita; nada sai se nenhuma basta. */
        boolean take(List<Item> foods, int amount) {
            for (Item food : foods) {
                if (pool.getOrDefault(food, 0) >= amount) {
                    pool.merge(food, -amount, Integer::sum);
                    fromPen += amount;
                    return true;
                }
            }

            for (Item food : foods) {
                int keep = CropPatch.isSeed(food) ? ShepherdFlock.SEEDS_FOR_SOWING : 0;

                if (ColonyChests.countIn(world, chests, food) - amount >= keep
                        && ColonyChests.withdraw(world, chests, food, amount) == amount) {
                    fromChests += amount;
                    return true;
                }
            }

            return false;
        }
    }
}
