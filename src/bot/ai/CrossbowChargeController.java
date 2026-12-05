package vexbot.bot.ai;

import net.minecraft.class_1268;
import net.minecraft.class_1764;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_3222;
import net.minecraft.class_3489;
import vexbot.bot.InventoryWatcher;
import vexbot.util.InventoryUtils;

public final class CrossbowChargeController {
   private static final int MAX_CHARGE_TICKS = 40;
   private final class_3222 bot;
   private int chargingSlot = -1;
   private int chargeTicks = 0;

   public CrossbowChargeController(class_3222 bot) {
      this.bot = bot;
   }

   public boolean isCharging() {
      return this.chargingSlot >= 0;
   }

   public boolean tick() {
      if (!this.hasArrows()) {
         this.stop();
         return false;
      } else {
         if (this.chargingSlot < 0) {
            int slot = this.findUnchargedHotbarCrossbow();
            if (slot < 0) {
               return false;
            }

            this.chargingSlot = slot;
            this.chargeTicks = 0;
         }

         class_1799 cb = this.bot.method_31548().method_5438(this.chargingSlot);
         if (cb.method_31574(class_1802.field_8399) && !class_1764.method_7781(cb) && ++this.chargeTicks <= 40) {
            if (this.bot.method_6115() && !this.bot.method_6030().method_31574(class_1802.field_8399)) {
               if (this.bot.method_6058() != class_1268.field_5810) {
                  this.stop();
                  return false;
               }

               this.bot.method_6021();
            }

            InventoryUtils.select(this.bot.method_31548(), this.chargingSlot);
            if (!this.bot.method_6115()) {
               this.bot.method_6019(class_1268.field_5808);
            }

            return true;
         } else {
            this.stop();
            return false;
         }
      }
   }

   public void reset() {
      this.stop();
   }

   private void stop() {
      if (this.chargingSlot >= 0 && this.bot.method_6115() && this.bot.method_6030().method_31574(class_1802.field_8399)) {
         this.bot.method_6075();
      }

      this.chargingSlot = -1;
      this.chargeTicks = 0;
   }

   private int findUnchargedHotbarCrossbow() {
      for (int i = 0; i < 9; i++) {
         class_1799 s = this.bot.method_31548().method_5438(i);
         if (s.method_31574(class_1802.field_8399) && !class_1764.method_7781(s)) {
            return i;
         }
      }

      return -1;
   }

   private boolean hasArrows() {
      return InventoryWatcher.find(this.bot, class_3489.field_18317) >= 0 ? true : this.bot.method_31548().method_5438(40).method_31573(class_3489.field_18317);
   }
}
