package vexbot.panel;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.class_1533;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_243;
import net.minecraft.class_3218;
import net.minecraft.class_9209;
import net.minecraft.class_9334;

final class PanelScreen {
   static final int MAX_SIDE = 8;
   private static final double SURFACE = 0.0625;
   final class_3218 level;
   final class_2350 facing;
   final class_243 normal;
   final class_243 right;
   final class_243 down;
   final class_243 origin;
   final int cols;
   final int rows;
   final class_9209[] tiles;
   final Set<Integer> frameIds = new HashSet<>();
   final String key;

   private PanelScreen(class_3218 level, class_2350 facing, class_243 origin, int cols, int rows, class_9209[] tiles, String key) {
      this.level = level;
      this.facing = facing;
      this.normal = vec(facing);
      this.right = rightOf(facing);
      this.down = downOf(facing);
      this.origin = origin;
      this.cols = cols;
      this.rows = rows;
      this.tiles = tiles;
      this.key = key;
   }

   class_243 center() {
      return this.origin.method_1019(this.right.method_1021(this.cols / 2.0)).method_1019(this.down.method_1021(this.rows / 2.0));
   }

   private static class_243 vec(class_2350 d) {
      return new class_243(d.method_10148(), d.method_10164(), d.method_10165());
   }

   static class_243 rightOf(class_2350 d) {
      return d.method_10166().method_10179() ? vec(d.method_10160()) : new class_243(1.0, 0.0, 0.0);
   }

   static class_243 downOf(class_2350 d) {
      return switch (d) {
         case field_11036 -> new class_243(0.0, 0.0, 1.0);
         case field_11033 -> new class_243(0.0, 0.0, -1.0);
         default -> new class_243(0.0, -1.0, 0.0);
      };
   }

   private static int dot(class_2338 p, class_243 v) {
      return (int)Math.round(p.method_10263() * v.field_1352 + p.method_10264() * v.field_1351 + p.method_10260() * v.field_1350);
   }

   static List<PanelScreen> group(class_3218 level, Iterable<class_1533> frames) {
      Map<String, Map<Long, class_1533>> planes = new HashMap<>();

      for (class_1533 f : frames) {
         class_2350 d = f.method_5735();
         class_2338 bp = class_2338.method_49638(f.method_73189());
         String plane = d.method_10151() + "@" + dot(bp, vec(d));
         int col = dot(bp, rightOf(d));
         int row = dot(bp, downOf(d));
         planes.computeIfAbsent(plane, k -> new HashMap<>()).put(cell(col, row), f);
      }

      List<PanelScreen> out = new ArrayList<>();

      for (Entry<String, Map<Long, class_1533>> e : planes.entrySet()) {
         Map<Long, class_1533> cells = e.getValue();
         Set<Long> seen = new HashSet<>();

         for (Long start : cells.keySet()) {
            if (seen.add(start)) {
               List<Long> comp = new ArrayList<>();
               ArrayDeque<Long> q = new ArrayDeque<>();
               q.add(start);

               while (!q.isEmpty()) {
                  long c = q.poll();
                  comp.add(c);
                  int cc = col(c);
                  int rr = row(c);

                  for (long n : new long[]{cell(cc + 1, rr), cell(cc - 1, rr), cell(cc, rr + 1), cell(cc, rr - 1)}) {
                     if (cells.containsKey(n) && seen.add(n)) {
                        q.add(n);
                     }
                  }
               }

               out.add(build(level, e.getKey(), cells, comp));
            }
         }
      }

      return out;
   }

   private static PanelScreen build(class_3218 level, String plane, Map<Long, class_1533> cells, List<Long> comp) {
      int minC = Integer.MAX_VALUE;
      int minR = Integer.MAX_VALUE;
      int maxC = Integer.MIN_VALUE;
      int maxR = Integer.MIN_VALUE;

      for (long c : comp) {
         minC = Math.min(minC, col(c));
         maxC = Math.max(maxC, col(c));
         minR = Math.min(minR, row(c));
         maxR = Math.max(maxR, row(c));
      }

      int cols = Math.min(8, maxC - minC + 1);
      int rows = Math.min(8, maxR - minR + 1);
      class_1533 any = cells.get(comp.get(0));
      class_2350 d = any.method_5735();
      class_243 n = vec(d);
      class_243 r = rightOf(d);
      class_243 dn = downOf(d);
      class_2338 bp0 = class_2338.method_49638(any.method_73189());
      int c0 = dot(bp0, r);
      int r0 = dot(bp0, dn);
      class_243 centre0 = class_243.method_24953(bp0).method_1020(n.method_1021(0.4375));
      class_243 origin = centre0.method_1019(r.method_1021(minC - c0 - 0.5)).method_1019(dn.method_1021(minR - r0 - 0.5));
      class_9209[] tiles = new class_9209[cols * rows];
      PanelScreen s = new PanelScreen(
         level, d, origin, cols, rows, tiles, level.method_27983() + "|" + plane + "|" + minC + "," + minR + "|" + cols + "x" + rows
      );

      for (long c : comp) {
         int tc = col(c) - minC;
         int tr = row(c) - minR;
         if (tc < cols && tr < rows) {
            class_1533 f = cells.get(c);
            tiles[tr * cols + tc] = (class_9209)f.method_6940().method_58694(class_9334.field_49646);
            s.frameIds.add(f.method_5628());
         }
      }

      return s;
   }

   double[] hit(class_243 eye, class_243 look, double maxDist) {
      double denom = look.method_1026(this.normal);
      if (denom > -1.0E-4) {
         return null;
      } else {
         double t = this.origin.method_1020(eye).method_1026(this.normal) / denom;
         if (!(t <= 0.0) && !(t > maxDist)) {
            class_243 h = eye.method_1019(look.method_1021(t)).method_1020(this.origin);
            double sx = h.method_1026(this.right);
            double sy = h.method_1026(this.down);
            if (!(sx < 0.0) && !(sy < 0.0) && !(sx >= this.cols) && !(sy >= this.rows)) {
               return this.tiles[(int)sy * this.cols + (int)sx] == null ? null : new double[]{sx, sy, t};
            } else {
               return null;
            }
         } else {
            return null;
         }
      }
   }

   private static long cell(int col, int row) {
      return (long)col << 32 | row & 4294967295L;
   }

   private static int col(long c) {
      return (int)(c >> 32);
   }

   private static int row(long c) {
      return (int)c;
   }
}
