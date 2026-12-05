package vexbot.bot.ai;

import java.util.Random;
import net.minecraft.class_1268;
import net.minecraft.class_1293;
import net.minecraft.class_1294;
import net.minecraft.class_1309;
import net.minecraft.class_1661;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1937;
import net.minecraft.class_2338;
import net.minecraft.class_2392;
import net.minecraft.class_243;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3417;
import net.minecraft.class_3419;
import net.minecraft.class_4174;
import net.minecraft.class_9334;
import net.minecraft.class_2902.class_2903;
import net.minecraft.server.MinecraftServer;
import vexbot.compat.McCompat;
import vexbot.util.BotCommands;
import vexbot.util.EquipmentSync;
import vexbot.util.InventoryUtils;
import vexbot.util.LavaRisk;
import vexbot.util.LedgeGuard;
import vexbot.util.SwapEngine;
import vexbot.util.VexLog;
import vexbot.voice.VoiceLines;

public final class HealingController {
   private static final float SAFE_HP = 14.0F;
   private static final int HUNGER_EAT_THRESHOLD = 10;
   private static final int STARVING_LEVEL = 6;
   private static final int HUNGER_FULL_THRESHOLD = 16;
   private boolean shieldBroken = false;
   private static final double RETREAT_SAFE_DIST = 12.0;
   private static final int FORCE_CONSUME_TICKS = 40;
   private static final int EAT_TIMEOUT = 80;
   private static final int EAT_COOLDOWN_TICKS = 20;
   private static final int MAX_HEAL_TICKS = 400;
   private static final Random RNG = new Random();
   private final class_3222 bot;
   private final MinecraftServer server;
   private final String botName;
   private boolean isHealing = false;
   private boolean hungerOnlyHeal = false;
   private boolean oneGapMode = false;
   private boolean retreatEnabled = false;
   private int healTicks = 0;
   private int eatingSlot = -1;
   private int shieldStallTicks = 0;
   private int eatingTicks = 0;
   private int eatingStartCount = 0;
   private int reentryCd = 0;
   private boolean forceConsumed = false;
   private int eatCooldownLeft = 0;
   private boolean syncHealRequested = false;
   private static final int AIR_HEAL_MAX_LAUNCHES = 8;
   private static final double AIR_HEAL_RANGE = 40.0;
   private static final int AIR_PRESS_TICKS = 60;
   private static final float PRESS_HIT_HP = 4.0F;
   private static final int AIR_PREP_TICKS = 1;
   private static final int BITE_TICKS = 32;
   private boolean maceComboAirborne = false;
   private boolean airHeal = false;
   private int airLaunches = 0;
   private int airPrepTicks = 0;
   private int pressTicks = 0;
   private int pressTotems = 0;
   private float pressHp = 0.0F;
   private static final double AIR_SMASH_FALL = 1.5;
   private static final int SAFE_DROP = 4;
   private static final double PURSUE_HOLD_DIST = 6.0;
   private static final double PURSUE_FAR_DIST = 12.0;
   private static final int FLEE_CONFIRM_TICKS = 4;
   private int targetFleeingTicks = 0;
   private static final float[] FLEE_OFFSETS = new float[]{0.0F, 25.0F, -25.0F, 50.0F, -50.0F, 75.0F, -75.0F, 105.0F, -105.0F, 135.0F, -135.0F};
   private static final int OFFHAND_SLOT = 40;
   private int gapBuyCooldown = 0;
   private EnderPearlController enderPearl;
   private CobwebTrapController cobwebTrap;

   public void setShieldBroken(boolean v) {
      this.shieldBroken = v;
   }

   private float shieldBrokenBonus() {
      return this.shieldBroken ? 4.0F : 0.0F;
   }

   private float lowHpThreshold() {
      return this.lowHpThreshold(0.0F);
   }

   private float lowHpThreshold(float boost) {
      float want = vexbot.EffectiveSettings.of(this.botName).retreatHp(this.bot) + this.shieldBrokenBonus() + boost;
      return Math.min(want, this.bot.method_6063() - 1.0F);
   }

   private float safeHp() {
      return Math.min(Math.max(14.0F, this.lowHpThreshold() + 4.0F), this.bot.method_6063());
   }

