package vexbot.util;

import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_3489;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class InventoryUtils {
   private static final Logger LOGGER = LoggerFactory.getLogger("VexBot/InventoryUtils");

   private InventoryUtils() {
   }

   public static int selected(class_1661 inv) {
      return inv.method_67532();
   }

   public static void select(class_1661 inv, int slot) {
      if (slot >= 0 && slot <= 8) {
         inv.method_61496(slot);
      } else {
         StackTraceElement[] st = Thread.currentThread().getStackTrace();
         String caller = st.length > 2 ? st[2].toString() : "?";
         VexLog.detail(LOGGER, "ignored out-of-range hotbar select {} from {}", slot, caller);
      }
   }

   public static int moveToHotbarSafe(class_1661 inv, int sourceSlot) {
      if (sourceSlot < 9) {
         return sourceSlot;
      } else {
         int dest = -1;

         for (int i = 0; i < 9; i++) {
            if (inv.method_5438(i).method_7960()) {
               dest = i;
               break;
            }
         }

         if (dest < 0) {
            for (int ix = 8; ix >= 0; ix--) {
               if (!isProtected(inv.method_5438(ix))) {
                  dest = ix;
                  break;
               }
            }
         }

         if (dest < 0) {
            dest = 8;
         }

         class_1799 moving = inv.method_5438(sourceSlot).method_7972();
         class_1799 displaced = inv.method_5438(dest).method_7972();
         inv.method_5447(dest, moving);
         inv.method_5447(sourceSlot, displaced);
         return dest;
      }
   }

   public static boolean isProtected(class_1799 stack) {
      if (stack.method_7960()) {
         return false;
      } else if (stack.method_31574(class_1802.field_49814)) {
         return true;
      } else if (stack.method_31573(class_3489.field_42611)) {
         return true;
      } else if (stack.method_31573(class_3489.field_42612)) {
         return true;
      } else if (stack.method_31574(class_1802.field_8102)) {
         return true;
      } else if (stack.method_31574(class_1802.field_8399)) {
         return true;
      } else if (stack.method_31573(class_3489.field_63257)) {
         return true;
      } else if (stack.method_31574(class_1802.field_8547) && EnchantmentUtils.hasEnchantAtLeast(stack, "riptide", 3)) {
         return true;
      } else {
         return stack.method_31574(class_1802.field_8833) ? true : EnchantmentUtils.hasEnchantAtLeast(stack, "lunge", 3);
      }
   }
}
