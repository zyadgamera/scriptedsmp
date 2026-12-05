package vexbot.bot.ai;

import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.class_1293;
import net.minecraft.class_1294;
import net.minecraft.class_1297;
import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1937;
import net.minecraft.class_243;
import net.minecraft.class_3222;
import net.minecraft.class_3489;
import net.minecraft.class_3532;
import net.minecraft.class_5134;
import net.minecraft.class_7923;
import net.minecraft.class_9334;
import net.minecraft.class_2902.class_2903;
import net.minecraft.server.MinecraftServer;
import vexbot.bot.InventoryWatcher;
import vexbot.team.TeamManager;
import vexbot.util.VexLog;

public final class MaceDiveForecast {
   private static final double SCAN_RANGE = 48.0;
   private static final double MIN_HEIGHT = 1.5;
   private static final double MIN_DY = -4.7;
   private static final double NEAR_SQ = 36.0;
   private static final double SPEAR_HEIGHT = 1.5;
   private static final double REACH = 3.1;
   private static final double SMASH_FALL = 1.5;
   private static final int HORIZON = 40;
   static final boolean VERIFY = Boolean.getBoolean("vexbot.passverify");
   private static final AtomicLong VERIFY_RUNS = new AtomicLong();
   private static final AtomicLong VERIFY_BAD = new AtomicLong();
   private boolean longWay;
   static final boolean DEBUG = Boolean.getBoolean("vexbot.divedebug");
   private static final Map<class_3222, MaceDiveForecast> DEBUG_OF = new WeakHashMap<>();
   private final class_3222 bot;
   private final String botName;
   private final Map<UUID, class_243> lastPos = new HashMap<>();
   private final Map<UUID, class_243> vel = new HashMap<>();
   private final Map<UUID, MaceDiveForecast.Dive> dives = new HashMap<>();
   private long lastTick = Long.MIN_VALUE;
   private MaceDiveForecast.Dive soonest = null;
   private double minDy = 1.5;
   private double botFloor = Double.NaN;
   private UUID reported = null;

   MaceDiveForecast(class_3222 bot, String botName) {
      this.bot = bot;
      this.botName = botName;
      if (DEBUG) {
         DEBUG_OF.put(bot, this);
      }
   }

   private void debugLine() {
      StringBuilder sb = new StringBuilder("[DiveDbg] ms=")
         .append(System.currentTimeMillis())
         .append(" gt=")
         .append(this.bot.method_51469().method_75260())
         .append(" bot=")
         .append(this.botName);
      if (this.soonest == null) {
         sb.append(" none");
      } else {
         class_1657 d = this.soonest.diver();
         class_243 v = this.vel.getOrDefault(d.method_5667(), class_243.field_1353);
         double dx = d.method_23317() - this.bot.method_23317();
         double dz = d.method_23321() - this.bot.method_23321();
         sb.append(" diver=")
            .append(d.method_5820())
            .append(" ticks=")
            .append(this.soonest.ticks())
            .append(
               String.format(
                  Locale.ROOT,
                  " fall=%.2f dmg=%.1f axe=%b dh=%.2f horiz=%.2f dvy=%.3f dfall=%.2f",
                  this.soonest.fall(),
                  this.soonest.damage(),
                  this.soonest.axe(),
                  d.method_23318() - this.bot.method_23318(),
                  Math.sqrt(dx * dx + dz * dz),
                  v.field_1351,
                  d.field_6017
               )
            );
      }

      class_1799 use = this.bot.method_6030();
      sb.append(
         String.format(
            Locale.ROOT,
            " | using=%s used=%d blocking=%b main=%s off=%s hp=%.1f ground=%b y=%.2f",
            this.bot.method_6115() ? name(use) : "-",
            this.bot.method_6115() ? this.bot.method_6048() : 0,
            this.bot.method_6039(),
            name(this.bot.method_6047()),
            name(this.bot.method_6079()),
            this.bot.method_6032() + this.bot.method_6067(),
            this.bot.method_24828(),
            this.bot.method_23318()
         )
      );
      vexbot.VexBot.LOGGER.info(sb.toString());
   }

