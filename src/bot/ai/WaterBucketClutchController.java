package vexbot.bot.ai;

import net.minecraft.class_1268;
import net.minecraft.class_1661;
import net.minecraft.class_1802;
import net.minecraft.class_1937;
import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_3222;
import net.minecraft.class_3610;
import net.minecraft.class_3612;
import vexbot.compat.McCompat;
import vexbot.util.InventoryUtils;

public final class WaterBucketClutchController {
   private static final float MIN_FALL_DIST = 4.0F;
   private static final int DEPLOY_HEIGHT = 2;
   private static final int MAX_DEPLOY_HEIGHT = 3;
   private static final int SCAN_DEPTH = 30;
   private static final int COLLECT_TIMEOUT = 60;
   private static final int PICKUP_WINDOW = 100;
   private static final double REACH = 4.5;
   private final class_3222 bot;
   private boolean rolledThisFall = false;
   private boolean willClutch = false;
   private int bucketSlot = -1;
   private int prevSelected = -1;
   private boolean collectingClutch = false;
   private class_2338 clutchWaterPos = null;
   private int clutchTimer = 0;
   private boolean pickingUp = false;
   private int pickupTicks = 0;

   public WaterBucketClutchController(class_3222 bot) {
      this.bot = bot;
   }

   public boolean tick() {
      class_1661 inv = this.bot.method_31548();
      if (this.pickingUp && this.tickPickup(inv)) {
         return true;
      } else if (this.bot.method_24828()) {
         if (this.collectingClutch) {
            this.startPickup(inv);
         } else if (this.willClutch) {
            this.restoreSlot(inv);
         }

         this.rolledThisFall = false;
         this.willClutch = false;
         this.bucketSlot = -1;
         return false;
      } else if (this.collectingClutch) {
         if (++this.clutchTimer >= 60) {
            this.startPickup(inv);
         }

         return true;
      } else if (this.bot.method_6128()) {
         return false;
      } else if (this.bot.method_18798().field_1351 >= 0.0) {
         return false;
      } else if (this.bot.field_6017 < 4.0) {
         return false;
      } else {
         if (!this.rolledThisFall) {
            this.rolledThisFall = true;
            vexbot.EffectiveSettings es = vexbot.EffectiveSettings.of(this.bot.method_5820());
            if (es.waterBucketClutch() && es.rollClutch()) {
               int slot = this.findWaterBucket(inv);
               if (slot >= 0) {
                  this.prevSelected = InventoryUtils.selected(inv);
                  this.bucketSlot = slot;
                  this.willClutch = true;
                  InventoryUtils.select(inv, slot);
               }
            }
         }

         if (!this.willClutch) {
            return false;
         } else {
            InventoryUtils.select(inv, this.bucketSlot);
            int deployAt = Math.max(2, Math.min(3, (int)Math.ceil(-this.bot.method_18798().field_1351) + 1));
            if (this.blocksToGround() > deployAt) {
               return true;
            } else {
               this.deployWater(inv);
               return true;
            }
         }
      }
   }

   private void deployWater(class_1661 inv) {
      if (!inv.method_5438(this.bucketSlot).method_31574(class_1802.field_8705)) {
         this.willClutch = false;
         this.restoreSlot(inv);
      } else {
         this.bot.method_36457(90.0F);
         this.bot.field_6241 = this.bot.method_36454();
         this.bot.field_13974.method_14256(this.bot, this.bot.method_51469(), inv.method_5438(this.bucketSlot), class_1268.field_5808);
         McCompat.swing(this.bot, class_1268.field_5808);
         this.clutchWaterPos = this.findWaterSourceBelow(class_2338.method_49638(this.bot.method_73189()), 5);
         this.collectingClutch = true;
         this.clutchTimer = 0;
         this.willClutch = false;
         vexbot.VexBot.LOGGER
            .info(
               "[VexBot] '{}' water bucket clutch! (difficulty: {})", this.bot.method_5820(), vexbot.EffectiveSettings.of(this.bot.method_5820()).difficulty()
            );
      }
   }

