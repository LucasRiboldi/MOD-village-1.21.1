package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.FreeGround;
import com.villagecolony.core.coordination.VillageExpansion;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.BuildSiteScanner.Footprint;
import com.villagecolony.fabric.integration.BuildSiteScanner.Site;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * A busca de lote pelo mapa de zonas livres — Regra 415 (ADR-071). Em vez de testar a beira de cada rua, a busca pega
 * no mapa só os retângulos inteiros livres — sem linha do grafo, sem estrutura nem a folga dela, sem água — com a porta
 * virada para uma rua a até {@value #MAX_SETBACK} blocos por chão livre, e confere no mundo os
 * {@value #TRIES} melhores, do centro para fora ({@link LotLevel#flatGroundAt}). Sem mapa pronto ou sem lote nele, a
 * busca pela rua continua (Regra 17).
 */
final class FreeZoneSearch {

    /** O recuo máximo da rua, o mesmo da busca pela beira ({@link RoadsideSites#SETBACKS}). */
    static final int MAX_SETBACK = 3;

    /** O desnível máximo dentro do retângulo para ele ser candidato; o resto é com a terraplanagem. */
    static final int MAX_SPREAD = 3;

    /** Quantos candidatos o mundo confere por busca. */
    static final int TRIES = 16;

    private FreeZoneSearch() {
    }

    /** O melhor lote livre do mapa, conferido no mundo; vazio sem mapa ou sem lote. */
    static Optional<Site> find(ServerWorld world, UUID colonyId, BlockPos from, List<Footprint> footprints) {
        Optional<Colony> colony = VillageColonyMod.COLONIES.find(colonyId);

        if (colony.isEmpty()) {
            return Optional.empty();
        }

        Optional<FreeGround> map = FreeZoneMap.ready(world, colony.get());

        return map.isEmpty() ? Optional.empty() : find(world, colony.get(), map.get(), from, footprints);
    }

    /** O mesmo, sobre um mapa já pronto. */
    static Optional<Site> find(ServerWorld world, Colony colony, FreeGround map, BlockPos from,
                               List<Footprint> footprints) {
        UUID colonyId = colony.id();
        List<Choice> choices = new ArrayList<>();

        for (Footprint footprint : footprints) {
            Side door = MinecraftTypeAdapter.toSide(footprint.doorSide());

            for (FreeGround.Candidate candidate : map.candidates(footprint.size().x(), footprint.size().z(), door,
                    MAX_SETBACK, MAX_SPREAD, from.getX(), from.getZ(), TRIES)) {
                if (footprint.location().test(new ColonyPos(candidate.originX(), from.getY(), candidate.originZ()),
                        footprint.size()) && allowedThisTurn(colonyId, colony.bounds(), candidate)) {
                    choices.add(new Choice(footprint, candidate));
                }
            }
        }

        if (choices.isEmpty()) {
            return Optional.empty();
        }

        choices.sort(Comparator.comparingDouble(choice -> choice.candidate().score()));
        LotJournal.searching(colonyId, LotJournal.Search.FREE_MAP, from.getX(), from.getZ());

        for (Choice choice : choices.subList(0, Math.min(TRIES, choices.size()))) {
            Optional<Site> site = siteOf(world, colonyId, from, choice);

            if (site.isPresent()) {
                VillageColonyMod.LOGGER.info("VC_FREE_MAP colony={} lot={},{} size={}x{} door={} setback={}"
                                + " candidates={} rule=415", colonyId.toString().substring(0, 8),
                        choice.candidate().originX(), choice.candidate().originZ(), choice.candidate().sizeX(),
                        choice.candidate().sizeZ(), choice.candidate().door(), choice.candidate().setback(),
                        choices.size());
                return site;
            }
        }

        return Optional.empty();
    }

    private record Choice(Footprint footprint, FreeGround.Candidate candidate) {
    }

    /** Na vez da borda, só o lote cuja rua cai na faixa da borda (Regra 56), como na busca pela beira. */
    private static boolean allowedThisTurn(UUID colonyId, Optional<VillageBounds> box, FreeGround.Candidate candidate) {
        return !VillageExpansion.isEdgeTurn(colonyId) || box.isEmpty()
                || VillageExpansion.allowsLotAt(colonyId, box.get(), candidate.roadX(), candidate.roadZ());
    }

    /** O candidato conferido no mundo: a rua de verdade, o caminho de chão até ela e o lote ({@link LotLevel}). */
    private static Optional<Site> siteOf(ServerWorld world, UUID colonyId, BlockPos from, Choice choice) {
        FreeGround.Candidate candidate = choice.candidate();
        Optional<BlockPos> road = RoadsideSites.roadGroundAt(world, colonyId, candidate.roadX(), candidate.roadZ(),
                from.getY());

        if (road.isEmpty() || !RoadIndex.isRoadArea(world, colonyId, road.get())) {
            return Optional.empty();
        }

        int roadY = road.get().getY();
        List<ColonyPos> path = new ArrayList<>();
        Side door = candidate.door();

        // Da rua para o lote: o passo 1 encosta na rua, como em RoadsideSites.
        for (int step = 1; step <= candidate.setback(); step++) {
            int x = candidate.roadX() - door.offsetX() * step;
            int z = candidate.roadZ() - door.offsetZ() * step;
            Optional<BlockPos> ground = LotGround.groundInColumn(world, x, z, roadY);

            if (ground.isEmpty() || Math.abs(ground.get().getY() - roadY) > 1
                    || !LotGround.isNaturalGround(world.getBlockState(ground.get()))
                    || !world.getBlockState(ground.get().up()).isReplaceable()
                    || BlockProtection.isColonyBuilt(ground.get())) {
                return Optional.empty();
            }

            path.add(MinecraftTypeAdapter.toColonyPos(ground.get()));
        }

        ColonyPos size = choice.footprint().size();
        Optional<Integer> floor = LotLevel.flatGroundAt(world, colonyId, candidate.originX(), candidate.originZ(),
                roadY, roadY, size);

        return floor.map(y -> new Site(new ColonyPos(candidate.originX(), y, candidate.originZ()),
                choice.footprint().doorSide(), size, path));
    }
}
