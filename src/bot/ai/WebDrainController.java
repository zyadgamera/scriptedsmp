package vexbot.bot.ai;

import net.minecraft.class_1268;
import net.minecraft.class_1309;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1937;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3486;
import net.minecraft.class_3610;
import vexbot.compat.McCompat;
import vexbot.fakeplayer.bot.BotPlayer;
import vexbot.util.InventoryUtils;

public final class WebDrainController {
   private static final int WATER_SCAN_R = 2;
   private static final double REACH = 4.5;
   private static final int DRAIN_COOLDOWN = 8;
   private static final int SKIP_COOLDOWN = 16;
   private final class_3222 bot;
   private int cooldown = 0;
   private int reactTicks = -1;

   public WebDrainController(class_3222 bot) {
      this.bot = bot;
   }

   public boolean tick(class_1309 target) {
      if (this.cooldown > 0) {
         this.cooldown--;
         this.reactTicks = -1;
         return false;
      } else if (target != null && target.method_5805()) {
         class_3218 es = this.bot.method_51469();
         if (es instanceof class_3218) {
            vexbot.EffectiveSettings esx = vexbot.EffectiveSettings.of(this.bot.method_5820());
            if (!esx.useWebDrain()) {
               this.reactTicks = -1;
               return false;
            } else if (!this.targetInCobweb(es, target)) {
               this.reactTicks = -1;
               return false;
            } else {
               int bucketSlot = this.findEmptyBucket();
               if (bucketSlot < 0) {
                  this.reactTicks = -1;
                  return false;
               } else {
                  class_2338 water = this.findDrainableWater(es, target);
                  if (water == null) {
                     this.reactTicks = -1;
                     return false;
                  } else {
                     if (this.reactTicks < 0) {
                        this.reactTicks = esx.difficultyParams().webDrainDelayTicks();
                     }

                     if (this.reactTicks > 0) {
                        this.reactTicks--;
                        return false;
                     } else {
                        this.reactTicks = -1;
                        if (!esx.rollWebDrain()) {
                           this.cooldown = 16;
                           return false;
                        } else {
                           this.drain(es, water, bucketSlot);
                           this.cooldown = 8;
                           return true;
                        }
                     }
                  }
               }
            }
         } else {
            this.reactTicks = -1;
            return false;
         }
      } else {
         this.reactTicks = -1;
         return false;
      }
   }

   public boolean isExecuting() {
      return this.cooldown > 0;
   }

   public void reset() {
      this.cooldown = 0;
      this.reactTicks = -1;
   }

   private boolean targetInCobweb(class_1937 level, class_1309 target) {
      if (target instanceof BotPlayer bp && !bp.stuckInBlock()) {
         return false;
      } else {
         class_2338 feet = target.method_24515();
         return level.method_8320(feet).method_27852(class_2246.field_10343) || level.method_8320(feet.method_10084()).method_27852(class_2246.field_10343);
      }
   }

   private int findEmptyBucket() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 36; i++) {
         if (inv.method_5438(i).method_31574(class_1802.field_8550)) {
            return i;
         }
      }

      return -1;
   }

   private class_2338 findDrainableWater(class_1937 level, class_1309 target) {
      class_2338 base = target.method_24515();
      class_243 eye = this.bot.method_33571();
      class_2338 best = null;
      double bestD = 20.25;

      for (int dx = -2; dx <= 2; dx++) {
         for (int dy = -1; dy <= 2; dy++) {
            for (int dz = -2; dz <= 2; dz++) {
               class_2338 p = base.method_10069(dx, dy, dz);
               class_3610 fluid = level.method_8316(p);
               if (fluid.method_15771() && fluid.method_15767(class_3486.field_15517)) {
                  double d = eye.method_1028(p.method_10263() + 0.5, p.method_10264() + 0.5, p.method_10260() + 0.5);
                  if (d <= bestD) {
                     bestD = d;
                     best = p;
                  }
               }
            }
         }
      }

      return best;
   }

   private void drain(class_1937 level, class_2338 water, int bucketSlot) {
      class_1661 inv = this.bot.method_31548();
      int prevSel = InventoryUtils.selected(inv);
      int useSlot = bucketSlot;
      boolean swapped = false;
      int storedAt = -1;
      if (bucketSlot > 8) {
         storedAt = bucketSlot;
         useSlot = prevSel;
         class_1799 bucket = inv.method_5438(bucketSlot).method_7972();
         class_1799 held = inv.method_5438(prevSel).method_7972();
         inv.method_5447(prevSel, bucket);
         inv.method_5447(bucketSlot, held);
         swapped = true;
      }

      InventoryUtils.select(inv, useSlot);
      this.aimAt(water);
      this.bot.field_13974.method_14256(this.bot, level, inv.method_5438(useSlot), class_1268.field_5808);
      McCompat.swing(this.bot, class_1268.field_5808);
      if (swapped) {
         class_1799 nowWater = inv.method_5438(useSlot).method_7972();
         class_1799 original = inv.method_5438(storedAt).method_7972();
         inv.method_5447(useSlot, original);
         inv.method_5447(storedAt, nowWater);
      }

      InventoryUtils.select(inv, prevSel);
   }

   private void aimAt(class_2338 water) {
      class_243 eye = this.bot.method_33571();
      double dx = water.method_10263() + 0.5 - eye.field_1352;
      double dy = water.method_10264() + 0.5 - eye.field_1351;
      double dz = water.method_10260() + 0.5 - eye.field_1350;
      double horiz = Math.sqrt(dx * dx + dz * dz);
      this.bot.method_36456((float)Math.toDegrees(Math.atan2(-dx, dz)));
      this.bot.method_36457((float)(-Math.toDegrees(Math.atan2(dy, horiz))));
      this.bot.field_6241 = this.bot.method_36454();
   }
}
