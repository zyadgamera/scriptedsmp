package vexbot.bot.ai;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.class_1937;
import net.minecraft.class_243;
import net.minecraft.class_3222;
import net.minecraft.class_3959;
import net.minecraft.class_3965;
import net.minecraft.class_239.class_240;
import net.minecraft.class_3959.class_242;
import net.minecraft.class_3959.class_3960;

final class PearlAim {
   private static final double SPEED = 1.5;
   private static final double GRAVITY = 0.03;
   private static final double DRAG = 0.99;
   private static final int MAX_TICKS = 120;
   private static final double LAND_SLACK = 1.6;

   private PearlAim() {
   }

   static PearlAim.Shot solve(class_3222 bot, class_243 aim) {
      class_243 start = new class_243(bot.method_23317(), bot.method_23320() - 0.1, bot.method_23321());
      class_243 known = bot.method_60478();
      class_243 carry = new class_243(known.field_1352, bot.method_24828() ? 0.0 : known.field_1351, known.field_1350);
      double dx = aim.field_1352 - start.field_1352;
      double dz = aim.field_1350 - start.field_1350;
      double dist = Math.sqrt(dx * dx + dz * dz);
      if (dist < 0.3) {
         return null;
      } else {
         double ux = dx / dist;
         double uz = dz / dist;
         double along = carry.field_1352 * ux + carry.field_1350 * uz;
         double sideX = carry.field_1352 - along * ux;
         double sideZ = carry.field_1350 - along * uz;
         double side = Math.sqrt(sideX * sideX + sideZ * sideZ);
         double prevPitch = Double.NaN;
         double prevMiss = Double.NaN;
         List<Double> roots = new ArrayList<>();

         for (double p = -89.0; p <= 89.0; p++) {
            double miss = missAt(p, dist, aim.field_1351 - start.field_1351, side, along, carry.field_1351);
            if (!Double.isNaN(miss) && !Double.isNaN(prevMiss) && Math.signum(miss) != Math.signum(prevMiss)) {
               roots.add(refine(prevPitch, p, dist, aim.field_1351 - start.field_1351, side, along, carry.field_1351));
            }

            prevPitch = p;
            prevMiss = miss;
         }

         roots.sort(Comparator.reverseOrder());

         for (double pitch : roots) {
            double cosP = Math.cos(Math.toRadians(pitch));
            double h = 1.5 * cosP;
            double a = h * h - side * side;
            if (!(a < 0.0)) {
               double vx = ux * Math.sqrt(a) - sideX;
               double vz = uz * Math.sqrt(a) - sideZ;
               float yaw = (float)Math.toDegrees(Math.atan2(-vx, vz));
               class_243 v0 = new class_243(-Math.sin(Math.toRadians(yaw)) * cosP, -Math.sin(Math.toRadians(pitch)), Math.cos(Math.toRadians(yaw)) * cosP)
                  .method_1021(1.5)
                  .method_1019(carry);
               PearlAim.Shot shot = replay(bot.method_51469(), bot, start, v0, aim, dist, yaw, (float)pitch);
               if (shot != null) {
                  return shot;
               }
            }
         }

         return null;
      }
   }

   static class_243 landing(class_3222 bot, float yaw, float pitch) {
      class_243 start = new class_243(bot.method_23317(), bot.method_23320() - 0.1, bot.method_23321());
      class_243 known = bot.method_60478();
      double cosP = Math.cos(Math.toRadians(pitch));
      class_243 v = new class_243(-Math.sin(Math.toRadians(yaw)) * cosP, -Math.sin(Math.toRadians(pitch)), Math.cos(Math.toRadians(yaw)) * cosP)
         .method_1021(1.5)
         .method_1031(known.field_1352, bot.method_24828() ? 0.0 : known.field_1351, known.field_1350);
      class_243 pos = start;
      class_1937 level = bot.method_51469();

      for (int t = 0; t < 120; t++) {
         v = new class_243(v.field_1352 * 0.99, (v.field_1351 - 0.03) * 0.99, v.field_1350 * 0.99);
         class_243 next = pos.method_1019(v);
         class_3965 hit = level.method_17742(new class_3959(pos, next, class_3960.field_17558, class_242.field_1348, bot));
         if (hit.method_17783() != class_240.field_1333) {
            return hit.method_17784();
         }

         if (next.field_1351 < level.method_31607()) {
            return null;
         }

         pos = next;
      }

      return null;
   }

   private static double missAt(double pitch, double dist, double dy, double side, double along, double carryY) {
      double cosP = Math.cos(Math.toRadians(pitch));
      double h = 1.5 * cosP;
      double a = h * h - side * side;
      if (a < 0.0) {
         return Double.NaN;
      } else {
         double vh = Math.sqrt(a) + along;
         if (vh <= 1.0E-4) {
            return Double.NaN;
         } else {
            double vy = -1.5 * Math.sin(Math.toRadians(pitch)) + carryY;
            double x = 0.0;
            double y = 0.0;

            for (int t = 0; t < 120; t++) {
               vy = (vy - 0.03) * 0.99;
               vh *= 0.99;
               double nx = x + vh;
               double ny = y + vy;
               if (nx >= dist) {
                  double f = (dist - x) / (nx - x);
                  return y + (ny - y) * f - dy;
               }

               x = nx;
               y = ny;
               if (ny - dy < -64.0) {
                  return Double.NaN;
               }
            }

            return Double.NaN;
         }
      }
   }

   private static double refine(double lo, double hi, double dist, double dy, double side, double along, double carryY) {
      double mlo = missAt(lo, dist, dy, side, along, carryY);

      for (int i = 0; i < 24; i++) {
         double mid = (lo + hi) / 2.0;
         double m = missAt(mid, dist, dy, side, along, carryY);
         if (Double.isNaN(m)) {
            break;
         }

         if (Math.signum(m) == Math.signum(mlo)) {
            lo = mid;
            mlo = m;
         } else {
            hi = mid;
         }
      }

      return (lo + hi) / 2.0;
   }

   private static PearlAim.Shot replay(class_1937 level, class_3222 bot, class_243 start, class_243 v0, class_243 aim, double dist, float yaw, float pitch) {
      class_243 pos = start;
      class_243 v = v0;

      for (int t = 1; t <= 120; t++) {
         v = new class_243(v.field_1352 * 0.99, (v.field_1351 - 0.03) * 0.99, v.field_1350 * 0.99);
         class_243 next = pos.method_1019(v);
         class_3965 hit = level.method_17742(new class_3959(pos, next, class_3960.field_17558, class_242.field_1348, bot));
         if (hit.method_17783() != class_240.field_1333) {
            class_243 at = hit.method_17784();
            double hx = at.field_1352 - aim.field_1352;
            double hz = at.field_1350 - aim.field_1350;
            if (Math.sqrt(hx * hx + hz * hz) <= 1.6 && Math.abs(at.field_1351 - aim.field_1351) <= 2.5) {
               return new PearlAim.Shot(yaw, pitch, t, at);
            }

            return null;
         }

         double sx = next.field_1352 - start.field_1352;
         double sz = next.field_1350 - start.field_1350;
         if (sx * sx + sz * sz >= dist * dist) {
            return new PearlAim.Shot(yaw, pitch, t, next);
         }

         pos = next;
      }

      return null;
   }

   record Shot(float yaw, float pitch, int ticks, class_243 landing) {
   }
}
