package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.type.Side;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.EditLedger;
import com.villagecolony.fabric.integration.MineFlooding;
import com.villagecolony.gametest.ColonyFixture;
import com.villagecolony.fabric.integration.WorkerEquipment;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.server.world.ChunkTicketType;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.vehicle.ChestMinecartEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.MineshaftGenerator;
import net.minecraft.structure.StructurePiecesList;
import net.minecraft.structure.StructureStart;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.structure.MineshaftStructure;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureKeys;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Regra 558, ADR-087: a estrutura que a mina toca entra no mapa dela, e o mineiro recolhe tudo até os baús. */
public class MineSalvageGameTest implements FabricGameTest {

    /** A mina abandonada: madeira, trilho, teia, cerca e carrinho com baú saem, e o chão continua de pé. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_salvage_shaft", tickLimit = 40)
    public void theMineAbsorbsTheMineshaftAndTakesEverything(TestContext context) {
        try (Site site = new Site(context)) {
            ServerWorld world = site.world;
            site.carve();
            Structure mineshaft = world.getRegistryManager().get(RegistryKeys.STRUCTURE).getOrThrow(StructureKeys.MINESHAFT);
            site.generate(mineshaft);
            for (int step = 0; step < Site.LONG; step++) {
                world.setBlockState(site.cell(step, 0, 0), Blocks.RAIL.getDefaultState(), Block.FORCE_STATE);
            }
            world.setBlockState(site.cell(1, 0, 0).down(), Blocks.OAK_PLANKS.getDefaultState());
            for (int side = -1; side <= 1; side += 2) {
                world.setBlockState(site.cell(2, side, 0), Blocks.OAK_FENCE.getDefaultState());
                world.setBlockState(site.cell(2, side, 1), Blocks.OAK_FENCE.getDefaultState());
            }
            for (int lane = -1; lane <= 1; lane++) {
                world.setBlockState(site.cell(2, lane, 2), Blocks.OAK_PLANKS.getDefaultState());
            }
            world.setBlockState(site.cell(3, 1, 2), Blocks.COBWEB.getDefaultState());
            ChestMinecartEntity cart = EntityType.CHEST_MINECART.create(world);
            cart.refreshPositionAndAngles(site.cell(3, 0, 0), 0, 0);
            cart.setStack(0, new ItemStack(Items.DIAMOND, 3));
            world.spawnEntity(cart);
            BlockPos cave = site.cell(Site.LONG, 0, 0);
            world.setBlockState(cave, Blocks.AIR.getDefaultState());

            // A pedra ao lado da passagem, com a estrutura atrás: a casca não pode tapar a entrada.
            MineAnnexes.touch(world, site.mine, List.of(site.door));
            MineShell.wrap(world, site.door);
            context.assertTrue(world.getBlockState(site.cell(0, 0, 1)).isAir(),
                    "Regra 558: a casca tapou a entrada da estrutura");
            context.assertTrue(MineWalk.inside(site.mine, site.cell(2, 0, 0)), "Regra 558: o corredor não entrou no mapa");
            context.assertFalse(world.getBlockState(cave).isAir(), "Regra 558: a caverna no fim do corredor ficou aberta: " + site.whyOpen(cave));

            site.collectEverything();

            for (BlockPos at : BlockPos.iterate(site.low(), site.high())) {
                context.assertFalse(MineFinds.isFind(world, at, world.getBlockState(at)),
                        "Regra 558: sobrou " + world.getBlockState(at) + " em " + at.toShortString());
            }
            context.assertTrue(world.getBlockState(site.cell(1, 0, 0).down()).isSolidBlock(world, site.cell(1, 0, 0).down()),
                    "Regra 558: o piso de tábua devia virar pedra, não buraco");
            context.assertTrue(cart.isRemoved(), "Regra 558: o carrinho ficou no trilho");
            site.expect(Items.RAIL, Site.LONG);
            site.expect(Items.OAK_PLANKS, 4);
            site.expect(Items.OAK_FENCE, 4);
            site.expect(Items.STRING, 1);
            site.expect(Items.DIAMOND, 3);
            site.expect(Items.CHEST_MINECART, 1);
            context.assertTrue(MineWalk.toward(world, site.mine, site.cell(3, 0, 0), site.door).isPresent(),
                    "Regra 558: depois da coleta o mineiro não volta");
        }
        context.complete();
    }

    /** A masmorra se acha pelo gerador, que sai primeiro; o baú sai com o conteúdo, inclusive o item encantado. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_salvage_dungeon", tickLimit = 40)
    public void theDungeonLosesItsSpawnerFirstAndItsChestKeepsNothing(TestContext context) {
        try (Site site = new Site(context)) {
            ServerWorld world = site.world;
            BlockPos spawner = site.cell(2, 0, 0);
            for (BlockPos at : BlockPos.iterate(spawner.add(-3, -1, -3), spawner.add(3, 3, 3))) {
                boolean wall = Math.abs(at.getX() - spawner.getX()) == 3 || Math.abs(at.getZ() - spawner.getZ()) == 3
                        || at.getY() < spawner.getY();
                if (!MineFlooding.isPassage(at)) {
                    world.setBlockState(at, wall ? Blocks.MOSSY_COBBLESTONE.getDefaultState() : Blocks.AIR.getDefaultState());
                }
            }
            world.setBlockState(site.cell(-1, 0, 0), Blocks.AIR.getDefaultState());
            world.setBlockState(site.cell(-1, 0, 1), Blocks.AIR.getDefaultState());
            world.setBlockState(spawner, Blocks.SPAWNER.getDefaultState());
            BlockPos chestAt = site.cell(1, 1, 0);
            world.setBlockState(chestAt, Blocks.CHEST.getDefaultState());
            ItemStack sword = new ItemStack(Items.IRON_SWORD);
            sword.setDamage(7);
            ((ChestBlockEntity) world.getBlockEntity(chestAt)).setStack(0, sword);
            ((ChestBlockEntity) world.getBlockEntity(chestAt)).setStack(5, new ItemStack(Items.BREAD, 4));

            MineAnnexes.touch(world, site.mine, List.of(site.door));
            BlockPos first = MineSalvage.next(world, site.mine, site.miner.getUuid()).orElse(null);
            context.assertTrue(spawner.equals(first), "Regra 558: o gerador de monstros devia sair primeiro, saiu " + first);

            context.assertTrue(MineDigging.nextTarget(world, site.miner.getUuid(), site.colony, site.door)
                    .filter(spawner::equals).isPresent(), "Regra 558: a fila de escavação não ofereceu o achado");
            site.collectEverything();

            context.assertTrue(!world.getBlockState(spawner).isOf(Blocks.SPAWNER),
                    "Regra 558: o gerador ficou");
            context.assertFalse(world.getBlockState(chestAt).isOf(Blocks.CHEST), "Regra 558: o baú ficou");
            site.expect(Items.CHEST, 1);
            site.expect(Items.BREAD, 4);
            context.assertTrue(site.stacks().stream().anyMatch(stack -> stack.isOf(Items.IRON_SWORD) && stack.getDamage() == 7),
                    "Regra 558: a espada do baú devia chegar com o desgaste dela: " + site.stacks());
            context.assertTrue(site.count(Items.MOSSY_COBBLESTONE) > 10, "Regra 558: a parede de musgo devia ser recolhida");
        }
        context.complete();
    }

    /** Regra 3: o que o jogador pôs dentro do trecho fica, e fora de estrutura nada é recolhido. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_salvage_player", tickLimit = 40)
    public void whatThePlayerPlacedStays(TestContext context) {
        try (Site site = new Site(context)) {
            ServerWorld world = site.world;
            site.carve();
            BlockPos shelf = site.cell(1, 1, 0);
            world.setBlockState(shelf, Blocks.BOOKSHELF.getDefaultState());
            context.assertTrue(MineSalvage.next(world, site.mine, site.miner.getUuid()).isEmpty(),
                    "sem estrutura, a estante não é achado");

            site.generate(world.getRegistryManager().get(RegistryKeys.STRUCTURE).getOrThrow(StructureKeys.MINESHAFT));
            MineAnnexes.touch(world, site.mine, List.of(site.door));
            context.assertTrue(MineSalvage.mayCollect(world, site.mine, shelf), "a estante da estrutura é achado");
            EditLedger.player(world, shelf, Blocks.AIR.getDefaultState(), world.getBlockState(shelf));
            context.assertFalse(MineSalvage.mayCollect(world, site.mine, shelf), "Regra 3: a estante do jogador fica");
        }
        context.complete();
    }

    /** O mineiro de verdade, com as pernas dele: entra no corredor, escolhe, anda, bate e guarda sozinho. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_salvage_walk", tickLimit = 2400)
    public void theMinerWalksInAndCollectsOnHisOwn(TestContext context) {
        Site site = new Site(context);
        ServerWorld world = site.world;
        site.carve();
        site.generate(world.getRegistryManager().get(RegistryKeys.STRUCTURE).getOrThrow(StructureKeys.MINESHAFT));
        for (int step = 0; step < Site.LONG; step++) {
            world.setBlockState(site.cell(step, 0, 0), Blocks.RAIL.getDefaultState(), Block.FORCE_STATE);
            world.setBlockState(site.cell(step, 0, 0).down(), Blocks.OAK_PLANKS.getDefaultState());
        }
        site.employ();
        context.runAtEveryTick(() -> {
            site.keepAwake();
            if (site.count(Items.RAIL) == Site.LONG && site.count(Items.OAK_PLANKS) == Site.LONG) {
                site.close();
                context.complete();
            }
        });
        context.runAtTick(2250, () -> {
            String report = site.stacks() + " mineiro em " + site.miner.getBlockPos().toShortString()
                    + " alvo " + site.job.target + " porta " + site.door.toShortString();
            site.close();
            context.throwGameTestException("Regra 558: o mineiro não recolheu tudo andando: " + report);
        });
    }

    /** Um pedaço de rocha com uma passagem aberta da mina e lugar, ao lado dela, para uma estrutura de 5 × 3 × 3. */
    private static final class Site implements AutoCloseable {

