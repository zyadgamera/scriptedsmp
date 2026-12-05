package vexbot.fakeplayer.mixin;

import net.minecraft.class_10255;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vexbot.fakeplayer.bot.BotPlayer;
import vexbot.fakeplayer.bot.BotPlayerActionPack;
import vexbot.fakeplayer.bot.connection.ServerPlayerInterface;

@Mixin({class_10255.class})
public abstract class AbstractBoatMixin {
   @Shadow
   @Nullable
   public abstract class_1309 method_5642();

   @Shadow
   public abstract void method_64487(boolean var1, boolean var2, boolean var3, boolean var4);

   @Invoker("method_64482")
   abstract void invokeControlBoat();

   @Inject(
      method = {"method_5773"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_10255;method_64481()V",
         shift = Shift.AFTER
      )}
   )
   private void botControlBoat(CallbackInfo ci) {
      if (!((class_1297)this).method_73183().method_8608()) {
         if (this.method_5642() instanceof BotPlayer botPlayer) {
            BotPlayerActionPack ap = ((ServerPlayerInterface)botPlayer).getActionPack();
            float forward = ap.getForward();
            float strafing = ap.getStrafing();
            this.method_64487(strafing > 0.0F, strafing < 0.0F, forward > 0.0F, forward < 0.0F);
            this.invokeControlBoat();
         }
      }
   }
}
