package vexbot.mixin;

import net.minecraft.class_10691;
import net.minecraft.class_1799;
import net.minecraft.class_238;
import net.minecraft.class_239;
import net.minecraft.class_243;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vexbot.i18n.VexText;
import vexbot.kit.KitManager;
import vexbot.kit.KitPotion;

@Mixin({class_10691.class})
public abstract class KitPotionSplashMixin {
   @Inject(
      method = {"method_67148"},
      at = {@At("HEAD")}
   )
   private void vexbot$kitSplash(class_3218 level, class_1799 stack, class_239 hit, CallbackInfo ci) {
      String kitName = KitPotion.getKitName(stack);
      if (kitName != null && vexbot.BotSettings.kitPotionDoSplash) {
         class_243 center = hit.method_17784();
         double r = 4.0;
         double r2 = r * r;
         class_238 box = new class_238(
            center.field_1352 - r, center.field_1351 - r, center.field_1350 - r, center.field_1352 + r, center.field_1351 + r, center.field_1350 + r
         );

         for (class_3222 p : level.method_8390(class_3222.class, box, e -> e.method_5805() && !e.method_7325() && e.method_5707(center) <= r2)) {
            if (KitManager.give(level.method_8503(), p, kitName) && !vexbot.BotSettings.silentCommands) {
               p.method_64398(VexText.literal(p, "§aKit §e" + kitName + " §asplashed onto you!"));
            }
         }
      }
   }
}
