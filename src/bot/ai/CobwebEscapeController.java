package vexbot.bot.ai;

import net.minecraft.class_1268;
import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1937;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_3222;
import net.minecraft.class_3417;
import net.minecraft.class_3419;
import net.minecraft.class_3486;
import net.minecraft.class_3610;
import net.minecraft.class_2350.class_2353;
import net.minecraft.server.MinecraftServer;
import vexbot.compat.McCompat;
import vexbot.util.BotCommands;
import vexbot.util.InventoryUtils;
import vexbot.util.WaterRules;
import vexbot.util.WebDetect;
import vexbot.util.WebPlacer;

public final class CobwebEscapeController {
   private static final int PICKUP_DELAY = 10;
   private static final int SCOOP_TIMEOUT = 100;
   private static final double SCOOP_REACH = 4.2;
   private static final int PEARL_RADIUS = 5;
   private static final int PEARL_RETRY = 40;
   private static final float PEARL_PITCH = -24.0F;
   private final class_3222 bot;
   private boolean escaping = false;
   private int pickupTimer = 0;
   private int scoopTicks = 0;
   private class_2338 waterPos = null;
   private class_2338 cobwebPos = null;
   private int bucketSlot = -1;
   private int prevSelected = -1;
   private int pearlRetry = 0;
   private int reactTicks = -1;
   private boolean mining = false;
   private class_2338 miningPos = null;
   private int miningTicks = 0;
   private float mineProgress = 0.0F;

   public CobwebEscapeController(class_3222 bot) {
      this.bot = bot;
   }

   public boolean tick() {
      if (this.pearlRetry > 0) {
         this.pearlRetry--;
      }

      if (!this.escaping && !vexbot.EffectiveSettings.of(this.bot.method_5820()).webEscape()) {
         if (this.mining) {
            this.endSwordMine();
         }

         return false;
      } else if (this.mining) {
         class_1937 level = this.bot.method_51469();
         if (!this.isTrappedInCobweb(level)) {
            this.endSwordMine();
            return false;
         } else {
            return this.tickSwordMine(level);
         }
      } else if (this.escaping) {
         class_1937 level = this.bot.method_51469();
         boolean cobwebGone = this.cobwebPos == null || !level.method_8320(this.cobwebPos).method_27852(class_2246.field_10343);
         if (!cobwebGone && --this.pickupTimer > 0) {
            return true;
         } else {
            class_2338 waterAt = this.findWaterSourceNearby(level);
            if (waterAt == null) {
               this.endWaterEscape();
               return false;
            } else if (++this.scoopTicks > 100) {
               this.endWaterEscape();
               return false;
            } else {
               class_243 src = class_243.method_24953(waterAt);
               if (this.bot.method_33571().method_1025(src) > 17.64) {
                  double dx = src.field_1352 - this.bot.method_23317();
                  double dz = src.field_1350 - this.bot.method_23321();
                  this.bot.method_36456((float)Math.toDegrees(Math.atan2(-dx, dz)));
                  this.bot.field_6241 = this.bot.method_36454();
                  BotCommands.setMovement(this.server(), this.bot.method_5820(), 1.0F, 0.0F);
                  return true;
               } else {
                  BotCommands.stopMoving(this.server(), this.bot.method_5820());
                  if (this.bot.method_6079().method_31574(class_1802.field_8550)) {
                     this.aimAtBlock(waterAt);
                     this.bot.field_13974.method_14256(this.bot, level, this.bot.method_6079(), class_1268.field_5810);
                     return true;
                  } else {
                     int emptyBucket = this.findEmptyBucket();
                     if (emptyBucket < 0) {
                        this.endWaterEscape();
                        return false;
                     } else {
                        class_1661 inv = this.bot.method_31548();
                        emptyBucket = InventoryUtils.moveToHotbarSafe(inv, emptyBucket);
                        InventoryUtils.select(inv, emptyBucket);
                        this.aimAtBlock(waterAt);
                        this.bot.field_13974.method_14256(this.bot, level, inv.method_5438(emptyBucket), class_1268.field_5808);
                        return true;
                     }
                  }
               }
            }
         }
      } else {
         class_1937 level = this.bot.method_51469();
         class_2338 web = WebDetect.firstWeb(this.bot);
         if (web == null) {
            this.reactTicks = -1;
            return false;
         } else {
            if (this.reactTicks < 0) {
               this.reactTicks = new vexbot.EffectiveSettings(this.bot.method_5820()).difficultyParams().webEscapeDelayTicks();
            }

            if (this.reactTicks > 0) {
               this.reactTicks--;
               return false;
            } else {
               this.reactTicks = -1;
               if (WebPlacer.hasShears(this.bot)) {
                  return this.tickSwordMine(level);
               } else {
                  class_2338 waterPlace = WaterRules.evaporates(level, web) ? null : this.findWaterPlacementPos(level, web);
                  if (waterPlace == null || this.findWaterBucket() < 0 && !this.giveWaterBucket()) {
                     if (this.pearlRetry <= 0 && this.tryPearlEscape(level)) {
                        this.pearlRetry = 40;
                        return true;
                     } else {
                        return this.findPearl() < 0 ? this.tickSwordMine(level) : true;
                     }
                  } else {
                     this.startWaterEscape(level, web, waterPlace);
                     return true;
                  }
               }
            }
         }
      }
   }

