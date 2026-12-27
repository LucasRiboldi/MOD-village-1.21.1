package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.VillageBlend;
import com.villagecolony.core.construction.model.VillageCore;
import com.villagecolony.core.construction.model.VillageShore;
import com.villagecolony.core.construction.model.VillageSurface;
import com.villagecolony.core.type.ServerMemory;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.StructureTags;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.noise.NoiseConfig;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * O solo da vila na geração do chunk — autor, 2026-10-29. Roda no começo da colocação de estruturas e features de
 * cada chunk ({@code ChunkGenerator.generateFeatures}), com o terreno pronto e antes de as peças da vila serem
 * postas: as ruas do Minecraft seguem a altura de geração da coluna, que o corte leva junto (Regra 250), então nascem
 * sobre o chão novo.
 *
 * <p>A conta é do {@link VillageBlend}: na vila (cada peça + {@link #CORE_PAD}, e a casa com o patamar dela, Regras 347 e 730), degrau
 * de 1 e buraco tampado, em faixas de altura no morro (Regra 747); em volta, até {@link #REACH}, a mistura suave do topo de verdade com o
 * nível da vila, numa faixa de 4 vezes o desnível. Calculada uma vez por vila, com a planta inteira dela e a altura natural do gerador, e
 * guardada: todos os chunks da vila veem a mesma. Cada chunk só mexe nas próprias colunas — corta ou aterra com o bloco de cima e o de
 * baixo da própria coluna, tampa os vãos de caverna logo abaixo, e a árvore em pé sobre o chão cortado sai inteira. A faixa de praia segue
 * as peças, incluindo ruas, e desce até o leito. Cada peça sobre água ganha solo (Regra 288 e ADR-063, decisão 4).
 */
public final class VillageGround {

    static {
        ServerMemory.register(VillageGround.class, VillageGround::clearAll);
    }

    /** Até onde, além das peças, o chão da vila mistura com o terreno natural — e a vila referencia os chunks. */
    public static final int REACH = VillageBlend.MAX_WIDTH;

    /** O miolo seco de degrau 1: cada peça e mais esta folga em volta dela (Regra 347). */
    static final int CORE_PAD = 4;

    /** Até quantos chunks do início da vila o jogo procura a referência ({@code addStructureReferences}). */
    static final int REFERENCE_CHUNKS = 8;

    /**
     * De quantos em quantos blocos se lê a altura natural do gerador (o meio é interpolado). Cada leitura custa o
     * ruído de uma coluna inteira: com 4, uma vila da taiga levou 20 s; a conta em volta parte do topo de verdade.
     */
    static final int SAMPLE = 8;

    /** Quantos blocos acima do mapa de altura a varredura do topo começa. */
    static final int SCAN_ABOVE = 16;

    /** Quantos blocos abaixo do chão novo os vãos de caverna são tampados. */
    static final int CAP = 8;

    /** Quantos blocos de tronco e folha uma árvore tirada tem no máximo. */
    static final int TREE_BLOCKS = 600;

    /** O raio da árvore tirada em volta do tronco. */
    static final int TREE_RADIUS = 8;

    /** Vilas guardadas ao mesmo tempo; a geração vai e volta entre poucas. */
    static final int CACHED = 32;

    /** A conta de uma vila: o canto de menor x e z, o papel de cada coluna e a mistura ({@link VillageBlend.Shape}). */
    static final class Plan {
        private final int minX;
        private final int minZ;
        private final VillageSurface.Kind[][] kinds;
        private final VillageShore shore;
        private final VillageBlend.Shape shape;
        private final Map<Long, Integer> doorFronts;
        private final Map<Long, Integer> aprons;

        Plan(int minX, int minZ, VillageSurface.Kind[][] kinds, VillageShore shore, VillageBlend.Shape shape,
             Map<Long, Integer> doorFronts, Map<Long, Integer> aprons) {
            this.aprons = Map.copyOf(aprons);
            this.minX = minX;
            this.minZ = minZ;
            this.kinds = kinds;
            this.shore = shore;
            this.shape = shape;
            this.doorFronts = Map.copyOf(doorFronts);
        }

        /** A altura do patamar da casa, se a coluna é dele (Regras 305 e 730). */
        Integer apronFloor(int x, int z) {
            return aprons.get(com.villagecolony.core.construction.model.ColonyRoads.column(x, z));
        }

        /** O piso da porta, se a coluna é a frente de uma porta da vila (Regra 303). */
        Integer doorFloor(int x, int z) {
            return doorFronts.get(com.villagecolony.core.construction.model.ColonyRoads.column(x, z));
        }

        boolean covers(int x, int z) {
            return x >= minX && z >= minZ && x < minX + kinds.length && z < minZ + kinds[0].length;
        }

        /** Se a coluna muda: chão (nem casa, nem água) da vila, ou em volta com peso. */
        boolean shapes(int x, int z) {
            return covers(x, z) && kinds[x - minX][z - minZ] == VillageSurface.Kind.FREE
                    && shape.shapes(x - minX, z - minZ);
        }

        /** A altura nova da coluna, partindo do topo de verdade. */
        int targetFor(int x, int z, int top) {
            return shape.target(x - minX, z - minZ, top);
        }

        boolean drainsWater(int x, int z) {
            return covers(x, z) && shore.drainsWater(x - minX, z - minZ);
        }

        /** Se a coluna é de peça fixa (casa, lampião, enfeite), que ganha base quando está sobre água (Regra 288). */
        boolean founds(int x, int z) {
            return covers(x, z) && kinds[x - minX][z - minZ] == VillageSurface.Kind.FIXED;
        }
    }

    private static final Map<String, Plan> PLANS = new LinkedHashMap<>(CACHED, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Plan> eldest) {
            return size() > CACHED;
        }
    };

    private VillageGround() {
    }

    /**
     * A caixa com que a vila referencia os chunks: as peças mais {@link #REACH}, para a faixa em volta ser moldada;
     * a de qualquer outra estrutura fica a do jogo.
     */
    public static BlockBox referenceBox(StructureWorldAccess world, StructureStart start, BlockBox vanilla) {
        var registry = world.getRegistryManager().get(RegistryKeys.STRUCTURE);

        if (!start.hasChildren() || !registry.getEntry(start.getStructure()).isIn(StructureTags.VILLAGE)) {
            return vanilla;
        }

        return encompass(vanilla, piecesOf(start).expand(REACH));
    }

    /** Molda as colunas deste chunk que ficam na área de uma vila. */
    public static void shape(StructureWorldAccess world, Chunk chunk, StructureAccessor structures,
                             ChunkGenerator generator) {
        ChunkPos pos = chunk.getPos();
        var registry = world.getRegistryManager().get(RegistryKeys.STRUCTURE);

        for (StructureStart start : structures.getStructureStarts(pos,
                structure -> registry.getEntry(structure).isIn(StructureTags.VILLAGE))) {
            if (!start.hasChildren()) {
                continue;
            }

            Plan plan = planOf(world, start, generator);
            VillageSoil soil = VillageSoil.of(chunk);

            for (int lx = 0; lx < 16; lx++) {
                for (int lz = 0; lz < 16; lz++) {
                    int x = pos.getStartX() + lx;
                    int z = pos.getStartZ() + lz;
                    shapeColumn(world, chunk, x, z, plan, soil);
                }
            }
        }
    }

    /** Aplica o plano à coluna de verdade, inclusive quando a amostragem do mundo erra a linha da água. */
    static void shapeColumn(StructureWorldAccess world, Chunk chunk, int x, int z, Plan plan, VillageSoil soil) {
        if (!plan.covers(x, z)) {
            return;
        }

        int localX = x - plan.minX;
        int localZ = z - plan.minZ;
        Integer door = plan.doorFloor(x, z);
        Integer apron = plan.apronFloor(x, z);
        boolean founds = plan.founds(x, z);
        boolean shapesLand = plan.shapes(x, z);
        boolean shapesShore = plan.shore.shapes(localX, localZ);
        if (door == null && apron == null && !founds && !shapesLand && !shapesShore) {
            return;
        }

        int from = chunk.sampleHeightmap(Heightmap.Type.OCEAN_FLOOR_WG, x & 15, z & 15) + SCAN_ABOVE;
        int top = topOf(chunk, x, z, from);
        int target = plan.targetFor(x, z, top);
        boolean wet = VillageSoil.isWet(chunk, x, z, top);
        // As peças, entradas e patamares conservam o apoio (Regras 288, 303, 304 e 305). O patamar para na água que a
        // margem da vila não aterra (Regra 730).
        if (door != null) {
            DoorFronts.shape(world, chunk, x, z, top, door, soil);
        } else if (apron != null && (!wet || plan.drainsWater(x, z))) {
            column(world, chunk, x, z, top, apron, true, soil);
        } else if (founds && apron == null) {
            PieceGround.found(world, chunk, x, z, top, target, soil);
        } else if (shapesShore && wet) {
            if (plan.shore.supportsPiece(localX, localZ)) {
                column(world, chunk, x, z, top, target, true, soil);
            } else {
                soil.fillShore(chunk, x, z, top, target, plan.shore.offset(localX, localZ));
            }
        } else if (shapesLand) {
            column(world, chunk, x, z, top, target, plan.drainsWater(x, z), soil);
        }
    }

    /** A superfície da vila, calculada na primeira vez que um chunk dela é gerado. */
    static Plan planOf(StructureWorldAccess world, StructureStart start, ChunkGenerator generator) {
        String key = world.getSeed() + "/" + start.getPos() + "/" + start.getStructure().getType();

        synchronized (PLANS) {
            Plan plan = PLANS.get(key);

            if (plan == null) {
                plan = plan(world, start, generator);
                PLANS.put(key, plan);
            }

            return plan;
        }
    }

    private static Plan plan(StructureWorldAccess world, StructureStart start, ChunkGenerator generator) {
        long began = System.nanoTime();
        BlockBox pieces = piecesOf(start);
        int minX = pieces.getMinX() - REACH;
        int minZ = pieces.getMinZ() - REACH;
        int width = pieces.getMaxX() - pieces.getMinX() + 1 + 2 * REACH;
        int depth = pieces.getMaxZ() - pieces.getMinZ() + 1 + 2 * REACH;
        NoiseConfig noise = world.toServerWorld().getChunkManager().getNoiseConfig();

        int[][] natural = new int[width][depth];
        VillageSurface.Kind[][] kinds = new VillageSurface.Kind[width][depth];
        VillageBlend.Area reach = reachOf(start.getPos(), minX, minZ, width, depth);
        VillageShore shore = new VillageShore(VillagePieces.footprints(start, minX, minZ, 0),
                width, depth, minX, minZ, reach);
        int samplesX = (width - 1) / SAMPLE + 2;
        int samplesZ = (depth - 1) / SAMPLE + 2;
        int[][] ground = new int[samplesX][samplesZ];
        int[][] water = new int[samplesX][samplesZ];

        for (int i = 0; i < samplesX; i++) {
            for (int j = 0; j < samplesZ; j++) {
                int x = minX + i * SAMPLE;
                int z = minZ + j * SAMPLE;
                ground[i][j] = generator.getHeight(x, z, Heightmap.Type.OCEAN_FLOOR_WG, world, noise) - 1;
                water[i][j] = generator.getHeight(x, z, Heightmap.Type.WORLD_SURFACE_WG, world, noise) - 1;
            }
        }

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                int i = x / SAMPLE;
                int j = z / SAMPLE;
                double fx = (x % SAMPLE) / (double) SAMPLE;
                double fz = (z % SAMPLE) / (double) SAMPLE;
                double floor = ground[i][j] * (1 - fx) * (1 - fz) + ground[i + 1][j] * fx * (1 - fz)
                        + ground[i][j + 1] * (1 - fx) * fz + ground[i + 1][j + 1] * fx * fz;
                int nearI = fx < 0.5 ? i : i + 1;
                int nearJ = fz < 0.5 ? j : j + 1;
                boolean wet = water[nearI][nearJ] > ground[nearI][nearJ];

                // A altura de referência na água é a da superfície, inclusive ao assentar as peças sobre ela.
                natural[x][z] = wet ? water[nearI][nearJ] : (int) Math.round(floor);
                kinds[x][z] = VillageCore.waterKind(wet, shore.drainsWater(x, z));
            }
        }

        VillageCore core = VillagePieces.coreOf(start, natural, kinds, minX, minZ, world.toServerWorld().getStructureTemplateManager(),
                world.getRegistryManager());
        // As peças rígidas (as casas) assentam no solo suavizado, em patamares no morro, e viram o piso fixo (Regras 296 e 747).
        Map<Long, Integer> doorFronts = new java.util.HashMap<>();
        Map<Long, Integer> aprons = new java.util.HashMap<>();
        String placed = VillagePieces.settle(start, natural, kinds, core, reach, minX, minZ,
                world.toServerWorld().getStructureTemplateManager(), world.getRegistryManager(), doorFronts, aprons,
                com.villagecolony.core.construction.model.VillageTerraces.cut(natural, kinds, core, generator.getSeaLevel() - 1));
        VillageBlend.Shape shape = VillageBlend.shape(natural, kinds, core, reach);

        // A área moldada, o miolo, as peças fixas e quanto andaram, para medir o chão depois (scripts/ground_report.py).
        VillageColonyMod.LOGGER.info("VC_GROUND {\"minX\":{},\"minZ\":{},\"width\":{},\"depth\":{},\"reach\":{},"
                        + "\"core\":{},\"ms\":{},{}}", minX, minZ, width, depth, REACH, CORE_PAD,
                (System.nanoTime() - began) / 1_000_000, placed);

        return new Plan(minX, minZ, kinds, shore, shape, doorFronts, aprons);
    }

    /**
     * O que a mistura alcança: até 8 chunks do início da vila, onde o jogo procura a referência, e só dentro da área
     * calculada, para ela acabar rente ao terreno (Regra 730).
     */
    static VillageBlend.Area reachOf(ChunkPos origin, int minX, int minZ, int width, int depth) {
        return new VillageBlend.Area(
                Math.max(0, (origin.x - REFERENCE_CHUNKS) * 16 - minX), Math.max(0, (origin.z - REFERENCE_CHUNKS) * 16 - minZ),
                Math.min(width - 1, (origin.x + REFERENCE_CHUNKS) * 16 + 15 - minX),
                Math.min(depth - 1, (origin.z + REFERENCE_CHUNKS) * 16 + 15 - minZ));
    }

    /** A caixa de todas as peças da vila. */
    private static BlockBox piecesOf(StructureStart start) {
        BlockBox pieces = null;

        for (StructurePiece piece : start.getChildren()) {
            pieces = pieces == null ? piece.getBoundingBox() : encompass(pieces, piece.getBoundingBox());
        }

        return java.util.Objects.requireNonNull(pieces, "a vila sem peças não é moldada");
    }

    /** {@link #column(StructureWorldAccess, Chunk, int, int, int, int, boolean, VillageSoil)} com o solo do chunk. */
    static void column(StructureWorldAccess world, Chunk chunk, int x, int z, int top, int target, boolean drainWater) {
        column(world, chunk, x, z, top, target, drainWater, VillageSoil.of(chunk));
    }

    /**
     * Corta ou aterra a coluna de {@code top} até {@code target}, com o bloco de cima e o de baixo que a coluna já tinha, e tampa os
     * vãos logo abaixo. A coluna com água fica como está fora da vila e, dentro dela ({@code drainWater}), vira chão
     * ({@link VillageSoil#fill}, Regra 288). A árvore em pé sobre o chão cortado sai inteira.
     */
    static void column(StructureWorldAccess world, Chunk chunk, int x, int z, int top, int target, boolean drainWater,
                       VillageSoil soil) {
        BlockPos.Mutable at = new BlockPos.Mutable(x, top + 1, z);

        if (top <= chunk.getBottomY()) {
            return;
        }

        if (VillageSoil.isWet(chunk, x, z, top)) {
            if (drainWater) {
                soil.fill(chunk, x, z, top, target);
            }

            return;
        }

        BlockState surface = chunk.getBlockState(at.setY(top));
        BlockState below = chunk.getBlockState(at.setY(top - 1));
        // Sob areia, arenito; terra só fora do deserto (Regra 363). Na geração não há mundo para ler o bioma.
        BlockState fill = BiomeSoil.fillUnder(null, at.toImmutable(), surface, below);

        if (surface.isAir() || !surface.getFluidState().isEmpty()
                || !safeColumn(chunk, x, z, top, target, drainWater)) {
            return;
        }

        if (top > target && chunk.getBlockState(at.setY(top + 1)).isIn(BlockTags.LOGS)) {
            removeTree(world, at.toImmutable());
        }

        for (int y = top; y > target; y--) {
            chunk.setBlockState(at.setY(y), Blocks.AIR.getDefaultState(), false);
        }

        for (int y = top; y < target; y++) {
            chunk.setBlockState(at.setY(y), fill, false);
        }

        chunk.setBlockState(at.setY(target), surface, false);

        for (int y = target - 1; y >= target - CAP && y > chunk.getBottomY(); y--) {
            BlockState state = chunk.getBlockState(at.setY(y));

            if (state.isAir()) {
                chunk.setBlockState(at, y >= target - 2 ? fill : Blocks.STONE.getDefaultState(), false);
            } else if (y >= target - 2 && top > target && SiteSurroundings.isNaturalGround(state)) {
                // O chão cortado ganha o mesmo subsolo do de antes, e não a pedra crua.
                chunk.setBlockState(at, fill, false);
            }
        }

        clearUnsupportedGrass(world, chunk, at, Math.min(top, target) + 1, Math.max(top, target) + 2);
        GenerationHeights.retrack(chunk, x, z, Math.max(top, target) + 2);
    }

    /** Remove flora sem apoio depois de mudar a altura da coluna. */
    private static void clearUnsupportedGrass(StructureWorldAccess world, Chunk chunk, BlockPos.Mutable at,
                                              int fromY, int toY) {
        for (int y = fromY; y <= toY; y++) {
            BlockState state = chunk.getBlockState(at.setY(y));
            if (isFlora(state) && !state.canPlaceAt(world, at)) {
                chunk.setBlockState(at, Blocks.AIR.getDefaultState(), false);
            }
        }
    }

    /**
     * Plantas soltas não sobrevivem ao nivelamento; lavoura não é flora espontânea. Flor e muda no topo não são o chão:
     * a varredura passa por elas, ou a coluna fica de pé (Regra 251). O arbusto seco, a baga e o cogumelo contam (Regra 655).
     */
    private static boolean isFlora(BlockState state) {
        return LoosePlants.isLoose(state) || state.isIn(BlockTags.FLOWERS) || state.isIn(BlockTags.SAPLINGS);
    }

    /**
     * Confere o corte e o aterro antes de escrever: blocos de estrutura e líquidos ficam intactos; a flor não segura a coluna. O minério é chão:
     * a coluna com ele desce como as vizinhas, e não fica de torre (Regra 292).
     */
    static boolean safeColumn(Chunk chunk, int x, int z, int top, int target, boolean drainWater) {
        BlockPos.Mutable at = new BlockPos.Mutable(x, top, z);
        for (int y = Math.min(top, target); y <= Math.max(top, target); y++) {
            BlockState state = chunk.getBlockState(at.setY(y));
            boolean fluid = !state.getFluidState().isEmpty();
            if ((!drainWater && fluid)
                    || (!fluid && !state.isAir() && !state.isReplaceable() && !isFlora(state)
                    && !SiteSurroundings.isNaturalOrOre(state))) {
                return false;
            }
        }
        return true;
    }

    /**
     * A árvore cujo tronco nasce em {@code trunk}: os troncos e folhas ligados a ele, até {@link #TREE_BLOCKS} e a
     * {@link #TREE_RADIUS} do tronco, saem — o chão embaixo vai ser cortado, e ela ficaria no ar.
     *
     * @return quantos blocos saíram
     */
    static int removeTree(net.minecraft.world.WorldAccess world, BlockPos trunk) {
        java.util.ArrayDeque<BlockPos> open = new java.util.ArrayDeque<>();
        java.util.Set<BlockPos> seen = new java.util.HashSet<>();
        open.add(trunk);
        seen.add(trunk);
        int removed = 0;

        while (!open.isEmpty() && removed < TREE_BLOCKS) {
            BlockPos at = open.poll();
            BlockState state = world.getBlockState(at);

            if (!state.isIn(BlockTags.LOGS) && !state.isIn(BlockTags.LEAVES)) {
                continue;
            }

            world.setBlockState(at, Blocks.AIR.getDefaultState(), net.minecraft.block.Block.FORCE_STATE);
            removed++;

            for (net.minecraft.util.math.Direction side : net.minecraft.util.math.Direction.values()) {
                BlockPos next = at.offset(side);

                if (next.getY() >= trunk.getY() && Math.abs(next.getX() - trunk.getX()) <= TREE_RADIUS
                        && Math.abs(next.getZ() - trunk.getZ()) <= TREE_RADIUS && seen.add(next)) {
                    open.add(next);
                }
            }
        }

        return removed;
    }

    static void clearAll() {
        synchronized (PLANS) {
            PLANS.clear();
        }
    }

    /**
     * O bloco de terreno mais alto da coluna, a partir de {@code from} para baixo: pula ar, planta, folha e tronco (a
     * árvore de um chunk vizinho já gerado pode entrar neste) e para na água.
     */
    static int topOf(Chunk chunk, int x, int z, int from) {
        BlockPos.Mutable at = new BlockPos.Mutable(x, Math.min(from, chunk.getTopY() - 1), z);

        while (at.getY() > chunk.getBottomY()) {
            BlockState state = chunk.getBlockState(at);

            if (!state.getFluidState().isEmpty()) {
                return at.getY();
            }

            if (!state.isAir() && !state.isReplaceable() && !state.isIn(BlockTags.LEAVES) && !state.isIn(BlockTags.LOGS)
                    && !isFlora(state)) {
                return at.getY();
            }

            at.move(0, -1, 0);
        }

        return at.getY();
    }

    private static BlockBox encompass(BlockBox a, BlockBox b) {
        return new BlockBox(Math.min(a.getMinX(), b.getMinX()), Math.min(a.getMinY(), b.getMinY()),
                Math.min(a.getMinZ(), b.getMinZ()), Math.max(a.getMaxX(), b.getMaxX()),
                Math.max(a.getMaxY(), b.getMaxY()), Math.max(a.getMaxZ(), b.getMaxZ()));
    }
}
