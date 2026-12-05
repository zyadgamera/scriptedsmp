package vexbot.mixin;

import net.minecraft.class_2735;
import net.minecraft.class_2868;
import net.minecraft.class_2879;
import net.minecraft.class_3222;
import net.minecraft.class_3244;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vexbot.platform.FabricPlatform;

@Mixin({class_3244.class})
public abstract class PanelPacketMixin {
   @Shadow
   public class_3222 field_14140;

   @Inject(
      method = {"method_12052"},
      at = {@At("HEAD")}
   )
   private void vexbot$panelSwing(class_2879 packet, CallbackInfo ci) {
      if (!FabricPlatform.INTERCEPTORS.isEmpty() && this.field_14140.method_51469().method_8503().method_18854()) {
         FabricPlatform.fireSwing(this.field_14140);
      }
   }

   @Inject(
      method = {"method_12056"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void vexbot$panelScroll(class_2868 packet, CallbackInfo ci) {
      if (!FabricPlatform.INTERCEPTORS.isEmpty() && this.field_14140.method_51469().method_8503().method_18854()) {
         int from = this.field_14140.method_31548().method_67532();
         int to = packet.method_12442();
         if (from != to && to >= 0 && to <= 8) {
            if (FabricPlatform.fireHotbar(this.field_14140, from, to)) {
               this.field_14140.field_13987.method_14364(new class_2735(from));
               ci.cancel();
            }
         }
      }
   }
}
