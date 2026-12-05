package vexbot.bot.ai;

import java.util.Random;
import net.minecraft.class_1268;
import net.minecraft.class_1309;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1937;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_3222;
import net.minecraft.class_3965;
import net.minecraft.server.MinecraftServer;
import vexbot.bot.InventoryWatcher;
import vexbot.compat.McCompat;
import vexbot.util.BotCommands;
import vexbot.util.EquipmentSync;
import vexbot.util.InventoryUtils;
import vexbot.util.WebPlacer;

public final class CobwebTrapController {
   private static final int PREDICT_TICKS = 4;
   private static final double TRAP_RANGE = 4.5;
   private static final int COOLDOWN_MIN = 600;
   private static final int COOLDOWN_MAX = 900;
   private static final float LOW_HP = 12.0F;
   private static final int COMBAT_START_DELAY = 300;
   private static final int WEB_BLOCKS_PEARL_TICKS = 20;
   private static final Random RNG = new Random();
   private static final int HIT_WAIT_TICKS = 2;
   private static final int HIT_PLACE_TIMEOUT = 26;
   private static final int HIT_WEB_CD_MIN = 140;
   private static final int HIT_WEB_CD_MAX = 220;
   private final class_3222 bot;
   private final MinecraftServer server;
   private final String botName;
   private CobwebTrapController.HitWebPhase hitPhase = CobwebTrapController.HitWebPhase.NONE;
   private int hitTicks = 0;
   private class_1309 hitTarget = null;
   private class_2338 hitLanding = null;
   private int hitWebSlot = -1;
   private int hitPrevSlot = -1;
   private int cooldown = 0;
   private class_2338 placedPos = null;
   private long placedAtTick = 0L;
   private static final int PLACED_WEB_TRACK_TICKS = 80;
   private int combatDelay = 300;
   private int webBlockPearl = 0;
   private static final int PLACE_WINDUP_TICKS = 3;
   private static final int FAIL_RETRY_COOLDOWN = 60;
   private int placeWindup = 0;
   private class_2338 pendingTrapPos = null;
   private int pendingSlot = -1;
   private int prevSlot = -1;
   private static final double PANIC_RANGE = 8.0;
   private static final int PANIC_GAP = 20;
   private long lastPanicWeb = -20L;

   private double hitWebRange() {
      return new vexbot.EffectiveSettings(this.bot.method_5820()).attackRange();
   }

   public boolean isPlacing() {
      return this.placeWindup > 0 || this.hitPhase != CobwebTrapController.HitWebPhase.NONE;
   }

