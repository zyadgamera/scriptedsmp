package vexbot.nav;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2680;
import net.minecraft.class_2682;
import net.minecraft.class_3218;
import net.minecraft.class_3481;
import net.minecraft.class_2350.class_2351;
import vexbot.util.BrainLanes;

public final class WanderScan {
   private static final int UP = 12;
   private static final int DOWN = 8;
   private static final int MAX_RADIUS = 64;
   private static final int MAX_OPEN = 400;
   private static final int MAX_INDOOR = 200;
   private static final int MAX_POIS = 120;
   private static final long RESCAN_TICKS = 3600L;
   private static final int ROOF = 6;
   private static final ExecutorService WORKER = BrainLanes.LOW_THREAD;
   private static final Map<String, WanderScan.Result> RESULTS = new ConcurrentHashMap<>();
   private static final Map<String, AtomicBoolean> PENDING = new ConcurrentHashMap<>();
   private static final int MAX_DROP = 3;

   private WanderScan() {
   }

   public static WanderScan.Result get(class_3218 level, class_2338 centre, int radius) {
      int r = Math.min(radius, 64);
      String key = level.method_27983().method_29177() + "@" + centre.method_10263() + "," + centre.method_10264() + "," + centre.method_10260() + "r" + r;
      long now = level.method_8503().method_3780();
      WanderScan.Result res = RESULTS.get(key);
      if (res == null || now - res.builtTick > 3600L) {
         AtomicBoolean busy = PENDING.computeIfAbsent(key, k -> new AtomicBoolean());
         if (busy.compareAndSet(false, true)) {
            int ox = centre.method_10263() - r;
            int oy = centre.method_10264() - 8;
            int oz = centre.method_10260() - r;
            int w = 2 * r + 1;
            int h = 21;
            VexNav.Snapshot snap = VexNav.Snapshot.take(level, ox, oy, oz, w, h);
            WORKER.execute(() -> {
               try {
                  RESULTS.put(key, scan(snap, centre, r, ox, oy, oz, w, h, now));
                  if (RESULTS.size() > 64) {
                     Iterator<String> it = RESULTS.keySet().iterator();
                     it.next();
                     it.remove();
                  }
               } catch (Throwable var16) {
                  vexbot.VexBot.LOGGER.warn("[VexNav] wander scan failed: {}", var16.toString());
               } finally {
                  busy.set(false);
               }
            });
         }
      }

      return res;
   }

   private static WanderScan.Result scan(VexNav.Snapshot s, class_2338 c, int r, int ox, int oy, int oz, int w, int h, long tick) {
      List<class_2338> open = new ArrayList<>();
      List<class_2338> indoor = new ArrayList<>();
      List<WanderScan.Poi> pois = new ArrayList<>();
      boolean[] d = new boolean[1];
      boolean[] reach = reachable(s, c, ox, oy, oz, w, h);
      long r2 = (long)r * r;

      for (int x = ox; x < ox + w; x++) {
         for (int z = oz; z < oz + w; z++) {
            long dx = x - c.method_10263();
            long dz = z - c.method_10260();
            if (dx * dx + dz * dz <= r2) {
               for (int y = oy + 1; y < oy + h - 2; y++) {
                  class_2680 st = s.stateAt(x, y, z);
                  if (st != null) {
                     String kind = poiKind(st);
                     if (kind != null) {
                        class_2338 stand = standNextTo(s, x, y, z, reach, ox, oy, oz, w, h);
                        if (stand != null) {
                           pois.add(new WanderScan.Poi(stand, new class_2338(x, y, z), kind));
                        }
                     } else if (reached(reach, x, y, z, ox, oy, oz, w, h) && standable(s, x, y, z, d) && !nearHazard(s, x, y, z, d)) {
                        if (roofed(s, x, y, z, d)) {
                           indoor.add(new class_2338(x, y, z));
                        } else {
                           open.add(new class_2338(x, y, z));
                        }
                     }
                  }
               }
            }
         }
      }

      Random rng = new Random(c.hashCode());
      return new WanderScan.Result(sample(open, 400, rng), sample(indoor, 200, rng), sample(pois, 120, rng), tick);
   }

