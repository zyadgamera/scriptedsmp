package vexbot.bot.ai;

import java.util.Random;
import net.minecraft.class_1268;
import net.minecraft.class_1304;
import net.minecraft.class_1309;
import net.minecraft.class_1661;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_243;
import net.minecraft.class_3222;
import net.minecraft.class_3489;
import net.minecraft.class_9284;
import net.minecraft.class_9334;
import net.minecraft.class_2902.class_2903;
import net.minecraft.server.MinecraftServer;
import vexbot.bot.InventoryWatcher;
import vexbot.compat.McCompat;
import vexbot.nav.VexAirNav;
import vexbot.settings.TechniqueConfig;
import vexbot.util.BotCommands;
import vexbot.util.BotMath;
import vexbot.util.ElytraFlight;
import vexbot.util.EnchantmentUtils;
import vexbot.util.EquipmentSync;
import vexbot.util.InventoryUtils;
import vexbot.util.StunSlam;
import vexbot.util.VexLog;

public final class ElytraMaceController {
   private static final double TARGET_HEIGHT = 10.0;
   private static final double UNEQUIP_HEIGHT = 3.0;
   private static final double HEAD_LOCK_HEIGHT = 12.0;
   private static final double MIN_FALL_DIST = 1.5;
   private static final double SMASH_RANGE = 8.0;
   private static final int COOLDOWN_TICKS = 12;
   private static final int RECHAIN_COOLDOWN_TICKS = 10;
   private static final double[] LVL_COOLDOWN_MULT = new double[]{3.5, 2.5, 1.8, 1.3, 1.0};
   private static final double[] LVL_RECHAIN_CHANCE = new double[]{0.0, 0.0, 0.25, 0.6, 1.0};
   private static final double[] LVL_AIM_ERROR = new double[]{2.6, 1.8, 1.1, 0.5, 0.0};
   private static final double[] LVL_OVERSHOOT_HEIGHT = new double[]{7.0, 4.5, 2.5, 1.0, 0.0};
   private static final double[] LVL_LATE_UNEQUIP = new double[]{2.6, 1.8, 1.0, 0.4, 0.0};
   private static final double[] LVL_MISS_ROCKET = new double[]{0.45, 0.3, 0.15, 0.05, 0.0};
   private int climbRocketDelay = 0;
   private static final int LVL_MIN_AIR_STUNSLAM = 4;
   private static final int MAX_PHASE_TICKS = 200;
   private static final double TRIGGER_RANGE = 40.0;
   private static final int EQUIP_SETTLE_TICKS = 3;
   private static final float CLIMB_PITCH = -90.0F;
   private static final float CLIMB_PITCH_SPREAD = 12.0F;
   private double apexJitter = 0.0;
   private float climbJitter = 0.0F;
   private static final int MIN_ROCKETS = 2;
   private static final int MAX_ROCKETS = 1;
   private static final double AIR_TRIGGER_RANGE = 50.0;
   private static final double AIR_APEX_OFFSET = 2.0;
   private static final int MIN_AIR_ROCKETS = 3;
   private static final int AIR_CLIMB_ROCKETS = 8;
   private static final int AIR_ROCKET_INTERVAL = 8;
   private static final int GLIDE_DOWN_MAX_TICKS = 400;
   private static final float GLIDE_DOWN_PITCH = 20.0F;
   private ElytraMaceController.Phase phase = ElytraMaceController.Phase.IDLE;
   private int phaseTick = 0;
   private int cooldown = 0;
   private int rocketsUsed = 0;
   private boolean aerialChase = false;
   private int lastRocketTick = -100;
   private int maceSlot = -1;
   private int chestSaveSlot = -1;
   private int elytraFromSlot = -1;
   private int prevSelected = 0;
   private boolean hadOriginalChestplate = false;
   private static final Random RNG = new Random();
   private final StunSlam stunSlam = new StunSlam();
   private final DiveLead lead = new DiveLead();
   private final DiveCover cover = new DiveCover();
   private double diveOffX;
   private double diveOffZ;
   private final class_3222 bot;
   private final MinecraftServer server;
   private Runnable onSmashLanded;
   private TechniqueConfig.RocketMaceVariant rocketVariant = TechniqueConfig.RocketMaceVariant.V1_CLIMB_DROP;
   private final ElytraObstacleGuard.CrashDetector crashGuard = new ElytraObstacleGuard.CrashDetector();

