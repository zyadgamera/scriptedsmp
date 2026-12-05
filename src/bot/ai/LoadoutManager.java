package vexbot.bot.ai;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.class_1661;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_3222;
import net.minecraft.class_3489;
import net.minecraft.class_6862;
import vexbot.util.EnchantmentUtils;
import vexbot.util.InventoryUtils;

public final class LoadoutManager {
   private final class_3222 bot;
   private final int[] firstBagSlot;
   private static final List<Predicate<class_1799>> ENSURED = List.of(
      s -> s.method_31574(class_1802.field_49814),
      s -> s.method_31574(class_1802.field_8102),
      s -> s.method_31574(class_1802.field_8399),
      s -> s.method_31574(class_1802.field_49098),
      s -> s.method_31573(class_3489.field_42611),
      s -> s.method_31573(class_3489.field_42612),
      s -> EnchantmentUtils.hasEnchantAtLeast(s, "lunge", 3),
      s -> s.method_31574(class_1802.field_8547) && EnchantmentUtils.hasEnchantAtLeast(s, "riptide", 3)
   );
   private static final int ALL_KINDS = (1 << ENSURED.size()) - 1;

   public LoadoutManager(class_3222 bot) {
      this.firstBagSlot = new int[ENSURED.size()];
      this.bot = bot;
   }

   public void tick() {
      class_1661 inv = this.bot.method_31548();
      int emptyMask = matches(class_1799.field_8037, ALL_KINDS);
      int inHotbar = 0;

      for (int i = 0; i < 9; i++) {
         class_1799 s = inv.method_5438(i);
         inHotbar |= s.method_7960() ? emptyMask : matches(s, ~inHotbar & ALL_KINDS);
      }

      int pending = ~inHotbar & ALL_KINDS;
      int inBag = 0;

      for (int i = 9; i < 36 && pending != 0; i++) {
         class_1799 s = inv.method_5438(i);
         int m = s.method_7960() ? emptyMask & pending : matches(s, pending);
         if (m != 0) {
            for (int k = 0; k < ENSURED.size(); k++) {
               if ((m & 1 << k) != 0) {
                  this.firstBagSlot[k] = i;
               }
            }

            inBag |= m;
            pending &= ~m;
         }
      }

      for (int kx = 0; kx < ENSURED.size(); kx++) {
         if ((inBag & 1 << kx) != 0) {
            this.pull(inv, this.firstBagSlot[kx]);
            this.ensureFrom(inv, kx + 1);
            return;
         }
      }
   }

   private void ensureFrom(class_1661 inv, int from) {
      if (from <= 0) {
         this.ensureExactItem(inv, class_1802.field_49814);
      }

      if (from <= 1) {
         this.ensureExactItem(inv, class_1802.field_8102);
      }

      if (from <= 2) {
         this.ensureExactItem(inv, class_1802.field_8399);
      }

      if (from <= 3) {
         this.ensureExactItem(inv, class_1802.field_49098);
      }

      if (from <= 4) {
         this.ensureTagged(inv, class_3489.field_42611);
      }

      if (from <= 5) {
         this.ensureTagged(inv, class_3489.field_42612);
      }

      if (from <= 6) {
         this.ensureLungeSpear(inv);
      }

      if (from <= 7) {
         this.ensureRiptideTrident(inv);
      }
   }

   private static int matches(class_1799 s, int mask) {
      int m = 0;

      for (int k = 0; k < ENSURED.size(); k++) {
         if ((mask & 1 << k) != 0 && ENSURED.get(k).test(s)) {
            m |= 1 << k;
         }
      }

      return m;
   }

   private void pull(class_1661 inv, int from) {
      boolean room = false;

      for (int i = 0; i < 9 && !room; i++) {
         class_1799 s = inv.method_5438(i);
         room = s.method_7960() || !InventoryUtils.isProtected(s);
      }

      if (room || !isSoleEnsured(inv, 8)) {
         InventoryUtils.moveToHotbarSafe(inv, from);
      }
   }

   private static boolean isSoleEnsured(class_1661 inv, int slot) {
      class_1799 held = inv.method_5438(slot);
      if (held.method_7960()) {
         return false;
      } else {
         for (Predicate<class_1799> kind : ENSURED) {
            if (kind.test(held)) {
               boolean elsewhere = false;

               for (int i = 0; i < 9 && !elsewhere; i++) {
                  if (i != slot && kind.test(inv.method_5438(i))) {
                     elsewhere = true;
                  }
               }

               if (!elsewhere) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   private void ensureExactItem(class_1661 inv, class_1792 item) {
      for (int i = 0; i < 9; i++) {
         if (inv.method_5438(i).method_31574(item)) {
            return;
         }
      }

      for (int ix = 9; ix < 36; ix++) {
         if (inv.method_5438(ix).method_31574(item)) {
            this.pull(inv, ix);
            return;
         }
      }
   }

   private void ensureTagged(class_1661 inv, class_6862<class_1792> tag) {
      for (int i = 0; i < 9; i++) {
         if (inv.method_5438(i).method_31573(tag)) {
            return;
         }
      }

      for (int ix = 9; ix < 36; ix++) {
         if (inv.method_5438(ix).method_31573(tag)) {
            this.pull(inv, ix);
            return;
         }
      }
   }

   private void ensureLungeSpear(class_1661 inv) {
      for (int i = 0; i < 9; i++) {
         if (EnchantmentUtils.hasEnchantAtLeast(inv.method_5438(i), "lunge", 3)) {
            return;
         }
      }

      for (int ix = 9; ix < 36; ix++) {
         if (EnchantmentUtils.hasEnchantAtLeast(inv.method_5438(ix), "lunge", 3)) {
            this.pull(inv, ix);
            return;
         }
      }
   }

   private void ensureRiptideTrident(class_1661 inv) {
      for (int i = 0; i < 9; i++) {
         class_1799 s = inv.method_5438(i);
         if (s.method_31574(class_1802.field_8547) && EnchantmentUtils.hasEnchantAtLeast(s, "riptide", 3)) {
            return;
         }
      }

      for (int ix = 9; ix < 36; ix++) {
         class_1799 s = inv.method_5438(ix);
         if (s.method_31574(class_1802.field_8547) && EnchantmentUtils.hasEnchantAtLeast(s, "riptide", 3)) {
            this.pull(inv, ix);
            return;
         }
      }
   }
}
