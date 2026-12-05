package vexbot.bot.ai;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.class_1294;
import net.minecraft.class_1934;
import net.minecraft.class_1937;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_3222;
import net.minecraft.class_3532;
import net.minecraft.class_5134;
import net.minecraft.class_2350.class_2351;
import vexbot.fakeplayer.bot.pathing.BlockProbe;
import vexbot.fakeplayer.bot.pathing.MoveResult;
import vexbot.fakeplayer.bot.pathing.Moves;
import vexbot.fakeplayer.bot.pathing.PathFinder;
import vexbot.fakeplayer.bot.pathing.PathSettings;
import vexbot.nav.VexNav;
import vexbot.util.VexLog;

public final class LocalPlanner {
   private static final int WINDOW_LEN = 8;
   private static final int BEAM_WIDTH = 3;
   private static final double REPLAN_GOAL_MOVE = 2.0;
   private static final double REPLAN_DISPLACE = 3.0;
   private static final int NO_PROGRESS_REPLAN = 12;
   private static final double REACH_HORIZ = 0.6;
   private static final double REACH_VERT = 1.25;
   private static final double W_PROGRESS = 3.0;
   private static final double W_MOVE = 1.0;
   private static final double W_TURN = 0.8;
   private static final double W_VERT = 0.6;
   private static final double W_OPEN = 0.25;
   private static final double W_DIFFICULTY = 1.2;
   private final class_3222 bot;
   private final PathSettings settings = new PathSettings();
   private final MoveResult scratch = new MoveResult();
   private final Moves[] moves = Moves.values();
   private final ArrayDeque<class_2338> window = new ArrayDeque<>();
   private class_243 lastGoal = null;
   private class_2338 planAnchor = null;
   private int noProgressTicks = 0;
   private double lastFrontDist = Double.MAX_VALUE;
   private static final int ASTAR_BUDGET = 1500;
   private static final int ASTAR_MIN_INTERVAL = 8;
   private static final double ASTAR_PER_TICK = 8.0;
   private static long searchTick = Long.MIN_VALUE;
   private static int searchesThisTick;
   private static double searchRate;
   private static final double ASTAR_MAX_DIST = 40.0;
   private static final double ASTAR_GOAL_MOVE = 3.0;
   private static final double REACH_H_PATH = 0.9;
   private final PathSettings aStarSettings = new PathSettings();
   private List<class_2338> path = new ArrayList<>();
   private int pathIndex = 0;
   private class_243 pathGoal = null;
   private int aStarCooldown = 0;
   private static final int NAV_STILL_TICKS = 20;
   private static final int NAV_BACKOFF_TICKS = 40;
   private class_243 navLastPos;
   private int navStill;
   private int navBackoff;
   private boolean onField;
   private boolean preferNav;
   private int directCooldown = 0;
   private boolean directOk = false;
   private String navWhy = "off";
   private String lastVia = "";
   private static final double BODY_HALF = 0.35;
   private static final int[] SIDE_X = new int[]{0, 0, 1, -1};
   private static final int[] SIDE_Z = new int[]{-1, 1, 0, 0};

   private static int searchStretch(long now) {
      if (now != searchTick) {
         long gap = searchTick == Long.MIN_VALUE ? 1L : Math.max(1L, Math.min(40L, now - searchTick));
         searchRate = searchRate + (searchesThisTick - searchRate) * 0.1;

         for (long i = 1L; i < gap; i++) {
            searchRate *= 0.9;
         }

         searchTick = now;
         searchesThisTick = 0;
      }

      searchesThisTick++;
      return (int)Math.max(1.0, Math.min(40.0, searchRate / 8.0));
   }

   public boolean onField() {
      return this.onField;
   }

   public void preferNav(boolean on) {
      this.preferNav = on;
   }

   public LocalPlanner(class_3222 bot) {
      this.bot = bot;
      this.settings.removeAvoidedBlock(class_2246.field_10343);
   }

   public class_243 tick(class_243 goal, boolean combat) {
      this.navWhy = "off";
      class_243 steer = this.plan(goal, combat);
      if (vexbot.BotSettings.gameLogs == vexbot.BotSettings.GameLogs.DETAILED) {
         String via = this.onField ? "vexnav" : (this.directOk ? "lane" : (!this.path.isEmpty() ? "astar" : "beam"));
         if (!via.equals(this.lastVia) || this.bot.field_6012 % 20 == 0) {
            VexLog.detail(
               vexbot.VexBot.LOGGER,
               "[Nav] {} at {} -> {} via {} ({}){} (goal {})",
               this.bot.method_5820(),
               this.bot.method_73189().toString(),
               steer == null ? "none" : steer.toString(),
               via,
               this.onField ? "" : this.navWhy,
               this.bot.method_5715() ? " crouched" : "",
               goal.toString()
            );
         }

         this.lastVia = via;
      }

      return steer;
   }