   private static String name(class_1799 s) {
      return s.method_7960() ? "-" : class_7923.field_41178.method_10221(s.method_7909()).method_12832();
   }

   MaceDiveForecast.Dive soonest() {
      return this.soonest;
   }

   MaceDiveForecast.Dive of(class_1297 diver) {
      return diver == null ? null : this.dives.get(diver.method_5667());
   }

   void update() {
      long now = this.bot.method_51469().method_75260();
      if (now != this.lastTick) {
         if (!MaceDiveForecast.Carriers.any(this.bot.method_51469(), now)) {
            this.lastTick = now;
            this.dives.clear();
            this.soonest = null;
            this.reported = null;
            if (!this.lastPos.isEmpty()) {
               this.lastPos.clear();
               this.vel.clear();
            }
         } else {
            long gap = this.lastTick == Long.MIN_VALUE ? 0L : now - this.lastTick;
            this.lastTick = now;
            if (VERIFY) {
               Map<UUID, class_243> pos0 = new HashMap<>(this.lastPos);
               Map<UUID, class_243> vel0 = new HashMap<>(this.vel);
               this.walk(gap);
               Map<UUID, class_243> pos1 = new HashMap<>(this.lastPos);
               Map<UUID, class_243> vel1 = new HashMap<>(this.vel);
               Map<UUID, MaceDiveForecast.Dive> dives1 = new HashMap<>(this.dives);
               MaceDiveForecast.Dive soonest1 = this.soonest;
               this.lastPos.clear();
               this.lastPos.putAll(pos0);
               this.vel.clear();
               this.vel.putAll(vel0);
               this.longWay = true;

               try {
                  this.walk(gap);
               } finally {
                  this.longWay = false;
               }

               long runs = VERIFY_RUNS.incrementAndGet();
               if ((!pos1.equals(this.lastPos) || !vel1.equals(this.vel) || !dives1.equals(this.dives) || !Objects.equals(soonest1, this.soonest))
                  && VERIFY_BAD.incrementAndGet() <= 50L) {
                  vexbot.VexBot.LOGGER
                     .warn(
                        "[PassVerify] MISMATCH dive forecast of {}: short way {} dives / {} tracked, long way {} / {}",
                        new Object[]{this.botName, dives1.size(), pos1.size(), this.dives.size(), this.lastPos.size()}
                     );
               }

               if ((runs & 1048575L) == 0L) {
                  vexbot.VexBot.LOGGER.info(verifyLine());
               }
            } else {
               this.walk(gap);
            }

            if (this.soonest != null && !this.soonest.diver().method_5667().equals(this.reported)) {
               this.reported = this.soonest.diver().method_5667();
               VexLog.detail(
                  vexbot.VexBot.LOGGER,
                  "[VexBot] '{}' sees {} diving on it: strike in {} ticks, ~{} damage",
                  this.botName,
                  this.soonest.diver().method_5820(),
                  this.soonest.ticks(),
                  String.format("%.1f", this.soonest.damage())
               );
            } else if (this.soonest == null) {
               this.reported = null;
            }

            if (this.lastPos.size() > 128) {
               this.lastPos.clear();
               this.vel.clear();
            }
         }
      }
   }

   public static String verifyLine() {
      return "[PassVerify] dive forecasts="
         + VERIFY_RUNS.get()
         + " mismatches="
         + VERIFY_BAD.get()
         + " | target searches="
         + SwordPvpController.FFA_VERIFY_RUNS.get()
         + " mismatches="
         + SwordPvpController.FFA_VERIFY_BAD.get();
   }

   public static void onServerStopping(MinecraftServer server) {
      if (VERIFY) {
         vexbot.VexBot.LOGGER.info(verifyLine());
      }
   }

