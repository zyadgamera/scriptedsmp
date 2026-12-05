package vexbot.bot.ai;

import net.minecraft.class_1309;
import net.minecraft.class_1937;
import net.minecraft.class_2338;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.util.BotCommands;
import vexbot.util.InventoryUtils;
import vexbot.util.WebPlacer;

public final class PredictionWebController {
   private static final int LEAD_TICKS_MIN = 5;
   private static final int LEAD_TICKS_MAX = 11;
   private static final double MIN_SPEED = 0.12;
   private static final double MIN_CLOSING = 0.04;
   private static final double MIN_RANGE = 3.0;
   private static final double MAX_RANGE = 14.0;
   private static final double PLACE_REACH = 4.5;
   private static final int WINDUP_TICKS = 2;
   private static final int COOLDOWN_OK = 90;
   private static final int COOLDOWN_FAIL = 30;
   private final class_3222 bot;
   private final MinecraftServer server;
   private final String botName;
   private int cooldown = 0;
   private int windup = 0;
   private class_2338 pendingPos = null;
   private int prevSlot = -1;

   public PredictionWebController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
      this.botName = bot.method_5820();
   }

   public boolean isExecuting() {
      return this.windup > 0;
   }

   public void reset() {
      if (this.windup > 0 && this.prevSlot >= 0 && this.prevSlot < 9) {
         InventoryUtils.select(this.bot.method_31548(), this.prevSlot);
      }

      this.cooldown = Math.max(this.cooldown, 30);
      this.windup = 0;
      this.pendingPos = null;
      this.prevSlot = -1;
   }

   public boolean tick(class_1309 target) {
      if (this.cooldown > 0) {
         this.cooldown--;
      }

      if (this.windup > 0) {
         return this.tickWindup();
      } else if (target == null || !target.method_5805()) {
         return false;
      } else if (this.cooldown > 0) {
         return false;
      } else if (!this.bot.method_24828()) {
         return false;
      } else {
         vexbot.EffectiveSettings eff = vexbot.EffectiveSettings.of(this.botName);
         if (!eff.useCobwebs()) {
            return false;
         } else {
            double dist = this.bot.method_5739(target);
            if (dist < 3.0 || dist > 14.0) {
               return false;
            } else if (!WebPlacer.hasWeb(this.bot)) {
               return false;
            } else if (!this.bot.method_6057(target)) {
               return false;
            } else {
               class_2338 spot = this.predictLane(target);
               if (spot == null) {
                  return false;
               } else if (this.bot.method_73189().method_1022(class_243.method_24953(spot)) > 4.5) {
                  return false;
               } else {
                  int slot = WebPlacer.equipWeb(this.bot);
                  if (slot < 0) {
                     return false;
                  } else {
                     this.prevSlot = InventoryUtils.selected(this.bot.method_31548());
                     InventoryUtils.select(this.bot.method_31548(), slot);
                     this.pendingPos = spot;
                     this.windup = 2;
                     return true;
                  }
               }
            }
         }
      }
   }

   private boolean tickWindup() {
      this.windup--;
      BotCommands.stopMoving(this.server, this.botName);
      this.bot.method_5728(false);
      int webSlot = WebPlacer.equipWeb(this.bot);
      if (webSlot >= 0) {
         InventoryUtils.select(this.bot.method_31548(), webSlot);
      }

      if (this.pendingPos != null) {
         WebPlacer.lookAt(this.bot, this.pendingPos);
      }

      if (this.windup > 0) {
         return true;
      } else {
         boolean placed = this.pendingPos != null && WebPlacer.placeAt(this.bot, this.pendingPos);
         if (this.prevSlot >= 0 && this.prevSlot < 9) {
            InventoryUtils.select(this.bot.method_31548(), this.prevSlot);
         }

         this.cooldown = placed ? 90 : 30;
         this.pendingPos = null;
         this.prevSlot = -1;
         return placed;
      }
   }

   private class_2338 predictLane(class_1309 target) {
      class_243 vel = target.method_60478();
      double speed = Math.hypot(vel.field_1352, vel.field_1350);
      if (speed < 0.12) {
         return null;
      } else {
         class_243 toBot = new class_243(this.bot.method_23317() - target.method_23317(), 0.0, this.bot.method_23321() - target.method_23321());
         double closing = (toBot.field_1352 * vel.field_1352 + toBot.field_1350 * vel.field_1350) / Math.max(0.001, toBot.method_1033());
         if (closing < 0.04) {
            return null;
         } else {
            class_1937 level = this.bot.method_51469();

            for (int lead = 11; lead >= 5; lead--) {
               double px = target.method_23317() + vel.field_1352 * lead;
               double pz = target.method_23321() + vel.field_1350 * lead;
               class_2338 feet = class_2338.method_49637(px, target.method_23318() + 0.1, pz);
               if (WebPlacer.open(level, feet)
                  && !level.method_8320(feet.method_10074()).method_26215()
                  && !feet.equals(target.method_24515())
                  && !new class_238(feet).method_994(this.bot.method_5829().method_1014(0.3))
                  && !(this.bot.method_73189().method_1022(class_243.method_24953(feet)) > 4.5)) {
                  return feet;
               }
            }

            return null;
         }
      }
   }
}
