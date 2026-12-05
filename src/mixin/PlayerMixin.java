package vexbot.mixin;

import net.minecraft.class_10707;
import net.minecraft.class_1309;
import net.minecraft.class_1799;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vexbot.compat.McCompat;

@Mixin({class_10707.class})
public abstract class PlayerMixin {
   private static final ThreadLocal<class_1309> DISABLE_ENTITY = new ThreadLocal<>();

   @Inject(
      method = {"method_67200"},
      at = {@At("HEAD")}
   )
   private void vexbot_captureDisableEntity(class_3218 level, class_1309 entity, float cooldownSeconds, class_1799 stack, CallbackInfo ci) {
      DISABLE_ENTITY.set(entity);
   }

   @Inject(
      method = {"method_67200"},
      at = {@At("TAIL")}
   )
   private void vexbot_clearDisableEntity(class_3218 level, class_1309 entity, float cooldownSeconds, class_1799 stack, CallbackInfo ci) {
      DISABLE_ENTITY.remove();
   }

   @ModifyArg(
      method = {"method_67200"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_1796;method_62835(Lnet/minecraft/class_1799;I)V"
      ),
      index = 1
   )
   private int vexbot_fastShieldCooldown(int ticks) {
      class_1309 entity = DISABLE_ENTITY.get();
      boolean fast = vexbot.BotSettings.fastShieldCooldown;
      double seconds = vexbot.BotSettings.shieldCooldown;
      if (entity instanceof class_3222 sp && McCompat.tags(sp).contains("vexbot")) {
         vexbot.EffectiveSettings s = vexbot.EffectiveSettings.of(sp.method_5477().getString());
         fast = s.fastShieldCooldown();
         seconds = s.shieldCooldown();
      }

      if (seconds >= 0.0) {
         return Math.max(1, (int)Math.round(seconds * 20.0));
      } else {
         return fast ? ticks / 2 : ticks;
      }
   }
}
