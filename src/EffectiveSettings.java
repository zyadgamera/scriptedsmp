package vexbot;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.class_1309;
import net.minecraft.server.MinecraftServer;
import vexbot.nick.NickManager;
import vexbot.settings.TechniqueConfig;
import vexbot.team.TeamManager;

public final class EffectiveSettings {
   private final TeamManager.BotTeam team;
   private final vexbot.BotSettings.PlayStyle playStyle;
   private final vexbot.DifficultyParams botDifficulty;
   private static final ConcurrentHashMap<String, vexbot.EffectiveSettings> CACHE = new ConcurrentHashMap<>();
   private static volatile int cachedTick = -1;
   private static volatile long cachedEpoch = -1L;
   private static final AtomicLong EPOCH = new AtomicLong();
   private static String lastName;
   private static Object lastServer;
   private static int lastTick = -1;
   private static long lastEpoch = -1L;
   private static vexbot.EffectiveSettings lastValue;

   public static void invalidate() {
      EPOCH.incrementAndGet();
   }

   public static vexbot.EffectiveSettings of(String botName) {
      if (botName == null) {
         return new vexbot.EffectiveSettings(null);
      } else {
         botName = NickManager.realNameOf(botName);
         MinecraftServer server = vexbot.VexBot.SERVER;
         if (server == null) {
            return new vexbot.EffectiveSettings(botName);
         } else {
            int tick = server.method_3780();
            long epoch = EPOCH.get();
            boolean serverThread = server.method_18854();
            if (serverThread
               && botName == lastName
               && server == lastServer
               && tick == lastTick
               && epoch == lastEpoch
               && tick == cachedTick
               && epoch == cachedEpoch) {
               return lastValue;
            } else {
               if (tick != cachedTick || epoch != cachedEpoch) {
                  CACHE.clear();
                  cachedTick = tick;
                  cachedEpoch = epoch;
               }

               vexbot.EffectiveSettings hit = CACHE.get(botName);
               vexbot.EffectiveSettings value = hit != null ? hit : CACHE.computeIfAbsent(botName, vexbot.EffectiveSettings::new);
               if (serverThread) {
                  lastName = botName;
                  lastServer = server;
                  lastTick = tick;
                  lastEpoch = epoch;
                  lastValue = value;
               }

               return value;
            }
         }
      }
   }

   public EffectiveSettings(String botName) {
      this.team = TeamManager.getTeamForBot(botName);
      this.botDifficulty = vexbot.BotSettings.botDifficultyFor(botName);
      vexbot.BotSettings.PlayStyle raw = vexbot.BotSettings.playStyleFor(botName);
      this.playStyle = raw == vexbot.BotSettings.PlayStyle.ADAPTIVE ? vexbot.BotSettings.adaptiveResolvedFor(botName) : raw;
   }

   public vexbot.BotSettings.PlayStyle playStyle() {
      return this.playStyle;
   }

   public boolean equipArmor() {
      return this.team != null ? this.team.equipArmor : vexbot.BotSettings.equipArmor;
   }

   public boolean usePotions() {
      return this.team != null ? this.team.usePotions : vexbot.BotSettings.usePotions;
   }

   public boolean retreat() {
      if (this.retreatOrdered()) {
         return true;
      } else {
         return switch (this.playStyle) {
            case SAFE, DEFENSIVE -> true;
            case AGGRESSIVE -> false;
            default -> this.team != null ? this.team.retreat : vexbot.BotSettings.retreat;
         };
      }
   }

   public boolean retreatOrdered() {
      return this.team != null && this.team.tactics != null && this.team.tactics.retreatWhenLow;
   }

   public boolean useCobwebs() {
      return this.team != null ? this.team.useCobwebs : vexbot.BotSettings.useCobwebs;
   }

   public vexbot.BotSettings.BunnyHopMode bunnyHopMode() {
      return this.team != null ? this.team.bunnyHopMode : vexbot.BotSettings.bunnyHopMode;
   }

   public boolean autoTarget() {
      return this.team != null ? this.team.autoTarget : vexbot.BotSettings.autoTarget;
   }

   public boolean targetPlayers() {
      return this.team != null ? this.team.targetPlayers : vexbot.BotSettings.targetPlayers;
   }

   public boolean targetBots() {
      return this.team != null ? this.team.targetBots : vexbot.BotSettings.targetBots;
   }

   public boolean targetMobs() {
      return this.team != null ? this.team.targetMobs : vexbot.BotSettings.targetMobs;
   }

   public vexbot.BotSettings.Difficulty difficulty() {
      return this.team != null ? this.team.difficulty : vexbot.BotSettings.difficulty;
   }

   public vexbot.DifficultyParams difficultyParams() {
      if (this.botDifficulty != null) {
         return this.botDifficulty;
      } else {
         return this.team != null ? this.team.difficultyParams : vexbot.BotSettings.difficultyParams;
      }
   }

   public boolean revengeMode() {
      return this.team != null ? this.team.revengeMode : vexbot.BotSettings.revengeMode;
   }

