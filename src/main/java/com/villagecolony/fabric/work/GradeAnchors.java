package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.GradeCorridors;
import com.villagecolony.core.construction.model.GradePlan;
import com.villagecolony.core.construction.model.GradeSides;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.PieceLevels;
import com.villagecolony.fabric.world.GeneratedVillages;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.function.IntSupplier;

/** As âncoras que cada estrutura põe no plano de alturas ({@link GradeSurvey}): a faixa em volta e a frente de porta. */
final class GradeAnchors {

    /** A faixa em volta de cada estrutura. */
    static final int RING = 1;

    /** A faixa livre em volta do curral grande, com a rua que passa nela (Regra 612). */
    static final int LARGE_PEN_RING = 3;

    private static final String LARGE_PEN = "colony/large_animal_pen";

    /**
     * Uma estrutura do plano: a caixa, se é da colônia, se é o curral grande, se é obra aberta, se é curral e, na plantação da
     * vila gerada, a altura do chão dela (Regra 794); na casa da vila gerada, a altura da rua que o molde dá (Regra 797).
     */
    record Structure(BlockBox box, boolean colonyBuilt, boolean largePen, boolean open, boolean pen, OptionalInt farmFloor,
                     OptionalInt street) {

        Structure(BlockBox box, boolean colonyBuilt, boolean largePen, boolean open, boolean pen) {
            this(box, colonyBuilt, largePen, open, pen, OptionalInt.empty(), OptionalInt.empty());
        }

        Structure(BlockBox box, boolean colonyBuilt, boolean largePen) {
            this(box, colonyBuilt, largePen, false, largePen);
        }

        boolean farm() {
            return farmFloor.isPresent();
        }
    }

    private GradeAnchors() {
    }

    /** As construções da colônia, a obra aberta e as peças da vila gerada. */
    static List<Structure> structuresOf(ServerWorld world, Colony colony) {
        List<Structure> structures = new ArrayList<>();
        BlockPos hub = MinecraftTypeAdapter.toBlockPos(colony.center());

        for (Building building : VillageColonyMod.BUILDINGS.ofColony(colony.id())) {
            structures.add(new Structure(BlockBox.create(MinecraftTypeAdapter.toBlockPos(building.min()),
                    MinecraftTypeAdapter.toBlockPos(building.max())), true, building.blueprint().path().equals(LARGE_PEN), false,
                    PenPlans.isPen(building.blueprint())));
        }

        VillageColonyMod.CONSTRUCTIONS.openOf(colony.id()).ifPresent(open -> structures.add(new Structure(BlockBox.create(
                MinecraftTypeAdapter.toBlockPos(open.origin()),
                MinecraftTypeAdapter.toBlockPos(open.origin()).add(open.blueprint().size().x() - 1,
                        open.blueprint().size().y() - 1, open.blueprint().size().z() - 1)), true, false, true,
                PenPlans.isPen(open.blueprint().id()))));

        Map<BlockBox, Integer> streets = PieceLevels.streetsAt(world, hub.getX(), hub.getZ());

        for (BlockBox piece : GeneratedVillages.structuresAt(world, hub.getX(), hub.getZ())) {
            Integer street = streets.get(piece);
            structures.add(new Structure(piece, false, false, false, false, OptionalInt.empty(),
                    street == null ? OptionalInt.empty() : OptionalInt.of(street)));
        }

        for (GeneratedVillages.Ground farm : GeneratedVillages.farmGroundsAt(world, hub.getX(), hub.getZ())) {
            structures.add(new Structure(farm.box(), false, false, false, false, OptionalInt.of(farm.floor()), OptionalInt.empty()));
        }

        return structures;
    }

