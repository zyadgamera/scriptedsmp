package com.scriptedsmp.mixin;

import com.scriptedsmp.ScriptedSmp;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    @Unique private List<StatusEffectInstance> scriptedsmp$snapshot;

    // When totemeffectclear is OFF: remember every effect before the totem pops...
    @Inject(method = {"tryUseDeathProtector", "tryUseTotem"}, at = @At("HEAD"), require = 0)
    private void scriptedsmp$before(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if (ScriptedSmp.totemClearOn()) { scriptedsmp$snapshot = null; return; }
        LivingEntity self = (LivingEntity) (Object) this;
        scriptedsmp$snapshot = new ArrayList<>();
        for (StatusEffectInstance e : self.getStatusEffects()) scriptedsmp$snapshot.add(new StatusEffectInstance(e));
    }

    // ...and give them back if the totem was used (vanilla regen/absorption/fire res still apply).
    @Inject(method = {"tryUseDeathProtector", "tryUseTotem"}, at = @At("RETURN"), require = 0)
    private void scriptedsmp$after(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        List<StatusEffectInstance> snap = scriptedsmp$snapshot;
        scriptedsmp$snapshot = null;
        if (snap == null || !cir.getReturnValueZ()) return;
        LivingEntity self = (LivingEntity) (Object) this;
        for (StatusEffectInstance e : snap) self.addStatusEffect(e);
    }
}
