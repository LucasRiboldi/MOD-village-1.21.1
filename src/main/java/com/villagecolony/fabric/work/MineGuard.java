package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineArm;
import com.villagecolony.core.construction.model.MineBunker;
import com.villagecolony.core.construction.model.MineGraph;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntConsumer;

/**
 * A guarda da mina (Regra 751, ADR-105): percorre o mapa inteiro — escada, patamar, salão, corredor, galeria e bunker, no nível
 * de agora e nos de cima — e refaz a casca de {@link MineCasing} em volta do que já está aberto. Anda com o ciclo da vila e com
 * a busca do mineiro, no máximo uma vez a cada {@value #CHECK_TICKS} tiques: a mina parada também é cuidada.
 *
 * <p>A escada vai inteira em cada conferência, até onde já foi aberta (Regra 748). Os salões e as galerias vão em pedaços de
 * {@value #CELLS} células, e a conferência seguinte continua de onde esta parou. O bloco que surgiu na passagem não é tirado
 * aqui: vira o próximo corte do mineiro ({@link MineStairKeeper}, Regras 423 e 428).
 */
final class MineGuard {

    /** De quanto em quanto tempo a mina é conferida, no mínimo. */
    static final int CHECK_TICKS = 200;

    /** Quantas rochas naturais uma conferência troca pela pedra da mina (Regra 700). */
    static final int NATURAL = 64;

    /** Quantas células de salão e de galeria cabem numa conferência. */
    static final int CELLS = 768;

    /** As células de uma fileira de galeria. */
    private static final int ROW = MineShaft.STAIR_LANES * MineShaft.HEADROOM;

    private static final Map<UUID, Long> CHECKED = new HashMap<>();
    private static final Map<UUID, Integer> CURSOR = new HashMap<>();
    private static final Map<UUID, ArrayDeque<BlockPos>> BLOCKED = new HashMap<>();

    static {
        ServerMemory.register(MineGuard.class, () -> {
            CHECKED.clear();
            CURSOR.clear();
            BLOCKED.clear();
        });
    }

    /** Um trecho do mapa: quantas fileiras tem, quantas células cada uma, e como olhar uma. */
    private record Section(int rows, int cells, IntConsumer look) {
    }

    private MineGuard() {
    }

    /** Os blocos que surgiram na passagem, vistos na última conferência; quem os corta tira da fila. */
    static ArrayDeque<BlockPos> blocked(Mine mine) {
        return BLOCKED.computeIfAbsent(mine.id(), id -> new ArrayDeque<>());
    }

    /** Confere a mina, se já passou o tempo. */
    static void check(ServerWorld world, Mine mine) {
        long now = world.getTime();
        Long last = CHECKED.get(mine.id());

        if (last == null || now - last >= CHECK_TICKS || now < last) {
            CHECKED.put(mine.id(), now);
            pass(world, mine);
        }
    }

    /** Uma conferência. Devolve quantos vãos fechou. */
    static int pass(ServerWorld world, Mine mine) {
        MineCasing casing = new MineCasing(world, mine, NATURAL);
        ArrayDeque<BlockPos> blocked = new ArrayDeque<>();

        for (MineShaft stage : mine.graph().previousStages()) {
            stair(world, mine, casing, stage, Integer.MAX_VALUE, Integer.MAX_VALUE, blocked);
        }
        MineArm main = mine.arm(0);
        stair(world, mine, casing, main.shaft(), main.opened(), main.cut(), blocked);

        window(mine, sections(world, mine, casing, blocked));

        for (MineBunker bunker : mine.graph().bunkers()) {
            casing.around(bunker);
        }

        BLOCKED.put(mine.id(), blocked);
        casing.log("guard");

        return casing.closed();
    }

    /**
     * A escada e os patamares deste nível, até onde já foram abertos. Do {@code cursor} em diante a rocha é do próximo corte, e
     * não um bloco que surgiu.
     */
    private static void stair(ServerWorld world, Mine mine, MineCasing casing, MineShaft shaft, int opened, int cursor,
            ArrayDeque<BlockPos> blocked) {
        for (int index = 0; index < opened && !shaft.beyondTheArm(index); index++) {
            if (MineStairZone.isStairIndex(shaft, index)) {
                look(world, mine, casing, shaft, index, index < cursor ? blocked : new ArrayDeque<>());
            }
        }
    }

    /** Uma célula da escada ou do salão: a aberta ganha a casca, e a rocha que surgiu na escada espera o mineiro. */
    private static void look(ServerWorld world, Mine mine, MineCasing casing, MineShaft shaft, int index,
            ArrayDeque<BlockPos> blocked) {
        BlockPos cell = MinecraftTypeAdapter.toBlockPos(shaft.positionAt(index));

        if (!MineRounds.loaded(world, cell)) {
            return;
        }
        if (MineRock.isOpenSpace(world, cell, world.getBlockState(cell))) {
            casing.around(shaft, index, cell);
        } else if (MineStairZone.isStairIndex(shaft, index) && MineRock.isDiggableRock(world, mine, cell)) {
            blocked.add(cell);
        }
    }

