package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.RoadNetwork;
import com.villagecolony.fabric.integration.StreetSurface;
import com.villagecolony.fabric.integration.WellRim;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * O centro da vila a pé — Regra 515. O centro é o sino (Regra 393), e o sino pode ficar pendurado sob um telhado, como
 * no poço da taiga e nos centros com cobertura da savana e da neve: o primeiro bloco firme perto dele é o telhado. A
 * partida a pé é a célula de pé mais perto do sino que não fica acima dele: de {@value #ABOVE} acima a {@value #BELOW}
 * abaixo, até {@value #REACH} colunas em volta; o telhado sobre o sino fica acima da faixa. A rua do grafo nasce no chão
 * dela, e o mapa de alcance, que serve à cama, à mina e à boca da mina, parte dela.
 */
public final class WalkCenter {

    static {
        ServerMemory.register(WalkCenter.class, WalkCenter::clearAll);
    }

    /** Colunas em volta do sino. */
    static final int REACH = 8;

    /** Até onde a célula de pé sobe acima do sino. */
    static final int ABOVE = 1;

    /** Até onde ela desce abaixo do sino. */
    static final int BELOW = 6;

    /**
     * A ordem das alturas em cada coluna: a do sino e daí para baixo; a de cima só por último, porque em cima do sino
     * pendurado fica a viga do telhado.
     */
    private static final int[] HEIGHTS = {0, -1, -2, -3, -4, -5, -BELOW, ABOVE};

    /** A última partida registrada no log, por colônia, para a linha {@code VC_WALK_CENTER} sair só quando muda. */
    private static final Map<UUID, BlockPos> LOGGED = new ConcurrentHashMap<>();

    private WalkCenter() {
    }

    /** A célula de pé do centro: primeiro sobre rua da colônia, depois sobre qualquer chão. */
    static Optional<BlockPos> feet(ServerWorld world, Colony colony) {
        Set<Long> roads = RoadNetwork.of(colony.id()).map(index -> Set.copyOf(index.columns())).orElse(Set.of());
        BlockPos bell = MinecraftTypeAdapter.toBlockPos(colony.center());
        Optional<BlockPos> found = roads.isEmpty() ? Optional.empty() : near(world, bell, roads);

        if (found.isEmpty()) {
            found = near(world, bell, null);
        }

        found.ifPresent(at -> {
            if (!at.equals(LOGGED.put(colony.id(), at))) {
                VillageColonyMod.LOGGER.info("VC_WALK_CENTER colony={} bell={} feet={} rule=515",
                        colony.id().toString().substring(0, 8), bell.toShortString(), at.toShortString());
            }
        });

        return found;
    }

    /** O chão em que a rua do grafo nasce: o piso sob a célula de pé, ou o sino quando não há chão perto. */
    public static ColonyPos roadSeed(ServerWorld world, Colony colony) {
        return feet(world, colony).map(at -> MinecraftTypeAdapter.toColonyPos(at.down())).orElse(colony.center());
    }

    /**
     * A célula de pé mais perto de {@code bell}, anel a anel, a de menor distância em cada anel; em cada coluna, na ordem
     * de {@link #HEIGHTS}. Com {@code roads}, só a coluna da rede, com piso de rua. A borda do poço e a viga do telhado dele
     * só servem quando não há outro chão perto (Regra 663).
     */
    static Optional<BlockPos> near(ServerWorld world, BlockPos bell, @org.jspecify.annotations.Nullable Set<Long> roads) {
        return near(world, bell, roads, false).or(() -> near(world, bell, roads, true));
    }

    private static Optional<BlockPos> near(ServerWorld world, BlockPos bell,
            @org.jspecify.annotations.Nullable Set<Long> roads, boolean anywhere) {
        for (int radius = 0; radius <= REACH; radius++) {
            BlockPos best = null;
            int bestDistance = Integer.MAX_VALUE;

            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    int distance = Math.abs(dx) + Math.abs(dz);

                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius || distance >= bestDistance) {
                        continue;
                    }

                    int x = bell.getX() + dx;
                    int z = bell.getZ() + dz;

                    if (roads != null && !roads.contains(ColonyRoads.column(x, z))) {
                        continue;
                    }

                    Optional<BlockPos> cell = inColumn(world, x, z, bell.getY(), roads != null)
                            .filter(at -> anywhere || (!WellRim.isRim(world, at.down()) && !ReachMap.isRoof(world, at)));

                    if (cell.isPresent()) {
                        best = cell.get();
                        bestDistance = distance;
                    }
                }
            }

            if (best != null) {
                return Optional.of(best);
            }
        }

        return Optional.empty();
    }

    private static Optional<BlockPos> inColumn(ServerWorld world, int x, int z, int bellY, boolean onStreet) {
        for (int dy : HEIGHTS) {
            BlockPos at = new BlockPos(x, bellY + dy, z);

            if (ReachMap.standable(world, at)
                    && (!onStreet || StreetSurface.isStreetMaterial(world.getBlockState(at.down())))) {
                return Optional.of(at);
            }
        }

        return Optional.empty();
    }

    static void clearAll() {
        LOGGED.clear();
    }
}
