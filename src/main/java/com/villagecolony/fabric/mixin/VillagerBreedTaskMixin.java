package com.villagecolony.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.villagecolony.fabric.integration.ChildBedSearch;
import net.minecraft.entity.ai.brain.task.VillagerBreedTask;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

/**
 * A cama do filho além dos 48 blocos do casal, e a vila que espera ter cama para ter filho — Regras 696 e 832, ADR-097 e
 * ADR-115 ({@link ChildBedSearch}).
 *
 * <p>Muda só o retorno da busca de cama do namoro: nada é cancelado (ADR-004 §4), e o nascimento, a idade e a comida seguem
 * no código do jogo. Sem cama, o casal do jogo já não tem filho. Quem não é da colônia fica como no jogo.
 */
@Mixin(VillagerBreedTask.class)
public abstract class VillagerBreedTaskMixin {

    // Chamado pelo Mixin por injeção de bytecode.
    @SuppressWarnings("UnusedMethod")
    @ModifyReturnValue(method = "getReachableHome", at = @At("RETURN"))
    private Optional<BlockPos> villagecolony$aFreeBedInTheWholeVillage(Optional<BlockPos> near, ServerWorld world,
                                                                       VillagerEntity parent) {
        return ChildBedSearch.bedFor(world, parent, near);
    }
}
