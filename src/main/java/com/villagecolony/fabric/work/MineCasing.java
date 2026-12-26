package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.ColonyEdits;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineBunker;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.EditLedger;
import com.villagecolony.fabric.integration.MineFlooding;
import com.villagecolony.fabric.world.MineFill;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.FallingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * A casca em volta de uma célula aberta da mina, com a mesma regra em todo lugar do mapa (Regra 751, ADR-105): escada,
 * patamar, salão, corredor, galeria e bunker. Quem cava a pede antes do passo ({@link MineCuts}, {@link MineRounds}), e a
 * {@link MineGuard} a repete no mapa inteiro.
 *
 * <ul>
 *   <li><b>Piso.</b> O vão embaixo é sempre fechado. Na escada e na galeria vale até na superfície, com o enchimento do lugar.
 *   <li><b>Teto.</b> O vão em cima fecha, menos na descida reta da boca, que pode ser a céu aberto. O bloco que cai firma.
 *   <li><b>Lados.</b> O vão fecha. No salão, só o que dá numa caverna ({@link MineHallWalls}): o que foi alargado de propósito
 *       fica aberto (Regra 193).
 *   <li><b>Rocha natural.</b> Vira a pedra da mina nos lados e no teto, até o limite da passagem (Regra 700). O minério fica
 *       para o mineiro.
 * </ul>
 *
 * <p>Perto de um aldeão perdido que ainda volta a pé, a parede e o teto esperam (Regra 565); o piso não. O material e o que
 * não se toca são da {@link MineShell}. Vale por uma passagem: os perdidos são procurados uma vez só.
 */
final class MineCasing {

    /** De que parte do mapa é a célula. A descida reta é a que sai da boca. */
    enum Piece {
        OPEN_STAIR, STAIR, HALL, GALLERY
    }

    /** A que distância de quem se perdeu a parede e o teto esperam. */
    private static final int NEAR = 16;

    private final ServerWorld world;
    private final Mine mine;
    private final MineHallWalls hallWalls;
    private final Set<ColonyPos> passages;
    private @Nullable List<? extends VillagerEntity> lost;
    private @Nullable BlockPos first;
    private int natural;
    private int closed;
    private int cased;

    /** Uma passagem que troca até {@code natural} blocos de rocha natural pela pedra da mina. */
    MineCasing(ServerWorld world, Mine mine, int natural) {
        this.world = world;
        this.mine = mine;
        this.natural = natural;
        this.hallWalls = new MineHallWalls(world, mine);
        this.passages = MineFlooding.passagesOf(mine);
    }

    /** A parte do mapa de uma célula da ordem de cavar. */
    static Piece pieceOf(MineShaft shaft, int index) {
        if (!MineStairZone.isStairIndex(shaft, index)) {
            return Piece.HALL;
        }
        return shaft.isCircle() && index >= shaft.run() * MineShaft.STAIR_STEP_BLOCKS ? Piece.STAIR : Piece.OPEN_STAIR;
    }

    /** Fecha a casca em volta desta célula já aberta da escada ou do salão. */
    void around(MineShaft shaft, int index, BlockPos cell) {
        if (!world.getFluidState(cell).isEmpty()) {
            return; // A água na passagem sai antes (Regra 490).
        }

        Piece piece = pieceOf(shaft, index);
        List<BlockPos> gaps = around(cell, piece, Set.of());

        if (piece == Piece.HALL && shaft.isCircle()) {
            hallWalls.collect(cell, shaft.hallFloor(), gaps);
        }

        fill(cell, piece, gaps);
    }

    /**
     * Fecha a casca em volta desta fileira de galeria, aberta ou por abrir. A fileira que não se abre de jeito nenhum fica como
     * está: líquido na passagem, bloco que não se cava ou degrau da escada.
     *
     * @return se pôs algum bloco
     */
    boolean around(ColonyPos feet, MineRound.Gallery gallery, int row) {
        Set<BlockPos> cells = new LinkedHashSet<>();

        for (int lane = -1; lane <= 1; lane++) {
            for (int height = 0; height < MineShaft.HEADROOM; height++) {
                ColonyPos planned = gallery.cell(feet, row, lane, height);
                BlockPos cell = MinecraftTypeAdapter.toBlockPos(planned);

                if (mine.graph().stairFloors().contains(planned) || !MineRounds.loaded(world, cell)
                        || !(MineRounds.open(world, cell) || MineRock.isDiggableRock(world, cell))) {
                    return false;
                }
                cells.add(cell);
            }
        }

        int before = closed;
        cells.forEach(cell -> fill(cell, Piece.GALLERY, around(cell, Piece.GALLERY, cells)));
        return closed > before;
    }

