package vexbot.bot.ai;

import net.minecraft.class_12123;
import net.minecraft.class_1268;
import net.minecraft.class_1304;
import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_243;
import net.minecraft.class_3222;
import net.minecraft.class_9334;
import vexbot.util.BotMath;
import vexbot.util.InventoryUtils;
import vexbot.util.VexLog;

final class SpearBrace {
   private static final int MAX_HOLD = 60;
   private static final int QUIET_TICKS = 4;
   private static final int REST_TICKS = 20;
   private final class_3222 bot;
   private final String botName;
   private class_1657 diver;
   private int spearSlot = -1;
   private int prevSlot = -1;
   private int held;
   private int quiet;
   private boolean markedAtStart;
   private double lastBotY;
   private double lastDiverY;
   private long restUntil = Long.MIN_VALUE;

   SpearBrace(class_3222 bot, String botName) {
      this.bot = bot;
      this.botName = botName;
   }

   boolean active() {
      return this.diver != null;
   }

   int findSpear() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 9; i++) {
         if (inv.method_5438(i).method_57826(class_9334.field_63632)) {
            return i;
         }
      }

      return -1;
   }

   boolean hasSpear() {
      return this.findSpear() >= 0;
   }

   boolean tick(class_1657 threat, boolean allowed) {
      if (this.diver == null) {
         if (!allowed || threat == null) {
            return false;
         }

         if (this.bot.method_51469().method_75260() < this.restUntil) {
            return false;
         }

         int slot = this.findSpear();
         if (slot < 0) {
            return false;
         }

         this.begin(threat, slot);
      }

      class_1661 inv = this.bot.method_31548();
      class_1799 spear = inv.method_5438(this.spearSlot);
      class_12123 kw = (class_12123)spear.method_58694(class_9334.field_63632);
      if (allowed && kw != null && this.diver.method_5805() && this.diver.method_73183() == this.bot.method_51469()) {
         this.quiet = threat == this.diver ? 0 : this.quiet + 1;
         if (!this.diver.method_24828() && !(this.diver.method_23318() - this.bot.method_23318() < 0.5) && this.quiet <= 4 && this.held < 60) {
            InventoryUtils.select(inv, this.spearSlot);
            if (!this.bot.method_6115() || this.bot.method_6058() != class_1268.field_5808) {
               this.bot.method_6019(class_1268.field_5808);
            }

            class_243 eye = this.bot.method_33571();
            float[] a = BotMath.getAngles(
               eye.field_1352,
               eye.field_1351,
               eye.field_1350,
               this.diver.method_23317(),
               this.diver.method_23318() + this.diver.method_17682() * 0.5,
               this.diver.method_23321()
            );
            this.bot.method_36456(a[0]);
            this.bot.method_5847(a[0]);
            this.bot.method_36457(a[1]);
            this.held++;
            double closing = this.bot.method_23318() - this.lastBotY - (this.diver.method_23318() - this.lastDiverY);
            this.lastBotY = this.bot.method_23318();
            this.lastDiverY = this.diver.method_23318();
            kw.method_75233(spear, spear.method_7935(this.bot) - this.held, this.bot, class_1304.field_6173);
            int cooldown = kw.comp_5145();
            if (this.held <= kw.comp_4957() || !(closing > 0.05) || !this.bot.method_75118(this.diver, cooldown) || this.markedAtStart && this.held <= cooldown
               )
             {
               return true;
            } else {
               VexLog.detail(vexbot.VexBot.LOGGER, "[VexBot] '{}' spear met {} on the way down.", this.botName, this.diver.method_5820());
               this.stop();
               return false;
            }
         } else {
            this.stop();
            return false;
         }
      } else {
         this.stop();
         return false;
      }
   }

   private void begin(class_1657 who, int slot) {
      class_1661 inv = this.bot.method_31548();
      this.diver = who;
      this.spearSlot = slot;
      this.prevSlot = InventoryUtils.selected(inv);
      this.held = 0;
      this.quiet = 0;
      this.lastBotY = this.bot.method_23318();
      this.lastDiverY = who.method_23318();
      if (this.bot.method_6115()) {
         this.bot.method_6021();
      }

      InventoryUtils.select(inv, slot);
      this.bot.method_6019(class_1268.field_5808);
      this.markedAtStart = this.bot.method_75118(who, 10);
      VexLog.detail(vexbot.VexBot.LOGGER, "[VexBot] '{}' holds its spear out at {}.", this.botName, who.method_5820());
   }

   private void stop() {
      if (this.diver != null) {
         if (this.bot.method_6115() && this.bot.method_6058() == class_1268.field_5808 && this.bot.method_6030().method_57826(class_9334.field_63632)) {
            this.bot.method_6021();
         }

         if (this.prevSlot >= 0 && this.prevSlot < 9) {
            InventoryUtils.select(this.bot.method_31548(), this.prevSlot);
         }

         this.diver = null;
         this.spearSlot = -1;
         this.prevSlot = -1;
         this.restUntil = this.bot.method_51469().method_75260() + 20L;
      }
   }

   void reset() {
      this.stop();
   }
}
