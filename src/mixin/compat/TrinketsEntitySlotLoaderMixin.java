package vexbot.mixin.compat;

import net.minecraft.class_3222;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vexbot.fakeplayer.bot.BotPlayer;

@Pseudo
@Mixin(
   targets = {"dev/emi/trinkets/data/EntitySlotLoader"}
)
public class TrinketsEntitySlotLoaderMixin {
   @Inject(
      method = {"sync"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void vexbot$skipSyncForBotPlayer(class_3222 player, CallbackInfo ci) {
      if (player instanceof BotPlayer) {
         ci.cancel();
      }
   }
}
