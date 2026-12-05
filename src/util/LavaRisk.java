package vexbot.util;

import java.util.function.Predicate;
import net.minecraft.class_1937;
import net.minecraft.class_2246;
import net.minecraft.class_2680;
import net.minecraft.class_2826;
import net.minecraft.class_3222;
import net.minecraft.class_3532;
import net.minecraft.class_2338.class_2339;

public final class LavaRisk {
   public static final int RADIUS = 5;
   private static final int DEPTH = 4;
   private static final double SOFT = 3.0;
   private static final double HALF_WIDTH = 0.3;
   private static final Predicate<class_2680> IS_LAVA = s -> s.method_27852(class_2246.field_10164);
   private final BrainLanes.Slot slot = new BrainLanes.Slot();
   private final int[] cx = new int[121];
   private final int[] cz = new int[this.cx.length];
   private int count;

   public void update(class_3222 bot) {
      if (this.slot.due(bot, 4)) {
         this.scan(bot);
      }
   }

   public boolean any() {
      return this.count > 0;
   }

   private void scan(class_3222 bot) {
      this.count = 0;
      class_1937 level = bot.method_51469();
      int bx = class_3532.method_15357(bot.method_23317());
      int bz = class_3532.method_15357(bot.method_23321());
      int feet = class_3532.method_15357(bot.method_23318() + 0.001);
      if (sectionsMayHoldLava(level, bx - 5, feet - 4, bz - 5, bx + 5, feet, bz + 5)) {
         NearbyBlocks blocks = new NearbyBlocks(level);
         class_2339 p = new class_2339();

         for (int x = bx - 5; x <= bx + 5; x++) {
            for (int z = bz - 5; z <= bz + 5; z++) {
               for (int y = feet; y >= feet - 4; y--) {
                  p.method_10103(x, y, z);
                  class_2680 st = blocks.state(p);
                  if (st.method_27852(class_2246.field_10164)) {
                     this.cx[this.count] = x;
                     this.cz[this.count] = z;
                     this.count++;
                     break;
                  }

                  if (!st.method_26220(level, p).method_1110()) {
                     break;
                  }
               }
            }
         }
      }
   }

   public static boolean openLava(class_1937 level, int x, int feet, int z) {
      class_2339 p = new class_2339();

      for (int y = feet; y >= feet - 4; y--) {
         p.method_10103(x, y, z);
         class_2680 st = level.method_8320(p);
         if (st.method_27852(class_2246.field_10164)) {
            return true;
         }

         if (!st.method_26220(level, p).method_1110()) {
            return false;
         }
      }

      return false;
   }

   public double nearest(class_3222 bot) {
      double best = Double.POSITIVE_INFINITY;

      for (int i = 0; i < this.count; i++) {
         best = Math.min(best, this.gap(bot.method_23317(), bot.method_23321(), i));
      }

      return best;
   }

   public double[] away(class_3222 bot) {
      double x = bot.method_23317();
      double z = bot.method_23321();
      double ax = 0.0;
      double az = 0.0;

      for (int i = 0; i < this.count; i++) {
         double g = this.gap(x, z, i);
         if (!(g >= 3.0)) {
            double dx = x - class_3532.method_15350(x, this.cx[i], this.cx[i] + 1.0);
            double dz = z - class_3532.method_15350(z, this.cz[i], this.cz[i] + 1.0);
            double len = Math.sqrt(dx * dx + dz * dz);
            if (len < 1.0E-4) {
               dx = x - (this.cx[i] + 0.5);
               dz = z - (this.cz[i] + 0.5);
               len = Math.sqrt(dx * dx + dz * dz);
            }

            if (!(len < 1.0E-4)) {
               double w = 1.0 - g / 3.0;
               ax += dx / len * w;
               az += dz / len * w;
            }
         }
      }

      return new double[]{ax, az};
   }

   public double alongLine(class_3222 bot, double kx, double kz, double reach) {
      double x = bot.method_23317();
      double z = bot.method_23321();
      double best = Double.POSITIVE_INFINITY;

      for (int i = 0; i < this.count; i++) {
         double ox = this.cx[i] + 0.5 - x;
         double oz = this.cz[i] + 0.5 - z;
         double along = ox * kx + oz * kz;
         if (!(along < -0.5) && !(along > reach + 0.5)) {
            double side = Math.abs(ox * kz - oz * kx);
            if (!(side > 0.8 + Math.max(0.0, along) / 3.0)) {
               best = Math.min(best, Math.max(0.0, along - 0.5 - 0.3));
            }
         }
      }

      return best;
   }

   private double gap(double x, double z, int i) {
      double dx = Math.max(0.0, Math.max(this.cx[i] - x, x - (this.cx[i] + 1.0)));
      double dz = Math.max(0.0, Math.max(this.cz[i] - z, z - (this.cz[i] + 1.0)));
      return Math.max(0.0, Math.sqrt(dx * dx + dz * dz) - 0.3);
   }

   private static boolean sectionsMayHoldLava(class_1937 level, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
      if (level.method_27982()) {
         return true;
      } else {
         int lo = Math.max(minY, level.method_31607());
         int hi = Math.min(maxY, level.method_31600());
         if (lo > hi) {
            return false;
         } else {
            int loSection = level.method_31602(lo);
            int hiSection = level.method_31602(hi);

            for (int x = minX >> 4; x <= maxX >> 4; x++) {
               for (int z = minZ >> 4; z <= maxZ >> 4; z++) {
                  if (level.method_8393(x, z)) {
                     class_2826[] sections = level.method_8497(x, z).method_12006();

                     for (int i = Math.max(0, loSection); i <= Math.min(hiSection, sections.length - 1); i++) {
                        if (sections[i].method_19523(IS_LAVA)) {
                           return true;
                        }
                     }
                  }
               }
            }

            return false;
         }
      }
   }
}
