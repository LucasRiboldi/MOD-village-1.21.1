package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineArm;
import com.villagecolony.core.construction.model.MineBunker;
import com.villagecolony.core.construction.model.MineGraph;
import com.villagecolony.core.construction.model.MineShaft;
import net.minecraft.server.world.ServerWorld;

import java.util.UUID;
import java.util.stream.Stream;

/**
 * A mina circular vai primeiro ao fundo — Regra 692, ADR-096. No primeiro nível com salões ({@link Mine#isFirstWithHalls},
 * Regra 702, ADR-098) os quatro e o bunker vêm antes da escada. Dali em diante, enquanto há nível embaixo, um mineiro só
 * cava a escada, qualquer que seja o pedido dele, e os outros trabalham nos níveis prontos. O patamar passa direto, sem
 * salões nem redes; nos outros níveis de bunker (Regra 434) o salão principal é aberto antes, para o bunker nascer nele.
 */
final class MineStairFirst {

    private MineStairFirst() {
    }

    /** Se a escada ainda não chegou ao fundo e é este mineiro quem a cava: quem já a tem, ou qualquer um, livre ela. */
    static boolean takesTheStair(ServerWorld world, Mine mine, UUID workerId) {
        MineArm zero = mine.arm(0);
        boolean stairLeft = mine.shaft().isCircle()
                && (mine.isDescending() || (!zero.isDone() && zero.cut() < mine.shaft().shared()));
        if (!stairLeft || MineStairBypass.waits(world, mine)) {
            return false;
        }
        boolean isHis = MineClaims.armAlreadyHeld(mine.id(), workerId).isPresent();
        if (!isHis && MineClaims.diggersIn(mine.id()) > 0) {
            return false;
        }
        MineStoneLevels.leaveHall(mine, workerId);
        return true;
    }

    /** Se o ramal chegou ao patamar de um nível de passagem, sem bunker: ele acaba ali e a mina desce. */
    static boolean passesTheHalls(ServerWorld world, Mine mine, MineArm arm) {
        return mine.isDescending() && arm.cut() >= arm.shaft().shared()
                && !MineBunker.atLevel(depthOf(world, mine, arm.shaft()));
    }

    /** Quantos níveis com salões há acima de {@code stage}: 0 no primeiro. O patamar sem salões não conta (Regra 702). */
    static int depthOf(ServerWorld world, Mine mine, MineShaft stage) {
        long below = Stream.concat(mine.graph().previousStages().stream(), Stream.of(mine.shaft()))
                .filter(level -> level.entry().y() < stage.entry().y()).count();
        long bare = mine.graph().previousStages().stream().filter(level -> level.isCircle() && !MineGraph.hasHalls(level)
                && level.entry().y() > stage.entry().y()).count();
        return MineEntrance.levelsDown(world, mine.colonyId(), mine) - (int) (below + bare);
    }
}
