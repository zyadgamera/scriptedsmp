package vexbot.fakeplayer.mixin;

import net.minecraft.class_1676;
import net.minecraft.class_243;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({class_1676.class})
public abstract class ProjectileMixin {
   @Inject(
      method = {"method_58645(DDDFF)Lnet/minecraft/class_243;"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void noProjectileRandomness(double dirX, double dirY, double dirZ, float velocity, float inaccuracy, CallbackInfoReturnable<class_243> cir) {
   }
}
