package vexbot.bot.ai;

import java.util.Random;
import net.minecraft.class_1268;
import net.minecraft.class_1304;
import net.minecraft.class_1309;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_243;
import net.minecraft.class_3222;
import net.minecraft.class_3489;
import net.minecraft.server.MinecraftServer;
import vexbot.compat.McCompat;
import vexbot.settings.TechniqueConfig;
import vexbot.util.BotCommands;
import vexbot.util.BotMath;
import vexbot.util.ElytraFlight;
import vexbot.util.EquipmentSync;
import vexbot.util.InventoryUtils;
import vexbot.util.StunSlam;

public final class WindBurstElytraController {
   private static final double LAUNCH_VEL_THRESHOLD = 0.35;
   private static final double DIVE_TARGET_HEIGHT = 10.0;
   private static final int CLIMB_TICK_CAP = 40;
   private static final double DIVE_STANDOFF = 3.0;
   private static final double DIVE_LEAD_TICKS = 4.0;
   private static final double UNEQUIP_HEIGHT = 3.0;
   private static final double SMASH_RANGE = 8.0;
   private static final double MIN_FALL_DIST = 1.5;
   private static final int COOLDOWN_TICKS = 10;
   private static final int MAX_PHASE_TICKS = 200;
   private static final int ARM_WINDOW_TICKS = 60;
   private WindBurstElytraController.Phase phase = WindBurstElytraController.Phase.IDLE;
   private int phaseTick = 0;
   private int cooldown = 0;
   private int armTicksLeft = 0;
   private int maceSlot = -1;
   private int chestSaveSlot = -1;
   private int elytraFromSlot = -1;
   private int prevSelected = 0;
   private boolean diveRocketFired = false;
   private int diveSide = 1;
   private double sideX = 0.0;
   private double sideZ = 0.0;
   private double lastTgtX = Double.NaN;
   private double lastTgtZ = Double.NaN;
   private final DiveLead diveLead = new DiveLead();
   private final DiveCover cover = new DiveCover();
   private double diveOffX;
   private double diveOffZ;
   private static final Random RNG = new Random();
   private final StunSlam stunSlam = new StunSlam();
   private final class_3222 bot;
   private final MinecraftServer server;

   private double smashHitRange() {
      return new vexbot.EffectiveSettings(this.bot.method_5820()).attackRange();
   }

