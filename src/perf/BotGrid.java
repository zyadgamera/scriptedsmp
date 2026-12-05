package vexbot.perf;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import net.minecraft.class_1297;
import net.minecraft.class_1301;
import net.minecraft.class_1657;
import net.minecraft.class_1937;
import net.minecraft.class_238;
import net.minecraft.class_3218;
import vexbot.fakeplayer.bot.BotPlayer;

public final class BotGrid {
   private static final Map<class_1937, BotGrid.Grid> BY_LEVEL = new WeakHashMap<>();

   private BotGrid() {
   }

   private static long key(int x, int z) {
      return (long)x << 32 ^ z & 4294967295L;
   }

   private static BotGrid.Grid of(class_3218 level) {
      BotGrid.Grid g = BY_LEVEL.computeIfAbsent(level, k -> new BotGrid.Grid());
      long now = level.method_75260();
      if (g.tick != now) {
         g.tick = now;
         ObjectIterator var4 = g.cells.values().iterator();

         while (var4.hasNext()) {
            ArrayList<BotPlayer> c = (ArrayList<BotPlayer>)var4.next();
            c.clear();
            g.spare.add(c);
         }

         g.cells.clear();
         g.humans.clear();
         g.usable = NearbyOthers.crowded(level);
         if (g.usable) {
            for (class_1657 p : level.method_18456()) {
               if (p instanceof BotPlayer b) {
                  b.gridCell = key(floor(b.method_23317()), floor(b.method_23321()));
                  b.gridTick = now;
                  cell(g, b.gridCell).add(b);
               } else {
                  g.humans.add(p);
               }
            }
         }
      }

      return g;
   }

   private static ArrayList<BotPlayer> cell(BotGrid.Grid g, long key) {
      ArrayList<BotPlayer> c = (ArrayList<BotPlayer>)g.cells.get(key);
      if (c == null) {
         c = g.spare.isEmpty() ? new ArrayList<>(4) : g.spare.remove(g.spare.size() - 1);
         g.cells.put(key, c);
      }

      return c;
   }

   private static int floor(double v) {
      int i = (int)v;
      return v < i ? i - 1 : i;
   }

   public static void moved(BotPlayer bot) {
      BotGrid.Grid g = BY_LEVEL.get(bot.method_51469());
      if (g != null && g.usable && bot.gridTick == g.tick) {
         long k = key(floor(bot.method_23317()), floor(bot.method_23321()));
         if (k != bot.gridCell) {
            ArrayList<BotPlayer> old = (ArrayList<BotPlayer>)g.cells.get(bot.gridCell);
            if (old != null) {
               old.remove(bot);
            }

            bot.gridCell = k;
            cell(g, k).add(bot);
         }
      }
   }

   public static List<class_1297> pushable(class_3218 level, class_1297 self, class_238 box) {
      BotGrid.Grid g = of(level);
      if (!g.usable) {
         return null;
      } else {
         List<class_1297> others = NearbyOthers.list(level);
         if (others == null) {
            return null;
         } else {
            Predicate<class_1297> pushes = class_1301.method_5911(self);
            List<class_1297> out = new ArrayList<>(8);
            int x0 = floor(box.field_1323 - 1.01);
            int x1 = floor(box.field_1320 + 1.01);
            int z0 = floor(box.field_1321 - 1.01);
            int z1 = floor(box.field_1324 + 1.01);

            for (int x = x0; x <= x1; x++) {
               for (int z = z0; z <= z1; z++) {
                  ArrayList<BotPlayer> c = (ArrayList<BotPlayer>)g.cells.get(key(x, z));
                  if (c != null) {
                     int i = 0;

                     for (int n = c.size(); i < n; i++) {
                        BotPlayer b = c.get(i);
                        if (b != self && !b.method_31481() && b.method_5829().method_994(box) && pushes.test(b)) {
                           out.add(b);
                        }
                     }
                  }
               }
            }

            int i = 0;

            for (int nx = g.humans.size(); i < nx; i++) {
               class_1657 p = g.humans.get(i);
               if (p != self && !p.method_31481() && p.method_5829().method_994(box) && pushes.test(p)) {
                  out.add(p);
               }
            }

            i = 0;

            for (int nxx = others.size(); i < nxx; i++) {
               class_1297 e = others.get(i);
               if (e != self && !e.method_31481() && e.method_5829().method_994(box) && pushes.test(e)) {
                  out.add(e);
               }
            }

            return out;
         }
      }
   }

   private static final class Grid {
      long tick = Long.MIN_VALUE;
      boolean usable;
      final Long2ObjectOpenHashMap<ArrayList<BotPlayer>> cells = new Long2ObjectOpenHashMap();
      final ArrayList<ArrayList<BotPlayer>> spare = new ArrayList<>();
      final ArrayList<class_1657> humans = new ArrayList<>();
   }
}
