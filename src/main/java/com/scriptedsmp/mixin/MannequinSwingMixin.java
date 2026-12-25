package com.scriptedsmp.mixin;

import net.minecraft.client.network.ClientMannequinEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Vanilla never moves a mannequin's arm: nothing advances its swing. */
@Mixin(ClientMannequinEntity.class)
public abstract class MannequinSwingMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void scriptedsmp$swing(CallbackInfo ci) {
        ((SwingInvoker) this).scriptedsmp$tickHandSwing();
    }
}
