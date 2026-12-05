package vexbot.team;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.class_1297;
import net.minecraft.class_1937;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.bot.BotManager;

public final class TeamTargetBalancer {
   private static final long MOVE_COOLDOWN_MS = 10000L;
   private static final double GEAR_GAP = 0.15;
   private static final int MAX_SWAPS_PER_PASS = 2;
   private static final double TRAVEL_WEIGHT = 0.05;
   private static final Map<String, Long> LAST_MOVED = new HashMap<>();

   private TeamTargetBalancer() {
   }

   public static synchronized void rebalanceAll(MinecraftServer server) {
      for (TeamManager.BotTeam team : TeamManager.allTeams()) {
         rebalance(server, team.getName());
      }
   }

   public static synchronized void tick(MinecraftServer server) {
      for (TeamManager.BotTeam team : TeamManager.allTeams()) {
         boolean splits = team.getMode() == TeamManager.TargetMode.SPECIFIC || team.getMode() == TeamManager.TargetMode.SPECIFIC_TEAMS;
         if (splits || !team.getBotTargetAssignments().isEmpty()) {
            rebalance(server, team.getName());
         }
      }
   }

   public static synchronized void rebalance(MinecraftServer server, String teamName) {
      TeamManager.BotTeam team = TeamManager.get(teamName);
      if (team != null) {
         List<class_3222> live = new ArrayList<>();

         for (String botName : team.getBotNames()) {
            class_3222 bot = BotManager.resolveTrackedBotPlayer(server, botName);
            if (bot != null && bot.method_5805() && !bot.method_7325()) {
               live.add(bot);
            }
         }

         if (live.isEmpty()) {
            team.clearTargetAssignments();
         } else {
            Map<class_1937, Integer> perLevel = new HashMap<>();

            for (class_3222 b : live) {
               perLevel.merge(b.method_51469(), 1, Integer::sum);
            }

            class_1937 home = Collections.max(perLevel.entrySet(), Entry.comparingByValue()).getKey();
            List<class_3222> targetPlayers = new ArrayList<>();

            for (class_3222 t : resolveTargetPlayers(server, team)) {
               if (t.method_51469() == home) {
                  targetPlayers.add(t);
               }
            }

            if (targetPlayers.size() < 2) {
               team.clearTargetAssignments();
            } else {
               List<String> targets = new ArrayList<>();

               for (class_3222 tx : targetPlayers) {
                  targets.add(tx.method_5477().getString());
               }

               List<TeamTargetBalancer.ScoredBot> bots = new ArrayList<>();

               for (class_3222 b : live) {
                  if (b.method_51469() == home) {
                     double[] d = new double[targetPlayers.size()];

                     for (int i = 0; i < d.length; i++) {
                        d[i] = b.method_5739((class_1297)targetPlayers.get(i));
                     }

                     bots.add(new TeamTargetBalancer.ScoredBot(b.method_5820(), BotCombatScoring.score(b), d));
                  }
               }

               if (bots.size() < 2) {
                  team.clearTargetAssignments();
               } else {
                  int n = targets.size();
                  Map<String, Integer> sideOf = new HashMap<>();
                  Map<String, String> old = team.getBotTargetAssignments();
                  List<TeamTargetBalancer.ScoredBot> unplaced = new ArrayList<>();

                  for (TeamTargetBalancer.ScoredBot sb : bots) {
                     int side = indexOfTarget(targets, pinOf(old, sb.name));
                     if (side >= 0) {
                        sideOf.put(sb.name, side);
                     } else {
                        unplaced.add(sb);
                     }
                  }

                  int[] count = new int[n];
                  double[] power = new double[n];

                  for (TeamTargetBalancer.ScoredBot sbx : bots) {
                     Integer s = sideOf.get(sbx.name);
                     if (s != null) {
                        count[s]++;
                        power[s] += sbx.power;
                     }
                  }

                  unplaced.sort((ax, bx) -> Double.compare(bx.power, ax.power));

                  for (TeamTargetBalancer.ScoredBot sbxx : unplaced) {
                     int s = placeSide(sbxx, count, power);
                     sideOf.put(sbxx.name, s);
                     count[s]++;
                     power[s] += sbxx.power;
                  }

                  long now = System.currentTimeMillis();

                  for (int guard = 0; guard < bots.size(); guard++) {
                     int big = 0;
                     int small = 0;

                     for (int i = 1; i < n; i++) {
                        if (count[i] > count[big]) {
                           big = i;
                        }

                        if (count[i] < count[small]) {
                           small = i;
                        }
                     }

                     if (count[big] - count[small] <= 1) {
                        break;
                     }

                     double want = (power[big] - power[small]) / 2.0;
                     TeamTargetBalancer.ScoredBot pick = null;
                     double pickScore = Double.MAX_VALUE;

                     for (TeamTargetBalancer.ScoredBot sbxx : bots) {
                        if (sideOf.get(sbxx.name) == big) {
                           double score = Math.abs(sbxx.power - want) + 0.05 * sbxx.dist[small];
                           if (score < pickScore) {
                              pickScore = score;
                              pick = sbxx;
                           }
                        }
                     }

                     if (pick == null) {
                        break;
                     }

                     sideOf.put(pick.name, small);
                     count[big]--;
                     count[small]++;
                     power[big] -= pick.power;
                     power[small] += pick.power;
                     LAST_MOVED.put(pick.name.toLowerCase(Locale.ROOT), now);
                  }

                  for (int swaps = 0; swaps < 2; swaps++) {
                     int strong = 0;
                     int weak = 0;

                     for (int i = 1; i < n; i++) {
                        if (power[i] > power[strong]) {
                           strong = i;
                        }

                        if (power[i] < power[weak]) {
                           weak = i;
                        }
                     }

                     double gap = power[strong] - power[weak];
                     double avg = 0.0;

                     for (double p : power) {
                        avg += p;
                     }

                     avg /= n;
                     if (strong == weak || avg <= 0.0 || gap < 0.15 * avg) {
                        break;
                     }

                     TeamTargetBalancer.ScoredBot bestA = null;
                     TeamTargetBalancer.ScoredBot bestB = null;
                     double bestGap = gap;

                     for (TeamTargetBalancer.ScoredBot a : bots) {
                        if (sideOf.get(a.name) == strong && !recentlyMoved(a.name, now)) {
                           for (TeamTargetBalancer.ScoredBot bx : bots) {
                              if (sideOf.get(bx.name) == weak && !recentlyMoved(bx.name, now)) {
                                 double d = a.power - bx.power;
                                 if (!(d <= 0.0)) {
                                    double newGap = Math.abs(gap - 2.0 * d);
                                    double travel = a.dist[weak] + bx.dist[strong] - (a.dist[strong] + bx.dist[weak]);
                                    double score = newGap + 0.05 * Math.max(0.0, travel);
                                    if (newGap < gap * 0.75 && score < bestGap) {
                                       bestGap = score;
                                       bestA = a;
                                       bestB = bx;
                                    }
                                 }
                              }
                           }
                        }
                     }

                     if (bestA == null) {
                        break;
                     }

                     sideOf.put(bestA.name, weak);
                     sideOf.put(bestB.name, strong);
                     power[strong] += bestB.power - bestA.power;
                     power[weak] += bestA.power - bestB.power;
                     LAST_MOVED.put(bestA.name.toLowerCase(Locale.ROOT), now);
                     LAST_MOVED.put(bestB.name.toLowerCase(Locale.ROOT), now);
                  }

                  team.clearTargetAssignments();

                  for (TeamTargetBalancer.ScoredBot sbxxx : bots) {
                     team.setTargetAssignment(sbxxx.name, targets.get(sideOf.get(sbxxx.name)));
                  }

                  if (LAST_MOVED.size() > 4096) {
                     LAST_MOVED.values().removeIf(tx -> now - tx > 10000L);
                  }
               }
            }
         }
      }
   }