   private class_243 plan(class_243 goal, boolean combat) {
      this.onField = false;
      class_1937 level = this.bot.method_51469();
      class_2338 botCell = this.bot.method_24515();
      if (this.aStarCooldown > 0) {
         this.aStarCooldown--;
      }

      if (this.directCooldown > 0) {
         this.directCooldown--;
      }

      double distToGoal = this.bot.method_73189().method_1022(goal);
      if (this.directCooldown == 0) {
         this.directOk = this.directLaneClear(level, botCell, goal, distToGoal);
         this.directCooldown = 3;
      }

      if (this.directOk) {
         this.path.clear();
         this.navWhy = "lane clear";
         return goal;
      } else {
         if (this.navBackoff > 0) {
            this.navBackoff--;
            this.navWhy = "backoff";
         } else if (distToGoal > (combat ? 4.5 : 2.0)
            && distToGoal <= 74.0
            && (this.preferNav && !combat || vexbot.EffectiveSettings.of(this.bot.method_5820()).vexNav())) {
            class_243 wp = VexNav.waypoint(this.bot, goal);
            this.navWhy = wp == null ? "no field/route here" : this.navWhy;
            if (wp != null) {
               if (this.navLastPos == null || this.bot.method_73189().method_1025(this.navLastPos) > 0.09) {
                  this.navLastPos = this.bot.method_73189();
                  this.navStill = 0;
               } else if (++this.navStill > 20) {
                  this.navBackoff = 40;
                  this.navStill = 0;
                  this.navWhy = "stood still on the route";
               }

               if (this.navBackoff == 0) {
                  this.path.clear();
                  this.onField = true;
                  return wp;
               }
            }
         }

         if (!this.path.isEmpty()) {
            this.advancePath();
            boolean stale = this.pathIndex >= this.path.size()
               || this.pathGoal != null && goal.method_1025(this.pathGoal) > 9.0
               || this.offPath()
               || this.noProgressTicks > 12;
            if (!stale) {
               class_2338 wp = this.path.get(this.pathIndex);
               this.trackProgress(wp);
               return new class_243(wp.method_10263() + 0.5, wp.method_10264(), wp.method_10260() + 0.5);
            }

            this.path.clear();
         }

         if (this.aStarCooldown == 0 && distToGoal > 4.5 && distToGoal <= 40.0) {
            this.aStarCooldown = 8 * searchStretch(level.method_75260()) + (this.bot.method_5628() & 3);
            List<class_2338> found = PathFinder.findPath(level, botCell, goal, this.aStarSettings, this.bot, 1500);
            if (found != null && !found.isEmpty()) {
               this.path = found;
               this.pathIndex = 0;
               this.pathGoal = goal;
               this.noProgressTicks = 0;
               this.lastFrontDist = Double.MAX_VALUE;
               this.advancePath();
               if (this.pathIndex < this.path.size()) {
                  class_2338 wp = this.path.get(this.pathIndex);
                  this.trackProgress(wp);
                  return new class_243(wp.method_10263() + 0.5, wp.method_10264(), wp.method_10260() + 0.5);
               }

               this.path.clear();
            }
         }

         boolean replan = this.window.isEmpty()
            || this.lastGoal == null
            || goal.method_1025(this.lastGoal) > 4.0
            || this.planAnchor != null && this.bot.method_73189().method_1025(class_243.method_24953(this.planAnchor)) > 9.0
            || this.noProgressTicks > 12;

         try (BlockProbe probe = BlockProbe.open(level, this.settings)) {
            if (replan) {
               this.rebuild(probe, botCell, goal);
            } else {
               this.slide(probe, botCell, goal);
            }
         }

         this.lastGoal = goal;
         if (this.window.isEmpty()) {
            return null;
         } else {
            class_2338 front = this.window.peekFirst();
            double frontDist = this.bot.method_73189().method_1022(class_243.method_24953(front));
            if (frontDist < this.lastFrontDist - 0.02) {
               this.lastFrontDist = frontDist;
               this.noProgressTicks = 0;
            } else {
               this.noProgressTicks++;
            }

            return new class_243(front.method_10263() + 0.5, front.method_10264(), front.method_10260() + 0.5);
         }
      }
   }

