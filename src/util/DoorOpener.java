package vexbot.util;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.class_1268;
import net.minecraft.class_1937;
import net.minecraft.class_2269;
import net.minecraft.class_2323;
import net.minecraft.class_2338;
import net.minecraft.class_2349;
import net.minecraft.class_2350;
import net.minecraft.class_238;
import net.minecraft.class_2401;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_2741;
import net.minecraft.class_2756;
import net.minecraft.class_3222;
import net.minecraft.class_3965;
import vexbot.compat.McCompat;

public final class DoorOpener {
   private static final double REACH = 0.9;
   private static final double CLOSE_DIST = 2.2;
   private static final Map<String, class_2338> OPENED = new ConcurrentHashMap<>();

   private DoorOpener() {
   }

   public static boolean openAhead(class_3222 bot, double dx, double dz) {
      double len = Math.sqrt(dx * dx + dz * dz);
      if (len < 1.0E-4) {
         return false;
      } else {
         class_1937 level = bot.method_51469();
         class_2338 feet = class_2338.method_49637(bot.method_23317() + dx / len * 0.9, bot.method_23318() + 0.2, bot.method_23321() + dz / len * 0.9);

         for (class_2338 p : new class_2338[]{feet, feet.method_10084()}) {
            class_2680 s = level.method_8320(p);
            if (s.method_26204() instanceof class_2323 door) {
               if (!door.method_30841(s)) {
                  if (door.method_51169().comp_1471()) {
                     door.method_10033(bot, level, s, p, true);
                     McCompat.swing(bot, class_1268.field_5808);
                     OPENED.put(key(bot), s.method_11654(class_2323.field_10946) == class_2756.field_12609 ? p.method_10074() : p);
                     return true;
                  }

                  if (pressSwitchNear(bot, level, p)) {
                     return true;
                  }
               }
            } else if (s.method_26204() instanceof class_2349 && !(Boolean)s.method_11654(class_2349.field_11026)) {
               class_243 at = class_243.method_24953(p);
               s.method_55781(level, bot, new class_3965(at, class_2350.field_11036, p, false));
               McCompat.swing(bot, class_1268.field_5808);
               OPENED.put(key(bot), p);
               return true;
            }
         }

         return false;
      }
   }

   private static boolean pressSwitchNear(class_3222 bot, class_1937 level, class_2338 door) {
      class_2338 best = null;
      double bestD = Double.MAX_VALUE;

      for (class_2338 q : class_2338.method_10097(door.method_10069(-2, -2, -2), door.method_10069(2, 2, 2))) {
         class_2680 s = level.method_8320(q);
         boolean sw = s.method_26204() instanceof class_2269 || s.method_26204() instanceof class_2401;
         if (sw && !(Boolean)s.method_11654(class_2741.field_12484)) {
            double d = bot.method_33571().method_1025(class_243.method_24953(q));
            if (d < bestD && d <= 20.25) {
               bestD = d;
               best = q.method_10062();
            }
         }
      }

      if (best == null) {
         return false;
      } else {
         class_2680 s = level.method_8320(best);
         s.method_55781(level, bot, new class_3965(class_243.method_24953(best), class_2350.field_11036, best, false));
         McCompat.swing(bot, class_1268.field_5808);
         return true;
      }
   }

   public static void closeBehind(class_3222 bot) {
      class_2338 p = OPENED.get(key(bot));
      if (p != null) {
         class_1937 level = bot.method_51469();
         double d = Math.sqrt(bot.method_5707(class_243.method_24955(p)));
         if (d > 12.0) {
            OPENED.remove(key(bot));
         } else if (!(d < 2.2) && !bot.method_5829().method_994(new class_238(p).method_1012(0.0, 1.0, 0.0))) {
            class_2680 s = level.method_8320(p);
            if (s.method_26204() instanceof class_2323 door) {
               if (door.method_30841(s)) {
                  door.method_10033(bot, level, s, p, false);
                  McCompat.swing(bot, class_1268.field_5808);
               }
            } else if (s.method_26204() instanceof class_2349 && (Boolean)s.method_11654(class_2349.field_11026)) {
               s.method_55781(level, bot, new class_3965(class_243.method_24953(p), class_2350.field_11036, p, false));
               McCompat.swing(bot, class_1268.field_5808);
            }

            OPENED.remove(key(bot));
         }
      }
   }

   public static void forget(class_3222 bot) {
      OPENED.remove(key(bot));
   }

   private static String key(class_3222 bot) {
      return bot.method_5820().toLowerCase(Locale.ROOT);
   }
}
