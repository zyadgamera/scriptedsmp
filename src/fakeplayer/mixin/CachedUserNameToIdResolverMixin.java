package vexbot.fakeplayer.mixin;

import net.minecraft.class_3312;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vexbot.fakeplayer.bot.BotPlayer;

@Mixin({class_3312.class})
public abstract class CachedUserNameToIdResolverMixin {
   @Unique
   private static long vexbot$lastBotSave;

   @Inject(
      method = {"method_14518"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void disableSaveInSingleplayer(CallbackInfo ci) {
      if (vexbot.VexBot.SERVER != null && vexbot.VexBot.SERVER.method_3724()) {
         ci.cancel();
      } else {
         if (BotPlayer.isAnyBotJoining()) {
            long now = System.currentTimeMillis();
            if (now - vexbot$lastBotSave < 2000L) {
               ci.cancel();
               return;
            }

            vexbot$lastBotSave = now;
         }
      }
   }
}
