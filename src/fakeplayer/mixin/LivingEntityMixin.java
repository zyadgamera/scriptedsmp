package vexbot.fakeplayer.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.class_10707;
import net.minecraft.class_1282;
import net.minecraft.class_1297;
import net.minecraft.class_1299;
import net.minecraft.class_1304;
import net.minecraft.class_1309;
import net.minecraft.class_1657;
import net.minecraft.class_1799;
import net.minecraft.class_1937;
import net.minecraft.class_3218;
import net.minecraft.class_9334;
import net.minecraft.class_1304.class_1305;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vexbot.fakeplayer.FakePlayerSettings;
import vexbot.fakeplayer.bot.BotPlayer;
import vexbot.stats.Stats;

@Mixin({class_1309.class})
public abstract class LivingEntityMixin extends class_1297 {
   @Unique
   private float vexbot$statsHpBefore = -1.0F;
   @Unique
   private boolean blockedHit = false;

   @Shadow
   protected abstract float method_49484();

   protected LivingEntityMixin(class_1299<?> type, class_1937 level) {
      super(type, level);
   }

   @Inject(
      method = {"method_6078"},
      at = {@At("HEAD")}
   )
   private void vexbot$statsMobKill(class_1282 cause, CallbackInfo ci) {
      if (Stats.enabled() && !this.method_73183().method_8608()) {
         if (!(this instanceof class_1657)) {
            if (cause.method_5529() instanceof BotPlayer && cause.method_5529() != this) {
               Stats.kill(false, false);
            }
         }
      }
   }

   @Inject(
      method = {"method_20235"},
      at = {@At("HEAD")},
      require = 0
   )
   private void vexbot$statsArmorBroke(CallbackInfo ci, @Local(argsOnly = true) class_1304 slot) {
      if (Stats.enabled() && !this.method_73183().method_8608()) {
         if (slot.method_5925() == class_1305.field_6178) {
            class_1309 self = (class_1309)this;
            if (self instanceof BotPlayer) {
               Stats.inc("armor_used");
            } else if (this.vexbot$statsHpBefore >= 0.0F || self.method_6065() instanceof BotPlayer) {
               Stats.inc("armor_broken");
            }
         }
      }
   }

   @Inject(
      method = {"method_6095"},
      at = {@At("RETURN")},
      require = 0
   )
   private void vexbot$statsTotem(class_1282 source, CallbackInfoReturnable<Boolean> cir) {
      if (cir.getReturnValueZ() && Stats.enabled()) {
         if (this instanceof BotPlayer) {
            Stats.inc("totems_popped");
         } else if (source.method_5529() instanceof BotPlayer) {
            Stats.inc("totems_forced");
         }
      }
   }

   @Inject(
      method = {"method_64397"},
      at = {@At("HEAD")}
   )
   private void vexbot$statsDamageBefore(class_3218 level, class_1282 source, float amount, CallbackInfoReturnable<Boolean> cir) {
      if (Stats.enabled() && source.method_5529() instanceof BotPlayer && source.method_5529() != this) {
         class_1309 self = (class_1309)this;
         this.vexbot$statsHpBefore = self.method_6032() + self.method_6067();
      } else {
         this.vexbot$statsHpBefore = -1.0F;
      }
   }

   @Inject(
      method = {"method_64397"},
      at = {@At("RETURN")}
   )
   private void vexbot$statsDamageAfter(class_3218 level, class_1282 source, float amount, CallbackInfoReturnable<Boolean> cir) {
      if (!(this.vexbot$statsHpBefore < 0.0F)) {
         class_1309 self = (class_1309)this;
         float lost = this.vexbot$statsHpBefore - self.method_6032() - self.method_6067();
         this.vexbot$statsHpBefore = -1.0F;
         if (lost > 0.0F) {
            Stats.add("damage_dealt", Math.round(lost));
         }
      }
   }

   @Inject(
      method = {"method_18802(F)F"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void flyingAltSpeed(float slipperiness, CallbackInfoReturnable<Float> cir) {
   }

   @Inject(
      method = {"method_5822"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void canChangeDimensions(CallbackInfoReturnable<Boolean> cir) {
      if (FakePlayerSettings.isCreativeNoClipFlying(this)) {
         cir.setReturnValue(false);
      }
   }

   @Inject(
      method = {"method_62821"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void vexbot$botShieldBlock(CallbackInfoReturnable<class_1799> cir) {
      if (this instanceof BotPlayer bot && bot.method_6115()) {
         class_1799 use = bot.method_6030();
         if (use.method_57826(class_9334.field_56396)) {
            if (bot.method_7357().method_7904(use)) {
               cir.setReturnValue(null);
            } else {
               int delay = ((class_10707)use.method_58694(class_9334.field_56396)).method_67197();
               cir.setReturnValue(bot.shieldUpTicks() >= delay ? use : null);
            }
         }
      }
   }

   @WrapOperation(
      method = {"method_64397"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_1309;method_67346(Lnet/minecraft/class_3218;Lnet/minecraft/class_1282;F)F"
      )}
   )
   private float trackBlockedHit(class_1309 instance, class_3218 serverLevel, class_1282 damageSource, float damageAmount, Operation<Float> original) {
      float blockedAmount = (Float)original.call(new Object[]{instance, serverLevel, damageSource, damageAmount});
      this.blockedHit = blockedAmount > 0.0F && instance instanceof class_1657 && !(instance instanceof BotPlayer);
      return blockedAmount;
   }

   @ModifyReturnValue(
      method = {"method_64397"},
      at = {@At("RETURN")}
   )
   private boolean handleBlockedHit(boolean original) {
      if (this.blockedHit) {
         this.blockedHit = false;
         class_1309 self = (class_1309)this;
         self.field_6254 = 0;
         self.field_6235 = 0;
      }

      return original;
   }
}
