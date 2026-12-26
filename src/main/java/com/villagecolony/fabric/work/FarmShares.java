package com.villagecolony.fabric.work;

import com.villagecolony.core.type.ServerMemory;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * O chão de cada fazendeiro — Regras 734 e 735, ADR-103: dois fazendeiros não fazem o mesmo serviço no mesmo lugar.
 *
 * <p>A plantação com mais de um dono é repartida em faixas iguais pelo lado maior, uma para cada dono. Fora dela, a roça solta tem
 * um fazendeiro por vez: quem tem alvo nela guarda a volta de {@value #ZONE} blocos até {@value #HOLD} tiques depois de largá-lo.
 */
final class FarmShares {

    static {
        ServerMemory.register(FarmShares.class, FarmShares::clearAll);
    }

    /** A que distância do alvo de um fazendeiro outro não pega serviço na roça solta. */
    static final int ZONE = 8;

    /** Por quanto tempo a volta continua dele entre um alvo e o próximo: cinco segundos. */
    static final long HOLD = 100;

    private record Spot(BlockPos at, long until) {
    }

    private static final Map<UUID, Spot> SPOTS = new HashMap<>();

    private FarmShares() {
    }

    /** Este fazendeiro trabalha neste lugar agora. */
    static void hold(UUID farmer, BlockPos at, long now) {
        SPOTS.put(farmer, new Spot(at, now + HOLD));
    }

    /** A parte deste fazendeiro na roça dele; com um dono só, a roça inteira. */
    static Optional<BlockBox> shareOf(UUID farmer) {
        return FarmOwners.farmOf(farmer).map(farm -> {
            List<UUID> owners = FarmOwners.ownersOf(farm);

            return part(farm, owners.indexOf(farmer), owners.size());
        });
    }

    /** A faixa {@code index} de {@code parts} desta roça, cortada pelo lado maior. */
    static BlockBox part(BlockBox farm, int index, int parts) {
        boolean alongX = farm.getBlockCountX() >= farm.getBlockCountZ();
        int length = alongX ? farm.getBlockCountX() : farm.getBlockCountZ();
        int first = length * index / parts;
        int last = length * (index + 1) / parts - 1;

        return alongX
                ? new BlockBox(farm.getMinX() + first, farm.getMinY(), farm.getMinZ(), farm.getMinX() + last, farm.getMaxY(), farm.getMaxZ())
                : new BlockBox(farm.getMinX(), farm.getMinY(), farm.getMinZ() + first, farm.getMaxX(), farm.getMaxY(), farm.getMinZ() + last);
    }

    /**
     * Onde este fazendeiro pode pegar serviço agora: a parte dele sempre; a parte de outro dono e a plantação que já tem os donos
     * dela, nunca (Regra 289); na roça solta, longe de outro fazendeiro.
     */
    static Predicate<BlockPos> openTo(UUID farmer, long now) {
        Optional<BlockBox> farm = FarmOwners.farmOf(farmer);
        Optional<BlockBox> share = shareOf(farmer);
        List<BlockPos> others = SPOTS.entrySet().stream()
                .filter(spot -> !spot.getKey().equals(farmer) && now < spot.getValue().until())
                .map(spot -> spot.getValue().at()).toList();

        return at -> {
            if (farm.isPresent() && FarmOwners.covers(farm.get(), at)) {
                return FarmOwners.covers(share.orElseThrow(), at);
            }

            return !FarmOwners.isFullFor(farmer, at) && others.stream().noneMatch(other ->
                    Math.max(Math.abs(other.getX() - at.getX()), Math.abs(other.getZ() - at.getZ())) <= ZONE);
        };
    }

    static void forget(UUID farmer) {
        SPOTS.remove(farmer);
    }

    static void clearAll() {
        SPOTS.clear();
    }
}
