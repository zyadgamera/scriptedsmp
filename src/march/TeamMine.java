package vexbot.march;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3486;
import net.minecraft.class_3959;
import net.minecraft.class_3965;
import net.minecraft.class_2338.class_2339;
import net.minecraft.class_239.class_240;
import net.minecraft.class_3959.class_242;
import net.minecraft.class_3959.class_3960;
import net.minecraft.server.MinecraftServer;
import vexbot.i18n.VexText;
import vexbot.team.TeamManager;
import vexbot.util.BotCommands;
import vexbot.util.InventoryUtils;
import vexbot.util.VexNullBridge;

public final class TeamMine {
   public static final int MAX_BLOCKS = 65536;
   private static final double REACH = 4.4;
   private static final int CLAIM_TICKS = 300;
   private static final int HIT_TICKS = 40;
   private static final int RETRY_ROUNDS = 2;
   private static final Map<String, TeamMine.Job> BY_TEAM = new ConcurrentHashMap<>();

   private TeamMine() {
   }

   private static String key(String s) {
      return s.toLowerCase(Locale.ROOT);
   }

   public static TeamMine.Job start(String teamName, class_3218 level, class_2338 a, class_2338 b, UUID requester) {
      TeamMine.Job j = new TeamMine.Job(teamName, level, a, b, requester);
      BY_TEAM.put(key(teamName), j);
      return j;
   }

   public static TeamMine.Job stop(String teamName) {
      return BY_TEAM.remove(key(teamName));
   }

   public static TeamMine.Job get(String teamName) {
      return BY_TEAM.get(key(teamName));
   }

   private static TeamMine.Job forBot(String botName) {
      if (BY_TEAM.isEmpty()) {
         return null;
      } else {
         TeamManager.BotTeam t = TeamManager.getTeamForBot(botName);
         return t == null ? null : BY_TEAM.get(key(t.getName()));
      }
   }

