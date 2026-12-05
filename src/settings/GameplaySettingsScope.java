package vexbot.settings;

import net.minecraft.server.MinecraftServer;
import vexbot.perf.LagMinimizer;
import vexbot.stats.Stats;
import vexbot.team.TeamManager;
import vexbot.util.NameTagPainter;

public final class GameplaySettingsScope {
   private final String teamName;

   private GameplaySettingsScope(String teamName) {
      this.teamName = teamName;
   }

   public static GameplaySettingsScope global() {
      return new GameplaySettingsScope(null);
   }

   public static GameplaySettingsScope forTeam(String teamName) {
      return new GameplaySettingsScope(teamName);
   }

   public boolean isTeamScope() {
      return this.teamName != null;
   }

   public String teamName() {
      return this.teamName;
   }

   public String scopeLabel() {
      return this.teamName != null ? "team §e" + this.teamName + "§r" : "global";
   }

   public TeamManager.BotTeam team() {
      return this.teamName == null ? null : TeamManager.get(this.teamName);
   }

   public boolean teamExists() {
      return this.teamName == null || TeamManager.exists(this.teamName);
   }

   public void ensureTeam() {
      if (this.teamName != null) {
         TeamManager.getOrCreate(this.teamName);
      }
   }

   public boolean equipArmor() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.equipArmor : vexbot.BotSettings.equipArmor;
   }

   public void setEquipArmor(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.equipArmor = v;
      } else {
         vexbot.BotSettings.equipArmor = v;
      }
   }

   public boolean revengeMode() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.revengeMode : vexbot.BotSettings.revengeMode;
   }

   public void setRevengeMode(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.revengeMode = v;
      } else {
         vexbot.BotSettings.revengeMode = v;
      }
   }

   public vexbot.BotSettings.BunnyHopMode bunnyHopMode() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.bunnyHopMode : vexbot.BotSettings.bunnyHopMode;
   }

   public void setBunnyHopMode(vexbot.BotSettings.BunnyHopMode m) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.bunnyHopMode = m;
      } else {
         vexbot.BotSettings.bunnyHopMode = m;
      }
   }

   public boolean retreat() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.retreat : vexbot.BotSettings.retreat;
   }

   public void setRetreat(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.retreat = v;
      } else {
         vexbot.BotSettings.retreat = v;
      }
   }

   public boolean targetPlayers() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.targetPlayers : vexbot.BotSettings.targetPlayers;
   }

   public void setTargetPlayers(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.targetPlayers = v;
      } else {
         vexbot.BotSettings.targetPlayers = v;
      }
   }

   public boolean autoTarget() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.autoTarget : vexbot.BotSettings.autoTarget;
   }

   public void setAutoTarget(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.autoTarget = v;
      } else {
         vexbot.BotSettings.autoTarget = v;
      }
   }

   public boolean targetBots() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.targetBots : vexbot.BotSettings.targetBots;
   }

   public void setTargetBots(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.targetBots = v;
      } else {
         vexbot.BotSettings.targetBots = v;
      }
   }

   public boolean targetMobs() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.targetMobs : vexbot.BotSettings.targetMobs;
   }

   public void setTargetMobs(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.targetMobs = v;
      } else {
         vexbot.BotSettings.targetMobs = v;
      }
   }

   public boolean usePotions() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.usePotions : vexbot.BotSettings.usePotions;
   }

   public void setUsePotions(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.usePotions = v;
      } else {
         vexbot.BotSettings.usePotions = v;
      }
   }

   public vexbot.BotSettings.Difficulty difficulty() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.difficulty : vexbot.BotSettings.difficulty;
   }

   public void setDifficulty(vexbot.BotSettings.Difficulty d) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.difficulty = d;
         t.difficultyParams = vexbot.DifficultyParams.forPreset(d);
      } else {
         vexbot.BotSettings.difficulty = d;
         vexbot.BotSettings.difficultyParams = vexbot.DifficultyParams.forPreset(d);
      }
   }

   public vexbot.DifficultyParams difficultyParams() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.difficultyParams : vexbot.BotSettings.difficultyParams;
   }

   public boolean useCarting() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.useCarting : vexbot.BotSettings.useCarting;
   }

   public void setUseCarting(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.useCarting = v;
      } else {
         vexbot.BotSettings.useCarting = v;
      }
   }

   public boolean statsEnabled() {
      return vexbot.BotSettings.statsEnabled;
   }

   public void setStatsEnabled(boolean v) {
      vexbot.BotSettings.statsEnabled = v;
      if (!v) {
         Stats.clear();
      }
   }

   public double attackRange() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.attackRange : vexbot.BotSettings.attackRange;
   }

   public void setAttackRange(double r) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.attackRange = r;
      } else {
         vexbot.BotSettings.attackRange = r;
      }
   }

   public vexbot.BotSettings.BridgeMode bridgeMode() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.bridgeMode : vexbot.BotSettings.bridgeMode;
   }

   public void setBridgeMode(vexbot.BotSettings.BridgeMode m) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.bridgeMode = m;
      } else {
         vexbot.BotSettings.bridgeMode = m;
      }
   }

   public vexbot.BotSettings.CartMode cartMode() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.cartMode : vexbot.BotSettings.cartMode;
   }

   public void setCartMode(vexbot.BotSettings.CartMode m) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.cartMode = m;
      } else {
         vexbot.BotSettings.cartMode = m;
      }
   }

   public boolean wanderWhenIdle() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.wanderWhenIdle : vexbot.BotSettings.wanderWhenIdle;
   }

   public void setWanderWhenIdle(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.wanderWhenIdle = v;
      } else {
         vexbot.BotSettings.wanderWhenIdle = v;
      }
   }

   public boolean ignoreCreative() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.ignoreCreative : vexbot.BotSettings.ignoreCreative;
   }

   public void setIgnoreCreative(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.ignoreCreative = v;
      } else {
         vexbot.BotSettings.ignoreCreative = v;
      }
   }

   public vexbot.BotSettings.GameLogs gameLogs() {
      return vexbot.BotSettings.gameLogs;
   }

   public void setGameLogs(vexbot.BotSettings.GameLogs v) {
      vexbot.BotSettings.gameLogs = v;
   }

   public boolean botAdvancements() {
      return vexbot.BotSettings.botAdvancements;
   }

   public void setBotAdvancements(boolean v) {
      vexbot.BotSettings.botAdvancements = v;
   }

   public boolean botLocatorBar() {
      return vexbot.BotSettings.botLocatorBar;
   }

   public void setBotLocatorBar(boolean v) {
      vexbot.BotSettings.botLocatorBar = v;
   }

   public boolean lagMinimizer() {
      return vexbot.BotSettings.lagMinimizer;
   }

   public void setLagMinimizer(boolean v) {
      vexbot.BotSettings.lagMinimizer = v || !LagMinimizer.CAN_TURN_OFF;
   }

   public boolean botSpawnMobs() {
      return vexbot.BotSettings.botSpawnMobs;
   }

   public void setBotSpawnMobs(boolean v) {
      vexbot.BotSettings.botSpawnMobs = v;
   }

   public boolean witherDeathEffect() {
      return vexbot.BotSettings.witherDeathEffect;
   }

   public void setWitherDeathEffect(boolean v) {
      vexbot.BotSettings.witherDeathEffect = v;
   }

   public int botSimulationDistance() {
      return vexbot.BotSettings.botSimulationDistance;
   }

   public void setBotSimulationDistance(int v) {
      vexbot.BotSettings.botSimulationDistance = v;
   }

   public int spawnsPerTick() {
      return vexbot.BotSettings.spawnsPerTick;
   }

   public void setSpawnsPerTick(int v) {
      vexbot.BotSettings.spawnsPerTick = v;
   }

   public boolean botDontLeave() {
      return vexbot.BotSettings.botDontLeave;
   }

   public void setBotDontLeave(boolean v) {
      vexbot.BotSettings.botDontLeave = v;
   }

   public boolean useEnderPearl() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.useEnderPearl : vexbot.BotSettings.useEnderPearl;
   }

   public void setUseEnderPearl(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.useEnderPearl = v;
      } else {
         vexbot.BotSettings.useEnderPearl = v;
      }
   }

   public boolean pearlChasing() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.pearlChasing : vexbot.BotSettings.pearlChasing;
   }

   public void setPearlChasing(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.pearlChasing = v;
      } else {
         vexbot.BotSettings.pearlChasing = v;
      }
   }

   public boolean botLeaveOnDeath() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.botLeaveOnDeath : vexbot.BotSettings.botLeaveOnDeath;
   }

   public void setBotLeaveOnDeath(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.botLeaveOnDeath = v;
      } else {
         vexbot.BotSettings.botLeaveOnDeath = v;
      }
   }

   public boolean useScaffolding() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.useScaffolding : vexbot.BotSettings.useScaffolding;
   }

   public void setUseScaffolding(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.useScaffolding = v;
      } else {
         vexbot.BotSettings.useScaffolding = v;
      }
   }

   public boolean chorusEscape() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.chorusEscape : vexbot.BotSettings.chorusEscape;
   }

   public void setChorusEscape(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.chorusEscape = v;
      } else {
         vexbot.BotSettings.chorusEscape = v;
      }
   }

   public boolean fireEscape() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.fireEscape : vexbot.BotSettings.fireEscape;
   }

   public void setFireEscape(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.fireEscape = v;
      } else {
         vexbot.BotSettings.fireEscape = v;
      }
   }

   public boolean shulkerSteal() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.shulkerSteal : vexbot.BotSettings.shulkerSteal;
   }

   public void setShulkerSteal(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.shulkerSteal = v;
      } else {
         vexbot.BotSettings.shulkerSteal = v;
      }
   }

   public boolean enderChestRegear() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.enderChestRegear : vexbot.BotSettings.enderChestRegear;
   }

   public void setEnderChestRegear(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.enderChestRegear = v;
      } else {
         vexbot.BotSettings.enderChestRegear = v;
      }
   }

   public boolean spreadOut() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.spreadOut : vexbot.BotSettings.spreadOut;
   }

   public void setSpreadOut(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.spreadOut = v;
      } else {
         vexbot.BotSettings.spreadOut = v;
      }
   }

   public boolean showTags() {
      return vexbot.BotSettings.showTags;
   }

   public void setShowTags(boolean v) {
      vexbot.BotSettings.showTags = v;
   }

   public boolean shulkerRegear() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.shulkerRegear : vexbot.BotSettings.shulkerRegear;
   }

   public void setShulkerRegear(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.shulkerRegear = v;
      } else {
         vexbot.BotSettings.shulkerRegear = v;
      }
   }

   public boolean webEscape() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.webEscape : vexbot.BotSettings.webEscape;
   }

   public void setWebEscape(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.webEscape = v;
      } else {
         vexbot.BotSettings.webEscape = v;
      }
   }

   public boolean waterBucketClutch() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.waterBucketClutch : vexbot.BotSettings.waterBucketClutch;
   }

   public void setWaterBucketClutch(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.waterBucketClutch = v;
      } else {
         vexbot.BotSettings.waterBucketClutch = v;
      }
   }

   public boolean hitWeb() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.hitWeb : vexbot.BotSettings.hitWeb;
   }

   public void setHitWeb(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.hitWeb = v;
      } else {
         vexbot.BotSettings.hitWeb = v;
      }
   }

   public boolean panicWeb() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.panicWeb : vexbot.BotSettings.panicWeb;
   }

   public void setPanicWeb(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.panicWeb = v;
      } else {
         vexbot.BotSettings.panicWeb = v;
      }
   }

   public boolean voiceLines() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.voiceLines : vexbot.BotSettings.voiceLines;
   }

   public void setVoiceLines(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.voiceLines = v;
      } else {
         vexbot.BotSettings.voiceLines = v;
      }
   }

   public int voiceLineDistance() {
      return vexbot.BotSettings.voiceLineDistance;
   }

   public void setVoiceLineDistance(int v) {
      vexbot.BotSettings.voiceLineDistance = v;
   }

   public int voiceLineVolume() {
      return vexbot.BotSettings.voiceLineVolume;
   }

   public void setVoiceLineVolume(int v) {
      vexbot.BotSettings.voiceLineVolume = v;
   }

   public boolean riptideChase() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.riptideChase : vexbot.BotSettings.riptideChase;
   }

   public void setRiptideChase(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.riptideChase = v;
      } else {
         vexbot.BotSettings.riptideChase = v;
      }
   }

   public boolean vexNav() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.vexNav : vexbot.BotSettings.vexNav;
   }

   public void setVexNav(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.vexNav = v;
      } else {
         vexbot.BotSettings.vexNav = v;
      }
   }

   public vexbot.BotSettings.HealingMode healingMode() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.healingMode : vexbot.BotSettings.healingMode;
   }

   public void setHealingMode(vexbot.BotSettings.HealingMode v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.healingMode = v;
      } else {
         vexbot.BotSettings.healingMode = v;
      }
   }

   public vexbot.BotSettings.OffhandPreference offhandPreference() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.offhandPreference : vexbot.BotSettings.offhandPreference;
   }

   public void setOffhandPreference(vexbot.BotSettings.OffhandPreference v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.offhandPreference = v;
      } else {
         vexbot.BotSettings.offhandPreference = v;
      }
   }

   public double offhandTotemHearts() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.offhandTotemHearts : vexbot.BotSettings.offhandTotemHearts;
   }

   public void setOffhandTotemHearts(double v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.offhandTotemHearts = v;
      } else {
         vexbot.BotSettings.offhandTotemHearts = v;
      }
   }

   public boolean strafeInCombo() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.strafeInCombo : vexbot.BotSettings.strafeInCombo;
   }

   public void setStrafeInCombo(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.strafeInCombo = v;
      } else {
         vexbot.BotSettings.strafeInCombo = v;
      }
   }

   public int botPing() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.botPing : vexbot.BotSettings.botPing;
   }

   public void setBotPing(int v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.botPing = v;
      } else {
         vexbot.BotSettings.botPing = v;
      }
   }

   public boolean placeBlocksMoving() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.placeBlocksMoving : vexbot.BotSettings.placeBlocksMoving;
   }

   public void setPlaceBlocksMoving(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.placeBlocksMoving = v;
      } else {
         vexbot.BotSettings.placeBlocksMoving = v;
      }
   }

   public boolean chaseSpread() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.chaseSpread : vexbot.BotSettings.chaseSpread;
   }

   public void setChaseSpread(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.chaseSpread = v;
      } else {
         vexbot.BotSettings.chaseSpread = v;
      }
   }

   public boolean maceTotem() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.maceTotem : vexbot.BotSettings.maceTotem;
   }

   public void setMaceTotem(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.maceTotem = v;
      } else {
         vexbot.BotSettings.maceTotem = v;
      }
   }

   public boolean speedNoJump() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.speedNoJump : vexbot.BotSettings.speedNoJump;
   }

   public void setSpeedNoJump(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.speedNoJump = v;
      } else {
         vexbot.BotSettings.speedNoJump = v;
      }
   }

   public boolean doBlockExplosion() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.doBlockExplosion : vexbot.BotSettings.doBlockExplosion;
   }

   public void setDoBlockExplosion(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.doBlockExplosion = v;
      } else {
         vexbot.BotSettings.doBlockExplosion = v;
      }
   }

   public double buildUpMinHeight() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.buildUpMinHeight : vexbot.BotSettings.buildUpMinHeight;
   }

   public void setBuildUpMinHeight(double v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.buildUpMinHeight = v;
      } else {
         vexbot.BotSettings.buildUpMinHeight = v;
      }
   }

   public double lootPackRadius() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.lootPackRadius : vexbot.BotSettings.lootPackRadius;
   }

   public void setLootPackRadius(double v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.lootPackRadius = v;
      } else {
         vexbot.BotSettings.lootPackRadius = v;
      }
   }

   public boolean pickupLoot() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.pickupLoot : vexbot.BotSettings.pickupLoot;
   }

   public void setPickupLoot(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.pickupLoot = v;
      } else {
         vexbot.BotSettings.pickupLoot = v;
      }
   }

   public vexbot.BotSettings.CartDoctrine cartDoctrine() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.cartDoctrine : vexbot.BotSettings.cartDoctrine;
   }

   public void setCartDoctrine(vexbot.BotSettings.CartDoctrine v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.cartDoctrine = v;
      } else {
         vexbot.BotSettings.cartDoctrine = v;
      }
   }

   public boolean useBows() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.useBows : vexbot.BotSettings.useBows;
   }

   public void setUseBows(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.useBows = v;
      } else {
         vexbot.BotSettings.useBows = v;
      }
   }

   public boolean useOrbitalStrike() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.useOrbitalStrike : vexbot.BotSettings.useOrbitalStrike;
   }

   public void setUseOrbitalStrike(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.useOrbitalStrike = v;
      } else {
         vexbot.BotSettings.useOrbitalStrike = v;
      }
   }

   public double retreatHealthHearts() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.retreatHealthHearts : vexbot.BotSettings.retreatHealthHearts;
   }

   public void setRetreatHealthHearts(double v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.retreatHealthHearts = v;
      } else {
         vexbot.BotSettings.retreatHealthHearts = v;
      }
   }

   public boolean kitPotionDoSplash() {
      return vexbot.BotSettings.kitPotionDoSplash;
   }

   public void setKitPotionDoSplash(boolean v) {
      vexbot.BotSettings.kitPotionDoSplash = v;
   }

   public boolean gotoMining() {
      return vexbot.BotSettings.gotoMining;
   }

   public void setGotoMining(boolean v) {
      vexbot.BotSettings.gotoMining = v;
   }

   public boolean advancedSpawn() {
      return vexbot.BotSettings.advancedSpawn;
   }

   public void setAdvancedSpawn(boolean v) {
      vexbot.BotSettings.advancedSpawn = v;
   }

   public boolean silentCommands() {
      return vexbot.BotSettings.silentCommands;
   }

   public void setSilentCommands(boolean v) {
      vexbot.BotSettings.silentCommands = v;
   }

   public boolean nullPortalJoinTeam() {
      return vexbot.BotSettings.nullPortalJoinTeam;
   }

   public void setNullPortalJoinTeam(boolean v) {
      vexbot.BotSettings.nullPortalJoinTeam = v;
   }

   public String nameTagColour() {
      TeamManager.BotTeam t = this.team();
      return t != null && t.nameTagColour != null && !"none".equals(t.nameTagColour) ? t.nameTagColour : vexbot.BotSettings.nameTagColour;
   }

   public void setNameTagColour(String v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.nameTagColour = v;
      } else {
         vexbot.BotSettings.nameTagColour = v;
      }

      NameTagPainter.repaint();
   }

   public String nullPortalTeam() {
      return vexbot.BotSettings.nullPortalTeam;
   }

   public void setNullPortalTeam(String v) {
      String t = v == null ? "" : v.trim();
      if (t.isEmpty()) {
         throw new IllegalArgumentException("Team name can't be empty.");
      } else {
         vexbot.BotSettings.nullPortalTeam = t;
      }
   }

   public boolean fastShieldCooldown() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.fastShieldCooldown : vexbot.BotSettings.fastShieldCooldown;
   }

   public void setFastShieldCooldown(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.fastShieldCooldown = v;
      } else {
         vexbot.BotSettings.fastShieldCooldown = v;
      }
   }

   public double shieldCooldown() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.shieldCooldown : vexbot.BotSettings.shieldCooldown;
   }

   public void setShieldCooldown(double v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.shieldCooldown = v;
      } else {
         vexbot.BotSettings.shieldCooldown = v;
      }
   }

   public boolean useSpearDash() {
      return this.techniqueConfig().spearDash;
   }

   public void setUseSpearDash(boolean v) {
      this.techniqueConfig().spearDash = v;
   }

   public boolean useStunSlam() {
      return this.techniqueConfig().stunSlam;
   }

   public void setUseStunSlam(boolean v) {
      this.techniqueConfig().setStunSlam(v);
   }

   public boolean useBackstab() {
      return this.techniqueConfig().backstabEnabled();
   }

   public void setUseBackstab(boolean v) {
      this.techniqueConfig().setBackstab(v);
   }

   public boolean useWebDrain() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.useWebDrain : vexbot.BotSettings.useWebDrain;
   }

   public void setUseWebDrain(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.useWebDrain = v;
      } else {
         vexbot.BotSettings.useWebDrain = v;
      }
   }

   public int webDrainChance() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.webDrainChance : vexbot.BotSettings.webDrainChance;
   }

   public void setWebDrainChance(int v) {
      TeamManager.BotTeam t = this.team();
      int c = Math.max(0, Math.min(100, v));
      if (t != null) {
         t.webDrainChance = c;
      } else {
         vexbot.BotSettings.webDrainChance = c;
      }
   }

   public int jumpResetChance() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.jumpResetChance : vexbot.BotSettings.jumpResetChance;
   }

   public void setJumpResetChance(int v) {
      TeamManager.BotTeam t = this.team();
      int c = Math.max(0, Math.min(100, v));
      if (t != null) {
         t.jumpResetChance = c;
      } else {
         vexbot.BotSettings.jumpResetChance = c;
      }
   }

   public int counterStunChance() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.counterStunChance : vexbot.BotSettings.counterStunChance;
   }

   public void setCounterStunChance(int v) {
      TeamManager.BotTeam t = this.team();
      int c = Math.max(0, Math.min(100, v));
      if (t != null) {
         t.counterStunChance = c;
      } else {
         vexbot.BotSettings.counterStunChance = c;
      }
   }

   public int stunSlamChance() {
      return this.difficultyParams().stunSlamChance;
   }

   public void setStunSlamChance(int v) {
      this.difficultyParams().stunSlamChance = Math.max(0, Math.min(100, v));
   }

   public boolean shieldOnMaceDive() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.shieldOnMaceDive : vexbot.BotSettings.shieldOnMaceDive;
   }

   public void setShieldOnMaceDive(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.shieldOnMaceDive = v;
      } else {
         vexbot.BotSettings.shieldOnMaceDive = v;
      }
   }

   public TechniqueConfig techniqueConfig() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.techniques : vexbot.BotSettings.techniques;
   }

   public TechniqueConfig.PearlCatchVariant pearlCatchType() {
      return this.techniqueConfig().pearlCatchVariant;
   }

   public void setPearlCatchType(TechniqueConfig.PearlCatchVariant v) {
      this.techniqueConfig().pearlCatchVariant = v;
   }

   public boolean usePearlCatch() {
      return this.techniqueConfig().pearlCatch;
   }

   public void setUsePearlCatch(boolean v) {
      this.techniqueConfig().pearlCatch = v;
   }

   public boolean elytraGlide() {
      return this.techniqueConfig().pearlCatchGlide;
   }

   public void setElytraGlide(boolean v) {
      this.techniqueConfig().pearlCatchGlide = v;
   }

   public boolean useCobwebs() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.useCobwebs : vexbot.BotSettings.useCobwebs;
   }

   public void setUseCobwebs(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.useCobwebs = v;
      } else {
         vexbot.BotSettings.useCobwebs = v;
      }
   }

   public boolean riptideAnywhere() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.riptideAnywhere : vexbot.BotSettings.riptideAnywhere;
   }

   public void setRiptideAnywhere(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.riptideAnywhere = v;
      } else {
         vexbot.BotSettings.riptideAnywhere = v;
      }
   }

   public boolean useElytraMace() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.useElytraMace : vexbot.BotSettings.useElytraMace;
   }

   public void setUseElytraMace(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.useElytraMace = v;
      } else {
         vexbot.BotSettings.useElytraMace = v;
      }
   }

   public boolean useElytraSpear() {
      TeamManager.BotTeam t = this.team();
      return t != null ? t.useElytraSpear : vexbot.BotSettings.useElytraSpear;
   }

   public void setUseElytraSpear(boolean v) {
      TeamManager.BotTeam t = this.team();
      if (t != null) {
         t.useElytraSpear = v;
      } else {
         vexbot.BotSettings.useElytraSpear = v;
      }
   }

   public void reconcileAutoTarget() {
      if (!this.targetPlayers() && !this.targetBots() && !this.targetMobs()) {
         this.setAutoTarget(false);
      }
   }

   public void persist(MinecraftServer server) {
      vexbot.SettingsPersistence.save(server);
   }
}
