package vexbot.team;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.class_1268;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_3222;
import net.minecraft.class_3489;
import net.minecraft.server.MinecraftServer;
import vexbot.bot.BotManager;
import vexbot.bot.ai.FollowFormation;
import vexbot.compat.McCompat;
import vexbot.util.BotCommands;

public final class TeamFormationOrders {
   private static final int INTERVAL = 10;
   private static int tickCounter = 0;
   private static final double WEAKEST_RADIUS = 32.0;
   private static final Map<String, TeamFormationOrders.Escort> ESCORTS = new ConcurrentHashMap<>();
   private static final Map<String, String> ESCORT_SIG = new ConcurrentHashMap<>();
   private static final Map<String, Set<String>> ESCORT_SEEN = new ConcurrentHashMap<>();
   private static final Map<String, TeamFormationOrders.Lock> LOCKS = new ConcurrentHashMap<>();
   private static final Set<String> DETACHED = ConcurrentHashMap.newKeySet();
   private static final Map<String, String> STOOD_DOWN = new ConcurrentHashMap<>();
   private static final Map<String, TeamFormationOrders.SlotPlan> SLOT_PLANS = new ConcurrentHashMap<>();

   private TeamFormationOrders() {
   }

   private static String escortSig(TeamTactics tc) {
      boolean want = tc.hasBoss() && tc.followBoss && tc.formation != FollowFormation.Type.NONE;
      return want ? key(tc.boss) + "|" + tc.formation + "|" + tc.formationSize : "";
   }

   public static void standDown(String teamName) {
      TeamManager.BotTeam team = TeamManager.get(teamName);
      if (team != null) {
         STOOD_DOWN.put(key(team.getName()), escortSig(team.tactics));
      }
   }

   public static void resume(String teamName) {
      if (teamName != null) {
         STOOD_DOWN.remove(key(teamName));
      }
   }

   public static boolean isStoodDown(String teamName) {
      return teamName != null && STOOD_DOWN.containsKey(key(teamName));
   }

   private static class_3222 bossPlayer(MinecraftServer server, TeamTactics tc) {
      if (!tc.hasBoss()) {
         return null;
      } else {
         class_3222 b = BotManager.resolvePlayerOrBotByName(server, tc.boss);
         return b != null && b.method_5805() ? b : null;
      }
   }

   private static String bossTarget(TeamTactics tc, class_3222 boss) {
      String t = BotManager.currentTargetName(tc.boss);
      if (t != null) {
         return t;
      } else {
         return boss.method_6052() instanceof class_3222 sp && sp.method_5805() && !sp.method_7325() && boss.field_6012 - boss.method_6083() < 200
            ? sp.method_5477().getString()
            : null;
      }
   }

   private static String key(String s) {
      return s == null ? "" : s.toLowerCase(Locale.ROOT);
   }

   public static void onServerTick(MinecraftServer server) {
      if (++tickCounter % 10 == 0) {
         Set<String> live = new HashSet<>();

         for (TeamManager.BotTeam team : TeamManager.allTeams()) {
            live.add(key(team.getName()));
            applyBossEscort(team, team.tactics);
            applyTargets(server, team, team.tactics);
         }

         for (Entry<String, TeamFormationOrders.Escort> e : new ArrayList<>(ESCORTS.entrySet())) {
            if (!live.contains(e.getValue().team())) {
               releaseEscort(e.getKey());
            }
         }

         for (Entry<String, TeamFormationOrders.Lock> ex : new ArrayList<>(LOCKS.entrySet())) {
            if (!live.contains(ex.getValue().team())) {
               releaseLock(ex.getKey());
            }
         }

         ESCORT_SIG.keySet().retainAll(live);
         ESCORT_SEEN.keySet().retainAll(live);
         STOOD_DOWN.keySet().retainAll(live);
      }
   }

