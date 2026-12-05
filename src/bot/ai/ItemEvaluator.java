package vexbot.bot.ai;

import net.minecraft.class_1304;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1887;
import net.minecraft.class_2960;
import net.minecraft.class_3489;
import net.minecraft.class_5134;
import net.minecraft.class_5321;
import net.minecraft.class_6880;
import net.minecraft.class_9285;
import net.minecraft.class_9304;
import net.minecraft.class_9334;

public final class ItemEvaluator {
   private ItemEvaluator() {
   }

   public static boolean isWeapon(class_1799 stack) {
      if (stack.method_7960()) {
         return false;
      } else if (stack.method_31574(class_1802.field_49814)) {
         return false;
      } else if (!stack.method_31573(class_3489.field_42614) && !stack.method_31573(class_3489.field_42615) && !stack.method_31573(class_3489.field_42613)) {
         class_9285 mods = (class_9285)stack.method_58694(class_9334.field_49636);
         return mods == null ? false : mods.method_57481(class_5134.field_23721, 0.0, class_1304.field_6173) > 0.0;
      } else {
         return false;
      }
   }

   public static double scoreWeapon(class_1799 stack) {
      if (!isWeapon(stack)) {
         return 0.0;
      } else {
         class_9285 mods = (class_9285)stack.method_58694(class_9334.field_49636);
         double damage = mods.method_57481(class_5134.field_23721, 0.0, class_1304.field_6173);
         double score = damage;
         class_9304 enchantments = (class_9304)stack.method_58694(class_9334.field_49633);
         if (enchantments != null && !enchantments.method_57543()) {
            for (class_6880<class_1887> holder : enchantments.method_57534()) {
               score += weaponEnchantValue(holder, enchantments.method_57536(holder));
            }
         }

         return score;
      }
   }

   public static boolean isMace(class_1799 stack) {
      return !stack.method_7960() && stack.method_31574(class_1802.field_49814);
   }

   public static double scoreMace(class_1799 stack) {
      if (!isMace(stack)) {
         return 0.0;
      } else {
         double score = 6.0;
         class_9304 enchantments = (class_9304)stack.method_58694(class_9334.field_49633);
         if (enchantments != null && !enchantments.method_57543()) {
            for (class_6880<class_1887> holder : enchantments.method_57534()) {
               score += maceEnchantValue(holder, enchantments.method_57536(holder));
            }
         }

         return score;
      }
   }

   public static int enchantLevel(class_1799 stack, String path) {
      class_9304 enchantments = (class_9304)stack.method_58694(class_9334.field_49633);
      if (enchantments != null && !enchantments.method_57543()) {
         for (class_6880<class_1887> holder : enchantments.method_57534()) {
            String id = holder.method_40230().<class_2960>map(class_5321::method_29177).map(loc -> loc.method_12832()).orElse("");
            if (id.equals(path)) {
               return enchantments.method_57536(holder);
            }
         }

         return 0;
      } else {
         return 0;
      }
   }

   private static double maceEnchantValue(class_6880<class_1887> holder, int level) {
      String id = holder.method_40230().<class_2960>map(class_5321::method_29177).map(loc -> loc.method_12832()).orElse("");

      return switch (id) {
         case "density" -> 10.0 * level;
         case "breach" -> 4.0 * level;
         case "wind_burst" -> 6.0 * level;
         case "smite" -> 1.0 * level;
         case "fire_aspect" -> 1.5 * level;
         case "mending" -> 5.0;
         case "unbreaking" -> 0.5 * level;
         default -> 0.3 * level;
      };
   }

   public static boolean isShield(class_1799 stack) {
      return !stack.method_7960() && stack.method_31574(class_1802.field_8255);
   }

   public static double scoreShield(class_1799 stack) {
      if (!isShield(stack)) {
         return 0.0;
      } else {
         double score = 2.0;
         class_9304 enchantments = (class_9304)stack.method_58694(class_9334.field_49633);
         if (enchantments != null && !enchantments.method_57543()) {
            for (class_6880<class_1887> holder : enchantments.method_57534()) {
               score += shieldEnchantValue(holder, enchantments.method_57536(holder));
            }
         }

         return score;
      }
   }

   private static double weaponEnchantValue(class_6880<class_1887> holder, int level) {
      String id = holder.method_40230().<class_2960>map(class_5321::method_29177).map(loc -> loc.method_12832()).orElse("");

      return switch (id) {
         case "sharpness" -> 2.5 * level;
         case "smite" -> 1.0 * level;
         case "bane_of_arthropods" -> 0.8 * level;
         case "fire_aspect" -> 1.5 * level;
         case "looting" -> 1.0 * level;
         case "knockback" -> 1.0 * level;
         case "sweeping_edge" -> 1.0 * level;
         case "mending" -> 5.0;
         case "unbreaking" -> 0.5 * level;
         default -> 0.3 * level;
      };
   }

   private static double shieldEnchantValue(class_6880<class_1887> holder, int level) {
      String id = holder.method_40230().<class_2960>map(class_5321::method_29177).map(loc -> loc.method_12832()).orElse("");

      return switch (id) {
         case "mending" -> 5.0;
         case "unbreaking" -> 0.5 * level;
         default -> 0.1 * level;
      };
   }
}
