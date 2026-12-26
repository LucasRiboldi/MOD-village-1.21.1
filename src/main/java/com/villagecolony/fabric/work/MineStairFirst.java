package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineArm;
import net.minecraft.server.world.ServerWorld;

import java.util.UUID;

/**
 * A mina circular vai primeiro ao fundo — Regra 692, ADR-096. No primeiro nível com salões ({@link Mine#isFirstWithHalls},
 * Regra 702, ADR-098) os quatro e o bunker vêm antes da escada. Dali em diante, enquanto há nível embaixo, um mineiro só
 * cava a escada, qualquer que seja o pedido dele, e os outros trabalham nos níveis prontos. Em cada nível ele abre só o
 * salão principal, para o bunker nascer nele (Regra 738), e segue; os outros três salões e as redes ficam para depois.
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
}
