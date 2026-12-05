package vexbot.bot.ai;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BooleanSupplier;
import net.minecraft.class_1263;
import net.minecraft.class_1268;
import net.minecraft.class_1282;
import net.minecraft.class_1297;
import net.minecraft.class_1304;
import net.minecraft.class_1308;
import net.minecraft.class_1309;
import net.minecraft.class_1324;
import net.minecraft.class_1511;
import net.minecraft.class_1542;
import net.minecraft.class_1569;
import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1747;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1937;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_2378;
import net.minecraft.class_238;
import net.minecraft.class_2398;
import net.minecraft.class_243;
import net.minecraft.class_2480;
import net.minecraft.class_2586;
import net.minecraft.class_2595;
import net.minecraft.class_2627;
import net.minecraft.class_2818;
import net.minecraft.class_2960;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3489;
import net.minecraft.class_3719;
import net.minecraft.class_5134;
import net.minecraft.class_6862;
import net.minecraft.class_7924;
import net.minecraft.class_8111;
import net.minecraft.class_9334;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vexbot.bot.BotManager;
import vexbot.bot.InventoryWatcher;
import vexbot.bot.perf.BotAiTier;
import vexbot.bot.perf.BotAiTierResolver;
import vexbot.compat.McCompat;
import vexbot.fakeplayer.bot.BotPlayerActionPack;
import vexbot.march.TeamMarch;
import vexbot.march.TeamMine;
import vexbot.march.TeamSurround;
import vexbot.nullsys.NullGrief;
import vexbot.path.PathWalker;
import vexbot.perf.LagMinimizer;
import vexbot.platform.Internals;
import vexbot.settings.TechniqueConfig;
import vexbot.stats.Stats;
import vexbot.team.TeamFormationOrders;
import vexbot.team.TeamManager;
import vexbot.team.TeamTactics;
import vexbot.team.TeamTargetBalancer;
import vexbot.util.BotCommands;
import vexbot.util.BotMath;
import vexbot.util.BrainLanes;
import vexbot.util.ElytraFlight;
import vexbot.util.EquipmentSync;
import vexbot.util.InventoryUtils;
import vexbot.util.LavaRisk;
import vexbot.util.LedgeGuard;
import vexbot.util.MeleeWallGuard;
import vexbot.util.MeleeWeaponGuard;
import vexbot.util.SwapEngine;
import vexbot.util.UseSlowdown;
import vexbot.util.WebDetect;
import vexbot.voice.VoiceLines;

public class SwordPvpController {
   private static final Logger LOGGER = LoggerFactory.getLogger("VexBot-AI");
   private double attackRange = 3.0;
   private static final double FAR_PEARL_RANGE = 12.0;
   private static final float PEARL_ESCAPE_FLOOR = 6.0F;
   private static final double SPEARMACE_OPENER_MIN = 10.0;
   private static final double SPEARMACE_OPENER_MAX = 30.0;
   private static final double FAR_PEARL_MAX = 36.0;
   private static final float AIM_HEAD_MAX_ROT_PER_TICK = 32.0F;
   private static final double RANGED_MIN = 7.0;
   private static final double RANGED_MAX = 20.0;
   private final class_3222 bot;
   private final MinecraftServer server;
   private final WTapController wTap;
   private final PathFollower pathFollower;
   private final ArmorManager armorManager;
   private final OffhandManager offhandManager;
   private final ShieldController shieldController;
   private final WeaponSelector weaponSelector;
   private final RangedController rangedController;
   private final HealingController healingController;
   private final LoadoutManager loadoutManager;
   private final StrafeController strafeController;
   private final ApproachStyle approachStyle = new ApproachStyle();
   private final FightState fightState = new FightState();
   private final SwingReach swingReach = new SwingReach();
   private final PotionController potionController;
   private final BunnyHopController bunnyHopController;
   private final CobwebEscapeController cobwebEscapeController;
   private final ChorusEscapeController chorusEscapeController;
   private final BubbleWebController bubbleWebController;
   private final RocketlessElytraController rocketlessElytraController;
   private final FireEscapeController fireEscapeController;
   private final CobwebTrapController cobwebTrapController;
   private final WaterBucketClutchController waterBucketClutchController;
   private final WebDrainController webDrainController;
   private final ElytraMaceController elytraMaceController;
   private final ElytraSpearController elytraSpearController;
   private final WindBurstElytraController windBurstElytraController;
   private final TridentMaceController tridentMaceController;
   private final RiptideChaseController riptideChaseController;
   private final SpearDashController spearDashController;
   private final MaceController maceController;
   private final SpearMaceController spearMaceController;
   private boolean lastMaceComboWasSpear = false;
   private final PearlCatchController pearlCatchController;
   private final PredictionWebController predictionWebController;
   private final HeadWebController headWebController;
   private final MendingController mendingController;
   private int mendDisengageTicks = 0;
   private static final int MEND_DISENGAGE_TICKS = 30;
   private int mendDisengageCooldown = 0;
   private static final int MEND_DISENGAGE_COOLDOWN = 200;
   private boolean mendIntent = false;
   private static final float MEND_INTENT_MIN_HP = 12.0F;
   private boolean waitsForDive = false;
   private final ScaffoldController scaffoldController;
   private final BoatTravelController boatTravelController;
   private final JumpPlaceController jumpPlaceController;
   private final TunnelController tunnelController;
   private final OrbitalStrikeController orbitalStrikeController;
   private final MaceDiveForecast diveForecast;
   private final MaceTotemGuard maceTotemGuard;
   private final SpearBrace spearBrace;
   private class_1309 fallDiver = null;
   private final IdleHumanizer idleHumanizer;
   private boolean maceTotemUp = false;
   private final CartController cartController;
   private final SwapTechniques swapTechniques;
   private int blockingTicks = 0;
   private int backstabTicks = 0;
   private int shieldHoldTicks = 0;
   private int idleNavTick = Integer.MIN_VALUE;
   private int shieldReraiseCd = 0;
   private static final int SHIELD_RERAISE_COOLDOWN = 30;
   private final CrossbowChargeController crossbowChargeController;
   private final CrystalPvpController crystalPvpController;
   private final AnchorPvpController anchorPvpController;
   private final EnderPearlController enderPearlController;
   private final ComboBreakController comboBreakController;
   private final ElytraFollowController elytraFollowController;
   private final RestockController restockController;
   private final ShulkerRaidController shulkerRaidController;
   private final WanderController wanderController;
   private class_1309 target;
   private int stanceStuckTicks = 0;
   private int consumableHeldTicks = 0;
   private int tickCount;
   private boolean prevMacePvpActive = false;
   private final Set<Long> ffaLooted = new HashSet<>();
   private class_2338 ffaChestTarget;
   private int ffaRescanCooldown = 0;
   private int ffaLootCooldown = 0;
   private static final int FFA_LOOT_INTERVAL = 2;
   private boolean ffaChestOpened = false;
   private float ffaChopProgress = 0.0F;
   private static final int FFA_CHOP_MAX_TICKS = 40;
   private class_1309 lastCombatTarget = null;
   private int killLootTicks = 0;
   private class_243 killLootPos = null;
   private UUID killLootDropId = null;
   private int killLootDropTicks = 0;
   private int ffaDropCooldown = 0;
   private final Set<UUID> ownJunkDrops = new HashSet<>();
   private static final int DROP_PICKUP_TIMEOUT = 200;
   private UUID ffaPickupDropId = null;
   private int ffaPickupTicks = 0;
   private UUID containerPickupId = null;
   private int containerPickupTicks = 0;
   private static final int MAX_BOTS_PER_CHEST = 3;
   private static final Map<Long, Map<String, Long>> ffaChestClaims = new ConcurrentHashMap<>();
   private boolean offhandWantShield = false;
   private boolean offhandShieldMode = true;
   private volatile String revengeTargetName = null;
   private class_1309 revengeMobTarget = null;
   private class_1309 escortThreat = null;
   private static final double ESCORT_LEASH = 32.0;
   private boolean jumpedForCrit = false;
   private int critJumpTick = 0;
   private int critSwingHold = 0;
   private boolean pendingAttack = false;
   private boolean swingIsMiss = false;
   private float meleeForwardImpulse = 1.0F;
   private float meleeStrafeImpulse = 0.0F;
   private static final double MACE_DIVE_HEIGHT_MIN = 3.0;
   private static final double MACE_DIVE_HORIZ_SQR = 12.25;
   private static final double MACE_DIVE_FALL_VEL = -0.3;
   private static final int FALL_SHIELD_TICKS = 10;
   private static final double FALL_SHIELD_HOLD_HORIZ_SQR = 20.25;
   private static final double FALL_SHIELD_LAND_HEIGHT = 0.5;
   private static final int FALL_SHIELD_MAX_HOLD = 80;
   private static final int FALL_SHIELD_LEAD_TICKS = 10;
   private static final int DIVE_WAIT_TICKS = 14;
   private static final int MACE_DODGE_TICKS = 10;
   private static final int MACE_DODGE_REFRESH = 5;
   private int dodgeTicksLeft = 0;
   private int fallShieldTicksLeft = 0;
   private boolean fallDiveActive = false;
   private int fallShieldHoldTicks = 0;
   private float dodgeYaw = 0.0F;
   private boolean fallShieldUsesOffhand = false;
   private int mainHandShieldSlot = -1;
   private int mainHandShieldSrc = -1;
   private boolean wTapThisCycle = true;
   private boolean critThisCycle = true;
   private boolean comboThisCycle = false;
   private boolean comboOpenThisCycle = false;
   private int reactionCountdown = -1;
   private final AxeController axeController;
   private int healPunishWindow = 0;
   private int armorPunishWindow = 0;
   private int targetPingMs = 0;
   private boolean targetHighPing = false;
   private int answerSwingWindow = 0;
   private float prevTargCharge = 0.0F;
   private int hitSelectHold = 0;
   private boolean hitSelectThisCycle = false;
   private int oppJumpResets = 0;
   private int uppercutRolledChain = -1;
   private boolean uppercutThisChain = false;
   private int jrJitter = 0;
   private int noKbHoldW = 0;
   private int prevTargetHurtTime = 0;
   private int targetHitObserve = 0;
   private float comboCadenceBoost = 0.0F;
   private int releaseAfterHit = 0;
   private int sprintHitHold = 0;
   private int shieldBaitCooldown = 0;
   private int overextendWindow = 0;
   private static final float JR_CHARGE_THRESHOLD = 0.85F;
   private static final double JR_RANGE = 3.5;
   private static final double JR_FACING_DOT = 0.7;
   private static final int JR_COOLDOWN_TICKS = 15;
   private int jumpResetCooldown = 0;
   private static final Random RNG = new Random();
   private static final float COMBO_ATTACK_AT = 1.0F;
   private static final int MAX_COMBO_CHAIN = 12;
   private static final double COMBO_OPEN_CHANCE = 0.05;
   private boolean inCombo = false;
   private int comboHitsLeft = 0;
   private static final float FINISH_HP = 10.0F;
   private class_243 fleeLastPos = null;
   private class_1297 fleeLastTarget = null;
   private int fleeLastTick = -1;
   private class_243 fleeVel = class_243.field_1353;
   private static final double COMBO_SPACING = 2.7;
   private static final float COMBO_STRAFE_ANGLE = 34.0F;
   private static final float COMBO_STRAFE_SCALE = 0.55F;
   private static final int GOLDEN_RULE_MAX_WAIT = 6;
   private int swingHold = 0;
   private boolean prevTargetOnGround = true;
   private class_1309 readTarget = null;
   private int targetLandWindow = 0;
   private static final int CRIT_DEFLECT_WINDOW = 3;
   private boolean prevTargetBlocking = false;
   private int mirrorPunishWindow = 0;
   private static final int MIRROR_PUNISH_TICKS = 5;
   private boolean prevShieldDisabled = false;
   private static final float SHIELD_BROKEN_ADVANCE = 0.45F;
   private boolean shieldBrokenNow = false;
   private int autoCritWindow = 0;
   private static final int AUTO_CRIT_TICKS = 8;
   private int critFollowUpWindow = 0;
   private static final int CRIT_FOLLOWUP_TICKS = 12;
   private static final double CRIT_PUNISH_RANGE = 2.6;
   private int critChainWindow = 0;
   private static final int CRIT_CHAIN_TICKS = 30;
   private static final double CRIT_CHAIN_RANGE = 3.4;
   private static final float CRIT_CHAIN_JUMP_CHARGE = 0.55F;
   private static final float CRIT_MIN_CHARGE = 0.92F;
   private static final double CRIT_ZONE_MAX = 2.0;
   private int prevHurtTime = 0;
   private boolean jumpResetPending = false;
   private int crouchDodgeTicks = 0;
   private static final int CROUCH_DODGE_TICKS = 3;
   private static final int KNOCKBACK_MAX_TICKS = 10;
   private int knockbackTicks = 0;
   private static final int GROUND_KB_YIELD_TICKS = 1;
   private int kbYieldWindow = 0;
   private static final int COUNTER_STUN_TICKS = 8;
   private int counterStunWindow = 0;
   private static final int COMBO_LOCK_HITS = 3;
   private static final int COMBO_LOCK_WINDOW = 40;
   private int comboLockHits = 0;
   private int comboLockDecay = 0;
   private final String botName;
   private vexbot.EffectiveSettings effectiveSettings;
   private BotAiTier aiTier = BotAiTier.FULL;
   private double dist;
   private boolean specialExecuting;
   private boolean cpvpMode;
   private boolean elytraOffense;
   private boolean healing;
   private boolean cartHealthOk;
   private WeaponSelector.WeaponType weapon;
   private boolean spearMaceOffered;
   private boolean blocking;
   private boolean targetEating;
   private boolean fireEscapeBusy;
   private final BrainLanes.Slot mendSlot = new BrainLanes.Slot();
   private boolean mendCritical;
   private boolean mendWanted;
   private final BrainLanes.Slot loadoutSlot = new BrainLanes.Slot();
   static final AtomicLong FFA_VERIFY_RUNS = new AtomicLong();
   static final AtomicLong FFA_VERIFY_BAD = new AtomicLong();
   private static final double PRIORITY_MAX_BONUS = 30.0;
   private static final int KILL_DROP_TIMEOUT = 60;
   private static final double CONTAINER_PICKUP_RADIUS = 14.0;
   private static final double SHARE_REACH = 4.5;
   private String closerThanShare;
   private String closerThanRevenge;
   private float straightYaw = 0.0F;
   private float straightPitch = 0.0F;
   private static final int FEINT_DURATION_MIN = 3;
   private static final int FEINT_DURATION_MAX = 6;
   private static final int FEINT_COOLDOWN = 25;
   private int feintTimer = 0;
   private int feintCooldown = 0;
   private int feintDir = 0;
   private static final int CART_SPACE_TICKS = 30;
   private static final double CART_SPACE_DIST = 5.0;
   private int cartSpaceTicks = 0;
   private static final double LAVA_KB_REACH = 4.0;
   private static final double LAVA_AWAY_PUSH = 1.5;
   private static final double LAVA_CIRCLE_PUSH = 2.0;
   private static final double LAVA_GUARD_RANGE_SQR = 36.0;
   private static final double LAVA_CRIT_CLEAR = 2.0;
   private final LavaRisk lavaRisk = new LavaRisk();
   private class_3222 forcedRef;
   private String forcedRefName;
   private final BrainLanes.Slot pureKitSlot = new BrainLanes.Slot();
   private boolean pureSwordKit;
   private double adaptiveScore = 0.0;
   private static final int WIND_CHARGE_RESERVE = 32;
   private static final int WIND_CHARGE_RODS_PER_CHECK = 4;
   private static final double CRIT_JUMP_REACH = 2.5;
   private int critFootingTick = -1;
   private boolean critFootingOk;
   private static final int REACT_NONE = 0;
   private static final int REACT_DEFLECT = 1;
   private static final int REACT_PUNISH = 2;
   private static final int DEFLECT_WINDOW = 4;
   private static final int PUNISH_WINDOW = 14;
   private int hitReact = 0;
   private int hitReactTicks = 0;
   private int hitReactDelay = 0;
   private boolean earlyCritThisCycle = false;
   private static final float SPEAR_BRACE_MIN_HP = 8.0F;
   private boolean idleSurfacing;
   private static final float CHAIN_HP_FRACTION = 0.8F;
   private static final int CRYSTAL_AFTER_CHAIN_TICKS = 60;
   private static final int MIRROR_TICKS = 60;
   private int crystalAfterChainUntil = 0;
   private int oppAnchorTick = -10000;
   private int oppCrystalTick = -10000;
   private boolean anchorAfterCrystal = false;
   private static final double CRYSTAL_HIGH_GROUND = 1.0;
   private static final double CPVP_FOLLOW_DIST = 3.0;
   private static final double CPVP_CROWD_DIST = 1.8;
   private int cpvpStrafeDir = 1;
   private int cpvpStrafeTicks = 0;
   private static final int CPVP_ANCHOR_MIN_GAP_TICKS = 10;
   private int lastAnchorActiveTick = -10000;
   private final BrainLanes.Slot cpvpKitSlot = new BrainLanes.Slot();
   private boolean cpvpCrystalKit;
   private boolean cpvpAnchorKit;
   private static final int LOW_GROUND_RADIUS = 8;
   private static final int LOW_GROUND_MAX_DROP = 8;
   private static final int LOW_GROUND_MIN_DROP = 2;
   private static final double LOW_GROUND_PLACE_RANGE = 6.5;
   private static final double FOLLOW_ENGAGE_RANGE = 64.0;
   private static final double STANDOFF_ENTER_DIST = 0.8;
   private static final double STANDOFF_LEAVE_DIST = 1.4;
   private boolean atStandoff = false;
   private static final double SLOT_ENTER_DIST = 0.45;
   private static final double SLOT_LEAVE_DIST = 0.9;
   private boolean inFormationSlot = false;
   private float formationYaw = 0.0F;
   private boolean speedScaled = true;
   private boolean leashReturning = false;
   private boolean formationStance = false;
   private boolean holdingStandoff;

   public boolean isMendIntent() {
      return this.mendIntent;
   }

   private boolean maySpecial(boolean alreadyExecuting) {
      return alreadyExecuting || !this.mendIntent && !this.waitsForDive;
   }

   private int findHotbarTag(class_6862<class_1792> tag) {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 9; i++) {
         if (inv.method_5438(i).method_31573(tag)) {
            return i;
         }
      }

