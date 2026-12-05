package vexbot.gui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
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
import net.minecraft.class_9296;
import net.minecraft.class_9334;
import net.minecraft.server.MinecraftServer;
import vexbot.bot.BotManager;
import vexbot.compat.McCompat;
import vexbot.compat.VexMenu;
import vexbot.i18n.VexText;
import vexbot.team.TeamManager;

public final class TeamBuilderMenu extends VexMenu {
   private static final int ROWS = 6;
   private static final int SIZE = 54;
   private static final int SLOT_SELECT_ALL = 45;
   private static final int SLOT_DESELECT_ALL = 46;
   private static final int SLOT_COUNT = 49;
   private static final int SLOT_TARGETS = 50;
   private static final int SLOT_SAVE = 52;
   private static final int SLOT_SETTINGS = 53;
   private static final int SLOT_BOT_PREV = 47;
   private static final int SLOT_BOT_NEXT = 48;
   private static final int SLOT_HUMAN_ROW = 37;
   private static final int HUMAN_PER_PAGE = 7;
   private static final int BOT_GRID_MEMBERS = 36;
   private static final int SLOT_HUMAN_PREV = 36;
   private static final int SLOT_HUMAN_NEXT = 44;
   private int botPage = 0;
   private int humanPage = 0;
   private final class_1277 container = new class_1277(54);
   private final MinecraftServer server;
   private final String teamName;
   private final boolean membersOnly;
   private final Set<String> selected = new LinkedHashSet<>();
   private final Set<String> selectedHumans = new LinkedHashSet<>();
   private List<String> botList;
   private List<PlayerMenuHelper.HumanEntry> humanList = new ArrayList<>();
   private int refreshTick = 0;

   public TeamBuilderMenu(int containerId, class_1661 playerInventory, MinecraftServer server, String teamName) {
      this(containerId, playerInventory, server, teamName, false);
   }

