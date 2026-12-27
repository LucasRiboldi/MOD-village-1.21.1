package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.PathTerrain;
import com.villagecolony.core.type.ColonyPos;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;

/**
 * O terreno do mundo como o traçado do caminho o enxerga — Regra 123.
 *
 * <p><b>O caminho não destrói construção</b> (autor, 27-10): coluna com casa ou obra da colônia, peça
 * da vila que não seja chão do bioma, bloco do jogador ou água não tem chão para caminho. O que se corta
 * ({@code VillagePathPlanner.MAX_CUT}) e o buraco que se cobre são sempre chão natural. Chunk fora de memória
 * não é lido (ADR-002): a coluna fica proibida e o traçado passa por outro lado ou espera.
 */
public final class WorldPathTerrain implements PathTerrain {

    /** Quanto acima e abaixo da altura de referência se procura o chão. */
    static final int ABOVE = 3;
    static final int BELOW = 6;

    /** Quantos blocos livres bastam em cima do caminho: com 2 livres o aldeão passa por baixo de laje e telhado (Regra 231). */
    static final int CLEARANCE = 2;

    private final ServerWorld world;
    private final UUID colonyId;
    private final List<Building> buildings;
    private final Optional<ConstructionProject> open;
    private final Optional<ColonyPos> mine;

    /** Quanto em volta da entrada da mina o caminho não passa: o caracol e a borda dele. */
    public static final int MINE_CLEARANCE = com.villagecolony.core.construction.model.MineShaft.HELIX_SIDE
            + com.villagecolony.core.construction.model.MineShaft.STAIR_LANES + 2;

    /** O terreno do traçado: a água nunca é chão (Regra 264). */
    public WorldPathTerrain(ServerWorld world, UUID colonyId) {
        this.world = world;
        this.colonyId = colonyId;
        this.buildings = List.copyOf(VillageColonyMod.BUILDINGS.ofColony(colonyId));
        this.open = VillageColonyMod.CONSTRUCTIONS.openOf(colonyId);
        this.mine = VillageColonyMod.MINES.of(colonyId)
                .map(found -> found.camp().map(Mine.Camp::mouth).orElse(found.shaft().entry()));
    }

    /** As colunas que o calçador recusou: a busca da ligação passa por outro lado (Regra 295). */
    private java.util.Set<Long> refused = java.util.Set.of();

    /**
     * O terreno do traçado com as colunas recusadas pelo calçador como bloqueio — Regra 295: a ligação achada pela busca
     * é a que o calçador consegue fazer, e não some na releitura seguinte por ter sido recusada.
     */
    public WorldPathTerrain(ServerWorld world, UUID colonyId, java.util.Set<Long> refused) {
        this(world, colonyId);
        this.refused = java.util.Set.copyOf(refused);
    }

    /** O que já foi lido neste traçado: cada coluna se lê uma vez (o traçado lia milhões de vezes, Spark S3FcIdzPmh). */
    private final java.util.Map<Long, OptionalInt> grounds = new java.util.HashMap<>();
    private final java.util.Map<Long, Boolean> blockedColumns = new java.util.HashMap<>();

    /** As colunas de chão original da vila que o calçador recusa: a linha passa, sem calçar (Regra 437). */
    private final java.util.Set<Long> walkOnly = new java.util.HashSet<>();

    /** As colunas da frente de porta e de portão: chão em qualquer material sólido (Regra 291). */
    private final java.util.Set<Long> anyFloor = new java.util.HashSet<>();

    /** A frente de cada porta e as quatro colunas em volta: fora da folga da boca da mina (Regra 371). */
    private final java.util.Set<Long> doorSides = new java.util.HashSet<>();

