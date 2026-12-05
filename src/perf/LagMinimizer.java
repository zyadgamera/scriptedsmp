package vexbot.perf;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_239;
import net.minecraft.class_243;
import net.minecraft.class_3222;
import net.minecraft.class_3959;
import net.minecraft.class_239.class_240;
import net.minecraft.class_3959.class_242;
import net.minecraft.class_3959.class_3960;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vexbot.bot.ai.SwordPvpController;
import vexbot.platform.Internals;
import vexbot.util.BotIdentity;

public final class LagMinimizer {
   private static final Logger LOGGER = LoggerFactory.getLogger("VexBot-Lag");
   private static final int FORCE = Integer.getInteger("vexbot.lagmin.force", 0);
   private static final double BUDGET_MS = Double.parseDouble(System.getProperty("vexbot.lagmin.budgetMs", "0"));
   private static final boolean DEBUG = Boolean.getBoolean("vexbot.lagmin.debug");
   private static final long BURN_NANOS = Long.getLong("vexbot.lagmin.burnMicros", 0L) * 1000L;
   private static final double ON_AT = 0.8;
   private static final double STEP_UP_AT = 0.85;
   private static final double STEP_DOWN_AT = 0.75;
   private static final double OFF_AT = 0.7;
   private static final double MIN_AI_SHARE = 0.15;
   private static final int ON_SECONDS = 3;
   private static final int OFF_SECONDS = 10;
   private static final long REMIND_TICKS = 12000L;
   private static final double NEAR_SQ = 36.0;
   private static final double LOOK_RANGE = 128.0;
   private static final double LOOK_RADIUS = 1.5;
   private static final double LOOK_SPREAD = 0.12;
   private static final double AIM_RADIUS = 2.0;
   private static final double AIM_SPREAD = 0.15;
   private static final int PATH_TICKS = 60;
   private static final double PATH_MAX = 160.0;
   private static final double PATH_RADIUS_SQ = 64.0;
   private static final double FAST_SQ = 0.36;
   private static final double TELEPORT_SQ = 100.0;
   private static final double TELEPORT_WAKE_SQ = 256.0;
   private static final int STICKY_TICKS = 100;
   private static final double VIEW_RANGE_SQ = 4096.0;
   private static final double VIEW_ALWAYS_SQ = 144.0;
   private static final double VIEW_COS = 0.26;
   private static final int VIEW_TICKS = 40;
   private static final int PERIOD_ACTIVE = 2;
   private static final int NEAR_FULL = 48;
   private static final double FIGHT_SQ = 64.0;
   private static final double LAUNCH_SPEED = 0.45;
   private static final Map<class_3222, LagMinimizer.BotState> BOTS = new WeakHashMap<>();
   private static final Map<class_3222, LagMinimizer.PlayerState> PLAYERS = new WeakHashMap<>();
   private static final List<class_3222> REAL = new ArrayList<>();
   private static class_3222[] nearBots = new class_3222[64];
   private static double[] nearDist = new double[64];
   private static int nearCount;
   private static final int MAX_LEVEL = 4;
   private static int level;
   private static long levelSince;
   private static boolean fullViewScan;
   private static final int SETTLE_TICKS = 120;
   private static int overSeconds;
   private static int underSeconds;
   private static int notUsSeconds;
   private static long lastReminder = -4611686018427387904L;
   private static long lastStepLog = -4611686018427387904L;
   private static long passStart;
   private static int thinks;
   private static int skipsBackground;
   private static int skipsInView;
   private static int secThinks;
   private static int secSkipsBackground;
   private static int secSkipsInView;
   private static int secEngaged;
   private static int secInView;
   private static int secBackground;
   private static int secTicks;
   private static double aiNanosPerTick;
   private static double nanosPerThink;
   private static int shownEngaged;
   private static int shownInView;
   private static int shownBackground;
   private static int shownSlowed;
   private static int shownBots;
   private static double shownTickMs;
   private static double shownAiShare;
   private static final int[] WHY = new int[11];
   private static final int[] ENG = new int[8];
   public static final String[] EXPLANATION = new String[]{
      "§fWhat it does: §7when VexBot is making the server lag, it slows down the bots nobody is fighting, so the bots you are fighting, and your own swings and movement, stay smooth.",
      "§fWhen it turns on: §7only when server ticks stay long (over 40 ms of the 50 ms a tick has) and VexBot's bots are a real part of that. The console then says \"VexBot has been detected to be lagging the server\". It turns itself off when the server keeps up again.",
      "§fBots in a fight with a player §7(you are fighting it, aiming or flying at it from any distance, it is next to you, or it is closing on you): §anever slowed§7.",
      "§fBots you can see but aren't fighting: §7take turns, thinking every 2nd tick, and only if the server is still behind.",
      "§fBots no player can see: §7think every 2nd tick, and if the server is still behind after that, every 3rd and then every 4th. Standing idle doubles it.",
      "§fAlways exact: §7Minecraft's own physics runs for every bot every tick, and a bot you turn to, dive at or teleport next to is back to full speed on that same tick. A bot that is hit, low, falling, gliding or catching fire thinks at once, and a bot in a fight (its target within 8 blocks, or in the middle of a move: launched, gliding, swinging or using an item) is never slowed.",
      "§fWhat you might notice: §7only while it is active, bots with nothing to do or still far from their target react a little slower, and bots no player is fighting switch targets a few ticks later. Fights with a real player are never touched.",
      "§fAlways on: §7it can't be turned off. While the server keeps up it does nothing at all."
   };
   public static final boolean CAN_TURN_OFF = Boolean.getBoolean("vexbot.lagmin.allowOff");
   public static final String[] ALWAYS_ON = new String[]{
      "§6[VexBot] §7The Lag Minimizer is always on and can't be turned off.",
      "§7It only acts while VexBot is lagging the server, and it never slows a bot that a player is fighting."
   };
   public static final String[] OFF_WARNING = new String[]{
      "§c§l[VexBot] Turning the Lag Minimizer off is SUPER NOT RECOMMENDED.",
      "§7It only acts when VexBot is lagging the server, and it never slows a bot that a player is fighting. With it off, a server that falls behind stays behind, and everyone's hits and movement are delayed.",
      "§7Turn it back on with §e/vexbot settings lagminimizer on"
   };

