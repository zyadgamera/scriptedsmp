package vexbot.fakeplayer.mixin;

import net.minecraft.class_11179;
import net.minecraft.class_11212;
import net.minecraft.class_3222;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vexbot.util.BotIdentity;

@Mixin({class_11179.class})
public abstract class ServerWaypointManagerMixin {
   @Shadow
   public abstract void method_70646(class_11212 var1);

   @Inject(
      method = {"method_70639"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void vexbot$botTransmitsOnly(class_3222 player, CallbackInfo ci) {
      if (BotIdentity.isBot(player)) {
         if (player.method_70674()) {
            this.method_70646(player);
         }

         ci.cancel();
      }
   }

   @Inject(
      method = {"method_70648"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void vexbot$botReceivesNothing(class_3222 player, CallbackInfo ci) {
      if (BotIdentity.isBot(player)) {
         ci.cancel();
      }
   }
}