   public CobwebTrapController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
      this.botName = bot.method_5820();
   }

   public boolean tick(class_1309 target, boolean wantCrit, boolean pearlSuppressesWeb) {
      if (this.hitPhase != CobwebTrapController.HitWebPhase.NONE) {
         return this.tickHitWeb();
      } else if (!vexbot.EffectiveSettings.of(this.botName).useCobwebs()) {
         return false;
      } else {
         class_1937 level = this.bot.method_51469();
         if (this.cooldown > 0) {
            this.cooldown--;
         }

         if (this.webBlockPearl > 0) {
            this.webBlockPearl--;
         }

         if (this.placeWindup > 0) {
            if (this.pendingSlot >= 0
               && this.pendingSlot < 9
               && this.bot.method_31548().method_5438(this.pendingSlot).method_31574(class_1802.field_8786)
               && this.pendingTrapPos != null
               && WebPlacer.open(level, this.pendingTrapPos)) {
               InventoryUtils.select(this.bot.method_31548(), this.pendingSlot);
               this.lookAt(this.pendingTrapPos);
               this.placeWindup--;
               if (this.placeWindup == 0) {
                  this.placeCobwebNow(level);
               }

               return true;
            } else {
               this.abortPending();
               return false;
            }
         } else if (pearlSuppressesWeb) {
            return false;
         } else {
            this.expirePlacedWeb(level);
            if (target == null) {
               return false;
            } else if (vexbot.EffectiveSettings.of(this.botName).hitWeb()) {
               if (this.cooldown == 0 && this.bot.method_5739(target) <= this.hitWebRange() && this.bot.method_6057(target)) {
                  int webSlot = this.findCobweb();
                  if (webSlot >= 0) {
                     return this.beginHitWeb(target, this.moveCobwebToHotbar(webSlot));
                  }
               }

               return false;
            } else if (this.combatDelay > 0) {
               this.combatDelay--;
               return false;
            } else if (this.bot.method_5739(target) > 4.5) {
               return false;
            } else if (!this.shouldTrap(wantCrit)) {
               return false;
            } else if (this.cooldown <= 0 && this.placedPos == null) {
               int slot = this.findCobweb();
               if (slot < 0) {
                  return false;
               } else if (!this.bot.method_6057(target)) {
                  return false;
               } else {
                  class_2338 trapPos = this.predictPosition(target);
                  if (trapPos == null) {
                     return false;
                  } else if (!WebPlacer.open(level, trapPos)) {
                     return false;
                  } else if (this.bot.method_73189().method_1022(class_243.method_24953(trapPos)) > 4.5) {
                     return false;
                  } else {
                     slot = this.moveCobwebToHotbar(slot);
                     this.prevSlot = InventoryUtils.selected(this.bot.method_31548());
                     this.pendingSlot = slot;
                     this.pendingTrapPos = trapPos;
                     InventoryUtils.select(this.bot.method_31548(), slot);
                     this.lookAt(trapPos);
                     this.placeWindup = 3;
                     return true;
                  }
               }
            } else {
               return false;
            }
         }
      }
   }

   private void placeCobwebNow(class_1937 level) {
      class_1661 inv = this.bot.method_31548();
      boolean placed = false;
      if (this.pendingTrapPos != null && this.pendingSlot >= 0) {
         class_1799 cobwebStack = inv.method_5438(this.pendingSlot);
         if (cobwebStack.method_31574(class_1802.field_8786) && WebPlacer.open(level, this.pendingTrapPos)) {
            this.lookAt(this.pendingTrapPos);
            class_243 hitVec = new class_243(
               this.pendingTrapPos.method_10263() + 0.5, this.pendingTrapPos.method_10264(), this.pendingTrapPos.method_10260() + 0.5
            );
            class_3965 hit = new class_3965(hitVec, class_2350.field_11036, this.pendingTrapPos.method_10074(), false);
            this.bot.field_13974.method_14262(this.bot, level, cobwebStack, class_1268.field_5808, hit);
            McCompat.swing(this.bot, class_1268.field_5808);
            placed = level.method_8320(this.pendingTrapPos).method_27852(class_2246.field_10343);
         }
      }

      if (placed) {
         this.placedPos = this.pendingTrapPos;
         this.placedAtTick = level.method_75260();
         this.cooldown = this.rollWebCooldown();
         this.webBlockPearl = 20;
      } else {
         this.cooldown = 60;
      }

      if (this.prevSlot >= 0) {
         InventoryUtils.select(inv, this.prevSlot);
      }

      this.pendingTrapPos = null;
      this.pendingSlot = -1;
      this.prevSlot = -1;
   }

   private float webCooldownScale() {
      return switch (vexbot.EffectiveSettings.of(this.botName).playStyle()) {
         case AGGRESSIVE -> 1.6F;
         case DEFENSIVE -> 0.55F;
         case SAFE -> 0.7F;
         case BALANCED -> 0.85F;
         default -> 1.0F;
      };
   }

   private int rollWebCooldown() {
      int base = 600 + RNG.nextInt(301);
      return Math.max(40, Math.round(base * this.webCooldownScale()));
   }

   private void expirePlacedWeb(class_1937 level) {
      if (this.placedPos != null) {
         if (!level.method_8320(this.placedPos).method_27852(class_2246.field_10343) || level.method_75260() - this.placedAtTick >= 80L) {
            this.placedPos = null;
         }
      }
   }

   private void abortPending() {
      this.cooldown = 60;
      if (this.prevSlot >= 0) {
         InventoryUtils.select(this.bot.method_31548(), this.prevSlot);
      }

      this.placeWindup = 0;
      this.pendingTrapPos = null;
      this.pendingSlot = -1;
      this.prevSlot = -1;
   }

   private void lookAt(class_2338 pos) {
      if (pos != null) {
         double dx = pos.method_10263() + 0.5 - this.bot.method_33571().field_1352;
         double dy = pos.method_10264() + 0.5 - this.bot.method_33571().field_1351;
         double dz = pos.method_10260() + 0.5 - this.bot.method_33571().field_1350;
         double horiz = Math.sqrt(dx * dx + dz * dz);
         this.bot.method_36456((float)Math.toDegrees(Math.atan2(-dx, dz)));
         this.bot.method_36457((float)(-Math.toDegrees(Math.atan2(dy, horiz))));
         this.bot.field_6241 = this.bot.method_36454();
      }
   }

   public boolean tryEmergencyWeb(class_1309 target) {
      if (target == null) {
         return false;
      } else if (!vexbot.EffectiveSettings.of(this.botName).useCobwebs()) {
         return false;
      } else {
         class_1937 level = this.bot.method_51469();
         this.expirePlacedWeb(level);
         if (this.cooldown <= 0 && this.placedPos == null && this.hitPhase == CobwebTrapController.HitWebPhase.NONE) {
            if (this.bot.method_5739(target) > 4.5) {
               return false;
            } else if (!this.bot.method_6057(target)) {
               return false;
            } else {
               int slot = this.findCobweb();
               if (slot < 0) {
                  return false;
               } else {
                  class_2338 trapPos = this.predictPosition(target);
                  if (trapPos != null && WebPlacer.open(level, trapPos)) {
                     if (this.bot.method_73189().method_1022(class_243.method_24953(trapPos)) > 4.5) {
                        return false;
                     } else {
                        slot = this.moveCobwebToHotbar(slot);
                        int prev = InventoryUtils.selected(this.bot.method_31548());
                        this.hitWebSlot = slot;
                        boolean placed = this.placeCobwebAt(level, trapPos);
                        this.hitWebSlot = -1;
                        InventoryUtils.select(this.bot.method_31548(), prev);
                        if (placed) {
                           this.placedPos = trapPos;
                           this.placedAtTick = level.method_75260();
                           this.webBlockPearl = 20;
                           this.cooldown = this.rollWebCooldown();
                        } else {
                           this.cooldown = 60;
                        }

                        return placed;
                     }
                  } else {
                     return false;
                  }
               }
            }
         } else {
            return false;
         }
      }
   }

   public boolean tryPanicWeb(class_1309 target) {
      if (target != null && target.method_5805()) {
         vexbot.EffectiveSettings eff = vexbot.EffectiveSettings.of(this.botName);
         if (eff.panicWeb() && eff.useCobwebs()) {
            class_1937 level = this.bot.method_51469();
            long now = level.method_75260();
            if (now - this.lastPanicWeb >= 20L && this.hitPhase == CobwebTrapController.HitWebPhase.NONE) {
               if (!(this.bot.method_5739(target) > 8.0) && this.bot.method_6057(target)) {
                  if (level.method_8320(target.method_24515()).method_27852(class_2246.field_10343)) {
                     return false;
                  } else {
                     int slot = this.findCobweb();
                     if (slot < 0) {
                        return false;
                     } else {
                        class_2338 trapPos = this.predictPosition(target);
                        if (trapPos != null && WebPlacer.open(level, trapPos)) {
                           if (this.bot.method_73189().method_1022(class_243.method_24953(trapPos)) > 4.5) {
                              return false;
                           } else {
                              this.lastPanicWeb = now;
                              this.expirePlacedWeb(level);
                              slot = this.moveCobwebToHotbar(slot);
                              int prev = InventoryUtils.selected(this.bot.method_31548());
                              this.hitWebSlot = slot;
                              boolean placed = this.placeCobwebAt(level, trapPos);
                              this.hitWebSlot = -1;
                              InventoryUtils.select(this.bot.method_31548(), prev);
                              if (placed) {
                                 this.placedPos = trapPos;
                                 this.placedAtTick = now;
                                 this.webBlockPearl = 20;
                              }

                              return placed;
                           }
                        } else {
                           return false;
                        }
                     }
                  }
               } else {
                  return false;
               }
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public boolean placedWebRecently() {
      return this.webBlockPearl > 0;
   }

   public void reset() {
      this.cooldown = 0;
      this.combatDelay = 300;
      this.placeWindup = 0;
      this.pendingTrapPos = null;
      this.pendingSlot = -1;
      this.prevSlot = -1;
      this.hitPhase = CobwebTrapController.HitWebPhase.NONE;
      this.hitTicks = 0;
      this.hitTarget = null;
      this.hitLanding = null;
      this.hitWebSlot = -1;
      this.hitPrevSlot = -1;
   }

   private boolean beginHitWeb(class_1309 target, int webSlot) {
      this.hitTarget = target;
      this.hitWebSlot = webSlot;
      this.hitPrevSlot = InventoryUtils.selected(this.bot.method_31548());
      this.lookAtEntity(target);
      this.bot.method_5728(true);
      BotCommands.setSprinting(this.server, this.botName, true);
      EquipmentSync.syncNow(this.bot);
      this.bot.method_7324(target);
      McCompat.swing(this.bot, class_1268.field_5808);
      this.hitPhase = CobwebTrapController.HitWebPhase.WAIT;
      this.hitTicks = 0;
      return true;
   }

   private boolean tickHitWeb() {
      if (this.cooldown > 0) {
         this.cooldown--;
      }

      if (this.webBlockPearl > 0) {
         this.webBlockPearl--;
      }

      this.hitTicks++;
      if (this.hitTarget != null && this.hitTarget.method_5805()) {
         switch (this.hitPhase) {
            case WAIT:
               BotCommands.stopMoving(this.server, this.botName);
               this.bot.method_5728(false);
               if (this.hitTicks >= 2) {
                  class_2338 landing = this.predictLanding(this.hitTarget);
                  if (landing == null) {
                     this.endHitWeb(60);
                     return false;
                  }

                  this.hitLanding = landing;
                  this.hitPhase = CobwebTrapController.HitWebPhase.PLACE;
                  this.hitTicks = 0;
               }

               return true;
            case PLACE:
               return this.tickHitWebPlace();
            default:
               this.endHitWeb(60);
               return false;
         }
      } else {
         this.endHitWeb(60);
         return false;
      }
   }

   private boolean tickHitWebPlace() {
      class_1937 level = this.bot.method_51469();
      if (this.hitLanding != null && WebPlacer.open(level, this.hitLanding)) {
         class_1661 inv = this.bot.method_31548();
         if (this.hitWebSlot < 0 || this.hitWebSlot >= 9 || !inv.method_5438(this.hitWebSlot).method_31574(class_1802.field_8786)) {
            int s = this.findCobweb();
            if (s < 0) {
               this.endHitWeb(60);
               return false;
            }

            this.hitWebSlot = this.moveCobwebToHotbar(s);
         }

         InventoryUtils.select(inv, this.hitWebSlot);
         this.lookAt(this.hitLanding);
         double reach = this.bot.method_73189().method_1022(class_243.method_24953(this.hitLanding));
         if (reach > 4.5) {
            this.moveTowardLanding();
            if (this.hitTicks >= 26) {
               this.endHitWeb(60);
               return false;
            } else {
               return true;
            }
         } else {
            BotCommands.stopMoving(this.server, this.botName);
            if (this.placeCobwebAt(level, this.hitLanding)) {
               this.webBlockPearl = 20;
               this.endHitWeb(140 + RNG.nextInt(81));
            } else {
               this.endHitWeb(60);
            }

            return true;
         }
      } else {
         this.endHitWeb(60);
         return false;
      }
   }

   private void moveTowardLanding() {
      double dx = this.hitLanding.method_10263() + 0.5 - this.bot.method_23317();
      double dz = this.hitLanding.method_10260() + 0.5 - this.bot.method_23321();
      float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
      this.bot.method_36456(yaw);
      this.bot.field_6241 = yaw;
      BotCommands.setSprinting(this.server, this.botName, true);
      BotCommands.moveForward(this.server, this.botName);
   }

   private class_2338 predictLanding(class_1309 target) {
      class_1937 level = this.bot.method_51469();
      double px = target.method_23317();
      double py = target.method_23318();
      double pz = target.method_23321();
      class_243 v = target.method_18798();
      double vx = v.field_1352;
      double vy = v.field_1351;
      double vz = v.field_1350;

      for (int t = 0; t < 40; t++) {
         vy = (vy - 0.08) * 0.98;
         px += vx;
         py += vy;
         pz += vz;
         vx *= 0.91;
         vz *= 0.91;
         if (!(vy >= 0.0)) {
            class_2338 foot = class_2338.method_49637(px, py, pz);
            class_2338 below = foot.method_10074();
            boolean groundBelow = !level.method_8320(below).method_26220(level, below).method_1110();
            if (groundBelow && WebPlacer.open(level, foot) && !this.overlapsBot(foot)) {
               return foot;
            }
         }
      }

      return null;
   }

   private boolean placeCobwebAt(class_1937 level, class_2338 pos) {
      class_1661 inv = this.bot.method_31548();
      if (this.hitWebSlot >= 0 && this.hitWebSlot < 9) {
         class_1799 web = inv.method_5438(this.hitWebSlot);
         if (web.method_31574(class_1802.field_8786) && WebPlacer.open(level, pos)) {
            this.lookAt(pos);
            class_243 hitVec = new class_243(pos.method_10263() + 0.5, pos.method_10264(), pos.method_10260() + 0.5);
            class_3965 hit = new class_3965(hitVec, class_2350.field_11036, pos.method_10074(), false);
            this.bot.field_13974.method_14262(this.bot, level, web, class_1268.field_5808, hit);
            McCompat.swing(this.bot, class_1268.field_5808);
            return level.method_8320(pos).method_27852(class_2246.field_10343);
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private void lookAtEntity(class_1309 target) {
      double dx = target.method_23317() - this.bot.method_23317();
      double dy = target.method_23318() + target.method_5751() - this.bot.method_23320();
      double dz = target.method_23321() - this.bot.method_23321();
      double horiz = Math.sqrt(dx * dx + dz * dz);
      this.bot.method_36456((float)Math.toDegrees(Math.atan2(-dx, dz)));
      this.bot.method_36457((float)(-Math.toDegrees(Math.atan2(dy, horiz))));
      this.bot.field_6241 = this.bot.method_36454();
   }

   private void endHitWeb(int cooldownTicks) {
      BotCommands.stopMoving(this.server, this.botName);
      BotCommands.setSprinting(this.server, this.botName, false);
      this.bot.method_5728(false);
      if (this.hitPrevSlot >= 0 && this.hitPrevSlot < 9) {
         InventoryUtils.select(this.bot.method_31548(), this.hitPrevSlot);
      }

      this.hitPhase = CobwebTrapController.HitWebPhase.NONE;
      this.hitTicks = 0;
      this.hitTarget = null;
      this.hitLanding = null;
      this.hitWebSlot = -1;
      this.hitPrevSlot = -1;
      this.cooldown = Math.max(this.cooldown, cooldownTicks);
   }

   private int moveCobwebToHotbar(int slot) {
      return InventoryUtils.moveToHotbarSafe(this.bot.method_31548(), slot);
   }

   private boolean shouldTrap(boolean wantCrit) {
      return this.bot.method_6032() <= 12.0F || wantCrit;
   }

   private class_2338 predictPosition(class_1309 target) {
      class_243 vel = target.method_60478();
      double fx = target.method_23317() + vel.field_1352 * 4.0;
      double fz = target.method_23321() + vel.field_1350 * 4.0;
      class_1937 level = this.bot.method_51469();
      class_2338 start = class_2338.method_49637(fx, target.method_23318(), fz);
      int maxY = this.bot.method_31478() + 1;

      for (int dy = 0; dy <= 4; dy++) {
         class_2338 candidate = start.method_10087(dy);
         if (candidate.method_10264() <= maxY) {
            class_2338 below = candidate.method_10074();
            boolean groundBelow = !level.method_8320(below).method_26220(level, below).method_1110();
            if (groundBelow) {
               return this.overlapsBot(candidate) ? null : candidate;
            }
         }
      }

      return null;
   }

   private boolean overlapsBot(class_2338 pos) {
      return new class_238(pos).method_994(this.bot.method_5829().method_1014(0.3));
   }

   private int findCobweb() {
      return InventoryWatcher.find(this.bot, class_1802.field_8786);
   }

   private static enum HitWebPhase {
      NONE,
      WAIT,
      PLACE;
   }
}
