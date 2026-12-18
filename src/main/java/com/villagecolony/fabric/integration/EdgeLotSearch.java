package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.integration.BuildSiteScanner.Footprint;
import com.villagecolony.fabric.integration.BuildSiteScanner.Site;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * O lote da borda da vila — Regra 411 (ADR-068). Procura primeiro na faixa da borda, da beira da caixa até
 * {@value #OUTSIDE} blocos para fora (a casa pode encostar na borda e sair dela); sem lote ali, anda para dentro, anel
 * por anel, até a metade do caminho para o centro, e nunca no centro. O lote fica sempre a {@value #GAP} blocos ou mais
 * de qualquer peça da vila (casa, rua, poço). Cada anel começa pelo ponto dado, o meio do lado escolhido.
 */
public final class EdgeLotSearch {

    /** Até quantos blocos para fora da caixa o lote pode ir. */
    public static final int OUTSIDE = 10;

    /** A folga mínima entre o lote e qualquer peça da vila. */
    public static final int GAP = 4;

    /** De quantos em quantos blocos os anéis da faixa da borda andam. */
    static final int BAND_STEP = 2;

    /** De quantos em quantos blocos os anéis de dentro andam. */
    static final int INWARD_STEP = 3;

    /** De quantas em quantas colunas cada anel é lido. */
    static final int PATH_STEP = 2;

    /** O teto de colunas de uma busca inteira: a fundação não trava o servidor. */
    static final int MAX_COLUMNS = 20_000;

    private EdgeLotSearch() {
    }

    /**
     * Os anéis, em blocos para fora da borda (negativo é para dentro): primeiro a faixa da borda, de 0 a
     * {@value #OUTSIDE}; depois para dentro, até a metade do caminho para o centro.
     */
    static List<Integer> rings(VillageBounds box) {
        List<Integer> rings = new ArrayList<>();

        for (int out = 0; out <= OUTSIDE; out += BAND_STEP) {
            rings.add(out);
        }

        for (int in = INWARD_STEP; in <= innermost(box); in += INWARD_STEP) {
            rings.add(-in);
        }

        return rings;
    }

    /** Até quantos blocos para dentro da borda a busca anda: metade do caminho até o centro, no lado mais curto. */
    static int innermost(VillageBounds box) {
        return Math.min(box.sizeX(), box.sizeZ()) / 4;
    }

    /** As colunas do anel {@code out} blocos para fora da borda, da mais perto de {@code start} para a mais longe. */
    static List<ColonyPos> path(VillageBounds box, int out, ColonyPos start) {
        int minX = box.minX() - out;
        int maxX = box.maxX() + out;
        int minZ = box.minZ() - out;
        int maxZ = box.maxZ() + out;
        List<ColonyPos> columns = new ArrayList<>();

        if (minX > maxX || minZ > maxZ) {
            return columns;
        }

        for (int x = minX; x <= maxX; x += PATH_STEP) {
            columns.add(new ColonyPos(x, start.y(), minZ));
            columns.add(new ColonyPos(x, start.y(), maxZ));
        }

        for (int z = minZ + PATH_STEP; z < maxZ; z += PATH_STEP) {
            columns.add(new ColonyPos(minX, start.y(), z));
            columns.add(new ColonyPos(maxX, start.y(), z));
        }

        columns.sort(Comparator.comparingLong(column -> flat(column, start)));
        return columns;
    }

    /** Se a pegada cabe na caixa crescida de {@value #OUTSIDE} blocos. */
    static boolean withinReach(VillageBounds box, ColonyPos origin, ColonyPos size) {
        return origin.x() >= box.minX() - OUTSIDE && origin.z() >= box.minZ() - OUTSIDE
                && origin.x() + size.x() - 1 <= box.maxX() + OUTSIDE
                && origin.z() + size.z() - 1 <= box.maxZ() + OUTSIDE;
    }

    /** Se a pegada entra no centro: o retângulo do meio, com metade do caminho até a borda de cada lado. */
    static boolean inCenter(VillageBounds box, ColonyPos origin, ColonyPos size) {
        int halfX = box.sizeX() / 4;
        int halfZ = box.sizeZ() / 4;

        return origin.x() <= box.centerX() + halfX && origin.x() + size.x() - 1 >= box.centerX() - halfX
                && origin.z() <= box.centerZ() + halfZ && origin.z() + size.z() - 1 >= box.centerZ() - halfZ;
    }

    /** O lote da borda; vazio quando nem a faixa da borda nem o caminho para dentro têm lugar. */
    public static Optional<Site> find(ServerWorld world, UUID colonyId, VillageBounds box, ColonyPos start,
                                      List<Footprint> footprints) {
        return find(world, colonyId, box, start, footprints, site -> true);
    }

    /** Aceita também a condição específica da construção antes de encerrar a busca. */
    public static Optional<Site> find(ServerWorld world, UUID colonyId, VillageBounds box, ColonyPos start,
                                      List<Footprint> footprints, Predicate<Site> accepts) {
        int columns = 0;

        for (int out : rings(box)) {
            for (ColonyPos column : path(box, out, start)) {
                if (++columns > MAX_COLUMNS) {
                    VillageColonyMod.LOGGER.info("VC_EDGE_LOT colony={}: stopped after {} columns at ring {}",
                            colonyId.toString().substring(0, 8), MAX_COLUMNS, out);
                    return Optional.empty();
                }

                Optional<Site> site = siteAround(world, colonyId, box, column, footprints, accepts);

                if (site.isPresent()) {
                    VillageColonyMod.LOGGER.info("VC_EDGE_LOT colony={}: lot at {} on ring {} after {} columns",
                            colonyId.toString().substring(0, 8), site.get().origin(), out, columns);
                    return site;
                }
            }
        }

        VillageColonyMod.LOGGER.info("VC_EDGE_LOT colony={}: no lot on the edge band nor inward ({} columns)",
                colonyId.toString().substring(0, 8), columns);
        return Optional.empty();
    }

    /** O lote com a porta virada para esta coluna de chão natural, dentro do alcance, fora do centro e com folga. */
    private static Optional<Site> siteAround(ServerWorld world, UUID colonyId, VillageBounds box, ColonyPos column,
                                             List<Footprint> footprints, Predicate<Site> accepts) {
        Optional<BlockPos> ground = LotGround.groundInColumn(world, column.x(), column.z(), column.y());

        // A água é substituível e a areia do fundo é chão natural: sem esta pergunta, a casa nascia no lago (Regra 519).
        if (ground.isEmpty() || !LotGround.isNaturalGround(world.getBlockState(ground.get()))
                || !world.getBlockState(ground.get().up()).isReplaceable()
                || !world.getFluidState(ground.get().up()).isEmpty()) {
            return Optional.empty();
        }

        int y = ground.get().getY();

        for (Footprint footprint : footprints) {
            Optional<Site> site = RoadsideSites.siteFor(world, colonyId, column.x(), column.z(), y, y,
                            footprint.size(), footprint.doorSide())
                    .filter(found -> withinReach(box, found.origin(), found.size()))
                    .filter(found -> !inCenter(box, found.origin(), found.size()))
                    .filter(found -> clearOfTheVillage(world, found))
                    .filter(found -> isDry(world, found))
                    .filter(accepts);

            if (site.isPresent()) {
                return site;
            }
        }

        return Optional.empty();
    }

    /** Se nenhuma coluna da pegada tem água no chão ou logo acima dele (Regra 519). */
    static boolean isDry(ServerWorld world, Site site) {
        for (BlockPos at : BlockPos.iterate(site.origin().x(), site.origin().y() - 1, site.origin().z(),
                site.origin().x() + site.size().x() - 1, site.origin().y() + 1, site.origin().z() + site.size().z() - 1)) {
            if (!world.getFluidState(at).isEmpty()) {
                return false;
            }
        }

        return true;
    }

    /** Se a pegada, crescida de {@value #GAP} blocos para os lados, não toca nenhuma peça da vila. */
    private static boolean clearOfTheVillage(ServerWorld world, Site site) {
        ColonyPos min = new ColonyPos(site.origin().x() - GAP, site.origin().y(), site.origin().z() - GAP);
        ColonyPos max = new ColonyPos(site.origin().x() + site.size().x() - 1 + GAP,
                site.origin().y() + site.size().y() - 1, site.origin().z() + site.size().z() - 1 + GAP);

        return !LotClearance.overlapsVillageStructure(world, min, max);
    }

    private static long flat(ColonyPos a, ColonyPos b) {
        long dx = (long) a.x() - b.x();
        long dz = (long) a.z() - b.z();
        return dx * dx + dz * dz;
    }
}
