package vexbot.mixin;

import net.minecraft.class_757;
import net.minecraft.class_9779;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vexbot.client.BotPovOffscreen;

@Mixin({class_757.class})
public class GameRendererMixin {
   @Inject(
      method = {"method_3192(Lnet/minecraft/class_9779;Z)V"},
      at = {@At("TAIL")}
   )
   private void vexbot$afterFrame(class_9779 delta, boolean renderLevel, CallbackInfo ci) {
      BotPovOffscreen.onFrameEnd(delta, renderLevel);
   }

   @Inject(
      method = {"method_3172(FZLorg/joml/Matrix4f;)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void vexbot$skipHandForPov(float partialTick, boolean detached, Matrix4f matrix, CallbackInfo ci) {
      if (BotPovOffscreen.rendering) {
         ci.cancel();
      }
   }
}