   public static synchronized boolean isSplitTarget(MinecraftServer server, TeamManager.BotTeam team, String name) {
      if (team != null && name != null) {
         if (team.getMode() == TeamManager.TargetMode.SPECIFIC_TEAMS) {
            return isSplitTeamTarget(server, team, name);
         } else {
            List<String> targets = resolveTargets(server, team);
            return targets.size() >= 2 && indexOfTarget(targets, name) >= 0;
         }
      } else {
         return false;
      }
   }

   private static boolean isSplitTeamTarget(MinecraftServer server, TeamManager.BotTeam team, String name) {
      Set<String> wanted = new HashSet<>();

      for (String t : team.getTargetTeamNames()) {
         wanted.add(t.toLowerCase(Locale.ROOT));
      }

      Set<String> allies = new HashSet<>();

      for (String a : team.getAllies()) {
         allies.add(a.toLowerCase(Locale.ROOT));
      }

      TeamManager.BotTeam lastTeam = null;
      boolean lastWanted = false;
      int count = 0;
      boolean named = false;

      for (class_3222 p : server.method_3760().method_14571()) {
         boolean nameHit = !named && p.method_5820().equalsIgnoreCase(name);
         if (count < 2 || nameHit) {
            TeamManager.BotTeam theirs = TeamManager.getTeamForMember(p.method_5820());
            if (theirs != null && theirs != team) {
               if (theirs != lastTeam) {
                  String key = theirs.getName().toLowerCase(Locale.ROOT);
                  lastWanted = wanted.contains(key) && !allies.contains(key);
                  lastTeam = theirs;
               }

               if (lastWanted && p.method_5805() && !p.method_7325() && (!team.ignoreCreative || !p.method_68878())) {
                  count++;
                  if (nameHit) {
                     named = true;
                  }

                  if (named && count >= 2) {
                     return true;
                  }
               }
            }
         }
      }

      return false;
   }

