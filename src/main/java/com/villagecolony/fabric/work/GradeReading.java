package com.villagecolony.fabric.work;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.CutLimit;
import com.villagecolony.core.construction.model.DoorAccess;
import com.villagecolony.core.construction.model.GradeCorridors;
import com.villagecolony.core.construction.model.GradePlan;
import com.villagecolony.core.construction.model.GradeSides;
import com.villagecolony.core.construction.model.GradeTerraces;
import com.villagecolony.core.construction.model.KeptGrade;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Uma leitura do plano de alturas, etapa por etapa — Regra 739, ADR-103. O plano da vila inteira custa um quarto de segundo,
 * cinco tiques do servidor; aqui cada etapa entrega a seguinte, e quem chama diz quanto tempo tem em cada vez ({@link #step}).
 * O que cada etapa faz está em {@link GradeSurvey}, que faz todas de uma vez ({@link GradeSurvey#read}).
 */
final class GradeReading {

    /** Uma etapa: faz a parte dela e devolve a seguinte, ou nulo no fim. */
    private interface Stage {
        @Nullable Stage run();
    }

    /** Quantas fileiras de colunas do chão cada etapa lê. */
    private static final int ROWS = 16;

    /** O plano feito, com o acabamento e a rua que o levam ao alvo. */
    private record Planned(GradeFinish finish, GradeLine road, GradePlan plan, GradePlan.Result result) {
    }

    private final ServerWorld world;
    private final Colony colony;
    private final int minX;
    private final int minZ;
    private final int width;
    private final int depth;
    private final GradeMemory.@Nullable Kept last;
    private final GradeMemory.Levels levels;
    private final GradePlan.Kind[][] kinds;
    private final int[][] anchors;
    private final int[][] natural;
    private final boolean[][] path;
    private final boolean[][] guarded;
    private final boolean[][] walked;
    private final boolean[][] fronts;
    private final boolean[][] line;
    private final int[][] caps;
    private final int[][] roles;
    private final List<GradeAnchors.Structure> structures = new ArrayList<>();
    private final List<BlockBox> boxes = new ArrayList<>();
    private final List<DoorFronts.Entrance> doors = new ArrayList<>();
    private final List<GradeSides.Base> bases = new ArrayList<>();
    private final List<GradeCorridors.Room> rooms = new ArrayList<>();
    private GradePlan.Kind[][] before;
    private boolean[][] opened;
    private boolean[][] stuck;
    private int[][] terraces;
    private int[][] yard;
    private int[][] trunks;
    private int blocked;
    private long nanos;
    private long stepBegan;
    private @Nullable Stage next;
    private GradeSurvey.@Nullable Survey survey;

    private GradeReading(ServerWorld world, Colony colony, VillageBounds box) {
        this.world = world;
        this.colony = colony;
        minX = GradeSurvey.start(box.minX(), box.maxX(), colony.center().x());
        minZ = GradeSurvey.start(box.minZ(), box.maxZ(), colony.center().z());
        width = Math.min(box.maxX() - box.minX() + 1, GradeSurvey.MAX_SIDE);
        depth = Math.min(box.maxZ() - box.minZ() + 1, GradeSurvey.MAX_SIDE);
        last = GradeMemory.of(colony.id());
        levels = GradeMemory.Levels.after(last);
        kinds = new GradePlan.Kind[width][depth];
        anchors = new int[width][depth];
        natural = new int[width][depth];
        path = new boolean[width][depth];
        guarded = new boolean[width][depth];
        walked = new boolean[width][depth];
        fronts = new boolean[width][depth];
        line = new boolean[width][depth];
        caps = CutLimit.noAccess(width, depth);
        roles = new int[width][depth];
        before = kinds;
        opened = walked;
        stuck = guarded;
        terraces = roles;
        yard = roles;
        trunks = roles;
        next = this::ground;
    }

    /** A leitura desta colônia, por começar; vazia sem caixa. */
    static Optional<GradeReading> of(ServerWorld world, Colony colony) {
        return colony.bounds().map(box -> new GradeReading(world, colony, box));
    }

    /**
     * Faz etapas até gastar {@code budget} nanossegundos, uma ao menos.
     *
     * @return a leitura pronta, ou vazio enquanto falta etapa
     */
    Optional<GradeSurvey.Survey> step(long budget) {
        stepBegan = System.nanoTime();

        do {
            next = next == null ? null : next.run();
        } while (next != null && System.nanoTime() - stepBegan < budget);

        nanos += System.nanoTime() - stepBegan;

        return Optional.ofNullable(survey);
    }

    private Stage ground() {
        structures.addAll(GradeAnchors.structuresOf(world, colony));
        structures.forEach(structure -> boxes.add(structure.box()));

        GradeGround ground = new GradeGround(world, colony, minX, minZ, kinds, structures);

        return () -> rows(ground, 0);
    }

    /** O chão, {@value #ROWS} fileiras por etapa. */
    private Stage rows(GradeGround ground, int from) {
        if (from < width) {
            ground.read(from, Math.min(from + ROWS, width), anchors, natural, path, guarded, walked);

            return () -> rows(ground, from + ROWS);
        }

        opened = ground.opened(natural, path, walked);
        before = GradeFinish.copyOf(kinds);

        return () -> entrances(0);
    }

    /** A faixa e as portas de uma estrutura por etapa. */
    private Stage entrances(int index) {
        if (index >= structures.size()) {
            return holes();
        }

        GradeAnchors.Structure structure = structures.get(index);
        BlockBox box = structure.box();

        doors.addAll(GradeAnchors.of(world, structure, minX, minZ, kinds, anchors, natural, fronts, guarded, bases, levels));
        GradeAnchors.capLandings(world, structure, minX, minZ, caps);
        blocked += DoorFronts.blocked(world, new BlockPos(box.getMinX(), box.getMinY(), box.getMinZ()),
                new BlockPos(box.getMaxX(), box.getMaxY(), box.getMaxZ()));

        return () -> entrances(index + 1);
    }

    private Stage holes() {
        GradeFinish finish = GradeFinish.of(before, kinds, anchors, fronts, guarded,
                structures.stream().filter(GradeAnchors.Structure::pen).map(GradeAnchors.Structure::box).toList(), minX, minZ);

        GradeHoles.fillPits(kinds, anchors, natural, minX, minZ, boxes);
        GradeHoles.fill(kinds, anchors, natural, minX, minZ, boxes);

        return () -> plan(finish);
    }

    private Stage plan(GradeFinish finish) {
        GradeLine road = GradeLine.of(world, colony, minX, minZ);

        stuck = finish.stuck();

        int[][] lineTarget = road.smooth(kinds, natural, anchors, fronts, stuck);
        GradePlan plan = new GradePlan(width, depth);

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                line[x][z] = lineTarget[x][z] != CutLimit.NONE;
                plan.ground(x, z, natural[x][z]);

                if (line[x][z]) {
                    plan.anchor(x, z, lineTarget[x][z]);
                    continue;
                }

                switch (kinds[x][z]) {
                    case ANCHOR -> plan.anchor(x, z, anchors[x][z]);
                    // A rua fora da linha do grafo acompanha o chão em volta (Regra 543); a da linha já foi para o perfil liso (Regra 443).
                    case PATH -> plan.path(x, z);
                    case OUT -> plan.out(x, z);
                    default -> { }
                }
            }
        }

        bases.forEach(base -> rooms.add(base.room()));

        // O vão entre estruturas da mesma altura fica reto (Regra 527).
        GradeCorridors.mark(plan, width, depth, rooms);

        return () -> terraces(finish, road, plan);
    }

    /** Entre estruturas próximas, patamares na altura das entradas, com a rua lisa por cima deles (Regra 592). */
    private Stage terraces(GradeFinish finish, GradeLine road, GradePlan plan) {
        Planned planned = new Planned(finish, road, plan, plan.plan());

        return () -> {
            terraces = GradeTerraces.levels(width, depth, rooms);
            yard = GradeTerraces.yard(width, depth, rooms);
            finish.flatten(yard, natural, kinds, line);

            return () -> ramps(planned);
        };
    }

    private Stage ramps(Planned planned) {
        GradeFinish finish = planned.finish();

        trunks = GradeFinish.trunks(world, kinds, natural, minX, minZ);

        return () -> {
            int[][] closed = finish.finish(planned.result().target(), natural, kinds, line, planned.plan(),
                    last == null ? null : last.grade(), roles, trunks, minX, minZ,
                    settled -> GradeTerraces.follow(settled, kinds, planned.road().smooth(kinds, settled, anchors, fronts, stuck)),
                    terraces);

            return () -> {
                int[][] shaped = finish.shape(closed, natural, kinds, line, trunks, GradeFinish.near(boxes, width, depth, minX, minZ),
                        planned.result().smallFeatures(), opened, terraces, minX, minZ);

                return () -> sides(planned, shaped);
            };
        };
    }

    /** O que vale é decidido por lado de construção (Regras 685 a 688, ADR-095). */
    private Stage sides(Planned planned, int[][] shaped) {
        boolean[][] fixed = planned.finish().fixed(opened);
        GradeSides.Settled sides = GradeSides.settle(shaped, natural, kinds, streets(line, path), fixed, walked, caps, trunks, bases);

        return () -> {
            // O bloco colado nos postes, montes, canteiros de rua e na boca da mina também fica reto (Regra 729).
            int[][] target = SmallPieceGround.flatten(world, colony, structures, minX, minZ, natural, sides.target(), kinds,
                    streets(line, path), fixed, fronts, walked);

            GradePlayerColumns.least(target, natural, kinds, opened);

            return () -> last(planned.result(), sides, sides.refuseWalls(target, natural, streets(line, path)));
        };
    }

    private @Nullable Stage last(GradePlan.Result result, GradeSides.Settled sides, int[][] target) {
        DoorAccess.Reading access = DoorFeet.access(world, doors, minX, minZ, natural, target, walked, kinds, line, path, fronts);

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                yard[x][z] = terraces[x][z] != GradeTerraces.NONE ? terraces[x][z] : yard[x][z];
            }
        }

        survey = new GradeSurvey.Survey(minX, minZ, kinds, anchors, natural, fronts, line, path, result, target,
                doors.size(), blocked, (nanos + System.nanoTime() - stepBegan) / 1_000_000,
                new GradeMemory.Kept(new KeptGrade(minX, minZ, target, roles), levels, List.copyOf(doors)),
                GradeOrder.of(rooms, yard, line, colony.center().x() - minX, colony.center().z() - minZ), walked,
                opened, access, sides);

        return null;
    }

    /** As colunas de rua: a da linha do grafo e a de caminho fora dela. */
    private static boolean[][] streets(boolean[][] line, boolean[][] path) {
        boolean[][] street = new boolean[line.length][line[0].length];

        for (int x = 0; x < line.length; x++) {
            for (int z = 0; z < line[0].length; z++) {
                street[x][z] = line[x][z] || path[x][z];
            }
        }

        return street;
    }
}