   public boolean useCarting() {
      return this.team != null ? this.team.useCarting : vexbot.BotSettings.useCarting;
   }

   public vexbot.BotSettings.BridgeMode bridgeMode() {
      return this.team != null ? this.team.bridgeMode : vexbot.BotSettings.bridgeMode;
   }

   public double attackRange() {
      return this.team != null ? this.team.attackRange : vexbot.BotSettings.attackRange;
   }

   public vexbot.BotSettings.CartMode cartMode() {
      return vexbot.BotSettings.CartMode.SMART;
   }

   public boolean ignoreCreative() {
      return this.team != null ? this.team.ignoreCreative : vexbot.BotSettings.ignoreCreative;
   }

   public boolean useEnderPearl() {
      return this.team != null ? this.team.useEnderPearl : vexbot.BotSettings.useEnderPearl;
   }

   public boolean pearlChasing() {
      return this.team != null ? this.team.pearlChasing : vexbot.BotSettings.pearlChasing;
   }

   public boolean botLeaveOnDeath() {
      return this.team != null ? this.team.botLeaveOnDeath : vexbot.BotSettings.botLeaveOnDeath;
   }

   public boolean useScaffolding() {
      return this.team != null ? this.team.useScaffolding : vexbot.BotSettings.useScaffolding;
   }

   public boolean chorusEscape() {
      return this.team != null ? this.team.chorusEscape : vexbot.BotSettings.chorusEscape;
   }

   public boolean fireEscape() {
      return this.team != null ? this.team.fireEscape : vexbot.BotSettings.fireEscape;
   }

   public boolean shulkerSteal() {
      return this.team != null ? this.team.shulkerSteal : vexbot.BotSettings.shulkerSteal;
   }

   public boolean spreadOut() {
      return this.team != null ? this.team.spreadOut : vexbot.BotSettings.spreadOut;
   }

   public boolean shulkerRegear() {
      return this.team != null ? this.team.shulkerRegear : vexbot.BotSettings.shulkerRegear;
   }

   public boolean enderChestRegear() {
      return this.team != null ? this.team.enderChestRegear : vexbot.BotSettings.enderChestRegear;
   }

   public boolean webEscape() {
      return this.team != null ? this.team.webEscape : vexbot.BotSettings.webEscape;
   }

   public boolean waterBucketClutch() {
      return this.team != null ? this.team.waterBucketClutch : vexbot.BotSettings.waterBucketClutch;
   }

   public boolean hitWeb() {
      return this.team != null ? this.team.hitWeb : vexbot.BotSettings.hitWeb;
   }

   public boolean panicWeb() {
      return this.team != null ? this.team.panicWeb : vexbot.BotSettings.panicWeb;
   }

   public boolean voiceLines() {
      return this.team != null ? this.team.voiceLines : vexbot.BotSettings.voiceLines;
   }

   public boolean riptideChase() {
      return this.team != null ? this.team.riptideChase : vexbot.BotSettings.riptideChase;
   }

   public boolean vexNav() {
      return this.team != null ? this.team.vexNav : vexbot.BotSettings.vexNav;
   }

   public boolean pickupLoot() {
      return this.team != null ? this.team.pickupLoot : vexbot.BotSettings.pickupLoot;
   }

   public int botPing() {
      return this.team != null ? this.team.botPing : vexbot.BotSettings.botPing;
   }

   public boolean speedNoJump() {
      return this.team != null ? this.team.speedNoJump : vexbot.BotSettings.speedNoJump;
   }

   public boolean maceTotem() {
      return this.team != null ? this.team.maceTotem : vexbot.BotSettings.maceTotem;
   }

   public boolean chaseSpread() {
      return this.team != null ? this.team.chaseSpread : vexbot.BotSettings.chaseSpread;
   }

   public boolean placeBlocksMoving() {
      return this.team != null ? this.team.placeBlocksMoving : vexbot.BotSettings.placeBlocksMoving;
   }

   public double buildUpMinHeight() {
      return this.team != null ? this.team.buildUpMinHeight : vexbot.BotSettings.buildUpMinHeight;
   }

   public double lootPackRadius() {
      return this.team != null ? this.team.lootPackRadius : vexbot.BotSettings.lootPackRadius;
   }

   public vexbot.BotSettings.HealingMode healingMode() {
      return this.team != null ? this.team.healingMode : vexbot.BotSettings.healingMode;
   }

   public vexbot.BotSettings.OffhandPreference offhandPreference() {
      return this.team != null ? this.team.offhandPreference : vexbot.BotSettings.offhandPreference;
   }

   public double offhandTotemHearts() {
      return this.team != null ? this.team.offhandTotemHearts : vexbot.BotSettings.offhandTotemHearts;
   }

   public boolean strafeInCombo() {
      return this.team != null ? this.team.strafeInCombo : vexbot.BotSettings.strafeInCombo;
   }

   public vexbot.BotSettings.CartDoctrine cartDoctrine() {
      return this.team != null ? this.team.cartDoctrine : vexbot.BotSettings.cartDoctrine;
   }

