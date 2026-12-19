package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.CutLimit;
import com.villagecolony.core.construction.model.GradeCorridors;
import com.villagecolony.core.construction.model.GradePlan;
import com.villagecolony.core.construction.model.LineNetwork;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.MineMouths;
import com.villagecolony.fabric.integration.PlayerGround;
import com.villagecolony.fabric.integration.StreetSurface;
import com.villagecolony.fabric.integration.VillageRoad;
import com.villagecolony.fabric.world.GeneratedVillages;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * A leitura do mundo para o plano de alturas — ADR-063, fase 2. Monta o {@link GradePlan} da caixa da vila e diz o que
 * ele mexeria, sem pôr nem tirar bloco nenhum. Fora da caixa nada muda nem puxa o plano: a ribanceira ao lado da vila não
 * a arrasta para baixo.
 *
 * <ul>
 *   <li><b>fora:</b> a pegada das construções da colônia e das peças da vila gerada, a folga da boca da mina, o chão do
 *   jogador, a água e o que não é chão (árvore, telhado);</li>
 *   <li><b>âncora:</b> a frente de cada porta, na altura do piso dela, e a faixa de {@value GradeAnchors#RING} bloco em volta de
 *   cada estrutura ({@value GradeAnchors#LARGE_PEN_RING} no curral grande), na altura da entrada dela;</li>
 *   <li><b>caminho:</b> o bloco de caminho e o material de rua no topo da coluna, moldado como o chão em volta e levado
 *   com o caminho em cima (Regra 543); o que o nivelamento não pode mexer vira âncora na altura de hoje.</li>
 * </ul>
 *
 * O vão entre duas estruturas da mesma altura, frente a frente, vira corredor nessa altura ({@link GradeCorridors},
 * Regra 527), e o chão livre vai ao patamar em volta (Regra 526).
 *
 * A coluna da linha do grafo, de chão livre ou de caminho, tem por alvo o perfil liso da rua ({@link LineProfile},
 * Regra 443): o calombo e o buraco curtos ao longo dela somem, em todo bioma.
 *
 * A linha diária {@code VC_GRADE} sai no fim do expediente, junto da {@code VC_TERRAIN} ({@link TerrainReport}).
 */
public final class GradeSurvey {

    /** O maior lado lido; a vila maior que isso tem plano no pedaço em volta do centro (Regra 493). */
    static final int MAX_SIDE = 512;

    private static final String LARGE_PEN = "colony/large_animal_pen";

    private GradeSurvey() {
    }

    /** O que a leitura achou e o plano que sai dela. */
    public static final class Survey {
        private final int minX;
        private final int minZ;
        private final GradePlan.Kind[][] kinds;
        private final int[][] anchors;
        private final int[][] natural;
        private final boolean[][] fronts;
        private final boolean[][] line;
        private final boolean[][] path;
        private final GradePlan.Result result;
        private final int[][] target;
        private final int doors;
        private final int blocked;
        private final long millis;

        Survey(int minX, int minZ, GradePlan.Kind[][] kinds, int[][] anchors, int[][] natural, boolean[][] fronts,
               boolean[][] line, boolean[][] path, GradePlan.Result result, int[][] target, int doors, int blocked,
               long millis) {
            this.minX = minX;
            this.minZ = minZ;
            this.kinds = kinds;
            this.anchors = anchors;
            this.natural = natural;
            this.fronts = fronts;
            this.line = line;
            this.path = path;
            this.result = result;
            this.target = target;
            this.doors = doors;
            this.blocked = blocked;
            this.millis = millis;
        }

        /**
         * As colunas fora do alvo, na ordem do Zelador (ADR-063 §3): frente de porta, caminho, faixa das estruturas,
         * calombo e buraco pequenos, o resto; a linha do grafo vem com o caminho. Cada item é {x, z, alvo, ordem, linha},
         * com linha 1 na coluna que anda com o caminho em cima: a da linha do grafo (Regra 443) e a da rua (Regra 543).
         */
        public List<int[]> work() {
            List<int[]> work = new ArrayList<>();

            for (int x = 0; x < kinds.length; x++) {
                for (int z = 0; z < kinds[0].length; z++) {
                    if (kinds[x][z] != GradePlan.Kind.OUT && target[x][z] != natural[x][z]) {
                        work.add(new int[] {minX + x, minZ + z, target[x][z], rank(x, z), line[x][z] || path[x][z] ? 1 : 0});
                    }
                }
            }

            work.sort(java.util.Comparator.comparingInt((int[] item) -> item[3]));

            return work;
        }

        private int rank(int x, int z) {
            if (fronts[x][z]) {
                return 0;
            }

            if (line[x][z]) {
                return 1;
            }

            return switch (kinds[x][z]) {
                case PATH -> 1;
                case ANCHOR -> 2;
                default -> result.isSmallFeature(x, z) ? 3 : 4;
            };
        }

        /** A altura-alvo de cada coluna da caixa, {@code [x - minX][z - minZ]} (ADR-064: a foto do terreno). */
        public int[][] targets() {
            int[][] copy = new int[target.length][];

            for (int x = 0; x < target.length; x++) {
                copy[x] = target[x].clone();
            }

            return copy;
        }

        public int minX() {
            return minX;
        }

        public int minZ() {
            return minZ;
        }

        public GradePlan.Kind kind(int x, int z) {
            return inside(x, z) ? kinds[x - minX][z - minZ] : GradePlan.Kind.OUT;
        }

        /** Se a coluna anda com o caminho em cima: a da linha do grafo (Regra 443) e a da rua fora dela (Regra 543). */
        public boolean carriesPath(int x, int z) {
            return inside(x, z) && (line[x - minX][z - minZ] || path[x - minX][z - minZ]);
        }

        public int anchor(int x, int z) {
            return inside(x, z) ? anchors[x - minX][z - minZ] : 0;
        }

        public int pending() {
            int pending = 0;

            for (int x = 0; x < kinds.length; x++) {
                for (int z = 0; z < kinds[0].length; z++) {
                    pending += kinds[x][z] != GradePlan.Kind.OUT && target[x][z] != natural[x][z] ? 1 : 0;
                }
            }

            return pending;
        }

        public int doors() {
            return doors;
        }

        public List<GradePlan.Conflict> conflicts() {
            return result.conflicts();
        }

        /** Pares de vizinhas dentro do plano com degrau maior que 1 no chão de hoje. */
        public int steps() {
            int steps = 0;

            for (int x = 0; x < kinds.length; x++) {
                for (int z = 0; z < kinds[0].length; z++) {
                    if (kinds[x][z] == GradePlan.Kind.OUT) {
                        continue;
                    }
                    if (x + 1 < kinds.length && kinds[x + 1][z] != GradePlan.Kind.OUT
                            && Math.abs(natural[x + 1][z] - natural[x][z]) > 1) {
                        steps++;
                    }
                    if (z + 1 < kinds[0].length && kinds[x][z + 1] != GradePlan.Kind.OUT
                            && Math.abs(natural[x][z + 1] - natural[x][z]) > 1) {
                        steps++;
                    }
                }
            }

            return steps;
        }

        /** A linha diária {@code VC_GRADE}; {@code blocked} são as portas térreas de frente tapada (Regra 528). */
        public String line(UUID colonyId, long day) {
            java.util.Map<GradePlan.Kind, Integer> count = new java.util.EnumMap<>(GradePlan.Kind.class);

            for (GradePlan.Kind[] row : kinds) {
                for (GradePlan.Kind kind : row) {
                    count.merge(kind, 1, Integer::sum);
                }
            }

            return String.format(java.util.Locale.ROOT,
                    "VC_GRADE version=1 colony=%s day=%d columns=%d anchors=%d doors=%d out=%d path=%d steps=%d "
                            + "pending=%d conflicts=%d ms=%d blocked=%d",
                    colonyId.toString().substring(0, 8), day, kinds.length * kinds[0].length,
                    count.getOrDefault(GradePlan.Kind.ANCHOR, 0), doors, count.getOrDefault(GradePlan.Kind.OUT, 0),
                    count.getOrDefault(GradePlan.Kind.PATH, 0), steps(), pending(), conflicts().size(), millis, blocked);
        }

        private boolean inside(int x, int z) {
            return x >= minX && z >= minZ && x - minX < kinds.length && z - minZ < kinds[0].length;
        }
    }

    /** Onde a leitura começa neste eixo: a borda da vila, ou meia leitura antes do centro quando ela não cabe inteira. */
    private static int start(int min, int max, int center) {
        return max - min < MAX_SIDE ? min : Math.clamp((long) center - MAX_SIDE / 2, min, max - MAX_SIDE + 1);
    }

    /** A leitura desta colônia; vazia sem caixa ou acima de {@value #MAX_SIDE} por lado, a parte em volta do centro (Regra 493). */
    public static Optional<Survey> read(ServerWorld world, Colony colony) {
        Optional<VillageBounds> bounds = colony.bounds();

        if (bounds.isEmpty()) {
            return Optional.empty();
        }

        long began = System.nanoTime();
        VillageBounds box = bounds.get();
        int minX = start(box.minX(), box.maxX(), colony.center().x());
        int minZ = start(box.minZ(), box.maxZ(), colony.center().z());
        int width = Math.min(box.maxX() - box.minX() + 1, MAX_SIDE);
        int depth = Math.min(box.maxZ() - box.minZ() + 1, MAX_SIDE);

        GradePlan.Kind[][] kinds = new GradePlan.Kind[width][depth];
        int[][] anchors = new int[width][depth];
        int[][] natural = new int[width][depth];
        List<GradeAnchors.Structure> structures = structuresOf(world, colony);

        boolean[][] path = new boolean[width][depth];
        boolean[][] guarded = new boolean[width][depth];

        readColumns(world, colony, minX, minZ, kinds, anchors, natural, path, guarded, structures);

        int doors = 0;
        int blocked = 0;
        boolean[][] fronts = new boolean[width][depth];
        List<GradeCorridors.Room> rooms = new ArrayList<>();
        GradePlan.Kind[][] before = copyOf(kinds);

        for (GradeAnchors.Structure structure : structures) {
            doors += GradeAnchors.of(world, structure, minX, minZ, kinds, anchors, natural, fronts, guarded, rooms);
            blocked += DoorFronts.blocked(world, new BlockPos(structure.box().getMinX(), structure.box().getMinY(),
                    structure.box().getMinZ()), new BlockPos(structure.box().getMaxX(), structure.box().getMaxY(),
                    structure.box().getMaxZ()));
        }

        int[][] access = accessSeeds(before, kinds, anchors, fronts);
        List<BlockBox> boxes = structures.stream().map(GradeAnchors.Structure::box).toList();

        GradeHoles.fillPits(kinds, anchors, natural, minX, minZ, boxes);
        GradeHoles.fill(kinds, anchors, natural, minX, minZ, boxes);

        boolean[][] line = new boolean[width][depth];
        int[][] lineTarget = new int[width][depth];

        lineProfiles(world, colony, minX, minZ, kinds, anchors, natural, fronts, line, lineTarget);

        GradePlan plan = new GradePlan(width, depth);

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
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

        // O vão entre estruturas da mesma altura fica reto (Regra 527).
        GradeCorridors.mark(plan, width, depth, rooms);

        GradePlan.Result result = plan.plan();

        return Optional.of(new Survey(minX, minZ, kinds, anchors, natural, fronts, line, path, result,
                limited(result.target(), natural, kinds, plan, access), doors, blocked,
                (System.nanoTime() - began) / 1_000_000));
    }

    private static GradePlan.Kind[][] copyOf(GradePlan.Kind[][] kinds) {
        GradePlan.Kind[][] copy = new GradePlan.Kind[kinds.length][];

        for (int x = 0; x < kinds.length; x++) {
            copy[x] = kinds[x].clone();
        }

        return copy;
    }

    /** De onde sai o acesso às estruturas: a faixa em volta e a frente de porta que {@link GradeAnchors} pôs (Regra 556). */
    private static int[][] accessSeeds(GradePlan.Kind[][] before, GradePlan.Kind[][] kinds, int[][] anchors,
                                       boolean[][] fronts) {
        int[][] seeds = CutLimit.noAccess(kinds.length, kinds[0].length);

        for (int x = 0; x < kinds.length; x++) {
            for (int z = 0; z < kinds[0].length; z++) {
                if (fronts[x][z] || (kinds[x][z] == GradePlan.Kind.ANCHOR && before[x][z] != GradePlan.Kind.ANCHOR)) {
                    seeds[x][z] = anchors[x][z];
                }
            }
        }

        return seeds;
    }

    /** O alvo sem corte abaixo do chão em volta, menos na encosta que leva a uma estrutura ou a um corredor (Regra 556). */
    private static int[][] limited(int[][] target, int[][] natural, GradePlan.Kind[][] kinds, GradePlan plan, int[][] access) {
        boolean[][] soil = new boolean[kinds.length][kinds[0].length];

        for (int x = 0; x < kinds.length; x++) {
            for (int z = 0; z < kinds[0].length; z++) {
                soil[x][z] = kinds[x][z] != GradePlan.Kind.OUT;
                access[x][z] = Math.min(access[x][z], plan.corridor(x, z));
            }
        }

        CutLimit.apply(natural, target, soil, CutLimit.access(access, kinds));

        return target;
    }

    /**
     * O perfil liso da malha do grafo dentro da caixa (Regras 443 e 492). A coluna fora do plano parte a linha em trechos.
     * Só a frente de porta fica presa; a faixa em volta da estrutura entra na linha com a altura dela e perde o calombo.
     */
    private static void lineProfiles(ServerWorld world, Colony colony, int minX, int minZ, GradePlan.Kind[][] kinds,
                                     int[][] anchors, int[][] natural, boolean[][] fronts, boolean[][] line,
                                     int[][] target) {
        Optional<com.villagecolony.core.construction.model.RoadGraph> graph =
                com.villagecolony.data.save.ColonySavedData.get(world.getServer()).roadGraphs().plannedGraph(colony.id());

        if (graph.isEmpty()) {
            return;
        }

        LineNetwork network = new LineNetwork();

        for (com.villagecolony.core.construction.model.RoadGraph.Edge edge : graph.get().edges()) {
            long before = -1;

            for (com.villagecolony.core.type.ColonyPos at : edge.columns()) {
                int dx = at.x() - minX;
                int dz = at.z() - minZ;

                if (dx < 0 || dz < 0 || dx >= kinds.length || dz >= kinds[0].length || kinds[dx][dz] == GradePlan.Kind.OUT) {
                    before = -1;
                    continue;
                }

                long column = (long) dx * kinds[0].length + dz;

                network.column(column, kinds[dx][dz] == GradePlan.Kind.ANCHOR ? anchors[dx][dz] : natural[dx][dz],
                        fronts[dx][dz]);
                if (before >= 0) {
                    network.join(before, column);
                }
                before = column;
            }
        }

        network.smooth().forEach((column, height) -> {
            int dx = (int) (column / kinds[0].length);
            int dz = (int) (column % kinds[0].length);

            if (!fronts[dx][dz]) {
                line[dx][dz] = true;
                target[dx][dz] = height;
            }
        });
    }

    private static List<GradeAnchors.Structure> structuresOf(ServerWorld world, Colony colony) {
        List<GradeAnchors.Structure> structures = new ArrayList<>();
        BlockPos hub = MinecraftTypeAdapter.toBlockPos(colony.center());

        for (Building building : VillageColonyMod.BUILDINGS.ofColony(colony.id())) {
            structures.add(new GradeAnchors.Structure(BlockBox.create(MinecraftTypeAdapter.toBlockPos(building.min()),
                    MinecraftTypeAdapter.toBlockPos(building.max())), true, building.blueprint().path().equals(LARGE_PEN)));
        }

        VillageColonyMod.CONSTRUCTIONS.openOf(colony.id()).ifPresent(open -> structures.add(new GradeAnchors.Structure(BlockBox.create(
                MinecraftTypeAdapter.toBlockPos(open.origin()),
                MinecraftTypeAdapter.toBlockPos(open.origin()).add(open.blueprint().size().x() - 1,
                        open.blueprint().size().y() - 1, open.blueprint().size().z() - 1)), true, false, true)));

        for (BlockBox piece : GeneratedVillages.structuresAt(world, hub.getX(), hub.getZ())) {
            structures.add(new GradeAnchors.Structure(piece, false, false));
        }

        return structures;
    }

    private static void readColumns(ServerWorld world, Colony colony, int minX, int minZ, GradePlan.Kind[][] kinds,
                                    int[][] anchors, int[][] natural, boolean[][] path, boolean[][] guarded,
                                    List<GradeAnchors.Structure> structures) {
        boolean[][] covered = footprints(minX, minZ, kinds.length, kinds[0].length, structures);
        Optional<BlockPos> mine = VillageColonyMod.MINES.of(colony.id())
                .map(found -> MinecraftTypeAdapter.toBlockPos(found.shaft().entry()));

        for (int dx = 0; dx < kinds.length; dx++) {
            for (int dz = 0; dz < kinds[0].length; dz++) {
                int x = minX + dx;
                int z = minZ + dz;

                if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                    kinds[dx][dz] = GradePlan.Kind.OUT;
                    continue;
                }

                int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
                BlockPos at = new BlockPos(x, top, z);
                BlockState state = world.getBlockState(at);

                natural[dx][dz] = top;
                anchors[dx][dz] = top;
                kinds[dx][dz] = covered[dx][dz] ? GradePlan.Kind.OUT : kindOf(world, at, state);
                path[dx][dz] = kinds[dx][dz] == GradePlan.Kind.PATH;

                if (kinds[dx][dz] != GradePlan.Kind.OUT && nearMine(colony.id(), x, z, mine)) {
                    guarded[dx][dz] = kinds[dx][dz] == GradePlan.Kind.FREE;
                    kinds[dx][dz] = GradePlan.Kind.OUT;
                }
            }
        }
    }

    /** As colunas dentro de alguma estrutura, marcadas de uma vez: perguntar por coluna a cada estrutura custava o plano. */
    private static boolean[][] footprints(int minX, int minZ, int width, int depth, List<GradeAnchors.Structure> structures) {
        boolean[][] covered = new boolean[width][depth];

        for (GradeAnchors.Structure structure : structures) {
            BlockBox box = structure.box();

            for (int x = Math.max(box.getMinX(), minX); x <= Math.min(box.getMaxX(), minX + width - 1); x++) {
                for (int z = Math.max(box.getMinZ(), minZ); z <= Math.min(box.getMaxZ(), minZ + depth - 1); z++) {
                    covered[x - minX][z - minZ] = true;
                }
            }
        }

        return covered;
    }

    private static boolean nearMine(UUID colonyId, int x, int z, Optional<BlockPos> mine) {
        return mine.filter(entry -> Math.abs(entry.getX() - x) <= GroundSmoothing.MINE_GUARD
                && Math.abs(entry.getZ() - z) <= GroundSmoothing.MINE_GUARD).isPresent()
                || MineMouths.isNear(colonyId, x, z);
    }

    private static GradePlan.Kind kindOf(ServerWorld world, BlockPos at, BlockState state) {
        if (!state.getFluidState().isEmpty() || PlayerGround.isMarked(at.getX(), at.getZ())) {
            return GradePlan.Kind.OUT;
        }

        boolean ground = GroundSmoothing.isGround(world, at, state);

        if (VillageRoad.isPathBlock(state) || StreetSurface.isStreetMaterial(state)) {
            return ground ? GradePlan.Kind.PATH : GradePlan.Kind.ANCHOR;
        }

        return ground ? GradePlan.Kind.FREE : GradePlan.Kind.OUT;
    }
}