   private void advancePath() {
      while (this.pathIndex < this.path.size()) {
         class_2338 wp = this.path.get(this.pathIndex);
         double h = PathFinder.closestHDistToBlock(wp, this.bot.method_73189());
         double v = Math.abs(this.bot.method_23318() - wp.method_10264());
         if (h <= 0.9 && v <= 1.25) {
            this.pathIndex++;
            this.lastFrontDist = Double.MAX_VALUE;
            this.noProgressTicks = 0;
            continue;
         }
         break;
      }
   }

   private boolean offPath() {
      if (this.pathIndex >= this.path.size()) {
         return true;
      } else {
         class_2338 wp = this.path.get(this.pathIndex);
         double h = PathFinder.closestHDistToBlock(wp, this.bot.method_73189());
         double v = Math.abs(this.bot.method_23318() - wp.method_10264());
         return h > 8.0 || v > 4.0;
      }
   }

   private void trackProgress(class_2338 wp) {
      double d = this.bot.method_73189().method_1022(class_243.method_24953(wp));
      if (d < this.lastFrontDist - 0.02) {
         this.lastFrontDist = d;
         this.noProgressTicks = 0;
      } else {
         this.noProgressTicks++;
      }
   }

   private boolean directLaneClear(class_1937 level, class_2338 botCell, class_243 goal, double dist) {
      if (!(dist > 24.0) && !(Math.abs(goal.field_1351 - this.bot.method_23318()) > 2.5)) {
         double dx = goal.field_1352 - this.bot.method_23317();
         double dz = goal.field_1350 - this.bot.method_23321();
         double horiz = Math.sqrt(dx * dx + dz * dz);
         if (horiz < 1.5) {
            return true;
         } else {
            double stepX = dx / horiz;
            double stepZ = dz / horiz;
            int y = botCell.method_10264();
            int steps = (int)Math.min(horiz, 24.0);
            class_2338 goalCell = class_2338.method_49638(goal);

            try (BlockProbe probe = BlockProbe.open(level, this.settings)) {
               for (int i = 1; i <= steps; i++) {
                  int x = class_3532.method_15357(this.bot.method_23317() + stepX * i);
                  int z = class_3532.method_15357(this.bot.method_23321() + stepZ * i);
                  if (!probe.isWalkable(x, y, z)) {
                     if (probe.isWalkable(x, y + 1, z)) {
                        y++;
                     } else {
                        if (!probe.isWalkable(x, y - 1, z)) {
                           return false;
                        }

                        y--;
                     }
                  }

                  class_2338 floor = new class_2338(x, y - 1, z);
                  if (level.method_8320(floor).method_26220(level, floor).method_1105(class_2351.field_11052) > 1.0) {
                     return false;
                  }

                  for (double back = 0.5; back >= 0.0; back -= 0.5) {
                     double px = this.bot.method_23317() + stepX * (i - back);
                     double pz = this.bot.method_23321() + stepZ * (i - back);

                     for (int hx = class_3532.method_15357(px - 0.35); hx <= class_3532.method_15357(px + 0.35); hx++) {
                        for (int hz = class_3532.method_15357(pz - 0.35); hz <= class_3532.method_15357(pz + 0.35); hz++) {
                           class_2680 floorSt = probe.state(hx, y - 1, hz);
                           class_2680 feetSt = probe.state(hx, y, hz);
                           class_2680 headSt = probe.state(hx, y + 1, hz);
                           if (feetSt.method_27852(class_2246.field_10164)
                              || headSt.method_27852(class_2246.field_10164)
                              || floorSt.method_27852(class_2246.field_10164)) {
                              return false;
                           }

                           if ((
                                 feetSt.method_27852(class_2246.field_10343)
                                    || headSt.method_27852(class_2246.field_10343)
                                    || bodyHazard(feetSt)
                                    || bodyHazard(headSt)
                                    || floorSt.method_27852(class_2246.field_27879)
                                    || floorSt.method_27852(class_2246.field_10092)
                              )
                              && !nearGoal(hx, y, hz, goalCell)) {
                              return false;
                           }
                        }
                     }
                  }
               }
            }

            return true;
         }
      } else {
         return false;
      }
   }

   private static boolean bodyHazard(class_2680 st) {
      return st.method_27852(class_2246.field_27879)
         || st.method_27852(class_2246.field_16999)
         || st.method_27852(class_2246.field_10036)
         || st.method_27852(class_2246.field_22089)
         || st.method_27852(class_2246.field_17350)
         || st.method_27852(class_2246.field_23860);
   }

