package com.villagecolony.fabric.mixin;

import com.villagecolony.fabric.integration.PenGateGuard;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Regra 417, ADR-058: a pausa na entrega aplica-se ao deslocamento, inclusive por colisão. */
@Mixin(Entity.class)
public abstract class EntityMovementMixin {
    @SuppressWarnings("UnusedMethod")
    @ModifyVariable(method = "move", at = @At("HEAD"), argsOnly = true)
    private Vec3d villagecolony$holdPenResidents(Vec3d motion) {
        return PenGateGuard.movement((Entity) (Object) this, motion);
    }
}
