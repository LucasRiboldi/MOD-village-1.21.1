package com.villagecolony.fabric.work;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.VillageGoods;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.DyeColor;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A lã guardada vira peça de lã — Regra 240 (autor, 2026-11-11, opção P5): o pastor sem tarefa, com mais de
 * {@value #KEEP} lãs nos baús, faz tapete (2 lãs dão 3) e tinge lã branca com o corante que a vila tiver.
 * Antes do tapete vêm a cama e o estandarte, um de cada cor (Regra 715), sem descer a tábua de {@value ValueGoods#KEEP_RAW}. A cor de cada
 * lote é sorteada entre as que dá para fazer agora; cada peça para na reserva da classe dela ({@link StockReserve},
 * Regra 340), e a lã nunca desce de
 * {@value #KEEP}. Entram as 16 cores ({@link VillageGoods}, Regra 715). Sem corante nos baús, só a cor da lã que o rebanho deu.
 */
final class ShepherdWoolGoods {

    /** A lã que fica guardada: abaixo disto o pastor não gasta. */
    static final int KEEP = 16;

    private static final int BED_WOOL = 3;

    private static final int BED_PLANKS = 3;

    private static final int BANNER_WOOL = 6;

    private ShepherdWoolGoods() {
    }

    /** O que um lote fez: o produto e quantos. */
    record Made(Item product, int count) {
    }

    /** Um lote sorteado entre os que dá para fazer; vazio quando a lã guardada não passa de {@value #KEEP}. */
    static Optional<Made> step(ServerWorld world, List<ColonyPos> chests, Random random) {
        int wool = 0;

        for (DyeColor color : DyeColor.values()) {
            wool += ColonyChests.countIn(world, chests, item(color, "wool"));
        }

        Optional<Made> single = bedOrBanner(world, chests, random, wool);

        if (single.isPresent()) {
            return single;
        }

        List<Runnable> lots = new ArrayList<>();
        List<Made> results = new ArrayList<>();
        Item white = item(DyeColor.WHITE, "wool");

        for (DyeColor color : DyeColor.values()) {
            Item fleece = item(color, "wool");
            Item carpet = item(color, "carpet");
            Item dye = item(color, "dye");

            if (!KeepLedger.below("wool", wool - 2, KEEP) && ColonyChests.countIn(world, chests, fleece) >= 2
                    && VillageGoods.mayCreate(carpet)
                    && ColonyChests.countIn(world, chests, carpet) < StockReserve.of(carpet)) {
                results.add(new Made(carpet, 3));
                lots.add(() -> {
                    ColonyChests.withdraw(world, chests, fleece, 2);
                    ColonyChests.deposit(world, chests, carpet, 3);
                });
            }

            if (color != DyeColor.WHITE && !KeepLedger.atMost("wool", wool, KEEP) && ColonyChests.countIn(world, chests, dye) > 0
                    && ColonyChests.countIn(world, chests, white) > 0 && VillageGoods.mayCreate(fleece)
                    && ColonyChests.countIn(world, chests, fleece) < StockReserve.of(fleece)) {
                results.add(new Made(fleece, 1));
                lots.add(() -> {
                    ColonyChests.withdraw(world, chests, white, 1);
                    ColonyChests.withdraw(world, chests, dye, 1);
                    ColonyChests.deposit(world, chests, fleece, 1);
                });
            }
        }

        if (lots.isEmpty()) {
            return Optional.empty();
        }

        int pick = random.nextInt(lots.size());

        lots.get(pick).run();

        return Optional.of(results.get(pick));
    }

    /** Uma cama (3 lãs e 3 tábuas) ou um estandarte (6 lãs e um graveto) da cor que falta, sorteado — Regra 715. */
    private static Optional<Made> bedOrBanner(ServerWorld world, List<ColonyPos> chests, Random random, int wool) {
        Optional<Item> planks = Registries.ITEM.stream().filter(item -> item.getDefaultStack().isIn(ItemTags.PLANKS))
                .filter(item -> ColonyChests.countIn(world, chests, item) >= ValueGoods.KEEP_RAW + BED_PLANKS).findFirst();
        boolean stick = ColonyChests.countIn(world, chests, Items.STICK) > 0;
        List<DyeColor> beds = new ArrayList<>();
        List<DyeColor> banners = new ArrayList<>();

        for (DyeColor color : DyeColor.values()) {
            int fleece = ColonyChests.countIn(world, chests, item(color, "wool"));

            if (planks.isPresent() && fleece >= BED_WOOL && wool - BED_WOOL >= KEEP && lacks(world, chests, item(color, "bed"))) {
                beds.add(color);
            }

            if (stick && fleece >= BANNER_WOOL && wool - BANNER_WOOL >= KEEP
                    && lacks(world, chests, item(color, "banner"))) {
                banners.add(color);
            }
        }

        if (beds.isEmpty() && banners.isEmpty()) {
            return Optional.empty();
        }

        int pick = random.nextInt(beds.size() + banners.size());
        boolean bed = pick < beds.size();
        DyeColor color = bed ? beds.get(pick) : banners.get(pick - beds.size());
        Item product = item(color, bed ? "bed" : "banner");

        if (ColonyChests.firstWithRoomFor(world, chests, product, 1).isEmpty()) {
            return Optional.empty();
        }

        ColonyChests.withdraw(world, chests, item(color, "wool"), bed ? BED_WOOL : BANNER_WOOL);
        ColonyChests.withdraw(world, chests, bed ? planks.orElseThrow() : Items.STICK, bed ? BED_PLANKS : 1);
        ColonyChests.deposit(world, chests, product, 1);

        return Optional.of(new Made(product, 1));
    }

    private static boolean lacks(ServerWorld world, List<ColonyPos> chests, Item product) {
        return VillageGoods.mayCreate(product) && ColonyChests.countIn(world, chests, product) < StockReserve.of(product);
    }

    /** O item desta cor: {@code red_wool}, {@code red_carpet}, {@code red_dye}. */
    static Item item(DyeColor color, String kind) {
        return Registries.ITEM.get(Identifier.ofVanilla(color.getName() + "_" + kind));
    }
}
