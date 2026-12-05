package vexbot.bot.ai;

import net.minecraft.class_12123;
import net.minecraft.class_1268;
import net.minecraft.class_1304;
import net.minecraft.class_1309;
import net.minecraft.class_1661;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3489;
import net.minecraft.class_3532;
import net.minecraft.class_9334;
import net.minecraft.server.MinecraftServer;
import vexbot.bot.InventoryWatcher;
import vexbot.nav.VexAirNav;
import vexbot.util.BotCommands;
import vexbot.util.ElytraFlight;
import vexbot.util.EquipmentSync;
import vexbot.util.InventoryUtils;
import vexbot.util.VexLog;

public final class ElytraSpearController {
   private static final double TRIGGER_RANGE = 24.0;
   private static final double AIR_TRIGGER_RANGE = 60.0;
   private static final int MIN_ROCKETS = 2;
   private static final int APPROACH_ROCKET_INTERVAL = 60;
   private static final int RETREAT_ROCKET_INTERVAL = 12;
   private static final int EQUIP_SETTLE_TICKS = 3;
   private static final int FLY_MAX_TICKS = 1200;
   private static final int MAX_PHASE_TICKS = 60;
   private static final int COOLDOWN_TICKS = 60;
   private static final int CHARGE_LEAD_TICKS = 30;
   private static final double CLOSE_RANGE = 6.0;
   private static final double MIN_CLOSING_SPEED = 0.05;
   private static final double RUN_UP_DIST = 18.0;
   private static final double RUN_UP_ALT = 8.0;
   private static final int MIN_MODE_TICKS = 8;
   private static final int RETREAT_MAX_TICKS = 70;
   private static final double PASS_REACH = 3.5;
   private static final float CLIMB_PITCH = -38.0F;
   private static final float MAX_DIVE_PITCH = 35.0F;
   private static final double ALT_FLOOR = 5.0;
   private static final float MAX_YAW_STEP = 13.0F;
   private static final float MAX_PITCH_STEP = 9.0F;
   private static final int GLIDE_DOWN_MAX_TICKS = 400;
   private static final float GLIDE_DOWN_PITCH = 20.0F;
   private ElytraSpearController.Phase phase = ElytraSpearController.Phase.IDLE;
   private int phaseTick = 0;
   private int cooldown = 0;
   private int lastRocketTick = -100;
   private boolean chargeBoostDone = false;
   private ElytraSpearController.FlyMode flyMode = ElytraSpearController.FlyMode.RETREAT;
   private int modeTick = 0;
   private double minApproach = Double.MAX_VALUE;
   private boolean headingFrozen = false;
   private float frozenYaw = 0.0F;
   private float frozenPitch = 0.0F;
   private int spearSlot = -1;
   private int chestSaveSlot = -1;
   private int elytraFromSlot = -1;
   private int prevSelected = 0;
   private boolean hadOriginalChestplate = false;
   private final ElytraObstacleGuard.CrashDetector crashGuard = new ElytraObstacleGuard.CrashDetector();
   private final class_3222 bot;
   private final MinecraftServer server;

