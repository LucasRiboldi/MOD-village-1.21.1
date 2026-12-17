package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.construction.model.PathStep;
import com.villagecolony.core.construction.model.RoadGraph;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.Side;
import com.villagecolony.data.save.ColonySavedData;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.MineMouth;
import com.villagecolony.fabric.integration.RoadRegionEvents;
import com.villagecolony.fabric.integration.WorldPathTerrain;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/** Branco só onde se entra, colado na porta, e sem entrada não há ramal — Regra 223. */
public class EntrancesAtTheDoorGameTest implements FabricGameTest {

    private static final int SIZE = 40;

    /** Uma arena plana com vila, longe das outras arenas de teste. */
    private static final class Arena {
        final TestContext context;
        final ServerWorld world;
        final BlockPos origin;
        final ColonyFixture fixture;
        final Colony colony;
        final Set<ColonyPos> paths = new HashSet<>();
        final Set<UUID> buildings = new HashSet<>();

        Arena(TestContext context, int y) {
            this.context = context;
            world = context.getWorld();
            origin = context.getAbsolutePos(new BlockPos(1, y, 1));
            chunks(true);

            for (BlockPos at : BlockPos.iterate(origin, origin.add(SIZE, 0, SIZE))) {
                world.setBlockState(at, Blocks.GRASS_BLOCK.getDefaultState(), 18);
            }

            fixture = ColonyFixture.colonyAtWorld(origin.add(20, 1, 2));
            colony = fixture.colony();
        }

        void path(int fromX, int toX, int fromZ, int toZ) {
            for (BlockPos at : BlockPos.iterate(origin.add(fromX, 0, fromZ), origin.add(toX, 0, toZ))) {
                world.setBlockState(at, Blocks.DIRT_PATH.getDefaultState(), 18);
                paths.add(cell(at));
            }
        }

        ColonyPos cell(BlockPos at) {
            return MinecraftTypeAdapter.toColonyPos(at);
        }

        ColonyPos cell(int x, int z) {
            return cell(origin.add(x, 0, z));
        }

        void building(String path, BlockPos min, BlockPos max) {
            Building building = new Building(UUID.randomUUID(), colony.id(), ResourceId.vanilla(path), cell(min), cell(max), true);

            buildings.add(building.id());
            VillageColonyMod.BUILDINGS.register(building);
        }

        /** Uma porta de frente para o norte. */
        void door(BlockPos at) {
            var lower = Blocks.OAK_DOOR.getDefaultState().with(DoorBlock.FACING, Direction.SOUTH);

            world.setBlockState(at, lower.with(DoorBlock.HALF, DoubleBlockHalf.LOWER), 18);
            world.setBlockState(at.up(), lower.with(DoorBlock.HALF, DoubleBlockHalf.UPPER), 18);
        }

        /** Uma releitura, sem exigir o grafo: sem entrada lida ainda, o grafo planejado não nasce (ADR-065). */
        void read() {
            RoadGraphRefresh.publish(world, colony, paths);
        }

        /** Uma releitura e o grafo dela, se houver: sem nada ligado, o grafo planejado não nasce. */
        java.util.Optional<RoadGraph> readGraph() {
            read();
            return ColonySavedData.get(world.getServer()).roadGraphs().graph(colony.id());
        }

        RoadGraph publish() {
            RoadGraphRefresh.publish(world, colony, paths);

            return ColonySavedData.get(world.getServer()).roadGraphs().graph(colony.id()).orElseThrow();
        }

        void end() {
            buildings.forEach(VillageColonyMod.BUILDINGS::remove);
            fixture.cleanUp();
            ShepherdPens.clearAll();

            for (BlockPos at : BlockPos.iterate(origin, origin.add(SIZE, 9, SIZE))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), 18);
            }

