package vexbot.nav;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.class_1309;
import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3959;
import net.minecraft.class_239.class_240;
import net.minecraft.class_3959.class_242;
import net.minecraft.class_3959.class_3960;
import vexbot.util.VexLog;

public final class VexAirNav {
   private static final int CELL = 2;
   private static final int W = 64;
   private static final int H = 32;
   private static final int SIZE = 131072;
   private static final int DOWN_BLOCKS = 24;
   public static final double MIN_DIST = 8.0;
   private static final int C_STRAIGHT = 10;
   private static final int C_DIAG2 = 14;
   private static final int C_DIAG3 = 17;
   private static final int C_NEAR_WALL = 8;
   private static final int INF = Integer.MAX_VALUE;
   private static final int MAX_AGE_TICKS = 40;
   private static final int MIN_REBUILD_TICKS = 10;
   private static final double GOAL_MOVE = 4.0;
   private static final int LOOKAHEAD = 16;
   private static final int MAX_FIELDS = 16;
   private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "VexNav-Air");
      t.setDaemon(true);
      t.setPriority(4);
      return t;
   });
   private static final List<VexAirNav.Field> FIELDS = new CopyOnWriteArrayList<>();
   private static final Map<String, AtomicBoolean> PENDING = new ConcurrentHashMap<>();
   private static final Map<String, Long> LAST_REQUEST = new ConcurrentHashMap<>();

   private VexAirNav() {
   }

   public static class_243 steer(class_3222 bot, class_1309 target) {
      class_3218 eye = bot.method_51469();
      if (eye instanceof class_3218) {
         class_3218 level = eye;
         if (target != null) {
            if (bot.method_5739(target) < 8.0) {
               return null;
            }

            class_243 eyex = bot.method_33571();
            if (sees(eye, bot, eyex, target.method_33571())) {
               return null;
            }

            long now = eye.method_8503().method_3780();
            class_2338 goal = class_2338.method_49637(target.method_23317(), target.method_23318() + 1.0, target.method_23321());
            VexAirNav.Field f = best(eye, goal);
            if (f == null || now - f.builtTick > 40L || f.goal.method_10262(goal) > 16.0) {
               request(eye, goal, now);
            }

            if (f == null) {
               return null;
            }

            f.lastUsedTick = now;
            int cur = nearestRouted(f, bot.method_23317(), bot.method_23318() + 0.3, bot.method_23321());
            if (cur < 0) {
               return null;
            }

            class_243 aim = null;
            int c = cur;

            for (int i = 0; i < 16; i++) {
               int n = f.next[c];
               if (n < 0) {
                  break;
               }

               c = n;
               class_243 p = f.centre(n);
               if (sees(level, bot, eyex, p)) {
                  aim = p;
               } else if (aim != null) {
                  break;
               }
            }

            return aim != null ? aim : f.centre(f.next[cur] >= 0 ? f.next[cur] : cur);
         }
      }

      return null;
   }

   private static boolean sees(class_3218 level, class_3222 bot, class_243 from, class_243 to) {
      return level.method_17742(new class_3959(from, to, class_3960.field_17558, class_242.field_1348, bot)).method_17783() == class_240.field_1333;
   }

   private static int nearestRouted(VexAirNav.Field f, double x, double y, double z) {
      int at = f.cellOf(x, y, z);
      if (at >= 0 && f.dist[at] != Integer.MAX_VALUE) {
         return at;
      } else {
         int best = -1;
         int bestD = Integer.MAX_VALUE;

         for (int dy = -1; dy <= 1; dy++) {
            for (int dz = -1; dz <= 1; dz++) {
               for (int dx = -1; dx <= 1; dx++) {
                  int i = f.cellOf(x + dx * 2, y + dy * 2, z + dz * 2);
                  if (i >= 0 && f.dist[i] < bestD) {
                     bestD = f.dist[i];
                     best = i;
                  }
               }
            }
         }

         return best;
      }
   }

   private static int cx(int i) {
      return i % 64;
   }

   private static int cz(int i) {
      return i / 64 % 64;
   }

   private static int cy(int i) {
      return i / 4096;
   }

   private static int index(int x, int y, int z) {
      return (y * 64 + z) * 64 + x;
   }

   private static VexAirNav.Field best(class_3218 level, class_2338 goal) {
      VexAirNav.Field best = null;
      double bestD = 36.0;

      for (VexAirNav.Field f : FIELDS) {
         if (f.level == level) {
            double d = f.goal.method_10262(goal);
            if (d <= bestD && (best == null || d < bestD || f.builtTick > best.builtTick)) {
               best = f;
               bestD = d;
            }
         }
      }

      return best;
   }

   private static void request(class_3218 level, class_2338 goal, long now) {
      String key = level.method_27983().method_29177() + "@" + (goal.method_10263() >> 2) + "," + (goal.method_10264() >> 2) + "," + (goal.method_10260() >> 2);
      Long last = LAST_REQUEST.get(key);
      if (last == null || now - last >= 10L) {
         AtomicBoolean busy = PENDING.computeIfAbsent(key, k -> new AtomicBoolean());
         if (busy.compareAndSet(false, true)) {
            LAST_REQUEST.put(key, now);
            int half = 64;
            int ox = goal.method_10263() - half;
            int oy = goal.method_10264() - 24;
            int oz = goal.method_10260() - half;
            VexNav.Snapshot snap = VexNav.Snapshot.take(level, ox, oy, oz, 128, 64);
            WORKER.execute(
               () -> {
                  try {
                     long t0 = System.nanoTime();
                     VexAirNav.Field f = build(level, snap, ox, oy, oz, goal, now);
                     if (f != null) {
                        publish(f, now);
                     }

                     VexLog.detail(
                        vexbot.VexBot.LOGGER, "[VexNav] air field for {} built in {} ms off-thread", goal.method_23854(), (System.nanoTime() - t0) / 1000000L
                     );
                  } catch (Throwable var15) {
                     vexbot.VexBot.LOGGER.warn("[VexNav] air field build failed: {}", var15.toString());
                  } finally {
                     busy.set(false);
                  }
               }
            );
         }
      }
   }

   private static void publish(VexAirNav.Field f, long now) {
      FIELDS.add(f);
      List<VexAirNav.Field> drop = new ArrayList<>();

      for (VexAirNav.Field o : FIELDS) {
         if (o != f) {
            boolean superseded = o.level == f.level && o.goal.method_10262(f.goal) <= 4.0 && o.builtTick <= f.builtTick;
            if (superseded || now - o.lastUsedTick > 200L) {
               drop.add(o);
            }
         }
      }

      FIELDS.removeAll(drop);

      while (FIELDS.size() > 16) {
         FIELDS.remove(0);
      }
   }

   private static boolean flyable(byte c) {
      return c == 0 || c == 4;
   }

   private static VexAirNav.Field build(class_3218 level, VexNav.Snapshot s, int ox, int oy, int oz, class_2338 goal, long tick) {
      boolean[] open = new boolean[131072];
      boolean[] dummy = new boolean[1];

      for (int y = 0; y < 32; y++) {
         for (int z = 0; z < 64; z++) {
            for (int x = 0; x < 64; x++) {
               boolean free = true;

               for (int b = 0; b < 8 && free; b++) {
                  int bx = ox + x * 2 + (b & 1);
                  int by = oy + y * 2 + (b >> 1 & 1);
                  int bz = oz + z * 2 + (b >> 2 & 1);
                  free = flyable(s.classAt(bx, by, bz, dummy));
               }

               open[index(x, y, z)] = free;
            }
         }
      }

      int start = -1;
      int gx = Math.floorDiv(goal.method_10263() - ox, 2);
      int gy = Math.floorDiv(goal.method_10264() - oy, 2);
      int gz = Math.floorDiv(goal.method_10260() - oz, 2);

      for (int up = 0; up < 4 && start < 0; up++) {
         int y = gy + up;
         if (y >= 0 && y < 32 && open[index(gx, y, gz)]) {
            start = index(gx, y, gz);
         }
      }

      if (start < 0) {
         return null;
      } else {
         int[] dist = new int[131072];
         int[] next = new int[131072];
         Arrays.fill(dist, Integer.MAX_VALUE);
         Arrays.fill(next, -1);
         int buckets = 26;
         VexNav.IntQueue[] q = new VexNav.IntQueue[buckets];

         for (int i = 0; i < buckets; i++) {
            q[i] = new VexNav.IntQueue();
         }

         dist[start] = 0;
         q[0].add(start);
         int cur = 0;
         int pending = 1;

         while (pending > 0) {
            VexNav.IntQueue b = q[cur % buckets];
            if (b.isEmpty()) {
               cur++;
            } else {
               int u = b.poll();
               pending--;
               if (dist[u] == cur) {
                  int ux = cx(u);
                  int uy = cy(u);
                  int uz = cz(u);

                  for (int dy = -1; dy <= 1; dy++) {
                     for (int dz = -1; dz <= 1; dz++) {
                        for (int dx = -1; dx <= 1; dx++) {
                           if (dx != 0 || dy != 0 || dz != 0) {
                              int x = ux + dx;
                              int y = uy + dy;
                              int z = uz + dz;
                              if (x >= 0 && y >= 0 && z >= 0 && x < 64 && y < 32 && z < 64) {
                                 int v = index(x, y, z);
                                 if (open[v]) {
                                    int axes = Math.abs(dx) + Math.abs(dy) + Math.abs(dz);
                                    if (axes <= 1
                                       || (open[index(ux + dx, uy, uz)] || dx == 0)
                                          && (open[index(ux, uy + dy, uz)] || dy == 0)
                                          && (open[index(ux, uy, uz + dz)] || dz == 0)) {
                                       int step = axes == 1 ? 10 : (axes == 2 ? 14 : 17);
                                       if (nearWall(open, x, y, z)) {
                                          step += 8;
                                       }

                                       int nd = cur + step;
                                       if (nd < dist[v]) {
                                          dist[v] = nd;
                                          next[v] = u;
                                          q[nd % buckets].add(v);
                                          pending++;
                                       }
                                    }
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }

         return new VexAirNav.Field(level, ox, oy, oz, goal, dist, next, tick);
      }
   }

   private static boolean nearWall(boolean[] open, int x, int y, int z) {
      return x > 0 && !open[index(x - 1, y, z)]
         || x < 63 && !open[index(x + 1, y, z)]
         || y > 0 && !open[index(x, y - 1, z)]
         || y < 31 && !open[index(x, y + 1, z)]
         || z > 0 && !open[index(x, y, z - 1)]
         || z < 63 && !open[index(x, y, z + 1)];
   }

   static final class Field {
      final class_3218 level;
      final int ox;
      final int oy;
      final int oz;
      final class_2338 goal;
      final int[] dist;
      final int[] next;
      final long builtTick;
      volatile long lastUsedTick;

      Field(class_3218 level, int ox, int oy, int oz, class_2338 goal, int[] dist, int[] next, long tick) {
         this.level = level;
         this.ox = ox;
         this.oy = oy;
         this.oz = oz;
         this.goal = goal;
         this.dist = dist;
         this.next = next;
         this.builtTick = tick;
         this.lastUsedTick = tick;
      }

      int cellOf(double x, double y, double z) {
         int cx = Math.floorDiv((int)Math.floor(x) - this.ox, 2);
         int cy = Math.floorDiv((int)Math.floor(y) - this.oy, 2);
         int cz = Math.floorDiv((int)Math.floor(z) - this.oz, 2);
         return cx >= 0 && cy >= 0 && cz >= 0 && cx < 64 && cy < 32 && cz < 64 ? VexAirNav.index(cx, cy, cz) : -1;
      }

      class_243 centre(int i) {
         return new class_243(this.ox + VexAirNav.cx(i) * 2 + 1.0, this.oy + VexAirNav.cy(i) * 2 + 1.0, this.oz + VexAirNav.cz(i) * 2 + 1.0);
      }
   }
}
