package vexbot;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vexbot.bot.ai.FollowFormation;
import vexbot.bot.ai.RestockPlan;
import vexbot.perf.LagMinimizer;
import vexbot.settings.SettingsCli;
import vexbot.team.TeamManager;
import vexbot.team.TeamTactics;
import vexbot.team.TeamTargetBalancer;

public final class SettingsPersistence {
   private static boolean migratingEnderRegear = false;
   private static boolean migratingVexNav = false;
   private static boolean loadFailed = false;
   private static final Logger LOGGER = LoggerFactory.getLogger("VexBot-Settings");
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static int batchDepth = 0;
   private static boolean batchSaveDue = false;

   private SettingsPersistence() {
   }

   private static Path settingsFile(MinecraftServer server) {
      return server.method_3831().resolve("vexbot_settings.json");
   }

   public static void beginBatch() {
      batchDepth++;
   }

   public static void endBatch(MinecraftServer server) {
      if (batchDepth > 0 && --batchDepth <= 0 && batchSaveDue) {
         batchSaveDue = false;
         save(server);
      }
   }

   public static void save(MinecraftServer server) {
      if (batchDepth > 0) {
         batchSaveDue = true;
      } else if (loadFailed) {
         LOGGER.warn(
            "[VexBot] Settings not saved: {} failed to load this session (a copy was kept as .corrupt-*). Fix or remove it and restart.", settingsFile(server)
         );
      } else {
         JsonObject root = new JsonObject();
         root.add("global", saveGlobal());
         root.add("teams", saveTeams());
         Path file = settingsFile(server);
         Path tmp = file.resolveSibling(file.getFileName() + ".tmp");

         try {
            Files.writeString(tmp, GSON.toJson(root));

            try {
               Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException var5) {
               Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
         } catch (IOException var6) {
            LOGGER.error("[VexBot] Failed to save settings", var6);
         }
      }
   }

   private static JsonObject saveGlobal() {
      JsonObject g = new JsonObject();
      g.addProperty("equipArmor", vexbot.BotSettings.equipArmor);
      g.addProperty("usePotions", vexbot.BotSettings.usePotions);
      g.addProperty("revengeMode", vexbot.BotSettings.revengeMode);
      g.addProperty("retreat", vexbot.BotSettings.retreat);
      g.addProperty("useCobwebs", vexbot.BotSettings.useCobwebs);
      g.addProperty("bunnyHopMode", vexbot.BotSettings.bunnyHopMode.name());
      g.addProperty("autoTarget", vexbot.BotSettings.autoTarget);
      g.addProperty("targetPlayers", vexbot.BotSettings.targetPlayers);
      g.addProperty("targetBots", vexbot.BotSettings.targetBots);
      g.addProperty("targetMobs", vexbot.BotSettings.targetMobs);
      g.addProperty("difficulty", vexbot.BotSettings.difficulty.name());
      JsonObject gDiffParams = new JsonObject();
      vexbot.BotSettings.difficultyParams.writeTo(gDiffParams);
      g.add("difficultyParams", gDiffParams);
      JsonObject gTech = new JsonObject();
      vexbot.BotSettings.techniques.writeTo(gTech);
      g.add("techniques", gTech);
      JsonObject gRgc = new JsonObject();
      vexbot.BotSettings.randomGearConfig.writeTo(gRgc);
      g.add("randomGearConfig", gRgc);
      JsonObject gRcl = new JsonObject();
      vexbot.BotSettings.randomChestLootConfig.writeTo(gRcl);
      g.add("randomChestLootConfig", gRcl);
      g.addProperty("useCarting", vexbot.BotSettings.useCarting);
      g.addProperty("bridgeMode", vexbot.BotSettings.bridgeMode.name());
      g.addProperty("attackRange", vexbot.BotSettings.attackRange);
      g.addProperty("statsOn", vexbot.BotSettings.statsEnabled);
      JsonObject psChances = new JsonObject();
      vexbot.BotSettings.playStyleChances.forEach((k, v) -> psChances.addProperty(k.name(), v));
      g.add("playStyleChances", psChances);
      g.addProperty("cartMode", vexbot.BotSettings.cartMode.name());
      g.addProperty("wanderWhenIdle", vexbot.BotSettings.wanderWhenIdle);
      g.addProperty("ignoreCreative", vexbot.BotSettings.ignoreCreative);
      g.addProperty("useEnderPearl", vexbot.BotSettings.useEnderPearl);
      g.addProperty("botDontLeave", vexbot.BotSettings.botDontLeave);
      g.addProperty("botAdvancements", vexbot.BotSettings.botAdvancements);
      g.addProperty("botLocatorBar", vexbot.BotSettings.botLocatorBar);
      g.addProperty("lagMinimizer", vexbot.BotSettings.lagMinimizer);
      g.addProperty("botSpawnMobs", vexbot.BotSettings.botSpawnMobs);
      g.addProperty("witherDeathEffect", vexbot.BotSettings.witherDeathEffect);
      g.addProperty("botSimulationDistance", vexbot.BotSettings.botSimulationDistance);
      g.addProperty("spawnsPerTick", vexbot.BotSettings.spawnsPerTick);
      g.addProperty("pearlChasing", vexbot.BotSettings.pearlChasing);
      g.addProperty("botLeaveOnDeath", vexbot.BotSettings.botLeaveOnDeath);
      g.addProperty("useScaffolding", vexbot.BotSettings.useScaffolding);
      g.addProperty("chorusEscape", vexbot.BotSettings.chorusEscape);
      g.addProperty("fireEscape", vexbot.BotSettings.fireEscape);
      g.addProperty("shulkerSteal", vexbot.BotSettings.shulkerSteal);
      g.addProperty("gameLogs", vexbot.BotSettings.gameLogs.name());
      g.addProperty("namePool", vexbot.BotSettings.namePool);
      g.addProperty("nullPortalJamatopChance", vexbot.BotSettings.nullPortalJamatopChance);
      g.addProperty("nullPortalCommanderChance", vexbot.BotSettings.nullPortalCommanderChance);
      g.addProperty("nullPortalSpecialChance", vexbot.BotSettings.nullPortalSpecialChance);
      g.addProperty("nullPortalCommanderKit", vexbot.BotSettings.nullPortalCommanderKit);
      g.addProperty("nullPortalSpecialKit", vexbot.BotSettings.nullPortalSpecialKit);
      g.addProperty("nullPortalLeader", vexbot.BotSettings.nullPortalLeader);
      g.addProperty("nullPortalSpokeKit", vexbot.BotSettings.nullPortalSpokeKit);
      g.addProperty("nullPortalKitsV", 2);
      g.addProperty("spreadout", vexbot.BotSettings.spreadOut);
      g.addProperty("showtags", vexbot.BotSettings.showTags);
      g.addProperty("shulkerregear", vexbot.BotSettings.shulkerRegear);
      g.addProperty("enderchestregear", vexbot.BotSettings.enderChestRegear);
      g.addProperty("enderChestRegearDefaultedOn", true);
      g.addProperty("vexNavDefaultedOn", true);
      g.addProperty("webEscape", vexbot.BotSettings.webEscape);
      g.addProperty("waterBucketClutch", vexbot.BotSettings.waterBucketClutch);
      g.addProperty("hitWeb", vexbot.BotSettings.hitWeb);
      g.addProperty("panicWeb", vexbot.BotSettings.panicWeb);
      g.addProperty("voiceLines", vexbot.BotSettings.voiceLines);
      g.addProperty("voiceLineDistance", vexbot.BotSettings.voiceLineDistance);
      g.addProperty("voiceLineVolume", vexbot.BotSettings.voiceLineVolume);
      g.addProperty("riptideChase", vexbot.BotSettings.riptideChase);
      g.addProperty("vexNav", vexbot.BotSettings.vexNav);
      g.addProperty("pickupLoot", vexbot.BotSettings.pickupLoot);
      g.addProperty("buildUpMinHeight", vexbot.BotSettings.buildUpMinHeight);
      g.addProperty("botPing", vexbot.BotSettings.botPing);
      g.addProperty("doBlockExplosion", vexbot.BotSettings.doBlockExplosion);
      g.addProperty("speedNoJump", vexbot.BotSettings.speedNoJump);
      g.addProperty("maceTotem", vexbot.BotSettings.maceTotem);
      g.addProperty("chaseSpread", vexbot.BotSettings.chaseSpread);
      g.addProperty("placeBlocksMoving", vexbot.BotSettings.placeBlocksMoving);
      g.addProperty("lootPackRadius", vexbot.BotSettings.lootPackRadius);
      g.addProperty("healingMode", vexbot.BotSettings.healingMode.name());
      g.addProperty("offhandPreference", vexbot.BotSettings.offhandPreference.name());
      g.addProperty("offhandTotemHearts", vexbot.BotSettings.offhandTotemHearts);
      g.addProperty("strafeInCombo", vexbot.BotSettings.strafeInCombo);
      JsonObject plan = new JsonObject();
      RestockPlan.view(null).forEach(plan::addProperty);
      g.add("restockPlan", plan);
      g.addProperty("cartDoctrine", vexbot.BotSettings.cartDoctrine.name());
      if (vexbot.BotSettings.spawnAreaDim != null) {
         g.addProperty("spawnAreaDim", vexbot.BotSettings.spawnAreaDim);
         g.addProperty("spawnAreaX1", vexbot.BotSettings.spawnAreaX1);
         g.addProperty("spawnAreaY1", vexbot.BotSettings.spawnAreaY1);
         g.addProperty("spawnAreaZ1", vexbot.BotSettings.spawnAreaZ1);
         g.addProperty("spawnAreaX2", vexbot.BotSettings.spawnAreaX2);
         g.addProperty("spawnAreaY2", vexbot.BotSettings.spawnAreaY2);
         g.addProperty("spawnAreaZ2", vexbot.BotSettings.spawnAreaZ2);
      }

      g.addProperty("useBows", vexbot.BotSettings.useBows);
      g.addProperty("useOrbitalStrike", vexbot.BotSettings.useOrbitalStrike);
      JsonObject styles = new JsonObject();

      for (Entry<String, vexbot.BotSettings.PlayStyle> e : vexbot.BotSettings.playStyles.entrySet()) {
         styles.addProperty(e.getKey(), e.getValue().name());
      }

      g.add("playStyles", styles);
      JsonObject botDiff = new JsonObject();
      vexbot.BotSettings.botDifficulties.forEach((name, params) -> {
         JsonObject one = new JsonObject();
         params.writeTo(one);
         botDiff.add(name, one);
      });
      g.add("botDifficulties", botDiff);
      g.addProperty("retreatHealthHearts", vexbot.BotSettings.retreatHealthHearts);
      g.addProperty("kitPotionDoSplash", vexbot.BotSettings.kitPotionDoSplash);
      g.addProperty("gotoMining", vexbot.BotSettings.gotoMining);
      g.addProperty("advancedSpawn", vexbot.BotSettings.advancedSpawn);
      g.addProperty("silentCommands", vexbot.BotSettings.silentCommands);
      g.addProperty("ffaRandomDifficulties", vexbot.BotSettings.ffaRandomDifficulties);
      g.addProperty("nullPortalJoinTeam", vexbot.BotSettings.nullPortalJoinTeam);
      g.addProperty("nameTagColour", vexbot.BotSettings.nameTagColour);
      g.addProperty("nullPortalTeam", vexbot.BotSettings.nullPortalTeam);
      g.addProperty("nullPortalBreakAfterSpawn", vexbot.BotSettings.nullPortalBreakAfterSpawn);
      g.addProperty("nullPortalSkin", vexbot.BotSettings.nullPortalSkin);
      g.addProperty("riptideAnywhere", vexbot.BotSettings.riptideAnywhere);
      g.addProperty("useElytraMace", vexbot.BotSettings.useElytraMace);
      g.addProperty("useElytraSpear", vexbot.BotSettings.useElytraSpear);
      g.addProperty("fastShieldCooldown", vexbot.BotSettings.fastShieldCooldown);
      g.addProperty("shieldCooldown", vexbot.BotSettings.shieldCooldown);
      g.addProperty("useSpearDash", vexbot.BotSettings.useSpearDash);
      g.addProperty("useStunSlam", vexbot.BotSettings.useStunSlam);
      g.addProperty("useWebDrain", vexbot.BotSettings.useWebDrain);
      g.addProperty("webDrainChance", vexbot.BotSettings.webDrainChance);
      g.addProperty("jumpResetChance", vexbot.BotSettings.jumpResetChance);
      g.addProperty("counterStunChance", vexbot.BotSettings.counterStunChance);
      g.addProperty("shieldOnMaceDive", vexbot.BotSettings.shieldOnMaceDive);
      g.addProperty("usePearlCatch", vexbot.BotSettings.usePearlCatch);
      g.addProperty("elytraGlide", vexbot.BotSettings.elytraGlide);
      return g;
   }

   private static JsonObject saveTeams() {
      JsonObject teams = new JsonObject();

      for (TeamManager.BotTeam t : TeamManager.allTeams()) {
         JsonObject tj = new JsonObject();
         tj.add("bots", GSON.toJsonTree(t.getBotNames()));
         tj.add("players", GSON.toJsonTree(t.getPlayerNames()));
         tj.addProperty("mode", t.getMode().name());
         tj.add("targets", GSON.toJsonTree(t.getTargetNames()));
         tj.add("targetTeams", GSON.toJsonTree(t.getTargetTeamNames()));
         tj.add("allies", GSON.toJsonTree(t.getAllies()));
         tj.addProperty("revengeMode", t.revengeMode);
         tj.addProperty("nameTagColour", t.nameTagColour);
         tj.addProperty("teamSkin", t.teamSkin);
         tj.addProperty("namePool", t.namePool);
         tj.addProperty("equipArmor", t.equipArmor);
         tj.addProperty("usePotions", t.usePotions);
         tj.addProperty("retreat", t.retreat);
         tj.addProperty("useCobwebs", t.useCobwebs);
         tj.addProperty("bunnyHopMode", t.bunnyHopMode.name());
         tj.addProperty("autoTarget", t.autoTarget);
         tj.addProperty("targetPlayers", t.targetPlayers);
         tj.addProperty("targetBots", t.targetBots);
         tj.addProperty("targetMobs", t.targetMobs);
         tj.addProperty("difficulty", t.difficulty.name());
         JsonObject tDiffParams = new JsonObject();
         t.difficultyParams.writeTo(tDiffParams);
         tj.add("difficultyParams", tDiffParams);
         JsonObject tTech = new JsonObject();
         t.techniques.writeTo(tTech);
         tj.add("techniques", tTech);
         JsonObject tRgc = new JsonObject();
         t.randomGearConfig.writeTo(tRgc);
         tj.add("randomGearConfig", tRgc);
         tj.addProperty("useCarting", t.useCarting);
         tj.addProperty("bridgeMode", t.bridgeMode.name());
         tj.addProperty("attackRange", t.attackRange);
         tj.addProperty("cartMode", t.cartMode.name());
         tj.addProperty("ignoreCreative", t.ignoreCreative);
         tj.addProperty("useEnderPearl", t.useEnderPearl);
         tj.addProperty("pearlChasing", t.pearlChasing);
         tj.addProperty("botLeaveOnDeath", t.botLeaveOnDeath);
         tj.addProperty("useScaffolding", t.useScaffolding);
         tj.addProperty("chorusEscape", t.chorusEscape);
         tj.addProperty("fireEscape", t.fireEscape);
         tj.addProperty("shulkerSteal", t.shulkerSteal);
         tj.addProperty("spreadOut", t.spreadOut);
         tj.addProperty("shulkerRegear", t.shulkerRegear);
         tj.addProperty("enderChestRegear", t.enderChestRegear);
         tj.addProperty("webEscape", t.webEscape);
         tj.addProperty("waterBucketClutch", t.waterBucketClutch);
         tj.addProperty("hitWeb", t.hitWeb);
         tj.addProperty("panicWeb", t.panicWeb);
         tj.addProperty("voiceLines", t.voiceLines);
         tj.addProperty("riptideChase", t.riptideChase);
         tj.addProperty("vexNav", t.vexNav);
         tj.addProperty("pickupLoot", t.pickupLoot);
         tj.addProperty("buildUpMinHeight", t.buildUpMinHeight);
         tj.addProperty("botPing", t.botPing);
         tj.addProperty("doBlockExplosion", t.doBlockExplosion);
         tj.addProperty("speedNoJump", t.speedNoJump);
         tj.addProperty("maceTotem", t.maceTotem);
         tj.addProperty("chaseSpread", t.chaseSpread);
         tj.addProperty("placeBlocksMoving", t.placeBlocksMoving);
         tj.addProperty("lootPackRadius", t.lootPackRadius);
         tj.addProperty("healingMode", t.healingMode.name());
         tj.addProperty("offhandPreference", t.offhandPreference.name());
         tj.addProperty("offhandTotemHearts", t.offhandTotemHearts);
         tj.addProperty("strafeInCombo", t.strafeInCombo);
         JsonObject tplan = new JsonObject();
         RestockPlan.view(t.getName()).forEach(tplan::addProperty);
         tj.add("restockPlan", tplan);
         tj.addProperty("cartDoctrine", t.cartDoctrine.name());
         JsonObject tac = new JsonObject();
         tac.addProperty("formation", t.tactics.formation.name());
         tac.addProperty("formationSize", t.tactics.formationSize);
         tac.addProperty("spacing", t.tactics.spacing);
         tac.addProperty("spacingMigrated", true);
         tac.addProperty("movementSpeed", t.tactics.movementSpeed);
         tac.addProperty("boss", t.tactics.boss);
         tac.addProperty("protectBoss", t.tactics.protectBoss);
         tac.addProperty("focusBossTarget", t.tactics.focusBossTarget);
         tac.addProperty("followBoss", t.tactics.followBoss);
         tac.addProperty("maintainFormation", t.tactics.maintainFormation);
         tac.addProperty("retreatWhenLow", t.tactics.retreatWhenLow);
         tac.addProperty("shieldBehaviour", t.tactics.shieldBehaviour.name());
         tac.addProperty("rangedPositioning", t.tactics.rangedPositioning.name());
         tac.addProperty("targetPriority", t.tactics.targetPriority.name());
         tac.addProperty("regroupDistance", t.tactics.regroupDistance);
         tac.addProperty("maxDistanceFromBoss", t.tactics.maxDistanceFromBoss);
         tac.addProperty("hornPlayer", t.tactics.hornPlayer);
         tac.addProperty("hornType", t.tactics.hornType);
         tac.addProperty("hornFormation", t.tactics.hornFormation.name());
         tj.add("tactics", tac);
         tj.addProperty("useBows", t.useBows);
         tj.addProperty("useOrbitalStrike", t.useOrbitalStrike);
         tj.addProperty("retreatHealthHearts", t.retreatHealthHearts);
         tj.addProperty("wanderWhenIdle", t.wanderWhenIdle);
         tj.addProperty("riptideAnywhere", t.riptideAnywhere);
         tj.addProperty("useElytraMace", t.useElytraMace);
         tj.addProperty("useElytraSpear", t.useElytraSpear);
         tj.addProperty("fastShieldCooldown", t.fastShieldCooldown);
         tj.addProperty("shieldCooldown", t.shieldCooldown);
         tj.addProperty("useSpearDash", t.useSpearDash);
         tj.addProperty("useStunSlam", t.useStunSlam);
         tj.addProperty("useWebDrain", t.useWebDrain);
         tj.addProperty("webDrainChance", t.webDrainChance);
         tj.addProperty("jumpResetChance", t.jumpResetChance);
         tj.addProperty("counterStunChance", t.counterStunChance);
         tj.addProperty("shieldOnMaceDive", t.shieldOnMaceDive);
         tj.addProperty("usePearlCatch", t.usePearlCatch);
         tj.addProperty("elytraGlide", t.elytraGlide);
         tj.add("overridden", GSON.toJsonTree(t.overriddenSettings.stream().sorted().toList()));
         teams.add(t.getName(), tj);
      }

      return teams;
   }

   public static void load(MinecraftServer server) {
      loadFailed = false;
      Path file = settingsFile(server);
      if (Files.exists(file)) {
         try {
            JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            if (root.has("global")) {
               loadGlobal(root.getAsJsonObject("global"));
            }

            if (root.has("teams")) {
               loadTeams(root.getAsJsonObject("teams"));
            }

            TeamManager.setRebalanceServer(server);
            TeamTargetBalancer.rebalanceAll(server);
            LOGGER.info("[VexBot] Settings loaded from {}", file);
         } catch (RuntimeException | IOException var5) {
            LOGGER.error("[VexBot] Failed to load settings from {}", file, var5);
            loadFailed = true;

            try {
               Path backup = file.resolveSibling(file.getFileName() + ".corrupt-" + System.currentTimeMillis());
               Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
               LOGGER.error("[VexBot] Copied the unreadable settings file to {}", backup);
            } catch (IOException var4) {
               LOGGER.error("[VexBot] Could not back up {}", file, var4);
            }
         }
      }
   }

   private static void loadGlobal(JsonObject g) {
      vexbot.BotSettings.equipArmor = bool(g, "equipArmor", vexbot.BotSettings.equipArmor);
      vexbot.BotSettings.usePotions = bool(g, "usePotions", vexbot.BotSettings.usePotions);
      vexbot.BotSettings.revengeMode = bool(g, "revengeMode", vexbot.BotSettings.revengeMode);
      vexbot.BotSettings.retreat = bool(g, "retreat", vexbot.BotSettings.retreat);
      vexbot.BotSettings.useCobwebs = bool(g, "useCobwebs", vexbot.BotSettings.useCobwebs);
      vexbot.BotSettings.bunnyHopMode = enumVal(g, "bunnyHopMode", vexbot.BotSettings.BunnyHopMode.class, vexbot.BotSettings.bunnyHopMode);
      vexbot.BotSettings.autoTarget = bool(g, "autoTarget", vexbot.BotSettings.autoTarget);
      vexbot.BotSettings.targetPlayers = bool(g, "targetPlayers", vexbot.BotSettings.targetPlayers);
      vexbot.BotSettings.targetBots = bool(g, "targetBots", vexbot.BotSettings.targetBots);
      vexbot.BotSettings.targetMobs = bool(g, "targetMobs", vexbot.BotSettings.targetMobs);
      vexbot.BotSettings.difficulty = enumVal(g, "difficulty", vexbot.BotSettings.Difficulty.class, vexbot.BotSettings.difficulty);
      vexbot.BotSettings.difficultyParams = vexbot.DifficultyParams.forPreset(vexbot.BotSettings.difficulty);
      if (g.has("difficultyParams") && g.get("difficultyParams").isJsonObject()) {
         vexbot.BotSettings.difficultyParams.readFrom(g.getAsJsonObject("difficultyParams"));
      }

      vexbot.BotSettings.techniques.spearDash = bool(g, "useSpearDash", vexbot.BotSettings.techniques.spearDash);
      vexbot.BotSettings.techniques.stunSlam = bool(g, "useStunSlam", vexbot.BotSettings.techniques.stunSlam);
      vexbot.BotSettings.techniques.pearlCatch = bool(g, "usePearlCatch", vexbot.BotSettings.techniques.pearlCatch);
      vexbot.BotSettings.techniques.pearlCatchGlide = bool(g, "elytraGlide", vexbot.BotSettings.techniques.pearlCatchGlide);
      if (g.has("techniques") && g.get("techniques").isJsonObject()) {
         vexbot.BotSettings.techniques.readFrom(g.getAsJsonObject("techniques"));
      }

      if (g.has("randomGearConfig") && g.get("randomGearConfig").isJsonObject()) {
         vexbot.BotSettings.randomGearConfig.readFrom(g.getAsJsonObject("randomGearConfig"));
      }

      if (g.has("randomChestLootConfig") && g.get("randomChestLootConfig").isJsonObject()) {
         vexbot.BotSettings.randomChestLootConfig.readFrom(g.getAsJsonObject("randomChestLootConfig"));
      }

      if (g.has("stunSlamChance")) {
         vexbot.BotSettings.difficultyParams.stunSlamChance = percent(g, "stunSlamChance", vexbot.BotSettings.difficultyParams.stunSlamChance);
      }

      vexbot.BotSettings.useCarting = bool(g, "useCarting", vexbot.BotSettings.useCarting);
      vexbot.BotSettings.bridgeMode = enumVal(g, "bridgeMode", vexbot.BotSettings.BridgeMode.class, vexbot.BotSettings.bridgeMode);
      if (g.has("attackRange")) {
         vexbot.BotSettings.attackRange = g.get("attackRange").getAsDouble();
      }

      vexbot.BotSettings.statsEnabled = bool(g, "statsOn", vexbot.BotSettings.statsEnabled);
      if (g.has("playStyleChances") && g.get("playStyleChances").isJsonObject()) {
         JsonObject psc = g.getAsJsonObject("playStyleChances");

         for (vexbot.BotSettings.PlayStyle st : vexbot.BotSettings.PlayStyle.values()) {
            if (psc.has(st.name())) {
               vexbot.BotSettings.playStyleChances.put(st, Math.max(0, psc.get(st.name()).getAsInt()));
            }
         }
      }

      vexbot.BotSettings.cartMode = enumVal(g, "cartMode", vexbot.BotSettings.CartMode.class, vexbot.BotSettings.cartMode);
      vexbot.BotSettings.wanderWhenIdle = bool(g, "wanderWhenIdle", vexbot.BotSettings.wanderWhenIdle);
      vexbot.BotSettings.ignoreCreative = bool(g, "ignoreCreative", vexbot.BotSettings.ignoreCreative);
      vexbot.BotSettings.useEnderPearl = bool(g, "useEnderPearl", vexbot.BotSettings.useEnderPearl);
      vexbot.BotSettings.botDontLeave = bool(g, "botDontLeave", vexbot.BotSettings.botDontLeave);
      vexbot.BotSettings.botAdvancements = bool(g, "botAdvancements", vexbot.BotSettings.botAdvancements);
      vexbot.BotSettings.botLocatorBar = bool(g, "botLocatorBar", vexbot.BotSettings.botLocatorBar);
      vexbot.BotSettings.lagMinimizer = bool(g, "lagMinimizer", vexbot.BotSettings.lagMinimizer) || !LagMinimizer.CAN_TURN_OFF;
      vexbot.BotSettings.botSpawnMobs = bool(g, "botSpawnMobs", vexbot.BotSettings.botSpawnMobs);
      vexbot.BotSettings.witherDeathEffect = bool(g, "witherDeathEffect", vexbot.BotSettings.witherDeathEffect);
      vexbot.BotSettings.botSimulationDistance = g.has("botSimulationDistance")
         ? Math.clamp((long)g.get("botSimulationDistance").getAsInt(), 0, 32)
         : vexbot.BotSettings.botSimulationDistance;
      vexbot.BotSettings.spawnsPerTick = g.has("spawnsPerTick") ? Math.clamp((long)g.get("spawnsPerTick").getAsInt(), 0, 20) : vexbot.BotSettings.spawnsPerTick;
      vexbot.BotSettings.pearlChasing = bool(g, "pearlChasing", vexbot.BotSettings.pearlChasing);
      vexbot.BotSettings.botLeaveOnDeath = bool(g, "botLeaveOnDeath", vexbot.BotSettings.botLeaveOnDeath);
      vexbot.BotSettings.useScaffolding = bool(g, "useScaffolding", vexbot.BotSettings.useScaffolding);
      vexbot.BotSettings.chorusEscape = bool(g, "chorusEscape", vexbot.BotSettings.chorusEscape);
      vexbot.BotSettings.fireEscape = bool(g, "fireEscape", vexbot.BotSettings.fireEscape);
      vexbot.BotSettings.shulkerSteal = bool(g, "shulkerSteal", vexbot.BotSettings.shulkerSteal);
      vexbot.BotSettings.gameLogs = enumVal(g, "gameLogs", vexbot.BotSettings.GameLogs.class, vexbot.BotSettings.gameLogs);
      if (g.has("namePool")) {
         vexbot.BotSettings.namePool = g.get("namePool").getAsString();
      }

      vexbot.BotSettings.nullPortalJamatopChance = dbl(g, "nullPortalJamatopChance", vexbot.BotSettings.nullPortalJamatopChance);
      vexbot.BotSettings.nullPortalCommanderChance = dbl(g, "nullPortalCommanderChance", vexbot.BotSettings.nullPortalCommanderChance);
      vexbot.BotSettings.nullPortalSpecialChance = dbl(g, "nullPortalSpecialChance", vexbot.BotSettings.nullPortalSpecialChance);
      if (g.has("nullPortalCommanderKit")) {
         vexbot.BotSettings.nullPortalCommanderKit = g.get("nullPortalCommanderKit").getAsString();
      }

      if (g.has("nullPortalSpecialKit")) {
         vexbot.BotSettings.nullPortalSpecialKit = g.get("nullPortalSpecialKit").getAsString();
      }

      if (!g.has("nullPortalKitsV")) {
         vexbot.BotSettings.nullPortalCommanderKit = "";
         vexbot.BotSettings.nullPortalSpecialKit = "";
      }

      if (g.has("nullPortalLeader")) {
         String l = g.get("nullPortalLeader").getAsString();
         vexbot.BotSettings.nullPortalLeader = "spoke".equalsIgnoreCase(l) ? "spoke" : "jamatop";
      }

      if (g.has("nullPortalSpokeKit")) {
         vexbot.BotSettings.nullPortalSpokeKit = g.get("nullPortalSpokeKit").getAsString();
      }

      vexbot.BotSettings.spreadOut = bool(g, "spreadout", vexbot.BotSettings.spreadOut);
      vexbot.BotSettings.showTags = bool(g, "showtags", vexbot.BotSettings.showTags);
      vexbot.BotSettings.shulkerRegear = bool(g, "shulkerregear", vexbot.BotSettings.shulkerRegear);
      vexbot.BotSettings.enderChestRegear = bool(g, "enderchestregear", vexbot.BotSettings.enderChestRegear);
      migratingEnderRegear = !g.has("enderChestRegearDefaultedOn");
      if (migratingEnderRegear) {
         vexbot.BotSettings.enderChestRegear = true;
         vexbot.VexBot.LOGGER
            .info(
               "[VexBot] enderchestregear is now on by default — turning it on for this world (and its teams). Turn it off with /vexbot settings enderchestregear false."
            );
      }

      vexbot.BotSettings.webEscape = bool(g, "webEscape", vexbot.BotSettings.webEscape);
      vexbot.BotSettings.waterBucketClutch = bool(g, "waterBucketClutch", vexbot.BotSettings.waterBucketClutch);
      vexbot.BotSettings.hitWeb = bool(g, "hitWeb", vexbot.BotSettings.hitWeb);
      vexbot.BotSettings.panicWeb = bool(g, "panicWeb", vexbot.BotSettings.panicWeb);
      vexbot.BotSettings.voiceLines = bool(g, "voiceLines", vexbot.BotSettings.voiceLines);
      vexbot.BotSettings.voiceLineDistance = g.has("voiceLineDistance")
         ? Math.clamp((long)g.get("voiceLineDistance").getAsInt(), 4, 256)
         : vexbot.BotSettings.voiceLineDistance;
      vexbot.BotSettings.voiceLineVolume = g.has("voiceLineVolume")
         ? Math.clamp((long)g.get("voiceLineVolume").getAsInt(), 0, 100)
         : vexbot.BotSettings.voiceLineVolume;
      vexbot.BotSettings.riptideChase = bool(g, "riptideChase", vexbot.BotSettings.riptideChase);
      vexbot.BotSettings.vexNav = bool(g, "vexNav", vexbot.BotSettings.vexNav);
      migratingVexNav = !g.has("vexNavDefaultedOn");
      if (migratingVexNav && !vexbot.BotSettings.vexNav) {
         vexbot.BotSettings.vexNav = true;
         vexbot.VexBot.LOGGER
            .info(
               "[VexBot] vexnav pathfinding is now on by default — turning it on for this world (and its teams). Turn it off with /vexbot settings vexnav false."
            );
      }

      vexbot.BotSettings.pickupLoot = bool(g, "pickupLoot", vexbot.BotSettings.pickupLoot);
      vexbot.BotSettings.buildUpMinHeight = dbl(g, "buildUpMinHeight", vexbot.BotSettings.buildUpMinHeight);
      vexbot.BotSettings.botPing = (int)Math.max(0.0, Math.min(5000.0, dbl(g, "botPing", vexbot.BotSettings.botPing)));
      vexbot.BotSettings.doBlockExplosion = bool(g, "doBlockExplosion", vexbot.BotSettings.doBlockExplosion);
      vexbot.BotSettings.speedNoJump = bool(g, "speedNoJump", vexbot.BotSettings.speedNoJump);
      vexbot.BotSettings.maceTotem = bool(g, "maceTotem", vexbot.BotSettings.maceTotem);
      vexbot.BotSettings.chaseSpread = bool(g, "chaseSpread", vexbot.BotSettings.chaseSpread);
      vexbot.BotSettings.placeBlocksMoving = bool(g, "placeBlocksMoving", vexbot.BotSettings.placeBlocksMoving);
      vexbot.BotSettings.lootPackRadius = dbl(g, "lootPackRadius", vexbot.BotSettings.lootPackRadius);
      vexbot.BotSettings.healingMode = enumOr(g, "healingMode", vexbot.BotSettings.HealingMode.class, vexbot.BotSettings.healingMode);
      vexbot.BotSettings.offhandPreference = enumOr(g, "offhandPreference", vexbot.BotSettings.OffhandPreference.class, vexbot.BotSettings.offhandPreference);
      vexbot.BotSettings.offhandTotemHearts = dbl(g, "offhandTotemHearts", vexbot.BotSettings.offhandTotemHearts);
      vexbot.BotSettings.strafeInCombo = bool(g, "strafeInCombo", vexbot.BotSettings.strafeInCombo);
      loadRestockPlan(g, null);
      vexbot.BotSettings.cartDoctrine = enumOr(g, "cartDoctrine", vexbot.BotSettings.CartDoctrine.class, vexbot.BotSettings.cartDoctrine);
      vexbot.BotSettings.spawnAreaDim = g.has("spawnAreaDim") ? g.get("spawnAreaDim").getAsString() : null;
      if (vexbot.BotSettings.spawnAreaDim != null) {
         vexbot.BotSettings.spawnAreaX1 = dbl(g, "spawnAreaX1", 0.0);
         vexbot.BotSettings.spawnAreaY1 = dbl(g, "spawnAreaY1", 0.0);
         vexbot.BotSettings.spawnAreaZ1 = dbl(g, "spawnAreaZ1", 0.0);
         vexbot.BotSettings.spawnAreaX2 = dbl(g, "spawnAreaX2", 0.0);
         vexbot.BotSettings.spawnAreaY2 = dbl(g, "spawnAreaY2", 0.0);
         vexbot.BotSettings.spawnAreaZ2 = dbl(g, "spawnAreaZ2", 0.0);
      }

      vexbot.BotSettings.useBows = bool(g, "useBows", vexbot.BotSettings.useBows);
      vexbot.BotSettings.useOrbitalStrike = bool(g, "useOrbitalStrike", vexbot.BotSettings.useOrbitalStrike);
      vexbot.BotSettings.botDifficulties.clear();
      if (g.has("botDifficulties") && g.get("botDifficulties").isJsonObject()) {
         for (Entry<String, JsonElement> e : g.getAsJsonObject("botDifficulties").entrySet()) {
            if (e.getValue().isJsonObject()) {
               vexbot.DifficultyParams p = vexbot.BotSettings.difficultyParams.copy();
               p.readFrom(e.getValue().getAsJsonObject());
               vexbot.BotSettings.botDifficulties.put(e.getKey(), p);
            }
         }
      }

      vexbot.BotSettings.playStyles.clear();
      if (g.has("playStyles") && g.get("playStyles").isJsonObject()) {
         for (Entry<String, JsonElement> ex : g.getAsJsonObject("playStyles").entrySet()) {
            try {
               vexbot.BotSettings.playStyles.put(ex.getKey(), vexbot.BotSettings.PlayStyle.valueOf(ex.getValue().getAsString()));
            } catch (RuntimeException var6) {
            }
         }
      }

      vexbot.BotSettings.reindexPlayStyles();
      vexbot.BotSettings.retreatHealthHearts = dbl(g, "retreatHealthHearts", vexbot.BotSettings.retreatHealthHearts);
      vexbot.BotSettings.kitPotionDoSplash = bool(g, "kitPotionDoSplash", vexbot.BotSettings.kitPotionDoSplash);
      vexbot.BotSettings.gotoMining = bool(g, "gotoMining", vexbot.BotSettings.gotoMining);
      vexbot.BotSettings.advancedSpawn = bool(g, "advancedSpawn", vexbot.BotSettings.advancedSpawn);
      vexbot.BotSettings.silentCommands = bool(g, "silentCommands", vexbot.BotSettings.silentCommands);
      vexbot.BotSettings.ffaRandomDifficulties = bool(g, "ffaRandomDifficulties", vexbot.BotSettings.ffaRandomDifficulties);
      vexbot.BotSettings.nullPortalJoinTeam = bool(g, "nullPortalJoinTeam", vexbot.BotSettings.nullPortalJoinTeam);
      vexbot.BotSettings.nullPortalBreakAfterSpawn = bool(g, "nullPortalBreakAfterSpawn", vexbot.BotSettings.nullPortalBreakAfterSpawn);
      vexbot.BotSettings.nullPortalSkin = bool(g, "nullPortalSkin", vexbot.BotSettings.nullPortalSkin);
      if (g.has("nameTagColour") && !g.get("nameTagColour").getAsString().isBlank()) {
         vexbot.BotSettings.nameTagColour = g.get("nameTagColour").getAsString();
      }

      if (g.has("nullPortalTeam") && !g.get("nullPortalTeam").getAsString().isBlank()) {
         vexbot.BotSettings.nullPortalTeam = g.get("nullPortalTeam").getAsString();
      }

      vexbot.BotSettings.riptideAnywhere = bool(g, "riptideAnywhere", vexbot.BotSettings.riptideAnywhere);
      vexbot.BotSettings.useElytraMace = bool(g, "useElytraMace", vexbot.BotSettings.useElytraMace);
      vexbot.BotSettings.useElytraSpear = bool(g, "useElytraSpear", vexbot.BotSettings.useElytraSpear);
      vexbot.BotSettings.fastShieldCooldown = bool(g, "fastShieldCooldown", vexbot.BotSettings.fastShieldCooldown);
      vexbot.BotSettings.shieldCooldown = shieldSeconds(dbl(g, "shieldCooldown", vexbot.BotSettings.shieldCooldown));
      vexbot.BotSettings.useSpearDash = bool(g, "useSpearDash", vexbot.BotSettings.useSpearDash);
      vexbot.BotSettings.useStunSlam = bool(g, "useStunSlam", vexbot.BotSettings.useStunSlam);
      vexbot.BotSettings.useWebDrain = bool(g, "useWebDrain", vexbot.BotSettings.useWebDrain);
      vexbot.BotSettings.webDrainChance = percent(g, "webDrainChance", vexbot.BotSettings.webDrainChance);
      vexbot.BotSettings.jumpResetChance = percent(g, "jumpResetChance", vexbot.BotSettings.jumpResetChance);
      vexbot.BotSettings.counterStunChance = percent(g, "counterStunChance", vexbot.BotSettings.counterStunChance);
      vexbot.BotSettings.shieldOnMaceDive = bool(g, "shieldOnMaceDive", vexbot.BotSettings.shieldOnMaceDive);
      vexbot.BotSettings.usePearlCatch = bool(g, "usePearlCatch", vexbot.BotSettings.usePearlCatch);
      vexbot.BotSettings.elytraGlide = bool(g, "elytraGlide", vexbot.BotSettings.elytraGlide);
   }

   private static void loadTeams(JsonObject teamsObj) {
      TeamManager.loadingFromDisk = true;

      try {
         loadTeamsInner(teamsObj);
      } finally {
         TeamManager.loadingFromDisk = false;
      }
   }

   private static void loadTeamsInner(JsonObject teamsObj) {
      for (Entry<String, JsonElement> entry : teamsObj.entrySet()) {
         String name = entry.getKey();
         JsonObject tj = entry.getValue().getAsJsonObject();
         List<String> bots = new ArrayList<>();
         if (tj.has("bots")) {
            for (JsonElement e : tj.getAsJsonArray("bots")) {
               bots.add(e.getAsString());
            }
         }

         TeamManager.setTeamBots(name, bots);
         if (tj.has("players")) {
            List<String> players = new ArrayList<>();

            for (JsonElement e : tj.getAsJsonArray("players")) {
               players.add(e.getAsString());
            }

            TeamManager.setTeamPlayers(name, players);
         }

         TeamManager.TargetMode mode = enumVal(tj, "mode", TeamManager.TargetMode.class, TeamManager.TargetMode.NONE);
         TeamManager.setMode(name, mode);
         if (tj.has("targets")) {
            List<String> targets = new ArrayList<>();

            for (JsonElement e : tj.getAsJsonArray("targets")) {
               targets.add(e.getAsString());
            }

            if (mode == TeamManager.TargetMode.SPECIFIC && !targets.isEmpty()) {
               TeamManager.setTargets(name, targets);
            }
         }

         if (tj.has("targetTeams")) {
            List<String> targetTeams = new ArrayList<>();

            for (JsonElement e : tj.getAsJsonArray("targetTeams")) {
               targetTeams.add(e.getAsString());
            }

            if (mode == TeamManager.TargetMode.SPECIFIC_TEAMS && !targetTeams.isEmpty()) {
               TeamManager.setTargetTeams(name, targetTeams);
            }
         }

         if (tj.has("allies")) {
            List<String> allies = new ArrayList<>();

            for (JsonElement e : tj.getAsJsonArray("allies")) {
               allies.add(e.getAsString());
            }

            TeamManager.loadAllies(name, allies);
         }

         TeamManager.BotTeam team = TeamManager.get(name);
         if (team != null) {
            team.revengeMode = bool(tj, "revengeMode", team.revengeMode);
            if (tj.has("nameTagColour") && !tj.get("nameTagColour").getAsString().isBlank()) {
               team.nameTagColour = tj.get("nameTagColour").getAsString();
            }

            if (tj.has("teamSkin") && !tj.get("teamSkin").getAsString().isBlank()) {
               team.teamSkin = tj.get("teamSkin").getAsString();
            }

            if (tj.has("namePool") && !tj.get("namePool").getAsString().isBlank()) {
               team.namePool = tj.get("namePool").getAsString();
            }

            team.equipArmor = bool(tj, "equipArmor", team.equipArmor);
            team.usePotions = bool(tj, "usePotions", team.usePotions);
            team.retreat = bool(tj, "retreat", team.retreat);
            team.useCobwebs = bool(tj, "useCobwebs", team.useCobwebs);
            team.bunnyHopMode = enumVal(tj, "bunnyHopMode", vexbot.BotSettings.BunnyHopMode.class, team.bunnyHopMode);
            team.autoTarget = bool(tj, "autoTarget", team.autoTarget);
            team.targetPlayers = bool(tj, "targetPlayers", team.targetPlayers);
            team.targetBots = bool(tj, "targetBots", team.targetBots);
            team.targetMobs = bool(tj, "targetMobs", team.targetMobs);
            team.difficulty = enumVal(tj, "difficulty", vexbot.BotSettings.Difficulty.class, team.difficulty);
            team.difficultyParams = vexbot.DifficultyParams.forPreset(team.difficulty);
            team.techniques.spearDash = bool(tj, "useSpearDash", team.techniques.spearDash);
            team.techniques.stunSlam = bool(tj, "useStunSlam", team.techniques.stunSlam);
            team.techniques.pearlCatch = bool(tj, "usePearlCatch", team.techniques.pearlCatch);
            team.techniques.pearlCatchGlide = bool(tj, "elytraGlide", team.techniques.pearlCatchGlide);
            if (tj.has("techniques") && tj.get("techniques").isJsonObject()) {
               team.techniques.readFrom(tj.getAsJsonObject("techniques"));
            }

            if (tj.has("difficultyParams") && tj.get("difficultyParams").isJsonObject()) {
               team.difficultyParams.readFrom(tj.getAsJsonObject("difficultyParams"));
            }

            if (tj.has("randomGearConfig") && tj.get("randomGearConfig").isJsonObject()) {
               team.randomGearConfig.readFrom(tj.getAsJsonObject("randomGearConfig"));
            }

            if (tj.has("stunSlamChance")) {
               team.difficultyParams.stunSlamChance = percent(tj, "stunSlamChance", team.difficultyParams.stunSlamChance);
            }

            team.useCarting = bool(tj, "useCarting", team.useCarting);
            team.bridgeMode = enumVal(tj, "bridgeMode", vexbot.BotSettings.BridgeMode.class, team.bridgeMode);
            if (tj.has("attackRange")) {
               team.attackRange = tj.get("attackRange").getAsDouble();
            }

            team.cartMode = enumVal(tj, "cartMode", vexbot.BotSettings.CartMode.class, team.cartMode);
            team.ignoreCreative = bool(tj, "ignoreCreative", team.ignoreCreative);
            team.useEnderPearl = bool(tj, "useEnderPearl", team.useEnderPearl);
            team.pearlChasing = bool(tj, "pearlChasing", team.pearlChasing);
            team.botLeaveOnDeath = bool(tj, "botLeaveOnDeath", team.botLeaveOnDeath);
            team.useScaffolding = bool(tj, "useScaffolding", team.useScaffolding);
            team.chorusEscape = bool(tj, "chorusEscape", team.chorusEscape);
            team.fireEscape = bool(tj, "fireEscape", team.fireEscape);
            team.shulkerSteal = bool(tj, "shulkerSteal", team.shulkerSteal);
            team.spreadOut = bool(tj, "spreadOut", team.spreadOut);
            team.shulkerRegear = bool(tj, "shulkerRegear", team.shulkerRegear);
            team.enderChestRegear = bool(tj, "enderChestRegear", team.enderChestRegear);
            if (migratingEnderRegear) {
               team.enderChestRegear = true;
            }

            team.webEscape = bool(tj, "webEscape", team.webEscape);
            team.waterBucketClutch = bool(tj, "waterBucketClutch", team.waterBucketClutch);
            team.hitWeb = bool(tj, "hitWeb", team.hitWeb);
            team.panicWeb = bool(tj, "panicWeb", team.panicWeb);
            team.voiceLines = bool(tj, "voiceLines", team.voiceLines);
            team.riptideChase = bool(tj, "riptideChase", team.riptideChase);
            team.vexNav = bool(tj, "vexNav", team.vexNav);
            if (migratingVexNav) {
               team.vexNav = true;
            }

            team.pickupLoot = bool(tj, "pickupLoot", team.pickupLoot);
            team.buildUpMinHeight = dbl(tj, "buildUpMinHeight", team.buildUpMinHeight);
            team.botPing = (int)Math.max(0.0, Math.min(5000.0, dbl(tj, "botPing", team.botPing)));
            team.doBlockExplosion = bool(tj, "doBlockExplosion", team.doBlockExplosion);
            team.speedNoJump = bool(tj, "speedNoJump", team.speedNoJump);
            team.maceTotem = bool(tj, "maceTotem", team.maceTotem);
            team.chaseSpread = bool(tj, "chaseSpread", team.chaseSpread);
            team.placeBlocksMoving = bool(tj, "placeBlocksMoving", team.placeBlocksMoving);
            team.lootPackRadius = dbl(tj, "lootPackRadius", team.lootPackRadius);
            team.healingMode = enumOr(tj, "healingMode", vexbot.BotSettings.HealingMode.class, team.healingMode);
            team.offhandPreference = enumOr(tj, "offhandPreference", vexbot.BotSettings.OffhandPreference.class, team.offhandPreference);
            team.offhandTotemHearts = dbl(tj, "offhandTotemHearts", team.offhandTotemHearts);
            team.strafeInCombo = bool(tj, "strafeInCombo", team.strafeInCombo);
            loadRestockPlan(tj, team.getName());
            team.cartDoctrine = enumOr(tj, "cartDoctrine", vexbot.BotSettings.CartDoctrine.class, team.cartDoctrine);
            if (tj.has("tactics") && tj.get("tactics").isJsonObject()) {
               JsonObject tac = tj.getAsJsonObject("tactics");
               TeamTactics tc = team.tactics;
               tc.formation = enumOr(tac, "formation", FollowFormation.Type.class, tc.formation);
               tc.formationSize = (int)dbl(tac, "formationSize", tc.formationSize);
               tc.spacing = dbl(tac, "spacing", tc.spacing);
               if (tc.spacing == 1.5 && !tac.has("spacingMigrated")) {
                  tc.spacing = 2.0;
               }

               tc.movementSpeed = dbl(tac, "movementSpeed", tc.movementSpeed);
               tc.boss = tac.has("boss") ? tac.get("boss").getAsString() : tc.boss;
               tc.protectBoss = bool(tac, "protectBoss", tc.protectBoss);
               tc.focusBossTarget = bool(tac, "focusBossTarget", tc.focusBossTarget);
               tc.followBoss = bool(tac, "followBoss", tc.followBoss);
               tc.maintainFormation = bool(tac, "maintainFormation", tc.maintainFormation);
               tc.retreatWhenLow = bool(tac, "retreatWhenLow", tc.retreatWhenLow);
               tc.shieldBehaviour = enumOr(tac, "shieldBehaviour", TeamTactics.ShieldBehaviour.class, tc.shieldBehaviour);
               tc.rangedPositioning = enumOr(tac, "rangedPositioning", TeamTactics.RangedPositioning.class, tc.rangedPositioning);
               tc.targetPriority = enumOr(tac, "targetPriority", TeamTactics.TargetPriority.class, tc.targetPriority);
               tc.regroupDistance = dbl(tac, "regroupDistance", tc.regroupDistance);
               tc.maxDistanceFromBoss = dbl(tac, "maxDistanceFromBoss", tc.maxDistanceFromBoss);
               tc.hornPlayer = tac.has("hornPlayer") ? tac.get("hornPlayer").getAsString() : tc.hornPlayer;
               tc.hornType = tac.has("hornType") ? tac.get("hornType").getAsString() : tc.hornType;
               tc.hornFormation = enumOr(tac, "hornFormation", FollowFormation.Type.class, tc.hornFormation);
            }

            team.useBows = bool(tj, "useBows", team.useBows);
            team.useOrbitalStrike = bool(tj, "useOrbitalStrike", team.useOrbitalStrike);
            team.retreatHealthHearts = dbl(tj, "retreatHealthHearts", team.retreatHealthHearts);
            team.wanderWhenIdle = bool(tj, "wanderWhenIdle", team.wanderWhenIdle);
            team.riptideAnywhere = bool(tj, "riptideAnywhere", team.riptideAnywhere);
            team.useElytraMace = bool(tj, "useElytraMace", team.useElytraMace);
            team.useElytraSpear = bool(tj, "useElytraSpear", team.useElytraSpear);
            team.fastShieldCooldown = bool(tj, "fastShieldCooldown", team.fastShieldCooldown);
            team.shieldCooldown = shieldSeconds(dbl(tj, "shieldCooldown", team.shieldCooldown));
            team.useSpearDash = bool(tj, "useSpearDash", team.useSpearDash);
            team.useStunSlam = bool(tj, "useStunSlam", team.useStunSlam);
            team.useWebDrain = bool(tj, "useWebDrain", team.useWebDrain);
            team.webDrainChance = percent(tj, "webDrainChance", team.webDrainChance);
            team.jumpResetChance = percent(tj, "jumpResetChance", team.jumpResetChance);
            team.counterStunChance = percent(tj, "counterStunChance", team.counterStunChance);
            team.shieldOnMaceDive = bool(tj, "shieldOnMaceDive", team.shieldOnMaceDive);
            team.usePearlCatch = bool(tj, "usePearlCatch", team.usePearlCatch);
            team.elytraGlide = bool(tj, "elytraGlide", team.elytraGlide);
            team.overriddenSettings.clear();
            if (tj.has("overridden")) {
               for (JsonElement e : tj.getAsJsonArray("overridden")) {
                  team.overriddenSettings.add(e.getAsString());
               }
            } else {
               SettingsCli.seedOverridesFromDivergence(name);
            }
         }
      }
   }

   private static boolean bool(JsonObject obj, String key, boolean fallback) {
      return obj.has(key) ? obj.get(key).getAsBoolean() : fallback;
   }

   private static int percent(JsonObject obj, String key, int fallback) {
      if (!obj.has(key)) {
         return fallback;
      } else {
         int v = obj.get(key).getAsInt();
         return Math.clamp((long)v, 0, 100);
      }
   }

   private static void loadRestockPlan(JsonObject obj, String teamName) {
      if (obj != null && obj.has("restockPlan") && obj.get("restockPlan").isJsonObject()) {
         Map<String, Integer> m = new LinkedHashMap<>();

         for (Entry<String, JsonElement> e : obj.getAsJsonObject("restockPlan").entrySet()) {
            try {
               m.put(e.getKey(), e.getValue().getAsInt());
            } catch (Exception var6) {
            }
         }

         RestockPlan.load(teamName, m);
      }
   }

   private static <E extends Enum<E>> E enumOr(JsonObject obj, String key, Class<E> type, E fallback) {
      if (obj != null && obj.has(key)) {
         try {
            return Enum.valueOf(type, obj.get(key).getAsString().toUpperCase(Locale.ROOT));
         } catch (Exception var5) {
            return fallback;
         }
      } else {
         return fallback;
      }
   }

   private static double shieldSeconds(double v) {
      return !(v < 0.0) && !Double.isNaN(v) ? Math.min(60.0, v) : -1.0;
   }

   private static double dbl(JsonObject obj, String key, double fallback) {
      try {
         return obj.has(key) ? obj.get(key).getAsDouble() : fallback;
      } catch (RuntimeException var5) {
         return fallback;
      }
   }

   private static <E extends Enum<E>> E enumVal(JsonObject obj, String key, Class<E> cls, E fallback) {
      if (!obj.has(key)) {
         return fallback;
      } else {
         try {
            return Enum.valueOf(cls, obj.get(key).getAsString());
         } catch (IllegalArgumentException var5) {
            return fallback;
         }
      }
   }
}
