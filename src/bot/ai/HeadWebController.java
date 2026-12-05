package vexbot.bot.ai;

import net.minecraft.class_1268;
import net.minecraft.class_1309;
import net.minecraft.class_1937;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.compat.McCompat;
import vexbot.util.BotCommands;
import vexbot.util.EquipmentSync;
import vexbot.util.InventoryUtils;
import vexbot.util.WebPlacer;

public final class HeadWebController {
   private static final double WALL_MAX_DIST = 2.5;
   private static final int WALL_MIN_HEIGHT = 2;
   private static final double HIT_RANGE = 3.0;
   private static final int SETTLE_TICKS = 2;
   private static final int HEAD_RISE = 1;
   private static final int WINDUP_TICKS = 2;
   private static final double PLACE_REACH = 4.5;
   private static final int COOLDOWN_OK = 100;
   private static final int COOLDOWN_FAIL = 40;
   private static final int MAX_PHASE_TICKS = 20;
   private final class_3222 bot;
   private final MinecraftServer server;
   private final String botName;
   private HeadWebController.Phase phase = HeadWebController.Phase.NONE;
   private int phaseTick = 0;
   private int cooldown = 0;
   private int windup = 0;
   private class_1309 victim = null;
   private class_2338 headSpot = null;
   private int prevSlot = -1;

