package vexbot.util;

import net.minecraft.class_1799;
import net.minecraft.class_1887;
import net.minecraft.class_5321;
import net.minecraft.class_6880;
import net.minecraft.class_9304;
import net.minecraft.class_9334;
import net.minecraft.class_6880.class_6883;

public final class EnchantmentUtils {
   private EnchantmentUtils() {
   }

   public static int getEnchantLevel(class_1799 stack, String enchantPath) {
      if (!stack.method_7960() && enchantPath != null && !enchantPath.isBlank()) {
         class_9304 enc = (class_9304)stack.method_58694(class_9334.field_49633);
         if (enc != null && !enc.method_57543()) {
            for (class_6880<class_1887> h : enc.method_57534()) {
               class_5321<class_1887> key = h instanceof class_6883<class_1887> r && r.method_40227()
                  ? r.method_40237()
                  : (class_5321)h.method_40230().orElse(null);
               if (key != null && key.method_29177().method_12832().equals(enchantPath)) {
                  return enc.method_57536(h);
               }
            }

            return 0;
         } else {
            return 0;
         }
      } else {
         return 0;
      }
   }

   public static boolean hasEnchantAtLeast(class_1799 stack, String enchantPath, int minLevel) {
      return getEnchantLevel(stack, enchantPath) >= minLevel;
   }
}