        static final int LONG = 5;

        final TestContext context;
        final ServerWorld world;
        final UUID colony = UUID.randomUUID();
        final Mine mine;
        final BlockPos door;
        final Direction way;
        final VillagerEntity miner;
        final BlockPos chest;
        final MinerWork.Job job;
        private ColonyFixture fixture;

        /**
         * As vilas de outros testes do mesmo lote que cobrem este cenário: a casca delas não recebe parede. Saem do
         * registro enquanto o teste roda, num tique só, e voltam no fim.
         */
        private final List<Colony> foreign = new ArrayList<>();

        private final BlockPos from;
        private final BlockPos to;

        Site(TestContext context) {
            this.context = context;
            world = context.getWorld();
            BlockPos mouth = context.getAbsolutePos(new BlockPos(6, 160, 6));
            MineShaft shaft = MineShaft.from(MinecraftTypeAdapter.toColonyPos(mouth), Side.NORTH);
            mine = Mine.restore(colony, shaft, 0);
            VillageColonyMod.MINES.restore(mine);
            MineAnnexes.clear();

            Set<ColonyPos> planned = new HashSet<>(mine.plannedCells());
            var volume = com.villagecolony.core.construction.model.MineVolume.of(mine);
            BlockPos foundDoor = null;
            Direction foundWay = Direction.NORTH;
            for (ColonyPos cell : planned) {
                for (Direction side : Direction.Type.HORIZONTAL) {
                    BlockPos at = MinecraftTypeAdapter.toBlockPos(cell);
                    if (foundDoor == null && planned.contains(MinecraftTypeAdapter.toColonyPos(at.up()))
                            && !planned.contains(MinecraftTypeAdapter.toColonyPos(at.down()))
                            && fits(planned, volume.low(), volume.high(), at, side, mouth.getY())) {
                        foundDoor = at;
                        foundWay = side;
                    }
                }
            }
            context.assertTrue(foundDoor != null, "o plano da mina devia ter rocha livre ao lado de uma passagem");
            door = foundDoor;
            way = foundWay;
            from = door.add(-9, -4, -9);
            to = door.add(9, 8, 9);
            VillageColonyMod.COLONIES.all().stream().filter(other -> other.bounds()
                    .filter(box -> box.minX() <= to.getX() && box.maxX() >= from.getX()
                            && box.minZ() <= to.getZ() && box.maxZ() >= from.getZ()).isPresent()).forEach(foreign::add);
            foreign.forEach(other -> VillageColonyMod.COLONIES.remove(other.id()));
            for (BlockPos at : BlockPos.iterate(from, to)) {
                world.setBlockState(at, Blocks.STONE.getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
            }
            for (int up = 0; up < 3; up++) {
                world.setBlockState(door.up(up), Blocks.AIR.getDefaultState());
            }
            chest = door.up(7);
            world.setBlockState(chest.up(), Blocks.AIR.getDefaultState());
            world.setBlockState(chest, Blocks.CHEST.getDefaultState());
            miner = EntityType.VILLAGER.create(world);
            miner.setAiDisabled(true);
            miner.setNoGravity(true);
            stand(door);
            world.spawnEntity(miner);
            Task task = VillageColonyMod.TASKS.create(
                    colony, TaskType.COLLECT_STONE, TaskPriority.PRODUCTION, ResourceType.COBBLESTONE, 64);
            job = new MinerWork.Job(task, door);
            MinerWork.JOBS.put(miner.getUuid(), job);
        }

        /** Contrata o mineiro: com cérebro, peso, casa na colônia e a tarefa no nome dele. */
        void employ() {
            giveBack();
            world.setTimeOfDay(net.minecraft.entity.ai.brain.Schedule.WORK_TIME);
            Colony owner = Colony.create(colony, MinecraftTypeAdapter.toColonyPos(chest));
            VillageColonyMod.COLONIES.register(owner);
            miner.setNoGravity(false);
            miner.setAiDisabled(false);
            var worker = VillageColonyMod.WORKERS.register(miner.getUuid(), colony);
            worker.assign(ProfessionType.MINER);
            WorkerEquipment.equip(world, List.of(worker));
            VillageColonyMod.STORAGES.register(
                    WorkerStorage.of(miner.getUuid(), MinecraftTypeAdapter.toColonyPos(chest)));
            job.task.reserveFor(miner.getUuid());
            job.target = null;
            fixture = ColonyFixture.create().owning(owner).owning(miner.getUuid());
            keepAwake();
        }

        private void giveBack() {
            foreign.forEach(VillageColonyMod.COLONIES::register);
            foreign.clear();
        }

        /** O mapa da mina fica fora do pedaço que o teste segura: sem isto o mineiro não vive nenhum tique. */
        void keepAwake() {
            for (ChunkPos at : ChunkPos.stream(new ChunkPos(door), 1).toList()) {
                world.getChunkManager().addTicket(ChunkTicketType.PORTAL, at, 3, door);
            }
        }

        private static boolean fits(Set<ColonyPos> planned, ColonyPos low, ColonyPos high, BlockPos at, Direction way,
                int mouthY) {
            Direction across = way.rotateYClockwise();
            for (int step = 1; step <= LONG + 2; step++) {
                for (int lane = -3; lane <= 3; lane++) {
                    for (int up = -1; up <= 4; up++) {
                        BlockPos cell = at.offset(way, step).offset(across, lane).up(up);
                        if (planned.contains(MinecraftTypeAdapter.toColonyPos(cell))
                                || cell.getX() < low.x() || cell.getX() > high.x() || cell.getZ() < low.z()
                                || cell.getZ() > high.z() || cell.getY() < low.y()
                                || cell.getY() > mouthY - MineAnnexes.BELOW_MOUTH) {
                            return false;
                        }
                    }
                }
            }
            return true;
        }

        /** {@code step} conta da passagem para dentro da estrutura, {@code lane} para os lados, {@code up} para cima. */
        BlockPos cell(int step, int lane, int up) {
            return door.offset(way, step + 1).offset(way.rotateYClockwise(), lane).up(up);
        }

        BlockPos low() {
            BlockBox box = BlockBox.create(cell(0, -1, 0), cell(LONG - 1, 1, 2));
            return new BlockPos(box.getMinX() - 1, box.getMinY() - 1, box.getMinZ() - 1);
        }

        BlockPos high() {
            BlockBox box = BlockBox.create(cell(0, -1, 0), cell(LONG - 1, 1, 2));
            return new BlockPos(box.getMaxX() + 1, box.getMaxY() + 1, box.getMaxZ() + 1);
        }

        void carve() {
            for (BlockPos at : BlockPos.iterate(cell(0, -1, 0), cell(LONG - 1, 1, 2))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState());
            }
        }

