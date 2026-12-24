package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3i;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * O mapa a pé do nível em que o mineiro está — Regra 631. A escolha da pedra e o caminho até ela usam a mesma regra de
 * passo ({@link MineWalk}): a pedra que só tem lugar de pé num bolsão fechado não vira alvo, por mais longe que ela
 * esteja.
 *
 * <p>O mapa só responde quando sabe: mineiro e pedra no mesmo nível de uma mina circular, com o mineiro na parte que
 * liga a um salão. Fora disso a resposta é "não sei", e quem decide é a geometria de {@link MiningTarget}. A resposta
 * "alcança" vale por {@value #FRESH_FOR} tiques; a de "não alcança" só vale no tique do mapa e enquanto a picareta não
 * tirou mais nada ({@link #dug}), porque a rocha do meio pode ter acabado de sair.
 */
final class MineReach {

    static final int FRESH_FOR = 100;

    /** Quanto acima e abaixo do mineiro o mapa olha: o nível dele, e não a escadaria inteira. */
    private static final int BAND = 6;

    /** Acima disto o mapa não está completo e a falta de um lugar nele não prova nada. */
    private static final int LIMIT = 8192;

    private record Floor(long at, int cuts, int y, Set<BlockPos> feet, boolean known) {

        boolean covers(BlockPos feetAt) {
            return Math.abs(feetAt.getY() - y) < BAND;
        }
    }

    private static final Map<Mine, List<Floor>> FLOORS = new WeakHashMap<>();

    /** Quantos blocos a picareta já tirou de cada mina desde que o servidor subiu. */
    private static final Map<Mine, Integer> CUTS = new WeakHashMap<>();

    static {
        ServerMemory.register(MineReach.class, () -> {
            FLOORS.clear();
            CUTS.clear();
        });
    }

    private MineReach() {
    }

    /** A picareta tirou um bloco desta mina: o "não alcança" de antes deixa de valer. */
    static void dug(Mine mine) {
        CUTS.merge(mine, 1, Integer::sum);
    }

    /** O veredito a pé desta pedra para quem está em {@code miner}; vazio quando o mapa não sabe. */
    static Optional<MiningTarget.Verdict> judge(ServerWorld world, BlockPos target, BlockPos miner) {
        List<BlockPos> spots = new ArrayList<>();
        for (Vec3i offset : MinerReach.APPROACH_OFFSETS) {
            BlockPos at = target.add(offset);
            if (BuilderApproach.standable(world, at)) {
                spots.add(at);
            }
        }
        return answer(world, miner, spots).map(spot -> spot
                .map(MiningTarget.Verdict::at)
                .orElseGet(() -> MiningTarget.Verdict.no(MiningTarget.Rejection.NO_PATH)));
    }

    /**
     * Larga o alvo que o mapa prova não ter caminho: sem isto o mineiro ia e voltava entre dois blocos vizinhos até o
     * prazo acabar.
     */
    static boolean dropIfUnreachable(ServerWorld world, VillagerEntity miner, MinerWork.Job job) {
        if (answer(world, miner.getBlockPos(), List.of(job.approach)).filter(Optional::isEmpty).isEmpty()) {
            return false;
        }
        // Outro lugar de pé da mesma pedra pode ter caminho.
        Optional<MiningTarget.Verdict> verdict = judge(world, job.target, miner.getBlockPos());
        if (verdict.filter(MiningTarget.Verdict::eligible).isPresent()) {
            job.approach = verdict.get().workPosition();
            job.nextRoute = 0;
            return false;
        }
        MinerHands.passOver(world, miner.getUuid(), job, MiningTarget.Rejection.NO_PATH);
        return true;
    }

    /** O primeiro destes lugares que se alcança a pé, ou nenhum deles; vazio por fora quando o mapa não sabe. */
    private static Optional<Optional<BlockPos>> answer(ServerWorld world, BlockPos miner, Collection<BlockPos> spots) {
        Mine mine = null;
        for (Mine any : VillageColonyMod.MINES.all()) {
            if (any.shaft().isCircle() && MineWalk.inside(any, miner)) {
                mine = any;
                break;
            }
        }
        if (mine == null || spots.isEmpty()) {
            return Optional.empty();
        }

        long now = world.getTime();
        List<Floor> floors = FLOORS.computeIfAbsent(mine, key -> new ArrayList<>());
        int cuts = CUTS.getOrDefault(mine, 0);
        floors.removeIf(old -> now - old.at() >= FRESH_FOR || now < old.at());
        Floor floor = floors.stream().filter(old -> old.feet().contains(miner)).findFirst().orElse(null);
        Optional<BlockPos> spot = floor == null ? Optional.empty() : in(world, floor, spots);
        if (spot.isEmpty() && (floor == null || floor.at() != now || floor.cuts() != cuts)) {
            floors.remove(floor);
            floor = survey(world, mine, miner, now, cuts);
            floors.add(floor);
            spot = in(world, floor, spots);
        }
        if (spot.isPresent()) {
            return Optional.of(spot);
        }
        return floor.known() && spots.stream().allMatch(floor::covers) ? Optional.of(Optional.empty()) : Optional.empty();
    }

    private static Optional<BlockPos> in(ServerWorld world, Floor floor, Collection<BlockPos> spots) {
        return spots.stream().filter(floor.feet()::contains).filter(at -> MineWalk.open(world, at)).findFirst();
    }

    private static Floor survey(ServerWorld world, Mine mine, BlockPos miner, long now, int cuts) {
        int y = miner.getY();
        Set<BlockPos> feet = MineWalk.around(world, mine, miner, BAND, LIMIT);
        return new Floor(now, cuts, y, feet, feet.size() < LIMIT && leadsToAHall(mine, y, feet));
    }

    /** O mineiro preso num bolsão não prova que o resto da mina se perdeu: só a parte que liga a um salão responde. */
    private static boolean leadsToAHall(Mine mine, int y, Set<BlockPos> feet) {
        List<MineShaft> levels = new ArrayList<>(mine.graph().previousStages());
        levels.add(mine.shaft());
        for (MineShaft level : levels) {
            if (!level.isCircle() || Math.abs(level.hallFloor().y() + 1 - y) > BAND) {
                continue;
            }
            MineShaft arm = level;
            for (int side = 0; side < Mine.ARMS; side++, arm = arm.turned()) {
                if (feet.contains(MinecraftTypeAdapter.toBlockPos(arm.hallFloor()).up())) {
                    return true;
                }
            }
        }
        return false;
    }
}
