package vexbot.gui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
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
import net.minecraft.class_9290;
import net.minecraft.class_9334;
import vexbot.compat.McCompat;
import vexbot.compat.VexMenu;
import vexbot.i18n.VexText;
import vexbot.settings.GameplaySettingsScope;
import vexbot.settings.SettingsCli;
import vexbot.team.TeamManager;

public class VexBotSettingsMenu extends VexMenu {
   private static final int ROWS = 6;
   private static final int SIZE = 54;
   private static final int PER_PAGE = 45;
   private static final int SLOT_PREV = 45;
   private static final int SLOT_DIFF_INFO = 47;
   private static final int SLOT_INFO = 49;
   private static final int SLOT_TECH_INFO = 51;
   private static final int SLOT_NEXT = 53;
   private final class_1277 container = new class_1277(54);
   private final String teamScope;
   private final GameplaySettingsScope scope;
   private int page = 0;
   private static final Set<String> HIDDEN = Set.of("spread-out");
   private static final Map<String, String> SPACED = Map.ofEntries(
      Map.entry("riptideanywhere", "riptide anywhere"),
      Map.entry("riptidechase", "riptide chase"),
      Map.entry("equiparmor", "equip armour"),
      Map.entry("revengemode", "revenge mode"),
      Map.entry("bunnyhop", "bunny hop"),
      Map.entry("retreattohealthreshold", "retreat heal threshold"),
      Map.entry("targetplayers", "target players"),
      Map.entry("autotarget", "auto target"),
      Map.entry("targetbots", "target bots"),
      Map.entry("targetmobs", "target mobs"),
      Map.entry("usepotions", "use potions"),
      Map.entry("attackrange", "attack range"),
      Map.entry("bridgemode", "bridge mode"),
      Map.entry("ignorecreative", "ignore creative"),
      Map.entry("enderpearl", "ender pearl escape"),
      Map.entry("pearlchasing", "pearl chasing"),
      Map.entry("botleaveondeath", "bot leave on death"),
      Map.entry("botdontleave", "keep bots on restart"),
      Map.entry("botadvancements", "bots earn advancements"),
      Map.entry("botlocatorbar", "bots on the locator bar"),
      Map.entry("lagminimizer", "lag minimizer"),
      Map.entry("botspawnmobs", "mobs spawn near bots"),
      Map.entry("witherdeatheffect", "wither death effect"),
      Map.entry("kitpotiondosplash", "kit potion splash"),
      Map.entry("gotomining", "goto mines through blocks"),
      Map.entry("advancedspawn", "advanced spawn"),
      Map.entry("orbitalstrike", "orbital strike"),
      Map.entry("buildup", "build up (scaffold)"),
      Map.entry("nametagcolour", "nametag colour"),
      Map.entry("pearlcatchtype", "pearl catch type"),
      Map.entry("chorusescape", "chorus escape"),
      Map.entry("fireescape", "fire escape"),
      Map.entry("shulkersteal", "shulker steal"),
      Map.entry("shulker-regear", "shulker regear"),
      Map.entry("spread-out", "spread out"),
      Map.entry("webescape", "web escape"),
      Map.entry("waterbucketclutch", "water bucket clutch"),
      Map.entry("usebows", "use bows"),
      Map.entry("hitweb", "hit web"),
      Map.entry("panicweb", "panic web"),
      Map.entry("voicelines", "voice lines"),
      Map.entry("voicelinedistance", "voice line distance"),
      Map.entry("voicelinevolume", "voice line volume"),
      Map.entry("vexnav", "vexnav pathfinding"),
      Map.entry("pickuploot", "pickup loot"),
      Map.entry("lootpackradius", "loot pack radius"),
      Map.entry("buildupminheight", "buildup min height"),
      Map.entry("healing", "healing mode"),
      Map.entry("strafeincombo", "strafe in combo"),
      Map.entry("cartdoctrine", "cart doctrine"),
      Map.entry("fastshield", "fast shield cooldown"),
      Map.entry("shieldcooldown", "shield cooldown"),
      Map.entry("speardash", "spear dash"),
      Map.entry("stunslam", "stun slam"),
      Map.entry("stunslamchance", "stun slam chance"),
      Map.entry("webdrain", "web drain"),
      Map.entry("webdrainchance", "web drain chance"),
      Map.entry("jumpresetchance", "jump reset chance"),
      Map.entry("counterstunchance", "counter stun chance"),
      Map.entry("shieldmacedive", "shield on mace dive"),
      Map.entry("pearlcatch", "pearl catch"),
      Map.entry("elytraglide", "elytra glide"),
      Map.entry("usecobwebs", "use cobwebs"),
      Map.entry("elytramace", "elytra mace"),
      Map.entry("elytraspear", "elytra spear")
   );
   private static final Map<String, class_1792> ICONS = Map.ofEntries(
      Map.entry("tags", class_1802.field_8448),
      Map.entry("riptideanywhere", class_1802.field_8547),
      Map.entry("riptidechase", class_1802.field_8207),
      Map.entry("equiparmor", class_1802.field_8058),
      Map.entry("revengemode", class_1802.field_8371),
      Map.entry("bunnyhop", class_1802.field_8073),
      Map.entry("retreat", class_1802.field_8176),
      Map.entry("usepotions", class_1802.field_8436),
      Map.entry("carting", class_1802.field_8069),
      Map.entry("attackrange", class_1802.field_8600),
      Map.entry("bridgemode", class_1802.field_16482),
      Map.entry("enderpearl", class_1802.field_8634),
      Map.entry("pearlchasing", class_1802.field_8449),
      Map.entry("pearlcatch", class_1802.field_8634),
      Map.entry("pearlcatchtype", class_1802.field_8634),
      Map.entry("usecobwebs", class_1802.field_8786),
      Map.entry("hitweb", class_1802.field_8786),
      Map.entry("panicweb", class_1802.field_8786),
      Map.entry("voicelines", class_1802.field_39057),
      Map.entry("voicelinedistance", class_1802.field_39057),
      Map.entry("voicelinevolume", class_1802.field_8643),
      Map.entry("vexnav", class_1802.field_8251),
      Map.entry("pickuploot", class_1802.field_8239),
      Map.entry("lootpackradius", class_1802.field_8545),
      Map.entry("buildupminheight", class_1802.field_16482),
      Map.entry("healing", class_1802.field_8463),
      Map.entry("strafeincombo", class_1802.field_8153),
      Map.entry("cartdoctrine", class_1802.field_8069),
      Map.entry("webescape", class_1802.field_8868),
      Map.entry("webdrain", class_1802.field_8550),
      Map.entry("waterbucketclutch", class_1802.field_8705),
      Map.entry("fireescape", class_1802.field_8705),
      Map.entry("chorusescape", class_1802.field_8233),
      Map.entry("shulkersteal", class_1802.field_8545),
      Map.entry("shulker-regear", class_1802.field_8545),
      Map.entry("usebows", class_1802.field_8102),
      Map.entry("fastshield", class_1802.field_8255),
      Map.entry("shieldcooldown", class_1802.field_8557),
      Map.entry("shieldmacedive", class_1802.field_8255),
      Map.entry("stunslam", class_1802.field_49814),
      Map.entry("elytramace", class_1802.field_8833),
      Map.entry("elytraspear", class_1802.field_8833),
      Map.entry("elytraglide", class_1802.field_8639),
      Map.entry("speardash", class_1802.field_49098),
      Map.entry("orbitalstrike", class_1802.field_8056),
      Map.entry("buildup", class_1802.field_16482),
      Map.entry("nametagcolour", class_1802.field_8448),
      Map.entry("kitpotiondosplash", class_1802.field_8436),
      Map.entry("gotomining", class_1802.field_8403),
      Map.entry("advancedspawn", class_1802.field_8106),
      Map.entry("stats", class_1802.field_8674),
      Map.entry("silent", class_1802.field_8077),
      Map.entry("botleaveondeath", class_1802.field_8398),
      Map.entry("botdontleave", class_1802.field_8466),
      Map.entry("botadvancements", class_1802.field_8361),
      Map.entry("botlocatorbar", class_1802.field_8251),
      Map.entry("lagminimizer", class_1802.field_8557),
      Map.entry("botspawnmobs", class_1802.field_8470),
      Map.entry("witherdeatheffect", class_1802.field_8791),
      Map.entry("wander", class_1802.field_8251),
      Map.entry("ignorecreative", class_1802.field_8153)
   );

