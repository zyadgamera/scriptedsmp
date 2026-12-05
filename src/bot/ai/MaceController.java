package vexbot.bot.ai;

import java.util.Random;
import net.minecraft.class_1268;
import net.minecraft.class_1309;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_243;
import net.minecraft.class_3222;
import net.minecraft.class_3489;
import net.minecraft.server.MinecraftServer;
import vexbot.bot.InventoryWatcher;
import vexbot.compat.McCompat;
import vexbot.settings.TechniqueConfig;
import vexbot.util.BotCommands;
import vexbot.util.BotMath;
import vexbot.util.EquipmentSync;
import vexbot.util.InventoryUtils;
import vexbot.util.StunSlam;
import vexbot.util.SwapEngine;

public final class MaceController {
   private MaceController.Phase phase = MaceController.Phase.IDLE;
   private int phaseTick = 0;
   private int cooldownLeft = 0;
   private double launchY = 0.0;
   private double targetHeight = 0.0;
   private int prevSlot = 0;
   private int maceSlot = -1;
   private int windChargeSlot = -1;
   private static final int MAX_AIRBORNE_TICKS = 80;
   private static final int MAX_SMASH_TICKS = 40;
   private static final int COOLDOWN_TICKS = 40;
   private static final double MIN_FALL_DIST = 1.5;
   private static final double TRIGGER_RANGE = 7.0;
   private static final Random RNG = new Random();
   private final StunSlam stunSlam = new StunSlam();
   private final class_3222 bot;
   private final MinecraftServer server;
   private boolean crouchBoostActive = false;
   private final DiveLead lead = new DiveLead();

   private double attackRange() {
      return new vexbot.EffectiveSettings(this.bot.method_5820()).attackRange();
   }