   public WindBurstElytraController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
   }

   public boolean isExecuting() {
      return this.phase != WindBurstElytraController.Phase.IDLE;
   }

   public void reset() {
      if (this.phase != WindBurstElytraController.Phase.IDLE) {
         this.abort();
      }
   }

   public void armAfterSmash() {
      if (this.phase == WindBurstElytraController.Phase.IDLE && this.cooldown == 0) {
         this.armTicksLeft = 60;
      }
   }

   public boolean tick(class_1309 target, double dist) {
      if (this.cooldown > 0) {
         this.cooldown--;
      }

      if (this.armTicksLeft > 0) {
         this.armTicksLeft--;
      }
      return switch (this.phase) {
         case IDLE -> this.tickIdle(target);
         case EQUIPPING -> this.tickEquipping();
         case GLIDING -> this.tickGliding(target);
         case APEX_UNEQUIP -> this.tickApexUnequip(target);
         case APEX_REEQUIP -> this.tickApexReequip(target);
         case DIVING -> this.tickDiving(target);
         case UNEQUIPPING -> this.tickUnequipping();
         case SMASHING -> this.tickSmashing(target);
      };
   }

   private boolean tickIdle(class_1309 target) {
      if (!vexbot.EffectiveSettings.of(this.bot.method_5820()).techniques().diveBomb) {
         return false;
      } else if (target == null || !target.method_5805()) {
         return false;
      } else if (this.cooldown > 0) {
         return false;
      } else if (this.armTicksLeft <= 0) {
         return false;
      } else if (this.bot.method_24828()) {
         return false;
      } else {
         boolean rising = this.bot.method_18798().field_1351 >= 0.35;
         boolean highEnough = this.bot.method_23318() - target.method_23318() >= 10.0;
         if (!rising && !highEnough) {
            return false;
         } else if (this.lostCover(target)) {
            return false;
         } else if (!ElytraSkill.continueChain(this.bot)) {
            this.armTicksLeft = 0;
            return false;
         } else {
            this.maceSlot = this.findMaceInHotbar();
            if (this.maceSlot < 0) {
               return false;
            } else {
               class_1799 chest = this.bot.method_6118(class_1304.field_6174);
               if (ElytraFlight.isUsable(chest)) {
                  this.elytraFromSlot = -1;
                  this.chestSaveSlot = -1;
               } else {
                  this.elytraFromSlot = this.findElytraInInventory();
                  if (this.elytraFromSlot < 0) {
                     return false;
                  }
               }

               this.prevSelected = InventoryUtils.selected(this.bot.method_31548());
               this.armTicksLeft = 0;
               this.enterPhase(WindBurstElytraController.Phase.EQUIPPING);
               return true;
            }
         }
      }
   }

   private boolean tickEquipping() {
      this.phaseTick++;
      if (this.phaseTick > 30) {
         this.abort();
         return false;
      } else if (this.elytraFromSlot == -1) {
         this.engageFallFlying();
         this.enterPhase(WindBurstElytraController.Phase.GLIDING);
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

         class_1799 chest = this.bot.method_6118(class_1304.field_6174);
         if (chest.method_31574(class_1802.field_8833)) {
            this.engageFallFlying();
            this.enterPhase(WindBurstElytraController.Phase.GLIDING);
         }

         return true;
      }
   }

   private boolean tickGliding(class_1309 target) {
      this.phaseTick++;
      if (target == null || !target.method_5805()) {
         this.abort();
         return false;
      } else if (this.phaseTick > 200) {
         this.abort();
         return false;
      } else if (this.bot.method_24828() && this.phaseTick > 5) {
         this.abort();
         return false;
      } else if (this.lostCover(target)) {
         this.abort();
         return false;
      } else {
         this.engageFallFlying();
         InventoryUtils.select(this.bot.method_31548(), this.maceSlot);
         if (this.phaseTick == 1) {
            this.bot.method_36457(-90.0F);
         }

         double heightAboveTarget = this.bot.method_23318() - target.method_23318();
         boolean atApex = this.phaseTick >= 4 && this.bot.method_18798().field_1351 <= 0.0;
         if (!(heightAboveTarget >= 10.0) && !atApex && this.phaseTick <= 40) {
            class_243 eye = this.bot.method_33571();
            double yr = Math.toRadians(this.bot.method_36454());
            this.smoothAimAtPoint(eye.field_1352 - Math.sin(yr), eye.field_1351 + 50.0, eye.field_1350 + Math.cos(yr), 12.0);
            return true;
         } else {
            this.enterPhase(WindBurstElytraController.Phase.APEX_UNEQUIP);
            return true;
         }
      }
   }

   private boolean tickApexUnequip(class_1309 target) {
      this.phaseTick++;
      if (target == null || !target.method_5805()) {
         this.abort();
         return false;
      } else if (this.phaseTick > 30) {
         this.abort();
         return false;
      } else if (this.lostCover(target)) {
         this.abort();
         return false;
      } else {
         if (this.phaseTick == 1) {
            if (this.chestSaveSlot < 0) {
               this.chestSaveSlot = this.findFreeSlot();
               if (this.chestSaveSlot < 0) {
                  this.aimAt(target, true);
                  this.enterPhase(WindBurstElytraController.Phase.DIVING);
                  return true;
               }
            }

            this.swapChestEquipment();
         }

         this.aimAt(target, true);
         if (this.phaseTick > 3 && !this.bot.method_6128()) {
            this.enterPhase(WindBurstElytraController.Phase.APEX_REEQUIP);
         }

         return true;
      }
   }

   private boolean tickApexReequip(class_1309 target) {
      this.phaseTick++;
      if (target == null || !target.method_5805()) {
         this.abort();
         return false;
      } else if (this.phaseTick > 10) {
         this.abort();
         return false;
      } else if (this.lostCover(target)) {
         this.abort();
         return false;
      } else {
         if (this.phaseTick == 1) {
            this.swapChestEquipment();
         }

         this.aimAt(target, true);
         if (this.phaseTick >= 2) {
            this.enterPhase(WindBurstElytraController.Phase.DIVING);
         }

         return true;
      }
   }

   private boolean tickDiving(class_1309 target) {
      this.phaseTick++;
      if (target == null || !target.method_5805()) {
         this.abort();
         return false;
      } else if (this.phaseTick > 200) {
         this.abort();
         return false;
      } else if (this.lostCover(target)) {
         this.abort();
         return false;
      } else {
         if (this.phaseTick == 1) {
            this.diveRocketFired = false;
            this.lastTgtX = Double.NaN;
            this.lastTgtZ = Double.NaN;
            double[] off = ElytraSkill.diveOffset(this.bot);
            this.diveOffX = off[0];
            this.diveOffZ = off[1];
         }

         double steer = ElytraSkill.steer(this.bot);
         this.engageFallFlying();
         BotCommands.stopMoving(this.server, this.bot.method_5820());
         this.bot.method_5728(false);
         boolean targetStationary = !this.diveLead.moving(target);
         double aimOffX = 0.0;
         double aimOffZ = 0.0;
         if (target.method_6039() && this.backstabAllowed() && this.bot.method_5739(target) > 4.0) {
            class_243 look = target.method_5720().method_1029();
            aimOffX = -look.field_1352 * 2.0;
            aimOffZ = -look.field_1350 * 2.0;
         }

         aimOffX += this.diveOffX;
         aimOffZ += this.diveOffZ;
         double hx = target.method_23317() + aimOffX - this.bot.method_23317();
         double hz = target.method_23321() + aimOffZ - this.bot.method_23321();
         double hd = Math.sqrt(hx * hx + hz * hz);
         if (targetStationary) {
            if (hd <= 1.2) {
               this.bot.method_36457(90.0F);
               this.bot.field_6241 = this.bot.method_36454();
               class_243 dm = this.bot.method_18798();
               this.bot.method_18800(hx * 0.25 * steer, dm.field_1351, hz * 0.25 * steer);
            } else {
               this.smoothAimAtPoint(target.method_23317(), target.method_23318(), target.method_23321(), 22.0);
               if (this.bot.method_36455() < 60.0F) {
                  this.bot.method_36457(60.0F);
               }

               class_243 dm = this.bot.method_18798();
               double step = Math.min(0.35, hd * 0.4) * steer;
               this.bot.method_18800(hx / hd * step, dm.field_1351, hz / hd * step);
            }

            this.lastTgtX = target.method_23317();
            this.lastTgtZ = target.method_23321();
         } else {
            this.lastTgtX = target.method_23317();
            this.lastTgtZ = target.method_23321();
            int eta = Math.max(
               4, DiveLead.ticksToDrop(Math.max(0.0, this.bot.method_23318() - target.method_23318() - 1.0), this.bot.method_18798().field_1351)
            );
            class_243 aimPt = this.diveLead.lead(target, eta);
            double aimY = target.method_23318() + target.method_17682() * 0.5;
            this.smoothAimAtPoint(aimPt.field_1352 + aimOffX, aimY, aimPt.field_1350 + aimOffZ, 22.0);
         }

         if (!this.diveRocketFired
            && this.bot.method_6128()
            && (this.bot.method_36455() >= 45.0F || this.phaseTick >= 8)
            && new vexbot.EffectiveSettings(this.bot.method_5820()).techniques().rocketMace) {
            this.fireRocket();
            this.diveRocketFired = true;
         }

         InventoryUtils.select(this.bot.method_31548(), this.maceSlot);
         double heightAboveTarget = this.bot.method_23318() - target.method_23318();
         double dist = this.bot.method_5739(target);
         if (heightAboveTarget <= 3.0 || dist <= 8.0) {
            this.enterPhase(WindBurstElytraController.Phase.UNEQUIPPING);
         }

         return true;
      }
   }

   private boolean tickUnequipping() {
      this.phaseTick++;
      if (this.phaseTick == 1) {
         class_1799 chest = this.bot.method_6118(class_1304.field_6174);
         if (chest.method_31574(class_1802.field_8833)) {
            class_1661 inv = this.bot.method_31548();
            class_1799 saved = this.chestSaveSlot >= 0 ? inv.method_5438(this.chestSaveSlot) : class_1799.field_8037;
            if (this.chestSaveSlot < 0 || !saved.method_7960() && !isChestplate(saved)) {
               int store = this.findFreeSlot();
               if (store >= 0) {
                  this.bot.method_5673(class_1304.field_6174, class_1799.field_8037);
                  inv.method_5447(store, chest.method_7972());
               }
            } else {
               this.bot.method_5673(class_1304.field_6174, saved.method_7972());
               inv.method_5447(this.chestSaveSlot, chest.method_7972());
            }

            this.bot.method_66281();
         }

         InventoryUtils.select(this.bot.method_31548(), this.maceSlot);
      }

      if (this.phaseTick > 10 && this.bot.method_6128()) {
         this.abort();
         return false;
      } else {
         if (!this.bot.method_6128()) {
            this.enterPhase(WindBurstElytraController.Phase.SMASHING);
         }

         return true;
      }
   }

   private boolean tickSmashing(class_1309 target) {
      this.phaseTick++;
      if (target == null || !target.method_5805()) {
         this.abort();
         return false;
      } else if (this.phaseTick > 60) {
         this.abort();
         return false;
      } else {
         InventoryUtils.select(this.bot.method_31548(), this.maceSlot);
         this.aimAtPoint(target.method_23317(), target.method_23320(), target.method_23321());
         double dist = this.bot.method_5739(target);
         boolean inRange = dist <= this.smashHitRange();
         boolean hasFall = this.bot.field_6017 > 1.5 && MaceSmashGates.botMayUseSmashFallBonus(this.bot);
         boolean landed = this.bot.method_24828() && this.phaseTick > 3;
         BotCommands.stopMoving(this.server, this.bot.method_5820());
         this.bot.method_5728(false);
         if (!this.bot.method_24828()) {
            class_243 aimPt = this.diveLead
               .lead(target, DiveLead.ticksToDrop(this.bot.method_23318() - target.method_23320(), this.bot.method_18798().field_1351))
               .method_1031(this.diveOffX, 0.0, this.diveOffZ);
            double hx = aimPt.field_1352 - this.bot.method_23317();
            double hz = aimPt.field_1350 - this.bot.method_23321();
            double hd = Math.sqrt(hx * hx + hz * hz);
            if (hd > 0.05) {
               double step = Math.min(0.42, hd * 0.5) * ElytraSkill.steer(this.bot);
               class_243 dm = this.bot.method_18798();
               this.bot.method_18800(hx / hd * step, dm.field_1351, hz / hd * step);
            }
         }

         if (inRange && hasFall) {
            if (this.bot.method_6057(target)) {
               this.bot.method_5728(true);
               vexbot.EffectiveSettings ssEffs = vexbot.EffectiveSettings.of(this.bot.method_5820());
               TechniqueConfig ssCfg = ssEffs.techniques();
               boolean mayAirSlam = ssCfg.elytraStunSlam && ssEffs.difficultyParams().elytraMaceLevel >= 4;
               StunSlam.Result ssRes = this.stunSlam.tick(this.bot, target, this.findAxeSlot(), this.maceSlot, ssCfg.stunSlamVariant, mayAirSlam, ssEffs);
               if (ssRes == StunSlam.Result.HOLD) {
                  return true;
               } else {
                  if (ssRes != StunSlam.Result.SMASHED) {
                     InventoryUtils.select(this.bot.method_31548(), this.maceSlot);
                     EquipmentSync.syncNow(this.bot);
                     if (!ElytraSkill.whiff(this.bot)) {
                        this.bot.method_7324(target);
                     }

                     McCompat.swing(this.bot, class_1268.field_5808);
                  }

                  this.cooldown = 0;
                  this.diveSide *= -1;
                  if (this.equipElytraNow()) {
                     this.engageFallFlying();
                     this.enterPhase(WindBurstElytraController.Phase.GLIDING);
                  } else {
                     InventoryUtils.select(this.bot.method_31548(), this.prevSelected);
                     this.armTicksLeft = 60;
                     this.enterPhase(WindBurstElytraController.Phase.IDLE);
                  }

                  return false;
               }
            } else if (landed) {
               this.abort();
               return false;
            } else {
               return true;
            }
         } else if (landed) {
            this.abort();
            return false;
         } else {
            return true;
         }
      }
   }

   private void enterPhase(WindBurstElytraController.Phase p) {
      this.phase = p;
      this.phaseTick = 0;
   }

   private boolean equipElytraNow() {
      class_1799 chest = this.bot.method_6118(class_1304.field_6174);
      if (ElytraFlight.isUsable(chest)) {
         return true;
      } else {
         int slot = this.findElytraInInventory();
         if (slot < 0) {
            return false;
         } else {
            class_1799 elytra = this.bot.method_31548().method_5438(slot).method_7972();
            this.bot.method_31548().method_5447(slot, class_1799.field_8037);
            if (!chest.method_7960()) {
               this.chestSaveSlot = this.findFreeHotbarSlot();
               if (this.chestSaveSlot < 0) {
                  this.chestSaveSlot = slot;
               }

               this.bot.method_31548().method_5447(this.chestSaveSlot, chest.method_7972());
            } else {
               this.chestSaveSlot = -1;
            }

            this.bot.method_5673(class_1304.field_6174, elytra);
            return true;
         }
      }
   }

   private boolean lostCover(class_1309 target) {
      return target.method_24828() && !this.cover.reachable(target, this.bot.field_6012);
   }

   private void abort() {
      if (this.bot.method_24828()) {
         this.restoreChest();
      } else {
         ElytraFlight.beginGlide(this.bot);
      }

      InventoryUtils.select(this.bot.method_31548(), this.prevSelected);
      this.cooldown = 5;
      this.enterPhase(WindBurstElytraController.Phase.IDLE);
   }

   private void restoreChest() {
      class_1799 chest = this.bot.method_6118(class_1304.field_6174);
      if (chest.method_31574(class_1802.field_8833) && this.chestSaveSlot >= 0) {
         class_1799 saved = this.bot.method_31548().method_5438(this.chestSaveSlot);
         if (!saved.method_7960() && !isChestplate(saved)) {
            return;
         }

         class_1799 chestplate = saved.method_7972();
         this.bot.method_5673(class_1304.field_6174, chestplate);
         this.bot.method_31548().method_5447(this.chestSaveSlot, chest.method_7972());
      }
   }

   private void swapChestEquipment() {
      if (this.chestSaveSlot >= 0) {
         class_1661 inv = this.bot.method_31548();
         class_1799 worn = this.bot.method_6118(class_1304.field_6174).method_7972();
         class_1799 saved = inv.method_5438(this.chestSaveSlot);
         boolean wantPlate = worn.method_31574(class_1802.field_8833);
         if (!saved.method_7960() && (wantPlate ? !isChestplate(saved) : !saved.method_31574(class_1802.field_8833))) {
            int found = -1;

            for (int i = 0; i < 36 && found < 0; i++) {
               class_1799 s = inv.method_5438(i);
               if (wantPlate ? isChestplate(s) : s.method_31574(class_1802.field_8833)) {
                  found = i;
               }
            }

            if (found < 0) {
               return;
            }

            this.chestSaveSlot = found;
            saved = inv.method_5438(found);
         }

         this.bot.method_5673(class_1304.field_6174, saved.method_7972());
         inv.method_5447(this.chestSaveSlot, worn);
      }
   }

   private void engageFallFlying() {
      if (!this.bot.method_6128()) {
         ElytraFlight.beginGlide(this.bot);
      }
   }

   private boolean backstabAllowed() {
      TechniqueConfig t = new vexbot.EffectiveSettings(this.bot.method_5820()).techniques();
      return t.elytraBackstab && !t.stunSlamEnabled();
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

   private void aimAt(class_1309 target, boolean steep) {
      double dx = target.method_23317() - this.bot.method_33571().field_1352;
      double dy = target.method_23320() - this.bot.method_33571().field_1351;
      double dz = target.method_23321() - this.bot.method_33571().field_1350;
      double horiz = Math.sqrt(dx * dx + dz * dz);
      float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
      float pitch = (float)(-Math.toDegrees(Math.atan2(dy, horiz)));
      if (steep) {
         pitch = Math.max(pitch, 60.0F);
      }

      this.bot.method_36456(yaw);
      this.bot.method_36457(pitch);
      this.bot.field_6241 = yaw;
   }

   private void aimAtPoint(double x, double y, double z) {
      float[] look = BotMath.diveLookAngles(
         this.bot.method_36454(),
         x - this.bot.method_33571().field_1352,
         y - this.bot.method_33571().field_1351,
         z - this.bot.method_33571().field_1350,
         this.bot.method_6128()
      );
      float yaw = look[0];
      float pitch = look[1];
      this.bot.method_36456(yaw);
      this.bot.method_36457(pitch);
      this.bot.field_6241 = yaw;
   }

   private void smoothAimAtPoint(double x, double y, double z, double maxStepDeg) {
      double dx = x - this.bot.method_33571().field_1352;
      double dy = y - this.bot.method_33571().field_1351;
      double dz = z - this.bot.method_33571().field_1350;
      double horiz = Math.sqrt(dx * dx + dz * dz);
      float wantYaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
      float wantPitch = (float)(-Math.toDegrees(Math.atan2(dy, horiz)));
      float newYaw = approachAngle(this.bot.method_36454(), wantYaw, (float)maxStepDeg);
      float newPitch = approachAngle(this.bot.method_36455(), wantPitch, (float)maxStepDeg);
      this.bot.method_36456(newYaw);
      this.bot.method_36457(newPitch);
      this.bot.field_6241 = newYaw;
   }

   private static float approachAngle(float cur, float want, float maxStep) {
      float delta = (want - cur) % 360.0F;
      if (delta > 180.0F) {
         delta -= 360.0F;
      }

      if (delta < -180.0F) {
         delta += 360.0F;
      }

      if (delta > maxStep) {
         delta = maxStep;
      }

      if (delta < -maxStep) {
         delta = -maxStep;
      }

      return cur + delta;
   }

   private int findAxeSlot() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 9; i++) {
         if (inv.method_5438(i).method_31573(class_3489.field_42612)) {
            return i;
         }
      }

      return -1;
   }

   private int findMaceInHotbar() {
      class_1661 inv = this.bot.method_31548();
      int best = -1;
      double bestScore = -1.0;

      for (int i = 0; i < 9; i++) {
         class_1799 s = inv.method_5438(i);
         if (s.method_31574(class_1802.field_49814)) {
            double score = ItemEvaluator.scoreMace(s);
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

   private int findFreeSlot() {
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

   private static boolean isChestplate(class_1799 s) {
      return !s.method_31574(class_1802.field_8833) && ArmorEvaluator.getSlot(s) == class_1304.field_6174;
   }

   private static enum Phase {
      IDLE,
      EQUIPPING,
      GLIDING,
      APEX_UNEQUIP,
      APEX_REEQUIP,
      DIVING,
      UNEQUIPPING,
      SMASHING;
   }
}
