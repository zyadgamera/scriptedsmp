package vexbot.kit;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.class_2168;
import net.minecraft.class_2561;
import net.minecraft.class_2583;
import net.minecraft.class_3222;
import net.minecraft.class_2558.class_10606;
import net.minecraft.class_2568.class_10613;
import net.minecraft.server.MinecraftServer;
import vexbot.bot.BotManager;
import vexbot.gui.PlayerMenuHelper;
import vexbot.i18n.VexText;
import vexbot.team.TeamManager;
import vexbot.team.TeamTargetBalancer;

public final class KitCli {
   private KitCli() {
   }

   public static class_3222 resolveRecipient(MinecraftServer server, String name) {
      class_3222 bot = BotManager.resolveTrackedBotPlayer(server, name);
      return bot != null ? bot : BotManager.resolveNonBotPlayerByName(server, name);
   }

   public static int deleteKit(class_2168 source, MinecraftServer server, String kitName) {
      if (!KitManager.exists(server, kitName)) {
         source.method_9213(VexText.literal("[VexBot] Kit '§e" + kitName + "§r' not found. Run §e/vexbot deletekit list§r."));
         return 0;
      } else if (!KitManager.delete(server, kitName)) {
         source.method_9213(VexText.literal("[VexBot] Could not delete kit '§e" + kitName + "§r'."));
         return 0;
      } else {
         source.method_9226(() -> VexText.literal("[VexBot] Deleted kit §e" + kitName + "§r."), false);
         return 1;
      }
   }

   public static int listKits(class_2168 source, MinecraftServer server) {
      List<String> kits = KitManager.list(server);
      if (kits.isEmpty()) {
         source.method_9213(VexText.literal("[VexBot] No kits saved yet. Use §e/vexbot createkit <name>§r first."));
         return 0;
      } else {
         source.method_9226(() -> VexText.literal("[VexBot] Saved kits:"), false);

         for (String kit : kits) {
            int items = KitManager.countItems(server, kit);
            source.method_9226(() -> VexText.literal("  §e" + kit + " §8(" + items + " item(s))"), false);
         }

         source.method_9226(() -> VexText.literal("§8Use §e/vexbot givekit <kit> <player>§8 to give a kit."), false);
         return kits.size();
      }
   }

   public static int giveToPlayer(class_2168 source, MinecraftServer server, String kitName, String targetName) {
      if (!KitManager.exists(server, kitName)) {
         source.method_9213(VexText.literal("[VexBot] Kit '§e" + kitName + "§r' not found. Run §e/vexbot givekit list§r."));
         return 0;
      } else {
         class_3222 target = resolveRecipient(server, targetName);
         if (target == null) {
            source.method_9213(VexText.literal("[VexBot] No online player or bot named '§e" + targetName + "§r'."));
            return 0;
         } else {
            KitManager.give(server, target, kitName);
            String who = target.method_5477().getString();
            source.method_9226(() -> VexText.literal("[VexBot] Gave kit §e" + kitName + "§r to §f" + who + "§r."), false);
            target.method_64398(VexText.literal(target, "§6[VexBot] §fYou have been given kit §e" + kitName + "§f."));
            return 1;
         }
      }
   }

   public static int giveToAll(class_2168 source, MinecraftServer server, String kitName) {
      if (!KitManager.exists(server, kitName)) {
         source.method_9213(VexText.literal("[VexBot] Kit '§e" + kitName + "§r' not found. Run §e/vexbot givekit list§r."));
         return 0;
      } else {
         int given = 0;
         int bots = 0;
         int humans = 0;
         Set<UUID> seen = new HashSet<>();

         for (class_3222 p : server.method_3760().method_14571()) {
            if (p.method_5805() && !p.method_7325() && seen.add(p.method_5667()) && KitManager.give(server, p, kitName)) {
               given++;
               if (PlayerMenuHelper.isRealPlayer(p)) {
                  humans++;
               } else {
                  bots++;
               }
            }
         }

         if (given == 0) {
            source.method_9213(VexText.literal("[VexBot] No one online to receive kit §e" + kitName + "§r."));
            return 0;
         } else {
            TeamTargetBalancer.rebalanceAll(server);
            int finalGiven = given;
            int finalBots = bots;
            int finalHumans = humans;
            source.method_9226(
               () -> VexText.literal(
                  "[VexBot] Gave kit §e" + kitName + "§r to §e" + finalGiven + "§r online (§f" + finalHumans + " §7player(s), §f" + finalBots + " §7bot(s))."
               ),
               false
            );
            return given;
         }
      }
   }

