package com.villagecolony.fabric.mixin;

import com.villagecolony.fabric.integration.VillageLava;
import net.minecraft.world.gen.feature.LakeFeature;
import net.minecraft.world.gen.feature.util.FeatureContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * O lago de lava não nasce na área da vila — {@link VillageLava} (Regra 424, ADR-075).
 *
 * <p>Injeção no começo, permitida pela ADR-004 §4 Regra 1 com justificativa: é a pergunta "este lago nasce?", e só o
 * próprio lago a faz. Responder "não" só para lava na área (ADR-004 Regra 2: a resposta muda, o Vanilla não) evita a
 * cova que trocar a lava por pedra depois deixaria. A decisão mora no {@code VillageLava} (Regra 3).
 */
@Mixin(LakeFeature.class)
public abstract class LakeFeatureMixin {

    // Chamado pelo Mixin por injeção de bytecode.
    @SuppressWarnings("UnusedMethod")
    @Inject(method = "generate", at = @At("HEAD"), cancellable = true)
    private void villagecolony$noLavaLakeInTheVillage(FeatureContext<LakeFeature.Config> context,
                                                      CallbackInfoReturnable<Boolean> returned) {
        if (VillageLava.skipsLake(context.getWorld(), context.getOrigin(), context.getConfig())) {
            returned.setReturnValue(false);
        }
    }
}
