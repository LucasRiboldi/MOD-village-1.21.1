package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.type.ColonyPos;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/** A peça que um construtor foi pôr: o outro pega a seguinte (Regra 620), e quem se aproxima não a larga (Regra 619). */
final class BuilderPiece {

    /** Quanto ele tem de se aproximar para o contador voltar a zero. */
    private static final double NEARER = 0.5;

    /** Tiques sem trabalhar que soltam a peça: quem dorme ou saiu do mundo não a segura. */
    private static final int HELD_TICKS = 2;

    private @Nullable ColonyPos position;

    private long seen;

    private double closest = Double.MAX_VALUE;

    /** A primeira peça que nenhum outro construtor desta obra foi pôr; ela passa a ser a deste. */
    static Optional<BlueprintBlock> next(ServerWorld world, ConstructionProject project, BuilderWork.Job job) {
        long now = world.getTime();
        Optional<BlueprintBlock> next = project.nextBlock(at -> BuilderWork.JOBS.values().stream()
                .noneMatch(other -> other != job && other.projectId.equals(job.projectId) && other.piece.holds(at, now)));

        job.piece.take(next.map(project::worldPositionOf).orElse(null), now);

        return next;
    }

    private boolean holds(ColonyPos at, long now) {
        return at.equals(position) && now - seen <= HELD_TICKS;
    }

    private void take(@Nullable ColonyPos at, long now) {
        if (at == null || !at.equals(position)) {
            closest = Double.MAX_VALUE;
        }

        position = at;
        seen = now;
    }

    /** Se ele chegou mais perto da peça do que já tinha chegado. */
    boolean nearer(VillagerEntity builder, BlockPos target) {
        double distance = Math.sqrt(builder.squaredDistanceTo(target.toCenterPos()));

        if (distance > closest - NEARER) {
            return false;
        }

        closest = distance;

        return true;
    }
}
