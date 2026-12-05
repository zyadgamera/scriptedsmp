package vexbot.bot.ai;

import net.minecraft.class_1268;
import net.minecraft.class_1304;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_243;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.util.BotCommands;
import vexbot.util.ElytraFlight;
import vexbot.util.InventoryUtils;

public final class ElytraFollowController {
   private static final double ALTITUDE = 8.0;
   private static final double FOLLOW_CATCHUP_DIST = 9.0;
   private static final double FOLLOW_HOLD_DIST = 4.5;
   private static final double ALT_TOLERANCE = 3.0;
   private static final int ROCKET_INTERVAL = 40;
   private final class_3222 bot;
   private final MinecraftServer server;
   private boolean flying = false;
   private int chestSaveSlot = -1;
   private int rocketCd = 0;

   public ElytraFollowController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
   }

   public boolean isFlying() {
      return this.flying;
   }

   public boolean tickFly(class_243 slotXZ, double leaderY) {
      if (!this.ensureElytra()) {
         this.land();
         return false;
      } else {
         this.flying = true;
         String name = this.bot.method_5820();
         if (this.rocketCd > 0) {
            this.rocketCd--;
         }

         if (this.bot.method_24828()) {
            BotCommands.jumpOnce(this.server, name);
            return true;
         } else {
            class_243 goal = new class_243(slotXZ.field_1352, leaderY + 8.0, slotXZ.field_1350);
            class_243 to = goal.method_1020(this.bot.method_73189());
            double horiz = Math.sqrt(to.field_1352 * to.field_1352 + to.field_1350 * to.field_1350);
            float yaw = (float)Math.toDegrees(Math.atan2(-to.field_1352, to.field_1350));
            float pitch = (float)(-Math.toDegrees(Math.atan2(to.field_1351, Math.max(0.5, horiz))));
            if (pitch < -45.0F) {
               pitch = -45.0F;
            }

            if (pitch > 45.0F) {
               pitch = 45.0F;
            }

            this.bot.method_36456(yaw);
            this.bot.field_6241 = yaw;
            this.bot.method_36457(pitch);
            if (!this.bot.method_6128()) {
               ElytraFlight.beginGlide(this.bot);
               if (this.rocketCd <= 0 && this.hasRocket()) {
                  this.fireRocket();
                  this.rocketCd = 40;
               }

               return true;
            } else {
               boolean behind = horiz > 9.0;
               boolean tooLow = this.bot.method_23318() < goal.field_1351 - 3.0;
               boolean closeOrAhead = horiz < 4.5;
               if (this.rocketCd <= 0 && !closeOrAhead && (behind || tooLow) && this.hasRocket()) {
                  this.fireRocket();
                  this.rocketCd = 40;
               }

               return true;
            }
         }
      }
   }

   private boolean hasRocket() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 36; i++) {
         if (inv.method_5438(i).method_31574(class_1802.field_8639)) {
            return true;
         }
      }

      return false;
   }

   private void fireRocket() {
      class_1661 inv = this.bot.method_31548();
      int slot = -1;

      for (int i = 0; i < 9; i++) {
         if (inv.method_5438(i).method_31574(class_1802.field_8639)) {
            slot = i;
            break;
         }
      }

      if (slot < 0) {
         for (int ix = 9; ix < 36; ix++) {
            if (inv.method_5438(ix).method_31574(class_1802.field_8639)) {
               slot = ix;
               break;
            }
         }

         if (slot < 0) {
            return;
         }

         slot = InventoryUtils.moveToHotbarSafe(inv, slot);
      }

      int prev = InventoryUtils.selected(inv);
      InventoryUtils.select(inv, slot);
      this.bot.field_13974.method_14256(this.bot, this.bot.method_51469(), inv.method_5438(slot), class_1268.field_5808);
      InventoryUtils.select(inv, prev);
   }

   public void land() {
      if (this.flying) {
         this.flying = false;
         this.rocketCd = 0;
         if (this.chestSaveSlot >= 0) {
            class_1799 chest = this.bot.method_6118(class_1304.field_6174);
            int plateSlot = this.chestSaveSlot;
            if (!isChestPiece(this.bot.method_31548().method_5438(plateSlot))) {
               plateSlot = -1;

               for (int i = 0; i < 36; i++) {
                  if (isChestPiece(this.bot.method_31548().method_5438(i))) {
                     plateSlot = i;
                     break;
                  }
               }
            }

            if (plateSlot >= 0) {
               class_1799 saved = this.bot.method_31548().method_5438(plateSlot).method_7972();
               this.bot.method_31548().method_5447(plateSlot, chest.method_7972());
               this.bot.method_5673(class_1304.field_6174, saved);
            }

            this.chestSaveSlot = -1;
         }

         if (this.bot.method_6128()) {
            this.bot.method_66281();
         }
      }
   }

   public void reset() {
      this.land();
   }

   private boolean ensureElytra() {
      class_1799 chest = this.bot.method_6118(class_1304.field_6174);
      if (ElytraFlight.isUsable(chest)) {
         return true;
      } else {
         int slot = this.findElytra();
         if (slot < 0) {
            return false;
         } else {
            class_1799 elytra = this.bot.method_31548().method_5438(slot).method_7972();
            this.bot.method_31548().method_5447(slot, class_1799.field_8037);
            this.bot.method_5673(class_1304.field_6174, elytra);
            if (chest.method_31574(class_1802.field_8833)) {
               this.bot.method_31548().method_5447(slot, chest.method_7972());
            } else if (!chest.method_7960()) {
               this.bot.method_31548().method_5447(slot, chest.method_7972());
               this.chestSaveSlot = slot;
            } else {
               this.chestSaveSlot = -1;
            }

            return true;
         }
      }
   }

   private int findElytra() {
      for (int i = 0; i < 36; i++) {
         if (ElytraFlight.isUsable(this.bot.method_31548().method_5438(i))) {
            return i;
         }
      }

      return -1;
   }

   private static boolean isChestPiece(class_1799 s) {
      return ArmorEvaluator.getSlot(s) == class_1304.field_6174 && !s.method_31574(class_1802.field_8833);
   }
}
