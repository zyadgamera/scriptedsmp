package vexbot.gui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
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
import net.minecraft.class_3917;
import net.minecraft.class_747;
import net.minecraft.class_9290;
import net.minecraft.class_9334;
import net.minecraft.server.MinecraftServer;
import vexbot.compat.McCompat;
import vexbot.compat.VexMenu;
import vexbot.gui.menu.MenuPack;
import vexbot.gui.menu.MenuUi;
import vexbot.i18n.VexText;
import vexbot.settings.GameplaySettingsScope;
import vexbot.settings.SettingsCli;
import vexbot.team.TeamManager;

public final class SettingsMenu extends VexMenu {
   private static final int ROWS = 6;
   private static final int SIZE = 54;
   private static final int SLOT_SEARCH = 0;
   private static final int[] SLOT_CATEGORY = new int[]{9, 18, 27, 36, 45};
   private static final int SLOT_INFO = 8;
   private static final int SLOT_PREV = 17;
   private static final int SLOT_NEXT = 26;
   private static final int SLOT_CLOSE = 53;
   private static final int[] CONTENT = contentSlots();
   private static final Set<String> HIDDEN = Set.of("spread-out");
   private static final int[] D_ROW_Y = new int[]{27, 45, 63, 81, 99, 117, 149, 167, 185, 207};
   private static final int D_SIDE_TEXT_X = 84;
   private static final int D_SIDE_LABEL_MAX = 47;
   private static final int D_NAME_X = 145;
   private static final int D_NAME_MAX = 155;
   private static final int D_DESC_MAX = 120;
   private static final int D_HEAD_DESC_MAX = 118;
   private static final int D_PILL_X = 274;
   private static final int D_CARD_RIGHT = 304;
   private static final int D_FOOTER_Y = 188;
   private static final int D_LAST_ROW = 7;
   private static final int D_ROWS = D_ROW_Y.length;
   private static final int D_SIDEBAR_COLS = 3;
   private static final int D_SEARCH_ROW = 0;
   private static final int D_PER_PAGE = 7;
   private static final int D_SIZE = D_ROWS * 9;
   private static final int A_NONE = -1;
   private static final int A_SEARCH = -2;
   private static final int A_PREV = -3;
   private static final int A_NEXT = -4;
   private static final int A_CLOSE = -5;
   private static final int A_CATEGORY = 100;
   private static final int A_SETTING = 1000;
   private final boolean drawn;
   private final class_1277 container;
   private final String teamScope;
   private final GameplaySettingsScope scope;
   private int category;
   private int page;
   private final String query;
   private static final Map<UUID, SettingsMenu.Pending> WAITING = new ConcurrentHashMap<>();
   private static final int C_TEXT = 15133426;
   private static final int C_DIM = 9082022;
   private static final int C_FAINT = 5923957;
   private static final int C_ACCENT = 16106577;
   private static final int C_RED = 14711418;
   private static final int NAME_X = 63;
   private static final int NAME_W = 84;
   private static final int PILL_X = 149;

   private static int[] contentSlots() {
      int[] out = new int[42];
      int n = 0;

      for (int row = 0; row < 6; row++) {
         for (int col = 1; col <= 7; col++) {
            out[n++] = row * 9 + col;
         }
      }

      return out;
   }

   private static int nameY(int r) {
      return D_ROW_Y[r] + 1;
   }

   private static int descY(int r) {
      return D_ROW_Y[r] + 10;
   }

   private static int ctrlY(int r) {
      return D_ROW_Y[r] + 8;
   }

   private static int rowOf(int slot) {
      if (slot < 54) {
         return slot / 9;
      } else {
         return slot < 81 ? 6 + (slot - 54) / 9 : 9;
      }
   }

   private static int colOf(int slot) {
      if (slot < 54) {
         return slot % 9;
      } else {
         return slot < 81 ? (slot - 54) % 9 : slot - 81;
      }
   }

   private int actionFor(int slot) {
      if (slot >= 0 && slot < this.field_7761.size()) {
         if (!this.drawn) {
            if (slot >= 54) {
               return -1;
            } else if (slot == 0) {
               return -2;
            } else {
               for (int i = 0; i < SLOT_CATEGORY.length; i++) {
                  if (slot == SLOT_CATEGORY[i]) {
                     return 100 + i;
                  }
               }

               if (slot == 17) {
                  return -3;
               } else if (slot == 26) {
                  return -4;
               } else if (slot == 53) {
                  return -5;
               } else {
                  int ix = indexOfContent(slot);
                  return ix >= 0 ? 1000 + ix : -1;
               }
            }
         } else {
            int row = rowOf(slot);
            int col = colOf(slot);
            if (row > 7) {
               return -1;
            } else if (row == 0) {
               return -2;
            } else if (col >= 3) {
               return 1000 + (row - 1);
            } else if (row <= 5) {
               return 100 + (row - 1);
            } else {
               return row == 6 ? -3 : -4;
            }
         }
      } else {
         return -1;
      }
   }

