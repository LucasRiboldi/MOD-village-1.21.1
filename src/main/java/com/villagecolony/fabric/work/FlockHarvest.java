package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ColonyChests;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * O pastor colhe couro e carne do excedente do rebanho — decisão do autor, 2026-10-14.
 *
 * <p>Abate a sobra que o pastor alcança, a começar pela espécie que mais sobra (Regra 676). Cada curral mantém quatro
 * adultos da espécie depois do abate (Regra 380). Quem leva o pastor até lá é a {@link ShepherdCull}.
 *
 * <p>O drop de cada espécie é depositado direto no baú (o padrão da tosquia em
 * {@link ShepherdWork}, não a loot table caindo no chão), e a <b>carne crua é assada</b>
 * ({@link MeatGoal#roast}, Regra 629, sem combustível — como o fundidor). O ovo a
 * galinha já larga no chão sozinha (Vanilla); quem o recolhe é a coleta do chão, não esta classe.
 */
public final class FlockHarvest {

    /** Quanto de cada item fica sempre guardado no baú antes de cozinhar/processar o excedente. */
    static final int ITEM_KEEP = 16;

    /** O drop que cada espécie rende ao ser abatida (média Vanilla, depositado direto). */
    private static final Map<EntityType<?>, List<ItemStack>> DROPS = Map.of(
            EntityType.COW, List.of(new ItemStack(Items.LEATHER, 1), new ItemStack(Items.BEEF, 2)),
            EntityType.PIG, List.of(new ItemStack(Items.PORKCHOP, 2)),
            EntityType.SHEEP, List.of(new ItemStack(Items.MUTTON, 2)),
            EntityType.CHICKEN, List.of(new ItemStack(Items.CHICKEN, 1), new ItemStack(Items.FEATHER, 1)),
            EntityType.RABBIT, List.of(new ItemStack(Items.RABBIT, 1), new ItemStack(Items.RABBIT_HIDE, 1)),
            EntityType.MOOSHROOM, List.of(new ItemStack(Items.LEATHER, 1), new ItemStack(Items.BEEF, 2)));

    private FlockHarvest() {
    }

    /** Nenhum abate da espécie com menos adultos que isto, seja qual for a meta (Regra 380). */
    static final int MIN_BEFORE_HARVEST = 4;

    /** Quantos adultos excedem a meta de criação da espécie, com o piso de {@value #MIN_BEFORE_HARVEST} (Regra 380). */
    static int surplus(int adults, int target) {
        return Math.max(0, adults - Math.max(target, MIN_BEFORE_HARVEST));
    }

    /** Um curral com adultos de uma espécie acima da reserva, e quantos sobram nele. */
    record Surplus(EntityType<? extends AnimalEntity> species, PenFlock.Stock stock, int count, int target) {
    }

    /** As sobras da vila, da espécie que mais sobra para a que menos sobra e, nela, do curral mais cheio (Regra 676). */
    static List<Surplus> surplusOf(PenFlock flock, Map<EntityType<?>, Integer> targets) {
        List<Surplus> found = new ArrayList<>();
        Map<EntityType<?>, Integer> bySpecies = new HashMap<>();

        for (var species : ShepherdFlock.LIVESTOCK) {
            int target = targets.getOrDefault(species, ShepherdFlock.FLOCK_TARGET);

            for (PenFlock.Stock stock : flock.pens()) {
                int count = surplus(stock.adults(species).size(), target);

                if (count > 0 && DROPS.containsKey(species)) {
                    found.add(new Surplus(species, stock, count, target));
                    bySpecies.merge(species, count, Integer::sum);
                }
            }
        }

        found.sort(Comparator.comparingInt((Surplus each) -> bySpecies.get(each.species()))
                .thenComparingInt(Surplus::count).reversed());
        return found;
    }

    /**
     * Abate toda a sobra que um pastor alcança agora e guarda os produtos no baú (Regra 676).
     *
     * @return se algum animal foi abatido
     */
    static boolean step(ServerWorld world, Colony colony, PenFlock flock, List<ColonyPos> chests,
            Map<EntityType<?>, Integer> targets) {
        if (!ShepherdFlock.hasShepherd(colony)) {
            return false;
        }

        boolean butchered = false;

        for (Surplus surplus : surplusOf(flock, targets)) {
            int left = surplus.count();

            for (AnimalEntity victim : surplus.stock().adults(surplus.species())) {
                var shepherd = left > 0 && canButcher(world, victim)
                        ? ShepherdFlock.nearbyShepherd(world, colony, victim) : null;

                if (shepherd != null) {
                    butcher(world, colony, flock, surplus, victim, shepherd.getUuid(), chests, --left);
                    butchered = true;
                }
            }
        }

        if (butchered) {
            MeatGoal.roast(world, colony, chests);
        }

        return butchered;
    }

    /** Abate este animal; {@code left} é quanto ainda sobra no curral depois dele. */
    private static void butcher(ServerWorld world, Colony colony, PenFlock flock, Surplus surplus, AnimalEntity victim,
            UUID shepherd, List<ColonyPos> chests, int left) {
        EntityType<?> species = surplus.species();
        int kept = Math.max(surplus.target(), MIN_BEFORE_HARVEST) + left;
        long alive = flock.adults(species).stream().filter(AnimalEntity::isAlive).count();

        depositDrops(world, colony, species, chests, shepherd);
        victim.kill();
        VillageColonyMod.LOGGER.info(
                "VC_FLOCK_HARVEST version=2 colony={} animal={} species={} gate={} at={} "
                        + "adults={} adults_after={} target={} pen_adults={} pen_adults_after={} "
                        + "young={} pen_young={} in_pen=true",
                colony.id().toString().substring(0, 8), victim.getUuid(), species.getUntranslatedName(),
                surplus.stock().pen().gate().toShortString(), victim.getBlockPos().toShortString(),
                alive, alive - 1, surplus.target(), kept + 1, kept,
                flock.young(species), surplus.stock().young(species));
    }

    /** Regra 299: poupa animais em condução, abrigados ou já selecionados para reprodução. */
    static boolean canButcher(ServerWorld world, AnimalEntity animal) {
        return !animal.isInLove()
                && !(animal.getLeashHolder() instanceof net.minecraft.entity.passive.VillagerEntity)
                && !ShepherdHerding.isHerded(animal.getUuid())
                && !HerdCandidates.sheltersAnimal(world, animal.getBlockPos());
    }

    private static void depositDrops(ServerWorld world, Colony colony, EntityType<?> species, List<ColonyPos> chests,
            UUID shepherd) {
        for (ItemStack drop : DROPS.getOrDefault(species, List.of())) {
            int count = BenchYield.butchered(world, colony, drop.getItem(), drop.getCount()); // bancada do pastor, Regra 132
            deposit(world, chests, drop.getItem(), count);
            ActionJournal.action(shepherd, "BUTCHERED", ActionJournal.idOf(drop.getItem()), count, null, "");
        }
    }

    private static void deposit(ServerWorld world, List<ColonyPos> chests, Item item, int amount) {
        int left = amount;

        for (ColonyPos chest : chests) {
            if (left <= 0) {
                return;
            }

            left = ChestDepositor.deposit(world, chest, item, left);
        }
    }
}
