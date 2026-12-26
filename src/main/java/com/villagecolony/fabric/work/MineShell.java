package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.ColonyEdits;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.BlockProtection;
import com.villagecolony.fabric.integration.MineFlooding;
import com.villagecolony.fabric.world.MineFill;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FallingBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * A casca da mina (Regra 427, ADR-076 parte 2): antes de uma célula da passagem abrir, cada vizinho de face que não é
 * passagem vira parede firme — água, lava e caverna ficam do lado de fora, e a mina parece mina.
 *
 * <p>A parede é de pedras mescladas, sorteadas fixo pela posição: acima de y=0 pedra, pedregulho e andesito; abaixo,
 * ardósia, pedregulho de ardósia e tufo. O bloco que cai vira o parecido firme ({@link MineFill#compacted}). O minério
 * que a parede troca sai como o mineiro o tiraria e vai para ele.
 *
 * <p>Não se toca: a superfície e o que está acima dela (a boca), o que a colônia, a vila ou o jogador puseram
 * ({@link BlockProtection#mayBreak}), bloco com conteúdo (baú, gerador), leito de rocha, a casca da vila, o lugar
 * onde há alguém de pé e o bloco que não é cheio nem vão (tocha, escada de mão, trilho). Só as seis faces: líquido
 * só entra por face. A célula que já era vão não é cortada: quem a cerca é a {@link MineStairCrossing} (Regra 748).
 *
 * <p>A escada que abriu sem casca a recebe na conferência ({@link MineStairKeeper}, Regra 700): a rampa que cruza um vão,
 * o trecho de um save antigo e o que um aldeão abriu para sair dali.
 */
final class MineShell {

    /** A mistura acima de y=0. */
    static final List<Block> UPPER = List.of(Blocks.STONE, Blocks.COBBLESTONE, Blocks.ANDESITE);

    /** A mistura abaixo de y=0. */
    static final List<Block> DEEP = List.of(Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE, Blocks.TUFF);

    private MineShell() {
    }

    /** A pedra da parede nesta posição: a mesma sempre que se perguntar. */
    static Block stoneAt(BlockPos at) {
        List<Block> mix = at.getY() >= 0 ? UPPER : DEEP;
        long hash = MathHelper.hashCode(at.getX(), at.getY(), at.getZ());

        return mix.get((int) Math.floorMod(hash >>> 16, (long) mix.size()));
    }

    /**
     * Põe a casca em volta desta célula, se ela for passagem de alguma mina.
     *
     * @return o que saiu dos minérios trocados, para o mineiro recolher
     */
    static List<ItemStack> wrap(ServerWorld world, BlockPos cell) {
        if (!MineFlooding.isPassage(cell)) {
            return List.of();
        }

        List<ItemStack> ores = new ArrayList<>();
        int walls = 0;
        int dried = 0;

        for (Direction face : Direction.values()) {
            BlockPos at = cell.offset(face);
            BlockState state = world.getBlockState(at);
            Optional<Block> wall = wallFor(world, at, state);

            if (wall.isEmpty()) {
                continue;
            }

            if (state.isIn(ConventionalBlockTags.ORES)) {
                ores.addAll(Block.getDroppedStacks(state, world, at, null, null, ItemStack.EMPTY));
            }

            if (!state.getFluidState().isEmpty()) {
                dried++;
            }

            ColonyEdits.remember(MinecraftTypeAdapter.toColonyPos(at));
            world.setBlockState(at, wall.get().getDefaultState());
            walls++;
        }

        if (walls > 0) {
            VillageColonyMod.LOGGER.debug("VC_MINE_SHELL at={} walls={} fluid={} ores={} rule=427",
                    cell.toShortString(), walls, dried, ores.size());
        }

        return ores;
    }

    /** O que a conferência fez num trecho: os vãos fechados e as pedras naturais trocadas pela casca. */
    record Repair(int closed, int cased) {
    }

    /**
     * Completa a casca de um trecho de escada já aberto: fecha o vão dos lados (Regras 423 e 427) e troca a rocha natural
     * das paredes e do teto pela pedra da mina, até {@code most} blocos (Regra 700). O minério fica para o mineiro, e o vão
     * do teto é da {@link MineCeilings}.
     */
    static Repair finishStairWalls(ServerWorld world, BlockPos cell, Set<ColonyPos> minePassages, int most) {
        int closed = 0;
        int cased = 0;
        for (Direction face : Direction.values()) {
            BlockPos at = cell.offset(face);
            if (face == Direction.DOWN || !MineRounds.loaded(world, at)
                    || minePassages.contains(MinecraftTypeAdapter.toColonyPos(at))) {
                continue;
            }
            BlockState state = world.getBlockState(at);
            boolean open = state.isAir() || state.getBlock() instanceof net.minecraft.block.FluidBlock;
            if (open ? face == Direction.UP : cased >= most || state.isIn(ConventionalBlockTags.ORES)
                    || !state.isOpaqueFullCube(world, at)) {
                continue;
            }
            Optional<Block> wall = wallFor(world, at, state);
            if (wall.isPresent()) {
                ColonyEdits.remember(MinecraftTypeAdapter.toColonyPos(at));
                world.setBlockState(at, wall.get().getDefaultState());
                closed += open ? 1 : 0;
                cased += open ? 0 : 1;
            }
        }
        return new Repair(closed, cased);
    }

    /** Se a posição é a superfície ou está acima dela: a boca e o chão de cima não viram parede. */
    static boolean atTheSurface(ServerWorld world, BlockPos at) {
        return at.getY() >= world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()) - 1;
    }

    /** O bloco que a parede põe neste vizinho, ou vazio quando ele fica como está. */
    static Optional<Block> wallFor(ServerWorld world, BlockPos at, BlockState state) {
        return MineFlooding.isPassage(at) ? Optional.empty() : wallOutsidePassage(world, at, state);
    }

    /** A passagem já foi conferida contra a planta da mina (Regras 427 e 434). */
    static Optional<Block> wallOutsidePassage(ServerWorld world, BlockPos at, BlockState state) {
        if (!world.isInBuildLimit(at) || state.getHardness(world, at) < 0
                || world.getBlockEntity(at) != null || atTheSurface(world, at)
                || !BlockProtection.mayBreak(world, at, state) || MineReturn.isVillageShell(world, at)) {
            return Optional.empty();
        }

        if (state.getBlock() instanceof FallingBlock) {
            return MineFill.compacted(state);
        }

        boolean open = state.isAir() || state.isReplaceable() || !state.getFluidState().isEmpty();

        // O achado de uma estrutura não vira parede: o mineiro o recolhe (Regra 558).
        if (!open && MineFinds.isFind(world, at, state)) {
            return Optional.empty();
        }

        // Tocha, escada de mão e trilho não são caverna nem pedra: ficam.
        if (!open && !state.isOpaqueFullCube(world, at)) {
            return Optional.empty();
        }

        if (open && !world.getOtherEntities(null, new Box(at)).isEmpty()) {
            return Optional.empty();
        }

        Block stone = stoneAt(at);

        return state.isOf(stone) ? Optional.empty() : Optional.of(stone);
    }
}