    /**
     * A faixa em volta da estrutura, na altura da entrada dela, e a frente de cada porta. A entrada é o piso mais baixo
     * das portas, rente à soleira, e fica o mesmo depois de decidido (Regras 650 e 743); na casa da vila gerada, a rua do molde (Regra 797); sem porta, a base da construção da colônia pronta, ou a mediana do chão da faixa na peça da vila gerada
     * e na obra aberta, cuja base fica abaixo do chão com a fundação (Regra 368). A plantação da vila gerada tem a altura do chão
     * dela, um degrau abaixo da terra arada, e o chão solto dentro da caixa vai junto (Regra 794).
     *
     * @param bases recebe a estrutura com a faixa e as portas dela (ADR-095)
     * @param levels o nível já decidido de cada estrutura
     * @return as entradas da estrutura
     */
    static List<DoorFronts.Entrance> of(ServerWorld world, Structure structure, int minX, int minZ, GradePlan.Kind[][] kinds,
                                       int[][] anchors, int[][] natural, boolean[][] fronts, boolean[][] guarded,
                                       List<GradeSides.Base> bases, GradeMemory.Levels levels) {
        BlockBox box = structure.box();
        List<DoorFronts.Entrance> entrances = DoorFronts.entrances(world, new BlockPos(box.getMinX(), box.getMinY(),
                box.getMinZ()), new BlockPos(box.getMaxX(), box.getMaxY(), box.getMaxZ()));
        int ring = structure.largePen() ? LARGE_PEN_RING : RING;
        List<int[]> band = new ArrayList<>();

        for (int x = box.getMinX() - ring; x <= box.getMaxX() + ring; x++) {
            for (int z = box.getMinZ() - ring; z <= box.getMaxZ() + ring; z++) {
                int dx = x - minX;
                int dz = z - minZ;

                if ((structure.farm() || !covers(box, x, z, 0)) && dx >= 0 && dz >= 0 && dx < kinds.length && dz < kinds[0].length
                        && kinds[dx][dz] != GradePlan.Kind.OUT && kinds[dx][dz] != GradePlan.Kind.ANCHOR
                        && (kinds[dx][dz] != GradePlan.Kind.PATH || structure.largePen())) {
                    band.add(new int[] {dx, dz});
                }
            }
        }

        int level = levelOf(world, structure, entrances, () -> median(band, natural), levels);

        for (int[] cell : band) {
            kinds[cell[0]][cell[1]] = GradePlan.Kind.ANCHOR;
            anchors[cell[0]][cell[1]] = level;
        }

        cutBesideTheMine(box, minX, minZ, level, kinds, anchors, natural, guarded);

        List<int[]> doorsOf = new ArrayList<>();

        // A peça sem porta e sem chão livre em volta não tem altura de entrada: não abre corredor nem patamar.
        if (!band.isEmpty() || !entrances.isEmpty() || structure.colonyBuilt()) {
            bases.add(new GradeSides.Base(new GradeCorridors.Room(box.getMinX() - minX, box.getMinZ() - minZ,
                    box.getMaxX() - minX, box.getMaxZ() - minZ, level), ring, structure.pen(), doorsOf));
        }

        for (DoorFronts.Entrance entrance : entrances) {
            int dx = entrance.front().getX() - minX;
            int dz = entrance.front().getZ() - minZ;

            if (dx >= 0 && dz >= 0 && dx < kinds.length && dz < kinds[0].length) {
                boolean eave = natural[dx][dz] > entrance.front().getY() && DoorFronts.hasRoom(world, entrance.front());

                // Debaixo do beiral a altura lida é a do telhado: ali vale o chão que está na frente da porta (Regra 653).
                natural[dx][dz] = eave ? entrance.front().getY() : natural[dx][dz];
                kinds[dx][dz] = GradePlan.Kind.ANCHOR;
                anchors[dx][dz] = eave ? Math.max(entrance.front().getY(), entrance.level()) : entrance.level();
                fronts[dx][dz] = true;
                doorsOf.add(new int[] {dx, dz, anchors[dx][dz]});
            }
        }

        return entrances;
    }

    /**
     * As {@value DoorClearing#STEPS} primeiras colunas de fora de cada porta térrea não passam da soleira — Regra 688: o plano
     * não sobe o que a limpeza da porta tira ({@link DoorClearing}).
     */
    static void capLandings(ServerWorld world, Structure structure, int minX, int minZ, int[][] caps) {
        BlockBox box = structure.box();

        for (DoorFronts.GroundDoor door : DoorFronts.groundDoors(world, new BlockPos(box.getMinX(), box.getMinY(), box.getMinZ()),
                new BlockPos(box.getMaxX(), box.getMaxY(), box.getMaxZ()))) {
            for (int step = 1; step <= DoorClearing.STEPS; step++) {
                BlockPos at = door.at().offset(door.out(), step);
                int dx = at.getX() - minX;
                int dz = at.getZ() - minZ;

                if (!covers(box, at.getX(), at.getZ(), 0) && dx >= 0 && dz >= 0 && dx < caps.length && dz < caps[0].length) {
                    caps[dx][dz] = Math.min(caps[dx][dz], at.getY() - 1);
                }
            }
        }
    }

