package vexbot.mixin;

import net.minecraft.class_1542;
import net.minecraft.class_1657;
import net.minecraft.class_3222;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vexbot.compat.McCompat;

@Mixin({class_1542.class})
public abstract class ItemPickupMixin {
   @Inject(
      method = {"method_5694"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void vexbot_blockBotPickup(class_1657 player, CallbackInfo ci) {
      if (player instanceof class_3222 bot) {
         if (McCompat.tags(bot).contains("vexbot")) {
            if (!vexbot.EffectiveSettings.of(bot.method_5477().getString()).pickupLoot()) {
               ci.cancel();
            }
         }
      }
   }
}
