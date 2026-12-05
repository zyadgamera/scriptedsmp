package vexbot.bot;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;
import net.minecraft.class_11560;
import net.minecraft.class_1309;
import net.minecraft.class_1324;
import net.minecraft.class_1799;
import net.minecraft.class_1934;
import net.minecraft.class_1937;
import net.minecraft.class_243;
import net.minecraft.class_2703;
import net.minecraft.class_2960;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3336;
import net.minecraft.class_3532;
import net.minecraft.class_5134;
import net.minecraft.class_5321;
import net.minecraft.class_7924;
import net.minecraft.class_2703.class_5893;
import net.minecraft.server.MinecraftServer;
import vexbot.bot.ai.CpvpPracticeDummy;
import vexbot.bot.ai.FollowFormation;
import vexbot.bot.ai.MaceDiveForecast;
import vexbot.bot.ai.StunSlamDummy;
import vexbot.bot.ai.SwordPvpController;
import vexbot.bot.loadout.RandomGearGenerator;
import vexbot.command.ControlCli;
import vexbot.compat.McCompat;
import vexbot.fakeplayer.bot.BotPlayer;
import vexbot.kit.KitManager;
import vexbot.nick.NickManager;
import vexbot.perf.LagMinimizer;
import vexbot.platform.Internals;
import vexbot.stats.Stats;
import vexbot.team.TeamFormationOrders;
import vexbot.team.TeamManager;
import vexbot.team.TeamTargetBalancer;
import vexbot.util.BotCommands;
import vexbot.util.BotMath;
import vexbot.util.HeadMotion;
import vexbot.util.VexLog;
import vexbot.voice.VoiceLines;
import vexbot.when.WhenTriggers;

public final class BotManager {
   private static final Set<String> trackedBots = ConcurrentHashMap.newKeySet();
   private static final Map<String, SwordPvpController> activeBots = new ConcurrentHashMap<>();
   private static final Map<String, Integer> missingTicks = new ConcurrentHashMap<>();
   private static final Map<String, String> followTargets = new ConcurrentHashMap<>();
   private static final Map<String, FollowFormation.Type> followFormations = new ConcurrentHashMap<>();
   private static final Map<String, Integer> followRowWidth = new ConcurrentHashMap<>();
   private static final Set<String> followElytra = ConcurrentHashMap.newKeySet();
   private static final Map<String, String> attackTargets = new ConcurrentHashMap<>();
   private static final Map<String, BotManager.LookOrder> lookOrders = new ConcurrentHashMap<>();
   private static final Set<String> ffaLootBots = ConcurrentHashMap.newKeySet();
   private static final float LOOK_AT_MAX_ROT_PER_TICK = 14.0F;
   private static final Map<String, Integer> spawnWaitTicks = new ConcurrentHashMap<>();
   private static final int SPAWN_TIMEOUT_TICKS = 600;
   private static int tickCounter = 0;
   private static final Queue<Runnable> spawnQueue = new ConcurrentLinkedQueue<>();
   private static final Queue<BotManager.Placement> placeQueue = new ConcurrentLinkedQueue<>();
   private static final double PLACE_RATE_START = 3.0;
   private static final double PLACE_RATE_MIN = 1.0;
   private static double placeBudget = 3.0;
   private static double placeCredit;
   private static final double TICK_MS_TROUBLE = 150.0;
   private static final double TICK_MS_RECOVERED = 90.0;
   private static final int SPAWN_LOOKAHEAD = 60;
   private static final boolean SPAWN_PROF = Boolean.getBoolean("vexbot.spawnprof");
   private static final Map<String, Object> queuedSpawns = new ConcurrentHashMap<>();
   private static final Map<String, Integer> cancelledSpawns = new ConcurrentHashMap<>();
   private static final int SPAWNS_PER_TICK = 20;
   private static final int MISSING_GRACE_TICKS = 100;
   private static final int AI_ATTACH_DELAY = 10;
   private static final Map<String, Integer> pendingAttach = new ConcurrentHashMap<>();
   private static final Map<String, String> pendingRevenge = new ConcurrentHashMap<>();
   private static final Map<String, class_1799[]> pendingKit = new ConcurrentHashMap<>();
   private static final Map<String, class_1799[]> pendingEnder = new ConcurrentHashMap<>();
   private static final Set<String> pendingRandomGear = ConcurrentHashMap.newKeySet();
   private static final Set<String> practiceBots = ConcurrentHashMap.newKeySet();
   private static final Set<String> cpvpPracticeBots = ConcurrentHashMap.newKeySet();
   public static final int MAX_BOT_NAME_LENGTH = 16;
   private static final Pattern VALID_BOT_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
   private static final ThreadLocal<String> LAST_SPAWN_FAILURE = new ThreadLocal<>();
   private static final AtomicInteger trackedVersion = new AtomicInteger();
   private static volatile BotManager.TrackedIndex trackedIndex = new BotManager.TrackedIndex(-1, Map.of(), false);
   private static final Map<String, class_3222> RESOLVE_TAGGED = new HashMap<>();
   private static final Map<String, class_3222> RESOLVE_UNTAGGED = new HashMap<>();
   private static int resolveIndexTick = -1;
   private static int resolveIndexPlayers = -1;
   private static int resolveIndexBuild = 0;
   private static String resolveKeyFor;
   private static String resolveKey;
   private static boolean botAdvancementsApplied = true;
   private static int botSimulationApplied = -1;
   private static int followVersion = 0;
   private static int followMemoVersion = -1;
   private static final int FOLLOW_MEMO_MAX = 4096;
   private static final Object NO_FOLLOW = new Object();
   private static final Map<String, Object> followTargetMemo = new HashMap<>();
   private static final Map<String, FollowFormation.Type> followFormationMemo = new HashMap<>();
   private static final Map<String, Integer> followRowWidthMemo = new HashMap<>();
   private static final Map<String, Boolean> followElytraMemo = new HashMap<>();
   private static final Map<String, BotManager.FollowGroup> followGroupMemo = new HashMap<>();
   private static final Map<String, BotManager.FollowGroup> followGroupFlyMemo = new HashMap<>();
   private static final Map<String, class_3222> BY_NAME = new HashMap<>();
   private static int byNameTick = -1;
   private static int byNameSize = -1;
   private static int byNameNicks = -1;
   private static class_3222 byNameLast;
   private static boolean byNameBuilt;
   private static boolean byNameUsable;
   private static boolean inServerTick;
   private static final List<class_3222> realPlayers = new ArrayList<>();
   private static long realPlayersTick = Long.MIN_VALUE;

   public static void enqueuePlacement(String name, Runnable place) {
      placeQueue.add(new BotManager.Placement(name, queuedSpawns.get(name), place));
   }

   public static int pendingPlacements() {
      return placeQueue.size();
   }

   public static void setPendingRandomGear(String name) {
      if (name != null) {
         pendingRandomGear.add(name);
      }
   }

   public static void setPendingKit(String name, class_1799[] stacks) {
      setPendingKit(name, stacks, null);
   }

   public static void setPendingKit(String name, class_1799[] stacks, class_1799[] ender) {
      if (name != null && stacks != null) {
         pendingKit.put(name, stacks);
         if (ender != null) {
            pendingEnder.put(name, ender);
         }
      }
   }

   private BotManager() {
   }

   public static void markPracticeBot(String name) {
      practiceBots.add(name.toLowerCase(Locale.ROOT));
   }

   public static void unmarkPracticeBot(String name) {
      if (name != null) {
         practiceBots.remove(name.toLowerCase(Locale.ROOT));
         cpvpPracticeBots.remove(name.toLowerCase(Locale.ROOT));
      }
   }

   public static boolean forceTarget(String botName, String targetName) {
      for (Entry<String, SwordPvpController> e : activeBots.entrySet()) {
         if (e.getKey().equalsIgnoreCase(botName)) {
            e.getValue().notifyHurtBy(targetName);
            return true;
         }
      }

      return false;
   }

