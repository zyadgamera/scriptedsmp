package vexbot.fakeplayer.mixin;

import net.minecraft.class_2561;
import net.minecraft.class_3324;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vexbot.fakeplayer.bot.BotPlayer;

@Mixin({class_3324.class})
public abstract class PlayerListJoinMessageMixin {
   @Inject(
      method = {"method_43514(Lnet/minecraft/class_2561;Z)V"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void vexbot$silentBotJoin(class_2561 message, boolean overlay, CallbackInfo ci) {
      if (vexbot.BotSettings.silentCommands && BotPlayer.isAnyBotJoining()) {
         ci.cancel();
      }
   }
}
