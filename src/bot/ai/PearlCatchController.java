package vexbot.bot.ai;

import net.minecraft.class_1268;
import net.minecraft.class_1297;
import net.minecraft.class_1304;
import net.minecraft.class_1309;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_243;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3489;
import net.minecraft.class_9334;
import net.minecraft.server.MinecraftServer;
import vexbot.bot.InventoryWatcher;
import vexbot.compat.McCompat;
import vexbot.settings.TechniqueConfig;
import vexbot.util.BotCommands;
import vexbot.util.BotMath;
import vexbot.util.ElytraFlight;
import vexbot.util.EnchantmentUtils;
import vexbot.util.EquipmentSync;
import vexbot.util.InventoryUtils;
import vexbot.util.StunSlam;
import vexbot.util.SwapEngine;

public final class PearlCatchController {
   private static final int TICK_FIRE_PEARL = 1;
   private static final int TICK_FIRE_WC = 3;
   private static final int TICK_AIRBORNE = 5;
   private static final double DASH_HANDOFF_HORIZ = 6.0;
   private float vPitch = -90.0F;
   private int vPearlTick = 1;
   private int vWcTick = 3;
   private int vAirborne = 5;
   private int vSettleMax = 30;
   private boolean vOffhandWc = false;
   private boolean vNoWc = false;
   private float vWallYaw = Float.NaN;
   private float vWcPitch = Float.NaN;
   private boolean vFaceTarget = false;
   private boolean vWaitForApex = false;
   private boolean apexSeen = false;
   private boolean preLaunchFired = false;
   private static final double APEX_Y_VELOCITY = 0.08;
   private static final float ANGLE_PEARL_PITCH = -55.0F;
   private static final float ANGLE_DRAG_DOWN = 20.0F;
   private static final int INSTANT_PARK_TICKS = 20;
   private static final int WALL_PROBE_DIST = 3;
   private static final int WALL_MIN_HEIGHT = 4;
   private boolean vPreLaunch = false;
   private static final int PRELAUNCH_TICK = 1;
   private static final int WC_COOLDOWN_TICKS = 11;
   private static final float PRELAUNCH_PITCH = 80.0F;
   private static final double TRIGGER_RANGE = 7.0;
   private static final double MIN_FALL_DIST = 1.5;
   private static final int MAX_AIRBORNE_TICKS = 100;
   private static final int MAX_LAUNCH_TICKS = 40;
   private static final int WC_RETRY_TICKS = 14;
   private static final int MAX_SMASH_TICKS = 40;
   private static final double GLIDE_ENTER_HORIZ = 4.5;
   private static final double GLIDE_EXIT_HORIZ = 3.0;
   private static final int GLIDE_MAX_TICKS = 200;
   private static final int COOLDOWN_TICKS = 60;
   private static final int SETTLE_MAX = 30;
   private class_1309 catchTarget = null;
   private PearlCatchController.Phase phase = PearlCatchController.Phase.IDLE;
   private int phaseTick = 0;
   private int cooldownLeft = 0;
   private boolean settled = false;
   private boolean wcFired = false;
   private boolean pearlFired = false;
   private int settleTicks = 0;
   private int prevSlot = 0;
   private int chestStashSlot = -1;
   private int maceSlot = -1;
   private int windChargeSlot = -1;
   private int pearlSlot = -1;
   private final StunSlam stunSlam = new StunSlam();
   private final class_3222 bot;
   private final MinecraftServer server;

   private double attackRange() {
      return vexbot.EffectiveSettings.of(this.bot.method_5820()).attackRange();
   }

   private boolean throwsDone() {
      return this.pearlFired && (this.wcFired || this.vNoWc);
   }

