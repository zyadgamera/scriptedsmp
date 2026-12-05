package vexbot.util;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_3222;
import net.minecraft.class_3489;
import vexbot.bot.ai.ItemEvaluator;

public final class MeleeWeaponGuard {
   private static final Map<UUID, Long> staleWindows = new ConcurrentHashMap<>();

   private MeleeWeaponGuard() {
   }

   public static void allowStaleWindow(class_3222 bot, int ticks) {
      staleWindows.put(bot.method_5667(), bot.method_51469().method_75260() + ticks);
   }

   public static void clearStaleWindow(class_3222 bot) {
      staleWindows.remove(bot.method_5667());
   }

   private static boolean isMeleeWeapon(class_1799 s) {
      if (s.method_7960()) {
         return false;
      } else if (ItemEvaluator.isMace(s)) {
         return true;
      } else {
         return !s.method_31573(class_3489.field_42614) && !s.method_31573(class_3489.field_42615) && !s.method_31573(class_3489.field_42613)
            ? ItemEvaluator.isWeapon(s)
            : false;
      }
   }

   public static void ensureWeapon(class_3222 bot) {
      Long until = staleWindows.get(bot.method_5667());
      if (until != null) {
         if (bot.method_51469().method_75260() <= until) {
            return;
         }

         staleWindows.remove(bot.method_5667());
      }

      if (!bot.method_6115()) {
         if (!isMeleeWeapon(bot.method_6047())) {
            class_1661 inv = bot.method_31548();
            int best = -1;
            double bestScore = 0.0;

            for (int i = 0; i < 36; i++) {
               double score = ItemEvaluator.scoreWeapon(inv.method_5438(i));
               if (score > bestScore) {
                  bestScore = score;
                  best = i;
               }
            }

            if (best < 0) {
               for (int ix = 0; ix < 36; ix++) {
                  double score = ItemEvaluator.scoreMace(inv.method_5438(ix));
                  if (score > bestScore) {
                     bestScore = score;
                     best = ix;
                  }
               }
            }

            if (best < 0) {
               for (int ixx = 0; ixx < 9; ixx++) {
                  if (inv.method_5438(ixx).method_7960()) {
                     InventoryUtils.select(inv, ixx);
                     return;
                  }
               }
            } else {
               InventoryUtils.select(inv, InventoryUtils.moveToHotbarSafe(inv, best));
               EquipmentSync.syncNow(bot);
            }
         }
      }
   }
}
