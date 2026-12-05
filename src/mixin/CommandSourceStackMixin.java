package vexbot.mixin;

import java.util.function.Supplier;
import net.minecraft.class_2168;
import net.minecraft.class_2561;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({class_2168.class})
public class CommandSourceStackMixin {
   @Inject(
      method = {"method_9226"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void vexbot$silentSuccess(Supplier<class_2561> supplier, boolean broadcastToOps, CallbackInfo ci) {
      if (vexbot.BotSettings.silentCommands && supplier != null) {
         class_2561 msg = supplier.get();
         if (msg != null && msg.getString().contains("[VexBot]")) {
            ci.cancel();
         }
      }
   }
}
