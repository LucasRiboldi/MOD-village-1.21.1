package com.villagecolony.fabric.work;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.CutLimit;
import com.villagecolony.core.construction.model.DoorAccess;
import com.villagecolony.core.construction.model.GradeCorridors;
import com.villagecolony.core.construction.model.GradePlan;
import com.villagecolony.core.construction.model.GradeSides;
import com.villagecolony.core.construction.model.GradeTerraces;
import com.villagecolony.core.construction.model.LevelledSides;
import com.villagecolony.core.construction.model.KeptGrade;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;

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
 *   jogador em que já se passa ({@link GradePlayerColumns}), a água e o que não é chão (árvore, telhado);</li>
 *   <li><b>âncora:</b> a frente de cada porta, na altura do piso dela, e a faixa de {@value GradeAnchors#RING} bloco em volta de
 *   cada estrutura ({@value GradeAnchors#LARGE_PEN_RING} no curral grande, com a rua que passa nela, Regra 612), na altura da
 *   entrada dela; até {@value GradeTerraces#MOST} blocos dela a proposta é chão plano, que cede (Regra 613); {@link GradeSides} o leva a oito (Regra 708);</li>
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
 * No fim, cada coluna é decidida pelo lado da construção mais perto ({@link GradeSides}, Regras 685 a 688, ADR-095): a base
 * inteira em toda a volta, degraus de 1 dali em diante e nada além de {@value GradeSides#REACH} blocos.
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
        private final DoorAccess.Reading access;
        private final GradeSides.Settled sides;

        Survey(int minX, int minZ, GradePlan.Kind[][] kinds, int[][] anchors, int[][] natural, boolean[][] fronts,
               boolean[][] line, boolean[][] path, GradePlan.Result result, int[][] target, int doors, int blocked,
               long millis, GradeMemory.Kept kept, GradeOrder order, boolean[][] walked, boolean[][] opened,
               DoorAccess.Reading access, GradeSides.Settled sides) {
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
            this.access = access;
            this.sides = sides;
        }

        /** O que a leitura seguinte conserva deste plano (Regra 588). */
        GradeMemory.Kept kept() {
            return kept;
        }

        /**
         * As colunas fora do alvo, na ordem do Zelador (ADR-063 §3, Regras 593, 597 e 617, {@link GradeOrder}): frente de porta, com a
         * ligação da que não tem caminho a pé, o degrau que corta a linha do grafo (Regra 654) e,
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
            return order.at(x, z, fronts[x][z] || access.isFirst(x, z) || stopsTheStreet(x, z) ? GradeOrder.FRONT
                    : line[x][z] || kinds[x][z] == GradePlan.Kind.PATH ? GradeOrder.ROAD
                    : kinds[x][z] == GradePlan.Kind.ANCHOR ? GradeOrder.RING : order.of(x, z, result.isSmallFeature(x, z)));
        }

        /** Se a coluna da linha do grafo faz degrau de 2 ou mais com a seguinte: ninguém passa na rua ali (Regra 654). */
        private boolean stopsTheStreet(int x, int z) {
            for (int[] side : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int nextX = x + side[0];
                int nextZ = z + side[1];

                if (line[x][z] && nextX >= 0 && nextZ >= 0 && nextX < line.length && nextZ < line[0].length
                        && line[nextX][nextZ] && Math.abs(natural[nextX][nextZ] - natural[x][z]) > 1) {
                    return true;
                }
            }

            return false;
        }

        /** O anel da coluna em volta do centro (Regra 597). */
        int ring(int x, int z) {
            return GradeOrder.ringOf(order.at(x - minX, z - minZ, GradeOrder.ROAD));
        }

        /** Se dá para andar em cima da coluna, dentro ou fora do plano: ao lado dela não nasce degrau que o plano não peça (Regra 600). */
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

        /** O lado de construção de que a coluna é (Regra 689); nulo longe de todas. */
        LevelledSides.@org.jspecify.annotations.Nullable Side sideAt(int x, int z) {
            GradeSides.Side side = sides.sideAt(x - minX, z - minZ);

            return side == null ? null : sides.inTheWorld(side, minX, minZ);
        }

        /** Se a coluna vem antes de tudo: frente de porta, ligação da porta fechada ou degrau que corta a rua. */
        boolean isUrgent(int x, int z) {
            return inside(x, z) && rank(x - minX, z - minZ) == GradeOrder.FRONT;
        }

        /** Os quatro lados de cada construção da vila. */
        List<LevelledSides.Side> sides() {
            return sides.sides(minX, minZ);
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

        /** As portas sem caminho a pé até a rua no chão de hoje (Regra 617). */
        int closedDoors() {
            return access.closed().size();
        }

        public List<GradePlan.Conflict> conflicts() {
            return result.conflicts();
        }

        /** Pares de vizinhas com degrau maior que 1 no chão de hoje, nos lados das construções (Regra 685). */
        public int steps() {
            return stepsOf(natural);
        }

        /** Os degraus maiores que 1 que sobram no próprio alvo: onde a escada entre duas bases não cabe (Regra 687). */
        public int walls() {
            return stepsOf(target);
        }

        private int stepsOf(int[][] height) {
            int steps = 0;

            for (int x = 0; x < kinds.length; x++) {
                for (int z = 0; z < kinds[0].length; z++) {
                    if (kinds[x][z] == GradePlan.Kind.OUT || sides.sideAt(x, z) == null) {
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
         * degraus do alvo, {@code rings} as colunas a mexer por anel e {@code closed} as portas sem caminho a pé, com as primeiras
         * em {@code at} (Regra 617).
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
                            + "pending=%d conflicts=%d ms=%d blocked=%d walls=%d rings=%s closed=%d at=%s",
                    colonyId.toString().substring(0, 8), day, kinds.length * kinds[0].length,
                    count.getOrDefault(GradePlan.Kind.ANCHOR, 0), doors, count.getOrDefault(GradePlan.Kind.OUT, 0),
                    count.getOrDefault(GradePlan.Kind.PATH, 0), steps(), pending(), conflicts().size(), millis, blocked,
                    walls(), pendingByRing(), closedDoors(), access.closed().stream().limit(RINGS_SHOWN)
                            .map(door -> (minX + door[0]) + "," + (minZ + door[1])).collect(java.util.stream.Collectors.joining(";", "[", "]")));
        }

        private boolean inside(int x, int z) {
            return x >= minX && z >= minZ && x - minX < kinds.length && z - minZ < kinds[0].length;
        }
    }

    /** Onde a leitura começa neste eixo: a borda da vila, ou meia leitura antes do centro quando ela não cabe inteira. */
    private static int start(int min, int max, int center) {
        return max - min < MAX_SIDE ? min : Math.clamp((long) center - MAX_SIDE / 2, min, max - MAX_SIDE + 1);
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
        GradeMemory.Levels levels = GradeMemory.Levels.after(last);

        boolean[][] path = new boolean[width][depth];
        boolean[][] guarded = new boolean[width][depth];

        boolean[][] walked = new boolean[width][depth];
        boolean[][] opened = GradeGround.read(world, colony, minX, minZ, kinds, anchors, natural, path, guarded, walked, structures);

        List<DoorFronts.Entrance> doors = new ArrayList<>();
        int blocked = 0;
        boolean[][] fronts = new boolean[width][depth];
        List<GradeSides.Base> bases = new ArrayList<>();
        int[][] caps = CutLimit.noAccess(width, depth);
        GradePlan.Kind[][] before = GradeFinish.copyOf(kinds);

        for (GradeAnchors.Structure structure : structures) {
            doors.addAll(GradeAnchors.of(world, structure, minX, minZ, kinds, anchors, natural, fronts, guarded, bases, levels));
            GradeAnchors.capLandings(world, structure, minX, minZ, caps);
            blocked += DoorFronts.blocked(world, new BlockPos(structure.box().getMinX(), structure.box().getMinY(),
                    structure.box().getMinZ()), new BlockPos(structure.box().getMaxX(), structure.box().getMaxY(),
                    structure.box().getMaxZ()));
        }

        List<GradeCorridors.Room> rooms = bases.stream().map(GradeSides.Base::room).toList();
        GradeFinish finish = GradeFinish.of(before, kinds, anchors, fronts, guarded,
                structures.stream().filter(GradeAnchors.Structure::pen).map(GradeAnchors.Structure::box).toList(), minX, minZ);
        List<BlockBox> boxes = structures.stream().map(GradeAnchors.Structure::box).toList();

        GradeHoles.fillPits(kinds, anchors, natural, minX, minZ, boxes);
        GradeHoles.fill(kinds, anchors, natural, minX, minZ, boxes);

        boolean[][] line = new boolean[width][depth];
        GradeLine road = GradeLine.of(world, colony, minX, minZ);
        boolean[][] stuck = finish.stuck();
        int[][] lineTarget = road.smooth(kinds, natural, anchors, fronts, stuck);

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
        int[][] yard = GradeTerraces.yard(width, depth, rooms);
        int[][] roles = new int[width][depth];

        finish.flatten(yard, natural, kinds, line);

        int[][] trunks = GradeFinish.trunks(world, kinds, natural, minX, minZ);
        int[][] closed = finish.finish(result.target(), natural, kinds, line, plan, last == null ? null : last.grade(), roles,
                trunks, minX, minZ,
                settled -> GradeTerraces.follow(settled, kinds, road.smooth(kinds, settled, anchors, fronts, stuck)), terraces);
        int[][] shaped = finish.shape(closed, natural, kinds, line, trunks, GradeFinish.near(boxes, width, depth, minX, minZ),
                result.smallFeatures(), opened, terraces, minX, minZ);

        // O que vale é decidido por lado de construção (Regras 685 a 688, ADR-095).
        GradeSides.Settled sides = GradeSides.settle(shaped, natural, kinds, streets(line, path), finish.fixed(opened), walked,
                caps, trunks, bases);
        // O bloco colado nos postes, montes, canteiros de rua e na boca da mina também fica reto (Regra 729).
        int[][] target = SmallPieceGround.flatten(world, colony, structures, minX, minZ, natural, sides.target(), kinds,
                streets(line, path), finish.fixed(opened), fronts);

        GradePlayerColumns.least(target, natural, kinds, opened);

        DoorAccess.Reading access = DoorFeet.access(world, doors, minX, minZ, natural, target, walked, kinds, line, path, fronts);

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                yard[x][z] = terraces[x][z] != GradeTerraces.NONE ? terraces[x][z] : yard[x][z];
            }
        }

        return Optional.of(new Survey(minX, minZ, kinds, anchors, natural, fronts, line, path, result, target, doors.size(), blocked,
                (System.nanoTime() - began) / 1_000_000,
                new GradeMemory.Kept(new KeptGrade(minX, minZ, target, roles), levels, List.copyOf(doors)),
                GradeOrder.of(rooms, yard, line, colony.center().x() - minX, colony.center().z() - minZ), walked, opened, access, sides));
    }
}
