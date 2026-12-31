package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineArm;
import com.villagecolony.core.construction.model.MineCircle;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.content.ModContent;
import net.minecraft.block.BlockState;
import net.minecraft.block.WallTorchBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * O mineiro põe tochas da colônia sem custo dentro da mina (Regra 353, exceção à Regra 212).
 * Na escada e no salão o espaçamento é de seis blocos. Cada patamar mantém a tocha na parede
 * de fora (Regra 254). A escada recebe a tocha na parede, acima dos pés, para deixar o degrau livre.
 *
 * <p>O mineiro não cava a própria luz: uma posição com luz é espaço aberto ({@link #isLight}), e é por ela
 * que {@code MineRock} pula a tocha em vez de tratá-la como pedra.
 */
public final class MineLighting {

    private MineLighting() {
    }

    /**
     * Se este bloco é luz solta na passagem, e não rocha: acende e não fecha a passagem. Tocha, lanterna,
     * vela e o bloco de luz entram; magma e pedra luminosa continuam pedra a cavar (ADR-009). Vale para a
     * luz do jogador também (Regra 3).
     */
    public static boolean isLight(ServerWorld world, BlockPos at, BlockState state) {
        return state.getLuminance() > 0 && !state.isSolidBlock(world, at);
    }

    /**
     * Uma tocha da colônia na primeira posição aberta com apoio neste ramal (Regra 353).
     * Idempotente: o lugar com tocha não está mais vazio. Chamada a cada passagem em que a mina existe.
     *
     * @return onde a tocha foi posta, ou vazio quando não havia o que fazer
     */
    public static Optional<BlockPos> light(ServerWorld world, Mine mine, MineArm arm) {
        for (MineShaft.WallLight light : wallLights(arm.shaft())) {
            BlockPos at = MinecraftTypeAdapter.toBlockPos(light.at());

            if (placeWallTorch(world, at, MinecraftTypeAdapter.toDirection(light.wall()))) {
                VillageColonyMod.LOGGER.info("Mine {} lit the mine wall at {}", mine.colonyId(), at.toShortString());

                return Optional.of(at);
            }
        }

        for (ColonyPos spot : arm.shaft().lightSpots()) {
            BlockPos at = MinecraftTypeAdapter.toBlockPos(spot);

            if (world.getChunkManager().getWorldChunk(at.getX() >> 4, at.getZ() >> 4) == null) {
                // Nunca forçar carregamento de dentro do ciclo — §11.
                continue;
            }

            if (placeTorch(world, at)) {
                VillageColonyMod.LOGGER.info("Mine {} lit the hall floor at {}", mine.colonyId(), at.toShortString());

                return Optional.of(at);
            }
        }

        return Optional.empty();
    }

    /**
     * A tocha de parede da rede da mina (Regra 448): uma por passada, só onde a galeria já está aberta e a rocha de
     * fora segura a tocha. Sem essa rocha, vale outra parede ao lado (Regra 827). Idempotente, como {@link #light}.
     *
     * @return onde a tocha foi posta, ou vazio quando não havia o que fazer
     */
    public static Optional<BlockPos> lightNetwork(ServerWorld world, Mine mine) {
        for (MineRound round : mine.graph().rounds()) {
            List<MineShaft.WallLight> lights = round.lights();
            List<List<MineShaft.WallLight>> spares = round.spareLights();

            for (int index = 0; index < lights.size(); index++) {
                Optional<BlockPos> lit = lightOne(world, lights.get(index), spares.get(index));

                if (lit.isPresent()) {
                    VillageColonyMod.LOGGER.info("Mine {} lit the network wall at {}", mine.colonyId(), lit.get().toShortString());

                    return lit;
                }
            }
        }

        return Optional.empty();
    }

    /** A tocha no lugar dela ou, com ele já aberto e sem a rocha de trás, na primeira parede de reserva que a segura. */
    private static Optional<BlockPos> lightOne(ServerWorld world, MineShaft.WallLight light, List<MineShaft.WallLight> spares) {
        BlockPos at = MinecraftTypeAdapter.toBlockPos(light.at());

        if (!world.isChunkLoaded(at) || !world.getBlockState(at).isAir()
                || spares.stream().anyMatch(spare -> hasWallTorch(world, spare))) {
            return Optional.empty();
        }

        return Stream.concat(Stream.of(light), spares.stream())
                .filter(place -> placeWallTorch(world, MinecraftTypeAdapter.toBlockPos(place.at()),
                        MinecraftTypeAdapter.toDirection(place.wall())))
                .findFirst().map(place -> MinecraftTypeAdapter.toBlockPos(place.at()));
    }

    private static boolean hasWallTorch(ServerWorld world, MineShaft.WallLight light) {
        BlockPos at = MinecraftTypeAdapter.toBlockPos(light.at());

        return world.isChunkLoaded(at) && world.getBlockState(at).isOf(ModContent.COLONY_WALL_TORCH);
    }

    /** Quantos lugares de tocha desta peça estão acesos, no lugar deles ou na parede de reserva (Regra 827). */
    public static int litIn(ServerWorld world, MineRound round) {
        List<MineShaft.WallLight> lights = round.lights();
        List<List<MineShaft.WallLight>> spares = round.spareLights();
        int lit = 0;

        for (int index = 0; index < lights.size(); index++) {
            if (hasWallTorch(world, lights.get(index)) || spares.get(index).stream().anyMatch(spare -> hasWallTorch(world, spare))) {
                lit++;
            }
        }

        return lit;
    }

    /** Posições da escada e dos patamares. O trabalho lateral também usa a lista para proteger os apoios. */
    public static List<MineShaft.WallLight> wallLights(MineShaft shaft) {
        List<MineShaft.WallLight> lights = new ArrayList<>(shaft.landingLights());

        if (shaft.isRamp()) {
            addStairLights(shaft, 0, shaft.ascent(), lights);
            return lights;
        }
        if (shaft.isCircle()) {
            if (shaft.isArmZero()) {
                lights.addAll(MineCircle.stairLights(shaft));
            }
            return lights;
        }
        if (shaft.isArmZero()) {
            addStairLights(shaft, 0, MineShaft.DESCENT, lights);
        }
        addStairLights(shaft, MineShaft.SHARED_BLOCKS, MineShaft.ARM_STAIRS, lights);

        return lights;
    }

    private static void addStairLights(MineShaft shaft, int start, int steps, List<MineShaft.WallLight> lights) {
        for (int step = MineShaft.LIGHT_SPACING; step <= steps; step += MineShaft.LIGHT_SPACING) {
            // A posição fica na pista de fora, um bloco acima dos pés, dentro das células da escada.
            int head = start + (step - 1) * MineShaft.STAIR_STEP_BLOCKS + 1;
            ColonyPos inner = shaft.positionAt(head);
            ColonyPos outer = shaft.positionAt(head + (MineShaft.STAIR_LANES - 1) * MineShaft.STAIR_HEADROOM);
            Side wall = Side.awayFrom(inner, outer, shaft.descent());

            lights.add(new MineShaft.WallLight(outer, wall));
        }
    }

    /**
     * A tocha na parede, presa no bloco do lado {@code wall}, vai em célula aberta com rocha firme atrás.
     */
    static boolean placeWallTorch(ServerWorld world, BlockPos at, Direction wall) {
        BlockPos behind = at.offset(wall);

        if (!world.isChunkLoaded(at) || !world.isChunkLoaded(behind) || !world.getBlockState(at).isAir()
                || !world.getBlockState(behind).isSideSolidFullSquare(world, behind, wall.getOpposite())) {
            return false;
        }

        return ColonyTorches.place(world, at,
                ModContent.COLONY_WALL_TORCH.getDefaultState().with(WallTorchBlock.FACING, wall.getOpposite()));
    }

    /**
     * A tocha no chão em {@code at}: só com o salão aberto em volta (pés e cabeça livres) e chão firme
     * embaixo. Salão ainda por cavar não recebe nada; a passagem volta aqui quando ele abrir.
     */
    public static boolean placeTorch(ServerWorld world, BlockPos at) {
        if (!world.getBlockState(at).isAir() || !world.getBlockState(at.up()).isAir()) {
            return false;
        }

        BlockPos floor = at.down();

        if (!world.getBlockState(floor).isSideSolidFullSquare(world, floor, Direction.UP)) {
            return false;
        }

        return ColonyTorches.place(world, at, ModContent.COLONY_TORCH.getDefaultState());
    }
}
