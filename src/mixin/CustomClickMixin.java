package vexbot.mixin;

import net.minecraft.class_11411;
import net.minecraft.class_2487;
import net.minecraft.class_2520;
import net.minecraft.class_3222;
import net.minecraft.class_3244;
import net.minecraft.class_8609;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vexbot.dialog.SettingsDialog;

@Mixin({class_8609.class})
public abstract class CustomClickMixin {
   @Inject(
      method = {"method_71953"},
      at = {@At("RETURN")}
   )
   private void vexbot$customClick(class_11411 packet, CallbackInfo ci) {
      if (SettingsDialog.CHANNEL.equals(packet.comp_4294())) {
         if (this instanceof class_3244 game && game.field_14140 != null) {
            class_2520 payload = (class_2520)packet.comp_4295().orElse(null);
            if (payload instanceof class_2487 tag) {
               class_3222 player = game.field_14140;
               MinecraftServer server = player.method_51469().method_8503();
               if (server != null) {
                  server.execute(() -> SettingsDialog.onSubmit(player, new SettingsDialog.Response() {
                     @Override
                     public Boolean bool(String key) {
                        return tag.method_10545(key) ? tag.method_68566(key, false) : null;
                     }

                     @Override
                     public String text(String key) {
                        return tag.method_68564(key, null);
                     }
                  }));
               }
            }
         }
      }
   }
}
