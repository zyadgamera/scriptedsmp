package vexbot.bot.ai;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import net.minecraft.class_1268;
import net.minecraft.class_1291;
import net.minecraft.class_1293;
import net.minecraft.class_1294;
import net.minecraft.class_1309;
import net.minecraft.class_1661;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1844;
import net.minecraft.class_2338;
import net.minecraft.class_3222;
import net.minecraft.class_6880;
import net.minecraft.class_9334;
import net.minecraft.server.MinecraftServer;
import vexbot.compat.McCompat;
import vexbot.util.InventoryUtils;

public final class PotionController {
   private static final List<class_6880<class_1291>> BUFF_EFFECTS = List.of(
      class_1294.field_5910, class_1294.field_5904, class_1294.field_5918, class_1294.field_5924, class_1294.field_5905
   );
   private static final float INSTANT_HEAL_HP = 6.0F;
   private static final float TURTLE_MASTER_HP = 4.0F;
   private static final int QUEUE_GAP_TICKS = 5;
   private static final int REBUFF_RESCAN_TICKS = 60;
   private static final int DRINK_TICKS = 32;
   private static final int HONEY_DRINK_TICKS = 40;
   private static final int SPLASH_WINDUP_TICKS = 3;
   private static final float THROW_PITCH_SELF = 90.0F;
   private static final double MAX_SPLASH_FALL = 1.5;
   private final class_3222 bot;
   private final MinecraftServer server;
   private final Deque<class_6880<class_1291>> potionQueue = new ArrayDeque<>();
   private int queueGapTicks = 0;
   private boolean isDrinking = false;
   private int drinkTicksLeft = 0;
   private int splashWindup = 0;
   private int splashSlot = -1;
   private class_6880<class_1291> splashEffect = null;
   private boolean splashChaining = false;
   private boolean hadTarget = false;
   private int rescanTicks = 0;
   private boolean prevStrength = false;
   private boolean prevSpeed = false;
   private boolean prevFireRes = false;
   private boolean prevRegen = false;
   private boolean prevInvis = false;

