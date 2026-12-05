package vexbot.mixin;

import net.minecraft.class_2561;
import net.minecraft.class_4008;
import net.minecraft.class_8519;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({class_4008.class})
public class SplashManagerMixin {
   @Inject(
      method = {"method_18174"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void vexbot$customSplash(CallbackInfoReturnable<class_8519> cir) {
      if (Math.random() < 0.15) {
         cir.setReturnValue(new class_8519(class_2561.method_43470("VexBot - Made by Vortexal2")));
      }
   }
}