    /**
     * A altura da rua desta construção. Na casa da vila gerada é a do molde (Regra 797, ADR-112). Nas outras é a medida, e a que
     * foi medida em cima de um objeto só vale enquanto ele está ali: não fica guardada (Regra 795).
     */
    private static int levelOf(ServerWorld world, Structure structure, List<DoorFronts.Entrance> entrances, IntSupplier ground,
                               GradeMemory.Levels levels) {
        if (structure.farm()) {
            return structure.farmFloor().getAsInt();
        }

        if (structure.street().isPresent()) {
            int street = structure.street().getAsInt();

            // Um abaixo da rua do molde é degrau, e fica; o que foi medido acima dela é coisa ou terra na frente da porta.
            return entrances.stream().mapToInt(DoorFronts.Entrance::level).min().orElse(street) == street - 1 ? street - 1 : street;
        }

        if (entrances.isEmpty()) {
            return structure.colonyBuilt() && !structure.open() ? structure.box().getMinY()
                    : levels.grounds().computeIfAbsent(structure.box(), ignored -> ground.getAsInt());
        }

        DoorFronts.Entrance lowest = entrances.stream().min(Comparator.comparingInt(DoorFronts.Entrance::level)).get();
        Integer kept = levels.entries().get(structure.box());

        if (structure.open() || (kept == null && !GradeGround.isSoil(world.getBlockState(lowest.front())))) {
            return lowest.level();
        }

        return levels.entries().computeIfAbsent(structure.box(), ignored -> lowest.level());
    }

    /**
     * O chão acima da base da casa colada na mina desce até a base (Regra 544), e o da folga mais longe desce só o que falta
     * para subir dela em degraus de 1 (Regra 754); o resto da folga da boca fica fora do plano, e nada ali é aterrado
     * (Regra 356).
     */
    private static void cutBesideTheMine(BlockBox box, int minX, int minZ, int level, GradePlan.Kind[][] kinds,
                                         int[][] anchors, int[][] natural, boolean[][] guarded) {
        Deque<int[]> cut = new ArrayDeque<>();

        for (int x = box.getMinX() - RING; x <= box.getMaxX() + RING; x++) {
            for (int z = box.getMinZ() - RING; z <= box.getMaxZ() + RING; z++) {
                if (isGuarded(x - minX, z - minZ, guarded) && natural[x - minX][z - minZ] > level) {
                    cut.add(new int[] {x - minX, z - minZ, level});
                }
            }
        }

        cut.forEach(at -> kinds[at[0]][at[1]] = GradePlan.Kind.OUT);

        while (!cut.isEmpty()) {
            int[] at = cut.remove();

            if (kinds[at[0]][at[1]] != GradePlan.Kind.OUT) {
                continue;
            }

            kinds[at[0]][at[1]] = GradePlan.Kind.ANCHOR;
            anchors[at[0]][at[1]] = at[2];

            for (int[] side : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int dx = at[0] + side[0];
                int dz = at[1] + side[1];

                if (isGuarded(dx, dz, guarded) && natural[dx][dz] > at[2] + 1) {
                    cut.add(new int[] {dx, dz, at[2] + 1});
                }
            }
        }
    }

    private static boolean isGuarded(int dx, int dz, boolean[][] guarded) {
        return dx >= 0 && dz >= 0 && dx < guarded.length && dz < guarded[0].length && guarded[dx][dz];
    }

    private static int median(List<int[]> band, int[][] natural) {
        int[] heights = band.stream().mapToInt(cell -> natural[cell[0]][cell[1]]).sorted().toArray();

        return heights.length == 0 ? 0 : heights[heights.length / 2];
    }

    private static boolean covers(BlockBox box, int x, int z, int grow) {
        return x >= box.getMinX() - grow && x <= box.getMaxX() + grow && z >= box.getMinZ() - grow
                && z <= box.getMaxZ() + grow;
    }
}
