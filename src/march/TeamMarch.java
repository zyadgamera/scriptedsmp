package vexbot.march;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.class_243;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.bot.BotManager;
import vexbot.bot.ai.FollowFormation;
import vexbot.i18n.VexText;
import vexbot.nav.VexNav;
import vexbot.team.TeamManager;
import vexbot.util.BotCommands;

public final class TeamMarch {
   private static final double FORWARD_PULL = 6.0;
   private static final double SOLO_ARRIVE = 1.6;
   private static final double FORM_COLLAPSE_DIST = 10.0;
   private static final double ARRIVE_TEAM = 4.0;
   private static final double VERTICAL_ARRIVE = 2.0;
   private static final double SPOT_VERTICAL_ARRIVE = 1.2;
   private static final double SLOT_ENTER = 0.45;
   private static final double SLOT_LEAVE = 0.9;
   private static final double WALK_IN_DIST = 6.0;
   private static final double PACK_SPREAD = 32.0;
   private static final Map<String, TeamMarch.March> MARCHES = new HashMap<>();
   private static final Map<String, TeamMarch.March> SOLO = new HashMap<>();
   private static final Map<String, MarchTunneler> DIGGERS = new HashMap<>();
   private static final double SLOT_TOLERANCE = 1.6;
   private static final double FORMED_FRACTION = 0.8;

   private TeamMarch() {
   }

   private static String key(String s) {
      return s.toLowerCase(Locale.ROOT);
   }

   public static TeamMarch.March start(
      TeamManager.BotTeam team, TeamMarch.Destination dest, String dimension, FollowFormation.Type formation, int rowWidth, TeamMarch.Arrival arrival
   ) {
      List<String> order = new ArrayList<>(team.getBotNames());
      order.sort(String.CASE_INSENSITIVE_ORDER);
      TeamMarch.March m = new TeamMarch.March(team.getName(), dest, dimension, formation, rowWidth, order, arrival == null ? TeamMarch.Arrival.hold() : arrival);
      MARCHES.put(key(team.getName()), m);
      return m;
   }

   public static TeamMarch.March startSolo(String botName, TeamMarch.Destination dest, String dimension, TeamMarch.Arrival arrival) {
      TeamMarch.March m = new TeamMarch.March(
         botName, dest, dimension, FollowFormation.Type.NONE, 0, List.of(botName), arrival == null ? TeamMarch.Arrival.hold() : arrival
      );
      SOLO.put(key(botName), m);
      return m;
   }

   public static TeamMarch.March stopSolo(String botName) {
      TeamMarch.March m = SOLO.remove(key(botName));
      MarchTunneler d = DIGGERS.remove(key(botName));
      if (d != null) {
         d.reset();
      }

      return m;
   }

   public static TeamMarch.March getSolo(String botName) {
      return SOLO.get(key(botName));
   }

   public static TeamMarch.March stop(String teamName) {
      TeamMarch.March m = MARCHES.remove(key(teamName));
      if (m != null) {
         for (String bot : m.order) {
            MarchTunneler d = DIGGERS.remove(key(bot));
            if (d != null) {
               d.reset();
            }
         }
      }

      return m;
   }

   public static TeamMarch.March get(String teamName) {
      pruneDeadTeams();
      return MARCHES.get(key(teamName));
   }

   public static boolean any() {
      return !MARCHES.isEmpty();
   }

   public static List<TeamMarch.March> all() {
      pruneDeadTeams();
      return new ArrayList<>(MARCHES.values());
   }