   private LagMinimizer() {
   }

   public static boolean active() {
      return level > 0;
   }

   public static void beginPass(MinecraftServer server, Iterable<SwordPvpController> bots) {
      thinks = 0;
      skipsBackground = 0;
      skipsInView = 0;
      if (level > 0) {
         classify(server, bots);
      }

      passStart = System.nanoTime();
   }

   public static boolean skipThink(MinecraftServer server, class_3222 bot, SwordPvpController ai) {
      if (level == 0) {
         thinks++;
         if (BURN_NANOS > 0L) {
            burn();
         }

         return false;
      } else {
         long now = server.method_3780();
         LagMinimizer.BotState s = BOTS.computeIfAbsent(bot, k -> new LagMinimizer.BotState());
         boolean engaged = s.engagedUntil >= now;
         boolean inView = !engaged && s.inViewUntil >= now;
         if (engaged) {
            secEngaged++;
         } else if (inView) {
            secInView++;
         } else {
            secBackground++;
         }

         if (!engaged && (!inView || level >= 2)) {
            int why = mustReact(bot, s, ai);
            if (why >= 0) {
               if (DEBUG) {
                  WHY[why]++;
               }

               return think(s, now);
            } else {
               int period = !inView && level >= 3 ? level : 2;
               if (isIdle(bot, ai)) {
                  period *= 2;
               }

               boolean turn = Math.floorMod(now + bot.method_5628(), period) == 0;
               if (!turn && now - s.lastThink < period) {
                  if (inView) {
                     skipsInView++;
                  } else {
                     skipsBackground++;
                  }

                  return true;
               } else {
                  return think(s, now);
               }
            }
         } else {
            return think(s, now);
         }
      }
   }

   private static boolean think(LagMinimizer.BotState s, long now) {
      s.lastThink = now;
      thinks++;
      if (BURN_NANOS > 0L) {
         burn();
      }

      return false;
   }

   private static void burn() {
      long until = System.nanoTime() + BURN_NANOS;

      while (System.nanoTime() < until) {
         Thread.onSpinWait();
      }
   }

   public static void endPass(MinecraftServer server) {
      long ai = System.nanoTime() - passStart;
      secThinks = secThinks + thinks;
      secSkipsBackground = secSkipsBackground + skipsBackground;
      secSkipsInView = secSkipsInView + skipsInView;
      aiNanosPerTick = aiNanosPerTick + (ai - aiNanosPerTick) * 0.05;
      if (thinks > 0) {
         nanosPerThink = nanosPerThink + ((double)ai / thinks - nanosPerThink) * 0.05;
      }

      if (++secTicks >= 20) {
         everySecond(server);
      }
   }

