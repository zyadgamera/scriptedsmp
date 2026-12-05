package vexbot.team;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.bot.BotManager;
import vexbot.bot.loadout.RandomGearConfig;
import vexbot.nick.NickManager;
import vexbot.settings.TechniqueConfig;
import vexbot.stats.Stats;

public final class TeamManager {
   private static final Map<String, TeamManager.BotTeam> TEAMS = new LinkedHashMap<>();
   private static volatile long rosterVersion = 0L;
   private static final Map<String, TeamManager.TeamCacheEntry> teamForBotCache = new HashMap<>();
   private static final Map<String, TeamManager.TeamCacheEntry> teamForMemberCache = new HashMap<>();
   private static final int MEMBER_CACHE_MAX = 512;
   private static final Map<String, TeamManager.TeamCacheEntry> teamForBotExact = new HashMap<>();
   private static final Map<String, TeamManager.TeamCacheEntry> teamForMemberExact = new HashMap<>();
   public static volatile boolean loadingFromDisk = false;
   private static MinecraftServer rebalanceServer;

   private static boolean isAscii(String s) {
      for (int i = 0; i < s.length(); i++) {
         if (s.charAt(i) >= 128) {
            return false;
         }
      }

      return true;
   }

   private static void bumpRosterVersion() {
      rosterVersion++;
      teamForBotCache.clear();
      teamForBotExact.clear();
      teamForMemberExact.clear();
   }

   private TeamManager() {
   }

   private static TeamManager.BotTeam resolve(String name) {
      if (name == null) {
         return null;
      } else {
         TeamManager.BotTeam exact = TEAMS.get(name);
         if (exact != null) {
            return exact;
         } else {
            for (TeamManager.BotTeam t : TEAMS.values()) {
               if (t.name.equalsIgnoreCase(name)) {
                  return t;
               }
            }

            return null;
         }
      }
   }

   public static synchronized String canonicalName(String name) {
      TeamManager.BotTeam t = resolve(name);
      return t == null ? null : t.name;
   }