   public static int giveToTeam(class_2168 source, MinecraftServer server, String teamName, String kitName) {
      if (!KitManager.exists(server, kitName)) {
         source.method_9213(VexText.literal("[VexBot] Kit '§e" + kitName + "§r' not found. Run §e/vexbot givekit list§r."));
         return 0;
      } else {
         TeamManager.BotTeam team = TeamManager.get(teamName);
         if (team == null) {
            source.method_9213(VexText.literal("[VexBot] No team named '§e" + teamName + "§r'."));
            return 0;
         } else {
            int given = 0;
            int skipped = 0;

            for (String botName : team.getBotNames()) {
               class_3222 bot = BotManager.resolveTrackedBotPlayer(server, botName);
               if (bot != null && KitManager.give(server, bot, kitName)) {
                  given++;
               }
            }

            for (String pname : team.getPlayerNames()) {
               class_3222 pl = BotManager.resolveNonBotPlayerByName(server, pname);
               if (pl != null) {
                  KitManager.give(server, pl, kitName);
                  given++;
               } else {
                  skipped++;
               }
            }

            if (given == 0) {
               source.method_9213(VexText.literal("[VexBot] No online members in team §e" + teamName + "§r to receive kit §e" + kitName + "§r."));
               return 0;
            } else {
               TeamTargetBalancer.rebalance(server, teamName);
               int finalGiven = given;
               int finalSkipped = skipped;
               source.method_9226(
                  () -> VexText.literal(
                     "[VexBot] Gave kit §e"
                        + kitName
                        + "§r to §e"
                        + finalGiven
                        + "§r online member(s) of team §e"
                        + teamName
                        + "§r"
                        + (finalSkipped > 0 ? " §8(" + finalSkipped + " offline/not found)" : "")
                        + "."
                  ),
                  false
               );
               return given;
            }
         }
      }
   }

   public static List<String> parseKitList(class_2168 source, MinecraftServer server, String raw) {
      List<String> kits = new ArrayList<>();

      for (String k : raw.split("[\\s,]+")) {
         if (!k.isEmpty() && !kits.contains(k)) {
            if (!KitManager.exists(server, k)) {
               source.method_9213(VexText.literal("[VexBot] Kit '§e" + k + "§r' not found. Run §e/vexbot givekit list§r."));
               return null;
            }

            kits.add(k);
         }
      }

      if (kits.isEmpty()) {
         source.method_9213(VexText.literal("[VexBot] Name at least one kit."));
         return null;
      } else {
         return kits;
      }
   }

   public static int giveRandom(class_2168 source, MinecraftServer server, List<class_3222> recipients, List<String> kits, String where) {
      List<String> deck = new ArrayList<>();
      Map<String, Integer> counts = new LinkedHashMap<>();

      for (String k : kits) {
         counts.put(k, 0);
      }

      int given = 0;

      for (class_3222 p : recipients) {
         if (deck.isEmpty()) {
            deck.addAll(kits);
            Collections.shuffle(deck);
         }

         String kit = deck.remove(deck.size() - 1);
         if (KitManager.give(server, p, kit)) {
            counts.merge(kit, 1, Integer::sum);
            given++;
            p.method_64398(VexText.literal(p, "§6[VexBot] §fYou have been given kit §e" + kit + "§f."));
         }
      }

      if (given == 0) {
         source.method_9213(VexText.literal("[VexBot] No one " + where + " to receive a kit."));
         return 0;
      } else {
         StringBuilder split = new StringBuilder();
         counts.forEach((k, n) -> {
            if (n > 0) {
               split.append(split.length() == 0 ? "" : "§7, ").append("§e").append(k).append(" §f").append(n);
            }
         });
         int finalGiven = given;
         source.method_9226(() -> VexText.literal("[VexBot] Gave random kits to §e" + finalGiven + "§r " + where + ": " + split + "§r."), false);
         return given;
      }
   }