   private void walk(long gap) {
      this.dives.clear();
      this.soonest = null;
      class_243 me = this.bot.method_73189();
      double r2 = 2304.0;
      this.minDy = this.bot.method_24828() || this.bot.method_6128() || !(this.bot.field_6017 > 1.0) && !(this.bot.method_18798().field_1351 > 0.45)
         ? 1.5
         : -4.7;
      this.botFloor = Double.NaN;
      boolean tracking = !this.lastPos.isEmpty();
      List<? extends class_1657> players = this.bot.method_51469().method_18456();
      MaceDiveForecast.OffGround air = this.longWay ? null : MaceDiveForecast.OffGround.of(players);
      if (air == null) {
         for (class_1657 p : players) {
            this.visit(p, me, r2, tracking, gap);
         }
      } else {
         int n = air.upCount();
         int[] idx = air.upIdx;
         double[] xs = air.x;
         double[] ys = air.y;
         double[] zs = air.z;
         double mx = this.bot.method_23317();
         double my = me.field_1351;
         double mz = this.bot.method_23321();
         int held = 0;

         for (int k = 0; k < n; k++) {
            int i = idx[k];
            if (this.inWatch(xs[i] - mx, ys[i] - my, zs[i] - mz, r2) && this.visit(air.players[i], me, r2, tracking, gap)) {
               held++;
            }
         }

         if (tracking && held < this.lastPos.size()) {
            Iterator<UUID> it = this.lastPos.keySet().iterator();

            while (it.hasNext()) {
               UUID id = it.next();
               int i = air.byUuid.getInt(id);
               if (i >= 0) {
                  class_1657 p = air.players[i];
                  if (p != this.bot
                     && (
                        p.method_24828()
                           || !this.inWatch(
                              p.method_23317() - this.bot.method_23317(), p.method_23318() - me.field_1351, p.method_23321() - this.bot.method_23321(), r2
                           )
                     )
                     && p.method_5805()
                     && !p.method_7325()
                     && !p.method_68878()) {
                     it.remove();
                     this.vel.remove(id);
                  }
               }
            }
         }
      }
   }

   private boolean inWatch(double dx, double dy, double dz, double r2) {
      return !(dy < this.minDy) && !(dx * dx + dy * dy + dz * dz > r2) ? dy >= 1.5 || dx * dx + dz * dz <= 36.0 : false;
   }

   private boolean visit(class_1657 p, class_243 me, double r2, boolean tracking, long gap) {
      if (p == this.bot) {
         return false;
      } else {
         boolean candidate = !p.method_24828()
            && this.inWatch(p.method_23317() - this.bot.method_23317(), p.method_23318() - me.field_1351, p.method_23321() - this.bot.method_23321(), r2);
         if (!candidate && !tracking) {
            return false;
         } else if (p.method_5805() && !p.method_7325() && !p.method_68878()) {
            UUID id = p.method_5667();
            if (!candidate) {
               if (this.lastPos.remove(id) != null) {
                  this.vel.remove(id);
               }

               return false;
            } else if (Boolean.FALSE.equals(MaceDiveForecast.Carriers.CARRIES.get(id))) {
               if (this.lastPos.remove(id) != null) {
                  this.vel.remove(id);
               }

               return false;
            } else {
               class_243 pos = p.method_73189();
               class_243 prev = this.lastPos.put(id, pos);
               class_243 v = this.vel.getOrDefault(id, class_243.field_1353);
               if (prev == null) {
                  return true;
               } else {
                  if (gap > 0L) {
                     class_243 step = pos.method_1020(prev).method_1021(1.0 / gap);
                     if (step.method_1027() > 36.0) {
                        step = class_243.field_1353;
                     }

                     v = v.method_1021(0.35).method_1019(step.method_1021(0.65));
                     this.vel.put(id, v);
                  }

                  boolean mace = this.longWay ? scanCarries(p, true) : carries(p, true);
                  if (mace || (this.longWay ? scanCarries(p, false) : carries(p, false))) {
                     if (TeamManager.isAlliedWithBot(this.botName, p.method_5820())) {
                        return true;
                     } else {
                        MaceDiveForecast.Dive d = this.simulate(p, pos, v, mace);
                        if (d == null) {
                           return true;
                        } else {
                           this.dives.put(id, d);
                           if (this.soonest == null || d.ticks() < this.soonest.ticks()) {
                              this.soonest = d;
                           }

                           return true;
                        }
                     }
                  } else {
                     return true;
                  }
               }
            }
         } else {
            return false;
         }
      }
   }

