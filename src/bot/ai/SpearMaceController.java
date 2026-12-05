package vexbot.bot.ai;

import java.util.Random;
import net.minecraft.class_12125;
import net.minecraft.class_1268;
import net.minecraft.class_1304;
import net.minecraft.class_1309;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1887;
import net.minecraft.class_243;
import net.minecraft.class_2960;
import net.minecraft.class_3222;
import net.minecraft.class_3489;
import net.minecraft.class_5321;
import net.minecraft.class_6880;
import net.minecraft.class_9304;
import net.minecraft.class_9334;
import net.minecraft.class_2902.class_2903;
import net.minecraft.server.MinecraftServer;
import vexbot.bot.InventoryWatcher;
import vexbot.compat.McCompat;
import vexbot.settings.TechniqueConfig;
import vexbot.util.BotCommands;
import vexbot.util.EquipmentSync;
import vexbot.util.HeldShow;
import vexbot.util.InventoryUtils;
import vexbot.util.StunSlam;
import vexbot.util.SwapEngine;
import vexbot.util.VexLog;

public final class SpearMaceController {
   private static final double DASH_TRIGGER_HORIZ = 3.0;
   private static final double FULL_DASH_DIST = 14.0;
   private static final double LUNGE_IMPULSE = 1.374;
   private static final double AIR_DRAG = 0.91;
   private static final float DASH_PITCH_MAX = 75.0F;
   private static final double SPEAR_REACH = 4.5;
   private static final double OVERSHOOT_SPEED = 0.2;
   private static final int DASH_INTERVAL_TICKS = 4;
   private static final int DASH_SHOW_TICKS = 10;
   private static final double DASH_CHAIN_SPEED = 0.45;
   private static final double ABOVE_HORIZ_THRESHOLD = 1.8;
   private static final double MIN_FALL_DIST = 1.5;
   private static final double TRIGGER_RANGE = 40.0;
   private static final int COOLDOWN_TICKS = 100;
   private static final double WINDBURST_LAUNCH_VEL = 0.4;
   private static final int MAX_RISING_TICKS = 60;
   private static final int MAX_DASH_TICKS = 90;
   private int dashesThisCombo = 0;
   private double lastDashGap = Double.MAX_VALUE;
   private boolean flyPastHit = false;
   private int lastDashTick = -100;
   private int tickCounter = 0;
   private boolean spearPopActive = false;
   private boolean spearPopOffhand = false;
   private int spearStunStep = 0;
   private boolean wcCancelUsed = false;
   private static final int MAX_SMASH_TICKS = 50;
   private static final int MAX_RECOVERY_TICKS = 30;
   private static final double AIRBORNE_START_VEL = 0.4;
   private static final double AIRBORNE_DASH_MIN_HEIGHT = 2.5;
   private SpearMaceController.Phase phase = SpearMaceController.Phase.IDLE;
   private int phaseTick = 0;
   private int cooldown = 0;
   private int spearSlot = -1;
   private int maceSlot = -1;
   private int windChargeSlot = -1;
   private int prevSlot = 0;
   private static final Random RNG = new Random();
   private final StunSlam stunSlam = new StunSlam();
   private final class_3222 bot;
   private final MinecraftServer server;

   private double smashRange() {
      return new vexbot.EffectiveSettings(this.bot.method_5820()).attackRange();
   }

   private void endSpearPop() {
      if (this.bot.method_6115()) {
         this.bot.method_6021();
      }

      if (this.spearPopOffhand) {
         OffhandManager.unpark(this.bot);
         this.spearPopOffhand = false;
      }

      this.spearPopActive = false;
      InventoryUtils.select(this.bot.method_31548(), this.maceSlot);
      EquipmentSync.syncNow(this.bot);
   }

