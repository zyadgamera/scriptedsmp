package vexbot.bot.ai;

import net.minecraft.class_1309;
import net.minecraft.class_1661;
import net.minecraft.class_1764;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_3222;
import net.minecraft.class_3489;
import vexbot.bot.InventoryWatcher;
import vexbot.util.InventoryUtils;

public final class WeaponSelector {
   public static final double RANGE_SWITCH = 7.0;
   private final class_3222 bot;

   public WeaponSelector(class_3222 bot) {
      this.bot = bot;
   }

   public WeaponSelector.WeaponType selectWeapon(class_1309 target, double dist, boolean effectivelyBlocking) {
      class_1661 inv = this.bot.method_31548();
      if (dist > 7.0 && new vexbot.EffectiveSettings(this.bot.method_5820()).useBows()) {
         boolean arrows = this.hasArrows();
         if (arrows) {
            int bowSlot = this.bestInHotbar(WeaponSelector.WeaponType.BOW);
            if (bowSlot >= 0) {
               InventoryUtils.select(inv, bowSlot);
               return WeaponSelector.WeaponType.BOW;
            }
         }

         int xbowSlot = this.bestInHotbar(WeaponSelector.WeaponType.CROSSBOW);
         if (xbowSlot >= 0 && (arrows || class_1764.method_7781(inv.method_5438(xbowSlot)))) {
            InventoryUtils.select(inv, xbowSlot);
            return WeaponSelector.WeaponType.CROSSBOW;
         }
      }

      if (effectivelyBlocking) {
         int axeSlotB = this.bestInHotbar(WeaponSelector.WeaponType.AXE);
         int swordSlotB = this.bestInHotbar(WeaponSelector.WeaponType.SWORD);
         if (axeSlotB >= 0 && swordSlotB < 0) {
            InventoryUtils.select(inv, axeSlotB);
            return WeaponSelector.WeaponType.AXE;
         }
      }

      int swordSlot = this.bestInHotbar(WeaponSelector.WeaponType.SWORD);
      int axeSlot = this.bestInHotbar(WeaponSelector.WeaponType.AXE);
      if (swordSlot >= 0) {
         InventoryUtils.select(inv, swordSlot);
         return WeaponSelector.WeaponType.SWORD;
      } else if (axeSlot >= 0) {
         InventoryUtils.select(inv, axeSlot);
         return WeaponSelector.WeaponType.AXE;
      } else {
         int pulled = this.pullBestMeleeFromInventory();
         if (pulled >= 0) {
            InventoryUtils.select(inv, pulled);
            return getType(inv.method_5438(pulled));
         } else {
            int maceSlot = this.bestInHotbar(WeaponSelector.WeaponType.MACE);
            if (maceSlot >= 0) {
               InventoryUtils.select(inv, maceSlot);
               return WeaponSelector.WeaponType.MACE;
            } else {
               for (int slot = 0; slot < 9; slot++) {
                  if (inv.method_5438(slot).method_7960()) {
                     InventoryUtils.select(inv, slot);
                     return WeaponSelector.WeaponType.EMPTY;
                  }
               }

               return WeaponSelector.WeaponType.OTHER;
            }
         }
      }
   }

   public boolean selectCrossbowIfAvailable() {
      int slot = this.bestInHotbar(WeaponSelector.WeaponType.CROSSBOW);
      if (slot >= 0) {
         InventoryUtils.select(this.bot.method_31548(), slot);
         return true;
      } else {
         return false;
      }
   }

   public WeaponSelector.WeaponType currentType() {
      return getType(this.bot.method_6047());
   }

   public static WeaponSelector.WeaponType getType(class_1799 stack) {
      if (stack.method_7960()) {
         return WeaponSelector.WeaponType.EMPTY;
      } else if (stack.method_31574(class_1802.field_8102)) {
         return WeaponSelector.WeaponType.BOW;
      } else if (stack.method_31574(class_1802.field_8399)) {
         return WeaponSelector.WeaponType.CROSSBOW;
      } else if (stack.method_31574(class_1802.field_49814)) {
         return WeaponSelector.WeaponType.MACE;
      } else if (stack.method_31573(class_3489.field_42611)) {
         return WeaponSelector.WeaponType.SWORD;
      } else {
         return stack.method_31573(class_3489.field_42612) ? WeaponSelector.WeaponType.AXE : WeaponSelector.WeaponType.OTHER;
      }
   }

   private boolean hasArrows() {
      return InventoryWatcher.find(this.bot, class_3489.field_18317) >= 0 ? true : this.bot.method_31548().method_5438(40).method_31573(class_3489.field_18317);
   }

   private int pullBestMeleeFromInventory() {
      class_1661 inv = this.bot.method_31548();
      int best = -1;
      double bestScore = 0.0;

      for (int i = 9; i < 36; i++) {
         class_1799 stack = inv.method_5438(i);
         WeaponSelector.WeaponType type = getType(stack);
         if (type == WeaponSelector.WeaponType.SWORD || type == WeaponSelector.WeaponType.AXE) {
            double score = ItemEvaluator.scoreWeapon(stack);
            if (score > bestScore) {
               bestScore = score;
               best = i;
            }
         }
      }

      return best < 0 ? -1 : InventoryUtils.moveToHotbarSafe(inv, best);
   }

   private int bestInHotbar(WeaponSelector.WeaponType wanted) {
      class_1661 inv = this.bot.method_31548();
      int best = -1;
      double bestScore = -1.0;

      for (int i = 0; i < 9; i++) {
         class_1799 stack = inv.method_5438(i);
         if (getType(stack) == wanted) {
            double score;
            if (wanted == WeaponSelector.WeaponType.CROSSBOW) {
               score = class_1764.method_7781(stack) ? 2.0 : 1.0;
            } else if (wanted == WeaponSelector.WeaponType.BOW) {
               score = 1.0;
            } else if (wanted == WeaponSelector.WeaponType.MACE) {
               score = ItemEvaluator.scoreMace(stack);
            } else {
               score = ItemEvaluator.scoreWeapon(stack);
            }

            if (score > bestScore) {
               bestScore = score;
               best = i;
            }
         }
      }

      return best;
   }

   public static enum WeaponType {
      SWORD,
      AXE,
      BOW,
      CROSSBOW,
      MACE,
      OTHER,
      EMPTY;
   }
}