   public static synchronized TeamManager.BotTeam getOrCreate(String name) {
      TeamManager.BotTeam existing = resolve(name);
      return existing != null ? existing : TEAMS.computeIfAbsent(name, n -> {
         if (!loadingFromDisk) {
            Stats.inc("teams_created");
         }

         TeamManager.BotTeam t = new TeamManager.BotTeam(n);
         t.bridgeMode = vexbot.BotSettings.bridgeMode;
         t.attackRange = vexbot.BotSettings.attackRange;
         t.equipArmor = vexbot.BotSettings.equipArmor;
         t.usePotions = vexbot.BotSettings.usePotions;
         t.retreat = vexbot.BotSettings.retreat;
         t.useCobwebs = vexbot.BotSettings.useCobwebs;
         t.bunnyHopMode = vexbot.BotSettings.bunnyHopMode;
         t.autoTarget = vexbot.BotSettings.autoTarget;
         t.targetPlayers = vexbot.BotSettings.targetPlayers;
         t.targetBots = vexbot.BotSettings.targetBots;
         t.targetMobs = vexbot.BotSettings.targetMobs;
         t.difficulty = vexbot.BotSettings.difficulty;
         t.difficultyParams = vexbot.BotSettings.difficultyParams.copy();
         t.useCarting = vexbot.BotSettings.useCarting;
         t.cartMode = vexbot.BotSettings.cartMode;
         t.techniques = vexbot.BotSettings.techniques.copy();
         t.ignoreCreative = vexbot.BotSettings.ignoreCreative;
         t.useEnderPearl = vexbot.BotSettings.useEnderPearl;
         t.pearlChasing = vexbot.BotSettings.pearlChasing;
         t.botLeaveOnDeath = true;
         t.useScaffolding = vexbot.BotSettings.useScaffolding;
         t.chorusEscape = vexbot.BotSettings.chorusEscape;
         t.fireEscape = vexbot.BotSettings.fireEscape;
         t.shulkerSteal = vexbot.BotSettings.shulkerSteal;
         t.spreadOut = vexbot.BotSettings.spreadOut;
         t.shulkerRegear = vexbot.BotSettings.shulkerRegear;
         t.enderChestRegear = vexbot.BotSettings.enderChestRegear;
         t.webEscape = vexbot.BotSettings.webEscape;
         t.waterBucketClutch = vexbot.BotSettings.waterBucketClutch;
         t.hitWeb = vexbot.BotSettings.hitWeb;
         t.panicWeb = vexbot.BotSettings.panicWeb;
         t.voiceLines = vexbot.BotSettings.voiceLines;
         t.riptideChase = vexbot.BotSettings.riptideChase;
         t.vexNav = vexbot.BotSettings.vexNav;
         t.pickupLoot = vexbot.BotSettings.pickupLoot;
         t.buildUpMinHeight = vexbot.BotSettings.buildUpMinHeight;
         t.botPing = vexbot.BotSettings.botPing;
         t.doBlockExplosion = vexbot.BotSettings.doBlockExplosion;
         t.speedNoJump = vexbot.BotSettings.speedNoJump;
         t.maceTotem = vexbot.BotSettings.maceTotem;
         t.chaseSpread = vexbot.BotSettings.chaseSpread;
         t.placeBlocksMoving = vexbot.BotSettings.placeBlocksMoving;
         t.lootPackRadius = vexbot.BotSettings.lootPackRadius;
         t.healingMode = vexbot.BotSettings.healingMode;
         t.offhandPreference = vexbot.BotSettings.offhandPreference;
         t.offhandTotemHearts = vexbot.BotSettings.offhandTotemHearts;
         t.strafeInCombo = vexbot.BotSettings.strafeInCombo;
         t.cartDoctrine = vexbot.BotSettings.cartDoctrine;
         t.useBows = vexbot.BotSettings.useBows;
         t.useOrbitalStrike = vexbot.BotSettings.useOrbitalStrike;
         t.retreatHealthHearts = vexbot.BotSettings.retreatHealthHearts;
         t.wanderWhenIdle = vexbot.BotSettings.wanderWhenIdle;
         t.riptideAnywhere = vexbot.BotSettings.riptideAnywhere;
         t.useElytraMace = vexbot.BotSettings.useElytraMace;
         t.useElytraSpear = vexbot.BotSettings.useElytraSpear;
         t.useSpearDash = vexbot.BotSettings.useSpearDash;
         t.useStunSlam = vexbot.BotSettings.useStunSlam;
         t.useWebDrain = vexbot.BotSettings.useWebDrain;
         t.webDrainChance = vexbot.BotSettings.webDrainChance;
         t.jumpResetChance = vexbot.BotSettings.jumpResetChance;
         t.counterStunChance = vexbot.BotSettings.counterStunChance;
         t.randomGearConfig = new RandomGearConfig();
         t.shieldOnMaceDive = vexbot.BotSettings.shieldOnMaceDive;
         t.fastShieldCooldown = vexbot.BotSettings.fastShieldCooldown;
         t.shieldCooldown = vexbot.BotSettings.shieldCooldown;
         t.usePearlCatch = vexbot.BotSettings.usePearlCatch;
         t.elytraGlide = vexbot.BotSettings.elytraGlide;
         t.revengeMode = vexbot.BotSettings.revengeMode;
         return t;
      });
   }

   public static synchronized TeamManager.BotTeam get(String name) {
      return resolve(name);
   }

   public static synchronized boolean exists(String name) {
      return resolve(name) != null;
   }

   public static synchronized void delete(String name) {
      TeamManager.BotTeam gone = resolve(name);
      if (gone != null) {
         TEAMS.remove(gone.name);
         bumpRosterVersion();

         for (TeamManager.BotTeam t : TEAMS.values()) {
            t.allies.removeIf(s -> s.equalsIgnoreCase(gone.name));
            t.targetTeamNames.removeIf(s -> s.equalsIgnoreCase(gone.name));
            if (t.mode == TeamManager.TargetMode.SPECIFIC_TEAMS && t.targetTeamNames.isEmpty()) {
               t.mode = TeamManager.TargetMode.NONE;
            }
         }
      }
   }