   private double smashHitRange() {
      return new vexbot.EffectiveSettings(this.bot.method_5820()).attackRange();
   }

   private int elytraMaceLevel() {
      int lvl = vexbot.EffectiveSettings.of(this.bot.method_5820()).difficultyParams().elytraMaceLevel;
      return Math.max(1, Math.min(5, lvl));
   }

   public ElytraMaceController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
   }

   public void setOnSmashLanded(Runnable cb) {
      this.onSmashLanded = cb;
   }

   public boolean hasFireworksForCombo() {
      return !new vexbot.EffectiveSettings(this.bot.method_5820()).techniques().rocketMace ? false : this.countItem(class_1802.field_8639) >= 2;
   }

   private void resolveRocketVariant() {
      Class<TechniqueConfig.RocketMaceVariant> V = TechniqueConfig.RocketMaceVariant.class;
      TechniqueConfig.RocketMaceVariant want = new vexbot.EffectiveSettings(this.bot.method_5820()).techniques().rocketMaceVariant;
      this.rocketVariant = want;
      if (want != TechniqueConfig.RocketMaceVariant.V1_CLIMB_DROP && !this.hasDurationIiiRocket()) {
         this.rocketVariant = TechniqueConfig.RocketMaceVariant.V1_CLIMB_DROP;
      }

      if (this.rocketVariant == TechniqueConfig.RocketMaceVariant.V4_WINDBURST_LOOP && !this.hasWindBurstMace()) {
         this.rocketVariant = TechniqueConfig.RocketMaceVariant.V1_CLIMB_DROP;
      }
   }

   private boolean hasDurationIiiRocket() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 36; i++) {
         class_1799 st = inv.method_5438(i);
         if (st.method_31574(class_1802.field_8639)) {
            class_9284 fw = (class_9284)st.method_58694(class_9334.field_49616);
            if (fw != null && fw.comp_2391() >= 3) {
               return true;
            }
         }
      }

      return false;
   }

   private boolean hasWindBurstMace() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 9; i++) {
         class_1799 st = inv.method_5438(i);
         if (st.method_31574(class_1802.field_49814) && EnchantmentUtils.getEnchantLevel(st, "wind_burst") >= 1) {
            return true;
         }
      }

      return false;
   }

   private boolean skipsApexDance() {
      return this.rocketVariant == TechniqueConfig.RocketMaceVariant.V2_BOOST_TURN_HIT
         || this.rocketVariant == TechniqueConfig.RocketMaceVariant.V4_WINDBURST_LOOP;
   }

   public boolean hasGearForCombo() {
      TechniqueConfig tech = vexbot.EffectiveSettings.of(this.bot.method_5820()).techniques();
      if (!tech.diveBomb || !tech.rocketMace) {
         return false;
      } else if (this.findMaceInHotbar() < 0) {
         return false;
      } else if (this.countItem(class_1802.field_8639) < 2) {
         return false;
      } else {
         return this.findElytraInInventory() >= 0 ? true : ElytraFlight.isUsable(this.bot.method_6118(class_1304.field_6174));
      }
   }

   private boolean canRechainImmediately(class_1309 target, double dist) {
      if (target == null || !target.method_5805()) {
         return false;
      } else if (dist > 40.0) {
         return false;
      } else if (this.findMaceInHotbar() < 0) {
         return false;
      } else {
         return this.countItem(class_1802.field_8639) < 2 ? false : this.findElytraInInventory() >= 0;
      }
   }

   public boolean tick(class_1309 target, double dist) {
      if (this.cooldown > 0) {
         this.cooldown--;
      }
      return switch (this.phase) {
         case IDLE -> this.tickIdle(target, dist);
         case EQUIPPING -> this.tickEquipping();
         case LAUNCHING -> this.tickLaunching();
         case CLIMBING -> this.tickClimbing(target);
         case APEX_UNEQUIP -> this.tickApexUnequip(target);
         case APEX_REEQUIP -> this.tickApexReequip(target);
         case DIVING -> this.tickDiving(target);
         case UNEQUIPPING -> this.tickUnequipping(target);
         case SMASHING -> this.tickSmashing(target);
         case AERIAL_PURSUE -> this.tickAerialPursue(target);
         case GLIDE_DOWN -> this.tickGlideDown();
      };
   }

   public void reset() {
      if (this.phase != ElytraMaceController.Phase.IDLE) {
         if (this.phase != ElytraMaceController.Phase.GLIDE_DOWN) {
            this.abort();
         }

         if (this.phase == ElytraMaceController.Phase.GLIDE_DOWN) {
            this.tickGlideDown();
         }
      }
   }

   public boolean isExecuting() {
      return this.phase != ElytraMaceController.Phase.IDLE;
   }

   private boolean tickIdle(class_1309 target, double dist) {
      if (!vexbot.EffectiveSettings.of(this.bot.method_5820()).techniques().diveBomb) {
         return false;
      } else {
         this.ensureChestplateOnGround();
         if (!vexbot.EffectiveSettings.of(this.bot.method_5820()).techniques().rocketMace) {
            return false;
         } else if (target == null || !target.method_5805()) {
            return false;
         } else if (this.cooldown > 0) {
            return false;
         } else if (!this.bot.method_24828()) {
            return false;
         } else {
            boolean targetAir = this.isTargetAirborne(target);
            if (targetAir) {
               if (dist > 50.0) {
                  return false;
               }
            } else if (dist > 40.0) {
               return false;
            }

            this.maceSlot = this.findMaceInHotbar();
            if (this.maceSlot < 0) {
               return false;
            } else {
               int needRockets = targetAir ? 3 : 2;
               if (this.countItem(class_1802.field_8639) < needRockets) {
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
                        if (!targetAir && !this.cover.reachable(target, this.bot.field_6012)) {
                           return false;
                        } else if (!DiveCover.openAbove(this.bot, 6.0)) {
                           return false;
                        } else if (ElytraSkill.skipLaunch(this.bot)) {
                           this.cooldown = ElytraSkill.hesitateTicks(this.bot);
                           return false;
                        } else {
                           this.aerialChase = targetAir;
                           this.prevSelected = InventoryUtils.selected(this.bot.method_31548());
                           this.enterPhase(ElytraMaceController.Phase.EQUIPPING);
                           return true;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private boolean tickEquipping() {
      this.phaseTick++;
      if (this.phaseTick > 200) {
         this.abort();
         return false;
      } else if (this.elytraFromSlot == -1) {
         this.enterPhase(ElytraMaceController.Phase.LAUNCHING);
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
               this.enterPhase(ElytraMaceController.Phase.LAUNCHING);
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
            this.resolveRocketVariant();
            this.enterPhase(ElytraMaceController.Phase.CLIMBING);
            return true;
         }
      }
   }

   private boolean tickClimbing(class_1309 target) {
      this.phaseTick++;
      if (this.phaseTick == 1) {
         this.rocketsUsed = 0;
         this.lastRocketTick = -100;
         this.apexJitter = -2.0 + RNG.nextDouble() * 5.0;
         this.climbJitter = (float)(RNG.nextDouble() * 12.0);
         this.climbRocketDelay = RNG.nextDouble() < LVL_MISS_ROCKET[this.elytraMaceLevel() - 1] ? 8 + RNG.nextInt(13) : 0;
      }

      if (target == null || !target.method_5805()) {
         this.abort();
         return false;
      } else if (this.phaseTick > 200) {
         this.abort();
         return false;
      } else if (!this.bot.method_6128() && this.phaseTick > 10) {
         this.abort();
         return false;
      } else if (this.lostCover(target)) {
         this.abort();
         return false;
      } else {
         double overshoot = LVL_OVERSHOOT_HEIGHT[this.elytraMaceLevel() - 1];
         double apexY = (this.aerialChase ? target.method_23318() + 2.0 + overshoot * 0.5 : target.method_23318() + 10.0 + overshoot) + this.apexJitter;
         if (this.bot.method_23318() >= apexY) {
            if (!this.aerialChase && this.skipsApexDance()) {
               this.aimAt(target, true);
               this.enterPhase(ElytraMaceController.Phase.DIVING);
               return true;
            } else {
               this.enterPhase(this.aerialChase ? ElytraMaceController.Phase.AERIAL_PURSUE : ElytraMaceController.Phase.APEX_UNEQUIP);
               return true;
            }
         } else if (this.aerialChase || this.rocketsUsed < 1 || this.phaseTick < 8 + this.climbRocketDelay || !(this.bot.method_18798().field_1351 <= 0.0)) {
            double dx = target.method_23317() - this.bot.method_23317();
            double dz = target.method_23321() - this.bot.method_23321();
            if (this.aerialChase && vexbot.EffectiveSettings.of(this.bot.method_5820()).vexNav()) {
               class_243 air = VexAirNav.steer(this.bot, target);
               if (air != null) {
                  dx = air.field_1352 - this.bot.method_23317();
                  dz = air.field_1350 - this.bot.method_23321();
               }
            }

            float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
            this.bot.method_36456(yaw);
            this.bot.method_36457(-90.0F + this.climbJitter);
            this.bot.field_6241 = yaw;
            if (this.aerialChase) {
               if (this.bot.method_6128() && this.rocketsUsed < 8 && this.phaseTick - this.lastRocketTick >= 8 && this.countItem(class_1802.field_8639) > 0) {
                  if (RNG.nextDouble() >= LVL_MISS_ROCKET[this.elytraMaceLevel() - 1]) {
                     this.fireRocket();
                     this.rocketsUsed++;
                  }

                  this.lastRocketTick = this.phaseTick;
               }

               if (this.countItem(class_1802.field_8639) == 0 && this.bot.method_23318() < target.method_23318() - 2.0) {
                  this.abort();
                  return false;
               }
            } else if (this.rocketsUsed < 1 && this.phaseTick == 1 + this.climbRocketDelay) {
               this.fireRocket();
               this.rocketsUsed++;
            }

            return true;
         } else if (this.skipsApexDance()) {
            this.aimAt(target, true);
            this.enterPhase(ElytraMaceController.Phase.DIVING);
            return true;
         } else {
            this.enterPhase(ElytraMaceController.Phase.APEX_UNEQUIP);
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
               this.chestSaveSlot = this.findFreeHotbarSlot();
               if (this.chestSaveSlot < 0) {
                  this.chestSaveSlot = 8;
               }
            }

            this.swapChestEquipment();
         }

         this.aimAt(target, true);
         if (this.phaseTick > 3 && !this.bot.method_6128()) {
            this.enterPhase(ElytraMaceController.Phase.APEX_REEQUIP);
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
            this.enterPhase(ElytraMaceController.Phase.DIVING);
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
            double[] off = ElytraSkill.diveOffset(this.bot);
            this.diveOffX = off[0];
            this.diveOffZ = off[1];
         }

         if (this.crashGuard.crashed(this.bot)) {
            VexLog.brief(vexbot.VexBot.LOGGER, "[VexBot] '{}' flew into something — breaking off the elytra dive", this.bot.method_5820());
            this.abort();
            return false;
         } else {
            ElytraFlight.beginGlide(this.bot);
            double heightAboveTarget = this.bot.method_23318() - target.method_23318();
            BotCommands.stopMoving(this.server, this.bot.method_5820());
            this.bot.method_5728(false);
            int eta = DiveLead.ticksToDrop(Math.max(0.0, heightAboveTarget - 1.0), this.bot.method_18798().field_1351);
            class_243 aimPt = this.lead.lead(target, eta).method_1031(this.diveOffX, 0.0, this.diveOffZ);
            double steer = ElytraSkill.steer(this.bot);
            double hx = aimPt.field_1352 - this.bot.method_23317();
            double hz = aimPt.field_1350 - this.bot.method_23321();
            double hd = Math.sqrt(hx * hx + hz * hz);
            boolean targetStationary = !this.lead.moving(target);
            if (targetStationary) {
               class_243 dm = this.bot.method_18798();
               if (hd <= 1.2) {
                  this.aimStraightDown();
                  this.bot.method_18800(hx * 0.25 * steer, dm.field_1351, hz * 0.25 * steer);
               } else {
                  this.aimAt(target, true);
                  double step = Math.min(0.35, hd * 0.4) * steer;
                  this.bot.method_18800(hx / hd * step, dm.field_1351, hz / hd * step);
               }
            } else {
               this.aimAtHead(target, aimPt);
               if (hd > 0.05) {
                  double step = Math.min(0.5, hd * 0.5) * steer;
                  class_243 dm = this.bot.method_18798();
                  this.bot.method_18800(hx / hd * step, dm.field_1351, hz / hd * step);
               }
            }

            InventoryUtils.select(this.bot.method_31548(), this.maceSlot);
            double late = LVL_LATE_UNEQUIP[this.elytraMaceLevel() - 1];
            if (heightAboveTarget <= 3.0 - late || this.bot.method_5739(target) <= 9.0 - late) {
               this.enterPhase(ElytraMaceController.Phase.UNEQUIPPING);
            }

            return true;
         }
      }
   }

   private boolean tickAerialPursue(class_1309 target) {
      this.phaseTick++;
      if (target == null || !target.method_5805()) {
         this.abort();
         return false;
      } else if (this.phaseTick > 200) {
         this.abort();
         return false;
      } else if (this.crashGuard.crashed(this.bot)) {
         VexLog.brief(vexbot.VexBot.LOGGER, "[VexBot] '{}' flew into something — breaking off the elytra chase", this.bot.method_5820());
         this.abort();
         return false;
      } else {
         if (!this.bot.method_6128()) {
            ElytraFlight.beginGlide(this.bot);
         }

         InventoryUtils.select(this.bot.method_31548(), this.maceSlot);
         double dx = target.method_23317() - this.bot.method_23317();
         double dz = target.method_23321() - this.bot.method_23321();
         double horiz = Math.sqrt(dx * dx + dz * dz);
         double dist3d = this.bot.method_5739(target);
         if (horiz <= 8.0 && dist3d <= 9.0) {
            this.enterPhase(ElytraMaceController.Phase.UNEQUIPPING);
            return true;
         } else if (target.method_24828()) {
            this.aerialChase = false;
            this.enterPhase(ElytraMaceController.Phase.DIVING);
            return true;
         } else {
            double tx = target.method_23317();
            double ty = target.method_23318() + 2.0;
            double tz = target.method_23321();
            class_243 air = vexbot.EffectiveSettings.of(this.bot.method_5820()).vexNav() ? VexAirNav.steer(this.bot, target) : null;
            if (air != null) {
               tx = air.field_1352;
               ty = air.field_1351;
               tz = air.field_1350;
            }

            this.aimAtHead(target);
            BotCommands.stopMoving(this.server, this.bot.method_5820());
            this.bot.method_5728(false);
            double vx = tx - this.bot.method_23317();
            double vy = ty - this.bot.method_23318();
            double vz = tz - this.bot.method_23321();
            double d = Math.sqrt(vx * vx + vy * vy + vz * vz);
            if (d > 0.05) {
               double step = Math.min(1.0, d * 0.5);
               this.bot.method_18800(vx / d * step, vy / d * step, vz / d * step);
            }

            return true;
         }
      }
   }

   private boolean tickUnequipping(class_1309 target) {
      this.phaseTick++;
      if (target != null && target.method_5805()) {
         this.aimAtHead(target);
      }

      if (this.phaseTick == 1) {
         class_1799 chest = this.bot.method_6118(class_1304.field_6174);
         if (chest.method_31574(class_1802.field_8833)) {
            int wearFrom = -1;
            if (this.hadOriginalChestplate) {
               wearFrom = this.chestSaveSlot >= 0 && isChestplate(this.bot.method_31548().method_5438(this.chestSaveSlot))
                  ? this.chestSaveSlot
                  : this.findBestChestplateInInventory();
            }

            if (wearFrom >= 0) {
               this.bot.method_5673(class_1304.field_6174, this.bot.method_31548().method_5438(wearFrom).method_7972());
               this.bot.method_31548().method_5447(wearFrom, chest.method_7972());
            } else {
               int elytraStore = this.findElytraStoreSlot();
               if (elytraStore >= 0) {
                  this.bot.method_5673(class_1304.field_6174, class_1799.field_8037);
                  this.bot.method_31548().method_5447(elytraStore, chest.method_7972());
               }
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
            this.enterPhase(ElytraMaceController.Phase.SMASHING);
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
         this.aimAtHead(target);
         double dist = this.bot.method_5739(target);
         boolean inRange = dist <= this.smashHitRange();
         boolean hasFall = this.bot.field_6017 > 1.5 && MaceSmashGates.botMayUseSmashFallBonus(this.bot);
         boolean landed = this.bot.method_24828() && this.phaseTick > 3;
         BotCommands.stopMoving(this.server, this.bot.method_5820());
         this.bot.method_5728(false);
         if (!inRange && !this.bot.method_24828()) {
            class_243 aimPt = this.lead
               .lead(target, DiveLead.ticksToDrop(this.bot.method_23318() - target.method_23320(), this.bot.method_18798().field_1351))
               .method_1031(this.diveOffX, 0.0, this.diveOffZ);
            double hx = aimPt.field_1352 - this.bot.method_23317();
            double hz = aimPt.field_1350 - this.bot.method_23321();
            double hd = Math.sqrt(hx * hx + hz * hz);
            if (ElytraSkill.level(this.bot) < 5 && this.bot.method_23318() - target.method_23318() > 4.0) {
               int fallTicks = DiveLead.ticksToDrop(this.bot.method_23318() - target.method_23320(), this.bot.method_18798().field_1351);
               double canClose = fallTicks * 0.42 * ElytraSkill.steer(this.bot) + this.smashHitRange();
               if (hd > canClose) {
                  this.abort();
                  return false;
               }
            }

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
               boolean mayAirSlam = ssCfg.elytraStunSlam && this.elytraMaceLevel() >= 4;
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

                  if (this.onSmashLanded != null) {
                     this.onSmashLanded.run();
                  }

                  InventoryUtils.select(this.bot.method_31548(), this.prevSelected);
                  int lvl = this.elytraMaceLevel();
                  double m = LVL_COOLDOWN_MULT[lvl - 1];
                  boolean rechain = this.canRechainImmediately(target, dist) && RNG.nextDouble() < LVL_RECHAIN_CHANCE[lvl - 1];
                  this.cooldown = (int)Math.round((rechain ? 10 : 12) * m);
                  this.aerialChase = false;
                  if (this.bot.method_24828()) {
                     this.ensureChestplateOnGround();
                  }

                  this.enterPhase(ElytraMaceController.Phase.IDLE);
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

   private void enterPhase(ElytraMaceController.Phase p) {
      this.phase = p;
      this.phaseTick = 0;
   }

   private void abort() {
      this.crashGuard.reset();
      if (!this.bot.method_24828()) {
         this.enterPhase(ElytraMaceController.Phase.GLIDE_DOWN);
      } else {
         this.restoreChest();
         InventoryUtils.select(this.bot.method_31548(), this.prevSelected);
         this.cooldown = (int)Math.round(6.0 * LVL_COOLDOWN_MULT[this.elytraMaceLevel() - 1]);
         this.aerialChase = false;
         this.enterPhase(ElytraMaceController.Phase.IDLE);
      }
   }

   private boolean maybeTickElytraOff(double heightAboveGround) {
      if (!new vexbot.EffectiveSettings(this.bot.method_5820()).techniques().elytraPreserve) {
         return false;
      } else if (heightAboveGround < 8.0) {
         return false;
      } else if (this.bot.method_18798().field_1351 < -0.5) {
         return false;
      } else {
         int cycle = this.phaseTick % 19;
         if (cycle >= 15) {
            if (this.bot.method_6128()) {
               this.bot.method_66281();
            }

            return true;
         } else {
            if (cycle == 0 && !this.bot.method_6128()) {
               this.engageFallFlying();
            }

            return false;
         }
      }
   }

   private boolean tickGlideDown() {
      boolean glideHeldOff = this.maybeTickElytraOff(
         this.bot.method_23318() - this.bot.method_51469().method_8598(class_2903.field_13197, this.bot.method_24515()).method_10264()
      );
      this.phaseTick++;
      if (this.phaseTick > 400) {
         this.forceGroundReset();
         return false;
      } else if (!this.bot.method_24828() && !this.bot.method_5799() && !this.bot.method_5771()) {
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

         if (!glideHeldOff) {
            this.engageFallFlying();
         }

         float yaw = this.bot.method_36454();
         this.bot.method_36457(20.0F);
         this.bot.field_6241 = yaw;
         BotCommands.stopMoving(this.server, this.bot.method_5820());
         this.bot.method_5728(false);
         return true;
      } else {
         this.forceGroundReset();
         return false;
      }
   }

   private void forceGroundReset() {
      if (this.bot.method_6128()) {
         this.bot.method_66281();
      }

      this.aerialChase = false;
      if (this.bot.method_24828()) {
         this.ensureChestplateOnGround();
      } else {
         this.restoreChest();
      }

      InventoryUtils.select(this.bot.method_31548(), this.prevSelected);
      this.cooldown = (int)Math.round(6.0 * LVL_COOLDOWN_MULT[this.elytraMaceLevel() - 1]);
      this.enterPhase(ElytraMaceController.Phase.IDLE);
   }

   private void engageFallFlying() {
      if (!this.bot.method_6128()) {
         ElytraFlight.beginGlide(this.bot);
      }
   }

   private void restoreChest() {
      class_1799 chest = this.bot.method_6118(class_1304.field_6174);
      if (chest.method_31574(class_1802.field_8833)) {
         class_1799 elytra = chest.method_7972();
         if (this.hadOriginalChestplate && this.chestSaveSlot >= 0 && isChestplate(this.bot.method_31548().method_5438(this.chestSaveSlot))) {
            class_1799 toWear = this.bot.method_31548().method_5438(this.chestSaveSlot).method_7972();
            this.bot.method_5673(class_1304.field_6174, toWear);
            this.bot.method_31548().method_5447(this.chestSaveSlot, elytra);
         } else {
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

   private void aimAtHead(class_1309 target) {
      this.aimAtHead(target, target.method_73189());
   }

   private void aimAtHead(class_1309 target, class_243 feet) {
      double err = LVL_AIM_ERROR[this.elytraMaceLevel() - 1];
      double ex = 0.0;
      double ez = 0.0;
      if (err > 0.0) {
         long slot = this.bot.method_51469().method_75260() / 10L;
         Random r = new Random(this.bot.method_5628() * 31L + slot);
         ex = (r.nextDouble() - 0.5) * 2.0 * err;
         ez = (r.nextDouble() - 0.5) * 2.0 * err;
      }

      float[] look = BotMath.diveLookAngles(
         this.bot.method_36454(),
         feet.field_1352 + ex - this.bot.method_33571().field_1352,
         feet.field_1351 + target.method_5751() - this.bot.method_33571().field_1351,
         feet.field_1350 + ez - this.bot.method_33571().field_1350,
         this.bot.method_6128()
      );
      float yaw = look[0];
      float pitch = look[1];
      this.bot.method_36456(yaw);
      this.bot.method_36457(pitch);
      this.bot.field_6241 = yaw;
   }

   private void aimStraightDown() {
      this.bot.method_36457(90.0F);
      this.bot.field_6241 = this.bot.method_36454();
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
      int first = InventoryWatcher.find(this.bot, class_1802.field_49814);
      if (first >= 0 && first < 9) {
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
      } else {
         return -1;
      }
   }

   private int findBestChestplateInInventory() {
      class_1661 inv = this.bot.method_31548();
      int best = -1;
      double bestScore = -1.0;

      for (int i = 0; i < 36; i++) {
         class_1799 s = inv.method_5438(i);
         if (isChestplate(s)) {
            double score = ArmorEvaluator.score(s);
            if (score > bestScore) {
               bestScore = score;
               best = i;
            }
         }
      }

      return best;
   }

   private static boolean isChestplate(class_1799 s) {
      return !s.method_31574(class_1802.field_8833) && ArmorEvaluator.getSlot(s) == class_1304.field_6174;
   }

   private int findElytraInInventory() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 36; i++) {
         if (ElytraFlight.isUsable(inv.method_5438(i))) {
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

   private boolean lostCover(class_1309 target) {
      return !this.aerialChase && target.method_24828() && !this.cover.reachable(target, this.bot.field_6012);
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

   private static enum Phase {
      IDLE,
      EQUIPPING,
      LAUNCHING,
      CLIMBING,
      APEX_UNEQUIP,
      APEX_REEQUIP,
      DIVING,
      UNEQUIPPING,
      SMASHING,
      AERIAL_PURSUE,
      GLIDE_DOWN;
   }
}