   public static boolean tick(class_3222 bot, MinecraftServer server, Consumer<class_243> chase) {
      if (MARCHES.isEmpty() && SOLO.isEmpty()) {
         if (!DIGGERS.isEmpty()) {
            releaseDigger(bot.method_5477().getString());
         }

         return false;
      } else {
         String botName = bot.method_5477().getString();
         TeamMarch.March m = marchFor(botName);
         if (m != null && !m.arrived) {
            if (!bot.method_51469().method_27983().method_29177().toString().equals(m.dimension)) {
               releaseDigger(botName);
               return false;
            } else {
               TeamMarch.TeamView v = teamView(server, m);
               if (v == null) {
                  releaseDigger(botName);
                  return false;
               } else {
                  class_243 dest = v.dest();
                  List<class_3222> marchers = v.marchers();
                  class_243 centre = v.centre();
                  double teamToDest = v.teamToDest();
                  class_3222 destPlayer = v.destPlayer();
                  boolean canReach = destPlayer == null || bot.method_6057(destPlayer);
                  boolean teamCanReach = v.teamCanReach();
                  class_243 heading = v.heading();
                  float yaw = v.yaw();
                  boolean centred = v.centred();
                  float shapeYaw = v.shapeYaw();
                  boolean atDest = v.atDest();
                  if (atDest && teamCanReach) {
                     m.arrived = true;

                     for (class_3222 p : marchers) {
                        String n = p.method_5477().getString();
                        BotCommands.stopMoving(server, n);
                        MarchTunneler d = DIGGERS.remove(key(n));
                        if (d != null) {
                           d.reset();
                        }
                     }

                     fireArrival(server, m);
                     if (m.order.size() == 1) {
                        SOLO.remove(key(m.order.get(0)));
                     }

                     return true;
                  } else {
                     double lead = Math.min(deepestSlot(m) + 6.0, teamToDest);
                     class_243 anchor = centre.method_1019(heading.method_1021(lead));
                     int slot = slotOf(m, botName);
                     if (slot < 0) {
                        releaseDigger(botName);
                        return false;
                     } else {
                        class_243 goal = m.formation == FollowFormation.Type.NONE
                           ? dest
                           : FollowFormation.slotWorld(m.formation, slot, m.order.size(), m.rowWidth, centred ? dest : anchor, centred ? shapeYaw : yaw);
                        if (!centred && teamToDest < 10.0) {
                           double keep = teamToDest / 10.0;
                           goal = new class_243(
                              dest.field_1352 + (goal.field_1352 - dest.field_1352) * keep,
                              goal.field_1351,
                              dest.field_1350 + (goal.field_1350 - dest.field_1350) * keep
                           );
                        }

                        goal = new class_243(goal.field_1352, dest.field_1351, goal.field_1350);
                        String k = key(botName);
                        if (m.formation != FollowFormation.Type.NONE
                           && bot.method_24828()
                           && Math.abs(bot.method_23318() - dest.field_1351) <= 2.0
                           && horiz(bot.method_73189(), goal) <= (m.settled.contains(k) ? 0.9 : 0.45)) {
                           m.settled.add(k);
                           releaseDigger(botName);
                           BotCommands.stopMoving(server, botName);
                           bot.method_5728(false);
                           float face = centred ? shapeYaw : yaw;
                           bot.method_36456(face);
                           bot.method_5847(face);
                           bot.method_5636(face);
                           return true;
                        } else {
                           m.settled.remove(k);
                           double myDist = horiz(bot.method_73189(), dest);
                           boolean above = !m.destination.isPlayer() && bot.method_23318() - dest.field_1351 > 2.0;
                           if (!vexbot.BotSettings.gotoMining || VexNav.onRoute(bot, dest)) {
                              releaseDigger(bot.method_5820());
                           } else if ((myDist > arriveRadius(m) || !canReach || above) && digger(bot, server).tick(dest, myDist)) {
                              return true;
                           }

                           chase.accept(goal);
                           bot.method_5728(teamToDest > 6.0);
                           return true;
                        }
                     }
                  }
               }
            }
         } else {
            releaseDigger(botName);
            return false;
         }
      }
   }

   private static TeamMarch.TeamView teamView(MinecraftServer server, TeamMarch.March m) {
      int now = server.method_3780();
      if (m.viewTick == now) {
         return m.view;
      } else {
         m.viewTick = now;
         m.view = null;
         class_243 dest = destinationPos(server, m);
         if (dest == null) {
            return null;
         } else {
            List<class_3222> marchers = liveMarchers(server, m);
            if (marchers.isEmpty()) {
               return null;
            } else {
               class_243 centre = packCentre(marchers, dest);
               double teamToDest = horiz(centre, dest);
               class_3222 destPlayer = m.destination.isPlayer() ? findPlayer(server, m.destination.playerName()) : null;
               boolean teamCanReach = destPlayer == null;
               if (destPlayer != null) {
                  for (class_3222 p : marchers) {
                     if (p.method_6057(destPlayer)) {
                        teamCanReach = true;
                        break;
                     }
                  }
               }

               class_243 toDest = dest.method_1020(centre);
               double flat = Math.sqrt(toDest.field_1352 * toDest.field_1352 + toDest.field_1350 * toDest.field_1350);
               class_243 heading = flat < 0.001 ? new class_243(0.0, 0.0, 1.0) : new class_243(toDest.field_1352 / flat, 0.0, toDest.field_1350 / flat);
               float yaw = (float)Math.toDegrees(Math.atan2(-heading.field_1352, heading.field_1350));
               boolean centred = FollowFormation.isCentred(m.formation);
               float shapeYaw = FollowFormation.worldAligned(m.formation) ? 0.0F : yaw;
               boolean atDest = centred ? formedUp(marchers, m, dest, shapeYaw) : teamToDest <= arriveRadius(m);
               if (!m.destination.isPlayer()) {
                  if (Math.abs(centre.field_1351 - dest.field_1351) > 1.2) {
                     atDest = false;
                  }

                  for (class_3222 px : marchers) {
                     if (!px.method_24828()) {
                        atDest = false;
                     }
                  }
               }

               m.view = new TeamMarch.TeamView(dest, marchers, centre, teamToDest, destPlayer, teamCanReach, heading, yaw, centred, shapeYaw, atDest);
               return m.view;
            }
         }
      }
   }

