package vexbot;

import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import vexbot.bot.loadout.RandomGearConfig;
import vexbot.settings.TechniqueConfig;

public final class BotSettings {
   public static volatile boolean equipArmor = true;
   public static volatile boolean usePotions = true;
   public static volatile boolean revengeMode = true;
   public static volatile boolean retreat = false;
   public static volatile boolean useCobwebs = true;
   public static volatile vexbot.BotSettings.BunnyHopMode bunnyHopMode = vexbot.BotSettings.BunnyHopMode.ON;
   public static volatile boolean autoTarget = false;
   public static volatile boolean targetPlayers = true;
   public static volatile boolean targetBots = false;
   public static volatile boolean targetMobs = false;
   public static volatile vexbot.BotSettings.Difficulty difficulty = vexbot.BotSettings.Difficulty.PERFECT;
   public static volatile vexbot.DifficultyParams difficultyParams = vexbot.DifficultyParams.forPreset(vexbot.BotSettings.Difficulty.PERFECT);
   public static final Map<String, vexbot.DifficultyParams> botDifficulties = new ConcurrentHashMap<>();
   public static volatile boolean ffaRandomDifficulties = false;
   public static volatile vexbot.BotSettings.CartDoctrine cartDoctrine = vexbot.BotSettings.CartDoctrine.RELENTLESS;
   public static volatile boolean useCarting = true;
   public static final double VANILLA_ATTACK_RANGE = 3.0;
   public static volatile double attackRange = 3.0;
   public static volatile boolean statsEnabled = true;
   public static volatile vexbot.BotSettings.BridgeMode bridgeMode = vexbot.BotSettings.BridgeMode.NINJA;
   public static volatile vexbot.BotSettings.GameLogs gameLogs = vexbot.BotSettings.GameLogs.BRIEF;
   public static volatile vexbot.BotSettings.CartMode cartMode = vexbot.BotSettings.CartMode.SMART;
   public static volatile boolean ignoreCreative = true;
   public static volatile boolean openDoors = true;
   public static volatile boolean wanderWhenIdle = false;
   public static volatile boolean useEnderPearl = false;
   public static volatile boolean botDontLeave = false;
   public static volatile boolean pearlChasing = true;
   public static volatile boolean botLeaveOnDeath = true;
   public static volatile boolean chorusEscape = true;
   public static volatile boolean fireEscape = false;
   public static volatile boolean enderChestRegear = true;
   public static volatile String namePool = "";
   public static volatile boolean shulkerSteal = true;
   public static volatile boolean shulkerRegear = true;
   public static volatile boolean showTags = false;
   public static volatile boolean spreadOut = false;
   public static volatile TechniqueConfig techniques = new TechniqueConfig();
   public static volatile boolean webEscape = true;
   public static volatile boolean waterBucketClutch = true;
   public static volatile boolean useBows = true;
   public static volatile boolean hitWeb = false;
   public static volatile boolean panicWeb = false;
   public static volatile boolean voiceLines = false;
   public static volatile int voiceLineDistance = 48;
   public static volatile int voiceLineVolume = 100;
   public static volatile boolean riptideChase = true;
   public static volatile boolean vexNav = true;
   public static volatile boolean pickupLoot = true;
   public static volatile double buildUpMinHeight = 4.0;
   public static volatile int botPing = 0;
   public static volatile boolean doBlockExplosion = true;
   public static volatile boolean speedNoJump = true;
   public static volatile boolean maceTotem = true;
   public static volatile boolean chaseSpread = true;
   public static volatile boolean placeBlocksMoving = false;
   public static volatile boolean botAdvancements = false;
   public static volatile boolean botLocatorBar = false;
   public static volatile boolean lagMinimizer = true;
   public static volatile boolean botSpawnMobs = true;
   public static volatile boolean witherDeathEffect = false;
   public static volatile int botSimulationDistance = 4;
   public static volatile int spawnsPerTick = 0;
   public static volatile double lootPackRadius = 100.0;
   public static volatile vexbot.BotSettings.HealingMode healingMode = vexbot.BotSettings.HealingMode.ADVANCED;
   public static volatile vexbot.BotSettings.OffhandPreference offhandPreference = vexbot.BotSettings.OffhandPreference.AUTO;
   public static volatile double offhandTotemHearts = 4.0;
   public static volatile boolean strafeInCombo = true;
   public static volatile String spawnAreaDim = null;
   public static volatile double spawnAreaX1;
   public static volatile double spawnAreaY1;
   public static volatile double spawnAreaZ1;
   public static volatile double spawnAreaX2;
   public static volatile double spawnAreaY2;
   public static volatile double spawnAreaZ2;
   public static volatile boolean useOrbitalStrike = false;
   private static final Map<String, vexbot.BotSettings.PlayStyle> adaptiveResolved = new ConcurrentHashMap<>();
   public static final Map<vexbot.BotSettings.PlayStyle, Integer> playStyleChances = new ConcurrentHashMap<>(
      Map.of(
         vexbot.BotSettings.PlayStyle.DEFAULT,
         25,
         vexbot.BotSettings.PlayStyle.SAFE,
         15,
         vexbot.BotSettings.PlayStyle.DEFENSIVE,
         15,
         vexbot.BotSettings.PlayStyle.BALANCED,
         20,
         vexbot.BotSettings.PlayStyle.AGGRESSIVE,
         25,
         vexbot.BotSettings.PlayStyle.ADAPTIVE,
         0
      )
   );
   public static final Map<String, vexbot.BotSettings.PlayStyle> playStyles = new ConcurrentHashMap<>();
   private static final Map<String, vexbot.BotSettings.PlayStyle> playStylesNorm = new ConcurrentHashMap<>();
   public static volatile double retreatHealthHearts = 4.0;
   public static volatile boolean useScaffolding = false;
   public static volatile boolean kitPotionDoSplash = false;
   public static volatile boolean gotoMining = true;
   public static volatile boolean advancedSpawn = false;
   public static volatile boolean silentCommands = false;
   public static volatile boolean nullPortalJoinTeam = true;
   public static volatile String nameTagColour = "none";
   public static volatile String nullPortalTeam = "null";
   public static volatile boolean nullPortalBreakAfterSpawn = false;
   public static volatile boolean nullPortalSkin = true;
   public static volatile double nullPortalJamatopChance = 0.9;
   public static volatile double nullPortalCommanderChance = 4.0;
   public static volatile double nullPortalSpecialChance = 15.0;
   public static volatile String nullPortalCommanderKit = "";
   public static volatile String nullPortalSpecialKit = "";
   public static volatile String nullPortalLeader = "jamatop";
   public static volatile String nullPortalSpokeKit = "";
   public static volatile boolean riptideAnywhere = false;
   public static volatile boolean useElytraMace = true;
   public static volatile boolean useElytraSpear = true;
   public static volatile boolean useSpearDash = true;
   public static volatile boolean useStunSlam = true;
   public static volatile boolean useWebDrain = true;
   public static volatile int webDrainChance = 100;
   public static volatile int jumpResetChance = 50;
   public static volatile int counterStunChance = 30;
   public static RandomGearConfig randomGearConfig = new RandomGearConfig();
   public static RandomGearConfig randomChestLootConfig = new RandomGearConfig();
   public static volatile boolean shieldOnMaceDive = true;
   public static volatile boolean fastShieldCooldown = false;
   public static volatile double shieldCooldown = -1.0;
   public static volatile boolean usePearlCatch = true;
   public static volatile boolean elytraGlide = true;
   public static volatile boolean movementFrozen = false;