   private static void applyBossEscort(TeamManager.BotTeam team, TeamTactics tc) {
      String tk = key(team.getName());
      String base = escortSig(tc);
      String downAt = STOOD_DOWN.get(tk);
      if (downAt != null && !downAt.equals(base)) {
         STOOD_DOWN.remove(tk);
         downAt = null;
      }

      boolean want = !base.isEmpty() && downAt == null;
      String sig = want ? base : "";
      if (!sig.equals(ESCORT_SIG.getOrDefault(tk, ""))) {
         for (Entry<String, TeamFormationOrders.Escort> e : new ArrayList<>(ESCORTS.entrySet())) {
            if (e.getValue().team().equals(tk)) {
               releaseEscort(e.getKey());
            }
         }

         ESCORT_SEEN.put(tk, ConcurrentHashMap.newKeySet());
         ESCORT_SIG.put(tk, sig);
      }

      for (Entry<String, TeamFormationOrders.Escort> ex : new ArrayList<>(ESCORTS.entrySet())) {
         if (ex.getValue().team().equals(tk)) {
            String bot = ex.getValue().bot();
            if (!TeamManager.isMemberOfTeam(team.getName(), bot) || bot.equalsIgnoreCase(tc.boss)) {
               releaseEscort(ex.getKey());
            }
         }
      }

      if (want) {
         Set<String> seen = ESCORT_SEEN.computeIfAbsent(tk, k -> ConcurrentHashMap.newKeySet());

         for (String mate : team.getBotNames()) {
            if (!mate.equalsIgnoreCase(tc.boss) && seen.add(key(mate)) && BotManager.getFollowTarget(mate) == null) {
               BotManager.setFollowTarget(mate, tc.boss, tc.formation, tc.formationSize);
               ESCORTS.put(key(mate), new TeamFormationOrders.Escort(tk, tc.boss, mate));
            }
         }
      }
   }

   private static void releaseEscort(String botKey) {
      DETACHED.remove(botKey);
      TeamFormationOrders.Escort e = ESCORTS.remove(botKey);
      if (e != null) {
         String now = BotManager.getFollowTarget(e.bot());
         if (now != null && now.equalsIgnoreCase(e.boss())) {
            BotManager.clearFollowTarget(e.bot());
         }
      }
   }

   private static void applyTargets(MinecraftServer server, TeamManager.BotTeam team, TeamTactics tc) {
      class_3222 boss = bossPlayer(server, tc);
      String chosen = null;
      if (boss != null && tc.protectBoss) {
         chosen = attackerOf(boss, team);
      }

      if (chosen == null) {
         chosen = switch (tc.targetPriority) {
            case INDEPENDENT -> tc.focusBossTarget && boss != null ? bossTarget(tc, boss) : null;
            case BOSS_TARGET -> boss != null ? bossTarget(tc, boss) : null;
            case BOSS_ATTACKER -> boss != null ? attackerOf(boss, team) : null;
            case WEAKEST -> weakestEnemy(server, team, boss);
         };
      }

      if (chosen != null && (TeamManager.isMemberOfTeam(team.getName(), chosen) || allied(team, chosen))) {
         chosen = null;
      }

      String tk = key(team.getName());

      for (String mate : team.getBotNames()) {
         if (!mate.equalsIgnoreCase(tc.boss) || tc.targetPriority == TeamTactics.TargetPriority.WEAKEST) {
            String mk = key(mate);
            String held = BotManager.getAttackTarget(mate);
            if (chosen == null) {
               releaseLock(mk);
            } else if (held == null || !chosen.equalsIgnoreCase(held)) {
               if (!tc.maintainFormation && ESCORTS.containsKey(mk)) {
                  DETACHED.add(mk);
               }

               BotManager.setAttackTarget(mate, chosen, tc.maintainFormation);
               LOCKS.put(mk, new TeamFormationOrders.Lock(tk, chosen, mate));
            }
         }
      }

      for (Entry<String, TeamFormationOrders.Lock> e : new ArrayList<>(LOCKS.entrySet())) {
         if (e.getValue().team().equals(tk) && !TeamManager.isMemberOfTeam(team.getName(), e.getValue().bot())) {
            releaseLock(e.getKey());
         }
      }
   }

   public static boolean isTeamOrder(String botName, String target) {
      TeamFormationOrders.Lock l = LOCKS.get(key(botName));
      return l != null && target != null && l.target().equalsIgnoreCase(target);
   }

   private static void releaseLock(String botKey) {
      TeamFormationOrders.Lock l = LOCKS.remove(botKey);
      if (l != null) {
         String held = BotManager.getAttackTarget(l.bot());
         if (held != null && held.equalsIgnoreCase(l.target())) {
            BotManager.clearAttackTarget(l.bot());
         }

         TeamFormationOrders.Escort e = ESCORTS.get(botKey);
         if (DETACHED.remove(botKey) && e != null && BotManager.getFollowTarget(e.bot()) == null) {
            TeamManager.BotTeam team = TeamManager.get(e.team());
            if (team != null && team.tactics.formation != FollowFormation.Type.NONE) {
               BotManager.setFollowTarget(e.bot(), e.boss(), team.tactics.formation, team.tactics.formationSize);
            }
         }
      }
   }

