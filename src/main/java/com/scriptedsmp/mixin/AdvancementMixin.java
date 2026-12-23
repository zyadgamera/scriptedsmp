package com.scriptedsmp.mixin;

import com.scriptedsmp.ScriptedSmp;
import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.advancement.PlayerAdvancementTracker;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Borrowed practice gear must not unlock advancements. */
@Mixin(PlayerAdvancementTracker.class)
public abstract class AdvancementMixin {
    @Shadow private ServerPlayerEntity owner;

    @Inject(method = "grantCriterion", at = @At("HEAD"), cancellable = true)
    private void scriptedsmp$practice(AdvancementEntry advancement, String criterion, CallbackInfoReturnable<Boolean> cir) {
        if (ScriptedSmp.practising(owner.getUuid())) cir.setReturnValue(false);
    }
}
