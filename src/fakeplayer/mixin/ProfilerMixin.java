package vexbot.fakeplayer.mixin;

import net.minecraft.class_10209;
import net.minecraft.class_3695;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vexbot.util.MainThreadProfiler;

@Mixin({class_10209.class})
public abstract class ProfilerMixin {
   @Shadow
   @Final
   private static ThreadLocal<class_3695> field_54216;

   @Inject(
      method = {"method_64149"},
      at = {@At("TAIL")},
      require = 0
   )
   private static void vexbot$started(class_3695 filler, CallbackInfo ci) {
      MainThreadProfiler.started(field_54216.get());
   }

   @Inject(
      method = {"method_64148"},
      at = {@At("HEAD")},
      require = 0
   )
   private static void vexbot$stopped(CallbackInfo ci) {
      MainThreadProfiler.stopped();
   }
}