   public HeadWebController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
      this.botName = bot.method_5820();
   }

   public boolean isExecuting() {
      return this.phase != HeadWebController.Phase.NONE;
   }

   public void reset() {
      if (this.phase != HeadWebController.Phase.NONE && this.prevSlot >= 0 && this.prevSlot < 9) {
         InventoryUtils.select(this.bot.method_31548(), this.prevSlot);
      }

      this.phase = HeadWebController.Phase.NONE;
      this.phaseTick = 0;
      this.windup = 0;
      this.victim = null;
      this.headSpot = null;
      this.prevSlot = -1;
      this.cooldown = Math.max(this.cooldown, 40);
   }

   public boolean tick(class_1309 target) {
      if (this.cooldown > 0) {
         this.cooldown--;
      }

      if (this.phase != HeadWebController.Phase.NONE) {
         return this.drive();
      } else if (target == null || !target.method_5805()) {
         return false;
      } else if (this.cooldown > 0) {
         return false;
      } else if (!this.bot.method_24828()) {
         return false;
      } else if (this.bot.method_5739(target) > 3.0) {
         return false;
      } else if (!this.bot.method_6057(target)) {
         return false;
      } else {
         vexbot.EffectiveSettings eff = vexbot.EffectiveSettings.of(this.botName);
         if (!eff.useCobwebs()) {
            return false;
         } else if (!WebPlacer.hasWeb(this.bot)) {
            return false;
         } else if (this.wallBehind(target) == null) {
            return false;
         } else if (this.bot.method_7261(0.0F) < 0.9F) {
            return false;
         } else {
            this.lookAtEntity(target);
            this.bot.method_5728(true);
            BotCommands.setSprinting(this.server, this.botName, true);
            EquipmentSync.syncNow(this.bot);
            this.bot.method_7324(target);
            McCompat.swing(this.bot, class_1268.field_5808);
            this.victim = target;
            this.phase = HeadWebController.Phase.WAIT;
            this.phaseTick = 0;
            return true;
         }
      }
   }

   private boolean drive() {
      this.phaseTick++;
      if (this.victim == null || !this.victim.method_5805()) {
         this.fail();
         return false;
      } else if (this.phaseTick > 20) {
         this.fail();
         return false;
      } else {
         switch (this.phase) {
            case WAIT:
               BotCommands.stopMoving(this.server, this.botName);
               this.bot.method_5728(false);
               if (this.phaseTick < 2) {
                  return true;
               } else {
                  this.headSpot = this.predictHeadAgainstWall(this.victim);
                  if (this.headSpot != null && !this.overlapsBot(this.headSpot)) {
                     if (this.bot.method_73189().method_1022(class_243.method_24953(this.headSpot)) > 4.5) {
                        this.fail();
                        return false;
                     }

                     int slot = WebPlacer.equipWeb(this.bot);
                     if (slot < 0) {
                        this.fail();
                        return false;
                     }

                     this.prevSlot = InventoryUtils.selected(this.bot.method_31548());
                     InventoryUtils.select(this.bot.method_31548(), slot);
                     this.windup = 2;
                     this.phase = HeadWebController.Phase.PLACE;
                     this.phaseTick = 0;
                     return true;
                  }

                  this.fail();
                  return false;
               }
            case PLACE:
               BotCommands.stopMoving(this.server, this.botName);
               int webSlot = WebPlacer.equipWeb(this.bot);
               if (webSlot >= 0) {
                  InventoryUtils.select(this.bot.method_31548(), webSlot);
               }

               WebPlacer.lookAt(this.bot, this.headSpot);
               if (this.windup > 0) {
                  this.windup--;
                  return true;
               } else {
                  if (this.overlapsBot(this.headSpot)) {
                     this.fail();
                     return false;
                  }

                  boolean placed = WebPlacer.placeAt(this.bot, this.headSpot);
                  if (this.prevSlot >= 0 && this.prevSlot < 9) {
                     InventoryUtils.select(this.bot.method_31548(), this.prevSlot);
                  }

                  this.cooldown = placed ? 100 : 40;
                  this.phase = HeadWebController.Phase.NONE;
                  this.victim = null;
                  this.headSpot = null;
                  this.prevSlot = -1;
                  return placed;
               }
            default:
               this.fail();
               return false;
         }
      }
   }

   private boolean overlapsBot(class_2338 pos) {
      return new class_238(pos).method_994(this.bot.method_5829().method_1014(0.3));
   }

   private void fail() {
      if (this.prevSlot >= 0 && this.prevSlot < 9) {
         InventoryUtils.select(this.bot.method_31548(), this.prevSlot);
      }

      this.phase = HeadWebController.Phase.NONE;
      this.windup = 0;
      this.victim = null;
      this.headSpot = null;
      this.prevSlot = -1;
      this.cooldown = 40;
   }

   private class_2338 wallBehind(class_1309 target) {
      class_1937 level = this.bot.method_51469();
      double dx = target.method_23317() - this.bot.method_23317();
      double dz = target.method_23321() - this.bot.method_23321();
      double len = Math.hypot(dx, dz);
      if (len < 0.001) {
         return null;
      } else {
         dx /= len;
         dz /= len;

         for (double d = 0.6; d <= 2.5; d += 0.5) {
            class_2338 at = class_2338.method_49637(target.method_23317() + dx * d, target.method_23320(), target.method_23321() + dz * d);
            if (this.isWall(level, at)) {
               boolean tall = true;

               for (int h = 0; h < 2; h++) {
                  if (!this.isWall(level, at.method_10086(h))) {
                     tall = false;
                     break;
                  }
               }

               if (tall) {
                  return at;
               }
            }
         }

         return null;
      }
   }

   private boolean isWall(class_1937 level, class_2338 pos) {
      return level.method_8320(pos).method_26206(level, pos, class_2350.field_11036);
   }

   private class_2338 predictHeadAgainstWall(class_1309 target) {
      class_1937 level = this.bot.method_51469();
      class_2338 wall = this.wallBehind(target);
      if (wall == null) {
         return null;
      } else {
         double dx = target.method_23317() - this.bot.method_23317();
         double dz = target.method_23321() - this.bot.method_23321();
         double len = Math.hypot(dx, dz);
         if (len < 0.001) {
            return null;
         } else {
            dx /= len;
            dz /= len;
            class_2338 against = class_2338.method_49637(wall.method_10263() + 0.5 - dx, target.method_23320(), wall.method_10260() + 0.5 - dz);
            class_2338 high = against.method_10086(1);
            if (WebPlacer.open(level, high)) {
               return high;
            } else {
               return WebPlacer.open(level, against) ? against : null;
            }
         }
      }
   }

   private void lookAtEntity(class_1309 target) {
      double dx = target.method_23317() - this.bot.method_23317();
      double dy = target.method_23320() - this.bot.method_23320();
      double dz = target.method_23321() - this.bot.method_23321();
      double horiz = Math.sqrt(dx * dx + dz * dz);
      float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
      this.bot.method_36456(yaw);
      this.bot.method_36457((float)(-Math.toDegrees(Math.atan2(dy, horiz))));
      this.bot.field_6241 = yaw;
   }

   private static enum Phase {
      NONE,
      WAIT,
      PLACE;
   }
}
