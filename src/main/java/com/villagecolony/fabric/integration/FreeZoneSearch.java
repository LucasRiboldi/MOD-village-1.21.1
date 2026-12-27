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
import java.util.Set;
import java.util.UUID;

/**
 * A busca de lote pelo mapa de zonas livres — Regra 415 (ADR-071). Em vez de testar a beira de cada rua, a busca pega
 * no mapa só os retângulos inteiros livres — sem linha do grafo, sem estrutura nem a folga dela, sem água — com a porta
 * virada para uma rua a até {@value #MAX_SETBACK} blocos por chão livre, e confere no mundo os
 * melhores, do centro para fora ({@link LotLevel#flatGroundAt}). Também vale o lote livre cuja porta chega a uma rua
 * andando até {@value #FAR_STEPS} passos pelo chão, e o grafo abre o ramal até ela (Regra 420, ADR-072); a distância do
 * sino decide antes da rua (Regra 456). Sem mapa pronto ou sem lote nele, a busca pela rua continua (Regra 17). O lote
 * que o mundo recusou fica de fora por um minuto, e a rodada para no prazo da passagem ({@link RefusedLots}, Regra 772).
 */
final class FreeZoneSearch {

    /** O recuo máximo da rua, o mesmo da busca pela beira ({@link RoadsideSites#SETBACKS}). */
    static final int MAX_SETBACK = 3;

    /** O desnível máximo dentro do retângulo para ele ser candidato; o resto é com a terraplanagem. */
    static final int MAX_SPREAD = 3;

    /** Quantos candidatos o mundo confere por busca. */
    static final int TRIES = 16;

    /** Até quantos passos pelo chão a porta do lote longe pode ficar de uma rua (Regra 420). */
    static final int FAR_STEPS = 32;

    /** A largura da faixa de distância ao sino que decide antes da rua (Regra 456). */
    static final int DISTANCE_BAND = 16;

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

    /**
     * O mesmo, sobre um mapa já pronto: os lotes de frente para a rua (Regra 415) e os longe dela (Regra 420) numa ordem
     * só, a distância do sino primeiro e a rua depois (Regra 456).
     */
    static Optional<Site> find(ServerWorld world, Colony colony, FreeGround map, BlockPos from,
                               List<Footprint> footprints) {
        Map<Shape, List<Footprint>> shapes = new LinkedHashMap<>();
        for (Footprint footprint : footprints) {
            Shape shape = new Shape(footprint.size().x(), footprint.size().z(),
                    MinecraftTypeAdapter.toSide(footprint.doorSide()));
            shapes.computeIfAbsent(shape, ignored -> new ArrayList<>()).add(footprint);
        }

        UUID colonyId = colony.id();

        if (RefusedLots.checkedInRound(colonyId) >= 2 * TRIES) {
            RefusedLots.endRound(colonyId); // rodada completa sem lote: esta passagem é da busca pela rua
            return Optional.empty();
        }

        long began = System.nanoTime();
        Set<RefusedLots.Lot> refused = RefusedLots.of(colonyId, world.getTime());
        List<Choice> choices = new ArrayList<>(choices(colony, map, from, shapes, refused, false));
        choices.addAll(choices(colony, map, from, shapes, refused, true));

        if (choices.isEmpty()) {
            RefusedLots.endRound(colonyId);
            FreeZoneMap.reportSearch(world, colonyId, "no_candidates", shapes.size(), 0, 0);
            return Optional.empty();
        }

        List<Choice> ordered = nearestFirst(choices, from.getX(), from.getZ());
        long mapped = System.nanoTime(); // o custo de cada metade vai na linha do log (Regra 772)

        int checked = 0;
        for (Choice choice : ordered.subList(0, Math.min(2 * TRIES, ordered.size()))) {
            if (checked > 0 && SweepDeadline.isOver()) {
                RefusedLots.pause(colonyId, checked);
                FreeZoneMap.reportSearch(world, colonyId, "paused map_us=" + (mapped - began) / 1_000 + " check_us="
                        + (System.nanoTime() - mapped) / 1_000, shapes.size(), ordered.size(), checked);
                return Optional.empty();
            }

            checked++;
            LotJournal.searching(colonyId, choice.far() ? LotJournal.Search.FREE_MAP_FAR : LotJournal.Search.FREE_MAP,
                    from.getX(), from.getZ());
            Optional<Site> site = choice.far() ? farSiteOf(world, colonyId, choice) : siteOf(world, colonyId, from, choice);

            if (site.isPresent()) {
                RefusedLots.endRound(colonyId);
                VillageColonyMod.LOGGER.info("VC_FREE_MAP colony={} lot={},{} size={}x{} door={} setback={} reach={}"
                                + " steps={} shapes={} candidates={} checked={} map_us={} check_us={} rule=415,420,456",
                        colonyId.toString().substring(0, 8), choice.candidate().originX(), choice.candidate().originZ(),
                        choice.candidate().sizeX(), choice.candidate().sizeZ(), choice.candidate().door(),
                        choice.candidate().setback(), choice.far() ? "far" : "road", choice.candidate().setback(),
                        shapes.size(), ordered.size(), checked, (mapped - began) / 1_000,
                        (System.nanoTime() - mapped) / 1_000);
                return site;
            }

            RefusedLots.refuse(colonyId, lotOf(choice.candidate(), choice.plans(), choice.far()), world.getTime());
        }

        RefusedLots.endRound(colonyId);
        FreeZoneMap.reportSearch(world, colonyId, "live_rejected map_us=" + (mapped - began) / 1_000 + " check_us="
                + (System.nanoTime() - mapped) / 1_000, shapes.size(), ordered.size(), checked);
        return Optional.empty();
    }

