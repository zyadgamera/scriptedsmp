package vexbot.fakeplayer.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.class_1297;
import net.minecraft.class_1299;
import net.minecraft.class_1309;
import net.minecraft.class_1937;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vexbot.fakeplayer.bot.BotPlayer;

@Mixin({class_1297.class})
public abstract class EntityMixin {
   @Shadow
   private class_1937 field_6002;
   @Unique
   @Final
   private final class_1297 self = (class_1297)this;

   @Shadow
   @Nullable
   public abstract class_1309 method_5642();

   @Inject(
      method = {"method_66247"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void isBotPlayer(CallbackInfoReturnable<Boolean> cir) {
      if (this instanceof BotPlayer || this.method_5642() instanceof BotPlayer) {
         cir.setReturnValue(!this.field_6002.method_8608());
      }
   }

   @Inject(
      method = {"method_5793"},
      at = {@At("TAIL")}
   )
   private void removePassengerForce(class_1297 passenger, CallbackInfo ci) {
   }

   @Inject(
      method = {"method_5627"},
      at = {@At("TAIL")}
   )
   private void addPassengerForce(class_1297 passenger, CallbackInfo ci) {
   }

   @WrapOperation(
      method = {"method_5873(Lnet/minecraft/class_1297;ZZ)Z"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_1299;method_5893()Z"
      )}
   )
   private boolean allowPlayerRiding(class_1299<?> type, Operation<Boolean> original) {
      return (Boolean)original.call(new Object[]{type});
   }
}
