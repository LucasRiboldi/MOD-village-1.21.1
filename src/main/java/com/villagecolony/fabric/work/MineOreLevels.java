package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineGraph;
import com.villagecolony.core.construction.model.MinePlan;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.world.ColonyDay;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;

/**
 * Cada pedido na altura em que o minério dele é mais comum — Regra 693, ADR-096. O ferro sai do nível mais perto de
 * y {@value #IRON_FEET}, o carvão do nível mais alto e o pedregulho dos níveis de rocha comum (Regra 564). Com a mina no
 * fundo e menos de {@value #TREASURE_WANTED} de ouro ou de diamante no baú, cada mineiro passa um dia sim, outro não, no
 * nível do que falta mais: o ouro perto de y {@value #GOLD_FEET}, o diamante no fundo.
 *
 * <p>Isso é do primeiro mineiro da mina. Do segundo em diante, qualquer que seja o pedido, os níveis prontos são revistos e
 * abertos por inteiro de cima para baixo (Regra 721, ADR-101); acabados eles, o ajudante segue a ordem do primeiro.
 *
 * <p>O pedido de ferro fica fora disso (Regra 781): todo mineiro o cava primeiro nos níveis prontos de y
 * {@value #IRON_LOW} a {@value #IRON_HIGH}, onde há de quatro a seis ferros por mil blocos. De cima para baixo eram de um a dois.
 *
 * <p>Cada ajudante cava um andar só dele (Regra 837): primeiro os do pedido dele, depois os outros, de cima para baixo.
 * Quando todo andar com pedra já tem mineiro, eles dividem os andares.
 */
final class MineOreLevels {

    static final int IRON_FEET = 16;

    /** A faixa em que o ferro é mais comum abaixo da montanha (Regra 781). */
    static final int IRON_LOW = 0;
    static final int IRON_HIGH = 24;

    static final int COAL_FEET = 96;

    static final int GOLD_FEET = -16;

    /** Ouro (cru mais lingote) ou diamante no baú abaixo do qual a vila manda buscar mais. */
    static final int TREASURE_WANTED = 16;

    /** Por quanto tempo a leitura dos baús vale. */
    private static final long KEEP_TICKS = 200;

    private record Seen(long at, OptionalInt feet) {
    }

    private static final Map<UUID, Seen> TREASURE = new HashMap<>();

    static {
        ServerMemory.register(MineOreLevels.class, TREASURE::clear);
    }

    private MineOreLevels() {
    }

    /** A próxima pedra do nível pronto que serve ao pedido; vazio quando ele é cavado no nível de agora. */
    static Optional<BlockPos> next(ServerWorld world, Mine mine, UUID workerId) {
        if (!mine.shaft().isCircle() || !MineStoneLevels.isWorking(workerId)) {
            return MineStoneLevels.next(world, mine, workerId);
        }

        ResourceType wanted = MinerWork.JOBS.get(workerId).wanted;
        if (isHelper(mine, workerId)) {
            Set<MineShaft> floors = new LinkedHashSet<>(wanted == ResourceType.RAW_IRON ? ironLevels(mine) : List.of());
            floors.addAll(fromTheTop(mine));
            List<MineShaft> order = List.copyOf(floors);
            Optional<BlockPos> stone = MineStoneLevels.rooms(world, mine, workerId,
                    MineStoneLevels.freeOf(mine, workerId, order)).or(() -> MineStoneLevels.rooms(world, mine, workerId, order));
            if (stone.isPresent()) {
                return stone;
            }
        }

        OptionalInt treasure = mine.isDescending() || !isTreasureDay(world, mine, workerId)
                ? OptionalInt.empty() : treasureFeet(world, mine);
        if (treasure.isPresent()) {
            return MineStoneLevels.rooms(world, mine, workerId, nearerThanNow(mine, treasure.getAsInt()));
        }

        if (wanted == ResourceType.RAW_IRON) {
            Optional<BlockPos> iron = MineStoneLevels.rooms(world, mine, workerId, ironLevels(mine));
            if (iron.isPresent()) {
                return iron;
            }
        }
        if (wanted == ResourceType.RAW_IRON || wanted == ResourceType.COAL) {
            return MineStoneLevels.rooms(world, mine, workerId,
                    nearerThanNow(mine, wanted == ResourceType.COAL ? COAL_FEET : IRON_FEET));
        }
        return MineStoneLevels.next(world, mine, workerId);
    }

