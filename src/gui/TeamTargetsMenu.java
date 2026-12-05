package vexbot.gui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.Map.Entry;
import java.util.stream.Collectors;
import net.minecraft.class_1277;
import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1735;
import net.minecraft.class_1767;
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

public final class TeamTargetsMenu extends VexMenu {
   private static final int ROWS = 6;
   private static final int SIZE = 54;
   private static final int SLOT_STOP = 9;
   private static final int SLOT_ALL = 10;
   private static final int SLOT_SPEC = 11;
   private static final int SLOT_EDIT = 12;
   private static final int SLOT_REVENGE = 13;
   private static final int SLOT_SPEC_TEAMS = 14;
   private static final int SLOT_DELETE = 17;
   private static final int SLOT_PAGE_PREV = 15;
   private static final int SLOT_PAGE_NEXT = 16;
   private static final int SLOT_STATUS = 35;
   private static final int ENTITY_GRID_START = 36;
   private static final int ENTITY_GRID_SIZE = 18;
   private final class_1277 container = new class_1277(54);
   private final MinecraftServer server;
   private final String teamName;
   private List<TeamTargetsMenu.TargetCandidate> entityList;
   private List<String> teamList;
   private int entityPage = 0;
   private int teamPage = 0;

   public TeamTargetsMenu(int containerId, class_1661 playerInventory, MinecraftServer server, String teamName) {
      super(class_3917.field_17327, containerId, playerInventory);
      BukkitCompat.setMenuPlayer(this, playerInventory);
      this.server = server;
      String canon = TeamManager.canonicalName(teamName);
      this.teamName = canon != null ? canon : teamName;
      this.entityList = this.computeEntityList();
      this.teamList = this.computeTeamList();
      this.buildContainer();

      for (int row = 0; row < 6; row++) {
         for (int col = 0; col < 9; col++) {
            this.method_7621(new TeamTargetsMenu.LockedSlot(this.container, col + row * 9, 8 + col * 18, 18 + row * 18));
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

   @Override
   protected void vexClicked(int slotId, int button, boolean quickMove, class_1657 player) {
      if (slotId < 0 || slotId >= 54 || this.isPlainClick()) {
         TeamManager.BotTeam team = TeamManager.get(this.teamName);
         if (team != null) {
            if (slotId == 9) {
               TeamManager.setTargets(this.teamName, Collections.emptyList());
               TeamManager.setTargetTeams(this.teamName, Collections.emptyList());
               TeamManager.setMode(this.teamName, TeamManager.TargetMode.NONE);
               this.rebuildAndSync();
            } else if (slotId == 10) {
               TeamManager.setMode(this.teamName, TeamManager.TargetMode.ALL_PLAYERS);
               this.rebuildAndSync();
            } else if (slotId == 11) {
               if (team.getMode() != TeamManager.TargetMode.SPECIFIC) {
                  TeamManager.setMode(this.teamName, TeamManager.TargetMode.SPECIFIC);
               }

               this.rebuildAndSync();
            } else if (slotId == 14) {
               if (team.getMode() != TeamManager.TargetMode.SPECIFIC_TEAMS) {
                  TeamManager.setMode(this.teamName, TeamManager.TargetMode.SPECIFIC_TEAMS);
               }

               this.rebuildAndSync();
            } else if (slotId == 12) {
               if (player instanceof class_3222 sp) {
                  sp.method_64398(VexText.literal(sp, "§7Edit who is on this team: §e/vexbot team " + this.teamName + " members"));
               }
            } else if (slotId == 17) {
               if (player instanceof class_3222 sp) {
                  sp.method_17355(
                     new class_747((id, inv, p) -> new TeamDeleteConfirmMenu(id, inv, this.teamName), VexText.literal("Delete Team: " + this.teamName))
                  );
               }
            } else if (slotId == 13) {
               TeamManager.setTeamRevengeMode(this.teamName, !team.isRevengeMode());
               this.rebuildAndSync();
            } else if (slotId == 15) {
               if (team.getMode() == TeamManager.TargetMode.SPECIFIC_TEAMS && this.teamPage > 0) {
                  this.teamPage--;
                  this.rebuildVisuals();
               } else if (team.getMode() != TeamManager.TargetMode.SPECIFIC_TEAMS && this.entityPage > 0) {
                  this.entityPage--;
                  this.rebuildVisuals();
               }
            } else if (slotId != 16) {
               if (!this.handleEntityGridClick(slotId, team, player)) {
                  this.vanillaClick(slotId, button, player);
               }
            } else {
               if (team.getMode() == TeamManager.TargetMode.SPECIFIC_TEAMS && this.teamPage < this.maxTeamPage()) {
                  this.teamPage++;
                  this.rebuildVisuals();
               } else if (team.getMode() != TeamManager.TargetMode.SPECIFIC_TEAMS && this.entityPage < this.maxEntityPage()) {
                  this.entityPage++;
                  this.rebuildVisuals();
               }
            }
         }
      }
   }

   public boolean method_7597(class_1657 player) {
      return true;
   }

   public class_1799 method_7601(class_1657 player, int i) {
      return class_1799.field_8037;
   }

   public void method_7623() {
      super.method_7623();
      List<TeamTargetsMenu.TargetCandidate> freshE = this.computeEntityList();
      List<String> freshT = this.computeTeamList();
      if (!freshE.equals(this.entityList) || !freshT.equals(this.teamList)) {
         this.entityList = freshE;
         this.teamList = freshT;
         if (this.entityPage > this.maxEntityPage()) {
            this.entityPage = this.maxEntityPage();
         }

         if (this.teamPage > this.maxTeamPage()) {
            this.teamPage = this.maxTeamPage();
         }

         this.buildContainer();
         this.method_34252();
      }
   }

   private List<TeamTargetsMenu.TargetCandidate> computeEntityList() {
      List<TeamTargetsMenu.TargetCandidate> humans = new ArrayList<>();
      List<TeamTargetsMenu.TargetCandidate> bots = new ArrayList<>();

      for (class_3222 p : this.server.method_3760().method_14571()) {
         if (!p.method_7325()) {
            String name = p.method_5477().getString();
            boolean teammate = TeamManager.isMemberOfTeam(this.teamName, name);
            if (!PlayerMenuHelper.isRealPlayer(p)) {
               if (!teammate) {
                  bots.add(new TeamTargetsMenu.TargetCandidate(name, true, false));
               }
            } else {
               humans.add(new TeamTargetsMenu.TargetCandidate(name, false, teammate));
            }
         }
      }

      humans.sort(Comparator.comparing(c -> c.name));
      bots.sort(Comparator.comparing(c -> c.name));
      List<TeamTargetsMenu.TargetCandidate> result = new ArrayList<>(humans.size() + bots.size());
      result.addAll(humans);
      result.addAll(bots);
      return result;
   }

   private List<String> computeTeamList() {
      return TeamManager.teamNames().stream().filter(name -> !name.equals(this.teamName)).sorted().collect(Collectors.toList());
   }

   private int maxEntityPage() {
      return this.entityList.isEmpty() ? 0 : (this.entityList.size() - 1) / 18;
   }

   private int maxTeamPage() {
      return this.teamList.isEmpty() ? 0 : (this.teamList.size() - 1) / 18;
   }

   private void buildContainer() {
      TeamManager.BotTeam team = TeamManager.get(this.teamName);
      TeamManager.TargetMode mode = team != null ? team.getMode() : TeamManager.TargetMode.NONE;
      Set<String> targets = team != null ? team.getTargetNames() : Collections.emptySet();
      Set<String> targetTeams = team != null ? team.getTargetTeamNames() : Collections.emptySet();
      if (mode == TeamManager.TargetMode.SPECIFIC_TEAMS) {
         if (this.teamPage > this.maxTeamPage()) {
            this.teamPage = this.maxTeamPage();
         }
      } else if (this.entityPage > this.maxEntityPage()) {
         this.entityPage = this.maxEntityPage();
      }

      class_1799 filler = TeamBuilderMenu.makeItem(McCompat.pane(class_1767.field_7944), " ");

      for (int i = 0; i < 54; i++) {
         this.container.method_5447(i, filler.method_7972());
      }

      int nb = team == null ? 0 : team.getBotNames().size();
      int np = team == null ? 0 : team.getPlayerNames().size();
      long humanCandidates = this.entityList.stream().filter(c -> !c.bot() && !c.teammate()).count();
      long botCandidates = this.entityList.stream().filter(c -> c.bot()).count();
      long teammatesShown = this.entityList.stream().filter(c -> c.teammate()).count();
      List<String> bannerLore = new ArrayList<>();
      bannerLore.add("§7Roster: §a" + nb + " §7bot(s), §b" + np + " §7player(s)");
      bannerLore.add("§7Attackable: §a" + botCandidates + " §7bot(s), §b" + humanCandidates + " §7player(s)");
      if (teammatesShown > 0L) {
         bannerLore.add("§8Teammates shown (§e" + teammatesShown + "§8) — remove via §e/vexbot team <team> members");
      }

      bannerLore.add("§8Roster: §e/vexbot team " + this.teamName + " members");
      bannerLore.add("§8Gameplay: §e/vexbot team " + this.teamName + " settings");
      this.container.method_5447(4, TeamBuilderMenu.makeItem(class_1802.field_8448, "§eTeam: " + this.teamName, bannerLore.toArray(new String[0])));
      boolean stopActive = mode == TeamManager.TargetMode.NONE;
      this.container
         .method_5447(
            9,
            TeamBuilderMenu.makeItem(
               stopActive ? McCompat.pane(class_1767.field_7964) : McCompat.pane(class_1767.field_7944),
               stopActive ? "§c✖ Stop Attacking §c[Active]" : "§7✖ Stop Attacking",
               "§7No scripted targets. Enable §eAuto Target",
               "§7in team settings to hunt while stopped."
            )
         );
      boolean allActive = mode == TeamManager.TargetMode.ALL_PLAYERS;
      this.container
         .method_5447(
            10,
            TeamBuilderMenu.makeItem(
               allActive ? McCompat.pane(class_1767.field_7961) : McCompat.pane(class_1767.field_7944),
               allActive ? "§a⚔ Attack All §a[Active]" : "§7⚔ Attack All",
               "§7Bots will attack the nearest",
               "§7non-team entity."
            )
         );
      boolean specActive = mode == TeamManager.TargetMode.SPECIFIC;
      this.container
         .method_5447(
            11,
            TeamBuilderMenu.makeItem(
               specActive ? McCompat.pane(class_1767.field_7955) : McCompat.pane(class_1767.field_7944),
               specActive ? "§b\ud83d\udc65 Attack Specific §b[Active]" : "§7\ud83d\udc65 Attack Specific",
               specActive ? "§7" + targets.size() + " target(s) chosen." : "§7Pick targets below.",
               "§8Click to enable, then pick targets."
            )
         );
      boolean specTeamsActive = mode == TeamManager.TargetMode.SPECIFIC_TEAMS;
      this.container
         .method_5447(
            14,
            TeamBuilderMenu.makeItem(
               specTeamsActive ? McCompat.pane(class_1767.field_7966) : McCompat.pane(class_1767.field_7944),
               specTeamsActive ? "§9\ud83d\udee1 Attack Teams §9[Active]" : "§7\ud83d\udee1 Attack Teams",
               specTeamsActive ? "§7" + targetTeams.size() + " team(s) chosen." : "§7Pick teams below.",
               "§8Click to enable, then pick teams."
            )
         );
      this.container
         .method_5447(
            12,
            TeamBuilderMenu.makeItem(
               class_1802.field_8674,
               "§e✏ Team roster",
               "§7Run §e/vexbot team " + this.teamName + " members",
               "§7to add or remove bots.",
               "§8(Humans: §e/vexbot team join " + this.teamName + "§8)"
            )
         );
      boolean revenge = team != null && team.isRevengeMode();
      this.container
         .method_5447(
            13,
            TeamBuilderMenu.makeItem(
               revenge ? McCompat.pane(class_1767.field_7961) : McCompat.pane(class_1767.field_7964),
               revenge ? "§aRevenge Mode §a[ON]" : "§cRevenge Mode §c[OFF]",
               "§7Bots retaliate when hit by a player.",
               "§8(Overrides team targeting.)",
               "§8[Currently: " + (revenge ? "§aON" : "§cOFF") + "§8]"
            )
         );
      this.container
         .method_5447(
            17,
            TeamBuilderMenu.makeItem(
               class_1802.field_8626, "§c\ud83d\uddd1 Delete Team", "§7Permanently delete team §e" + this.teamName + "§7.", "§8Opens a confirmation menu."
            )
         );
      this.refreshPaginationSlots(filler, mode);

      for (int s = 18; s <= 34; s++) {
         this.container.method_5447(s, filler.method_7972());
      }
      String statusText = switch (mode) {
         case NONE -> "§cNo attack directive. §7(Enable §eAuto Target §7in team settings to hunt.)";
         case ALL_PLAYERS -> "§aAttacking all non-team entities.";
         case SPECIFIC -> targets.isEmpty() ? "§eSpecific mode — pick targets above." : "§aTargeting §e" + targets.size() + " §aentit(ies).";
         case SPECIFIC_TEAMS -> targetTeams.isEmpty() ? "§eTeam mode — pick teams above." : "§aTargeting §e" + targetTeams.size() + " §ateam(s).";
      };
      List<String> statusLore = new ArrayList<>();
      if (teammatesShown > 0L) {
         statusLore.add("§8Teammates (gray heads) cannot be attack targets.");
         statusLore.add("§8Remove from roster: §e/vexbot team " + this.teamName + " members");
      }

      if (humanCandidates == 0L && botCandidates == 0L) {
         statusLore.add("§8No attackable players online — invite friends or pick Attack Teams.");
      }

      class_1799 statusItem = TeamBuilderMenu.makeItem(class_1802.field_8407, statusText, statusLore.toArray(new String[0]));
      this.container.method_5447(35, statusItem);
      if (mode == TeamManager.TargetMode.SPECIFIC_TEAMS) {
         int offset = this.teamPage * 18;

         for (int i = 0; i < 18; i++) {
            int slot = 36 + i;
            int idx = offset + i;
            if (idx < this.teamList.size()) {
               this.container.method_5447(slot, this.makeTeamTargetHead(this.teamList.get(idx), targetTeams));
            } else {
               this.container.method_5447(slot, filler.method_7972());
            }
         }
      } else {
         int offset = this.entityPage * 18;

         for (int ix = 0; ix < 18; ix++) {
            int slot = 36 + ix;
            int idx = offset + ix;
            if (idx < this.entityList.size()) {
               this.container.method_5447(slot, this.makeEntityHead(this.entityList.get(idx), targets, mode, team));
            } else {
               this.container.method_5447(slot, filler.method_7972());
            }
         }
      }
   }

   private void refreshPaginationSlots(class_1799 filler, TeamManager.TargetMode mode) {
      boolean teamPaging = mode == TeamManager.TargetMode.SPECIFIC_TEAMS && this.teamList.size() > 18;
      boolean entityPaging = mode != TeamManager.TargetMode.SPECIFIC_TEAMS && this.entityList.size() > 18;
      if (!teamPaging && !entityPaging) {
         this.container.method_5447(15, filler.method_7972());
         this.container.method_5447(16, filler.method_7972());
      } else {
         int page = teamPaging ? this.teamPage : this.entityPage;
         int maxPage = teamPaging ? this.maxTeamPage() : this.maxEntityPage();
         String kind = teamPaging ? "teams" : "targets";
         int pages = maxPage + 1;
         String pageLine = "§7" + kind + " page §f" + (page + 1) + "§7/§f" + pages;
         if (page > 0) {
            this.container.method_5447(15, TeamBuilderMenu.makeItem(class_1802.field_8236, "§e◀ Previous", pageLine, "§8Click for previous 18 " + kind));
         } else {
            this.container.method_5447(15, TeamBuilderMenu.makeItem(McCompat.pane(class_1767.field_7944), "§8◀ First page", pageLine));
         }

         if (page < maxPage) {
            this.container.method_5447(16, TeamBuilderMenu.makeItem(class_1802.field_8236, "§eNext ▶", pageLine, "§8Click for next 18 " + kind));
         } else {
            this.container.method_5447(16, TeamBuilderMenu.makeItem(McCompat.pane(class_1767.field_7944), "§8Last page ▶", pageLine));
         }
      }
   }

   private void rebuildVisuals() {
      this.buildContainer();
      this.method_34252();
   }

   private void rebuildAndSync() {
      this.rebuildVisuals();
      if (vexbot.VexBot.SERVER != null) {
         vexbot.SettingsPersistence.save(vexbot.VexBot.SERVER);
      }
   }

   private boolean handleEntityGridClick(int slotId, TeamManager.BotTeam team, class_1657 player) {
      if (slotId >= 0 && slotId < this.field_7761.size()) {
         class_1735 clicked = (class_1735)this.field_7761.get(slotId);
         if (clicked.field_7871 != this.container) {
            return false;
         } else {
            int containerSlot = clicked.method_34266();
            int gridIdx = containerSlot - 36;
            if (gridIdx >= 0 && gridIdx < 18) {
               TeamManager.TargetMode mode = team.getMode();
               if (mode == TeamManager.TargetMode.SPECIFIC || mode == TeamManager.TargetMode.NONE || mode == TeamManager.TargetMode.ALL_PLAYERS) {
                  int idx = this.entityPage * 18 + gridIdx;
                  if (idx >= this.entityList.size()) {
                     return true;
                  } else {
                     TeamTargetsMenu.TargetCandidate candidate = this.entityList.get(idx);
                     if (candidate.teammate()) {
                        if (player instanceof class_3222 sp) {
                           sp.method_64398(
                              VexText.literal(
                                 sp,
                                 "§c[VexBot] §e"
                                    + candidate.name()
                                    + " §cis on your team roster — cannot attack. Remove them with §e/vexbot team "
                                    + this.teamName
                                    + " members"
                              )
                           );
                        }

                        return true;
                     } else {
                        String targetName = candidate.name();
                        Set<String> current = new LinkedHashSet<>(team.getTargetNames());
                        boolean nowTargeted = TeamManager.toggleTargetName(current, targetName);
                        TeamManager.setTargets(this.teamName, current);
                        this.rebuildAndSync();
                        if (player instanceof class_3222 sp) {
                           int n = current.size();
                           sp.method_64398(
                              VexText.literal(
                                 sp,
                                 nowTargeted
                                    ? "§a[VexBot] Now targeting §e"
                                       + targetName
                                       + (n >= 2 ? " §7(§f" + n + " §7targets — bots split evenly by gear power)" : "")
                                    : "§7[VexBot] Removed §e" + targetName + " §7from targets"
                              )
                           );
                        }

                        return true;
                     }
                  }
               } else if (mode == TeamManager.TargetMode.SPECIFIC_TEAMS) {
                  int idx = this.teamPage * 18 + gridIdx;
                  if (idx >= this.teamList.size()) {
                     return true;
                  } else {
                     String targetTeam = this.teamList.get(idx);
                     Set<String> currentTeams = new LinkedHashSet<>(team.getTargetTeamNames());
                     if (currentTeams.contains(targetTeam)) {
                        currentTeams.remove(targetTeam);
                     } else {
                        currentTeams.add(targetTeam);
                     }

                     TeamManager.setTargetTeams(this.teamName, currentTeams);
                     this.rebuildAndSync();
                     return true;
                  }
               } else {
                  return false;
               }
            } else {
               return false;
            }
         }
      } else {
         return false;
      }
   }

   private class_1799 makeEntityHead(TeamTargetsMenu.TargetCandidate candidate, Set<String> targets, TeamManager.TargetMode mode, TeamManager.BotTeam team) {
      String name = candidate.name();
      boolean isTargeted = TeamManager.targetNamesContains(targets, name);
      String assigned = team != null && isTargeted && team.getBotNames().size() >= 2 ? countBotsAssignedTo(team, name) + " bots" : null;
      class_1799 head = new class_1799(class_1802.field_8575);
      class_3222 p = BotManager.resolveTrackedBotPlayer(this.server, name);
      if (p == null) {
         p = BotManager.resolveNonBotPlayerByName(this.server, name);
      }

      if (p != null) {
         head.method_57379(class_9334.field_49617, class_9296.method_73307(p.method_7334()));
      }

      String prefix = candidate.teammate() ? "§8" : (isTargeted ? "§a" : "§7");
      String suffix = candidate.teammate() ? " §8(roster)" : (isTargeted ? " §a✔" : "");
      head.method_57379(class_9334.field_49631, VexText.literal(prefix + name + suffix).method_10862(class_2583.field_24360.method_10978(false)));
      List<class_2561> lore = new ArrayList<>();
      if (candidate.teammate()) {
         lore.add(VexText.literal("§8On your team — not attackable").method_10862(class_2583.field_24360.method_10978(false)));
         lore.add(VexText.literal("§8/vexbot team " + this.teamName + " members").method_10862(class_2583.field_24360.method_10978(false)));
      } else if (mode != TeamManager.TargetMode.SPECIFIC && mode != TeamManager.TargetMode.NONE) {
         if (mode == TeamManager.TargetMode.SPECIFIC_TEAMS) {
            lore.add(VexText.literal("§8(Team mode active)").method_10862(class_2583.field_24360.method_10978(false)));
         } else {
            lore.add(VexText.literal("§8(All mode active)").method_10862(class_2583.field_24360.method_10978(false)));
         }
      } else {
         lore.add(
            VexText.literal(isTargeted ? "§a✔ Targeted" + (assigned != null ? " §7(" + assigned + ")" : "") : "§8Click to target")
               .method_10862(class_2583.field_24360.method_10978(false))
         );
      }

      head.method_57379(class_9334.field_49632, new class_9290(lore));
      return head;
   }

   private static String countBotsAssignedTo(TeamManager.BotTeam team, String targetPlayer) {
      int n = 0;

      for (Entry<String, String> e : team.getBotTargetAssignments().entrySet()) {
         if (e.getValue() != null && e.getValue().equalsIgnoreCase(targetPlayer)) {
            n++;
         }
      }

      return Integer.toString(n);
   }

   private class_1799 makeTeamTargetHead(String targetTeam, Set<String> targetedTeams) {
      boolean selected = targetedTeams.contains(targetTeam);
      class_1799 head = new class_1799(class_1802.field_8575);
      class_3222 rep = this.findRepresentativeOnlineForTeam(targetTeam);
      if (rep != null) {
         head.method_57379(class_9334.field_49617, class_9296.method_73307(rep.method_7334()));
      }

      head.method_57379(
         class_9334.field_49631,
         VexText.literal(selected ? "§9" + targetTeam + " §9✔" : "§7" + targetTeam).method_10862(class_2583.field_24360.method_10978(false))
      );
      head.method_57379(
         class_9334.field_49632,
         new class_9290(
            List.of(
               VexText.literal(selected ? "§9✔ Team targeted" : "§8Click to target this team").method_10862(class_2583.field_24360.method_10978(false)),
               VexText.literal(rep != null ? "§8Skin: online member" : "§8Skin: no one online").method_10862(class_2583.field_24360.method_10978(false))
            )
         )
      );
      return head;
   }

   private class_3222 findRepresentativeOnlineForTeam(String targetTeamName) {
      TeamManager.BotTeam target = TeamManager.get(targetTeamName);
      if (target == null) {
         return null;
      } else {
         for (class_3222 p : this.server.method_3760().method_14571()) {
            if (!p.method_7325()) {
               TeamManager.BotTeam onTeam = TeamManager.getTeamForMember(p.method_5477().getString());
               if (onTeam != null && onTeam.getName().equals(targetTeamName)) {
                  return p;
               }
            }
         }

         for (String botName : target.getBotNames()) {
            class_3222 b = BotManager.resolveTrackedBotPlayer(this.server, botName);
            if (b != null && b.method_5805() && !b.method_7325()) {
               return b;
            }
         }

         for (String pname : target.getPlayerNames()) {
            class_3222 h = BotManager.resolveNonBotPlayerByName(this.server, pname);
            if (h != null && h.method_5805() && !h.method_7325()) {
               return h;
            }
         }

         return null;
      }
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

   private record TargetCandidate(String name, boolean bot, boolean teammate) {
   }
}
