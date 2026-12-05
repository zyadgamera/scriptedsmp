package vexbot.fakeplayer.mixin;

import net.minecraft.class_1297;
import net.minecraft.class_2487;
import net.minecraft.class_3169;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({class_3169.class})
public class EntityDataAccessorMixin {
   @Shadow
   @Final
   private class_1297 field_13801;

   @Inject(
      method = {"method_13880"},
      at = {@At("HEAD")},
      cancellable = true
   )
   void allowPlayerNbtSet(class_2487 compoundTag, CallbackInfo ci) {
   }
}