   private boolean tickSwordMine(class_1937 level) {
      String name = this.bot.method_5820();
      class_2338 web = this.pickCobwebToMine(level);
      if (web == null) {
         this.endSwordMine();
         return false;
      } else {
         if (!this.mining || !web.equals(this.miningPos)) {
            this.miningPos = web;
            this.miningTicks = 0;
            this.mineProgress = 0.0F;
            this.equipSword();
            if (!this.mining) {
               this.mining = true;
               BotCommands.mineContinuous(this.server(), name);
            }
         }

         this.miningTicks++;
         if (this.bot.method_6115() && this.bot.method_6030().method_31574(class_1802.field_8255)) {
            this.bot.method_6021();
         }

         this.aimAtBlock(this.miningPos);
         McCompat.swing(this.bot, class_1268.field_5808);
         class_2680 webState = level.method_8320(this.miningPos);
         if (webState.method_27852(class_2246.field_10343)) {
            this.mineProgress = this.mineProgress + webState.method_26165(this.bot, level, this.miningPos);
            if (this.mineProgress >= 1.0F) {
               this.bot.field_13974.method_14266(this.miningPos);
            }
         }

         return true;
      }
   }

   private void endSwordMine() {
      if (this.mining) {
         BotCommands.stopMining(this.server(), this.bot.method_5820());
      }

      this.mining = false;
      this.miningPos = null;
      this.miningTicks = 0;
      this.mineProgress = 0.0F;
   }

   private class_2338 pickCobwebToMine(class_1937 level) {
      class_1657 threat = level.method_18460(this.bot, 16.0);
      if (threat != null) {
         double dx = this.bot.method_23317() - threat.method_23317();
         double dz = this.bot.method_23321() - threat.method_23321();
         double len = Math.hypot(dx, dz);
         if (len > 0.001) {
            dx /= len;
            dz /= len;
            class_2338 feet = this.bot.method_24515();
            class_2338[] outward = new class_2338[]{
               class_2338.method_49637(this.bot.method_23317() + dx, this.bot.method_23318() + 0.1, this.bot.method_23321() + dz),
               class_2338.method_49637(this.bot.method_23317() + dx, this.bot.method_23320(), this.bot.method_23321() + dz)
            };

            for (class_2338 p : outward) {
               if (!p.equals(feet) && level.method_8320(p).method_27852(class_2246.field_10343)) {
                  return p;
               }
            }
         }
      }

      return WebDetect.firstWeb(this.bot);
   }

   private void equipSword() {
      WebPlacer.equipWebCutter(this.bot);
   }

   private MinecraftServer server() {
      return this.bot.method_51469().method_8503();
   }

   private boolean isTrappedInCobweb(class_1937 level) {
      return WebDetect.touchingWeb(this.bot);
   }

   private class_2338 findWaterPlacementPos(class_1937 level, class_2338 web) {
      class_2338 above = web.method_10084();
      if (level.method_8320(above).method_27852(class_2246.field_10343)) {
         return level.method_8320(above.method_10084()).method_26215() ? above.method_10084() : null;
      } else {
         return level.method_8320(above).method_26215() ? above : null;
      }
   }

