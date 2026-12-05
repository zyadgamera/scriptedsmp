package vexbot.bot.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.class_1268;
import net.minecraft.class_1293;
import net.minecraft.class_1294;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_1511;
import net.minecraft.class_1661;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1937;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3965;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vexbot.bot.InventoryWatcher;
import vexbot.compat.McCompat;
import vexbot.util.BotCommands;
import vexbot.util.BotMath;
import vexbot.util.EquipmentSync;
import vexbot.util.InventoryUtils;

public final class CrystalPvpController {
   private static final Logger LOGGER = LoggerFactory.getLogger("VexBot-Crystal");
   private static final double CRYSTAL_RANGE = 4.5;
   private static final double CRYSTAL_MIN_RANGE = 0.0;
   private static final double PLACE_RANGE = 4.5;
   private static final double ATTACK_REACH = 3.0;
   private static final int COOLDOWN_TICKS = 0;
   private static final int MAX_SESSION_TICKS = 10;
   private static final double SELF_BLAST_SAFE = 2.0;
   private static final double SELF_BLAST_TOTEM = 1.5;
   private static final double HIGH_CRYSTAL_Y = 2.0;
   private static final double CRYSTAL_BLAST_DIAMETER = 12.0;
   private static final double SHIELD_BONUS = 0.35;
   private static final double PEARL_FLEE_DIST = 12.0;
   private static final int REPOSITION_TIMEOUT = 20;
   private static final double REPOSITION_ARRIVE = 1.2;
   private static final int REPOSITION_SCAN = 6;
   private static final int REPOSITION_LOCKOUT = 40;
   private final class_3222 bot;
   private final MinecraftServer server;
   private boolean active = false;
   private int sessionTick = 0;
   private int cooldownLeft = 0;
   private class_2338 obsidianPos = null;
   private class_1511 lastCrystal = null;
   private boolean kbLaunched = false;
   private int prevSlot = 0;
   private class_243 kbLaunchPos = null;
   private int shieldWaitTicks = 0;
   private boolean repositioning = false;
   private class_243 repositionGoal = null;
   private int repositionTicks = 0;
   private int lowerScanLockout = 0;
   private int lastPlaceTick = -1000;
   private boolean seededThisTick = false;

