package vexbot.bot.ai;

import net.minecraft.class_10192;
import net.minecraft.class_1304;
import net.minecraft.class_1799;
import net.minecraft.class_1887;
import net.minecraft.class_2960;
import net.minecraft.class_5134;
import net.minecraft.class_5321;
import net.minecraft.class_6880;
import net.minecraft.class_9285;
import net.minecraft.class_9304;
import net.minecraft.class_9334;

public final class ArmorEvaluator {
   private ArmorEvaluator() {
   }

   public static double score(class_1799 stack) {
      if (stack.method_7960()) {
         return 0.0;
      } else {
         class_1304 slot = getSlot(stack);
         if (slot == null) {
            return 0.0;
         } else {
            class_9285 mods = (class_9285)stack.method_58694(class_9334.field_49636);
            double defense = 0.0;
            double toughness = 0.0;
            if (mods != null) {
               defense = mods.method_57481(class_5134.field_23724, 0.0, slot);
               toughness = mods.method_57481(class_5134.field_23725, 0.0, slot);
            }

            double score = defense + toughness * 2.0;
            class_9304 enchantments = (class_9304)stack.method_58694(class_9334.field_49633);
            if (enchantments != null && !enchantments.method_57543()) {
               for (class_6880<class_1887> holder : enchantments.method_57534()) {
                  score += enchantmentValue(holder, enchantments.method_57536(holder));
               }
            }

            return score;
         }
      }
   }

   public static class_1304 getSlot(class_1799 stack) {
      if (stack.method_7960()) {
         return null;
      } else {
         class_10192 eq = (class_10192)stack.method_58694(class_9334.field_54196);
         if (eq == null) {
            return null;
         } else {
            class_1304 slot = eq.comp_3174();
            if (!isArmorSlot(slot)) {
               return null;
            } else {
               class_9285 mods = (class_9285)stack.method_58694(class_9334.field_49636);
               if (mods == null) {
                  return null;
               } else {
                  double protection = mods.method_57481(class_5134.field_23724, 0.0, slot) + mods.method_57481(class_5134.field_23725, 0.0, slot);
                  return protection > 0.0 ? slot : null;
               }
            }
         }
      }
   }

   public static boolean isArmor(class_1799 stack) {
      return getSlot(stack) != null;
   }

   private static boolean isArmorSlot(class_1304 slot) {
      return slot == class_1304.field_6169 || slot == class_1304.field_6174 || slot == class_1304.field_6172 || slot == class_1304.field_6166;
   }

   private static double enchantmentValue(class_6880<class_1887> holder, int level) {
      String id = holder.method_40230().<class_2960>map(class_5321::method_29177).map(loc -> loc.method_12832()).orElse("");

      return switch (id) {
         case "protection" -> 3.0 * level;
         case "fire_protection" -> 1.5 * level;
         case "blast_protection" -> 1.5 * level;
         case "projectile_protection" -> 1.5 * level;
         case "mending" -> 5.0;
         case "thorns" -> 2.0 * level;
         case "unbreaking" -> 0.5 * level;
         case "feather_falling" -> 1.0 * level;
         case "depth_strider" -> 1.0 * level;
         case "soul_speed" -> 0.5 * level;
         default -> 0.3 * level;
      };
   }
}