            chunks(false);
        }

        private void chunks(boolean forced) {
            for (int x = origin.getX() >> 4; x <= (origin.getX() + SIZE) >> 4; x++) {
                for (int z = origin.getZ() >> 4; z <= (origin.getZ() + SIZE) >> 4; z++) {
                    world.setChunkForced(x, z, forced);
                }
            }
        }
    }

    private static void run(TestContext context, int y, Consumer<Arena> scenario) {
        Arena arena = new Arena(context, y);

        try {
            scenario.accept(arena);
        } finally {
            arena.end();
        }

        context.complete();
    }

    private static boolean isEntrance(RoadGraph graph, ColonyPos at) {
        return graph.nodes().stream().anyMatch(node -> node.position().equals(at) && node.roles().contains(RoadGraph.Role.ENTRANCE));
    }

    private static boolean isLinked(RoadGraph graph, ColonyPos at) {
        return graph.edges().stream().anyMatch(edge -> edge.from().equals(at) || edge.to().equals(at));
    }

    private static boolean onALine(RoadGraph graph, ColonyPos at) {
        return graph.edges().stream().anyMatch(edge -> edge.columns().contains(at));
    }

    /** A caixa da casa inclui a frente da porta: o branco fica na porta, e uma linha nova sai da caixa até a rua. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "door_entrance_box", tickLimit = 20)
    public void aDoorDeepInTheBoxHasItsMarkerThereAndALineToTheRoad(TestContext context) {
        run(context, 60, arena -> {
            arena.path(2, 38, 2, 2);
            arena.building("village/plains/houses/test_house", arena.origin.add(10, 1, 5), arena.origin.add(18, 5, 12));
            arena.door(arena.origin.add(14, 1, 8));

            RoadGraph graph = arena.publish();
            ColonyPos front = arena.cell(14, 7);

            context.assertTrue(isEntrance(graph, front), "Regra 223: o branco não ficou na frente da porta: " + graph.nodes());
            context.assertFalse(isEntrance(graph, arena.cell(14, 4)), "Regra 223: o branco ainda fica fora da caixa: " + graph.nodes());
            context.assertTrue(isLinked(graph, front), "Regra 223: a porta ficou sem linha até a rua: " + graph.edges());
            context.assertTrue(onALine(graph, arena.cell(14, 5)), "Regra 223: a linha não saiu pela frente da porta: " + graph.edges());
        });
    }

    /** A saída da BigHouseMOD vira para a rua quando há um desnível logo depois do chão da porta (Regra 223). */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "desert_house_entrance", tickLimit = 20)
    public void theDesertBigHouseLinksAroundADropOutsideItsBox(TestContext context) {
        run(context, 63, arena -> {
            arena.path(2, 38, 2, 2);
            BlockPos front = arena.origin.add(14, 0, 9);
            arena.building("bighousemod", arena.origin.add(10, 0, 9), arena.origin.add(18, 5, 19));
            arena.door(front.south().up());
            for (BlockPos at : List.of(front, front.north())) {
                arena.world.setBlockState(at, Blocks.SAND.getDefaultState(), 18);
            }
            for (BlockPos at : BlockPos.iterate(front.north(2).west(2), front.north(2).east(2))) {
                arena.world.setBlockState(at, Blocks.AIR.getDefaultState(), 18);
            }

            RoadGraph graph = arena.publish();
            ColonyPos entrance = arena.cell(front);

            context.assertTrue(isEntrance(graph, entrance), "A entrada saiu da frente da porta");
            context.assertTrue(onALine(graph, arena.cell(front.north())), "A linha não saiu da caixa");
            context.assertTrue(graph.edges().stream().anyMatch(edge -> edge.roadClass() == RoadGraph.RoadClass.PRIMARY
                            && (edge.from().equals(entrance) || edge.to().equals(entrance))),
                    "A casa não alcançou a rua principal");
        });
    }

    /** Regra 305: a rua em outro nível da mesma coluna não muda o chão da entrada. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "door_entrance_height", tickLimit = 20)
    public void theEntranceStaysOnTheGroundFloorUnderAHigherPath(TestContext context) {
        run(context, 65, arena -> {
            arena.path(2, 38, 2, 2);
            arena.path(14, 14, 3, 6);
            BlockPos min = arena.origin.add(10, 1, 5);
            BlockPos max = arena.origin.add(18, 5, 12);
            BlockPos front = arena.origin.add(14, 0, 7);
            arena.building("village/plains/houses/test_house", min, max);
            arena.door(front.south().up());
            BlockPos upper = front.up(4);
            arena.world.setBlockState(upper.down(), Blocks.STONE.getDefaultState(), 18);
            arena.world.setBlockState(upper, Blocks.DIRT_PATH.getDefaultState(), 18);

            context.assertTrue(DoorFronts.of(arena.world, min, max).contains(front), "A leitura da porta deve achar o piso térreo");
            BlockPos scanned = RoadGraphRefresh.pathInColumn(arena.world, upper, null).orElseThrow();
            context.assertTrue(scanned.equals(upper), "A leitura da rua deve achar o piso superior na mesma coluna");
            arena.paths.add(arena.cell(scanned));

            for (int read = 0; read < 2; read++) {
                RoadGraph graph = arena.publish();
                ColonyPos entrance = arena.cell(front);
                context.assertTrue(isEntrance(graph, entrance), "O grafo perdeu a altura do piso térreo: " + graph.nodes());
                context.assertFalse(isEntrance(graph, arena.cell(upper)), "A rua elevada ganhou um nó de entrada");
                context.assertTrue(graph.edges().stream().anyMatch(edge -> edge.roadClass() == RoadGraph.RoadClass.PRIMARY
                                && (edge.from().equals(entrance) || edge.to().equals(entrance))),
                        "A entrada térrea ficou fora da rede principal");
            }
        });
    }

    /** Regra 295: a recusa dura até mudar o acesso. Água continua sem linha (Regras 177 e 264). */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "entrance_reconnection", tickLimit = 20)
    public void theHouseAndMineReconnectAfterTheirOnlyCrossingDries(TestContext context) {
        run(context, 100, arena -> {
            arena.path(2, 38, 2, 2);
            arena.building("village/plains/houses/test_house", arena.origin.add(9, 1, 12), arena.origin.add(17, 5, 19));
            arena.door(arena.origin.add(13, 1, 15));
            ColonyPos door = arena.cell(13, 14);
            BlockPos mouth = arena.origin.add(26, 1, 25);
            UUID id = arena.colony.id();
            VillageColonyMod.MINES.open(id, MineShaft.from(arena.cell(mouth), Side.SOUTH));
            MineMouth.furnish(arena.world, mouth, Direction.SOUTH, false);

            BlockPos crossing = arena.origin.add(20, 0, 8);
            for (BlockPos floor : BlockPos.iterate(arena.origin.add(0, 0, 8), arena.origin.add(SIZE, 0, 10))) {
                if (floor.getX() != crossing.getX()) {
                    arena.world.setBlockState(floor, Blocks.AIR.getDefaultState(), 18);
                }
            }

            arena.world.setBlockState(crossing, Blocks.WATER.getDefaultState(), 18);
            ColonyPos passage = arena.cell(crossing);
            PathStep refused = new PathStep(passage.x(), passage.y(), passage.z(), Side.NORTH, 0, 0);
            RoadRegionEvents.refused(id, refused);
            java.util.Optional<RoadGraph> wet = arena.readGraph();
            Set<ColonyPos> mineFronts = MineGates.fronts(arena.world, arena.colony, new WorldPathTerrain(arena.world, id));
            context.assertTrue(mineFronts.size() == 1, "O arco precisa ter uma entrada no cenário");
            ColonyPos gate = mineFronts.iterator().next();
            context.assertFalse(wet.isPresent() && onALine(wet.get(), passage), "O grafo não pode atravessar a água");

            arena.world.setBlockState(crossing.up(8), Blocks.STONE_BRICKS.getDefaultState(), 18);
            context.assertTrue(RoadRegionEvents.refusedColumns(id).contains(ColonyRoads.column(passage.x(), passage.z())),
                    "Uma edição acima da passagem não deve apagar a recusa");
            BlockPos support = crossing.down();
            var previousSupport = arena.world.getBlockState(support);
            arena.world.setBlockState(support, Blocks.GRASS_BLOCK.getDefaultState(), 18);
            try {
                context.assertTrue(RoadRegionEvents.refusedColumns(id).isEmpty(), "O apoio alterado deve liberar nova busca");
                context.assertFalse(arena.readGraph().map(graph -> onALine(graph, passage)).orElse(false),
                        "Reler o terreno não libera a água");
                RoadRegionEvents.refused(id, refused);
                arena.world.setBlockState(crossing, Blocks.GRASS_BLOCK.getDefaultState(), 18);
                for (int read = 0; read < 3; read++) {
                    arena.read();
                }
                RoadGraph dry = arena.publish();
                context.assertTrue(onALine(dry, passage), "A recusa antiga ainda bloqueia a única passagem seca");
                for (ColonyPos front : List.of(door, gate)) {
                    context.assertTrue(dry.edges().stream().anyMatch(edge -> edge.roadClass() == RoadGraph.RoadClass.PRIMARY
                                    && (edge.from().equals(front) || edge.to().equals(front))),
                            "A entrada não voltou à rede principal: " + front);
                }
            } finally {
                arena.world.setBlockState(support, previousSupport, 18);
            }
        });
    }

    /**
     * Regra 508: o ramal da mina chega ao chão sob o arco, também quando havia árvore no lugar do arco (Regra 503). No
     * jogo da 0.4.248 uma peça do arco era folha, o arco não contava como de pé, e a rua acabou 9 blocos antes.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_branch_to_the_arch", tickLimit = 20)
    public void theMineBranchReachesTheGroundUnderTheArch(TestContext context) {
        run(context, 100, arena -> {
            arena.path(2, 38, 2, 2);
            BlockPos mouth = arena.origin.add(26, 1, 22);
            UUID id = arena.colony.id();

            for (BlockPos leaf : BlockPos.iterate(mouth.add(-4, 1, -1), mouth.add(4, 5, 1))) {
                arena.world.setBlockState(leaf, Blocks.SPRUCE_LEAVES.getDefaultState(), 18);
            }
            VillageColonyMod.MINES.open(id, MineShaft.from(arena.cell(mouth), Side.SOUTH));
            MineMouth.furnish(arena.world, mouth, Direction.SOUTH, false);
            com.villagecolony.fabric.integration.MineYard.layOnce(arena.world, mouth, Direction.SOUTH);

            ColonyPos arch = arena.cell(com.villagecolony.fabric.integration.MineYard.underTheArch(mouth, Direction.SOUTH));
            Set<ColonyPos> gates = MineGates.fronts(arena.world, arena.colony, new WorldPathTerrain(arena.world, id));
            context.assertTrue(gates.equals(Set.of(arch)), "a entrada da mina devia ficar sob o arco, em " + arch + ", e ficou em "
                    + gates);

            for (int read = 0; read < 3; read++) {
                arena.read();
            }
            RoadGraph graph = arena.publish();
            context.assertTrue(graph.edges().stream().anyMatch(edge -> edge.roadClass() == RoadGraph.RoadClass.PRIMARY
                            && (edge.from().equals(arch) || edge.to().equals(arch))),
                    "Regra 508: a rua não chegou ao arco: " + graph.edges().stream().map(edge -> edge.from() + " a "
                            + edge.to() + " " + edge.roadClass()).toList());
        });
    }

    /** O caminho que já leva da porta à rua vale: há rua logo em frente à porta, e a linha não cruza em reta até ela. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "door_entrance_path", tickLimit = 20)
    public void theLineFollowsThePathThatAlreadyLeavesTheDoor(TestContext context) {
        run(context, 70, arena -> {
            arena.path(2, 38, 16, 16);
            arena.path(13, 13, 7, 16);
            arena.path(2, 38, 3, 3);
            arena.path(38, 38, 3, 16);
            arena.building("village/plains/houses/test_house", arena.origin.add(10, 1, 5), arena.origin.add(18, 5, 12));
            arena.door(arena.origin.add(14, 1, 8));

            RoadGraph graph = arena.publish();

            context.assertTrue(isEntrance(graph, arena.cell(14, 7)), "Regra 223: o branco não ficou na frente da porta: " + graph.nodes());
            context.assertTrue(onALine(graph, arena.cell(13, 10)), "Regra 223: a linha largou o caminho: " + graph.edges());
            context.assertFalse(onALine(graph, arena.cell(14, 5)), "Regra 223: a linha cruzou em reta: " + graph.edges());
        });
    }

    /** O poste não tem entrada (Regra 223): o grafo planejado não liga nada a ele. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "door_entrance_lamp", tickLimit = 20)
    public void aLampHasNoEntrance(TestContext context) {
        run(context, 80, arena -> {
            arena.path(2, 38, 2, 2);
            arena.path(20, 20, 3, 13);
            arena.building("village/plains/plains_lamp_1", arena.origin.add(19, 1, 14), arena.origin.add(21, 5, 16));

            WorldPathTerrain terrain = new WorldPathTerrain(arena.world, arena.colony.id());
            Set<ColonyPos> fronts = StructureFronts.read(arena.world, arena.colony, terrain, arena.paths).fronts();

            context.assertTrue(fronts.isEmpty(), "Regra 223: o poste ganhou entrada: " + fronts);
        });
    }

    /**
     * O degrau em frente à porta não é entrada nem vira caminho: o branco fica no primeiro chão depois dele (Regra 305), e o
     * construtor não recebe a coluna do degrau.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "door_entrance_step", tickLimit = 20)
    public void theStepInFrontOfTheDoorIsNotOfferedForPaving(TestContext context) {
        run(context, 120, arena -> {
            PathLinks.clearAll();
            arena.path(2, 38, 2, 2);
            arena.building("village/plains/houses/test_house", arena.origin.add(10, 1, 5), arena.origin.add(18, 5, 12));
            arena.world.setBlockState(arena.origin.add(14, 1, 8), Blocks.STONE_BRICKS.getDefaultState(), 18);
            arena.world.setBlockState(arena.origin.add(14, 1, 7), Blocks.OAK_STAIRS.getDefaultState(), 18);
            arena.door(arena.origin.add(14, 2, 8));

            // Só a aresta igual em 3 releituras é calçada (Regra 322).
            RoadGraph graph = arena.publish();

            for (int read = 1; read < com.villagecolony.core.construction.model.RoadStability.READS; read++) {
                graph = arena.publish();
            }

            ColonyPos step = arena.cell(arena.origin.add(14, 1, 7));

            context.assertFalse(isEntrance(graph, step), "Regra 305: o branco ficou no degrau: " + graph.nodes());
            context.assertTrue(graph.nodes().stream().anyMatch(node -> node.position().x() == step.x()
                            && node.position().z() == step.z() - 1),
                    "Regra 305: o branco não ficou no primeiro chão depois do degrau: " + graph.nodes());

            var plan = PathLinks.planOf(arena.colony.id());

            context.assertTrue(plan.isPresent(), "o resto do ramal devia ser calçado");
            context.assertFalse(plan.get().steps.stream().anyMatch(at -> at.x() == step.x() && at.z() == step.z()),
                    "Regra 223: o degrau foi oferecido para calçar: " + plan.get().steps);
            PathLinks.clearAll();
        });
    }

    /** A rua ao lado da plantação basta: a quina deixa de ser entrada, e fica assim nas releituras seguintes. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "door_entrance_farm_road", tickLimit = 20)
    public void aFarmBesideTheRoadHasNoCornerEntrance(TestContext context) {
        run(context, 90, arena -> {
            arena.path(2, 38, 4, 4);
            arena.building("village/plains/test_farm", arena.origin.add(18, 1, 6), arena.origin.add(24, 2, 12));

            for (int read = 0; read < RoadShape.CORNER_AFTER_READS + 2; read++) {
                arena.read();
            }

            RoadGraph graph = arena.publish();

            context.assertFalse(isEntrance(graph, arena.cell(17, 5)), "Regra 223: a quina ao lado da rua virou entrada: " + graph.nodes());
        });
    }

    /** Sem rua perto, o meio do lado continua sendo a entrada da plantação (Regra 360), e o ramal dela não a desfaz. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "door_entrance_farm_far", tickLimit = 20)
    public void aFarmFarFromTheRoadKeepsItsEntrance(TestContext context) {
        run(context, 100, arena -> {
            arena.path(2, 38, 2, 2);
            arena.building("village/plains/test_farm", arena.origin.add(18, 1, 20), arena.origin.add(24, 2, 26));

            for (int read = 0; read < RoadShape.CORNER_AFTER_READS + 3; read++) {
                arena.read();
            }

            RoadGraph graph = arena.publish();

            context.assertTrue(isEntrance(graph, arena.cell(21, 19)),
                    "Regra 360: a plantação longe da rua perdeu a entrada no meio do lado: " + graph.nodes());
        });
    }

    /** A porta dentro de um curral fechado não dá marcador: o caminho abriria a cerca. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "door_entrance_pen", tickLimit = 20)
    public void nothingInsideAClosedPenIsAnEntrance(TestContext context) {
        run(context, 110, arena -> {
            BlockPos corner = arena.origin.add(10, 1, 10);

            for (int x = 0; x <= 8; x++) {
                for (int z = 0; z <= 8; z++) {
                    if (x == 0 || x == 8 || z == 0 || z == 8) {
                        arena.world.setBlockState(corner.add(x, 0, z), Blocks.OAK_FENCE.getDefaultState(), 3);
                    }
                }
            }

            arena.world.setBlockState(corner.add(4, 0, 0), Blocks.OAK_FENCE_GATE.getDefaultState()
                    .with(net.minecraft.block.FenceGateBlock.FACING, Direction.NORTH), 3);
            arena.colony.measure(new VillageBounds(arena.origin.getX(), arena.origin.getY(), arena.origin.getZ(),
                    arena.origin.getX() + SIZE, arena.origin.getY() + 9, arena.origin.getZ() + SIZE));
            arena.building("village/plains/houses/test_house", corner.add(3, 0, 4), corner.add(5, 2, 6));
            arena.door(corner.add(4, 0, 6));

            context.assertTrue(ShepherdPens.pensOf(arena.world, arena.colony).size() == 1, "o curral da fixture não fechou");

            WorldPathTerrain terrain = new WorldPathTerrain(arena.world, arena.colony.id());
            Set<ColonyPos> fronts = StructureFronts.read(arena.world, arena.colony, terrain, arena.paths).fronts();

            context.assertFalse(fronts.contains(arena.cell(14, 15)), "Regra 223: entrada dentro do curral: " + fronts);
            context.assertTrue(fronts.contains(arena.cell(14, 9)), "Regra 178: o portão do curral continua entrada: " + fronts);
            context.assertTrue(List.copyOf(fronts).size() == 1, "só o portão: " + fronts);
        });
    }

    /** A passada da limpeza como se os dias já tivessem passado (Regra 390). */
    private static int trim(net.minecraft.server.world.ServerWorld world, com.villagecolony.core.colony.model.Colony colony) {
        int wait = PathTrim.waitDays;

        PathTrim.waitDays = 0;

        try {
            return PathTrim.pass(world, colony);
        } finally {
            PathTrim.waitDays = wait;
        }
    }
}