   private static void releaseDigger(String botName) {
      if (!DIGGERS.isEmpty()) {
         MarchTunneler d = DIGGERS.remove(key(botName));
         if (d != null) {
            d.reset();
         }
      }
   }

   private static TeamMarch.March marchFor(String botName) {
      TeamMarch.March solo = SOLO.get(key(botName));
      if (solo != null) {
         return solo;
      } else {
         TeamManager.BotTeam team = TeamManager.getTeamForBot(botName);
         return team == null ? null : MARCHES.get(key(team.getName()));
      }
   }

   public static boolean hasOrder(String botName) {
      if (MARCHES.isEmpty() && SOLO.isEmpty()) {
         return false;
      } else {
         TeamMarch.March m = marchFor(botName);
         return m != null && !m.arrived;
      }
   }

   public static class_243 destinationPos(MinecraftServer server, TeamMarch.March m) {
      if (!m.destination.isPlayer()) {
         return m.destination.pos();
      } else {
         class_3222 p = findPlayer(server, m.destination.playerName());
         if (p == null) {
            return null;
         } else {
            return !p.method_51469().method_27983().method_29177().toString().equals(m.dimension) ? null : p.method_73189();
         }
      }
   }

   private static List<class_3222> liveMarchers(MinecraftServer server, TeamMarch.March m) {
      List<class_3222> out = new ArrayList<>(m.order.size());

      for (String n : m.order) {
         class_3222 p = findPlayer(server, n);
         if (p != null && p.method_5805() && marchFor(n) == m && p.method_51469().method_27983().method_29177().toString().equals(m.dimension)) {
            out.add(p);
         }
      }

      return out;
   }

   private static int slotOf(TeamMarch.March m, String botName) {
      if (m.slotIndex == null) {
         Map<String, Integer> idx = new HashMap<>();
         boolean ascii = true;

         for (int i = 0; i < m.order.size(); i++) {
            String n = m.order.get(i);
            if (!isAscii(n)) {
               ascii = false;
               break;
            }

            idx.putIfAbsent(n.toLowerCase(Locale.ROOT), i);
         }

         m.slotIndex = idx;
         m.slotIndexAscii = ascii;
      }

      if (m.slotIndexAscii && isAscii(botName)) {
         Integer i = m.slotIndex.get(botName.toLowerCase(Locale.ROOT));
         return i != null ? i : -1;
      } else {
         for (int i = 0; i < m.order.size(); i++) {
            if (m.order.get(i).equalsIgnoreCase(botName)) {
               return i;
            }
         }

         return -1;
      }
   }

   private static boolean isAscii(String s) {
      for (int i = 0; i < s.length(); i++) {
         if (s.charAt(i) >= 128) {
            return false;
         }
      }

      return true;
   }

   private static class_3222 findPlayer(MinecraftServer server, String name) {
      class_3222 exact = server.method_3760().method_14566(name);
      if (exact != null) {
         return exact;
      } else {
         for (class_3222 p : server.method_3760().method_14571()) {
            if (p.method_5477().getString().equalsIgnoreCase(name)) {
               return p;
            }
         }

         return null;
      }
   }

   private static void fireArrival(MinecraftServer server, TeamMarch.March m) {
      if (m.arrival != null && m.arrival.kind() != TeamMarch.Arrival.Kind.HOLD) {
         if (m.arrival.kind() == TeamMarch.Arrival.Kind.ATTACK) {
            String target = m.arrival.target();

            for (String bot : m.order) {
               if (marchFor(bot) == m && !TeamManager.isAlliedWithBot(bot, target)) {
                  BotManager.setAttackTarget(bot, target);
               }
            }

            server.method_3760().method_43514(VexText.literal("[VexBot] Team §e" + m.teamName + "§r arrived — attacking §e" + target + "§r."), false);
         }
      }
   }

   private static boolean formedUp(List<class_3222> marchers, TeamMarch.March m, class_243 dest, float yaw) {
      if (marchers.isEmpty()) {
         return false;
      } else {
         int inPlace = 0;

         for (class_3222 p : marchers) {
            int slot = slotOf(m, p.method_5477().getString());
            if (slot >= 0) {
               class_243 want = FollowFormation.slotWorld(m.formation, slot, m.order.size(), m.rowWidth, dest, yaw);
               if (horiz(p.method_73189(), want) <= 1.6) {
                  inPlace++;
               }
            }
         }

         return inPlace >= Math.max(1, (int)Math.ceil(marchers.size() * 0.8));
      }
   }

