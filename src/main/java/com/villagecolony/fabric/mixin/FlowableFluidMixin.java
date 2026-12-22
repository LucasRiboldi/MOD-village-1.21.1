package com.villagecolony.fabric.mixin;

import com.villagecolony.fabric.integration.MineFluidGuard;
import net.minecraft.block.BlockState;
import net.minecraft.fluid.FlowableFluid;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** ADR-089. A mina interrompe a propagação Vanilla somente nas células protegidas. */
@Mixin(FlowableFluid.class)
@SuppressWarnings({"UnusedMethod", "UnusedVariable"})
public abstract class FlowableFluidMixin {
    @Inject(method = "canFlow", at = @At("RETURN"), cancellable = true)
    private void villagecolony$guardFlow(BlockView world, BlockPos source, BlockState sourceState, Direction direction,
                                       BlockPos destination, BlockState destinationState, FluidState targetFluid,
                                       Fluid fluid, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && MineFluidGuard.blocks(world, destination, fluid)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "canFlowDownTo", at = @At("RETURN"), cancellable = true)
    private void villagecolony$guardDrop(BlockView world, Fluid fluid, BlockPos source, BlockState sourceState,
                                       BlockPos destination, BlockState destinationState,
                                       CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && MineFluidGuard.blocks(world, destination, fluid)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "canFlowThrough", at = @At("RETURN"), cancellable = true)
    private void villagecolony$guardSpread(BlockView world, Fluid fluid, BlockPos source, BlockState sourceState,
                                         Direction direction, BlockPos destination, BlockState destinationState,
                                         FluidState targetFluid, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && MineFluidGuard.blocks(world, destination, fluid)) {
            cir.setReturnValue(false);
        }
    }
}