   private void startWaterEscape(class_1937 level, class_2338 web, class_2338 waterPlace) {
      this.bucketSlot = this.findWaterBucket();
      if (this.bucketSlot >= 0) {
         this.waterPos = waterPlace;
         this.cobwebPos = web;
         class_1661 inv = this.bot.method_31548();
         this.prevSelected = InventoryUtils.selected(inv);
         this.bucketSlot = InventoryUtils.moveToHotbarSafe(inv, this.bucketSlot);
         InventoryUtils.select(inv, this.bucketSlot);
         this.aimAtBlock(waterPlace);
         level.method_8501(waterPlace, class_2246.field_10382.method_9564());
         inv.method_5447(this.bucketSlot, new class_1799(class_1802.field_8550));
         McCompat.swing(this.bot, class_1268.field_5808);
         level.method_8396(null, waterPlace, class_3417.field_14834, class_3419.field_15248, 1.0F, 1.0F);
         this.escaping = true;
         this.pickupTimer = 10;
      }
   }

   private class_2338 findWaterSourceNearby(class_1937 level) {
      class_2338 feet = this.bot.method_24515();
      class_2338[] candidates = this.waterPos == null
         ? new class_2338[]{feet, feet.method_10084()}
         : new class_2338[]{this.waterPos, this.waterPos.method_10074(), this.waterPos.method_10087(2), feet, feet.method_10084()};

      for (class_2338 p : candidates) {
         class_3610 fluid = level.method_8316(p);
         if (fluid.method_15771() && fluid.method_15767(class_3486.field_15517)) {
            return p;
         }
      }

      return null;
   }

