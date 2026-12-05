package vexbot.fakeplayer.mixin;

import net.minecraft.class_2985;
import net.minecraft.class_2989;
import net.minecraft.class_3222;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vexbot.fakeplayer.bot.BotPlayer;

@Mixin({class_2985.class})
public abstract class PlayerAdvancementsMixin {
   @Shadow
   private class_3222 field_13391;

   @Inject(
      method = {"method_12889(Lnet/minecraft/class_2989;)V"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void vexbot$skipBotListeners(class_2989 manager, CallbackInfo ci) {
      if (!vexbot.BotSettings.botAdvancements && this.field_13391 instanceof BotPlayer) {
         ci.cancel();
      }
   }
}
