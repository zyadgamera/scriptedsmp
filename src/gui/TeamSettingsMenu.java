package vexbot.gui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.Supplier;
import net.minecraft.class_1277;
import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1735;
import net.minecraft.class_1767;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_2561;
import net.minecraft.class_2583;
import net.minecraft.class_3222;
import net.minecraft.class_3908;
import net.minecraft.class_3917;
import net.minecraft.class_747;
import net.minecraft.class_9290;
import net.minecraft.class_9334;
import net.minecraft.server.MinecraftServer;
import vexbot.compat.McCompat;
import vexbot.compat.VexMenu;
import vexbot.i18n.VexText;
import vexbot.settings.GameplaySettingsScope;
import vexbot.settings.SettingsCli;
import vexbot.team.TeamManager;
import vexbot.team.TeamTactics;

public final class TeamSettingsMenu extends VexMenu {
   private static final int SIZE = 54;
   private static final int PER_PAGE = 45;
   private static final int SLOT_HEADER = 4;
   private static final int[] CATEGORY_SLOTS = new int[]{10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24};
   private static final int SLOT_CHANGED = 29;
   private static final int SLOT_HOME_SEARCH = 31;
   private static final int SLOT_ALL = 33;
   private static final int SLOT_SERVER_WIDE = 45;
   private static final int SLOT_CLOSE = 49;
   private static final int SLOT_BACK = 45;
   private static final int SLOT_PREV = 47;
   private static final int SLOT_INFO = 49;
   private static final int SLOT_NEXT = 51;
   private static final int SLOT_SEARCH = 53;
   private final class_1277 container = new class_1277(54);
   private final MinecraftServer server;
   private final class_3222 viewer;
   private final String teamName;
   private TeamSettingsMenu.Listing listing;
   private int page;
   private List<TeamSettingRows.Row> shown = List.of();
   private final Map<Integer, TeamSettingRows.Category> tiles = new HashMap<>();

