package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.content.BenchForgeBlockEntity;
import com.villagecolony.fabric.integration.BenchPresence;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.CraftingLookup;
import com.villagecolony.fabric.integration.LotGround;
import com.villagecolony.fabric.integration.RoadIndex;
import com.villagecolony.fabric.integration.RoadNetwork;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * As passivas de manutenção — Regra 132 (autor, 2026-10-27), só com a bancada do ofício na vila, menos o fogo
 * automático das fornalhas ({@link #fire}, Regra 532), que não depende dela:
 * <ul>
 *   <li><b>fundidor:</b> fornalhas, alto-fornos e defumadores da vila a até {@link #FURNACE_REACH} da bancada
 *       ganham um tique a mais: o dobro da velocidade. Da vila é a forja, a que está numa casa da colônia e a da vila
 *       original; a solta, posta pelo jogador, não (Regra 529);</li>
 *   <li><b>pedreiro:</b> um buraco de rua a até {@link #ROAD_REACH} por minuto é tapado com o chão das
 *       ruas vizinhas, gastando um pedregulho do baú da vila (Regra 530); e uma peça de pedra que falta à obra
 *       aberta sai do cortador por minuto, com a pedra dos baús ({@link #cutForTheBuild}, Regra 531);</li>
 *   <li><b>construtor:</b> o material da obra aberta guardado em outros baús da vila passa para o baú do
 *       construtor, até {@link #MOVE_PER_ITEM} de cada por minuto.</li>
 * </ul>
 */
public final class BenchUpkeep {

    static {
        ServerMemory.register(BenchUpkeep.class, BenchUpkeep::clearAll);
    }

    static final int FURNACE_REACH = 32;
    static final int ROAD_REACH = 32;
    static final int MOVE_PER_ITEM = 64;

    /** Colunas de rua olhadas por passagem atrás de buraco. */
    static final int ROAD_SAMPLES = 48;

    /** As fornalhas da vila, que queimam sem combustível. */
    private static final Map<UUID, List<BlockPos>> VILLAGE_FURNACES = new HashMap<>();

    /** Destas, as que a bancada do fundidor alcança e acelera. */
    private static final Map<UUID, List<BlockPos>> FAST_FURNACES = new HashMap<>();

    private BenchUpkeep() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            ServerWorld world = server.getOverworld();
            long now = world.getTime();

            for (Colony colony : List.copyOf(VillageColonyMod.COLONIES.all())) {
                if (!BenchPassives.runs(world, colony, now)) {
                    continue;
                }

                if (now % 200 == 0) {
                    VILLAGE_FURNACES.put(colony.id(), villageFurnaces(world, colony));
                    FAST_FURNACES.put(colony.id(),
                            nearTheForges(world, colony, VILLAGE_FURNACES.get(colony.id())));
                }

                speedUp(world, FAST_FURNACES.getOrDefault(colony.id(), List.of()));
                fire(world, VILLAGE_FURNACES.getOrDefault(colony.id(), List.of()));

                if (now % 1200 == 600) {
                    fillARoadHole(world, colony);
                    cutForTheBuild(world, colony);
                    bringBuildMaterial(world, colony);
                }
            }
        });
    }

    /** As fornalhas da vila a até {@link #FURNACE_REACH} das bancadas do fundidor (Regra 529). */
    static List<BlockPos> furnacesNear(ServerWorld world, Colony colony) {
        return nearTheForges(world, colony, villageFurnaces(world, colony));
    }

    private static List<BlockPos> nearTheForges(ServerWorld world, Colony colony, List<BlockPos> furnaces) {
        List<BlockPos> benches = BenchPresence.of(world, colony, ProfessionType.SMELTER);

        return furnaces.stream()
                .filter(at -> benches.stream().anyMatch(bench -> at.isWithinDistance(bench, FURNACE_REACH)))
                .toList();
    }

    /** Todas as fornalhas da vila nos pedaços carregados, com ou sem bancada do fundidor (Regras 529 e 532). */
    static List<BlockPos> villageFurnaces(ServerWorld world, Colony colony) {
        List<BlockPos> found = new ArrayList<>();
        BlockPos center = MinecraftTypeAdapter.toBlockPos(colony.center());
        int radius = BenchPresence.radiusOf(colony) + FURNACE_REACH;
        ChunkPos from = new ChunkPos(center.add(-radius, 0, -radius));
        ChunkPos to = new ChunkPos(center.add(radius, 0, radius));

        for (int cx = from.x; cx <= to.x; cx++) {
            for (int cz = from.z; cz <= to.z; cz++) {
                if (!world.isChunkLoaded(cx, cz)) {
                    continue;
                }

                for (BlockEntity entity : world.getChunk(cx, cz).getBlockEntities().values()) {
                    if (entity instanceof AbstractFurnaceBlockEntity && isTheVillages(world, entity)) {
                        found.add(entity.getPos().toImmutable());
                    }
                }
            }
        }

        return found;
    }

    /** Se esta fornalha é da vila: a forja, a de uma casa da colônia ou a da vila original (Regra 529). */
    static boolean isTheVillages(ServerWorld world, BlockEntity furnace) {
        return furnace instanceof BenchForgeBlockEntity
                || com.villagecolony.fabric.integration.BlockProtection.isColonyBuilt(furnace.getPos())
                || com.villagecolony.fabric.integration.BlockProtection.isVillageOriginal(world, furnace.getPos());
    }

    /**
     * O fogo da fornalha da vila é automático e não acaba (Regra 532): apagada, com o que fundir e sem combustível,
     * ela acende sem gastar o carvão dos baús. O carvão criado é consumido aqui mesmo pelo tique do jogo, que só o
     * aceita quando há receita e lugar para o produto; recusado, some. O combustível que o jogador pôs fica como está.
     *
     * @return quantas acenderam
     */
    static int fire(ServerWorld world, List<BlockPos> furnaces) {
        int lit = 0;

        for (BlockPos at : furnaces) {
            if (!world.isChunkLoaded(at) || !(world.getBlockEntity(at) instanceof AbstractFurnaceBlockEntity furnace)
                    || furnace.getStack(0).isEmpty() || !furnace.getStack(1).isEmpty() || isBurning(world, furnace)) {
                continue;
            }

            furnace.setStack(1, new ItemStack(Items.COAL));
            AbstractFurnaceBlockEntity.tick(world, at, world.getBlockState(at), furnace);

            if (furnace.getStack(1).isEmpty()) {
                lit++;
            } else {
                furnace.setStack(1, ItemStack.EMPTY);
            }
        }

        return lit;
    }

    /** O bloco aceso diz se queima, menos na forja: o fundidor a acende só para mostrar ({@link SmelterForge}). */
    private static boolean isBurning(ServerWorld world, AbstractFurnaceBlockEntity furnace) {
        return furnace instanceof BenchForgeBlockEntity forge
                ? forge.isBurningFuel()
                : world.getBlockState(furnace.getPos()).get(AbstractFurnaceBlock.LIT);
    }

    /** Um tique a mais em cada fornalha: o dobro da velocidade. */
    static void speedUp(ServerWorld world, List<BlockPos> furnaces) {
        for (BlockPos at : furnaces) {
            if (world.isChunkLoaded(at) && world.getBlockEntity(at) instanceof AbstractFurnaceBlockEntity furnace) {
                AbstractFurnaceBlockEntity.tick(world, at, world.getBlockState(at), furnace);
            }
        }
    }

    /** Tapa um buraco de rua perto da bancada do pedreiro: a coluna mais baixa que as ruas em volta. */
    static Optional<BlockPos> fillARoadHole(ServerWorld world, Colony colony) {
        List<BlockPos> benches = BenchPresence.of(world, colony, ProfessionType.MASON);
        List<Long> roads = RoadNetwork.of(colony.id()).map(ColonyRoads::columns).orElse(List.of());

        if (benches.isEmpty() || roads.isEmpty()) {
            return Optional.empty();
        }

        for (int sample = 0; sample < ROAD_SAMPLES; sample++) {
            long column = roads.get(world.getRandom().nextInt(roads.size()));
            int x = (int) (column >> 32);
            int z = (int) column;
            BlockPos top = topOf(world, x, z);

            if (top == null || benches.stream().noneMatch(bench -> bench.isWithinDistance(top, ROAD_REACH))) {
                continue;
            }

            Optional<BlockPos> fixed = fillIfHole(world, roads, top, () -> ColonyChests.withdraw(
                    world, ColonyChests.nearestFirst(world, colony.id(), colony.center()),
                    net.minecraft.item.Items.COBBLESTONE, 1) == 1);

            if (fixed.isPresent()) {
                VillageColonyMod.LOGGER.info("Colony {} — the mason bench filled a road hole at {} (Regra 132)",
                        colony.id().toString().substring(0, 8), fixed.get().toShortString());
                return fixed;
            }
        }

        return Optional.empty();
    }

    /**
     * Se esta coluna de rua está abaixo de todas as ruas vizinhas (ao menos duas), sobe um bloco com o chão delas,
     * pago por {@code pay}: um pedregulho do baú da vila (Regra 530). Sem pagamento, o buraco fica.
     */
    static Optional<BlockPos> fillIfHole(ServerWorld world, List<Long> roads, BlockPos top,
            java.util.function.BooleanSupplier pay) {
        BlockState ground = null;
        int neighbours = 0;

        for (int[] step : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            int nx = top.getX() + step[0];
            int nz = top.getZ() + step[1];

            if (!roads.contains(ColonyRoads.column(nx, nz))) {
                continue;
            }

            BlockPos side = topOf(world, nx, nz);

            if (side == null || side.getY() <= top.getY()) {
                return Optional.empty();
            }

            neighbours++;
            ground = world.getBlockState(side);
        }

        BlockPos hole = top.up();

        if (neighbours < 2 || ground == null || !LotGround.isNothing(world.getBlockState(hole))
                || !world.getBlockState(hole).getFluidState().isEmpty() || !pay.getAsBoolean()) {
            return Optional.empty();
        }

        world.setBlockState(hole, ground);

        return Optional.of(hole);
    }

    private static BlockPos topOf(ServerWorld world, int x, int z) {
        if (!world.isChunkLoaded(x >> 4, z >> 4)) {
            return null;
        }

        return world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z)).down();
    }

    /** O material da obra que está em outros baús vai para o baú do construtor. */
    static int bringBuildMaterial(ServerWorld world, Colony colony) {
        if (!BenchPresence.has(world, colony, ProfessionType.BUILDER)) {
            return 0;
        }

        var project = VillageColonyMod.CONSTRUCTIONS.openOf(colony.id());
        Optional<ColonyPos> builderChest = VillageColonyMod.WORKERS.ofColony(colony.id()).stream()
                .filter(worker -> worker.profession().filter(ProfessionType.BUILDER::equals).isPresent())
                .flatMap(worker -> VillageColonyMod.STORAGES.of(worker.villagerId()).stream())
                .map(WorkerStorage::chestPosition)
                .findFirst();

        if (project.isEmpty() || builderChest.isEmpty()) {
            return 0;
        }

        List<ColonyPos> others = new ArrayList<>(ColonyChests.nearestFirst(world, colony.id(), builderChest.get()));
        others.remove(builderChest.get());
        int moved = 0;

        for (Map.Entry<ResourceId, Integer> need : project.get().remainingMaterials().entrySet()) {
            Optional<Item> item = MinecraftTypeAdapter.toBlock(need.getKey()).map(net.minecraft.block.Block::asItem)
                    .filter(found -> found != net.minecraft.item.Items.AIR);

            if (item.isEmpty() || AppearingPieces.needsNoStock(need.getKey())) {
                continue;
            }

            int missing = need.getValue() - ColonyChests.countIn(world, List.of(builderChest.get()), item.get());
            int wanted = Math.min(MOVE_PER_ITEM, missing);

            if (wanted <= 0) {
                continue;
            }

            int taken = ColonyChests.withdraw(world, others, item.get(), wanted);
            int left = ChestDepositor.deposit(world, builderChest.get(), item.get(), taken);

            if (left > 0) {
                ChestDepositor.deposit(world, others.getFirst(), item.get(), left);
            }

            moved += taken - left;
        }

        return moved;
    }

    /** A bancada do pedreiro corta uma peça de pedra que falta à obra aberta, uma por minuto (Regra 531). */
    static boolean cutForTheBuild(ServerWorld world, Colony colony) {
        var project = VillageColonyMod.CONSTRUCTIONS.openOf(colony.id());

        if (project.isEmpty() || !BenchPresence.has(world, colony, ProfessionType.MASON)) {
            return false;
        }

        List<ColonyPos> chests = ColonyChests.nearestFirst(world, colony.id(), project.get().origin());
        Map<Item, Integer> missing = new java.util.LinkedHashMap<>();

        for (Map.Entry<ResourceId, Integer> need : project.get().remainingMaterials().entrySet()) {
            Optional<Item> item = MinecraftTypeAdapter.toBlock(need.getKey()).map(net.minecraft.block.Block::asItem)
                    .filter(found -> found != net.minecraft.item.Items.AIR);

            if (item.isEmpty() || AppearingPieces.needsNoStock(need.getKey())) {
                continue;
            }

            int lacking = need.getValue() - ColonyChests.countIn(world, chests, item.get());

            if (lacking > 0) {
                missing.put(item.get(), lacking);
            }
        }

        boolean cut = cutOne(world, chests, missing);

        if (cut) {
            VillageColonyMod.LOGGER.info("Colony {} — the mason bench cut a stone piece for the build (Regra 531)",
                    colony.id().toString().substring(0, 8));
        }

        return cut;
    }

    /**
     * Corta, com um item dos baús, uma receita do cortador de pedra de uma das peças que faltam (Regra 531). O produto
     * vai aos mesmos baús; sem lugar para ele, a entrada volta.
     */
    static boolean cutOne(ServerWorld world, List<ColonyPos> chests, Map<Item, Integer> missing) {
        for (Item wanted : missing.keySet()) {
            Optional<CraftingLookup.Bill> bill = CraftingLookup.stonecutFor(
                    world, wanted, item -> ColonyChests.countIn(world, chests, item) > 0);

            if (bill.isEmpty() || bill.get().ingredients().isEmpty()) {
                continue;
            }

            Item input = bill.get().ingredients().keySet().iterator().next();

            if (ColonyChests.withdraw(world, chests, input, 1) != 1) {
                continue;
            }

            int left = ColonyChests.deposit(world, chests, wanted, bill.get().resultCount());

            if (left == bill.get().resultCount()) {
                ColonyChests.deposit(world, chests, input, 1);
                continue;
            }

            return true;
        }

        return false;
    }

    static void clearAll() {
        VILLAGE_FURNACES.clear();
        FAST_FURNACES.clear();
    }
}
