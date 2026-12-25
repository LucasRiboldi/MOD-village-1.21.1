package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.BlueprintKind;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.content.ColonyTorchBlock;
import com.villagecolony.fabric.content.ModContent;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.poi.PointOfInterest;
import net.minecraft.world.poi.PointOfInterestStorage;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Onde o frio não entra — Regras 671 e 672, ADR-094. O curral e a plantação da colônia, e tudo o que a tocha da colônia
 * ilumina, não congelam nem recebem neve; o que já estava gelado ali derrete. Dentro das casas da colônia sai a neve que
 * está sob o telhado e não é do molde. Nenhuma luz é acrescentada.
 */
public final class WarmGround {

    static {
        ServerMemory.register(WarmGround.class, WarmGround::clearAll);
    }

    /** Até onde a tocha aquece: o anel de luz e o alcance de um bloco de luz 15. */
    public static final int TORCH_WARMTH = ColonyTorchBlock.RING_RADIUS + 14;

    /** Por quanto tempo valem a lista de currais e plantações e a dos chunks com tocha perto. */
    private static final long ANSWER_FOR = 200;

    /** Entre um lugar conferido e o seguinte. */
    private static final int STEP_EVERY = 10;

    /** Entre uma volta completa e a seguinte. */
    private static final long ROUND_EVERY = 1_200;

    private static final String SYSTEM = "degelo";

    private static final ResourceId SNOW = ResourceId.vanilla("snow");

    private static List<Building> shelters = List.of();

    private static long sheltersUntil = Long.MIN_VALUE;

    private static final Map<Long, Boolean> TORCH_AROUND = new HashMap<>();

    private static long torchesUntil = Long.MIN_VALUE;

    private static final Deque<Runnable> ROUND = new ArrayDeque<>();

    private static long nextRound = Long.MIN_VALUE;

    /** A neve do molde de cada casa pronta. */
    private static final Map<UUID, Set<BlockPos>> PLAN_SNOW = new HashMap<>();

    private WarmGround() {
    }

