package vexbot.fakeplayer.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.class_3215;
import net.minecraft.class_3695;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import vexbot.util.MainThreadProfiler;

@Mixin(
   value = {class_3215.class},
   priority = 1001
)
public abstract class ServerChunkCacheProfilerMixin {
   @WrapOperation(
      method = {"method_12121(IILnet/minecraft/class_2806;Z)Lnet/minecraft/class_2791;", "method_21730"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_10209;method_64146()Lnet/minecraft/class_3695;"
      )},
      require = 0
   )
   private class_3695 vexbot$cachedProfiler(Operation<class_3695> original) {
      class_3695 p = MainThreadProfiler.current();
      return p != null ? p : (class_3695)original.call(new Object[0]);
   }
}