   public static boolean tick(class_3222 bot, MinecraftServer server, Consumer<class_243> chase) {
      if (BY_TEAM.isEmpty()) {
         return false;
      } else {
         String name = bot.method_5820();
         TeamMine.Job job = forBot(name);
         if (job == null || bot.method_51469() != job.level) {
            return false;
         } else if (bot.method_6065() != null && bot.field_6012 - bot.method_6117() <= 40) {
            return false;
         } else {
            String who = key(name);
            class_2338 cur = job.claims.get(who);
            if (cur != null && !minable(job, cur, bot)) {
               if (job.level.method_8320(cur).method_26215()) {
                  job.mined++;
               }

               job.claims.remove(who);
               cur = null;
            }

            if (cur == null) {
               cur = claimNext(job, bot, who);
               if (cur == null && job.claims.isEmpty() && !job.skipped.isEmpty() && job.retries < 2 && !layerScanFindsAny(job)) {
                  job.retries++;
                  job.skipped.clear();
                  job.top = job.max.method_10264();
                  cur = claimNext(job, bot, who);
               }

               if (cur == null) {
                  BotCommands.stopMining(server, name);
                  if (!anyLeft(job)) {
                     finish(server, job);
                  }

                  return false;
               }

               job.claims.put(who, cur);
               job.claimTicks.put(who, 0);
            }

            int ticks = job.claimTicks.merge(who, 1, Integer::sum);
            if (ticks > 300) {
               job.skipped.add(cur);
               job.claims.remove(who);
               BotCommands.stopMining(server, name);
               return true;
            } else {
               class_243 eye = bot.method_33571();
               class_243 centre = class_243.method_24953(cur);
               if (eye.method_1025(centre) > 19.360000000000003) {
                  BotCommands.stopMining(server, name);
                  chase.accept(class_243.method_24953(cur.method_10084()));
                  return true;
               } else {
                  class_3965 hit = job.level.method_17742(new class_3959(eye, centre, class_3960.field_17559, class_242.field_1348, bot));
                  if (hit.method_17783() == class_240.field_1332 && !hit.method_17777().equals(cur)) {
                     class_2338 inWay = hit.method_17777();
                     if (job.contains(inWay) && minable(job, inWay, bot) && !claimedByOther(job, inWay, who)) {
                        cur = inWay.method_10062();
                        job.claims.put(who, cur);
                        centre = class_243.method_24953(cur);
                     } else {
                        if (job.contains(inWay) || !clearable(job.level, inWay)) {
                           BotCommands.stopMining(server, name);
                           chase.accept(class_243.method_24953(cur.method_10084()));
                           return true;
                        }

                        centre = class_243.method_24953(inWay);
                     }
                  }

                  BotCommands.stopMoving(server, name);
                  bot.method_5728(false);
                  selectTool(bot, job.level.method_8320(cur));
                  double dx = centre.field_1352 - eye.field_1352;
                  double dy = centre.field_1351 - eye.field_1351;
                  double dz = centre.field_1350 - eye.field_1350;
                  bot.method_36456((float)Math.toDegrees(Math.atan2(-dx, dz)));
                  bot.method_36457((float)(-Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)))));
                  bot.field_6241 = bot.method_36454();
                  BotCommands.mineContinuous(server, name);
                  return true;
               }
            }
         }
      }
   }

   private static boolean minable(TeamMine.Job job, class_2338 p, class_3222 bot) {
      if (!diggable(job, p)) {
         return false;
      } else {
         if (bot != null && bot.method_24515().method_10074().equals(p)) {
            int open = 0;

            for (int i = 1; i <= 4 && open == i - 1; i++) {
               if (job.level.method_8320(p.method_10087(i)).method_26220(job.level, p.method_10087(i)).method_1110()) {
                  open++;
               }
            }

            if (open > 3) {
               return false;
            }
         }

         return true;
      }
   }

   private static boolean diggable(TeamMine.Job job, class_2338 p) {
      if (job.skipped.contains(p)) {
         return false;
      } else {
         class_2680 s = job.level.method_8320(p);
         if (!s.method_26215() && (s.method_26227().method_15769() || !s.method_26220(job.level, p).method_1110())) {
            if (s.method_26214(job.level, p) < 0.0F) {
               return false;
            } else {
               for (class_2350 d : class_2350.values()) {
                  if (job.level.method_8316(p.method_10093(d)).method_15767(class_3486.field_15518)) {
                     return false;
                  }
               }

               return true;
            }
         } else {
            return false;
         }
      }
   }

   private static boolean clearable(class_3218 level, class_2338 p) {
      class_2680 s = level.method_8320(p);
      return s.method_26214(level, p) == 0.0F && s.method_26227().method_15769() && s.method_26220(level, p).method_1110();
   }

   private static boolean claimedByOther(TeamMine.Job job, class_2338 p, String who) {
      for (Entry<String, class_2338> e : job.claims.entrySet()) {
         if (!e.getKey().equals(who) && e.getValue().equals(p)) {
            return true;
         }
      }

      return false;
   }

   private static class_2338 claimNext(TeamMine.Job job, class_3222 bot, String who) {
      class_2339 m = new class_2339();

      for (int y = job.top; y >= job.min.method_10264(); y--) {
         class_2338 best = null;
         double bestD = Double.MAX_VALUE;
         boolean layerHasBlocks = false;

         for (int x = job.min.method_10263(); x <= job.max.method_10263(); x++) {
            for (int z = job.min.method_10260(); z <= job.max.method_10260(); z++) {
               m.method_10103(x, y, z);
               if (minable(job, m, bot)) {
                  layerHasBlocks = true;
                  if (!claimedByOther(job, m, who)) {
                     double d = bot.method_5649(x + 0.5, y + 0.5, z + 0.5);
                     if (d < bestD) {
                        bestD = d;
                        best = m.method_10062();
                     }
                  }
               }
            }
         }

         if (best != null) {
            return best;
         }

         if (layerHasBlocks) {
            return exposedBelow(job, bot, who, y - 1);
         }

         if (y == job.top) {
            job.top = y - 1;
         }
      }

      return null;
   }

   private static class_2338 exposedBelow(TeamMine.Job job, class_3222 bot, String who, int y) {
      if (y < job.min.method_10264()) {
         return null;
      } else {
         class_2339 m = new class_2339();
         class_2338 best = null;
         double bestD = Double.MAX_VALUE;

         for (int x = job.min.method_10263(); x <= job.max.method_10263(); x++) {
            for (int z = job.min.method_10260(); z <= job.max.method_10260(); z++) {
               m.method_10103(x, y, z);
               if (minable(job, m, bot) && !claimedByOther(job, m, who)) {
                  class_2338 up = m.method_10084();
                  if (!diggable(job, up) && !claimedByOther(job, up, who)) {
                     double d = bot.method_5649(x + 0.5, y + 0.5, z + 0.5);
                     if (d < bestD) {
                        bestD = d;
                        best = m.method_10062();
                     }
                  }
               }
            }
         }

         return best;
      }
   }

   private static boolean anyLeft(TeamMine.Job job) {
      return !job.claims.isEmpty() ? true : job.top >= job.min.method_10264() && layerScanFindsAny(job);
   }

   private static boolean layerScanFindsAny(TeamMine.Job job) {
      class_2339 m = new class_2339();

      for (int y = job.top; y >= job.min.method_10264(); y--) {
         for (int x = job.min.method_10263(); x <= job.max.method_10263(); x++) {
            for (int z = job.min.method_10260(); z <= job.max.method_10260(); z++) {
               if (diggable(job, m.method_10103(x, y, z))) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   private static List<String> teamBots(TeamMine.Job job) {
      TeamManager.BotTeam t = TeamManager.get(job.teamName);
      return (List<String>)(t == null ? List.of() : new ArrayList<>(t.getBotNames()));
   }

   public static void serverTick(MinecraftServer server) {
      if (!BY_TEAM.isEmpty() && server.method_3780() % 20 == 0) {
         for (TeamMine.Job job : new ArrayList<>(BY_TEAM.values())) {
            if (vexNullTookOver(job, server)) {
               stop(job.teamName);

               for (String b : teamBots(job)) {
                  BotCommands.stopMining(server, b);
               }
            }
         }
      }
   }

   private static boolean vexNullTookOver(TeamMine.Job job, MinecraftServer server) {
      for (String b : teamBots(job)) {
         class_3222 p = server.method_3760().method_14566(b);
         if (p != null && VexNullBridge.isMining(p)) {
            return true;
         }
      }

      return false;
   }

   public static int remaining(TeamMine.Job job) {
      int n = 0;
      class_2339 m = new class_2339();

      for (int y = job.top; y >= job.min.method_10264(); y--) {
         for (int x = job.min.method_10263(); x <= job.max.method_10263(); x++) {
            for (int z = job.min.method_10260(); z <= job.max.method_10260(); z++) {
               if (diggable(job, m.method_10103(x, y, z))) {
                  n++;
               }
            }
         }
      }

      return n;
   }

   private static void finish(MinecraftServer server, TeamMine.Job job) {
      if (BY_TEAM.remove(key(job.teamName)) != null) {
         String msg = "[VexBot] Team §e"
            + job.teamName
            + "§r finished mining (§e"
            + job.mined
            + "§r blocks)"
            + (job.skipped.isEmpty() ? "." : ", §e" + job.skipped.size() + "§r it couldn't get at left alone.");
         class_3222 req = job.requester == null ? null : server.method_3760().method_14602(job.requester);
         if (req != null) {
            req.method_64398(VexText.literal(req, msg));
         }

         vexbot.VexBot.LOGGER.info(msg.replaceAll("§.", ""));
      }
   }

   private static void selectTool(class_3222 bot, class_2680 state) {
      class_1661 inv = bot.method_31548();
      int best = -1;
      float bestSpeed = 1.0F;

      for (int i = 0; i < 36; i++) {
         class_1799 st = inv.method_5438(i);
         if (!st.method_7960()) {
            float sp = st.method_7924(state);
            if (sp > bestSpeed) {
               bestSpeed = sp;
               best = i;
            }
         }
      }

      if (best >= 0) {
         InventoryUtils.select(inv, InventoryUtils.moveToHotbarSafe(inv, best));
      } else if (inv.method_7391().method_7963()) {
         for (int ix = 0; ix < 9; ix++) {
            if (!inv.method_5438(ix).method_7963()) {
               InventoryUtils.select(inv, ix);
               return;
            }
         }
      }
   }

   public static final class Job {
      public final String teamName;
      final class_3218 level;
      public final class_2338 min;
      public final class_2338 max;
      final UUID requester;
      final Map<String, class_2338> claims = new HashMap<>();
      final Map<String, Integer> claimTicks = new HashMap<>();
      final Set<class_2338> skipped = new HashSet<>();
      int retries;
      public int mined;
      int top;

      Job(String teamName, class_3218 level, class_2338 a, class_2338 b, UUID requester) {
         this.teamName = teamName;
         this.level = level;
         this.min = new class_2338(
            Math.min(a.method_10263(), b.method_10263()), Math.min(a.method_10264(), b.method_10264()), Math.min(a.method_10260(), b.method_10260())
         );
         this.max = new class_2338(
            Math.max(a.method_10263(), b.method_10263()), Math.max(a.method_10264(), b.method_10264()), Math.max(a.method_10260(), b.method_10260())
         );
         this.requester = requester;
         this.top = this.max.method_10264();
      }

      public long volume() {
         return (long)(this.max.method_10263() - this.min.method_10263() + 1)
            * (this.max.method_10264() - this.min.method_10264() + 1)
            * (this.max.method_10260() - this.min.method_10260() + 1);
      }

      boolean contains(class_2338 p) {
         return p.method_10263() >= this.min.method_10263()
            && p.method_10263() <= this.max.method_10263()
            && p.method_10264() >= this.min.method_10264()
            && p.method_10264() <= this.max.method_10264()
            && p.method_10260() >= this.min.method_10260()
            && p.method_10260() <= this.max.method_10260();
      }
   }
}
