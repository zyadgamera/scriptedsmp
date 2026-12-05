package vexbot.team;

import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.class_2168;
import net.minecraft.class_2172;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.i18n.VexText;

public final class TeamTargetsCli {
   public static final String[] MODE_SUGGESTIONS = new String[]{"none", "all", "specific", "teams"};

   private TeamTargetsCli() {
   }

   public static CompletableFuture<Suggestions> suggestModes(class_2168 source, SuggestionsBuilder builder) {
      return class_2172.method_9253(MODE_SUGGESTIONS, builder);
   }

   public static CompletableFuture<Suggestions> suggestOtherTeams(class_2168 source, SuggestionsBuilder builder, String selfTeam) {
      List<String> names = TeamManager.teamNames().stream().filter(n -> !n.equalsIgnoreCase(selfTeam)).sorted().toList();
      return class_2172.method_9265(names, builder);
   }

   public static CompletableFuture<Suggestions> suggestAttackablePlayers(class_2168 source, SuggestionsBuilder builder, String teamName) {
      MinecraftServer server = source.method_9211();
      List<String> names = new ArrayList<>();

      for (class_3222 p : server.method_3760().method_14571()) {
         if (!p.method_7325()) {
            String name = p.method_5477().getString();
            if (!TeamManager.isMemberOfTeam(teamName, name)) {
               names.add(name);
            }
         }
      }

      names.sort(String::compareToIgnoreCase);
      return class_2172.method_9265(names, builder);
   }

   public static int show(class_2168 source, String teamName) {
      TeamManager.BotTeam team = requireTeam(source, teamName);
      if (team == null) {
         return 0;
      } else {
         TeamManager.TargetMode mode = team.getMode();

         String modeLabel = switch (mode) {
            case NONE -> "§cnone §8(stop)";
            case ALL_PLAYERS -> "§aall §8(attack everyone)";
            case SPECIFIC -> "§bspecific";
            case SPECIFIC_TEAMS -> "§9teams";
         };
         source.method_9226(() -> VexText.literal("[VexBot] Team §e" + teamName + "§r targeting:"), false);
         source.method_9226(() -> VexText.literal("  mode = " + modeLabel), false);
         source.method_9226(() -> VexText.literal("  revenge = §f" + (team.isRevengeMode() ? "on" : "off")), false);
         if (!team.getTargetNames().isEmpty()) {
            source.method_9226(() -> VexText.literal("  targets = §f" + String.join("§7, §f", team.getTargetNames())), false);
         }

         if (!team.getTargetTeamNames().isEmpty()) {
            source.method_9226(() -> VexText.literal("  target_teams = §f" + String.join("§7, §f", team.getTargetTeamNames())), false);
         }

         source.method_9226(
            () -> VexText.literal("§8Use §e/vexbot team " + teamName + " targets mode <none|all|specific|teams>§8, or §eadd/remove/addteam§8."), false
         );
         return 1;
      }
   }

   public static int setMode(class_2168 source, String teamName, String rawMode) {
      TeamManager.BotTeam team = requireTeam(source, teamName);
      if (team == null) {
         return 0;
      } else {
         TeamManager.TargetMode mode = parseMode(rawMode);
         if (mode == null) {
            source.method_9213(VexText.literal("[VexBot] Unknown mode '§e" + rawMode + "§r'. Use: none, all, specific, teams."));
            return 0;
         } else {
            switch (mode) {
               case NONE:
                  TeamManager.setTargets(teamName, List.of());
                  TeamManager.setTargetTeams(teamName, List.of());
                  TeamManager.setMode(teamName, TeamManager.TargetMode.NONE);
                  break;
               case ALL_PLAYERS:
                  TeamManager.setMode(teamName, TeamManager.TargetMode.ALL_PLAYERS);
                  break;
               case SPECIFIC:
                  TeamManager.setMode(teamName, TeamManager.TargetMode.SPECIFIC);
                  break;
               case SPECIFIC_TEAMS:
                  TeamManager.setMode(teamName, TeamManager.TargetMode.SPECIFIC_TEAMS);
            }

            persist(source);
            source.method_9226(() -> VexText.literal("[VexBot] Team §e" + teamName + "§r mode set to §f" + modeLabel(mode) + "§r."), false);
            return 1;
         }
      }
   }

