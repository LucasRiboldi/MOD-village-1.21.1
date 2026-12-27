package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.coordination.TickSlices;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockBox;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * A releitura do plano de alturas, em pedaços — Regra 739, ADR-103. Quando uma obra abre ou termina, e a cada dia, o plano da vila
 * é lido de novo ({@link GradeReading}); até a leitura nova ficar pronta, uns tiques depois, a colônia trabalha com a que tem.
 *
 * <p>A volta da obra que abriu espera a leitura nova, que é a que conhece a obra ({@link #after}), e vai à altura dela também em
 * pedaços (Regra 616).
 */
final class GradeRefresh {

    /** Colunas em volta da obra que vão à altura do plano em cada pedaço. */
    static final int COLUMNS_PER_SLICE = 16;

    /** Quantas colunas de largura tem a faixa que cada pedaço limpa. */
    private static final int STRIP = 64;

    static {
        ServerMemory.register(GradeRefresh.class, GradeRefresh::clearAll);
    }

    /** O que a leitura viu da colônia: quantas construções e a obra aberta, que entra no plano já (Regra 364). */
    record Seen(int buildings, @Nullable ColonyPos open) {

        static Seen of(UUID colonyId) {
            return new Seen(VillageColonyMod.BUILDINGS.ofColony(colonyId).size(),
                    VillageColonyMod.CONSTRUCTIONS.openOf(colonyId).map(ConstructionProject::origin).orElse(null));
        }
    }

    /** Uma releitura aberta: as limpezas do chão, uma por pedaço, e depois as etapas da leitura. */
    private static final class Reading implements TickSlices.Work {
        private final ServerWorld world;
        private final Colony colony;
        private final Consumer<GradeSurvey.Survey> done;
        private int slice;
        private @Nullable GradeReading reading;

        Reading(ServerWorld world, Colony colony, Consumer<GradeSurvey.Survey> done) {
            this.world = world;
            this.colony = colony;
            this.done = done;
        }

        @Override
        public boolean advance() {
            if (READING.get(colony.id()) != this) {
                return true;
            }

            GradeReading open = reading;

            if (open == null) {
                if (!clean(world, colony, slice++)) {
                    reading = GradeReading.of(world, colony).orElse(null);

                    if (reading == null) {
                        READING.remove(colony.id());
                    }

                    return reading == null;
                }

                return false;
            }

            return open.step(0).map(survey -> {
                READING.remove(colony.id());
                done.accept(survey);

                return true;
            }).orElse(false);
        }
    }

    private static final Map<UUID, Reading> READING = new HashMap<>();

    /** Colônia → as áreas de obra que esperam a leitura nova. */
    private static final Map<UUID, List<BlockBox>> WAITING = new HashMap<>();

    private GradeRefresh() {
    }

    /**
     * O que sai ou entra no chão antes de o plano ler as alturas, uma limpeza por vez, em faixas de {@value #STRIP} colunas: o que
     * está solto (Regra 655), a poça pequena (Regra 723) e a boca de caverna perto das casas (Regra 737).
     *
     * @return se havia pedaço com este número
     */
    static boolean clean(ServerWorld world, Colony colony, int slice) {
        VillageBounds box = colony.bounds().orElse(null);

        if (box == null) {
            return false;
        }

        int strips = (box.maxX() - box.minX()) / STRIP + 1;
        int from = box.minX() + slice % strips * STRIP;
        VillageBounds strip = new VillageBounds(from, box.minY(), box.minZ(), Math.min(from + STRIP - 1, box.maxX()), box.maxY(),
                box.maxZ());

        switch (slice / strips) {
            case 0 -> GroundClutter.clear(world, colony, strip);
            case 1 -> SmallPonds.fill(world, colony, strip);
            case 2 -> CaveMouths.close(world, colony, strip);
            default -> {
                return false;
            }
        }

        return true;
    }

    /** Todas as limpezas de uma vez, para a primeira leitura da sessão. */
    static void cleanAll(ServerWorld world, Colony colony) {
        int slice = 0;

        while (clean(world, colony, slice)) {
            slice++;
        }
    }

    /** Se há uma leitura nova a caminho. */
    static boolean isReading(UUID colonyId) {
        return READING.containsKey(colonyId);
    }

    /** Começa a releitura, que entrega o plano novo a {@code done}; com uma já aberta, nada. */
    static void start(ServerWorld world, Colony colony, Consumer<GradeSurvey.Survey> done) {
        if (READING.containsKey(colony.id())) {
            return;
        }

        Reading reading = new Reading(world, colony, done);

        READING.put(colony.id(), reading);
        TickSlices.add("GradeReading", reading);
    }

    /** A obra com {@code margin} blocos em volta. */
    static BlockBox around(ConstructionProject project, int margin) {
        ColonyPos from = project.origin();
        ColonyPos size = project.blueprint().size();

        return new BlockBox(from.x() - margin, from.y(), from.z() - margin, from.x() + size.x() + margin - 1, from.y(),
                from.z() + size.z() + margin - 1);
    }

    /** As colunas da fila nesta área. */
    static Predicate<int[]> inside(BlockBox area) {
        return item -> item[0] >= area.getMinX() && item[0] <= area.getMaxX() && item[1] >= area.getMinZ() && item[1] <= area.getMaxZ();
    }

    /** Esta área vai à altura do plano quando a leitura nova chegar. */
    static void after(UUID colonyId, BlockBox area) {
        WAITING.computeIfAbsent(colonyId, ignored -> new ArrayList<>()).add(area);
    }

    /** As áreas que esperavam a leitura, tiradas da espera. */
    static List<BlockBox> takeWaiting(UUID colonyId) {
        List<BlockBox> areas = WAITING.remove(colonyId);

        return areas == null ? List.of() : areas;
    }

    static void forget(UUID colonyId) {
        READING.remove(colonyId);
        WAITING.remove(colonyId);
    }

    static void clearAll() {
        READING.clear();
        WAITING.clear();
    }
}
