package vexbot.bot.ai;

import net.minecraft.class_1268;
import net.minecraft.class_1661;
import net.minecraft.class_1802;
import net.minecraft.class_3222;
import vexbot.util.InventoryUtils;
import vexbot.util.VexLog;

final class MaceTotemGuard {
   private static final int RAISE_TICKS = 6;
   private static final double DAMAGE_MARGIN = 1.15;
   private static final int MAX_HOLD_TICKS = 60;
   private static final int RELEASE_TICKS = 4;
   private final class_3222 bot;
   private final String botName;
   private final MaceDiveForecast forecast;
   private boolean holding = false;
   private int restoreSlot = -1;
   private int holdTicks = 0;
   private int quietTicks = 0;

   MaceTotemGuard(class_3222 bot, String botName, MaceDiveForecast forecast) {
      this.bot = bot;
      this.botName = botName;
      this.forecast = forecast;
   }

   boolean isHolding() {
      return this.holding;
   }

   boolean tick(int tickCount) {
      MaceDiveForecast.Dive dive = this.forecast.soonest();
      boolean shieldCovers = this.bot.method_6039() && dive != null && !dive.axe();
      boolean incoming = dive != null && dive.ticks() <= 6 && this.lethal(dive) && !shieldCovers;
      if (this.holding) {
         this.holdTicks++;
         this.quietTicks = incoming ? 0 : this.quietTicks + 1;
         if (this.quietTicks < 4 && this.holdTicks < 60 && !this.hasOffhandTotem() && vexbot.EffectiveSettings.of(this.botName).maceTotem()) {
            int slot = this.findTotemSlot();
            if (slot < 0) {
               this.release();
               return false;
            } else {
               this.raise(slot);
               return true;
            }
         } else {
            this.release();
            return false;
         }
      } else if (incoming && !this.hasOffhandTotem() && vexbot.EffectiveSettings.of(this.botName).maceTotem()) {
         int slot = this.findTotemSlot();
         if (slot < 0) {
            return false;
         } else {
            this.holding = true;
            this.holdTicks = 0;
            this.quietTicks = 0;
            this.restoreSlot = InventoryUtils.selected(this.bot.method_31548());
            this.raise(slot);
            VexLog.detail(
               vexbot.VexBot.LOGGER,
               "[VexBot] '{}' totem in main hand: {} lands in {} ticks for ~{} damage",
               this.botName,
               dive.diver().method_5820(),
               dive.ticks(),
               String.format("%.1f", dive.damage())
            );
            return true;
         }
      } else {
         return false;
      }
   }

   void reassert() {
      if (this.holding) {
         int slot = this.findTotemSlot();
         if (slot >= 0) {
            this.raise(slot);
         }
      }
   }

   void reset() {
      if (this.holding) {
         this.release();
      }
   }

   private boolean lethal(MaceDiveForecast.Dive dive) {
      double hp = this.bot.method_6032() + this.bot.method_6067();
      return dive.damage() * 1.15 >= hp;
   }

   private boolean hasOffhandTotem() {
      return this.bot.method_6079().method_31574(class_1802.field_8288);
   }

   private int findTotemSlot() {
      class_1661 inv = this.bot.method_31548();
      int held = InventoryUtils.selected(inv);
      if (inv.method_5438(held).method_31574(class_1802.field_8288)) {
         return held;
      } else {
         for (int i = 0; i < 36; i++) {
            if (inv.method_5438(i).method_31574(class_1802.field_8288)) {
               return i;
            }
         }

         return -1;
      }
   }

   private void raise(int slot) {
      class_1661 inv = this.bot.method_31548();
      int hotbar = slot < 9 ? slot : InventoryUtils.moveToHotbarSafe(inv, slot);
      if (hotbar >= 0 && hotbar <= 8) {
         if (InventoryUtils.selected(inv) != hotbar) {
            InventoryUtils.select(inv, hotbar);
         }

         if (this.bot.method_6115() && this.bot.method_6058() == class_1268.field_5808) {
            this.bot.method_6021();
         }
      }
   }

   private void release() {
      this.holding = false;
      class_1661 inv = this.bot.method_31548();
      if (this.restoreSlot >= 0 && this.restoreSlot <= 8 && InventoryUtils.selected(inv) != this.restoreSlot) {
         InventoryUtils.select(inv, this.restoreSlot);
      }

      this.restoreSlot = -1;
      this.holdTicks = 0;
      this.quietTicks = 0;
   }
}
