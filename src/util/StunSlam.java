package vexbot.util;

import net.minecraft.class_1309;
import net.minecraft.class_3222;
import vexbot.compat.McCompat;
import vexbot.settings.TechniqueConfig;

public final class StunSlam {
   private int step = 0;
   private long pendingTick = -1L;
   private int targetId = -1;
   private static final int STALE_TICKS = 2;

   public StunSlam.Result tick(
      class_3222 bot, class_1309 target, int axeSlot, int maceSlot, TechniqueConfig.StunSlamVariant variant, boolean enabled, vexbot.EffectiveSettings effs
   ) {
      if (target != null && target.method_5805() && maceSlot >= 0) {
         long now = bot.method_51469().method_75260();
         if (this.step > 0 && (target.method_5628() != this.targetId || now > this.pendingTick + 2L)) {
            this.reset();
         }

         if (this.step > 0) {
            return now < this.pendingTick ? StunSlam.Result.HOLD : this.advance(bot, target, axeSlot, maceSlot, variant);
         } else if (!enabled || axeSlot < 0) {
            return StunSlam.Result.PLAIN;
         } else if (!target.method_6039()) {
            return StunSlam.Result.PLAIN;
         } else if (McCompat.invulnerableTime(target) > 10) {
            return StunSlam.Result.HOLD;
         } else if (!effs.rollStunSlamChanceOnly()) {
            return StunSlam.Result.PLAIN;
         } else if (variant == TechniqueConfig.StunSlamVariant.LEGACY_1TICK) {
            SwapEngine.syncedAttack(bot, axeSlot, target);
            SwapEngine.syncedAttack(bot, maceSlot, target);
            this.reset();
            return StunSlam.Result.SMASHED;
         } else {
            SwapEngine.syncedAttack(bot, axeSlot, target);
            this.targetId = target.method_5628();
            if (variant == TechniqueConfig.StunSlamVariant.OPTIMAL) {
               InventoryUtils.select(bot.method_31548(), maceSlot);
               this.step = 1;
               this.pendingTick = now + 1L;
            } else {
               this.step = 1;
               this.pendingTick = now + 2L;
            }

            return StunSlam.Result.HOLD;
         }
      } else {
         this.reset();
         return StunSlam.Result.PLAIN;
      }
   }

   private StunSlam.Result advance(class_3222 bot, class_1309 target, int axeSlot, int maceSlot, TechniqueConfig.StunSlamVariant variant) {
      long now = bot.method_51469().method_75260();
      if (variant == TechniqueConfig.StunSlamVariant.OPTIMAL) {
         this.reset();
         if (!bot.method_24828() && !(bot.field_6017 <= 1.5)) {
            SwapEngine.syncedAttack(bot, maceSlot, target);
            return StunSlam.Result.SMASHED;
         } else {
            return StunSlam.Result.PLAIN;
         }
      } else {
         switch (this.step) {
            case 1:
               InventoryUtils.select(bot.method_31548(), maceSlot);
               EquipmentSync.syncNow(bot);
               this.step = 2;
               this.pendingTick = now + 1L;
               return StunSlam.Result.HOLD;
            default:
               this.reset();
               if (!bot.method_24828() && !(bot.field_6017 <= 1.5)) {
                  SwapEngine.syncedAttack(bot, maceSlot, target);
                  return StunSlam.Result.SMASHED;
               } else {
                  return StunSlam.Result.PLAIN;
               }
         }
      }
   }

   public boolean isRunning() {
      return this.step > 0;
   }

   public void reset() {
      this.step = 0;
      this.pendingTick = -1L;
      this.targetId = -1;
   }

   public static enum Result {
      HOLD,
      SMASHED,
      PLAIN;
   }
}
