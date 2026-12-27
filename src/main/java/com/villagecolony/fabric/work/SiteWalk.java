package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.ConstructionProject;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * A caminhada do construtor até a obra — Regra 775. Longe dela nenhuma peça é alcançável, e trocar de peça
 * ({@link UnreachablePieces#setAside}) não prova que ele anda: aqui os prazos correm pela obra, e não pela peça.
 *
 * <p>Preso no mesmo canto por {@value #PINNED_AFTER} tiques, ele vai ao centro da vila e continua com a obra. Sem chegar
 * mais perto dela por {@link BuilderWork#STALL_LIMIT} tiques, solta a tarefa.
 */
final class SiteWalk {

    /** A partir de quantos blocos da caixa da obra ele ainda está a caminho dela. */
    private static final int FAR = 8;

    /** Até onde ir e voltar ainda é o mesmo canto. */
    private static final int SAME_SPOT = 2;

    /** Tiques sem sair do lugar, longe da obra, até o resgate: dois prazos de imobilidade. */
    static final int PINNED_AFTER = 2 * WorkStall.LIMIT;

    private @Nullable BlockPos anchor;

    private int pinned;

    private int nearest = Integer.MAX_VALUE;

    private int lost;

    /**
     * Mais um tique de expediente com a peça fora de alcance.
     *
     * @return se ele deve soltar a obra
     */
    boolean gaveUp(ServerWorld world, ConstructionProject project, VillagerEntity builder) {
        BlockPos here = builder.getBlockPos();
        int distance = HelperReach.distanceToSite(here, project);

        // Fora da simulação de entidades ele não pode andar (Regra 244).
        if (distance <= FAR || !world.shouldTickEntity(here)) {
            anchor = null;
            pinned = 0;
            nearest = Integer.MAX_VALUE;
            lost = 0;

            return false;
        }

        if (distance < nearest) {
            nearest = distance;
            lost = 0;
        }

        if (anchor == null || !here.isWithinDistance(anchor, SAME_SPOT + 0.5)) {
            anchor = here;
            pinned = 0;
        }

        if (++pinned >= PINNED_AFTER) {
            anchor = null;
            rescue(world, builder, here);
        }

        return ++lost > BuilderWork.STALL_LIMIT;
    }

    /** Se ele ainda está a caminho da obra: a troca de peça não zera o prazo de imobilidade dele. */
    boolean isOnTheWay() {
        return nearest != Integer.MAX_VALUE;
    }

    /** O centro da vila, e não a cama: ele sai dela todo dia, e a armadilha pode ficar ao lado. Preso no centro, a cama. */
    private static void rescue(ServerWorld world, VillagerEntity builder, BlockPos here) {
        UUID id = builder.getUuid();
        String why = "pinned on the way to the site";
        boolean centerIsHere = VillageColonyMod.WORKERS.find(id)
                .flatMap(worker -> VillageColonyMod.COLONIES.find(worker.colonyId()))
                .flatMap(colony -> WalkCenter.feet(world, colony))
                .filter(center -> center.isWithinDistance(here, BedTeleport.SAME_PLACE))
                .isPresent();
        boolean moved = centerIsHere
                ? BedTeleport.toBed(world, builder, id, why) : BedTeleport.toVillage(world, builder, id, why);

        ActionJournal.action(id, "PINNED", "", 0, here, moved ? "taken away" : "nowhere to take it");
    }
}
