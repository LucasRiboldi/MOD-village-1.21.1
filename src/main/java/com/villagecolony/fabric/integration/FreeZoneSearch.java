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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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

        if (map.isEmpty()) {
            FreeZoneMap.reportSearch(world, colonyId, "pending", 0, 0, 0);
            return Optional.empty();
        }

        return find(world, colony.get(), map.get(), from, footprints);
    }

    /** O mesmo, sobre um mapa já pronto. */
    static Optional<Site> find(ServerWorld world, Colony colony, FreeGround map, BlockPos from,
                               List<Footprint> footprints) {
        UUID colonyId = colony.id();
        Map<Shape, List<Footprint>> shapes = new LinkedHashMap<>();
        for (Footprint footprint : footprints) {
            Shape shape = new Shape(footprint.size().x(), footprint.size().z(),
                    MinecraftTypeAdapter.toSide(footprint.doorSide()));
            shapes.computeIfAbsent(shape, ignored -> new ArrayList<>()).add(footprint);
        }

        List<Choice> choices = new ArrayList<>();
        Optional<VillageBounds> bounds = colony.bounds();
        shapes.forEach((shape, plans) -> {
            List<FreeGround.Candidate> candidates = map.candidates(shape.width(), shape.depth(), shape.door(),
                    MAX_SETBACK, MAX_SPREAD, from.getX(), from.getZ(), TRIES,
                    candidate -> allowedThisTurn(colonyId, bounds, candidate)
                            && plans.stream().anyMatch(plan -> fitsLocation(plan, candidate, from.getY())));
            for (FreeGround.Candidate candidate : candidates) {
                List<Footprint> compatible = plans.stream()
                        .filter(plan -> fitsLocation(plan, candidate, from.getY())).toList();
                choices.add(new Choice(compatible, candidate));
            }
        });

        if (choices.isEmpty()) {
            FreeZoneMap.reportSearch(world, colonyId, "no_candidates", shapes.size(), 0, 0);
            return Optional.empty();
        }

        choices.sort(Comparator.comparingDouble(choice -> choice.candidate().score()));
        LotJournal.searching(colonyId, LotJournal.Search.FREE_MAP, from.getX(), from.getZ());

        int checked = 0;
        for (Choice choice : choices.subList(0, Math.min(TRIES, choices.size()))) {
            checked++;
            Optional<Site> site = siteOf(world, colonyId, from, choice);

            if (site.isPresent()) {
                VillageColonyMod.LOGGER.info("VC_FREE_MAP colony={} lot={},{} size={}x{} door={} setback={}"
                                + " shapes={} candidates={} checked={} rule=415", colonyId.toString().substring(0, 8),
                        choice.candidate().originX(), choice.candidate().originZ(), choice.candidate().sizeX(),
                        choice.candidate().sizeZ(), choice.candidate().door(), choice.candidate().setback(),
                        shapes.size(), choices.size(), checked);
                return site;
            }
        }

        FreeZoneMap.reportSearch(world, colonyId, "live_rejected", shapes.size(), choices.size(), checked);
        return Optional.empty();
    }

    private record Shape(int width, int depth, Side door) {
    }

    private record Choice(List<Footprint> plans, FreeGround.Candidate candidate) {
    }

    private static boolean fitsLocation(Footprint plan, FreeGround.Candidate candidate, int y) {
        return plan.location().test(new ColonyPos(candidate.originX(), y, candidate.originZ()), plan.size());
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

        for (ColonyPos size : choice.plans().stream().map(Footprint::size).distinct().toList()) {
            Optional<Integer> floor = LotLevel.flatGroundAt(world, colonyId, candidate.originX(), candidate.originZ(),
                    roadY, roadY, size);
            if (floor.isPresent()) {
                return Optional.of(new Site(new ColonyPos(candidate.originX(), floor.get(), candidate.originZ()),
                        choice.plans().getFirst().doorSide(), size, path));
            }
        }

        return Optional.empty();
    }
}