   public static synchronized List<TeamManager.BotTeam> allTeams() {
      return new ArrayList<>(TEAMS.values());
   }

   public static synchronized Set<String> teamNames() {
      return new LinkedHashSet<>(TEAMS.keySet());
   }

   private static boolean containsIgnoreCase(Collection<String> set, String query) {
      if (query == null) {
         return false;
      } else {
         for (String s : set) {
            if (s != null && s.equalsIgnoreCase(query)) {
               return true;
            }
         }

         return false;
      }
   }

   private static void removeIgnoreCase(Set<String> set, String value) {
      if (value != null) {
         set.removeIf(s -> s != null && s.equalsIgnoreCase(value));
      }
   }

   public static synchronized boolean isMemberOfTeam(String teamName, String memberName) {
      TeamManager.BotTeam t = resolve(teamName);
      return t != null && memberName != null ? containsIgnoreCase(t.botNames, memberName) || containsIgnoreCase(t.playerNames, memberName) : false;
   }

   public static synchronized void setTeamBots(String teamName, Collection<String> bots) {
      TeamManager.BotTeam team = getOrCreate(teamName);
      LinkedHashSet<String> clean = new LinkedHashSet<>();

      for (String b : bots) {
         if (b != null && !b.isBlank() && !BotManager.isPracticeBot(b) && !containsIgnoreCase(clean, b)) {
            clean.add(b.strip());
         }
      }

      for (TeamManager.BotTeam t : TEAMS.values()) {
         if (t != team) {
            for (String bot : clean) {
               removeIgnoreCase(t.botNames, bot);
            }
         }
      }

      team.botNames.clear();
      team.botNames.addAll(clean);
      bumpRosterVersion();
      if (rebalanceServer != null) {
         TeamTargetBalancer.rebalance(rebalanceServer, team.name);
      }
   }

   public static synchronized int addBotsToTeam(String teamName, Collection<String> bots) {
      TeamManager.BotTeam team = getOrCreate(teamName);
      LinkedHashSet<String> merged = new LinkedHashSet<>(team.botNames);
      int before = merged.size();

      for (String b : bots) {
         if (!BotManager.isPracticeBot(b) && !containsIgnoreCase(merged, b)) {
            merged.add(b);
         }
      }

      setTeamBots(teamName, merged);
      return merged.size() - before;
   }

   public static synchronized int removeBotsFromTeam(String teamName, Collection<String> bots) {
      TeamManager.BotTeam t = resolve(teamName);
      if (t == null) {
         return 0;
      } else {
         int before = t.botNames.size();

         for (String b : bots) {
            removeIgnoreCase(t.botNames, b);
         }

         bumpRosterVersion();
         if (rebalanceServer != null) {
            TeamTargetBalancer.rebalance(rebalanceServer, t.name);
         }

         return before - t.botNames.size();
      }
   }

   public static synchronized void setRebalanceServer(MinecraftServer server) {
      rebalanceServer = server;
   }

   public static synchronized boolean removeBotFromAllTeams(String botName) {
      if (botName != null && !botName.isBlank()) {
         TeamManager.BotTeam affected = getTeamForBot(botName);
         boolean changed = false;

         for (TeamManager.BotTeam t : TEAMS.values()) {
            int before = t.botNames.size();
            removeIgnoreCase(t.botNames, botName);
            if (t.botNames.size() != before) {
               changed = true;
            }

            if (t.botTargetAssignments.keySet().removeIf(k -> k != null && k.equalsIgnoreCase(botName))) {
               t.assignmentIndex = null;
            }
         }

         if (changed) {
            bumpRosterVersion();
         }

         if (changed
            && affected != null
            && rebalanceServer != null
            && affected.getMode() == TeamManager.TargetMode.SPECIFIC
            && affected.getTargetNames().size() >= 2) {
            TeamTargetBalancer.rebalance(rebalanceServer, affected.getName());
         }

         return changed;
      } else {
         return false;
      }
   }