   private void startPickup(class_1661 inv) {
      this.restoreSlot(inv);
      this.collectingClutch = false;
      this.clutchTimer = 0;
      this.pickingUp = this.clutchWaterPos != null;
      this.pickupTicks = 0;
      if (!this.pickingUp) {
         this.clutchWaterPos = null;
      }
   }

   private boolean tickPickup(class_1661 inv) {
      if (++this.pickupTicks <= 100 && this.isWaterSource(this.clutchWaterPos)) {
         class_243 eye = this.bot.method_33571();
         class_243 at = class_243.method_24953(this.clutchWaterPos);
         if (eye.method_1025(at) > 20.25) {
            return false;
         } else {
            int empty = this.findEmptyBucket(inv);
            if (empty < 0) {
               this.forgetWater();
               return false;
            } else {
               int prevSel = InventoryUtils.selected(inv);
               InventoryUtils.select(inv, empty);
               double dx = at.field_1352 - eye.field_1352;
               double dy = at.field_1351 - eye.field_1351;
               double dz = at.field_1350 - eye.field_1350;
               double horiz = Math.sqrt(dx * dx + dz * dz);
               this.bot.method_36456((float)Math.toDegrees(Math.atan2(-dx, dz)));
               this.bot.method_36457((float)(-Math.toDegrees(Math.atan2(dy, horiz))));
               this.bot.field_6241 = this.bot.method_36454();
               this.bot.field_13974.method_14256(this.bot, this.bot.method_51469(), inv.method_5438(empty), class_1268.field_5808);
               McCompat.swing(this.bot, class_1268.field_5808);
               InventoryUtils.select(inv, prevSel);
               return true;
            }
         }
      } else {
         this.forgetWater();
         return false;
      }
   }

   private void forgetWater() {
      this.pickingUp = false;
      this.pickupTicks = 0;
      this.clutchWaterPos = null;
   }

   private boolean isWaterSource(class_2338 pos) {
      if (pos == null) {
         return false;
      } else {
         class_3610 fluid = this.bot.method_51469().method_8316(pos);
         return fluid.method_39360(class_3612.field_15910) && fluid.method_15771();
      }
   }

   private class_2338 findWaterSourceBelow(class_2338 from, int depth) {
      for (int i = 0; i <= depth; i++) {
         class_2338 p = from.method_10087(i);
         if (this.isWaterSource(p)) {
            return p;
         }
      }

      return null;
   }

   private int findEmptyBucket(class_1661 inv) {
      for (int i = 0; i < 9; i++) {
         if (inv.method_5438(i).method_31574(class_1802.field_8550)) {
            return i;
         }
      }

      for (int ix = 9; ix < 36; ix++) {
         if (inv.method_5438(ix).method_31574(class_1802.field_8550)) {
            return InventoryUtils.moveToHotbarSafe(inv, ix);
         }
      }

      return -1;
   }

   public void suppressThisFall() {
      this.rolledThisFall = true;
      this.willClutch = false;
   }

   private void restoreSlot(class_1661 inv) {
      if (this.prevSelected >= 0) {
         InventoryUtils.select(inv, this.prevSelected);
         this.prevSelected = -1;
      }
   }

   private int findWaterBucket(class_1661 inv) {
      for (int i = 0; i < 9; i++) {
         if (inv.method_5438(i).method_31574(class_1802.field_8705)) {
            return i;
         }
      }

      for (int ix = 9; ix < 36; ix++) {
         if (inv.method_5438(ix).method_31574(class_1802.field_8705)) {
            return InventoryUtils.moveToHotbarSafe(inv, ix);
         }
      }

      return -1;
   }

   private int blocksToGround() {
      class_2338 feet = class_2338.method_49638(this.bot.method_73189());
      class_1937 level = this.bot.method_51469();

      for (int i = 1; i <= 30; i++) {
         class_2338 below = feet.method_10087(i);
         if (!level.method_8320(below).method_26220(level, below).method_1110()) {
            return i;
         }
      }

      return 30;
   }
}