   private static void classify(MinecraftServer server, Iterable<SwordPvpController> bots) {
      long now = server.method_3780();
      REAL.clear();

      for (class_3222 p : server.method_3760().method_14571()) {
         if (!BotIdentity.isBot(p)) {
            REAL.add(p);
         }
      }

      if (!REAL.isEmpty()) {
         long sticky = now + 100L;

         for (class_3222 px : REAL) {
            LagMinimizer.PlayerState ps = PLAYERS.computeIfAbsent(px, k -> new LagMinimizer.PlayerState());
            double pxx = px.method_23317();
            double py = px.method_23318();
            double pz = px.method_23321();
            boolean teleported = false;
            if (ps.tick == now - 1L) {
               double mx = pxx - ps.x;
               double my = py - ps.y;
               double mz = pz - ps.z;
               if (sq(mx, my, mz) > 100.0) {
                  teleported = true;
                  ps.vx = ps.vy = ps.vz = 0.0;
               } else {
                  ps.vx = ps.vx + (mx - ps.vx) * 0.5;
                  ps.vy = ps.vy + (my - ps.vy) * 0.5;
                  ps.vz = ps.vz + (mz - ps.vz) * 0.5;
               }
            } else {
               ps.vx = ps.vy = ps.vz = 0.0;
            }

            ps.x = pxx;
            ps.y = py;
            ps.z = pz;
            ps.tick = now;
            class_243 eye = px.method_33571();
            class_243 look = px.method_5720();
            double hx = look.field_1352;
            double hz = look.field_1350;
            double hLen = Math.sqrt(hx * hx + hz * hz);
            boolean aiming = hLen > 0.001 && (ranged(px.method_6047()) || ranged(px.method_6079()));
            if (aiming) {
               hx /= hLen;
               hz /= hLen;
            }

            double speedSq = sq(ps.vx, ps.vy, ps.vz);
            boolean launched = !px.method_24828() || px.method_6128() || speedSq > 0.36;
            double sx = 0.0;
            double sy = 0.0;
            double sz = 0.0;
            double segLenSq = 0.0;
            if (launched && speedSq > 1.0E-4) {
               double scale = 60.0;
               double len = Math.sqrt(speedSq) * scale;
               if (len > 160.0) {
                  scale *= 160.0 / len;
               }

               sx = ps.vx * scale;
               sy = ps.vy * scale;
               sz = ps.vz * scale;
               segLenSq = sx * sx + sy * sy + sz * sz;
            }

            nearCount = 0;

            for (SwordPvpController ai : bots) {
               class_3222 bot = ai.getBot();
               if (bot.method_51469() == px.method_51469()) {
                  double bx = bot.method_23317();
                  double by = bot.method_23318() + 0.9;
                  double bz = bot.method_23321();
                  double dx = bx - pxx;
                  double dy = by - (py + 0.9);
                  double dz = bz - pz;
                  double distSq = dx * dx + dy * dy + dz * dz;
                  if (distSq <= 36.0) {
                     if (nearCount == nearBots.length) {
                        nearBots = Arrays.copyOf(nearBots, nearCount * 2);
                        nearDist = Arrays.copyOf(nearDist, nearCount * 2);
                     }

                     nearBots[nearCount] = bot;
                     nearDist[nearCount++] = distSq;
                  } else {
                     boolean hit = false;
                     int how = 0;
                     if (teleported && distSq <= 256.0) {
                        hit = true;
                        how = 1;
                     }

                     if (!hit) {
                        how = 5;
                        double vx = bx - eye.field_1352;
                        double vy = by - eye.field_1351;
                        double vz = bz - eye.field_1350;
                        double t = vx * look.field_1352 + vy * look.field_1351 + vz * look.field_1350;
                        if (t > 0.0 && t <= 128.0) {
                           double perpSq = vx * vx + vy * vy + vz * vz - t * t;
                           double r = 1.5 + 0.12 * t;
                           if (perpSq <= r * r) {
                              hit = true;
                           }
                        }

                        if (!hit && aiming) {
                           how = 6;
                           double th = vx * hx + vz * hz;
                           if (th > 0.0 && th <= 128.0) {
                              double perpSq = vx * vx + vz * vz - th * th;
                              double r = 2.0 + 0.15 * th;
                              if (perpSq <= r * r) {
                                 hit = true;
                              }
                           }
                        }
                     }

                     if (!hit && launched) {
                        how = 7;
                        if (!px.method_24828() && py > by && dx * dx + dz * dz <= 64.0) {
                           hit = true;
                        }

                        if (!hit && segLenSq > 0.0) {
                           double u = (dx * sx + dy * sy + dz * sz) / segLenSq;
                           u = u < 0.0 ? 0.0 : (u > 1.0 ? 1.0 : u);
                           if (sq(dx - sx * u, dy - sy * u, dz - sz * u) <= 64.0) {
                              hit = true;
                           }
                        }
                     }

                     if (hit) {
                        BOTS.computeIfAbsent(bot, k -> new LagMinimizer.BotState()).engagedUntil = sticky;
                        if (DEBUG) {
                           ENG[how]++;
                        }
                     }
                  }
               }
            }

            double cut = Double.MAX_VALUE;
            if (nearCount > 48) {
               double[] sorted = Arrays.copyOf(nearDist, nearCount);
               Arrays.sort(sorted);
               cut = sorted[47];
            }

            for (int i = 0; i < nearCount; i++) {
               if (!(nearDist[i] > cut)) {
                  BOTS.computeIfAbsent(nearBots[i], k -> new LagMinimizer.BotState()).engagedUntil = sticky;
                  if (DEBUG) {
                     ENG[0]++;
                  }
               }
            }

            Arrays.fill(nearBots, 0, nearCount, null);
         }

         int slice = (int)Math.floorMod(now, 20L);
         boolean all = fullViewScan;
         fullViewScan = false;

         for (SwordPvpController aix : bots) {
            class_3222 bot = aix.getBot();
            if (all || Math.floorMod(bot.method_5628(), 20) == slice) {
               LagMinimizer.BotState s = BOTS.computeIfAbsent(bot, k -> new LagMinimizer.BotState());
               if (s.engagedUntil < now && seenByAnyone(bot)) {
                  s.inViewUntil = now + 40L;
               }
            }
         }
      }
   }