   public static synchronized String getAssignedTarget(String botName) {
      TeamManager.BotTeam team = getTeamForBot(botName);
      return team != null && (team.getMode() == TeamManager.TargetMode.SPECIFIC || team.getMode() == TeamManager.TargetMode.SPECIFIC_TEAMS)
         ? team.assignedTarget(botName)
         : null;
   }

   public static synchronized void addPlayerToTeam(String teamName, String playerName) {
      for (TeamManager.BotTeam t : TEAMS.values()) {
         removeIgnoreCase(t.playerNames, playerName);
      }

      TeamManager.BotTeam team = getOrCreate(teamName);
      team.playerNames.add(playerName);
      bumpRosterVersion();
   }

   public static synchronized void removePlayerFromTeam(String teamName, String playerName) {
      TeamManager.BotTeam team = resolve(teamName);
      if (team != null && playerName != null) {
         removeIgnoreCase(team.playerNames, playerName);
         bumpRosterVersion();
      }
   }

   public static synchronized void setTeamPlayers(String teamName, Collection<String> players) {
      TeamManager.BotTeam team = getOrCreate(teamName);
      Set<String> previous = new LinkedHashSet<>(team.playerNames);
      LinkedHashSet<String> normalized = new LinkedHashSet<>();
      if (players != null) {
         for (String p : players) {
            if (p != null && !p.isBlank()) {
               String trimmed = p.strip();
               if (!containsIgnoreCase(normalized, trimmed)) {
                  normalized.add(trimmed);
               }
            }
         }
      }

      for (TeamManager.BotTeam t : TEAMS.values()) {
         if (t != team) {
            for (String px : normalized) {
               removeIgnoreCase(t.playerNames, px);
            }
         }
      }

      for (String old : previous) {
         if (!containsIgnoreCase(normalized, old)) {
            removeIgnoreCase(team.playerNames, old);
         }
      }

      team.playerNames.clear();
      team.playerNames.addAll(normalized);
      bumpRosterVersion();
   }

   public static synchronized TeamManager.BotTeam getTeamForBot(String botName) {
      if (botName == null) {
         return null;
      } else {
         botName = NickManager.realNameOf(botName);
         TeamManager.TeamCacheEntry exact = teamForBotExact.get(botName);
         if (exact != null && exact.version == rosterVersion) {
            return exact.team;
         } else {
            String key = botName.toLowerCase(Locale.ROOT);
            TeamManager.TeamCacheEntry cached = teamForBotCache.get(key);
            if (cached == null || cached.version != rosterVersion) {
               TeamManager.BotTeam found = null;

               for (TeamManager.BotTeam t : TEAMS.values()) {
                  if (containsIgnoreCase(t.botNames, botName)) {
                     found = t;
                     break;
                  }
               }

               if (teamForBotCache.size() > 512) {
                  teamForBotCache.clear();
                  teamForBotExact.clear();
               }

               cached = new TeamManager.TeamCacheEntry(rosterVersion, found);
               teamForBotCache.put(key, cached);
            }

            if (teamForBotExact.size() > 512) {
               teamForBotExact.clear();
            }

            teamForBotExact.put(botName, cached);
            return cached.team;
         }
      }
   }

   public static synchronized TeamManager.BotTeam getTeamForMember(String memberName) {
      if (memberName == null) {
         return null;
      } else {
         memberName = NickManager.realNameOf(memberName);
         TeamManager.TeamCacheEntry exact = teamForMemberExact.get(memberName);
         if (exact != null && exact.version == rosterVersion) {
            return exact.team;
         } else {
            String key = memberName.toLowerCase(Locale.ROOT);
            TeamManager.TeamCacheEntry cached = teamForMemberCache.get(key);
            if (cached == null || cached.version != rosterVersion) {
               TeamManager.BotTeam found = null;

               for (TeamManager.BotTeam t : TEAMS.values()) {
                  if (containsIgnoreCase(t.botNames, memberName) || containsIgnoreCase(t.playerNames, memberName)) {
                     found = t;
                     break;
                  }
               }

               if (teamForMemberCache.size() > 512) {
                  teamForMemberCache.clear();
                  teamForMemberExact.clear();
               }

               cached = new TeamManager.TeamCacheEntry(rosterVersion, found);
               teamForMemberCache.put(key, cached);
            }

            if (teamForMemberExact.size() > 512) {
               teamForMemberExact.clear();
            }

            teamForMemberExact.put(memberName, cached);
            return cached.team;
         }
      }
   }