   public static int giveRandomToTeam(class_2168 source, MinecraftServer server, String teamName, String rawKits) {
      List<String> kits = parseKitList(source, server, rawKits);
      if (kits == null) {
         return 0;
      } else {
         TeamManager.BotTeam team = TeamManager.get(teamName);
         if (team == null) {
            source.method_9213(VexText.literal("[VexBot] No team named '§e" + teamName + "§r'."));
            return 0;
         } else {
            List<class_3222> members = new ArrayList<>();

            for (String botName : team.getBotNames()) {
               class_3222 bot = BotManager.resolveTrackedBotPlayer(server, botName);
               if (bot != null) {
                  members.add(bot);
               }
            }

            for (String pname : team.getPlayerNames()) {
               class_3222 pl = BotManager.resolveNonBotPlayerByName(server, pname);
               if (pl != null) {
                  members.add(pl);
               }
            }

            int given = giveRandom(source, server, members, kits, "online in team §e" + teamName + "§r");
            if (given > 0) {
               TeamTargetBalancer.rebalance(server, teamName);
            }

            return given;
         }
      }
   }

   public static int getKitId(class_2168 source, MinecraftServer server, String kitName) {
      if (!KitManager.exists(server, kitName)) {
         source.method_9213(VexText.literal("[VexBot] Kit '§e" + kitName + "§r' not found. Run §e/vexbot givekit list§r."));
         return 0;
      } else {
         String id = KitShareCodec.encode(server, kitName);
         if (id == null) {
            source.method_9213(VexText.literal("[VexBot] Could not encode kit '§e" + kitName + "§r'."));
            return 0;
         } else {
            sendKitIdMessage(source, kitName, id);
            return 1;
         }
      }
   }

   public static int updateKit(class_2168 source, MinecraftServer server, String kitName) {
      return updateKit(source, server, kitName, null);
   }

   public static int updateKit(class_2168 source, MinecraftServer server, String kitName, Boolean withEnder) {
      if (source.method_9228() instanceof class_3222 player) {
         if (!KitManager.exists(server, kitName)) {
            source.method_9213(VexText.literal("[VexBot] Kit '§e" + kitName + "§r' not found. Run §e/vexbot givekit list§r."));
            return 0;
         } else {
            KitManager.update(server, player, kitName, withEnder);
            int items = KitManager.countItems(server, kitName);
            boolean ender = KitManager.hasEnder(server, kitName);
            source.method_9226(
               () -> VexText.literal(
                  "[VexBot] Updated kit §e"
                     + kitName
                     + "§r from your inventory (§f"
                     + items
                     + "§r item(s))"
                     + (ender ? ", with your ender chest." : ", no ender chest.")
               ),
               false
            );
            return 1;
         }
      } else {
         source.method_9213(VexText.literal("[VexBot] Must be run as a player."));
         return 0;
      }
   }

   public static int kitEnderChest(class_2168 source, MinecraftServer server, String kitName, String action) {
      if (!KitManager.exists(server, kitName)) {
         source.method_9213(VexText.literal("[VexBot] Kit '§e" + kitName + "§r' not found. Run §e/vexbot givekit list§r."));
         return 0;
      } else {
         switch (action) {
            case "remove":
               KitManager.setEnder(server, kitName, null);
               source.method_9226(
                  () -> VexText.literal("[VexBot] Removed the ender chest from kit §e" + kitName + "§r. Giving it now leaves ender chests alone."), true
               );
               break;
            case "save":
               if (!(source.method_9228() instanceof class_3222 player)) {
                  source.method_9213(VexText.literal("[VexBot] Must be run as a player."));
                  return 0;
               }

               KitManager.setEnder(server, kitName, player);
               source.method_9226(
                  () -> VexText.literal("[VexBot] Added your ender chest to kit §e" + kitName + "§r. Giving it now replaces the receiver's ender chest."), true
               );
               break;
            default:
               boolean ender = KitManager.hasEnder(server, kitName);
               source.method_9226(
                  () -> VexText.literal(
                     "[VexBot] Kit §e"
                        + kitName
                        + "§r "
                        + (
                           ender
                              ? "has an ender chest (it replaces the receiver's). §e/vexbot kitsettings " + kitName + " removeenderchest§r takes it out."
                              : "has no ender chest (ender chests are left alone). §e/vexbot kitsettings " + kitName + " addenderchest§r adds yours."
                        )
                  ),
                  false
               );
         }

         return 1;
      }
   }