    /** Os níveis prontos na faixa do ferro, do mais perto de y {@value #IRON_FEET} ao mais longe (Regra 781). */
    static List<MineShaft> ironLevels(Mine mine) {
        return mine.graph().previousStages().stream().filter(MineGraph::hasHalls)
                .filter(stage -> stage.hallFloor().y() + 1 >= IRON_LOW && stage.hallFloor().y() + 1 <= IRON_HIGH)
                .sorted(Comparator.comparingInt(stage -> distance(stage, IRON_FEET))).toList();
    }

    /** Os níveis prontos com salões, do mais alto ao mais fundo (Regra 721). */
    static List<MineShaft> fromTheTop(Mine mine) {
        return mine.graph().previousStages().stream().filter(MineGraph::hasHalls)
                .sorted(Comparator.comparingInt((MineShaft stage) -> stage.hallFloor().y()).reversed()).toList();
    }

    /** Se outro mineiro é o primeiro desta mina: quem cava a escada, enquanto ela desce; depois, sempre o mesmo. */
    static boolean isHelper(Mine mine, UUID workerId) {
        if (mine.isDescending() && MineClaims.diggersIn(mine.id()) > 0) {
            return MineClaims.armAlreadyHeld(mine.id(), workerId).isEmpty();
        }
        return VillageColonyMod.WORKERS.ofColony(mine.colonyId()).stream()
                .filter(worker -> worker.profession().filter(ProfessionType.MINER::equals).isPresent())
                .map(Worker::villagerId)
                .anyMatch(other -> other.compareTo(workerId) < 0
                        && MineWorkSites.idOf(mine.colonyId(), other).equals(mine.id()));
    }

    /** Os níveis prontos com salões, do mais perto de {@code feet} ao mais longe, até o de agora ser o mais perto. */
    static List<MineShaft> nearerThanNow(Mine mine, int feet) {
        int now = distance(mine.shaft(), feet);
        return mine.graph().previousStages().stream().filter(MineGraph::hasHalls)
                .filter(stage -> mine.isDescending() || distance(stage, feet) < now)
                .sorted(Comparator.comparingInt(stage -> distance(stage, feet))).toList();
    }

    private static int distance(MineShaft stage, int feet) {
        return Math.abs(stage.hallFloor().y() + 1 - feet);
    }

    /** Um dia sim, outro não; os mineiros da vila se alternam, para um cavar o tesouro e o outro o pedido. */
    static boolean isTreasureDay(ServerWorld world, Mine mine, UUID workerId) {
        long before = VillageColonyMod.WORKERS.ofColony(mine.colonyId()).stream()
                .filter(worker -> worker.profession().filter(ProfessionType.MINER::equals).isPresent())
                .map(Worker::villagerId).filter(other -> other.compareTo(workerId) < 0).count();
        return Math.floorMod(ColonyDay.of(world) + before, 2L) == 1L;
    }

    /** A altura do que falta mais entre ouro e diamante; no empate, o diamante. */
    static OptionalInt treasureFeet(ServerWorld world, Mine mine) {
        Seen seen = TREASURE.get(mine.id());
        if (seen != null && world.getTime() >= seen.at() && world.getTime() - seen.at() < KEEP_TICKS) {
            return seen.feet();
        }
        OptionalInt feet = VillageColonyMod.COLONIES.find(mine.colonyId()).map(colony -> {
            List<ColonyPos> chests = ColonyChests.nearestFirst(world, colony.id(), colony.center());
            return scarcer(ColonyChests.countIn(world, chests, Items.RAW_GOLD)
                    + ColonyChests.countIn(world, chests, Items.GOLD_INGOT),
                    ColonyChests.countIn(world, chests, Items.DIAMOND));
        }).orElse(OptionalInt.empty());
        TREASURE.put(mine.id(), new Seen(world.getTime(), feet));
        return feet;
    }

    static OptionalInt scarcer(int gold, int diamonds) {
        if (Math.min(gold, diamonds) >= TREASURE_WANTED) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(gold < diamonds ? GOLD_FEET : MinePlan.LOWEST_FEET);
    }
}