    /** Os salões circulares já cavados e as fileiras abertas de cada galeria do mapa. */
    private static List<Section> sections(ServerWorld world, Mine mine, MineCasing casing, ArrayDeque<BlockPos> blocked) {
        List<Section> sections = new ArrayList<>();

        for (MineShaft stage : mine.graph().previousStages()) {
            MineShaft arm = stage;

            for (int side = 0; side < Mine.ARMS && MineGraph.hasHalls(stage); side++, arm = arm.turned()) {
                hall(world, mine, casing, arm, arm.armEnd(), blocked, sections);
            }
        }
        for (MineArm arm : mine.arms()) {
            if (arm.shaft().isCircle()) {
                hall(world, mine, casing, arm.shaft(), Math.min(arm.opened(), arm.shaft().armEnd()), blocked, sections);
            }
        }
        for (MineRound round : mine.graph().rounds()) {
            for (MineRound.Gallery gallery : round.galleries()) {
                int opened = opened(world, round, gallery);

                if (opened > 0) {
                    sections.add(new Section(opened, ROW, index -> row(world, mine, casing, round, gallery, index + 1, blocked)));
                }
            }
        }

        return sections;
    }

    private static void hall(ServerWorld world, Mine mine, MineCasing casing, MineShaft arm, int to,
            ArrayDeque<BlockPos> blocked, List<Section> sections) {
        if (to > arm.shared()) {
            sections.add(new Section(to - arm.shared(), 1,
                    index -> look(world, mine, casing, arm, arm.shared() + index, blocked)));
        }
    }

    private static void row(ServerWorld world, Mine mine, MineCasing casing, MineRound round, MineRound.Gallery gallery,
            int row, ArrayDeque<BlockPos> blocked) {
        casing.around(round.feet(), gallery, row);

        for (int lane = -1; lane <= 1; lane++) {
            for (int height = 0; height < MineShaft.HEADROOM; height++) {
                BlockPos cell = MinecraftTypeAdapter.toBlockPos(gallery.cell(round.feet(), row, lane, height));

                if (MineRounds.loaded(world, cell) && !MineRock.isOpenSpace(world, cell, world.getBlockState(cell))
                        && MineRock.isDiggableRock(world, mine, cell)) {
                    blocked.add(cell);
                }
            }
        }
    }

    /** Olha até {@link #CELLS} células, a partir de onde a conferência anterior parou, sem repetir nenhuma. */
    private static void window(Mine mine, List<Section> sections) {
        int total = sections.stream().mapToInt(Section::rows).sum();

        if (total == 0) {
            return;
        }

        int start = CURSOR.getOrDefault(mine.id(), 0) % total;
        int looked = 0;

        for (int left = CELLS; left > 0 && looked < total; looked++) {
            int index = (start + looked) % total;

            for (Section section : sections) {
                if (index < section.rows()) {
                    section.look().accept(index);
                    left -= section.cells();
                    break;
                }
                index -= section.rows();
            }
        }

        CURSOR.put(mine.id(), (start + looked) % total);
    }

    /**
     * Quantas fileiras seguidas desta galeria já estão abertas. A primeira conta se for túnel: o meio livre nos pés e na
     * cabeça, com parede dos dois lados e teto; a caverna e o céu na boca de uma galeria por cavar não viram conserto. Depois
     * dela, basta o meio livre: a fileira que perdeu piso, parede ou teto é fechada de novo (Regra 659).
     */
    static int opened(ServerWorld world, MineRound round, MineRound.Gallery gallery) {
        int row = 0;

        while (row < gallery.length() && isOpen(world, gallery.cell(round.feet(), row + 1, 0, 0))
                && isOpen(world, gallery.cell(round.feet(), row + 1, 0, 1))
                && (row > 0 || isTunnel(world, round, gallery))) {
            row++;
        }

        return row;
    }

    /** Se a primeira fileira tem parede nos lados e no teto. */
    private static boolean isTunnel(ServerWorld world, MineRound round, MineRound.Gallery gallery) {
        return isClosed(world, gallery.cell(round.feet(), 1, -2, 0)) && isClosed(world, gallery.cell(round.feet(), 1, 2, 0))
                && isClosed(world, gallery.cell(round.feet(), 1, 0, MineShaft.HEADROOM));
    }

    private static boolean isOpen(ServerWorld world, ColonyPos cell) {
        BlockPos at = MinecraftTypeAdapter.toBlockPos(cell);
        return MineRounds.loaded(world, at) && MineRock.isOpenSpace(world, at, world.getBlockState(at));
    }

    private static boolean isClosed(ServerWorld world, ColonyPos cell) {
        BlockPos at = MinecraftTypeAdapter.toBlockPos(cell);
        return MineRounds.loaded(world, at) && !MineRock.isOpenSpace(world, at, world.getBlockState(at));
    }
}
