package vexbot.bot.ai;

import net.minecraft.class_12125;
import net.minecraft.class_1268;
import net.minecraft.class_1304;
import net.minecraft.class_1309;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_3222;
import net.minecraft.class_3489;
import net.minecraft.class_9334;
import vexbot.compat.McCompat;
import vexbot.settings.TechniqueConfig;
import vexbot.util.EnchantmentUtils;
import vexbot.util.EquipmentSync;
import vexbot.util.InventoryUtils;
import vexbot.util.SwapEngine;

public final class SwapTechniques {
   private static final int CD_SWAP = 60;
   private static final int CD_LAUNCH = 80;
   private static final int CD_DETAP = 100;
   private static final int CD_BREACH = 60;
   private final class_3222 bot;
   private int cdMaceSwap;
   private int cdSpearMaceSwap;
   private int cdSwordWb;
   private int cdBreach;
   private int cdReach;
   private int cdDetapSpear;
   private int cdDetapBreach;
   private int detapStep = 0;
   private long detapDue = -1L;
   private class_1309 detapTarget;
   private int detapPrevSlot = -1;
   private boolean launchedThisTick = false;

   public SwapTechniques(class_3222 bot) {
      this.bot = bot;
   }

   public boolean consumeLaunchFlag() {
      boolean f = this.launchedThisTick;
      this.launchedThisTick = false;
      return f;
   }

   public void tickCooldowns() {
      if (this.cdMaceSwap > 0) {
         this.cdMaceSwap--;
      }

      if (this.cdSpearMaceSwap > 0) {
         this.cdSpearMaceSwap--;
      }

      if (this.cdSwordWb > 0) {
         this.cdSwordWb--;
      }

      if (this.cdBreach > 0) {
         this.cdBreach--;
      }

      if (this.cdReach > 0) {
         this.cdReach--;
      }

      if (this.cdDetapSpear > 0) {
         this.cdDetapSpear--;
      }

      if (this.cdDetapBreach > 0) {
         this.cdDetapBreach--;
      }
   }

   public boolean isExecuting() {
      return this.detapStep > 0;
   }

   public void reset() {
      if (this.detapStep > 0 && this.bot.method_6115()) {
         this.bot.method_6021();
      }

      if (this.detapStep > 0 && this.detapPrevSlot >= 0) {
         InventoryUtils.select(this.bot.method_31548(), this.detapPrevSlot);
         EquipmentSync.syncNow(this.bot);
      }

      this.detapStep = 0;
      this.detapDue = -1L;
      this.detapTarget = null;
      this.detapPrevSlot = -1;
   }

   public boolean maybeSwapAttack(class_1309 target, double dist, vexbot.EffectiveSettings effs) {
      this.launchedThisTick = false;
      this.tickCooldowns();
      if (this.detapStep > 0) {
         return this.driveDetap();
      } else if (target != null && target.method_5805()) {
         TechniqueConfig cfg = effs.techniques();
         long now = this.bot.method_51469().method_75260();
         boolean falling = this.bot.field_6017 > 1.5 && !this.bot.method_6128();
         float charge = this.bot.method_7261(0.0F);
         if (cfg.detapSpearMace
            && this.cdDetapSpear <= 0
            && target.method_6032() <= 8.0F
            && dist >= 2.2
            && dist <= 4.0
            && this.findSpear() >= 0
            && this.findMace(false) >= 0) {
            this.detapStep = 1;
            this.detapDue = now;
            this.detapTarget = target;
            this.detapPrevSlot = InventoryUtils.selected(this.bot.method_31548());
            this.cdDetapSpear = 100;
            return this.driveDetap();
         } else if (cfg.detapBreach
            && this.cdDetapBreach <= 0
            && target.method_6032() <= 8.0F
            && dist <= 3.0
            && McCompat.invulnerableTime(target) <= 10
            && this.findMace(true) >= 0) {
            SwapEngine.syncedAttack(this.bot, this.findMace(true), target);
            this.restore();
            this.cdDetapBreach = 60;
            return true;
         } else if (charge <= 0.9F) {
            return false;
         } else {
            int swordSlot = this.findSword();
            if (cfg.breachSwap && this.cdBreach <= 0 && swordSlot >= 0 && dist <= 3.0 && target.method_6096() >= 10) {
               int m = this.findMace(true);
               if (m >= 0 && this.heldIsSynced(swordSlot)) {
                  SwapEngine.staleSwapAttack(this.bot, m, target);
                  this.restoreTo(swordSlot);
                  this.cdBreach = 60;
                  return true;
               }
            }

            if (cfg.swordWbSwap && this.cdSwordWb <= 0 && swordSlot >= 0 && falling && dist <= 3.0) {
               int m = this.findWindBurstMace();
               if (m >= 0 && this.heldIsSynced(swordSlot)) {
                  SwapEngine.staleSwapAttack(this.bot, m, target);
                  this.restoreTo(swordSlot);
                  this.cdSwordWb = 80;
                  this.launchedThisTick = true;
                  return true;
               }
            }

            if (cfg.spearMaceSwap && this.cdSpearMaceSwap <= 0 && falling && dist <= 4.0) {
               int sp = this.findSpear();
               int m = this.findMace(false);
               if (sp >= 0 && m >= 0 && this.heldIsSynced(sp)) {
                  SwapEngine.staleSwapAttack(this.bot, m, target);
                  this.restoreTo(sp);
                  this.cdSpearMaceSwap = 60;
                  return true;
               }
            }

            if (cfg.maceSwap && this.cdMaceSwap <= 0 && dist <= 3.0) {
               int m = this.findMace(false);
               if (m >= 0 && (falling || target.method_6096() < 10)) {
                  int wc = this.findWindCharge();
                  int pre = wc >= 0 && this.heldIsSynced(wc) ? wc : (swordSlot >= 0 && this.heldIsSynced(swordSlot) ? swordSlot : -1);
                  if (pre >= 0) {
                     SwapEngine.staleSwapAttack(this.bot, m, target);
                     this.restoreTo(pre);
                     this.cdMaceSwap = 60;
                     return true;
                  }
               }
            }

            if (cfg.spearReachSwap && this.cdReach <= 0 && swordSlot >= 0 && dist > 3.0 && dist <= 4.3 && McCompat.invulnerableTime(target) <= 10) {
               int sp = this.findSpear();
               if (sp >= 0 && this.heldIsSynced(sp)) {
                  SwapEngine.syncedAttack(this.bot, swordSlot, target);
                  this.restoreTo(sp);
                  this.cdReach = 60;
                  return true;
               }
            }

            return false;
         }
      } else {
         return false;
      }
   }