   private static boolean nearGoal(int x, int y, int z, class_2338 goalCell) {
      return Math.abs(x - goalCell.method_10263()) <= 1 && Math.abs(z - goalCell.method_10260()) <= 1 && Math.abs(y - goalCell.method_10264()) <= 2;
   }

   private void rebuild(BlockProbe probe, class_2338 anchor, class_243 goal) {
      this.window.clear();
      this.planAnchor = anchor;
      this.noProgressTicks = 0;
      this.lastFrontDist = Double.MAX_VALUE;
      this.window.addAll(this.beam(probe, anchor, goal, 8));
      this.prunePassed();
   }

   private void slide(BlockProbe probe, class_2338 botCell, class_243 goal) {
      boolean popped;
      for (popped = false; !this.window.isEmpty() && this.reached(this.window.peekFirst()); popped = true) {
         this.window.pollFirst();
      }

      if (popped) {
         this.lastFrontDist = Double.MAX_VALUE;
         this.noProgressTicks = 0;
      }

      while (this.window.size() < 8) {
         class_2338 from = this.window.isEmpty() ? botCell : this.window.peekLast();
         List<class_2338> next = this.beam(probe, from, goal, 1);
         if (next.isEmpty()) {
            break;
         }

         class_2338 b = next.get(0);
         if (b.equals(botCell) || this.window.contains(b)) {
            break;
         }

         this.window.addLast(b);
      }

      if (this.planAnchor == null) {
         this.planAnchor = botCell;
      }
   }

   private void prunePassed() {
      while (!this.window.isEmpty() && this.reached(this.window.peekFirst())) {
         this.window.pollFirst();
      }
   }

   private boolean reached(class_2338 cell) {
      double h = PathFinder.closestHDistToBlock(cell, this.bot.method_73189());
      double v = Math.abs(this.bot.method_23318() - cell.method_10264());
      return h <= 0.6 && v <= 1.25;
   }

   private List<class_2338> beam(BlockProbe probe, class_2338 start, class_243 goal, int count) {
      int maxJump = this.maxJump();
      int maxFall = this.maxFall();
      List<LocalPlanner.Cand> beam = new ArrayList<>();
      beam.add(new LocalPlanner.Cand(new ArrayList<>(), this.botHeading(), 0.0));
      List<class_2338> best = new ArrayList<>();

      for (int depth = 0; depth < count; depth++) {
         List<LocalPlanner.Cand> next = new ArrayList<>();

         for (LocalPlanner.Cand p : beam) {
            class_2338 frontier = p.cells.isEmpty() ? start : p.cells.get(p.cells.size() - 1);
            int fx = frontier.method_10263();
            int fy = frontier.method_10264();
            int fz = frontier.method_10260();

            for (Moves m : this.moves) {
               this.scratch.reset();
               m.apply(probe, fx, fy, fz, maxJump, maxFall, this.scratch);
               if (!(this.scratch.cost >= Double.POSITIVE_INFINITY)) {
                  class_2338 cand = new class_2338(this.scratch.x, this.scratch.y, this.scratch.z);
                  if (!cand.equals(frontier) && !p.cells.contains(cand) && !this.window.contains(cand)) {
                     double[] stepDir = dir(frontier, cand);
                     double sc = p.score + this.score(probe, frontier, cand, this.scratch.cost, p.headDir, stepDir, goal);
                     List<class_2338> cells = new ArrayList<>(p.cells);
                     cells.add(cand);
                     next.add(new LocalPlanner.Cand(cells, stepDir, sc));
                  }
               }
            }
         }

         if (next.isEmpty()) {
            break;
         }

         next.sort(Comparator.<LocalPlanner.Cand>comparingDouble(c -> c.score).reversed());
         beam = new ArrayList<>(next.subList(0, Math.min(3, next.size())));
         best = beam.get(0).cells;
      }

      return best;
   }

   private double score(BlockProbe probe, class_2338 from, class_2338 to, double moveCost, double[] prevDir, double[] stepDir, class_243 goal) {
      double pFrom = PathFinder.closestHDistToBlock(from, goal) + Math.abs(from.method_10264() - goal.field_1351) * 0.5;
      double pTo = PathFinder.closestHDistToBlock(to, goal) + Math.abs(to.method_10264() - goal.field_1351) * 0.5;
      double progress = pFrom - pTo;
      double turn = 1.0 - (prevDir[0] * stepDir[0] + prevDir[1] * stepDir[1]);
      double vert = Math.abs(to.method_10264() - from.method_10264());
      double open = this.wallProximity(probe, to);
      double diff = this.blockDifficulty(probe, to) - 1;
      return 3.0 * progress - 1.0 * moveCost - 0.8 * turn - 0.6 * vert - 0.25 * open - 1.2 * diff;
   }

