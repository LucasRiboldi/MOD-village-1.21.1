package com.villagecolony.fabric.work;

import com.villagecolony.fabric.world.OwnStairs;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.enums.SlabType;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A entrada de cada porta térrea da construção — Regras 207, 223 e 305 (autor, 2026-11-17): o nó é o primeiro chão à frente
 * da porta fora dos blocos da estrutura (degrau, laje e assoalho não contam), com passagem livre acima, mesmo dentro da
 * caixa, e a saída da caixa é só o caminho até ele. Porta que não dá para fora, a de dentro da casa,
 * não conta; porta dupla conta uma vez. A caixa da peça pode incluir o quintal: porta cuja saída para em barreira dentro dela
 * só conta se nenhuma outra da casa sair, e então a entrada é o chão logo na frente dela, no quintal ou tapado pelo chão
 * natural, que o Zelador acerta (Regra 360). O quintal murado com vão tem a entrada no vão mais perto da porta, e o caminho
 * do vão até a porta é calçado (Regra 460). Assoalho não é quintal — Regra 209. Os dois lados da porta andam, e ganha o
 * que sai da caixa com menos passos: a porta da vila gerada pode olhar para fora (Regra 366). A casa que traz a própria
 * escada entra pelo pé dela, e a porta não conta (Regra 731).
 */
final class DoorFronts {

    private static final int MAX_WALK = 16;

    /** Até quantos blocos abaixo da porta procurar o chão. */
    private static final int MAX_DROP = 4;

    /** Quantas alturas da caixa, a partir do chão, contam como térreo. */
    private static final int GROUND_FLOOR = 3;

    /** Até onde, em volta da saída, a rua conta para desempatar os dois lados da porta. */
    private static final int ROAD_NEAR = 3;

    /** Quantos blocos livres acima do chão fazem uma passagem. */
    private static final int HEADROOM = 2;

    /** Quantas colunas do quintal se visita procurando o vão do muro (Regra 460). */
    private static final int YARD_REACH = 96;

    /**
     * A entrada de uma porta.
     *
     * @param front o bloco em frente à porta (Regra 360)
     * @param outside o primeiro chão fora da caixa, em linha reta da porta
     * @param way as colunas entre {@code front} e {@code outside}, as duas inclusive; vazio quando já está fora
     * @param level a altura em que o chão da frente dá passagem: a de hoje, ou a do piso da porta quando ele está abaixo dela
     *              (Regra 743), ou mais de 1 abaixo do piso da varanda (Regra 652)
     */
    record Entrance(BlockPos front, BlockPos outside, List<BlockPos> way, int level) {

        /** Se do chão da frente não se sobe à porta. */
        boolean sunk() {
            return level > front.getY();
        }
    }

    /**
     * A altura da frente {@code front} depois do piso {@code before}: 1 abaixo quando ele é degrau. Colada à porta
     * ({@code atTheDoor}) ela é rente ao piso (Regra 743): quem pula o degrau ali bate a cabeça na verga.
     */
    private static int levelAfter(ServerWorld world, BlockPos before, BlockPos front, boolean atTheDoor) {
        return front.getY() >= before.getY() - (atTheDoor ? 0 : 1) ? front.getY()
                : isStep(world.getBlockState(before)) ? before.getY() - 1 : before.getY();
    }

    /** A saída em linha reta: o chão fora da caixa, se ela chegou lá, e o primeiro chão de quintal do caminho. */
    private record Walk(Optional<BlockPos> out, List<BlockPos> way, Optional<BlockPos> yard) {
    }

    private DoorFronts() {
    }

    /** O marcador de cada porta. */
    static List<BlockPos> of(ServerWorld world, BlockPos min, BlockPos max) {
        return entrances(world, min, max).stream().map(Entrance::front).toList();
    }

    /** O chão fora da caixa em linha reta de cada porta: a altura de quem chega à casa (Regra 178). */
    static List<BlockPos> outside(ServerWorld world, BlockPos min, BlockPos max) {
        return entrances(world, min, max).stream().map(Entrance::outside).toList();
    }

    /** Uma porta térrea e o lado de fora dela: o oposto de para onde olhava quem a pôs. */
    record GroundDoor(BlockPos at, Direction out) {
    }

