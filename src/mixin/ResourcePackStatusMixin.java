package vexbot.mixin;

import net.minecraft.class_2856;
import net.minecraft.class_3244;
import net.minecraft.class_8609;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vexbot.gui.menu.MenuPack;

@Mixin({class_8609.class})
public abstract class ResourcePackStatusMixin {
   @Inject(
      method = {"method_52395"},
      at = {@At("HEAD")}
   )
   private void vexbot$packStatus(class_2856 packet, CallbackInfo ci) {
      if (this instanceof class_3244 game && game.field_14140 != null) {
         MenuPack.onPackStatus(packet.comp_2163(), game.field_14140, packet.comp_2164().name());
      }
   }
}