   public static String importKitId(class_2168 source, MinecraftServer server, String rawId) {
      KitShareCodec.SharedKit shared;
      try {
         shared = KitShareCodec.decode(server, rawId);
      } catch (IllegalArgumentException var5) {
         source.method_9213(VexText.literal("[VexBot] " + var5.getMessage()));
         return null;
      }

      String savedName = KitManager.importShared(server, shared);
      if (savedName == null) {
         source.method_9213(VexText.literal("[VexBot] Could not save imported kit."));
      }

      return savedName;
   }

   public static int giveKitId(class_2168 source, MinecraftServer server, String rawId) {
      KitShareCodec.SharedKit shared;
      try {
         shared = KitShareCodec.decode(server, rawId);
      } catch (IllegalArgumentException var8) {
         source.method_9213(VexText.literal("[VexBot] " + var8.getMessage()));
         return 0;
      }

      String savedName = KitManager.importShared(server, shared);
      if (savedName == null) {
         source.method_9213(VexText.literal("[VexBot] Could not save imported kit."));
         return 0;
      } else {
         if (source.method_9228() instanceof class_3222 player) {
            KitManager.apply(player, shared.stacks());
            KitManager.applyEnder(player, shared.ender());
         }

         int items = KitManager.countItems(server, savedName);
         boolean renamed = !KitManager.sanitize(shared.preferredName()).equals(savedName) && !shared.preferredName().equals(savedName);
         boolean applied = source.method_9228() instanceof class_3222;
         source.method_9226(
            () -> VexText.literal(
               "[VexBot] Imported kit as §e"
                  + savedName
                  + "§r (§f"
                  + items
                  + "§r item(s)"
                  + (renamed ? " — original name was taken" : "")
                  + (applied ? " — applied to your inventory" : "")
                  + "."
            ),
            false
         );
         return 1;
      }
   }

   public static int giveAllKitId(class_2168 source, MinecraftServer server, String rawId) {
      KitShareCodec.SharedKit shared;
      try {
         shared = KitShareCodec.decode(server, rawId);
      } catch (IllegalArgumentException var6) {
         source.method_9213(VexText.literal("[VexBot] " + var6.getMessage()));
         return 0;
      }

      String savedName = KitManager.importShared(server, shared);
      if (savedName == null) {
         source.method_9213(VexText.literal("[VexBot] Could not save imported kit."));
         return 0;
      } else {
         int items = KitManager.countItems(server, savedName);
         source.method_9226(() -> VexText.literal("[VexBot] Imported kit as §e" + savedName + "§r (§f" + items + "§r item(s)) — giving it to everyone…"), false);
         return giveToAll(source, server, savedName);
      }
   }

   public static int giveTeamKitId(class_2168 source, MinecraftServer server, String teamName, String rawId) {
      TeamManager.BotTeam team = TeamManager.get(teamName);
      if (team == null) {
         source.method_9213(VexText.literal("[VexBot] No team named '§e" + teamName + "§r'."));
         return 0;
      } else {
         String resolvedTeam = team.getName();
         String savedName = importKitId(source, server, rawId);
         if (savedName == null) {
            return 0;
         } else {
            int items = KitManager.countItems(server, savedName);
            source.method_9226(
               () -> VexText.literal("[VexBot] Imported kit as §e" + savedName + "§r (§f" + items + "§r item(s)) — giving it to team §e" + resolvedTeam + "§r…"),
               false
            );
            return giveToTeam(source, server, resolvedTeam, savedName);
         }
      }
   }

   public static void sendKitIdMessage(class_2168 source, String kitName, String kitId) {
      int items = KitManager.countItems(source.method_9211(), kitName);
      source.method_9226(() -> VexText.literal("[VexBot] Kit ID for §e" + kitName + "§r (§f" + items + "§r items):"), false);
      class_2561 copyButton = VexText.literal("§a§n[Click to copy kit ID]")
         .method_27696(
            class_2583.field_24360
               .method_10958(new class_10606(kitId))
               .method_10949(new class_10613(VexText.literal("§7Copy the full kit ID to clipboard\n§8Works on any server with VexBot")))
         );
      source.method_9226(() -> copyButton, false);
      source.method_9226(() -> VexText.literal("§8Then run §e/vexbot givekitid §8and paste (Ctrl+V). Copy-paste works even for long IDs."), false);
   }
}