    /** As portas térreas da caixa: cada metade de baixo conta, também na porta dupla (Regra 356). */
    static List<GroundDoor> groundDoors(ServerWorld world, BlockPos min, BlockPos max) {
        List<GroundDoor> doors = new ArrayList<>();

        for (BlockPos at : BlockPos.iterate(min, new BlockPos(max.getX(), Math.min(max.getY(), min.getY() + GROUND_FLOOR), max.getZ()))) {
            if (world.isChunkLoaded(at)) {
                BlockState state = world.getBlockState(at);

                if (state.isIn(BlockTags.DOORS) && state.get(DoorBlock.HALF) == DoubleBlockHalf.LOWER
                        && GroundFloorDoors.isGroundFloor(world, at, state.get(DoorBlock.FACING).getOpposite())) {
                    doors.add(new GroundDoor(at.toImmutable(), state.get(DoorBlock.FACING).getOpposite()));
                }
            }
        }

        return doors;
    }

    /**
     * Quantas portas térreas da caixa têm a frente tapada (Regra 528): um bloco com corpo nos pés ou na cabeça de quem
     * sai, na primeira coluna de fora. Degrau nos pés não tapa (Regra 366).
     */
    static int blocked(ServerWorld world, BlockPos min, BlockPos max) {
        int count = 0;

        for (GroundDoor door : groundDoors(world, min, max)) {
            BlockPos feet = door.at().offset(door.out());
            BlockState below = world.getBlockState(feet);
            boolean feetBlocked = !below.getCollisionShape(world, feet).isEmpty() && !isStep(below);

            count += feetBlocked || !world.getBlockState(feet.up()).getCollisionShape(world, feet.up()).isEmpty() ? 1 : 0;
        }

        return count;
    }

    /** As entradas desta caixa: o pé da escada da casa que traz a própria (Regra 731), ou a frente de cada porta térrea. */
    static List<Entrance> entrances(ServerWorld world, BlockPos min, BlockPos max) {
        Optional<BlockPos> foot = OwnStairs.footAt(world, min, max);

        return foot.isPresent() ? atTheFoot(world, foot.get()) : byTheDoors(world, min, max);
    }

    private static List<Entrance> atTheFoot(ServerWorld world, BlockPos foot) {
        if (!world.isChunkLoaded(foot)) {
            return List.of();
        }

        BlockPos front = floorAt(world, foot.up(HEADROOM)).orElse(foot);

        return List.of(new Entrance(front, front, List.of(), foot.getY()));
    }

    private static List<Entrance> byTheDoors(ServerWorld world, BlockPos min, BlockPos max) {
        List<Entrance> fronts = new ArrayList<>();
        List<Entrance> blocked = new ArrayList<>();
        List<BlockPos> ground = new ArrayList<>();

        for (BlockPos at : BlockPos.iterate(min, new BlockPos(max.getX(), Math.min(max.getY(), min.getY() + GROUND_FLOOR), max.getZ()))) {
            if (world.isChunkLoaded(at)) {
                BlockState state = world.getBlockState(at);

                if (state.isIn(BlockTags.DOORS) && state.get(DoorBlock.HALF) == DoubleBlockHalf.LOWER
                        // O grafo nunca busca porta do andar de cima (Regra 335).
                        && (GroundFloorDoors.isGroundFloor(world, at, state.get(DoorBlock.FACING).getOpposite())
                        || GroundFloorDoors.isGroundFloor(world, at, state.get(DoorBlock.FACING)))) {
                    ground.add(at.toImmutable());
                }
            }
        }

        // Só as portas da altura mais baixa: a de meio-andar não é entrada (Regra 335, emenda de 26-11).
        int lowest = ground.stream().mapToInt(BlockPos::getY).min().orElse(Integer.MAX_VALUE);

        for (BlockPos at : ground) {
            if (at.getY() != lowest) {
                continue;
            }

            BlockState state = world.getBlockState(at);

            // O facing da porta aponta para dentro: é para onde olhava quem a pôs, do lado de fora.
            Direction inward = state.get(DoorBlock.FACING);
            Walk out = walkOut(world, at, inward.getOpposite(), min, max);
            // A porta da vila gerada pode olhar para fora: os dois lados andam, e ganha o que sai (Regra 366).
            Walk in = walkOut(world, at, inward, min, max);
            Walk chosen = better(world, out, in);

            if (chosen.out().isPresent()) {
                int first = firstGround(world, chosen.way());
                List<BlockPos> way = chosen.way().subList(first, chosen.way().size());

                addOnce(fronts, new Entrance(way.getFirst(), chosen.out().get(), List.copyOf(way),
                        levelAfter(world, first == 0 ? at.down() : chosen.way().get(first - 1), way.getFirst(), first == 0)));
            } else if (out.yard().isPresent() || isBuried(world, at, inward.getOpposite())) {
                // Sem saída reta: a entrada fica na frente da porta (Regra 360), ou no vão do quintal murado (Regra 460).
                BlockPos front = frontOf(world, at, inward.getOpposite());
                Optional<List<BlockPos>> gap = out.yard().isPresent()
                        ? throughYard(world, front, at, min, max) : Optional.empty();

                // A porta que olha para fora tem o quintal do outro lado; o lado de dentro não sai (Regra 653).
                if (gap.isEmpty() && in.yard().isPresent()) {
                    gap = throughYard(world, frontOf(world, at, inward), at, min, max);
                }

                addOnce(blocked, gap.map(way -> new Entrance(way.getLast(), way.getLast(), way, way.getLast().getY()))
                        .orElseGet(() -> new Entrance(front, front, List.of(), levelAfter(world, at.down(), front, true))));
            }
        }

        return fronts.isEmpty() ? blocked : fronts;
    }

