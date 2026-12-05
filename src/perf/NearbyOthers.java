package vexbot.perf;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.class_1297;
import net.minecraft.class_1657;
import net.minecraft.class_1937;
import net.minecraft.class_238;
import net.minecraft.class_259;
import net.minecraft.class_265;
import net.minecraft.class_3218;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class NearbyOthers {
   private static final Logger LOGGER = LoggerFactory.getLogger("VexBot-Perf");
   private static final int MIN_PLAYERS = 64;
   private static final int MAX_OTHERS = 256;
   public static final boolean VERIFY = Boolean.getBoolean("vexbot.entverify");
   private static final AtomicLong CHECKS = new AtomicLong();
   private static final AtomicLong BAD = new AtomicLong();
   private static final AtomicLong FAST = new AtomicLong();
   private static final Map<class_1937, NearbyOthers.Others> BY_LEVEL = new WeakHashMap<>();

   private NearbyOthers() {
   }

   private static List<class_1297> of(class_3218 level) {
      NearbyOthers.Others o = BY_LEVEL.computeIfAbsent(level, k -> new NearbyOthers.Others());
      long now = level.method_75260();
      if (o.tick != now) {
         o.tick = now;
         o.list.clear();
         o.usable = level.method_18456().size() >= 64;
         if (o.usable) {
            for (class_1297 e : level.method_27909()) {
               if (!(e instanceof class_1657)) {
                  if (o.list.size() >= 256) {
                     o.usable = false;
                     break;
                  }

                  o.list.add(e);
               }
            }
         }
      }

      return o.usable ? o.list : null;
   }

   public static void loaded(class_1297 e, class_1937 level) {
      if (!(e instanceof class_1657)) {
         NearbyOthers.Others o = BY_LEVEL.get(level);
         if (o != null && o.usable && o.tick == level.method_75260()) {
            if (o.list.size() >= 256) {
               o.usable = false;
            } else {
               o.list.add(e);
            }
         }
      }
   }

   static boolean crowded(class_3218 level) {
      return of(level) != null;
   }

   static List<class_1297> list(class_3218 level) {
      return of(level);
   }

   public static void checkPush(class_1297 self, List<class_1297> game, List<class_1297> fast) {
      report("push", self, game.size() == fast.size() && fast.containsAll(game), game.size(), fast.size());
   }

   public static List<class_1297> touching(class_3218 level, class_1297 self, class_238 box) {
      List<class_1297> others = of(level);
      if (others == null) {
         return null;
      } else {
         List<class_1297> out = new ArrayList<>(2);
         int i = 0;

         for (int n = others.size(); i < n; i++) {
            class_1297 e = others.get(i);
            if (e != self && !e.method_31481() && !e.method_7325() && e.method_5829().method_994(box)) {
               out.add(e);
            }
         }

         if (VERIFY) {
            FAST.incrementAndGet();
         }

         return out;
      }
   }

   public static List<class_265> collisions(class_3218 level, class_1297 self, class_238 box) {
      List<class_1297> others = of(level);
      if (others == null) {
         return null;
      } else if (box.method_995() < 1.0E-7) {
         return List.of();
      } else {
         class_238 grown = box.method_1014(1.0E-7);
         List<class_265> out = null;
         int i = 0;

         for (int n = others.size(); i < n; i++) {
            class_1297 e = others.get(i);
            if (e != self && !e.method_31481() && !e.method_7325() && e.method_5829().method_994(grown) && self.method_30949(e)) {
               if (out == null) {
                  out = new ArrayList<>(2);
               }

               out.add(class_259.method_1078(e.method_5829()));
            }
         }

         if (VERIFY) {
            FAST.incrementAndGet();
         }

         return out == null ? List.of() : out;
      }
   }

   public static void checkTouch(class_1297 self, List<class_1297> game, List<class_1297> fast) {
      int gameOthers = 0;
      boolean same = true;

      for (class_1297 e : game) {
         if (!(e instanceof class_1657)) {
            gameOthers++;
            if (!fast.contains(e)) {
               same = false;
            }
         }
      }

      report("touch", self, same && gameOthers == fast.size(), gameOthers, fast.size());
   }

   public static void checkCollisions(class_1297 self, List<class_265> game, List<class_265> fast) {
      report("collide", self, game.size() == fast.size(), game.size(), fast.size());
   }

   private static void report(String what, class_1297 self, boolean same, int game, int fast) {
      long n = CHECKS.incrementAndGet();
      if (!same && BAD.incrementAndGet() <= 50L) {
         LOGGER.warn("[EntVerify] MISMATCH {} for {}: the game found {}, the shortcut {}", new Object[]{what, self.method_5820(), game, fast});
      }

      if ((n & 1048575L) == 0L) {
         LOGGER.info(verifyLine());
      }
   }

   public static String verifyLine() {
      return "[EntVerify] lookups checked=" + CHECKS.get() + " mismatches=" + BAD.get();
   }

   public static void onServerStopping(MinecraftServer server) {
      if (VERIFY) {
         LOGGER.info(verifyLine());
      }
   }

   private static final class Others {
      long tick = Long.MIN_VALUE;
      boolean usable;
      final ArrayList<class_1297> list = new ArrayList<>();
   }
}
