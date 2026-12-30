package com.villagecolony.fabric.work;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.coordination.WorkClock;
import com.villagecolony.core.telemetry.model.FoodBook;
import com.villagecolony.core.telemetry.model.FoodBook.Kind;
import com.villagecolony.core.telemetry.model.FoodBook.Row;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.world.ColonyDay;
import com.villagecolony.fabric.world.TickCost;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * O registro de comida — Regra 787: o que a vila colheu, cozinhou, comeu, procurou e não achou, com a quantidade, o tempo e o
 * motivo. A cada cinco minutos, e ao fechar o mundo, cada fato sai numa linha {@code VC_FOOD} do log e num registro do arquivo
 * do dia, em {@code <mundo>/villagecolony/food/}. {@code scripts/food_report.py} resume os dois.
 */
public final class FoodLog {

    static {
        ServerMemory.register(FoodLog.class, FoodLog::clearAll);
    }

    /** Cinco minutos, o passo do {@code VC_TIME}. */
    static final long EVERY = 6_000;

    private static final Map<UUID, FoodBook> BOOKS = new HashMap<>();

    private FoodLog() {
    }

    public static void register() {
        TickCost.onServerTick(FoodLog.class, server -> {
            if (server.getTicks() % EVERY == EVERY / 3) {
                write(server.getOverworld());
            }
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> write(server.getOverworld()));
    }

    static void add(UUID colonyId, Kind kind, Item item, String detail, int amount, long ticks) {
        add(colonyId, kind, Registries.ITEM.getId(item).getPath(), detail, amount, ticks);
    }

    /**
     * Anota um fato.
     *
     * @param detail de onde veio, quem fez ou por que faltou
     * @param ticks quanto tempo levou; zero para o que não se mede
     */
    static void add(UUID colonyId, Kind kind, String item, String detail, int amount, long ticks) {
        BOOKS.computeIfAbsent(colonyId, id -> new FoodBook()).add(kind, item, detail, amount, ticks);
    }

    static List<Row> peek(UUID colonyId) {
        FoodBook book = BOOKS.get(colonyId);

        return book == null ? List.of() : book.rows();
    }

    /** Escreve o que cada vila anotou desde a última vez. */
    static void write(ServerWorld world) {
        long day = Math.floorDiv(ColonyDay.time(world), (long) WorkClock.DAY);

        BOOKS.forEach((colonyId, book) -> {
            List<Row> rows = book.take();

            if (rows.isEmpty()) {
                return;
            }

            String colony = colonyId.toString().substring(0, 8);
            JsonArray facts = new JsonArray();

            for (Row row : rows) {
                VillageColonyMod.LOGGER.info("VC_FOOD version=1 colony={} day={} kind={} item={} times={} amount={} ticks={}"
                        + " detail=\"{}\"", colony, day, row.kind(), row.item(), row.times(), row.amount(), row.ticks(), row.detail());
                JsonObject fact = new JsonObject();
                fact.addProperty("kind", row.kind().name());
                fact.addProperty("item", row.item());
                fact.addProperty("times", row.times());
                fact.addProperty("amount", row.amount());
                fact.addProperty("ticks", row.ticks());
                fact.addProperty("detail", row.detail());
                facts.add(fact);
            }

            JsonObject record = new JsonObject();
            record.addProperty("version", 1);
            record.addProperty("mod", ColonyState.version());
            record.addProperty("tick", world.getTime());
            record.addProperty("day", day);
            record.addProperty("colony", colony);
            record.add("facts", facts);
            AnalyticsLog.append(world, "food", record);
        });
    }

    static void forget(UUID colonyId) {
        BOOKS.remove(colonyId);
    }

    static void clearAll() {
        BOOKS.clear();
    }
}
