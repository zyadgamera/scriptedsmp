package vexbot.fakeplayer.mixin;

import net.minecraft.class_3222;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vexbot.fakeplayer.bot.BotPlayer;

@Mixin(
   targets = {"net/minecraft/class_3898$class_3208"}
)
public abstract class TrackedEntityMixin {
   @Inject(
      method = {"method_18736"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void vexbot$botsViewNothing(class_3222 player, CallbackInfo ci) {
      if (player instanceof BotPlayer) {
         ci.cancel();
      }
   }
}