   private boolean giveWaterBucket() {
      class_1661 inv = this.bot.method_31548();
      int slot = this.findEmptyBucket();

      for (int i = 0; i < 36 && slot < 0; i++) {
         if (inv.method_5438(i).method_7960()) {
            slot = i;
         }
      }

      if (slot < 0) {
         return false;
      } else {
         inv.method_5447(slot, new class_1799(class_1802.field_8705));
         return true;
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

   private void endWaterEscape() {
      if (this.escaping) {
         BotCommands.stopMoving(this.server(), this.bot.method_5820());
      }

      if (this.prevSelected >= 0) {
         InventoryUtils.select(this.bot.method_31548(), this.prevSelected);
         this.prevSelected = -1;
      }

      this.escaping = false;
      this.waterPos = null;
      this.cobwebPos = null;
      this.bucketSlot = -1;
      this.scoopTicks = 0;
   }

   private boolean tryPearlEscape(class_1937 level) {
      if (this.bot.method_7357().method_7904(new class_1799(class_1802.field_8634))) {
         return false;
      } else {
         int pearlSlot = this.findPearl();
         if (pearlSlot < 0) {
            return false;
         } else {
            class_243 target = this.findPearlTarget(level);
            if (target == null) {
               return false;
            } else {
               pearlSlot = InventoryUtils.moveToHotbarSafe(this.bot.method_31548(), pearlSlot);
               this.prevSelected = InventoryUtils.selected(this.bot.method_31548());
               InventoryUtils.select(this.bot.method_31548(), pearlSlot);
               this.aimAtPoint(target);
               class_1799 pearl = this.bot.method_31548().method_5438(pearlSlot);
               if (!pearl.method_31574(class_1802.field_8634)) {
                  InventoryUtils.select(this.bot.method_31548(), this.prevSelected);
                  this.prevSelected = -1;
                  return false;
               } else {
                  try {
                     this.bot.field_13974.method_14256(this.bot, level, pearl, class_1268.field_5808);
                  } catch (Exception var6) {
                     InventoryUtils.select(this.bot.method_31548(), this.prevSelected);
                     this.prevSelected = -1;
                     return false;
                  }

                  InventoryUtils.select(this.bot.method_31548(), this.prevSelected);
                  this.prevSelected = -1;
                  return true;
               }
            }
         }
      }
   }

   private class_243 findPearlTarget(class_1937 level) {
      class_2338 origin = this.bot.method_24515();
      float awayYaw = this.awayFromWallYaw(level);
      class_243 best = null;
      double bestScore = Double.NEGATIVE_INFINITY;

      for (int dx = -5; dx <= 5; dx++) {
         for (int dz = -5; dz <= 5; dz++) {
            double horizSq = (double)dx * dx + (double)dz * dz;
            if (!(horizSq < 1.0) && !(horizSq > 25.0)) {
               for (int dy = 2; dy >= -2; dy--) {
                  class_2338 stand = origin.method_10069(dx, dy, dz);
                  if (this.isStandableLanding(level, stand)) {
                     double dist = Math.sqrt(horizSq);
                     double distScore = 1.0 - Math.abs(dist - 4.0) / 5.0;
                     double dirX = dx / dist;
                     double dirZ = dz / dist;
                     double awayRad = Math.toRadians(awayYaw);
                     double awayX = -Math.sin(awayRad);
                     double awayZ = Math.cos(awayRad);
                     double alignScore = dirX * awayX + dirZ * awayZ;
                     double score = distScore + alignScore * 1.5;
                     if (score > bestScore) {
                        bestScore = score;
                        best = class_243.method_24953(stand);
                     }
                  }
               }
            }
         }
      }

      return best != null ? best : this.fallbackPearlTarget();
   }

   private float awayFromWallYaw(class_1937 level) {
      class_2338 feet = this.bot.method_24515();
      float bestWallYaw = this.bot.method_36454();
      int bestSolid = -1;

      for (class_2350 dir : class_2353.field_11062) {
         int solid = 0;

         for (int d = 0; d <= 2; d++) {
            class_2338 check = feet.method_10079(dir, d);
            if (isSolidAt(level, check) || isSolidAt(level, check.method_10084())) {
               solid++;
            }
         }

         if (solid > bestSolid) {
            bestSolid = solid;
            bestWallYaw = dir.method_10144();
         }
      }

      return bestSolid <= 0 ? this.bot.method_36454() : bestWallYaw + 180.0F;
   }

   private class_243 fallbackPearlTarget() {
      float awayYaw = this.awayFromWallYaw(this.bot.method_51469());
      double rad = Math.toRadians(awayYaw);
      return new class_243(this.bot.method_23317() - Math.sin(rad) * 4.0, this.bot.method_23318(), this.bot.method_23321() + Math.cos(rad) * 4.0);
   }

   private boolean isStandableLanding(class_1937 level, class_2338 stand) {
      class_2338 below = stand.method_10074();
      if (level.method_8320(below).method_26220(level, below).method_1110()) {
         return false;
      } else if (level.method_8320(below).method_27852(class_2246.field_10343)) {
         return false;
      } else if (level.method_8320(stand).method_27852(class_2246.field_10343)) {
         return false;
      } else if (!level.method_8320(stand).method_26220(level, stand).method_1110()) {
         return false;
      } else {
         return !level.method_8320(stand.method_10084()).method_26220(level, stand.method_10084()).method_1110()
            ? false
            : !level.method_8320(stand.method_10084()).method_27852(class_2246.field_10343);
      }
   }

   private void aimAtBlock(class_2338 pos) {
      class_243 c = class_243.method_24953(pos);
      double dx = c.field_1352 - this.bot.method_33571().field_1352;
      double dz = c.field_1350 - this.bot.method_33571().field_1350;
      if (dx * dx + dz * dz <= 0.0025) {
         this.bot.method_36457(c.field_1351 > this.bot.method_23320() ? -90.0F : 90.0F);
         this.bot.field_6241 = this.bot.method_36454();
      } else {
         this.aimAtPoint(c);
      }
   }

   private void aimAtPoint(class_243 point) {
      double dx = point.field_1352 - this.bot.method_33571().field_1352;
      double dy = point.field_1351 - this.bot.method_23320();
      double dz = point.field_1350 - this.bot.method_33571().field_1350;
      double horiz = Math.sqrt(dx * dx + dz * dz);
      float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
      float pitch = horiz > 0.05 ? (float)(-Math.toDegrees(Math.atan2(dy, horiz))) : -24.0F;
      this.bot.method_36456(yaw);
      this.bot.method_36457(pitch);
      this.bot.field_6241 = yaw;
   }

   private static boolean isSolidAt(class_1937 level, class_2338 pos) {
      return !level.method_8320(pos).method_26220(level, pos).method_1110();
   }

   private int findWaterBucket() {
      for (int i = 0; i < 36; i++) {
         if (this.bot.method_31548().method_5438(i).method_31574(class_1802.field_8705)) {
            return i;
         }
      }

      return -1;
   }

   private int findPearl() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 9; i++) {
         if (inv.method_5438(i).method_31574(class_1802.field_8634)) {
            return i;
         }
      }

      for (int ix = 9; ix < 36; ix++) {
         if (inv.method_5438(ix).method_31574(class_1802.field_8634)) {
            return ix;
         }
      }

      return -1;
   }
}
