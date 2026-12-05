package vexbot.mixin;

import net.minecraft.class_2338;
import net.minecraft.class_3222;
import net.minecraft.class_3225;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vexbot.fakeplayer.bot.BotPlayer;
import vexbot.stats.Stats;

@Mixin({class_3225.class})
public abstract class StatsBlockBreakMixin {
   @Shadow
   @Final
   protected class_3222 field_14008;

   @Inject(
      method = {"method_14266"},
      at = {@At("RETURN")},
      require = 0
   )
   private void vexbot$statsMined(class_2338 pos, CallbackInfoReturnable<Boolean> cir) {
      if (cir.getReturnValueZ() && this.field_14008 instanceof BotPlayer && Stats.enabled()) {
         Stats.inc("blocks_mined");
      }
   }
}