    /** Fecha os vãos da casca do bunker, com os cantos: a sala já está mobiliada, e a rocha dela não muda. */
    void around(MineBunker bunker) {
        for (ColonyPos wall : bunker.shell()) {
            BlockPos at = MinecraftTypeAdapter.toBlockPos(wall);

            if (MineRounds.loaded(world, at) && isGap(world.getBlockState(at))) {
                put(at, MineShell.stoneAt(at));
                EditLedger.mod(world, at, world.getBlockState(at), "bunker"); // Regra 345
                closed++;
            }
        }
    }

    /** Os vãos das faces que esta parte fecha, fora de {@code own}; a rocha natural é trocada na hora. */
    private List<BlockPos> around(BlockPos cell, Piece piece, Set<BlockPos> own) {
        List<BlockPos> gaps = new ArrayList<>();

        for (Direction face : Direction.values()) {
            BlockPos at = cell.offset(face);

            if (own.contains(at) || passages.contains(MinecraftTypeAdapter.toColonyPos(at)) || !MineRounds.loaded(world, at)) {
                continue;
            }

            BlockState state = world.getBlockState(at);

            if (!isGap(state)) {
                clad(at, state, face, piece);
            } else if (face == Direction.DOWN || (face == Direction.UP ? piece != Piece.OPEN_STAIR : piece != Piece.HALL)) {
                gaps.add(at);
            }
        }

        return gaps;
    }

    private void fill(BlockPos cell, Piece piece, List<BlockPos> gaps) {
        gaps.removeIf(MineFlooding::isPassage);

        if (gaps.isEmpty()) {
            return;
        }

        MineAnnexes.touch(world, mine, gaps); // a estrutura encostada entra no mapa, e a casca não a tapa (Regra 558)

        for (BlockPos at : gaps) {
            boolean floor = at.equals(cell.down());
            Optional<Block> wall = MineShell.wallFor(world, at, world.getBlockState(at));

            if (wall.isEmpty() && floor && piece != Piece.HALL && !MineFlooding.isPassage(at)) {
                wall = Optional.of(MineFill.fillAt(world, at).getBlock());
            }

            if (wall.isPresent() && (floor || !isNear(lost(), at))
                    && world.canPlace(wall.get().getDefaultState(), at, ShapeContext.absent())) {
                put(at, wall.get());
                closed++;
            }
        }
    }

    /** A rocha natural vira a pedra da mina; o bloco solto do teto firma sempre, para não cair na passagem. */
    private void clad(BlockPos at, BlockState state, Direction face, Piece piece) {
        boolean loose = face == Direction.UP && piece != Piece.OPEN_STAIR && state.getBlock() instanceof FallingBlock;

        if (!loose && (face == Direction.DOWN || natural <= 0 || state.isOf(MineShell.stoneAt(at))
                || state.isIn(ConventionalBlockTags.ORES) || !state.isOpaqueFullCube(world, at))) {
            return;
        }

        MineShell.wallFor(world, at, state).ifPresent(wall -> {
            put(at, wall);
            natural--;
            cased++;
        });
    }

    private void put(BlockPos at, Block wall) {
        ColonyEdits.remember(MinecraftTypeAdapter.toColonyPos(at));
        world.setBlockState(at, wall.getDefaultState());
        first = first == null ? at : first;
    }

    private static boolean isGap(BlockState state) {
        return state.isAir() || !state.getFluidState().isEmpty();
    }

    /** Quantos vãos a passagem fechou. */
    int closed() {
        return closed;
    }

    /** Uma linha por passagem que mudou alguma coisa; {@code by} diz quem pediu. */
    void log(String by) {
        if (first != null) {
            VillageColonyMod.LOGGER.info("VC_MINE_CASING mine={} by={} closed={} cased={} first={} rule=751",
                    mine.id().toString().substring(0, 8), by, closed, cased, first.toShortString());
        }
    }

    private List<? extends VillagerEntity> lost() {
        if (lost == null) {
            lost = lostOf(world, mine);
        }

        return lost;
    }

    /**
     * Os aldeões fora da mina, na fenda ou na caverna que ela cruzou, que ainda voltam a pé (Regra 565). Quem caiu onde não
     * há volta não segura o vão aberto, por onde os outros cairiam: ele sai cavando (Regra 680).
     */
    static List<? extends VillagerEntity> lostOf(ServerWorld world, Mine mine) {
        return world.getEntitiesByType(EntityType.VILLAGER, villager -> MineWalk.isLost(world, mine, villager.getBlockPos())
                && MineWalk.wayBack(world, mine, villager.getBlockPos()).isPresent());
    }

    private static boolean isNear(List<? extends VillagerEntity> lost, BlockPos at) {
        return lost.stream().anyMatch(villager -> villager.getBlockPos().isWithinDistance(at, NEAR));
    }
}