        /** Registra no mapa uma peça de mina abandonada, como o gerador do jogo faz. */
        void generate(Structure structure) {
            BlockBox box = BlockBox.create(cell(0, -1, 0), cell(LONG - 1, 1, 2));
            ChunkPos start = new ChunkPos(cell(2, 0, 0));
            var piece = new MineshaftGenerator.MineshaftCorridor(
                    0, Random.create(1), box, way, MineshaftStructure.Type.NORMAL);
            world.getChunk(start.x, start.z).setStructureStart(structure,
                    new StructureStart(structure, start, 0, new StructurePiecesList(List.of(piece))));
            box.streamChunkPos().forEach(at -> {
                Chunk chunk = world.getChunk(at.x, at.z);
                chunk.addStructureReference(structure, start.toLong());
            });
            MineAnnexes.clear();
        }

        private void stand(BlockPos feet) {
            miner.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 0, 0);
        }

        /** O turno inteiro sem a caminhada: escolhe, fica onde a escolha mandou, bate até sair, e de novo. */
        void collectEverything() {
            WorkerStorage storage = WorkerStorage.of(miner.getUuid(), MinecraftTypeAdapter.toColonyPos(chest));
            for (int blocks = 0; blocks < 400; blocks++) {
                stand(door);
                BlockPos next = MineSalvage.next(world, mine, miner.getUuid()).orElse(null);
                if (next == null) {
                    break;
                }
                var verdict = MiningTarget.judge(world, next, miner.getBlockPos());
                context.assertTrue(verdict.eligible() && verdict.workPosition() != null,
                        "Regra 558: " + world.getBlockState(next) + " em " + next.toShortString() + " sem lugar: " + verdict);
                stand(verdict.workPosition());
                job.target = next;
                for (int tick = 0; tick < 4000 && next.equals(job.target); tick++) {
                    MinerHands.mine(world, miner, job, storage);
                }
                context.assertTrue(job.target == null, "Regra 558: não terminou " + world.getBlockState(next));
                MineSalvage.forgetQuota(job.task);
            }
        }