   private int perPage() {
      return this.drawn ? 7 : CONTENT.length;
   }

   public SettingsMenu(int containerId, class_1661 playerInventory, String teamName, String query, int category, int page, boolean drawn) {
      super(class_3917.field_17327, containerId, playerInventory);
      this.drawn = drawn;
      this.container = new class_1277(drawn ? D_SIZE : 54);
      BukkitCompat.setMenuPlayer(this, playerInventory);
      this.teamScope = teamName;
      this.scope = teamName != null ? GameplaySettingsScope.forTeam(teamName) : GameplaySettingsScope.global();
      this.query = query != null && !query.trim().isEmpty() ? query.trim() : null;
      this.category = Math.max(0, Math.min(SettingCategories.ORDER.size() - 1, category));
      this.page = Math.max(0, page);
      this.render();

      for (int row = 0; row < 6; row++) {
         for (int col = 0; col < 9; col++) {
            this.method_7621(new SettingsMenu.LockedSlot(this.container, col + row * 9, 8 + col * 18, 18 + row * 18));
         }
      }

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            int x = 8 + col * 18;
            int y = 140 + row * 18;
            this.method_7621(
               (class_1735)(drawn
                  ? new SettingsMenu.LockedSlot(this.container, 54 + col + row * 9, x, y, 6 + row <= 7)
                  : new class_1735(playerInventory, col + row * 9 + 9, x, y))
            );
         }
      }

      for (int col = 0; col < 9; col++) {
         int x = 8 + col * 18;
         this.method_7621(
            (class_1735)(drawn ? new SettingsMenu.LockedSlot(this.container, 81 + col, x, 198, false) : new class_1735(playerInventory, col, x, 198))
         );
      }
   }

   public static void open(class_3222 viewer, String teamName, String query, int category) {
      open(viewer, teamName, query, category, 0);
   }

   private static void open(class_3222 viewer, String teamName, String query, int category, int page) {
      if (MenuPack.needsOffer(viewer)) {
         WAITING.put(viewer.method_5667(), new SettingsMenu.Pending(teamName, query, category, page));
         MenuPack.offer(viewer);
         tell(viewer, "§e[VexBot] §7Opening the settings screen - say yes to the resource pack prompt and it will appear.");
      } else {
         openNow(viewer, teamName, query, category, page);
      }
   }

   private static void openNow(class_3222 viewer, String teamName, String query, int category, int page) {
      boolean drawn = MenuPack.hasPack(viewer);
      viewer.method_17355(
         new class_747(
            (id, inv, p) -> new SettingsMenu(id, inv, teamName, query, category, page, drawn), titleFor(viewer, teamName, query, category, page, drawn)
         )
      );
   }

   private static String shortCategory(String name) {
      return "Techniques".equals(name) ? "Techs" : name;
   }

   private static class_2561 titleFor(class_3222 viewer, String teamName, String query, int category, int page, boolean drawn) {
      if (!drawn) {
         return MenuSkin.title(viewer, teamName);
      } else {
         GameplaySettingsScope scope = teamName != null ? GameplaySettingsScope.forTeam(teamName) : GameplaySettingsScope.global();
         List<SettingsCli.Entry> shown = rowsFor(scope, query, category);
         int pages = pageCount(shown.size(), 7);
         int pg = Math.max(0, Math.min(pages - 1, page));
         int cat = Math.max(0, Math.min(SettingCategories.ORDER.size() - 1, category));
         boolean searching = query != null && !query.isEmpty();
         MenuUi ui = new MenuUi().panel();
         ui.text(70, 12, "Settings", 15133426);
         String head = MenuUi.fit(searching ? "Search" : SettingCategories.ORDER.get(cat), 90);
         ui.text(145, 12, head, 15133426);
         int bx = 145 + MenuUi.width(head) + 5;
         ui.art(bx, 12, '\ue304', 21);
         String count = String.valueOf(shown.size());
         ui.text(bx + (20 - MenuUi.width(count)) / 2, 12, count, 16106577);
         ui.text(84, nameY(0), MenuUi.fit(searching ? query : "Search...", 47), searching ? 16106577 : 5923957);

         for (int i = 0; i < SettingCategories.ORDER.size(); i++) {
            int row = 1 + i;
            String name = SettingCategories.ORDER.get(i);
            boolean on = !searching && i == cat;
            if (on) {
               ui.art(67, nameY(row), '\ue303', 73);
            }

            ui.text(84, nameY(row), MenuUi.fit(shortCategory(name), 47), on ? 15133426 : 9082022);
         }

         ui.text(84, nameY(6), "Prev", pg > 0 ? 15133426 : 5923957);
         ui.text(84, nameY(7), "Next", pg < pages - 1 ? 15133426 : 5923957);
         ui.text(145, 31, searching ? "RESULTS" : "GENERAL", 5923957);

         for (int i = 0; i < 7; i++) {
            int row = 1 + i;
            int idx = pg * 7 + i;
            if (idx >= shown.size()) {
               break;
            }

            SettingsCli.Entry e = shown.get(idx);
            ui.text(145, nameY(row), MenuUi.fit(VexBotSettingsMenu.displayName(e.key()), 155), 15133426);
            if (e.description() != null) {
               ui.text(145, descY(row), MenuUi.fit(e.description(), 120), 5923957);
            }

            if ("BOOL".equals(e.kind())) {
               ui.pill(274, ctrlY(row), "on".equalsIgnoreCase(e.value()));
            } else {
               ui.textRight(304, descY(row), MenuUi.fit(String.valueOf(e.value()), 46), 16106577);
            }
         }

         ui.text(70, 188, "Left-click toggles . Esc closes", 5923957);
         ui.textRight(304, 188, pg + 1 + "/" + pages + "  " + MenuUi.fit(teamName == null ? "global" : teamName, 50), 5923957);
         return ui.build();
      }
   }

   public static void onPackResolved(class_3222 viewer, boolean loaded) {
      MinecraftServer server = viewer.method_51469().method_8503();
      if (server != null) {
         SettingsMenu.Pending p = WAITING.remove(viewer.method_5667());
         server.execute(() -> {
            if (p != null) {
               openNow(viewer, p.team(), p.query(), p.category(), p.page());
            } else if (loaded && viewer.field_7512 instanceof SettingsMenu menu) {
               openNow(viewer, menu.teamScope, menu.query, menu.category, menu.page);
            }
         });
      }
   }

   public static void forget(UUID id) {
      if (id != null) {
         WAITING.remove(id);
      }
   }

   private TeamManager.BotTeam scopedTeam() {
      return this.teamScope != null ? TeamManager.get(this.teamScope) : null;
   }

   private List<SettingsCli.Entry> rows() {
      return rowsFor(this.scope, this.query, this.category);
   }

   private static List<SettingsCli.Entry> rowsFor(GameplaySettingsScope scope, String query, int category) {
      List<SettingsCli.Entry> all = SettingsCli.entries(scope);
      List<SettingsCli.Entry> out = new ArrayList<>();
      String want = SettingCategories.ORDER.get(Math.max(0, Math.min(SettingCategories.ORDER.size() - 1, category)));
      String q = query == null ? null : query.toLowerCase(Locale.ROOT);

      for (SettingsCli.Entry e : all) {
         if (!HIDDEN.contains(e.key()) && (q != null ? matches(e, q) : SettingCategories.of(e.key()).equals(want))) {
            out.add(e);
         }
      }

      return out;
   }

   private static boolean matches(SettingsCli.Entry e, String q) {
      if (e.key().toLowerCase(Locale.ROOT).contains(q)) {
         return true;
      } else if (VexBotSettingsMenu.displayName(e.key()).toLowerCase(Locale.ROOT).contains(q)) {
         return true;
      } else {
         String d = e.description();
         return d != null && d.toLowerCase(Locale.ROOT).contains(q);
      }
   }

   private int pageCount(int size) {
      return pageCount(size, this.perPage());
   }

   private static int pageCount(int size, int per) {
      return Math.max(1, (size + per - 1) / per);
   }

   private void render() {
      List<SettingsCli.Entry> shown = this.rows();
      int pages = this.pageCount(shown.size());
      if (this.page >= pages) {
         this.page = pages - 1;
      }

      if (this.page < 0) {
         this.page = 0;
      }

      if (this.drawn) {
         for (int i = 0; i < this.container.method_5439(); i++) {
            this.container.method_5447(i, class_1799.field_8037);
         }
      } else {
         class_1799 filler = makeItem(McCompat.pane(class_1767.field_7944), " ");

         for (int i = 0; i < 54; i++) {
            this.container.method_5447(i, filler.method_7972());
         }

         this.container
            .method_5447(
               0,
               makeItem(
                  class_1802.field_8782,
                  "§eSearch",
                  "§7Find a setting by name or description.",
                  this.query != null && !this.query.isEmpty() ? "§8Showing: §f" + this.query + " §8— click to search again." : "§8Click to type a search."
               )
            );

         for (int i = 0; i < SLOT_CATEGORY.length; i++) {
            String name = SettingCategories.ORDER.get(i);
            boolean active = this.query == null && i == this.category;
            this.container
               .method_5447(
                  SLOT_CATEGORY[i],
                  makeItem(
                     categoryIcon(name),
                     (active ? "§a" : "§f") + name,
                     "§7" + SettingCategories.blurb(name),
                     "§8" + this.countIn(name) + " settings",
                     active ? "§8Showing this category." : "§8Click to open."
                  )
               );
         }

         int base = this.page * this.perPage();

         for (int i = 0; i < CONTENT.length; i++) {
            int idx = base + i;
            if (idx >= shown.size()) {
               break;
            }

            this.container.method_5447(CONTENT[i], this.render(shown.get(idx)));
         }

         this.container
            .method_5447(
               8,
               makeItem(
                  class_1802.field_8529,
                  "§6Settings",
                  this.teamScope == null ? "§7Scope: §fglobal" : "§7Scope: §e" + this.teamScope,
                  this.query != null && !this.query.isEmpty() ? "§7Search: §f" + this.query : "§7Category: §f" + SettingCategories.ORDER.get(this.category),
                  "§7Page §f" + (this.page + 1) + "§7 of §f" + pages + "§7 — §f" + shown.size() + "§7 shown",
                  "§8Left-click: toggle / next value",
                  "§8Right-click: previous value",
                  "§8Shift: bigger step on numbers"
               )
            );
         if (this.page > 0) {
            this.container.method_5447(17, makeItem(class_1802.field_8107, "§ePrevious page", "§7Page " + this.page + " of " + pages));
         }

         if (this.page < pages - 1) {
            this.container.method_5447(26, makeItem(class_1802.field_8107, "§eNext page", "§7Page " + (this.page + 2) + " of " + pages));
         }

         this.container
            .method_5447(
               53, makeItem(class_1802.field_8077, "§cClose", this.query != null && !this.query.isEmpty() ? "§8Clears the search." : "§8Closes the menu.")
            );
      }
   }

   private int countIn(String name) {
      return countIn(this.scope, name);
   }

   private static int countIn(GameplaySettingsScope scope, String name) {
      int n = 0;

      for (SettingsCli.Entry e : SettingsCli.entries(scope)) {
         if (!HIDDEN.contains(e.key()) && SettingCategories.of(e.key()).equals(name)) {
            n++;
         }
      }

      return n;
   }

   private static class_1792 categoryIcon(String name) {
      return switch (name) {
         case "Combat" -> class_1802.field_22022;
         case "Techniques" -> class_1802.field_49814;
         case "Survival" -> class_1802.field_8463;
         case "Movement" -> class_1802.field_8153;
         default -> class_1802.field_8857;
      };
   }

   private class_1799 render(SettingsCli.Entry e) {
      String kind = e.kind();
      String value = e.value();
      boolean on = "on".equalsIgnoreCase(value);
      class_1792 icon = VexBotSettingsMenu.iconFor(e.key());
      if (icon == null) {
         icon = switch (kind) {
            case "BOOL" -> on ? McCompat.pane(class_1767.field_7961) : McCompat.pane(class_1767.field_7964);
            case "ENUM" -> McCompat.pane(class_1767.field_7947);
            case "PERCENT" -> McCompat.pane(class_1767.field_7955);
            default -> class_1802.field_8407;
         };
      }
      String colour = switch (kind) {
         case "BOOL" -> on ? "§a" : "§c";
         case "ENUM" -> "§e";
         default -> "§b";
      };

      String hint = switch (kind) {
         case "BOOL" -> "§8Click to toggle.";
         case "ENUM" -> "§8Left/right-click to cycle: " + String.join(", ", e.values());
         case "PERCENT" -> "§8Left +5, right −5, shift ±25.";
         case "NUMBER" -> "§8Left/right-click to step, shift for bigger.";
         default -> "§8Set with /vexbot settings " + e.key() + " <value>.";
      };
      return makeItem(
         icon, colour + VexBotSettingsMenu.displayName(e.key()), wrap(e.description()), "§8[Currently: " + colour + value + "§8]", "§8key: " + e.key(), hint
      );
   }

   private static String wrap(String description) {
      if (description == null) {
         return null;
      } else {
         return description.length() <= 46 ? "§7" + description : "§7" + description.substring(0, 45) + "…";
      }
   }

   @Override
   protected void vexClicked(int slotId, int button, boolean quickMove, class_1657 player) {
      if (this.teamScope != null && this.scopedTeam() == null) {
         tell(player, "§c[VexBot] Team '§e" + this.teamScope + "§c' no longer exists. Close this menu.");
      } else if (slotId < 0 || slotId >= this.field_7761.size() || this.isPlainClick()) {
         int action = this.actionFor(slotId);
         if (action == -1) {
            if (slotId < 0 || slotId >= this.field_7761.size()) {
               this.vanillaClick(slotId, button, player);
            }
         } else if (player instanceof class_3222 sp) {
            if (action == -2) {
               this.startSearch(player);
            } else if (action == -5) {
               if (this.query != null && !this.query.isEmpty()) {
                  open(sp, this.teamScope, null, this.category);
               } else {
                  player.method_7346();
               }
            } else if (action >= 100 && action < 100 + SettingCategories.ORDER.size()) {
               int i = action - 100;
               if (this.query == null && !this.drawn) {
                  this.category = i;
                  this.page = 0;
                  this.refresh();
               } else {
                  open(sp, this.teamScope, null, i);
               }
            } else if (action != -3 && action != -4) {
               if (action >= 1000) {
                  List<SettingsCli.Entry> shown = this.rows();
                  int idx = this.page * this.perPage() + (action - 1000);
                  if (idx >= shown.size()) {
                     return;
                  }

                  String err = SettingsCli.click(this.scope, shown.get(idx).key(), button != 1, quickMove);
                  if (err != null) {
                     tell(player, "§c[VexBot] " + err);
                  }

                  this.persistSettings();
                  if (this.drawn) {
                     open(sp, this.teamScope, this.query, this.category, this.page);
                  } else {
                     this.refresh();
                  }
               }
            } else {
               int pages = this.pageCount(this.rows().size());
               int want = action == -4 ? Math.min(pages - 1, this.page + 1) : Math.max(0, this.page - 1);
               if (want != this.page) {
                  if (this.drawn) {
                     open(sp, this.teamScope, this.query, this.category, want);
                  } else {
                     this.page = want;
                     this.refresh();
                  }
               }
            }
         }
      }
   }

   private void refresh() {
      this.render();
      this.method_34252();
   }

   private static int indexOfContent(int slotId) {
      for (int i = 0; i < CONTENT.length; i++) {
         if (CONTENT[i] == slotId) {
            return i;
         }
      }

      return -1;
   }

   private void startSearch(class_1657 player) {
      if (player instanceof class_3222 sp) {
         MinecraftServer server = sp.method_51469().method_8503();
         if (server != null) {
            String team = this.teamScope;
            int cat = this.category;
            SearchAnvilMenu.open(sp, server, "Search settings", q -> open(sp, team, q, cat), () -> open(sp, team, null, cat));
         }
      }
   }

   private static void tell(class_1657 player, String message) {
      if (player instanceof class_3222 sp) {
         sp.method_64398(VexText.literal(sp, message));
      }
   }

   private void persistSettings() {
      if (vexbot.VexBot.SERVER != null) {
         this.scope.persist(vexbot.VexBot.SERVER);
      }
   }

   public boolean method_7597(class_1657 player) {
      return true;
   }

   public class_1799 method_7601(class_1657 player, int i) {
      return class_1799.field_8037;
   }

   private static class_1799 makeItem(class_1792 item, String name, String... loreLines) {
      class_1799 stack = new class_1799(item);
      stack.method_57379(class_9334.field_49631, VexText.literal(name).method_10862(class_2583.field_24360.method_10978(false)));
      List<class_2561> lines = Arrays.stream(loreLines)
         .filter(Objects::nonNull)
         .map(l -> VexText.literal(l).method_10862(class_2583.field_24360.method_10978(false)))
         .toList();
      if (!lines.isEmpty()) {
         stack.method_57379(class_9334.field_49632, new class_9290(lines));
      }

      return stack;
   }

   private static final class LockedSlot extends class_1735 {
      private final boolean active;

      LockedSlot(class_1277 c, int i, int x, int y) {
         this(c, i, x, y, true);
      }

      LockedSlot(class_1277 c, int i, int x, int y, boolean active) {
         super(c, i, x, y);
         this.active = active;
      }

      public boolean method_7682() {
         return this.active;
      }

      public boolean method_7674(class_1657 p) {
         return false;
      }

      public boolean method_7680(class_1799 s) {
         return false;
      }
   }

   private record Pending(String team, String query, int category, int page) {
   }
}