   private static <T> List<T> sample(List<T> all, int max, Random rng) {
      if (all.size() > max) {
         Collections.shuffle(all, rng);
         all = all.subList(0, max);
      }

      return List.copyOf(all);
   }

   private static String poiKind(class_2680 st) {
      if (st.method_26164(class_3481.field_16443)) {
         return "bed";
      } else if (st.method_27852(class_2246.field_9980)
         || st.method_27852(class_2246.field_16329)
         || st.method_27852(class_2246.field_16336)
         || st.method_27852(class_2246.field_16331)
         || st.method_27852(class_2246.field_10083)
         || st.method_27852(class_2246.field_16335)
         || st.method_27852(class_2246.field_16337)
         || st.method_27852(class_2246.field_16330)
         || st.method_27852(class_2246.field_10485)
         || st.method_26164(class_3481.field_15486)
         || st.method_27852(class_2246.field_10333)) {
         return "workstation";
      } else if (st.method_27852(class_2246.field_10181) || st.method_27852(class_2246.field_16334) || st.method_27852(class_2246.field_16333)) {
         return "furnace";
      } else if (st.method_27852(class_2246.field_10034)
         || st.method_27852(class_2246.field_10380)
         || st.method_27852(class_2246.field_16328)
         || st.method_27852(class_2246.field_10443)) {
         return "storage";
      } else if (st.method_27852(class_2246.field_17350) || st.method_27852(class_2246.field_23860)) {
         return "campfire";
      } else {
         return !st.method_27852(class_2246.field_16332) && !st.method_27852(class_2246.field_10223) && !st.method_27852(class_2246.field_10179) ? null : "fun";
      }
   }

   private static boolean standable(VexNav.Snapshot s, int x, int y, int z, boolean[] d) {
      if (s.classAt(x, y, z, d) == 0 && s.classAt(x, y + 1, z, d) == 0 && s.classAt(x, y - 1, z, d) == 1) {
         class_2680 floor = s.stateAt(x, y - 1, z);
         return floor != null
            && poiKind(floor) == null
            && floor.method_26220(class_2682.field_12294, class_2338.field_10980).method_1105(class_2351.field_11052) >= 0.9;
      } else {
         return false;
      }
   }