   private boolean driveDetap() {
      long now = this.bot.method_51469().method_75260();
      if (this.detapTarget == null || !this.detapTarget.method_5805()) {
         this.reset();
         return false;
      } else if (now > this.detapDue + 5L) {
         this.reset();
         return false;
      } else if (now < this.detapDue) {
         return true;
      } else {
         int spear = this.findSpear();
         int mace = this.findMace(false);
         boolean inReach = this.bot.method_5739(this.detapTarget) <= 3.0 && this.bot.method_6057(this.detapTarget);
         switch (this.detapStep) {
            case 1:
               if (spear < 0) {
                  this.reset();
                  return false;
               }

               InventoryUtils.select(this.bot.method_31548(), spear);
               EquipmentSync.syncNow(this.bot);
               SwapEngine.useDown(this.bot, class_1268.field_5808);
               this.detapStep = 2;
               this.detapDue = now + 1L;
               return true;
            case 2:
               class_1799 held = this.bot.method_6047();
               class_12125 pw = (class_12125)held.method_58694(class_9334.field_63631);
               if (pw != null && this.bot.method_6115()) {
                  pw.method_75242(this.bot, class_1304.field_6173);
               }

               this.detapStep = 3;
               this.detapDue = now + 1L;
               return true;
            case 3:
               SwapEngine.useUp(this.bot);
               this.detapStep = this.bot.field_6017 > 1.5 && !this.bot.method_6128() ? 4 : 5;
               this.detapDue = now + (this.detapStep == 4 ? 1 : 10);
               return true;
            case 4:
               if (mace >= 0 && inReach) {
                  SwapEngine.syncedAttack(this.bot, mace, this.detapTarget);
               }

               this.restore();
               this.reset();
               return true;
            default:
               int sword = this.findSword();
               if (sword >= 0 && inReach) {
                  SwapEngine.syncedAttack(this.bot, sword, this.detapTarget);
               }

               this.restore();
               this.reset();
               return true;
         }
      }
   }

   private void restore() {
      this.restoreTo(this.detapPrevSlot >= 0 ? this.detapPrevSlot : this.findSword());
   }

   private void restoreTo(int slot) {
      if (slot >= 0 && slot <= 8) {
         InventoryUtils.select(this.bot.method_31548(), slot);
         EquipmentSync.syncNow(this.bot);
      }
   }

   private boolean heldIsSynced(int slot) {
      return InventoryUtils.selected(this.bot.method_31548()) == slot;
   }

   private int findSword() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 9; i++) {
         if (inv.method_5438(i).method_31573(class_3489.field_42611)) {
            return i;
         }
      }

      return -1;
   }

   private int findSpear() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 9; i++) {
         class_1799 s = inv.method_5438(i);
         if (!s.method_7960() && s.method_58694(class_9334.field_63631) != null) {
            return i;
         }
      }

      return -1;
   }

   private int findMace(boolean preferBreach) {
      class_1661 inv = this.bot.method_31548();
      int best = -1;
      int bestLvl = -1;

      for (int i = 0; i < 9; i++) {
         class_1799 s = inv.method_5438(i);
         if (s.method_31574(class_1802.field_49814)) {
            int lvl = EnchantmentUtils.getEnchantLevel(s, "breach");
            if (preferBreach) {
               if (lvl > bestLvl) {
                  bestLvl = lvl;
                  best = i;
               }
            } else if (best < 0) {
               best = i;
            }
         }
      }

      return preferBreach && bestLvl < 1 ? -1 : best;
   }

   private int findWindCharge() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 9; i++) {
         if (inv.method_5438(i).method_31574(class_1802.field_49098)) {
            return i;
         }
      }

      return -1;
   }

   private int findWindBurstMace() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 9; i++) {
         class_1799 s = inv.method_5438(i);
         if (s.method_31574(class_1802.field_49814) && EnchantmentUtils.getEnchantLevel(s, "wind_burst") >= 1) {
            return i;
         }
      }

      return -1;
   }
}
