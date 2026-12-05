package vexbot.mixin;

import net.minecraft.class_1269;
import net.minecraft.class_1747;
import net.minecraft.class_1750;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vexbot.fakeplayer.bot.BotPlayer;
import vexbot.stats.Stats;

@Mixin({class_1747.class})
public abstract class StatsBlockItemMixin {
   @Inject(
      method = {"method_7712"},
      at = {@At("RETURN")},
      require = 0
   )
   private void vexbot$statsPlaced(class_1750 context, CallbackInfoReturnable<class_1269> cir) {
      if (Stats.enabled()) {
         if (context.method_8036() instanceof BotPlayer && cir.getReturnValue() != null && ((class_1269)cir.getReturnValue()).method_23665()) {
            Stats.inc("blocks_placed");
         }
      }
   }
}