   public static synchronized boolean isAlliedWithBot(String botName, String otherName) {
      TeamManager.BotTeam mine = getTeamForBot(botName);
      if (mine == null) {
         return false;
      } else {
         TeamManager.BotTeam theirs = getTeamForMember(otherName);
         if (theirs == null) {
            return false;
         } else {
            return theirs.getName().equals(mine.getName()) ? true : containsIgnoreCase(mine.allies, theirs.getName());
         }
      }
   }

   public static synchronized boolean addAlliance(String teamA, String teamB) {
      TeamManager.BotTeam a = resolve(teamA);
      TeamManager.BotTeam b = resolve(teamB);
      if (a != null && b != null && a != b) {
         boolean changed = false;
         if (!containsIgnoreCase(a.allies, b.getName())) {
            a.allies.add(b.getName());
            changed = true;
         }

         if (!containsIgnoreCase(b.allies, a.getName())) {
            b.allies.add(a.getName());
            changed = true;
         }

         return changed;
      } else {
         return false;
      }
   }

   public static synchronized boolean removeAlliance(String teamA, String teamB) {
      TeamManager.BotTeam a = resolve(teamA);
      TeamManager.BotTeam b = resolve(teamB);
      boolean changed = false;
      String nameA = a != null ? a.name : teamA;
      String nameB = b != null ? b.name : teamB;
      if (a != null) {
         changed |= a.allies.removeIf(s -> s.equalsIgnoreCase(nameB));
      }

      if (b != null) {
         changed |= b.allies.removeIf(s -> s.equalsIgnoreCase(nameA));
      }

      return changed;
   }

   public static synchronized int clearAlliances(String teamName) {
      TeamManager.BotTeam t = resolve(teamName);
      if (t == null) {
         return 0;
      } else {
         int n = t.allies.size();

         for (String allyName : new ArrayList<>(t.allies)) {
            TeamManager.BotTeam other = resolve(allyName);
            if (other != null) {
               other.allies.removeIf(s -> s.equalsIgnoreCase(t.name));
            }
         }

         t.allies.clear();
         return n;
      }
   }

   public static synchronized void loadAllies(String teamName, Collection<String> allyNames) {
      TeamManager.BotTeam t = resolve(teamName);
      if (t != null) {
         t.allies.clear();

         for (String a : allyNames) {
            if (a != null && !a.isBlank()) {
               t.allies.add(a.strip());
            }
         }
      }
   }

   public static synchronized void setMode(String teamName, TeamManager.TargetMode mode) {
      TeamManager.BotTeam t = resolve(teamName);
      if (t != null) {
         t.mode = mode;
      }
   }

   public static synchronized void setTeamRevengeMode(String teamName, boolean value) {
      TeamManager.BotTeam t = resolve(teamName);
      if (t != null) {
         t.revengeMode = value;
      }
   }

   public static synchronized void setTargets(String teamName, Collection<String> players) {
      TeamManager.BotTeam t = resolve(teamName);
      if (t != null) {
         t.targetNames.clear();

         for (String p : players) {
            if (p != null && !p.isBlank()) {
               t.targetNames.add(p.strip());
            }
         }

         t.mode = t.targetNames.isEmpty() ? TeamManager.TargetMode.NONE : TeamManager.TargetMode.SPECIFIC;
         if (rebalanceServer != null) {
            TeamTargetBalancer.rebalance(rebalanceServer, t.name);
         }
      }
   }

