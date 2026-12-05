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
import net.minecraft.class_2231;
import net.minecraft.class_2246;
import net.minecraft.class_2248;
import net.minecraft.class_2269;
import net.minecraft.class_2323;
import net.minecraft.class_2338;
import net.minecraft.class_2349;
import net.minecraft.class_2401;
import net.minecraft.class_243;
import net.minecraft.class_265;
import net.minecraft.class_2680;
import net.minecraft.class_2682;
import net.minecraft.class_2818;
import net.minecraft.class_2826;
import net.minecraft.class_2841;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3481;
import net.minecraft.class_3486;
import net.minecraft.class_2350.class_2351;
import vexbot.platform.Internals;
import vexbot.util.VexLog;

public final class VexNav {
   public static final int RADIUS = 40;
   public static final int REACH = 74;
   private static final int LOW_HALF = 16;
   private static final int TALL_HALF = 48;
   private static final int W = 81;
   private static final int WW = 6561;
   private static final int C_WALK = 10;
   private static final int C_DIAG = 14;
   private static final int C_STEP_UP = 16;
   private static final int C_DROP_BASE = 10;
   private static final int C_DROP_PER = 3;
   private static final int C_WATER = 22;
   private static final int C_CLIMB = 16;
   private static final int C_CLIMB_DOWN = 6;
   private static final int C_SLOW = 70;
   private static final int C_JUMP = 30;
   private static final int MAX_GAP = 3;
   private static final int C_JUMP_DEADLY = 400;
   private static final int C_JUMP_LONG = 60;
   private static final int C_SUBMERGED = 14;
   private static final int C_DOOR = 8;
   private static final int MAX_DROP = 5;
   private static final int SAFE_DROP = 3;
   private static final int C_DROP_HURT = 15;
   private static final int INF = Integer.MAX_VALUE;
   private static final int MAX_AGE_TICKS = 40;
   private static final int MIN_REBUILD_TICKS = 6;
   private static final double GOAL_MOVE = 1.5;
   private static final int LOOKAHEAD = 4;
   private static final double CENTRE_SLACK = 0.18;
   static final byte AIR = 0;
   static final byte SOLID = 1;
   static final byte TALL = 2;
   static final byte WATER = 3;
   static final byte CLIMB = 4;
   static final byte SLOW = 5;
   static final byte HAZARD = 6;
   static final byte DOOR = 7;
   private static final byte IRON = 8;
   private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "VexNav");
      t.setDaemon(true);
      t.setPriority(4);
      return t;
   });
   private static final Map<class_2680, Byte> CLASS = new ConcurrentHashMap<>();
   private static final List<VexNav.Field> FIELDS = new CopyOnWriteArrayList<>();
   private static final int MAX_FIELDS = 48;
   private static final Map<String, AtomicBoolean> PENDING = new ConcurrentHashMap<>();
   private static final Map<String, Long> LAST_REQUEST = new ConcurrentHashMap<>();
   private static final int SMOOTH_CELLS = 12;
   private static final double SMOOTH_STEP = 0.25;
   private static final double BODY = 0.35;
   private static final int[] DX = new int[]{1, -1, 0, 0, 1, 1, -1, -1};
   private static final int[] DZ = new int[]{0, 0, 1, -1, 1, -1, 1, -1};

   private VexNav() {
   }

   public static class_243 waypoint(class_3222 bot, class_243 goal) {
      class_3218 now = bot.method_51469();
      if (!(now instanceof class_3218)) {
         return null;
      } else {
         long var18 = now.method_8503().method_3780();
         class_2338 goalCell = class_2338.method_49638(goal);
         class_2338 botCell = bot.method_24515();
         VexNav.Field f = best(now, goalCell, botCell);
         if (f == null || var18 - f.builtTick > 40L || f.goal.method_10262(goalCell) > 2.25) {
            request(now, goalCell, botCell, var18);
         }

         if (f == null) {
            return null;
         } else {
            f.lastUsedTick = var18;
            int cur = standIndex(f, bot);
            if (cur >= 0 && f.dist[cur] != Integer.MAX_VALUE) {
               int first = f.next[cur];
               if (first < 0) {
                  return null;
               } else {
                  int sdx = cx(first) - cx(cur);
                  int sdz = cz(first) - cz(cur);
                  if (sdx == 0 && sdz == 0 && cy(first) > cy(cur)) {
                     int x = cx(cur);
                     int y = cy(cur);
                     int z = cz(cur);

                     for (int d = 0; d < 4; d++) {
                        int nx = x + DX[d];
                        int nz = z + DZ[d];
                        if (nx >= 0 && nz >= 0 && nx < 81 && nz < 81 && f.cls[index(nx, y, nz)] == 1) {
                           return new class_243(f.ox + x + 0.5 + DX[d] * 0.9, f.oy + y + 1, f.oz + z + 0.5 + DZ[d] * 0.9);
                        }
                     }
                  }

                  if ((sdx == 0 || sdz == 0) && narrow(f, first, sdx, sdz)) {
                     double off = sdx == 0 ? bot.method_23317() - (f.ox + cx(cur) + 0.5) : bot.method_23321() - (f.oz + cz(cur) + 0.5);
                     if (Math.abs(off) > 0.18) {
                        return new class_243(f.ox + cx(cur) + 0.5 + Integer.signum(sdx) * 0.5, f.oy + cy(cur), f.oz + cz(cur) + 0.5 + Integer.signum(sdz) * 0.5);
                     }
                  }

                  int c = first;
                  int run = 1;

                  for (int i = 1; i < 4; i++) {
                     int n = f.next[c];
                     if (n < 0 || cx(n) - cx(c) != sdx || cz(n) - cz(c) != sdz || cy(n) != cy(c)) {
                        break;
                     }

                     c = n;
                     run++;
                  }

                  c = pullString(f, bot, cur, c, run);
                  return new class_243(f.ox + cx(c) + 0.5, f.oy + cy(c), f.oz + cz(c) + 0.5);
               }
            } else {
               return null;
            }
         }
      }
   }

   private static int pullString(VexNav.Field f, class_3222 bot, int cur, int fallback, int run) {
      int best = fallback;
      int c = cur;
      int y = cy(cur);
      double bx = bot.method_23317() - f.ox;
      double bz = bot.method_23321() - f.oz;

      for (int i = 1; i <= 12; i++) {
         int n = f.next[c];
         if (n < 0 || cy(n) != y || Math.abs(cx(n) - cx(c)) > 1 || Math.abs(cz(n) - cz(c)) > 1 || !plainFloor(f.cls, cx(n), y, cz(n))) {
            break;
         }

         c = n;
         if (i > run) {
            if (!walkLine(f.cls, bx, bz, cx(n) + 0.5, cz(n) + 0.5, y)) {
               break;
            }

            best = n;
         }
      }

      return best;
   }

   private static boolean plainFloor(byte[] cls, int x, int y, int z) {
      int H = cls.length / 6561;
      return x >= 0 && z >= 0 && x < 81 && z < 81 && y >= 1 && y + 1 < H
         ? cls[index(x, y, z)] == 0 && cls[index(x, y + 1, z)] == 0 && cls[index(x, y - 1, z)] == 1
         : false;
   }

   private static boolean walkLine(byte[] cls, double x0, double z0, double x1, double z1, int y) {
      double dx = x1 - x0;
      double dz = z1 - z0;
      double len = Math.sqrt(dx * dx + dz * dz);
      int steps = (int)Math.ceil(len / 0.25);

      for (int i = 1; i <= steps; i++) {
         double px = x0 + dx * i / steps;
         double pz = z0 + dz * i / steps;

         for (int ix = (int)Math.floor(px - 0.35); ix <= (int)Math.floor(px + 0.35); ix++) {
            for (int iz = (int)Math.floor(pz - 0.35); iz <= (int)Math.floor(pz + 0.35); iz++) {
               if (!plainFloor(cls, ix, y, iz)) {
                  return false;
               }
            }
         }
      }

      return true;
   }

   private static boolean narrow(VexNav.Field f, int cell, int sdx, int sdz) {
      int px = sdz != 0 ? 1 : 0;
      int pz = sdx != 0 ? 1 : 0;
      int x = cx(cell);
      int y = cy(cell);
      int z = cz(cell);
      return !plainFloor(f.cls, x + px, y, z + pz) || !plainFloor(f.cls, x - px, y, z - pz);
   }

   public static boolean onRoute(class_3222 bot, class_243 goal) {
      class_3218 f = bot.method_51469();
      if (!(f instanceof class_3218)) {
         return false;
      } else {
         VexNav.Field fx = best(f, class_2338.method_49638(goal), bot.method_24515());
         return fx != null && standIndex(fx, bot) >= 0;
      }
   }

   public static boolean noRoute(class_3222 bot, class_243 goal) {
      class_3218 goalCell = bot.method_51469();
      if (!(goalCell instanceof class_3218)) {
         return false;
      } else {
         class_2338 var6 = class_2338.method_49638(goal);
         VexNav.Field f = best(goalCell, var6, bot.method_24515());
         if (f != null && goalCell.method_8503().method_3780() - f.builtTick <= 80L) {
            class_2338 p = bot.method_24515();
            return f.index(p.method_10263(), p.method_10264(), p.method_10260()) >= 0 && standIndex(f, bot) < 0;
         } else {
            return false;
         }
      }
   }

   public static int jumpGap(int j) {
      return j >> 4;
   }

   public static int jumpSteps(int j) {
      return j & 15;
   }

   public static int nextJump(class_3222 bot, class_243 goal) {
      class_3218 f = bot.method_51469();
      if (!(f instanceof class_3218)) {
         return 0;
      } else {
         VexNav.Field fx = best(f, class_2338.method_49638(goal), bot.method_24515());
         if (fx == null) {
            return 0;
         } else {
            int c = standIndex(fx, bot);

            for (int i = 0; i < 6 && c >= 0; i++) {
               int n = fx.next[c];
               if (n < 0) {
                  return 0;
               }

               int span = Math.abs(cx(n) - cx(c)) + Math.abs(cz(n) - cz(c));
               if (span > 1 && (cx(n) == cx(c) || cz(n) == cz(c))) {
                  return (span - 1) * 16 + i;
               }

               c = n;
            }

            return 0;
         }
      }
   }

   private static int cx(int i) {
      return i % 81;
   }

   private static int cz(int i) {
      return i / 81 % 81;
   }

   private static int cy(int i) {
      return i / 6561;
   }

   private static int standIndex(VexNav.Field f, class_3222 bot) {
      double fy = bot.method_23318() + 0.5;
      int i = standIndex(f, class_2338.method_49637(bot.method_23317(), fy, bot.method_23321()));
      if (i >= 0) {
         return i;
      } else {
         for (int c = 0; c < 4; c++) {
            class_2338 p = class_2338.method_49637(bot.method_23317() + ((c & 1) == 0 ? -0.29 : 0.29), fy, bot.method_23321() + ((c & 2) == 0 ? -0.29 : 0.29));
            i = standIndex(f, p);
            if (i >= 0) {
               return i;
            }
         }

         class_2338 b = class_2338.method_49637(bot.method_23317(), fy, bot.method_23321());

         for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
               int j = f.index(b.method_10263() + dx, b.method_10264(), b.method_10260() + dz);
               if (j >= 0 && f.dist[j] != Integer.MAX_VALUE) {
                  return j;
               }
            }
         }

         return -1;
      }
   }

   private static int standIndex(VexNav.Field f, class_2338 p) {
      for (int d = 0; d <= 4; d++) {
         int i = f.index(p.method_10263(), p.method_10264() - d, p.method_10260());
         if (i >= 0 && f.dist[i] != Integer.MAX_VALUE) {
            return i;
         }
      }

      return -1;
   }

   private static VexNav.Field best(class_3218 level, class_2338 goal, class_2338 bot) {
      VexNav.Field best = null;
      double bestD = 16.0;

      for (VexNav.Field f : FIELDS) {
         if (f.level == level && f.index(bot.method_10263(), bot.method_10264(), bot.method_10260()) >= 0) {
            double d = f.goal.method_10262(goal);
            if (d <= bestD && (best == null || d < bestD || f.builtTick > best.builtTick)) {
               best = f;
               bestD = d;
            }
         }
      }

      return best;
   }

   private static int[] boxOrigin(class_2338 goal, class_2338 from) {
      int ox = Math.abs(from.method_10263() - goal.method_10263()) <= 36 ? goal.method_10263() - 40 : (goal.method_10263() + from.method_10263()) / 2 - 40;
      int oz = Math.abs(from.method_10260() - goal.method_10260()) <= 36 ? goal.method_10260() - 40 : (goal.method_10260() + from.method_10260()) / 2 - 40;
      int dy = Math.abs(from.method_10264() - goal.method_10264());
      int half = dy <= 12 ? 16 : 48;
      int oy = dy <= half - 4 ? goal.method_10264() - half : (goal.method_10264() + from.method_10264()) / 2 - half;
      return new int[]{ox, oy, oz, 2 * half + 1};
   }

   private static void request(class_3218 level, class_2338 goal, class_2338 from, long now) {
      int[] o = boxOrigin(goal, from);
      String key = level.method_27983().method_29177()
         + "@"
         + (goal.method_10263() >> 1)
         + ","
         + (goal.method_10264() >> 1)
         + ","
         + (goal.method_10260() >> 1)
         + "/"
         + (o[0] >> 3)
         + ","
         + (o[1] >> 3)
         + ","
         + (o[2] >> 3)
         + "h"
         + o[3];
      Long last = LAST_REQUEST.get(key);
      if (last == null || now - last >= 6L) {
         AtomicBoolean busy = PENDING.computeIfAbsent(key, k -> new AtomicBoolean());
         if (busy.compareAndSet(false, true)) {
            LAST_REQUEST.put(key, now);
            VexNav.Snapshot snap = VexNav.Snapshot.take(level, o[0], o[1], o[2], 81, o[3]);
            int boxH = o[3];
            WORKER.execute(
               () -> {
                  try {
                     long t0 = System.nanoTime();
                     VexNav.Field f = build(level, snap, goal, now, boxH);
                     if (f != null) {
                        publish(f, now);
                     }

                     VexLog.detail(
                        vexbot.VexBot.LOGGER, "[VexNav] field for {} built in {} ms off-thread", goal.method_23854(), (System.nanoTime() - t0) / 1000000L
                     );
                  } catch (Throwable var13) {
                     vexbot.VexBot.LOGGER.warn("[VexNav] field build failed: {}", var13.toString());
                  } finally {
                     busy.set(false);
                  }
               }
            );
         }
      }
   }

   private static void publish(VexNav.Field f, long now) {
      FIELDS.add(f);
      List<VexNav.Field> drop = new ArrayList<>();

      for (VexNav.Field o : FIELDS) {
         if (o != f) {
            boolean superseded = o.level == f.level && o.goal.method_10262(f.goal) <= 1.0 && o.builtTick <= f.builtTick;
            if (superseded || now - o.lastUsedTick > 200L) {
               drop.add(o);
            }
         }
      }

      FIELDS.removeAll(drop);

      while (FIELDS.size() > 48) {
         FIELDS.remove(0);
      }
   }

   public static void clear() {
      FIELDS.clear();
      PENDING.clear();
      LAST_REQUEST.clear();
   }

   static byte classify(class_2680 s) {
      Byte cached = CLASS.get(s);
      if (cached != null) {
         return cached;
      } else {
         byte c;
         if (s.method_26215()) {
            c = 0;
         } else if (s.method_27852(class_2246.field_10164)
            || s.method_27852(class_2246.field_10036)
            || s.method_27852(class_2246.field_22089)
            || s.method_27852(class_2246.field_10092)
            || s.method_27852(class_2246.field_10029)
            || s.method_27852(class_2246.field_10606)
            || s.method_27852(class_2246.field_17350)
            || s.method_27852(class_2246.field_23860)
            || s.method_27852(class_2246.field_16999)
            || s.method_27852(class_2246.field_27879)
            || s.method_26164(class_3481.field_15463)) {
            c = 6;
         } else if (s.method_27852(class_2246.field_10343)) {
            c = 5;
         } else if (s.method_26204() instanceof class_2323 d && d.method_51169().comp_1471() || s.method_26204() instanceof class_2349) {
            c = 7;
         } else if (s.method_26204() instanceof class_2323) {
            c = 8;
         } else if (s.method_26164(class_3481.field_22414)) {
            c = 4;
         } else if (!s.method_26227().method_15769()
            && s.method_26227().method_15767(class_3486.field_15517)
            && s.method_26220(class_2682.field_12294, class_2338.field_10980).method_1110()) {
            c = 3;
         } else {
            class_265 shape = s.method_26220(class_2682.field_12294, class_2338.field_10980);
            if (shape.method_1110()) {
               c = 0;
            } else {
               c = (byte)(shape.method_1105(class_2351.field_11052) > 1.0 ? 2 : 1);
            }
         }

         CLASS.put(s, c);
         return c;
      }
   }

   private static boolean ironOpens(VexNav.Snapshot s, int x, int y, int z) {
      for (int dx = -2; dx <= 2; dx++) {
         for (int dz = -2; dz <= 2; dz++) {
            for (int dy = -2; dy <= 2; dy++) {
               class_2680 st = s.stateAt(x + dx, y + dy, z + dz);
               if (st != null) {
                  class_2248 b = st.method_26204();
                  if (b instanceof class_2269 || b instanceof class_2401) {
                     return true;
                  }

                  if (b instanceof class_2231 && Math.abs(dx) + Math.abs(dz) == 1 && dy <= 0 && dy >= -1) {
                     return true;
                  }
               }
            }
         }
      }

      return false;
   }

   static boolean passable(byte c) {
      return c == 0 || c == 3 || c == 4 || c == 5 || c == 7;
   }

   private static VexNav.Field build(class_3218 level, VexNav.Snapshot s, class_2338 goal, long tick, int H) {
      int SIZE = 6561 * H;
      byte[] cls = new byte[SIZE];
      boolean[] dummy = new boolean[1];

      for (int ly = 0; ly < H; ly++) {
         for (int lz = 0; lz < 81; lz++) {
            for (int lx = 0; lx < 81; lx++) {
               cls[(ly * 81 + lz) * 81 + lx] = s.classAt(s.ox + lx, s.oy + ly, s.oz + lz, dummy);
            }
         }
      }

      for (int i = 0; i < SIZE; i++) {
         if (cls[i] == 8) {
            cls[i] = (byte)(ironOpens(s, s.ox + cx(i), s.oy + cy(i), s.oz + cz(i)) ? 7 : 1);
         }
      }

      int[] dist = new int[SIZE];
      int[] next = new int[SIZE];
      Arrays.fill(dist, Integer.MAX_VALUE);
      Arrays.fill(next, -1);
      int gx = goal.method_10263() - s.ox;
      int gz = goal.method_10260() - s.oz;
      int gy = -1;
      if (gx >= 0 && gz >= 0 && gx < 81 && gz < 81) {
         for (int d = 0; d <= 4; d++) {
            int y = goal.method_10264() - s.oy - d;
            if (y >= 1 && y + 1 < H && standable(cls, gx, y, gz)) {
               gy = y;
               break;
            }
         }

         if (gy < 0) {
            return null;
         } else {
            int BUCKETS = 2048;
            VexNav.IntQueue[] q = new VexNav.IntQueue[2048];

            for (int ix = 0; ix < 2048; ix++) {
               q[ix] = new VexNav.IntQueue();
            }

            int start = (gy * 81 + gz) * 81 + gx;
            dist[start] = 0;
            q[0].add(start);
            int curD = 0;
            int live = 1;

            while (live > 0) {
               VexNav.IntQueue b = q[curD % 2048];
               if (b.isEmpty()) {
                  curD++;
               } else {
                  int v = b.poll();
                  live--;
                  if (dist[v] == curD) {
                     int vx = v % 81;
                     int vz = v / 81 % 81;
                     int vy = v / 6561;

                     for (int dir = 0; dir < 8; dir++) {
                        int dx = DX[dir];
                        int dz = DZ[dir];
                        boolean diag = dx != 0 && dz != 0;
                        int ux = vx + dx;
                        int uz = vz + dz;
                        if (ux >= 0
                           && uz >= 0
                           && ux < 81
                           && uz < 81
                           && (!diag || bodyClear(cls, vx, vy, uz) && bodyClear(cls, ux, vy, vz) && standable(cls, vx, vy, uz) && standable(cls, ux, vy, vz))) {
                           int base = diag ? 14 : 10;
                           if (standable(cls, ux, vy, uz)) {
                              live += relax(dist, next, q, v, index(ux, vy, uz), curD + base + cellCost(cls, ux, vy, uz));
                           }

                           if (!diag && vy - 1 >= 1 && standable(cls, ux, vy - 1, uz) && vy + 1 < H && passable(cls[index(ux, vy + 1, uz)])) {
                              live += relax(dist, next, q, v, index(ux, vy - 1, uz), curD + 16);
                           }

                           for (int k = 1; k <= 5; k++) {
                              int uy = vy + k;
                              if (uy + 1 >= H || !passable(cls[index(vx, uy, vz)]) || !passable(cls[index(vx, uy + 1, vz)])) {
                                 break;
                              }

                              if (standable(cls, ux, uy, uz)) {
                                 live += relax(dist, next, q, v, index(ux, uy, uz), curD + base + 10 + 3 * k + 15 * Math.max(0, k - 3));
                                 break;
                              }
                           }

                           if (!diag) {
                              for (int g = 1; g <= 3; g++) {
                                 int jx = vx + dx * (g + 1);
                                 int jz = vz + dz * (g + 1);
                                 if (jx < 0 || jz < 0 || jx >= 81 || jz >= 81) {
                                    break;
                                 }

                                 for (int rise = -1; rise <= 1; rise++) {
                                    int uyx = vy + rise;
                                    if ((rise >= 0 || g <= 1) && uyx >= 1 && uyx + 2 < H && vy + 2 < H && standable(cls, jx, uyx, jz)) {
                                       int jc = jumpCost(cls, vx, vy, vz, dx, dz, g, Math.max(uyx, vy));
                                       if (jc >= 0) {
                                          live += relax(dist, next, q, v, index(jx, uyx, jz), curD + jc + 10 * (g + 1));
                                       }
                                    }
                                 }
                              }
                           }
                        }
                     }

                     for (int dy = -1; dy <= 1; dy += 2) {
                        int uyx = vy + dy;
                        if (uyx >= 1 && uyx + 1 < H) {
                           byte here = cls[v];
                           byte there = cls[index(vx, uyx, vz)];
                           boolean vertical = here == 4 || there == 4 || here == 3 || there == 3;
                           if (vertical && passable(there) && passable(cls[index(vx, uyx + 1, vz)])) {
                              live += relax(dist, next, q, v, index(vx, uyx, vz), curD + (there == 3 ? 22 : (dy > 0 ? 6 : 16)));
                           }
                        }
                     }
                  }
               }
            }

            return new VexNav.Field(level, s.ox, s.oy, s.oz, goal.method_10062(), dist, next, cls, tick);
         }
      } else {
         return null;
      }
   }

   private static int index(int x, int y, int z) {
      return (y * 81 + z) * 81 + x;
   }

   private static boolean standable(byte[] cls, int x, int y, int z) {
      int H = cls.length / 6561;
      if (y >= 1 && y + 1 < H) {
         byte feet = cls[index(x, y, z)];
         byte head = cls[index(x, y + 1, z)];
         byte floor = cls[index(x, y - 1, z)];
         return passable(feet) && passable(head) ? floor == 1 || feet == 3 || feet == 4 || floor == 4 : false;
      } else {
         return false;
      }
   }

   private static int jumpCost(byte[] cls, int vx, int vy, int vz, int dx, int dz, int g, int y) {
      if (!passable(cls[index(vx, vy + 2, vz)])) {
         return -1;
      } else {
         boolean deadly = false;

         for (int k = 1; k <= g; k++) {
            int x = vx + dx * k;
            int z = vz + dz * k;
            if (!bodyClear(cls, x, y, z) || !passable(cls[index(x, y + 2, z)])) {
               return -1;
            }

            if (standable(cls, x, y, z)) {
               return -1;
            }

            for (int d = 1; d <= 6 && y - d >= 0; d++) {
               byte below = cls[index(x, y - d, z)];
               if (below == 6) {
                  deadly = true;
               }

               if (below != 0) {
                  break;
               }
            }
         }

         return 30 + (g >= 3 ? 60 : 0) + (deadly ? 400 * g : 0);
      }
   }

   private static boolean bodyClear(byte[] cls, int x, int y, int z) {
      int H = cls.length / 6561;
      return y >= 0 && y + 1 < H ? passable(cls[index(x, y, z)]) && passable(cls[index(x, y + 1, z)]) && cls[index(x, y, z)] != 5 : false;
   }

   private static int cellCost(byte[] cls, int x, int y, int z) {
      byte feet = cls[index(x, y, z)];
      byte head = cls[index(x, y + 1, z)];
      if (feet == 5 || head == 5) {
         return 70;
      } else if (feet == 3) {
         return 12 + (head == 3 ? 14 : 0);
      } else {
         return feet != 7 && head != 7 ? 0 : 8;
      }
   }

   private static int relax(int[] dist, int[] next, VexNav.IntQueue[] q, int from, int u, int nd) {
      if (nd >= dist[u]) {
         return 0;
      } else {
         dist[u] = nd;
         next[u] = from;
         q[nd % q.length].add(u);
         return 1;
      }
   }

   static final class Field {
      final class_3218 level;
      final int ox;
      final int oy;
      final int oz;
      final class_2338 goal;
      final int[] dist;
      final int[] next;
      final byte[] cls;
      final long builtTick;
      final int h;
      volatile long lastUsedTick;

      Field(class_3218 level, int ox, int oy, int oz, class_2338 goal, int[] dist, int[] next, byte[] cls, long tick) {
         this.level = level;
         this.ox = ox;
         this.oy = oy;
         this.oz = oz;
         this.goal = goal;
         this.dist = dist;
         this.next = next;
         this.cls = cls;
         this.builtTick = tick;
         this.lastUsedTick = tick;
         this.h = cls.length / 6561;
      }

      int index(int x, int y, int z) {
         int lx = x - this.ox;
         int ly = y - this.oy;
         int lz = z - this.oz;
         return lx >= 0 && ly >= 0 && lz >= 0 && lx < 81 && ly < this.h && lz < 81 ? (ly * 81 + lz) * 81 + lx : -1;
      }
   }

   static final class IntQueue {
      int[] a = new int[64];
      int head;
      int tail;

      boolean isEmpty() {
         return this.head == this.tail;
      }

      void add(int v) {
         if (this.tail == this.a.length) {
            if (this.head > 0) {
               System.arraycopy(this.a, this.head, this.a, 0, this.tail - this.head);
               this.tail = this.tail - this.head;
               this.head = 0;
            } else {
               this.a = Arrays.copyOf(this.a, this.a.length * 2);
            }
         }

         this.a[this.tail++] = v;
      }

      int poll() {
         int v = this.a[this.head++];
         if (this.head == this.tail) {
            this.head = this.tail = 0;
         }

         return v;
      }
   }

   static final class Snapshot {
      final int ox;
      final int oy;
      final int oz;
      final int minSecY;
      final int secsX;
      final int secsY;
      final int secsZ;
      final int scx;
      final int scz;
      final class_2841<class_2680>[][][] secs;

      private Snapshot(int ox, int oy, int oz, int scx, int minSecY, int scz, int sx, int sy, int sz) {
         this.ox = ox;
         this.oy = oy;
         this.oz = oz;
         this.scx = scx;
         this.minSecY = minSecY;
         this.scz = scz;
         this.secsX = sx;
         this.secsY = sy;
         this.secsZ = sz;
         this.secs = new class_2841[sx][sy][sz];
      }

      static VexNav.Snapshot take(class_3218 level, int ox, int oy, int oz, int w, int h) {
         int cx0 = ox >> 4;
         int cx1 = ox + w - 1 >> 4;
         int cz0 = oz >> 4;
         int cz1 = oz + w - 1 >> 4;
         int sy0 = Math.max(level.method_32891(), oy - 1 >> 4);
         int sy1 = Math.min(level.method_31597(), oy + h + 1 >> 4);
         VexNav.Snapshot s = new VexNav.Snapshot(ox, oy, oz, cx0, sy0, cz0, cx1 - cx0 + 1, Math.max(0, sy1 - sy0 + 1), cz1 - cz0 + 1);
         Internals in = Internals.get();

         for (int cx = cx0; cx <= cx1; cx++) {
            for (int cz = cz0; cz <= cz1; cz++) {
               class_2818 chunk = in.fullChunkNow(level, cx, cz);
               if (chunk != null) {
                  class_2826[] arr = chunk.method_12006();

                  for (int sy = sy0; sy <= sy1; sy++) {
                     int idx = level.method_31603(sy);
                     if (idx >= 0 && idx < arr.length) {
                        class_2826 sec = arr[idx];
                        if (sec != null && !sec.method_38292()) {
                           s.secs[cx - cx0][sy - sy0][cz - cz0] = sec.method_12265().method_39957();
                        }
                     }
                  }
               }
            }
         }

         return s;
      }

      class_2680 stateAt(int x, int y, int z) {
         int sx = (x >> 4) - this.scx;
         int sy = (y >> 4) - this.minSecY;
         int sz = (z >> 4) - this.scz;
         if (sx >= 0 && sz >= 0 && sx < this.secsX && sz < this.secsZ && sy >= 0 && sy < this.secsY) {
            class_2841<class_2680> c = this.secs[sx][sy][sz];
            return c == null ? class_2246.field_10124.method_9564() : (class_2680)c.method_12321(x & 15, y & 15, z & 15);
         } else {
            return null;
         }
      }

      byte classAt(int x, int y, int z, boolean[] loadedOut) {
         int sx = (x >> 4) - this.scx;
         int sy = (y >> 4) - this.minSecY;
         int sz = (z >> 4) - this.scz;
         if (sx < 0 || sz < 0 || sx >= this.secsX || sz >= this.secsZ) {
            return 1;
         } else if (sy >= 0 && sy < this.secsY) {
            class_2841<class_2680> c = this.secs[sx][sy][sz];
            return c == null ? 0 : VexNav.classify((class_2680)c.method_12321(x & 15, y & 15, z & 15));
         } else {
            return 0;
         }
      }
   }
}
