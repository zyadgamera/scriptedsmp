package vexbot.bot.ai;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.class_1309;
import net.minecraft.class_243;
import net.minecraft.class_3222;
import vexbot.team.TeamManager;

public final class SpreadOut {
   public static final int MIN_TEAM = 100;
   private static final double ENGAGE_RANGE = 5.0;
   private static final long ENGAGED_TICKS = 100L;
   private static final Map<String, Long> ENGAGED = new ConcurrentHashMap<>();
   private static final Map<String, SpreadOut.Roster> ROSTERS = new ConcurrentHashMap<>();
   private static final double STANDOFF = 10.0;
   private static final double ASPECT = 3.0;
   private static final int MIN_WIDTH = 12;
   private static final double SPACING = 4.0;

   private SpreadOut() {
   }

   public static void clearEngaged(String teamName) {
      if (teamName != null) {
         ENGAGED.remove(teamName);
      }
   }

   public static class_243 standoffFor(class_3222 bot, String botName, class_1309 target) {
      if (bot != null && target != null) {
         TeamManager.BotTeam team = TeamManager.getTeamForBot(botName);
         if (team == null) {
            return null;
         } else if (!vexbot.EffectiveSettings.of(botName).spreadOut()) {
            return null;
         } else {
            String teamName = team.getName();
            long now = bot.method_51469().method_75260();
            if (bot.field_6235 <= 0 && !(bot.method_5739(target) <= 5.0)) {
               Long last = ENGAGED.get(teamName);
               if (last != null && now - last >= 0L && now - last < 100L) {
                  return null;
               } else {
                  Set<String> names = team.getBotNames();
                  int sourceSize = names.size();
                  if (sourceSize <= 100) {
                     return null;
                  } else {
                     SpreadOut.Roster roster = ROSTERS.get(teamName);
                     if (roster == null || roster.gameTime() != now || roster.sourceSize() != sourceSize) {
                        List<String> sorted = new ArrayList<>(names);
                        sorted.sort(String.CASE_INSENSITIVE_ORDER);
                        Map<String, Integer> ranks = new HashMap<>(sorted.size() * 2);

                        for (int i = 0; i < sorted.size(); i++) {
                           ranks.putIfAbsent(sorted.get(i).toLowerCase(Locale.ROOT), i);
                        }

                        roster = new SpreadOut.Roster(now, sourceSize, sorted.size(), ranks);
                        ROSTERS.put(teamName, roster);
                     }

                     if (roster.size() <= 100) {
                        return null;
                     } else {
                        Integer found = roster.rankByName().get(botName.toLowerCase(Locale.ROOT));
                        if (found == null) {
                           return null;
                        } else {
                           int rank = found;
                           int holders = roster.size();
                           FormationAnchor.Anchored anchor = FormationAnchor.of(target, bot.method_51469().method_75260());
                           float yaw = anchor.yaw();
                           double rad = Math.toRadians(yaw);
                           double fx = -Math.sin(rad);
                           double fz = Math.cos(rad);
                           class_243 a = anchor.pos();
                           class_243 base = new class_243(a.field_1352 - fx * 10.0, a.field_1351, a.field_1350 - fz * 10.0);
                           return FollowFormation.slotWorldSpaced(FollowFormation.Type.GRID, rank, holders, widthFor(holders), base, yaw, 4.0);
                        }
                     }
                  }
               }
            } else {
               ENGAGED.put(teamName, now);
               return null;
            }
         }
      } else {
         return null;
      }
   }

   private static int widthFor(int holders) {
      return Math.max(12, (int)Math.ceil(Math.sqrt(holders * 3.0)));
   }

   private record Roster(long gameTime, int sourceSize, int size, Map<String, Integer> rankByName) {
   }
}