   private static boolean seenByAnyone(class_3222 bot) {
      class_243 botEye = bot.method_33571();

      for (class_3222 p : REAL) {
         if (p.method_51469() == bot.method_51469()) {
            class_243 eye = p.method_33571();
            double vx = botEye.field_1352 - eye.field_1352;
            double vy = botEye.field_1351 - eye.field_1351;
            double vz = botEye.field_1350 - eye.field_1350;
            double distSq = vx * vx + vy * vy + vz * vz;
            if (distSq <= 144.0) {
               return true;
            }

            if (!(distSq > 4096.0)) {
               class_243 look = p.method_5720();
               double dot = (vx * look.field_1352 + vy * look.field_1351 + vz * look.field_1350) / Math.sqrt(distSq);
               if (!(dot < 0.26)) {
                  class_239 res = p.method_51469().method_17742(new class_3959(eye, botEye, class_3960.field_23142, class_242.field_1348, p));
                  if (res.method_17783() == class_240.field_1333) {
                     return true;
                  }
               }
            }
         }
      }

      return false;
   }

   public static void playerAttacked(class_3222 attacker, class_1297 target) {
      if (level != 0 && target instanceof class_3222 bot && !BotIdentity.isBot(attacker) && BotIdentity.isBot(bot)) {
         MinecraftServer server = bot.method_51469().method_8503();
         if (server != null) {
            BOTS.computeIfAbsent(bot, k -> new LagMinimizer.BotState()).engagedUntil = server.method_3780() + 100;
         }
      }
   }

   private static boolean midAir(class_3222 bot, LagMinimizer.BotState s) {
      if (bot.method_24828()) {
         s.launched = false;
         return false;
      } else {
         if (bot.method_18798().field_1351 > 0.45) {
            s.launched = true;
         }

         return s.launched || bot.method_6128() || bot.field_6017 > 1.5;
      }
   }