   public MaceController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
   }

   public boolean tick(class_1309 target, double dist) {
      if (this.cooldownLeft > 0) {
         this.cooldownLeft--;
      }
      return switch (this.phase) {
         case IDLE -> this.tickIdle(target, dist);
         case LAUNCHING -> this.tickLaunching();
         case AIRBORNE -> this.tickAirborne(target);
         case SMASHING -> this.tickSmashing(target);
      };
   }

   public boolean isExecuting() {
      return this.phase != MaceController.Phase.IDLE;
   }

   public boolean hasGearForCombo() {
      return this.findMaceSlot() >= 0 && this.findWindChargeSlot() >= 0;
   }

   public void reset() {
      if (this.phase != MaceController.Phase.IDLE) {
         InventoryUtils.select(this.bot.method_31548(), this.prevSlot);
      }

      this.phase = MaceController.Phase.IDLE;
      this.phaseTick = 0;
   }

   private boolean tickIdle(class_1309 target, double dist) {
      if (!vexbot.EffectiveSettings.of(this.bot.method_5820()).techniques().windchargeMace) {
         return false;
      } else if (target == null || !target.method_5805()) {
         return false;
      } else if (this.cooldownLeft > 0) {
         return false;
      } else if (!this.bot.method_24828()) {
         return false;
      } else if (dist > 7.0) {
         return false;
      } else if (new vexbot.EffectiveSettings(this.bot.method_5820()).techniques().wcFullCooldownDiscipline
         && this.bot.method_7357().method_7904(new class_1799(class_1802.field_49098))) {
         return false;
      } else {
         this.maceSlot = this.findMaceSlot();
         this.windChargeSlot = this.findWindChargeSlot();
         if (this.maceSlot < 0 || this.windChargeSlot < 0) {
            return false;
         } else if (!vexbot.EffectiveSettings.of(this.bot.method_5820()).roll()) {
            this.cooldownLeft = 20;
            return false;
         } else {
            this.prevSlot = this.bot.method_31548().method_67532();
            this.targetHeight = this.rollTargetHeight();
            this.enterPhase(MaceController.Phase.LAUNCHING);
            return true;
         }
      }
   }

   private boolean tickLaunching() {
      this.phaseTick++;
      String name = this.bot.method_5820();
      InventoryUtils.select(this.bot.method_31548(), this.windChargeSlot);
      this.bot.method_36457(80.0F);
      BotCommands.stopMoving(this.server, name);
      this.bot.method_5728(false);
      if (this.phaseTick >= 2) {
         this.launchY = this.bot.method_23318();
         boolean crouch = new vexbot.EffectiveSettings(this.bot.method_5820()).techniques().wcCrouchBoost;
         if (crouch) {
            this.bot.method_5660(true);
         }

         BotCommands.jumpOnce(this.server, this.bot.method_5820());
         this.fireWindCharge();
         if (crouch) {
            this.crouchBoostActive = true;
         }

         this.enterPhase(MaceController.Phase.AIRBORNE);
      }

      return true;
   }

   private boolean tickAirborne(class_1309 target) {
      this.phaseTick++;
      if (target == null || !target.method_5805()) {
         this.abort();
         return false;
      } else if (this.phaseTick > 80) {
         this.abort();
         return false;
      } else {
         InventoryUtils.select(this.bot.method_31548(), this.maceSlot);
         double heightGained = this.bot.method_23318() - this.launchY;
         double yVel = this.bot.method_18798().field_1351;
         this.faceTarget(target);
         this.driftToward(target);
         boolean reachedGoal = yVel < -0.05 && heightGained >= this.targetHeight;
         boolean alreadyFalling = yVel < -0.05 && this.phaseTick > 20;
         if (reachedGoal || alreadyFalling) {
            this.enterPhase(MaceController.Phase.SMASHING);
         }

         return true;
      }
   }

   private boolean tickSmashing(class_1309 target) {
      this.phaseTick++;
      if (target == null || !target.method_5805()) {
         this.abort();
         return false;
      } else if (this.phaseTick > 40) {
         this.abort();
         return false;
      } else {
         InventoryUtils.select(this.bot.method_31548(), this.maceSlot);
         this.faceTarget(target);
         this.driftToward(target);
         double dist = this.bot.method_5739(target);
         boolean inRange = dist <= this.attackRange();
         boolean hasFall = this.bot.field_6017 > 1.5 && MaceSmashGates.botMayUseSmashFallBonus(this.bot);
         boolean landed = this.bot.method_24828() && this.phaseTick > 3;
         if (inRange && hasFall) {
            if (this.bot.method_6057(target)) {
               this.bot.method_5728(true);
               vexbot.EffectiveSettings ssEffs = vexbot.EffectiveSettings.of(this.bot.method_5820());
               TechniqueConfig ssCfg = ssEffs.techniques();
               StunSlam.Result ssRes = this.stunSlam.tick(this.bot, target, this.findAxeSlot(), this.maceSlot, ssCfg.stunSlamVariant, ssCfg.stunSlam, ssEffs);
               if (ssRes == StunSlam.Result.HOLD) {
                  return true;
               } else {
                  if (ssRes != StunSlam.Result.SMASHED) {
                     InventoryUtils.select(this.bot.method_31548(), this.maceSlot);
                     EquipmentSync.syncNow(this.bot);
                     this.bot.method_7324(target);
                     McCompat.swing(this.bot, class_1268.field_5808);
                  }

                  InventoryUtils.select(this.bot.method_31548(), this.prevSlot);
                  this.cooldownLeft = 40;
                  this.enterPhase(MaceController.Phase.IDLE);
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

   private void enterPhase(MaceController.Phase p) {
      this.phase = p;
      this.phaseTick = 0;
   }

   private void abort() {
      InventoryUtils.select(this.bot.method_31548(), this.prevSlot);
      this.cooldownLeft = 20;
      this.enterPhase(MaceController.Phase.IDLE);
   }

   private void fireWindCharge() {
      SwapEngine.fireWindCharge(this.bot, this.windChargeSlot, 80.0F);
   }

   private int findMaceSlot() {
      int first = InventoryWatcher.find(this.bot, class_1802.field_49814);
      if (first >= 0 && first < 9) {
         class_1661 inv = this.bot.method_31548();
         int best = -1;
         double bestS = -1.0;

         for (int i = 0; i < 9; i++) {
            class_1799 s = inv.method_5438(i);
            if (s.method_31574(class_1802.field_49814)) {
               double score = ItemEvaluator.scoreMace(s);
               if (score > bestS) {
                  bestS = score;
                  best = i;
               }
            }
         }

         return best;
      } else {
         return -1;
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

   private int findWindChargeSlot() {
      int i = InventoryWatcher.find(this.bot, class_1802.field_49098);
      return i < 9 ? i : -1;
   }

   private double rollTargetHeight() {
      return 4.0 + RNG.nextDouble();
   }

   private void faceTarget(class_1309 target) {
      if (this.crouchBoostActive) {
         this.bot.method_5660(false);
         this.crouchBoostActive = false;
      }

      TechniqueConfig.HitPreference hitPref = new vexbot.EffectiveSettings(this.bot.method_5820()).techniques().wcHitPreference;
      double aimY = target.method_23318();
      if (hitPref == TechniqueConfig.HitPreference.HORIZONTAL && this.bot.method_7261(0.0F) > 0.9F) {
         aimY = target.method_23320() - 0.4;
      }

      float[] look = BotMath.overheadSafeAngles(
         this.bot.method_36454(),
         target.method_23317() - this.bot.method_33571().field_1352,
         aimY - this.bot.method_23320(),
         target.method_23321() - this.bot.method_33571().field_1350
      );
      this.bot.method_36456(look[0]);
      this.bot.method_36457(look[1]);
      this.bot.field_6241 = look[0];
   }

   private void driftToward(class_1309 target) {
      String name = this.bot.method_5820();
      class_243 aimPt = this.lead
         .lead(target, DiveLead.ticksToDrop(Math.max(0.0, this.bot.method_23318() - target.method_23320()), Math.min(0.0, this.bot.method_18798().field_1351)));
      double tx = aimPt.field_1352 - this.bot.method_23317();
      double tz = aimPt.field_1350 - this.bot.method_23321();
      double horiz = Math.sqrt(tx * tx + tz * tz);
      double dist = Math.sqrt(horiz * horiz + Math.pow(target.method_23318() - this.bot.method_23318(), 2.0));
      if (dist > 1.5 && horiz > 0.05) {
         BotCommands.moveToward(this.server, this.bot, tx, tz);
         this.bot.method_5728(dist > 3.0);
      } else {
         BotCommands.stopMoving(this.server, name);
         this.bot.method_5728(false);
      }
   }

   private static enum Phase {
      IDLE,
      LAUNCHING,
      AIRBORNE,
      SMASHING;
   }
}
