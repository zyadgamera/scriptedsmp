package vexbot.bot.ai;

import net.minecraft.class_1268;
import net.minecraft.class_1304;
import net.minecraft.class_1309;
import net.minecraft.class_1661;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_243;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.compat.McCompat;
import vexbot.util.BotCommands;
import vexbot.util.BotMath;
import vexbot.util.ElytraFlight;
import vexbot.util.EquipmentSync;
import vexbot.util.InventoryUtils;
import vexbot.util.SwapEngine;

public final class RocketlessElytraController {
   private static final int TICK_FIRE_PEARL = 1;
   private static final int TICK_FIRE_WC = 4;
   private static final int TICK_EQUIP_ELYTRA = 7;
   private static final int TICK_FIRE_WC_ONLY = 1;
   private static final int TICK_WC_ONLY_ELYTRA = 4;
   private static final double MIN_TRIGGER_DIST = 4.0;
   private static final double MAX_TRIGGER_DIST = 48.0;
   private static final double REHEIGHT_DELTA = 3.0;
   private static final int REHEIGHT_COOLDOWN = 30;
   private static final double SMASH_ENTER_DIST = 8.0;
   private static final double MIN_FALL_DIST = 1.5;
   private static final int GLIDE_MAX_TICKS = 260;
   private static final int SMASH_MAX_TICKS = 60;
   private static final int COOLDOWN_TICKS = 80;
   private static final int SETTLE_MAX = 30;
   private final class_3222 bot;
   private final MinecraftServer server;
   private final String botName;
   private final DiveCover cover = new DiveCover();
   private Runnable onSmashLanded = null;
   private RocketlessElytraController.Phase phase = RocketlessElytraController.Phase.IDLE;
   private int phaseTick = 0;
   private int cooldownLeft = 0;
   private int reheightCd = 0;
   private boolean settled = false;
   private int settleTicks = 0;
   private boolean pearlLaunch = false;
   private int prevSlot = 0;
   private int maceSlot = -1;
   private int windChargeSlot = -1;
   private int pearlSlot = -1;
   private int chestStashSlot = -1;

   private double smashRange() {
      return new vexbot.EffectiveSettings(this.botName).attackRange();
   }

