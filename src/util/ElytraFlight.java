package vexbot.util;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.class_1304;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_3222;

public final class ElytraFlight {
   private static final int GROUND_GRACE_TICKS = 2;
   private static final Map<UUID, Integer> GROUNDED = new ConcurrentHashMap<>();

   private ElytraFlight() {
   }

   public static boolean isUsable(class_1799 stack) {
      return stack.method_31574(class_1802.field_8833) && stack.method_7919() < stack.method_7936() - 1;
   }

   public static boolean worn(class_3222 bot) {
      return isUsable(bot.method_6118(class_1304.field_6174));
   }

   public static boolean hasElytra(class_3222 bot) {
      if (worn(bot)) {
         return true;
      } else {
         class_1661 inv = bot.method_31548();

         for (int i = 0; i < 36; i++) {
            if (isUsable(inv.method_5438(i))) {
               return true;
            }
         }

         return false;
      }
   }

   public static boolean equip(class_3222 bot) {
      if (worn(bot)) {
         return true;
      } else {
         class_1661 inv = bot.method_31548();
         class_1799 chest = bot.method_6118(class_1304.field_6174);

         for (int i = 0; i < 36; i++) {
            if (isUsable(inv.method_5438(i))) {
               class_1799 elytra = inv.method_5438(i).method_7972();
               inv.method_5447(i, chest.method_7972());
               bot.method_5673(class_1304.field_6174, elytra);
               EquipmentSync.syncNow(bot);
               return true;
            }
         }

         return false;
      }
   }

   public static boolean beginGlide(class_3222 bot) {
      if (bot.method_6128()) {
         return true;
      } else if (!equip(bot)) {
         return false;
      } else if (!bot.method_5799() && !bot.method_5771()) {
         bot.method_23668();
         if (!bot.method_6128() && !bot.method_24828()) {
            bot.method_23669();
         }

         return bot.method_6128();
      } else {
         return false;
      }
   }

   public static void stopGlide(class_3222 bot) {
      if (bot.method_6128()) {
         bot.method_66281();
      }
   }

   public static boolean guard(class_3222 bot) {
      if (!bot.method_6128()) {
         GROUNDED.remove(bot.method_5667());
         return false;
      } else if (!worn(bot)) {
         bot.method_66281();
         GROUNDED.remove(bot.method_5667());
         return true;
      } else if (!bot.method_24828()) {
         GROUNDED.remove(bot.method_5667());
         return false;
      } else {
         int down = GROUNDED.merge(bot.method_5667(), 1, Integer::sum);
         if (down < 2) {
            return false;
         } else {
            bot.method_66281();
            GROUNDED.remove(bot.method_5667());
            return true;
         }
      }
   }

   public static void forget(class_3222 bot) {
      GROUNDED.remove(bot.method_5667());
   }
}
