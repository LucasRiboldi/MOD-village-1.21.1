package com.villagecolony.fabric.mixin;

import com.villagecolony.fabric.brain.ColonyBrainInitializer;
import com.villagecolony.fabric.integration.VillagerMeals;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.ai.brain.Brain;
import net.minecraft.entity.passive.VillagerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A tarefa da colônia no {@code Brain} do aldeão — ADR-004 §3, mixin 1. Os
 * outros mixins do mod estão em {@code villagecolony.mixins.json} e
 * {@code villagecolony.client.mixins.json}.
 *
 * <p>{@code @Inject} em {@code TAIL}, sem cancelar nada e sem remover
 * task alguma. Toda a lógica está em
 * {@link ColonyBrainInitializer}: aqui só existe a chamada, como pede a
 * ADR-004 §4, regra 3.
 *
 * <p>Ponto de conflito conhecido com outros mods de aldeão, registrado
 * na ADR-004 §7. Acrescentar ao fim é a forma que convive com eles.
 */
@Mixin(VillagerEntity.class)
public abstract class VillagerEntityMixin {

    /**
     * Antes de o cérebro decidir: na mina, interrompe o namoro iniciado fora antes de reservar cama para o bebê (Regra
     * 475); no expediente, larga o que aponta para outro aldeão (Regra 501, ADR-084).
     */
    @SuppressWarnings({"UnusedMethod", "UnusedVariable"})
    @Inject(method = "mobTick", at = @At("HEAD"))
    private void villagecolony$beforeBrain(CallbackInfo info) {
        com.villagecolony.fabric.brain.MineArea.beforeBrain((VillagerEntity) (Object) this);
        com.villagecolony.fabric.brain.WorkFocus.beforeBrain((VillagerEntity) (Object) this);
    }

    // Chamado pelo Mixin por injeção de bytecode, e o CallbackInfo é
    // obrigatório na assinatura do @Inject: o Error Prone não vê nenhum
    // dos dois.
    @SuppressWarnings({"UnusedMethod", "UnusedVariable"})
    @Inject(method = "initBrain", at = @At("TAIL"))
    private void villagecolony$installColonyTask(
            Brain<VillagerEntity> brain, CallbackInfo info) {

        ColonyBrainInitializer.install(brain);
    }

    // A vida cheia de quem come ou recebe comida (VillagerMeals); só a chamada, ADR-004 §4 regra 3.
    @SuppressWarnings({"UnusedMethod", "UnusedVariable"})
    @Inject(method = {"consumeAvailableFood", "eatForBreeding"}, at = @At("HEAD"))
    private void villagecolony$eatsToFullHealth(CallbackInfo info) {
        VillagerMeals.ate((VillagerEntity) (Object) this);
    }

    @SuppressWarnings({"UnusedMethod", "UnusedVariable"})
    @Inject(method = "loot", at = @At("HEAD"))
    private void villagecolony$receivesFood(ItemEntity item, CallbackInfo info) {
        VillagerMeals.picksUp((VillagerEntity) (Object) this, item);
    }
}