      return -1;
   }

   private static int ffaOtherClaimants(long key, long now, String me) {
      Map<String, Long> m = ffaChestClaims.get(key);
      if (m == null) {
         return 0;
      } else {
         int n = 0;

         for (Entry<String, Long> e : m.entrySet()) {
            if (!e.getKey().equals(me) && e.getValue() != null && e.getValue() > now) {
               n++;
            }
         }

         return n;
      }
   }

   public boolean isShieldBroken() {
      return this.shieldBrokenNow;
   }

   private boolean maceDiveIncoming(class_1309 target) {
      if (!vexbot.EffectiveSettings.of(this.botName).shieldOnMaceDive()) {
         return false;
      } else if (this.diveForecast.soonest() != null) {
         return true;
      } else if (target == null) {
         return false;
      } else {
         double dy = target.method_23318() - this.bot.method_23318();
         if (!(dy < 2.0) && !(dy > 24.0)) {
            if (this.fallVelY(target) > -0.15) {
               return false;
            } else {
               double dx = target.method_23317() - this.bot.method_23317();
               double dz = target.method_23321() - this.bot.method_23321();
               return Math.sqrt(dx * dx + dz * dz) <= 6.0;
            }
         } else {
            return false;
         }
      }
   }

   public SwordPvpController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.botName = bot.method_5820();
      this.server = server;
      this.wTap = new WTapController();
      this.pathFollower = new PathFollower(bot, server);
      this.armorManager = new ArmorManager(bot, server);
      this.offhandManager = new OffhandManager(bot);
      this.shieldController = new ShieldController(bot);
      this.weaponSelector = new WeaponSelector(bot);
      this.rangedController = new RangedController(bot);
      this.crossbowChargeController = new CrossbowChargeController(bot);
      this.healingController = new HealingController(bot, server);
      this.loadoutManager = new LoadoutManager(bot);
      this.strafeController = new StrafeController();
      this.potionController = new PotionController(bot, server);
      this.bunnyHopController = new BunnyHopController(bot, server);
      this.axeController = new AxeController(bot);
      this.cobwebEscapeController = new CobwebEscapeController(bot);
      this.chorusEscapeController = new ChorusEscapeController(bot, server);
      this.bubbleWebController = new BubbleWebController(bot, server);
      this.fireEscapeController = new FireEscapeController(bot);
      this.cobwebTrapController = new CobwebTrapController(bot, server);
      this.waterBucketClutchController = new WaterBucketClutchController(bot);
      this.webDrainController = new WebDrainController(bot);
      this.elytraMaceController = new ElytraMaceController(bot, server);
      this.elytraSpearController = new ElytraSpearController(bot, server);
      this.windBurstElytraController = new WindBurstElytraController(bot, server);
      this.elytraMaceController.setOnSmashLanded(this.windBurstElytraController::armAfterSmash);
      this.rocketlessElytraController = new RocketlessElytraController(bot, server);
      this.rocketlessElytraController.setOnSmashLanded(this.windBurstElytraController::armAfterSmash);
      this.tridentMaceController = new TridentMaceController(bot, server);
      this.riptideChaseController = new RiptideChaseController(bot, server);
      this.spearDashController = new SpearDashController(bot, server);
      this.maceController = new MaceController(bot, server);
      this.spearMaceController = new SpearMaceController(bot, server);
      this.spearBrace = new SpearBrace(bot, this.botName);
      this.pearlCatchController = new PearlCatchController(bot, server);
      this.predictionWebController = new PredictionWebController(bot, server);
      this.headWebController = new HeadWebController(bot, server);
      this.mendingController = new MendingController(bot, server);
      this.scaffoldController = new ScaffoldController(bot, server);
      this.boatTravelController = new BoatTravelController(bot, server);
      this.jumpPlaceController = new JumpPlaceController(bot, server);
      this.tunnelController = new TunnelController(bot, server);
      this.orbitalStrikeController = new OrbitalStrikeController(bot, server);
      this.diveForecast = new MaceDiveForecast(bot, this.botName);
      this.maceTotemGuard = new MaceTotemGuard(bot, this.botName, this.diveForecast);
      this.idleHumanizer = new IdleHumanizer(bot, server, this.botName);
      this.cartController = new CartController(bot, server);
      this.swapTechniques = new SwapTechniques(bot);
      this.crystalPvpController = new CrystalPvpController(bot, server);
      this.anchorPvpController = new AnchorPvpController(bot, server);
      this.enderPearlController = new EnderPearlController(bot, server);
      this.comboBreakController = new ComboBreakController(bot, server);
      this.elytraFollowController = new ElytraFollowController(bot, server);
      this.restockController = new RestockController(bot, server, this.enderPearlController);
      this.shulkerRaidController = new ShulkerRaidController(bot, server);
      this.wanderController = new WanderController(bot, server);
      this.healingController.setGapTools(this.enderPearlController, this.cobwebTrapController);
   }

   public void tick() {
      this.tickBody();
      this.lavaFinal();
   }

   private void tickBody() {
      this.tickCount++;
      if (this.target != null) {
         this.targetVelocity();
      }

      ElytraFlight.guard(this.bot);
      InvisibleSuitUp.tick(this.bot);
      BotHide.tick(this.bot, this.botName);
      UseSlowdown.tick(this.bot);
      if (BotHide.drinking(this.botName)) {
         BotCommands.stopMoving(this.server, this.botName);
      } else {
         this.fireEscapeBusy = this.fireEscapeController.isActive() && this.fireEscapeController.tick();
         if (vexbot.BotSettings.movementFrozen) {
            BotCommands.stopMoving(this.server, this.botName);
         }

         if (BotManager.getLookOrder(this.botName) != null) {
            this.shieldController.reset();
            BotCommands.stopMoving(this.server, this.botName);
            this.bot.method_5728(false);
            BotManager.tickLookAt(this.bot, this.server);
         } else {
            this.diveForecast.update();
            this.maceTotemUp = this.maceTotemGuard.tick(this.tickCount);
            this.setSpeedScale(1.0F);
            class_3222 leashBoss = this.onOrderedFight() ? null : TeamFormationOrders.leashTarget(this.server, this.bot, this.leashReturning);
            this.leashReturning = leashBoss != null;
            if (leashBoss != null) {
               this.releaseFormationStance();
               this.shieldController.reset();
               this.escortThreat = null;
               this.elytraFollowController.land();
               class_1309 prevTarget = this.target;
               this.target = leashBoss;
               this.pathFollower.chase(leashBoss.method_73189(), leashBoss.method_73189());
               this.target = prevTarget;
               this.bot.method_5847(this.bot.method_36454());
               this.bot.method_5728(true);
               BotManager.tickLookAt(this.bot, this.server);
            } else {
               String followTarget = BotManager.getFollowTarget(this.botName);
               if (followTarget != null) {
                  this.escortThreat = this.resolveEscortThreat(followTarget);
                  if (this.escortThreat == null) {
                     this.shieldController.reset();
                     this.tickFollow(followTarget);
                     return;
                  }

                  this.releaseFormationStance();
                  this.elytraFollowController.land();
               } else {
                  this.escortThreat = null;
                  this.elytraFollowController.land();
                  this.releaseFormationStance();
               }

               if (BotManager.isInFfaLootMode(this.botName)) {
                  boolean geared = this.ffaGeared();
                  if (!geared) {
                     if (this.tickFfaLoot()) {
                        return;
                     }
                  } else if (this.ffaChestTarget != null) {
                     this.releaseChest(false);
                  }

                  if (this.tickFfaPickup(geared)) {
                     return;
                  }
               } else if (this.ffaChestTarget != null) {
                  this.releaseChest(false);
               }

               try {
                  if (this.tickReadAndEscape()) {
                     return;
                  }

                  if (this.tickUpkeep()) {
                     return;
                  }

                  if (this.tickSurvival()) {
                     return;
                  }

                  if (this.tickNoTarget()) {
                     return;
                  }

                  if (this.tickSpecials()) {
                     return;
                  }

                  if (this.tickWeaponChoice()) {
                     return;
                  }

                  if (this.tickMeleeOpeners()) {
                     return;
                  }

                  if (!this.tickMeleeReads()) {
                     this.tickMeleeExchange();
                     return;
                  }
               } finally {
                  this.enforceConsumingMovementLimits();
                  if (this.jumpedForCrit || this.critSwingHold > 0) {
                     this.sprintOffForCrit();
                     if (this.critSwingHold > 0) {
                        this.critSwingHold--;
                     }
                  } else if (this.sprintHitHold > 0) {
                     this.meleeMove(this.botName, 1.0F, 0.0F);
                     this.bot.method_5728(true);
                     BotCommands.setSprinting(this.server, this.botName, true);
                     this.sprintHitHold--;
                  }
               }
            }
         }
      }
   }

   private boolean tickReadAndEscape() {
      this.effectiveSettings = vexbot.EffectiveSettings.of(this.botName);
      this.attackRange = this.effectiveSettings.attackRange();
      this.applyReachAttribute();
      float offhandHp = this.bot.method_6032();
      vexbot.BotSettings.OffhandPreference offhandPref = this.effectiveSettings.offhandPreference();
      if (offhandPref == vexbot.BotSettings.OffhandPreference.TOTEM) {
         this.offhandShieldMode = false;
         this.offhandWantShield = false;
      } else if (offhandPref == vexbot.BotSettings.OffhandPreference.SHIELD) {
         float totemHp = (float)(this.effectiveSettings.offhandTotemHearts() * 2.0);
         if (this.offhandShieldMode) {
            if (offhandHp <= totemHp) {
               this.offhandShieldMode = false;
            }
         } else if (offhandHp >= totemHp + 4.0F) {
            this.offhandShieldMode = true;
         }

         this.offhandWantShield = this.offhandShieldMode;
      } else {
         float offhandLowHp = this.effectiveSettings.retreatHp(this.bot);
         if (this.offhandShieldMode) {
            if (offhandHp <= offhandLowHp) {
               this.offhandShieldMode = false;
            }
         } else if (offhandHp >= offhandLowHp + 4.0F) {
            this.offhandShieldMode = true;
         }

         this.offhandWantShield = this.offhandShieldMode && this.pureSwordKit();
      }

      if (!this.offhandWantShield) {
         this.offhandManager.tickTotem();
      }

      this.enderPearlController.tickPearlState(this.target);
      boolean sleepSkip = this.aiTier == BotAiTier.SLEEP && this.target == null && this.bot.field_6235 == 0 && (this.tickCount & 3) != 0;
      if (!sleepSkip) {
         class_1309 before = this.target;
         this.target = this.findTarget();
         if (this.target != null && before == null) {
            VoiceLines.say(this.bot, VoiceLines.Event.FIGHT);
         }
      }

      this.dist = this.target != null ? this.bot.method_5739(this.target) : Double.MAX_VALUE;
      this.fightState.tick(this.bot, this.target);
      if (!this.fightState.beingCombod()) {
         this.uppercutRolledChain = -1;
      }

      boolean macePvpActive = this.maceController.isExecuting()
         || this.elytraMaceController.isExecuting()
         || this.tridentMaceController.isExecuting()
         || this.elytraSpearController.isExecuting()
         || this.spearMaceController.isExecuting()
         || this.pearlCatchController.isExecuting()
         || this.rocketlessElytraController.isExecuting()
         || this.windBurstElytraController.isExecuting();
      this.specialExecuting = macePvpActive
         || this.cartController.isExecuting()
         || this.crystalPvpController.isExecuting()
         || this.anchorPvpController.isExecuting()
         || this.spearMaceController.isExecuting()
         || this.elytraMaceController.isExecuting()
         || this.windBurstElytraController.isExecuting()
         || this.tridentMaceController.isExecuting()
         || this.pearlCatchController.isExecuting()
         || this.riptideChaseController.isExecuting()
         || this.spearDashController.isExecuting();
      if (!sleepSkip) {
         this.aiTier = BotAiTierResolver.resolve(this.bot, this.target, this.dist, macePvpActive, this.specialExecuting);
      }

      this.cpvpMode = this.aiTier == BotAiTier.FULL && this.inCrystalPvpMode(this.target);
      boolean freshHit = this.bot.field_6235 > this.prevHurtTime;
      this.prevHurtTime = this.bot.field_6235;
      if (freshHit) {
         this.noteBlastFrom(this.target);
         this.kbYieldWindow = 1;
         this.comboLockHits++;
         this.comboLockDecay = 40;
         this.chooseHitReaction(this.cpvpMode, this.specialExecuting);
         if (this.hitReact == 0 && this.counterStunWindow == 0 && this.isHardIncomingHit() && vexbot.EffectiveSettings.of(this.botName).rollCounterStun()) {
            this.counterStunWindow = 8;
            this.sprintHitHold = 0;
            this.releaseAfterHit = 0;
            this.sprintOffForCrit();
            if (this.bot.method_24828()) {
               BotCommands.jumpOnce(this.server, this.botName);
            }
         }
      } else if (this.kbYieldWindow > 0) {
         this.kbYieldWindow--;
      }

      if (this.counterStunWindow > 0) {
         this.counterStunWindow--;
      }

      if (this.hitReactTicks > 0 && --this.hitReactTicks == 0) {
         this.hitReact = 0;
      }

      if (this.noKbHoldW > 0 && this.kbYieldWindow == 0) {
         this.noKbHoldW--;
      }

      if (this.comboLockDecay > 0) {
         this.comboLockDecay--;
      } else {
         this.comboLockHits = 0;
      }

      this.jumpResetPending = false;
      if (this.cpvpMode || this.specialExecuting) {
         this.crouchDodgeTicks = 0;
      }

      boolean crouch = this.crouchDodgeTicks > 0 || BotHide.crouching(this.botName);
      if (this.bot.method_5715() != crouch) {
         this.bot.method_5660(crouch);
      }

      if (this.crouchDodgeTicks > 0) {
         this.crouchDodgeTicks--;
      }

      if (this.aiTier != BotAiTier.SLEEP && this.tickCount % 100 == 0 && vexbot.BotSettings.gameLogs == vexbot.BotSettings.GameLogs.DETAILED) {
         class_1309 lastHurtBy = this.bot.method_6065();
         LOGGER.info(
            "[VexBot-AI] {} | hp={} | tier={} | revengeTarget={} | autoTarget={} | lastHurtBy={} | playerCount={}",
            new Object[]{
               this.botName,
               this.bot.method_6032(),
               this.aiTier,
               this.revengeTargetName,
               this.effectiveSettings.autoTarget(),
               lastHurtBy != null ? lastHurtBy.method_5477().getString() : "null",
               this.bot.method_51469().method_18456().size()
            }
         );
      }

      if (this.prevMacePvpActive && !macePvpActive) {
         this.waterBucketClutchController.suppressThisFall();
      }

      this.prevMacePvpActive = macePvpActive;
      if (!macePvpActive && !this.cpvpMode && this.waterBucketClutchController.tick()) {
         return true;
      } else if (this.fireEscapeBusy) {
         return true;
      } else if (this.effectiveSettings.fireEscape() && this.fireEscapeController.tick()) {
         return true;
      } else if (!this.bubbleWebController.isActive() && this.chorusEscapeController.tick()) {
         return true;
      } else if (!this.bubbleWebController.isActive() && this.cobwebEscapeController.tick()) {
         this.shieldController.reset();
         return true;
      } else {
         return false;
      }
   }

   private boolean tickUpkeep() {
      this.waitsForDive = false;
      if (this.webDrainController.tick(this.target)) {
         return true;
      } else {
         if (this.aiTier != BotAiTier.SLEEP) {
            this.crystalPvpController.tickDetap(this.target);
         }

         if (this.mendSlot.due(this.bot, 4)) {
            this.mendCritical = this.mendingController.hasCriticalPiece();
            this.mendWanted = this.mendingController.wantsToMend();
         }

         boolean criticalArmour = this.mendCritical;
         this.mendIntent = this.mendWanted && this.bot.method_6032() >= 12.0F && !this.cpvpMode && !this.crystalPvpController.isExecuting();
         if (this.mendDisengageTicks > 0) {
            this.mendDisengageTicks--;
         }

         if (this.mendDisengageCooldown > 0) {
            this.mendDisengageCooldown--;
         }

         if (this.mendIntent
            && this.target != null
            && this.target.method_5805()
            && this.dist < 5.0
            && this.bot.method_6032() >= 12.0F
            && !this.specialExecuting
            && !this.mendingController.isMending()
            && this.mendDisengageTicks == 0
            && this.mendDisengageCooldown == 0) {
            this.mendDisengageTicks = 30;
            this.mendDisengageCooldown = 200;
         }

         if (this.mendDisengageTicks > 0
            && this.target != null
            && this.target.method_5805()
            && this.dist < 5.0
            && this.bot.method_6032() >= 10.0F
            && !this.cpvpMode
            && !this.crystalPvpController.isExecuting()
            && !this.specialExecuting) {
            double awayX = this.bot.method_23317() - this.target.method_23317();
            double awayZ = this.bot.method_23321() - this.target.method_23321();
            if (awayX * awayX + awayZ * awayZ > 1.0E-4) {
               float awayYaw = (float)Math.toDegrees(Math.atan2(-awayX, awayZ));
               double lookX = -Math.sin(Math.toRadians(awayYaw));
               double lookZ = Math.cos(Math.toRadians(awayYaw));
               if (!LedgeGuard.wouldFallDangerously(this.bot, lookX, lookZ, 3)) {
                  this.bot.method_36456(awayYaw);
                  this.bot.field_6241 = awayYaw;
                  this.bot.method_36457(0.0F);
                  BotCommands.setSprinting(this.server, this.botName, true);
                  BotCommands.moveForward(this.server, this.botName);
                  return true;
               }
            }

            this.mendDisengageTicks = 0;
         }

         double mendGap = criticalArmour ? 4.0 : 5.0;
         float mendHp = criticalArmour ? 10.0F : 12.0F;
         double abortGap = criticalArmour ? 3.0 : 3.5;
         float abortHp = criticalArmour ? 6.0F : 8.0F;
         boolean combatMendLull = this.target != null
            && this.target.method_5805()
            && this.dist >= mendGap
            && this.bot.method_6032() >= mendHp
            && !this.specialExecuting;
         if (this.target != null && this.target.method_5805() && !combatMendLull) {
            if (this.mendingController.isMending() && (this.dist < abortGap || this.bot.method_6032() < abortHp)) {
               this.mendingController.abortMending();
            }
         } else if (this.mendingController.tick(this.target)) {
            return true;
         }

         this.tickStanceWatchdog();
         if (!this.healingController.isHealing()
            && !this.cartController.isExecuting()
            && !this.crystalPvpController.isExecuting()
            && !this.anchorPvpController.isExecuting()
            && !this.spearMaceController.isExecuting()
            && !this.elytraMaceController.isExecuting()
            && !this.windBurstElytraController.isExecuting()
            && !this.rocketlessElytraController.isExecuting()
            && !this.elytraSpearController.isExecuting()
            && !this.tridentMaceController.isExecuting()
            && !this.pearlCatchController.isExecuting()
            && (!this.restockController.isExecuting() || !this.bot.method_6128())
            && !this.potionController.isSplashing()
            && !this.jumpedForCrit) {
            if (this.tickCount % 20 == 0) {
               this.armorManager.equipFromInventory();
            }

            if (this.tickCount % 20 == 0) {
               this.craftWindChargesFromBreezeRods();
            }

            if (this.tickCount % 20 == 10) {
               this.craftPlanksFromLogs();
            }

            this.offhandManager.tick(this.offhandWantShield);
            if (this.loadoutSlot.due(this.bot, 10)) {
               this.loadoutManager.tick();
            }
         }

         boolean isHealingNow = this.healingController.isHealing();
         double potDist = this.target != null ? this.bot.method_5739(this.target) : Double.MAX_VALUE;
         boolean potDrinking = this.potionController.tick(this.target, potDist, !isHealingNow);
         if (potDrinking && !isHealingNow) {
            this.rangedController.reset();
            this.shieldController.reset();
            return true;
         } else {
            isHealingNow = this.effectiveSettings.shieldOnMaceDive();
            boolean movementFrozen = vexbot.BotSettings.movementFrozen;
            MaceDiveForecast.Dive dive = this.diveForecast.soonest();
            class_1657 threat = dive != null ? dive.diver() : this.smashOverhead(this.target);
            if (threat != null
               && !this.spearBrace.active()
               && (dive == null || dive.ticks() > 14 && (dive.rising() || !this.hasShieldForDive()))
               && this.canGoUpNow()) {
               threat = null;
            }

            if (threat != null || this.spearBrace.active()) {
               boolean shield = this.hasShieldForDive();
               this.waitsForDive = isHealingNow && threat != null && (shield || this.spearBrace.hasSpear());
               boolean mayBrace = isHealingNow
                  && !shield
                  && !this.maceTotemUp
                  && this.aiTier == BotAiTier.FULL
                  && !this.cpvpMode
                  && !this.specialExecuting
                  && !this.healingController.isHealing()
                  && this.bot.method_6032() > 8.0F;
               if (this.spearBrace.tick(threat, mayBrace)) {
                  this.fallDiveActive = false;
                  this.fallShieldTicksLeft = 0;
                  this.dodgeTicksLeft = 0;
                  this.stopFallAttackShield();
                  if (!movementFrozen) {
                     this.meleeMove(this.botName, 0.0F, 0.0F);
                  }

                  this.bot.method_5728(false);
                  return true;
               }
            }

            boolean diveSoon = dive != null && dive.ticks() <= 10;
            if (diveSoon || this.target != null && this.isIncomingFallAttack(this.target)) {
               this.fallDiver = (class_1309)(diveSoon ? dive.diver() : this.target);
               this.fallDiveActive = true;
               this.fallShieldHoldTicks = 0;
               if (!movementFrozen && this.dodgeTicksLeft <= 5 && (!isHealingNow || !this.hasShieldForDive() && !this.spearBrace.hasSpear())) {
                  this.startMaceDodge(this.fallDiver);
               }
            }

            if (this.fallDiveActive) {
               if (this.fallDiver == null || !this.fallDiver.method_5805()) {
                  this.fallDiver = this.target;
               }

               if (isHealingNow && this.shouldHoldFallShield(this.fallDiver) && ++this.fallShieldHoldTicks <= 80) {
                  this.fallShieldTicksLeft = 10;
               } else {
                  this.fallDiveActive = false;
                  this.fallShieldHoldTicks = 0;
               }
            }

            boolean diveShieldUp = false;
            boolean comboDropped = false;
            if (!isHealingNow) {
               this.fallShieldTicksLeft = 0;
               this.stopFallAttackShield();
            } else if (this.fallShieldTicksLeft > 0) {
               if (this.specialExecuting
                  && this.fallDiver != null
                  && this.fallDiver.method_23318() - this.bot.method_23318() > 1.0
                  && this.hasShieldForDive()
                  && !this.cartController.isExecuting()
                  && !this.crystalPvpController.isExecuting()
                  && !this.anchorPvpController.isExecuting()) {
                  this.spearMaceController.reset();
                  this.elytraMaceController.reset();
                  this.windBurstElytraController.reset();
                  this.rocketlessElytraController.reset();
                  this.elytraSpearController.reset();
                  this.pearlCatchController.reset();
                  this.maceController.reset();
                  comboDropped = true;
               }

               if (this.fallDiver != null) {
                  this.faceEntity(this.fallDiver);
               } else if (this.target != null) {
                  this.lookAtTarget();
               }

               this.tickFallAttackShield();
               this.fallShieldTicksLeft--;
               diveShieldUp = this.bot.method_6115() && this.bot.method_6030().method_31574(class_1802.field_8255);
            }

            if (!isHealingNow || this.fallShieldTicksLeft <= 0) {
               this.stopFallAttackShield();
            }

            boolean mainHandShieldUp = diveShieldUp && this.bot.method_6058() == class_1268.field_5808;
            if (this.maceTotemUp && !mainHandShieldUp) {
               if (this.dodgeTicksLeft > 0 && !movementFrozen) {
                  this.tickMaceDodgeMovement();
                  this.dodgeTicksLeft--;
               }

               this.maceTotemGuard.reassert();
               return true;
            } else if (!diveShieldUp || this.specialExecuting && !comboDropped) {
               if (this.dodgeTicksLeft > 0 && !movementFrozen) {
                  this.tickMaceDodgeMovement();
                  this.dodgeTicksLeft--;
                  return true;
               } else {
                  return false;
               }
            } else {
               this.dodgeTicksLeft = 0;
               if (!movementFrozen) {
                  this.meleeMove(this.botName, 0.0F, 0.0F);
               }

               this.bot.method_5728(false);
               return true;
            }
         }
      }
   }

   private boolean tickSurvival() {
      boolean inCombat = this.target != null;
      boolean crystalling = this.crystalPvpController.isExecuting() || this.cpvpMode;
      boolean safeStyle = this.effectiveSettings.playStyle() == vexbot.BotSettings.PlayStyle.SAFE;
      boolean bubbleBadSpot = this.comboLockHits >= 3 || this.bot.method_6032() <= this.effectiveSettings.retreatHp(this.bot);
      if ((
            this.bubbleWebController.isActive()
               || this.target != null && !this.cpvpMode && !crystalling && safeStyle && bubbleBadSpot && this.bubbleWebController.canStart()
         )
         && this.bubbleWebController.tick(this.target, this.healingController, this.enderPearlController)) {
         return true;
      } else {
         boolean comboLocked = this.comboLockHits >= 3;
         boolean elytraExecuting = this.elytraMaceController.isExecuting()
            || this.windBurstElytraController.isExecuting()
            || this.rocketlessElytraController.isExecuting()
            || this.elytraSpearController.isExecuting();
         this.elytraOffense = this.target != null
            && this.aiTier == BotAiTier.FULL
            && !this.cpvpMode
            && this.effectiveSettings.useElytraMace()
            && (elytraExecuting || comboLocked && this.elytraMaceController.hasGearForCombo());
         boolean holdHealForOffense = this.elytraOffense
            && this.offhandManager.hasTotemInOffhand()
            && (elytraExecuting || !this.targetIsEating())
            && !this.healingController.starving();
         float retreatHp = this.effectiveSettings.retreatHp(this.bot);
         if (this.target != null
            && !crystalling
            && this.comboBreakController.tick(this.target, this.fightState, this.effectiveSettings, this.enderPearlController)) {
            return true;
         } else {
            boolean criticalHp = this.bot.method_6032() <= 6.0F;
            if (this.target != null
               && !crystalling
               && (!holdHealForOffense || criticalHp)
               && this.bot.method_6032() <= retreatHp
               && !this.targetIsEating()
               && !this.totemSacrificeActive(this.target)
               && this.effectiveSettings.useEnderPearl()
               && this.enderPearlController.tryThrow(this.target)) {
               this.shieldController.reset();
               this.healingController.requestSyncHeal();
               return true;
            } else {
               CartController.PostInsta afterInsta = this.target != null && !crystalling
                  ? this.cartController.takePostInstaMove()
                  : CartController.PostInsta.NONE;
               if (afterInsta == CartController.PostInsta.HEAL) {
                  this.healingController.requestSyncHeal();
                  if (this.effectiveSettings.useEnderPearl() && !this.targetIsEating() && this.enderPearlController.tryThrow(this.target)) {
                     this.shieldController.reset();
                     return true;
                  }
               } else if (afterInsta == CartController.PostInsta.SPACE) {
                  this.cartSpaceTicks = 30;
               }

               if (this.cartSpaceTicks > 0) {
                  this.cartSpaceTicks--;
                  if (this.target != null && this.bot.method_24828() && this.bot.method_5739(this.target) < 5.0) {
                     this.lookAtTarget();
                     this.bot.method_5728(false);
                     if (this.meleeBack(this.botName)) {
                        return true;
                     }
                  }

                  this.cartSpaceTicks = 0;
               }

               boolean targetHealingNow = this.target != null && this.targetIsEating();
               this.healPunishWindow = 0;
               if (targetHealingNow && !crystalling && !holdHealForOffense) {
                  if (this.bot.method_6032() > 18.0F) {
                     this.healPunishWindow = 6;
                  } else {
                     this.healingController.requestSyncHeal();
                  }
               }

               if (this.target != null
                  && !crystalling
                  && !holdHealForOffense
                  && this.bot.method_6032() <= retreatHp
                  && !targetHealingNow
                  && this.target.method_6032() >= 16.0F
                  && !this.healingController.isHealing()) {
                  this.cobwebTrapController.tryEmergencyWeb(this.target);
               }

               if (this.target != null && !crystalling && (this.bot.method_6032() <= retreatHp || this.healingController.isHealing())) {
                  this.cobwebTrapController.tryPanicWeb(this.target);
               }

               if (this.healingController.starving() && !this.healingController.isHealing() && this.hasFoodInInventory()) {
                  this.spearMaceController.reset();
                  this.spearBrace.reset();
                  this.elytraMaceController.reset();
                  this.windBurstElytraController.reset();
                  this.rocketlessElytraController.reset();
                  this.elytraSpearController.reset();
                  this.pearlCatchController.reset();
                  this.maceController.reset();
               }

               if (holdHealForOffense) {
                  this.healingController.abortHealing();
                  this.healing = false;
               } else if (this.totemSacrificeActive(this.target) && !this.healingController.starving()) {
                  this.healingController.abortHealing();
                  this.healing = false;
               } else {
                  this.healingController
                     .setMaceComboAirborne(
                        !this.bot.method_24828()
                           && (
                              this.spearMaceController.isExecuting()
                                 || this.maceController.isExecuting()
                                 || this.pearlCatchController.isExecuting()
                                 || this.tridentMaceController.isExecuting()
                           )
                     );
                  this.healing = this.healingController.tick(inCombat && !crystalling, this.target, crystalling);
               }

               if (this.healing) {
                  this.shieldController.reset();
               }

               if (this.healing && this.healingController.isRetreating() && !crystalling) {
                  this.bunnyHopController.tick(true);
                  this.rangedController.cancelDraw();
                  this.shieldController.reset();
                  return true;
               } else if (TeamMarch.hasOrder(this.botName) && this.viaNav(() -> TeamMarch.tick(this.bot, this.server, this.pathFollower::chase), true)) {
                  return true;
               } else if (TeamSurround.tick(this.bot, this.server, this.pathFollower::chase)) {
                  return true;
               } else {
                  if (this.target != null && this.restockController.isExecuting()) {
                     if (this.restockController.tick(this.target)) {
                        return true;
                     }
                  } else if (this.target != null && !this.healing && !crystalling) {
                     if (this.restockController.tick(this.target)) {
                        return true;
                     }

                     if (!this.restockController.isExecuting() && this.shulkerRaidController.tick(this.target)) {
                        return true;
                     }
                  }

                  if (this.shulkerRaidController.isExecuting() && (this.healing || crystalling || this.restockController.isExecuting())) {
                     this.shulkerRaidController.reset();
                  }

                  return false;
               }
            }
         }
      }
   }

   private boolean tickNoTarget() {
      if (this.aiTier == BotAiTier.SLEEP && this.target == null) {
         if (this.idleNavTick != this.tickCount - 1) {
            this.breatheWhileIdle();
         }

         if ((this.tickCount & 3) != 0
            && this.bot.field_6235 == 0
            && this.idleNavTick != this.tickCount - 1
            && !this.restockController.isExecuting()
            && this.killLootTicks <= 0
            && this.bot.method_24828()
            && this.bot.method_18798().method_37268() < 1.0E-4) {
            return true;
         } else {
            this.inCombo = false;
            this.comboHitsLeft = 0;
            this.critChainWindow = 0;
            this.axeController.reset();
            this.jumpedForCrit = false;
            this.critSwingHold = 0;
            this.sprintHitHold = 0;
            this.releaseHotbarShield();
            this.elytraMaceController.reset();
            this.windBurstElytraController.reset();
            this.rocketlessElytraController.reset();
            this.elytraSpearController.reset();
            this.tridentMaceController.reset();
            this.riptideChaseController.reset();
            this.spearDashController.reset();
            this.maceController.reset();
            this.spearMaceController.reset();
            this.spearBrace.reset();
            this.pearlCatchController.reset();
            this.cartController.reset();
            this.swapTechniques.reset();
            this.crystalPvpController.reset();
            this.anchorPvpController.reset();
            this.shieldController.reset();
            this.rangedController.reset();
            this.cobwebTrapController.reset();
            this.predictionWebController.reset();
            this.headWebController.reset();
            this.chorusEscapeController.reset();
            this.bubbleWebController.reset();
            this.scaffoldController.reset();
            this.boatTravelController.reset();
            this.tunnelController.reset();
            this.comboBreakController.reset();
            this.orbitalStrikeController.reset();
            this.shulkerRaidController.reset();
            if (this.idleNavTick != this.tickCount - 1) {
               this.pathFollower.reset();
            }

            if (this.idleNav(NullGrief.tick(this.bot, this.server, this.pathFollower::chase))) {
               return true;
            } else if (this.tickLootThenRestock()) {
               return true;
            } else if (this.idleNav(this.tickContainerPickup())) {
               return true;
            } else if (this.restockController.tryPackLoot()) {
               return true;
            } else if (this.idleNav(TeamSurround.tick(this.bot, this.server, this.pathFollower::chase))) {
               return true;
            } else if (this.idleNav(this.viaNav(() -> TeamMarch.tick(this.bot, this.server, this.pathFollower::chase), true))) {
               return true;
            } else if (this.idleNav(TeamMine.tick(this.bot, this.server, this.pathFollower::chase))) {
               return true;
            } else if (this.idleNav(PathWalker.tick(this.bot, this.server, this.pathFollower::chase))) {
               return true;
            } else {
               boolean fetchingArmor = this.armorManager.tickNavigation();
               if (!fetchingArmor) {
                  this.idle();
               }

               return true;
            }
         }
      } else if (this.target == null) {
         this.inCombo = false;
         this.comboHitsLeft = 0;
         this.critChainWindow = 0;
         this.axeController.reset();
         this.jumpedForCrit = false;
         this.critSwingHold = 0;
         this.sprintHitHold = 0;
         this.releaseHotbarShield();
         this.elytraMaceController.reset();
         this.windBurstElytraController.reset();
         this.rocketlessElytraController.reset();
         this.elytraSpearController.reset();
         this.tridentMaceController.reset();
         this.riptideChaseController.reset();
         this.spearDashController.reset();
         this.maceController.reset();
         this.spearMaceController.reset();
         this.spearBrace.reset();
         this.pearlCatchController.reset();
         this.cartController.reset();
         this.swapTechniques.reset();
         this.crystalPvpController.reset();
         this.anchorPvpController.reset();
         this.shieldController.reset();
         this.rangedController.reset();
         this.cobwebTrapController.reset();
         this.predictionWebController.reset();
         this.headWebController.reset();
         this.chorusEscapeController.reset();
         this.bubbleWebController.reset();
         this.scaffoldController.reset();
         this.boatTravelController.reset();
         this.tunnelController.reset();
         this.orbitalStrikeController.reset();
         this.shulkerRaidController.reset();
         if (this.idleNavTick != this.tickCount - 1) {
            this.pathFollower.reset();
         }

         if (this.tickLootThenRestock()) {
            return true;
         } else if (this.idleNav(this.tickContainerPickup())) {
            return true;
         } else if (this.restockController.tryPackLoot()) {
            return true;
         } else if (this.effectiveSettings.useCarting() && this.crossbowChargeController.tick()) {
            return true;
         } else if (this.idleNav(TeamSurround.tick(this.bot, this.server, this.pathFollower::chase))) {
            return true;
         } else if (this.idleNav(this.viaNav(() -> TeamMarch.tick(this.bot, this.server, this.pathFollower::chase), true))) {
            return true;
         } else if (this.idleNav(NullGrief.tick(this.bot, this.server, this.pathFollower::chase))) {
            return true;
         } else if (this.idleNav(TeamMine.tick(this.bot, this.server, this.pathFollower::chase))) {
            return true;
         } else if (this.idleNav(PathWalker.tick(this.bot, this.server, this.pathFollower::chase))) {
            return true;
         } else {
            boolean fetchingArmor = this.armorManager.tickNavigation();
            if (!fetchingArmor) {
               this.idle();
            }

            return true;
         }
      } else {
         return false;
      }
   }

   private boolean tickSpecials() {
      this.armorManager.resetNavigation();
      if (this.wanderController.isActive()) {
         this.wanderController.reset();
      }

      this.lastCombatTarget = this.target;
      this.updateAdaptiveStyle(this.target);
      class_243 standoff = SpreadOut.standoffFor(this.bot, this.botName, this.target);
      this.holdingStandoff = standoff != null;
      if (standoff != null) {
         this.aimAtTarget();
         double sdx = standoff.field_1352 - this.bot.method_23317();
         double sdz = standoff.field_1350 - this.bot.method_23321();
         double sd = Math.sqrt(sdx * sdx + sdz * sdz);
         if (sd < (this.atStandoff ? 1.4 : 0.8)) {
            this.pathFollower.reset();
            this.atStandoff = true;
            this.bot.method_5728(false);
         } else {
            this.atStandoff = false;
            this.pathFollower.chase(standoff, this.target.method_73189());
         }

         return true;
      } else {
         this.atStandoff = false;
         boolean diveIncoming = this.maceDiveIncoming(this.target);
         if (!this.healing && !diveIncoming && this.effectiveSettings.useScaffolding() && this.scaffoldController.tick(this.target)) {
            return true;
         } else if (!this.healing && this.boatTravelController.tick(this.target, this.dist)) {
            return true;
         } else if (!this.healing
            && !this.cpvpMode
            && (this.riptideChaseController.isExecuting() || !this.specialExecuting)
            && this.riptideChaseController.tick(this.target, this.dist)) {
            return true;
         } else if (!this.healing
            && !this.cpvpMode
            && !diveIncoming
            && (this.spearDashController.isExecuting() || !this.specialExecuting)
            && this.spearDashController.tick(this.target, this.dist)) {
            return true;
         } else if (this.healing
            || !this.effectiveSettings.techniques().pearlGrapple
            || !this.effectiveSettings.pearlChasing()
            || !this.tunnelController.stuck()
            || !this.enderPearlController.tryThrowToward(this.target) && !this.enderPearlController.tickDropIn(this.target)) {
            if (!this.healing && this.tunnelController.tick(this.target, this.dist)) {
               return true;
            } else if (!this.healing && this.effectiveSettings.useOrbitalStrike() && this.orbitalStrikeController.tick(this.target, this.dist)) {
               return true;
            } else if (this.aiTier == BotAiTier.FULL
               && !this.healing
               && !this.specialExecuting
               && !this.cpvpMode
               && this.target != null
               && this.swapTechniques.maybeSwapAttack(this.target, this.dist, this.effectiveSettings)) {
               if (this.swapTechniques.consumeLaunchFlag()) {
                  this.windBurstElytraController.armAfterSmash();
               }

               return true;
            } else {
               if (CartDoctrine.isGuideDoctrine(this.botName)) {
                  float floor = this.effectiveSettings.playStyle() == vexbot.BotSettings.PlayStyle.AGGRESSIVE ? 12.0F : 14.0F;
                  this.cartHealthOk = this.bot.method_6032() + this.bot.method_6067() >= floor || CartDoctrine.isFinishWindow(this.bot, this.target);
               } else {
                  this.cartHealthOk = this.effectiveSettings.playStyle() != vexbot.BotSettings.PlayStyle.SAFE || this.bot.method_6032() >= 14.0F;
               }

               boolean playerTarget = this.target instanceof class_1657;
               if (this.aiTier == BotAiTier.FULL
                  && !this.healing
                  && this.cartHealthOk
                  && playerTarget
                  && this.maySpecial(this.cartController.isExecuting())
                  && this.cartController.tick(this.target, this.dist)) {
                  return true;
               } else {
                  if (this.anchorPvpController.takeChainEnded()) {
                     this.crystalAfterChainUntil = this.tickCount + 60;
                  }

                  if (this.aiTier == BotAiTier.FULL && !this.healing && playerTarget) {
                     this.watchOpponentTool(this.target);
                     if (this.crystalPvpController.isExecuting()) {
                        boolean busy = this.crystalPvpController.tick(this.target, this.dist);
                        if (!this.crystalPvpController.isExecuting()) {
                           this.anchorAfterCrystal = true;
                        }

                        if (busy) {
                           if (this.crystalPvpController.isExecuting() && !this.crystalPvpController.isRepositioning()) {
                              this.cpvpFootwork(this.target, this.dist);
                           }

                           return true;
                        }
                     } else if (this.anchorPvpController.isExecuting()) {
                        this.lastAnchorActiveTick = this.tickCount;
                        if (this.anchorPvpController.tick(this.target, this.dist, false)) {
                           return true;
                        }
                     } else {
                        SwordPvpController.CpvpPick pick = this.pickCpvp(this.target);
                        if (pick == SwordPvpController.CpvpPick.CRYSTAL) {
                           if (this.crystalPvpController.tick(this.target, this.dist)) {
                              this.crystalAfterChainUntil = 0;
                              return true;
                           }

                           if (this.anchorPvpController.tick(this.target, this.dist, false)) {
                              this.lastAnchorActiveTick = this.tickCount;
                              this.anchorAfterCrystal = false;
                              return true;
                           }
                        } else {
                           if (this.anchorPvpController.tick(this.target, this.dist, pick == SwordPvpController.CpvpPick.CHAIN)) {
                              this.lastAnchorActiveTick = this.tickCount;
                              this.anchorAfterCrystal = false;
                              return true;
                           }

                           if (!this.anchorPvpController.isCoolingDown() && this.crystalPvpController.tick(this.target, this.dist)) {
                              return true;
                           }
                        }
                     }
                  }

                  if (this.cpvpMode && !this.target.method_6039()) {
                     class_243 lowGround = this.target.method_23318() > this.bot.method_23318() + 0.5 ? this.findLowGroundNearTarget(this.target) : null;
                     if (lowGround != null && this.bot.method_73189().method_1022(lowGround) > 1.5) {
                        this.pathFollower.chase(lowGround, this.target.method_73189());
                        this.lookAtTarget();
                        this.bot.method_5728(true);
                     } else if (lowGround == null && this.dist > this.attackRange) {
                        if (this.effectiveSettings.techniques().pearlGrapple
                           && this.effectiveSettings.pearlChasing()
                           && !this.spearMaceController.canCloseGap(this.dist)
                           && this.dist > 12.0
                           && this.dist < 36.0
                           && this.bot.method_6057(this.target)
                           && !this.cobwebTrapController.placedWebRecently()
                           && this.enderPearlController.tryThrowToward(this.target)) {
                           this.lookAtTarget();
                           return true;
                        }

                        if (this.effectiveSettings.useEnderPearl()
                           && this.crystalPvpController.targetInHole(this.target)
                           && this.bot.method_23318() > this.target.method_23318() + 0.5
                           && this.dist < 36.0
                           && this.bot.method_6057(this.target)
                           && this.enderPearlController.tryThrowToward(this.target)) {
                           this.lookAtTarget();
                           return true;
                        }

                        this.pathFollower.chase(this.target, this.target.method_73189());
                        this.lookAtTarget();
                        this.bot.method_5728(true);
                     } else {
                        this.pathFollower.reset();
                        this.aimAtTarget();
                        if (!this.healing && this.dist <= this.attackRange && this.bot.method_6057(this.target) && this.bot.method_7261(0.0F) >= 0.9F) {
                           this.weaponSelector.selectWeapon(this.target, Math.min(this.dist, 7.0), this.target.method_6039());
                           EquipmentSync.syncNow(this.bot);
                           this.bot.method_5728(true);
                           this.bot.method_7324(this.target);
                           McCompat.swing(this.bot, class_1268.field_5808);
                        }

                        BotCommands.stopMoving(this.server, this.botName);
                        this.bot.method_5728(false);
                     }

                     return true;
                  } else {
                     return false;
                  }
               }
            }
         } else {
            return true;
         }
      }
   }

   private boolean tickWeaponChoice() {
      if (this.aiTier == BotAiTier.FULL && !this.healing && this.effectiveSettings.useCarting() && this.crossbowChargeController.tick()) {
         return true;
      } else {
         boolean seesShield = this.axeController.tickSeesShield(this.target);
         if (this.effectiveSettings.techniques().hotbarShieldTracking && !this.healing && this.target != null) {
            if (this.shieldReraiseCd > 0) {
               this.shieldReraiseCd--;
            }

            if (this.tickCount % 20 == 0 && this.findHotbarTag(class_3489.field_42611) >= 0) {
               class_1661 inv = this.bot.method_31548();
               boolean inHotbar = false;

               for (int i = 0; i < 9; i++) {
                  if (inv.method_5438(i).method_31574(class_1802.field_8255)) {
                     inHotbar = true;
                     break;
                  }
               }

               if (!inHotbar) {
                  for (int ix = 9; ix < 36; ix++) {
                     if (inv.method_5438(ix).method_31574(class_1802.field_8255)) {
                        InventoryUtils.moveToHotbarSafe(inv, ix);
                        break;
                     }
                  }
               }
            }

            int shieldSlot = -1;
            class_1661 inv2 = this.bot.method_31548();

            for (int ixx = 0; ixx < 9; ixx++) {
               if (inv2.method_5438(ixx).method_31574(class_1802.field_8255)) {
                  shieldSlot = ixx;
                  break;
               }
            }

            boolean charging = this.dist <= 4.0 && this.target.method_5624();
            if (shieldSlot >= 0 && charging && !this.bot.method_6115() && this.shieldHoldTicks <= 0 && this.shieldReraiseCd <= 0) {
               InventoryUtils.select(inv2, shieldSlot);
               this.bot.method_6019(class_1268.field_5808);
               this.shieldHoldTicks = 10;
               this.lookAtTarget();
               return true;
            }

            if (this.shieldHoldTicks > 0) {
               this.shieldHoldTicks--;
               if (this.shieldHoldTicks == 0) {
                  this.shieldReraiseCd = 30;
               }

               if (this.shieldHoldTicks == 0 && this.bot.method_6115()) {
                  this.bot.method_6021();
               } else if (charging) {
                  this.lookAtTarget();
                  return true;
               }
            }
         } else {
            this.releaseHotbarShield();
         }

         if (this.target != null && this.target.method_6039()) {
            this.blockingTicks++;
            TechniqueConfig asCfg = this.effectiveSettings.techniques();
            if (asCfg.groundBackstab
               && !asCfg.stunSlamEnabled()
               && this.bot.method_24828()
               && this.dist <= 4.5
               && this.blockingTicks >= 8
               && this.backstabTicks < 40) {
               this.backstabTicks++;
               class_243 look = this.target.method_5720().method_1029();
               class_243 toBot = this.bot.method_73189().method_1020(this.target.method_73189()).method_1029();
               double dot = look.field_1352 * toBot.field_1352 + look.field_1350 * toBot.field_1350;
               if (!(dot < -0.17)) {
                  class_243 cross = look.method_1036(new class_243(0.0, 1.0, 0.0));
                  boolean left = cross.field_1352 * toBot.field_1352 + cross.field_1350 * toBot.field_1350 > 0.0;
                  BotCommands.setMovement(this.server, this.botName, 0.6F, left ? 1.0F : -1.0F);
                  this.lookAtTarget();
                  return true;
               }

               int sw = this.findHotbarTag(class_3489.field_42611);
               if (sw >= 0 && this.bot.method_7261(0.0F) > 0.9F) {
                  SwapEngine.syncedAttack(this.bot, sw, this.target);
                  this.backstabTicks = 0;
                  return true;
               }
            }

            if (asCfg.shieldDrain && this.bot.method_24828() && this.dist <= 3.0 && this.blockingTicks >= 15 && McCompat.invulnerableTime(this.target) <= 10) {
               int axe = this.findHotbarTag(class_3489.field_42612);
               if (axe >= 0) {
                  SwapEngine.syncedAttack(this.bot, axe, this.target);
                  return true;
               }
            }
         } else {
            this.blockingTicks = 0;
            this.backstabTicks = 0;
         }

         this.weapon = !this.healing
               && !this.cartController.isExecuting()
               && !this.crystalPvpController.isExecuting()
               && !this.anchorPvpController.isExecuting()
               && !this.spearMaceController.isExecuting()
               && !this.tridentMaceController.isExecuting()
               && !this.cobwebTrapController.isPlacing()
               && !this.jumpedForCrit
            ? this.weaponSelector.selectWeapon(this.target, this.dist, seesShield)
            : WeaponSelector.WeaponType.SWORD;
         if ((this.weapon == WeaponSelector.WeaponType.BOW || this.weapon == WeaponSelector.WeaponType.CROSSBOW) && BotManager.isInFfaLootMode(this.botName)) {
            this.weapon = this.weaponSelector.selectWeapon(this.target, Math.min(this.dist, 7.0), seesShield);
         }

         this.spearMaceOffered = false;
         if (this.aiTier == BotAiTier.FULL
            && !this.healing
            && !this.cpvpMode
            && this.dist > 10.0
            && this.dist <= 30.0
            && this.maySpecial(this.spearMaceController.isExecuting())) {
            this.spearMaceOffered = true;
            if (this.spearMaceController.tick(this.target, this.dist)) {
               this.lastMaceComboWasSpear = true;
               return true;
            }
         }

         if (this.aiTier == BotAiTier.FULL && this.cartHealthOk && !this.healing && this.cartController.wantsToChaseForCart(this.target, this.dist)) {
            this.rangedController.reset();
            this.pathFollower.chase(this.target, this.target.method_73189());
            this.lookAtTarget();
            this.bot.method_5728(true);
            this.bunnyHopController.tick(true);
            return true;
         } else if (this.healing || this.cpvpMode || this.weapon != WeaponSelector.WeaponType.BOW && this.weapon != WeaponSelector.WeaponType.CROSSBOW) {
            return false;
         } else {
            this.shieldController.reset();
            this.rangedController.tick(this.target, this.weapon);
            this.manageRangedPosition(this.dist);
            return true;
         }
      }
   }

   private boolean tickMeleeOpeners() {
      if (this.healing) {
         this.rangedController.cancelDraw();
      } else {
         this.rangedController.reset();
      }

      if (this.targetIsInWeb() && !this.botIsInWeb()) {
         this.noKbHoldW = 0;
         this.sprintHitHold = 0;
      }

      if (!this.enderPearlController.suppressesWebs() && this.predictionWebController.tick(this.target)) {
         return true;
      } else if (!this.enderPearlController.suppressesWebs() && this.headWebController.tick(this.target)) {
         return true;
      } else if (this.cobwebTrapController.tick(this.target, this.critThisCycle, this.enderPearlController.suppressesWebs())) {
         return true;
      } else if (this.hitReact != 0 && !this.elytraOffense && !this.tridentMaceController.isExecuting() && this.runHitReaction()) {
         return true;
      } else {
         boolean knockedBack = this.knockbackTicks < 10
            && (this.kbYieldWindow > 0 || this.isKnockedBack())
            && !this.tridentMaceController.isExecuting()
            && !this.elytraOffense;
         if (knockedBack) {
            if (this.noKbHoldW > 0 && !this.isHardIncomingHit()) {
               this.noKbHoldW--;
               this.knockbackTicks++;
               this.inCombo = false;
               this.aimAtTarget();
               BotCommands.setMovement(this.server, this.botName, 1.0F, 0.0F);
               if (this.critSwingHold == 0) {
                  this.bot.method_5728(true);
               }

               return true;
            } else {
               this.knockbackTicks++;
               this.inCombo = false;
               this.swingHold = 0;
               this.targetLandWindow = 0;
               this.critFollowUpWindow = 0;
               this.maceController.reset();
               this.tridentMaceController.reset();
               this.pathFollower.reset();
               this.aimAtTarget();
               if (this.counterStunWindow > 0) {
                  BotCommands.setMovement(this.server, this.botName, -1.0F, 0.0F);
                  this.sprintHitHold = 0;
                  this.sprintOffForCrit();
               } else {
                  BotCommands.stopMoving(this.server, this.botName);
                  this.bot.method_5728(false);
               }

               return true;
            }
         } else {
            this.knockbackTicks = 0;
            if (!this.cpvpMode) {
               this.tryJumpReset();
            }

            if (this.weapon == WeaponSelector.WeaponType.SWORD
               && !this.inCombo
               && this.bot.method_24828()
               && this.crouchDodgeTicks == 0
               && this.bot.method_7261(0.0F) < 0.95F
               && this.dist <= this.attackRange + 0.5
               && this.incomingCritDive()) {
               this.crouchDodgeTicks = 3;
            }

            boolean fireworksForElytraMace = this.elytraMaceController.hasFireworksForCombo();
            if (this.aiTier == BotAiTier.FULL
               && !this.healing
               && !this.cpvpMode
               && !this.spearMaceOffered
               && !this.lastMaceComboWasSpear
               && this.maySpecial(this.spearMaceController.isExecuting())) {
               this.spearMaceOffered = true;
               if (this.spearMaceController.tick(this.target, this.dist)) {
                  this.lastMaceComboWasSpear = true;
                  return true;
               }
            }

            if (this.aiTier == BotAiTier.FULL
               && !this.healing
               && !this.cpvpMode
               && this.effectiveSettings.useElytraMace()
               && this.maySpecial(this.elytraMaceController.isExecuting())
               && this.elytraMaceController.tick(this.target, this.dist)) {
               this.lastMaceComboWasSpear = false;
               return true;
            } else if (this.aiTier == BotAiTier.FULL
               && !this.healing
               && !this.cpvpMode
               && this.effectiveSettings.useElytraMace()
               && this.windBurstElytraController.tick(this.target, this.dist)) {
               this.lastMaceComboWasSpear = false;
               return true;
            } else if (this.aiTier == BotAiTier.FULL
               && !this.healing
               && !this.cpvpMode
               && this.effectiveSettings.useElytraMace()
               && !fireworksForElytraMace
               && this.maySpecial(this.rocketlessElytraController.isExecuting())
               && this.rocketlessElytraController.tick(this.target, this.dist)) {
               this.lastMaceComboWasSpear = false;
               return true;
            } else if (this.aiTier == BotAiTier.FULL
               && !this.healing
               && !this.cpvpMode
               && this.effectiveSettings.useElytraSpear()
               && this.maySpecial(this.elytraSpearController.isExecuting())
               && this.elytraSpearController.tick(this.target, this.dist)) {
               this.lastMaceComboWasSpear = false;
               return true;
            } else if (this.aiTier == BotAiTier.FULL
               && !this.healing
               && !this.cpvpMode
               && (this.tridentMaceController.isExecuting() || TridentMaceController.canAttempt(this.bot))
               && this.maySpecial(this.tridentMaceController.isExecuting())
               && this.tridentMaceController.tick(this.target, this.dist)) {
               return true;
            } else if (this.aiTier == BotAiTier.FULL
               && !this.healing
               && !this.cpvpMode
               && !this.spearMaceOffered
               && this.maySpecial(this.spearMaceController.isExecuting())
               && this.spearMaceController.tick(this.target, this.dist)) {
               this.lastMaceComboWasSpear = true;
               return true;
            } else {
               return this.aiTier == BotAiTier.FULL
                     && !this.healing
                     && !this.cpvpMode
                     && !fireworksForElytraMace
                     && this.maySpecial(this.pearlCatchController.isExecuting())
                     && this.pearlCatchController.tick(this.target, this.dist)
                  ? true
                  : this.aiTier == BotAiTier.FULL
                     && !this.healing
                     && !this.cpvpMode
                     && this.maySpecial(this.maceController.isExecuting())
                     && this.maceController.tick(this.target, this.dist);
            }
         }
      }
   }

   private boolean tickMeleeReads() {
      this.blocking = false;
      boolean swordFight = this.weapon == WeaponSelector.WeaponType.SWORD || this.weapon == WeaponSelector.WeaponType.AXE;
      if (!this.healing && swordFight) {
         boolean usingMainHandItem = this.bot.method_6115() && this.bot.method_6058() == class_1268.field_5808;
         boolean shieldAvail = this.offhandManager.hasShieldInOffhand() && !usingMainHandItem;
         if (this.comboShieldLock()) {
            this.shieldController.reset();
            this.blocking = false;
         } else {
            vexbot.BotSettings.PlayStyle style = this.effectiveSettings.playStyle();
            boolean sacrificeNow = (style == vexbot.BotSettings.PlayStyle.SAFE || style == vexbot.BotSettings.PlayStyle.DEFENSIVE)
               && shieldAvail
               && this.dist <= 4.5
               && !this.cpvpMode
               && WeaponSelector.getType(this.target.method_6047()) == WeaponSelector.WeaponType.AXE;
            this.shieldController.setSacrifice(sacrificeNow);
            if (this.shieldBaitCooldown > 0) {
               this.shieldBaitCooldown--;
            } else if (shieldAvail && this.dist <= 3.5 && !this.cpvpMode) {
               float myCharge = this.bot.method_7261(0.0F);
               float theirCharge = this.target instanceof class_1657 pl ? pl.method_7261(0.0F) : 1.0F;
               if (myCharge >= 0.3F && myCharge <= 0.6F && theirCharge >= 0.6F && this.effectiveSettings.roll()) {
                  this.shieldController.requestBait(4 + RNG.nextInt(4));
                  this.shieldBaitCooldown = 60;
               }
            }

            this.shieldController.tick(this.target, shieldAvail);
            this.blocking = this.shieldController.isBlocking();
         }
      } else {
         this.shieldController.reset();
      }

      this.targetEating = this.targetIsEating();
      if (this.target != null) {
         if (this.target != this.readTarget) {
            this.readTarget = this.target;
            this.oppJumpResets = 0;
            this.comboCadenceBoost = 0.0F;
            this.jrJitter = 0;
            this.targetHitObserve = 0;
            this.prevTargetOnGround = this.target.method_24828();
            this.prevTargetBlocking = this.target.method_6039();
            this.prevTargetHurtTime = this.target.field_6235;
            this.prevTargCharge = this.target instanceof class_1657 rp ? rp.method_7261(0.0F) : 0.0F;
         }

         boolean landedNow = !this.prevTargetOnGround && this.target.method_24828();
         this.prevTargetOnGround = this.target.method_24828();
         if (landedNow) {
            this.targetLandWindow = 3;
         } else if (this.targetLandWindow > 0) {
            this.targetLandWindow--;
         }

         if (this.critFollowUpWindow > 0) {
            this.critFollowUpWindow--;
         }

         if (this.critChainWindow > 0) {
            this.critChainWindow--;
         }

         this.axeController.tickWindows();
         boolean targetBlockingNow = this.target.method_6039();
         if (this.prevTargetBlocking
            && !targetBlockingNow
            && this.bot.method_5739(this.target) <= this.attackRange + 0.5
            && vexbot.EffectiveSettings.of(this.botName).roll()) {
            this.mirrorPunishWindow = 5;
         }

         this.prevTargetBlocking = targetBlockingNow;
         if (this.mirrorPunishWindow > 0) {
            this.mirrorPunishWindow--;
         }

         class_1799 offh = this.bot.method_6079();
         boolean shieldDisabledNow = offh.method_31574(class_1802.field_8255) && this.bot.method_7357().method_7904(offh);
         if (shieldDisabledNow
            && !this.prevShieldDisabled
            && this.bot.method_5739(this.target) <= this.attackRange + 1.0
            && vexbot.EffectiveSettings.of(this.botName).roll()) {
            this.autoCritWindow = 8;
         }

         this.prevShieldDisabled = shieldDisabledNow;
         this.shieldBrokenNow = shieldDisabledNow;
         if (shieldDisabledNow) {
            this.bot.method_5728(false);
         }

         this.healingController.setShieldBroken(shieldDisabledNow);
         if (this.autoCritWindow > 0) {
            this.autoCritWindow--;
         }

         if (this.targetArmorMissing(this.target) && this.bot.method_5739(this.target) <= 36.0) {
            this.armorPunishWindow = 20;
         } else if (this.armorPunishWindow > 0) {
            this.armorPunishWindow--;
         }

         this.targetPingMs = this.target instanceof class_3222 sp2 ? sp2.field_13987.method_52405() : 0;
         this.targetHighPing = this.targetPingMs > 100;
         if (this.target instanceof class_1657 tp) {
            float tCharge = tp.method_7261(0.0F);
            if (this.prevTargCharge - tCharge >= 0.4F
               && this.bot.method_5739(this.target) <= this.attackRange + 0.5
               && vexbot.EffectiveSettings.of(this.botName).roll()) {
               this.answerSwingWindow = 4;
            }

            this.prevTargCharge = tCharge;
         }

         if (this.answerSwingWindow > 0) {
            this.answerSwingWindow--;
         }

         if (this.effectiveSettings.playStyle() == vexbot.BotSettings.PlayStyle.BALANCED
            && this.target.method_6032() + 4.0F < this.bot.method_6032()
            && this.opponentAggressive()) {
            this.overextendWindow = 40;
         } else if (this.overextendWindow > 0) {
            this.overextendWindow--;
         }

         boolean targetFreshHurt = this.target.field_6235 > this.prevTargetHurtTime;
         this.prevTargetHurtTime = this.target.field_6235;
         if (targetFreshHurt) {
            this.targetHitObserve = 3;
         } else if (this.targetHitObserve > 0) {
            this.targetHitObserve--;
            class_243 tv = this.target.method_18798();
            double drift = Math.sqrt(tv.field_1352 * tv.field_1352 + tv.field_1350 * tv.field_1350);
            if (!this.target.method_24828() && tv.field_1351 > 0.3 && drift < 0.15) {
               if (this.oppJumpResets < 5) {
                  this.oppJumpResets++;
               }

               this.targetHitObserve = 0;
            } else if (!this.target.method_24828() && tv.field_1351 > 0.1) {
               this.comboCadenceBoost = Math.max(0.0F, this.comboCadenceBoost - 0.05F);
               this.targetHitObserve = 0;
            } else if (this.targetHitObserve == 0 && this.target.method_24828()) {
               this.comboCadenceBoost = Math.min(0.15F, this.comboCadenceBoost + 0.05F);
            }
         }
      }

      return false;
   }

   private void tickMeleeExchange() {
      if (!this.targetEating) {
         float cycleCharge = this.bot.method_7261(0.0F);
         if (cycleCharge < 0.15F) {
            this.wTapThisCycle = true;
            this.critThisCycle = true;
            this.comboThisCycle = true;
            this.reactionCountdown = -1;
            this.hitSelectThisCycle = RNG.nextInt(100) < 45;
            vexbot.EffectiveSettings cycleEs = vexbot.EffectiveSettings.of(this.botName);
            this.earlyCritThisCycle = !this.hitSelectThisCycle && cycleEs.difficultyParams().reactionMaxTicks <= 2 && cycleEs.roll();
            this.jrJitter = this.oppJumpResets >= 2 ? RNG.nextInt(4) : 0;
            this.comboOpenThisCycle = RNG.nextDouble() < 0.05;
            this.hitSelectHold = 0;
         }
      }

      if (this.dist > this.attackRange) {
         if (this.effectiveSettings.techniques().pearlGrapple
            && this.effectiveSettings.pearlChasing()
            && !this.spearMaceController.canCloseGap(this.dist)
            && this.dist > 12.0
            && this.dist < 36.0
            && this.bot.method_6032() > 6.0F
            && this.bot.method_6057(this.target)
            && !this.cobwebTrapController.placedWebRecently()
            && this.enderPearlController.tryThrowToward(this.target)) {
            if (this.bot.method_6032() <= this.bot.method_6063() - 4.0F) {
               this.healingController.requestSyncHeal();
            }

            this.lookAtTarget();
            return;
         }

         this.releaseAfterHit = 0;
         this.sprintHitHold = 0;
         boolean punishWindow = this.targetEating || this.armorPunishWindow > 0 || this.overextendWindow > 0;
         boolean maceStyleKit = this.weapon == WeaponSelector.WeaponType.MACE
            || this.spearMaceController.isExecuting()
            || this.elytraMaceController.isExecuting()
            || this.rocketlessElytraController.isExecuting()
            || this.elytraSpearController.isExecuting()
            || this.windBurstElytraController.isExecuting()
            || this.tridentMaceController.isExecuting()
            || this.maceController.isExecuting();
         boolean openingWalk = this.fightState.isOpening()
            && !punishWindow
            && !maceStyleKit
            && (this.weapon == WeaponSelector.WeaponType.SWORD || this.weapon == WeaponSelector.WeaponType.AXE);
         this.releaseAfterHit = 0;
         this.sprintHitHold = 0;
         if (openingWalk) {
            double approachStrafe = vexbot.EffectiveSettings.of(this.botName).difficultyParams().strafeAngle;
            boolean targetMoving = this.target.method_18798().method_37268() > 0.0025;
            this.approachStyle.tick(this.dist, approachStrafe, targetMoving);
            if (this.approachStyle.paused() && !this.bot.method_5799()) {
               this.pathFollower.reset();
               BotCommands.stopMoving(this.server, this.botName);
               this.bot.method_5728(false);
               this.lookAtTarget();
               return;
            }

            class_243 walkGoal = this.approachStyle.goal(this.target, this.bot.method_73189(), this.dist);
            class_243 spread = this.effectiveSettings.chaseSpread() ? ChaseSpread.offsetFor(this.bot, this.target, this.dist) : null;
            this.pathFollower.chase(spread != null ? walkGoal.method_1019(spread) : walkGoal, this.target.method_73189());
         } else {
            class_243 spread = this.effectiveSettings.chaseSpread() ? ChaseSpread.offsetFor(this.bot, this.target, this.dist) : null;
            if (spread != null) {
               this.pathFollower.chase(this.target.method_73189().method_1019(spread), this.target.method_73189());
            } else {
               this.pathFollower.chase(this.target, this.target.method_73189());
            }
         }

         this.lookAtTarget();
         if (!this.pathFollower.isSwimNav()) {
            if (punishWindow) {
               this.bot.method_5728(true);
            } else if (openingWalk) {
               double approachStrafe = vexbot.EffectiveSettings.of(this.botName).difficultyParams().strafeAngle;
               this.bot.method_5728(this.approachStyle.shouldSprint(this.dist, approachStrafe) && !this.blocking);
            } else {
               float charge = this.bot.method_7261(0.0F);
               boolean nearAttackZone = this.dist <= this.attackRange + 1.5;
               boolean wtapping = nearAttackZone && this.wTap.shouldStopSprint(charge) && this.wTapThisCycle;
               this.bot.method_5728(!wtapping && !this.blocking);
            }
         }

         if (!this.pathFollower.isSwimNav()) {
            if (this.pathFollower.runUp()) {
               this.bot.method_5728(true);
               BotCommands.setSprinting(this.server, this.botName, true);
            } else if (this.pathFollower.careful()) {
               this.bot.method_5728(false);
               BotCommands.setSprinting(this.server, this.botName, false);
            }
         }

         if (!this.cpvpMode && !this.pathFollower.isSwimNav() && (!(this.dist < 6.0) || !this.targetIsInWeb())) {
            this.bunnyHopController.tick(!openingWalk || this.approachStyle.shouldHop(this.dist));
         }

         if (!this.cpvpMode && this.effectiveSettings.placeBlocksMoving()) {
            this.jumpPlaceController.tick(this.target, this.dist);
         } else {
            this.jumpPlaceController.reset();
         }
      } else if (this.bot.method_5799() && !this.bot.method_24828()) {
         this.pathFollower.chase(this.target, this.target.method_73189());
         this.lookAtTarget();
      } else {
         this.pathFollower.reset();
         this.aimAtTarget();
         if (this.targetIsInWeb() && !this.botIsInWeb()) {
            BotCommands.stopMoving(this.server, this.botName);
            this.bot.method_5728(false);
         } else if (this.releaseAfterHit > 0 && this.sprintHitHold == 0 && !this.targetFleeing()) {
            this.releaseAfterHit--;
            BotCommands.setMovement(this.server, this.botName, 0.0F, 0.0F);
            this.bot.method_5728(false);
            BotCommands.setSprinting(this.server, this.botName, false);
         } else {
            this.updateCombatMovement(this.blocking);
         }

         if (!this.cpvpMode) {
            this.bunnyHopController.tick(false);
         }
      }

      if (!this.blocking && !this.healing && (!this.cpvpMode || this.weapon == WeaponSelector.WeaponType.AXE)) {
         this.tryAttack(this.weapon);
      }
   }

   private void enforceConsumingMovementLimits() {
      if (this.bot.method_6115()) {
         if (!this.bot.method_6047().method_57826(class_9334.field_63632)) {
            this.bot.method_5728(false);
            BotCommands.setSprinting(this.server, this.botName, false);
         }
      }
   }

   private class_1309 findTarget() {
      if (BotManager.isInFfaLootMode(this.botName)) {
         String fb = this.botName;
         vexbot.EffectiveSettings es = vexbot.EffectiveSettings.of(fb);
         return this.target instanceof class_3222 tp
               && LagMinimizer.keepsTarget(this.server, this.bot)
               && tp.method_5805()
               && !tp.method_7325()
               && (!es.ignoreCreative() || !tp.method_68878())
               && tp.method_51469() == this.bot.method_51469()
               && this.bot.method_5858(tp) <= 64.0
               && !TeamManager.isAlliedWithBot(fb, tp.method_5820())
            ? this.target
            : this.findFfaTarget(fb, es);
      } else if (this.escortThreat != null) {
         return this.escortThreat;
      } else {
         vexbot.EffectiveSettings es = vexbot.EffectiveSettings.of(this.botName);
         String forcedAttack = BotManager.getAttackTarget(this.botName);
         if (forcedAttack != null) {
            class_3222 forced = this.forcedRef != null && !this.forcedRef.method_31481() && forcedAttack.equals(this.forcedRefName)
               ? this.forcedRef
               : BotManager.resolvePlayerOrBotByName(this.server, forcedAttack);
            this.forcedRef = forced;
            this.forcedRefName = forcedAttack;
            if (forced != null
               && forced.method_5805()
               && !forced.method_7325()
               && (!es.ignoreCreative() || !forced.method_68878())
               && forced != this.bot
               && !forced.method_5820().equals(this.botName)
               && !TeamManager.isAlliedWithBot(this.botName, forced.method_5820())) {
               class_3222 hitter = this.recentHitter(es, forced);
               return hitter != null ? hitter : forced;
            }

            BotManager.clearAttackTarget(this.botName);
         }

         if (BotHide.isHiding(this.botName)) {
            return null;
         } else {
            class_1309 lastHurtBy = this.bot.method_6065();
            if (lastHurtBy instanceof class_3222 lastAttacker
               && lastAttacker.method_5805()
               && !lastAttacker.method_7325()
               && (!es.ignoreCreative() || !lastAttacker.method_68878())
               && lastAttacker != this.bot
               && !lastAttacker.method_5820().equals(this.botName)) {
               this.revengeTargetName = lastAttacker.method_5820();
            } else if (lastHurtBy != null && !(lastHurtBy instanceof class_3222) && lastHurtBy.method_5805()) {
               this.revengeMobTarget = lastHurtBy;
            }

            if (this.revengeTargetName != null && TeamManager.isAlliedWithBot(this.botName, this.revengeTargetName)) {
               this.revengeTargetName = null;
            }

            TeamManager.BotTeam team = TeamManager.getTeamForBot(this.botName);
            if (team == null) {
               if (es.revengeMode() && this.revengeTargetName != null) {
                  class_3222 attacker = this.resolveRevenge(es);
                  if (attacker != null) {
                     return attacker;
                  }
               }

               if (es.revengeMode()) {
                  class_1309 mob = this.resolveMobRevenge();
                  if (mob != null) {
                     return mob;
                  }
               }

               return es.autoTarget() ? this.findAutoTarget(es, this.botName) : null;
            } else {
               if (team.isRevengeMode() && this.revengeTargetName != null) {
                  class_3222 attacker = this.resolveRevenge(es);
                  if (attacker != null) {
                     class_3222 share = this.pinnedTarget(es, this.botName);
                     if (share != null && share != attacker && TeamTargetBalancer.isSplitTarget(this.server, team, attacker.method_5820())) {
                        if (this.shareOrCloser(share, attacker) != share) {
                           return attacker;
                        }
                     } else {
                        class_3222 near = this.nearestTeamTarget(team, es, this.botName);
                        if (near == null || near == attacker || !this.closerWins(attacker, near, true)) {
                           return attacker;
                        }
                     }
                  }
               }

               if (team.isRevengeMode()) {
                  class_1309 mob = this.resolveMobRevenge();
                  if (mob != null) {
                     return mob;
                  }
               }
               return (class_1309)(switch (team.getMode()) {
                  case ALL_PLAYERS -> this.nearestPlayer(null, es, this.botName);
                  case SPECIFIC -> this.resolveSpecificTeamTarget(team, es, this.botName);
                  case SPECIFIC_TEAMS -> this.shareOrCloser(
                     this.pinnedTarget(es, this.botName), this.nearestFromTargetTeams(team.getName(), team.getTargetTeamNames(), es)
                  );
                  case NONE -> es.autoTarget() ? this.findAutoTarget(es, this.botName) : null;
               });
            }
         }
      }
   }

   private void tickStanceWatchdog() {
      if (this.target != null && this.target.method_5805()) {
         class_1799 main = this.bot.method_6047();
         boolean consumableHeld = main.method_57826(class_9334.field_50075)
            || main.method_31574(class_1802.field_8574)
            || main.method_31574(class_1802.field_8287);
         if (!consumableHeld) {
            this.stanceStuckTicks = 0;
            this.consumableHeldTicks = 0;
         } else {
            this.consumableHeldTicks++;
            if (this.bot.method_6115()) {
               this.stanceStuckTicks = 0;
            } else {
               this.stanceStuckTicks++;
            }

            if (this.stanceStuckTicks >= 50 || this.consumableHeldTicks >= 300) {
               vexbot.VexBot.LOGGER
                  .warn(
                     "[VexBot] '{}' wedged holding {} in combat ({} ticks idle, {} held) — forced recovery.",
                     new Object[]{this.botName, main.method_7964().getString(), this.stanceStuckTicks, this.consumableHeldTicks}
                  );
               this.stanceStuckTicks = 0;
               this.consumableHeldTicks = 0;
               this.healingController.forceAbortWithLockout(80);
               this.mendingController.abortMending();
               this.predictionWebController.reset();
               this.headWebController.reset();
               MeleeWeaponGuard.ensureWeapon(this.bot);
            }
         }
      } else {
         this.stanceStuckTicks = 0;
         this.consumableHeldTicks = 0;
      }
   }

   private class_1309 findAutoTarget(vexbot.EffectiveSettings es, String botName) {
      String myName = botName;
      class_1309 best = null;
      double bestScore = Double.MAX_VALUE;
      if (es.targetPlayers() || es.targetBots()) {
         TeamManager.BotTeam myTeam = TeamManager.getTeamForBot(botName);

         for (class_3222 p : this.server.method_3760().method_14571()) {
            if (p.method_5805()
               && !p.method_7325()
               && (!es.ignoreCreative() || !p.method_68878())
               && p != this.bot
               && !p.method_5820().equals(myName)
               && (myTeam == null || !TeamManager.isAlliedWithBot(botName, p.method_5820()))) {
               boolean isBot = McCompat.tags(p).contains("vexbot");
               if (isBot ? es.targetBots() : es.targetPlayers()) {
                  double score = this.targetPriority(p);
                  if (score < bestScore) {
                     bestScore = score;
                     best = p;
                  }
               }
            }
         }
      }

      if (es.targetMobs()) {
         class_3218 var13 = this.bot.method_51469();
         if (var13 instanceof class_3218) {
            for (class_1308 mob : var13.method_8390(
               class_1308.class, this.bot.method_5829().method_1014(64.0), mobx -> mobx.method_5805() && mobx instanceof class_1569
            )) {
               double score = this.bot.method_5739(mob);
               if (mob.method_6032() <= 6.0F) {
                  score -= 10.0;
               }

               if (score < bestScore) {
                  bestScore = score;
                  best = mob;
               }
            }
         }
      }

      return best;
   }

   private class_1309 findFfaTarget(String botName, vexbot.EffectiveSettings es) {
      if (!MaceDiveForecast.VERIFY) {
         return this.findFfaTarget(botName, es, true);
      } else {
         class_1309 shortWay = this.findFfaTarget(botName, es, true);
         class_1309 longWay = this.findFfaTarget(botName, es, false);
         FFA_VERIFY_RUNS.incrementAndGet();
         if (shortWay != longWay && FFA_VERIFY_BAD.incrementAndGet() <= 50L) {
            vexbot.VexBot.LOGGER
               .warn(
                  "[PassVerify] MISMATCH ffa target of {}: short way {}, long way {}",
                  new Object[]{botName, shortWay == null ? null : shortWay.method_5820(), longWay == null ? null : longWay.method_5820()}
               );
         }

         return longWay;
      }
   }

   private class_1309 findFfaTarget(String botName, vexbot.EffectiveSettings es, boolean prune) {
      class_1309 best = null;
      double bestScore = Double.MAX_VALUE;
      TeamManager.BotTeam myTeam = TeamManager.getTeamForBot(botName);
      boolean ignoreCreative = es.ignoreCreative();
      double bx = this.bot.method_23317();
      double by = this.bot.method_23318();
      double bz = this.bot.method_23321();
      double out2 = Double.MAX_VALUE;
      double near2 = Double.MAX_VALUE;
      List<class_3222> list = this.server.method_3760().method_14571();
      MaceDiveForecast.OffGround ros = prune ? MaceDiveForecast.OffGround.of(list) : null;
      int n = ros != null ? ros.players.length : list.size();

      for (int i = 0; i < n; i++) {
         class_3222 p;
         if (ros != null) {
            double dx = ros.x[i] - bx;
            double dy = ros.y[i] - by;
            double dz = ros.z[i] - bz;
            double d2 = dx * dx + dy * dy + dz * dz;
            if (d2 > out2) {
               continue;
            }

            p = (class_3222)ros.players[i];
            if (d2 > near2 && !p.method_6115() && p.method_6032() > 6.0F) {
               continue;
            }
         } else {
            p = list.get(i);
            if (prune) {
               double dxx = p.method_23317() - bx;
               double dyx = p.method_23318() - by;
               double dzx = p.method_23321() - bz;
               double d2x = dxx * dxx + dyx * dyx + dzx * dzx;
               if (d2x > out2 || d2x > near2 && !p.method_6115() && p.method_6032() > 6.0F) {
                  continue;
               }
            }
         }

         if (p.method_5805()
            && !p.method_7325()
            && (!ignoreCreative || !p.method_68878())
            && p != this.bot
            && !p.method_5820().equals(botName)
            && (myTeam == null || !TeamManager.isAlliedWithBot(botName, p.method_5820()))) {
            double score = this.targetPriority(p);
            if (score < bestScore) {
               bestScore = score;
               best = p;
               double out = score + 30.0 + 0.05;
               out2 = out * out;
               double near = score + 0.05;
               near2 = near > 0.0 ? near * near : -1.0;
            }
         }
      }

      return best;
   }

   private boolean ffaGeared() {
      class_1661 inv = this.bot.method_31548();
      boolean weapon = false;
      int armor = 0;

      for (class_1304 s : new class_1304[]{class_1304.field_6169, class_1304.field_6174, class_1304.field_6172, class_1304.field_6166}) {
         if (!this.bot.method_6118(s).method_7960()) {
            armor++;
         }
      }

      for (int i = 0; i < 36; i++) {
         class_1799 st = inv.method_5438(i);
         if (!st.method_7960()) {
            WeaponSelector.WeaponType t = WeaponSelector.getType(st);
            if (t == WeaponSelector.WeaponType.SWORD || t == WeaponSelector.WeaponType.AXE || t == WeaponSelector.WeaponType.MACE) {
               weapon = true;
            } else if (ArmorEvaluator.isArmor(st)) {
               armor++;
            }
         }
      }

      return weapon && armor >= 2;
   }

   private boolean tickFfaLoot() {
      if (this.ffaChestTarget != null && !this.isLootableChest(this.ffaChestTarget)) {
         this.releaseChest(true);
      }

      if (this.ffaChestTarget == null) {
         if (this.ffaRescanCooldown > 0) {
            this.ffaRescanCooldown--;
         } else {
            this.ffaChestTarget = this.findNearestLootChest();
            this.ffaRescanCooldown = 10;
         }
      }

      if (this.ffaChestTarget == null) {
         return false;
      } else {
         String myName = this.botName;
         long now = this.bot.method_51469().method_75260();
         ffaChestClaims.computeIfAbsent(this.ffaChestTarget.method_10063(), k -> new ConcurrentHashMap<>()).put(myName, now + 40L);
         class_243 c = class_243.method_24953(this.ffaChestTarget);
         if (this.bot.method_73189().method_1022(c) > 2.6) {
            this.pathFollower.chase(c);
            this.bot.method_5728(true);
            this.bunnyHopController.tick(true);
            return true;
         } else {
            this.pathFollower.reset();
            this.lookAtChest(this.ffaChestTarget);
            if (!this.ffaChestOpened) {
               this.setChestOpen(this.ffaChestTarget, true);
               this.ffaChestOpened = true;
            }

            this.maybeDeclutter();
            int invAxe = this.findInvAxeSlot();
            if (invAxe >= 0) {
               class_1661 axInv = this.bot.method_31548();
               InventoryUtils.select(axInv, InventoryUtils.moveToHotbarSafe(axInv, invAxe));
               class_3218 chopLevel = this.bot.method_51469();
               float perTick = chopLevel.method_8320(this.ffaChestTarget).method_26165(this.bot, chopLevel, this.ffaChestTarget);
               if (perTick >= 0.025F) {
                  McCompat.swing(this.bot, class_1268.field_5808);
                  this.ffaChopProgress += perTick;
                  if (this.ffaChopProgress >= 1.0F) {
                     class_2338 pos = this.ffaChestTarget;
                     this.releaseChest(true);
                     if (chopLevel.method_8651(pos, true, this.bot)) {
                        Stats.inc("blocks_mined");
                     }

                     this.ffaChopProgress = 0.0F;
                  }

                  return true;
               }

               this.ffaChopProgress = 0.0F;
            }

            if (this.ffaLootCooldown > 0) {
               this.ffaLootCooldown--;
               return true;
            } else if (this.lootAxeFromChest(this.ffaChestTarget)) {
               this.ffaLootCooldown = 2;
               return true;
            } else if (this.lootOneStack(this.ffaChestTarget)) {
               this.ffaLootCooldown = 2;
               return true;
            } else {
               this.releaseChest(true);
               return true;
            }
         }
      }
   }

   private int findInvAxeSlot() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 36; i++) {
         if (WeaponSelector.getType(inv.method_5438(i)) == WeaponSelector.WeaponType.AXE) {
            return i;
         }
      }

      return -1;
   }

   private boolean lootAxeFromChest(class_2338 pos) {
      if (this.bot.method_51469().method_8321(pos) instanceof class_1263 c) {
         class_1661 inv = this.bot.method_31548();

         for (int i = 0; i < c.method_5439(); i++) {
            class_1799 st = c.method_5438(i);
            if (!st.method_7960() && WeaponSelector.getType(st) == WeaponSelector.WeaponType.AXE) {
               int before = st.method_7947();
               class_1799 moving = st.method_7972();
               inv.method_7394(moving);
               if (moving.method_7947() != before) {
                  c.method_5447(i, moving.method_7960() ? class_1799.field_8037 : moving);
                  c.method_5431();
                  McCompat.swing(this.bot, class_1268.field_5808);
                  return true;
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private void releaseChest(boolean markLooted) {
      if (this.ffaChestTarget != null) {
         if (this.ffaChestOpened) {
            this.setChestOpen(this.ffaChestTarget, false);
            this.ffaChestOpened = false;
         }

         long key = this.ffaChestTarget.method_10063();
         Map<String, Long> claim = ffaChestClaims.get(key);
         if (claim != null) {
            claim.remove(this.botName);
            if (claim.isEmpty()) {
               ffaChestClaims.remove(key);
            }
         }

         if (markLooted) {
            this.ffaLooted.add(key);
         }

         this.ffaChestTarget = null;
         this.ffaLootCooldown = 0;
         this.ffaChopProgress = 0.0F;
      }
   }

   public void shutdown() {
      this.releaseChest(false);
      this.restockController.reset();
      this.shulkerRaidController.reset();
   }

   private void setChestOpen(class_2338 pos, boolean open) {
      if (this.bot.method_51469().method_8321(pos) instanceof class_1263 container) {
         try {
            if (open) {
               container.method_5435(this.bot);
            } else {
               container.method_5432(this.bot);
            }
         } catch (Throwable var6) {
         }
      }
   }

   private boolean isChestLike(class_2586 be) {
      return be instanceof class_2595 || be instanceof class_3719 || be instanceof class_2627;
   }

   private boolean isEmptyContainer(class_1263 c) {
      for (int i = 0; i < c.method_5439(); i++) {
         if (!c.method_5438(i).method_7960()) {
            return false;
         }
      }

      return true;
   }

   private boolean isLootableChest(class_2338 pos) {
      if (this.ffaLooted.contains(pos.method_10063())) {
         return false;
      } else {
         class_2586 be = this.bot.method_51469().method_8321(pos);
         return this.isChestLike(be) && be instanceof class_1263 c && !this.isEmptyContainer(c);
      }
   }

   private class_2338 findNearestLootChest() {
      class_3218 cx = this.bot.method_51469();
      if (!(cx instanceof class_3218)) {
         return null;
      } else {
         class_3218 sl = cx;
         int var23 = this.bot.method_24515().method_10263() >> 4;
         int cz = this.bot.method_24515().method_10260() >> 4;
         class_2338 botPos = this.bot.method_24515();
         String myName = this.botName;
         long now = cx.method_75260();
         class_2338 best = null;
         double bestD = 2304.0;

         for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
               class_2818 chunk = sl.method_14178().method_21730(var23 + dx, cz + dz);
               if (chunk != null) {
                  for (Entry<class_2338, class_2586> e : chunk.method_12214().entrySet()) {
                     class_2338 p = e.getKey();
                     long key = p.method_10063();
                     if (!this.ffaLooted.contains(key) && ffaOtherClaimants(key, now, myName) < 3) {
                        class_2586 be = e.getValue();
                        if (this.isChestLike(be) && be instanceof class_1263 c && !this.isEmptyContainer(c)) {
                           double d = botPos.method_10262(p);
                           if (d < bestD) {
                              bestD = d;
                              best = p.method_10062();
                           }
                        }
                     }
                  }
               }
            }
         }

         return best;
      }
   }

   private boolean lootOneStack(class_2338 pos) {
      if (this.bot.method_51469().method_8321(pos) instanceof class_1263 c) {
         class_1661 inv = this.bot.method_31548();

         for (int i = 0; i < c.method_5439(); i++) {
            class_1799 st = c.method_5438(i);
            if (!st.method_7960()) {
               int before = st.method_7947();
               class_1799 moving = st.method_7972();
               inv.method_7394(moving);
               if (moving.method_7947() != before) {
                  c.method_5447(i, moving.method_7960() ? class_1799.field_8037 : moving);
                  c.method_5431();
                  McCompat.swing(this.bot, class_1268.field_5808);
                  this.armorManager.equipFromInventory();
                  return true;
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private void lookAtChest(class_2338 pos) {
      class_243 eye = this.bot.method_33571();
      double dx = pos.method_10263() + 0.5 - eye.field_1352;
      double dy = pos.method_10264() + 0.5 - eye.field_1351;
      double dz = pos.method_10260() + 0.5 - eye.field_1350;
      double horiz = Math.sqrt(dx * dx + dz * dz);
      this.bot.method_36456((float)Math.toDegrees(Math.atan2(-dx, dz)));
      this.bot.method_36457((float)(-Math.toDegrees(Math.atan2(dy, horiz))));
      this.bot.field_6241 = this.bot.method_36454();
   }

   private boolean tickFfaPickup(boolean geared) {
      if (!vexbot.EffectiveSettings.of(this.botName).pickupLoot()) {
         return false;
      } else {
         class_1542 drop = this.findNearbyDrop();
         if (drop == null) {
            return false;
         } else if (geared && this.enemyWithin(8.0)) {
            return false;
         } else {
            if (!drop.method_5667().equals(this.ffaPickupDropId)) {
               this.ffaPickupDropId = drop.method_5667();
               this.ffaPickupTicks = 0;
            }

            if (++this.ffaPickupTicks > 200) {
               this.skipDrop(drop);
               this.ffaPickupDropId = null;
               this.ffaPickupTicks = 0;
               this.pathFollower.reset();
               return false;
            } else {
               class_243 dpos = drop.method_73189();
               if (this.bot.method_73189().method_1022(dpos) > 1.2) {
                  this.pathFollower.chase(dpos, dpos);
                  return true;
               } else {
                  this.pathFollower.reset();
                  this.maybeDeclutter();
                  this.armorManager.equipFromInventory();
                  return true;
               }
            }
         }
      }
   }

   private void maybeDeclutter() {
      if (this.ffaDropCooldown > 0) {
         this.ffaDropCooldown--;
      } else if (this.bot.method_31548().method_7376() < 0) {
         this.ffaDropCooldown = this.ffaDropJunk() ? 20 : 100;
      }
   }

   private boolean ffaDropJunk() {
      class_1661 inv = this.bot.method_31548();
      boolean dropped = false;
      EnumMap<WeaponSelector.WeaponType, Integer> bestSlot = new EnumMap<>(WeaponSelector.WeaponType.class);
      EnumMap<WeaponSelector.WeaponType, Double> bestScore = new EnumMap<>(WeaponSelector.WeaponType.class);

      for (int i = 0; i < 36; i++) {
         class_1799 st = inv.method_5438(i);
         if (!st.method_7960()) {
            WeaponSelector.WeaponType t = WeaponSelector.getType(st);
            if (t != WeaponSelector.WeaponType.OTHER && t != WeaponSelector.WeaponType.EMPTY) {
               double sc = t == WeaponSelector.WeaponType.MACE ? ItemEvaluator.scoreMace(st) : ItemEvaluator.scoreWeapon(st);
               Double prev = bestScore.get(t);
               if (prev == null || sc > prev) {
                  bestScore.put(t, sc);
                  bestSlot.put(t, i);
               }
            }
         }
      }

      for (int ix = 0; ix < 36; ix++) {
         class_1799 st = inv.method_5438(ix);
         if (!st.method_7960()) {
            WeaponSelector.WeaponType t = WeaponSelector.getType(st);
            if (t != WeaponSelector.WeaponType.OTHER && t != WeaponSelector.WeaponType.EMPTY) {
               Integer keep = bestSlot.get(t);
               if (keep != null && keep != ix) {
                  this.tossSlot(ix);
                  dropped = true;
               }
            }
         }
      }

      for (int ixx = 0; ixx < 36; ixx++) {
         class_1799 st = inv.method_5438(ixx);
         if (!st.method_7960() && ArmorEvaluator.isArmor(st)) {
            class_1304 slot = ArmorEvaluator.getSlot(st);
            if (slot != null) {
               class_1799 worn = this.bot.method_6118(slot);
               if (!worn.method_7960() && ArmorEvaluator.score(st) <= ArmorEvaluator.score(worn)) {
                  this.tossSlot(ixx);
                  dropped = true;
               }
            }
         }
      }

      if (!dropped) {
         for (int ixxx = 0; ixxx < 36; ixxx++) {
            class_1799 st = inv.method_5438(ixxx);
            if (!st.method_7960() && !RestockController.isRestockWorthy(st)) {
               this.tossSlot(ixxx);
               dropped = true;
               break;
            }
         }
      }

      return dropped;
   }

   private void skipDrop(class_1542 drop) {
      if (this.ownJunkDrops.size() > 64) {
         this.ownJunkDrops.clear();
      }

      this.ownJunkDrops.add(drop.method_5667());
   }

   private void tossSlot(int slot) {
      class_1661 inv = this.bot.method_31548();
      class_1799 st = inv.method_5438(slot);
      if (!st.method_7960()) {
         inv.method_5447(slot, class_1799.field_8037);
         class_1542 ent = McCompat.drop(this.bot, st, true, false);
         if (ent != null) {
            if (this.ownJunkDrops.size() > 64) {
               this.ownJunkDrops.clear();
            }

            this.ownJunkDrops.add(ent.method_5667());
         }

         McCompat.swing(this.bot, class_1268.field_5808);
      }
   }

   private boolean carriesCartKit() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 36; i++) {
         class_1799 st = inv.method_5438(i);
         if (st.method_31574(class_1802.field_8069)
            || st.method_31574(class_1802.field_8129)
            || st.method_31574(class_1802.field_8848)
            || st.method_31574(class_1802.field_8211)
            || st.method_31574(class_1802.field_8655)) {
            return true;
         }
      }

      class_1799 off = this.bot.method_6079();
      return off.method_31574(class_1802.field_8069) || off.method_31574(class_1802.field_8129);
   }

   private boolean tickLootThenRestock() {
      if (this.restockController.isExecuting()) {
         return this.restockController.tick(null);
      } else {
         return this.idleNav(this.tickKillLoot()) ? true : this.restockController.tick(null);
      }
   }

   private boolean tickKillLoot() {
      if (this.lastCombatTarget != null) {
         if (!this.lastCombatTarget.method_5805()
            && (BotManager.isInFfaLootMode(this.botName) || vexbot.EffectiveSettings.of(this.botName).useCarting() && this.carriesCartKit())) {
            this.killLootPos = this.lastCombatTarget.method_73189();
            this.killLootTicks = 200;
            this.killLootDropId = null;
            this.killLootDropTicks = 0;
         }

         this.lastCombatTarget = null;
      }

      if (this.killLootTicks <= 0) {
         return false;
      } else {
         this.killLootTicks--;
         return this.tickKillLootPickup();
      }
   }

   private boolean tickKillLootPickup() {
      if (this.killLootPos == null) {
         this.killLootTicks = 0;
         return false;
      } else if (!vexbot.EffectiveSettings.of(this.botName).pickupLoot()) {
         return false;
      } else if (this.enemyWithin(8.0)) {
         return false;
      } else {
         class_1542 drop = this.bestKillDrop(this.killLootPos, 10.0);
         if (drop == null) {
            this.killLootTicks = 0;
            this.killLootPos = null;
            return false;
         } else {
            if (!drop.method_5667().equals(this.killLootDropId)) {
               this.killLootDropId = drop.method_5667();
               this.killLootDropTicks = 0;
            }

            if (!drop.method_6977() && ++this.killLootDropTicks > 60) {
               this.skipDrop(drop);
               this.killLootDropId = null;
               this.pathFollower.reset();
               return true;
            } else {
               class_243 dpos = drop.method_73189();
               if (this.bot.method_73189().method_1022(dpos) > 1.0) {
                  this.pathFollower.chase(dpos, dpos);
                  this.bot.method_5728(true);
                  return true;
               } else {
                  this.pathFollower.reset();
                  if (!drop.method_6977()) {
                     this.maybeDeclutter();
                  }

                  this.armorManager.equipFromInventory();
                  return true;
               }
            }
         }
      }
   }

   private class_1542 bestKillDrop(class_243 center, double r) {
      class_3218 items = this.bot.method_51469();
      if (!(items instanceof class_3218)) {
         return null;
      } else {
         List var15 = items.method_8390(
            class_1542.class,
            new class_238(center.method_1023(r, r, r), center.method_1031(r, r, r)),
            itx -> itx.method_5805() && !this.ownJunkDrops.contains(itx.method_5667())
         );
         class_1542 best = null;
         int bestRank = Integer.MAX_VALUE;
         double bestD = Double.MAX_VALUE;

         for (class_1542 it : var15) {
            int rank = killDropRank(it.method_6983());
            if (rank >= 0) {
               double d = this.bot.method_5858(it);
               if (rank < bestRank || rank == bestRank && d < bestD) {
                  bestRank = rank;
                  bestD = d;
                  best = it;
               }
            }
         }

         return best;
      }
   }

   private static int killDropRank(class_1799 st) {
      if (st.method_7960()) {
         return -1;
      } else if (isRegearContainer(st)) {
         return 0;
      } else {
         class_1792 item = st.method_7909();
         if (item != class_1802.field_8069
            && item != class_1802.field_8129
            && item != class_1802.field_8848
            && item != class_1802.field_8211
            && item != class_1802.field_8655
            && !st.method_31573(class_3489.field_18317)
            && item != class_1802.field_8884
            && item != class_1802.field_8102
            && item != class_1802.field_8399) {
            return RestockController.isRestockWorthy(st) ? 2 : -1;
         } else {
            return 1;
         }
      }
   }

   private boolean tickContainerPickup() {
      if (!vexbot.EffectiveSettings.of(this.botName).pickupLoot()) {
         return false;
      } else {
         class_1542 box = this.findNearbyContainerDrop();
         if (box == null) {
            return false;
         } else if (this.enemyWithin(8.0)) {
            return false;
         } else {
            if (!box.method_5667().equals(this.containerPickupId)) {
               this.containerPickupId = box.method_5667();
               this.containerPickupTicks = 0;
            }

            if (++this.containerPickupTicks > 200) {
               this.skipDrop(box);
               this.containerPickupId = null;
               this.containerPickupTicks = 0;
               this.pathFollower.reset();
               return false;
            } else {
               class_243 dpos = box.method_73189();
               if (this.bot.method_73189().method_1022(dpos) > 1.2) {
                  this.pathFollower.chase(dpos, dpos);
                  this.bot.method_5728(true);
                  return true;
               } else {
                  this.pathFollower.reset();
                  this.maybeDeclutter();
                  return true;
               }
            }
         }
      }
   }

   private class_1542 findNearbyContainerDrop() {
      class_3218 items = this.bot.method_51469();
      if (items instanceof class_3218) {
         List var10 = items.method_8390(
            class_1542.class,
            this.bot.method_5829().method_1014(14.0),
            itx -> itx.method_5805() && !itx.method_6977() && !this.ownJunkDrops.contains(itx.method_5667()) && isRegearContainer(itx.method_6983())
         );
         class_1542 best = null;
         double bestD = Double.MAX_VALUE;

         for (class_1542 it : var10) {
            double d = this.bot.method_5858(it);
            if (d < bestD) {
               bestD = d;
               best = it;
            }
         }

         return best;
      } else {
         return null;
      }
   }

   private static boolean isRegearContainer(class_1799 st) {
      if (st.method_7960()) {
         return false;
      } else {
         return st.method_31574(class_1802.field_8466) ? true : st.method_7909() instanceof class_1747 bi && bi.method_7711() instanceof class_2480;
      }
   }

   private class_1542 findNearbyDrop() {
      class_3218 items = this.bot.method_51469();
      if (items instanceof class_3218) {
         List var10 = items.method_8390(
            class_1542.class,
            this.bot.method_5829().method_1014(16.0),
            itx -> itx.method_5805() && !itx.method_6977() && !this.ownJunkDrops.contains(itx.method_5667())
         );
         class_1542 best = null;
         double bestD = Double.MAX_VALUE;

         for (class_1542 it : var10) {
            double d = this.bot.method_5858(it);
            if (d < bestD) {
               bestD = d;
               best = it;
            }
         }

         return best;
      } else {
         return null;
      }
   }

   private boolean enemyWithin(double r) {
      String name = this.botName;
      vexbot.EffectiveSettings es = vexbot.EffectiveSettings.of(name);
      TeamManager.BotTeam myTeam = TeamManager.getTeamForBot(name);

      for (class_3222 p : this.server.method_3760().method_14571()) {
         if (this.bot.method_5739(p) <= r
            && p.method_5805()
            && !p.method_7325()
            && (!es.ignoreCreative() || !p.method_68878())
            && p != this.bot
            && !p.method_5820().equals(name)
            && (myTeam == null || !TeamManager.isAlliedWithBot(name, p.method_5820()))) {
            return true;
         }
      }

      return false;
   }

   private class_1309 resolveMobRevenge() {
      if (this.revengeMobTarget == null) {
         return null;
      } else if (!this.revengeMobTarget.method_5805()) {
         this.revengeMobTarget = null;
         return null;
      } else {
         return this.revengeMobTarget;
      }
   }

   private class_3222 recentHitter(vexbot.EffectiveSettings es, class_3222 ordered) {
      TeamManager.BotTeam team = TeamManager.getTeamForBot(this.botName);
      if (team != null ? team.isRevengeMode() : es.revengeMode()) {
         if (!(this.bot.method_6065() instanceof class_3222 hitter && hitter != ordered && hitter != this.bot)) {
            return null;
         } else if (this.bot.field_6012 - this.bot.method_6117() > 100) {
            return null;
         } else if (!hitter.method_5805() || hitter.method_7325() || es.ignoreCreative() && hitter.method_68878()) {
            return null;
         } else if (hitter.method_5858(this.bot) > 64.0) {
            return null;
         } else {
            return TeamManager.isAlliedWithBot(this.botName, hitter.method_5820()) ? null : hitter;
         }
      } else {
         return null;
      }
   }

   private class_3222 resolveRevenge(vexbot.EffectiveSettings es) {
      if (this.revengeTargetName == null) {
         return null;
      } else {
         class_3222 sp = BotManager.resolveOtherPlayerByName(this.server, this.bot, this.revengeTargetName);
         if (sp != null && !sp.method_7325() && (!es.ignoreCreative() || !sp.method_68878())) {
            if (!sp.method_5805()) {
               return null;
            } else if (TeamManager.isAlliedWithBot(this.botName, sp.method_5820())) {
               this.revengeTargetName = null;
               return null;
            } else {
               return sp;
            }
         } else {
            this.revengeTargetName = null;
            return null;
         }
      }
   }

   private class_3222 resolveSpecificTeamTarget(TeamManager.BotTeam team, vexbot.EffectiveSettings es, String botName) {
      return this.shareOrCloser(this.pinnedTarget(es, botName), this.nearestPlayer(team.getTargetNames(), es, botName));
   }

   private class_3222 shareOrCloser(class_3222 share, class_3222 nearest) {
      if (share != null && nearest != null && nearest != share) {
         return this.closerWins(share, nearest, false) ? nearest : share;
      } else {
         this.closerThanShare = null;
         return share != null ? share : nearest;
      }
   }

   private boolean closerWins(class_3222 preferred, class_3222 nearest, boolean revenge) {
      double dPref = this.bot.method_5739(preferred);
      double dNear = this.bot.method_5739(nearest);
      String name = nearest.method_5820();
      boolean was = name.equals(revenge ? this.closerThanRevenge : this.closerThanShare);
      boolean closer = dNear <= 4.5 && dPref > dNear + (was ? 1.0 : 3.0) || dPref > dNear + (was ? 6.0 : 12.0);
      if (revenge) {
         this.closerThanRevenge = closer ? name : null;
      } else {
         this.closerThanShare = closer ? name : null;
      }

      return closer;
   }

   private class_3222 nearestTeamTarget(TeamManager.BotTeam team, vexbot.EffectiveSettings es, String botName) {
      return switch (team.getMode()) {
         case SPECIFIC -> this.nearestPlayer(team.getTargetNames(), es, botName);
         case SPECIFIC_TEAMS -> this.nearestFromTargetTeams(team.getName(), team.getTargetTeamNames(), es);
         default -> null;
      };
   }

   private class_3222 pinnedTarget(vexbot.EffectiveSettings es, String botName) {
      String pinned = TeamManager.getAssignedTarget(botName);
      if (pinned == null) {
         return null;
      } else {
         class_3222 sp = BotManager.resolveNonBotPlayerByName(this.server, pinned);
         if (sp == null) {
            sp = BotManager.resolveOtherPlayerByName(this.server, this.bot, pinned);
         }

         return sp != null
               && sp.method_5805()
               && !sp.method_7325()
               && (!es.ignoreCreative() || !sp.method_68878())
               && !TeamManager.isAlliedWithBot(botName, sp.method_5820())
            ? sp
            : null;
      }
   }

   private class_3222 nearestPlayer(Set<String> allowed, vexbot.EffectiveSettings es, String botName) {
      class_3222 shortWay = this.nearestPlayer(allowed, es, botName, true);
      if (MaceDiveForecast.VERIFY) {
         class_3222 longWay = this.nearestPlayer(allowed, es, botName, false);
         FFA_VERIFY_RUNS.incrementAndGet();
         if (shortWay != longWay && FFA_VERIFY_BAD.incrementAndGet() <= 50L) {
            vexbot.VexBot.LOGGER
               .warn(
                  "[PassVerify] MISMATCH team target of {}: short way {}, long way {}",
                  new Object[]{botName, shortWay == null ? null : shortWay.method_5820(), longWay == null ? null : longWay.method_5820()}
               );
         }

         return longWay;
      } else {
         return shortWay;
      }
   }

   private class_3222 nearestPlayer(Set<String> allowed, vexbot.EffectiveSettings es, String botName, boolean shared) {
      boolean ignoreCreative = es.ignoreCreative();
      TeamManager.BotTeam myTeam = TeamManager.getTeamForBot(botName);
      class_3222 best = null;
      double bestPriority = Double.MAX_VALUE;

      for (class_3222 p : shared ? SwordPvpController.NameMatches.of(this.server, allowed) : this.server.method_3760().method_14571()) {
         if (p.method_5805() && !p.method_7325() && (!ignoreCreative || !p.method_68878())) {
            String pName = p.method_5820();
            if ((
                  shared
                     || (!McCompat.tags(p).contains("vexbot") || allowed != null && TeamManager.targetNamesContains(allowed, pName))
                        && (allowed == null || TeamManager.targetNamesContains(allowed, pName))
               )
               && (myTeam == null || !TeamManager.isAlliedWithBot(botName, pName))) {
               double priority = this.targetPriority(p);
               if (priority < bestPriority) {
                  bestPriority = priority;
                  best = p;
               }
            }
         }
      }

      return best;
   }

   private class_3222 nearestFromTargetTeams(String ownTeamName, Set<String> targetTeamNames, vexbot.EffectiveSettings es) {
      if (targetTeamNames != null && !targetTeamNames.isEmpty()) {
         String selfName = this.botName;
         return this.server
            .method_3760()
            .method_14571()
            .stream()
            .filter(p -> p.method_5805() && !p.method_7325())
            .filter(p -> !p.method_5820().equals(selfName))
            .filter(p -> !es.ignoreCreative() || !p.method_68878())
            .filter(p -> {
               TeamManager.BotTeam targetTeam = TeamManager.getTeamForMember(p.method_5820());
               if (targetTeam == null) {
                  return false;
               } else if (targetTeam.getName().equals(ownTeamName)) {
                  return false;
               } else {
                  return TeamManager.isAlliedWithBot(selfName, p.method_5820()) ? false : targetTeamNames.contains(targetTeam.getName());
               }
            })
            .min(Comparator.comparingDouble(p -> this.targetPriority(p)))
            .orElse(null);
      } else {
         return null;
      }
   }

   private double targetPriority(class_3222 p) {
      double score = this.bot.method_5739(p);
      if (p.method_6115()) {
         class_1799 used = p.method_6030();
         boolean isConsuming = used.method_58694(class_9334.field_50075) != null || used.method_31574(class_1802.field_8574);
         if (isConsuming) {
            score -= 20.0;
         }
      }

      if (p.method_6032() <= 6.0F) {
         score -= 10.0;
      }

      return score;
   }

   private void lookAtTarget() {
      if (this.target != null) {
         float[] angles = BotMath.overheadSafeAngles(
            this.bot.method_5791(),
            this.target.method_23317() - this.bot.method_33571().field_1352,
            this.target.method_23320() - this.bot.method_23320(),
            this.target.method_23321() - this.bot.method_33571().field_1350
         );
         this.bot.method_36457(angles[1]);
         float headYaw = BotMath.smoothYawToward(this.bot.method_5791(), angles[0], 32.0F);
         this.bot.method_5847(BotMath.wrapDegrees(headYaw));
      }
   }

   private void aimAtTarget() {
      float[] angles = BotMath.getAngles(
         this.bot.method_33571().field_1352,
         this.bot.method_33571().field_1351,
         this.bot.method_33571().field_1350,
         this.target.method_23317(),
         this.target.method_23320(),
         this.target.method_23321()
      );
      float yaw = angles[0];
      float pitch = angles[1];
      this.straightYaw = yaw;
      this.straightPitch = pitch;
      if (this.pendingAttack) {
         this.bot.method_36456(yaw);
         this.bot.method_36457(pitch);
         this.bot.method_5847(yaw);
         this.bot.method_5636(yaw);
         this.meleeForwardImpulse = 1.0F;
         this.meleeStrafeImpulse = vexbot.EffectiveSettings.of(this.botName).strafeInCombo() ? this.strafeController.attackTickStrafe() : 0.0F;
         this.pendingAttack = false;
      } else {
         vexbot.EffectiveSettings es = vexbot.EffectiveSettings.of(this.botName);
         float baseAngle = (float)es.difficultyParams().strafeAngle;
         float strafeAngleDeg = this.strafeController.getYawOffset(this.tickCount, baseAngle);
         float rad = (float)Math.toRadians(strafeAngleDeg);
         this.meleeForwardImpulse = (float)Math.cos(rad);
         this.meleeStrafeImpulse = (float)Math.sin(rad);
         float[] held = BotMath.overheadSafeAngles(
            this.bot.method_5791(),
            this.target.method_23317() - this.bot.method_33571().field_1352,
            this.target.method_23320() - this.bot.method_23320(),
            this.target.method_23321() - this.bot.method_33571().field_1350
         );
         float lookYaw = BotMath.smoothYawToward(this.bot.method_5791(), held[0], 32.0F);
         lookYaw = BotMath.wrapDegrees(lookYaw);
         this.bot.method_36456(lookYaw);
         this.bot.method_5847(lookYaw);
         this.bot.method_5636(lookYaw);
         this.bot.method_36457(held[1]);
      }
   }

   private void meleeMove(String name, float forward, float strafe) {
      float[] m = MeleeWallGuard.deflect(this.bot, forward, strafe);
      if (this.shieldBrokenNow && m[0] > 0.0F) {
         m[0] *= 0.45F;
      }

      BotCommands.setMovement(this.server, name, m[0], m[1]);
   }

   private boolean meleeBack(String name) {
      if (MeleeWallGuard.deflect(this.bot, -1.0F, 0.0F)[0] == 0.0F) {
         return false;
      } else if (this.lavaBehind() < 4.0) {
         return false;
      } else {
         BotCommands.moveBackward(this.server, name);
         return true;
      }
   }

   private void lavaFinal() {
      if (this.target != null && !vexbot.BotSettings.movementFrozen) {
         if (!this.bot.method_5799() && !this.bot.method_5771() && !this.bot.method_5765() && !this.bot.method_6128()) {
            if (!this.bot.method_6039() && !this.spearBrace.active() && !this.specialExecuting && !this.cpvpMode) {
               if (!(this.bot.method_5858(this.target) > 36.0)) {
                  this.lavaRisk.update(this.bot);
                  if (this.lavaRisk.any()) {
                     BotPlayerActionPack ap = Internals.get().actionPack(this.bot);
                     if (ap != null) {
                        if (!this.bot.method_24828()) {
                           if (!(this.lavaBehind() >= 4.0)) {
                              double dx = this.target.method_23317() - this.bot.method_23317();
                              double dz = this.target.method_23321() - this.bot.method_23321();
                              double len = Math.sqrt(dx * dx + dz * dz);
                              if (!(len < 0.001)) {
                                 double yaw = Math.toRadians(this.bot.method_36454());
                                 double sin = Math.sin(yaw);
                                 double cos = Math.cos(yaw);
                                 ap.setForward((float)((-sin * dx + cos * dz) / len));
                                 ap.setStrafing((float)((cos * dx + sin * dz) / len));
                              }
                           }
                        } else {
                           float f = ap.getForward();
                           float s = ap.getStrafing();
                           if (f != 0.0F || s != 0.0F || !(this.lavaBehind() >= 4.0)) {
                              float[] l = this.lavaSteer(f, s);
                              if (l[0] != f || l[1] != s) {
                                 float[] m = MeleeWallGuard.deflect(this.bot, l[0], l[1]);
                                 ap.setForward(m[0]);
                                 ap.setStrafing(m[1]);
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private double lavaBehind() {
      if (this.target == null) {
         return Double.POSITIVE_INFINITY;
      } else {
         this.lavaRisk.update(this.bot);
         if (!this.lavaRisk.any()) {
            return Double.POSITIVE_INFINITY;
         } else {
            double kx = this.bot.method_23317() - this.target.method_23317();
            double kz = this.bot.method_23321() - this.target.method_23321();
            double kl = Math.sqrt(kx * kx + kz * kz);
            return kl < 0.001 ? Double.POSITIVE_INFINITY : this.lavaRisk.alongLine(this.bot, kx / kl, kz / kl, 4.0);
         }
      }
   }

   private float[] lavaSteer(float forward, float strafe) {
      float[] same = new float[]{forward, strafe};
      if (this.target == null) {
         return same;
      } else {
         this.lavaRisk.update(this.bot);
         if (!this.lavaRisk.any()) {
            return same;
         } else {
            double[] away = this.lavaRisk.away(this.bot);
            double sx = away[0] * 1.5;
            double sz = away[1] * 1.5;
            double yaw = Math.toRadians(this.bot.method_36454());
            double fx = -Math.sin(yaw);
            double fz = Math.cos(yaw);
            double lx = Math.cos(yaw);
            double lz = Math.sin(yaw);
            double mx = fx * forward + lx * strafe;
            double mz = fz * forward + lz * strafe;
            double kx = this.bot.method_23317() - this.target.method_23317();
            double kz = this.bot.method_23321() - this.target.method_23321();
            double kl = Math.sqrt(kx * kx + kz * kz);
            if (kl > 0.001) {
               kx /= kl;
               kz /= kl;
               double behind = this.lavaRisk.alongLine(this.bot, kx, kz, 4.0);
               if (behind < 4.0) {
                  double px = -kz;
                  double pz = kx;
                  double side = away[0] * px + away[1] * kx;
                  if (Math.abs(side) < 0.05) {
                     side = mx * px + mz * kx;
                  }

                  if (side < 0.0) {
                     px = -px;
                     pz = -kx;
                  }

                  double urgency = 1.0 - behind / 4.0;
                  sx += (px - kx * 0.5) * urgency * 2.0;
                  sz += (pz - kz * 0.5) * urgency * 2.0;
               }
            }

            if (sx * sx + sz * sz < 1.0E-4) {
               return same;
            } else {
               double nx = mx + sx;
               double nz = mz + sz;
               double f = nx * fx + nz * fz;
               double s = nx * lx + nz * lz;
               double big = Math.max(Math.abs(f), Math.abs(s));
               if (big > 1.0) {
                  f /= big;
                  s /= big;
               }

               return new float[]{(float)f, (float)s};
            }
         }
      }
   }

   private void updateCombatMovement(boolean blocking) {
      double dist = this.bot.method_5739(this.target);
      float charge = this.bot.method_7261(0.0F);
      boolean wtapping = this.wTap.shouldStopSprint(charge);
      String name = this.botName;
      if (this.feintCooldown > 0) {
         this.feintCooldown--;
      }

      float targCharge = this.target instanceof class_1657 p ? p.method_7261(0.0F) : 0.0F;
      boolean lavaClose = this.lavaBehind() < 4.0 || this.lavaRisk.nearest(this.bot) < 2.0;
      if (lavaClose) {
         this.feintTimer = 0;
      }

      if (this.feintTimer > 0) {
         this.feintTimer--;
         switch (this.feintDir) {
            case -1:
               BotCommands.moveLeft(this.server, name);
               break;
            case 1:
               BotCommands.moveRight(this.server, name);
               break;
            default:
               BotCommands.moveBackward(this.server, name);
         }

         this.bot.method_5728(false);
      } else if (this.feintCooldown <= 0
         && !lavaClose
         && dist <= this.attackRange
         && charge >= 0.3F
         && charge <= 0.6F
         && targCharge < 0.5F
         && vexbot.EffectiveSettings.of(this.botName).roll()) {
         this.feintTimer = 3 + RNG.nextInt(4);
         this.feintCooldown = 25;
         this.feintDir = RNG.nextInt(3) - 1;
      } else {
         if (this.inCombo) {
            if (wtapping) {
               if (this.opponentAggressive()) {
                  this.meleeBack(name);
               } else {
                  BotCommands.setMovement(this.server, name, 0.0F, 0.0F);
               }

               this.bot.method_5728(false);
            } else {
               float fwd = dist > 2.7 ? 1.0F : 0.0F;
               float side = 0.0F;
               if (vexbot.EffectiveSettings.of(this.botName).strafeInCombo()) {
                  float rad = (float)Math.toRadians(this.strafeController.getYawOffset(this.tickCount, 34.0F));
                  side = (float)Math.sin(rad) * 0.55F;
                  if (fwd == 0.0F) {
                     fwd = Math.abs((float)Math.cos(rad)) * 0.25F;
                  }
               }

               this.meleeMove(name, fwd, side);
               this.bot.method_5728(!blocking);
            }
         } else {
            this.meleeMove(name, this.meleeForwardImpulse, this.meleeStrafeImpulse);
            this.bot.method_5728(!wtapping && !blocking);
         }
      }
   }

   private boolean pureSwordKit() {
      if (this.pureKitSlot.due(this.bot, 10)) {
         this.pureSwordKit = this.isPureSwordKit();
      }

      return this.pureSwordKit;
   }

   private boolean isPureSwordKit() {
      if (this.bot.method_6118(class_1304.field_6174).method_31574(class_1802.field_8833)) {
         return false;
      } else {
         class_1661 inv = this.bot.method_31548();

         for (int i = 0; i < 36; i++) {
            class_1799 s = inv.method_5438(i);
            if (!s.method_7960()
               && (
                  s.method_31574(class_1802.field_49814)
                     || s.method_31574(class_1802.field_8833)
                     || s.method_31574(class_1802.field_8301)
                     || s.method_31574(class_1802.field_23141)
                     || s.method_31574(class_1802.field_8069)
               )) {
               return false;
            }
         }

         return true;
      }
   }

   private boolean targetIsEating() {
      if (this.target != null && this.target.method_6115()) {
         class_1799 used = this.target.method_6030();
         return used.method_58694(class_9334.field_50075) != null || used.method_31574(class_1802.field_8574);
      } else {
         return false;
      }
   }

   private boolean viaNav(BooleanSupplier walk) {
      return this.viaNav(walk, false);
   }

   private boolean viaNav(BooleanSupplier walk, boolean build) {
      this.pathFollower.preferNav(true);
      this.pathFollower.mayBuild(build);

      boolean var3;
      try {
         var3 = walk.getAsBoolean();
      } finally {
         this.pathFollower.preferNav(false);
         this.pathFollower.mayBuild(false);
         if (this.pathFollower.careful()) {
            this.bot.method_5728(false);
            BotCommands.setSprinting(this.server, this.bot.method_5820(), false);
         }
      }

      return var3;
   }

   private boolean idleNav(boolean driving) {
      if (driving) {
         this.idleNavTick = this.tickCount;
      }

      return driving;
   }

   private void releaseHotbarShield() {
      if (this.shieldHoldTicks > 0
         && this.bot.method_6115()
         && this.bot.method_6058() == class_1268.field_5808
         && this.bot.method_6030().method_31574(class_1802.field_8255)) {
         this.bot.method_6021();
      }

      this.shieldHoldTicks = 0;
   }

   private boolean hasFoodInInventory() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 36; i++) {
         class_1799 st = inv.method_5438(i);
         if (!st.method_7960() && st.method_58694(class_9334.field_50075) != null) {
            return true;
         }
      }

      return this.bot.method_6079().method_58694(class_9334.field_50075) != null;
   }

   private boolean targetArmorMissing(class_1309 t) {
      if (!(t instanceof class_1657)) {
         return false;
      } else {
         int empty = 0;
         if (t.method_6118(class_1304.field_6169).method_7960()) {
            empty++;
         }

         if (t.method_6118(class_1304.field_6174).method_7960()) {
            empty++;
         }

         if (t.method_6118(class_1304.field_6172).method_7960()) {
            empty++;
         }

         if (t.method_6118(class_1304.field_6166).method_7960()) {
            empty++;
         }

         return empty >= 2;
      }
   }

   private boolean totemSacrificeActive(class_1309 t) {
      return t != null
         && t.method_5805()
         && t.method_6032() <= 6.0F
         && this.bot.method_6032() <= this.effectiveSettings.retreatHp(this.bot)
         && this.offhandManager.hasTotemInOffhand()
         && this.bot.method_5739(t) <= this.attackRange + 3.0;
   }

   private float comboFireAt() {
      float at = 0.9F + this.comboCadenceBoost + (this.targetHighPing ? 0.08F : 0.0F);
      return Math.min(at, 1.0F);
   }

   private boolean shouldHoldSwing() {
      if (!this.hitSelectThisCycle) {
         return false;
      } else if (this.hitSelectHold >= 4 + this.jrJitter) {
         return false;
      } else if (this.target instanceof class_1657 tp) {
         boolean imminent = tp.method_7261(0.0F) >= 0.85F;
         return (imminent || this.oppJumpResets >= 2) && this.bot.method_5739(this.target) <= this.attackRange + 0.2;
      } else {
         return false;
      }
   }

   private class_243 targetVelocity() {
      if (this.fleeLastTick == this.tickCount && this.fleeLastTarget == this.target) {
         return this.fleeVel;
      } else {
         class_243 now = this.target.method_73189();
         if (this.fleeLastPos != null && this.fleeLastTarget == this.target && this.tickCount > this.fleeLastTick) {
            class_243 step = now.method_1020(this.fleeLastPos).method_1021(1.0 / (this.tickCount - this.fleeLastTick));
            if (step.method_37268() > 4.0) {
               step = class_243.field_1353;
            }

            this.fleeVel = this.fleeVel.method_1021(0.5).method_1019(step.method_1021(0.5));
         } else {
            this.fleeVel = class_243.field_1353;
         }

         this.fleeLastPos = now;
         this.fleeLastTarget = this.target;
         this.fleeLastTick = this.tickCount;
         return this.fleeVel;
      }
   }

   private boolean targetFleeing() {
      if (this.target == null) {
         return false;
      } else {
         class_243 tv = this.targetVelocity();
         double sp = Math.sqrt(tv.field_1352 * tv.field_1352 + tv.field_1350 * tv.field_1350);
         if (sp < 0.12) {
            return false;
         } else {
            double dx = this.target.method_23317() - this.bot.method_23317();
            double dz = this.target.method_23321() - this.bot.method_23321();
            double len = Math.sqrt(dx * dx + dz * dz);
            return len < 0.01 ? false : (tv.field_1352 * dx + tv.field_1350 * dz) / (sp * len) > 0.5;
         }
      }
   }

   private boolean targetFinishable() {
      return this.target != null && this.target.method_6032() + this.target.method_6067() <= 10.0F && this.targetFleeing();
   }

   private boolean targetIsInWeb() {
      if (this.target == null) {
         return false;
      } else {
         class_2338 pos = class_2338.method_49637(this.target.method_23317(), this.target.method_23318(), this.target.method_23321());
         return this.bot.method_51469().method_8320(pos).method_27852(class_2246.field_10343);
      }
   }

   private boolean botIsInWeb() {
      return WebDetect.touchingWeb(this.bot);
   }

   private int rollReactionDelay() {
      return vexbot.EffectiveSettings.of(this.botName).difficultyParams().rollReactionTicks(RNG);
   }

   private boolean readyToFire(float charge, float threshold) {
      if (charge < threshold) {
         return false;
      } else {
         if (this.reactionCountdown == -1) {
            this.reactionCountdown = this.rollReactionDelay();
         }

         if (this.reactionCountdown > 0) {
            this.reactionCountdown--;
            return false;
         } else {
            this.reactionCountdown = -1;
            return true;
         }
      }
   }

   private float[] pickSwingRotation(vexbot.EffectiveSettings es) {
      float yaw = this.straightYaw;
      float pitch = this.straightPitch;
      float p = (float)es.difficultyParams().missChance;
      this.swingIsMiss = false;
      if (!(p <= 0.0F) && !(RNG.nextFloat() >= p)) {
         this.swingIsMiss = true;
         float yawOff = (RNG.nextFloat() - 0.5F) * 16.0F;
         float pitOff = (RNG.nextFloat() - 0.5F) * 12.0F;
         return new float[]{BotMath.wrapDegrees(yaw + yawOff), Math.max(-90.0F, Math.min(90.0F, pitch + pitOff))};
      } else {
         return new float[]{yaw, pitch};
      }
   }

   private void sprintOffForCrit() {
      this.bot.method_5728(false);
      BotCommands.setSprinting(this.server, this.botName, false);
   }

   private void updateAdaptiveStyle(class_1309 target) {
      String name = this.botName;
      if (vexbot.BotSettings.playStyleFor(name) == vexbot.BotSettings.PlayStyle.ADAPTIVE) {
         if (target != null) {
            double dx = this.bot.method_23317() - target.method_23317();
            double dz = this.bot.method_23321() - target.method_23321();
            double len = Math.hypot(dx, dz);
            double signal = 0.0;
            if (len > 0.01) {
               class_243 v = target.method_18798();
               double closing = (v.field_1352 * dx + v.field_1350 * dz) / len;
               if (closing > 0.1) {
                  signal++;
               } else if (closing < -0.1) {
                  signal--;
               }
            }

            if (this.comboLockHits > 0) {
               signal += 0.8;
            }

            if (this.targetIsEating()) {
               signal--;
            }

            this.adaptiveScore = this.adaptiveScore * 0.97 + signal * 0.03;
            float botHp = this.bot.method_6032();
            float targetHp = target.method_6032();
            boolean losing = botHp <= 12.0F || botHp + 6.0F < targetHp || this.comboLockHits >= 3;
            vexbot.BotSettings.PlayStyle resolved;
            if (losing) {
               resolved = vexbot.BotSettings.PlayStyle.SAFE;
            } else if (this.adaptiveScore > 0.2) {
               resolved = vexbot.BotSettings.PlayStyle.AGGRESSIVE;
            } else if (this.adaptiveScore < -0.2) {
               resolved = vexbot.BotSettings.PlayStyle.AGGRESSIVE;
            } else {
               resolved = vexbot.BotSettings.PlayStyle.DEFAULT;
            }

            vexbot.BotSettings.setAdaptiveResolved(name, resolved);
         }
      }
   }

   private void critSwingNow(vexbot.EffectiveSettings es, class_1309 target) {
      EquipmentSync.syncNow(this.bot);
      float[] rot = this.pickSwingRotation(es);
      this.bot.method_36456(rot[0]);
      this.bot.method_36457(rot[1]);
      this.bot.method_5847(rot[0]);
      this.bot.method_5636(rot[0]);
      this.sprintOffForCrit();
      if (this.swingIsMiss) {
         McCompat.swing(this.bot, class_1268.field_5808);
         this.bot.method_7350();
      } else {
         boolean inReach = this.bot.method_5739(target) <= this.attackRange + 1.0 && this.bot.method_6057(target);
         if (inReach) {
            this.bot.method_7324(target);
            class_3218 var6 = this.bot.method_51469();
            if (var6 instanceof class_3218) {
               var6.method_65096(
                  class_2398.field_11205,
                  target.method_23317(),
                  target.method_23323(0.5),
                  target.method_23321(),
                  14,
                  target.method_17681() * 0.4,
                  target.method_17682() * 0.3,
                  target.method_17681() * 0.4,
                  0.15
               );
            }

            this.bot.method_7277(target);
         }

         McCompat.swing(this.bot, class_1268.field_5808);
      }

      this.pendingAttack = true;
      this.wTap.onAttack();
      this.strafeController.onAttack();
      this.afterAttackBlockhit();
   }

   private void orientAndSwing(vexbot.EffectiveSettings es) {
      EquipmentSync.syncNow(this.bot);
      float[] rot = this.pickSwingRotation(es);
      this.bot.method_36456(rot[0]);
      this.bot.method_36457(rot[1]);
      this.bot.method_5847(rot[0]);
      this.bot.method_5636(rot[0]);
      if (this.swingIsMiss) {
         McCompat.swing(this.bot, class_1268.field_5808);
         this.bot.method_7350();
      } else {
         BotCommands.attackOnce(this.server, this.botName);
      }

      this.pendingAttack = true;
      this.wTap.onAttack();
      this.strafeController.onAttack();
      this.afterAttackBlockhit();
   }

   private void tryAttack(WeaponSelector.WeaponType weapon) {
      if (this.target != null) {
         class_1799 heldItem = this.bot.method_6047();
         WeaponSelector.WeaponType heldType = WeaponSelector.getType(heldItem);
         boolean meleeCapable = heldType == WeaponSelector.WeaponType.SWORD
            || heldType == WeaponSelector.WeaponType.AXE
            || heldType == WeaponSelector.WeaponType.MACE
            || heldType == WeaponSelector.WeaponType.EMPTY
            || heldItem.method_31574(class_1802.field_8547);
         if (meleeCapable) {
            if (this.isFacingTarget()) {
               if (this.bot.method_6057(this.target)) {
                  if (weapon != WeaponSelector.WeaponType.MACE || MaceSmashGates.botMayUseSmashFallBonus(this.bot)) {
                     vexbot.EffectiveSettings esForAim = vexbot.EffectiveSettings.of(this.botName);
                     float charge = this.bot.method_7261(0.0F);
                     this.swingReach.tick(charge, this.attackRange, esForAim.difficultyParams().reachFlips);
                     if (this.bot.method_5739(this.target) > this.swingReach.get(this.attackRange)) {
                        this.jumpedForCrit = false;
                     } else {
                        String name = this.botName;
                        boolean targetInWeb = this.targetIsInWeb();
                        SwordPvpController.Move move = this.decideMove(weapon, charge, esForAim);
                        switch (move) {
                           case AXE_FLICK:
                              this.doAxeFlick(weapon, charge, name, esForAim, targetInWeb);
                              break;
                           case AXE_DISABLE:
                              this.doAxeDisable(weapon, charge, name, esForAim, targetInWeb);
                              break;
                           case AUTO_CRIT:
                              this.doAutoCrit(weapon, charge, name, esForAim, targetInWeb);
                              break;
                           case MIRROR_PUNISH:
                              this.doMirrorPunish(weapon, charge, name, esForAim, targetInWeb);
                              break;
                           case ANSWER_SWING:
                              this.doAnswerSwing(weapon, charge, name, esForAim, targetInWeb);
                              break;
                           case COMBO:
                              this.doCombo(weapon, charge, name, esForAim, targetInWeb);
                              break;
                           case CRIT_PHASE2:
                              this.doCritPhase2(weapon, charge, name, esForAim, targetInWeb);
                              break;
                           case SWEEP:
                              this.doSweep(weapon, charge, name, esForAim, targetInWeb);
                              break;
                           case PIN_FLEEING:
                              this.doPinFleeing(weapon, charge, name, esForAim, targetInWeb);
                              break;
                           case CRIT_JUMP:
                              this.doCritJump(weapon, charge, name, esForAim, targetInWeb);
                              break;
                           case FALLBACK:
                              this.doFallback(weapon, charge, name, esForAim, targetInWeb);
                           case HOLD:
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private int flickAxeSlot() {
      for (int i = 0; i < 9; i++) {
         if (WeaponSelector.getType(this.bot.method_31548().method_5438(i)) == WeaponSelector.WeaponType.AXE) {
            return i;
         }
      }

      return -1;
   }

   private SwordPvpController.Move decideMove(WeaponSelector.WeaponType weapon, float charge, vexbot.EffectiveSettings esForAim) {
      if (weapon == WeaponSelector.WeaponType.SWORD
         && this.target.method_6039()
         && this.axeController.seesShieldNow()
         && this.axeController.shouldDisableNow(charge, esForAim)
         && this.flickAxeSlot() >= 0) {
         return SwordPvpController.Move.AXE_FLICK;
      } else if (weapon == WeaponSelector.WeaponType.AXE && this.target.method_6039() && this.axeController.shouldDisableNow(charge, esForAim)) {
         return SwordPvpController.Move.AXE_DISABLE;
      } else {
         if ((weapon == WeaponSelector.WeaponType.SWORD || weapon == WeaponSelector.WeaponType.AXE) && this.targetIsInWeb() && !this.botIsInWeb()) {
            this.inCombo = false;
            this.comboHitsLeft = 0;
            if (this.jumpedForCrit) {
               return SwordPvpController.Move.CRIT_PHASE2;
            }

            if (this.canAttemptCrit()) {
               return SwordPvpController.Move.CRIT_JUMP;
            }
         }

         if (weapon == WeaponSelector.WeaponType.SWORD
            && this.autoCritWindow > 0
            && !this.inCombo
            && !this.jumpedForCrit
            && this.bot.method_24828()
            && this.canAttemptCrit()
            && charge >= 0.95F) {
            return SwordPvpController.Move.AUTO_CRIT;
         } else if (weapon == WeaponSelector.WeaponType.SWORD
            && this.mirrorPunishWindow > 0
            && !this.inCombo
            && !this.jumpedForCrit
            && !this.target.method_6039()
            && this.bot.method_24828()
            && charge >= 0.95F) {
            return SwordPvpController.Move.MIRROR_PUNISH;
         } else if (weapon == WeaponSelector.WeaponType.SWORD
            && this.answerSwingWindow > 0
            && !this.inCombo
            && !this.jumpedForCrit
            && !this.target.method_6039()
            && this.bot.method_24828()
            && charge >= 0.95F) {
            return SwordPvpController.Move.ANSWER_SWING;
         } else {
            if (!this.jumpedForCrit && weapon == WeaponSelector.WeaponType.SWORD && this.fightState.beingCombod() && this.canAttemptCrit()) {
               int chainNow = this.fightState.incomingComboHits();
               if (chainNow != this.uppercutRolledChain) {
                  this.uppercutRolledChain = chainNow;
                  this.uppercutThisChain = RNG.nextDouble() < this.effectiveSettings.difficultyParams().accuracy;
               }

               if (this.uppercutThisChain) {
                  this.inCombo = false;
                  this.comboHitsLeft = 0;
                  return SwordPvpController.Move.CRIT_JUMP;
               }
            }

            if (!this.jumpedForCrit && this.targetFinishable()) {
               this.inCombo = false;
               this.comboHitsLeft = 0;
               if (this.canAttemptCrit()) {
                  return SwordPvpController.Move.CRIT_JUMP;
               }

               if (weapon == WeaponSelector.WeaponType.SWORD && this.bot.method_24828() && charge >= 0.95F) {
                  return SwordPvpController.Move.PIN_FLEEING;
               }
            }

            if (this.inCombo && !this.jumpedForCrit) {
               return SwordPvpController.Move.COMBO;
            } else if (this.jumpedForCrit) {
               return SwordPvpController.Move.CRIT_PHASE2;
            } else {
               this.maybeStartCombo();
               if (weapon == WeaponSelector.WeaponType.SWORD && this.bot.method_24828() && this.countNearbyEnemies() >= 2) {
                  return SwordPvpController.Move.SWEEP;
               } else if (weapon == WeaponSelector.WeaponType.SWORD && this.bot.method_24828() && charge >= 0.95F && this.targetFinishable()) {
                  return SwordPvpController.Move.PIN_FLEEING;
               } else if (weapon == WeaponSelector.WeaponType.AXE && this.target.method_6039()) {
                  return SwordPvpController.Move.HOLD;
               } else {
                  return this.canAttemptCrit() ? SwordPvpController.Move.CRIT_JUMP : SwordPvpController.Move.FALLBACK;
               }
            }
         }
      }
   }

   private boolean comboOpener(String name, vexbot.EffectiveSettings esForAim) {
      if (!this.targetCornered() && !this.targetAtLedge() && !this.openWithCombo()) {
         boolean veryLaggy = this.targetPingMs > 200;
         if ((this.bot.method_5739(this.target) >= 2.0 || veryLaggy) && (!this.targetHighPing || !(this.bot.method_5739(this.target) > this.attackRange - 0.3))
            )
          {
            BotCommands.setMovement(this.server, name, 1.0F, 0.0F);
            this.bot.method_5728(true);
            this.orientAndSwing(esForAim);
            if (!veryLaggy) {
               this.sprintHitHold = 2;
               this.releaseAfterHit = 3;
               this.inCombo = true;
               this.comboHitsLeft = 3 + RNG.nextInt(4);
            }

            return true;
         } else {
            return false;
         }
      } else {
         BotCommands.setMovement(this.server, name, 1.0F, 0.0F);
         this.bot.method_5728(true);
         this.orientAndSwing(esForAim);
         this.inCombo = true;
         this.comboHitsLeft = 3 + RNG.nextInt(4);
         return true;
      }
   }

   private boolean openWithCombo() {
      if (this.comboOpenThisCycle && this.targetPingMs <= 200) {
         if (this.target.method_6032() + this.target.method_6067() <= 6.0F) {
            return false;
         } else {
            this.comboOpenThisCycle = false;
            return true;
         }
      } else {
         return false;
      }
   }

   private boolean comboShieldLock() {
      return this.inCombo && this.fightState.ticksSinceOurHit() <= 20;
   }

   private boolean maybeStartCombo() {
      if (this.targetPingMs <= 200 && this.shouldStartCombo()) {
         this.inCombo = true;
         this.comboHitsLeft = 3 + RNG.nextInt(5);
         return true;
      } else {
         return false;
      }
   }

   private void doAxeFlick(WeaponSelector.WeaponType weapon, float charge, String name, vexbot.EffectiveSettings esForAim, boolean targetInWeb) {
      int flickAxe = -1;

      for (int i = 0; i < 9; i++) {
         if (WeaponSelector.getType(this.bot.method_31548().method_5438(i)) == WeaponSelector.WeaponType.AXE) {
            flickAxe = i;
            break;
         }
      }

      if (flickAxe >= 0) {
         if (McCompat.invulnerableTime(this.target) <= 10) {
            int prevSlot = InventoryUtils.selected(this.bot.method_31548());
            InventoryUtils.select(this.bot.method_31548(), flickAxe);
            EquipmentSync.syncNow(this.bot);
            this.bot.method_5728(true);
            this.bot.method_7324(this.target);
            McCompat.swing(this.bot, class_1268.field_5808);
            this.bot.method_7350();
            InventoryUtils.select(this.bot.method_31548(), prevSlot);
            EquipmentSync.syncNow(this.bot);
            this.axeController.onDisableSwung();
         }
      }
   }

   private void doAxeDisable(WeaponSelector.WeaponType weapon, float charge, String name, vexbot.EffectiveSettings esForAim, boolean targetInWeb) {
      this.bot.method_5728(true);
      this.orientAndSwing(esForAim);
      this.axeController.onDisableSwung();
   }

   private void doAutoCrit(WeaponSelector.WeaponType weapon, float charge, String name, vexbot.EffectiveSettings esForAim, boolean targetInWeb) {
      this.autoCritWindow = 0;
      BotCommands.jumpOnce(this.server, name);
      this.jumpedForCrit = true;
      this.critJumpTick = this.tickCount;
   }

   private void doMirrorPunish(WeaponSelector.WeaponType weapon, float charge, String name, vexbot.EffectiveSettings esForAim, boolean targetInWeb) {
      this.mirrorPunishWindow = 0;
      this.shieldController.reset();
      BotCommands.setMovement(this.server, name, 1.0F, 0.0F);
      this.bot.method_5728(true);
      this.orientAndSwing(esForAim);
   }

   private void doAnswerSwing(WeaponSelector.WeaponType weapon, float charge, String name, vexbot.EffectiveSettings esForAim, boolean targetInWeb) {
      this.answerSwingWindow = 0;
      this.hitSelectHold = 0;
      BotCommands.setMovement(this.server, name, 1.0F, 0.0F);
      this.bot.method_5728(true);
      this.orientAndSwing(esForAim);
      this.sprintHitHold = 2;
      this.releaseAfterHit = 3;
      this.inCombo = true;
      this.comboHitsLeft = 3 + RNG.nextInt(4);
   }

   private void doCombo(WeaponSelector.WeaponType weapon, float charge, String name, vexbot.EffectiveSettings esForAim, boolean targetInWeb) {
      if (charge >= this.comboFireAt()) {
         if (this.targetDescending() && this.swingHold < 6) {
            this.swingHold++;
            return;
         }

         this.swingHold = 0;
         BotCommands.setMovement(this.server, name, 1.0F, 0.0F);
         this.bot.method_5728(true);
         this.orientAndSwing(esForAim);
         this.sprintHitHold = 2;
         this.releaseAfterHit = 3;
         this.jumpedForCrit = false;
         this.comboHitsLeft--;
         if (this.comboHitsLeft <= 0) {
            int chain = this.fightState.comboHits();
            if (chain >= 2
               && chain < 12
               && !this.target.method_6039()
               && this.fightState.ticksSinceOurHit() <= 20
               && RNG.nextDouble() < this.effectiveSettings.difficultyParams().accuracy) {
               this.comboHitsLeft = 2 + RNG.nextInt(2);
            } else {
               this.inCombo = false;
            }
         }
      }
   }

   private void doCritPhase2(WeaponSelector.WeaponType weapon, float charge, String name, vexbot.EffectiveSettings esForAim, boolean targetInWeb) {
      vexbot.EffectiveSettings critEs = vexbot.EffectiveSettings.of(name);
      double critVelThreshold = critEs.difficultyParams().critThreshold;
      boolean falling = this.bot.method_18798().field_1351 < critVelThreshold && this.bot.field_6017 > 0.0 && !this.bot.method_24828();
      if (this.tickCount - this.critJumpTick > 15) {
         this.jumpedForCrit = false;
      } else if (!falling || !(charge < 0.92F)) {
         if (!falling || McCompat.invulnerableTime(this.target) <= 2 && !this.target.method_6039()) {
            if (falling) {
               this.critSwingHold = 2;
               this.critSwingNow(esForAim, this.target);
               if (!targetInWeb && esForAim.roll()) {
                  this.noKbHoldW = 5;
               }

               this.jumpedForCrit = false;
               this.critFollowUpWindow = 12;
               this.critChainWindow = 30;
            }
         }
      }
   }

   private void doSweep(WeaponSelector.WeaponType weapon, float charge, String name, vexbot.EffectiveSettings esForAim, boolean targetInWeb) {
      if (charge >= 1.0F) {
         this.sprintOffForCrit();
         BotCommands.setMovement(this.server, name, 0.0F, 0.0F);
         this.critSwingHold = 2;
         this.orientAndSwing(esForAim);
         this.jumpedForCrit = false;
      }
   }

   private void doPinFleeing(WeaponSelector.WeaponType weapon, float charge, String name, vexbot.EffectiveSettings esForAim, boolean targetInWeb) {
      this.sprintOffForCrit();
      BotCommands.setMovement(this.server, name, 1.0F, 0.0F);
      this.critSwingHold = 2;
      this.orientAndSwing(esForAim);
      this.jumpedForCrit = false;
   }

   private void doCritJump(WeaponSelector.WeaponType weapon, float charge, String name, vexbot.EffectiveSettings esForAim, boolean targetInWeb) {
      boolean doubleCrit = this.critFollowUpWindow > 0 && !this.target.method_24828() && this.bot.method_5739(this.target) <= 2.6;
      if (!this.bot.method_24828()) {
         if (charge >= 0.95F && this.bot.field_6017 > 0.0) {
            this.critSwingHold = 2;
            this.critSwingNow(esForAim, this.target);
            if (esForAim.roll()) {
               this.noKbHoldW = 5;
            }
         }
      } else if (doubleCrit && charge >= 0.95F) {
         BotCommands.jumpOnce(this.server, name);
         this.jumpedForCrit = true;
         this.critJumpTick = this.tickCount;
         this.critFollowUpWindow = 0;
      } else {
         if (!targetInWeb) {
            boolean critNow = (
                  this.critChainWindow > 0
                     || this.targetLandWindow > 0
                     || this.healPunishWindow > 0
                     || this.armorPunishWindow > 0
                     || this.overextendWindow > 0
                     || this.axeController.punishActive()
               )
               && this.bot.method_5739(this.target) <= 3.4;
            boolean earlyJump = !critNow
               && this.earlyCritThisCycle
               && charge < 0.95F
               && this.bot.method_5739(this.target) < 2.0
               && this.targetPingMs <= 200
               && !this.targetCornered()
               && !this.targetAtLedge();
            if (charge < (!critNow && !earlyJump ? 0.95F : 0.55F)) {
               return;
            }

            if (!critNow && this.targetDescending() && this.swingHold < 6) {
               this.swingHold++;
               return;
            }

            if (!critNow && this.shouldHoldSwing()) {
               this.hitSelectHold++;
               return;
            }

            if (critNow || this.readyToFire(charge, earlyJump ? 0.55F : 0.95F)) {
               this.hitSelectHold = 0;
               if (McCompat.invulnerableTime(this.target) > 6) {
                  if (!critNow) {
                     this.reactionCountdown = 0;
                  }

                  return;
               }

               this.swingHold = 0;
               if (!critNow && !earlyJump && this.comboOpener(name, esForAim)) {
                  return;
               }

               this.targetLandWindow = 0;
               BotCommands.jumpOnce(this.server, name);
               this.jumpedForCrit = true;
               this.critJumpTick = this.tickCount;
            }
         } else if (!this.botIsInWeb() && charge >= 0.95F && this.bot.method_5739(this.target) <= this.attackRange) {
            BotCommands.stopMoving(this.server, name);
            this.sprintOffForCrit();
            if (this.bot.method_18798().method_37268() < 0.0025) {
               BotCommands.jumpOnce(this.server, name);
               this.jumpedForCrit = true;
               this.critJumpTick = this.tickCount;
            }
         }
      }
   }

   private void doFallback(WeaponSelector.WeaponType weapon, float charge, String name, vexbot.EffectiveSettings esForAim, boolean targetInWeb) {
      this.jumpedForCrit = false;
      if ((!targetInWeb || this.botIsInWeb()) && charge >= 0.95F) {
         if (this.targetDescending() && this.swingHold < 6) {
            this.swingHold++;
            return;
         }

         if (this.readyToFire(charge, 0.95F)) {
            this.swingHold = 0;
            this.bot.method_5728(true);
            this.orientAndSwing(esForAim);
         }
      }
   }

   private void craftWindChargesFromBreezeRods() {
      class_1661 inv = this.bot.method_31548();

      for (int crafted = 0; crafted < 4; crafted++) {
         int wc = 0;

         for (int i = 0; i < 36; i++) {
            class_1799 s = inv.method_5438(i);
            if (s.method_31574(class_1802.field_49098)) {
               wc += s.method_7947();
            }
         }

         if (this.bot.method_6079().method_31574(class_1802.field_49098)) {
            wc += this.bot.method_6079().method_7947();
         }

         if (wc >= 32) {
            return;
         }

         int rodSlot = -1;

         for (int ix = 0; ix < 36; ix++) {
            if (inv.method_5438(ix).method_31574(class_1802.field_49821)) {
               rodSlot = ix;
               break;
            }
         }

         if (rodSlot < 0) {
            return;
         }

         boolean room = inv.method_5438(rodSlot).method_7947() == 1;
         if (!room) {
            for (int ixx = 0; ixx < 36; ixx++) {
               class_1799 s = inv.method_5438(ixx);
               if (s.method_7960() || s.method_31574(class_1802.field_49098) && s.method_7947() <= 60) {
                  room = true;
                  break;
               }
            }
         }

         if (!room) {
            return;
         }

         inv.method_5438(rodSlot).method_7934(1);
         class_1799 charges = new class_1799(class_1802.field_49098, 4);
         if (inv.method_5438(rodSlot).method_7960()) {
            inv.method_5447(rodSlot, charges);
         } else {
            boolean placed = false;

            for (int ixxx = 0; ixxx < 36 && !placed; ixxx++) {
               class_1799 s = inv.method_5438(ixxx);
               if (s.method_31574(class_1802.field_49098) && s.method_7947() <= 60) {
                  s.method_7933(4);
                  placed = true;
               }
            }

            for (int ixxxx = 0; ixxxx < 36 && !placed; ixxxx++) {
               if (inv.method_5438(ixxxx).method_7960()) {
                  inv.method_5447(ixxxx, charges);
                  placed = true;
               }
            }

            if (!placed) {
               McCompat.drop(this.bot, charges, false);
               return;
            }
         }
      }
   }

   private void craftPlanksFromLogs() {
      class_1661 inv = this.bot.method_31548();
      class_2378<class_1792> items = this.server.method_30611().method_30530(class_7924.field_41197);

      for (int crafted = 0; crafted < 4; crafted++) {
         int logSlot = -1;

         for (int i = 0; i < 36; i++) {
            if (inv.method_5438(i).method_31573(class_3489.field_15539)) {
               logSlot = i;
               break;
            }
         }

         if (logSlot < 0) {
            return;
         }

         class_1799 log = inv.method_5438(logSlot);
         class_1792 planks = planksFor(items, log);
         if (planks == null) {
            return;
         }

         boolean room = log.method_7947() == 1;
         if (!room) {
            for (int ix = 0; ix < 36; ix++) {
               class_1799 s = inv.method_5438(ix);
               if (s.method_7960() || s.method_31574(planks) && s.method_7947() <= 60) {
                  room = true;
                  break;
               }
            }
         }

         if (!room) {
            return;
         }

         log.method_7934(1);
         class_1799 out = new class_1799(planks, 4);
         if (inv.method_5438(logSlot).method_7960()) {
            inv.method_5447(logSlot, out);
         } else if (!inv.method_7394(out) && !out.method_7960()) {
            McCompat.drop(this.bot, out, false);
            return;
         }
      }
   }

   private static class_1792 planksFor(class_2378<class_1792> items, class_1799 log) {
      String path = items.method_10221(log.method_7909()).method_12832();
      String base = path.startsWith("stripped_") ? path.substring("stripped_".length()) : path;
      int cut = base.lastIndexOf(95);
      if (cut <= 0) {
         return null;
      } else {
         class_1792 planks = (class_1792)items.method_63535(class_2960.method_60656(base.substring(0, cut) + "_planks"));
         return planks != null && planks != class_1802.field_8162 ? planks : null;
      }
   }

   private void afterAttackBlockhit() {
      if (this.offhandManager.hasShieldInOffhand()) {
         int window = switch (this.effectiveSettings.playStyle()) {
            case SAFE, DEFENSIVE -> 40;
            case AGGRESSIVE -> 12;
            default -> 30;
         };
         if (this.targetHighPing) {
            window += 8;
         }

         this.shieldController.requestBlockhit(window);
      }
   }

   private boolean targetDescending() {
      return this.target != null && !this.target.method_24828() ? this.target.method_18798().field_1351 < -0.08 : false;
   }

   private boolean opponentAggressive() {
      if (!(this.target instanceof class_1657)) {
         return false;
      } else {
         class_243 tv = this.target.method_18798();
         double hs = Math.sqrt(tv.field_1352 * tv.field_1352 + tv.field_1350 * tv.field_1350);
         if (hs < 0.03) {
            return false;
         } else {
            class_243 toBot = this.bot.method_73189().method_1020(this.target.method_73189());
            double len = Math.sqrt(toBot.field_1352 * toBot.field_1352 + toBot.field_1350 * toBot.field_1350);
            if (len < 0.001) {
               return false;
            } else {
               double dot = (tv.field_1352 * toBot.field_1352 + tv.field_1350 * toBot.field_1350) / len;
               return dot > 0.05;
            }
         }
      }
   }

   private boolean shouldStartCombo() {
      if (this.target == null) {
         return false;
      } else if (!this.comboThisCycle) {
         return false;
      } else if (this.jumpedForCrit) {
         return false;
      } else if (this.critChainWindow > 0) {
         return false;
      } else {
         boolean chainLive = this.fightState.comboHits() >= 1 && this.fightState.ticksSinceOurHit() <= 20;
         if (!chainLive && this.canAttemptCrit()) {
            return false;
         } else if (this.bot.method_5739(this.target) > this.attackRange + 0.5) {
            return false;
         } else if (this.bot.method_6032() <= 3.0F) {
            return false;
         } else if (this.target.method_6039()) {
            return false;
         } else {
            class_243 vel = this.bot.method_18798();
            return !(Math.sqrt(vel.field_1352 * vel.field_1352 + vel.field_1350 * vel.field_1350) > 0.4);
         }
      }
   }

   private int countNearbyEnemies() {
      int n = 0;

      for (class_3222 p : this.server.method_3760().method_14571()) {
         if (p.method_5805() && !p.method_7325() && !(this.bot.method_5739(p) > this.attackRange) && !McCompat.tags(p).contains("vexbot")) {
            if (p != this.target) {
               String pName = p.method_5820();
               if (this.effectiveSettings.ignoreCreative() && p.method_68878()
                  || pName.equalsIgnoreCase(BotManager.getFollowTarget(this.botName))
                  || TeamManager.isAlliedWithBot(this.botName, pName)) {
                  continue;
               }
            }

            n++;
         }
      }

      return n;
   }

   private boolean canAttemptCrit() {
      if (this.bot.method_5799()) {
         return false;
      } else if (this.bot.method_6101()) {
         return false;
      } else if (this.botIsInWeb()) {
         return false;
      } else {
         class_243 vel = this.bot.method_18798();
         double horizVel = Math.sqrt(vel.field_1352 * vel.field_1352 + vel.field_1350 * vel.field_1350);
         return horizVel > 0.65 ? false : this.critFootingSafe();
      }
   }

   private boolean critFootingSafe() {
      if (this.critFootingTick == this.tickCount) {
         return this.critFootingOk;
      } else {
         this.critFootingTick = this.tickCount;
         this.critFootingOk = true;
         if (this.target == null) {
            return true;
         } else {
            double dx = this.target.method_23317() - this.bot.method_23317();
            double dz = this.target.method_23321() - this.bot.method_23321();
            double len = Math.sqrt(dx * dx + dz * dz);
            if (len < 0.05) {
               return true;
            } else {
               this.critFootingOk = BunnyHopController.landingSafe(this.bot, Math.min(2.5, len + 0.5), dx / len, dz / len, 0.5) && this.lavaBehind() >= 2.0;
               return this.critFootingOk;
            }
         }
      }
   }

   private boolean targetCornered() {
      if (this.target == null) {
         return false;
      } else {
         double dx = this.target.method_23317() - this.bot.method_23317();
         double dz = this.target.method_23321() - this.bot.method_23321();
         double len = Math.hypot(dx, dz);
         if (len < 0.01) {
            return false;
         } else {
            class_3218 lvl = this.bot.method_51469();
            class_2338 feet = class_2338.method_49637(this.target.method_23317() + dx / len, this.target.method_23318(), this.target.method_23321() + dz / len);
            return !lvl.method_8320(feet).method_26220(lvl, feet).method_1110()
               && !lvl.method_8320(feet.method_10084()).method_26220(lvl, feet.method_10084()).method_1110();
         }
      }
   }

   private boolean targetAtLedge() {
      if (this.target != null && this.target.method_24828()) {
         double dx = this.target.method_23317() - this.bot.method_23317();
         double dz = this.target.method_23321() - this.bot.method_23321();
         double len = Math.hypot(dx, dz);
         if (len < 0.01) {
            return false;
         } else {
            class_3218 lvl = this.bot.method_51469();
            class_2338 spot = class_2338.method_49637(
               this.target.method_23317() + dx / len * 1.5, this.target.method_23318(), this.target.method_23321() + dz / len * 1.5
            );
            if (!lvl.method_8320(spot).method_26220(lvl, spot).method_1110()) {
               return false;
            } else {
               for (int down = 1; down <= 4; down++) {
                  class_2338 below = spot.method_10087(down);
                  if (!lvl.method_8320(below).method_26220(lvl, below).method_1110()) {
                     return false;
                  }
               }

               return true;
            }
         }
      } else {
         return false;
      }
   }

   private void tryJumpReset() {
      if (this.jumpResetCooldown > 0) {
         this.jumpResetCooldown--;
      } else if (this.target != null && this.bot.method_24828()) {
         if (!this.bot.method_6115()) {
            if (!(this.bot.method_5739(this.target) > 3.5)) {
               if (this.target instanceof class_3222 tp) {
                  if (!(this.bot.method_7261(0.0F) >= 0.7F)) {
                     if (!(tp.method_7261(0.0F) < 0.85F)) {
                        class_243 look = tp.method_5720();
                        class_243 toBot = this.bot.method_73189().method_1020(tp.method_73189()).method_1029();
                        double dot = look.field_1352 * toBot.field_1352 + look.field_1350 * toBot.field_1350;
                        if (!(dot < 0.7)) {
                           if (!vexbot.EffectiveSettings.of(this.botName).rollJumpReset()) {
                              this.jumpResetCooldown = 15;
                           } else {
                              BotCommands.jumpOnce(this.server, this.botName);
                              this.jumpResetCooldown = 15;
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private boolean isKnockedBack() {
      if (this.target == null) {
         return false;
      } else {
         class_243 vel = this.bot.method_18798();
         double horizSpeed = Math.sqrt(vel.field_1352 * vel.field_1352 + vel.field_1350 * vel.field_1350);
         if (horizSpeed <= 0.15) {
            return false;
         } else {
            class_243 toTarget = this.target.method_73189().method_1020(this.bot.method_73189()).method_1029();
            double dot = vel.field_1352 * toTarget.field_1352 + vel.field_1350 * toTarget.field_1350;
            return dot < 0.0;
         }
      }
   }

   private void chooseHitReaction(boolean cpvpMode, boolean specialExecuting) {
      this.hitReact = 0;
      if (this.target != null
         && this.target.method_5805()
         && this.bot.method_6065() == this.target
         && !cpvpMode
         && !specialExecuting
         && !this.healingController.isHealing()
         && !this.bot.method_6115()
         && WeaponSelector.getType(this.bot.method_6047()) == WeaponSelector.WeaponType.SWORD) {
         vexbot.EffectiveSettings es = vexbot.EffectiveSettings.of(this.botName);
         if (!this.jumpedForCrit && this.critSwingHold <= 0) {
            int delay = this.rollReactionDelay();
            if (this.ticksUntilStrong() <= 2 + delay && es.roll()) {
               this.hitReact = 1;
               this.hitReactTicks = 4 + delay;
               this.hitReactDelay = delay;
            } else if (!this.isHardIncomingHit() && this.ticksUntilCharge(0.92F) <= 8 && es.roll()) {
               this.hitReact = 2;
               this.hitReactTicks = 14;
               this.hitReactDelay = 0;
            }
         } else {
            if (this.ticksUntilCharge(0.92F) <= 8 && es.roll()) {
               this.hitReact = 2;
               this.hitReactTicks = 14;
               this.hitReactDelay = 0;
            }
         }
      }
   }

   private boolean runHitReaction() {
      if (this.hitReactTicks > 0
         && this.target != null
         && this.target.method_5805()
         && WeaponSelector.getType(this.bot.method_6047()) == WeaponSelector.WeaponType.SWORD) {
         vexbot.EffectiveSettings es = vexbot.EffectiveSettings.of(this.botName);
         if (this.hitReact != 1) {
            this.knockbackTicks++;
            this.inCombo = false;
            this.aimAtTarget();
            BotCommands.setMovement(this.server, this.botName, 1.0F, 0.0F);
            boolean falling = !this.bot.method_24828() && this.bot.field_6017 > 0.0 && this.bot.method_18798().field_1351 < 0.0;
            if (falling) {
               this.sprintOffForCrit();
               if (this.bot.method_7261(0.0F) >= 0.92F && this.canSwingAt(this.target) && McCompat.invulnerableTime(this.target) <= 10) {
                  this.critSwingHold = 2;
                  this.critSwingNow(es, this.target);
                  this.jumpedForCrit = false;
                  this.hitReact = 0;
                  this.hitReactTicks = 0;
               }

               return true;
            } else if (this.bot.method_24828() && this.hitReactTicks < 12) {
               this.hitReact = 0;
               this.hitReactTicks = 0;
               return false;
            } else {
               this.bot.method_5728(true);
               BotCommands.setSprinting(this.server, this.botName, true);
               return true;
            }
         } else if (this.hitReactDelay > 0) {
            this.hitReactDelay--;
            return false;
         } else if (this.strongReady() && this.canSwingAt(this.target) && McCompat.invulnerableTime(this.target) <= 10) {
            this.knockbackTicks++;
            this.inCombo = false;
            this.aimAtTarget();
            BotCommands.setMovement(this.server, this.botName, 1.0F, 0.0F);
            this.bot.method_5728(true);
            BotCommands.setSprinting(this.server, this.botName, true);
            this.orientAndSwing(es);
            this.sprintHitHold = 2;
            this.reactionCountdown = -1;
            this.hitReact = 0;
            this.hitReactTicks = 0;
            return true;
         } else {
            return false;
         }
      } else {
         this.hitReact = 0;
         return false;
      }
   }

   private boolean canSwingAt(class_1309 t) {
      return this.isFacingTarget() && this.bot.method_6057(t) && this.bot.method_5739(t) <= this.swingReach.get(this.attackRange);
   }

   private boolean strongReady() {
      return this.bot.method_7261(0.5F) > 0.9F;
   }

   private int ticksUntilStrong() {
      float delay = this.bot.method_7279();
      int ticker = Math.round(this.bot.method_7261(0.0F) * delay);
      int firstStrong = (int)Math.floor(0.9F * delay - 0.5F) + 1;
      return Math.max(0, firstStrong - ticker);
   }

   private int ticksUntilCharge(float charge) {
      float now = this.bot.method_7261(0.0F);
      return now >= charge ? 0 : (int)Math.ceil((charge - now) * this.bot.method_7279());
   }

   private boolean isHardIncomingHit() {
      if (!this.isKnockedBack()) {
         return false;
      } else {
         class_243 vel = this.bot.method_18798();
         double horizSpeed = Math.sqrt(vel.field_1352 * vel.field_1352 + vel.field_1350 * vel.field_1350);
         return horizSpeed > 0.38;
      }
   }

   private boolean incomingCritDive() {
      if (this.target instanceof class_1657 p) {
         if (p.method_24828()) {
            return false;
         } else if (p.method_18798().field_1351 > -0.05) {
            return false;
         } else {
            return p.method_23318() < this.bot.method_23318() - 0.1 ? false : p.method_7261(0.0F) >= 0.85F;
         }
      } else {
         return false;
      }
   }

   private class_1657 smashOverhead(class_1309 e) {
      if (e instanceof class_1657 p && !p.method_24828() && !(p.method_23318() - this.bot.method_23318() < 1.5)) {
         double dx = p.method_23317() - this.bot.method_23317();
         double dz = p.method_23321() - this.bot.method_23321();
         return dx * dx + dz * dz <= 36.0 && this.carriesSmashWeapon(p) ? p : null;
      } else {
         return null;
      }
   }

   private boolean canGoUpNow() {
      if (!this.bot.method_24828() || this.cpvpMode || this.aiTier != BotAiTier.FULL || this.healingController.isHealing()) {
         return false;
      } else if (!this.bot.method_5799() && !this.bot.method_5771() && !this.bot.method_5765()) {
         class_1661 inv = this.bot.method_31548();
         int mace = -1;
         int charge = -1;

         for (int i = 0; i < 36 && (mace < 0 || charge < 0); i++) {
            class_1799 st = inv.method_5438(i);
            if (mace < 0 && st.method_31574(class_1802.field_49814)) {
               mace = i;
            }

            if (charge < 0 && st.method_31574(class_1802.field_49098)) {
               charge = i;
            }
         }

         return mace >= 0 && charge >= 0 && !this.bot.method_7357().method_7904(inv.method_5438(charge));
      } else {
         return false;
      }
   }

   private boolean hasShieldForDive() {
      class_1799 off = this.bot.method_6079();
      if (off.method_31574(class_1802.field_8255)) {
         return !this.bot.method_7357().method_7904(off);
      } else {
         class_1661 inv = this.bot.method_31548();

         for (int i = 0; i < 36; i++) {
            class_1799 st = inv.method_5438(i);
            if (st.method_31574(class_1802.field_8255)) {
               return !this.bot.method_7357().method_7904(st);
            }
         }

         return false;
      }
   }

   private boolean isIncomingFallAttack(class_1309 target) {
      if (target == null) {
         return false;
      } else if (target.method_23318() - this.bot.method_23318() < 3.0) {
         return false;
      } else {
         double dx = target.method_23317() - this.bot.method_23317();
         double dz = target.method_23321() - this.bot.method_23321();
         if (dx * dx + dz * dz > 12.25) {
            return false;
         } else {
            return this.fallVelY(target) >= -0.3 ? false : this.carriesSmashWeapon(target);
         }
      }
   }

   private double fallVelY(class_1309 e) {
      return e == this.target ? this.targetVelocity().field_1351 : e.method_18798().field_1351;
   }

   private boolean carriesSmashWeapon(class_1309 target) {
      return target instanceof class_1657 p
         ? StunSlamDummy.carriesMaceOrSpear(p)
         : StunSlamDummy.isMaceOrSpear(target.method_6047()) || StunSlamDummy.isMaceOrSpear(target.method_6079());
   }

   private boolean shouldHoldFallShield(class_1309 target) {
      if (target == null) {
         return false;
      } else {
         MaceDiveForecast.Dive d = this.diveForecast.of(target);
         if (d != null && d.ticks() <= 10) {
            return true;
         } else {
            double dx = target.method_23317() - this.bot.method_23317();
            double dz = target.method_23321() - this.bot.method_23321();
            if (dx * dx + dz * dz > 20.25) {
               return false;
            } else if (!this.carriesSmashWeapon(target)) {
               return false;
            } else {
               boolean atGround = target.method_24828() || target.method_23318() - this.bot.method_23318() <= 0.5;
               return !atGround;
            }
         }
      }
   }

   private void faceEntity(class_1309 e) {
      class_243 eye = this.bot.method_33571();
      float[] a = BotMath.getAngles(
         eye.field_1352, eye.field_1351, eye.field_1350, e.method_23317(), e.method_23318() + e.method_17682() * 0.5, e.method_23321()
      );
      this.bot.method_36456(a[0]);
      this.bot.method_5847(a[0]);
      this.bot.method_36457(a[1]);
   }

   private void startMaceDodge(class_1309 target) {
      double dx = this.bot.method_23317() - target.method_23317();
      double dz = this.bot.method_23321() - target.method_23321();
      double len = Math.sqrt(dx * dx + dz * dz);
      if (len < 0.01) {
         dx = 1.0;
         dz = 0.0;
      } else {
         dx /= len;
         dz /= len;
      }

      this.dodgeYaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
      this.dodgeTicksLeft = 10;
   }

   private void tickMaceDodgeMovement() {
      if (this.target != null) {
         this.lookAtTarget();
      }

      double rad = Math.toRadians(this.bot.method_36454());
      double fx = -Math.sin(rad);
      double fz = Math.cos(rad);
      double rx = Math.cos(rad);
      double rz = Math.sin(rad);
      double aRad = Math.toRadians(this.dodgeYaw);
      double ax = -Math.sin(aRad);
      double az = Math.cos(aRad);
      float forward = (float)(ax * fx + az * fz);
      float strafe = (float)(ax * rx + az * rz);
      this.meleeMove(this.botName, forward, strafe);
      this.bot.method_5728(false);
   }

   private void startFallAttackShield() {
      if (this.offhandManager.hasShieldInOffhand()) {
         this.stopMainHandShield();
         this.fallShieldUsesOffhand = true;
         if (!this.bot.method_6115()) {
            this.bot.method_6019(class_1268.field_5810);
         }
      } else {
         this.fallShieldUsesOffhand = false;
         if (this.mainHandShieldSlot < 0) {
            this.startMainHandShield();
         } else {
            InventoryUtils.select(this.bot.method_31548(), this.mainHandShieldSlot);
            if (!this.bot.method_6115()) {
               this.bot.method_6019(class_1268.field_5808);
            }
         }
      }
   }

   private void tickFallAttackShield() {
      if (!this.hasShieldForDive()) {
         this.stopFallAttackShield();
      } else {
         if (this.bot.method_6115() && !this.bot.method_6030().method_31574(class_1802.field_8255)) {
            this.bot.method_6021();
            this.healingController.biteInterrupted();
         }

         if (this.fallShieldUsesOffhand) {
            if (!this.offhandManager.hasShieldInOffhand()) {
               this.fallShieldUsesOffhand = false;
               this.startMainHandShield();
            } else {
               if (!this.bot.method_6115() || this.bot.method_6058() != class_1268.field_5810) {
                  this.bot.method_6019(class_1268.field_5810);
               }
            }
         } else {
            if (this.mainHandShieldSlot >= 0) {
               InventoryUtils.select(this.bot.method_31548(), this.mainHandShieldSlot);
               if (!this.bot.method_6115()) {
                  this.bot.method_6019(class_1268.field_5808);
               }
            } else {
               this.startFallAttackShield();
            }
         }
      }
   }

   private void stopFallAttackShield() {
      this.stopMainHandShield();
      if (this.fallShieldUsesOffhand
         && this.bot.method_6115()
         && this.bot.method_6058() == class_1268.field_5810
         && this.bot.method_6030().method_31574(class_1802.field_8255)) {
         this.bot.method_6021();
      }

      this.fallShieldUsesOffhand = false;
   }

   private void startMainHandShield() {
      class_1661 inv = this.bot.method_31548();
      int srcSlot = -1;

      for (int i = 0; i < 36; i++) {
         if (inv.method_5438(i).method_31574(class_1802.field_8255)) {
            srcSlot = i;
            break;
         }
      }

      if (srcSlot >= 0) {
         int hotbarSlot;
         if (srcSlot < 9) {
            hotbarSlot = srcSlot;
            this.mainHandShieldSrc = -1;
         } else {
            hotbarSlot = InventoryUtils.moveToHotbarSafe(inv, srcSlot);
            this.mainHandShieldSrc = srcSlot;
         }

         this.mainHandShieldSlot = hotbarSlot;
         InventoryUtils.select(inv, hotbarSlot);
         this.bot.method_6019(class_1268.field_5808);
      }
   }

   private void stopMainHandShield() {
      if (this.mainHandShieldSlot >= 0) {
         if (this.bot.method_6115() && this.bot.method_6058() == class_1268.field_5808 && this.bot.method_6030().method_31574(class_1802.field_8255)) {
            this.bot.method_6021();
         }

         if (this.mainHandShieldSrc >= 0 && this.mainHandShieldSrc != this.mainHandShieldSlot) {
            class_1661 inv = this.bot.method_31548();
            class_1799 inHotbar = inv.method_5438(this.mainHandShieldSlot).method_7972();
            class_1799 atSource = inv.method_5438(this.mainHandShieldSrc).method_7972();
            inv.method_5447(this.mainHandShieldSrc, inHotbar);
            inv.method_5447(this.mainHandShieldSlot, atSource);
         }

         this.mainHandShieldSlot = -1;
         this.mainHandShieldSrc = -1;
      }
   }

   private void manageRangedPosition(double dist) {
      String name = this.botName;
      if (dist < 7.0) {
         this.pathFollower.reset();
         BotCommands.moveBackward(this.server, name);
         this.bot.method_5728(false);
      } else if (dist > 20.0) {
         this.pathFollower.chase(this.target, this.target.method_73189());
         this.bot.method_5728(true);
         this.bunnyHopController.tick(true);
      } else {
         this.pathFollower.reset();
         BotCommands.stopMoving(this.server, name);
         this.bot.method_5728(false);
      }
   }

   private void breatheWhileIdle() {
      if (this.bot.method_5869()) {
         this.bot.method_6100(true);
         this.idleSurfacing = true;
      } else if (this.idleSurfacing) {
         this.bot.method_6100(false);
         this.idleSurfacing = false;
      }
   }

   private void idle() {
      if (this.viaNav(() -> this.wanderController.tick(this.pathFollower::chase))) {
         if (this.wanderController.isWalking()) {
            this.idleNav(true);
         }
      } else {
         BotCommands.stopMoving(this.server, this.botName);
         this.bot.method_5728(false);
         this.idleHumanizer.tick(this.tickCount);
         this.breatheWhileIdle();
      }

      if (this.weaponSelector.selectCrossbowIfAvailable()) {
         this.rangedController.tickPreload();
      }
   }

   private SwordPvpController.CpvpPick pickCpvp(class_1309 t) {
      boolean chainHp = this.fightState.isOpening() || t.method_6032() >= t.method_6063() * 0.8F;
      if (t.method_24828() && t.method_23318() - this.bot.method_23318() >= 1.0) {
         return SwordPvpController.CpvpPick.CRYSTAL;
      } else if (this.tickCount < this.crystalAfterChainUntil) {
         return SwordPvpController.CpvpPick.CRYSTAL;
      } else if (this.anchorAfterCrystal) {
         return chainHp ? SwordPvpController.CpvpPick.CHAIN : SwordPvpController.CpvpPick.ANCHOR;
      } else if (chainHp) {
         return SwordPvpController.CpvpPick.CHAIN;
      } else {
         int sinceAnchor = this.tickCount - this.oppAnchorTick;
         int sinceCrystal = this.tickCount - this.oppCrystalTick;
         if (sinceAnchor <= 60 && sinceAnchor <= sinceCrystal) {
            return SwordPvpController.CpvpPick.ANCHOR;
         } else if (sinceCrystal <= 60) {
            return SwordPvpController.CpvpPick.CRYSTAL;
         } else {
            return this.preferAnchorOverCrystal(t) ? SwordPvpController.CpvpPick.ANCHOR : SwordPvpController.CpvpPick.CRYSTAL;
         }
      }
   }

   private void watchOpponentTool(class_1309 t) {
      class_1799 main = t.method_6047();
      if (main.method_31574(class_1802.field_23141) || main.method_31574(class_1802.field_8801)) {
         this.oppAnchorTick = this.tickCount;
      }
   }

   private void noteBlastFrom(class_1309 t) {
      if (t != null) {
         class_1282 src = this.bot.method_6081();
         if (src != null) {
            if (src.method_5526() instanceof class_1511 && src.method_5529() == t) {
               this.oppCrystalTick = this.tickCount;
            } else if (src.method_49708(class_8111.field_42334) && this.bot.field_6012 - this.anchorPvpController.lastDetonateTick() > 2) {
               this.oppAnchorTick = this.tickCount;
            }
         }
      }
   }

   private void cpvpFootwork(class_1309 target, double dist) {
      if (dist > 3.0) {
         this.pathFollower.chase(target, target.method_73189());
         this.bot.method_5728(true);
      } else {
         this.pathFollower.reset();
         if (--this.cpvpStrafeTicks <= 0) {
            this.cpvpStrafeDir = RNG.nextBoolean() ? 1 : -1;
            this.cpvpStrafeTicks = 15 + RNG.nextInt(25);
         }

         float[] angles = BotMath.getAngles(
            this.bot.method_33571().field_1352,
            this.bot.method_33571().field_1351,
            this.bot.method_33571().field_1350,
            target.method_23317(),
            target.method_23320(),
            target.method_23321()
         );
         float yaw = BotMath.wrapDegrees(BotMath.smoothYawToward(this.bot.method_36454(), angles[0], 32.0F));
         this.bot.method_36456(yaw);
         this.bot.method_5847(yaw);
         this.bot.method_5636(yaw);
         this.bot.method_5728(false);
         this.meleeMove(this.botName, dist < 1.8 ? -0.5F : 0.0F, this.cpvpStrafeDir);
      }
   }

   private boolean preferAnchorOverCrystal(class_1309 t) {
      if (t == null) {
         return false;
      } else if (this.bot.method_51469().method_27983() == class_1937.field_25180) {
         return false;
      } else {
         boolean cpvp = this.inCrystalPvpMode(t);
         if (this.fightState.isOpening()) {
            return true;
         } else if (cpvp && this.tickCount - this.lastAnchorActiveTick < 10) {
            return false;
         } else {
            double score = 0.7;
            if (t.method_24828()) {
               score += 0.12;
            }

            if (t.method_6032() > 14.0F) {
               score += 0.08;
            }

            double speedSq = t.method_18798().method_37268();
            if (speedSq < 0.02) {
               score += 0.07;
            }

            if (cpvp && t.method_23318() - this.bot.method_23318() >= 2.0) {
               score -= 0.15;
            }

            return RNG.nextDouble() < score;
         }
      }
   }

   private boolean inCrystalPvpMode(class_1309 t) {
      if (t instanceof class_1657 && t.method_5805()) {
         if (this.bot.method_5739(t) > 40.0) {
            return false;
         } else {
            if (this.cpvpKitSlot.due(this.bot, 4)) {
               boolean totem = this.hasItemInInventory(class_1802.field_8288);
               boolean crystalReady = totem && this.hasItemInInventory(class_1802.field_8301) && this.hasItemInInventory(class_1802.field_8281);
               boolean anchorReady = totem && this.hasItemInInventory(class_1802.field_23141) && this.hasItemInInventory(class_1802.field_8801);
               this.cpvpCrystalKit = crystalReady;
               this.cpvpAnchorKit = anchorReady;
            }

            return this.cpvpCrystalKit || this.cpvpAnchorKit && this.bot.method_51469().method_27983() != class_1937.field_25180;
         }
      } else {
         return false;
      }
   }

   private boolean hasItemInInventory(class_1792 item) {
      if (InventoryWatcher.find(this.bot, item) >= 0) {
         return true;
      } else {
         class_1661 inv = this.bot.method_31548();

         for (int i = 36; i <= 40; i++) {
            if (inv.method_5438(i).method_31574(item)) {
               return true;
            }
         }

         return false;
      }
   }

   private class_243 findLowGroundNearTarget(class_1309 target) {
      if (target == null) {
         return null;
      } else {
         class_1937 level = this.bot.method_51469();
         double targetX = target.method_23317();
         double targetZ = target.method_23321();
         int targetFeetY = (int)Math.floor(target.method_23318());
         class_243 best = null;
         double bestHorizSq = Double.MAX_VALUE;

         for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
               int x = (int)Math.floor(targetX) + dx;
               int z = (int)Math.floor(targetZ) + dz;

               for (int dy = 2; dy <= 8; dy++) {
                  class_2338 floor = new class_2338(x, targetFeetY - dy, z);
                  if (level.method_8320(floor).method_26206(level, floor, class_2350.field_11036)) {
                     class_2338 stand = floor.method_10084();
                     if (level.method_8320(stand).method_26215() && level.method_8320(stand.method_10084()).method_26215()) {
                        class_243 standVec = class_243.method_24953(stand);
                        double hdx = standVec.field_1352 - targetX;
                        double hdz = standVec.field_1350 - targetZ;
                        double horizSq = hdx * hdx + hdz * hdz;
                        if (!(horizSq > 42.25) && horizSq < bestHorizSq) {
                           bestHorizSq = horizSq;
                           best = standVec;
                        }
                        break;
                     }
                  }
               }
            }
         }

         return best;
      }
   }

   private boolean isFacingTarget() {
      if (this.target == null) {
         return false;
      } else {
         double dx = this.target.method_23317() - this.bot.method_23317();
         double dz = this.target.method_23321() - this.bot.method_23321();
         float angleToTarget = (float)Math.toDegrees(Math.atan2(-dx, dz));
         float diff = Math.abs(BotMath.wrapDegrees(this.bot.method_5791() - angleToTarget));
         return diff < 60.0F;
      }
   }

   private class_1309 orderedTargetWhileFollowing(String followName) {
      class_3222 escorted = this.resolveFollowEntity(followName);
      String ordered = BotManager.getAttackTarget(this.botName);
      if (ordered != null && TeamFormationOrders.isTeamOrder(this.botName, ordered)) {
         ordered = null;
      }

      if (ordered != null) {
         class_3222 t = BotManager.resolvePlayerOrBotByName(this.server, ordered);
         if (t != null && t != this.bot && t != escorted && t.method_5805() && !t.method_7325() && !TeamManager.isAlliedWithBot(this.botName, t.method_5820())) {
            return t;
         }

         if (t == null || !t.method_5805() || t.method_7325()) {
            BotManager.clearAttackTarget(this.botName);
         }
      }

      TeamManager.BotTeam team = TeamManager.getTeamForBot(this.botName);
      if (team == null) {
         return null;
      } else {
         vexbot.EffectiveSettings es = vexbot.EffectiveSettings.of(this.botName);

         class_3222 chosen = switch (team.getMode()) {
            case SPECIFIC -> this.resolveSpecificTeamTarget(team, es, this.botName);
            case SPECIFIC_TEAMS -> this.shareOrCloser(
               this.pinnedTarget(es, this.botName), this.nearestFromTargetTeams(team.getName(), team.getTargetTeamNames(), es)
            );
            default -> null;
         };
         return chosen != null && chosen != escorted && chosen.method_51469() == this.bot.method_51469() && !(this.bot.method_5739(chosen) > 64.0)
            ? chosen
            : null;
      }
   }

   private boolean onOrderedFight() {
      if (this.target instanceof class_3222 t && t.method_5805()) {
         String name = t.method_5820();
         String ordered = BotManager.getAttackTarget(this.botName);
         if (ordered != null && ordered.equalsIgnoreCase(name) && !TeamFormationOrders.isTeamOrder(this.botName, ordered)) {
            return true;
         } else {
            TeamManager.BotTeam team = TeamManager.getTeamForBot(this.botName);
            if (team == null) {
               return false;
            } else {
               return switch (team.getMode()) {
                  case SPECIFIC -> TeamManager.targetNamesContains(team.getTargetNames(), name)
                     || name.equalsIgnoreCase(String.valueOf(TeamManager.getAssignedTarget(this.botName)));
                  case SPECIFIC_TEAMS -> {
                     TeamManager.BotTeam theirs = TeamManager.getTeamForMember(name);
                     yield theirs != null && !theirs.getName().equalsIgnoreCase(team.getName()) && team.getTargetTeamNames().contains(theirs.getName());
                  }
                  default -> false;
               };
            }
         }
      } else {
         return false;
      }
   }

   private class_1309 resolveEscortThreat(String followName) {
      class_1309 chosen = this.orderedTargetWhileFollowing(followName);
      if (chosen != null) {
         return chosen;
      } else {
         double leash = 32.0;
         class_3222 escortedBoss = this.resolveFollowEntity(followName);
         double regroup = TeamFormationOrders.regroupDistance(this.botName, followName);
         if (regroup > 0.0) {
            leash = regroup;
            if (escortedBoss != null && this.bot.method_5739(escortedBoss) > regroup) {
               this.revengeTargetName = null;
               return null;
            }
         }

         String teamOrder = BotManager.getAttackTarget(this.botName);
         if (teamOrder != null && TeamFormationOrders.isTeamOrder(this.botName, teamOrder)) {
            class_3222 t = BotManager.resolvePlayerOrBotByName(this.server, teamOrder);
            if (t != null
               && t != this.bot
               && t.method_5805()
               && !t.method_7325()
               && !TeamManager.isAlliedWithBot(this.botName, t.method_5820())
               && (escortedBoss == null || t.method_5739(escortedBoss) <= leash)) {
               return t;
            }
         }

         if (this.bot.method_6065() instanceof class_3222 sp
            && sp.method_5805()
            && !sp.method_7325()
            && sp != this.bot
            && !sp.method_5820().equals(this.botName)) {
            this.revengeTargetName = sp.method_5820();
         }

         if (this.revengeTargetName == null) {
            return null;
         } else {
            class_3222 threat = BotManager.resolveOtherPlayerByName(this.server, this.bot, this.revengeTargetName);
            if (threat == null || threat.method_7325() || TeamManager.isAlliedWithBot(this.botName, threat.method_5820())) {
               this.revengeTargetName = null;
               return null;
            } else if (!threat.method_5805()) {
               this.revengeTargetName = null;
               return null;
            } else {
               String threatName = threat.method_5820();
               TeamManager.BotTeam followedTeam = this.resolveTeamByName(followName);
               if (followedTeam != null && TeamManager.isMemberOfTeam(followedTeam.getName(), threatName)) {
                  this.revengeTargetName = null;
                  return null;
               } else {
                  class_3222 escorted = this.resolveFollowEntity(followName);
                  if (escorted != null) {
                     if (threatName.equalsIgnoreCase(escorted.method_5820())) {
                        this.revengeTargetName = null;
                        return null;
                     }

                     if (threat.method_5739(escorted) > leash) {
                        this.revengeTargetName = null;
                        return null;
                     }
                  }

                  return threat;
               }
            }
         }
      }
   }

   private class_3222 resolveFollowEntity(String name) {
      if (name == null) {
         return null;
      } else {
         String selfName = this.botName;
         class_3222 human = BotManager.resolveNonBotPlayerByName(this.server, name);
         if (human != null && human.method_5805()) {
            return human;
         } else {
            class_3222 otherBot = BotManager.resolveTrackedBotPlayer(this.server, name);
            if (otherBot != null && otherBot.method_5805() && !otherBot.method_5820().equalsIgnoreCase(selfName)) {
               return otherBot;
            } else {
               TeamManager.BotTeam team = this.resolveTeamByName(name);
               return team != null ? this.nearestTeamMember(team, selfName) : null;
            }
         }
      }
   }

   private TeamManager.BotTeam resolveTeamByName(String name) {
      if (name == null) {
         return null;
      } else {
         TeamManager.BotTeam t = TeamManager.get(name);
         if (t != null) {
            return t;
         } else {
            for (String tn : TeamManager.teamNames()) {
               if (tn.equalsIgnoreCase(name)) {
                  return TeamManager.get(tn);
               }
            }

            return null;
         }
      }
   }

   private class_3222 nearestTeamMember(TeamManager.BotTeam team, String selfName) {
      class_3222 best = null;
      double bestSq = Double.MAX_VALUE;
      List<String> members = new ArrayList<>();
      members.addAll(team.getPlayerNames());
      members.addAll(team.getBotNames());

      for (String memberName : members) {
         if (!memberName.equalsIgnoreCase(selfName)) {
            class_3222 m = BotManager.resolvePlayerOrBotByName(this.server, memberName);
            if (m != null && m.method_5805()) {
               double d = this.bot.method_5858(m);
               if (d < bestSq) {
                  bestSq = d;
                  best = m;
               }
            }
         }
      }

      return best;
   }

   private void tickFollow(String playerName) {
      class_3222 followEntity = this.resolveFollowEntity(playerName);
      if (followEntity != null && followEntity.method_5805()) {
         boolean fly = BotManager.isFollowElytra(this.botName);
         FollowFormation.Type formation = BotManager.getFollowFormation(this.botName);
         class_243 goal;
         double stopDist;
         if (formation == FollowFormation.Type.NONE) {
            goal = followEntity.method_73189();
            stopDist = 2.5;
         } else {
            List<String> group = BotManager.followGroupAlive(this.server, playerName, fly);
            int idx = TeamFormationOrders.slotIndex(this.server, this.botName, playerName, group, formation, BotManager.getFollowRowWidth(this.botName), true);
            int n = Math.max(1, group.size());
            int rowWidth = BotManager.getFollowRowWidth(this.botName);
            if (idx < 0) {
               idx = 0;
            }

            FormationAnchor.Anchored anchor = FormationAnchor.of(followEntity, this.bot.method_51469().method_75260());
            this.formationYaw = FollowFormation.worldAligned(formation) ? 0.0F : anchor.yaw();
            TeamTactics orders = TeamFormationOrders.tacticsFor(this.botName);
            double spacing = orders != null ? orders.spacing : 2.0;
            goal = FollowFormation.slotWorldSpacedCentred(formation, idx, n, rowWidth, anchor.pos(), this.formationYaw, true, spacing);
            stopDist = this.inFormationSlot ? 0.9 : 0.45;
         }

         if (fly) {
            this.releaseFormationStance();
            if (this.elytraFollowController.tickFly(goal, followEntity.method_23318())) {
               return;
            }
         } else if (this.elytraFollowController.isFlying()) {
            this.elytraFollowController.land();
         }

         double dx = goal.field_1352 - this.bot.method_23317();
         double dz = goal.field_1350 - this.bot.method_23321();
         double dist = Math.sqrt(dx * dx + dz * dz);
         if (dist > stopDist) {
            this.inFormationSlot = false;
            class_1309 prevTarget = this.target;
            this.target = followEntity;
            if (formation == FollowFormation.Type.NONE) {
               this.pathFollower.chase(goal, followEntity.method_73189());
               this.bot.method_5847(this.bot.method_36454());
            } else {
               this.pathFollower.chase(goal);
            }

            this.target = prevTarget;
            TeamTactics pace = formation == FollowFormation.Type.NONE ? null : TeamFormationOrders.tacticsFor(this.botName);
            double speed = pace != null ? pace.movementSpeed : 1.0;
            if (speed < 0.95) {
               this.setSpeedScale((float)speed);
               this.bot.method_5728(false);
            } else {
               this.bot.method_5728(dist > 3.0 || speed > 1.25);
               if (speed >= 1.5
                  && dist > 4.0
                  && this.bot.method_24828()
                  && !BunnyHopController.runsInsteadOfHopping(this.bot)
                  && BunnyHopController.landingSafe(this.bot)) {
                  BotCommands.jumpOnce(this.server, this.botName);
               }
            }

            this.applyFormationStance(pace, formation, false);
         } else {
            this.pathFollower.reset();
            BotCommands.stopMoving(this.server, this.botName);
            this.bot.method_5728(false);
            this.inFormationSlot = true;
            this.applyFormationStance(formation == FollowFormation.Type.NONE ? null : TeamFormationOrders.tacticsFor(this.botName), formation, true);
            float yaw = formation == FollowFormation.Type.NONE
               ? (float)Math.toDegrees(
                  Math.atan2(-(followEntity.method_23317() - this.bot.method_23317()), followEntity.method_23321() - this.bot.method_23321())
               )
               : this.formationYaw;
            this.bot.method_36456(yaw);
            this.bot.method_5847(yaw);
            this.bot.method_5636(yaw);
         }

         BotManager.tickLookAt(this.bot, this.server);
      } else {
         BotCommands.stopMoving(this.server, this.botName);
         this.bot.method_5728(false);
      }
   }

   private void setSpeedScale(float scale) {
      boolean scaled = scale < 0.999F;
      if (scaled || this.speedScaled) {
         this.speedScaled = scaled;
         BotPlayerActionPack pack = Internals.get().actionPack(this.bot);
         if (pack != null) {
            pack.setSpeedScale(scale);
         }
      }
   }

   private void applyFormationStance(TeamTactics orders, FollowFormation.Type formation, boolean holdingSlot) {
      boolean want = orders != null
         && formation != FollowFormation.Type.NONE
         && orders.shieldBehaviour != TeamTactics.ShieldBehaviour.FREE
         && this.bot.method_6079().method_31574(class_1802.field_8255)
         && (holdingSlot || this.enemyWithin(24.0));
      if (!want) {
         this.releaseFormationStance();
      } else {
         if (!this.bot.method_6115()) {
            this.bot.method_6019(class_1268.field_5810);
         }

         this.bot.method_5660(orders.shieldBehaviour == TeamTactics.ShieldBehaviour.SHIELD_WALL);
         this.formationStance = true;
      }
   }

   private void releaseFormationStance() {
      if (this.formationStance) {
         this.formationStance = false;
         if (this.bot.method_6115() && this.bot.method_6058() == class_1268.field_5810 && this.bot.method_6030().method_31574(class_1802.field_8255)) {
            this.bot.method_6075();
         }

         this.bot.method_5660(false);
      }
   }

   private static int indexOfIgnoreCase(List<String> list, String name) {
      for (int i = 0; i < list.size(); i++) {
         if (list.get(i).equalsIgnoreCase(name)) {
            return i;
         }
      }

      return -1;
   }

   public boolean holdingStandoff() {
      return this.holdingStandoff;
   }

   public class_1309 getTarget() {
      return this.target;
   }

   public class_3222 getBot() {
      return this.bot;
   }

   public String getRevengeTargetName() {
      return this.revengeTargetName;
   }

   public void notifyHurtBy(String attackerName) {
      this.revengeTargetName = attackerName;
   }

   private void applyReachAttribute() {
      class_1324 attr = this.bot.method_5996(class_5134.field_47759);
      if (attr != null) {
         if (Math.abs(attr.method_6201() - this.attackRange) > 1.0E-6) {
            attr.method_6192(this.attackRange);
         }
      }
   }

   private static enum CpvpPick {
      CHAIN,
      ANCHOR,
      CRYSTAL;
   }

   private static enum Move {
      AXE_FLICK,
      AXE_DISABLE,
      AUTO_CRIT,
      MIRROR_PUNISH,
      ANSWER_SWING,
      COMBO,
      CRIT_PHASE2,
      SWEEP,
      PIN_FLEEING,
      CRIT_JUMP,
      FALLBACK,
      HOLD;
   }

   private static final class NameMatches {
      private static final HashMap<Object, List<class_3222>> BY_LIST = new HashMap<>();
      private static final Object ALL = new Object();
      private static long tick = Long.MIN_VALUE;
      private static int players = -1;

      static List<class_3222> of(MinecraftServer server, Set<String> allowed) {
         List<class_3222> online = server.method_3760().method_14571();
         long now = server.method_3780();
         if (now != tick || online.size() != players) {
            BY_LIST.clear();
            tick = now;
            players = online.size();
         }

         Object key = allowed == null ? ALL : allowed;
         List<class_3222> hit = BY_LIST.get(key);
         if (hit == null) {
            hit = new ArrayList<>();

            for (class_3222 p : online) {
               String pName = p.method_5820();
               if ((!McCompat.tags(p).contains("vexbot") || allowed != null && TeamManager.targetNamesContains(allowed, pName))
                  && (allowed == null || TeamManager.targetNamesContains(allowed, pName))) {
                  hit.add(p);
               }
            }

            BY_LIST.put(allowed == null ? ALL : new HashSet<>(allowed), hit);
         }

         return hit;
      }
   }
}