   private int blockDifficulty(BlockProbe probe, class_2338 cell) {
      int x = cell.method_10263();
      int y = cell.method_10264();
      int z = cell.method_10260();
      int d = bodyDifficulty(probe.state(x, y, z));
      d = Math.max(d, bodyDifficulty(probe.state(x, y + 1, z)));
      return Math.max(d, floorDifficulty(probe.state(x, y - 1, z)));
   }

   private static int bodyDifficulty(class_2680 s) {
      if (s.method_27852(class_2246.field_10343)) {
         return 10;
      } else if (s.method_27852(class_2246.field_27879)) {
         return 9;
      } else if (s.method_27852(class_2246.field_16999)) {
         return 8;
      } else if (s.method_27852(class_2246.field_10382)) {
         return 6;
      } else if (s.method_27852(class_2246.field_10211) || s.method_27852(class_2246.field_10108) || s.method_27852(class_2246.field_10424)) {
         return 4;
      } else if (s.method_27852(class_2246.field_16492)) {
         return 3;
      } else {
         return s.method_27852(class_2246.field_10477) ? 2 : 1;
      }
   }

   private static int floorDifficulty(class_2680 s) {
      if (s.method_27852(class_2246.field_21211)) {
         return 7;
      } else if (s.method_27852(class_2246.field_10114)) {
         return 6;
      } else if (s.method_27852(class_2246.field_10030)) {
         return 5;
      } else if (s.method_27852(class_2246.field_37576) || s.method_27852(class_2246.field_37547)) {
         return 5;
      } else if (s.method_27852(class_2246.field_10295)
         || s.method_27852(class_2246.field_10225)
         || s.method_27852(class_2246.field_10384)
         || s.method_27852(class_2246.field_10110)) {
         return 4;
      } else {
         return s.method_27852(class_2246.field_22090) ? 2 : 1;
      }
   }

   private double wallProximity(BlockProbe probe, class_2338 cell) {
      int solid = 0;
      int x = cell.method_10263();
      int y = cell.method_10264();
      int z = cell.method_10260();

      for (int s = 0; s < 4; s++) {
         int nx = x + SIDE_X[s];
         int nz = z + SIDE_Z[s];
         if (probe.isSolid(nx, y, nz) || probe.isSolid(nx, y + 1, nz)) {
            solid++;
         }
      }

      return solid;
   }

   private static double[] dir(class_2338 from, class_2338 to) {
      double dx = to.method_10263() - from.method_10263();
      double dz = to.method_10260() - from.method_10260();
      double len = Math.sqrt(dx * dx + dz * dz);
      return len < 1.0E-6 ? new double[]{0.0, 0.0} : new double[]{dx / len, dz / len};
   }

   private double[] botHeading() {
      class_243 v = this.bot.method_18798();
      double len = Math.sqrt(v.field_1352 * v.field_1352 + v.field_1350 * v.field_1350);
      if (len > 0.05) {
         return new double[]{v.field_1352 / len, v.field_1350 / len};
      } else {
         double yaw = Math.toRadians(this.bot.method_36454());
         return new double[]{-Math.sin(yaw), Math.cos(yaw)};
      }
   }

   private int maxJump() {
      int lvl = this.bot.method_6059(class_1294.field_5913) ? this.bot.method_6112(class_1294.field_5913).method_5578() + 1 : 0;
      double velocity = 0.42 + lvl * 0.1;
      return (int)(velocity * velocity / 0.16);
   }

   private int maxFall() {
      return this.bot.field_13974.method_14257() == class_1934.field_9220 ? 256 : (int)this.bot.method_45325(class_5134.field_49079);
   }

   public boolean hasWindow() {
      return !this.path.isEmpty() || !this.window.isEmpty();
   }

   public void invalidate() {
      this.window.clear();
      this.path.clear();
      this.pathIndex = 0;
      this.pathGoal = null;
      this.lastGoal = null;
      this.planAnchor = null;
      this.aStarCooldown = 0;
      this.directCooldown = 0;
      this.directOk = false;
   }

   public void reset() {
      this.invalidate();
      this.noProgressTicks = 0;
      this.lastFrontDist = Double.MAX_VALUE;
   }

   private static final class Cand {
      final List<class_2338> cells;
      final double[] headDir;
      final double score;

      Cand(List<class_2338> cells, double[] headDir, double score) {
         this.cells = cells;
         this.headDir = headDir;
         this.score = score;
      }
   }
}