   public VexBotSettingsMenu(int containerId, class_1661 playerInventory) {
      this(containerId, playerInventory, null);
   }

   public VexBotSettingsMenu(int containerId, class_1661 playerInventory, String teamName) {
      super(class_3917.field_17327, containerId, playerInventory);
      BukkitCompat.setMenuPlayer(this, playerInventory);
      this.teamScope = teamName;
      this.scope = teamName != null ? GameplaySettingsScope.forTeam(teamName) : GameplaySettingsScope.global();
      this.render();

      for (int row = 0; row < 6; row++) {
         for (int col = 0; col < 9; col++) {
            this.method_7621(new VexBotSettingsMenu.LockedSlot(this.container, col + row * 9, 8 + col * 18, 18 + row * 18));
         }
      }

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            this.method_7621(new class_1735(playerInventory, col + row * 9 + 9, 8 + col * 18, 140 + row * 18));
         }
      }

      for (int col = 0; col < 9; col++) {
         this.method_7621(new class_1735(playerInventory, col, 8 + col * 18, 198));
      }
   }

   private TeamManager.BotTeam scopedTeam() {
      return this.teamScope != null ? TeamManager.get(this.teamScope) : null;
   }

   private List<SettingsCli.Entry> entries() {
      List<SettingsCli.Entry> all = SettingsCli.entries(this.scope);
      if (HIDDEN.isEmpty()) {
         return all;
      } else {
         List<SettingsCli.Entry> shown = new ArrayList<>(all.size());

         for (SettingsCli.Entry e : all) {
            if (!HIDDEN.contains(e.key())) {
               shown.add(e);
            }
         }

         return shown;
      }
   }

   private int pageCount() {
      return Math.max(1, (this.entries().size() + 45 - 1) / 45);
   }

   private void render() {
      List<SettingsCli.Entry> all = this.entries();
      int pages = Math.max(1, (all.size() + 45 - 1) / 45);
      if (this.page >= pages) {
         this.page = pages - 1;
      }

      if (this.page < 0) {
         this.page = 0;
      }

      class_1799 filler = makeItem(McCompat.pane(class_1767.field_7944), " ");

      for (int i = 0; i < 54; i++) {
         this.container.method_5447(i, filler.method_7972());
      }

      int base = this.page * 45;

      for (int i = 0; i < 45; i++) {
         int idx = base + i;
         if (idx >= all.size()) {
            break;
         }

         this.container.method_5447(i, this.render(all.get(idx)));
      }

      boolean overridden = this.isTargetingOverridden();
      this.container
         .method_5447(
            49,
            makeItem(
               class_1802.field_8529,
               this.teamScope == null ? "§6VexBot Settings" : "§6Team Settings: §e" + this.teamScope,
               "§7Page §f" + (this.page + 1) + "§7 of §f" + pages + "§7 — §f" + all.size() + "§7 settings",
               "§8Left-click: toggle / next value",
               "§8Right-click: previous value",
               "§8Shift: bigger step on numbers",
               this.teamScope == null ? "§8Scope: global (bots with no team)" : "§8Scope: bots in §e" + this.teamScope,
               overridden ? "§8Target toggles are overridden by this team's attack mode." : null
            )
         );
      this.container
         .method_5447(
            47,
            makeItem(
               class_1802.field_8407,
               "§fDifficulty §8(command-driven)",
               "§7Per-knob, not a preset picker.",
               "§e/vexbot difficulty list §7— show all knobs",
               "§e/vexbot difficulty <knob> <value>",
               "§8[Accuracy currently " + this.accuracyPercent() + "%]"
            )
         );
      this.container
         .method_5447(
            51,
            makeItem(
               class_1802.field_49814,
               "§fTechniques",
               "§7Every spear, mace and elytra technique",
               "§7is a setting in this list now.",
               "§e/vexbot settings <technique> <on|off>"
            )
         );
      if (this.page > 0) {
         this.container.method_5447(45, makeItem(class_1802.field_8107, "§ePrevious page", "§7Page " + this.page + " of " + pages));
      }

      if (this.page < pages - 1) {
         this.container.method_5447(53, makeItem(class_1802.field_8107, "§eNext page", "§7Page " + (this.page + 2) + " of " + pages));
      }
   }

   private class_1799 render(SettingsCli.Entry e) {
      String kind = e.kind();
      String value = e.value();
      boolean on = "on".equalsIgnoreCase(value);
      class_1792 icon = ICONS.get(e.key());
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
      return makeItem(icon, colour + prettyName(e.key()), wrap(e.description()), "§8[Currently: " + colour + value + "§8]", hint);
   }

   public static String displayName(String key) {
      return prettyName(key);
   }

   public static class_1792 iconFor(String key) {
      return ICONS.get(key);
   }

   private static String prettyName(String key) {
      String spaced = SPACED.getOrDefault(key, key);
      StringBuilder out = new StringBuilder(spaced.length() + 4);
      boolean start = true;

      for (char c : spaced.toCharArray()) {
         if (c == ' ') {
            out.append(' ');
            start = true;
         } else {
            out.append(start ? Character.toUpperCase(c) : c);
            start = false;
         }
      }

      return out.toString();
   }

   private static String wrap(String description) {
      return description.length() <= 46 ? "§7" + description : "§7" + description.substring(0, 45) + "…";
   }

   private boolean isTargetingOverridden() {
      if (this.teamScope == null) {
         return false;
      } else {
         TeamManager.BotTeam t = this.scopedTeam();
         return t != null && t.getMode() != TeamManager.TargetMode.NONE;
      }
   }

   private int accuracyPercent() {
      TeamManager.BotTeam t = this.scopedTeam();
      vexbot.DifficultyParams dp = t != null ? t.difficultyParams : vexbot.BotSettings.difficultyParams;
      return (int)Math.round(dp.accuracy * 100.0);
   }

   @Override
   protected void vexClicked(int slotId, int button, boolean quickMove, class_1657 player) {
      if (this.teamScope != null && this.scopedTeam() == null) {
         tell(player, "§c[VexBot] Team '§e" + this.teamScope + "§c' no longer exists. Close this menu.");
      } else if (slotId < 0 || slotId >= 54 || this.isPlainClick()) {
         if (slotId == 45 || slotId == 53) {
            int pages = this.pageCount();
            this.page = slotId == 53 ? Math.min(pages - 1, this.page + 1) : Math.max(0, this.page - 1);
            this.render();
            this.method_34252();
         } else if (slotId >= 0 && slotId < 45) {
            List<SettingsCli.Entry> all = this.entries();
            int idx = this.page * 45 + slotId;
            if (idx < all.size()) {
               boolean forward = button != 1;
               String err = SettingsCli.click(this.scope, all.get(idx).key(), forward, quickMove);
               if (err != null) {
                  tell(player, "§c[VexBot] " + err);
               }

               this.render();
               this.method_34252();
               this.persistSettings();
            }
         } else if (slotId < 45 || slotId >= 54) {
            this.vanillaClick(slotId, button, player);
         }
      }
   }

   private static void tell(class_1657 player, String message) {
      if (player instanceof class_3222 sp) {
         sp.method_64398(VexText.literal(sp, message));
      }
   }

   public boolean method_7597(class_1657 player) {
      return true;
   }

   public class_1799 method_7601(class_1657 player, int i) {
      return class_1799.field_8037;
   }

   private void persistSettings() {
      if (vexbot.VexBot.SERVER != null) {
         this.scope.persist(vexbot.VexBot.SERVER);
      }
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
      LockedSlot(class_1277 c, int i, int x, int y) {
         super(c, i, x, y);
      }

      public boolean method_7674(class_1657 p) {
         return false;
      }

      public boolean method_7680(class_1799 s) {
         return false;
      }
   }
}