   private static List<String> resolveTargets(MinecraftServer server, TeamManager.BotTeam team) {
      List<String> out = new ArrayList<>();

      for (class_3222 p : resolveTargetPlayers(server, team)) {
         out.add(p.method_5477().getString());
      }

      return out;
   }

   private static List<class_3222> resolveTargetPlayers(MinecraftServer server, TeamManager.BotTeam team) {
      List<class_3222> out = new ArrayList<>();
      if (team.getMode() == TeamManager.TargetMode.SPECIFIC) {
         for (String name : team.getTargetNames()) {
            class_3222 p = BotManager.resolveNonBotPlayerByName(server, name);
            if (p == null) {
               p = BotManager.resolveTrackedBotPlayer(server, name);
            }

            addIfLive(out, p, team.ignoreCreative);
         }
      } else if (team.getMode() == TeamManager.TargetMode.SPECIFIC_TEAMS) {
         Set<String> wanted = new HashSet<>();

         for (String t : team.getTargetTeamNames()) {
            wanted.add(t.toLowerCase(Locale.ROOT));
         }

         Set<String> allies = new HashSet<>();

         for (String a : team.getAllies()) {
            allies.add(a.toLowerCase(Locale.ROOT));
         }

         for (class_3222 p : server.method_3760().method_14571()) {
            TeamManager.BotTeam theirs = TeamManager.getTeamForMember(p.method_5820());
            if (theirs != null && theirs != team) {
               String key = theirs.getName().toLowerCase(Locale.ROOT);
               if (wanted.contains(key) && !allies.contains(key)) {
                  addIfLive(out, p, team.ignoreCreative);
               }
            }
         }
      }

      out.sort(Comparator.comparing(px -> px.method_5477().getString()));
      return out;
   }

   private static void addIfLive(List<class_3222> out, class_3222 p, boolean ignoreCreative) {
      if (p != null && p.method_5805() && !p.method_7325() && (!ignoreCreative || !p.method_68878())) {
         if (!out.contains(p)) {
            out.add(p);
         }
      }
   }

   private static String pinOf(Map<String, String> pins, String botName) {
      for (Entry<String, String> e : pins.entrySet()) {
         if (e.getKey() != null && e.getKey().equalsIgnoreCase(botName)) {
            return e.getValue();
         }
      }

      return null;
   }

   private static int placeSide(TeamTargetBalancer.ScoredBot sb, int[] count, double[] power) {
      int min = Integer.MAX_VALUE;

      for (int c : count) {
         min = Math.min(min, c);
      }

      int nearest = -1;
      int weakest = -1;
      double avg = 0.0;

      for (double p : power) {
         avg += p;
      }

      avg /= power.length;

      for (int i = 0; i < count.length; i++) {
         if (count[i] == min) {
            if (nearest < 0 || sb.dist[i] < sb.dist[nearest]) {
               nearest = i;
            }

            if (weakest < 0 || power[i] < power[weakest] - 1.0E-6) {
               weakest = i;
            }
         }
      }

      return power[nearest] - power[weakest] > 0.15 * Math.max(avg, 1.0) ? weakest : nearest;
   }

   private static boolean recentlyMoved(String botName, long now) {
      Long t = LAST_MOVED.get(botName.toLowerCase(Locale.ROOT));
      return t != null && now - t < 10000L;
   }

   private static int indexOfTarget(List<String> targets, String pinned) {
      if (pinned == null) {
         return -1;
      } else {
         for (int i = 0; i < targets.size(); i++) {
            if (targets.get(i).equalsIgnoreCase(pinned)) {
               return i;
            }
         }

         return -1;
      }
   }

   private record ScoredBot(String name, double power, double[] dist) {
   }
}