   public static void markCpvpPracticeBot(String name) {
      markPracticeBot(name);
      cpvpPracticeBots.add(name.toLowerCase(Locale.ROOT));
   }

   public static boolean isPracticeBot(String name) {
      return name != null && !practiceBots.isEmpty() && practiceBots.contains(name.toLowerCase(Locale.ROOT));
   }

   public static boolean spawn(MinecraftServer server, String name, double x, double y, double z, float yaw, float pitch, String dimensionId) {
      LAST_SPAWN_FAILURE.remove();
      String bad = rejectBadName(name);
      if (bad != null) {
         return spawnFailed(bad);
      } else if (isBanned(server, name)) {
         vexbot.VexBot.LOGGER.info("[VexBot] Not spawning '{}': that name is banned on this server.", name);
         return spawnFailed("'" + name + "' is banned on this server. /pardon " + name + " to spawn it again.");
      } else {
         return !tryReserveTrackedName(name)
            ? spawnFailed("A bot named '" + name + "' already exists.")
            : spawnInternal(server, name, x, y, z, yaw, pitch, dimensionId);
      }
   }

   public static boolean queueSpawn(MinecraftServer server, String name, double x, double y, double z, float yaw, float pitch, String dimensionId) {
      LAST_SPAWN_FAILURE.remove();
      String badQueued = rejectBadName(name);
      if (badQueued != null) {
         return spawnFailed(badQueued);
      } else {
         String blocked = peekSpawnStaticBlockReason(server, name);
         if (blocked != null) {
            return spawnFailed(blocked);
         } else if (!tryReserveTrackedName(name)) {
            return spawnFailed("A bot named '" + name + "' already exists.");
         } else {
            Object token = new Object();
            queuedSpawns.put(name, token);
            spawnQueue.add(() -> {
               if (queuedSpawns.get(name) == token) {
                  spawnInternal(server, name, x, y, z, yaw, pitch, dimensionId);
               }
            });
            return true;
         }
      }
   }

   private static String rejectBadName(String name) {
      String reason = invalidBotNameReason(name);
      if (reason == null && name != null && !name.equals(name.strip())) {
         reason = "'" + name + "' has leading or trailing whitespace.";
      }

      if (reason == null) {
         return null;
      } else {
         vexbot.VexBot.LOGGER.warn("[VexBot] Refusing to spawn a bot: {}", reason);
         return reason;
      }
   }

   public static String lastSpawnFailure() {
      return LAST_SPAWN_FAILURE.get();
   }

   private static boolean spawnFailed(String reason) {
      LAST_SPAWN_FAILURE.set(reason);
      return false;
   }

   public static String invalidBotNameReason(String name) {
      if (name != null && !name.isBlank()) {
         String n = name.strip();
         if (n.length() > 16) {
            return "'" + n + "' is " + n.length() + " characters — Minecraft names cap at 16.";
         } else {
            return !VALID_BOT_NAME.matcher(n).matches()
               ? "'" + n + "' contains characters Minecraft names cannot use — letters, numbers and underscores only."
               : null;
         }
      } else {
         return "Bot name cannot be empty.";
      }
   }

   private static boolean tryReserveTrackedName(String name) {
      if (name != null && trackedBots.contains(name)) {
         return false;
      } else {
         for (String existing : trackedBots) {
            if (existing.equalsIgnoreCase(name)) {
               return false;
            }
         }

         boolean added = trackedBots.add(name);
         trackedChanged();
         return added;
      }
   }

   private static void trackedChanged() {
      trackedVersion.incrementAndGet();
   }

   private static BotManager.TrackedIndex trackedIndex() {
      int version = trackedVersion.get();
      BotManager.TrackedIndex idx = trackedIndex;
      if (idx.version() == version) {
         return idx;
      } else {
         Map<String, String> byKey = new HashMap<>();
         boolean usable = true;

         for (String n : trackedBots) {
            String key = asciiLower(n);
            if (key == null || byKey.putIfAbsent(key, n) != null) {
               usable = false;
               break;
            }
         }

         idx = new BotManager.TrackedIndex(version, byKey, usable);
         trackedIndex = idx;
         return idx;
      }
   }

   private static String asciiLower(String s) {
      int i = 0;

      for (int n = s.length(); i < n; i++) {
         if (s.charAt(i) >= 128) {
            return null;
         }
      }

      return s.toLowerCase(Locale.ROOT);
   }

   private static boolean playerNameMatches(String query, class_3222 p) {
      return query != null && !query.isBlank() ? strippedNameMatches(query.strip(), p, true) : false;
   }

   private static boolean strippedNameMatches(String want, class_3222 p, boolean anyNicked) {
      GameProfile profile = p.method_7334();
      String profileName = profile != null ? profile.name() : null;
      if (profileName != null && profileName.equalsIgnoreCase(want)) {
         return true;
      } else if (p.method_5820().strip().equalsIgnoreCase(want)) {
         return true;
      } else if (!anyNicked) {
         return false;
      } else {
         String was = NickManager.isNicked(p) ? NickManager.originalName(p.method_5667()) : null;
         return was != null && was.strip().equalsIgnoreCase(want);
      }
   }

   public static class_3222 resolveTrackedBotPlayer(MinecraftServer server, String trackedName) {
      if (trackedName == null || trackedName.isBlank()) {
         return null;
      } else if (!server.method_18854()) {
         return scanTrackedBotPlayer(server, trackedName);
      } else {
         List<class_3222> players = server.method_3760().method_14571();
         int tick = server.method_3780();
         if (tick != resolveIndexTick || players.size() != resolveIndexPlayers) {
            rebuildResolveIndex(players);
            resolveIndexTick = tick;
            resolveIndexPlayers = players.size();
         }

         String key;
         if (trackedName == resolveKeyFor) {
            key = resolveKey;
         } else {
            key = trackedName.strip().toLowerCase(Locale.ROOT);
            resolveKeyFor = trackedName;
            resolveKey = key;
         }

         class_3222 hit = RESOLVE_TAGGED.get(key);
         if (hit == null) {
            hit = RESOLVE_UNTAGGED.get(key);
         }

         return hit != null && !hit.method_31481() && playerNameMatches(trackedName, hit) ? hit : scanTrackedBotPlayer(server, trackedName);
      }
   }

   private static void rebuildResolveIndex(List<class_3222> players) {
      resolveIndexBuild++;
      RESOLVE_TAGGED.clear();
      RESOLVE_UNTAGGED.clear();
      boolean anyNicked = NickManager.anyNicked();

      for (class_3222 p : players) {
         if (p instanceof BotPlayer) {
            boolean tagged = McCompat.tags(p).contains("vexbot");
            GameProfile profile = p.method_7334();
            String profileName = profile != null && profile.name() != null ? profile.name().strip() : null;
            if (profileName != null) {
               indexKey(profileName, p, tagged);
            }

            String entityName = p.method_5820().strip();
            if (!entityName.equals(profileName)) {
               indexKey(entityName, p, tagged);
            }

            if (anyNicked && NickManager.isNicked(p)) {
               String was = NickManager.originalName(p.method_5667());
               if (was != null) {
                  indexKey(was.strip(), p, tagged);
               }
            }
         }
      }
   }

   private static void indexKey(String name, class_3222 p, boolean tagged) {
      if (!name.isEmpty()) {
         String key = name.toLowerCase(Locale.ROOT);
         if (tagged) {
            RESOLVE_TAGGED.put(key, p);
         } else {
            RESOLVE_UNTAGGED.putIfAbsent(key, p);
         }
      }
   }

