package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.MineHomeSiteSearch;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * A casa do lenhador na borda da vila — Regra 387 (autor 26-11, J4 🅱️ do jogo da 0.4.145 e K7 🅱️ do jogo da 0.4.148: "o
 * lenhador pede uma casa na borda da vila quando a árvore fica a mais de 30 blocos"). Quando a árvore em curso de um
 * lenhador fica a mais de {@value #FAR} blocos da cama dele, a vila guarda essa árvore; sem casa de morar a até
 * {@value #RADIUS} blocos do ponto da borda da caixa mais perto dela, a casa da vila é procurada em anéis a partir desse
 * ponto, como a do fazendeiro (Regra 382). O lenhador passa a dormir nela pela troca de cama da Regra 74.
 */
final class LumberjackHomePlans {

    /** A partir de quantos blocos da cama a árvore conta como longe. */
    static final int FAR = 30;

    /** Até onde do ponto da borda uma casa já serve ao lenhador. */
    static final int RADIUS = 20;

    /** Colônia → a última árvore longe da cama de um lenhador. */
    private static final Map<UUID, BlockPos> FAR_TREE = new HashMap<>();

    /** Colônia → a distância, em blocos, da árvore guardada até a cama do lenhador. */
    private static final Map<UUID, Integer> FAR_DISTANCE = new HashMap<>();

    /** Colônia → a última linha {@code VC_LUMBER_HOME} escrita: a linha só sai quando muda. */
    private static final Map<UUID, String> LAST_LINE = new HashMap<>();

    static {
        ServerMemory.register(LumberjackHomePlans.class, () -> {
            FAR_TREE.clear();
            FAR_DISTANCE.clear();
            LAST_LINE.clear();
        });
    }

    private LumberjackHomePlans() {
    }

    /** Olha a árvore em curso de cada lenhador: a longe da cama fica guardada; a perto apaga a guardada. */
    static void watch(ServerWorld world, Colony colony) {
        for (Worker worker : VillageColonyMod.WORKERS.ofColony(colony.id())) {
            LumberjackWork.Job job = LumberjackWork.JOBS.get(worker.villagerId());

            if (job == null || job.plan == null || !(world.getEntity(worker.villagerId()) instanceof VillagerEntity villager)) {
                continue;
            }

            ColonyPos bed = villager.getBrain().getOptionalRegisteredMemory(MemoryModuleType.HOME)
                    .map(home -> MinecraftTypeAdapter.toColonyPos(home.pos())).orElse(colony.center());
            BlockPos tree = job.plan.base();

            if (isFar(bed, MinecraftTypeAdapter.toColonyPos(tree))) {
                FAR_TREE.put(colony.id(), tree.toImmutable());
                FAR_DISTANCE.put(colony.id(), (int) Math.round(Math.hypot(tree.getX() - bed.x(), tree.getZ() - bed.z())));
            } else {
                FAR_TREE.remove(colony.id());
                FAR_DISTANCE.remove(colony.id());
            }
        }
    }

    /**
     * Escreve {@code VC_LUMBER_HOME} com a árvore longe, a distância até a cama, o ponto da borda e o desfecho da busca
     * da casa: {@code HOUSE_NEAR}, {@code NO_HOUSE_PLAN}, {@code SEARCHING}, {@code NO_LOT} ou {@code OPENED} — Regra 387.
     * Sem árvore longe não escreve; a mesma linha não sai duas vezes seguidas.
     */
    static void log(Colony colony, Optional<ColonyPos> edge, String outcome) {
        BlockPos tree = FAR_TREE.get(colony.id());

        if (tree == null) {
            LAST_LINE.remove(colony.id());
            return;
        }

        String line = line(MinecraftTypeAdapter.toColonyPos(tree), FAR_DISTANCE.getOrDefault(colony.id(), -1), edge, outcome);

        if (isNew(colony.id(), line)) {
            VillageColonyMod.LOGGER.info("VC_LUMBER_HOME version=1 colony={} {}",
                    colony.id().toString().substring(0, 8), line);
        }
    }

    /** O corpo da linha {@code VC_LUMBER_HOME}. */
    static String line(ColonyPos tree, int distance, Optional<ColonyPos> edge, String outcome) {
        return "tree=" + tree.x() + ", " + tree.y() + ", " + tree.z() + " bed_distance=" + distance
                + " edge=" + edge.map(at -> at.x() + ", " + at.y() + ", " + at.z()).orElse("none") + " outcome=" + outcome;
    }

    /** Se a linha difere da última escrita para esta colônia; guarda a nova. */
    static boolean isNew(UUID colonyId, String line) {
        return !line.equals(LAST_LINE.put(colonyId, line));
    }

    /** Se a árvore fica a mais de {@value #FAR} blocos da cama, na horizontal. */
    static boolean isFar(ColonyPos bed, ColonyPos tree) {
        long dx = (long) tree.x() - bed.x();
        long dz = (long) tree.z() - bed.z();

        return dx * dx + dz * dz > (long) FAR * FAR;
    }

    /** O ponto da borda da caixa mais perto da árvore guardada desta colônia. */
    static Optional<ColonyPos> edgeOf(Colony colony) {
        BlockPos tree = FAR_TREE.get(colony.id());

        if (tree == null || colony.bounds().isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(edgeToward(colony.bounds().get(), colony.center().y(), tree.getX(), tree.getZ()));
    }

    /** O ponto da borda da caixa mais perto de (x, z): de fora, o ponto preso à caixa; de dentro, o lado mais perto. */
    static ColonyPos edgeToward(VillageBounds box, int y, int x, int z) {
        int cx = Math.clamp(x, box.minX(), box.maxX());
        int cz = Math.clamp(z, box.minZ(), box.maxZ());

        if (cx != x || cz != z) {
            return new ColonyPos(cx, y, cz);
        }

        int west = x - box.minX();
        int east = box.maxX() - x;
        int north = z - box.minZ();
        int south = box.maxZ() - z;
        int nearest = Math.min(Math.min(west, east), Math.min(north, south));

        if (nearest == west) {
            return new ColonyPos(box.minX(), y, z);
        }

        if (nearest == east) {
            return new ColonyPos(box.maxX(), y, z);
        }

        return new ColonyPos(x, y, nearest == north ? box.minZ() : box.maxZ());
    }

    /** Se a vila deve a casa do lenhador: há ponto da borda e nenhuma casa a até {@value #RADIUS} dele. */
    static boolean isOwed(Optional<ColonyPos> edge, List<Building> buildings) {
        return edge.isPresent() && buildings.stream()
                .filter(building -> HousePlans.isHouse(building.blueprint()))
                .noneMatch(house -> gap(house, edge.get()) <= RADIUS);
    }

    /** A casa da vila, em anéis a partir do ponto da borda. */
    static MineHomeSiteSearch.Result findSite(ServerWorld world, Colony colony, ColonyPos edge, List<Blueprint> houses) {
        return MineHomeSiteSearch.find(world, colony.id(), edge, RADIUS, SiteOpening.footprintsFor(houses));
    }

    /** A folga, em blocos na horizontal, da caixa até o ponto: zero dentro dela. */
    private static int gap(Building box, ColonyPos at) {
        int dx = Math.max(0, Math.max(box.min().x() - at.x(), at.x() - box.max().x()));
        int dz = Math.max(0, Math.max(box.min().z() - at.z(), at.z() - box.max().z()));

        return Math.max(dx, dz);
    }
}