   public static void beginAiPass() {
      MaceDiveForecast.OffGround.BY_LIST.clear();
      MaceDiveForecast.OffGround.passThread = Thread.currentThread();
   }

   public static void endAiPass() {
      MaceDiveForecast.OffGround.passThread = null;
      MaceDiveForecast.OffGround.BY_LIST.clear();
   }

   public static void afterTick(class_3222 bot) {
      if (DEBUG) {
         MaceDiveForecast f = DEBUG_OF.get(bot);
         if (f != null) {
            f.debugLine();
         }
      }

      if (Thread.currentThread() == MaceDiveForecast.OffGround.passThread) {
         for (MaceDiveForecast.OffGround og : MaceDiveForecast.OffGround.BY_LIST.values()) {
            og.reread(bot);
         }
      }
   }

   private MaceDiveForecast.Dive simulate(class_1657 p, class_243 pos, class_243 v, boolean mace) {
      if (!mace && pos.field_1351 - this.bot.method_23318() < 1.5) {
         return null;
      } else {
         boolean gliding = p.method_6128();
         double steerPerTick2 = gliding ? 0.05 : 0.015;
         double eye = p.method_5751();
         double x = pos.field_1352;
         double y = pos.field_1351;
         double z = pos.field_1350;
         double vx = v.field_1352;
         double vy = v.field_1351;
         double vz = v.field_1350;
         double fall = Math.max(0.0, p.field_6017);
         double bx = this.bot.method_23317();
         double by = this.bot.method_23318();
         double bz = this.bot.method_23321();
         boolean botUp = !this.bot.method_24828() && !this.bot.method_6128() && !this.bot.method_5799() && !this.bot.method_5765();
         double floor = botUp ? this.floorUnder(x, y, z) : by - 1.0;
         class_243 bv = botUp ? this.bot.method_18798() : class_243.field_1353;
         double bvx = bv.field_1352;
         double bvy = bv.field_1351;
         double bvz = bv.field_1350;
         if (botUp && Double.isNaN(this.botFloor)) {
            this.botFloor = this.floorUnder(bx, by, bz);
         }

         double botFloor = botUp ? this.botFloor : by;
         double hw = this.bot.method_17681() * 0.5;
         double bh = this.bot.method_17682();

         for (int t = 0; t <= 40; t++) {
            if (t > 0) {
               if (!gliding) {
                  vy = (vy - 0.08) * 0.98;
               }

               x += vx;
               y += vy;
               z += vz;
               if (vy < 0.0) {
                  fall += -vy;
               }

               if (botUp) {
                  bvy = (bvy - 0.08) * 0.98;
                  bvx *= 0.91;
                  bvz *= 0.91;
                  bx += bvx;
                  by += bvy;
                  bz += bvz;
                  if (by <= botFloor) {
                     by = botFloor;
                     bvy = 0.0;
                     botUp = false;
                  }
               }
            }

            if (y <= floor) {
               return null;
            }

            if (y < by + -4.7 && vy <= bvy) {
               return null;
            }

            double ey = y + eye;
            double dx = Math.max(Math.max(bx - hw - x, 0.0), x - (bx + hw));
            double dz = Math.max(Math.max(bz - hw - z, 0.0), z - (bz + hw));
            double dy = Math.max(Math.max(by - ey, 0.0), ey - (by + bh));
            double horiz = Math.max(0.0, Math.sqrt(dx * dx + dz * dz) - steerPerTick2 * t * t);
            boolean reach = horiz * horiz + dy * dy <= 9.610000000000001;
            if (reach && (!mace || fall >= 1.5) && vy < 0.05) {
               return new MaceDiveForecast.Dive(p, t, fall, this.estimateDamage(fall, mace, mace ? density(p) : 0), carriesAxe(p), v.field_1351 > 0.05);
            }
         }

         return null;
      }
   }