   private TeamSettingsMenu(int id, class_1661 inv, MinecraftServer server, class_3222 viewer, String teamName, TeamSettingsMenu.Listing start) {
      super(class_3917.field_17327, id, inv);
      BukkitCompat.setMenuPlayer(this, inv);
      this.server = server;
      this.viewer = viewer;
      this.teamName = teamName;
      this.listing = start;
      this.paint();

      for (int row = 0; row < 6; row++) {
         for (int col = 0; col < 9; col++) {
            this.method_7621(new KitListMenu.LockedSlot(this.container, col + row * 9, 8 + col * 18, 18 + row * 18));
         }
      }

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            this.method_7621(new class_1735(inv, col + row * 9 + 9, 8 + col * 18, 103 + row * 18));
         }
      }

      for (int col = 0; col < 9; col++) {
         this.method_7621(new class_1735(inv, col, 8 + col * 18, 161));
      }
   }

   public static void open(class_3222 viewer, String teamName) {
      open(viewer, serverOf(viewer), teamName, null);
   }

   public static void openBattleOrders(class_3222 viewer, String teamName) {
      open(viewer, serverOf(viewer), teamName, categoryListing(TeamSettingRows.Category.ORDERS, null, 0));
   }

   public static void openSearch(class_3222 viewer, String teamName, String query) {
      open(viewer, serverOf(viewer), teamName, searchListing(query, null, 0));
   }

   private static void open(class_3222 viewer, MinecraftServer server, String teamName, TeamSettingsMenu.Listing start) {
      String canon = TeamManager.canonicalName(teamName);
      String name = canon != null ? canon : teamName;
      viewer.method_17355(new class_747((id, inv, p) -> new TeamSettingsMenu(id, inv, server, viewer, name, start), VexText.literal("Team Settings: " + name)));
   }

   private static MinecraftServer serverOf(class_3222 p) {
      return p.method_51469().method_8503();
   }

   private static TeamSettingsMenu.Listing categoryListing(TeamSettingRows.Category c, TeamSettingsMenu.Listing back, int backPage) {
      return new TeamSettingsMenu.Listing(c.title, (s, t) -> filter(TeamSettingRows.build(s, t), c), false, back, backPage);
   }

   private static TeamSettingsMenu.Listing searchListing(String query, TeamSettingsMenu.Listing back, int backPage) {
      String[] words = TeamSettingRows.norm(query.trim()).split("\\s+");
      return new TeamSettingsMenu.Listing("Search: " + query.trim(), (s, t) -> {
         List<TeamSettingRows.Row> hits = new ArrayList<>();
         List<TeamSettingRows.Row> rest = new ArrayList<>();

         for (TeamSettingRows.Row r : TeamSettingRows.build(s, t)) {
            if (r.matches(words)) {
               (r.nameMatches(words) ? hits : rest).add(r);
            }
         }

         hits.addAll(rest);
         return hits;
      }, true, back, backPage);
   }

   private static List<TeamSettingRows.Row> filter(List<TeamSettingRows.Row> all, TeamSettingRows.Category c) {
      List<TeamSettingRows.Row> out = new ArrayList<>();

      for (TeamSettingRows.Row r : all) {
         if (r.category() == c) {
            out.add(r);
         }
      }

      return out;
   }

   MinecraftServer server() {
      return this.server;
   }

   class_3222 viewer() {
      return this.viewer;
   }

   String teamName() {
      return this.teamName;
   }

   void showPicker(String title, Supplier<List<TeamSettingRows.Row>> options) {
      this.listing = new TeamSettingsMenu.Listing(title, (s, t) -> options.get(), false, this.listing, this.page);
      this.page = 0;
   }

   void back() {
      if (this.listing != null) {
         this.page = this.listing.backPage();
         this.listing = this.listing.back();
      }
   }

   void openOther(class_3908 provider) {
      this.viewer.method_17355(provider);
   }

   private TeamManager.BotTeam team() {
      return TeamManager.get(this.teamName);
   }

   private void paint() {
      for (int i = 0; i < 54; i++) {
         this.container.method_5447(i, filler());
      }

      this.shown = List.of();
      this.tiles.clear();
      TeamManager.BotTeam team = this.team();
      if (team == null) {
         this.container.method_5447(22, item(class_1802.field_8077, "§cTeam '" + this.teamName + "' no longer exists"));
      } else {
         if (this.listing == null) {
            this.paintHome(team);
         } else {
            this.paintList(team);
         }
      }
   }

   private void paintHome(TeamManager.BotTeam team) {
      List<TeamSettingRows.Row> all = TeamSettingRows.build(this.server, team);
      Map<TeamSettingRows.Category, int[]> counts = new EnumMap<>(TeamSettingRows.Category.class);
      int changed = 0;

      for (TeamSettingRows.Row r : all) {
         int[] c = counts.computeIfAbsent(r.category(), k -> new int[2]);
         c[0]++;
         if (r.changed()) {
            c[1]++;
            changed++;
         }
      }

      TeamTactics tc = team.tactics;
      this.container
         .method_5447(
            4,
            item(
               class_1802.field_8448,
               "§6Team §e" + team.getName(),
               "§7Bots: §f" + team.getBotNames().size() + "§7 · Players: §f" + team.getPlayerNames().size(),
               "§7Boss: §f" + (tc.hasBoss() ? tc.boss : "none") + "§7 · Formation: §f" + TeamSettingRows.pretty(tc.formation.name()),
               "§7Targets: §f" + TeamSettingRows.pretty(team.getMode().name()),
               "§7Allies: §f" + (team.getAllies().isEmpty() ? "none" : String.join(", ", team.getAllies())),
               "§d" + changed + "§7 setting(s) differ from the server's defaults"
            )
         );
      int i = 0;

      for (TeamSettingRows.Category c : TeamSettingRows.Category.values()) {
         int[] n = counts.get(c);
         if (n != null && n[0] != 0) {
            if (i >= CATEGORY_SLOTS.length) {
               break;
            }

            int slot = CATEGORY_SLOTS[i++];
            this.tiles.put(slot, c);
            List<String> lore = new ArrayList<>(wrap(c.blurb));
            lore.add("§8" + n[0] + " setting(s)" + (n[1] > 0 ? " · §d" + n[1] + " changed" : ""));
            lore.add("§eClick to open");
            this.container.method_5447(slot, item(c.icon, "§6" + c.title, lore.toArray(String[]::new)));
         }
      }

      this.container
         .method_5447(
            29,
            item(
               class_1802.field_8674,
               "§dChanged For This Team",
               "§7Every setting this team has that differs",
               "§7from the server's own defaults.",
               "§8" + changed + " right now",
               "§eClick to open"
            )
         );
      this.container
         .method_5447(
            31,
            item(
               class_1802.field_8251,
               "§aSearch Settings",
               "§7Type a word, like §fpearl§7, §fshield§7 or §fboss§7,",
               "§7and see every setting that matches.",
               "§eClick to search"
            )
         );
      this.container
         .method_5447(
            33, item(class_1802.field_8536, "§bAll Settings A–Z", "§7Every setting on one list, by name.", "§8" + all.size() + " in total", "§eClick to open")
         );
      GameplaySettingsScope global = GameplaySettingsScope.global();
      List<String> lore = new ArrayList<>(List.of("§7These apply to every bot on the server,", "§7whatever team it is on:"));

      for (String key : new TreeSet<>(TeamSettingRows.SERVER_WIDE)) {
         String v = SettingsCli.currentValue(global, key);
         if (v != null) {
            lore.add("§8• §7" + VexBotSettingsMenu.displayName(key) + ": §f" + v);
         }
      }

      lore.add("§eClick to open the server settings");
      this.container.method_5447(45, item(class_1802.field_8866, "§7Server-Wide Settings", lore.toArray(String[]::new)));
      this.container.method_5447(49, item(class_1802.field_8077, "§cClose"));
      this.container.method_5447(53, item(class_1802.field_8251, "§aSearch", "§eClick to search"));
   }

   private void paintList(TeamManager.BotTeam team) {
      List<TeamSettingRows.Row> rows = this.listing.source().rows(this.server, team);
      int pages = Math.max(1, (rows.size() + 45 - 1) / 45);
      this.page = Math.max(0, Math.min(this.page, pages - 1));
      int from = this.page * 45;
      this.shown = rows.subList(from, Math.min(rows.size(), from + 45));

      for (int i = 0; i < this.shown.size(); i++) {
         this.container.method_5447(i, this.render(this.shown.get(i), this.listing.showCategory()));
      }

      if (rows.isEmpty()) {
         this.container
            .method_5447(
               22,
               item(
                  class_1802.field_8077,
                  "§7Nothing here",
                  this.listing.title().startsWith("Search: ") ? "§7No setting matches that. Try one word." : "§7Nothing to show yet."
               )
            );
      }

      this.container
         .method_5447(45, item(class_1802.field_8107, "§eBack", this.listing.back() == null ? "§7To the categories" : "§7To " + this.listing.back().title()));
      if (this.page > 0) {
         this.container.method_5447(47, item(class_1802.field_8236, "§ePrevious page", "§7Page " + this.page + " of " + pages));
      }

      if (this.page < pages - 1) {
         this.container.method_5447(51, item(class_1802.field_8236, "§eNext page", "§7Page " + (this.page + 2) + " of " + pages));
      }

      this.container
         .method_5447(
            49,
            item(
               class_1802.field_8529,
               "§6" + this.listing.title(),
               "§7Team §e" + this.teamName + "§7 · page §f" + (this.page + 1) + "§7 of §f" + pages + "§7 · §f" + rows.size() + "§7 row(s)",
               "§8Left-click: switch / next / up",
               "§8Right-click: previous / down",
               "§8Shift-click: a bigger step",
               "§8Changes apply and save at once."
            )
         );
      this.container.method_5447(53, item(class_1802.field_8251, "§aSearch", "§eClick to search"));
   }

   private class_1799 render(TeamSettingRows.Row r, boolean showCategory) {
      String colour = switch (r.kind()) {
         case TOGGLE -> r.on() ? "§a" : "§c";
         case CHOICE -> "§e";
         case NUMBER -> "§b";
         case ACTION -> "§6";
         case LINK -> "§d";
      };
      class_1792 var7;
      if (r.icon() != null) {
         var7 = r.icon();
      } else {
         switch (r.kind()) {
            case TOGGLE:
               var7 = McCompat.dye(r.on() ? class_1767.field_7961 : class_1767.field_7944);
               break;
            case CHOICE:
               var7 = class_1802.field_8857;
               break;
            case NUMBER:
               var7 = class_1802.field_8619;
               break;
            case ACTION:
               var7 = class_1802.field_8865;
               break;
            case LINK:
               var7 = class_1802.field_8107;
               break;
            default:
               throw new MatchException(null, null);
         }
      }

      class_1792 icon = var7;
      List<String> lore = new ArrayList<>(wrap(r.description()));
      if (r.value() != null) {
         lore.add("§7Currently: " + colour + r.value());
      }

      if (r.changed()) {
         lore.add("§d✎ Changed for this team");
      }

      if (showCategory && r.category() != TeamSettingRows.Category.OTHER) {
         lore.add("§8In " + r.category().title);
      }

      if (r.controls() != null && !r.controls().isEmpty()) {
         lore.add(r.controls());
      }

      class_1799 s = item(icon, colour + r.name(), lore.toArray(String[]::new));
      if (r.on() && r.kind() != TeamSettingRows.Kind.CHOICE && r.kind() != TeamSettingRows.Kind.NUMBER) {
         s.method_57379(class_9334.field_49641, true);
      }

      return s;
   }

   @Override
   protected void vexClicked(int slotId, int button, boolean quickMove, class_1657 player) {
      if (slotId < 0 || slotId >= 54) {
         this.vanillaClick(slotId, button, player);
      } else if (this.isPlainClick()) {
         TeamManager.BotTeam team = this.team();
         if (team == null) {
            this.tell("§c[VexBot] Team '§e" + this.teamName + "§c' no longer exists.");
            this.viewer.method_7346();
         } else {
            boolean right = button == 1;
            if (this.listing == null) {
               this.clickHome(slotId);
            } else {
               this.clickList(slotId, right, quickMove);
            }

            if (this.viewer.field_7512 == this) {
               this.paint();
               this.method_34252();
            }
         }
      }
   }

   private void clickHome(int slot) {
      TeamSettingRows.Category c = this.tiles.get(slot);
      if (c != null) {
         this.listing = categoryListing(c, null, 0);
         this.page = 0;
      } else {
         switch (slot) {
            case 29:
               this.listing = new TeamSettingsMenu.Listing("Changed For This Team", (s, t) -> {
                  List<TeamSettingRows.Row> out = new ArrayList<>();

                  for (TeamSettingRows.Row r : TeamSettingRows.build(s, t)) {
                     if (r.changed()) {
                        out.add(r);
                     }
                  }

                  return out;
               }, true, null, 0);
               this.page = 0;
               break;
            case 31:
            case 53:
               this.startSearch();
               break;
            case 33:
               this.listing = new TeamSettingsMenu.Listing("All Settings A–Z", (s, t) -> {
                  List<TeamSettingRows.Row> out = new ArrayList<>(TeamSettingRows.build(s, t));
                  out.sort(Comparator.comparing(r -> plain(r.name()).toLowerCase(Locale.ROOT)));
                  return out;
               }, true, null, 0);
               this.page = 0;
               break;
            case 45:
               this.openOther(new class_747((id, inv, p) -> new VexBotSettingsMenu(id, inv), VexText.literal("VexBot Settings")));
               break;
            case 49:
               this.viewer.method_7346();
         }
      }
   }

   private void clickList(int slot, boolean right, boolean shift) {
      switch (slot) {
         case 45:
            this.back();
            return;
         case 46:
         case 48:
         case 49:
         case 50:
         case 52:
         default:
            if (slot < 45 && slot < this.shown.size()) {
               TeamSettingRows.Row r = this.shown.get(slot);

               String msg;
               try {
                  msg = r.action().run(this, right, shift);
               } catch (RuntimeException var7) {
                  msg = "§c" + var7.getMessage();
               }

               vexbot.SettingsPersistence.save(this.server);
               if (msg != null) {
                  this.tell(msg.startsWith("§c") ? "§c[VexBot] " + msg.substring(2) : "§7[VexBot] " + msg);
               }

               return;
            }

            return;
         case 47:
            this.page = Math.max(0, this.page - 1);
            return;
         case 51:
            this.page++;
            return;
         case 53:
            this.startSearch();
      }
   }

   private void startSearch() {
      TeamSettingsMenu.Listing here = this.listing;
      int herePage = this.page;
      SearchAnvilMenu.open(
         this.viewer,
         this.server,
         "Search team settings",
         q -> open(this.viewer, this.server, this.teamName, searchListing(q, here, herePage)),
         () -> open(this.viewer, this.server, this.teamName, here)
      );
   }

   private void tell(String msg) {
      this.viewer.method_64398(VexText.literal(this.viewer, msg));
   }

   public boolean method_7597(class_1657 player) {
      return true;
   }

   public class_1799 method_7601(class_1657 player, int i) {
      return class_1799.field_8037;
   }

   private static class_1799 filler() {
      return item(McCompat.pane(class_1767.field_7944), " ");
   }

   private static class_1799 item(class_1792 icon, String name, String... lore) {
      class_1799 s = new class_1799(icon);
      s.method_57379(class_9334.field_49631, VexText.literal(name).method_10862(class_2583.field_24360.method_10978(false)));
      if (lore.length > 0) {
         List<class_2561> lines = new ArrayList<>(lore.length);

         for (String l : lore) {
            if (l != null) {
               lines.add(VexText.literal(l).method_10862(class_2583.field_24360.method_10978(false)));
            }
         }

         s.method_57379(class_9334.field_49632, new class_9290(lines));
      }

      return s;
   }

   private static List<String> wrap(String text) {
      List<String> out = new ArrayList<>();
      if (text != null && !text.isBlank()) {
         StringBuilder line = new StringBuilder();
         int visible = 0;

         for (String word : text.trim().split("\\s+")) {
            int w = plain(word).length();
            if (visible > 0 && visible + 1 + w > 40) {
               out.add("§7" + line);
               line.setLength(0);
               visible = 0;
            }

            if (visible > 0) {
               line.append(' ');
               visible++;
            }

            line.append(word);
            visible += w;
         }

         if (line.length() > 0) {
            out.add("§7" + line);
         }

         return out;
      } else {
         return out;
      }
   }

   private static String plain(String s) {
      return s.replaceAll("§.", "");
   }

   private record Listing(String title, TeamSettingsMenu.RowSource source, boolean showCategory, TeamSettingsMenu.Listing back, int backPage) {
   }

   @FunctionalInterface
   private interface RowSource {
      List<TeamSettingRows.Row> rows(MinecraftServer var1, TeamManager.BotTeam var2);
   }
}
