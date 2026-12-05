package vexbot.fakeplayer.mixin;

import net.minecraft.class_2170;
import net.minecraft.class_3222;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vexbot.fakeplayer.bot.BotPlayer;

@Mixin({class_2170.class})
public abstract class CommandsMixin {
   @Inject(
      method = {"method_9241"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void vexbot$noTreeForBots(class_3222 player, CallbackInfo ci) {
      if (player instanceof BotPlayer) {
         ci.cancel();
      }
   }
}