   private static int mustReact(class_3222 bot, LagMinimizer.BotState s, SwordPvpController ai) {
      boolean fire = bot.method_5809();
      boolean water = bot.method_5799();
      boolean caught = fire && !s.fire;
      boolean entered = water && !s.water;
      s.fire = fire;
      s.water = water;
      boolean air = midAir(bot, s);
      if (bot.field_6235 >= 9) {
         return 0;
      } else if (bot.method_6032() <= 8.0F) {
         return 1;
      } else if (bot.method_6128()) {
         return 2;
      } else if (bot.field_6017 > 1.5) {
         return 3;
      } else if (caught) {
         return 4;
      } else if (entered) {
         return 5;
      } else if (bot.method_5771()) {
         return 6;
      } else {
         class_1309 target = ai.getTarget();
         if (target != null) {
            if (air) {
               return 7;
            }

            if (bot.method_6115()) {
               return 8;
            }

            if (!(target instanceof class_3222 tp && !BotIdentity.isBot(tp))) {
               if (bot.method_7261(0.0F) < 1.0F) {
                  return 9;
               }

               if (bot.method_5858(target) <= 64.0) {
                  return 10;
               }
            }
         }

         return -1;
      }
   }

   public static boolean keepsTarget(MinecraftServer server, class_3222 bot) {
      if (level == 0) {
         return false;
      } else {
         long now = server.method_3780();
         LagMinimizer.BotState s = BOTS.get(bot);
         if (s != null && s.engagedUntil >= now) {
            return false;
         } else {
            int period = level < 3 ? 2 : level;
            return Math.floorMod(now + bot.method_5628(), period) != 0;
         }
      }
   }

   private static boolean isIdle(class_3222 bot, SwordPvpController ai) {
      if (ai.getTarget() == null && bot.method_24828() && !bot.method_6115()) {
         class_243 v = bot.method_18798();
         return v.field_1352 * v.field_1352 + v.field_1350 * v.field_1350 < 1.0E-4;
      } else {
         return false;
      }
   }

   private static boolean ranged(class_1799 stack) {
      if (stack.method_7960()) {
         return false;
      } else {
         class_1792 i = stack.method_7909();
         return i == class_1802.field_8102
            || i == class_1802.field_8399
            || i == class_1802.field_8547
            || i == class_1802.field_8634
            || i == class_1802.field_49098
            || i == class_1802.field_8543
            || i == class_1802.field_8803
            || i == class_1802.field_8436
            || i == class_1802.field_8150
            || i == class_1802.field_8378
            || i == class_1802.field_8639;
      }
   }

   private static double sq(double x, double y, double z) {
      return x * x + y * y + z * z;
   }