    /**
     * Regra 291: a frente de cada porta e portão tem chão para o grafo na altura do piso, seja qual for o material —
     * pedra, tábua ou outro sólido. A leitura já guardada destas colunas é refeita.
     */
    public void floorAnywhereAt(java.util.Collection<com.villagecolony.core.type.ColonyPos> fronts) {
        fronts.forEach(at -> anyFloor.add(com.villagecolony.core.construction.model.ColonyRoads.column(at.x(), at.z())));
        grounds.clear();

        // A frente da porta e as colunas em volta dela não são folga da boca da mina (Regra 371).
        for (com.villagecolony.core.type.ColonyPos front : fronts) {
            for (int[] side : new int[][] {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                doorSides.add(com.villagecolony.core.construction.model.ColonyRoads.column(front.x() + side[0],
                        front.z() + side[1]));
            }
        }

        blockedColumns.clear();
    }

    @Override
    public OptionalInt groundY(int x, int z, int nearY) {
        long key = ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (nearY & 0xFFF);
        OptionalInt known = grounds.get(key);

        if (known == null) {
            known = readGroundY(x, z, nearY);
            grounds.put(key, known);
        }

        return known;
    }

    private OptionalInt readGroundY(int x, int z, int nearY) {
        if (!world.isChunkLoaded(x >> 4, z >> 4)) {
            return OptionalInt.empty();
        }

        for (int y = nearY + ABOVE; y >= nearY - BELOW; y--) {
            BlockPos at = new BlockPos(x, y, z);
            BlockState state = world.getBlockState(at);

            // Regra 331: o fardo de feno no chão é atravessado, como ar.
            if (state.isAir() || (LotGround.isNothing(state) && state.getFluidState().isEmpty())
                    || PathObstacles.isCrossable(at, state)) {
                continue;
            }

            if (!state.getFluidState().isEmpty()) {
                return OptionalInt.empty();
            }

            // Regra 307: o bloco pendurado (beiral, laje do telhado) com chão apoiado mais abaixo não é chão: segue descendo.
            if (hangsOverFloor(at, nearY - BELOW)) {
                continue;
            }

            // Regra 291: a frente da porta e o piso da rua têm chão, mesmo que o calçamento os recuse.
            boolean floor = anyFloor.contains(com.villagecolony.core.construction.model.ColonyRoads.column(x, z))
                    || VillageRoad.isStreetPlank(world, at, state) || MineYard.isYard(at, state)
                    || VillageRoad.isNativeBiomeStreet(world, at, state);

            // Regra 663: a rua não passa por cima da borda do poço ou da fonte.
            if (!floor && WellRim.isRim(world, at)) {
                return OptionalInt.empty();
            }

            // O caminho de terra e o de areia já são rua (Regra 438: a rua do deserto nasce em caminho de areia).
            if (!VillageRoad.isPathBlock(state) && !floor && RoadPaving.refusalOfTheGround(world, at, state).isPresent()
                    && !(VillageRoad.takesDesertPath(world, at, state) && !insideABuilding(x, z))) {
                // Regra 437: o chão original da vila fora das construções é passagem, como a praça de arenito do sino;
                // no deserto todo chão cheio da linha se calça (Regra 440).
                if (!isVillageFloor(x, z, at, state)) {
                    return OptionalInt.empty();
                }

                walkOnly.add(com.villagecolony.core.construction.model.ColonyRoads.column(x, z));
            }

            return builtAbove(at) ? OptionalInt.empty() : OptionalInt.of(y);
        }

        return OptionalInt.empty();
    }

    /**
     * Se o bloco é teto de uma passagem — {@link #CLEARANCE} blocos de ar logo abaixo e um chão sólido mais abaixo, até
     * {@code lowest}: está pendurado, como o beiral do telhado sobre a frente da porta (Regra 307).
     */
    private boolean hangsOverFloor(BlockPos at, int lowest) {
        for (int gap = 1; gap <= CLEARANCE; gap++) {
            BlockState below = world.getBlockState(at.down(gap));

            if (!(below.isAir() || LotGround.isNothing(below)) || !below.getFluidState().isEmpty()) {
                return false;
            }
        }

        for (int y = at.getY() - CLEARANCE - 1; y >= lowest; y--) {
            BlockState state = world.getBlockState(new BlockPos(at.getX(), y, at.getZ()));

            if (!state.isAir() && !LotGround.isNothing(state)) {
                return true;
            }
        }

        return false;
    }

    /** Até onde acima do piso a coluna tem de ficar livre ou natural. */
    private static final int CUT_HEIGHT = TreeClearing.HEADROOM;

    @Override
    public boolean canCut(int x, int z, int floorY) {
        if (blocked(x, z) || !world.isChunkLoaded(x >> 4, z >> 4)) {
            return false;
        }

        BlockPos floor = new BlockPos(x, floorY, z);
        BlockState ground = world.getBlockState(floor);

        if (!(SiteSurroundings.isNaturalGround(ground) || VillageRoad.isPathBlock(ground))
                || !BlockProtection.mayDigOut(world, floor, ground)) {
            return false;
        }

        for (int up = 1; up <= CUT_HEIGHT; up++) {
            BlockPos at = floor.up(up);
            BlockState state = world.getBlockState(at);

            if (state.isAir() || LotGrowth.isLooseGrowth(state) || PathObstacles.isCrossable(at, state)
                    || (LotGround.isNothing(state) && state.getFluidState().isEmpty())) {
                continue;
            }

            if (!state.getFluidState().isEmpty() || !SiteSurroundings.isNaturalGround(state)
                    || !BlockProtection.mayDigOut(world, at, state)) {
                return false;
            }
        }

        // Chão logo acima do corte é morro: abriria um túnel.
        BlockState above = world.getBlockState(floor.up(CUT_HEIGHT + 1));

        return !SiteSurroundings.isNaturalGround(above);
    }

    @Override
    public boolean takesPaving(int x, int z) {
        return !walkOnly.contains(com.villagecolony.core.construction.model.ColonyRoads.column(x, z));
    }

    @Override
    public boolean canCutRoadStep(int x, int z, int floorY) {
        BlockPos below = new BlockPos(x, floorY - 1, z);
        return takesPaving(x, z) && !PlayerGround.isMarked(x, z) && canCut(x, z, floorY)
                && world.getBlockState(below).isSideSolidFullSquare(world, below, net.minecraft.util.math.Direction.UP);
    }

    /** Bloco cheio da vila gerada, fora da caixa das construções e não posto pela colônia (Regra 437). */
    private boolean isVillageFloor(int x, int z, BlockPos at, BlockState state) {
        return state.isOpaqueFullCube(world, at) && BlockProtection.isVillageOriginal(world, at)
                && !BlockProtection.isColonyBuilt(at) && !insideABuilding(x, z);
    }

    @Override
    public boolean blocked(int x, int z) {
        if (refused.contains(com.villagecolony.core.construction.model.ColonyRoads.column(x, z))) {
            return true;
        }

        return blockedColumns.computeIfAbsent(com.villagecolony.core.construction.model.ColonyRoads.column(x, z),
                ignored -> readBlocked(x, z));
    }

    /** A coluna está na caixa de uma construção, num pedaço carregado e sem recusa do calçador (Regra 223). */
    @Override
    public boolean insideABuilding(int x, int z) {
        if (refused.contains(com.villagecolony.core.construction.model.ColonyRoads.column(x, z)) || !world.isChunkLoaded(x >> 4, z >> 4)) {
            return false;
        }

        for (Building building : buildings) {
            if (inside(x, z, building.min(), building.max())) {
                return true;
            }
        }

        return false;
    }

    /**
     * O motivo do bloqueio, para o log da entrada solta (Regra 367): Br recusada pelo calçador, Bu chunk fora da memória,
     * Bb construção, Bm folga da boca da mina, Bo obra aberta.
     */
    @Override
    public String blockedWhy(int x, int z) {
        if (refused.contains(com.villagecolony.core.construction.model.ColonyRoads.column(x, z))) {
            return "Br";
        }

        if (!world.isChunkLoaded(x >> 4, z >> 4)) {
            return "Bu";
        }

        for (Building building : buildings) {
            if (inside(x, z, building.min(), building.max())) {
                return "Bb";
            }
        }

        return isMineClearance(x, z) ? "Bm" : "Bo";
    }

    private boolean isMineClearance(int x, int z) {
        // A leitura de portões pode descobrir o arco depois que este terreno foi criado (Regra 356).
        boolean fallback = mine.filter(entry -> Math.abs(x - entry.x()) <= MINE_CLEARANCE
                && Math.abs(z - entry.z()) <= MINE_CLEARANCE).isPresent() && MineMouths.of(colonyId).isEmpty();
        return (fallback || MineMouths.isNear(colonyId, x, z))
                && !MineYard.isYardColumn(world, x, z)
                && !MineMouths.isApproach(world, colonyId, x, z)
                && !(doorSides.contains(com.villagecolony.core.construction.model.ColonyRoads.column(x, z))
                        && !isStairColumn(x, z));
    }

    /** Se a coluna é da escada do primeiro nível de alguma boca desta colônia: ele fica fechado para o caminho. */
    private boolean isStairColumn(int x, int z) {
        for (java.util.Map.Entry<BlockPos, net.minecraft.util.math.Direction> mouth : MineMouths.of(colonyId).entrySet()) {
            for (BlockPos cell : MineMouths.stairCells(mouth.getKey(), mouth.getValue())) {
                if (cell.getX() == x && cell.getZ() == z) {
                    return true;
                }
            }
        }

        return false;
    }

    private boolean readBlocked(int x, int z) {
        if (!world.isChunkLoaded(x >> 4, z >> 4)) {
            return true;
        }

        for (Building building : buildings) {
            if (inside(x, z, building.min(), building.max())) {
                return true;
            }
        }

        // A boca da mina é buraco de propósito: o caminho que aterra fecharia a escada (playtest 0.3.97).
        // Sobre o pátio de pedra da boca a folga não vale: ele já é chão, e o buraco da escada não tem chão (Regra 293).
        // A boca da superfície também, depois que a mina desce (Regra 356).
        if (isMineClearance(x, z)) {
            return true;
        }

        return open.filter(project -> {
            ColonyPos origin = project.origin();
            ColonyPos size = project.blueprint().size();

            return inside(x, z, origin, new ColonyPos(origin.x() + size.x() - 1, origin.y(), origin.z() + size.z() - 1));
        }).isPresent();
    }

    /** Construção em cima do chão, na altura do corte e do caminho: a coluna é de alguém. */
    private boolean builtAbove(BlockPos ground) {
        for (int up = 1; up <= CLEARANCE; up++) {
            BlockPos at = ground.up(up);
            BlockState state = world.getBlockState(at);

            if (state.isAir() || LotGround.isNothing(state) || PathObstacles.isCrossable(at, state)) {
                continue;
            }

            if (!BlockProtection.mayDigOut(world, at, state)) {
                return true;
            }
        }

        return false;
    }

    private static boolean inside(int x, int z, ColonyPos min, ColonyPos max) {
        return x >= min.x() && x <= max.x() && z >= min.z() && z <= max.z();
    }
}
