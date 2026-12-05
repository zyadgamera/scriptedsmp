package vexbot.bot.ai;

import net.minecraft.class_1268;
import net.minecraft.class_1309;
import net.minecraft.class_1322;
import net.minecraft.class_1324;
import net.minecraft.class_1657;
import net.minecraft.class_243;
import net.minecraft.class_2960;
import net.minecraft.class_3222;
import net.minecraft.class_5134;
import net.minecraft.class_1322.class_1323;

public final class ShieldController {
   private static final int PREDICT_LEAD_TICKS = 5;
   private static final int PREDICT_HOLD_TICKS = 10;
   private static final float MIN_BLOCK_CHARGE = 0.5F;
   private static final int MAX_BLOCK_TICKS = 40;
   private static final int REBLOCK_COOLDOWN = 2;
   private static final double SHIELD_RANGE = 4.5;
   private static final double RUSH_RANGE = 3.8;
   private static final double APPROACH_DOT = 0.8;
   private static final double APPROACH_MIN_SPEED = 0.12;
   private static final double APPROACH_RAISE_RANGE = 6.0;
   private static final int APPROACH_SUSTAIN = 2;
   private static final class_2960 SPEED_ID = class_2960.method_60656("vexbot_shield_slow");
   private static final double SPEED_REDUCTION = -0.7;
   private final class_3222 bot;
   private boolean isBlocking = false;
   private int blockTicks = 0;
   private int cooldown = 0;
   private float prevTargCharge = 0.0F;
   private int predictHoldTicks = 0;
   private int blockhitTicksLeft = 0;
   private int blockhitRequested = 0;
   private boolean blockhitPunishPending = false;
   private static final int BLOCKHIT_MIN_HOLD = 14;
   private int approachTicks = 0;
   private int baitTicksLeft = 0;
   private boolean sacrifice = false;
   private static final int SACRIFICE_MAX_TICKS = 100;

   public ShieldController(class_3222 bot) {
      this.bot = bot;
   }

   public void tick(class_1309 target, boolean shieldInOffhand) {
      if (shieldInOffhand && target != null) {
         if (this.bot.method_7357().method_7904(this.bot.method_6079())) {
            if (this.isBlocking) {
               this.stopBlocking();
            }

            this.clearTransientWindows();
         } else if (this.cooldown > 0) {
            this.cooldown--;
            if (this.isBlocking) {
               this.stopBlocking();
            }
         } else {
            double dist = this.bot.method_5739(target);
            float botCharge = this.bot.method_7261(0.0F);
            float targCharge = target instanceof class_1657 p ? p.method_7261(0.0F) : 1.0F;
            boolean wantBlock = this.shouldBlock(dist, botCharge, targCharge, target);
            if (this.baitTicksLeft > 0) {
               this.baitTicksLeft--;
               wantBlock = true;
            }

            if (this.sacrifice) {
               wantBlock = true;
            }

            if (wantBlock) {
               if (!this.isBlocking) {
                  this.startBlocking();
               } else if (!this.bot.method_6115()) {
                  this.bot.method_6019(class_1268.field_5810);
                  this.applySpeedPenalty();
               }
            } else if (this.isBlocking) {
               this.stopBlocking();
            }

            if (this.isBlocking) {
               this.blockTicks++;
               if (this.blockTicks >= (this.sacrifice ? 100 : 40)) {
                  this.stopBlocking();
                  this.cooldown = 2;
               }
            }
         }
      } else {
         if (this.isBlocking) {
            this.stopBlocking();
         }

         this.clearTransientWindows();
      }
   }

   public void reset() {
      if (this.isBlocking) {
         this.stopBlocking();
      }

      this.cooldown = 0;
      this.blockhitTicksLeft = 0;
      this.blockhitPunishPending = false;
      this.predictHoldTicks = 0;
      this.approachTicks = 0;
      this.baitTicksLeft = 0;
      this.sacrifice = false;
   }

