package vexbot.fakeplayer.mixin;

import net.minecraft.class_2535;
import net.minecraft.class_2889;
import net.minecraft.class_3246;
import net.minecraft.class_8592;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vexbot.voice.JoinAddresses;

@Mixin({class_3246.class})
public abstract class HandshakeAddressMixin {
   @Shadow
   @Final
   private class_2535 field_14153;

   @Inject(
      method = {"method_12576"},
      at = {@At("HEAD")}
   )
   private void vexbot$rememberAddress(class_2889 packet, CallbackInfo ci) {
      if (packet.comp_1566() != class_8592.field_44974) {
         JoinAddresses.remember(this.field_14153.method_10755(), packet.comp_1564(), packet.comp_1565());
      }
   }
}