   public CrystalPvpController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
   }

   public boolean tick(class_1309 target, double dist) {
      if (this.lowerScanLockout > 0) {
         this.lowerScanLockout--;
      }

      if (this.cooldownLeft > 0) {
         this.cooldownLeft--;
         return false;
      } else if (this.repositioning) {
         return this.tickRepositioning(target, dist);
      } else {
         return this.active ? this.tickActive(target, dist) : this.tickIdle(target, dist);
      }
   }

   public boolean isExecuting() {
      return this.active || this.repositioning;
   }

   public boolean isRepositioning() {
      return this.repositioning;
   }

   public boolean tickDetap(class_1309 target) {
      if (target == null) {
         return false;
      } else {
         class_3218 closest = this.bot.method_51469();
         if (closest instanceof class_3218) {
            class_1511 var11 = null;
            double bestDist = 3.0;

            for (class_1511 crystal : closest.method_18467(class_1511.class, this.bot.method_5829().method_1014(3.0))) {
               if (crystal != this.lastCrystal) {
                  double d = this.bot.method_5739(crystal);
                  if (d <= bestDist) {
                     bestDist = d;
                     var11 = crystal;
                  }
               }
            }

            if (var11 == null) {
               return false;
            } else if (!this.bot.method_6057(var11)) {
               return false;
            } else {
               double aimY = var11.method_23318() - this.bot.method_23318() >= 2.0
                  ? var11.method_23318() + 0.5
                  : var11.method_23318() + var11.method_17682() * 0.5;
               this.aimAt(var11.method_23317(), aimY, var11.method_23321());
               this.bot.method_7324(var11);
               McCompat.swing(this.bot, class_1268.field_5808);
               return true;
            }
         } else {
            return false;
         }
      }
   }

   public void reset() {
      if (this.active) {
         InventoryUtils.select(this.bot.method_31548(), this.prevSlot);
      }

      this.active = false;
      this.sessionTick = 0;
      this.lastCrystal = null;
      this.kbLaunched = false;
      this.repositioning = false;
      this.repositionGoal = null;
      this.repositionTicks = 0;
      this.lowerScanLockout = 0;
      this.kbLaunchPos = null;
      this.shieldWaitTicks = 0;
      this.obsidianPos = null;
   }

   private boolean tickRepositioning(class_1309 target, double dist) {
      this.repositionTicks++;
      if (target != null
         && target.method_5805()
         && this.repositionGoal != null
         && this.repositionTicks <= 20
         && !(this.bot.method_73189().method_1022(this.repositionGoal) <= 1.2)) {
         double dx = this.repositionGoal.field_1352 - this.bot.method_23317();
         double dz = this.repositionGoal.field_1350 - this.bot.method_23321();
         float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
         this.bot.method_36456(BotMath.smoothBodyYaw(this.bot.method_36454(), yaw));
         this.bot.field_6241 = yaw;
         BotCommands.moveForward(this.server, this.bot.method_5820());
         this.bot.method_5728(true);
         return true;
      } else {
         if (this.repositionTicks > 20) {
            this.lowerScanLockout = 40;
         }

         this.repositioning = false;
         this.repositionGoal = null;
         this.repositionTicks = 0;
         BotCommands.stopMoving(this.server, this.bot.method_5820());
         return false;
      }
   }

   private boolean tickIdle(class_1309 target, double dist) {
      if (target == null || !target.method_5805()) {
         return false;
      } else if (dist < 0.0 || dist > 4.5) {
         return false;
      } else if (this.findInInventory(class_1802.field_8301) < 0) {
         return false;
      } else if (this.findInInventory(class_1802.field_8281) < 0) {
         return false;
      } else if (!this.targetReady(target)) {
         return false;
      } else if (!this.botSafeToEngage()) {
         return false;
      } else if (CrystalSkill.skipSession(this.bot)) {
         this.cooldownLeft = CrystalSkill.hesitateTicks(this.bot);
         return false;
      } else {
         if (this.bot.method_23318() >= target.method_23318() - 0.5) {
            class_243 lower = this.lowerScanLockout > 0 ? null : this.scanForLowerGround(target);
            if (lower != null) {
               this.repositioning = true;
               this.repositionGoal = lower;
               this.repositionTicks = 0;
               return true;
            }
         }

         this.prevSlot = this.bot.method_31548().method_67532();
         this.active = true;
         this.sessionTick = 0;
         this.kbLaunched = false;
         this.obsidianPos = null;
         this.lastCrystal = null;
         this.lastPlaceTick = -1000;
         this.shieldWaitTicks = 0;
         this.kbLaunchPos = target.method_73189();
         this.equipTotemToOffhand();
         LOGGER.info("[Crystal] {} starting crystal PVP at dist={}", this.bot.method_5820(), String.format("%.1f", dist));
         return true;
      }
   }

   private boolean tickActive(class_1309 target, double dist) {
      this.sessionTick++;
      if (!this.tickRetotem()) {
         this.finish();
         return false;
      } else if (this.sessionTick > 10) {
         this.finish();
         this.cooldownLeft = Math.max(CrystalSkill.sessionGap(this.bot), this.crystalCooldown());
         return false;
      } else if (target == null || !target.method_5805() || dist > 10.5) {
         this.finish();
         return false;
      } else if (this.findInInventory(class_1802.field_8301) >= 0 && this.findInInventory(class_1802.field_8281) >= 0) {
         if (this.kbLaunchPos != null) {
            double horizFled = Math.hypot(target.method_23317() - this.kbLaunchPos.field_1352, target.method_23321() - this.kbLaunchPos.field_1350);
            if (horizFled > 12.0) {
               this.finish();
               return false;
            }
         }

         if (this.obsidianPos != null) {
            class_243 spot = class_243.method_24953(this.obsidianPos.method_10084());
            this.aimAt(spot.field_1352, spot.field_1351, spot.field_1350);
         } else {
            this.aimAt(target.method_23317(), target.method_23318() + 0.5, target.method_23321());
         }

         if (!this.kbLaunched && this.bot.method_24828() && dist <= 3.0) {
            if (this.bot.method_6057(target)) {
               this.kbLaunch(target);
            }

            this.kbLaunched = true;
            this.kbLaunchPos = target.method_73189();
            return true;
         } else {
            if (this.obsidianPos == null || !this.isObsidianOrBedrock(this.obsidianPos)) {
               this.seededThisTick = false;
               this.obsidianPos = this.pickObsidianSpot(target);
               if (this.obsidianPos == null) {
                  return true;
               }

               if (this.seededThisTick) {
                  return true;
               }
            }

            if (!this.safeToPlace(this.obsidianPos.method_10084())) {
               class_2338 retry = this.pickObsidianSpot(target);
               if (retry == null || !this.safeToPlace(retry.method_10084())) {
                  this.obsidianPos = null;
                  return true;
               }

               this.obsidianPos = retry;
            }

            if (CrystalSkill.fumble(this.bot)) {
               return true;
            } else {
               if (this.sessionTick - this.lastPlaceTick >= this.crystalCooldown()) {
                  this.breakCrystalOn(this.obsidianPos);
                  class_1511 crystal = this.placeCrystal(this.obsidianPos);
                  if (crystal == null) {
                     this.obsidianPos = null;
                  } else {
                     this.lastPlaceTick = this.sessionTick;
                     this.lastCrystal = crystal;
                     if (this.inCrystalReach(crystal) && this.bot.method_6057(crystal) && !CrystalSkill.noInstantHit(this.bot)) {
                        this.lookAt(crystal.method_73189().method_1031(0.0, 0.5, 0.0));
                        this.bot.method_7324(crystal);
                        McCompat.swing(this.bot, class_1268.field_5808);
                        this.lastCrystal = null;
                     }
                  }
               }

               return true;
            }
         }
      } else {
         this.finish();
         return false;
      }
   }

   private boolean targetReady(class_1309 target) {
      class_1293 resistance = target.method_6112(class_1294.field_5907);
      if (resistance != null && resistance.method_5578() >= 3) {
         return false;
      } else {
         class_243 v = target.method_18798();
         return !(v.field_1351 > 1.0) || !(Math.hypot(v.field_1352, v.field_1350) > 0.5);
      }
   }

   private boolean botSafeToEngage() {
      return this.countInInventory(class_1802.field_8288) > 0;
   }

   public boolean targetInHole(class_1309 target) {
      class_1937 level = this.bot.method_51469();
      class_2338 feet = class_2338.method_49637(target.method_23317(), target.method_23318(), target.method_23321());
      int higher = 0;
      int[][] offs = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

      for (int[] o : offs) {
         class_2338 col = feet.method_10069(o[0], 0, o[1]);
         if (!level.method_8320(col).method_26215() || !level.method_8320(col.method_10084()).method_26215()) {
            higher++;
         }
      }

      return higher >= 4;
   }

   private boolean tickRetotem() {
      class_1661 inv = this.bot.method_31548();
      class_1799 off = inv.method_5438(40);
      if (off.method_31574(class_1802.field_8288)) {
         return true;
      } else {
         int slot = this.findInInventory(class_1802.field_8288);
         if (slot < 0) {
            return off.method_31574(class_1802.field_8288);
         } else {
            class_1799 totem = inv.method_5438(slot).method_7972();
            class_1799 current = inv.method_5438(40).method_7972();
            inv.method_5447(slot, current);
            inv.method_5447(40, totem);
            return true;
         }
      }
   }

   private boolean offhandHasTotem() {
      return this.bot.method_31548().method_5438(40).method_31574(class_1802.field_8288);
   }

   private class_2338 pickObsidianSpot(class_1309 target) {
      class_1937 level = this.bot.method_51469();
      class_243 targetPos = target.method_73189();
      class_243 targetMid = targetPos.method_1031(0.0, target.method_17682() * 0.5, 0.0);
      class_243 botMid = this.bot.method_33571();
      class_243 facing = null;
      if (target.method_6039()) {
         class_243 look = target.method_5720();
         class_243 flat = new class_243(look.field_1352, 0.0, look.field_1350);
         if (flat.method_1027() > 1.0E-4) {
            facing = flat.method_1029();
         }
      }

      class_2338 best = null;
      boolean bestReady = false;
      double bestScore = 0.0;
      double selfCare = CrystalSkill.selfCare(this.bot);
      List<class_2338> worthIt = new ArrayList<>();
      List<Boolean> worthReady = new ArrayList<>();

      for (int dx = -3; dx <= 3; dx++) {
         for (int dz = -3; dz <= 3; dz++) {
            for (int dy = 0; dy >= -1; dy--) {
               class_2338 at = class_2338.method_49637(targetPos.field_1352 + dx, targetPos.field_1351 + dy, targetPos.field_1350 + dz);
               boolean ready = this.isObsidianOrBedrock(at);
               if ((
                     ready
                        ? !(this.bot.method_73189().method_1022(class_243.method_24953(at)) > 4.5)
                           && level.method_8320(at.method_10084()).method_26215()
                           && level.method_8333(
                                 (class_1297)null,
                                 new class_238(at.method_10084()).method_1012(0.0, 1.0, 0.0),
                                 e -> !e.method_7325() && !(e instanceof class_1511)
                              )
                              .isEmpty()
                           && PlacementRaycasts.canSeePlacement(this.bot, at)
                        : this.canSeedObsidian(level, at, target)
                  )
                  && this.safeToPlace(at.method_10084())
                  && this.seatInReach(at)) {
                  class_243 crystal = class_243.method_24953(at.method_10084());
                  double score = this.blastAt(crystal, targetMid) - selfCare * this.blastAt(crystal, botMid);
                  if (facing != null) {
                     class_243 flat = new class_243(crystal.field_1352 - targetPos.field_1352, 0.0, crystal.field_1350 - targetPos.field_1350);
                     if (flat.method_1027() > 0.25) {
                        double behind = -flat.method_1029().method_1026(facing);
                        if (behind > 0.0) {
                           score += behind * 0.35;
                        }
                     }
                  }

                  if (ready) {
                     score += 0.05;
                  }

                  if (score > 0.0) {
                     worthIt.add(at);
                     worthReady.add(ready);
                  }

                  if (score > bestScore) {
                     bestScore = score;
                     best = at;
                     bestReady = ready;
                  }
               }
            }
         }
      }

      if (best != null && worthIt.size() > 1 && CrystalSkill.badSeat(this.bot)) {
         int i = ThreadLocalRandom.current().nextInt(worthIt.size());
         best = worthIt.get(i);
         bestReady = worthReady.get(i);
      }

      if (best != null) {
         return bestReady ? best : this.seedObsidian(level, best);
      } else {
         class_243 dir = targetPos.method_1020(this.bot.method_73189()).method_1029();
         class_2338 placed = this.tryPlaceObsidianRow(level, this.bot.method_73189(), dir, this.bot.method_73189().field_1351, target);
         return placed != null ? placed : this.tryPlaceObsidianRow(level, this.bot.method_73189(), dir, targetPos.field_1351, target);
      }
   }

   private double blastAt(class_243 blast, class_243 victim) {
      double d = blast.method_1022(victim);
      return d >= 12.0 ? 0.0 : 1.0 - d / 12.0;
   }

   private boolean canSeedObsidian(class_1937 level, class_2338 pos, class_1309 target) {
      if (!level.method_8320(pos).method_26215()) {
         return false;
      } else if (!level.method_8320(pos.method_10074()).method_26206(level, pos.method_10074(), class_2350.field_11036)) {
         return false;
      } else if (!level.method_8320(pos.method_10084()).method_26215()) {
         return false;
      } else if (!level.method_8320(pos.method_10084().method_10084()).method_26215()) {
         return false;
      } else if (!this.hasEntityAt(pos) && !this.hasEntityAt(pos.method_10084())) {
         if (class_243.method_24953(pos).method_1022(target.method_73189()) < 1.0) {
            return false;
         } else {
            return this.bot.method_73189().method_1022(class_243.method_24953(pos)) > 4.5 ? false : PlacementRaycasts.canSeePlacement(this.bot, pos);
         }
      } else {
         return false;
      }
   }

   private class_2338 seedObsidian(class_1937 level, class_2338 pos) {
      if (!PlacementRaycasts.canSeePlacement(this.bot, pos)) {
         return null;
      } else {
         int obsSlot = this.findInInventory(class_1802.field_8281);
         if (obsSlot < 0) {
            return null;
         } else {
            obsSlot = this.moveToHotbar(obsSlot);
            InventoryUtils.select(this.bot.method_31548(), obsSlot);
            class_1799 obsStack = this.bot.method_31548().method_5438(obsSlot);
            if (!obsStack.method_31574(class_1802.field_8281)) {
               return null;
            } else {
               class_243 hitVec = new class_243(pos.method_10263() + 0.5, pos.method_10264(), pos.method_10260() + 0.5);
               this.lookAt(hitVec);
               class_3965 hit = new class_3965(hitVec, class_2350.field_11036, pos.method_10074(), false);
               this.bot.field_13974.method_14262(this.bot, level, obsStack, class_1268.field_5808, hit);
               McCompat.swing(this.bot, class_1268.field_5808);
               if (!this.isObsidianOrBedrock(pos)) {
                  return null;
               } else {
                  this.seededThisTick = true;
                  return pos;
               }
            }
         }
      }
   }

   private boolean safeToPlace(class_2338 crystalSpot) {
      double floor = this.offhandHasTotem() ? 1.5 : 2.0;
      class_243 center = class_243.method_24953(crystalSpot);
      return this.bot.method_33571().method_1022(center) >= floor;
   }

   private int crystalCooldown() {
      return Math.max(0, new vexbot.EffectiveSettings(this.bot.method_5820()).difficultyParams().crystalCooldownTicks);
   }

   private void breakCrystalOn(class_2338 obsPos) {
      class_3218 on = this.bot.method_51469();
      if (on instanceof class_3218) {
         List<class_1511> onx = on.method_18467(class_1511.class, new class_238(obsPos.method_10084()).method_1014(0.5));
         if (!onx.isEmpty()) {
            class_1511 c = onx.get(0);
            if (this.inCrystalReach(c) && this.bot.method_6057(c)) {
               this.lookAt(c.method_73189().method_1031(0.0, 0.5, 0.0));
               this.bot.method_7324(c);
               McCompat.swing(this.bot, class_1268.field_5808);
               if (c == this.lastCrystal) {
                  this.lastCrystal = null;
               }
            }
         }
      }
   }

   private class_1511 placeCrystal(class_2338 obsPos) {
      class_3218 above = this.bot.method_51469();
      if (above instanceof class_3218) {
         class_2338 var10 = obsPos.method_10084();
         if (!above.method_8320(var10).method_26215()) {
            return null;
         } else if (!above.method_8320(var10.method_10084()).method_26215()) {
            return null;
         } else {
            List<class_1511> existing = above.method_18467(class_1511.class, new class_238(var10).method_1014(0.5));
            if (!existing.isEmpty()) {
               this.lastCrystal = existing.get(0);
               if (this.inCrystalReach(this.lastCrystal) && this.bot.method_6057(this.lastCrystal)) {
                  this.bot.method_7324(this.lastCrystal);
                  McCompat.swing(this.bot, class_1268.field_5808);
               }

               return null;
            } else {
               int crystalSlot = this.findInInventory(class_1802.field_8301);
               if (crystalSlot < 0) {
                  return null;
               } else {
                  crystalSlot = this.moveToHotbar(crystalSlot);
                  InventoryUtils.select(this.bot.method_31548(), crystalSlot);
                  class_1799 crystalStack = this.bot.method_31548().method_5438(crystalSlot);
                  if (!crystalStack.method_31574(class_1802.field_8301)) {
                     return null;
                  } else {
                     class_243 hitVec = new class_243(obsPos.method_10263() + 0.5, obsPos.method_10264() + 1.0, obsPos.method_10260() + 0.5);
                     this.lookAt(hitVec);
                     class_3965 hit = new class_3965(hitVec, class_2350.field_11036, obsPos, false);
                     this.bot.field_13974.method_14262(this.bot, above, crystalStack, class_1268.field_5808, hit);
                     List<class_1511> spawned = above.method_18467(class_1511.class, new class_238(var10).method_1014(0.5));
                     return spawned.isEmpty() ? null : spawned.get(0);
                  }
               }
            }
         }
      } else {
         return null;
      }
   }

   private class_2338 tryPlaceObsidianRow(class_1937 level, class_243 botPos, class_243 dir, double y, class_1309 target) {
      for (double d = 2.0; d <= 4.0; d += 0.5) {
         class_243 cand = botPos.method_1019(dir.method_1021(d));
         class_2338 pos = class_2338.method_49637(cand.field_1352, y, cand.field_1350);
         if (!this.hasEntityAt(pos)
            && !this.hasEntityAt(pos.method_10084())
            && !(class_243.method_24953(pos).method_1022(target.method_73189()) < 1.0)
            && level.method_8320(pos).method_26215()
            && level.method_8320(pos.method_10074()).method_26206(level, pos.method_10074(), class_2350.field_11036)
            && level.method_8320(pos.method_10084()).method_26215()
            && level.method_8320(pos.method_10084().method_10084()).method_26215()) {
            class_2338 placed = this.seedObsidian(level, pos);
            if (placed != null) {
               return placed;
            }
         }
      }

      return null;
   }

   private boolean isObsidianOrBedrock(class_2338 pos) {
      class_2680 state = this.bot.method_51469().method_8320(pos);
      return state.method_27852(class_2246.field_10540) || state.method_27852(class_2246.field_9987);
   }

   private class_243 scanForLowerGround(class_1309 target) {
      class_1937 level = this.bot.method_51469();
      class_243 botPos = this.bot.method_73189();
      double targetY = target.method_23318();
      double bestScore = Double.MAX_VALUE;
      class_243 best = null;

      for (int dx = -6; dx <= 6; dx++) {
         for (int dz = -6; dz <= 6; dz++) {
            for (int dy = 1; dy <= 6; dy++) {
               class_2338 floor = class_2338.method_49637(botPos.field_1352 + dx, botPos.field_1351 - dy, botPos.field_1350 + dz);
               class_2338 stand = floor.method_10084();
               if (!level.method_8320(stand).method_26215() || !level.method_8320(stand.method_10084()).method_26215()) {
                  break;
               }

               if (level.method_8320(floor).method_26206(level, floor, class_2350.field_11036)) {
                  if (!(stand.method_10264() >= targetY - 0.5)) {
                     class_243 standVec = class_243.method_24953(stand);
                     if (!(standVec.method_1022(target.method_73189()) > 4.5)) {
                        double score = stand.method_10264() * 100.0 + botPos.method_1022(standVec);
                        if (score < bestScore) {
                           bestScore = score;
                           best = standVec;
                        }
                     }
                  }
                  break;
               }
            }
         }
      }

      return best;
   }

   private void kbLaunch(class_1309 target) {
      EquipmentSync.syncNow(this.bot);
      this.bot.method_5728(true);
      this.bot.method_7324(target);
      McCompat.swing(this.bot, class_1268.field_5808);
   }

   private boolean inCrystalReach(class_1511 crystal) {
      return crystal.method_5829().method_49271(this.bot.method_33571()) <= 9.0;
   }

   private boolean seatInReach(class_2338 obsidian) {
      class_238 box = new class_238(
         obsidian.method_10263() - 0.5,
         obsidian.method_10264() + 1.0,
         obsidian.method_10260() - 0.5,
         obsidian.method_10263() + 1.5,
         obsidian.method_10264() + 3.0,
         obsidian.method_10260() + 1.5
      );
      return box.method_49271(this.bot.method_33571()) <= 9.0;
   }

   private boolean hasEntityAt(class_2338 pos) {
      class_3218 var3 = this.bot.method_51469();
      return var3 instanceof class_3218 ? !var3.method_18467(class_1309.class, new class_238(pos).method_1014(0.1)).isEmpty() : false;
   }

   private void finish() {
      if (this.active) {
         InventoryUtils.select(this.bot.method_31548(), this.prevSlot);
      }

      this.active = false;
      this.cooldownLeft = this.crystalCooldown();
      this.lastCrystal = null;
      this.obsidianPos = null;
      this.shieldWaitTicks = 0;
      this.kbLaunchPos = null;
   }

   private void aimAt(double x, double y, double z) {
      double dx = x - this.bot.method_33571().field_1352;
      double dy = y - this.bot.method_33571().field_1351;
      double dz = z - this.bot.method_33571().field_1350;
      double horiz = Math.sqrt(dx * dx + dz * dz);
      float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
      float pitch = (float)(-Math.toDegrees(Math.atan2(dy, horiz)));
      this.bot.method_36456(BotMath.smoothBodyYaw(this.bot.method_36454(), yaw));
      this.bot.method_36457(pitch);
      this.bot.field_6241 = yaw;
   }

   private int findInInventory(class_1792 item) {
      return InventoryWatcher.find(this.bot, item);
   }

   private int countInInventory(class_1792 item) {
      int total = 0;

      for (int i = 0; i < 41; i++) {
         class_1799 s = this.bot.method_31548().method_5438(i);
         if (s.method_31574(item)) {
            total += s.method_7947();
         }
      }

      return total;
   }

   private int moveToHotbar(int slot) {
      return InventoryUtils.moveToHotbarSafe(this.bot.method_31548(), slot);
   }

   private void equipTotemToOffhand() {
      class_1661 inv = this.bot.method_31548();
      if (!inv.method_5438(40).method_31574(class_1802.field_8288)) {
         int totemSlot = this.findInInventory(class_1802.field_8288);
         if (totemSlot >= 0) {
            class_1799 totem = inv.method_5438(totemSlot).method_7972();
            class_1799 offhand = inv.method_5438(40).method_7972();
            inv.method_5447(totemSlot, offhand);
            inv.method_5447(40, totem);
         }
      }
   }

   private void lookAt(class_243 pos) {
      double dx = pos.field_1352 - this.bot.method_33571().field_1352;
      double dy = pos.field_1351 - this.bot.method_33571().field_1351;
      double dz = pos.field_1350 - this.bot.method_33571().field_1350;
      double horiz = Math.sqrt(dx * dx + dz * dz);
      float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
      float pitch = (float)(-Math.toDegrees(Math.atan2(dy, horiz)));
      this.bot.method_36456(BotMath.smoothBodyYaw(this.bot.method_36454(), yaw));
      this.bot.method_36457(pitch);
      this.bot.field_6241 = yaw;
   }
}