   private static class_3222 scanTrackedBotPlayer(MinecraftServer server, String trackedName) {
      class_3222 taggedFake = null;
      class_3222 untaggedFake = null;
      String want = trackedName.strip();
      boolean anyNicked = NickManager.anyNicked();

      for (class_3222 p : server.method_3760().method_14571()) {
         if (p instanceof BotPlayer && strippedNameMatches(want, p, anyNicked)) {
            if (McCompat.tags(p).contains("vexbot")) {
               taggedFake = p;
            } else if (untaggedFake == null) {
               untaggedFake = p;
            }
         }
      }

      return taggedFake != null ? taggedFake : untaggedFake;
   }

   public static class_3222 resolveNonBotPlayerByName(MinecraftServer server, String name) {
      if (name != null && !name.isBlank()) {
         String want = name.strip();
         boolean anyNicked = NickManager.anyNicked();

         for (class_3222 p : server.method_3760().method_14571()) {
            if (!(p instanceof BotPlayer) && strippedNameMatches(want, p, anyNicked)) {
               return p;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public static class_3222 resolveOtherPlayerByName(MinecraftServer server, class_3222 exclude, String name) {
      if (name != null && !name.isBlank() && exclude != null) {
         class_3222 human = resolveNonBotPlayerByName(server, name);
         if (human != null && human != exclude) {
            return human;
         } else {
            String want = name.strip();
            boolean anyNicked = NickManager.anyNicked();

            for (class_3222 p : server.method_3760().method_14571()) {
               if (p != exclude && p instanceof BotPlayer && strippedNameMatches(want, p, anyNicked)) {
                  return p;
               }
            }

            return null;
         }
      } else {
         return null;
      }
   }

   public static String peekSpawnStaticBlockReason(MinecraftServer server, String name) {
      String badName = invalidBotNameReason(name);
      if (badName != null) {
         return badName;
      } else if (isBanned(server, name)) {
         return "'" + name + "' is banned on this server. /pardon " + name + " to spawn it again.";
      } else {
         for (String existing : trackedBots) {
            if (existing.equalsIgnoreCase(name)) {
               return "A bot named '" + name + "' already exists.";
            }
         }

         return resolveNonBotPlayerByName(server, name) != null ? "A player named '" + name + "' is already online." : null;
      }
   }

   public static boolean isBanned(MinecraftServer server, String name) {
      if (server != null && name != null) {
         try {
            for (class_3336 entry : server.method_3760().method_14563().method_14632()) {
               class_11560 user = (class_11560)entry.method_14626();
               if (user != null && name.equalsIgnoreCase(user.comp_4423())) {
                  Date expires = entry.method_14502();
                  if (expires == null || expires.after(new Date())) {
                     return true;
                  }
               }
            }
         } catch (Throwable var6) {
            vexbot.VexBot.LOGGER.debug("[VexBot] Ban list check failed for '{}': {}", name, var6.toString());
         }

         return false;
      } else {
         return false;
      }
   }

   private static boolean spawnInternal(MinecraftServer server, String name, double x, double y, double z, float yaw, float pitch, String dimensionId) {
      try {
         class_5321<class_1937> dimKey = class_5321.method_29179(class_7924.field_41223, class_2960.method_60654(dimensionId));
         class_3218 level = server.method_3847(dimKey);
         if (level == null) {
            vexbot.VexBot.LOGGER.warn("[VexBot] Unknown dimension '{}', using overworld.", dimensionId);
            dimKey = class_1937.field_25179;
         }

         int result = BotPlayer.createFake(name, server, new class_243(x, y, z), yaw, pitch, dimKey, class_1934.field_9215, false, () -> {
            trackedBots.remove(name);
            trackedChanged();
            if (TeamManager.removeBotFromAllTeams(name)) {
               vexbot.SettingsPersistence.save(server);
            }

            vexbot.VexBot.LOGGER.warn("[VexBot] Could not resolve UUID for '{}' — online mode may be required.", name);
         });
         if (result == 0) {
            trackedBots.remove(name);
            trackedChanged();
            if (TeamManager.removeBotFromAllTeams(name)) {
               vexbot.SettingsPersistence.save(server);
            }

            vexbot.VexBot.LOGGER.warn("[VexBot] Could not resolve UUID for '{}' — online mode may be required.", name);
            return spawnFailed("no UUID could be resolved for '" + name + "'.");
         } else {
            VexLog.detail(vexbot.VexBot.LOGGER, "[VexBot] '{}' spawning at ({}, {}, {}).", name, x, y, z);
            return true;
         }
      } catch (Throwable var14) {
         trackedBots.remove(name);
         trackedChanged();
         if (TeamManager.removeBotFromAllTeams(name)) {
            vexbot.SettingsPersistence.save(server);
         }

         vexbot.VexBot.LOGGER.error("[VexBot] Failed to spawn '{}': {}", new Object[]{name, var14.getMessage(), var14});
         return spawnFailed(
            var14.getClass().getSimpleName() + (var14.getMessage() == null ? "" : ": " + var14.getMessage()) + " (full stack trace in the server log)"
         );
      }
   }

   public static void releaseTrackedBot(MinecraftServer server, String name) {
      name = canonicalOr(name);
      queuedSpawns.remove(name);
      if (trackedBots.remove(name)) {
         trackedChanged();
         if (TeamManager.removeBotFromAllTeams(name)) {
            vexbot.SettingsPersistence.save(server);
         }

         forget(name);
         VexLog.brief(vexbot.VexBot.LOGGER, "[VexBot] '{}' left the server.", name);
      }
   }

   private static void applyBotWorldLoad(MinecraftServer server, BotManager.BotResolution botResolution) {
      boolean adv = vexbot.BotSettings.botAdvancements;
      boolean resume = adv && !botAdvancementsApplied;
      botAdvancementsApplied = adv;
      int sim = vexbot.BotSettings.botSimulationDistance;
      boolean simChanged = botSimulationApplied != -1 && sim != botSimulationApplied;
      botSimulationApplied = sim;

      for (String name : trackedBots) {
         class_3222 bot = botResolution.resolve(name);
         if (bot != null) {
            if (!adv) {
               McCompat.stopAdvancementTriggers(bot);
            } else if (resume) {
               McCompat.resumeAdvancementTriggers(bot, server);
            }

            Internals.get().setAffectsSpawning(bot, vexbot.BotSettings.botSpawnMobs);
            Internals.get().setBotSimulationDistance(bot, sim, simChanged);
            class_1324 range = bot.method_5996(class_5134.field_59673);
            if (range != null && range.method_6201() != 0.0) {
               range.method_6192(0.0);
            }

            BotPlayer.applyLocatorBar(bot);
         }
      }
   }

   private static void applyBotPings(MinecraftServer server, BotManager.BotResolution botResolution) {
      List<class_3222> changed = new ArrayList<>();

      for (String name : trackedBots) {
         class_3222 bot = botResolution.resolve(name);
         if (bot != null && bot.field_13987 != null) {
            int want = vexbot.EffectiveSettings.of(name).botPing();
            if (bot.field_13987.method_52405() != want) {
               Internals.get().setLatency(bot, want);
               changed.add(bot);
            }
         }
      }

      if (!changed.isEmpty()) {
         server.method_3760().method_14581(new class_2703(EnumSet.of(class_5893.field_29138), changed));
      }
   }

   private static String canonicalOr(String name) {
      String c = resolveCanonicalBotName(name);
      return c != null ? c : name;
   }

   private static void forget(String name) {
      SwordPvpController ai = activeBots.remove(name);
      ControlCli.forget(name);
      if (ai != null) {
         ai.shutdown();
      }

      queuedSpawns.remove(name);
      practiceBots.remove(name.toLowerCase(Locale.ROOT));
      cpvpPracticeBots.remove(name.toLowerCase(Locale.ROOT));
      CpvpPracticeDummy.forget(name);
      missingTicks.remove(name);
      spawnWaitTicks.remove(name);
      clearFollowTarget(name);
      attackTargets.remove(name);
      clearLookAtTarget(name);
      pendingAttach.remove(name);
      pendingRevenge.remove(name);
      pendingKit.remove(name);
      pendingEnder.remove(name);
      pendingRandomGear.remove(name);
      ffaLootBots.removeIf(s -> s.equalsIgnoreCase(name));
   }

   public static boolean kill(MinecraftServer server, String name) {
      return kill(server, name, false);
   }

   private static boolean kill(MinecraftServer server, String name, boolean keepTeams) {
      name = canonicalOr(name);
      if (!trackedBots.remove(name)) {
         return false;
      } else {
         trackedChanged();
         if (!keepTeams && TeamManager.removeBotFromAllTeams(name)) {
            vexbot.SettingsPersistence.save(server);
         }

         if (BotPlayer.isSpawningPlayer(name)) {
            cancelledSpawns.put(name.toLowerCase(Locale.ROOT), 600);
         }

         forget(name);
         if (resolveTrackedBotPlayer(server, name) instanceof BotPlayer botPlayer) {
            try {
               server.method_3760().method_14611(botPlayer);
            } catch (Throwable var6) {
               vexbot.VexBot.LOGGER.warn("[VexBot] Error removing '{}': {}", name, var6.getMessage());
            }
         }

         return true;
      }
   }

   public static int killAll(MinecraftServer server) {
      boolean keepTeams = !server.method_3806() && vexbot.BotSettings.botDontLeave;
      List<String> names = new ArrayList<>(trackedBots);
      vexbot.SettingsPersistence.beginBatch();

      try {
         names.forEach(name -> kill(server, name, keepTeams));
      } finally {
         vexbot.SettingsPersistence.endBatch(server);
      }

      spawnQueue.clear();
      placeQueue.clear();
      queuedSpawns.clear();
      return names.size();
   }

   public static Set<String> getBotNames() {
      return Collections.unmodifiableSet(trackedBots);
   }

   public static class_3222 trackedBotEntity(String name) {
      SwordPvpController ai = activeBots.get(name);
      return ai == null ? null : ai.getBot();
   }

   public static boolean isTrackedBotName(String name) {
      if (name != null && !name.isBlank()) {
         if (trackedBots.contains(name)) {
            return true;
         } else {
            BotManager.TrackedIndex idx = trackedIndex();
            if (idx.usable()) {
               String key = asciiLower(name);
               if (key != null) {
                  return idx.byKey().containsKey(key);
               }
            }

            for (String existing : trackedBots) {
               if (existing.equalsIgnoreCase(name)) {
                  return true;
               }
            }

            return false;
         }
      } else {
         return false;
      }
   }

   public static String resolveCanonicalBotName(String query) {
      if (query != null && !query.isBlank()) {
         String want = query.strip();
         if (trackedBots.contains(want)) {
            return want;
         } else {
            BotManager.TrackedIndex idx = trackedIndex();
            if (idx.usable()) {
               String key = asciiLower(want);
               if (key != null) {
                  return idx.byKey().get(key);
               }
            }

            for (String n : trackedBots) {
               if (n.equalsIgnoreCase(want)) {
                  return n;
               }
            }

            return null;
         }
      } else {
         return null;
      }
   }

   private static boolean followMemoUsable() {
      MinecraftServer s = vexbot.VexBot.SERVER;
      if (s != null && s.method_18854()) {
         if (followMemoVersion != followVersion) {
            followTargetMemo.clear();
            followFormationMemo.clear();
            followRowWidthMemo.clear();
            followElytraMemo.clear();
            followGroupMemo.clear();
            followGroupFlyMemo.clear();
            followMemoVersion = followVersion;
         }

         return true;
      } else {
         return false;
      }
   }

   private static <V> void followMemoPut(Map<String, V> memo, String key, V value) {
      if (memo.size() >= 4096) {
         memo.clear();
      }

      memo.put(key, value);
   }

   private static void removeFollowTargetIgnoreCase(String botName) {
      if (botName != null) {
         if (followTargets.entrySet().removeIf(e -> e.getKey().equalsIgnoreCase(botName))) {
            followVersion++;
         }
      }
   }

   public static void setFollowTarget(String botName, String playerName) {
      setFollowTarget(botName, playerName, FollowFormation.Type.NONE);
   }

   public static void setFollowTarget(String botName, String playerName, FollowFormation.Type formation) {
      setFollowTarget(botName, playerName, formation, 3);
   }

   public static void setFollowTarget(String botName, String playerName, FollowFormation.Type formation, int rowWidth) {
      setFollowTarget(botName, playerName, formation, rowWidth, false);
   }

   public static void setFollowTarget(String botName, String playerName, FollowFormation.Type formation, int rowWidth, boolean elytra) {
      String canonical = resolveCanonicalBotName(botName);
      if (canonical != null) {
         attackTargets.entrySet().removeIf(e -> e.getKey().equalsIgnoreCase(canonical));
         removeFollowTargetIgnoreCase(canonical);
         clearLookAtTarget(canonical);
         followTargets.put(canonical, playerName);
         followFormations.put(canonical, formation == null ? FollowFormation.Type.NONE : formation);
         followRowWidth.put(canonical, rowWidth > 0 ? rowWidth : 3);
         followElytra.removeIf(s -> s.equalsIgnoreCase(canonical));
         if (elytra) {
            followElytra.add(canonical);
         }

         followVersion++;
      }
   }

   public static boolean isFollowElytra(String botName) {
      if (botName == null || followElytra.isEmpty()) {
         return false;
      } else if (followMemoUsable()) {
         Boolean hit = followElytraMemo.get(botName);
         if (hit != null) {
            return hit;
         } else {
            boolean v = scanFollowElytra(botName);
            followMemoPut(followElytraMemo, botName, v);
            return v;
         }
      } else {
         return scanFollowElytra(botName);
      }
   }

   private static boolean scanFollowElytra(String botName) {
      for (String s : followElytra) {
         if (s.equalsIgnoreCase(botName)) {
            return true;
         }
      }

      return false;
   }

   public static void clearFollowTarget(String botName) {
      removeFollowTargetIgnoreCase(botName);
      if (botName != null) {
         boolean changed = followFormations.entrySet().removeIf(e -> e.getKey().equalsIgnoreCase(botName));
         changed |= followRowWidth.entrySet().removeIf(e -> e.getKey().equalsIgnoreCase(botName));
         changed |= followElytra.removeIf(s -> s.equalsIgnoreCase(botName));
         if (changed) {
            followVersion++;
         }
      }
   }

   public static int getFollowRowWidth(String botName) {
      if (botName == null || followRowWidth.isEmpty()) {
         return 3;
      } else if (followMemoUsable()) {
         Integer hit = followRowWidthMemo.get(botName);
         if (hit != null) {
            return hit;
         } else {
            int v = scanFollowRowWidth(botName);
            followMemoPut(followRowWidthMemo, botName, v);
            return v;
         }
      } else {
         return scanFollowRowWidth(botName);
      }
   }

   private static int scanFollowRowWidth(String botName) {
      for (Entry<String, Integer> e : followRowWidth.entrySet()) {
         if (e.getKey().equalsIgnoreCase(botName)) {
            return e.getValue();
         }
      }

      return 3;
   }

   public static String getFollowTarget(String botName) {
      if (botName == null || followTargets.isEmpty()) {
         return null;
      } else if (followMemoUsable()) {
         Object hit = followTargetMemo.get(botName);
         if (hit != null) {
            return hit == NO_FOLLOW ? null : (String)hit;
         } else {
            String v = scanFollowTarget(botName);
            followMemoPut(followTargetMemo, botName, v == null ? NO_FOLLOW : v);
            return v;
         }
      } else {
         return scanFollowTarget(botName);
      }
   }

   private static String scanFollowTarget(String botName) {
      for (Entry<String, String> e : followTargets.entrySet()) {
         if (e.getKey().equalsIgnoreCase(botName)) {
            return e.getValue();
         }
      }

      return null;
   }

   public static boolean isInFfaLootMode(String botName) {
      return botName != null && !ffaLootBots.isEmpty() && ffaLootBots.contains(canonicalOr(botName));
   }

   public static void setFfaLootMode(String botName, boolean on) {
      if (botName != null) {
         String c = canonicalOr(botName);
         if (on) {
            ffaLootBots.add(c);
         } else {
            ffaLootBots.remove(c);
         }
      }
   }

   public static void clearFfaLootMode() {
      ffaLootBots.clear();
   }

   public static int ffaLootCount() {
      return ffaLootBots.size();
   }

   public static FollowFormation.Type getFollowFormation(String botName) {
      if (botName == null || followFormations.isEmpty()) {
         return FollowFormation.Type.NONE;
      } else if (followMemoUsable()) {
         FollowFormation.Type hit = followFormationMemo.get(botName);
         if (hit != null) {
            return hit;
         } else {
            FollowFormation.Type v = scanFollowFormation(botName);
            followMemoPut(followFormationMemo, botName, v);
            return v;
         }
      } else {
         return scanFollowFormation(botName);
      }
   }

   private static FollowFormation.Type scanFollowFormation(String botName) {
      for (Entry<String, FollowFormation.Type> e : followFormations.entrySet()) {
         if (e.getKey().equalsIgnoreCase(botName)) {
            return e.getValue();
         }
      }

      return FollowFormation.Type.NONE;
   }

   public static List<String> followGroup(String targetName) {
      List<String> group = new ArrayList<>();
      if (targetName == null) {
         return group;
      } else {
         for (Entry<String, String> e : followTargets.entrySet()) {
            if (targetName.equalsIgnoreCase(e.getValue())) {
               group.add(e.getKey());
            }
         }

         group.sort(String.CASE_INSENSITIVE_ORDER);
         return group;
      }
   }

   public static List<String> followGroup(String targetName, boolean elytra) {
      if (targetName == null) {
         return new ArrayList<>();
      } else {
         return (List<String>)(followMemoUsable() ? new ArrayList<>(followGroupEntry(targetName, elytra).names) : scanFollowGroup(targetName, elytra));
      }
   }

   private static BotManager.FollowGroup followGroupEntry(String targetName, boolean elytra) {
      Map<String, BotManager.FollowGroup> memo = elytra ? followGroupFlyMemo : followGroupMemo;
      BotManager.FollowGroup g = memo.get(targetName);
      if (g == null) {
         g = new BotManager.FollowGroup(List.copyOf(scanFollowGroup(targetName, elytra)));
         followMemoPut(memo, targetName, g);
      }

      return g;
   }

   private static List<String> scanFollowGroup(String targetName, boolean elytra) {
      List<String> group = new ArrayList<>();

      for (Entry<String, String> e : followTargets.entrySet()) {
         if (targetName.equalsIgnoreCase(e.getValue()) && isFollowElytra(e.getKey()) == elytra) {
            group.add(e.getKey());
         }
      }

      group.sort(String.CASE_INSENSITIVE_ORDER);
      return group;
   }

   public static List<String> followGroupAlive(MinecraftServer server, String targetName, boolean elytra) {
      if (server != null && targetName != null && server.method_18854() && followMemoUsable()) {
         BotManager.FollowGroup g = followGroupEntry(targetName, elytra);
         List<String> names = g.names;
         int n = names.size();
         if (n == 0) {
            return new ArrayList<>();
         } else {
            List<String> alive = new ArrayList<>(n);
            boolean reuse = g.hits != null
               && g.build == resolveIndexBuild
               && resolveIndexTick == server.method_3780()
               && resolveIndexPlayers == server.method_3760().method_14571().size();
            if (reuse) {
               for (int i = 0; i < n; i++) {
                  class_3222 h = g.hits[i];
                  class_3222 p = h != null && !h.method_31481() && h.method_7334() == g.profiles[i] ? h : resolveTrackedBotPlayer(server, names.get(i));
                  if (p != null && p.method_5805() && !p.method_31481()) {
                     alive.add(names.get(i));
                  }
               }
            } else {
               class_3222[] hits = new class_3222[n];
               GameProfile[] profiles = new GameProfile[n];
               int build = -1;

               for (int ix = 0; ix < n; ix++) {
                  String name = names.get(ix);
                  class_3222 p = resolveTrackedBotPlayer(server, name);
                  if (ix == 0) {
                     build = resolveIndexBuild;
                  }

                  if (p != null && !p.method_31481() && p == indexHit(name) && profileNameMatches(name, p)) {
                     hits[ix] = p;
                     profiles[ix] = p.method_7334();
                  }

                  if (p != null && p.method_5805() && !p.method_31481()) {
                     alive.add(name);
                  }
               }

               g.hits = hits;
               g.profiles = profiles;
               g.build = build == resolveIndexBuild ? build : -1;
            }

            return (List<String>)(alive.isEmpty() ? new ArrayList<>(names) : alive);
         }
      } else {
         List<String> group = followGroup(targetName, elytra);
         if (server != null && !group.isEmpty()) {
            List<String> alive = new ArrayList<>(group.size());

            for (String namex : group) {
               class_3222 px = resolveTrackedBotPlayer(server, namex);
               if (px != null && px.method_5805() && !px.method_31481()) {
                  alive.add(namex);
               }
            }

            return alive.isEmpty() ? group : alive;
         } else {
            return group;
         }
      }
   }

   private static class_3222 indexHit(String trackedName) {
      String key = trackedName.strip().toLowerCase(Locale.ROOT);
      class_3222 hit = RESOLVE_TAGGED.get(key);
      return hit != null ? hit : RESOLVE_UNTAGGED.get(key);
   }

   private static boolean profileNameMatches(String query, class_3222 p) {
      GameProfile profile = p.method_7334();
      String profileName = profile != null ? profile.name() : null;
      return profileName != null && profileName.equalsIgnoreCase(query.strip());
   }

   public static void setAttackTarget(String botName, String playerName) {
      setAttackTarget(botName, playerName, false);
   }

   public static void setAttackTarget(String botName, String playerName, boolean keepFormation) {
      if (botName != null) {
         botName = canonicalOr(botName);
         if (!keepFormation) {
            removeFollowTargetIgnoreCase(botName);
         }

         clearLookAtTarget(botName);
         attackTargets.put(botName, playerName);
      }
   }

   public static void clearAttackTarget(String botName) {
      if (botName != null) {
         attackTargets.remove(canonicalOr(botName));
      }
   }

   public static String currentTargetName(String botName) {
      SwordPvpController ai = activeBots.get(botName);
      if (ai == null) {
         for (Entry<String, SwordPvpController> e : activeBots.entrySet()) {
            if (e.getKey().equalsIgnoreCase(botName)) {
               ai = e.getValue();
               break;
            }
         }
      }

      if (ai == null) {
         return null;
      } else {
         class_1309 t = ai.getTarget();
         return t != null && t.method_5805() ? t.method_5477().getString() : null;
      }
   }

   public static Collection<SwordPvpController> activeControllers() {
      return activeBots.values();
   }

   public static String getAttackTarget(String botName) {
      return botName != null && !attackTargets.isEmpty() ? attackTargets.get(canonicalOr(botName)) : null;
   }

   public static void setLookAtTarget(String botName, String targetName) {
      if (targetName != null && !targetName.isBlank()) {
         setLookOrder(botName, BotManager.LookOrder.entity(targetName.strip()));
      }
   }

   public static void setLookPoint(String botName, class_243 point) {
      if (point != null) {
         setLookOrder(botName, BotManager.LookOrder.point(point));
      }
   }

   public static void setLookAngle(String botName, Float yaw, Float pitch) {
      BotManager.LookOrder prev = getLookOrder(botName);
      Float keepYaw = prev != null && prev.isAngle() ? prev.yaw() : null;
      Float keepPitch = prev != null && prev.isAngle() ? prev.pitch() : null;
      setLookOrder(botName, BotManager.LookOrder.angle(yaw != null ? yaw : keepYaw, pitch != null ? pitch : keepPitch));
   }

   private static void setLookOrder(String botName, BotManager.LookOrder order) {
      String canonical = resolveCanonicalBotName(botName);
      if (canonical != null) {
         clearLookAtTarget(canonical);
         lookOrders.put(canonical, order);
      }
   }

   public static void clearLookAtTarget(String botName) {
      if (botName != null) {
         lookOrders.entrySet().removeIf(e -> e.getKey().equalsIgnoreCase(botName));
      }
   }

   public static BotManager.LookOrder getLookOrder(String botName) {
      if (botName == null) {
         return null;
      } else {
         for (Entry<String, BotManager.LookOrder> e : lookOrders.entrySet()) {
            if (e.getKey().equalsIgnoreCase(botName)) {
               return e.getValue();
            }
         }

         return null;
      }
   }

   public static String getLookAtTarget(String botName) {
      BotManager.LookOrder order = getLookOrder(botName);
      return order == null ? null : order.entityName();
   }

   public static class_3222 resolvePlayerOrBotByName(MinecraftServer server, String name) {
      if (name != null && !name.isBlank()) {
         String want = name.strip();
         if (server.method_18854() && inServerTick) {
            List<class_3222> players = server.method_3760().method_14571();
            int size = players.size();
            class_3222 last = size == 0 ? null : players.get(size - 1);
            int tick = server.method_3780();
            int nicks = NickManager.version();
            if (tick == byNameTick && size == byNameSize && last == byNameLast && nicks == byNameNicks) {
               if (!byNameBuilt) {
                  rebuildByName(players);
                  byNameBuilt = true;
               }

               if (byNameUsable) {
                  String key = asciiLower(want);
                  if (key != null) {
                     return BY_NAME.get(key);
                  }
               }
            } else {
               byNameTick = tick;
               byNameSize = size;
               byNameLast = last;
               byNameNicks = nicks;
               byNameBuilt = false;
            }
         }

         boolean anyNicked = NickManager.anyNicked();

         for (class_3222 p : server.method_3760().method_14571()) {
            if (strippedNameMatches(want, p, anyNicked)) {
               return p;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static void rebuildByName(List<class_3222> players) {
      BY_NAME.clear();
      byNameUsable = true;
      boolean anyNicked = NickManager.anyNicked();

      for (class_3222 p : players) {
         GameProfile profile = p.method_7334();
         String profileName = profile != null ? profile.name() : null;
         if (profileName != null && !byNameKey(profileName, p)) {
            return;
         }

         if (!byNameKey(p.method_5820().strip(), p)) {
            return;
         }

         if (anyNicked && NickManager.isNicked(p)) {
            String was = NickManager.originalName(p.method_5667());
            if (was != null && !byNameKey(was.strip(), p)) {
               return;
            }
         }
      }
   }

   private static boolean byNameKey(String name, class_3222 p) {
      String key = asciiLower(name);
      if (key == null) {
         byNameUsable = false;
         BY_NAME.clear();
         return false;
      } else {
         BY_NAME.putIfAbsent(key, p);
         return true;
      }
   }

   public static void tickLookAt(class_3222 bot, MinecraftServer server) {
      BotManager.LookOrder order = getLookOrder(NickManager.realName(bot));
      if (order != null) {
         if (order.entityName() != null) {
            class_1309 target = resolveOtherPlayerByName(server, bot, order.entityName());
            if (target != null && target.method_5805()) {
               applySmoothLookAt(bot, target.method_23317(), target.method_23320(), target.method_23321());
            } else {
               clearLookAtTarget(NickManager.realName(bot));
            }
         } else if (order.point() != null) {
            applySmoothLookAt(bot, order.point().field_1352, order.point().field_1351, order.point().field_1350);
         } else {
            applySmoothAngles(bot, order.yaw() != null ? order.yaw() : bot.method_5791(), order.pitch() != null ? order.pitch() : bot.method_36455());
         }
      }
   }

   private static void applySmoothLookAt(class_3222 bot, double tx, double ty, double tz) {
      float[] angles = BotMath.getAngles(bot.method_33571().field_1352, bot.method_33571().field_1351, bot.method_33571().field_1350, tx, ty, tz);
      applySmoothAngles(bot, angles[0], angles[1]);
   }

   private static void applySmoothAngles(class_3222 bot, float wantYaw, float wantPitch) {
      float lookYaw = BotMath.smoothYawToward(bot.method_5791(), wantYaw, 14.0F);
      lookYaw = BotMath.wrapDegrees(lookYaw);
      float pitchDiff = wantPitch - bot.method_36455();
      float pitchStep = class_3532.method_15363(pitchDiff, -14.0F, 14.0F);
      float lookPitch = class_3532.method_15363(bot.method_36455() + pitchStep, -90.0F, 90.0F);
      bot.method_36456(lookYaw);
      bot.method_5847(lookYaw);
      bot.method_5636(lookYaw);
      bot.method_36457(lookPitch);
   }

   public static void notifyBotHurtBy(String botName, String attackerName) {
      if (botName != null) {
         botName = canonicalOr(botName);
         SwordPvpController ai = activeBots.get(botName);
         if (ai != null) {
            ai.notifyHurtBy(attackerName);
         }

         TeamManager.BotTeam team = TeamManager.getTeamForBot(botName);
         if (team != null && team.isRevengeMode()) {
            for (String mate : team.getBotNames()) {
               if (!mate.equalsIgnoreCase(botName)) {
                  SwordPvpController mateAi = activeBots.get(canonicalOr(mate));
                  if (mateAi != null) {
                     mateAi.notifyHurtBy(attackerName);
                  }
               }
            }
         }
      }
   }

   public static void notifyPlayerHurtBy(String victimName, String attackerName) {
      if (victimName != null && attackerName != null && !followTargets.isEmpty()) {
         TeamManager.BotTeam victimTeam = TeamManager.getTeamForMember(victimName);
         String victimTeamName = victimTeam != null ? victimTeam.getName() : null;

         for (Entry<String, String> e : followTargets.entrySet()) {
            String follow = e.getValue();
            if (follow != null) {
               boolean guards = follow.equalsIgnoreCase(victimName) || victimTeamName != null && follow.equalsIgnoreCase(victimTeamName);
               if (guards) {
                  SwordPvpController ai = activeBots.get(e.getKey());
                  if (ai != null) {
                     ai.notifyHurtBy(attackerName);
                  }
               }
            }
         }
      }
   }

   public static void onServerTick(MinecraftServer server) {
      inServerTick = true;

      try {
         serverTick(server);
      } finally {
         inServerTick = false;
      }
   }

   private static void drainPlacements(MinecraftServer server) {
      int pinned = vexbot.BotSettings.spawnsPerTick;
      if (placeQueue.isEmpty()) {
         placeCredit = 0.0;
         placeBudget = pinned > 0 ? pinned : 3.0;
      } else {
         double rate;
         if (pinned > 0) {
            rate = pinned;
         } else {
            double ms = server.method_54834() / 1000000.0;
            if (ms >= 150.0) {
               placeBudget = Math.max(1.0, placeBudget * 0.5);
            } else if (ms <= 90.0) {
               placeBudget = 3.0;
            }

            rate = placeBudget;
         }

         placeCredit += rate;
         int placed = 0;

         while (placeCredit >= 1.0) {
            BotManager.Placement p = placeQueue.poll();
            if (p == null) {
               placeCredit = 0.0;
               break;
            }

            if (p.token() == null || queuedSpawns.get(p.name()) == p.token()) {
               placeCredit--;

               try {
                  p.run().run();
                  placed++;
               } catch (Throwable var10) {
                  vexbot.VexBot.LOGGER.error("[VexBot] Failed to place bot '{}': {}", new Object[]{p.name(), var10.toString(), var10});
               } finally {
                  if (p.token() != null) {
                     queuedSpawns.remove(p.name(), p.token());
                  }
               }
            }
         }

         if (SPAWN_PROF) {
            vexbot.VexBot.LOGGER
               .info(
                  "[VexBot] [SpawnDBG] placed={} rate={} left={} starting={} tick={}ms",
                  new Object[]{
                     placed,
                     String.format(Locale.ROOT, "%.2f", rate),
                     placeQueue.size(),
                     spawnQueue.size(),
                     String.format(Locale.ROOT, "%.1f", server.method_54834() / 1000000.0)
                  }
               );
         }
      }
   }

   private static void serverTick(MinecraftServer server) {
      drainPlacements(server);

      for (int i = 0; i < 20 && !spawnQueue.isEmpty() && placeQueue.size() < 60; i++) {
         Runnable task = spawnQueue.poll();
         if (task != null) {
            task.run();
         }
      }

      if (!cancelledSpawns.isEmpty()) {
         cancelledSpawns.replaceAll((k, v) -> v - 1);
         cancelledSpawns.values().removeIf(v -> v <= 0);
      }

      Map<String, class_3222> playerSnapshot = new HashMap<>();

      for (class_3222 p : server.method_3760().method_14571()) {
         String n = p.method_5820();
         class_3222 existing = playerSnapshot.get(n);
         if (existing == null) {
            playerSnapshot.put(n, p);
         } else {
            boolean existingIsBot = McCompat.tags(existing).contains("vexbot");
            boolean candidateIsBot = McCompat.tags(p).contains("vexbot");
            if (!existingIsBot && candidateIsBot) {
               playerSnapshot.put(n, p);
            } else if (!existingIsBot && !candidateIsBot) {
               boolean eHero = existing instanceof BotPlayer;
               boolean cHero = p instanceof BotPlayer;
               if (!eHero && cHero) {
                  playerSnapshot.put(n, p);
               }
            }
         }
      }

      for (class_3222 px : playerSnapshot.values()) {
         if (px instanceof BotPlayer && px.method_5805()) {
            String bn = NickManager.realName(px);
            if (!cancelledSpawns.isEmpty() && cancelledSpawns.remove(bn.toLowerCase(Locale.ROOT)) != null && !isTrackedBotName(bn)) {
               try {
                  server.method_3760().method_14611(px);
               } catch (Throwable var35) {
                  vexbot.VexBot.LOGGER.warn("[VexBot] Error removing cancelled spawn '{}': {}", bn, var35.getMessage());
               }
            } else if (tryReserveTrackedName(bn)) {
               if (!McCompat.tags(px).contains("vexbot")) {
                  px.method_5780("vexbot");
               }

               VexLog.brief(vexbot.VexBot.LOGGER, "[VexBot] '{}' was in the world without an AI — re-registering so it attaches.", bn);
            }
         }
      }

      BotManager.BotResolution botResolution = new BotManager.BotResolution(server);

      for (String name : trackedBots) {
         class_3222 player = botResolution.resolve(name);
         if (player != null
            && !player.method_5805()
            && player instanceof BotPlayer
            && McCompat.tags(player).contains("vexbot")
            && vexbot.EffectiveSettings.of(name).botLeaveOnDeath()
            && TeamManager.removeBotFromAllTeams(name)) {
            vexbot.SettingsPersistence.save(server);
         }

         if (player != null && player.method_5805()) {
            if (player instanceof BotPlayer) {
               missingTicks.remove(name);
               class_1799[] kit = pendingKit.remove(name);
               class_1799[] kitEnder = pendingEnder.remove(name);
               if (kit != null) {
                  try {
                     KitManager.apply(player, kit);
                     KitManager.applyEnder(player, kitEnder);
                  } catch (Throwable var34) {
                     vexbot.VexBot.LOGGER.warn("[VexBot] pending kit apply failed for '{}': {}", name, var34.getMessage());
                  }
               }

               if (pendingRandomGear.remove(name)) {
                  try {
                     RandomGearGenerator.apply(player);
                  } catch (Throwable var33) {
                     vexbot.VexBot.LOGGER.warn("[VexBot] pending random gear failed for '{}': {}", name, var33.getMessage());
                  }
               }

               if (!McCompat.tags(player).contains("vexbot")) {
                  player.method_5780("vexbot");
               }

               Integer warmupLeft = pendingAttach.get(name);
               if (warmupLeft != null) {
                  if (getLookOrder(name) != null) {
                     tickLookAt(player, server);
                  } else {
                     lookAtNearestPlayer(player, server);
                  }

                  if (warmupLeft <= 0) {
                     pendingAttach.remove(name);
                     String revenge = pendingRevenge.remove(name);
                     SwordPvpController newAI = new SwordPvpController(player, server);
                     if (revenge != null) {
                        newAI.notifyHurtBy(revenge);
                     }

                     activeBots.put(name, newAI);
                     VexLog.detail(vexbot.VexBot.LOGGER, "[VexBot] '{}' AI attached.", name);
                     VoiceLines.say(player, VoiceLines.Event.SPAWN);
                     WhenTriggers.botSpawn(player);
                  } else {
                     pendingAttach.put(name, warmupLeft - 1);
                  }
               } else {
                  SwordPvpController existing = activeBots.get(name);
                  boolean staleRef = existing != null && existing.getBot() != player;
                  if (existing == null || staleRef) {
                     if (staleRef) {
                        String revenge = existing.getRevengeTargetName();
                        if (revenge != null) {
                           pendingRevenge.put(name, revenge);
                        }

                        activeBots.remove(name);
                     }

                     if (player instanceof BotPlayer) {
                        player.method_5780("vexbot");
                     }

                     BotCommands.stopMoving(server, name);
                     pendingAttach.put(name, 10);
                     lookAtNearestPlayer(player, server);
                     if (staleRef) {
                        VexLog.brief(vexbot.VexBot.LOGGER, "[VexBot] '{}' respawned — AI warmup started.", name);
                     } else {
                        Stats.inc("bots_spawned");
                        Stats.spawnedName(name);
                        VexLog.brief(
                           vexbot.VexBot.LOGGER,
                           "[VexBot] '{}' spawned at ({}, {}, {}) — AI warmup started.",
                           name,
                           player.method_23317(),
                           player.method_23318(),
                           player.method_23321()
                        );
                     }
                  }
               }
            }
         } else if (BotPlayer.isSpawningPlayer(name)) {
         }
      }

      trackedBots.removeIf(namex -> {
         if (queuedSpawns.containsKey(namex)) {
            missingTicks.remove(namex);
            return false;
         } else if (BotPlayer.isSpawningPlayer(namex)) {
            int waited = spawnWaitTicks.merge(namex, 1, Integer::sum);
            if (waited < 600) {
               missingTicks.remove(namex);
               return false;
            } else {
               forget(namex);
               vexbot.VexBot.LOGGER.warn("[VexBot] '{}' spawn timed out after {} ticks — releasing name reservation.", namex, 600);
               if (TeamManager.removeBotFromAllTeams(namex)) {
                  vexbot.SettingsPersistence.save(server);
               }

               trackedChanged();
               return true;
            }
         } else {
            spawnWaitTicks.remove(namex);
            if (botResolution.resolve(namex) != null) {
               missingTicks.remove(namex);
               return false;
            } else {
               int absent = missingTicks.merge(namex, 1, Integer::sum);
               if (absent < 100) {
                  return false;
               } else {
                  forget(namex);
                  if (TeamManager.removeBotFromAllTeams(namex)) {
                     vexbot.SettingsPersistence.save(server);
                  }

                  VexLog.brief(vexbot.VexBot.LOGGER, "[VexBot] '{}' absent for {}+ ticks — cleaned up.", namex, 100);
                  trackedChanged();
                  return true;
               }
            }
         }
      });
      if (++tickCounter >= 20) {
         tickCounter = 0;
         applyBotPings(server, botResolution);
         applyBotWorldLoad(server, botResolution);

         for (String name : trackedBots) {
            class_3222 playerx = botResolution.resolve(name);
            if (playerx != null && playerx.field_13974.method_14257() != class_1934.field_9215) {
               playerx.method_7336(class_1934.field_9215);
            }
         }

         if (TeamManager.pruneStaleSpecificPlayerTargets(server) || TeamManager.pruneInvalidTargetTeamEntries()) {
            vexbot.SettingsPersistence.save(server);
         }

         TeamTargetBalancer.tick(server);
      }

      TeamManager.setRebalanceServer(server);

      try {
         TeamFormationOrders.onServerTick(server);
      } catch (RuntimeException var32) {
         vexbot.VexBot.LOGGER.error("[VexBot] team orders tick failed", var32);
      }

      List<class_3222> eased = new ArrayList<>(activeBots.size());

      for (SwordPvpController c : activeBots.values()) {
         HeadMotion.restore(c.getBot());
      }

      MaceDiveForecast.beginAiPass();
      LagMinimizer.beginPass(server, activeBots.values());

      try {
         for (Entry<String, SwordPvpController> entry : activeBots.entrySet()) {
            class_3222 botEntity = entry.getValue().getBot();
            if (botEntity.method_5805()) {
               try {
                  if (isPracticeBot(entry.getKey())) {
                     if (cpvpPracticeBots.contains(entry.getKey().toLowerCase(Locale.ROOT))) {
                        CpvpPracticeDummy.tick(botEntity);
                     } else {
                        StunSlamDummy.tick(botEntity);
                     }
                  } else if (!ControlCli.isManual(entry.getKey())) {
                     eased.add(botEntity);
                     if (!LagMinimizer.skipThink(server, botEntity, entry.getValue())) {
                        entry.getValue().tick();
                     }
                  }
               } catch (Throwable var30) {
                  vexbot.VexBot.LOGGER
                     .error("[VexBot] AI tick crashed for '{}': {} — {}", new Object[]{entry.getKey(), var30.getClass().getName(), var30.getMessage(), var30});
               } finally {
                  MaceDiveForecast.afterTick(botEntity);
               }
            }
         }
      } finally {
         LagMinimizer.endPass(server);
         MaceDiveForecast.endAiPass();

         for (class_3222 b : eased) {
            HeadMotion.present(b);
         }
      }
   }

   private static List<class_3222> realPlayers(MinecraftServer server) {
      long now = server.method_3780();
      if (realPlayersTick != now) {
         realPlayersTick = now;
         realPlayers.clear();

         for (class_3222 p : server.method_3760().method_14571()) {
            if (!McCompat.tags(p).contains("vexbot")) {
               realPlayers.add(p);
            }
         }
      }

      return realPlayers;
   }

   private static void lookAtNearestPlayer(class_3222 bot, MinecraftServer server) {
      class_3222 nearest = null;
      double bestSq = Double.MAX_VALUE;

      for (class_3222 p : realPlayers(server)) {
         if (p != bot) {
            double sq = bot.method_5858(p);
            if (sq < bestSq) {
               bestSq = sq;
               nearest = p;
            }
         }
      }

      if (nearest != null) {
         double dx = nearest.method_23317() - bot.method_23317();
         double dy = nearest.method_23320() - bot.method_23320();
         double dz = nearest.method_23321() - bot.method_23321();
         double horiz = Math.sqrt(dx * dx + dz * dz);
         float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
         float pitch = (float)(-Math.toDegrees(Math.atan2(dy, horiz)));
         bot.method_36456(yaw);
         bot.method_36457(pitch);
         bot.field_5982 = yaw;
         bot.field_6004 = pitch;
         bot.method_5847(yaw);
         bot.method_5636(yaw);
      }
   }

   private static final class BotResolution {
      private final Map<String, class_3222> tagged = new HashMap<>();
      private final Map<String, class_3222> untagged = new HashMap<>();
      private static final Map<String, String> TRACKED_KEYS = new HashMap<>();

      BotResolution(MinecraftServer server) {
         boolean anyNicked = NickManager.anyNicked();

         for (class_3222 p : server.method_3760().method_14571()) {
            boolean isTagged = McCompat.tags(p).contains("vexbot");
            boolean isBot = p instanceof BotPlayer || isTagged;
            if (isBot) {
               GameProfile profile = p.method_7334();
               String profileName = profile != null ? profile.name() : null;
               String entityName = p.method_5820().strip();
               if (profileName != null) {
                  this.putKey(profileName.toLowerCase(Locale.ROOT), p, isTagged);
               }

               if (!entityName.equals(profileName)) {
                  this.putKey(entityName.toLowerCase(Locale.ROOT), p, isTagged);
               }

               if (anyNicked) {
                  String realName = NickManager.realName(p).strip();
                  if (!realName.equalsIgnoreCase(entityName)) {
                     this.putKey(realName.toLowerCase(Locale.ROOT), p, isTagged);
                  }
               }
            }
         }
      }

      private void putKey(String key, class_3222 p, boolean isTagged) {
         if (isTagged) {
            this.tagged.put(key, p);
         } else {
            this.untagged.putIfAbsent(key, p);
         }
      }

      class_3222 resolve(String trackedName) {
         if (trackedName != null && !trackedName.isBlank()) {
            String key = trackedKey(trackedName);
            class_3222 t = this.tagged.get(key);
            return t != null ? t : this.untagged.get(key);
         } else {
            return null;
         }
      }

      private static String trackedKey(String trackedName) {
         String key = TRACKED_KEYS.get(trackedName);
         if (key == null) {
            key = trackedName.strip().toLowerCase(Locale.ROOT);
            if (TRACKED_KEYS.size() >= 4096) {
               TRACKED_KEYS.clear();
            }

            TRACKED_KEYS.put(trackedName, key);
         }

         return key;
      }
   }

   private static final class FollowGroup {
      final List<String> names;
      class_3222[] hits;
      GameProfile[] profiles;
      int build = -1;

      FollowGroup(List<String> names) {
         this.names = names;
      }
   }

   public record LookOrder(String entityName, class_243 point, Float yaw, Float pitch) {
      public static BotManager.LookOrder entity(String name) {
         return new BotManager.LookOrder(name, null, null, null);
      }

      public static BotManager.LookOrder point(class_243 p) {
         return new BotManager.LookOrder(null, p, null, null);
      }

      public static BotManager.LookOrder angle(Float y, Float p) {
         return new BotManager.LookOrder(null, null, y, p);
      }

      public boolean isAngle() {
         return this.entityName == null && this.point == null;
      }

      public String describe() {
         if (this.entityName != null) {
            return this.entityName;
         } else if (this.point != null) {
            return String.format(Locale.ROOT, "%.1f %.1f %.1f", this.point.field_1352, this.point.field_1351, this.point.field_1350);
         } else {
            StringBuilder sb = new StringBuilder();
            if (this.yaw != null) {
               sb.append("yaw ").append(Math.round(this.yaw));
            }

            if (this.pitch != null) {
               sb.append(sb.length() > 0 ? ", " : "").append("pitch ").append(Math.round(this.pitch));
            }

            return sb.length() == 0 ? "nothing" : sb.toString();
         }
      }
   }

   private record Placement(String name, Object token, Runnable run) {
   }

   private record TrackedIndex(int version, Map<String, String> byKey, boolean usable) {
   }
}
