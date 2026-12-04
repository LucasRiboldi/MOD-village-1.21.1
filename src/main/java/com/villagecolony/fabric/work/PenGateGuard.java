package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.Comparator;
import java.util.List;

/**
 * A porteira da entrega — Regra 417 (opção 4B do autor, raio de 8 blocos). A porteira fica fechada enquanto o pastor
 * pula a cerca e anda até a casa de dentro. Só abre com o pastor dentro do curral e o animal na casa de fora, e antes
 * disso os animais de dentro a até {@value #CLEAR_RADIUS} blocos dela vão para o fundo do curral. Fecha quando o animal
 * entra; sem entrada em {@value #ENTRY_WINDOW} tiques, fecha e tenta de novo.
 */
final class PenGateGuard {

    /** Até onde da porteira um animal de dentro sai do caminho antes de ela abrir. */
    static final int CLEAR_RADIUS = 8;

    /** Cinco segundos de porteira aberta sem o animal entrar. */
    static final long ENTRY_WINDOW = 100;

    private PenGateGuard() {
    }

    /**
     * Manda para o fundo do curral os animais de dentro a até {@value #CLEAR_RADIUS} blocos da porteira, menos o que
     * entra.
     *
     * @return quantos foram afastados
     */
    static int clear(ServerWorld world, ShepherdPens.Pen pen, AnimalEntity entering) {
        List<AnimalEntity> near = world.getEntitiesByClass(AnimalEntity.class, ShepherdPens.areaOf(pen),
                animal -> animal != entering && animal.isAlive() && !animal.isLeashed()
                        && pen.reach().contains(animal.getBlockPos()) && isNear(pen, animal.getBlockPos()));

        if (near.isEmpty()) {
            return 0;
        }

        List<BlockPos> back = backOf(world, pen);

        for (int index = 0; index < near.size(); index++) {
            AnimalEntity animal = near.get(index);
            BlockPos cell = back.get(index % back.size());
            animal.getNavigation().stop();
            animal.refreshPositionAndAngles(cell.getX() + 0.5, cell.getY(), cell.getZ() + 0.5, animal.getYaw(),
                    animal.getPitch());
        }

        VillageColonyMod.LOGGER.info("VC_PEN_GATE_CLEAR version=1 gate={} moved={} radius={} rule=417",
                pen.gate().toShortString(), near.size(), CLEAR_RADIUS);
        return near.size();
    }

    /** Se este lugar fica a até {@value #CLEAR_RADIUS} blocos da porteira. */
    static boolean isNear(ShepherdPens.Pen pen, BlockPos at) {
        return at.getSquaredDistance(pen.gate()) <= (double) CLEAR_RADIUS * CLEAR_RADIUS;
    }

    /**
     * O fundo do curral: o chão de dentro sem água além do raio, ou, no curral pequeno demais para isso, o quarto mais
     * longe da porteira.
     */
    static List<BlockPos> backOf(ServerWorld world, ShepherdPens.Pen pen) {
        List<BlockPos> dry = pen.reach().stream()
                .filter(cell -> world.getFluidState(cell).isEmpty())
                .sorted(Comparator.comparingDouble((BlockPos cell) -> -cell.getSquaredDistance(pen.gate()))
                        .thenComparingLong(BlockPos::asLong))
                .toList();
        List<BlockPos> beyond = dry.stream().filter(cell -> !isNear(pen, cell)).toList();

        if (!beyond.isEmpty()) {
            return beyond;
        }

        return dry.isEmpty() ? List.of(pen.inside()) : dry.subList(0, Math.max(1, dry.size() / 4));
    }
}
