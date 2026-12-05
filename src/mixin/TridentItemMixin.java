package vexbot.mixin;

import net.minecraft.class_1268;
import net.minecraft.class_1269;
import net.minecraft.class_1657;
import net.minecraft.class_1799;
import net.minecraft.class_1835;
import net.minecraft.class_1890;
import net.minecraft.class_1937;
import net.minecraft.class_3222;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vexbot.compat.McCompat;

@Mixin({class_1835.class})
public abstract class TridentItemMixin {
   @Inject(
      method = {"method_7836"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void vexbot_allowDryCharge(class_1937 level, class_1657 user, class_1268 hand, CallbackInfoReturnable<class_1269> cir) {
      if (!user.method_5721()) {
         if (vexbot_riptideAllowed(user)) {
            class_1799 stack = user.method_5998(hand);
            if (!stack.method_63692()) {
               if (!(class_1890.method_60123(stack, user) <= 0.0F)) {
                  user.method_6019(hand);
                  cir.setReturnValue(level.method_8608() ? class_1269.field_5812 : class_1269.field_21466);
               }
            }
         }
      }
   }

   @Redirect(
      method = {"method_7840"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_1657;method_5721()Z"
      )
   )
   private boolean vexbot_allowDryLaunch(class_1657 player) {
      return player.method_5721() || vexbot_riptideAllowed(player);
   }

   @Unique
   private static boolean vexbot_riptideAllowed(class_1657 player) {
      if (player instanceof class_3222 sp && McCompat.tags(sp).contains("vexbot")) {
         return vexbot.EffectiveSettings.of(sp.method_5477().getString()).riptideAnywhere();
      } else {
         return vexbot.VexBot.SERVER == null ? false : vexbot.BotSettings.riptideAnywhere;
      }
   }
}