   private static String attackerOf(class_3222 boss, TeamManager.BotTeam team) {
      if (boss.method_6065() instanceof class_3222 sp && sp.method_5805() && !sp.method_7325() && !sp.method_68878()) {
         String n = sp.method_5477().getString();
         return !TeamManager.isMemberOfTeam(team.getName(), n) && !allied(team, n) ? n : null;
      } else {
         return null;
      }
   }

   private static String weakestEnemy(MinecraftServer server, TeamManager.BotTeam team, class_3222 boss) {
      List<class_3222> mates = new ArrayList<>();
      if (boss == null) {
         for (String n : team.getBotNames()) {
            class_3222 p = BotManager.resolveTrackedBotPlayer(server, n);
            if (p != null && p.method_5805()) {
               mates.add(p);
            }
         }
      }

      class_3222 anchor = boss != null ? boss : (mates.isEmpty() ? null : mates.get(0));
      if (anchor == null) {
         return null;
      } else {
         double cy;
         double cz;
         double cx;
         if (boss != null) {
            cx = boss.method_23317();
            cy = boss.method_23318();
            cz = boss.method_23321();
         } else {
            cx = 0.0;
            cy = 0.0;
            cz = 0.0;

            for (class_3222 m : mates) {
               cx += m.method_23317();
               cy += m.method_23318();
               cz += m.method_23321();
            }

            cx /= mates.size();
            cy /= mates.size();
            cz /= mates.size();
         }

         boolean ignoreCreative = team.ignoreCreative;
         boolean targetBots = team.targetBots;
         boolean targetPlayers = team.targetPlayers;
         String best = null;
         double bestHp = Double.MAX_VALUE;

         for (class_3222 p : server.method_3760().method_14571()) {
            if (p.method_5805() && !p.method_7325() && p.method_51469() == anchor.method_51469() && (!ignoreCreative || !p.method_68878())) {
               String nx = p.method_5477().getString();
               if (!TeamManager.isMemberOfTeam(team.getName(), nx) && !allied(team, nx)) {
                  boolean isBot = McCompat.tags(p).contains("vexbot");
                  if (isBot ? targetBots : targetPlayers) {
                     double dx = p.method_23317() - cx;
                     double dy = p.method_23318() - cy;
                     double dz = p.method_23321() - cz;
                     if (!(dx * dx + dy * dy + dz * dz > 1024.0)) {
                        double hp = p.method_6032() + p.method_6067();
                        if (hp < bestHp) {
                           bestHp = hp;
                           best = nx;
                        }
                     }
                  }
               }
            }
         }

         return best;
      }
   }

   private static boolean allied(TeamManager.BotTeam team, String name) {
      TeamManager.BotTeam other = TeamManager.getTeamForMember(name);
      if (other == null) {
         return false;
      } else {
         for (String a : team.getAllies()) {
            if (a.equalsIgnoreCase(other.getName())) {
               return true;
            }
         }

         return false;
      }
   }

   public static TeamTactics tacticsFor(String botName) {
      TeamManager.BotTeam t = TeamManager.getTeamForBot(botName);
      return t == null ? null : t.tactics;
   }

   public static double regroupDistance(String botName, String followName) {
      TeamTactics tc = tacticsFor(botName);
      if (tc != null && tc.hasBoss() && tc.maintainFormation && followName != null) {
         return tc.boss.equalsIgnoreCase(followName) ? tc.regroupDistance : -1.0;
      } else {
         return -1.0;
      }
   }

   public static class_3222 leashTarget(MinecraftServer server, class_3222 bot, boolean returning) {
      String name = bot.method_5820();
      TeamManager.BotTeam team = TeamManager.getTeamForBot(name);
      TeamTactics tc = team == null ? null : team.tactics;
      if (tc == null || !tc.hasBoss() || !tc.followBoss || name.equalsIgnoreCase(tc.boss)) {
         return null;
      } else if (isStoodDown(team.getName())) {
         return null;
      } else {
         class_3222 boss = bossPlayer(server, tc);
         if (boss != null && boss.method_51469() == bot.method_51469()) {
            double limit = Math.max(4.0, tc.maxDistanceFromBoss);
            return bot.method_5739(boss) > (returning ? limit - 4.0 : limit) ? boss : null;
         } else {
            return null;
         }
      }
   }

