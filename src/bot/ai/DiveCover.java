package vexbot.bot.ai;

import net.minecraft.class_1309;
import net.minecraft.class_1937;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_3959;
import net.minecraft.class_2350.class_2353;
import net.minecraft.class_239.class_240;
import net.minecraft.class_3959.class_242;
import net.minecraft.class_3959.class_3960;

final class DiveCover {
   static final double SKY_HEIGHT = 12.0;
   static final double LAUNCH_HEADROOM = 6.0;
   private static final double HALF = 0.3;
   private static final int CACHE_TICKS = 5;
   private int cachedAt = Integer.MIN_VALUE;
   private int cachedId = Integer.MIN_VALUE;
   private boolean cached;

   boolean reachable(class_1309 target, int now) {
      if (target.method_5628() == this.cachedId && now - this.cachedAt < 5 && now >= this.cachedAt) {
         return this.cached;
      } else {
         this.cachedId = target.method_5628();
         this.cachedAt = now;
         this.cached = reachable(target);
         return this.cached;
      }
   }

   static boolean reachable(class_1309 target) {
      return !dugIn(target) && openAbove(target, 12.0);
   }

   static boolean openAbove(class_1309 e, double height) {
      class_1937 level = e.method_73183();
      class_238 box = e.method_5829();
      double cx = (box.field_1323 + box.field_1320) / 2.0;
      double cz = (box.field_1321 + box.field_1324) / 2.0;
      double y0 = box.field_1325 + 0.05;
      double[][] offs = new double[][]{{0.0, 0.0}, {0.3, 0.3}, {0.3, -0.3}, {-0.3, 0.3}, {-0.3, -0.3}};

      for (double[] o : offs) {
         class_243 from = new class_243(cx + o[0], y0, cz + o[1]);
         class_243 to = from.method_1031(0.0, height, 0.0);
         if (level.method_17742(new class_3959(from, to, class_3960.field_17558, class_242.field_1348, e)).method_17783() != class_240.field_1333) {
            return false;
         }
      }

      return true;
   }

   static boolean dugIn(class_1309 t) {
      class_1937 level = t.method_73183();
      class_2338 eye = class_2338.method_49638(t.method_33571());
      int walls = 0;

      for (class_2350 d : class_2353.field_11062) {
         class_2338 p = eye.method_10093(d);
         if (!level.method_8320(p).method_26220(level, p).method_1110()) {
            walls++;
         }
      }

      return walls >= 3;
   }
}