   private static double deepestSlot(TeamMarch.March m) {
      if (!Double.isNaN(m.deepest)) {
         return m.deepest;
      } else {
         double deepest = 0.0;
         int n = Math.max(1, m.order.size());

         for (int i = 0; i < n; i++) {
            double back = FollowFormation.localOffset(m.formation, i, n, m.rowWidth)[0];
            if (back > deepest) {
               deepest = back;
            }
         }

         m.deepest = deepest;
         return deepest;
      }
   }

   private static MarchTunneler digger(class_3222 bot, MinecraftServer server) {
      String k = key(bot.method_5477().getString());
      MarchTunneler d = DIGGERS.get(k);
      if (d == null || !d.isFor(bot)) {
         d = new MarchTunneler(bot, server);
         DIGGERS.put(k, d);
      }

      return d;
   }

   private static double arriveRadius(TeamMarch.March m) {
      return Math.max(1.6, Math.min(4.0, 1.0 + 0.6 * m.order.size()));
   }

   private static double horiz(class_243 a, class_243 b) {
      double dx = a.field_1352 - b.field_1352;
      double dz = a.field_1350 - b.field_1350;
      return Math.sqrt(dx * dx + dz * dz);
   }

   private static class_243 packCentre(List<class_3222> marchers, class_243 dest) {
      class_3222 front = null;
      double best = Double.POSITIVE_INFINITY;

      for (class_3222 p : marchers) {
         double d = horiz(p.method_73189(), dest);
         if (d < best) {
            best = d;
            front = p;
         }
      }

      if (front == null) {
         return dest;
      } else {
         double x = 0.0;
         double y = 0.0;
         double z = 0.0;
         int n = 0;

         for (class_3222 px : marchers) {
            if (!(horiz(px.method_73189(), front.method_73189()) > 32.0)) {
               x += px.method_23317();
               y += px.method_23318();
               z += px.method_23321();
               n++;
            }
         }

         return new class_243(x / n, y / n, z / n);
      }
   }

   public static void pruneDeadTeams() {
      for (String k : new ArrayList<>(MARCHES.keySet())) {
         if (!teamExists(k)) {
            stop(k);
         }
      }
   }

   private static boolean teamExists(String name) {
      if (TeamManager.get(name) != null) {
         return true;
      } else {
         for (String tn : TeamManager.teamNames()) {
            if (tn.equalsIgnoreCase(name)) {
               return true;
            }
         }

         return false;
      }
   }

   public record Arrival(TeamMarch.Arrival.Kind kind, String target) {
      public static TeamMarch.Arrival hold() {
         return new TeamMarch.Arrival(TeamMarch.Arrival.Kind.HOLD, null);
      }

      public static TeamMarch.Arrival attack(String target) {
         return new TeamMarch.Arrival(TeamMarch.Arrival.Kind.ATTACK, target);
      }

      public static enum Kind {
         HOLD,
         ATTACK;
      }
   }

   public record Destination(class_243 pos, String playerName) {
      public static TeamMarch.Destination at(class_243 pos) {
         return new TeamMarch.Destination(pos, null);
      }

      public static TeamMarch.Destination following(String name) {
         return new TeamMarch.Destination(null, name);
      }

      public boolean isPlayer() {
         return this.playerName != null;
      }
   }

   public static final class March {
      public final String teamName;
      public final TeamMarch.Destination destination;
      public final String dimension;
      public final FollowFormation.Type formation;
      public final int rowWidth;
      public final List<String> order;
      public final TeamMarch.Arrival arrival;
      public boolean arrived = false;
      private final Set<String> settled = new HashSet<>();
      private double deepest = Double.NaN;
      private Map<String, Integer> slotIndex;
      private boolean slotIndexAscii;
      private int viewTick = Integer.MIN_VALUE;
      private TeamMarch.TeamView view;

      March(
         String teamName,
         TeamMarch.Destination destination,
         String dimension,
         FollowFormation.Type formation,
         int rowWidth,
         List<String> order,
         TeamMarch.Arrival arrival
      ) {
         this.arrival = arrival;
         this.teamName = teamName;
         this.destination = destination;
         this.dimension = dimension;
         this.formation = formation;
         this.rowWidth = rowWidth;
         this.order = order;
      }
   }

   private record TeamView(
      class_243 dest,
      List<class_3222> marchers,
      class_243 centre,
      double teamToDest,
      class_3222 destPlayer,
      boolean teamCanReach,
      class_243 heading,
      float yaw,
      boolean centred,
      float shapeYaw,
      boolean atDest
   ) {
   }
}
