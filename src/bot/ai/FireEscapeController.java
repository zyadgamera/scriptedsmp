package vexbot.bot.ai;

import net.minecraft.class_1294;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1937;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2680;
import net.minecraft.class_3222;
import vexbot.util.WaterRules;

public final class FireEscapeController {
   private static final int PICKUP_DELAY = 10;
   private final class_3222 bot;
   private boolean active = false;
   private int pickupTimer = 0;
   private class_2338 waterPos = null;
   private int bucketSlot = -1;

   public FireEscapeController(class_3222 bot) {
      this.bot = bot;
   }

   public boolean isActive() {
      return this.active;
   }

   public boolean tick() {
      if (this.active) {
         if (--this.pickupTimer <= 0) {
            this.collectWater();
         }

         return true;
      } else if (!this.needsEscape()) {
         return false;
      } else {
         int slot = this.findWaterBucket();
         if (slot < 0) {
            return false;
         } else {
            class_1937 level = this.bot.method_51469();
            class_2338 feet = this.bot.method_24515();
            if (WaterRules.evaporates(level, feet)) {
               return false;
            } else {
               class_2680 state = level.method_8320(feet);
               if (!state.method_26215() && !state.method_27852(class_2246.field_10164)) {
                  return false;
               } else {
                  level.method_8652(feet, class_2246.field_10382.method_9564(), 3);
                  this.bot.method_31548().method_5447(slot, new class_1799(class_1802.field_8550));
                  this.active = true;
                  this.waterPos = feet;
                  this.bucketSlot = slot;
                  this.pickupTimer = 10;
                  return true;
               }
            }
         }
      }
   }

   private boolean needsEscape() {
      return !this.bot.method_5809() && !this.bot.method_5771() ? false : !this.bot.method_6059(class_1294.field_5918);
   }

   private void collectWater() {
      class_1937 level = this.bot.method_51469();
      boolean removed = false;
      if (this.waterPos != null && level.method_8320(this.waterPos).method_27852(class_2246.field_10382)) {
         level.method_8652(this.waterPos, class_2246.field_10124.method_9564(), 3);
         removed = true;
      }

      class_1661 inv = this.bot.method_31548();
      if (removed) {
         int slot = this.bucketSlot >= 0 && isSingleBucket(inv.method_5438(this.bucketSlot)) ? this.bucketSlot : -1;

         for (int i = 0; slot < 0 && i < 36; i++) {
            if (isSingleBucket(inv.method_5438(i))) {
               slot = i;
            }
         }

         if (slot >= 0) {
            inv.method_5447(slot, new class_1799(class_1802.field_8705));
         }
      }

      this.active = false;
      this.waterPos = null;
      this.bucketSlot = -1;
   }

   private static boolean isSingleBucket(class_1799 stack) {
      return stack.method_31574(class_1802.field_8550) && stack.method_7947() == 1;
   }

   private int findWaterBucket() {
      for (int i = 0; i < 36; i++) {
         if (this.bot.method_31548().method_5438(i).method_31574(class_1802.field_8705)) {
            return i;
         }
      }

      return -1;
   }
}
