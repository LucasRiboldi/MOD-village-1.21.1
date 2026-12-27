package com.villagecolony.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.villagecolony.fabric.integration.WarmGround;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * O frio pergunta antes de entrar — Regra 671, ADR-094. O tique de gelo e neve do jogo já decide se o lugar congela ou
 * recebe neve; aqui o "sim" dele vira "não" onde o chão é aquecido. A decisão mora em {@link WarmGround#isWarm}
 * (ADR-004 §4, Regra 3), e só é feita depois que o jogo já respondeu que sim.
 */
@Mixin(ServerWorld.class)
@SuppressWarnings({"UnusedMethod", "UnusedVariable"})
public abstract class ServerWorldFrostMixin {

    @ModifyExpressionValue(method = "tickIceAndSnow", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/biome/Biome;canSetIce(Lnet/minecraft/world/WorldView;Lnet/minecraft/util/math/BlockPos;)Z"))
    private boolean villagecolony$noIceOnWarmGround(boolean freezes, @Local(argsOnly = true) BlockPos pos) {
        return freezes && !WarmGround.isWarm((ServerWorld) (Object) this, pos);
    }

    @ModifyExpressionValue(method = "tickIceAndSnow", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/biome/Biome;canSetSnow(Lnet/minecraft/world/WorldView;Lnet/minecraft/util/math/BlockPos;)Z"))
    private boolean villagecolony$noSnowOnWarmGround(boolean snows, @Local(argsOnly = true) BlockPos pos) {
        return snows && !WarmGround.isWarm((ServerWorld) (Object) this, pos);
    }
}