   public static int addTarget(class_2168 source, String teamName, String playerName) {
      TeamManager.BotTeam team = requireTeam(source, teamName);
      if (team == null) {
         return 0;
      } else if (TeamManager.isMemberOfTeam(teamName, playerName)) {
         source.method_9213(
            VexText.literal(
               "[VexBot] §e"
                  + playerName
                  + "§r is on team §e"
                  + teamName
                  + "§r's roster — cannot attack. Remove them with §e/vexbot team "
                  + teamName
                  + " members remove "
                  + playerName
                  + "§r."
            )
         );
         return 0;
      } else {
         Set<String> targets = new LinkedHashSet<>(team.getTargetNames());
         if (TeamManager.targetNamesContains(targets, playerName)) {
            source.method_9213(VexText.literal("[VexBot] §e" + playerName + "§r is already a target."));
            return 0;
         } else {
            targets.add(playerName.strip());
            TeamManager.setTargets(teamName, targets);
            persist(source);
            int n = targets.size();
            source.method_9226(
               () -> VexText.literal(
                  "[VexBot] Team §e" + teamName + "§r now targeting §e" + playerName + "§r" + (n >= 2 ? " §7(§f" + n + " §7targets)" : "") + "."
               ),
               false
            );
            return 1;
         }
      }
   }

   public static int removeTarget(class_2168 source, String teamName, String playerName) {
      TeamManager.BotTeam team = requireTeam(source, teamName);
      if (team == null) {
         return 0;
      } else {
         Set<String> targets = new LinkedHashSet<>(team.getTargetNames());
         if (!TeamManager.targetNamesContains(targets, playerName)) {
            source.method_9213(VexText.literal("[VexBot] §e" + playerName + "§r is not in team §e" + teamName + "§r's target list."));
            return 0;
         } else {
            TeamManager.toggleTargetName(targets, playerName);
            TeamManager.setTargets(teamName, targets);
            persist(source);
            source.method_9226(() -> VexText.literal("[VexBot] Removed §e" + playerName + "§r from team §e" + teamName + "§r targets."), false);
            return 1;
         }
      }
   }

   public static int clearTargets(class_2168 source, String teamName) {
      TeamManager.BotTeam team = requireTeam(source, teamName);
      if (team == null) {
         return 0;
      } else {
         TeamManager.setTargets(teamName, List.of());
         persist(source);
         source.method_9226(() -> VexText.literal("[VexBot] Cleared all player targets for team §e" + teamName + "§r."), false);
         return 1;
      }
   }

   public static int addTargetTeam(class_2168 source, String teamName, String otherTeam) {
      TeamManager.BotTeam team = requireTeam(source, teamName);
      if (team == null) {
         return 0;
      } else if (teamName.equalsIgnoreCase(otherTeam)) {
         source.method_9213(VexText.literal("[VexBot] A team cannot target itself."));
         return 0;
      } else if (!TeamManager.exists(otherTeam)) {
         source.method_9213(VexText.literal("[VexBot] No team named '§e" + otherTeam + "§r'."));
         return 0;
      } else {
         String other = TeamManager.canonicalName(otherTeam);
         Set<String> teams = new LinkedHashSet<>(team.getTargetTeamNames());
         if (findTeamIgnoreCase(teams, other) != null) {
            source.method_9213(VexText.literal("[VexBot] Team §e" + other + "§r is already targeted."));
            return 0;
         } else {
            teams.add(other);
            TeamManager.setTargetTeams(teamName, teams);
            persist(source);
            source.method_9226(() -> VexText.literal("[VexBot] Team §e" + teamName + "§r now targets team §e" + other + "§r."), false);
            return 1;
         }
      }
   }