   public static boolean targetNamesContains(Collection<String> names, String query) {
      if (query != null && names != null) {
         String want = query.strip();

         for (String n : names) {
            if (n != null && n.equalsIgnoreCase(want)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static boolean toggleTargetName(Set<String> targets, String name) {
      String existing = findTargetNameIgnoreCase(targets, name);
      if (existing != null) {
         targets.remove(existing);
         return false;
      } else {
         targets.add(name.strip());
         return true;
      }
   }

   private static String findTargetNameIgnoreCase(Set<String> names, String query) {
      if (query != null && names != null) {
         String want = query.strip();

         for (String n : names) {
            if (n != null && n.equalsIgnoreCase(want)) {
               return n;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public static synchronized void setTargetTeams(String teamName, Collection<String> teamNames) {
      TeamManager.BotTeam t = resolve(teamName);
      if (t != null) {
         t.targetTeamNames.clear();

         for (String otherTeam : teamNames) {
            if (otherTeam != null && !otherTeam.equalsIgnoreCase(t.name)) {
               TeamManager.BotTeam other = resolve(otherTeam);
               String stored = other != null ? other.name : otherTeam;
               if (!containsIgnoreCase(t.targetTeamNames, stored)) {
                  t.targetTeamNames.add(stored);
               }
            }
         }

         t.mode = t.targetTeamNames.isEmpty() ? TeamManager.TargetMode.NONE : TeamManager.TargetMode.SPECIFIC_TEAMS;
      }
   }

   public static synchronized boolean pruneStaleSpecificPlayerTargets(MinecraftServer server) {
      boolean changed = false;

      for (TeamManager.BotTeam t : TEAMS.values()) {
         if (!t.targetNames.isEmpty()) {
            Iterator<String> it = t.targetNames.iterator();

            while (it.hasNext()) {
               if (shouldRemoveSpecificPlayerTarget(server, t, it.next())) {
                  it.remove();
                  changed = true;
               }
            }

            if (t.mode == TeamManager.TargetMode.SPECIFIC && t.targetNames.isEmpty()) {
               t.mode = TeamManager.TargetMode.NONE;
               changed = true;
            }
         }
      }

      return changed;
   }

   private static boolean shouldRemoveSpecificPlayerTarget(MinecraftServer server, TeamManager.BotTeam attackerTeam, String targetName) {
      class_3222 p = BotManager.resolveTrackedBotPlayer(server, targetName);
      if (p == null) {
         p = BotManager.resolveNonBotPlayerByName(server, targetName);
      }

      if (p == null) {
         return BotManager.isTrackedBotName(targetName) ? false : false;
      } else {
         String resolved = p.method_5477().getString();
         TeamManager.BotTeam targetMemberTeam = getTeamForMember(resolved);
         return targetMemberTeam != null && targetMemberTeam.getName().equals(attackerTeam.getName());
      }
   }

   public static synchronized boolean pruneInvalidTargetTeamEntries() {
      boolean changed = false;

      for (TeamManager.BotTeam t : TEAMS.values()) {
         if (!t.targetTeamNames.isEmpty()) {
            int before = t.targetTeamNames.size();
            t.targetTeamNames.removeIf(ot -> resolve(ot) == null || ot.equalsIgnoreCase(t.getName()));
            if (t.targetTeamNames.size() != before) {
               changed = true;
            }

            if (t.mode == TeamManager.TargetMode.SPECIFIC_TEAMS && t.targetTeamNames.isEmpty()) {
               t.mode = TeamManager.TargetMode.NONE;
               changed = true;
            }
         }
      }

      return changed;
   }

   public static final class BotTeam {
      private final String name;
      private final Set<String> botNames = new LinkedHashSet<>();
      private final Set<String> playerNames = new LinkedHashSet<>();
      private TeamManager.TargetMode mode = TeamManager.TargetMode.NONE;
      private final Set<String> targetNames = new LinkedHashSet<>();
      private final Set<String> targetTeamNames = new LinkedHashSet<>();
      private final Set<String> allies = new LinkedHashSet<>();
      private final Map<String, String> botTargetAssignments = new HashMap<>();
      public volatile boolean revengeMode = true;
      public final TeamTactics tactics = new TeamTactics();
      public volatile String nameTagColour = "none";
      public volatile String teamSkin = "";
      public volatile String namePool = "";
      public volatile vexbot.BotSettings.BridgeMode bridgeMode = vexbot.BotSettings.BridgeMode.NINJA;
      public volatile double attackRange = 3.0;
      public volatile boolean equipArmor = true;
      public volatile boolean usePotions = true;
      public volatile boolean retreat = false;
      public volatile boolean useCobwebs = true;
      public volatile vexbot.BotSettings.BunnyHopMode bunnyHopMode = vexbot.BotSettings.BunnyHopMode.ON;
      public volatile boolean autoTarget = false;
      public final Set<String> overriddenSettings = ConcurrentHashMap.newKeySet();
      public volatile boolean targetPlayers = true;
      public volatile boolean targetBots = false;
      public volatile boolean targetMobs = false;
      public volatile vexbot.BotSettings.Difficulty difficulty = vexbot.BotSettings.Difficulty.PERFECT;
      public volatile vexbot.DifficultyParams difficultyParams = vexbot.DifficultyParams.forPreset(vexbot.BotSettings.Difficulty.PERFECT);
      public volatile boolean useCarting = true;
      public volatile vexbot.BotSettings.CartMode cartMode = vexbot.BotSettings.CartMode.SMART;
      public volatile boolean ignoreCreative = true;
      public volatile boolean useEnderPearl = false;
      public volatile boolean pearlChasing = true;
      public volatile boolean botLeaveOnDeath = true;
      public volatile boolean useScaffolding = false;
      public volatile boolean chorusEscape = true;
      public volatile boolean fireEscape = false;
      public volatile boolean shulkerSteal = true;
      public volatile boolean spreadOut;
      public volatile boolean shulkerRegear;
      public volatile boolean enderChestRegear;
      public volatile boolean webEscape;
      public volatile boolean waterBucketClutch;
      public volatile boolean hitWeb;
      public volatile boolean panicWeb;
      public volatile boolean voiceLines;
      public volatile boolean riptideChase;
      public volatile boolean vexNav;
      public volatile boolean pickupLoot;
      public volatile double buildUpMinHeight;
      public volatile int botPing;
      public volatile boolean doBlockExplosion;
      public volatile boolean speedNoJump;
      public volatile boolean maceTotem;
      public volatile boolean chaseSpread;
      public volatile boolean placeBlocksMoving;
      public volatile double lootPackRadius;
      public volatile vexbot.BotSettings.HealingMode healingMode;
      public volatile vexbot.BotSettings.OffhandPreference offhandPreference;
      public volatile double offhandTotemHearts;
      public volatile boolean strafeInCombo;
      public volatile vexbot.BotSettings.CartDoctrine cartDoctrine;
      public volatile boolean useBows;
      public volatile boolean useOrbitalStrike;
      public volatile double retreatHealthHearts;
      public volatile boolean wanderWhenIdle;
      public volatile boolean riptideAnywhere;
      public volatile boolean useElytraMace;
      public volatile boolean useElytraSpear;
      public volatile boolean useSpearDash;
      public volatile boolean useStunSlam;
      public volatile boolean useWebDrain;
      public volatile int webDrainChance;
      public volatile int jumpResetChance;
      public volatile int counterStunChance;
      public RandomGearConfig randomGearConfig;
      public volatile boolean shieldOnMaceDive;
      public volatile boolean fastShieldCooldown;
      public volatile double shieldCooldown;
      public volatile boolean usePearlCatch;
      public volatile boolean elytraGlide;
      public volatile TechniqueConfig techniques;
      private Map<String, String> assignmentIndex;
      private boolean assignmentIndexAscii;

      BotTeam(String name) {
         this.spreadOut = vexbot.BotSettings.spreadOut;
         this.shulkerRegear = vexbot.BotSettings.shulkerRegear;
         this.enderChestRegear = vexbot.BotSettings.enderChestRegear;
         this.webEscape = true;
         this.waterBucketClutch = true;
         this.hitWeb = false;
         this.panicWeb = false;
         this.voiceLines = false;
         this.riptideChase = true;
         this.vexNav = true;
         this.pickupLoot = true;
         this.buildUpMinHeight = 4.0;
         this.botPing = 0;
         this.doBlockExplosion = true;
         this.speedNoJump = true;
         this.maceTotem = true;
         this.chaseSpread = true;
         this.placeBlocksMoving = false;
         this.lootPackRadius = 100.0;
         this.healingMode = vexbot.BotSettings.HealingMode.ADVANCED;
         this.offhandPreference = vexbot.BotSettings.OffhandPreference.AUTO;
         this.offhandTotemHearts = 4.0;
         this.strafeInCombo = true;
         this.cartDoctrine = vexbot.BotSettings.CartDoctrine.RELENTLESS;
         this.useBows = true;
         this.useOrbitalStrike = false;
         this.retreatHealthHearts = 4.0;
         this.wanderWhenIdle = false;
         this.riptideAnywhere = false;
         this.useElytraMace = true;
         this.useElytraSpear = true;
         this.useSpearDash = true;
         this.useStunSlam = true;
         this.useWebDrain = true;
         this.webDrainChance = 100;
         this.jumpResetChance = 50;
         this.counterStunChance = 30;
         this.randomGearConfig = new RandomGearConfig();
         this.shieldOnMaceDive = true;
         this.fastShieldCooldown = false;
         this.shieldCooldown = -1.0;
         this.usePearlCatch = true;
         this.elytraGlide = true;
         this.techniques = new TechniqueConfig();
         this.name = name;
      }

      public String getName() {
         return this.name;
      }

      public Set<String> getBotNames() {
         return Collections.unmodifiableSet(this.botNames);
      }

      public Set<String> getPlayerNames() {
         return Collections.unmodifiableSet(this.playerNames);
      }

      public TeamManager.TargetMode getMode() {
         return this.mode;
      }

      public Set<String> getTargetNames() {
         return Collections.unmodifiableSet(this.targetNames);
      }

      public Set<String> getTargetTeamNames() {
         return Collections.unmodifiableSet(this.targetTeamNames);
      }

      public Set<String> getAllies() {
         return Collections.unmodifiableSet(this.allies);
      }

      public Map<String, String> getBotTargetAssignments() {
         return Collections.unmodifiableMap(this.botTargetAssignments);
      }

      public boolean isRevengeMode() {
         return this.revengeMode;
      }

      void clearTargetAssignments() {
         this.botTargetAssignments.clear();
         this.assignmentIndex = null;
      }

      void setTargetAssignment(String botName, String targetPlayer) {
         if (botName != null && targetPlayer != null) {
            this.botTargetAssignments.put(botName, targetPlayer);
            this.assignmentIndex = null;
         }
      }

      String assignedTarget(String botName) {
         if (this.botTargetAssignments.isEmpty()) {
            return null;
         } else {
            if (this.assignmentIndex == null) {
               Map<String, String> idx = new HashMap<>();
               boolean ascii = true;

               for (Entry<String, String> e : this.botTargetAssignments.entrySet()) {
                  String k = e.getKey();
                  if (k != null) {
                     if (!TeamManager.isAscii(k)) {
                        ascii = false;
                        break;
                     }

                     idx.putIfAbsent(k.toLowerCase(Locale.ROOT), e.getValue());
                  }
               }

               this.assignmentIndex = idx;
               this.assignmentIndexAscii = ascii;
            }

            if (this.assignmentIndexAscii && TeamManager.isAscii(botName)) {
               return this.assignmentIndex.get(botName.toLowerCase(Locale.ROOT));
            } else {
               for (Entry<String, String> ex : this.botTargetAssignments.entrySet()) {
                  if (ex.getKey() != null && ex.getKey().equalsIgnoreCase(botName)) {
                     return ex.getValue();
                  }
               }

               return null;
            }
         }
      }
   }

   public static enum TargetMode {
      NONE,
      ALL_PLAYERS,
      SPECIFIC,
      SPECIFIC_TEAMS;
   }

   private record TeamCacheEntry(long version, TeamManager.BotTeam team) {
   }
}