   public static int slotIndex(
      MinecraftServer server, String botName, String leaderName, List<String> group, FollowFormation.Type formation, int rowWidth, boolean centreTaken
   ) {
      int plain = -1;

      for (int i = 0; i < group.size(); i++) {
         if (group.get(i).equalsIgnoreCase(botName)) {
            plain = i;
            break;
         }
      }

      TeamTactics tc = tacticsFor(botName);
      if (plain >= 0
         && tc != null
         && tc.rangedPositioning != TeamTactics.RangedPositioning.ANYWHERE
         && formation != FollowFormation.Type.NONE
         && group.size() >= 2) {
         String k = key(leaderName) + "|" + formation + "|" + rowWidth + "|" + tc.rangedPositioning + "|" + String.join(",", group);
         long tick = server.method_3780();
         TeamFormationOrders.SlotPlan plan = SLOT_PLANS.get(k);
         if (plan == null || plan.tick() != tick) {
            if (SLOT_PLANS.size() > 64) {
               SLOT_PLANS.clear();
            }

            plan = new TeamFormationOrders.SlotPlan(tick, plan(server, group, formation, rowWidth, tc.rangedPositioning, centreTaken));
            SLOT_PLANS.put(k, plan);
         }

         return plan.index().getOrDefault(key(botName), plain);
      } else {
         return plain;
      }
   }

   private static Map<String, Integer> plan(
      MinecraftServer server, List<String> group, FollowFormation.Type formation, int rowWidth, TeamTactics.RangedPositioning mode, boolean centreTaken
   ) {
      int n = group.size();
      boolean shift = centreTaken && FollowFormation.reservesCentre(formation);
      double[] rank = new double[n];

      for (int i = 0; i < n; i++) {
         double[] off = FollowFormation.localOffset(formation, shift ? i + 1 : i, shift ? n + 1 : n, rowWidth);
         rank[i] = mode == TeamTactics.RangedPositioning.BEHIND_FRONTLINE ? off[0] : -Math.hypot(off[0], off[1]);
      }

      Integer[] slots = new Integer[n];

      for (int i = 0; i < n; i++) {
         slots[i] = i;
      }

      Arrays.sort(slots, (a, b) -> Double.compare(rank[a], rank[b]));
      List<String> ordered = new ArrayList<>(n);
      List<String> archers = new ArrayList<>();

      for (String g : group) {
         if (isArcher(server, g)) {
            archers.add(g);
         } else {
            ordered.add(g);
         }
      }

      ordered.addAll(archers);
      Map<String, Integer> out = new HashMap<>();

      for (int j = 0; j < n; j++) {
         out.put(key(ordered.get(j)), slots[j]);
      }

      return out;
   }

   private static boolean isArcher(MinecraftServer server, String name) {
      class_3222 p = BotManager.resolveTrackedBotPlayer(server, name);
      if (p == null) {
         return false;
      } else {
         boolean bow = false;
         boolean melee = false;

         for (int i = 0; i < 9; i++) {
            class_1799 st = p.method_31548().method_5438(i);
            if (!st.method_7960()) {
               if (st.method_31574(class_1802.field_8102) || st.method_31574(class_1802.field_8399)) {
                  bow = true;
               }

               if (st.method_31573(class_3489.field_42611)
                  || st.method_31573(class_3489.field_42612)
                  || st.method_31573(class_3489.field_63257)
                  || st.method_31574(class_1802.field_49814)
                  || st.method_31574(class_1802.field_8547)) {
                  melee = true;
               }
            }
         }

         return bow && !melee;
      }
   }

   public static int groupAction(MinecraftServer server, String teamName, TeamTactics.GroupAction action) {
      TeamManager.BotTeam team = TeamManager.get(teamName);
      if (team == null) {
         return 0;
      } else {
         int n = 0;

         for (String botName : team.getBotNames()) {
            class_3222 bot = BotManager.resolveTrackedBotPlayer(server, botName);
            if (bot != null) {
               switch (action) {
                  case JUMP:
                     BotCommands.jumpOnce(server, botName);
                     break;
                  case SWING:
                     McCompat.swing(bot, class_1268.field_5808);
                     break;
                  case WAVE:
                     McCompat.swing(bot, class_1268.field_5808);
                     BotCommands.jumpOnce(server, botName);
                     break;
                  case CROUCH:
                     bot.method_5660(!bot.method_5715());
                  case NONE:
               }

               n++;
            }
         }

         return n;
      }
   }

   private record Escort(String team, String boss, String bot) {
   }

   private record Lock(String team, String target, String bot) {
   }

   private record SlotPlan(long tick, Map<String, Integer> index) {
   }
}
