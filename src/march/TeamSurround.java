package vexbot.march;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.minecraft.class_1309;
import net.minecraft.class_243;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.bot.BotManager;
import vexbot.i18n.VexText;
import vexbot.team.TeamManager;
import vexbot.util.BotCommands;

public final class TeamSurround {
   public static final double DEFAULT_RADIUS = 8.0;
   public static final double MIN_RADIUS = 4.0;
   public static final double MAX_RADIUS = 32.0;
   public static final double DEFAULT_ENGAGE = 4.0;
   private static final double SLOT_ARRIVE = 1.2;
   private static final int HIT_TICKS = 20;
   private static final double ARC_STEP = Math.toRadians(40.0);
   private static final Map<String, TeamSurround.Surround> BY_TEAM = new ConcurrentHashMap<>();

   private TeamSurround() {
   }

   private static String key(String s) {
      return s.toLowerCase(Locale.ROOT);
   }

   public static TeamSurround.Surround start(String teamName, String target, double radius, double engageDist) {
      TeamSurround.Surround s = new TeamSurround.Surround(teamName, target, radius, engageDist);
      BY_TEAM.put(key(teamName), s);
      return s;
   }

   public static TeamSurround.Surround stop(String teamName) {
      return BY_TEAM.remove(key(teamName));
   }

   public static TeamSurround.Surround get(String teamName) {
      return BY_TEAM.get(key(teamName));
   }

   private static TeamSurround.Surround forBot(String botName) {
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
         String name = bot.method_5477().getString();
         TeamSurround.Surround s = forBot(name);
         if (s == null) {
            return false;
         } else {
            class_3222 target = server.method_3760().method_14566(s.target);
            if (target != null && target.method_5805() && !target.method_7325()) {
               if (target.method_51469() != bot.method_51469()) {
                  return false;
               } else {
                  List<class_3222> ring = liveRing(server, s, target);
                  if (ring.isEmpty()) {
                     return false;
                  } else {
                     if (!s.placed || !s.ring.contains(name)) {
                        place(s, ring, target);
                     }

                     int now = server.method_3780();
                     if (s.checkedTick != now) {
                        s.checkedTick = now;

                        for (class_3222 m : ring) {
                           boolean close = s.settled.contains(m.method_5477().getString().toLowerCase(Locale.ROOT)) && m.method_5739(target) <= s.engageDist;
                           boolean hit = m.method_6065() == target && m.field_6012 - m.method_6117() <= 20;
                           if (close || hit) {
                              engage(server, s, ring, target, close ? "came too close" : "attacked");
                              return false;
                           }
                        }
                     }

                     class_1309 hurtBy = bot.method_6065();
                     if (hurtBy != null && hurtBy != target && hurtBy.method_5805() && bot.field_6012 - bot.method_6117() <= 20) {
                        return false;
                     } else {
                        int i = 0;
                        int n = 0;
                        int mine = -1;

                        for (String member : s.ring) {
                           if (!ring.stream().noneMatch(p -> p.method_5477().getString().equalsIgnoreCase(member))) {
                              if (member.equalsIgnoreCase(name)) {
                                 mine = i;
                              }

                              i++;
                              n++;
                           }
                        }

                        if (mine >= 0 && n != 0) {
                           double a = s.baseAngle + (Math.PI * 2) * mine / n;
                           class_243 spot = onRing(target, a, s.radius);
                           double dx = spot.field_1352 - bot.method_23317();
                           double dz = spot.field_1350 - bot.method_23321();
                           double away = Math.sqrt(dx * dx + dz * dz);
                           if (away > 1.2) {
                              double cur = Math.atan2(bot.method_23321() - target.method_23321(), bot.method_23317() - target.method_23317());
                              double diff = Math.atan2(Math.sin(a - cur), Math.cos(a - cur));
                              class_243 go = Math.abs(diff) > ARC_STEP ? onRing(target, cur + Math.copySign(ARC_STEP, diff), s.radius) : spot;
                              bot.method_5728(away > 4.0);
                              chase.accept(go);
                           } else {
                              s.settled.add(name.toLowerCase(Locale.ROOT));
                              BotCommands.stopMoving(server, name);
                              bot.method_5728(false);
                              face(bot, target);
                           }

                           return true;
                        } else {
                           return false;
                        }
                     }
                  }
               }
            } else {
               BY_TEAM.remove(key(s.teamName));
               announce(server, "[VexBot] Team §e" + s.teamName + "§r stopped surrounding §e" + s.target + "§r — they're gone.");
               return false;
            }
         }
      }
   }

   private static class_243 onRing(class_3222 target, double angle, double radius) {
      return new class_243(target.method_23317() + Math.cos(angle) * radius, target.method_23318(), target.method_23321() + Math.sin(angle) * radius);
   }

   private static List<class_3222> liveRing(MinecraftServer server, TeamSurround.Surround s, class_3222 target) {
      TeamManager.BotTeam team = TeamManager.get(s.teamName);
      List<class_3222> out = new ArrayList<>();
      if (team == null) {
         return out;
      } else {
         for (String b : team.getBotNames()) {
            class_3222 p = server.method_3760().method_14566(b);
            if (p != null && p.method_5805() && p.method_51469() == target.method_51469()) {
               out.add(p);
            }
         }

         return out;
      }
   }

   private static void place(TeamSurround.Surround s, List<class_3222> ring, class_3222 target) {
      List<class_3222> sorted = new ArrayList<>(ring);
      sorted.sort(Comparator.comparingDouble(px -> bearing(px, target)));
      s.ring.clear();

      for (class_3222 p : sorted) {
         s.ring.add(p.method_5477().getString());
      }

      s.baseAngle = sorted.isEmpty() ? 0.0 : bearing(sorted.get(0), target);
      s.placed = true;
   }

   private static double bearing(class_3222 p, class_3222 target) {
      return Math.atan2(p.method_23321() - target.method_23321(), p.method_23317() - target.method_23317());
   }

   private static void engage(MinecraftServer server, TeamSurround.Surround s, List<class_3222> ring, class_3222 target, String why) {
      BY_TEAM.remove(key(s.teamName));
      String t = target.method_5477().getString();

      for (class_3222 m : ring) {
         String b = m.method_5477().getString();
         if (!TeamManager.isAlliedWithBot(b, t)) {
            BotManager.setAttackTarget(b, t);
         }
      }

      announce(server, "[VexBot] §e" + t + "§r " + why + " — team §e" + s.teamName + "§r closes in.");
   }

   private static void face(class_3222 bot, class_3222 target) {
      double dx = target.method_23317() - bot.method_23317();
      double dz = target.method_23321() - bot.method_23321();
      double dy = target.method_23320() - bot.method_23320();
      float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
      float pitch = (float)(-Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
      bot.method_36456(yaw);
      bot.method_36457(pitch);
      bot.field_6241 = yaw;
   }

   private static void announce(MinecraftServer server, String text) {
      server.method_3760().method_43514(VexText.literal(text), false);
   }

   public static final class Surround {
      public final String teamName;
      public final String target;
      public final double radius;
      public final double engageDist;
      final List<String> ring = new ArrayList<>();
      double baseAngle;
      boolean placed;
      final Set<String> settled = new HashSet<>();
      int checkedTick = -1;

      Surround(String teamName, String target, double radius, double engageDist) {
         this.teamName = teamName;
         this.target = target;
         this.radius = radius;
         this.engageDist = engageDist;
      }
   }
}