   private static void everySecond(MinecraftServer server) {
      long now = server.method_3780();
      int ticks = secTicks;
      double budget = BUDGET_MS > 0.0 ? BUDGET_MS * 1000000.0 : server.method_54833().method_54750();
      double avg = server.method_54834() + (Internals.get().endTickCountedInTickTimes() ? 0.0 : aiNanosPerTick);
      double aiShare = avg > 0.0 ? Math.min(1.0, aiNanosPerTick / avg) : 0.0;
      double savedBackground = (double)secSkipsBackground / ticks * nanosPerThink;
      double savedInView = (double)secSkipsInView / ticks * nanosPerThink;
      shownBots = (secThinks + secSkipsBackground + secSkipsInView) / ticks;
      shownSlowed = level == 0 ? 0 : (secBackground + (level >= 2 ? secInView : 0)) / ticks;
      shownEngaged = secEngaged / ticks;
      shownInView = secInView / ticks;
      shownBackground = secBackground / ticks;
      shownTickMs = avg / 1000000.0;
      shownAiShare = aiShare;
      boolean normal = server.method_54833().method_54751() && !server.method_54833().method_54670();
      int was = level;
      if (FORCE > 0) {
         int want = vexbot.BotSettings.lagMinimizer ? Math.min(4, FORCE) : 0;
         if (want != level) {
            setLevel(want, now);
         }
      } else if (!normal) {
         notUsSeconds = 0;
         underSeconds = 0;
         overSeconds = 0;
      } else if (!vexbot.BotSettings.lagMinimizer) {
         if (level != 0) {
            setLevel(0, now);
         }

         boolean lagging = avg >= 0.8 * budget && aiShare >= 0.15;
         overSeconds = lagging ? overSeconds + 1 : 0;
         if (overSeconds >= 3 && now - lastReminder >= 12000L) {
            lastReminder = now;
            LOGGER.warn(
               "[VexBot] VexBot has been detected to be lagging the server (ticks {} ms of {} ms, bot AI {}% of it), and the Lag Minimizer is OFF. Turn it on with /vexbot settings lagminimizer on",
               new Object[]{ms(avg), ms(budget), pct(aiShare)}
            );
         }
      } else if (level == 0) {
         boolean over = avg >= 0.8 * budget;
         boolean ours = aiShare >= 0.15;
         overSeconds = over && ours ? overSeconds + 1 : 0;
         notUsSeconds = over && !ours ? notUsSeconds + 1 : 0;
         if (overSeconds >= 3) {
            setLevel(1, now);
            LOGGER.warn(
               "[VexBot] VexBot has been detected to be lagging the server (ticks {} ms of {} ms, bot AI {}% of it). Lag Minimizer is ON: bots that no player is fighting or watching now think every 2nd tick (every 4th when idle).",
               new Object[]{ms(avg), ms(budget), pct(aiShare)}
            );
         } else if (notUsSeconds >= 15 && now - lastReminder >= 12000L) {
            lastReminder = now;
            LOGGER.info(
               "[VexBot] The server is lagging (ticks {} ms of {} ms), but VexBot's bot AI is only {}% of it, so the Lag Minimizer has nothing to slow down.",
               new Object[]{ms(avg), ms(budget), pct(aiShare)}
            );
         }
      } else {
         boolean settled = now - levelSince >= 120L;
         double fullAi = aiNanosPerTick + savedBackground + savedInView;
         double fullTick = avg + savedBackground + savedInView;
         boolean stillOurs = fullTick > 0.0 && fullAi / fullTick >= 0.075;
         int up = level == 1 && shownInView > 0 ? 2 : (level < 4 && shownBackground > 0 ? Math.max(3, level + 1) : level);
         overSeconds = settled && up != level && avg >= 0.85 * budget ? overSeconds + 1 : 0;
         boolean allClear = fullTick <= 0.7 * budget || !stillOurs;
         if (level == 1) {
            underSeconds = settled && allClear ? underSeconds + 1 : 0;
         } else {
            double lastStep = level == 2 ? savedInView : savedBackground * (level == 3 ? 0.25 : 0.1111111111111111);
            underSeconds = !settled || !allClear && !(avg + lastStep <= 0.75 * budget) && (level != 2 || shownInView != 0) ? 0 : underSeconds + 1;
         }

         if (overSeconds >= 3) {
            setLevel(up, now);
            if (now - lastStepLog >= 1200L) {
               if (up == 2) {
                  lastStepLog = now;
                  LOGGER.warn(
                     "[VexBot] Lag Minimizer stepped up (ticks still {} ms of {} ms): bots a player can see but isn't fighting now take turns too. Bots in a fight with a player are never slowed.",
                     ms(avg),
                     ms(budget)
                  );
               } else {
                  lastStepLog = now;
                  LOGGER.warn(
                     "[VexBot] Lag Minimizer stepped up (ticks still {} ms of {} ms): bots no player can see now think every {} tick. Bots in a fight with a player are never slowed.",
                     new Object[]{ms(avg), ms(budget), up == 3 ? "3rd" : "4th"}
                  );
               }
            }
         } else if (underSeconds >= 10) {
            if (level != 1 && !allClear) {
               int down = level == 4 ? 3 : (level == 3 && shownInView > 0 ? 2 : 1);
               setLevel(down, now);
               boolean say = now - lastStepLog >= 1200L;
               if (say) {
                  lastStepLog = now;
               }

               if (say) {
                  LOGGER.info(
                     down >= 3
                        ? "[VexBot] Lag Minimizer stepped down (ticks {} ms of {} ms): bots no player can see think every 3rd tick now."
                        : (
                           down == 2
                              ? "[VexBot] Lag Minimizer stepped down (ticks {} ms of {} ms): bots no player can see think every 2nd tick now."
                              : "[VexBot] Lag Minimizer stepped down (ticks {} ms of {} ms): only bots no player can see take turns now."
                        ),
                     ms(avg),
                     ms(budget)
                  );
               }
            } else {
               setLevel(0, now);
               if (fullTick <= 0.7 * budget) {
                  LOGGER.info(
                     "[VexBot] The server is keeping up again (ticks {} ms of {} ms). Lag Minimizer is off: every bot thinks every tick.", ms(avg), ms(budget)
                  );
               } else {
                  LOGGER.info(
                     "[VexBot] VexBot's bots are no longer a real part of the lag (ticks {} ms of {} ms). Lag Minimizer is off: every bot thinks every tick.",
                     ms(avg),
                     ms(budget)
                  );
               }
            }
         }
      }

      if (was != level && level == 0) {
         BOTS.clear();
         PLAYERS.clear();
      }

      if (DEBUG) {
         StringBuilder names = new StringBuilder();

         for (Entry<class_3222, LagMinimizer.BotState> e : BOTS.entrySet()) {
            if (e.getValue().engagedUntil >= now) {
               names.append(e.getKey().method_5820()).append(' ');
            }
         }

         LOGGER.info("[LagMin] engaged: {}", names);
      }

      if (DEBUG) {
         LOGGER.info(
            "[LagMin] level={} tick={}ms ai={}% think={}us bots={} engaged={} inView={} background={} skipped/tick: background={} inView={}",
            new Object[]{
               level,
               ms(avg),
               pct(aiShare),
               String.format(Locale.ROOT, "%.1f", nanosPerThink / 1000.0),
               shownBots,
               shownEngaged,
               shownInView,
               shownBackground,
               String.format(Locale.ROOT, "%.1f", (double)secSkipsBackground / ticks),
               String.format(Locale.ROOT, "%.1f", (double)secSkipsInView / ticks)
            }
         );
      }

      if (DEBUG && level > 0) {
         LOGGER.info(
            "[LagMin] thought anyway/tick: hit={} low={} gliding={} falling={} caughtFire={} enteredWater={} lava={} midAir={} usingItem={} justActed={} targetClose={}",
            new Object[]{
               WHY[0] / ticks,
               WHY[1] / ticks,
               WHY[2] / ticks,
               WHY[3] / ticks,
               WHY[4] / ticks,
               WHY[5] / ticks,
               WHY[6] / ticks,
               WHY[7] / ticks,
               WHY[8] / ticks,
               WHY[9] / ticks,
               WHY[10] / ticks
            }
         );
         LOGGER.info(
            "[LagMin] engaged by/tick: near={} teleport={} huntClose={} huntUsingItem={} huntMidAir={} crosshair={} aim={} flightPath={}",
            new Object[]{ENG[0] / ticks, ENG[1] / ticks, ENG[2] / ticks, ENG[3] / ticks, ENG[4] / ticks, ENG[5] / ticks, ENG[6] / ticks, ENG[7] / ticks}
         );
      }

      Arrays.fill(WHY, 0);
      Arrays.fill(ENG, 0);
      secTicks = 0;
      secSkipsInView = 0;
      secSkipsBackground = 0;
      secThinks = 0;
      secBackground = 0;
      secInView = 0;
      secEngaged = 0;
   }