    public static void register() {
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            if (world.getRegistryKey().equals(World.OVERWORLD) && world.getTime() % STEP_EVERY == 0) {
                step(world);
            }
        });
    }

    static void clearAll() {
        shelters = List.of();
        sheltersUntil = Long.MIN_VALUE;
        TORCH_AROUND.clear();
        torchesUntil = Long.MIN_VALUE;
        ROUND.clear();
        nextRound = Long.MIN_VALUE;
        PLAN_SNOW.clear();
    }

    /** Se o frio não entra na coluna de {@code column}: a pergunta que o tique de gelo e neve do jogo faz antes de agir. */
    public static boolean isWarm(ServerWorld world, BlockPos column) {
        if (!world.getRegistryKey().equals(World.OVERWORLD)) {
            return false;
        }

        for (Building shelter : sheltersOf(world)) {
            if (inColumnsOf(shelter, column)) {
                return true;
            }
        }

        return hasTorchAround(world, new ChunkPos(column))
                && ColonyTorches.anyWithin(world, world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, column), TORCH_WARMTH);
    }

    /**
     * Se alguma tocha da colônia alcança este chunk. O tique de neve pergunta por colunas do mundo carregado inteiro, e
     * quase nenhuma tem tocha perto: a resposta vale por {@link #ANSWER_FOR} tiques.
     */
    private static boolean hasTorchAround(ServerWorld world, ChunkPos chunk) {
        long now = world.getTime();

        if (now >= torchesUntil) {
            TORCH_AROUND.clear();
            torchesUntil = now + ANSWER_FOR;
        }

        return TORCH_AROUND.computeIfAbsent(chunk.toLong(), ignored -> world.getPointOfInterestStorage()
                .getInSquare(type -> type.matchesKey(ModContent.colonyTorchPoi()), chunk.getCenterAtY(0), TORCH_WARMTH + 8,
                        PointOfInterestStorage.OccupationStatus.ANY)
                .findAny().isPresent());
    }

    private static List<Building> sheltersOf(ServerWorld world) {
        long now = world.getTime();

        // O relógio pode andar para trás com /time set só na hora do dia; a idade do mundo não.
        if (now >= sheltersUntil) {
            shelters = VillageColonyMod.BUILDINGS.all().stream().filter(WarmGround::isShelter).toList();
            sheltersUntil = now + ANSWER_FOR;
        }

        return shelters;
    }

    private static boolean isShelter(Building building) {
        return BlueprintKind.isFarm(building.blueprint()) || building.blueprint().path().contains("animal_pen");
    }

    private static boolean inColumnsOf(Building building, BlockPos at) {
        return at.getX() >= building.min().x() && at.getX() <= building.max().x()
                && at.getZ() >= building.min().z() && at.getZ() <= building.max().z();
    }

    /** Um lugar por vez; acabada a volta, a próxima lista as construções e as tochas de novo. */
    private static void step(ServerWorld world) {
        Runnable next = ROUND.poll();

        if (next != null) {
            next.run();
            return;
        }

        if (world.getTime() < nextRound) {
            return;
        }

        nextRound = world.getTime() + ROUND_EVERY;

        for (Colony colony : VillageColonyMod.COLONIES.all()) {
            for (Building building : VillageColonyMod.BUILDINGS.ofColony(colony.id())) {
                ROUND.add(() -> {
                    if (isShelter(building)) {
                        thaw(world, building);
                    } else if (building.finished()) {
                        clearIndoors(world, building);
                    }
                });
            }

            colony.bounds().ifPresent(bounds -> {
                BlockPos centre = MinecraftTypeAdapter.toBlockPos(colony.center());
                int reach = Math.max(Math.max(bounds.maxX() - centre.getX(), centre.getX() - bounds.minX()),
                        Math.max(bounds.maxZ() - centre.getZ(), centre.getZ() - bounds.minZ()));

                world.getPointOfInterestStorage()
                        .getInSquare(type -> type.matchesKey(ModContent.colonyTorchPoi()), centre, reach,
                                PointOfInterestStorage.OccupationStatus.ANY)
                        .map(PointOfInterest::getPos)
                        .forEach(torch -> ROUND.add(() -> thawAround(world, torch)));
            });
        }
    }

    /** Derrete o gelo e a neve do curral ou da plantação. */
    static int thaw(ServerWorld world, Building shelter) {
        int thawed = 0;

        for (int x = shelter.min().x(); x <= shelter.max().x(); x++) {
            for (int z = shelter.min().z(); z <= shelter.max().z(); z++) {
                thawed += thawColumn(world, x, z, Integer.MIN_VALUE, Integer.MAX_VALUE);
            }
        }

        return said(thawed, shelter.blueprint().path(), MinecraftTypeAdapter.toBlockPos(shelter.min()));
    }

    /** Derrete por igual em volta da tocha, no mesmo raio em que {@link #isWarm} barra o frio. */
    static int thawAround(ServerWorld world, BlockPos torch) {
        int thawed = 0;

        for (int dx = -TORCH_WARMTH; dx <= TORCH_WARMTH; dx++) {
            for (int dz = -TORCH_WARMTH; dz <= TORCH_WARMTH; dz++) {
                int left = TORCH_WARMTH * TORCH_WARMTH - dx * dx - dz * dz;

                if (left >= 0) {
                    int height = (int) Math.sqrt(left);

                    thawed += thawColumn(world, torch.getX() + dx, torch.getZ() + dz, torch.getY() - height, torch.getY() + height);
                }
            }
        }

        return said(thawed, "colony_torch", torch);
    }

    /** A camada de neve e o gelo a céu aberto desta coluna, com a copa da árvore e sem ela. */
    private static int thawColumn(ServerWorld world, int x, int z, int low, int high) {
        if (!world.isChunkLoaded(x >> 4, z >> 4)) {
            return 0;
        }

        int crown = world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z);
        int ground = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
        int thawed = thawAt(world, new BlockPos(x, ground, z), low, high);

        return crown == ground ? thawed : thawed + thawAt(world, new BlockPos(x, crown, z), low, high);
    }

    private static int thawAt(ServerWorld world, BlockPos top, int low, int high) {
        if (top.getY() < low || top.getY() > high) {
            return 0;
        }

        if (world.getBlockState(top).isOf(Blocks.SNOW)) {
            return !EditLedger.isPlayers(top) && !isSnowOfAPlan(world, top) ? change(world, top, Blocks.AIR.getDefaultState()) : 0;
        }

        BlockPos below = top.down();

        return world.getBlockState(below).isOf(Blocks.ICE) && !EditLedger.isPlayers(below)
                ? change(world, below, Blocks.WATER.getDefaultState()) : 0;
    }

    private static boolean isSnowOfAPlan(ServerWorld world, BlockPos at) {
        return VillageColonyMod.BUILDINGS.at(MinecraftTypeAdapter.toColonyPos(at))
                .filter(building -> !isShelter(building))
                .filter(building -> snowOfThePlan(world, building).contains(at))
                .isPresent();
    }

    /** Tira da casa pronta a neve que ficou sob o telhado (Regra 672). */
    static int clearIndoors(ServerWorld world, Building house) {
        List<BlockPos> snow = snowUnderTheRoof(world, house);

        return snow.isEmpty() ? 0 : clearIndoors(world, house, snow, snowOfThePlan(world, house));
    }

    /** O mesmo ao fechar a obra, com a planta que o construtor acabou de usar. */
    public static int clearIndoors(ServerWorld world, Building house, Blueprint plan) {
        return clearIndoors(world, house, snowUnderTheRoof(world, house), snowOf(plan, house.min()));
    }

    private static int clearIndoors(ServerWorld world, Building house, List<BlockPos> snow, Set<BlockPos> ofThePlan) {
        int cleared = 0;

        for (BlockPos at : snow) {
            if (!ofThePlan.contains(at) && !EditLedger.isPlayers(at)) {
                cleared += change(world, at, Blocks.AIR.getDefaultState());
            }
        }

        return said(cleared, house.blueprint().path(), MinecraftTypeAdapter.toBlockPos(house.min()));
    }

    private static List<BlockPos> snowUnderTheRoof(ServerWorld world, Building house) {
        List<BlockPos> snow = new ArrayList<>();

        for (int x = house.min().x(); x <= house.max().x(); x++) {
            for (int z = house.min().z(); z <= house.max().z(); z++) {
                if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                    continue;
                }

                int roof = Math.min(house.max().y() + 1, world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z));

                for (int y = house.min().y(); y < roof; y++) {
                    BlockPos at = new BlockPos(x, y, z);

                    if (world.getBlockState(at).isOf(Blocks.SNOW)) {
                        snow.add(at);
                    }
                }
            }
        }

        return snow;
    }

    /** Onde o molde desta casa põe camada de neve; na orientação em que ela está de pé. */
    static Set<BlockPos> snowOfThePlan(ServerWorld world, Building house) {
        return PLAN_SNOW.computeIfAbsent(house.id(), ignored -> BlueprintPlacement
                .resumedBlueprintOf(world, house.colonyId(), house.blueprint(), house.min())
                .map(plan -> snowOf(plan, house.min()))
                .orElse(Set.of()));
    }

    private static Set<BlockPos> snowOf(Blueprint plan, ColonyPos origin) {
        Set<BlockPos> snow = new HashSet<>();

        for (BlueprintBlock block : plan.blocks()) {
            if (block.block().equals(SNOW)) {
                snow.add(new BlockPos(origin.x() + block.offset().x(), origin.y() + block.offset().y(),
                        origin.z() + block.offset().z()));
            }
        }

        return snow;
    }

    private static int change(ServerWorld world, BlockPos at, BlockState after) {
        world.setBlockState(at, after, Block.NOTIFY_ALL);
        EditLedger.mod(world, at, after, SYSTEM); // Regra 345

        return 1;
    }

    private static int said(int thawed, String what, BlockPos at) {
        if (thawed > 0) {
            VillageColonyMod.LOGGER.info("VC_THAW version=1 place={} at={} blocks={}", what, at.toShortString(), thawed);
        }

        return thawed;
    }
}