   public TeamBuilderMenu(int containerId, class_1661 playerInventory, MinecraftServer server, String teamName, boolean membersOnly) {
      super(class_3917.field_17327, containerId, playerInventory);
      BukkitCompat.setMenuPlayer(this, playerInventory);
      this.server = server;
      String canon = TeamManager.canonicalName(teamName);
      this.teamName = canon != null ? canon : teamName;
      this.membersOnly = membersOnly;
      TeamManager.BotTeam existing = TeamManager.get(this.teamName);
      if (existing != null) {
         this.selected.addAll(existing.getBotNames());

         for (String pname : existing.getPlayerNames()) {
            this.addHumanSelected(pname);
         }
      }

      this.botList = this.currentBotList();
      this.humanList = PlayerMenuHelper.onlineHumans(server, this.teamName);
      class_1799 filler = makeItem(McCompat.pane(class_1767.field_7944), " ");

      for (int i = 0; i < 54; i++) {
         this.container.method_5447(i, filler.method_7972());
      }

      this.rebuildGrid();
      this.refreshCountSlot();
      this.refreshSelectAllSlots();
      this.container
         .method_5447(
            52,
            makeItem(
               McCompat.pane(class_1767.field_7961),
               membersOnly ? "§a✔ Save roster" : "§a✔ Save Team",
               membersOnly ? "§7Save bots + human players for §e" + teamName + "§7." : "§7Save and assign selected bots",
               membersOnly ? "" : "§7to team §e" + teamName + "§7."
            )
         );
      if (membersOnly) {
         this.container.method_5447(50, makeItem(class_1802.field_8407, "§7Attack targets", "§8/vexbot team " + teamName + " targets"));
         this.container.method_5447(53, makeItem(class_1802.field_8407, "§7Gameplay settings", "§8/vexbot team " + teamName + " settings"));
      } else {
         this.container
            .method_5447(
               50, makeItem(class_1802.field_8371, "§cAttack Targets →", "§7Who this team fights (modes, grid).", "§8§e/vexbot team " + teamName + " targets")
            );
         this.container
            .method_5447(
               53,
               makeItem(class_1802.field_8251, "§eGameplay Settings →", "§7Same options as §e/vexbot settings", "§7but only for bots in §e" + teamName + "§7.")
            );
      }

      for (int row = 0; row < 6; row++) {
         for (int col = 0; col < 9; col++) {
            this.method_7621(new TeamBuilderMenu.LockedSlot(this.container, col + row * 9, 8 + col * 18, 18 + row * 18));
         }
      }

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            this.method_7621(new class_1735(playerInventory, col + row * 9 + 9, 8 + col * 18, 138 + row * 18));
         }
      }

      for (int col = 0; col < 9; col++) {
         this.method_7621(new class_1735(playerInventory, col, 8 + col * 18, 196));
      }
   }

   public void method_7623() {
      super.method_7623();
      if (++this.refreshTick >= 2) {
         this.refreshTick = 0;
         List<String> freshBots = this.currentBotList();
         boolean botsChanged = !freshBots.equals(this.botList);
         this.botList = freshBots;
         List<PlayerMenuHelper.HumanEntry> freshHumans = PlayerMenuHelper.onlineHumans(this.server, this.teamName);
         boolean humansChanged = !freshHumans.equals(this.humanList);
         this.humanList = freshHumans;
         if (botsChanged || humansChanged) {
            if (this.botPage > this.maxBotPage()) {
               this.botPage = this.maxBotPage();
            }

            this.rebuildGrid();
            this.refreshSelectAllSlots();
            this.method_34252();
         }

         this.pruneSelectedFromStaleRoster();
         this.refreshCountSlot();
      }
   }

   private void pruneSelectedFromStaleRoster() {
      TeamManager.BotTeam roster = TeamManager.get(this.teamName);
      if (roster != null) {
         this.selected.removeIf(n -> !roster.getBotNames().contains(n) && !this.botList.contains(n));
      }
   }

   private int botPageSize() {
      return 36;
   }

   private int maxBotPage() {
      int ps = this.botPageSize();
      return !this.botList.isEmpty() && ps > 0 ? (this.botList.size() - 1) / ps : 0;
   }

   private List<String> currentBotList() {
      return this.server
         .method_3760()
         .method_14571()
         .stream()
         .filter(p -> !PlayerMenuHelper.isRealPlayer(p))
         .filter(p -> !BotManager.isPracticeBot(p.method_5477().getString()))
         .filter(p -> {
            TeamManager.BotTeam assignedTeam = TeamManager.getTeamForBot(p.method_5477().getString());
            return assignedTeam == null || assignedTeam.getName().equals(this.teamName);
         })
         .map(p -> p.method_5477().getString())
         .sorted()
         .collect(Collectors.toList());
   }

   private void rebuildGrid() {
      class_1799 filler = makeItem(McCompat.pane(class_1767.field_7944), " ");
      int ps = this.botPageSize();

      for (int i = 0; i < ps; i++) {
         this.container.method_5447(i, filler.method_7972());
      }

      if (this.botList.isEmpty()) {
         this.botPage = 0;
         this.container
            .method_5447(
               4,
               makeItem(
                  class_1802.field_8077, "§cNo bots spawned yet", "§7Use §e/vexbot spawn <name>", "§7to spawn bots, then reopen", "§7this menu to assign them."
               )
            );
      } else {
         if (this.botPage > this.maxBotPage()) {
            this.botPage = this.maxBotPage();
         }

         int offset = this.botPage * ps;
         int shown = Math.min(ps, this.botList.size() - offset);

         for (int i = 0; i < shown; i++) {
            this.container.method_5447(i, this.makeBotHead(this.botList.get(offset + i)));
         }
      }

      this.refreshPaginationSlots(filler);
      int maxHumanPage = this.maxHumanPage();
      if (this.humanPage > maxHumanPage) {
         this.humanPage = maxHumanPage;
      }

      int hOffset = this.humanPage * 7;

      for (int j = 0; j < 7; j++) {
         int slot = 37 + j;
         int hidx = hOffset + j;
         if (hidx < this.humanList.size()) {
            this.container.method_5447(slot, this.makeHumanHead(this.humanList.get(hidx)));
         } else if (j == 3 && this.humanList.isEmpty()) {
            this.container
               .method_5447(
                  slot, makeItem(class_1802.field_8575, "§8No guests online", "§7LAN / Essential friends appear here", "§7when they join your world.")
               );
         } else {
            this.container.method_5447(slot, filler.method_7972());
         }
      }

      this.refreshHumanPaginationSlots(filler);
   }

   private int maxHumanPage() {
      return this.humanList.isEmpty() ? 0 : (this.humanList.size() - 1) / 7;
   }

   private void refreshHumanPaginationSlots(class_1799 filler) {
      if (this.maxHumanPage() <= 0) {
         this.container.method_5447(36, filler.method_7972());
         this.container.method_5447(44, filler.method_7972());
      } else {
         int pages = this.maxHumanPage() + 1;
         String pageLine = "§7Players page §f" + (this.humanPage + 1) + "§7/§f" + pages;
         if (this.humanPage > 0) {
            this.container.method_5447(36, makeItem(class_1802.field_8236, "§e◀ Prev players", pageLine));
         } else {
            this.container.method_5447(36, makeItem(McCompat.pane(class_1767.field_7944), "§8◀ First page", pageLine));
         }

         if (this.humanPage < this.maxHumanPage()) {
            this.container.method_5447(44, makeItem(class_1802.field_8236, "§eNext players ▶", pageLine));
         } else {
            this.container.method_5447(44, makeItem(McCompat.pane(class_1767.field_7944), "§8Last page ▶", pageLine));
         }
      }
   }

   private void refreshPaginationSlots(class_1799 filler) {
      if (this.maxBotPage() <= 0) {
         this.container.method_5447(47, filler.method_7972());
         this.container.method_5447(48, filler.method_7972());
      } else {
         int pages = this.maxBotPage() + 1;
         String pageLine = "§7Bots page §f" + (this.botPage + 1) + "§7/§f" + pages;
         if (this.botPage > 0) {
            this.container
               .method_5447(47, makeItem(class_1802.field_8236, "§e◀ Previous bots", pageLine, "§8Click for previous " + this.botPageSize() + " bots"));
         } else {
            this.container.method_5447(47, makeItem(McCompat.pane(class_1767.field_7944), "§8◀ First page", pageLine));
         }

         if (this.botPage < this.maxBotPage()) {
            this.container.method_5447(48, makeItem(class_1802.field_8236, "§eNext bots ▶", pageLine, "§8Click for next " + this.botPageSize() + " bots"));
         } else {
            this.container.method_5447(48, makeItem(McCompat.pane(class_1767.field_7944), "§8Last page ▶", pageLine));
         }
      }
   }

   @Override
   protected void vexClicked(int slotId, int button, boolean quickMove, class_1657 player) {
      if (slotId < 0 || slotId >= 54 || this.isPlainClick()) {
         if (slotId == 52) {
            this.commitBotRoster();
            this.commitHumanRoster();
            if (vexbot.VexBot.SERVER != null) {
               vexbot.SettingsPersistence.save(vexbot.VexBot.SERVER);
            }

            if (player instanceof class_3222 sp) {
               TeamManager.BotTeam saved = TeamManager.get(this.teamName);
               String humans = saved != null && !saved.getPlayerNames().isEmpty() ? "§f" + String.join("§7, §f", saved.getPlayerNames()) : "§8(none)";
               sp.method_64398(
                  VexText.literal(
                     "§a[VexBot] Team §e"
                        + this.teamName
                        + " §asaved — §7bots: §f"
                        + (saved != null ? saved.getBotNames().size() : 0)
                        + "§7, humans: "
                        + humans
                        + "§7. §8(Use §e/vexbot team join§8 to add yourself; deselect here to remove.)"
                  )
               );
               sp.method_7346();
            }
         } else if (!this.membersOnly && slotId == 50) {
            this.commitBotRoster();
            this.commitHumanRoster();
            if (vexbot.VexBot.SERVER != null) {
               vexbot.SettingsPersistence.save(vexbot.VexBot.SERVER);
            }

            if (player instanceof class_3222 sp) {
               sp.method_17355(
                  new class_747((id, inv, p) -> new TeamTargetsMenu(id, inv, this.server, this.teamName), VexText.literal("Team targets: " + this.teamName))
               );
            }
         } else if (!this.membersOnly && slotId == 53) {
            this.commitBotRoster();
            this.commitHumanRoster();
            if (vexbot.VexBot.SERVER != null) {
               vexbot.SettingsPersistence.save(vexbot.VexBot.SERVER);
            }

            if (player instanceof class_3222 sp) {
               TeamSettingsMenu.open(sp, this.teamName);
            }
         } else if (slotId == 45) {
            this.selected.addAll(this.botList);

            for (PlayerMenuHelper.HumanEntry e : this.humanList) {
               if (e.state() != PlayerMenuHelper.HumanRowState.ON_OTHER_TEAM) {
                  this.addHumanSelected(e.name());
               }
            }

            this.commitBotRoster();
            this.commitHumanRoster();
            this.refreshBotAndHumanVisuals();
            this.refreshCountSlot();
            this.refreshSelectAllSlots();
            this.method_34252();
         } else if (slotId == 46) {
            this.selected.clear();
            this.selectedHumans.clear();
            this.commitBotRoster();
            this.commitHumanRoster();
            this.refreshBotAndHumanVisuals();
            this.refreshCountSlot();
            this.refreshSelectAllSlots();
            this.method_34252();
         } else if (slotId == 47 && this.botPage > 0) {
            this.botPage--;
            this.rebuildGrid();
            this.refreshCountSlot();
            this.refreshSelectAllSlots();
            this.method_34252();
         } else if (slotId == 48 && this.botPage < this.maxBotPage()) {
            this.botPage++;
            this.rebuildGrid();
            this.refreshCountSlot();
            this.refreshSelectAllSlots();
            this.method_34252();
         } else {
            int ps = this.botPageSize();
            int offset = this.botPage * ps;
            if (slotId >= 0 && slotId < ps) {
               int idx = offset + slotId;
               if (idx < this.botList.size()) {
                  String name = this.botList.get(idx);
                  if (this.selected.contains(name)) {
                     this.selected.remove(name);
                  } else {
                     this.selected.add(name);
                  }

                  this.commitBotRoster();
                  this.container.method_5447(slotId, this.makeBotHead(name));
                  this.refreshCountSlot();
                  this.refreshSelectAllSlots();
                  this.method_34252();
               }
            } else if (slotId == 36 && this.humanPage > 0) {
               this.humanPage--;
               this.rebuildGrid();
               this.refreshCountSlot();
               this.refreshSelectAllSlots();
               this.method_34252();
            } else if (slotId == 44 && this.humanPage < this.maxHumanPage()) {
               this.humanPage++;
               this.rebuildGrid();
               this.refreshCountSlot();
               this.refreshSelectAllSlots();
               this.method_34252();
            } else if (slotId >= 37 && slotId < 44) {
               int idx = this.humanPage * 7 + (slotId - 37);
               if (idx >= 0 && idx < this.humanList.size()) {
                  PlayerMenuHelper.HumanEntry entry = this.humanList.get(idx);
                  if (entry.state() == PlayerMenuHelper.HumanRowState.ON_OTHER_TEAM) {
                     if (player instanceof class_3222 sp) {
                        sp.method_64398(
                           VexText.literal(
                              sp,
                              "§c[VexBot] §e"
                                 + entry.name()
                                 + " §cis on team §e"
                                 + TeamManager.getTeamForMember(entry.name()).getName()
                                 + "§c — remove them there first."
                           )
                        );
                     }

                     return;
                  }

                  String hname = entry.name();
                  if (this.containsHumanSelected(hname)) {
                     this.removeHumanSelected(hname);
                  } else {
                     this.addHumanSelected(hname);
                  }

                  this.commitHumanRoster();
                  this.container.method_5447(slotId, this.makeHumanHead(entry));
                  this.refreshCountSlot();
                  this.refreshSelectAllSlots();
                  this.method_34252();
               }
            } else {
               this.vanillaClick(slotId, button, player);
            }
         }
      }
   }

   private void commitBotRoster() {
      TeamManager.setTeamBots(this.teamName, this.selected);
   }

   private void commitHumanRoster() {
      TeamManager.BotTeam team = TeamManager.get(this.teamName);
      Set<String> previous = (Set<String>)(team != null ? new LinkedHashSet<>(team.getPlayerNames()) : Set.of());
      LinkedHashSet<String> normalized = new LinkedHashSet<>();

      for (String name : this.selectedHumans) {
         if (name != null && !name.isBlank()) {
            class_3222 live = BotManager.resolveNonBotPlayerByName(this.server, name);
            normalized.add(live != null ? live.method_5477().getString() : name.strip());
         }
      }

      this.selectedHumans.clear();
      this.selectedHumans.addAll(normalized);
      TeamManager.setTeamPlayers(this.teamName, this.selectedHumans);

      for (String old : previous) {
         if (!this.containsHumanSelected(old)) {
            TeamManager.removePlayerFromTeam(this.teamName, old);
         }
      }

      this.humanList = PlayerMenuHelper.onlineHumans(this.server, this.teamName);
   }

   private void refreshBotAndHumanVisuals() {
      class_1799 filler = makeItem(McCompat.pane(class_1767.field_7944), " ");
      int ps = this.botPageSize();
      int offset = this.botPage * ps;

      for (int i = 0; i < ps; i++) {
         if (offset + i < this.botList.size()) {
            this.container.method_5447(i, this.makeBotHead(this.botList.get(offset + i)));
         } else {
            this.container.method_5447(i, filler.method_7972());
         }
      }

      this.refreshPaginationSlots(filler);
      int hOffset = this.humanPage * 7;

      for (int j = 0; j < 7; j++) {
         int hidx = hOffset + j;
         int slot = 37 + j;
         if (hidx < this.humanList.size()) {
            this.container.method_5447(slot, this.makeHumanHead(this.humanList.get(hidx)));
         } else {
            this.container.method_5447(slot, filler.method_7972());
         }
      }

      this.refreshHumanPaginationSlots(filler);
   }

   private boolean containsHumanSelected(String name) {
      for (String s : this.selectedHumans) {
         if (s != null && s.equalsIgnoreCase(name)) {
            return true;
         }
      }

      return false;
   }

   private void addHumanSelected(String name) {
      this.removeHumanSelected(name);
      this.selectedHumans.add(name);
   }

   private void removeHumanSelected(String name) {
      this.selectedHumans.removeIf(s -> s != null && s.equalsIgnoreCase(name));
   }

   public boolean method_7597(class_1657 player) {
      return true;
   }

   public class_1799 method_7601(class_1657 player, int i) {
      return class_1799.field_8037;
   }

   private class_1799 makeHumanHead(PlayerMenuHelper.HumanEntry entry) {
      String playerName = entry.name();
      boolean isSelected = this.containsHumanSelected(playerName);
      class_1799 head = new class_1799(class_1802.field_8575);
      class_3222 sp = BotManager.resolveNonBotPlayerByName(this.server, playerName);
      if (sp != null) {
         head.method_57379(class_9334.field_49617, class_9296.method_73307(sp.method_7334()));
      }
      String prefix = switch (entry.state()) {
         case ON_OTHER_TEAM -> "§8";
         case ON_THIS_TEAM, AVAILABLE -> isSelected ? "§b" : "§7";
      };
      String suffix = isSelected ? " §b✔" : (entry.state() == PlayerMenuHelper.HumanRowState.ON_OTHER_TEAM ? " §8(other team)" : "");
      head.method_57379(class_9334.field_49631, VexText.literal(prefix + playerName + suffix).method_10862(class_2583.field_24360.method_10978(false)));
      List<class_2561> lore = new ArrayList<>();
      if (entry.state() == PlayerMenuHelper.HumanRowState.ON_OTHER_TEAM) {
         TeamManager.BotTeam other = TeamManager.getTeamForMember(playerName);
         lore.add(VexText.literal("§8On team §e" + (other != null ? other.getName() : "?")).method_10862(class_2583.field_24360.method_10978(false)));
         lore.add(VexText.literal("§8Cannot add here").method_10862(class_2583.field_24360.method_10978(false)));
      } else if (isSelected) {
         lore.add(VexText.literal("§b✔ On team roster").method_10862(class_2583.field_24360.method_10978(false)));
         lore.add(VexText.literal("§8Click to remove").method_10862(class_2583.field_24360.method_10978(false)));
      } else {
         lore.add(VexText.literal("§8Click to add to team").method_10862(class_2583.field_24360.method_10978(false)));
      }

      lore.add(VexText.literal("§8Real player (LAN guest OK)").method_10862(class_2583.field_24360.method_10978(false)));
      head.method_57379(class_9334.field_49632, new class_9290(lore));
      return head;
   }

   private class_1799 makeBotHead(String botName) {
      boolean isSelected = this.selected.contains(botName);
      TeamManager.BotTeam savedTeam = TeamManager.get(this.teamName);
      boolean isSaved = savedTeam != null && savedTeam.getBotNames().contains(botName);
      class_1799 head = new class_1799(class_1802.field_8575);
      class_3222 botPlayer = BotManager.resolveTrackedBotPlayer(this.server, botName);
      if (botPlayer != null) {
         head.method_57379(class_9334.field_49617, class_9296.method_73307(botPlayer.method_7334()));
      }

      String displayName = isSelected ? "§a" + botName + " §a✔" : "§7" + botName;
      head.method_57379(class_9334.field_49631, VexText.literal(displayName).method_10862(class_2583.field_24360.method_10978(false)));
      List<class_2561> lore = new ArrayList<>();
      if (isSelected) {
         lore.add(VexText.literal(isSaved ? "§a✔ In this team" : "§e✔ Selected (unsaved)").method_10862(class_2583.field_24360.method_10978(false)));
      } else {
         lore.add(VexText.literal("§8Click to add to team").method_10862(class_2583.field_24360.method_10978(false)));
      }

      head.method_57379(class_9334.field_49632, new class_9290(lore));
      return head;
   }

   private void refreshSelectAllSlots() {
      boolean allBots = !this.botList.isEmpty() && this.selected.containsAll(this.botList);
      boolean allHumans = this.humanList.isEmpty()
         || this.humanList.stream().filter(e -> e.state() != PlayerMenuHelper.HumanRowState.ON_OTHER_TEAM).allMatch(e -> this.containsHumanSelected(e.name()));
      boolean allSelected = allBots && allHumans;
      this.container
         .method_5447(
            45,
            makeItem(
               allSelected ? McCompat.pane(class_1767.field_7961) : McCompat.pane(class_1767.field_7942),
               "§a✔ Select All",
               "§7All listed bots + online real players (row below bots)."
            )
         );
      this.container.method_5447(46, makeItem(McCompat.pane(class_1767.field_7964), "§c✖ Deselect All", "§7Clears bot and human selections."));
   }

   private void refreshCountSlot() {
      int selBots = this.selected.size();
      int onlineBots = this.botList.size();
      int hSel = this.selectedHumans.size();
      int hOnline = this.humanList.size();
      String text = "§a" + selBots + " §7bots §8| §b" + hSel + "§7/§f" + hOnline + " §7humans §8| §f" + onlineBots + " §7bots online";
      if (this.maxBotPage() > 0) {
         text = text + " §8| §7bot p.§f" + (this.botPage + 1) + "§7/§f" + (this.maxBotPage() + 1);
      }

      if (this.maxHumanPage() > 0) {
         text = text + " §8| §7player p.§f" + (this.humanPage + 1) + "§7/§f" + (this.maxHumanPage() + 1);
      }

      this.container
         .method_5447(
            49, makeItem(selBots <= 0 && this.selectedHumans.isEmpty() ? McCompat.pane(class_1767.field_7944) : McCompat.pane(class_1767.field_7961), text)
         );
   }

   static class_1799 makeItem(class_1792 item, String name, String... lore) {
      class_1799 stack = new class_1799(item);
      stack.method_57379(class_9334.field_49631, VexText.literal(name).method_10862(class_2583.field_24360.method_10978(false)));
      List<String> loreLines = Arrays.stream(lore).filter(s -> !s.isEmpty()).toList();
      if (!loreLines.isEmpty()) {
         List<class_2561> lines = loreLines.stream().map(l -> VexText.literal(l).method_10862(class_2583.field_24360.method_10978(false))).toList();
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
