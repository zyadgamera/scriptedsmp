package vexbot.fakeplayer.mixin;

import net.minecraft.class_1923;
import net.minecraft.class_3222;
import net.minecraft.class_3898;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vexbot.util.BotIdentity;

@Mixin({class_3898.class})
public abstract class ChunkMapSpawnMixin {
   @Inject(
      method = {"method_38782"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void vexbot$botsSpawnNothing(class_3222 player, class_1923 pos, CallbackInfoReturnable<Boolean> cir) {
      if (!vexbot.BotSettings.botSpawnMobs && BotIdentity.isBot(player)) {
         cir.setReturnValue(false);
      }
   }
}