   private BotSettings() {
   }

   public static vexbot.DifficultyParams botDifficultyFor(String botName) {
      return botName == null ? null : botDifficulties.get(botName);
   }

   public static float getAccuracy() {
      return (float)difficultyParams.accuracy;
   }

   public static boolean roll() {
      return Math.random() < getAccuracy();
   }

   public static float getClutchAccuracy() {
      return (float)difficultyParams.clutchAccuracy;
   }

   public static boolean rollClutch() {
      return Math.random() < getClutchAccuracy();
   }

   public static vexbot.BotSettings.PlayStyle adaptiveResolvedFor(String botName) {
      return botName == null ? vexbot.BotSettings.PlayStyle.DEFAULT : adaptiveResolved.getOrDefault(botName, vexbot.BotSettings.PlayStyle.DEFAULT);
   }

   public static void setAdaptiveResolved(String botName, vexbot.BotSettings.PlayStyle style) {
      if (botName != null && style != null && style != vexbot.BotSettings.PlayStyle.ADAPTIVE) {
         vexbot.BotSettings.PlayStyle prev = adaptiveResolved.put(botName, style);
         if (prev != style) {
            vexbot.EffectiveSettings.invalidate();
         }
      }
   }

   public static vexbot.BotSettings.PlayStyle rollPlayStyle(Random rng) {
      int total = 0;

      for (int w : playStyleChances.values()) {
         total += Math.max(0, w);
      }

      if (total <= 0) {
         return null;
      } else {
         int roll = rng.nextInt(total);

         for (vexbot.BotSettings.PlayStyle st : vexbot.BotSettings.PlayStyle.values()) {
            int w = Math.max(0, playStyleChances.getOrDefault(st, 0));
            if (w != 0) {
               if (roll < w) {
                  return st;
               }

               roll -= w;
            }
         }

         return vexbot.BotSettings.PlayStyle.DEFAULT;
      }
   }