        /** O que segurou a parede aqui: a mina e a vila de outro teste do mesmo lote também protegem o que é delas. */
        String whyOpen(BlockPos at) {
            return "passagem=" + MineFlooding.isPassage(at) + " vila=" + MineReturn.isVillageShell(world, at)
                    + " protegido=" + !com.villagecolony.fabric.integration.BlockProtection.mayBreak(
                            world, at, world.getBlockState(at))
                    + " superficie=" + MineShell.atTheSurface(world, at)
                    + " gente=" + world.getOtherEntities(null, new net.minecraft.util.math.Box(at))
                    + " trechos=" + mine.graph().annexes();
        }

        List<ItemStack> stacks() {
            List<ItemStack> found = new ArrayList<>();
            var barrel = (net.minecraft.inventory.Inventory) world.getBlockEntity(chest);
            for (int slot = 0; slot < barrel.size(); slot++) {
                if (!barrel.getStack(slot).isEmpty()) {
                    found.add(barrel.getStack(slot));
                }
            }
            return found;
        }

        int count(Item item) {
            return stacks().stream().filter(stack -> stack.isOf(item)).mapToInt(ItemStack::getCount).sum();
        }

        void expect(Item item, int amount) {
            context.assertTrue(count(item) == amount,
                    "Regra 558: esperava " + amount + " de " + item + " no baú, há " + count(item) + ": " + stacks());
        }

        @Override
        public void close() {
            giveBack();
            if (fixture != null) {
                fixture.cleanUp();
            }
            MinerWork.JOBS.remove(miner.getUuid());
            VillageColonyMod.TASKS.remove(job.task.id());
            miner.discard();
            VillageColonyMod.MINES.removeOfColony(colony);
            for (var cart : world.getEntitiesByClass(ChestMinecartEntity.class,
                    new net.minecraft.util.math.Box(door).expand(12), cart -> true)) {
                cart.clear();
                cart.discard();
            }
            for (BlockPos at : BlockPos.iterate(from, to)) {
                if (world.getBlockEntity(at) instanceof net.minecraft.inventory.Inventory inventory) {
                    inventory.clear();
                }
                world.setBlockState(at, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
            }
            Structure mineshaft = world.getRegistryManager().get(RegistryKeys.STRUCTURE).getOrThrow(StructureKeys.MINESHAFT);
            ChunkPos start = new ChunkPos(cell(2, 0, 0));
            world.getChunk(start.x, start.z).setStructureStart(mineshaft, StructureStart.DEFAULT);
            MineAnnexes.clear();
        }
    }
}