   public ElytraSpearController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
   }

   public boolean tick(class_1309 target, double dist) {
      if (this.cooldown > 0) {
         this.cooldown--;
      }
      return switch (this.phase) {
         case IDLE -> this.tickIdle(target, dist);
         case EQUIPPING -> this.tickEquipping();
         case LAUNCHING -> this.tickLaunching();
         case FLYING -> this.tickFlying(target);
         case GLIDE_DOWN -> this.tickGlideDown();
      };
   }

   public void reset() {
      if (this.phase != ElytraSpearController.Phase.IDLE) {
         this.abort();
      }
   }

   public boolean isExecuting() {
      return this.phase != ElytraSpearController.Phase.IDLE;
   }

   public boolean hasGearForCombo() {
      return this.findSpearAnywhere() >= 0 && this.findElytraInInventory() >= 0 && this.countItem(class_1802.field_8639) >= 2;
   }

   private boolean tickIdle(class_1309 target, double dist) {
      this.ensureChestplateOnGround();
      if (target == null || !target.method_5805()) {
         return false;
      } else if (this.cooldown > 0) {
         return false;
      } else if (!this.bot.method_24828()) {
         return false;
      } else {
         boolean targetAir = this.isTargetAirborne(target);
         if (targetAir) {
            if (dist > 60.0) {
               return false;
            }
         } else if (dist > 24.0) {
            return false;
         }

         if (this.countItem(class_1802.field_8639) < 2) {
            return false;
         } else if (this.findSpearAnywhere() < 0) {
            return false;
         } else {
            class_1799 chest = this.bot.method_6118(class_1304.field_6174);
            if (chest.method_31574(class_1802.field_8833)) {
               return false;
            } else {
               this.elytraFromSlot = this.findElytraInInventory();
               if (this.elytraFromSlot < 0) {
                  return false;
               } else {
                  this.hadOriginalChestplate = !chest.method_7960();
                  this.prevSelected = InventoryUtils.selected(this.bot.method_31548());
                  this.enterPhase(ElytraSpearController.Phase.EQUIPPING);
                  return true;
               }
            }
         }
      }
   }

   private boolean tickEquipping() {
      this.phaseTick++;
      if (this.phaseTick > 60) {
         this.abort();
         return false;
      } else if (this.elytraFromSlot == -1) {
         this.enterPhase(ElytraSpearController.Phase.LAUNCHING);
         return true;
      } else {
         if (this.phaseTick == 1) {
            class_1799 currentChest = this.bot.method_6118(class_1304.field_6174);
            class_1799 elytra = this.bot.method_31548().method_5438(this.elytraFromSlot).method_7972();
            this.bot.method_31548().method_5447(this.elytraFromSlot, class_1799.field_8037);
            this.bot.method_5673(class_1304.field_6174, elytra);
            if (!currentChest.method_7960()) {
               this.chestSaveSlot = this.findFreeHotbarSlot();
               if (this.chestSaveSlot < 0) {
                  this.chestSaveSlot = this.elytraFromSlot;
               }

               this.bot.method_31548().method_5447(this.chestSaveSlot, currentChest.method_7972());
            } else {
               this.chestSaveSlot = -1;
            }
         }

         if (this.phaseTick < 3) {
            return true;
         } else {
            class_1799 chest = this.bot.method_6118(class_1304.field_6174);
            if (!chest.method_31574(class_1802.field_8833)) {
               this.abort();
               return false;
            } else {
               this.enterPhase(ElytraSpearController.Phase.LAUNCHING);
               return true;
            }
         }
      }
   }

   private boolean tickLaunching() {
      this.phaseTick++;
      if (this.phaseTick > 30) {
         this.abort();
         return false;
      } else {
         String name = this.bot.method_5820();
         BotCommands.stopMoving(this.server, name);
         this.bot.method_5728(false);
         if (this.bot.method_24828()) {
            BotCommands.jumpOnce(this.server, name);
            return true;
         } else if (!this.bot.method_6128()) {
            BotCommands.jumpOnce(this.server, name);
            return true;
         } else {
            this.spearSlot = this.ensureSpearInHotbar();
            if (this.spearSlot < 0) {
               this.abort();
               return false;
            } else {
               this.flyMode = ElytraSpearController.FlyMode.RETREAT;
               this.modeTick = 0;
               this.minApproach = Double.MAX_VALUE;
               this.headingFrozen = false;
               this.chargeBoostDone = false;
               this.lastRocketTick = -100;
               this.enterPhase(ElytraSpearController.Phase.FLYING);
               return true;
            }
         }
      }
   }

   private boolean tickFlying(class_1309 target) {
      this.phaseTick++;
      if (target == null || !target.method_5805()) {
         this.abort();
         return false;
      } else if (this.phaseTick > 1200) {
         this.abort();
         return false;
      } else {
         this.spearSlot = this.ensureSpearInHotbar();
         if (this.spearSlot < 0) {
            this.abort();
            return false;
         } else {
            InventoryUtils.select(this.bot.method_31548(), this.spearSlot);
            EquipmentSync.syncNow(this.bot);
            BotCommands.stopMoving(this.server, this.bot.method_5820());
            this.bot.method_5728(false);
            if (this.phaseTick == 1) {
               float yaw = this.yawAwayFrom(target);
               this.bot.method_36456(yaw);
               this.bot.field_6241 = yaw;
               this.bot.method_36457(-38.0F);
            }

            int rockets = this.countItem(class_1802.field_8639);
            double dist = this.bot.method_5739(target);
            double speed = this.bot.method_18798().method_1033();
            double clearance = this.groundClearance();
            this.engageFallFlying();
            if (this.bot.method_24828()) {
               BotCommands.jumpOnce(this.server, this.bot.method_5820());
            }

            boolean gliding = this.bot.method_6128() && !this.bot.method_24828();
            this.modeTick++;
            boolean climbing = clearance < 5.0;
            float desiredYaw;
            float desiredPitch;
            if (this.flyMode == ElytraSpearController.FlyMode.RETREAT) {
               if (this.bot.method_6115()) {
                  this.bot.method_6021();
               }

               this.chargeBoostDone = false;
               this.headingFrozen = false;
               desiredYaw = this.yawAwayFrom(target);
               desiredPitch = -38.0F;
               if (gliding && rockets > 0 && this.phaseTick - this.lastRocketTick >= 12) {
                  this.fireRocket();
                  this.lastRocketTick = this.phaseTick;
               }

               double horiz = this.horizontalDist(target);
               boolean ready = this.modeTick >= 8 && (horiz >= 18.0 && clearance >= 8.0 || this.modeTick > 70);
               if (ready && !climbing) {
                  this.flyMode = ElytraSpearController.FlyMode.APPROACH;
                  this.modeTick = 0;
                  this.minApproach = Double.MAX_VALUE;
                  this.headingFrozen = false;
               }
            } else {
               this.minApproach = Math.min(this.minApproach, dist);
               class_243 rel = this.bot.method_18798().method_1020(target.method_18798());
               class_243 toT = target.method_73189().method_1020(this.bot.method_73189());
               double len = toT.method_1033();
               double closing = len > 1.0E-4 ? rel.method_1026(toT.method_1021(1.0 / len)) : 0.0;
               double etaTicks = closing > 0.05 ? dist / closing : Double.MAX_VALUE;
               boolean chargeNow = etaTicks <= 30.0 || dist <= 6.0;
               if (!this.headingFrozen && dist <= 6.0) {
                  this.headingFrozen = true;
                  this.frozenYaw = this.yawToward(target);
                  this.frozenPitch = clampPitch(this.pitchToward(target), 35.0F);
               }

               if (this.headingFrozen) {
                  desiredYaw = this.frozenYaw;
                  desiredPitch = this.frozenPitch;
               } else {
                  desiredYaw = this.yawToward(target);
                  desiredPitch = clampPitch(this.pitchToward(target), 35.0F);
                  class_243 air = vexbot.EffectiveSettings.of(this.bot.method_5820()).vexNav() ? VexAirNav.steer(this.bot, target) : null;
                  if (air != null) {
                     double ax = air.field_1352 - this.bot.method_23317();
                     double az = air.field_1350 - this.bot.method_23321();
                     double ay = air.field_1351 - this.bot.method_33571().field_1351;
                     desiredYaw = (float)Math.toDegrees(Math.atan2(-ax, az));
                     desiredPitch = clampPitch((float)(-Math.toDegrees(Math.atan2(ay, Math.sqrt(ax * ax + az * az)))), 35.0F);
                  }
               }

               if (chargeNow) {
                  if (!this.chargeBoostDone) {
                     if (this.bot.method_6115()) {
                        this.bot.method_6021();
                     }

                     if (gliding && rockets > 0) {
                        this.fireRocket();
                        this.lastRocketTick = this.phaseTick;
                     }

                     this.chargeBoostDone = true;
                  } else {
                     if (!this.bot.method_6115()) {
                        this.bot.method_6019(class_1268.field_5808);
                     }

                     this.doSpearChargeDamage();
                  }
               } else {
                  if (this.bot.method_6115()) {
                     this.bot.method_6021();
                  }

                  this.chargeBoostDone = false;
                  if (gliding && rockets > 0 && this.phaseTick - this.lastRocketTick >= 60) {
                     this.fireRocket();
                     this.lastRocketTick = this.phaseTick;
                  }
               }

               boolean passed = this.modeTick >= 8 && (dist <= 3.5 || this.minApproach < 7.0 && dist > this.minApproach + 3.0);
               if (passed) {
                  if (this.bot.method_6115()) {
                     this.bot.method_6021();
                  }

                  this.flyMode = ElytraSpearController.FlyMode.RETREAT;
                  this.modeTick = 0;
                  this.headingFrozen = false;
               }
            }

            if (climbing) {
               desiredPitch = -38.0F;
            }

            float[] safe = ElytraObstacleGuard.avoid(this.bot, desiredYaw, desiredPitch);
            desiredYaw = safe[0];
            desiredPitch = safe[1];
            this.steer(desiredYaw, desiredPitch);
            if (this.crashGuard.crashed(this.bot)) {
               VexLog.brief(vexbot.VexBot.LOGGER, "[VexBot] '{}' flew into something — breaking off the elytra run", this.bot.method_5820());
               this.abort();
               return false;
            } else if (rockets == 0 && speed < 0.6) {
               this.abort();
               return false;
            } else {
               return true;
            }
         }
      }
   }

   private void steer(float desiredYaw, float desiredPitch) {
      float curYaw = this.bot.method_36454();
      float yawDiff = class_3532.method_15381(curYaw, desiredYaw);
      float yawStep = class_3532.method_15363(yawDiff, -13.0F, 13.0F);
      float newYaw = class_3532.method_15393(curYaw + yawStep);
      float curPitch = this.bot.method_36455();
      float pitchDiff = desiredPitch - curPitch;
      float pitchStep = class_3532.method_15363(pitchDiff, -9.0F, 9.0F);
      float newPitch = class_3532.method_15363(curPitch + pitchStep, -90.0F, 90.0F);
      this.bot.method_36456(newYaw);
      this.bot.method_36457(newPitch);
      this.bot.field_6241 = newYaw;
   }

   private float yawToward(class_1309 target) {
      double dx = target.method_23317() - this.bot.method_23317();
      double dz = target.method_23321() - this.bot.method_23321();
      return dx * dx + dz * dz < 1.0E-4 ? this.bot.method_36454() : (float)Math.toDegrees(Math.atan2(-dx, dz));
   }

   private float yawAwayFrom(class_1309 target) {
      double dx = this.bot.method_23317() - target.method_23317();
      double dz = this.bot.method_23321() - target.method_23321();
      return dx * dx + dz * dz < 1.0E-4 ? this.bot.method_36454() : (float)Math.toDegrees(Math.atan2(-dx, dz));
   }

   private float pitchToward(class_1309 target) {
      double dx = target.method_23317() - this.bot.method_33571().field_1352;
      double dy = target.method_23320() - this.bot.method_33571().field_1351;
      double dz = target.method_23321() - this.bot.method_33571().field_1350;
      double horiz = Math.sqrt(dx * dx + dz * dz);
      return (float)(-Math.toDegrees(Math.atan2(dy, horiz)));
   }

   private static float clampPitch(float pitch, float maxDown) {
      return class_3532.method_15363(pitch, -90.0F, maxDown);
   }

   private double groundClearance() {
      class_3218 level = this.bot.method_51469();
      class_2338 base = this.bot.method_24515();

      for (int i = 0; i < 24; i++) {
         class_2338 p = base.method_10087(i);
         if (!level.method_8320(p).method_26215()) {
            return this.bot.method_23318() - (p.method_10264() + 1);
         }
      }

      return 24.0;
   }

   private void doSpearChargeDamage() {
      class_1799 spear = this.bot.method_31548().method_5438(this.spearSlot);
      if (spear.method_31573(class_3489.field_63257)) {
         class_12123 kw = (class_12123)spear.method_58694(class_9334.field_63632);
         if (kw != null) {
            int useDur = spear.method_7935(this.bot);
            int i = useDur - (kw.comp_4957() + 1);
            if (i < 0) {
               i = 0;
            }

            kw.method_75233(spear, i, this.bot, class_1304.field_6173);
         }
      }
   }

   private void abort() {
      this.crashGuard.reset();
      if (this.bot.method_6115()) {
         this.bot.method_6021();
      }

      if (!this.bot.method_24828()) {
         this.enterPhase(ElytraSpearController.Phase.GLIDE_DOWN);
      } else {
         this.restoreChest();
         InventoryUtils.select(this.bot.method_31548(), this.prevSelected);
         this.cooldown = 60;
         this.enterPhase(ElytraSpearController.Phase.IDLE);
      }
   }

   private boolean tickGlideDown() {
      this.phaseTick++;
      if (this.bot.method_6115()) {
         this.bot.method_6021();
      }

      if (this.phaseTick > 400) {
         this.forceGroundReset();
         return false;
      } else if (this.bot.method_24828()) {
         this.forceGroundReset();
         return false;
      } else {
         class_1799 chest = this.bot.method_6118(class_1304.field_6174);
         if (!chest.method_31574(class_1802.field_8833)) {
            int elytraSlot = this.findElytraInInventory();
            if (elytraSlot >= 0) {
               class_1799 worn = chest.method_7972();
               class_1799 elytra = this.bot.method_31548().method_5438(elytraSlot).method_7972();
               this.bot.method_31548().method_5447(elytraSlot, worn);
               this.bot.method_5673(class_1304.field_6174, elytra);
            }
         }

         this.engageFallFlying();
         this.bot.method_36457(20.0F);
         this.bot.field_6241 = this.bot.method_36454();
         BotCommands.stopMoving(this.server, this.bot.method_5820());
         this.bot.method_5728(false);
         return true;
      }
   }

   private void forceGroundReset() {
      if (this.bot.method_6115()) {
         this.bot.method_6021();
      }

      if (this.bot.method_6128()) {
         this.bot.method_66281();
      }

      if (this.bot.method_24828()) {
         this.ensureChestplateOnGround();
      } else {
         this.restoreChest();
      }

      InventoryUtils.select(this.bot.method_31548(), this.prevSelected);
      this.cooldown = 60;
      this.enterPhase(ElytraSpearController.Phase.IDLE);
   }

   private void enterPhase(ElytraSpearController.Phase p) {
      this.phase = p;
      this.phaseTick = 0;
   }

   private void engageFallFlying() {
      if (!this.bot.method_6128()) {
         ElytraFlight.beginGlide(this.bot);
      }
   }

   private double horizontalDist(class_1309 target) {
      double dx = target.method_23317() - this.bot.method_23317();
      double dz = target.method_23321() - this.bot.method_23321();
      return Math.sqrt(dx * dx + dz * dz);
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

   private void restoreChest() {
      class_1799 chest = this.bot.method_6118(class_1304.field_6174);
      if (chest.method_31574(class_1802.field_8833)) {
         class_1799 elytra = chest.method_7972();
         if (this.hadOriginalChestplate && this.chestSaveSlot >= 0) {
            class_1799 toWear = this.bot.method_31548().method_5438(this.chestSaveSlot).method_7972();
            if (ArmorEvaluator.getSlot(toWear) == class_1304.field_6174 && !toWear.method_31574(class_1802.field_8833)) {
               this.bot.method_5673(class_1304.field_6174, toWear);
               this.bot.method_31548().method_5447(this.chestSaveSlot, elytra);
               return;
            }
         }

         int plateSlot = this.findBestChestplateInInventory();
         if (plateSlot >= 0) {
            this.bot.method_5673(class_1304.field_6174, this.bot.method_31548().method_5438(plateSlot).method_7972());
            this.bot.method_31548().method_5447(plateSlot, elytra);
         } else {
            int elytraStore = this.findElytraStoreSlot();
            if (elytraStore < 0) {
               return;
            }

            this.bot.method_5673(class_1304.field_6174, class_1799.field_8037);
            this.bot.method_31548().method_5447(elytraStore, elytra);
         }
      }
   }

   private void ensureChestplateOnGround() {
      if (this.bot.method_24828()) {
         class_1799 chest = this.bot.method_6118(class_1304.field_6174);
         if (chest.method_31574(class_1802.field_8833)) {
            if (this.bot.method_6128()) {
               this.bot.method_66281();
            }

            int plateSlot = this.findBestChestplateInInventory();
            class_1799 elytra = chest.method_7972();
            if (plateSlot >= 0) {
               this.bot.method_5673(class_1304.field_6174, this.bot.method_31548().method_5438(plateSlot).method_7972());
               this.bot.method_31548().method_5447(plateSlot, elytra);
            } else {
               int store = this.findElytraStoreSlot();
               if (store >= 0) {
                  this.bot.method_5673(class_1304.field_6174, class_1799.field_8037);
                  this.bot.method_31548().method_5447(store, elytra);
               }
            }
         }
      }
   }

   private int ensureSpearInHotbar() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 9; i++) {
         if (inv.method_5438(i).method_31573(class_3489.field_63257)) {
            return i;
         }
      }

      for (int ix = 9; ix < 36; ix++) {
         if (inv.method_5438(ix).method_31573(class_3489.field_63257)) {
            return InventoryUtils.moveToHotbarSafe(inv, ix);
         }
      }

      return -1;
   }

   private int findSpearAnywhere() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 36; i++) {
         if (inv.method_5438(i).method_31573(class_3489.field_63257)) {
            return i;
         }
      }

      return -1;
   }

   private int findBestChestplateInInventory() {
      class_1661 inv = this.bot.method_31548();
      int best = -1;
      double bestScore = -1.0;

      for (int i = 0; i < 36; i++) {
         class_1799 s = inv.method_5438(i);
         if (ArmorEvaluator.getSlot(s) == class_1304.field_6174) {
            double score = ArmorEvaluator.score(s);
            if (score > bestScore) {
               bestScore = score;
               best = i;
            }
         }
      }

      return best;
   }

   private int findElytraInInventory() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 36; i++) {
         class_1799 s = inv.method_5438(i);
         if (ElytraFlight.isUsable(s)) {
            return i;
         }
      }

      return -1;
   }

   private int findFreeHotbarSlot() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 9; i++) {
         if (inv.method_5438(i).method_7960()) {
            return i;
         }
      }

      return -1;
   }

   private int findElytraStoreSlot() {
      int slot = this.findFreeHotbarSlot();
      if (slot >= 0) {
         return slot;
      } else {
         class_1661 inv = this.bot.method_31548();

         for (int i = 9; i < 36; i++) {
            if (inv.method_5438(i).method_7960()) {
               return i;
            }
         }

         return -1;
      }
   }

   private boolean isTargetAirborne(class_1309 target) {
      if (target == null || target.method_24828()) {
         return false;
      } else if (target.method_6128()) {
         return true;
      } else {
         return target.method_6123() ? true : target.method_23318() - this.bot.method_23318() > 4.0;
      }
   }

   private int countItem(class_1792 item) {
      return InventoryWatcher.count(this.bot, item);
   }

   private static enum FlyMode {
      RETREAT,
      APPROACH;
   }

   private static enum Phase {
      IDLE,
      EQUIPPING,
      LAUNCHING,
      FLYING,
      GLIDE_DOWN;
   }
}
