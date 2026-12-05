package vexbot.mixin;

import net.minecraft.class_342;
import net.minecraft.class_3544;
import net.minecraft.class_408;
import org.apache.commons.lang3.StringUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({class_408.class})
public abstract class ChatScreenMixin {
   @Shadow
   protected class_342 field_2382;
   private static final int VEXBOT_CHAT_LIMIT = 32500;

   @Inject(
      method = {"method_25426"},
      at = {@At("TAIL")}
   )
   private void vexbot$raiseInputLimit(CallbackInfo ci) {
      if (this.field_2382 != null) {
         this.field_2382.method_1880(32500);
      }
   }

   @Redirect(
      method = {"method_44056"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_408;method_44054(Ljava/lang/String;)Ljava/lang/String;"
      )
   )
   private String vexbot$allowLongCommands(class_408 self, String message) {
      String normalized = StringUtils.normalizeSpace(message.trim());
      return normalized.startsWith("/") ? normalized : class_3544.method_43681(normalized);
   }
}