    /**
     * Regra 456 (G5 B do jogo da 0.4.209): a faixa de {@value #DISTANCE_BAND} blocos do meio do lote ao sino decide
     * primeiro; dentro da faixa, o lote de frente para a rua vence o longe dela, e depois a nota ({@code LotScore}).
     */
    static List<Choice> nearestFirst(List<Choice> choices, int centerX, int centerZ) {
        return choices.stream()
                .sorted(Comparator.comparingInt((Choice choice) -> band(choice.candidate(), centerX, centerZ))
                        .thenComparing(Choice::far)
                        .thenComparingDouble(choice -> choice.candidate().score()))
                .toList();
    }

    private static int band(FreeGround.Candidate candidate, int centerX, int centerZ) {
        double middleX = candidate.originX() + candidate.sizeX() / 2.0;
        double middleZ = candidate.originZ() + candidate.sizeZ() / 2.0;

        return (int) (Math.hypot(middleX - centerX, middleZ - centerZ) / DISTANCE_BAND);
    }

    /**
     * Os candidatos de uma passada pelo mapa, sem os {@code refused}: {@code far} diz se a porta pode ficar a até
     * {@value #FAR_STEPS} passos da rua.
     */
    private static List<Choice> choices(Colony colony, FreeGround map, BlockPos from, Map<Shape, List<Footprint>> shapes,
                                        Set<RefusedLots.Lot> refused, boolean far) {
        UUID colonyId = colony.id();
        List<Choice> choices = new ArrayList<>();
        Optional<VillageBounds> bounds = colony.bounds();

        shapes.forEach((shape, plans) -> {
            java.util.function.Predicate<FreeGround.Candidate> allowed = candidate ->
                    allowedThisTurn(colonyId, bounds, candidate)
                            && plans.stream().anyMatch(plan -> fitsLocation(plan, candidate, from.getY()))
                            && (refused.isEmpty() || !refused.contains(
                                    lotOf(candidate, compatible(plans, candidate, from.getY()), far)));
            List<FreeGround.Candidate> candidates = far
                    ? map.farCandidates(shape.width(), shape.depth(), shape.door(), FAR_STEPS, MAX_SPREAD, from.getX(),
                            from.getZ(), TRIES, allowed)
                    : map.candidates(shape.width(), shape.depth(), shape.door(), MAX_SETBACK, MAX_SPREAD, from.getX(),
                            from.getZ(), TRIES, allowed);
            for (FreeGround.Candidate candidate : candidates) {
                choices.add(new Choice(compatible(plans, candidate, from.getY()), candidate, far));
            }
        });

        return choices;
    }

    private static RefusedLots.Lot lotOf(FreeGround.Candidate candidate, List<Footprint> plans, boolean far) {
        return new RefusedLots.Lot(candidate.originX(), candidate.originZ(), candidate.door(),
                plans.stream().map(Footprint::size).distinct().toList(), far);
    }

    /**
     * O lote longe conferido no mundo (Regra 420): a rua de verdade no fim do caminho e o lote no nível do próprio chão.
     * O caminho até a rua não é traçado aqui: a porta entra no grafo e o ramal sai dele (Regra 389).
     */
    private static Optional<Site> farSiteOf(ServerWorld world, UUID colonyId, Choice choice) {
        FreeGround.Candidate candidate = choice.candidate();
        Optional<BlockPos> road = RoadsideSites.roadGroundAt(world, colonyId, candidate.roadX(), candidate.roadZ(),
                candidate.floor());

        if (road.isEmpty() || !RoadIndex.isRoadArea(world, colonyId, road.get())) {
            return Optional.empty();
        }

        for (ColonyPos size : choice.plans().stream().map(Footprint::size).distinct().toList()) {
            Optional<Integer> floor = LotLevel.flatGroundAt(world, colonyId, candidate.originX(), candidate.originZ(),
                    candidate.floor(), candidate.floor(), size);
            if (floor.isPresent()) {
                return Optional.of(new Site(new ColonyPos(candidate.originX(), floor.get(), candidate.originZ()),
                        choice.plans().getFirst().doorSide(), size, List.of()));
            }
        }

        return Optional.empty();
    }

    private record Shape(int width, int depth, Side door) {
    }

    record Choice(List<Footprint> plans, FreeGround.Candidate candidate, boolean far) {
    }

    private static List<Footprint> compatible(List<Footprint> plans, FreeGround.Candidate candidate, int y) {
        return plans.stream().filter(plan -> fitsLocation(plan, candidate, y)).toList();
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