   public RocketlessElytraController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
      this.botName = bot.method_5820();
   }

   public void setOnSmashLanded(Runnable cb) {
      this.onSmashLanded = cb;
   }

   public boolean isExecuting() {
      return this.phase != RocketlessElytraController.Phase.IDLE;
   }

   public boolean tick(class_1309 target, double dist) {
      if (this.cooldownLeft > 0) {
         this.cooldownLeft--;
      }

      if (this.reheightCd > 0) {
         this.reheightCd--;
      }

      if (this.phase == RocketlessElytraController.Phase.IDLE) {
         if (!this.canStart(target, dist)) {
            return false;
         } else {
            this.beginLaunch();
            return true;
         }
      } else if (target != null && target.method_5805()) {
         return switch (this.phase) {
            case LAUNCHING -> this.tickLaunching();
            case GLIDING -> this.tickGliding(target);
            case REHEIGHT -> this.tickReheight(target);
            case SMASHING -> this.tickSmashing(target);
            default -> false;
         };
      } else {
         this.abort();
         return false;
      }
   }

   private boolean canStart(class_1309 target, double dist) {
      if (this.cooldownLeft > 0 || target == null || !target.method_5805()) {
         return false;
      } else if (!this.bot.method_24828()) {
         return false;
      } else {
         boolean targetAirborne = !target.method_24828() && target.field_6017 > 1.0;
         if (targetAirborne || !(dist < 4.0) && !(dist > 48.0)) {
            this.maceSlot = this.findHotbar(class_1802.field_49814);
            if (this.maceSlot < 0) {
               return false;
            } else if (!this.hasUsableElytra()) {
               return false;
            } else {
               this.windChargeSlot = this.findAnywhere(class_1802.field_49098);
               if (this.windChargeSlot < 0) {
                  return false;
               } else if (this.bot.method_7357().method_7904(new class_1799(class_1802.field_49098))) {
                  return false;
               } else if (!targetAirborne && !this.cover.reachable(target, this.bot.field_6012)) {
                  return false;
               } else if (!DiveCover.openAbove(this.bot, 6.0)) {
                  return false;
               } else if (ElytraSkill.skipLaunch(this.bot)) {
                  this.cooldownLeft = ElytraSkill.hesitateTicks(this.bot);
                  return false;
               } else {
                  this.pearlLaunch = vexbot.EffectiveSettings.of(this.botName).usePearlCatch();
                  if (this.pearlLaunch) {
                     this.pearlSlot = this.findAnywhere(class_1802.field_8634);
                     if (this.pearlSlot < 0) {
                        this.pearlLaunch = false;
                     }
                  }

                  return true;
               }
            }
         } else {
            return false;
         }
      }
   }

   private void beginLaunch() {
      class_1661 inv = this.bot.method_31548();
      if (this.pearlLaunch && this.pearlSlot >= 9) {
         InventoryUtils.moveToHotbarSafe(inv, this.pearlSlot);
      }

      this.windChargeSlot = this.findAnywhere(class_1802.field_49098);
      if (this.windChargeSlot >= 9) {
         this.windChargeSlot = InventoryUtils.moveToHotbarSafe(inv, this.windChargeSlot);
      }

      if (this.pearlLaunch) {
         this.pearlSlot = this.findHotbar(class_1802.field_8634);
         if (this.pearlSlot < 0) {
            this.pearlLaunch = false;
         }
      }

      this.prevSlot = InventoryUtils.selected(this.bot.method_31548());
      this.chestStashSlot = -1;
      this.settled = false;
      this.settleTicks = 0;
      this.enterPhase(RocketlessElytraController.Phase.LAUNCHING);
   }

   private boolean tickLaunching() {
      BotCommands.stopMoving(this.server, this.botName);
      this.bot.method_5728(false);
      BotCommands.stopLookInterpolation(this.server, this.botName);
      this.bot.method_36457(this.pearlLaunch ? -90.0F : 80.0F);
      this.bot.method_5847(this.bot.method_36454());
      this.bot.method_5636(this.bot.method_36454());
      if (!this.settled) {
         this.bot.method_18800(0.0, this.bot.method_18798().field_1351, 0.0);
         double hSpeed = Math.hypot(this.bot.method_18798().field_1352, this.bot.method_18798().field_1350);
         if (this.bot.method_24828() && hSpeed < 0.03 || ++this.settleTicks >= 30) {
            this.settled = true;
            this.phaseTick = 0;
         }

         return true;
      } else {
         this.phaseTick++;
         int stillUntil = this.pearlLaunch ? 4 : 1;
         if (this.phaseTick <= stillUntil) {
            this.bot.method_18800(0.0, this.bot.method_18798().field_1351, 0.0);
         }

         if (this.pearlLaunch) {
            InventoryUtils.select(this.bot.method_31548(), this.maceSlot >= 0 ? this.maceSlot : this.prevSlot);
            if (this.phaseTick == 1) {
               InventoryUtils.select(this.bot.method_31548(), this.pearlSlot);
               this.firePearlUp();
            } else if (this.phaseTick == 4) {
               InventoryUtils.select(this.bot.method_31548(), this.windChargeSlot);
               this.fireWindCharge();
            } else if (this.phaseTick > 4 && (!this.bot.method_24828() || this.phaseTick >= 7)) {
               return this.equipAndGlide();
            }
         } else if (this.phaseTick == 1) {
            InventoryUtils.select(this.bot.method_31548(), this.windChargeSlot);
            this.fireWindCharge();
         } else if (this.phaseTick > 1 && (!this.bot.method_24828() || this.phaseTick >= 4)) {
            return this.equipAndGlide();
         }

         return true;
      }
   }

   private void firePearlUp() {
      class_1799 pearl = this.bot.method_6047();
      if (pearl.method_31574(class_1802.field_8634)) {
         try {
            this.bot.field_13974.method_14256(this.bot, this.bot.method_51469(), pearl, class_1268.field_5808);
         } catch (Exception var3) {
         }
      }
   }

   private boolean equipAndGlide() {
      if (!this.equipElytra()) {
         this.abort();
         return false;
      } else {
         ElytraFlight.beginGlide(this.bot);
         this.enterPhase(RocketlessElytraController.Phase.GLIDING);
         return true;
      }
   }

   private void fireWindCharge() {
      SwapEngine.fireWindCharge(this.bot, this.windChargeSlot, 80.0F);
   }

   private void maybeWindChargeBoost(class_1309 target, double dist) {
      if (new vexbot.EffectiveSettings(this.bot.method_5820()).techniques().elytraWcBoost) {
         if (!(dist <= 12.0) && this.phaseTick % 15 == 0) {
            int wc = this.windChargeSlot;
            if (wc >= 0 && wc <= 8) {
               float back = this.bot.method_36454() + 180.0F;
               float prevYaw = this.bot.method_36454();
               float prevPitch = this.bot.method_36455();
               this.bot.method_36456(back);
               if (!SwapEngine.fireWindCharge(this.bot, wc, 10.0F)) {
                  this.bot.method_36456(prevYaw);
                  this.bot.method_36457(prevPitch);
               }
            }
         }
      }
   }

   private boolean tickGliding(class_1309 target) {
      this.maybeWindChargeBoost(target, this.bot.method_5739(target));
      this.phaseTick++;
      if (this.phaseTick > 260) {
         this.abort();
         return false;
      } else if (this.bot.method_24828() && this.phaseTick > 5) {
         this.abort();
         return false;
      } else if (this.lostCover(target)) {
         this.abort();
         return false;
      } else {
         ElytraFlight.beginGlide(this.bot);
         if (this.pearlLaunch
            && this.reheightCd == 0
            && target.method_23318() - this.bot.method_23318() > 3.0
            && this.findAnywhere(class_1802.field_8634) >= 0
            && this.findAnywhere(class_1802.field_49098) >= 0
            && !this.bot.method_7357().method_7904(new class_1799(class_1802.field_49098))
            && !this.bot.method_7357().method_7904(new class_1799(class_1802.field_8634))
            && new vexbot.EffectiveSettings(this.bot.method_5820()).techniques().wcReset) {
            this.enterPhase(RocketlessElytraController.Phase.REHEIGHT);
            return true;
         } else {
            InventoryUtils.select(this.bot.method_31548(), this.maceSlot >= 0 ? this.maceSlot : this.prevSlot);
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

            boolean above = this.bot.method_23318() > target.method_23318() + 1.5;
            if (above && this.bot.method_5739(target) <= 8.0) {
               this.unequipElytra();
               this.enterPhase(RocketlessElytraController.Phase.SMASHING);
            }

            return true;
         }
      }
   }

   private boolean tickReheight(class_1309 target) {
      this.phaseTick++;
      BotCommands.stopLookInterpolation(this.server, this.botName);
      this.bot.method_36457(-90.0F);
      this.bot.method_5847(this.bot.method_36454());
      this.bot.method_5636(this.bot.method_36454());
      ElytraFlight.beginGlide(this.bot);
      if (this.phaseTick <= 4) {
         this.bot.method_18800(0.0, this.bot.method_18798().field_1351, 0.0);
      }

      if (this.phaseTick == 1) {
         int slot = this.findAnywhere(class_1802.field_8634);
         if (slot < 0) {
            this.backToGlide();
            return true;
         }

         if (slot >= 9) {
            slot = InventoryUtils.moveToHotbarSafe(this.bot.method_31548(), slot);
         }

         InventoryUtils.select(this.bot.method_31548(), slot);
         this.firePearlUp();
      } else if (this.phaseTick == 4) {
         int slotx = this.findAnywhere(class_1802.field_49098);
         if (slotx >= 0) {
            if (slotx >= 9) {
               slotx = InventoryUtils.moveToHotbarSafe(this.bot.method_31548(), slotx);
            }

            InventoryUtils.select(this.bot.method_31548(), slotx);
            this.windChargeSlot = slotx;
            this.fireWindCharge();
         }
      } else if (this.phaseTick >= 7) {
         this.backToGlide();
      }

      return true;
   }

   private void backToGlide() {
      this.reheightCd = 30;
      ElytraFlight.beginGlide(this.bot);
      InventoryUtils.select(this.bot.method_31548(), this.maceSlot >= 0 ? this.maceSlot : this.prevSlot);
      this.enterPhase(RocketlessElytraController.Phase.GLIDING);
   }

   private boolean tickSmashing(class_1309 target) {
      this.phaseTick++;
      if (this.phaseTick > 60) {
         this.finish();
         return false;
      } else {
         InventoryUtils.select(this.bot.method_31548(), this.maceSlot >= 0 ? this.maceSlot : this.prevSlot);
         this.faceTarget(target);
         double dx = target.method_23317() - this.bot.method_23317();
         double dz = target.method_23321() - this.bot.method_23321();
         double hd = Math.sqrt(dx * dx + dz * dz);
         if (hd > 0.3) {
            double step = Math.min(0.42, hd * 0.5);
            class_243 v = this.bot.method_18798();
            this.bot.method_18800(dx / hd * step, v.field_1351, dz / hd * step);
         }

         boolean canSmash = this.bot.field_6017 > 1.5 && !this.bot.method_6128() && MaceSmashGates.botMayUseSmashFallBonus(this.bot);
         if (canSmash && this.bot.method_5739(target) <= this.smashRange() && this.bot.method_6057(target)) {
            EquipmentSync.syncNow(this.bot);
            this.bot.method_7324(target);
            McCompat.swing(this.bot, class_1268.field_5808);
            if (this.onSmashLanded != null) {
               this.onSmashLanded.run();
            }

            this.finish();
            return false;
         } else if (this.bot.method_24828() && this.phaseTick > 3) {
            this.finish();
            return false;
         } else {
            return true;
         }
      }
   }

   private boolean hasUsableElytra() {
      class_1799 chest = this.bot.method_6118(class_1304.field_6174);
      if (isUsableElytra(chest)) {
         return true;
      } else {
         class_1661 inv = this.bot.method_31548();

         for (int i = 0; i < 36; i++) {
            if (isUsableElytra(inv.method_5438(i))) {
               return true;
            }
         }

         return false;
      }
   }

   private static boolean isUsableElytra(class_1799 s) {
      return s.method_31574(class_1802.field_8833) && s.method_7919() < s.method_7936() - 1;
   }

   private boolean equipElytra() {
      class_1799 chest = this.bot.method_6118(class_1304.field_6174);
      if (isUsableElytra(chest)) {
         return true;
      } else {
         class_1661 inv = this.bot.method_31548();

         for (int i = 0; i < 36; i++) {
            class_1799 s = inv.method_5438(i);
            if (isUsableElytra(s)) {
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

   private void unequipElytra() {
      class_1799 chest = this.bot.method_6118(class_1304.field_6174);
      if (chest.method_31574(class_1802.field_8833)) {
         class_1661 inv = this.bot.method_31548();
         if (this.chestStashSlot >= 0 && this.chestStashSlot < 36) {
            class_1799 stashedNow = inv.method_5438(this.chestStashSlot);
            boolean stashIntact = stashedNow.method_7960()
               || !stashedNow.method_31574(class_1802.field_8833) && ArmorEvaluator.getSlot(stashedNow) == class_1304.field_6174;
            if (!stashIntact) {
               for (int i = 0; i < 36; i++) {
                  if (inv.method_5438(i).method_7960()) {
                     inv.method_5447(i, chest.method_7972());
                     this.bot.method_5673(class_1304.field_6174, class_1799.field_8037);
                     return;
                  }
               }
            }

            class_1799 stashed = inv.method_5438(this.chestStashSlot).method_7972();
            inv.method_5447(this.chestStashSlot, chest.method_7972());
            this.bot.method_5673(class_1304.field_6174, stashed);
         } else {
            class_1799 overflow = chest.method_7972();
            this.bot.method_5673(class_1304.field_6174, class_1799.field_8037);

            for (int ix = 0; ix < 36; ix++) {
               if (inv.method_5438(ix).method_7960()) {
                  inv.method_5447(ix, overflow);
                  return;
               }
            }

            McCompat.drop(this.bot, overflow, false);
         }
      }
   }

   private void faceTarget(class_1309 target) {
      float[] look = BotMath.diveLookAngles(
         this.bot.method_36454(),
         target.method_23317() - this.bot.method_23317(),
         target.method_23318() + target.method_17682() * 0.5 - this.bot.method_23320(),
         target.method_23321() - this.bot.method_23321(),
         this.bot.method_6128()
      );
      float yaw = look[0];
      float pitch = look[1];
      this.bot.method_36456(yaw);
      this.bot.field_6241 = yaw;
      this.bot.method_36457(pitch);
   }

   private int findHotbar(class_1792 item) {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 9; i++) {
         if (inv.method_5438(i).method_31574(item)) {
            return i;
         }
      }

      return -1;
   }

   private int findAnywhere(class_1792 item) {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 36; i++) {
         if (inv.method_5438(i).method_31574(item)) {
            return i;
         }
      }

      return -1;
   }

   private void enterPhase(RocketlessElytraController.Phase p) {
      this.phase = p;
      this.phaseTick = 0;
   }

   private void finish() {
      this.cleanupFlight();
      this.cooldownLeft = 80;
      this.enterPhase(RocketlessElytraController.Phase.IDLE);
   }

   private boolean lostCover(class_1309 target) {
      return target.method_24828() && !this.cover.reachable(target, this.bot.field_6012);
   }

   private void abort() {
      this.cleanupFlight();
      this.cooldownLeft = 40;
      this.enterPhase(RocketlessElytraController.Phase.IDLE);
   }

   private void cleanupFlight() {
      if (this.bot.method_24828()) {
         this.unequipElytra();
      }

      if (this.prevSlot >= 0 && this.prevSlot < 9) {
         InventoryUtils.select(this.bot.method_31548(), this.prevSlot);
      }

      BotCommands.stopMoving(this.server, this.botName);
   }

   public void reset() {
      if (this.phase != RocketlessElytraController.Phase.IDLE) {
         this.abort();
      }
   }

   private static enum Phase {
      IDLE,
      LAUNCHING,
      GLIDING,
      REHEIGHT,
      SMASHING;
   }
}