   private void clearTransientWindows() {
      this.blockhitTicksLeft = 0;
      this.blockhitPunishPending = false;
      this.baitTicksLeft = 0;
      this.predictHoldTicks = 0;
      this.approachTicks = 0;
   }

   public boolean isBlocking() {
      return this.isBlocking;
   }

   public float getPrevTargetCharge() {
      return this.prevTargCharge;
   }

   public void requestBlockhit(int ticks) {
      this.blockhitTicksLeft = ticks;
      this.blockhitRequested = ticks;
   }

   public void requestBait(int ticks) {
      if (this.cooldown == 0) {
         this.baitTicksLeft = ticks;
      }
   }

   public void setSacrifice(boolean on) {
      this.sacrifice = on;
   }

   private boolean shouldBlock(double dist, float botCharge, float targCharge, class_1309 target) {
      float chargeVel = targCharge - this.prevTargCharge;
      this.prevTargCharge = targCharge;
      class_243 tv = target.method_60478();
      double hs = Math.sqrt(tv.field_1352 * tv.field_1352 + tv.field_1350 * tv.field_1350);
      double tx = this.bot.method_23317() - target.method_23317();
      double tz = this.bot.method_23321() - target.method_23321();
      double td = Math.sqrt(tx * tx + tz * tz);
      boolean towardUs = hs >= 0.12 && td > 0.001 && (tv.field_1352 * tx + tv.field_1350 * tz) / (hs * td) >= 0.8;
      this.approachTicks = towardUs ? this.approachTicks + 1 : 0;
      if (this.blockhitTicksLeft > 0) {
         if (chargeVel <= -0.4F && dist <= 3.5) {
            this.blockhitPunishPending = true;
         }

         if (this.blockhitPunishPending && botCharge >= 0.95F) {
            this.blockhitTicksLeft = 0;
            this.blockhitPunishPending = false;
            return false;
         } else {
            int held = this.blockhitRequested - this.blockhitTicksLeft;
            if (held >= 14 && botCharge >= 0.95F) {
               this.blockhitTicksLeft = 0;
               this.blockhitPunishPending = false;
               return false;
            } else {
               this.blockhitTicksLeft--;
               return true;
            }
         }
      } else {
         this.blockhitPunishPending = false;
         if (botCharge >= 0.95F) {
            return false;
         } else if (dist <= 6.0 && this.approachTicks >= 2) {
            this.predictHoldTicks = 10;
            return true;
         } else if (dist > 4.5) {
            return false;
         } else if (this.predictHoldTicks > 0) {
            this.predictHoldTicks--;
            return true;
         } else if (target.method_6039()) {
            return true;
         } else {
            if (targCharge >= 0.5F && chargeVel > 0.001F) {
               float remaining = (1.0F - targCharge) / chargeVel;
               if (remaining <= 5.0F) {
                  this.predictHoldTicks = 10;
                  return true;
               }
            }

            return dist <= 3.8 && target instanceof class_1657 p && p.method_5624() ? true : targCharge >= 0.85F;
         }
      }
   }

   private void startBlocking() {
      if (!this.bot.method_6115()) {
         this.isBlocking = true;
         this.blockTicks = 0;
         this.bot.method_6019(class_1268.field_5810);
         this.applySpeedPenalty();
      }
   }

   private void stopBlocking() {
      this.isBlocking = false;
      this.blockTicks = 0;
      if (this.bot.method_6115() && this.bot.method_6058() == class_1268.field_5810) {
         this.bot.method_6021();
      }

      this.removeSpeedPenalty();
   }

   private void applySpeedPenalty() {
      class_1324 attr = this.bot.method_5996(class_5134.field_23719);
      if (attr != null) {
         attr.method_6200(SPEED_ID);
         attr.method_55696(new class_1322(SPEED_ID, -0.7, class_1323.field_6331));
      }
   }

   private void removeSpeedPenalty() {
      class_1324 attr = this.bot.method_5996(class_5134.field_23719);
      if (attr != null) {
         attr.method_6200(SPEED_ID);
      }
   }
}
