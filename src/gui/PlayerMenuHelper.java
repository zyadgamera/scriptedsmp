package vexbot.gui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.fakeplayer.bot.BotPlayer;
import vexbot.team.TeamManager;

public final class PlayerMenuHelper {
   private PlayerMenuHelper() {
   }

   public static boolean isRealPlayer(class_3222 p) {
      return p != null && !(p instanceof BotPlayer);
   }

   public static List<PlayerMenuHelper.HumanEntry> onlineHumans(MinecraftServer server, String teamName) {
      List<PlayerMenuHelper.HumanEntry> out = new ArrayList<>();

      for (class_3222 p : server.method_3760().method_14571()) {
         if (isRealPlayer(p) && !p.method_7325()) {
            String name = p.method_5477().getString();
            TeamManager.BotTeam t = TeamManager.getTeamForMember(name);
            PlayerMenuHelper.HumanRowState state;
            if (t == null) {
               state = PlayerMenuHelper.HumanRowState.AVAILABLE;
            } else if (t.getName().equalsIgnoreCase(teamName)) {
               state = PlayerMenuHelper.HumanRowState.ON_THIS_TEAM;
            } else {
               state = PlayerMenuHelper.HumanRowState.ON_OTHER_TEAM;
            }

            out.add(new PlayerMenuHelper.HumanEntry(name, state));
         }
      }

      out.sort(Comparator.comparing(PlayerMenuHelper.HumanEntry::name));
      return out;
   }

   public static String formatOnlineHumanSummary(MinecraftServer server, String teamName) {
      List<PlayerMenuHelper.HumanEntry> humans = onlineHumans(server, teamName);
      if (humans.isEmpty()) {
         return "§7No other real players online on this server right now.";
      } else {
         StringBuilder sb = new StringBuilder("§7Online real players (§f" + humans.size() + "§7): ");

         for (int i = 0; i < humans.size(); i++) {
            if (i > 0) {
               sb.append("§7, ");
            }

            PlayerMenuHelper.HumanEntry e = humans.get(i);

            String color = switch (e.state()) {
               case AVAILABLE -> "§b";
               case ON_THIS_TEAM -> "§a";
               case ON_OTHER_TEAM -> "§8";
            };
            sb.append(color).append(e.name());
         }

         return sb.toString();
      }
   }

   public record HumanEntry(String name, PlayerMenuHelper.HumanRowState state) {
   }

   public static enum HumanRowState {
      AVAILABLE,
      ON_THIS_TEAM,
      ON_OTHER_TEAM;
   }
}