   private static boolean nearHazard(VexNav.Snapshot s, int x, int y, int z, boolean[] d) {
      for (int dx = -1; dx <= 1; dx++) {
         for (int dz = -1; dz <= 1; dz++) {
            for (int dy = 0; dy <= 1; dy++) {
               byte k = s.classAt(x + dx, y + dy, z + dz, d);
               if (k == 5 || k == 6 || k == 3) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   private static boolean roofed(VexNav.Snapshot s, int x, int y, int z, boolean[] d) {
      for (int up = 2; up <= 6; up++) {
         byte k = s.classAt(x, y + up, z, d);
         if (k == 1 || k == 2) {
            return true;
         }
      }

      return false;
   }

   private static class_2338 standNextTo(VexNav.Snapshot s, int x, int y, int z, boolean[] reach, int ox, int oy, int oz, int w, int h) {
      boolean[] d = new boolean[1];
      int[][] dirs = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

      for (int dy = 0; dy >= -1; dy--) {
         for (int[] o : dirs) {
            int sx = x + o[0];
            int sy = y + dy;
            int sz = z + o[1];
            if (reached(reach, sx, sy, sz, ox, oy, oz, w, h) && standable(s, sx, sy, sz, d) && !nearHazard(s, sx, sy, sz, d)) {
               return new class_2338(sx, sy, sz);
            }
         }
      }

      return null;
   }

   private static boolean reached(boolean[] reach, int x, int y, int z, int ox, int oy, int oz, int w, int h) {
      if (reach == null) {
         return true;
      } else {
         int lx = x - ox;
         int ly = y - oy;
         int lz = z - oz;
         return lx >= 0 && lz >= 0 && ly >= 0 && lx < w && lz < w && ly < h && reach[(ly * w + lz) * w + lx];
      }
   }

   private static boolean holds(VexNav.Snapshot s, int x, int y, int z, boolean[] d) {
      byte feet = s.classAt(x, y, z, d);
      byte head = s.classAt(x, y + 1, z, d);
      if (VexNav.passable(feet) && VexNav.passable(head)) {
         byte floor = s.classAt(x, y - 1, z, d);
         return floor == 1 || floor == 4 || feet == 3 || feet == 4;
      } else {
         return false;
      }
   }

   private static boolean[] reachable(VexNav.Snapshot s, class_2338 c, int ox, int oy, int oz, int w, int h) {
      boolean[] d = new boolean[1];
      int seedY = Integer.MIN_VALUE;

      for (int y = Math.min(c.method_10264() + 2, oy + h - 2); y >= Math.max(c.method_10264() - 4, oy + 1); y--) {
         if (holds(s, c.method_10263(), y, c.method_10260(), d)) {
            seedY = y;
            break;
         }
      }

      if (seedY == Integer.MIN_VALUE) {
         return null;
      } else {
         boolean[] seen = new boolean[w * w * h];
         VexNav.IntQueue q = new VexNav.IntQueue();
         int seed = ((seedY - oy) * w + (c.method_10260() - oz)) * w + (c.method_10263() - ox);
         seen[seed] = true;
         q.add(seed);
         int[][] dirs = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

         while (!q.isEmpty()) {
            int v = q.poll();
            int lx = v % w;
            int lz = v / w % w;
            int ly = v / (w * w);
            int x = lx + ox;
            int yx = ly + oy;
            int z = lz + oz;

            for (int[] o : dirs) {
               int nx = x + o[0];
               int nz = z + o[1];
               if (nx >= ox && nz >= oz && nx < ox + w && nz < oz + w) {
                  if (holds(s, nx, yx, nz, d)) {
                     visit(seen, q, nx, yx, nz, ox, oy, oz, w, h);
                  } else {
                     if (yx + 2 < oy + h && holds(s, nx, yx + 1, nz, d) && VexNav.passable(s.classAt(x, yx + 2, z, d))) {
                        visit(seen, q, nx, yx + 1, nz, ox, oy, oz, w, h);
                     }

                     if (VexNav.passable(s.classAt(nx, yx, nz, d)) && VexNav.passable(s.classAt(nx, yx + 1, nz, d))) {
                        for (int k = 1; k <= 3 && yx - k > oy && VexNav.passable(s.classAt(nx, yx - k, nz, d)); k++) {
                           if (holds(s, nx, yx - k, nz, d)) {
                              visit(seen, q, nx, yx - k, nz, ox, oy, oz, w, h);
                              break;
                           }
                        }
                     }
                  }
               }
            }

            byte here = s.classAt(x, yx, z, d);
            if (here == 4 || here == 3) {
               if (yx + 2 < oy + h && holds(s, x, yx + 1, z, d)) {
                  visit(seen, q, x, yx + 1, z, ox, oy, oz, w, h);
               }

               if (yx - 1 > oy && holds(s, x, yx - 1, z, d)) {
                  visit(seen, q, x, yx - 1, z, ox, oy, oz, w, h);
               }
            }
         }

         return seen;
      }
   }

   private static void visit(boolean[] seen, VexNav.IntQueue q, int x, int y, int z, int ox, int oy, int oz, int w, int h) {
      int ly = y - oy;
      if (ly >= 1 && ly + 1 < h) {
         int i = (ly * w + (z - oz)) * w + (x - ox);
         if (!seen[i]) {
            seen[i] = true;
            q.add(i);
         }
      }
   }

   public record Poi(class_2338 stand, class_2338 look, String kind) {
   }

   public static final class Result {
      public final List<class_2338> open;
      public final List<class_2338> indoor;
      public final List<WanderScan.Poi> pois;
      final long builtTick;

      Result(List<class_2338> open, List<class_2338> indoor, List<WanderScan.Poi> pois, long tick) {
         this.open = open;
         this.indoor = indoor;
         this.pois = pois;
         this.builtTick = tick;
      }
   }
}