    /** O chão logo na frente da porta: o de baixo dela, quando o chão natural tapa a passagem (Regra 360). */
    private static BlockPos frontOf(ServerWorld world, BlockPos door, Direction out) {
        BlockPos column = door.offset(out);
        Optional<BlockPos> floor = floorAt(world, column.up());

        return floor.filter(at -> at.getY() < door.getY()).orElse(column.down());
    }

    /** Se o chão natural tapa a frente da porta, na altura dela. */
    private static boolean isBuried(ServerWorld world, BlockPos door, Direction out) {
        BlockPos front = door.offset(out);

        return world.isChunkLoaded(front)
                && com.villagecolony.fabric.integration.SiteSurroundings.isNaturalGround(world.getBlockState(front));
    }

    /**
     * O caminho da frente da porta até o vão do muro mais perto, pelo chão do quintal: degrau de até 1, passagem livre
     * acima, sem pisar em cerca ou muro (Regra 460). A última coluna é a primeira fora da caixa.
     */
    private static Optional<List<BlockPos>> throughYard(ServerWorld world, BlockPos front, BlockPos door, BlockPos min,
                                                        BlockPos max) {
        Map<Long, BlockPos> parent = new HashMap<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        parent.put(columnKey(front), front);
        open.add(front);
        int visited = 0;

        while (!open.isEmpty() && visited++ < YARD_REACH) {
            BlockPos at = open.poll();

            for (Direction side : Direction.Type.HORIZONTAL) {
                BlockPos column = at.offset(side);

                if (parent.containsKey(columnKey(column)) || (column.getX() == door.getX() && column.getZ() == door.getZ())
                        || !world.isChunkLoaded(column)) {
                    continue;
                }

                Optional<BlockPos> floor = floorAt(world, column.up(2));

                if (floor.isEmpty() || Math.abs(floor.get().getY() - at.getY()) > 1 || !hasRoom(world, floor.get())
                        || isBarrier(world.getBlockState(floor.get()))) {
                    continue;
                }

                parent.put(columnKey(column), at);

                if (isOutside(column, min, max)) {
                    List<BlockPos> way = new ArrayList<>();
                    for (BlockPos step = floor.get(); ; step = parent.get(columnKey(step))) {
                        way.addFirst(step);
                        if (step.equals(front)) {
                            return Optional.of(List.copyOf(way));
                        }
                    }
                }

                open.add(floor.get());
            }
        }

        return Optional.empty();
    }

    private static long columnKey(BlockPos at) {
        return BlockPos.asLong(at.getX(), 0, at.getZ());
    }

    /** Cerca, muro e portão: por cima deles não se anda (Regra 460). */
    private static boolean isBarrier(BlockState state) {
        return state.isIn(BlockTags.FENCES) || state.isIn(BlockTags.WALLS) || state.isIn(BlockTags.FENCE_GATES);
    }

    private static void addOnce(List<Entrance> list, Entrance entrance) {
        if (list.stream().noneMatch(other -> other.front().getManhattanDistance(entrance.front()) <= 1)) {
            list.add(entrance);
        }
    }

    private static boolean isOutside(BlockPos column, BlockPos min, BlockPos max) {
        return column.getX() < min.getX() || column.getX() > max.getX()
                || column.getZ() < min.getZ() || column.getZ() > max.getZ();
    }

