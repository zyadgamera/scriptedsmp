package vexbot.fakeplayer.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_10592;
import net.minecraft.class_1923;
import net.minecraft.class_3194;
import net.minecraft.class_3204;
import net.minecraft.class_3222;
import net.minecraft.class_3228;
import net.minecraft.class_3230;
import net.minecraft.class_8563;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import vexbot.util.BotIdentity;

@Mixin({class_3204.class})
public abstract class DistanceManagerBotSimMixin {
   @WrapOperation(
      method = {"method_14048"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_10592;method_66357(Lnet/minecraft/class_3228;Lnet/minecraft/class_1923;)V"
      )},
      require = 0
   )
   private void vexbot$botTicket(class_10592 storage, class_3228 ticket, class_1923 pos, Operation<Void> original, @Local(argsOnly = true) class_3222 player) {
      int d = vexbot.BotSettings.botSimulationDistance;
      if (d > 0 && ticket.method_14281() == class_3230.field_55600 && BotIdentity.isBot(player)) {
         int botLevel = Math.max(0, class_8563.method_51828(class_3194.field_13877) - d);
         if (botLevel > ticket.method_14283()) {
            ticket = new class_3228(class_3230.field_55600, botLevel);
         }
      }

      original.call(new Object[]{storage, ticket, pos});
   }

   @WrapOperation(
      method = {"method_14051"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_10592;method_66372(Lnet/minecraft/class_3228;Lnet/minecraft/class_1923;)V"
      )},
      require = 0
   )
   private void vexbot$dropAllLevels(class_10592 storage, class_3228 ticket, class_1923 pos, Operation<Void> original, @Local long chunk) {
      original.call(new Object[]{storage, ticket, pos});
      if (ticket.method_14281() == class_3230.field_55600) {
         List<class_3228> left = null;

         for (class_3228 t : storage.method_66352(chunk)) {
            if (t.method_14281() == class_3230.field_55600) {
               if (left == null) {
                  left = new ArrayList<>(2);
               }

               left.add(t);
            }
         }

         if (left != null) {
            for (class_3228 tx : left) {
               original.call(new Object[]{storage, tx, pos});
            }
         }
      }
   }
}
