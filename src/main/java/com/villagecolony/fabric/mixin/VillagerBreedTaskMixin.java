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
 * A cama do filho além dos 48 blocos do casal — Regra 696, ADR-097 ({@link ChildBedSearch}).
 *
 * <p>Muda só o retorno da busca de cama do namoro, e só quando ela não achou nenhuma: nada é cancelado (ADR-004 §4), e o
 * nascimento, a idade, a comida e a devolução da cama seguem no código do jogo. Quem não é da colônia fica como no jogo.
 */
@Mixin(VillagerBreedTask.class)
public abstract class VillagerBreedTaskMixin {

    // Chamado pelo Mixin por injeção de bytecode.
    @SuppressWarnings("UnusedMethod")
    @ModifyReturnValue(method = "getReachableHome", at = @At("RETURN"))
    private Optional<BlockPos> villagecolony$aFreeBedInTheWholeVillage(Optional<BlockPos> near, ServerWorld world,
                                                                       VillagerEntity parent) {
        return near.isPresent() ? near : ChildBedSearch.farther(world, parent);
    }
}