   public SpearMaceController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
   }

   public boolean tick(class_1309 target, double dist) {
      this.tickCounter++;
      if (this.cooldown > 0) {
         this.cooldown--;
      }
      return switch (this.phase) {
         case IDLE -> this.tickIdle(target, dist);
         case LAUNCHING -> this.tickLaunching();
         case RISING -> this.tickRising(target);
         case DASHING -> this.tickDashing(target);
         case SMASHING -> this.tickSmashing(target);
         case RECOVERY -> this.tickRecovery(target);
      };
   }

   public boolean canCloseGap(double dist) {
      if (this.cooldown > 0) {
         return false;
      } else if (!(dist < 3.0) && !(dist > 40.0)) {
         TechniqueConfig cfg = new vexbot.EffectiveSettings(this.bot.method_5820()).techniques();
         return !cfg.spearMacing ? false : this.comboItemsPresent();
      } else {
         return false;
      }
   }

   public boolean isExecuting() {
      return this.phase != SpearMaceController.Phase.IDLE;
   }

   public void reset() {
      if (this.phase != SpearMaceController.Phase.IDLE && this.bot.method_24828()) {
         this.abort();
      }
   }

   private boolean tickIdle(class_1309 target, double dist) {
      if (!vexbot.EffectiveSettings.of(this.bot.method_5820()).techniques().spearMacing) {
         return false;
      } else {
         if (this.spearSlot >= 0) {
            this.recoverSpearToHotbar();
         }

         if (target == null || !target.method_5805()) {
            return false;
         } else if (this.cooldown > 0) {
            return false;
         } else if (dist > 40.0) {
            return false;
         } else {
            boolean onGroundStart = this.bot.method_24828();
            double dxIdle = this.bot.method_23317() - target.method_23317();
            double dzIdle = this.bot.method_23321() - target.method_23321();
            double horizIdle = Math.sqrt(dxIdle * dxIdle + dzIdle * dzIdle);
            boolean airborneAbove = !onGroundStart && target.method_24828() && this.bot.method_23318() - target.method_23318() >= 2.5 && horizIdle >= 3.0;
            boolean airborneRising = !onGroundStart && !airborneAbove && this.bot.method_18798().field_1351 >= 0.4;
            if (!onGroundStart && !airborneAbove && !airborneRising) {
               return false;
            } else if (onGroundStart && this.bot.method_7357().method_7904(new class_1799(class_1802.field_49098))) {
               return false;
            } else {
               this.spearSlot = this.findLungeSpearSlot();
               this.maceSlot = this.findWindBurstMaceSlot();
               this.windChargeSlot = this.findWindChargeSlot();
               if (this.spearSlot < 0 || this.maceSlot < 0) {
                  return false;
               } else if (onGroundStart && this.windChargeSlot < 0) {
                  return false;
               } else if (!vexbot.EffectiveSettings.of(this.bot.method_5820()).roll()) {
                  return false;
               } else {
                  this.prevSlot = InventoryUtils.selected(this.bot.method_31548());
                  if (onGroundStart) {
                     this.enterPhase(SpearMaceController.Phase.LAUNCHING);
                  } else if (airborneAbove) {
                     this.enterPhase(SpearMaceController.Phase.DASHING);
                  } else {
                     this.enterPhase(SpearMaceController.Phase.RISING);
                  }

                  return true;
               }
            }
         }
      }
   }

   private boolean tickLaunching() {
      this.phaseTick++;
      BotCommands.stopMoving(this.server, this.bot.method_5820());
      this.bot.method_5728(false);
      InventoryUtils.select(this.bot.method_31548(), this.windChargeSlot);
      this.bot.method_36457(80.0F);
      if (this.phaseTick >= 2) {
         BotCommands.jumpOnce(this.server, this.bot.method_5820());
         this.fireWindCharge();
         this.enterPhase(SpearMaceController.Phase.RISING);
      }

      return true;
   }

   private boolean tickRising(class_1309 target) {
      this.phaseTick++;
      if (target == null || !target.method_5805()) {
         this.abort();
         return false;
      } else if (!this.comboItemsPresent()) {
         this.abort();
         return false;
      } else if (this.phaseTick > 60) {
         this.abort();
         return false;
      } else {
         this.recoverSpearToHotbar();
         class_1661 inv = this.bot.method_31548();
         InventoryUtils.select(inv, this.holdSlotForCharge());
         this.faceTarget(target);
         this.driftToward(target);
         double yVel = this.bot.method_18798().field_1351;
         double peakThreshold = -0.05 - RNG.nextDouble() * 0.03;
         if (yVel >= peakThreshold) {
            return true;
         } else {
            double dx = this.bot.method_23317() - target.method_23317();
            double dz = this.bot.method_23321() - target.method_23321();
            double horizDist = Math.sqrt(dx * dx + dz * dz);
            double triggerFuzz = 3.0 + (RNG.nextDouble() - 0.5) * 4.0;
            boolean dashAllowed = new vexbot.EffectiveSettings(this.bot.method_5820()).useSpearDash();
            if (!(horizDist <= triggerFuzz) && dashAllowed) {
               this.enterPhase(SpearMaceController.Phase.DASHING);
            } else {
               InventoryUtils.select(this.bot.method_31548(), this.maceSlot);
               this.enterPhase(SpearMaceController.Phase.SMASHING);
            }

            return true;
         }
      }
   }

   private boolean tickDashing(class_1309 target) {
      this.phaseTick++;
      if (target == null || !target.method_5805()) {
         this.abort();
         return false;
      } else if (!this.comboItemsPresent()) {
         this.abort();
         return false;
      } else if (this.phaseTick <= 90 && !this.bot.method_24828()) {
         this.recoverSpearToHotbar();
         double gapPast = Math.hypot(this.bot.method_23317() - target.method_23317(), this.bot.method_23321() - target.method_23321());
         boolean leaving = gapPast > this.lastDashGap + 0.2;
         this.lastDashGap = gapPast;
         if (leaving && this.spearSlot >= 0 && this.bot.method_5739(target) <= 4.5 && this.bot.method_7261(0.0F) > 0.9F) {
            this.faceTarget(target);
            this.bot.method_5636(this.bot.method_36454());
            this.performFlyPastJab(target);
            this.flyPastHit = true;
            return true;
         } else {
            this.faceForDash(target);
            double horizSpeed = this.bot.method_18798().method_37267();
            TechniqueConfig smCfg = new vexbot.EffectiveSettings(this.bot.method_5820()).techniques();
            boolean chainOk = smCfg.dashChain || this.dashesThisCombo == 0;
            double gapNow = Math.hypot(this.bot.method_23317() - target.method_23317(), this.bot.method_23321() - target.method_23321());
            if (smCfg.dashChain
               && gapNow > 14.0
               && this.bot.method_18798().field_1351 < -0.35
               && horizSpeed < 0.35
               && this.windChargeSlot >= 0
               && this.windChargeSlot <= 8
               && SwapEngine.fireWindChargeDown(this.bot, this.windChargeSlot)) {
               return true;
            } else {
               boolean correcting = this.flyPastHit || gapNow > 3.6 && leaving;
               double speedGate = correcting ? 0.9 : 0.45;
               boolean cadenceOk = this.tickCounter - this.lastDashTick >= 4;
               if (cadenceOk && horizSpeed < speedGate && chainOk) {
                  this.flyPastHit = false;
                  this.dashesThisCombo++;
                  this.performSpearDash(target);
               } else {
                  InventoryUtils.select(this.bot.method_31548(), this.holdSlotForCharge());
               }

               double dx = this.bot.method_23317() - target.method_23317();
               double dz = this.bot.method_23321() - target.method_23321();
               double horizDist = Math.sqrt(dx * dx + dz * dz);
               double aboveThreshFuzz = 1.8 + RNG.nextDouble() * 0.5;
               if (horizDist <= aboveThreshFuzz) {
                  InventoryUtils.select(this.bot.method_31548(), this.maceSlot);
                  this.enterPhase(SpearMaceController.Phase.SMASHING);
               }

               return true;
            }
         }
      } else {
         this.recoverSpearToHotbar();
         InventoryUtils.select(this.bot.method_31548(), this.maceSlot);
         this.enterPhase(SpearMaceController.Phase.SMASHING);
         return true;
      }
   }

   private boolean tickSmashing(class_1309 target) {
      this.phaseTick++;
      if (target == null || !target.method_5805()) {
         this.abort();
         return false;
      } else if (!this.comboItemsPresent()) {
         this.abort();
         return false;
      } else if (this.phaseTick > 50) {
         this.abort();
         return false;
      } else {
         this.recoverSpearToHotbar();
         InventoryUtils.select(this.bot.method_31548(), this.maceSlot);
         this.faceTarget(target);
         this.driftToward(target);
         double dist = this.bot.method_5739(target);
         boolean inRange = dist <= this.smashRange();
         boolean hasFall = this.bot.field_6017 > 1.5 && MaceSmashGates.botMayUseSmashFallBonus(this.bot);
         boolean landed = this.bot.method_24828() && this.phaseTick > 3;
         TechniqueConfig smTech = new vexbot.EffectiveSettings(this.bot.method_5820()).techniques();
         boolean fastFall = this.bot.method_18798().field_1351 <= -0.3;
         if (smTech.spearDoublePop && !target.method_6039() && fastFall && dist >= 2.2 && dist <= 4.5 && this.spearSlot >= 0) {
            if (!this.spearPopActive) {
               this.spearPopActive = true;
               if (smTech.spearDoublePopOffhand) {
                  this.spearPopOffhand = OffhandManager.park(this.bot, this.spearSlot, 30);
               }

               if (!this.spearPopOffhand) {
                  InventoryUtils.select(this.bot.method_31548(), this.spearSlot);
                  EquipmentSync.syncNow(this.bot);
               }

               SwapEngine.useDown(this.bot, this.spearPopOffhand ? class_1268.field_5810 : class_1268.field_5808);
            }

            this.faceTarget(target);
            if (landed || this.phaseTick > 46) {
               this.endSpearPop();
            }

            return true;
         } else {
            if (this.spearPopActive) {
               this.endSpearPop();
            }

            if (this.spearStunStep == 1 && fastFall && dist >= 2.2 && dist <= 4.3 && this.spearSlot >= 0) {
               InventoryUtils.select(this.bot.method_31548(), this.spearSlot);
               EquipmentSync.syncNow(this.bot);
               SwapEngine.useDown(this.bot, class_1268.field_5808);
               this.spearPopActive = true;
               this.spearStunStep = 0;
               this.faceTarget(target);
               return true;
            } else {
               if (smTech.spearStunSlam && target.method_6039() && fastFall && dist >= 2.2 && dist <= 4.3 && this.spearSlot >= 0 && hasFall) {
                  int axe = this.findAxeSlot();
                  if (axe >= 0 && this.spearStunStep == 0 && McCompat.invulnerableTime(target) <= 10) {
                     SwapEngine.syncedAttack(this.bot, axe, target);
                     this.spearStunStep = 1;
                     return true;
                  }
               }

               if (smTech.wcCancel
                  && !this.wcCancelUsed
                  && !inRange
                  && !landed
                  && this.bot.method_18798().field_1351 < -0.4
                  && this.bot.method_23318() - this.bot.method_51469().method_8598(class_2903.field_13197, this.bot.method_24515()).method_10264() < 4.0
                  && this.windChargeSlot >= 0
                  && this.windChargeSlot <= 8
                  && SwapEngine.fireWindChargeDown(this.bot, this.windChargeSlot)) {
                  this.wcCancelUsed = true;
                  this.enterPhase(SpearMaceController.Phase.RISING);
                  return true;
               } else if (inRange && hasFall) {
                  if (this.bot.method_6057(target)) {
                     this.bot.method_5728(true);
                     vexbot.EffectiveSettings ssEffs = vexbot.EffectiveSettings.of(this.bot.method_5820());
                     TechniqueConfig ssCfg = ssEffs.techniques();
                     StunSlam.Result ssRes = this.stunSlam
                        .tick(this.bot, target, this.findAxeSlot(), this.maceSlot, ssCfg.stunSlamVariant, ssCfg.stunSlam, ssEffs);
                     if (ssRes == StunSlam.Result.HOLD) {
                        return true;
                     } else {
                        if (ssRes != StunSlam.Result.SMASHED) {
                           InventoryUtils.select(this.bot.method_31548(), this.maceSlot);
                           EquipmentSync.syncNow(this.bot);
                           this.bot.method_7324(target);
                           McCompat.swing(this.bot, class_1268.field_5808);
                        }

                        InventoryUtils.select(this.bot.method_31548(), this.holdSlotForCharge());
                        this.enterPhase(SpearMaceController.Phase.RECOVERY);
                        return true;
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
      }
   }

   private boolean tickRecovery(class_1309 target) {
      this.phaseTick++;
      if (target == null || !target.method_5805()) {
         this.abort();
         return false;
      } else if (!this.comboItemsPresent()) {
         this.abort();
         return false;
      } else if (this.phaseTick > 30) {
         this.abort();
         return false;
      } else {
         this.recoverSpearToHotbar();
         class_1661 inv = this.bot.method_31548();
         InventoryUtils.select(inv, this.holdSlotForCharge());
         if (this.bot.method_18798().field_1351 >= 0.4) {
            this.enterPhase(SpearMaceController.Phase.RISING);
            return true;
         } else if (new vexbot.EffectiveSettings(this.bot.method_5820()).techniques().wcSelfReset
            && !this.bot.method_24828()
            && this.phaseTick <= 3
            && this.windChargeSlot >= 0
            && inv.method_5438(this.windChargeSlot).method_31574(class_1802.field_49098)
            && SwapEngine.fireWindChargeDown(this.bot, this.windChargeSlot)) {
            this.enterPhase(SpearMaceController.Phase.RISING);
            return true;
         } else if (this.bot.method_24828() && this.phaseTick > 5) {
            this.abort();
            return false;
         } else {
            return true;
         }
      }
   }

   private void enterPhase(SpearMaceController.Phase p) {
      if (p == SpearMaceController.Phase.IDLE) {
         this.dashesThisCombo = 0;
         this.wcCancelUsed = false;
      }

      if (p != SpearMaceController.Phase.SMASHING) {
         this.spearStunStep = 0;
      }

      if (p == SpearMaceController.Phase.DASHING) {
         this.lastDashGap = Double.MAX_VALUE;
         this.flyPastHit = false;
      }

      if (this.spearPopActive && p != SpearMaceController.Phase.SMASHING) {
         this.endSpearPop();
      }

      if (p != this.phase) {
         VexLog.detail(vexbot.VexBot.LOGGER, "[VexBot] '{}' spear-mace {} -> {} (dashes {}).", this.bot.method_5820(), this.phase, p, this.dashesThisCombo);
      }

      this.phase = p;
      this.phaseTick = 0;
   }

   private void abort() {
      if (this.spearPopActive) {
         this.endSpearPop();
      }

      this.recoverSpearToHotbar();
      InventoryUtils.select(this.bot.method_31548(), this.prevSlot);
      this.cooldown = 50;
      this.enterPhase(SpearMaceController.Phase.IDLE);
   }

   private void performSpearDash(class_1309 target) {
      if (this.bot.method_6057(target)) {
         if (!(this.bot.method_5739(target) <= 5.0)) {
            if (!(this.dashNeed(target, airCarry(this.ticksToLevel(target))) <= 1.8)) {
               this.lunge();
            }
         }
      }
   }

   private int ticksToLevel(class_1309 target) {
      double y = this.bot.method_23318();
      double vy = this.bot.method_18798().field_1351;
      double floor = target.method_23318();

      for (int t = 1; t <= 40; t++) {
         vy = (vy - 0.08) * 0.98;
         y += vy;
         if (y <= floor) {
            return Math.max(6, t);
         }
      }

      return 40;
   }

   private static double airCarry(int ticks) {
      return (1.0 - Math.pow(0.91, ticks)) / 0.08999999999999997;
   }

   private double dashNeed(class_1309 target, double carry) {
      double dx = target.method_23317() - this.bot.method_23317();
      double dz = target.method_23321() - this.bot.method_23321();
      double d = Math.sqrt(dx * dx + dz * dz);
      if (d < 0.001) {
         return 0.0;
      } else {
         class_243 v = this.bot.method_18798();
         return d - (v.field_1352 * dx + v.field_1350 * dz) / d * carry;
      }
   }

   private boolean lunge() {
      class_1661 inv = this.bot.method_31548();
      if (this.spearSlot >= 0 && this.spearSlot <= 8) {
         class_1799 spear = inv.method_5438(this.spearSlot);
         if (getEnchantLevel(spear, "lunge") < 3) {
            return false;
         } else {
            class_12125 pw = (class_12125)spear.method_58694(class_9334.field_63631);
            if (pw == null) {
               return false;
            } else {
               InventoryUtils.select(inv, this.spearSlot);
               pw.method_75242(this.bot, class_1304.field_6173);
               this.lastDashTick = this.tickCounter;
               InventoryUtils.select(inv, this.holdSlotForCharge());
               HeldShow.show(this.bot, spear, 10);
               return true;
            }
         }
      } else {
         return false;
      }
   }

   private void performFlyPastJab(class_1309 target) {
      class_1661 inv = this.bot.method_31548();
      class_1799 spear = inv.method_5438(this.spearSlot);
      class_12125 pw = (class_12125)spear.method_58694(class_9334.field_63631);
      if (pw != null) {
         InventoryUtils.select(inv, this.spearSlot);
         EquipmentSync.syncNow(this.bot);
         pw.method_75242(this.bot, class_1304.field_6173);
         this.bot.method_7350();
         InventoryUtils.select(inv, this.holdSlotForCharge());
         HeldShow.show(this.bot, spear, 10);
      }
   }

   private void faceForDash(class_1309 target) {
      double dx = target.method_23317() - this.bot.method_23317();
      double dz = target.method_23321() - this.bot.method_23321();
      double carry = airCarry(this.ticksToLevel(target));
      double f = this.dashNeed(target, carry) / (1.374 * carry);
      float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
      float pitch = f >= 1.0 ? 0.0F : (float)Math.min(75.0, Math.toDegrees(Math.acos(Math.max(0.0, f))));
      this.bot.method_36456(yaw);
      this.bot.field_6241 = yaw;
      this.bot.method_36457(pitch);
   }

   private int holdSlotForCharge() {
      return this.windChargeSlot >= 0 && this.bot.method_31548().method_5438(this.windChargeSlot).method_31574(class_1802.field_49098)
         ? this.windChargeSlot
         : this.maceSlot;
   }

   private void fireWindCharge() {
      SwapEngine.fireWindCharge(this.bot, this.windChargeSlot, 80.0F);
   }

   private void faceTarget(class_1309 target) {
      double dx = target.method_23317() - this.bot.method_33571().field_1352;
      double dy = target.method_23318() - this.bot.method_23320();
      double dz = target.method_23321() - this.bot.method_33571().field_1350;
      double horiz = Math.sqrt(dx * dx + dz * dz);
      float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
      float pitch = (float)(-Math.toDegrees(Math.atan2(dy, horiz)));
      this.bot.method_36456(yaw);
      this.bot.method_36457(pitch);
      this.bot.field_6241 = yaw;
   }

   private void driftToward(class_1309 target) {
      String name = this.bot.method_5820();
      double dist = this.bot.method_5739(target);
      if (dist > 1.5) {
         BotCommands.moveForward(this.server, name);
         this.bot.method_5728(dist > 3.0);
      } else {
         BotCommands.stopMoving(this.server, name);
         this.bot.method_5728(false);
      }
   }

   private void recoverSpearToHotbar() {
      class_1661 inv = this.bot.method_31548();
      if (this.spearSlot < 0 || this.spearSlot >= 9 || getEnchantLevel(inv.method_5438(this.spearSlot), "lunge") < 3) {
         int spearAt = -1;

         for (int i = 0; i < 36; i++) {
            if (getEnchantLevel(inv.method_5438(i), "lunge") >= 3) {
               spearAt = i;
               break;
            }
         }

         if (spearAt >= 0) {
            if (spearAt < 9) {
               this.spearSlot = spearAt;
            } else {
               this.spearSlot = InventoryUtils.moveToHotbarSafe(inv, spearAt);
            }
         }
      }
   }

   private boolean comboItemsPresent() {
      if (InventoryWatcher.find(this.bot, class_1802.field_49814) < 0) {
         return false;
      } else {
         class_1661 inv = this.bot.method_31548();
         boolean spearAnywhere = false;
         boolean maceAnywhere = false;

         for (int i = 0; i < 36; i++) {
            class_1799 s = inv.method_5438(i);
            if (!spearAnywhere && getEnchantLevel(s, "lunge") >= 3) {
               spearAnywhere = true;
            }

            if (!maceAnywhere && s.method_31574(class_1802.field_49814) && getEnchantLevel(s, "wind_burst") >= 1) {
               maceAnywhere = true;
            }

            if (spearAnywhere && maceAnywhere) {
               return true;
            }
         }

         if (!spearAnywhere && this.spearPopOffhand && getEnchantLevel(this.bot.method_6079(), "lunge") >= 3) {
            spearAnywhere = true;
         }

         return spearAnywhere && maceAnywhere;
      }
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

   private int findLungeSpearSlot() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 9; i++) {
         if (getEnchantLevel(inv.method_5438(i), "lunge") >= 3) {
            return i;
         }
      }

      return -1;
   }

   private int findWindBurstMaceSlot() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 9; i++) {
         class_1799 s = inv.method_5438(i);
         if (s.method_31574(class_1802.field_49814) && getEnchantLevel(s, "wind_burst") >= 1) {
            return i;
         }
      }

      return -1;
   }

   private int findWindChargeSlot() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 9; i++) {
         if (inv.method_5438(i).method_31574(class_1802.field_49098)) {
            return i;
         }
      }

      return -1;
   }

   private static int getEnchantLevel(class_1799 stack, String enchantPath) {
      if (stack.method_7960()) {
         return 0;
      } else {
         class_9304 enc = (class_9304)stack.method_58694(class_9334.field_49633);
         if (enc != null && !enc.method_57543()) {
            for (class_6880<class_1887> h : enc.method_57534()) {
               String path = h.method_40230().<class_2960>map(class_5321::method_29177).map(loc -> loc.method_12832()).orElse("");
               if (path.equals(enchantPath)) {
                  return enc.method_57536(h);
               }
            }

            return 0;
         } else {
            return 0;
         }
      }
   }

   private static enum Phase {
      IDLE,
      LAUNCHING,
      RISING,
      DASHING,
      SMASHING,
      RECOVERY;
   }
}