   private static void setLevel(int to, long now) {
      if (level == 0 && to > 0) {
         fullViewScan = true;
      }

      level = to;
      levelSince = now;
      notUsSeconds = 0;
      underSeconds = 0;
      overSeconds = 0;
   }

   private static String ms(double nanos) {
      return String.format(Locale.ROOT, "%.0f", nanos / 1000000.0);
   }

   private static String pct(double share) {
      return String.format(Locale.ROOT, "%.0f", share * 100.0);
   }

   public static String status() {
      if (!vexbot.BotSettings.lagMinimizer) {
         return "§6Lag Minimizer§7 is §cOFF§7 (not recommended).";
      } else {
         String tick = String.format(Locale.ROOT, "%.0f", shownTickMs);
         return level == 0
            ? "§6Lag Minimizer§7 is §aON§7 and idle: the server is keeping up (ticks " + tick + " ms)."
            : "§6Lag Minimizer§7 is §aON§7 and §eACTIVE§7: ticks "
               + tick
               + " ms, slowing "
               + shownSlowed
               + " of "
               + shownBots
               + " bots ("
               + shownEngaged
               + " in a fight with a player, "
               + shownInView
               + " in view, "
               + shownBackground
               + " in the background).";
      }
   }

   private static final class BotState {
      long engagedUntil = Long.MIN_VALUE;
      long inViewUntil = Long.MIN_VALUE;
      long lastThink = Long.MIN_VALUE;
      boolean fire;
      boolean water;
      boolean launched;
   }

   private static final class PlayerState {
      double x;
      double y;
      double z;
      double vx;
      double vy;
      double vz;
      long tick = Long.MIN_VALUE;
   }
}
