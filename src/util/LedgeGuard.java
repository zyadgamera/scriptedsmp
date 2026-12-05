package vexbot.util;

import net.minecraft.class_1937;
import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_3222;
import net.minecraft.class_3486;

public final class LedgeGuard {
   private LedgeGuard() {
   }

   public static boolean wouldFallDangerously(class_3222 bot, double dirX, double dirZ, int maxSafeDrop) {
      if (!bot.method_24828()) {
         return false;
      } else {
         double len = Math.sqrt(dirX * dirX + dirZ * dirZ);
         if (len < 1.0E-4) {
            return false;
         } else {
            double nx = dirX / len;
            double nz = dirZ / len;
            class_1937 level = bot.method_51469();
            class_243 p = bot.method_73189();
            int bx = (int)Math.floor(p.field_1352 + nx);
            int bz = (int)Math.floor(p.field_1350 + nz);
            int feetY = (int)Math.floor(p.field_1351);

            for (int depth = 0; depth <= maxSafeDrop + 1; depth++) {
               class_2338 cand = new class_2338(bx, feetY - depth, bz);
               if (isSolid(level, cand) || isWater(level, cand)) {
                  return false;
               }
            }

            return true;
         }
      }
   }

   private static boolean isSolid(class_1937 level, class_2338 p) {
      return !level.method_8320(p).method_26220(level, p).method_1110();
   }

   private static boolean isWater(class_1937 level, class_2338 p) {
      return level.method_8320(p).method_26227().method_15767(class_3486.field_15517);
   }
}