   public PearlCatchController(class_3222 bot, MinecraftServer server) {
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
         case GLIDING -> this.tickGliding(target);
         case SMASHING -> this.tickSmashing(target);
      };
   }

   public boolean isExecuting() {
      return this.phase != PearlCatchController.Phase.IDLE;
   }

   public void reset() {
      if (this.vOffhandWc) {
         OffhandManager.unpark(this.bot);
         this.vOffhandWc = false;
      }

      if (this.phase != PearlCatchController.Phase.IDLE) {
         InventoryUtils.select(this.bot.method_31548(), this.prevSlot);
      }

      this.unequipElytra();
      this.phase = PearlCatchController.Phase.IDLE;
      this.phaseTick = 0;
      this.catchTarget = null;
   }

   private boolean tickIdle(class_1309 target, double dist) {
      if (target == null || !target.method_5805()) {
         return false;
      } else if (this.cooldownLeft > 0) {
         return false;
      } else if (!this.bot.method_24828()) {
         return false;
      } else if (dist > 7.0) {
         return false;
      } else if (!vexbot.EffectiveSettings.of(this.bot.method_5820()).usePearlCatch()) {
         return false;
      } else if (this.bot.method_7357().method_7904(new class_1799(class_1802.field_49098))) {
         return false;
      } else if (this.bot.method_7357().method_7904(new class_1799(class_1802.field_8634))) {
         return false;
      } else {
         this.maceSlot = this.findMaceSlot();
         this.windChargeSlot = this.findWindChargeSlot();
         this.pearlSlot = this.findPearlSlot();
         if (this.maceSlot >= 0 && this.windChargeSlot >= 0 && this.pearlSlot >= 0) {
            if (this.pearlSlot >= 9) {
               this.pearlSlot = InventoryUtils.moveToHotbarSafe(this.bot.method_31548(), this.pearlSlot);
               this.windChargeSlot = this.findWindChargeSlot();
               if (this.windChargeSlot < 0 || this.windChargeSlot == this.pearlSlot) {
                  return false;
               }
            }

            this.prevSlot = this.bot.method_31548().method_67532();
            this.settled = false;
            this.settleTicks = 0;
            this.wcFired = false;
            this.pearlFired = false;
            this.preLaunchFired = false;
            this.catchTarget = target;
            this.resolveVariant(target);
            this.enterPhase(PearlCatchController.Phase.LAUNCHING);
            return true;
         } else {
            return false;
         }
      }
   }

   private boolean hasSpearDashKit() {
      class_1661 inv = this.bot.method_31548();
      boolean spear = false;
      boolean wbMace = false;

      for (int i = 0; i < 9; i++) {
         class_1799 st = inv.method_5438(i);
         if (!st.method_7960()) {
            if (!spear && st.method_58694(class_9334.field_63631) != null && EnchantmentUtils.getEnchantLevel(st, "lunge") >= 1) {
               spear = true;
            }

            if (!wbMace && st.method_31574(class_1802.field_49814) && EnchantmentUtils.getEnchantLevel(st, "wind_burst") >= 1) {
               wbMace = true;
            }
         }
      }

      return spear && wbMace;
   }

   private void resolveVariant(class_1309 target) {
      TechniqueConfig cfg = vexbot.EffectiveSettings.of(this.bot.method_5820()).techniques();
      this.vPitch = -90.0F;
      this.vPearlTick = 1;
      this.vWcTick = 3;
      this.vAirborne = 5;
      this.vSettleMax = 30;
      this.vOffhandWc = false;
      this.vNoWc = false;
      this.vPreLaunch = false;
      this.vWallYaw = Float.NaN;
      this.vWcPitch = Float.NaN;
      this.vFaceTarget = false;
      this.vWaitForApex = false;
      this.apexSeen = false;
      TechniqueConfig.PearlCatchVariant setting = vexbot.EffectiveSettings.of(this.bot.method_5820()).pearlCatchType();
      TechniqueConfig.PearlCatchVariant type = setting;
      if (setting == TechniqueConfig.PearlCatchVariant.SMART) {
         double horiz = Math.hypot(target.method_23317() - this.bot.method_23317(), target.method_23321() - this.bot.method_23321());
         if (horiz <= 2.0 && target.method_24828()) {
            type = TechniqueConfig.PearlCatchVariant.STANDARD;
         } else if (horiz >= 6.0) {
            type = TechniqueConfig.PearlCatchVariant.ANGLE;
         } else {
            type = TechniqueConfig.PearlCatchVariant.HIGHER;
         }
      }

      float wallYaw = this.probeWallYaw();
      if (Float.isNaN(wallYaw) || setting != TechniqueConfig.PearlCatchVariant.STANDARD && setting != TechniqueConfig.PearlCatchVariant.SMART) {
         switch (type) {
            case HIGHER:
               this.vPreLaunch = true;
               this.vWaitForApex = true;
               this.vPearlTick = 5;
               this.vWcTick = Math.max(this.vPearlTick + 4, 12);
               this.vAirborne = this.vWcTick + 3;
               break;
            case INSTANT:
               this.vOffhandWc = OffhandManager.park(this.bot, this.windChargeSlot, 20);
               this.vPearlTick = 1;
               this.vWcTick = 2;
               this.vAirborne = 4;
               this.vSettleMax = 2;
               break;
            case ANGLE:
               this.vPitch = -55.0F;
               this.vWcPitch = -35.0F;
               this.vFaceTarget = true;
               this.vPearlTick = 1;
               this.vWcTick = 4;
               this.vAirborne = this.vWcTick + 3;
         }
      } else {
         this.vWallYaw = wallYaw;
         this.vPitch = -45.0F;
         this.vNoWc = true;
         this.vAirborne = 14;
      }
   }

   private void holdForSequence() {
      int want;
      if (this.vPreLaunch && !this.preLaunchFired) {
         want = this.windChargeSlot;
      } else if (!this.pearlFired) {
         want = this.pearlSlot;
      } else if (!this.wcFired && !this.vNoWc && !this.vOffhandWc) {
         want = this.windChargeSlot;
      } else {
         want = this.maceSlot;
      }

      if (want >= 0 && want <= 8) {
         class_1661 inv = this.bot.method_31548();
         if (InventoryUtils.selected(inv) != want) {
            InventoryUtils.select(inv, want);
            EquipmentSync.syncNow(this.bot);
         }
      }
   }

   private float yawTo(class_1297 e) {
      return (float)Math.toDegrees(Math.atan2(-(e.method_23317() - this.bot.method_23317()), e.method_23321() - this.bot.method_23321()));
   }

   private float probeWallYaw() {
      class_3218 level = this.bot.method_51469();
      class_2338 feet = this.bot.method_24515();
      float best = Float.NaN;
      int bestDist = Integer.MAX_VALUE;

      for (int i = 0; i < 8; i++) {
         double ang = i * (Math.PI / 4);
         double dx = -Math.sin(ang);
         double dz = Math.cos(ang);

         for (int d = 1; d <= 3; d++) {
            class_2338 at = feet.method_10069((int)Math.round(dx * d), 1, (int)Math.round(dz * d));
            if (this.isWallBlock(at)) {
               boolean tall = true;

               for (int h = 1; h < 4; h++) {
                  if (!this.isWallBlock(at.method_10086(h))) {
                     tall = false;
                     break;
                  }
               }

               if (tall && d < bestDist) {
                  bestDist = d;
                  best = (float)Math.toDegrees(ang);
               }
               break;
            }
         }
      }

      return best;
   }

   private boolean isWallBlock(class_2338 pos) {
      class_3218 level = this.bot.method_51469();
      return level.method_8320(pos).method_26206(level, pos, class_2350.field_11036);
   }

   private boolean tickLaunching() {
      String name = this.bot.method_5820();
      if (this.phaseTick > 40) {
         vexbot.VexBot.LOGGER.debug("[PearlCatch] {} launch timed out — back to fighting", name);
         this.abort();
         return false;
      } else {
         BotCommands.stopMoving(this.server, name);
         this.bot.method_5728(false);
         BotCommands.stopLookInterpolation(this.server, name);
         float pitchNow = this.vPitch;
         if (this.vPreLaunch && this.settled && this.phaseTick <= 1) {
            pitchNow = 80.0F;
         } else if (!Float.isNaN(this.vWcPitch) && this.settled && this.phaseTick >= this.vWcTick) {
            pitchNow = this.vWcPitch;
         }

         this.bot.method_36457(pitchNow);
         if (!Float.isNaN(this.vWallYaw)) {
            this.bot.method_36456(this.vWallYaw);
         }

         if (this.vFaceTarget && this.catchTarget != null) {
            this.bot.method_36456(this.yawTo(this.catchTarget));
         }

         this.bot.method_5847(this.bot.method_36454());
         this.bot.method_5636(this.bot.method_36454());
         this.holdForSequence();
         if (!this.settled) {
            this.bot.method_18800(0.0, this.bot.method_18798().field_1351, 0.0);
            double hSpeed = Math.hypot(this.bot.method_18798().field_1352, this.bot.method_18798().field_1350);
            if (this.bot.method_24828() && hSpeed < 0.03 || ++this.settleTicks >= this.vSettleMax) {
               this.settled = true;
               this.phaseTick = 0;
            }

            return true;
         } else {
            this.phaseTick++;
            if (this.vPreLaunch && this.phaseTick == 1) {
               SwapEngine.sameTickJumpAndWc(this.server, this.bot, this.windChargeSlot);
               this.preLaunchFired = true;
               return true;
            } else {
               if (this.vWaitForApex && !this.apexSeen && this.phaseTick > 1) {
                  boolean rising = this.bot.method_18798().field_1351 > 0.08;
                  if (rising) {
                     return true;
                  }

                  this.apexSeen = true;
                  this.vPearlTick = this.phaseTick;
                  int cdClear = 12;
                  this.vWcTick = Math.max(this.phaseTick + 1, cdClear);
                  this.vAirborne = this.vWcTick + 3;
               }

               if (!this.throwsDone()) {
                  this.bot.method_18800(0.0, this.bot.method_18798().field_1351, 0.0);
               }

               if (this.phaseTick == this.vPearlTick && !this.pearlFired) {
                  if (!this.vNoWc && !this.preLaunchFired && this.bot.method_7357().method_7904(new class_1799(class_1802.field_49098))) {
                     if (this.vOffhandWc) {
                        OffhandManager.unpark(this.bot);
                        this.vOffhandWc = false;
                     }

                     this.abort();
                     return false;
                  }

                  InventoryUtils.select(this.bot.method_31548(), this.pearlSlot);
                  class_1799 pearl = this.bot.method_6047();
                  if (pearl.method_31574(class_1802.field_8634)) {
                     try {
                        this.bot.field_13974.method_14256(this.bot, this.bot.method_51469(), pearl, class_1268.field_5808);
                        this.pearlFired = true;
                     } catch (Exception var8) {
                     }
                  }
               }

               if (this.phaseTick >= this.vWcTick && !this.vNoWc && !this.wcFired) {
                  float wcPitch = Float.isNaN(this.vWcPitch) ? this.vPitch : this.vWcPitch;
                  if (this.vOffhandWc) {
                     class_1799 wc = this.bot.method_6079();
                     if (wc.method_31574(class_1802.field_49098)) {
                        class_3218 var6 = this.bot.method_51469();
                        if (var6 instanceof class_3218) {
                           class_3218 level = var6;

                           try {
                              this.bot.field_13974.method_14256(this.bot, level, wc, class_1268.field_5810);
                              this.wcFired = true;
                           } catch (Exception var7) {
                           }
                        }
                     }
                  } else if (SwapEngine.fireWindChargeSelf(this.bot, this.windChargeSlot, wcPitch)) {
                     this.wcFired = true;
                  }

                  if (!this.wcFired && this.phaseTick < this.vWcTick + 14) {
                     this.vAirborne = Math.max(this.vAirborne, this.phaseTick + 3);
                  } else if (!this.wcFired) {
                     vexbot.VexBot.LOGGER.debug("[PearlCatch] {} charge never fired — riding the pearl alone", name);
                     this.vAirborne = this.phaseTick;
                  }
               }

               if (this.phaseTick >= this.vAirborne && this.throwsDone()) {
                  InventoryUtils.select(this.bot.method_31548(), this.maceSlot);
                  if (this.vOffhandWc) {
                     OffhandManager.unpark(this.bot);
                     this.vOffhandWc = false;
                  }

                  this.enterPhase(PearlCatchController.Phase.AIRBORNE);
               }

               return true;
            }
         }
      }
   }

   private boolean tickAirborne(class_1309 target) {
      this.phaseTick++;
      if (target == null || !target.method_5805()) {
         this.abort();
         return false;
      } else if (this.phaseTick > 100) {
         this.abort();
         return false;
      } else {
         InventoryUtils.select(this.bot.method_31548(), this.maceSlot);
         this.faceTarget(target);
         this.driftToward(target);
         boolean falling = this.bot.method_18798().field_1351 < -0.05 && this.phaseTick > 10;
         if (falling) {
            double hd = this.horizDist(target);
            if (hd > 4.5 && vexbot.EffectiveSettings.of(this.bot.method_5820()).elytraGlide() && this.equipElytra()) {
               ElytraFlight.beginGlide(this.bot);
               this.enterPhase(PearlCatchController.Phase.GLIDING);
            } else {
               if (hd > 6.0
                  && !this.bot.method_6128()
                  && vexbot.EffectiveSettings.of(this.bot.method_5820()).techniques().spearMacing
                  && this.hasSpearDashKit()) {
                  InventoryUtils.select(this.bot.method_31548(), this.maceSlot);
                  this.cooldownLeft = 60;
                  this.enterPhase(PearlCatchController.Phase.IDLE);
                  return false;
               }

               this.enterPhase(PearlCatchController.Phase.SMASHING);
            }
         }

         return true;
      }
   }

   private boolean tickGliding(class_1309 target) {
      this.phaseTick++;
      if (target == null || !target.method_5805()) {
         this.unequipElytra();
         this.abort();
         return false;
      } else if (this.phaseTick > 200) {
         this.unequipElytra();
         this.abort();
         return false;
      } else if (this.bot.method_24828() && this.phaseTick > 5) {
         this.unequipElytra();
         this.abort();
         return false;
      } else {
         ElytraFlight.beginGlide(this.bot);
         InventoryUtils.select(this.bot.method_31548(), this.maceSlot);
         this.faceTarget(target);
         class_243 v = this.bot.method_18798();
         double dx = target.method_23317() - this.bot.method_23317();
         double dz = target.method_23321() - this.bot.method_23321();
         double hd = Math.sqrt(dx * dx + dz * dz);
         if (hd > 0.5) {
            double speed = Math.max(0.4, Math.hypot(v.field_1352, v.field_1350));
            double nx = dx / hd * speed;
            double nz = dz / hd * speed;
            this.bot.method_18800(v.field_1352 * 0.6 + nx * 0.4, v.field_1351, v.field_1350 * 0.6 + nz * 0.4);
         }

         if (hd <= 3.0 && this.bot.method_23318() > target.method_23318() + 2.0) {
            this.unequipElytra();
            this.enterPhase(PearlCatchController.Phase.SMASHING);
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
                  this.cooldownLeft = 60;
                  this.enterPhase(PearlCatchController.Phase.IDLE);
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

   private void enterPhase(PearlCatchController.Phase p) {
      this.phase = p;
      this.phaseTick = 0;
   }

   private void abort() {
      this.unequipElytra();
      InventoryUtils.select(this.bot.method_31548(), this.prevSlot);
      this.cooldownLeft = 30;
      this.enterPhase(PearlCatchController.Phase.IDLE);
   }

   private int findMaceSlot() {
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
   }

   private int findWindChargeSlot() {
      int i = InventoryWatcher.find(this.bot, class_1802.field_49098);
      return i < 9 ? i : -1;
   }

   private int findPearlSlot() {
      return InventoryWatcher.find(this.bot, class_1802.field_8634);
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

   private double horizDist(class_1309 target) {
      double dx = target.method_23317() - this.bot.method_23317();
      double dz = target.method_23321() - this.bot.method_23321();
      return Math.sqrt(dx * dx + dz * dz);
   }

   private boolean isUsableElytra(class_1799 s) {
      return s.method_31574(class_1802.field_8833) && s.method_7919() < s.method_7936() - 1;
   }

   private boolean equipElytra() {
      class_1799 chest = this.bot.method_6118(class_1304.field_6174);
      if (this.isUsableElytra(chest)) {
         return true;
      } else {
         class_1661 inv = this.bot.method_31548();

         for (int i = 0; i < 36; i++) {
            class_1799 s = inv.method_5438(i);
            if (this.isUsableElytra(s)) {
               class_1799 elytra = s.method_7972();
               inv.method_5447(i, chest.method_7972());
               this.bot.method_5673(class_1304.field_6174, elytra);
               this.chestStashSlot = i;
               return true;
            }
         }

         return false;
      }
   }

   private static boolean isChestPiece(class_1799 s) {
      return !s.method_7960() && !s.method_31574(class_1802.field_8833) && ArmorEvaluator.getSlot(s) == class_1304.field_6174;
   }

   private void unequipElytra() {
      class_1799 chest = this.bot.method_6118(class_1304.field_6174);
      if (chest.method_31574(class_1802.field_8833)) {
         class_1661 inv = this.bot.method_31548();
         if (this.chestStashSlot >= 0 && this.chestStashSlot < 36) {
            int from = isChestPiece(inv.method_5438(this.chestStashSlot)) ? this.chestStashSlot : -1;

            for (int i = 0; from < 0 && i < 36; i++) {
               if (isChestPiece(inv.method_5438(i))) {
                  from = i;
               }
            }

            if (from < 0) {
               for (int ix = 0; ix < 36; ix++) {
                  if (inv.method_5438(ix).method_7960()) {
                     inv.method_5447(ix, chest.method_7972());
                     this.bot.method_5673(class_1304.field_6174, class_1799.field_8037);
                     break;
                  }
               }
            } else {
               class_1799 stashed = inv.method_5438(from).method_7972();
               inv.method_5447(from, chest.method_7972());
               this.bot.method_5673(class_1304.field_6174, stashed);
            }
         } else {
            for (int ixx = 0; ixx < 36; ixx++) {
               if (inv.method_5438(ixx).method_7960()) {
                  inv.method_5447(ixx, chest.method_7972());
                  this.bot.method_5673(class_1304.field_6174, class_1799.field_8037);
                  break;
               }
            }
         }

         this.chestStashSlot = -1;
      }
   }

   private void faceTarget(class_1309 target) {
      float[] look = BotMath.diveLookAngles(
         this.bot.method_36454(),
         target.method_23317() - this.bot.method_33571().field_1352,
         target.method_23318() - this.bot.method_23320(),
         target.method_23321() - this.bot.method_33571().field_1350,
         this.bot.method_6128()
      );
      float yaw = look[0];
      float pitch = look[1];
      this.bot.method_36456(yaw);
      this.bot.method_36457(pitch);
      this.bot.field_6241 = yaw;
   }

   private void driftToward(class_1309 target) {
      String name = this.bot.method_5820();
      double dist = this.bot.method_5739(target);
      if (dist > 1.5) {
         BotCommands.moveToward(this.server, this.bot, target.method_23317() - this.bot.method_23317(), target.method_23321() - this.bot.method_23321());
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
      GLIDING,
      SMASHING;
   }
}
