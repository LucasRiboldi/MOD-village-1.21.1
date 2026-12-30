package com.villagecolony.gametest;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskState;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.BlockProtection;
import com.villagecolony.fabric.integration.DirtPatch;
import com.villagecolony.fabric.integration.ChestInventoryReader;
import com.villagecolony.fabric.integration.ClayPatch;
import com.villagecolony.fabric.integration.FarthestVillageSector;
import com.villagecolony.fabric.integration.GrassPatch;
import com.villagecolony.fabric.integration.RingSweep;
import com.villagecolony.fabric.integration.SandPatch;
import com.villagecolony.fabric.work.VillageFluidIndex;
import com.villagecolony.fabric.integration.WorkerEquipment;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.work.SurfaceGatheringWork;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.List;
import java.util.UUID;

/** Prova a coleta de grass_block fora da vila com a ferramenta do fundidor. */
public class SurfaceGatheringGameTest implements FabricGameTest {

    private static final BlockPos TARGET = new BlockPos(4, 2, 2);
    private static final Direction FIXTURE_SECTOR = Direction.EAST;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE,
            batchId = "surface_fluid_index", tickLimit = 20)
    public void villageFluidIndexRecognizesSurfaceWaterAndLava(TestContext context) {
        BlockPos water = new BlockPos(2, 2, 2);
        BlockPos lava = new BlockPos(4, 2, 2);
        BlockPos solid = new BlockPos(6, 2, 2);
        context.setBlockState(water, Blocks.WATER);
        context.setBlockState(lava, Blocks.LAVA);
        context.setBlockState(solid, Blocks.DIRT);

        BlockPos absoluteWater = context.getAbsolutePos(water);
        BlockPos absoluteLava = context.getAbsolutePos(lava);
        BlockPos absoluteSolid = context.getAbsolutePos(solid);
        VillageBounds bounds = new VillageBounds(
                absoluteWater.getX(), absoluteWater.getY(), absoluteWater.getZ(),
                absoluteSolid.getX(), absoluteSolid.getY(), absoluteSolid.getZ());
        UUID colonyId = UUID.randomUUID();

        try {
            VillageFluidIndex.refresh(context.getWorld(), colonyId, bounds);

            context.assertTrue(VillageFluidIndex.skip(colonyId, bounds, absoluteWater),
                    "a coluna de água não entrou no índice");
            context.assertTrue(VillageFluidIndex.skip(colonyId, bounds, absoluteLava),
                    "a coluna de lava não entrou no índice");
            context.assertTrue(!VillageFluidIndex.skip(colonyId, bounds, absoluteSolid),
                    "a coluna sólida entrou no índice de fluidos");
        } finally {
            VillageFluidIndex.invalidate(colonyId);
        }

        context.complete();
    }

    /**
     * De que a recusa do cenário é feita — 2026-09-22.
     *
     * <p>O alvo fica dentro da arena ativa, enquanto o centro da colônia é
     * deslocado para oeste. Assim o alvo continua fora do raio protegido no
     * setor leste, sem depender de o GameTest registrar entidade a 65 ou 97
     * blocos da estrutura. A geometria do setor e o fallback determinístico
     * são cobertos separadamente por {@code FarthestVillageSectorTest}.
     */
    private static String refusal(
            ServerWorld world, BlockPos target, BlockPos center, Direction sector) {

        BlockState state = world.getBlockState(target);

        return " — setor " + sector
                + ", alvo " + target
                + ", centro " + center
                + ", no setor: " + FarthestVillageSector.isInSector(center, target, sector)
                + ", chunk carregado: "
                + (world.getChunkManager().getWorldChunk(target.getX() >> 4, target.getZ() >> 4)
                        != null)
                + ", bloco " + state
                + ", acima " + world.getBlockState(target.up())
                + ", pode quebrar: " + BlockProtection.mayBreak(world, target, state)
                // As tres portas separadas: uma acusa folha do jogador, outra
                // caixa registrada por outra prova da bateria, e a terceira
                // vila que o proprio jogo gerou naquele pedaco de terreno. Sao
                // consertos opostos, e "pode quebrar: false" sozinho nao diz
                // qual delas fechou.
                + " [jogador: " + BlockProtection.isPlayerPlaced(state)
                + ", colonia: " + BlockProtection.isColonyBuilt(target)
                + ", vila: " + BlockProtection.isVillageOriginal(world, target) + "]";
    }

    /**
     * Por que o trabalhador do cenário não chegou ao {@code ServerWorld}.
     *
     * <p>A confirmação continua aqui para distinguir uma regressão de
     * registro de entidade de uma falha da coleta propriamente dita.
     */
    private static String stranding(
            ServerWorld world, BlockPos stand, Direction sector, VillagerEntity villager) {

        // "no mundo" pergunta por varredura, e nao pelo indice de uuid:
        // as duas respostas juntas separam entidade ausente de entidade
        // presente com indice furado.
        boolean seen = false;

        for (net.minecraft.entity.Entity each
                : world.getEntitiesByType(EntityType.VILLAGER, entity -> true)) {

            if (each == villager) {
                seen = true;
                break;
            }
        }

        return " — setor " + sector
                + ", pé em " + stand
                + ", chunk carregado: "
                + (world.getChunkManager().getWorldChunk(stand.getX() >> 4, stand.getZ() >> 4)
                        != null)
                + ", no mundo: " + seen
                + ", removido: " + villager.isRemoved()
                + ", em " + villager.getBlockPos();
    }

    private static Colony surfaceColony(TestContext context, long identity, int protectedRadius) {
        BlockPos target = context.getAbsolutePos(TARGET);
        BlockPos center = target.offset(Direction.WEST, protectedRadius + 1);
        UUID colonyId = new UUID(0L, identity);

        context.getWorld().setBlockState(center, Blocks.CHEST.getDefaultState());
        Colony colony = Colony.create(colonyId, MinecraftTypeAdapter.toColonyPos(center));
        colony.measure(new VillageBounds(
                center.getX() - protectedRadius, center.getY(), center.getZ() - protectedRadius,
                center.getX() + protectedRadius, center.getY(), center.getZ() + protectedRadius));
        VillageColonyMod.COLONIES.register(colony);

        Direction sector = FarthestVillageSector.farthestLoadedSector(
                context.getWorld(), center, colony.id());
        context.assertTrue(sector == FIXTURE_SECTOR,
                "o fallback estável do cenário precisa apontar para o alvo dentro da arena: " + sector);
        return colony;
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "surface_resource_catalogue",
            tickLimit = 20)
    public void dirtIsARecognizedSurfaceResource(TestContext context) {
        context.assertTrue(
                MinecraftTypeAdapter.toResourceType(Items.DIRT).isPresent(),
                "dirt precisa entrar no catálogo para a obra gerar uma tarefa de coleta ao fazendeiro");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "surface_grass_gathering", tickLimit = 100)
    public void smelterGathersGrassOutsideTheProtectedVillageRadius(TestContext context) {
        var world = context.getWorld();
        Colony colony = surfaceColony(context, 1L, FarthestVillageSector.PROTECTED_RADIUS);
        BlockPos center = MinecraftTypeAdapter.toBlockPos(colony.center());
        ColonyPos chest = colony.center();
        ColonyFixture owned = ColonyFixture.create().owning(colony);
        Direction sector = FIXTURE_SECTOR;

        BlockPos grass = context.getAbsolutePos(TARGET);
        BlockPos stand = grass.offset(FIXTURE_SECTOR.rotateYClockwise(), 2);

        world.setBlockState(grass.down(), Blocks.DIRT.getDefaultState());
        world.setBlockState(grass, Blocks.GRASS_BLOCK.getDefaultState());
        world.setBlockState(grass.up(), Blocks.AIR.getDefaultState());
        context.assertTrue(
                GrassPatch.in(world, grass, center.getY(), center, sector).filter(grass::equals).isPresent(),
                "o cenário precisa expor grass_block elegível no setor carregado"
                        + refusal(world, grass, center, sector));
        world.setBlockState(stand.down(), Blocks.DIRT.getDefaultState());
        VillagerEntity villager = EntityType.VILLAGER.create(world);
        villager.setBreedingAge(0);
        villager.refreshPositionAndAngles(
                stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 0.0f, 0.0f);
        context.assertTrue(world.spawnEntity(villager), "não foi possível criar o fundidor no setor de coleta");
        context.runAtTick(1, () -> {
            try {
                context.assertTrue(world.getEntity(villager.getUuid()) == villager,
                        "fundidor criado no setor não está registrado no ServerWorld"
                                + stranding(world, stand, sector, villager));
                Worker worker = VillageColonyMod.WORKERS.register(villager.getUuid(), colony.id());
                worker.assign(ProfessionType.SMELTER);
                VillageColonyMod.STORAGES.register(WorkerStorage.of(villager.getUuid(), chest));
                owned.owning(villager.getUuid());
                WorkerEquipment.equip(world, List.of(worker));
                context.assertTrue(
                        RingSweep.around(villager.getUuid(), grass, 48,
                                column -> GrassPatch.in(world, column, center.getY(), center, sector))
                                .filter(grass::equals).isPresent(),
                        "o RingSweep não encontrou a coluna que GrassPatch aceitou diretamente");

                Task task = VillageColonyMod.TASKS.create(
                        colony.id(), TaskType.COLLECT_SURFACE_RESOURCE,
                        TaskPriority.PRODUCTION, ResourceType.GRASS_BLOCK, 1);
                task.reserveFor(villager.getUuid());
                int opened = SurfaceGatheringWork.run(world, colony);
                context.assertTrue(opened == 1, "o coletor não abriu a tarefa reservada: " + task.state());

                SurfaceGatheringWork.tick(world);
                BlockPos selected = WorkTargets.of(villager.getUuid()).orElse(null);
                context.assertTrue(selected != null,
                        "a varredura da borda não escolheu nenhuma coluna de grama externa");
                context.assertTrue(
                        GrassPatch.in(world, selected, center.getY(), center, sector)
                                .filter(selected::equals).isPresent(),
                        "a varredura escolheu grama fora do setor permitido: " + selected);
                villager.refreshPositionAndAngles(
                        selected.getX() + 0.5, selected.getY(), selected.getZ() + 2.5, 0.0f, 0.0f);

                for (int tick = 0; tick < 80 && !world.getBlockState(selected).isAir(); tick++) {
                    SurfaceGatheringWork.tick(world);
                }

                context.assertTrue(
                        world.getBlockState(selected).isAir(),
                        "o fundidor não removeu o grass_block escolhido na borda externa");
                context.assertTrue(
                        villager.getEquippedStack(EquipmentSlot.MAINHAND).isOf(Items.IRON_SHOVEL),
                        "o fundidor não estava com a pá de ferro do mod");
                context.assertTrue(
                        ChestInventoryReader.read(world, center).amountOf(ResourceType.GRASS_BLOCK) == 1,
                        "o grass_block não chegou ao baú pessoal do fundidor");
                context.assertTrue(
                        task.state() == TaskState.COMPLETED,
                        "a tarefa não foi concluída após recolher o bloco: " + task.state());
                context.complete();
            } finally {
                owned.cleanUp();
            }
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "surface_sand_gathering", tickLimit = 100)
    public void smelterGathersSandOnlyOutsideTheProtectedVillageRadius(TestContext context) {
        var world = context.getWorld();
        Colony colony = surfaceColony(context, 5L, FarthestVillageSector.PROTECTED_RADIUS);
        BlockPos center = MinecraftTypeAdapter.toBlockPos(colony.center());
        ColonyPos chest = colony.center();
        ColonyFixture owned = ColonyFixture.create().owning(colony);
        Direction sector = FIXTURE_SECTOR;

        BlockPos near = context.getAbsolutePos(TARGET).offset(Direction.WEST, 2);
        BlockPos sand = context.getAbsolutePos(TARGET);
        BlockPos stand = sand.offset(FIXTURE_SECTOR.rotateYClockwise(), 2);

        world.setBlockState(near.down(), Blocks.SANDSTONE.getDefaultState());
        world.setBlockState(near, Blocks.SAND.getDefaultState());
        world.setBlockState(near.up(), Blocks.AIR.getDefaultState());

        world.setBlockState(sand.down(), Blocks.SANDSTONE.getDefaultState());
        world.setBlockState(sand, Blocks.SAND.getDefaultState());
        world.setBlockState(sand.up(), Blocks.AIR.getDefaultState());
        context.assertTrue(
                SandPatch.in(world, sand, center.getY()).filter(sand::equals).isPresent(),
                "o cenário precisa expor areia elegível no setor externo"
                        + refusal(world, sand, center, sector));
        world.setBlockState(stand.down(), Blocks.SANDSTONE.getDefaultState());
        VillagerEntity villager = EntityType.VILLAGER.create(world);
        villager.setBreedingAge(0);
        villager.refreshPositionAndAngles(
                stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 0.0f, 0.0f);
        context.assertTrue(world.spawnEntity(villager), "não foi possível criar o fundidor no setor de coleta");
        context.runAtTick(1, () -> {
            try {
                Worker worker = VillageColonyMod.WORKERS.register(villager.getUuid(), colony.id());
                worker.assign(ProfessionType.SMELTER);
                VillageColonyMod.STORAGES.register(WorkerStorage.of(villager.getUuid(), chest));
                owned.owning(villager.getUuid());
                WorkerEquipment.equip(world, List.of(worker));

                Task task = VillageColonyMod.TASKS.create(
                        colony.id(), TaskType.COLLECT_SURFACE_RESOURCE,
                        TaskPriority.PRODUCTION, ResourceType.SAND, 1);
                task.reserveFor(villager.getUuid());
                int opened = SurfaceGatheringWork.run(world, colony);
                context.assertTrue(opened == 1, "o coletor não abriu a tarefa de areia reservada: " + task.state());

                for (int tick = 0; tick < 80 && !world.getBlockState(sand).isAir(); tick++) {
                    SurfaceGatheringWork.tick(world);
                }

                context.assertTrue(world.getBlockState(near).isOf(Blocks.SAND),
                        "a coleta de areia invadiu o raio protegido da vila");
                context.assertTrue(world.getBlockState(sand).isAir(),
                        "o fundidor não removeu a areia do setor externo escolhido");
                context.assertTrue(
                        villager.getEquippedStack(EquipmentSlot.MAINHAND).isOf(Items.IRON_SHOVEL),
                        "o fundidor não estava com a pá de ferro do mod");
                context.assertTrue(
                        ChestInventoryReader.read(world, center).amountOf(ResourceType.SAND) == 1,
                        "a areia não chegou ao baú pessoal do fundidor");
                context.assertTrue(
                        task.state() == TaskState.COMPLETED,
                        "a tarefa de areia não foi concluída: " + task.state());
                context.complete();
            } finally {
                owned.cleanUp();
            }
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "surface_clay_gathering", tickLimit = 100)
    public void smelterGathersClayBallsWithItsSilkTouchShovel(TestContext context) {
        var world = context.getWorld();
        Colony colony = surfaceColony(context, 9L, FarthestVillageSector.PROTECTED_RADIUS);
        BlockPos center = MinecraftTypeAdapter.toBlockPos(colony.center());
        ColonyPos chest = colony.center();
        ColonyFixture owned = ColonyFixture.create().owning(colony);
        Direction sector = FIXTURE_SECTOR;

        BlockPos clay = context.getAbsolutePos(TARGET);
        BlockPos stand = clay.offset(FIXTURE_SECTOR.rotateYClockwise(), 2);

        world.setBlockState(clay.down(), Blocks.DIRT.getDefaultState());
        world.setBlockState(clay, Blocks.CLAY.getDefaultState());
        world.setBlockState(clay.up(), Blocks.AIR.getDefaultState());
        context.assertTrue(
                ClayPatch.in(world, clay, center.getY()).filter(clay::equals).isPresent(),
                "o cenário precisa expor argila elegível no setor externo"
                        + refusal(world, clay, center, sector));
        world.setBlockState(stand.down(), Blocks.DIRT.getDefaultState());
        VillagerEntity villager = EntityType.VILLAGER.create(world);
        villager.setBreedingAge(0);
        villager.refreshPositionAndAngles(
                stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 0.0f, 0.0f);
        context.assertTrue(world.spawnEntity(villager), "não foi possível criar o fundidor no setor de coleta");
        context.runAtTick(1, () -> {
            try {
                Worker worker = VillageColonyMod.WORKERS.register(villager.getUuid(), colony.id());
                worker.assign(ProfessionType.SMELTER);
                VillageColonyMod.STORAGES.register(WorkerStorage.of(villager.getUuid(), chest));
                owned.owning(villager.getUuid());
                WorkerEquipment.equip(world, List.of(worker));

                Task task = VillageColonyMod.TASKS.create(
                        colony.id(), TaskType.COLLECT_SURFACE_RESOURCE,
                        TaskPriority.PRODUCTION, ResourceType.CLAY_BALL, 4);
                task.reserveFor(villager.getUuid());
                context.assertTrue(SurfaceGatheringWork.run(world, colony) == 1,
                        "o coletor não abriu a tarefa de bolas de argila reservada: " + task.state());

                for (int tick = 0; tick < 80 && !world.getBlockState(clay).isAir(); tick++) {
                    SurfaceGatheringWork.tick(world);
                }

                context.assertTrue(world.getBlockState(clay).isAir(),
                        "o fundidor não removeu a argila do setor externo escolhido");
                context.assertTrue(
                        ChestInventoryReader.read(world, center).amountOf(ResourceType.CLAY_BALL) == 4,
                        "a pá com Toque Suave não pode impedir a entrega de bolas de argila");
                context.assertTrue(task.state() == TaskState.COMPLETED,
                        "a tarefa de bolas de argila não foi concluída: " + task.state());
                context.complete();
            } finally {
                owned.cleanUp();
            }
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "surface_dirt_gathering", tickLimit = 160)
    public void farmerGathersDirtOutsideTheSoilProtectedRadius(TestContext context) {
        var world = context.getWorld();
        Colony colony = surfaceColony(context, 13L, FarthestVillageSector.SOIL_PROTECTED_RADIUS);
        BlockPos center = MinecraftTypeAdapter.toBlockPos(colony.center());
        ColonyPos chest = colony.center();
        ColonyFixture owned = ColonyFixture.create().owning(colony);
        Direction sector = FIXTURE_SECTOR;

        BlockPos near = context.getAbsolutePos(TARGET).offset(Direction.WEST, 2);
        BlockPos dirt = context.getAbsolutePos(TARGET);
        BlockPos stand = dirt.offset(FIXTURE_SECTOR.rotateYClockwise(), 2);

        world.setBlockState(near.down(), Blocks.DIRT.getDefaultState());
        world.setBlockState(near, Blocks.DIRT.getDefaultState());
        world.setBlockState(near.up(), Blocks.AIR.getDefaultState());

        world.setBlockState(dirt.down(), Blocks.DIRT.getDefaultState());
        world.setBlockState(dirt, Blocks.DIRT.getDefaultState());
        world.setBlockState(dirt.up(), Blocks.AIR.getDefaultState());
        context.assertTrue(
                DirtPatch.in(world, dirt, center.getY(), center, sector).filter(dirt::equals).isPresent(),
                "o cenário precisa expor terra elegível no setor carregado"
                        + refusal(world, dirt, center, sector));
        world.setBlockState(stand.down(), Blocks.DIRT.getDefaultState());
        VillagerEntity villager = EntityType.VILLAGER.create(world);
        villager.setBreedingAge(0);
        villager.refreshPositionAndAngles(
                stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 0.0f, 0.0f);
        context.assertTrue(world.spawnEntity(villager), "não foi possível criar o fazendeiro no setor de coleta");
        context.runAtTick(1, () -> {
            try {
                context.assertTrue(world.getEntity(villager.getUuid()) == villager,
                        "fazendeiro criado no setor não está registrado no ServerWorld"
                                + stranding(world, stand, sector, villager));
                Worker worker = VillageColonyMod.WORKERS.register(villager.getUuid(), colony.id());
                worker.assign(ProfessionType.FARMER);
                VillageColonyMod.STORAGES.register(WorkerStorage.of(villager.getUuid(), chest));
                owned.owning(villager.getUuid());
                WorkerEquipment.equip(world, List.of(worker));
                context.assertTrue(
                        RingSweep.around(villager.getUuid(), dirt, 48,
                                column -> DirtPatch.in(world, column, center.getY(), center, sector))
                                .filter(dirt::equals).isPresent(),
                        "o RingSweep não encontrou a coluna que DirtPatch aceitou diretamente");

                Task task = VillageColonyMod.TASKS.create(
                        colony.id(), TaskType.COLLECT_SOIL,
                        TaskPriority.PRODUCTION, ResourceType.DIRT, 1);
                task.reserveFor(villager.getUuid());
                int opened = SurfaceGatheringWork.run(world, colony);
                context.assertTrue(opened == 1, "o coletor não abriu a tarefa reservada: " + task.state());

                for (int tick = 0; tick < 4 && WorkTargets.of(villager.getUuid()).isEmpty(); tick++) {
                    SurfaceGatheringWork.tick(world);
                }
                BlockPos selected = WorkTargets.of(villager.getUuid()).orElse(null);
                context.assertTrue(selected != null,
                        "a varredura da borda não escolheu nenhuma coluna de terra externa");
                context.assertTrue(
                        DirtPatch.in(world, selected, center.getY(), center, sector)
                                .filter(selected::equals).isPresent(),
                        "a varredura escolheu terra fora do setor permitido: " + selected);
                context.assertTrue(
                        FarthestVillageSector.isInSector(
                                center, selected, sector, FarthestVillageSector.SOIL_PROTECTED_RADIUS),
                        "a varredura invadiu o raio protegido ampliado da terra: " + selected);
                villager.refreshPositionAndAngles(
                        selected.getX() + 0.5, selected.getY(), selected.getZ() + 2.5, 0.0f, 0.0f);

                for (int tick = 0; tick < 120 && !world.getBlockState(selected).isAir(); tick++) {
                    SurfaceGatheringWork.tick(world);
                }

                context.assertTrue(world.getBlockState(near).isOf(Blocks.DIRT),
                        "a coleta de terra invadiu o raio protegido ampliado da vila");
                context.assertTrue(
                        world.getBlockState(selected).isAir(),
                        "o fazendeiro não removeu a terra escolhida no setor externo");
                context.assertTrue(
                        villager.getEquippedStack(EquipmentSlot.MAINHAND).isOf(Items.IRON_HOE),
                        "o fazendeiro não estava com a enxada de ferro do mod");
                context.assertTrue(
                        ChestInventoryReader.read(world, center).amountOf(ResourceType.DIRT) == 1,
                        "a terra não chegou ao baú pessoal do fazendeiro");
                context.assertTrue(
                        task.state() == TaskState.COMPLETED,
                        "a tarefa não foi concluída após recolher o bloco: " + task.state());
                context.complete();
            } finally {
                owned.cleanUp();
            }
        });
    }

    /** Regra 816: quem pula entre dois blocos sem chegar mais perto da areia a larga em trinta segundos. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "surface_no_nearer", tickLimit = 100)
    public void theGathererLeavesTheSandHeNeverGetsNearerTo(TestContext context) {
        var world = context.getWorld();
        Colony colony = surfaceColony(context, 5L, FarthestVillageSector.PROTECTED_RADIUS);
        ColonyFixture owned = ColonyFixture.create().owning(colony);
        BlockPos sand = context.getAbsolutePos(TARGET);
        BlockPos stand = sand.offset(FIXTURE_SECTOR.rotateYClockwise(), 2);

        world.setBlockState(sand.down(), Blocks.SANDSTONE.getDefaultState());
        world.setBlockState(sand, Blocks.SAND.getDefaultState());
        world.setBlockState(sand.up(), Blocks.AIR.getDefaultState());
        world.setBlockState(stand.down(), Blocks.SANDSTONE.getDefaultState());
        VillagerEntity villager = EntityType.VILLAGER.create(world);
        villager.setBreedingAge(0);
        villager.setNoGravity(true);
        // Fora do alcance da pá: ele ainda anda até a areia.
        villager.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY() + 9, stand.getZ() + 0.5, 0.0f, 0.0f);
        context.assertTrue(world.spawnEntity(villager), "não foi possível criar o fundidor no setor de coleta");
        context.runAtTick(1, () -> {
            UUID id = villager.getUuid();
            try {
                Worker worker = VillageColonyMod.WORKERS.register(id, colony.id());
                worker.assign(ProfessionType.SMELTER);
                VillageColonyMod.STORAGES.register(WorkerStorage.of(id, colony.center()));
                owned.owning(id);
                WorkerEquipment.equip(world, List.of(worker));
                Task task = VillageColonyMod.TASKS.create(colony.id(), TaskType.COLLECT_SURFACE_RESOURCE,
                        TaskPriority.PRODUCTION, ResourceType.SAND, 1);
                task.reserveFor(id);
                context.assertTrue(SurfaceGatheringWork.run(world, colony) == 1, "o coletor não abriu a tarefa: " + task.state());

                for (int tick = 0; tick < 80 && com.villagecolony.fabric.brain.WorkTargets.of(id).isEmpty(); tick++) {
                    SurfaceGatheringWork.tick(world);
                }
                context.assertTrue(com.villagecolony.fabric.brain.WorkTargets.of(id).filter(sand::equals).isPresent(),
                        "o cenário precisa do fundidor a caminho da areia");

                double x = villager.getX();
                int step = 0;

                while (task.state() != TaskState.AVAILABLE && step < 2_000) {
                    villager.refreshPositionAndAngles(x + (step / 40) % 2, villager.getY(), villager.getZ(), 0.0f, 0.0f);
                    SurfaceGatheringWork.tick(world);
                    step++;
                }

                context.assertTrue(task.state() == TaskState.AVAILABLE,
                        "Regra 816: ele pulou entre dois blocos por " + step + " tiques e seguiu atrás da mesma areia");
                context.assertTrue(step > 300, "ele largou a areia cedo demais, no passo " + step);
            } finally {
                owned.cleanUp();
                villager.discard();
            }
            context.complete();
        });
    }

    /** Regra 699: o coletor resgatado duas vezes da mesma água larga aquela areia, e não volta a cair por ela. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "surface_water_loop", tickLimit = 100)
    public void theGathererLeavesTheSandThatKeepsDroppingHimInTheWater(TestContext context) {
        var world = context.getWorld();
        Colony colony = surfaceColony(context, 5L, FarthestVillageSector.PROTECTED_RADIUS);
        ColonyFixture owned = ColonyFixture.create().owning(colony);
        BlockPos sand = context.getAbsolutePos(TARGET);
        BlockPos stand = sand.offset(FIXTURE_SECTOR.rotateYClockwise(), 2);

        world.setBlockState(sand.down(), Blocks.SANDSTONE.getDefaultState());
        world.setBlockState(sand, Blocks.SAND.getDefaultState());
        world.setBlockState(sand.up(), Blocks.AIR.getDefaultState());
        world.setBlockState(stand.down(), Blocks.SANDSTONE.getDefaultState());
        VillagerEntity villager = EntityType.VILLAGER.create(world);
        villager.setBreedingAge(0);
        villager.setNoGravity(true);
        // Fora do alcance da pá: ele ainda anda até a areia.
        villager.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY() + 9, stand.getZ() + 0.5, 0.0f, 0.0f);
        context.assertTrue(world.spawnEntity(villager), "não foi possível criar o fundidor no setor de coleta");
        context.runAtTick(1, () -> {
            UUID id = villager.getUuid();
            try {
                Worker worker = VillageColonyMod.WORKERS.register(id, colony.id());
                worker.assign(ProfessionType.SMELTER);
                VillageColonyMod.STORAGES.register(WorkerStorage.of(id, colony.center()));
                owned.owning(id);
                WorkerEquipment.equip(world, List.of(worker));
                Task task = VillageColonyMod.TASKS.create(colony.id(), TaskType.COLLECT_SURFACE_RESOURCE,
                        TaskPriority.PRODUCTION, ResourceType.SAND, 1);
                task.reserveFor(id);
                context.assertTrue(SurfaceGatheringWork.run(world, colony) == 1, "o coletor não abriu a tarefa: " + task.state());

                for (int tick = 0; tick < 80 && com.villagecolony.fabric.brain.WorkTargets.of(id).isEmpty(); tick++) {
                    SurfaceGatheringWork.tick(world);
                }
                context.assertTrue(com.villagecolony.fabric.brain.WorkTargets.of(id).filter(sand::equals).isPresent(),
                        "o cenário precisa do fundidor a caminho da areia");

                com.villagecolony.fabric.work.WaterRescue.fell(id, villager.getBlockPos(), world.getTime() - 300);
                SurfaceGatheringWork.tick(world);
                context.assertTrue(task.state() != TaskState.AVAILABLE, "um resgate só não larga a tarefa: " + task.state());

                com.villagecolony.fabric.work.WaterRescue.fell(id, villager.getBlockPos(), world.getTime());
                SurfaceGatheringWork.tick(world);
                context.assertTrue(task.state() == TaskState.AVAILABLE,
                        "Regra 699: depois do segundo resgate no mesmo lugar ele seguiu atrás da mesma areia: " + task.state());
                context.assertTrue(com.villagecolony.fabric.brain.WorkTargets.of(id).isEmpty(), "o destino continuou marcado");
            } finally {
                owned.cleanUp();
                villager.discard();
            }
            context.complete();
        });
    }
}
