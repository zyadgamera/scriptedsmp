package vexbot.fakeplayer.mixin;

import java.util.Random;
import java.util.function.Supplier;
import net.minecraft.class_1263;
import net.minecraft.class_1309;
import net.minecraft.class_1542;
import net.minecraft.class_1799;
import net.minecraft.class_1937;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_2680;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_9279;
import net.minecraft.class_9334;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vexbot.bot.loadout.RandomGearGenerator;

@Mixin({class_2248.class})
public abstract class BlockMixin {
   @Inject(
      method = {"method_9567"},
      at = {@At("TAIL")}
   )
   private void vexbot$fillRandomLootChest(class_1937 level, class_2338 pos, class_2680 state, class_1309 placer, class_1799 stack, CallbackInfo ci) {
      if (!level.method_8608() && !stack.method_7960()) {
         class_9279 data = (class_9279)stack.method_58694(class_9334.field_49628);
         if (data != null && data.method_57461().method_68566("VexBotLootChest", false)) {
            if (level.method_8321(pos) instanceof class_1263 container) {
               RandomGearGenerator.populateFfaChest(container, level.method_30349(), vexbot.BotSettings.randomChestLootConfig, new Random());
               if (placer instanceof class_3222 sp && !sp.method_68878()) {
                  sp.method_31548().method_7394(RandomGearGenerator.makeLootChestItem());
                  sp.field_7512.method_7623();
               }
            }
         }
      }
   }

   @Inject(
      method = {"method_36993(Lnet/minecraft/class_1937;Ljava/util/function/Supplier;Lnet/minecraft/class_1799;)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void forceShulkerDrop(class_1937 level, Supplier<class_1542> supplier, class_1799 itemStack, CallbackInfo ci) {
      if (!(level instanceof class_3218 serverLevel)) {
         ;
      }
   }
}
