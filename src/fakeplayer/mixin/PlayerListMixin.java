package vexbot.fakeplayer.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.class_2535;
import net.minecraft.class_3222;
import net.minecraft.class_3244;
import net.minecraft.class_3324;
import net.minecraft.class_8792;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vexbot.fakeplayer.bot.BotPlayer;
import vexbot.fakeplayer.bot.connection.BotPlayerNetHandler;

@Mixin({class_3324.class})
public abstract class PlayerListMixin {
   @Shadow
   @Final
   private MinecraftServer field_14360;

   @Inject(
      method = {"method_14570"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_3222;method_51469()Lnet/minecraft/class_3218;"
      )}
   )
   private void fixStartingPos(class_2535 connection, class_3222 serverPlayer, class_8792 commonListenerCookie, CallbackInfo ci) {
      if (serverPlayer instanceof BotPlayer) {
         ((BotPlayer)serverPlayer).fixStartingPosition.run();
      }
   }

   @WrapOperation(
      method = {"method_14570"},
      require = 0,
      expect = 0,
      at = {@At(
         value = "NEW",
         target = "(Lnet/minecraft/server/MinecraftServer;Lnet/minecraft/class_2535;Lnet/minecraft/class_3222;Lnet/minecraft/class_8792;)Lnet/minecraft/class_3244;"
      )}
   )
   private class_3244 replaceNetworkHandler(MinecraftServer server, class_2535 connection, class_3222 player, class_8792 cookie, Operation<class_3244> original) {
      return (class_3244)(player instanceof BotPlayer bot
         ? new BotPlayerNetHandler(this.field_14360, connection, bot, cookie)
         : (class_3244)original.call(new Object[]{server, connection, player, cookie}));
   }
}