   private double floorUnder(double x, double y, double z) {
      int top = this.bot.method_51469().method_8624(class_2903.field_13197, class_3532.method_15357(x), class_3532.method_15357(z));
      return top <= y + 0.01 ? top : y - 64.0;
   }

   private static int density(class_1657 p) {
      int best = 0;
      class_1661 inv = p.method_31548();

      for (int i = 0; i < 36; i++) {
         class_1799 s = inv.method_5438(i);
         if (s.method_31574(class_1802.field_49814)) {
            best = Math.max(best, ItemEvaluator.enchantLevel(s, "density"));
         }
      }

      class_1799 off = p.method_6079();
      if (off.method_31574(class_1802.field_49814)) {
         best = Math.max(best, ItemEvaluator.enchantLevel(off, "density"));
      }

      return best;
   }

   private float estimateDamage(double fall, boolean mace, int density) {
      double raw;
      if (mace) {
         double bonus = fall <= 3.0 ? 4.0 * fall : (fall <= 8.0 ? 12.0 + 2.0 * (fall - 3.0) : 22.0 + (fall - 8.0));
         raw = 9.0 + bonus + 0.5 * density * fall;
      } else {
         raw = 10.0;
      }

      double armor = this.bot.method_6096();
      double tough = this.bot.method_45325(class_5134.field_23725);
      double f = Math.min(20.0, Math.max(armor * 0.2, armor - raw / (2.0 + tough / 4.0)));
      double dmg = raw * (1.0 - f / 25.0);
      class_1293 res = this.bot.method_6112(class_1294.field_5907);
      if (res != null) {
         dmg *= Math.max(0.0, 1.0 - 0.2 * (res.method_5578() + 1));
      }

      return (float)dmg;
   }

   private static boolean carriesAxe(class_1657 p) {
      for (int i = 0; i < 36; i++) {
         if (p.method_31548().method_5438(i).method_31573(class_3489.field_42612)) {
            return true;
         }
      }

      return p.method_6079().method_31573(class_3489.field_42612);
   }

   private static boolean carries(class_1657 p, boolean mace) {
      boolean bag = mace
         ? InventoryWatcher.find(p, class_1802.field_49814) >= 0
         : InventoryWatcher.holdsWith(p, class_9334.field_63631, class_1802.field_49814);
      return bag || is(p.method_6079(), mace) || is(p.method_6047(), mace);
   }

   private static boolean scanCarries(class_1657 p, boolean mace) {
      for (int i = 0; i < 36; i++) {
         if (is(p.method_31548().method_5438(i), mace)) {
            return true;
         }
      }

      return is(p.method_6079(), mace) || is(p.method_6047(), mace);
   }

   private static boolean is(class_1799 s, boolean mace) {
      return mace ? s.method_31574(class_1802.field_49814) : StunSlamDummy.isMaceOrSpear(s) && !s.method_31574(class_1802.field_49814);
   }

   static final class Carriers {
      private static final Map<UUID, Boolean> CARRIES = new ConcurrentHashMap<>();
      private static final Map<UUID, Long> CHECKED = new ConcurrentHashMap<>();
      private static final Map<class_1937, long[]> LEVEL = new WeakHashMap<>();