   public static int removeTargetTeam(class_2168 source, String teamName, String otherTeam) {
      TeamManager.BotTeam team = requireTeam(source, teamName);
      if (team == null) {
         return 0;
      } else {
         Set<String> teams = new LinkedHashSet<>(team.getTargetTeamNames());
         String existing = findTeamIgnoreCase(teams, otherTeam);
         if (existing == null) {
            source.method_9213(VexText.literal("[VexBot] Team §e" + otherTeam + "§r is not in §e" + teamName + "§r's target list."));
            return 0;
         } else {
            teams.remove(existing);
            TeamManager.setTargetTeams(teamName, teams);
            persist(source);
            source.method_9226(() -> VexText.literal("[VexBot] Removed team §e" + existing + "§r from §e" + teamName + "§r targets."), false);
            return 1;
         }
      }
   }

   public static int clearTargetTeams(class_2168 source, String teamName) {
      TeamManager.BotTeam team = requireTeam(source, teamName);
      if (team == null) {
         return 0;
      } else {
         TeamManager.setTargetTeams(teamName, List.of());
         persist(source);
         source.method_9226(() -> VexText.literal("[VexBot] Cleared all team targets for §e" + teamName + "§r."), false);
         return 1;
      }
   }

   public static int setRevenge(class_2168 source, String teamName, String raw) {
      TeamManager.BotTeam team = requireTeam(source, teamName);
      if (team == null) {
         return 0;
      } else {
         boolean next;
         try {
            next = parseBool(raw, team.isRevengeMode());
         } catch (IllegalArgumentException var6) {
            source.method_9213(VexText.literal("[VexBot] " + var6.getMessage()));
            return 0;
         }

         TeamManager.setTeamRevengeMode(teamName, next);
         persist(source);
         source.method_9226(() -> VexText.literal("[VexBot] Team §e" + teamName + "§r revenge mode set to §f" + (next ? "on" : "off") + "§r."), false);
         return 1;
      }
   }

   private static TeamManager.BotTeam requireTeam(class_2168 source, String teamName) {
      if (!TeamManager.exists(teamName)) {
         source.method_9213(VexText.literal("[VexBot] No team named '§e" + teamName + "§r'."));
         return null;
      } else {
         return TeamManager.get(teamName);
      }
   }

   private static void persist(class_2168 source) {
      vexbot.SettingsPersistence.save(source.method_9211());
   }

   private static TeamManager.TargetMode parseMode(String raw) {
      if (raw == null) {
         return null;
      } else {
         String var1 = normalize(raw);

         return switch (var1) {
            case "none", "stop", "off" -> TeamManager.TargetMode.NONE;
            case "all", "allplayers" -> TeamManager.TargetMode.ALL_PLAYERS;
            case "specific", "spec" -> TeamManager.TargetMode.SPECIFIC;
            case "teams", "specificteams", "specteams" -> TeamManager.TargetMode.SPECIFIC_TEAMS;
            default -> null;
         };
      }
   }

   private static String modeLabel(TeamManager.TargetMode mode) {
      return switch (mode) {
         case NONE -> "none";
         case ALL_PLAYERS -> "all";
         case SPECIFIC -> "specific";
         case SPECIFIC_TEAMS -> "teams";
      };
   }

   private static boolean parseBool(String raw, boolean current) {
      String var2 = normalize(raw);

      return switch (var2) {
         case "on", "true", "yes", "enable", "1" -> true;
         case "off", "false", "no", "disable", "0" -> false;
         case "toggle" -> !current;
         default -> throw new IllegalArgumentException("Invalid value '§e" + raw + "§r'. Use: on, off, toggle.");
      };
   }

   private static String normalize(String raw) {
      return raw.toLowerCase(Locale.ROOT).replace("-", "").replace("_", "");
   }

   private static String findTeamIgnoreCase(Set<String> teams, String query) {
      for (String t : teams) {
         if (t.equalsIgnoreCase(query)) {
            return t;
         }
      }

      return null;
   }
}