   public boolean useBows() {
      return this.team != null ? this.team.useBows : vexbot.BotSettings.useBows;
   }

   public boolean useOrbitalStrike() {
      return this.team != null ? this.team.useOrbitalStrike : vexbot.BotSettings.useOrbitalStrike;
   }

   public double retreatHealthHearts() {
      double base = this.team != null ? this.team.retreatHealthHearts : vexbot.BotSettings.retreatHealthHearts;

      return switch (this.playStyle) {
         case SAFE -> Math.min(10.0, base + 3.0);
         case DEFENSIVE -> Math.min(10.0, base + 1.5);
         case AGGRESSIVE -> Math.max(1.0, base * 0.5);
         default -> base;
      };
   }

   public float retreatHp(class_1309 bot) {
      float want = (float)(this.retreatHealthHearts() * 2.0);
      return bot == null ? want : Math.min(want, bot.method_6063() - 1.0F);
   }

   public boolean wanderWhenIdle() {
      return this.team != null ? this.team.wanderWhenIdle : vexbot.BotSettings.wanderWhenIdle;
   }

   public boolean riptideAnywhere() {
      return this.team != null ? this.team.riptideAnywhere : vexbot.BotSettings.riptideAnywhere;
   }

   public boolean useElytraMace() {
      return this.team != null ? this.team.useElytraMace : vexbot.BotSettings.useElytraMace;
   }

   public boolean useElytraSpear() {
      return this.team != null ? this.team.useElytraSpear : vexbot.BotSettings.useElytraSpear;
   }

   public boolean useSpearDash() {
      return this.techniques().spearDash;
   }

   public boolean useStunSlam() {
      return this.techniques().stunSlam;
   }

   public boolean useWebDrain() {
      return this.team != null ? this.team.useWebDrain : vexbot.BotSettings.useWebDrain;
   }

   public int webDrainChance() {
      return this.team != null ? this.team.webDrainChance : vexbot.BotSettings.webDrainChance;
   }

   public int jumpResetChance() {
      return this.team != null ? this.team.jumpResetChance : vexbot.BotSettings.jumpResetChance;
   }

   public int counterStunChance() {
      return this.team != null ? this.team.counterStunChance : vexbot.BotSettings.counterStunChance;
   }

   public int stunSlamChance() {
      return this.difficultyParams().stunSlamChance;
   }

   public boolean shieldOnMaceDive() {
      return this.team != null ? this.team.shieldOnMaceDive : vexbot.BotSettings.shieldOnMaceDive;
   }

   public boolean fastShieldCooldown() {
      return this.team != null ? this.team.fastShieldCooldown : vexbot.BotSettings.fastShieldCooldown;
   }

   public double shieldCooldown() {
      return this.team != null ? this.team.shieldCooldown : vexbot.BotSettings.shieldCooldown;
   }

   public boolean usePearlCatch() {
      return this.techniques().pearlCatch;
   }

   public TechniqueConfig.PearlCatchVariant pearlCatchType() {
      return this.techniques().pearlCatchVariant;
   }

   public boolean elytraGlide() {
      return this.techniques().pearlCatchGlide;
   }

   public TechniqueConfig techniques() {
      return this.team != null ? this.team.techniques : vexbot.BotSettings.techniques;
   }

   public float getAccuracy() {
      return (float)this.difficultyParams().accuracy;
   }

   public boolean roll() {
      return ThreadLocalRandom.current().nextDouble() < this.getAccuracy();
   }

   public float getClutchAccuracy() {
      return (float)this.difficultyParams().clutchAccuracy;
   }

   public boolean rollClutch() {
      return ThreadLocalRandom.current().nextDouble() < this.getClutchAccuracy();
   }

   public boolean rollWebDrain() {
      if (!this.useWebDrain()) {
         return false;
      } else {
         int chance = this.webDrainChance();
         if (chance <= 0) {
            return false;
         } else {
            return chance >= 100 ? true : ThreadLocalRandom.current().nextDouble() * 100.0 < chance;
         }
      }
   }

   public boolean rollJumpReset() {
      int chance = this.jumpResetChance();
      if (chance <= 0) {
         return false;
      } else {
         return chance >= 100 ? true : ThreadLocalRandom.current().nextDouble() * 100.0 < chance;
      }
   }

   public boolean rollCounterStun() {
      int chance = this.counterStunChance();
      if (chance <= 0) {
         return false;
      } else {
         return chance >= 100 ? true : ThreadLocalRandom.current().nextDouble() * 100.0 < chance;
      }
   }

   public boolean rollStunSlamChanceOnly() {
      int chance = this.stunSlamChance();
      if (chance <= 0) {
         return false;
      } else {
         return chance >= 100 ? true : ThreadLocalRandom.current().nextDouble() * 100.0 < chance;
      }
   }

   public boolean rollStunSlam() {
      if (!this.useStunSlam()) {
         return false;
      } else {
         int chance = this.stunSlamChance();
         if (chance <= 0) {
            return false;
         } else {
            return chance >= 100 ? true : ThreadLocalRandom.current().nextDouble() * 100.0 < chance;
         }
      }
   }
}
