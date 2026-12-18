package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.BenchPresence;
import com.villagecolony.fabric.integration.ColonyChests;
import net.minecraft.block.BlockState;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.item.DyeItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.DyeColor;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Duas passivas da bancada do pastor — Regra 535 (autor, 2026-12-18, revisão das bancadas, pastor B e C):
 * <ul>
 *   <li>o animal do rebanho solto a até {@link BenchPassives#FLOCK_REACH} da bancada, fora de todo curral e sem corda,
 *       anda até a frente do portão do curral da espécie dele; ali o portão abre, ele entra, e o portão fecha logo
 *       que ninguém está nele ({@link #GATE_OPEN_TICKS});</li>
 *   <li>a lã branca recolhida pela bancada sai na cor que falta à obra aberta, gastando um corante do baú por lã.</li>
 * </ul>
 */
final class ShepherdBench {

    static {
        ServerMemory.register(ShepherdBench.class, ShepherdBench::clearAll);
    }

    /** Quantos animais são guiados por passagem. */
    static final int GUIDED_PER_PASS = 4;

    /** Quanto o portão fica aberto, no mínimo, depois de aberto para um animal. */
    static final int GATE_OPEN_TICKS = 60;

    private static final Map<UUID, BlockPos> TARGETS = new HashMap<>();

    private static final Map<BlockPos, Long> OPEN_UNTIL = new HashMap<>();

    private ShepherdBench() {
    }

    /** Leva de volta ao curral os animais soltos perto da bancada do pastor (Regra 535). */
    static int guide(ServerWorld world, Colony colony) {
        closeGates(world);
        TARGETS.clear();

        List<BlockPos> benches = BenchPresence.of(world, colony, ProfessionType.SHEPHERD);

        if (benches.isEmpty()) {
            return 0;
        }

        List<ShepherdPens.Pen> pens = ShepherdPens.pensOf(world, colony);

        if (pens.isEmpty()) {
            return 0;
        }

        int guided = 0;

        for (BlockPos bench : benches) {
            for (AnimalEntity animal : world.getEntitiesByClass(AnimalEntity.class,
                    new Box(bench).expand(BenchPassives.FLOCK_REACH),
                    animal -> animal.isAlive() && !animal.isLeashed() && ShepherdFlock.SPECIES.contains(animal.getType())
                            && pens.stream().noneMatch(pen -> pen.reach().contains(animal.getBlockPos())))) {
                if (guided >= GUIDED_PER_PASS) {
                    return guided;
                }

                Optional<ShepherdPens.Pen> pen = ShepherdPens.forSpecies(
                        world, colony, animal.getType(), animal.getBlockPos(), null, false);

                if (pen.isPresent()) {
                    step(world, animal, pen.get());
                    guided++;
                }
            }
        }

        return guided;
    }

    /** Um passo da volta: até a frente do portão; na frente dele, o portão abre e ele vai para dentro. */
    static void step(ServerWorld world, AnimalEntity animal, ShepherdPens.Pen pen) {
        BlockPos at = animal.getBlockPos();
        BlockPos target = pen.outside();

        if (at.equals(pen.gate()) || at.isWithinDistance(pen.outside(), 1.5)) {
            open(world, pen.gate());
            target = pen.inside();
        }

        TARGETS.put(animal.getUuid(), target.toImmutable());
        animal.getNavigation().startMovingTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 1.0);
    }

    /** Para onde este animal está sendo levado. */
    static Optional<BlockPos> targetOf(AnimalEntity animal) {
        return Optional.ofNullable(TARGETS.get(animal.getUuid()));
    }

    private static void open(ServerWorld world, BlockPos gate) {
        BlockState state = world.getBlockState(gate);

        if (state.getBlock() instanceof FenceGateBlock && !state.get(FenceGateBlock.OPEN)) {
            world.setBlockState(gate, state.with(FenceGateBlock.OPEN, true));
            OPEN_UNTIL.put(gate.toImmutable(), world.getTime() + GATE_OPEN_TICKS);
        }
    }

    /** Fecha o portão aberto para um animal, passado o prazo e sem ninguém nele. */
    static void closeGates(ServerWorld world) {
        OPEN_UNTIL.entrySet().removeIf(entry -> {
            BlockPos gate = entry.getKey();

            if (entry.getValue() > world.getTime() || !world.isChunkLoaded(gate)
                    || !world.getEntitiesByClass(LivingEntity.class, new Box(gate), LivingEntity::isAlive).isEmpty()) {
                return !world.isChunkLoaded(gate);
            }

            BlockState state = world.getBlockState(gate);

            if (state.getBlock() instanceof FenceGateBlock && state.get(FenceGateBlock.OPEN)) {
                world.setBlockState(gate, state.with(FenceGateBlock.OPEN, false));
            }

            return true;
        });
    }

    /** A lã colorida que falta à obra aberta da vila, além do que já está nos baús. */
    static Map<Item, Integer> missingWool(ServerWorld world, Colony colony, List<ColonyPos> chests) {
        Map<Item, Integer> missing = new LinkedHashMap<>();

        VillageColonyMod.CONSTRUCTIONS.openOf(colony.id()).ifPresent(project -> {
            for (Map.Entry<ResourceId, Integer> need : project.remainingMaterials().entrySet()) {
                MinecraftTypeAdapter.toBlock(need.getKey()).map(net.minecraft.block.Block::asItem)
                        .filter(item -> item.getDefaultStack().isIn(ItemTags.WOOL))
                        .ifPresent(wool -> {
                            int lacking = need.getValue() - ColonyChests.countIn(world, chests, wool);

                            if (lacking > 0) {
                                missing.put(wool, lacking);
                            }
                        });
            }
        });

        return missing;
    }

    /**
     * Tinge a lã branca recolhida na cor que falta, com um corante do baú por lã; a colorida vai aos baús.
     *
     * @return quantas lãs brancas sobram
     */
    static int dyeInto(ServerWorld world, List<ColonyPos> chests, Map<Item, Integer> missing, int white) {
        int left = white;

        for (DyeColor color : DyeColor.values()) {
            Item wool = Registries.ITEM.get(Identifier.ofVanilla(color.getName() + "_wool"));
            int wanted = Math.min(missing.getOrDefault(wool, 0), left);

            if (color == DyeColor.WHITE || wanted <= 0) {
                continue;
            }

            Item dye = DyeItem.byColor(color);
            int dyes = ColonyChests.withdraw(world, chests, dye, wanted);

            if (dyes == 0) {
                continue;
            }

            int unplaced = ColonyChests.deposit(world, chests, wool, dyes);

            if (unplaced > 0) {
                ColonyChests.deposit(world, chests, dye, unplaced);
            }

            left -= dyes - unplaced;
        }

        return left;
    }

    static void clearAll() {
        TARGETS.clear();
        OPEN_UNTIL.clear();
    }
}
