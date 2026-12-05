package vexbot.fakeplayer.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Iterator;
import java.util.List;
import net.minecraft.class_1282;
import net.minecraft.class_1297;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_9892;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vexbot.fakeplayer.FakePlayerSettings;
import vexbot.fakeplayer.bot.BotPlayer;
import vexbot.util.ExplosionRules;

@Mixin({class_9892.class})
public class ServerExplosionMixin {
   @Shadow
   @Final
   private class_1282 field_52626;

   @Inject(
      method = {"method_61735"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void explodeWithoutFire(List<class_2338> list, CallbackInfo ci) {
      if (!this.vexbot$blocksAllowed()) {
         ci.cancel();
      }
   }

   @Inject(
      method = {"method_61732"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void vexbot$doBlockExplosion(List<class_2338> list, CallbackInfo ci) {
      if (!this.vexbot$blocksAllowed()) {
         ci.cancel();
      }
   }

   @Unique
   private boolean vexbot$blocksAllowed() {
      class_9892 e = (class_9892)this;
      return ExplosionRules.blocksAllowed(e.method_64504(), e.method_55109(), e.method_46406(), e.method_8347(), this.field_52626);
   }

   @ModifyVariable(
      method = {"method_61737"},
      at = @At("STORE"),
      ordinal = 0,
      require = 0,
      expect = 0
   )
   private List<class_2338> filterExplodedStuff(List<class_2338> list) {
      FakePlayerSettings.ExplosionNoDmgMode mode = FakePlayerSettings.explosionNoBlockDamage;
      if (!mode.enabled()) {
         return list;
      } else {
         Iterator<class_2338> i = list.iterator();
         class_9892 explosion = (class_9892)this;

         while (i.hasNext()) {
            class_2338 pos = i.next();
            class_2680 state = explosion.method_64504().method_8320(pos);

            boolean remove = switch (mode) {
               case TRUE -> !state.method_26215() && state.method_26204() != class_2246.field_10036;
               case MOST -> removeOnMost(state, explosion, pos);
               default -> false;
            };
            if (remove) {
               i.remove();
            }
         }

         return list;
      }
   }

   @WrapOperation(
      method = {"method_61741"},
      require = 0,
      expect = 0,
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_1297;method_60491(Lnet/minecraft/class_243;)V"
      )}
   )
   private void explosionKBPing(class_1297 entity, class_243 vec3, Operation<Void> original) {
      if (entity instanceof BotPlayer botPlayer) {
         botPlayer.delayedExplosionKB(vec3);
      } else {
         original.call(new Object[]{entity, vec3});
      }
   }

   @Unique
   private static boolean removeOnMost(class_2680 state, class_9892 explosion, class_2338 pos) {
      if (state.method_26219()) {
         return true;
      } else {
         return state.method_26204() != class_2246.field_10171 && state.method_26204() != class_2246.field_10343
            ? !state.method_26220(explosion.method_64504(), pos).method_1110()
            : false;
      }
   }
}
