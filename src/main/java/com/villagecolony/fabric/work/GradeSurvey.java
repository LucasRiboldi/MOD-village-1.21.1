package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.CutLimit;
import com.villagecolony.core.construction.model.GradeCorridors;
import com.villagecolony.core.construction.model.GradePlan;
import com.villagecolony.core.construction.model.GradeTerraces;
import com.villagecolony.core.construction.model.KeptGrade;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.MineMouths;
import com.villagecolony.fabric.integration.PlayerGround;
import com.villagecolony.fabric.integration.StreetSurface;
import com.villagecolony.fabric.integration.VillageRoad;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * A leitura do mundo para o plano de alturas — ADR-063, fase 2. Monta o {@link GradePlan} da caixa da vila e diz o que
 * ele mexeria, sem pôr nem tirar bloco nenhum. Fora da caixa nada muda nem puxa o plano: a ribanceira ao lado da vila não
 * a arrasta para baixo.
 *
 * <ul>
 *   <li><b>fora:</b> a pegada das construções da colônia e das peças da vila gerada, a folga da boca da mina, o chão do
 *   jogador em que já se passa ({@link GradePlayerColumns}), a água e o que não é chão (árvore, telhado);</li>
 *   <li><b>âncora:</b> a frente de cada porta, na altura do piso dela, e a faixa de {@value GradeAnchors#RING} bloco em volta de
 *   cada estrutura ({@value GradeAnchors#LARGE_PEN_RING} no curral grande), na altura da entrada dela;</li>
 *   <li><b>caminho:</b> o bloco de caminho e o material de rua no topo da coluna, moldado como o chão em volta e levado
 *   com o caminho em cima (Regra 543); o que o nivelamento não pode mexer vira âncora na altura de hoje.</li>
 * </ul>
 *
 * O vão entre duas estruturas da mesma altura, frente a frente, vira corredor nessa altura ({@link GradeCorridors},
 * Regra 527), e o chão livre vai ao patamar em volta (Regra 526). O vão de até 12 blocos entre duas estruturas quaisquer
 * vira patamares na altura das entradas, com os degraus juntos no meio (Regra 592, {@link GradeTerraces}).
 *
 * A coluna da linha do grafo, de chão livre ou de caminho, tem por alvo o perfil liso da rua ({@link GradeLine},
 * Regra 443): o calombo e o buraco curtos ao longo dela somem, em todo bioma.
 *
 * O alvo sai sem corte abaixo do chão em volta (Regra 556) e fechado em rampa de degrau 1 (Regras 586 a 589,
 * {@link GradeFinish}), com o vale longe das casas como é, as bordas retas de 4 em 4 e o chão do jogador só até dar passagem
 * (Regras 598, 599 e 603).
 *
 * A linha diária {@code VC_GRADE} sai no fim do expediente, junto da {@code VC_TERRAIN} ({@link TerrainReport}).
 */
public final class GradeSurvey {

    /** O maior lado lido; a vila maior que isso tem plano no pedaço em volta do centro (Regra 493). */
    static final int MAX_SIDE = 512;

    /** Quantos anéis a linha diária mostra: até 64 blocos do centro, e o resto. */
    private static final int RINGS_SHOWN = 5;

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
        private final GradeMemory.Kept kept;
        private final GradeOrder order;
        private final boolean[][] walked;
        private final boolean[][] opened;

        Survey(int minX, int minZ, GradePlan.Kind[][] kinds, int[][] anchors, int[][] natural, boolean[][] fronts,
               boolean[][] line, boolean[][] path, GradePlan.Result result, int[][] target, int doors, int blocked,
               long millis, GradeMemory.Kept kept, GradeOrder order, boolean[][] walked, boolean[][] opened) {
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
            this.kept = kept;
            this.order = order;
            this.walked = walked;
            this.opened = opened;
        }

        /** O que a leitura seguinte conserva deste plano (Regra 588). */
        GradeMemory.Kept kept() {
            return kept;
        }

        /**
         * As colunas fora do alvo, na ordem do Zelador (ADR-063 §3, Regras 593 e 597, {@link GradeOrder}): frente de porta e,
         * anel por anel do centro para fora, caminho, faixa das estruturas, vão entre elas, o resto perto e a margem. Cada item é {x, z, alvo, ordem, linha},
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
            return order.at(x, z, fronts[x][z] ? GradeOrder.FRONT
                    : line[x][z] || kinds[x][z] == GradePlan.Kind.PATH ? GradeOrder.ROAD
                    : kinds[x][z] == GradePlan.Kind.ANCHOR ? GradeOrder.RING : order.of(x, z, result.isSmallFeature(x, z)));
        }

        /** O anel da coluna em volta do centro (Regra 597). */
        int ring(int x, int z) {
            return GradeOrder.ringOf(order.at(x - minX, z - minZ, GradeOrder.ROAD));
        }

        /** Se dá para andar em cima da coluna, dentro ou fora do plano: ao lado dela não nasce degrau de 2 (Regra 600). */
        boolean isWalked(int x, int z) {
            return inside(x, z) && walked[x - minX][z - minZ];
        }

        /** Se a coluna é do jogador e o plano a mexe para dar passagem (Regra 603). */
        boolean opensPassage(int x, int z) {
            return inside(x, z) && opened[x - minX][z - minZ];
        }

        boolean isFront(int x, int z) {
            return inside(x, z) && fronts[x - minX][z - minZ];
        }

        /** A altura-alvo da coluna, que está na caixa. */
        int target(int x, int z) {
            return target[x - minX][z - minZ];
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
            return stepsOf(natural);
        }

        /** Os degraus maiores que 1 que sobram no próprio alvo: onde duas alturas que não cedem brigam (Regra 587). */
        public int walls() {
            return stepsOf(target);
        }

        private int stepsOf(int[][] height) {
            int steps = 0;

            for (int x = 0; x < kinds.length; x++) {
                for (int z = 0; z < kinds[0].length; z++) {
                    if (kinds[x][z] == GradePlan.Kind.OUT) {
                        continue;
                    }
                    if (x + 1 < kinds.length && kinds[x + 1][z] != GradePlan.Kind.OUT
                            && Math.abs(height[x + 1][z] - height[x][z]) > 1) {
                        steps++;
                    }
                    if (z + 1 < kinds[0].length && kinds[x][z + 1] != GradePlan.Kind.OUT
                            && Math.abs(height[x][z + 1] - height[x][z]) > 1) {
                        steps++;
                    }
                }
            }

            return steps;
        }

        /** As colunas fora do alvo nos {@value #RINGS_SHOWN} primeiros anéis, separadas por barra; o último soma os de fora (Regra 597). */
        String pendingByRing() {
            int[] byRing = new int[RINGS_SHOWN];

            work().forEach(item -> byRing[Math.min(ring(item[0], item[1]), RINGS_SHOWN - 1)]++);

            return java.util.Arrays.stream(byRing).mapToObj(String::valueOf).collect(java.util.stream.Collectors.joining("/"));
        }

        /**
         * A linha diária {@code VC_GRADE}; {@code blocked} são as portas térreas de frente tapada (Regra 528), {@code walls} os
         * degraus do alvo e {@code rings} as colunas a mexer por anel.
         */
        public String line(UUID colonyId, long day) {
            java.util.Map<GradePlan.Kind, Integer> count = new java.util.EnumMap<>(GradePlan.Kind.class);

            for (GradePlan.Kind[] row : kinds) {
                for (GradePlan.Kind kind : row) {
                    count.merge(kind, 1, Integer::sum);
                }
            }

            return String.format(java.util.Locale.ROOT,
                    "VC_GRADE version=1 colony=%s day=%d columns=%d anchors=%d doors=%d out=%d path=%d steps=%d "
                            + "pending=%d conflicts=%d ms=%d blocked=%d walls=%d rings=%s",
                    colonyId.toString().substring(0, 8), day, kinds.length * kinds[0].length,
                    count.getOrDefault(GradePlan.Kind.ANCHOR, 0), doors, count.getOrDefault(GradePlan.Kind.OUT, 0),
                    count.getOrDefault(GradePlan.Kind.PATH, 0), steps(), pending(), conflicts().size(), millis, blocked,
                    walls(), pendingByRing());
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
        List<GradeAnchors.Structure> structures = GradeAnchors.structuresOf(world, colony);
        GradeMemory.Kept last = GradeMemory.of(colony.id());
        Map<BlockBox, Integer> levels = new HashMap<>(last == null ? Map.of() : last.levels());

        boolean[][] path = new boolean[width][depth];
        boolean[][] guarded = new boolean[width][depth];

        boolean[][] walked = new boolean[width][depth];
        boolean[][] opened = readColumns(world, colony, minX, minZ, kinds, anchors, natural, path, guarded, walked, structures);

        int doors = 0;
        int blocked = 0;
        boolean[][] fronts = new boolean[width][depth];
        List<GradeCorridors.Room> rooms = new ArrayList<>();
        GradePlan.Kind[][] before = GradeFinish.copyOf(kinds);

        for (GradeAnchors.Structure structure : structures) {
            doors += GradeAnchors.of(world, structure, minX, minZ, kinds, anchors, natural, fronts, guarded, rooms, levels);
            blocked += DoorFronts.blocked(world, new BlockPos(structure.box().getMinX(), structure.box().getMinY(),
                    structure.box().getMinZ()), new BlockPos(structure.box().getMaxX(), structure.box().getMaxY(),
                    structure.box().getMaxZ()));
        }

        GradeFinish finish = GradeFinish.of(before, kinds, anchors, fronts, guarded,
                structures.stream().filter(GradeAnchors.Structure::pen).map(GradeAnchors.Structure::box).toList(), minX, minZ);
        List<BlockBox> boxes = structures.stream().map(GradeAnchors.Structure::box).toList();

        GradeHoles.fillPits(kinds, anchors, natural, minX, minZ, boxes);
        GradeHoles.fill(kinds, anchors, natural, minX, minZ, boxes);

        boolean[][] line = new boolean[width][depth];
        GradeLine road = GradeLine.of(world, colony, minX, minZ);
        int[][] lineTarget = road.smooth(kinds, natural, anchors, fronts);

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                line[x][z] = lineTarget[x][z] != CutLimit.NONE;
            }
        }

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

        // Entre estruturas próximas, patamares na altura das entradas, com a rua lisa por cima deles (Regra 592).
        int[][] terraces = GradeTerraces.levels(width, depth, rooms);
        int[][] roles = new int[width][depth];
        int[][] trunks = GradeFinish.trunks(world, kinds, natural, minX, minZ);
        int[][] closed = finish.finish(result.target(), natural, kinds, line, plan, last == null ? null : last.grade(), roles,
                trunks, minX, minZ,
                settled -> GradeTerraces.follow(settled, kinds, road.smooth(kinds, settled, anchors, fronts)), terraces);
        int[][] target = finish.shape(closed, natural, kinds, line, trunks, GradeFinish.near(boxes, width, depth, minX, minZ),
                result.smallFeatures(), opened, terraces, minX, minZ);

        return Optional.of(new Survey(minX, minZ, kinds, anchors, natural, fronts, line, path, result, target, doors, blocked,
                (System.nanoTime() - began) / 1_000_000,
                new GradeMemory.Kept(new KeptGrade(minX, minZ, target, roles), levels),
                GradeOrder.of(rooms, terraces, line, colony.center().x() - minX, colony.center().z() - minZ), walked, opened));
    }

    /** Lê cada coluna e devolve as do jogador que o plano mexe para dar passagem (Regra 603). */
    private static boolean[][] readColumns(ServerWorld world, Colony colony, int minX, int minZ, GradePlan.Kind[][] kinds,
                                           int[][] anchors, int[][] natural, boolean[][] path, boolean[][] guarded,
                                           boolean[][] walked, List<GradeAnchors.Structure> structures) {
        GradePlan.Kind[][] marked = new GradePlan.Kind[kinds.length][kinds[0].length];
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
                walked[dx][dz] = kinds[dx][dz] != GradePlan.Kind.OUT;

                boolean player = PlayerGround.isMarked(x, z);

                path[dx][dz] = kinds[dx][dz] == GradePlan.Kind.PATH && !player;

                if (walked[dx][dz] && nearMine(colony.id(), x, z, mine)) {
                    guarded[dx][dz] = kinds[dx][dz] == GradePlan.Kind.FREE && !player;
                    kinds[dx][dz] = GradePlan.Kind.OUT;
                } else if (player) {
                    marked[dx][dz] = kinds[dx][dz] == GradePlan.Kind.FREE || kinds[dx][dz] == GradePlan.Kind.PATH
                            ? kinds[dx][dz] : null;
                    kinds[dx][dz] = GradePlan.Kind.OUT;
                }
            }
        }

        boolean[][] opened = GradePlayerColumns.open(marked, walked, natural, kinds);

        for (int dx = 0; dx < kinds.length; dx++) {
            for (int dz = 0; dz < kinds[0].length; dz++) {
                path[dx][dz] |= opened[dx][dz] && kinds[dx][dz] == GradePlan.Kind.PATH;
            }
        }

        return opened;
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
        if (!state.getFluidState().isEmpty()) {
            return GradePlan.Kind.OUT;
        }

        boolean ground = GroundSmoothing.isGround(world, at, state);

        if (VillageRoad.isPathBlock(state) || StreetSurface.isStreetMaterial(state)) {
            return ground ? GradePlan.Kind.PATH : GradePlan.Kind.ANCHOR;
        }

        return ground ? GradePlan.Kind.FREE : GradePlan.Kind.OUT;
    }
}