   public static vexbot.BotSettings.PlayStyle playStyleFor(String botName) {
      if (botName == null) {
         return vexbot.BotSettings.PlayStyle.DEFAULT;
      } else {
         vexbot.BotSettings.PlayStyle direct = playStyles.get(botName);
         if (direct != null) {
            return direct;
         } else {
            return playStylesNorm.isEmpty()
               ? vexbot.BotSettings.PlayStyle.DEFAULT
               : playStylesNorm.getOrDefault(botName.toLowerCase(Locale.ROOT), vexbot.BotSettings.PlayStyle.DEFAULT);
         }
      }
   }

   public static void setPlayStyle(String botName, vexbot.BotSettings.PlayStyle style) {
      if (botName != null && !botName.isBlank()) {
         playStyles.keySet().removeIf(k -> k.equalsIgnoreCase(botName));
         playStylesNorm.remove(botName.toLowerCase(Locale.ROOT));
         if (style != null && style != vexbot.BotSettings.PlayStyle.DEFAULT) {
            playStyles.put(botName, style);
            playStylesNorm.put(botName.toLowerCase(Locale.ROOT), style);
         }
      }
   }

   public static void reindexPlayStyles() {
      playStylesNorm.clear();

      for (Entry<String, vexbot.BotSettings.PlayStyle> e : playStyles.entrySet()) {
         playStylesNorm.put(e.getKey().toLowerCase(Locale.ROOT), e.getValue());
      }
   }

   public static enum BridgeMode {
      NINJA,
      GOD,
      MOONWALK;
   }

   public static enum BunnyHopMode {
      OFF,
      ON,
      SMART;
   }

   public static enum CartDoctrine {
      GUIDE,
      RELENTLESS;
   }

   public static enum CartMode {
      PRE_CART,
      PRE_RAIL,
      INSTA_CART,
      XBOW_CART,
      SMART;
   }

   public static enum Difficulty {
      EASY,
      MEDIUM,
      HARD,
      EXPERT,
      PERFECT;
   }

   public static enum GameLogs {
      DETAILED,
      BRIEF,
      SIMPLE;
   }

   public static enum HealingMode {
      ADVANCED,
      OLD;
   }

   public static enum OffhandPreference {
      AUTO,
      TOTEM,
      SHIELD;
   }

   public static enum PlayStyle {
      DEFAULT,
      SAFE,
      AGGRESSIVE,
      ADAPTIVE,
      DEFENSIVE,
      BALANCED;
   }
}