    private static Walk walkOut(ServerWorld world, BlockPos door, Direction out, BlockPos min, BlockPos max) {
        Optional<BlockPos> yard = Optional.empty();
        List<BlockPos> way = new ArrayList<>();
        int last = door.getY() - 1;

        for (int step = 1; step <= MAX_WALK; step++) {
            BlockPos column = door.offset(out, step);

            if (!world.isChunkLoaded(column)) {
                return new Walk(Optional.empty(), way, yard);
            }

            Optional<BlockPos> floor = floorAt(world, column.up());

            // Mais de um bloco acima do chão de antes não se sobe a pé (Regra 366).
            if (floor.isEmpty() || floor.get().getY() > last + 1
                    || (floor.get().getY() >= door.getY() && !isStep(world.getBlockState(floor.get())))) {
                return new Walk(Optional.empty(), way, yard);
            }

            way.add(floor.get());
            last = floor.get().getY();

            BlockState ground = world.getBlockState(floor.get());

            if (isOutside(column, min, max) && !isStep(ground)) {
                return new Walk(floor, way, yard);
            }

            if (yard.isEmpty() && !isStep(ground) && !ground.isIn(BlockTags.PLANKS)) {
                yard = floor;
            }
        }

        return new Walk(Optional.empty(), way, yard);
    }

    /**
     * O nó de entrada: o primeiro chão do trajeto fora dos blocos da estrutura — terra, pedra do mundo ou caminho — com
     * passagem livre acima (Regra 305). Sem nenhum, o último, que é o chão fora da caixa.
     */
    private static int firstGround(ServerWorld world, List<BlockPos> way) {
        for (int i = 0; i < way.size(); i++) {
            BlockState state = world.getBlockState(way.get(i));

            if ((com.villagecolony.fabric.integration.SiteSurroundings.isNaturalGround(state)
                    || com.villagecolony.fabric.integration.VillageRoad.isPathBlock(state)) && hasRoom(world, way.get(i))) {
                return i;
            }
        }

        return way.size() - 1;
    }

    static boolean hasRoom(ServerWorld world, BlockPos floor) {
        for (int up = 1; up <= HEADROOM; up++) {
            BlockPos above = floor.up(up);

            if (!world.getBlockState(above).getCollisionShape(world, above).isEmpty()) {
                return false;
            }
        }

        return true;
    }

    /** Se o bloco é coisa posta no chão, e não o chão: monte de abóbora, melão ou feno, alçapão, fogueira e vaso (Regra 795). */
    private static boolean isThing(BlockState state) {
        return state.isIn(BlockTags.WOOL_CARPETS) || SmallPieceGround.isPile(state) || state.isIn(BlockTags.TRAPDOORS)
                || state.isIn(BlockTags.CAMPFIRES) || state.isIn(BlockTags.FLOWER_POTS);
    }

    /** O primeiro bloco com corpo, de cima para baixo; tapete e coisa posta no chão não contam (Regra 795). */
    private static Optional<BlockPos> floorAt(ServerWorld world, BlockPos from) {
        for (int down = 0; down <= MAX_DROP + 1; down++) {
            BlockPos at = from.down(down);
            BlockState state = world.getBlockState(at);

            if (!state.getCollisionShape(world, at).isEmpty() && !isThing(state)) {
                return Optional.of(at.toImmutable());
            }
        }

        return Optional.empty();
    }

    /**
     * Os dois lados da porta: vale o que sai da caixa; saindo os dois, o de menos passos e, empatado, o que tem mais rua
     * perto da saída (Regra 366).
     */
    private static Walk better(ServerWorld world, Walk first, Walk second) {
        if (first.out().isEmpty()) {
            return second;
        }

        if (second.out().isEmpty()) {
            return first;
        }

        if (first.way().size() != second.way().size()) {
            return first.way().size() < second.way().size() ? first : second;
        }

        return roadNear(world, second.out().get()) > roadNear(world, first.out().get()) ? second : first;
    }

    /** Quantos blocos de caminho há a até {@value #ROAD_NEAR} da saída, um acima ou abaixo dela. */
    private static int roadNear(ServerWorld world, BlockPos floor) {
        int road = 0;

        for (BlockPos at : BlockPos.iterate(floor.add(-ROAD_NEAR, -1, -ROAD_NEAR), floor.add(ROAD_NEAR, 1, ROAD_NEAR))) {
            road += com.villagecolony.fabric.integration.VillageRoad.isPathBlock(world.getBlockState(at)) ? 1 : 0;
        }

        return road;
    }

    /** Degrau é escada e meia laje; a laje dupla é bloco inteiro, parede (Regra 366). */
    private static boolean isStep(BlockState state) {
        return state.isIn(BlockTags.STAIRS) || (state.isIn(BlockTags.SLABS) && state.contains(SlabBlock.TYPE)
                && state.get(SlabBlock.TYPE) != SlabType.DOUBLE);
    }
}