      static boolean any(class_1937 level, long now) {
         long[] memo = LEVEL.computeIfAbsent(level, l -> new long[]{Long.MIN_VALUE, 0L});
         if (memo[0] == now) {
            return memo[1] != 0L;
         } else {
            boolean any = false;

            for (class_1657 p : level.method_18456()) {
               UUID id = p.method_5667();
               Long at = CHECKED.get(id);
               Boolean c = CARRIES.get(id);
               if (c == null || at == null || now - at >= 20L || Math.floorMod(now + p.method_5628(), 10) == 0) {
                  c = MaceDiveForecast.carries(p, true) || MaceDiveForecast.carries(p, false);
                  CARRIES.put(id, c);
                  CHECKED.put(id, now);
               }

               if (c) {
                  any = true;
               }
            }

            if (CARRIES.size() > 4096) {
               CARRIES.clear();
               CHECKED.clear();
            }

            memo[0] = now;
            memo[1] = any ? 1L : 0L;
            return any;
         }
      }
   }

   record Dive(class_1657 diver, int ticks, double fall, float damage, boolean axe, boolean rising) {
   }

   static final class OffGround {
      static Thread passThread;
      static final IdentityHashMap<Object, MaceDiveForecast.OffGround> BY_LIST = new IdentityHashMap<>();
      final int size;
      final class_1657 last;
      class_1657[] players;
      double[] x;
      double[] y;
      double[] z;
      boolean[] up;
      Int2IntOpenHashMap slot;
      Object2IntOpenHashMap<UUID> byUuid;
      int[] upIdx;
      int upCount = -1;

      private OffGround(int size, class_1657 last) {
         this.size = size;
         this.last = last;
      }

      static MaceDiveForecast.OffGround of(List<? extends class_1657> list) {
         if (Thread.currentThread() != passThread) {
            return null;
         } else {
            MaceDiveForecast.OffGround og = BY_LIST.get(list);
            int size = list.size();
            class_1657 last = size == 0 ? null : list.get(size - 1);
            if (og != null && og.size == size && og.last == last) {
               if (og.players == null) {
                  og.build(list);
               }

               return og;
            } else {
               BY_LIST.put(list, new MaceDiveForecast.OffGround(size, last));
               return null;
            }
         }
      }

      private void build(List<? extends class_1657> list) {
         this.players = list.toArray(new class_1657[0]);
         int n = this.players.length;
         this.up = new boolean[n];
         this.upIdx = new int[n];
         this.x = new double[n];
         this.y = new double[n];
         this.z = new double[n];
         this.slot = new Int2IntOpenHashMap(n);
         this.slot.defaultReturnValue(-1);
         this.byUuid = new Object2IntOpenHashMap(n);
         this.byUuid.defaultReturnValue(-1);

         for (int i = 0; i < n; i++) {
            class_1657 p = this.players[i];
            this.up[i] = !p.method_24828();
            this.x[i] = p.method_23317();
            this.y[i] = p.method_23318();
            this.z[i] = p.method_23321();
            this.slot.put(p.method_5628(), i);
            this.byUuid.put(p.method_5667(), i);
         }
      }

      int upCount() {
         if (this.upCount < 0) {
            int n = 0;

            for (int i = 0; i < this.up.length; i++) {
               if (this.up[i]) {
                  this.upIdx[n++] = i;
               }
            }

            this.upCount = n;
         }

         return this.upCount;
      }

      void reread(class_1657 p) {
         if (this.players != null) {
            int i = this.slot.get(p.method_5628());
            if (i >= 0 && this.players[i] == p) {
               this.x[i] = p.method_23317();
               this.y[i] = p.method_23318();
               this.z[i] = p.method_23321();
               boolean u = !p.method_24828();
               if (this.up[i] != u) {
                  this.up[i] = u;
                  this.upCount = -1;
               }
            }
         }
      }
   }
}