   public PotionController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
   }

   public boolean tick(class_1309 target, double dist, boolean allowDrinking) {
      if (!vexbot.EffectiveSettings.of(this.bot.method_5820()).usePotions()) {
         this.hadTarget = false;
         if (this.isSplashing()) {
            this.endSplashSession();
         }

         return false;
      } else {
         if (this.splashWindup > 0 && this.splashChaining) {
            float hpNow = this.bot.method_6032();
            if (hpNow < 4.0F && !this.hasEffect(class_1294.field_5907) && this.canUsePotionNow(class_1294.field_5907, allowDrinking)
               || hpNow <= 6.0F && this.canUsePotionNow(class_1294.field_5915, allowDrinking)) {
               class_6880<class_1291> pending = this.splashEffect;
               this.endSplashSession();
               if (pending != null && !this.potionQueue.contains(pending)) {
                  this.potionQueue.addFirst(pending);
               }
            }
         }

         if (this.splashWindup > 0) {
            class_1661 inv = this.bot.method_31548();
            this.splashSlot = this.reacquireSplashSlot(inv);
            if (this.splashSlot < 0) {
               this.endSplashSession();
               return false;
            } else {
               InventoryUtils.select(inv, this.splashSlot);
               this.bot.method_5660(true);
               this.bot.method_36457(90.0F);
               this.splashWindup--;
               if (this.splashWindup == 0) {
                  this.bot.field_13974.method_14256(this.bot, this.bot.method_51469(), inv.method_5438(this.splashSlot), class_1268.field_5808);
                  McCompat.swing(this.bot, class_1268.field_5808);
                  this.splashSlot = -1;
                  this.splashEffect = null;
                  if (!this.splashChaining || !this.beginNextSplashFromQueue()) {
                     this.endSplashSession();
                     this.queueGapTicks = 5;
                  }
               }

               return true;
            }
         } else {
            if (this.isDrinking) {
               this.drinkTicksLeft--;
               if (this.drinkTicksLeft > 0 && this.bot.method_6115()) {
                  return true;
               }

               this.isDrinking = false;
               this.queueGapTicks = 5;
            }

            if (allowDrinking && this.bot.method_6059(class_1294.field_5899)) {
               int honeySlot = this.findItem(class_1802.field_20417, this.bot.method_31548());
               if (honeySlot >= 0) {
                  this.drinkItem(honeySlot, this.bot.method_31548(), 40);
                  return true;
               }
            }

            float hp = this.bot.method_6032();
            if (hp < 4.0F && !this.hasEffect(class_1294.field_5907) && this.tryUsePotionNow(class_1294.field_5907, allowDrinking)) {
               this.queueGapTicks = 5;
               return this.isDrinking || this.splashWindup > 0;
            } else if (hp <= 6.0F && this.tryUsePotionNow(class_1294.field_5915, allowDrinking)) {
               this.queueGapTicks = 5;
               return this.isDrinking || this.splashWindup > 0;
            } else {
               boolean hasTarget = target != null;
               if (!hasTarget) {
                  this.checkEffectExpiry();
                  this.potionQueue.clear();
                  this.hadTarget = false;
                  return false;
               } else {
                  if (hasTarget && !this.hadTarget) {
                     this.enqueueAvailableBuffs();
                     this.rescanTicks = 60;
                  }

                  this.hadTarget = hasTarget;
                  if (hasTarget && --this.rescanTicks <= 0) {
                     this.enqueueAvailableBuffs();
                     this.rescanTicks = 60;
                  }

                  this.checkEffectExpiry();
                  if (this.queueGapTicks > 0) {
                     this.queueGapTicks--;
                     return false;
                  } else {
                     this.potionQueue.removeIf(e -> !this.needsBuff((class_6880<class_1291>)e));
                     if (this.potionQueue.isEmpty()) {
                        return false;
                     } else if (this.canSplashAtFeet() && this.beginNextSplashFromQueue()) {
                        this.bot.method_5660(true);
                        this.bot.method_36457(90.0F);
                        this.splashWindup = 3;
                        this.splashChaining = true;
                        return true;
                     } else {
                        if (allowDrinking) {
                           Iterator<class_6880<class_1291>> it = this.potionQueue.iterator();

                           while (it.hasNext()) {
                              class_6880<class_1291> effect = it.next();
                              int slot = this.findPotion(class_1802.field_8574, effect, this.bot.method_31548());
                              if (slot >= 0) {
                                 it.remove();
                                 this.drinkPotion(slot, this.bot.method_31548());
                                 return true;
                              }

                              if (this.findPotion(class_1802.field_8436, effect, this.bot.method_31548()) < 0) {
                                 it.remove();
                              }
                           }
                        }

                        return false;
                     }
                  }
               }
            }
         }
      }
   }

   private void enqueueAvailableBuffs() {
      for (class_6880<class_1291> effect : BUFF_EFFECTS) {
         if (this.needsBuff(effect) && !this.potionQueue.contains(effect) && this.hasPotionInInventory(effect)) {
            this.potionQueue.add(effect);
         }
      }
   }

   private void checkEffectExpiry() {
      boolean curStrength = this.hasEffect(class_1294.field_5910);
      boolean curSpeed = this.hasEffect(class_1294.field_5904);
      boolean curFireRes = this.hasEffect(class_1294.field_5918);
      boolean curRegen = this.hasEffect(class_1294.field_5924);
      boolean curInvis = this.hasEffect(class_1294.field_5905);
      this.maybeRequeue(class_1294.field_5910, this.prevStrength, curStrength);
      this.maybeRequeue(class_1294.field_5904, this.prevSpeed, curSpeed);
      this.maybeRequeue(class_1294.field_5918, this.prevFireRes, curFireRes);
      this.maybeRequeue(class_1294.field_5924, this.prevRegen, curRegen);
      this.maybeRequeue(class_1294.field_5905, this.prevInvis, curInvis);
      this.prevStrength = curStrength;
      this.prevSpeed = curSpeed;
      this.prevFireRes = curFireRes;
      this.prevRegen = curRegen;
      this.prevInvis = curInvis;
   }

   private void maybeRequeue(class_6880<class_1291> effect, boolean hadIt, boolean hasIt) {
      if (hadIt && !hasIt && !this.potionQueue.contains(effect) && this.hasPotionInInventory(effect)) {
         this.potionQueue.add(effect);
      }
   }

   private boolean tryUsePotionNow(class_6880<class_1291> wantedEffect, boolean allowDrinking) {
      class_1661 inv = this.bot.method_31548();
      int slot = this.canSplashAtFeet() ? this.findPotion(class_1802.field_8436, wantedEffect, inv) : -1;
      if (slot >= 0) {
         this.throwSplashPotion(slot, inv, wantedEffect);
         return true;
      } else {
         if (allowDrinking) {
            slot = this.findPotion(class_1802.field_8574, wantedEffect, inv);
            if (slot >= 0) {
               this.drinkPotion(slot, inv);
               return true;
            }
         }

         return false;
      }
   }

   private boolean canUsePotionNow(class_6880<class_1291> effect, boolean allowDrinking) {
      class_1661 inv = this.bot.method_31548();
      return this.canSplashAtFeet() && this.findPotion(class_1802.field_8436, effect, inv) >= 0
         || allowDrinking && this.findPotion(class_1802.field_8574, effect, inv) >= 0;
   }

   private boolean hasPotionInInventory(class_6880<class_1291> effect) {
      class_1661 inv = this.bot.method_31548();
      return this.findPotion(class_1802.field_8436, effect, inv) >= 0 || this.findPotion(class_1802.field_8574, effect, inv) >= 0;
   }

   private int findPotion(class_1792 potionItem, class_6880<class_1291> wantedEffect, class_1661 inv) {
      int best = -1;
      int bestAmp = -1;

      for (int pass = 0; pass < 2; pass++) {
         int from = pass == 0 ? 0 : 9;
         int to = pass == 0 ? 9 : 36;

         for (int i = from; i < to; i++) {
            class_1799 stack = inv.method_5438(i);
            if (stack.method_31574(potionItem) && grants(stack, wantedEffect)) {
               int amp = amplifierOf(stack, wantedEffect);
               if (amp > bestAmp) {
                  best = i;
                  bestAmp = amp;
               }
            }
         }
      }

      return best;
   }

   private boolean canSplashAtFeet() {
      if (this.bot.method_24828()) {
         return true;
      } else if (this.bot.method_6128()) {
         return false;
      } else {
         class_2338 p = this.bot.method_24515();

         for (int d = 1; d <= (int)Math.ceil(1.5); d++) {
            if (!this.bot.method_51469().method_8320(p.method_10087(d)).method_26215()) {
               return true;
            }
         }

         return false;
      }
   }

   private static boolean grants(class_1799 stack, class_6880<class_1291> effect) {
      if (effect == null) {
         return false;
      } else {
         class_1844 contents = (class_1844)stack.method_58694(class_9334.field_49651);
         if (contents == null) {
            return false;
         } else {
            for (class_1293 inst : contents.method_57397()) {
               if (inst.method_5579().equals(effect)) {
                  return true;
               }
            }

            return false;
         }
      }
   }

   private int reacquireSplashSlot(class_1661 inv) {
      if (this.splashSlot >= 0
         && this.splashSlot < 9
         && inv.method_5438(this.splashSlot).method_31574(class_1802.field_8436)
         && grants(inv.method_5438(this.splashSlot), this.splashEffect)) {
         return this.splashSlot;
      } else if (this.splashEffect == null) {
         return -1;
      } else {
         int slot = this.findPotion(class_1802.field_8436, this.splashEffect, inv);
         return slot < 0 ? -1 : this.ensureHotbar(slot, inv);
      }
   }

   private void endSplashSession() {
      this.bot.method_5660(false);
      this.splashWindup = 0;
      this.splashSlot = -1;
      this.splashEffect = null;
      this.splashChaining = false;
   }

   public boolean isSplashing() {
      return this.splashWindup > 0 || this.splashChaining;
   }

   private void throwSplashPotion(int slot, class_1661 inv, class_6880<class_1291> effect) {
      slot = this.ensureHotbar(slot, inv);
      InventoryUtils.select(inv, slot);
      this.bot.method_5660(true);
      this.bot.method_36457(90.0F);
      this.splashSlot = slot;
      this.splashEffect = effect;
      this.splashWindup = 3;
      this.splashChaining = false;
      this.isDrinking = false;
   }

   private boolean beginNextSplashFromQueue() {
      class_1661 inv = this.bot.method_31548();
      Iterator<class_6880<class_1291>> it = this.potionQueue.iterator();

      while (it.hasNext()) {
         class_6880<class_1291> effect = it.next();
         if (!this.needsBuff(effect)) {
            it.remove();
         } else {
            int slot = this.findPotion(class_1802.field_8436, effect, inv);
            if (slot >= 0) {
               it.remove();
               slot = this.ensureHotbar(slot, inv);
               InventoryUtils.select(inv, slot);
               this.splashSlot = slot;
               this.splashEffect = effect;
               this.splashWindup = this.potChainTicks();
               return true;
            }
         }
      }

      return false;
   }

   private int potChainTicks() {
      return vexbot.EffectiveSettings.of(this.bot.method_5820()).difficultyParams().potIntervalTicks();
   }

   private void drinkPotion(int slot, class_1661 inv) {
      this.drinkItem(slot, inv, 32);
   }

   private void drinkItem(int slot, class_1661 inv, int ticks) {
      slot = this.ensureHotbar(slot, inv);
      InventoryUtils.select(inv, slot);
      this.bot.method_6019(class_1268.field_5808);
      this.isDrinking = true;
      this.drinkTicksLeft = ticks;
   }

   private int findItem(class_1792 item, class_1661 inv) {
      for (int i = 0; i < 36; i++) {
         if (inv.method_5438(i).method_31574(item)) {
            return i;
         }
      }

      return -1;
   }

   private int ensureHotbar(int slot, class_1661 inv) {
      return InventoryUtils.moveToHotbarSafe(inv, slot);
   }

   private boolean hasEffect(class_6880<class_1291> effect) {
      return this.bot.method_6059(effect);
   }

   private boolean needsBuff(class_6880<class_1291> effect) {
      class_1293 cur = this.bot.method_6112(effect);
      return cur == null ? true : this.bestCarriedAmplifier(effect) > cur.method_5578();
   }

   private int bestCarriedAmplifier(class_6880<class_1291> effect) {
      class_1661 inv = this.bot.method_31548();
      int best = -1;

      for (int i = 0; i < 36; i++) {
         class_1799 st = inv.method_5438(i);
         if (st.method_31574(class_1802.field_8436) || st.method_31574(class_1802.field_8574)) {
            best = Math.max(best, amplifierOf(st, effect));
         }
      }

      return best;
   }

   private static int amplifierOf(class_1799 stack, class_6880<class_1291> effect) {
      class_1844 contents = (class_1844)stack.method_58694(class_9334.field_49651);
      if (contents == null) {
         return -1;
      } else {
         int best = -1;

         for (class_1293 inst : contents.method_57397()) {
            if (inst.method_5579().equals(effect)) {
               best = Math.max(best, inst.method_5578());
            }
         }

         return best;
      }
   }
}