   public HealingController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
      this.botName = bot.method_5820();
   }

   public boolean isHealing() {
      return this.isHealing;
   }

   public void requestSyncHeal() {
      this.syncHealRequested = true;
   }

   public boolean starving() {
      return this.bot.method_7344().method_7586() <= 6;
   }

   public boolean isRetreating() {
      return this.isHealing;
   }

   public void abortHealing() {
      this.exitHealing();
   }

   public void forceAbortWithLockout(int ticks) {
      this.reentryCd = Math.max(this.reentryCd, ticks);
      this.exitHealing();
   }

   public boolean tick(boolean inCombat, class_1309 target, boolean crystalling) {
      float hp = this.bot.method_6032();
      int foodLevel = this.bot.method_7344().method_7586();
      boolean syncReq = this.syncHealRequested;
      this.syncHealRequested = false;
      if (this.gapBuyCooldown > 0) {
         this.gapBuyCooldown--;
      }

      if (this.pressTicks > 0) {
         this.pressTicks--;
      }

      if (crystalling && this.countTotems() >= 1 && !this.starving()) {
         if (this.isHealing) {
            this.exitHealing();
         }

         return false;
      } else {
         if (this.reentryCd > 0) {
            this.reentryCd--;
         }

         if (!this.isHealing) {
            if (this.reentryCd > 0 && hp > 6.0F && !this.starving()) {
               return false;
            }

            if (this.maceComboAirborne && !this.bot.method_24828() && !this.starving() && this.ticksToGround() < 34) {
               return false;
            }

            if (this.pressTicks > 0) {
               if (!this.starving() && this.countTotems() >= this.pressTotems && this.hasOffhandTotem() && hp >= this.pressHp - 4.0F) {
                  return false;
               }

               this.pressTicks = 0;
            }

            float thresholdBoost = 0.0F;
            boolean aheadOnHp = false;
            if (target != null && target.method_5805()) {
               float targetHp = target.method_6032();
               if (hp + 4.0F < targetHp) {
                  thresholdBoost = 2.0F;
               } else if (hp > targetHp + 2.0F) {
                  aheadOnHp = true;
               }
            }

            boolean lowHp = hp <= this.lowHpThreshold(thresholdBoost);
            boolean lowHunger = foodLevel <= 10;
            boolean sync = syncReq && hp < this.bot.method_6063() - 2.0F;
            if (target != null && target.method_5805() && target.method_6032() <= 4.0F && hp > 6.0F && !lowHunger) {
               return false;
            }

            boolean distanceHeal = !lowHp
               && !lowHunger
               && !sync
               && target != null
               && target.method_5805()
               && this.bot.method_5739(target) >= 10.0
               && hp <= this.bot.method_6063() - 4.0F;
            if (lowHp || lowHunger || sync || distanceHeal) {
               boolean hungerOnly = lowHunger && !lowHp && !sync;
               boolean air = !hungerOnly && inCombat && this.canAirHeal(target);
               int slot = hungerOnly ? this.findBestRegularFood(-1) : this.findBestFood();
               if (hungerOnly && slot < 0) {
                  slot = this.findBestFood();
               }

               if (slot >= 0) {
                  boolean retreat = lowHp && vexbot.EffectiveSettings.of(this.botName).retreat() && inCombat;
                  this.hungerOnlyHeal = hungerOnly;
                  this.oneGapMode = (aheadOnHp || distanceHeal || air && hp >= this.safeHp()) && !hungerOnly;
                  boolean flee = retreat && !aheadOnHp && !distanceHeal;
                  if (flee
                     && !air
                     && !vexbot.EffectiveSettings.of(this.botName).retreatOrdered()
                     && vexbot.EffectiveSettings.of(this.botName).healingMode() == vexbot.BotSettings.HealingMode.ADVANCED
                     && target != null) {
                     this.buyHealingGap(target);
                  }

                  this.enterHealing(slot, flee);
                  this.airHeal = air;
               }
            }
         }

         if (!this.isHealing) {
            return false;
         } else {
            this.healTicks++;
            if (this.hungerOnlyHeal ? foodLevel <= 10 : (this.oneGapMode && this.airHeal ? !(hp >= this.bot.method_6063()) : !(hp >= this.safeHp()))) {
               if (this.healTicks > 400) {
                  vexbot.VexBot.LOGGER.warn("[VexBot] '{}' heal timed out.", this.botName);
                  this.reentryCd = 60;
                  this.exitHealing();
                  return false;
               } else {
                  if (!this.airHeal && !this.hungerOnlyHeal && inCombat && this.hotbarWindCharge() >= 0 && this.canAirHeal(target)) {
                     this.airHeal = true;
                  }

                  if (this.airHeal && this.airSmash(target)) {
                     return false;
                  } else {
                     if (this.airHeal) {
                        this.tickAirHeal(target);
                     } else {
                        this.tickRetreat(target);
                     }

                     this.tickEating();
                     return this.isHealing;
                  }
               }
            } else {
               this.exitHealing();
               return false;
            }
         }
      }
   }

   public void reset() {
      this.pressTicks = 0;
      this.exitHealing();
   }

   private int countTotems() {
      class_1661 inv = this.bot.method_31548();
      int count = 0;

      for (int i = 0; i <= 40; i++) {
         if (inv.method_5438(i).method_31574(class_1802.field_8288)) {
            count++;
         }
      }

      return count;
   }

   public void setMaceComboAirborne(boolean v) {
      this.maceComboAirborne = v;
   }

   private void startPress() {
      if (this.airHeal && this.hasOffhandTotem()) {
         this.pressTicks = 60;
         this.pressTotems = this.countTotems();
         this.pressHp = this.bot.method_6032();
      }
   }

   private boolean hasOffhandTotem() {
      return this.bot.method_6079().method_31574(class_1802.field_8288);
   }

   public boolean isAirHealing() {
      return this.isHealing && this.airHeal;
   }

   private boolean canAirHeal(class_1309 target) {
      if (target != null && target.method_5805() && !(this.bot.method_5739(target) > 40.0)) {
         if (!this.bot.method_5799() && !this.bot.method_5771() && !this.bot.method_6128() && !this.bot.method_5765()) {
            class_1661 inv = this.bot.method_31548();
            int mace = -1;
            int charge = -1;

            for (int i = 0; i < 36; i++) {
               class_1799 st = inv.method_5438(i);
               if (mace < 0 && st.method_31574(class_1802.field_49814)) {
                  mace = i;
               }

               if (charge < 0 && st.method_31574(class_1802.field_49098)) {
                  charge = i;
               }
            }

            if (mace >= 0 && charge >= 0 && this.roomAbove()) {
               if (charge > 8) {
                  InventoryUtils.moveToHotbarSafe(inv, charge);
               }

               return true;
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

   private boolean roomAbove() {
      class_2338 head = this.bot.method_24515().method_10086(2);

      for (int up = 0; up < 3; up++) {
         class_2338 p = head.method_10086(up);
         if (!this.bot.method_51469().method_8320(p).method_26220(this.bot.method_51469(), p).method_1110()) {
            return false;
         }
      }

      return true;
   }

   private int ticksToGround() {
      double ground = this.bot.method_51469().method_8598(class_2903.field_13197, this.bot.method_24515()).method_10264();
      double y = this.bot.method_23318();
      double vy = this.bot.method_18798().field_1351;
      if (y < ground) {
         return 60;
      } else {
         for (int t = 1; t < 60; t++) {
            vy = (vy - 0.08) * 0.98;
            y += vy;
            if (y <= ground) {
               return t;
            }
         }

         return 60;
      }
   }

   private int hotbarWindCharge() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 9; i++) {
         if (inv.method_5438(i).method_31574(class_1802.field_49098)) {
            return i;
         }
      }

      return -1;
   }

   private boolean airSmash(class_1309 target) {
      if (this.bot.method_24828() || target == null || !target.method_5805()) {
         return false;
      } else if (this.bot.method_18798().field_1351 >= 0.0 || this.bot.field_6017 <= 1.5) {
         return false;
      } else if (!MaceSmashGates.botMayUseSmashFallBonus(this.bot)) {
         return false;
      } else if (!(this.bot.method_5739(target) > vexbot.EffectiveSettings.of(this.botName).attackRange()) && this.bot.method_6057(target)) {
         class_1661 inv = this.bot.method_31548();
         int mace = -1;

         for (int i = 0; i < 9 && mace < 0; i++) {
            if (inv.method_5438(i).method_31574(class_1802.field_49814)) {
               mace = i;
            }
         }

         if (mace < 0) {
            return false;
         } else {
            VexLog.detail(
               vexbot.VexBot.LOGGER,
               "[VexBot] '{}' drops the bite to smash {} (fall {}).",
               this.botName,
               target.method_5820(),
               String.format("%.1f", this.bot.field_6017)
            );
            this.startPress();
            this.exitHealing();
            double dx = target.method_23317() - this.bot.method_23317();
            double dz = target.method_23321() - this.bot.method_23321();
            double dy = target.method_23320() - this.bot.method_23320();
            float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
            this.bot.method_36456(yaw);
            this.bot.field_6241 = yaw;
            this.bot.method_36457((float)(-Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)))));
            InventoryUtils.select(inv, mace);
            EquipmentSync.syncNow(this.bot);
            this.bot.method_7324(target);
            McCompat.swing(this.bot, class_1268.field_5808);
            return true;
         }
      } else {
         return false;
      }
   }

   private void tickAirHeal(class_1309 target) {
      if (!this.bot.method_24828()) {
         this.airPrepTicks = 0;
         if (target != null && target.method_5805()) {
            double dx = target.method_23317() - this.bot.method_23317();
            double dz = target.method_23321() - this.bot.method_23321();
            float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
            this.bot.method_36456(yaw);
            this.bot.field_6241 = yaw;
            if (dx * dx + dz * dz > 2.25) {
               BotCommands.moveForward(this.server, this.botName);
            } else {
               BotCommands.stopMoving(this.server, this.botName);
            }
         } else {
            BotCommands.stopMoving(this.server, this.botName);
         }
      } else {
         int wc = this.airLaunches < 8 && this.roomAbove() ? this.hotbarWindCharge() : -1;
         if (wc < 0) {
            this.tickRetreat(target);
         } else if (!this.bot.method_7357().method_7904(this.bot.method_31548().method_5438(wc))) {
            BotCommands.stopMoving(this.server, this.botName);
            this.clearSprint();
            if (this.airPrepTicks++ >= 1) {
               this.airPrepTicks = 0;
               if (SwapEngine.sameTickJumpAndWc(this.server, this.bot, wc)) {
                  this.airLaunches++;
               } else {
                  VexLog.detail(vexbot.VexBot.LOGGER, "[VexBot] '{}' air-heal launch refused (aim).", this.botName);
               }
            }
         } else {
            if (target != null && target.method_5805()) {
               this.fleeFrom(target);
            } else {
               BotCommands.stopMoving(this.server, this.botName);
            }

            this.airPrepTicks = 0;
         }
      }
   }

   private void tickRetreat(class_1309 target) {
      if (this.retreatEnabled && target != null) {
         if (this.isTargetFleeing(target)) {
            this.targetFleeingTicks++;
         } else {
            this.targetFleeingTicks = 0;
         }

         double dist = this.bot.method_5739(target);
         boolean farAway = dist > 12.0;
         if (!farAway && this.targetFleeingTicks < 4) {
            if (dist >= 12.0) {
               BotCommands.stopMoving(this.server, this.botName);
               this.clearSprint();
            } else {
               this.fleeFrom(target);
            }
         } else {
            if (dist > 6.0) {
               this.pursueToward(target);
            } else {
               BotCommands.stopMoving(this.server, this.botName);
               this.clearSprint();
            }
         }
      } else {
         BotCommands.stopMoving(this.server, this.botName);
         this.clearSprint();
      }
   }

   private boolean isTargetFleeing(class_1309 target) {
      class_243 v = target.method_18798();
      double speed = Math.hypot(v.field_1352, v.field_1350);
      if (speed < 0.08) {
         return false;
      } else {
         double dx = target.method_23317() - this.bot.method_23317();
         double dz = target.method_23321() - this.bot.method_23321();
         double len = Math.hypot(dx, dz);
         if (len < 0.01) {
            return false;
         } else {
            double dot = (v.field_1352 * dx + v.field_1350 * dz) / (speed * len);
            return dot > 0.5;
         }
      }
   }

   private void pursueToward(class_1309 target) {
      this.clearSprint();
      double dx = target.method_23317() - this.bot.method_23317();
      double dz = target.method_23321() - this.bot.method_23321();
      float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
      this.bot.method_36456(yaw);
      this.bot.field_6241 = yaw;
      if (LedgeGuard.wouldFallDangerously(this.bot, dx, dz, 4)) {
         BotCommands.stopMoving(this.server, this.botName);
      } else {
         this.maybeStepJump(yaw);
         BotCommands.moveForward(this.server, this.botName);
      }
   }

   private void fleeFrom(class_1309 threat) {
      this.clearSprint();
      double awayX = this.bot.method_23317() - threat.method_23317();
      double awayZ = this.bot.method_23321() - threat.method_23321();
      float idealYaw = (float)Math.toDegrees(Math.atan2(-awayX, awayZ));
      float chosenYaw = idealYaw;
      boolean foundOpen = false;

      for (float off : FLEE_OFFSETS) {
         float yaw = idealYaw + off;
         if (this.isDirectionOpen(yaw)) {
            chosenYaw = yaw;
            foundOpen = true;
            break;
         }
      }

      this.bot.method_36456(chosenYaw);
      this.bot.field_6241 = chosenYaw;
      if (!foundOpen) {
         if (this.bot.method_24828()) {
            BotCommands.jumpOnce(this.server, this.botName);
         }

         BotCommands.stopMoving(this.server, this.botName);
      } else {
         this.maybeStepJump(chosenYaw);
         BotCommands.moveForward(this.server, this.botName);
      }
   }

   private boolean isDirectionOpen(float yaw) {
      double rad = Math.toRadians(yaw);
      double dx = -Math.sin(rad);
      double dz = Math.cos(rad);
      if (LedgeGuard.wouldFallDangerously(this.bot, dx, dz, 4)) {
         return false;
      } else {
         class_1937 level = this.bot.method_51469();
         int feetY = (int)Math.floor(this.bot.method_23318() + 0.001);

         for (int step = 1; step <= 2; step++) {
            if (LavaRisk.openLava(level, (int)Math.floor(this.bot.method_23317() + dx * step), feetY, (int)Math.floor(this.bot.method_23321() + dz * step))) {
               return false;
            }
         }

         class_2338 feet = class_2338.method_49637(this.bot.method_23317() + dx, this.bot.method_23318(), this.bot.method_23321() + dz);
         class_2338 head = feet.method_10084();
         class_2338 above = feet.method_10086(2);
         boolean feetBlocked = isSolid(level, feet);
         boolean headBlocked = isSolid(level, head);
         return !feetBlocked && !headBlocked ? true : feetBlocked && !headBlocked && !isSolid(level, above);
      }
   }

   private void maybeStepJump(float yaw) {
      if (this.bot.method_24828()) {
         double rad = Math.toRadians(yaw);
         double dx = -Math.sin(rad);
         double dz = Math.cos(rad);
         class_1937 level = this.bot.method_51469();
         class_2338 feet = class_2338.method_49637(this.bot.method_23317() + dx, this.bot.method_23318(), this.bot.method_23321() + dz);
         if (isSolid(level, feet) && !isSolid(level, feet.method_10084())) {
            BotCommands.jumpOnce(this.server, this.botName);
         }
      }
   }

   private static boolean isSolid(class_1937 level, class_2338 pos) {
      return !level.method_8320(pos).method_26220(level, pos).method_1110();
   }

   private void clearSprint() {
      this.bot.method_5728(false);
      BotCommands.setSprinting(this.server, this.botName, false);
   }

   private void tickEating() {
      class_1661 inv = this.bot.method_31548();
      boolean biteShown = this.bot.method_6115() && isFoodItem(this.bot.method_6030());
      if (this.eatingSlot >= 0 && this.eatingSlot < 9) {
         InventoryUtils.select(inv, this.eatingSlot);
      }

      class_1799 held = inv.method_7391();
      boolean consumedOne = this.eatingSlot >= 0 && (!isFoodItem(held) || held.method_7947() < this.eatingStartCount);
      if (consumedOne) {
         this.playFinishEatSounds();
         this.stopEatAction();
         if (this.oneGapMode) {
            VexLog.detail(vexbot.VexBot.LOGGER, "[VexBot] '{}' one-gap heal done — back to pressure.", this.botName);
            this.startPress();
            this.exitHealing();
         } else {
            float predictedHp = this.predictHpFromEffects();
            if (predictedHp >= this.safeHp()) {
               VexLog.detail(vexbot.VexBot.LOGGER, "[VexBot] '{}' food consumed, predicted hp={} — re-engaging.", this.botName, predictedHp);
               this.startPress();
               this.exitHealing();
            } else {
               this.eatCooldownLeft = 20;
            }
         }
      } else if (this.eatCooldownLeft > 0) {
         this.eatCooldownLeft--;
      } else if (this.eatingSlot < 0) {
         int next = this.hungerOnlyHeal ? this.findBestRegularFood(-1) : this.findBestFood();
         if (this.hungerOnlyHeal && next < 0) {
            next = this.findBestFood();
         }

         if (next < 0) {
            VexLog.detail(vexbot.VexBot.LOGGER, "[VexBot] '{}' out of food (hp={}).", this.botName, this.bot.method_6032());
            this.reentryCd = 100;
            this.exitHealing();
         } else {
            this.beginEatSlot(next, inv);
         }
      } else if (this.bot.method_6115() && this.bot.method_6030().method_57826(class_9334.field_56396)) {
         this.eatingTicks = 0;
         if (++this.shieldStallTicks > 80) {
            this.shieldStallTicks = 0;
            this.stopEatAction();
            this.reentryCd = 60;
            this.exitHealing();
         }
      } else {
         this.shieldStallTicks = 0;
         this.eatingTicks++;
         if (!biteShown && this.eatingTicks % 4 == 0 && !held.method_7960()) {
            class_3218 alt = this.bot.method_51469();
            if (alt instanceof class_3218) {
               class_1799 particleStack = held.method_7972();
               class_2392 particle = McCompat.itemParticle(particleStack);
               alt.method_65096(
                  particle,
                  this.bot.method_23317() + (RNG.nextDouble() - 0.5) * 0.3,
                  this.bot.method_23320() - 0.15,
                  this.bot.method_23321() + (RNG.nextDouble() - 0.5) * 0.3,
                  3,
                  0.05,
                  0.05,
                  0.05,
                  0.05
               );
               float eatVol = 0.5F + (float)(RNG.nextDouble() * 0.5);
               float eatPitch = 0.8F + (float)(RNG.nextDouble() * 0.4F);
               alt.method_60511(
                  null,
                  this.bot.method_23317(),
                  this.bot.method_23318(),
                  this.bot.method_23321(),
                  class_3417.field_20614,
                  class_3419.field_15248,
                  eatVol,
                  eatPitch
               );
            }
         }

         if (this.eatingTicks > 80) {
            vexbot.VexBot.LOGGER.warn("[VexBot] '{}' eat hard-timeout on {}.", this.botName, held.method_7964().getString());
            int stuck = this.eatingSlot;
            this.stopEatAction();
            int alt = this.findBestFoodExcl(stuck);
            if (alt < 0) {
               this.reentryCd = 60;
               this.exitHealing();
            } else {
               this.beginEatSlot(alt, inv);
            }
         } else if (this.eatingTicks >= 40 && !this.forceConsumed) {
            VexLog.detail(vexbot.VexBot.LOGGER, "[VexBot] '{}' force-consuming {} (vanilla didn't eat).", this.botName, held.method_7964().getString());
            this.forceConsumeFood(held, inv);
            this.forceConsumed = true;
         } else {
            if (!this.bot.method_6115()) {
               this.bot.field_13974.method_14256(this.bot, this.bot.method_51469(), held, class_1268.field_5808);
            }

            if (!this.bot.method_6115()) {
               this.bot.method_6019(class_1268.field_5808);
            }
         }
      }
   }

   private void forceConsumeFood(class_1799 food, class_1661 inv) {
      class_4174 fp = (class_4174)food.method_58694(class_9334.field_50075);
      if (fp != null) {
         try {
            food.method_7910(this.bot.method_51469(), this.bot);
         } catch (Exception var5) {
            this.bot.method_7344().method_7579(fp);
            food.method_7934(1);
            VexLog.detail(vexbot.VexBot.LOGGER, "[VexBot] '{}' force-consumed (fallback shrink).", this.botName);
         }

         this.playFinishEatSounds();
         VexLog.detail(
            vexbot.VexBot.LOGGER,
            "[VexBot] '{}' force-consumed food (hp={}, hunger={}).",
            this.botName,
            this.bot.method_6032(),
            this.bot.method_7344().method_7586()
         );
      }
   }

   private float predictHpFromEffects() {
      float hp = this.bot.method_6032();
      int hunger = this.bot.method_7344().method_7586();
      float sat = this.bot.method_7344().method_7589();
      if (hunger >= 18 && sat > 0.0F) {
         hp += Math.min(sat, this.bot.method_6063() - hp);
      }

      class_1293 regen = this.bot.method_6112(class_1294.field_5924);
      if (regen != null) {
         int ticks = regen.method_5584();
         int amplifier = regen.method_5578();
         int interval = Math.max(1, 50 / (amplifier + 1));
         float heals = (float)ticks / interval;
         hp += heals;
      }

      float absorption = this.bot.method_6067();
      hp += absorption;
      return Math.min(this.bot.method_6063() + absorption, hp);
   }

   private float predictHpAfterEating(class_1799 food) {
      float hp = this.bot.method_6032();
      if (food.method_7960()) {
         return hp;
      } else {
         class_4174 fp = (class_4174)food.method_58694(class_9334.field_50075);
         if (fp == null) {
            return hp;
         } else {
            int curHunger = this.bot.method_7344().method_7586();
            float curSat = this.bot.method_7344().method_7589();
            int newHunger = Math.min(20, curHunger + fp.comp_2491());
            float newSat = Math.min((float)newHunger, curSat + fp.comp_2492());
            if (newHunger >= 18 && newSat > 0.0F) {
               hp += newSat;
            }

            if (food.method_31574(class_1802.field_8463)) {
               hp += 4.0F;
               hp += 4.0F;
            } else if (food.method_31574(class_1802.field_8367)) {
               hp += 20.0F;
               hp += 8.0F;
            }

            return Math.min(this.bot.method_6063() + 16.0F, hp);
         }
      }
   }

   private void beginEatSlot(int slot, class_1661 inv) {
      if (slot >= 9) {
         slot = this.moveToHotbar(slot, inv);
      }

      this.eatingSlot = slot;
      this.eatingTicks = 0;
      this.eatingStartCount = inv.method_5438(slot).method_7947();
      this.forceConsumed = false;
      InventoryUtils.select(inv, slot);
      if (this.bot.method_6115()) {
         this.bot.method_6021();
      }

      class_1799 food = inv.method_7391();
      this.bot.field_13974.method_14256(this.bot, this.bot.method_51469(), food, class_1268.field_5808);
      VexLog.detail(
         vexbot.VexBot.LOGGER,
         "[VexBot] '{}' eating {} (hp={}, hunger={}).",
         this.botName,
         inv.method_7391().method_7964().getString(),
         this.bot.method_6032(),
         this.bot.method_7344().method_7586()
      );
   }

   public void biteInterrupted() {
      if (this.isHealing) {
         this.stopEatAction();
      }
   }

   private void stopEatAction() {
      if (this.bot.method_6115()) {
         this.bot.method_6021();
      }

      this.eatingSlot = -1;
      this.eatingTicks = 0;
      this.forceConsumed = false;
   }

   private void playFinishEatSounds() {
      class_3218 x = this.bot.method_51469();
      if (x instanceof class_3218) {
         double var10 = this.bot.method_23317();
         double y = this.bot.method_23318();
         double z = this.bot.method_23321();
         float finishPitch = 0.6F + (float)(RNG.nextDouble() * 0.8F);
         x.method_60511(null, var10, y, z, class_3417.field_20614, class_3419.field_15254, 1.0F, finishPitch);
         float burpPitch = 0.9F + (float)(RNG.nextDouble() * 0.1F);
         x.method_43128(null, var10, y, z, class_3417.field_19149, class_3419.field_15248, 0.5F, burpPitch);
      }
   }

   private int findBestFood() {
      return this.findBestFoodExcl(-1);
   }

   private int findBestFoodExcl(int exclude) {
      int ega = this.findItemExcl(class_1802.field_8367, exclude);
      if (ega >= 0) {
         return ega;
      } else {
         int ga = this.findItemExcl(class_1802.field_8463, exclude);
         return ga >= 0 ? ga : this.findBestRegularFood(exclude);
      }
   }

   private int findBestRegularFood(int exclude) {
      class_1661 inv = this.bot.method_31548();
      int bestSlot = -1;
      float bestSat = -1.0F;

      for (int pass = 0; pass < 2; pass++) {
         int from = pass == 0 ? 0 : 9;
         int to = pass == 0 ? 9 : 36;

         for (int i = from; i < to; i++) {
            if (i != exclude) {
               class_1799 stack = inv.method_5438(i);
               if (isFoodItem(stack) && !stack.method_31574(class_1802.field_8463) && !stack.method_31574(class_1802.field_8367)) {
                  class_4174 fp = (class_4174)stack.method_58694(class_9334.field_50075);
                  if (fp != null && fp.comp_2492() > bestSat) {
                     bestSat = fp.comp_2492();
                     bestSlot = i;
                  }
               }
            }
         }

         if (bestSlot >= 0) {
            break;
         }
      }

      if (bestSlot < 0 && exclude != 40) {
         class_1799 off = inv.method_5438(40);
         if (isFoodItem(off) && !off.method_31574(class_1802.field_8463) && !off.method_31574(class_1802.field_8367)) {
            bestSlot = 40;
         }
      }

      return bestSlot;
   }

   private int findItemExcl(class_1792 item, int exclude) {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 9; i++) {
         if (i != exclude && inv.method_5438(i).method_31574(item)) {
            return i;
         }
      }

      for (int ix = 9; ix < 36; ix++) {
         if (ix != exclude && inv.method_5438(ix).method_31574(item)) {
            return ix;
         }
      }

      return exclude != 40 && inv.method_5438(40).method_31574(item) ? 40 : -1;
   }

   private static boolean isFoodItem(class_1799 stack) {
      return !stack.method_7960() && stack.method_58694(class_9334.field_50075) != null;
   }

   public void setGapTools(EnderPearlController pearl, CobwebTrapController web) {
      this.enderPearl = pearl;
      this.cobwebTrap = web;
   }

   private boolean buyHealingGap(class_1309 target) {
      if (this.gapBuyCooldown > 0) {
         return false;
      } else {
         double dist = this.bot.method_5739(target);
         if (dist > 10.0) {
            return true;
         } else if (this.enderPearl != null && this.enderPearl.tryThrow(target)) {
            this.gapBuyCooldown = 60;
            VexLog.detail(vexbot.VexBot.LOGGER, "[VexBot] '{}' bought a heal gap with a short pearl.", this.botName);
            return true;
         } else if (this.cobwebTrap != null && this.cobwebTrap.tryEmergencyWeb(target)) {
            this.gapBuyCooldown = 60;
            VexLog.detail(vexbot.VexBot.LOGGER, "[VexBot] '{}' bought a heal gap with a web.", this.botName);
            return true;
         } else if (dist <= 4.0 && this.bot.method_6057(target)) {
            double dx = target.method_23317() - this.bot.method_23317();
            double dz = target.method_23321() - this.bot.method_23321();
            double dy = target.method_23318() + target.method_17682() * 0.5 - this.bot.method_23320();
            float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
            float pitch = (float)(-Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
            this.bot.method_36456(yaw);
            this.bot.method_36457(pitch);
            this.bot.field_6241 = yaw;
            EquipmentSync.syncNow(this.bot);
            this.bot.method_5728(true);
            this.bot.method_7324(target);
            McCompat.swing(this.bot, class_1268.field_5808);
            this.gapBuyCooldown = 40;
            VexLog.detail(vexbot.VexBot.LOGGER, "[VexBot] '{}' bought a heal gap with a knockback hit.", this.botName);
            return true;
         } else {
            return false;
         }
      }
   }

   private void enterHealing(int foodSlot, boolean retreat) {
      VoiceLines.say(this.bot, VoiceLines.Event.HEAL);
      this.isHealing = true;
      this.retreatEnabled = retreat;
      this.healTicks = 0;
      if (this.bot.method_6115()) {
         this.bot.method_6021();
      }

      this.clearSprint();
      this.beginEatSlot(foodSlot, this.bot.method_31548());
      VexLog.detail(
         vexbot.VexBot.LOGGER,
         "[VexBot] '{}' heal start (hp={}, hunger={}, retreat={}).",
         this.botName,
         this.bot.method_6032(),
         this.bot.method_7344().method_7586(),
         retreat
      );
   }

   private void exitHealing() {
      this.oneGapMode = false;
      this.syncHealRequested = false;
      this.airHeal = false;
      this.airLaunches = 0;
      this.airPrepTicks = 0;
      if (this.isHealing) {
         this.stopEatAction();
         this.isHealing = false;
         this.retreatEnabled = false;
         this.healTicks = 0;
         this.eatCooldownLeft = 0;
         this.targetFleeingTicks = 0;
         BotCommands.stopMoving(this.server, this.botName);
         this.clearSprint();
         VexLog.detail(
            vexbot.VexBot.LOGGER, "[VexBot] '{}' heal done (hp={}, hunger={}).", this.botName, this.bot.method_6032(), this.bot.method_7344().method_7586()
         );
      }
   }

   private int moveToHotbar(int slot, class_1661 inv) {
      return InventoryUtils.moveToHotbarSafe(inv, slot);
   }
}
