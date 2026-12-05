package vexbot.bot.ai;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import net.minecraft.class_1263;
import net.minecraft.class_1268;
import net.minecraft.class_1304;
import net.minecraft.class_1309;
import net.minecraft.class_1542;
import net.minecraft.class_1661;
import net.minecraft.class_1730;
import net.minecraft.class_1747;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1937;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2371;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_2480;
import net.minecraft.class_2627;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3417;
import net.minecraft.class_3419;
import net.minecraft.class_3489;
import net.minecraft.class_9288;
import net.minecraft.class_9334;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vexbot.compat.McCompat;
import vexbot.kit.KitManager;
import vexbot.kit.KitPotion;
import vexbot.nullsys.NullGrief;
import vexbot.stats.Stats;
import vexbot.team.TeamManager;
import vexbot.util.BotCommands;
import vexbot.util.BrainLanes;
import vexbot.util.ElytraFlight;
import vexbot.util.EnchantmentUtils;
import vexbot.util.InventoryUtils;
import vexbot.util.VexLog;
import vexbot.util.WebPlacer;

public final class RestockController {
   private static final Logger LOGGER = LoggerFactory.getLogger("VexBot-Restock");
   private static final int COOLDOWN_TICKS = 100;
   private static final int CHECK_INTERVAL = 10;
   private static final int SHULKER_SLOTS = 27;
   private static final int PEARL_MAX_WAIT = 60;
   private static final double PEARL_LANDED_DIST = 4.0;
   private static final double SAFE_OPEN_DIST = 16.0;
   private static final double COVER_OPEN_DIST = 6.0;
   private static final double DISENGAGED_DIST = 20.0;
   private static final double ABORT_DIST = 10.0;
   private static final int HELD_BACK_COOLDOWN = 40;
   private static final int INTERRUPTED_COOLDOWN = 60;
   private static final int OPEN_TICKS = 60;
   private static final int EXTRACT_EVERY = 5;
   private static final int MINE_TIMEOUT = 120;
   private static final int COLLECT_TICKS = 20;
   private final class_3222 bot;
   private final MinecraftServer server;
   private final EnderPearlController pearl;
   private final String botName;
   private RestockController.Phase phase = RestockController.Phase.IDLE;
   private int phaseTick = 0;
   private int cooldown = 0;
   private int checkTick = 0;
   private class_243 pearlOrigin = null;
   private class_2338 placedPos = null;
   private class_1799 placedShulker = class_1799.field_8037;
   private List<RestockController.Supply> activeMissing = null;
   private int slotBeforeMine = -1;
   private float enderMineProgress = 0.0F;
   private boolean looted = false;
   private boolean extractDumped = false;
   private int extractedTotal = 0;
   private int missedTotal = 0;
   private int dumpedTotal = 0;
   private int equippedTotal = 0;
   private class_2338 minedPos = null;
   private class_2338 enderPos = null;
   private class_1799 placedEnder = class_1799.field_8037;
   private int enderSlotUsed = -1;
   private final boolean[] everStocked;
   private final Set<String> warnedNoSource = new HashSet<>();
   private final List<RestockController.Supply> supplies;
   private static final int ELYTRA_LAUNCH_TICKS = 20;
   private static final double GLIDE_CLEAR_DIST = 24.0;
   private static final int GLIDE_AWAY_TICKS = 80;
   private static final int GLIDE_MAX_TICKS = 300;
   private static final int GLIDE_GIVE_UP_TICKS = 600;
   private static final double GLIDE_MAX_RISE = 12.0;
   private static final int ELYTRA_ESCAPE_REST = 600;
   private int elytraEscapeRest = 0;
   private static final float[] ESCAPE_OFFSETS = new float[]{0.0F, 45.0F, -45.0F, 90.0F, -90.0F};
   private static final double ESCAPE_CLEAR = 8.0;
   private float escapeYawOffset;
   private boolean escapeVertical;
   private double escapeStartY;
   private int elytraStashSlot = -1;
   private static final int MAX_BOXES_PER_RUN = 4;
   private int boxesOpened = 0;
   private boolean packMode = false;
   private RestockController.Phase pendingFirst = RestockController.Phase.PLACE;
   private static final int MAX_ESCAPE_HOPS = 2;
   private int escapeHops = 0;
   private static final Map<class_2338, RestockController.PlacedBox> PLACED_BOXES = new ConcurrentHashMap<>();
   private static final double TIER_CRITICAL = 10.0;
   private static final double TIER_HEALING = 8.0;
   private static final double TIER_CONTAINER = 7.0;
   private static final double TIER_TOTEM = 6.0;
   private static final double TIER_FAST = 5.0;
   private static final double TIER_POTION = 3.0;
   private static final double TIER_MISC = 2.0;
   private static final double TIER_GEAR = 1.0;
   private static final int SPARE_ARMOR_PER_SLOT = 1;
   private static final int SPARE_WEAPONS_PER_TYPE = 1;
   private static final double REGEAR_WEAR = 0.7;
   private final BrainLanes.Slot baselineSlot = new BrainLanes.Slot();
   private final class_1799[] checkStacks = new class_1799[36];
   private final class_1792[] tallyItems = new class_1792[37];
   private final int[] tallyCounts = new int[37];
   private int tallySize = -1;
   private double lastUpgradeWornScore = Double.NaN;
   private final Set<String> missingKits = new HashSet<>();
   private static final int GROUND_SCAN_DEPTH = 5;
   private static final int ENDER_OPEN_TICKS = 8;
   private int returnedBoxSlot = -1;
   private static final int CONTAINER_RESERVE = 2;

   public RestockController(class_3222 bot, MinecraftServer server, EnderPearlController pearl) {
      this.bot = bot;
      this.server = server;
      this.pearl = pearl;
      this.botName = bot.method_5820();
      this.supplies = this.buildSupplies();
      this.everStocked = new boolean[this.supplies.size()];
   }

   public boolean isExecuting() {
      return this.phase != RestockController.Phase.IDLE;
   }

   public boolean tick(class_1309 threat) {
      try {
         if (this.phase != RestockController.Phase.IDLE) {
            return this.tickRun(threat);
         } else {
            if (this.baselineSlot.due(this.bot, 10)) {
               this.updateBaseline();
            }

            if (this.cooldown > 0 && threat != null && threat.method_5805() && this.opponentDisengaged(threat)) {
               this.cooldown = 0;
            }

            if (this.elytraEscapeRest > 0) {
               this.elytraEscapeRest--;
            }

            if (this.cooldown > 0) {
               this.cooldown--;
               return false;
            } else if (++this.checkTick < 10) {
               return false;
            } else {
               this.checkTick = 0;
               List<RestockController.Supply> low = this.currentLow();
               this.warnedNoSource.retainAll(keySet(low));
               boolean boxRegear = vexbot.EffectiveSettings.of(this.botName).shulkerRegear();
               if (low.isEmpty()) {
                  if (!boxRegear) {
                     return false;
                  } else {
                     List<RestockController.Supply> upgrade = this.shulkerUpgrade();
                     if (upgrade.isEmpty()) {
                        return false;
                     } else {
                        this.activeMissing = upgrade;
                        boolean started = this.beginRun(threat, false);
                        if (started) {
                           this.lastUpgradeWornScore = this.wornArmorScore();
                        }

                        return started;
                     }
                  }
               } else if (boxRegear && this.findShulkerSlot(low) >= 0) {
                  this.activeMissing = low;
                  this.lastUpgradeWornScore = Double.NaN;
                  return this.beginRun(threat, false);
               } else if (!boxRegear
                  || !this.enderRegearEnabled()
                  || this.findEnderChestSlot() < 0
                  || this.findEnderShulkerSlot(low) < 0 && !this.enderHasLoose(low)) {
                  int potionSlot = this.findKitPotion();
                  if (potionSlot >= 0 && this.useKitPotion(potionSlot)) {
                     this.cooldown = 100;
                     return true;
                  } else {
                     for (RestockController.Supply s : low) {
                        if (this.warnedNoSource.add(s.key())) {
                           VexLog.brief(LOGGER, "[Restock] {} is low on '{}' but no carried shulker or kit potion contains it", this.botName, s.key());
                        }
                     }

                     return false;
                  }
               } else {
                  this.activeMissing = low;
                  this.lastUpgradeWornScore = Double.NaN;
                  return this.beginRun(threat, true);
               }
            }
         }
      } catch (Exception var8) {
         LOGGER.error("[Restock] {} regear failed — aborting run", this.botName, var8);

         try {
            this.reset();
         } catch (Exception var7) {
         }

         return false;
      }
   }

   public boolean tick() {
      return this.tick(null);
   }

   public void reset() {
      BotCommands.stopMining(this.server, this.botName);
      if (this.placedPos != null) {
         this.recoverPlacedBox();
      }

      if (this.enderPos != null) {
         this.mineEnderChest();
      }

      this.restoreSlotAfterMining();
      this.boxesOpened = 0;
      this.packMode = false;
      this.phase = RestockController.Phase.IDLE;
      this.phaseTick = 0;
      this.pearlOrigin = null;
      this.releasePlacedClaim();
      this.placedPos = null;
      this.placedShulker = class_1799.field_8037;
      this.activeMissing = null;
      this.minedPos = null;
      this.looted = false;
      this.returnedBoxSlot = -1;
   }

   private boolean beginRun(class_1309 threat, boolean viaEnderChest) {
      boolean canPearl = threat != null && vexbot.EffectiveSettings.of(this.botName).useEnderPearl() && this.hasEnderPearl();
      RestockController.Phase first = viaEnderChest ? RestockController.Phase.PLACE_ENDER : RestockController.Phase.PLACE;
      if (canPearl) {
         this.escapeHops = 0;
         this.pearlOrigin = this.bot.method_73189();
         if (this.pearl.tryThrow(threat)) {
            this.phase = RestockController.Phase.PEARL_WAIT;
            this.phaseTick = 0;
            this.pendingFirst = first;
            VexLog.brief(LOGGER, "[Restock] {} ran low — pearling away to resupply{}", this.botName, viaEnderChest ? " from its ender chest" : "");
            return true;
         }
      }

      if (threat != null && this.startElytraEscape()) {
         this.escapeHops = 0;
         this.pearlOrigin = this.bot.method_73189();
         this.phase = RestockController.Phase.ELYTRA_LAUNCH;
         this.phaseTick = 0;
         this.pendingFirst = first;
         VexLog.brief(LOGGER, "[Restock] {} ran low — flying away to resupply{}", this.botName, viaEnderChest ? " from its ender chest" : "");
         return true;
      } else if (!this.safeToOpenBox(threat)) {
         VexLog.brief(LOGGER, "[Restock] {} needs to resupply but {} is too close — holding", this.botName, threat.method_5477().getString());
         this.cooldown = 40;
         return false;
      } else {
         VexLog.brief(LOGGER, "[Restock] {} ran low — resupplying where it stands{}", this.botName, viaEnderChest ? " from its ender chest" : "");
         this.phase = first;
         this.phaseTick = 0;
         return true;
      }
   }

   private boolean startElytraEscape() {
      if (this.countInInventory(class_1802.field_8639) <= 0) {
         return false;
      } else if (this.elytraEscapeRest > 0) {
         return false;
      } else if (this.bot.method_6128() || !this.bot.method_24828()) {
         return false;
      } else if (!this.pickEscapeHeading()) {
         return false;
      } else if (!this.equipElytraForEscape()) {
         return false;
      } else {
         this.escapeStartY = this.bot.method_23318();
         this.elytraEscapeRest = 600;
         this.faceAwayForEscape();
         return true;
      }
   }

   private boolean pickEscapeHeading() {
      if (!this.bot.method_51469().method_8587(this.bot, this.bot.method_5829().method_989(0.0, 1.25, 0.0))) {
         return false;
      } else {
         float away = this.awayYaw();

         for (float off : ESCAPE_OFFSETS) {
            if (this.clearAlong(away + off, -35.0F, 8.0)) {
               this.escapeYawOffset = off;
               this.escapeVertical = false;
               return true;
            }
         }

         if (this.clearAlong(away, -85.0F, 8.0)) {
            this.escapeYawOffset = 0.0F;
            this.escapeVertical = true;
            return true;
         } else {
            return false;
         }
      }
   }

   private boolean clearAlong(float yaw, float pitch, double dist) {
      class_243 dir = class_243.method_1030(pitch, yaw);
      class_238 box = this.bot.method_5829();

      for (double d = 0.5; d <= dist; d += 0.5) {
         if (!this.bot.method_51469().method_8587(this.bot, box.method_997(dir.method_1021(d)))) {
            return false;
         }
      }

      return true;
   }

   private float awayYaw() {
      class_1309 chaser = this.escapeThreat();
      if (chaser == null) {
         return this.bot.method_36454();
      } else {
         double dx = this.bot.method_23317() - chaser.method_23317();
         double dz = this.bot.method_23321() - chaser.method_23321();
         return (float)Math.toDegrees(Math.atan2(-dx, dz));
      }
   }

   private void faceAwayForEscape() {
      this.bot.method_36456(this.awayYaw() + this.escapeYawOffset);
      this.bot.method_5847(this.bot.method_36454());
      this.bot.method_36457(this.escapeVertical ? -85.0F : -35.0F);
   }

   private void restoreChestAfterEscape() {
      int slot = this.elytraStashSlot;
      this.elytraStashSlot = -1;
      if (slot >= 0 && !this.bot.method_6128()) {
         class_1661 inv = this.bot.method_31548();
         class_1799 worn = this.bot.method_6118(class_1304.field_6174);
         class_1799 plate = inv.method_5438(slot);
         if (worn.method_31574(class_1802.field_8833) && ArmorEvaluator.getSlot(plate) == class_1304.field_6174) {
            class_1799 back = plate.method_7972();
            inv.method_5447(slot, worn.method_7972());
            this.bot.method_5673(class_1304.field_6174, back);
         }
      }
   }

   private boolean equipElytraForEscape() {
      class_1799 chest = this.bot.method_6118(class_1304.field_6174);
      this.elytraStashSlot = -1;
      if (chest.method_31574(class_1802.field_8833)) {
         return true;
      } else {
         class_1661 inv = this.bot.method_31548();
         int from = -1;

         for (int i = 0; i < inv.method_5439(); i++) {
            if (inv.method_5438(i).method_31574(class_1802.field_8833) && this.isServiceable(inv.method_5438(i))) {
               from = i;
               break;
            }
         }

         if (from < 0) {
            return false;
         } else {
            class_1799 elytra = inv.method_5438(from).method_7972();
            inv.method_5447(from, class_1799.field_8037);
            this.bot.method_5673(class_1304.field_6174, elytra);
            if (!chest.method_7960()) {
               inv.method_5447(from, chest.method_7972());
               this.elytraStashSlot = from;
            }

            return true;
         }
      }
   }

   private void fireEscapeRocket() {
      class_1661 inv = this.bot.method_31548();
      int slot = -1;

      for (int i = 0; i < 9; i++) {
         if (inv.method_5438(i).method_31574(class_1802.field_8639)) {
            slot = i;
            break;
         }
      }

      if (slot < 0) {
         for (int ix = 9; ix < 36; ix++) {
            if (inv.method_5438(ix).method_31574(class_1802.field_8639)) {
               slot = ix;
               break;
            }
         }

         if (slot < 0) {
            return;
         }

         slot = InventoryUtils.moveToHotbarSafe(inv, slot);
      }

      int prev = InventoryUtils.selected(inv);
      InventoryUtils.select(inv, slot);
      this.bot.field_13974.method_14256(this.bot, this.bot.method_51469(), inv.method_5438(slot), class_1268.field_5808);
      InventoryUtils.select(inv, prev);
   }

   public boolean tryPackLoot() {
      if (this.phase == RestockController.Phase.IDLE && this.cooldown <= 0) {
         double radius = vexbot.EffectiveSettings.of(this.botName).lootPackRadius();
         if (radius <= 0.0) {
            return false;
         } else if (!vexbot.EffectiveSettings.of(this.botName).pickupLoot()) {
            return false;
         } else if (this.findEmptyShulkerSlot() < 0) {
            return false;
         } else if (!this.hasSurplusToPack()) {
            return false;
         } else if (this.enemyWithinRadius(radius)) {
            return false;
         } else {
            this.packMode = true;
            this.phase = RestockController.Phase.PLACE;
            this.phaseTick = 0;
            this.looted = false;
            VexLog.brief(LOGGER, "[Restock] {} is clear for {} blocks — packing surplus into a shulker", this.botName, (int)radius);
            return true;
         }
      } else {
         return false;
      }
   }

   private int findEmptyShulkerSlot() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 36; i++) {
         class_1799 st = inv.method_5438(i);
         if (this.isShulkerBox(st)) {
            class_9288 c = (class_9288)st.method_58694(class_9334.field_49622);
            if (c == null || McCompat.nonEmptyItems(c).isEmpty()) {
               return i;
            }
         }
      }

      return -1;
   }

   private boolean enemyWithinRadius(double r) {
      for (class_3222 p : this.server.method_3760().method_14571()) {
         if (p.method_5805()
            && !p.method_7325()
            && !p.method_68878()
            && p != this.bot
            && !p.method_5477().getString().equals(this.botName)
            && !TeamManager.isAlliedWithBot(this.botName, p.method_5477().getString())
            && this.bot.method_5739(p) <= r) {
            return true;
         }
      }

      return false;
   }

   private boolean hasSurplusToPack() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 36; i++) {
         if (this.surplusBudget(inv.method_5438(i)) > 0) {
            return true;
         }
      }

      return false;
   }

   private int surplusBudget(class_1799 st) {
      if (st.method_7960() || this.isShulkerBox(st) || st.method_31574(class_1802.field_8466)) {
         return 0;
      } else if (!isRestockWorthy(st)) {
         return 0;
      } else {
         return !ArmorEvaluator.isArmor(st) && !isWeaponLike(st) ? Math.max(0, this.countHeldLike(st) - this.carryTarget(st)) : 0;
      }
   }

   private void doStuffSurplus() {
      class_3218 sbe = this.bot.method_51469();
      if (sbe instanceof class_3218 && this.placedPos != null) {
         if (sbe.method_8321(this.placedPos) instanceof class_2627 sbex) {
            class_1661 var15 = this.bot.method_31548();
            int packed = 0;
            HashMap budget = new HashMap();

            for (int tossed = 0; tossed < 36; tossed++) {
               class_1799 st = var15.method_5438(tossed);
               if (!st.method_7960()) {
                  budget.computeIfAbsent(st.method_7909(), k -> this.surplusBudget(st));
               }
            }

            for (int i = 0; i < 36; i++) {
               class_1799 st = var15.method_5438(i);
               if (!st.method_7960()) {
                  class_1792 kind = st.method_7909();
                  int left = budget.getOrDefault(kind, 0);
                  if (left > 0) {
                     int move = Math.min(left, st.method_7947());
                     int dest = this.firstRoomFor(sbex, st);
                     if (dest < 0) {
                        break;
                     }

                     class_1799 existing = sbex.method_5438(dest);
                     if (existing.method_7960()) {
                        class_1799 put = st.method_7972();
                        put.method_7939(Math.min(move, st.method_7914()));
                        move = put.method_7947();
                        sbex.method_5447(dest, put);
                     } else {
                        int room = Math.min(move, existing.method_7914() - existing.method_7947());
                        if (room <= 0) {
                           continue;
                        }

                        existing.method_7933(room);
                        move = room;
                     }

                     st.method_7934(move);
                     if (st.method_7960()) {
                        var15.method_5447(i, class_1799.field_8037);
                     }

                     budget.put(kind, left - move);
                     packed += move;
                  }
               }
            }

            sbex.method_5431();
            int tossedx = 0;
            if (NullGrief.isGriefing(this.bot)) {
               VexLog.brief(LOGGER, "[Restock] {} packed {} item(s) away (griefing: kept the rest)", this.botName, packed);
            } else {
               for (int ix = 0; ix < 36; ix++) {
                  class_1799 st = var15.method_5438(ix);
                  if (!st.method_7960() && !isRestockWorthy(st)) {
                     McCompat.drop(this.bot, st.method_7972(), false, false);
                     var15.method_5447(ix, class_1799.field_8037);
                     tossedx++;
                  }
               }

               VexLog.brief(LOGGER, "[Restock] {} packed {} item(s) away and threw out {} junk stack(s)", this.botName, packed, tossedx);
            }
         }
      }
   }

   private int firstRoomFor(class_2627 sbe, class_1799 like) {
      for (int i = 0; i < sbe.method_5439(); i++) {
         class_1799 st = sbe.method_5438(i);
         if (st.method_7960()) {
            return i;
         }

         if (class_1799.method_31577(st, like) && st.method_7947() < st.method_7914()) {
            return i;
         }
      }

      return -1;
   }

   private class_1309 escapeThreat() {
      class_1309 best = null;
      double bestD = Double.MAX_VALUE;

      for (class_3222 p : this.server.method_3760().method_14571()) {
         if (p.method_5805()
            && !p.method_7325()
            && !p.method_68878()
            && p != this.bot
            && !p.method_5477().getString().equals(this.botName)
            && !TeamManager.isAlliedWithBot(this.botName, p.method_5477().getString())) {
            double d = this.bot.method_5858(p);
            if (d < bestD) {
               bestD = d;
               best = p;
            }
         }
      }

      return best;
   }

   private boolean opponentDisengaged(class_1309 threat) {
      if (threat != null && threat.method_5805()) {
         double dist = this.bot.method_73189().method_1022(threat.method_73189());
         if (dist >= 20.0) {
            return true;
         } else {
            if (threat.method_6115()) {
               class_1799 use = threat.method_6030();
               if (use.method_57826(class_9334.field_50075) || use.method_31574(class_1802.field_8574) || use.method_31574(class_1802.field_8103)) {
                  return true;
               }
            }

            return !this.bot.method_6057(threat) && dist >= 6.0;
         }
      } else {
         return true;
      }
   }

   private boolean safeToOpenBox(class_1309 threat) {
      if (threat != null && threat.method_5805()) {
         double dist = this.bot.method_73189().method_1022(threat.method_73189());
         return dist >= 16.0 ? true : !this.bot.method_6057(threat) && dist >= 6.0;
      } else {
         return true;
      }
   }

   private void abortRun() {
      this.reset();
      this.cooldown = 60;
   }

   private boolean tickRun(class_1309 threat) {
      this.phaseTick++;
      if (this.phase != RestockController.Phase.PEARL_WAIT
         && this.phase != RestockController.Phase.ELYTRA_LAUNCH
         && this.phase != RestockController.Phase.GLIDE_OUT
         && threat != null
         && threat.method_5805()
         && this.bot.method_73189().method_1022(threat.method_73189()) <= 10.0
         && this.bot.method_6057(threat)) {
         VexLog.brief(LOGGER, "[Restock] {} broke off its resupply — {} closed in", this.botName, threat.method_5477().getString());
         this.abortRun();
         return false;
      } else {
         BotCommands.stopMoving(this.server, this.botName);
         switch (this.phase) {
            case PEARL_WAIT:
               boolean landed = this.pearlOrigin != null && this.bot.method_73189().method_1022(this.pearlOrigin) > 4.0 && this.bot.method_24828();
               if (landed || this.phaseTick >= 60) {
                  class_1309 chaser = this.escapeThreat();
                  if (!this.safeToOpenBox(chaser)) {
                     if (this.escapeHops < 2
                        && chaser != null
                        && this.hasEnderPearl()
                        && vexbot.EffectiveSettings.of(this.botName).useEnderPearl()
                        && this.pearl.tryThrow(chaser)) {
                        this.escapeHops++;
                        this.pearlOrigin = this.bot.method_73189();
                        this.phaseTick = 0;
                        VexLog.detail(LOGGER, "[Restock] {} did not get clear — pearling again ({}/{})", this.botName, this.escapeHops, 2);
                        return true;
                     }

                     VexLog.brief(LOGGER, "[Restock] {} could not break off to resupply — back to the fight", this.botName);
                     this.finishRun();
                     this.cooldown = 40;
                     return true;
                  }

                  this.phase = this.pendingFirst;
                  this.phaseTick = 0;
               }

               return true;
            case ELYTRA_LAUNCH:
               this.faceAwayForEscape();
               boolean gliding = this.bot.method_6128() || !this.bot.method_24828() && ElytraFlight.beginGlide(this.bot);
               if (gliding) {
                  this.fireEscapeRocket();
                  this.elytraStashSlot = -1;
                  this.phase = RestockController.Phase.GLIDE_OUT;
                  this.phaseTick = 0;
                  return true;
               } else {
                  if (this.phaseTick >= 20) {
                     this.restoreChestAfterEscape();
                     this.finishRun();
                     this.cooldown = 40;
                     return true;
                  }

                  if (this.bot.method_24828()) {
                     BotCommands.jumpOnce(this.server, this.botName);
                  }

                  return true;
               }
            case GLIDE_OUT:
               boolean down = this.phaseTick > 5 && (this.bot.method_24828() || this.bot.method_5799());
               if (down) {
                  ElytraFlight.stopGlide(this.bot);
                  this.phase = RestockController.Phase.PEARL_WAIT;
                  this.phaseTick = 0;
                  return true;
               } else {
                  if (this.phaseTick >= 600) {
                     this.finishRun();
                     this.cooldown = 40;
                     return true;
                  }

                  if (this.escapeVertical && this.bot.method_23318() > this.escapeStartY + 5.0) {
                     this.escapeVertical = false;
                  }

                  class_1309 chaser = this.escapeThreat();
                  double hd = chaser == null
                     ? Double.MAX_VALUE
                     : Math.hypot(this.bot.method_23317() - chaser.method_23317(), this.bot.method_23321() - chaser.method_23321());
                  boolean clear = hd >= 24.0 || this.phaseTick >= 80 || this.bot.method_23318() > this.escapeStartY + 12.0;
                  float yaw = this.awayYaw() + this.escapeYawOffset;
                  float pitch = this.escapeVertical ? -85.0F : (this.phaseTick >= 300 ? 60.0F : (clear ? 35.0F : -10.0F));
                  if (!this.escapeVertical && !clear && !this.clearAlong(yaw, pitch, 4.0)) {
                     for (float off : ESCAPE_OFFSETS) {
                        if (this.clearAlong(this.awayYaw() + off, pitch, 4.0)) {
                           this.escapeYawOffset = off;
                           yaw = this.awayYaw() + off;
                           break;
                        }
                     }
                  }

                  this.bot.method_36456(yaw);
                  this.bot.method_5847(yaw);
                  this.bot.method_36457(pitch);
                  return true;
               }
            case PLACE_ENDER:
               if (!this.doPlaceEnderChest()) {
                  this.finishRun();
                  return true;
               }

               this.phase = RestockController.Phase.TAKE_SHULKER;
               this.phaseTick = 0;
               return true;
            case TAKE_SHULKER:
               if (this.phaseTick < 8) {
                  return true;
               } else {
                  int loose = this.takeLooseFromEnder();
                  if (!this.takeShulkerFromEnder()) {
                     if (loose <= 0) {
                        this.finishRun();
                        return true;
                     }

                     this.phase = RestockController.Phase.MINE_ENDER;
                     this.phaseTick = 0;
                     return true;
                  }

                  this.phase = RestockController.Phase.PLACE;
                  this.phaseTick = 0;
                  return true;
               }
            case PLACE:
               if (!this.doPlace()) {
                  this.finishRun();
                  return true;
               }

               this.boxesOpened++;
               this.phase = RestockController.Phase.OPEN;
               this.phaseTick = 0;
               this.looted = false;
               this.resetExtractState();
               return true;
            case OPEN:
               this.lookAtPlaced();
               if (!this.packMode && this.phaseTick > 0 && this.phaseTick % 5 == 0) {
                  this.doExtract(1);
               }

               if (this.phaseTick >= 60) {
                  if (!this.looted) {
                     if (this.packMode) {
                        this.doStuffSurplus();
                     } else {
                        this.doExtract(Integer.MAX_VALUE);
                        this.logExtract();
                     }

                     this.looted = true;
                  }

                  this.closePlaced();
                  this.beginMining();
                  this.phase = RestockController.Phase.MINE;
                  this.phaseTick = 0;
               }

               return true;
            case MINE:
               this.lookAtPlaced();
               class_3218 var19 = this.bot.method_51469();
               if (var19 instanceof class_3218 && this.placedPos != null) {
                  if (var19.method_8320(this.placedPos).method_26215()) {
                     BotCommands.stopMining(this.server, this.botName);
                     this.minedPos = this.placedPos;
                     this.releasePlacedClaim();
                     this.placedPos = null;
                     this.phase = RestockController.Phase.COLLECT;
                     this.phaseTick = 0;
                     return true;
                  }

                  if (this.phaseTick >= 120) {
                     BotCommands.stopMining(this.server, this.botName);
                     this.recoverPlacedBox();
                     this.finishRun();
                  }

                  return true;
               }

               BotCommands.stopMining(this.server, this.botName);
               this.finishRun();
               return true;
            case COLLECT:
               class_3218 var18 = this.bot.method_51469();
               if (var18 instanceof class_3218 && this.minedPos != null) {
                  this.collectDroppedShulker(var18, this.minedPos);
               }

               if (this.phaseTick >= 20) {
                  VexLog.detail(LOGGER, "[Restock] {} mined shulker back up at {}", this.botName, this.minedPos);
                  this.minedPos = null;
                  if (this.enderPos != null) {
                     this.phase = RestockController.Phase.STOW_SHULKER;
                     this.phaseTick = 0;
                     return true;
                  }

                  List<RestockController.Supply> still = this.packMode ? List.of() : this.currentLow();
                  if (!still.isEmpty() && this.boxesOpened < 4 && this.findShulkerSlot(still) >= 0) {
                     this.activeMissing = still;
                     this.phase = RestockController.Phase.PLACE;
                     this.phaseTick = 0;
                     VexLog.detail(LOGGER, "[Restock] {} still short — opening box {} of this run", this.botName, this.boxesOpened + 1);
                     return true;
                  }

                  this.finishRun();
               }

               return true;
            case STOW_SHULKER:
               if (this.phaseTick < 8) {
                  return true;
               } else {
                  this.stowShulkerInEnder();
                  List<RestockController.Supply> stillEnder = this.currentLow();
                  if (!stillEnder.isEmpty() && this.boxesOpened < 4 && this.findEnderShulkerSlot(stillEnder) >= 0) {
                     this.activeMissing = stillEnder;
                     this.phase = RestockController.Phase.TAKE_SHULKER;
                     this.phaseTick = 0;
                     return true;
                  }

                  this.phase = RestockController.Phase.MINE_ENDER;
                  this.phaseTick = 0;
                  return true;
               }
            case MINE_ENDER:
               if (this.enderPos != null) {
                  class_3218 chaser = this.bot.method_51469();
                  if (chaser instanceof class_3218 && chaser.method_8320(this.enderPos).method_27852(class_2246.field_10443)) {
                     if (this.phaseTick <= 1) {
                        this.enderMineProgress = 0.0F;
                        this.holdPickaxe();
                     }

                     WebPlacer.lookAt(this.bot, this.enderPos);
                     McCompat.swing(this.bot, class_1268.field_5808);
                     this.enderMineProgress = this.enderMineProgress + chaser.method_8320(this.enderPos).method_26165(this.bot, chaser, this.enderPos);
                     if (this.enderMineProgress < 1.0F && this.phaseTick < 120) {
                        return true;
                     }
                  }
               }

               this.mineEnderChest();
               this.finishRun();
               return true;
            default:
               this.finishRun();
               return false;
         }
      }
   }

   private void beginMining() {
      class_1661 inv = this.bot.method_31548();
      this.slotBeforeMine = InventoryUtils.selected(inv);
      int pick = this.findPickaxeSlot(inv);
      if (pick >= 0) {
         pick = InventoryUtils.moveToHotbarSafe(inv, pick);
         InventoryUtils.select(inv, pick);
      }

      this.lookAtPlaced();
      BotCommands.mineContinuous(this.server, this.botName);
   }

   private void collectDroppedShulker(class_3218 sl, class_2338 pos) {
      class_238 area = new class_238(pos).method_1014(2.5).method_1012(0.0, -8.0, 0.0);

      for (class_1542 ie : sl.method_18467(class_1542.class, area)) {
         class_1799 st = ie.method_6983();
         if (this.isShulkerBox(st)) {
            int landing = this.bot.method_31548().method_7376();
            class_1799 overflow = this.addToInventory(st.method_7972());
            if (overflow.method_7960()) {
               ie.method_31472();
               if (this.enderPos != null) {
                  this.returnedBoxSlot = landing;
               }
            } else {
               ie.method_6979(overflow);
            }
         }
      }
   }

   private void closePlaced() {
      if (this.placedPos != null) {
         class_3218 var3 = this.bot.method_51469();
         if (var3 instanceof class_3218 && var3.method_8321(this.placedPos) instanceof class_2627 sbe) {
            sbe.method_5432(this.bot);
         }
      }
   }

   private void restoreSlotAfterMining() {
      if (this.slotBeforeMine >= 0 && this.slotBeforeMine < 9) {
         InventoryUtils.select(this.bot.method_31548(), this.slotBeforeMine);
      }

      this.slotBeforeMine = -1;
   }

   private void holdPickaxe() {
      class_1661 inv = this.bot.method_31548();
      if (this.slotBeforeMine < 0) {
         this.slotBeforeMine = InventoryUtils.selected(inv);
      }

      int pick = this.findPickaxeSlot(inv);
      if (pick >= 0) {
         InventoryUtils.select(inv, InventoryUtils.moveToHotbarSafe(inv, pick));
      }
   }

   private int findPickaxeSlot(class_1661 inv) {
      for (int i = 0; i < 36; i++) {
         if (inv.method_5438(i).method_31573(class_3489.field_42614)) {
            return i;
         }
      }

      return -1;
   }

   private void finishRun() {
      BotCommands.stopMining(this.server, this.botName);
      if (this.enderPos != null) {
         this.mineEnderChest();
      }

      this.restoreSlotAfterMining();
      this.boxesOpened = 0;
      this.packMode = false;
      this.phase = RestockController.Phase.IDLE;
      this.phaseTick = 0;
      this.cooldown = 100;
      this.pearlOrigin = null;
      this.releasePlacedClaim();
      this.placedPos = null;
      this.placedShulker = class_1799.field_8037;
      this.activeMissing = null;
      this.minedPos = null;
      this.looted = false;
      this.pendingFirst = RestockController.Phase.PLACE;
      this.enderSlotUsed = -1;
      this.returnedBoxSlot = -1;
   }

   static String placedBoxOwner(class_1937 level, class_2338 pos) {
      RestockController.PlacedBox pb = PLACED_BOXES.get(pos);
      return pb != null && pb.level() == level ? pb.owner() : null;
   }

   private void releasePlacedClaim() {
      if (this.placedPos != null) {
         PLACED_BOXES.computeIfPresent(this.placedPos, (k, v) -> (RestockController.PlacedBox)(v.owner().equals(this.botName) ? null : v));
      }
   }

   private boolean doPlace() {
      class_3218 shulkerSlot = this.bot.method_51469();
      if (!(shulkerSlot instanceof class_3218)) {
         return false;
      } else {
         int shulkerSlotx = this.packMode
            ? this.findEmptyShulkerSlot()
            : this.findShulkerSlot(this.activeMissing != null ? this.activeMissing : this.currentLow());
         if (shulkerSlotx < 0) {
            return false;
         } else {
            class_1799 shulkerItem = this.bot.method_31548().method_5438(shulkerSlotx).method_7972();
            if (!(shulkerItem.method_7909() instanceof class_1747 bi)) {
               return false;
            } else if (!(bi.method_7711() instanceof class_2480 shulkerBlock)) {
               return false;
            } else {
               class_2338 placePos = this.findPlacementPos();
               if (placePos == null) {
                  LOGGER.warn("[Restock] {} — no valid position to place shulker", this.botName);
                  return false;
               } else {
                  shulkerSlot.method_8652(placePos, shulkerBlock.method_9564(), 3);
                  if (!(shulkerSlot.method_8321(placePos) instanceof class_2627 sbe)) {
                     shulkerSlot.method_8652(placePos, class_2246.field_10124.method_9564(), 3);
                     return false;
                  } else {
                     class_2371 shulkerItems = class_2371.method_10213(27, class_1799.field_8037);
                     class_9288 contents = (class_9288)shulkerItem.method_58694(class_9334.field_49622);
                     if (contents != null) {
                        contents.method_57492(shulkerItems);
                     }

                     for (int i = 0; i < 27; i++) {
                        sbe.method_5447(i, ((class_1799)shulkerItems.get(i)).method_7972());
                     }

                     sbe.method_5431();
                     sbe.method_5435(this.bot);
                     this.bot.method_31548().method_5447(shulkerSlotx, class_1799.field_8037);
                     this.placedShulker = shulkerItem;
                     this.placedPos = placePos;
                     PLACED_BOXES.put(placePos.method_10062(), new RestockController.PlacedBox(this.botName, shulkerSlot));
                     VexLog.detail(LOGGER, "[Restock] {} placed shulker at {}", this.botName, placePos);
                     return true;
                  }
               }
            }
         }
      }
   }

   private void resetExtractState() {
      this.extractDumped = false;
      this.extractedTotal = 0;
      this.missedTotal = 0;
      this.dumpedTotal = 0;
      this.equippedTotal = 0;
   }

   private void logExtract() {
      VexLog.brief(
         LOGGER,
         "[Restock] {} extracted {} stacks ({} didn't fit), dumped {}, equipped {} armour",
         this.botName,
         this.extractedTotal,
         this.missedTotal,
         this.dumpedTotal,
         this.equippedTotal
      );
   }

   private int dumpJunk(class_2627 sbe, class_1661 inv) {
      int dumped = 0;

      for (int i = 0; i < 36; i++) {
         class_1799 stack = inv.method_5438(i);
         if (!stack.method_7960()
            && !this.isUsefulItem(stack)
            && (!isWeaponLike(stack) && !stack.method_31574(class_1802.field_8255) || this.hasReplacement(sbe, inv, i, stack))) {
            for (int s = 0; s < 27; s++) {
               if (sbe.method_5438(s).method_7960()) {
                  sbe.method_5447(s, stack.method_7972());
                  inv.method_5447(i, class_1799.field_8037);
                  dumped++;
                  break;
               }
            }
         }
      }

      return dumped;
   }

   private boolean hasReplacement(class_2627 sbe, class_1661 inv, int skip, class_1799 worn) {
      for (int j = 0; j < 36; j++) {
         if (j != skip) {
            class_1799 o = inv.method_5438(j);
            if (!o.method_7960() && sameWeaponType(worn, o) && !isWornOut(o)) {
               return true;
            }
         }
      }

      for (int s = 0; s < 27; s++) {
         class_1799 o = sbe.method_5438(s);
         if (!o.method_7960() && sameWeaponType(worn, o) && !isWornOut(o)) {
            return true;
         }
      }

      return false;
   }

   private void doExtract(int maxPulls) {
      if (this.placedPos != null) {
         class_3218 sbe = this.bot.method_51469();
         if (sbe instanceof class_3218) {
            if (!(sbe.method_8321(this.placedPos) instanceof class_2627 sbex)) {
               return;
            }

            class_1661 var22 = this.bot.method_31548();
            if (!this.extractDumped) {
               this.dumpedTotal = this.dumpedTotal + this.dumpJunk(sbex, var22);
               this.extractDumped = true;
            }

            List<Integer> candidates = new ArrayList<>();

            for (int i = 0; i < 27; i++) {
               class_1799 st = sbex.method_5438(i);
               if (!st.method_7960() && this.isNeededItem(st)) {
                  candidates.add(i);
               }
            }

            candidates.sort(
               Comparator.<Integer>comparingDouble(ix -> -this.needScore(sbe.method_5438(ix)))
                  .thenComparingDouble(ix -> -ArmorEvaluator.score(sbe.method_5438(ix)))
            );
            int extracted = 0;
            int missed = 0;
            int capped = 0;
            int pulls = 0;

            label79:
            for (int pass = 0; pass < 2; pass++) {
               for (int ix : candidates) {
                  class_1799 fromShulker = sbex.method_5438(ix);
                  if (!fromShulker.method_7960()) {
                     int want = this.wantFor(fromShulker);
                     if (want <= 0) {
                        if (pass == 0) {
                           capped++;
                        }
                     } else {
                        int room = this.roomKeepingReserve(fromShulker);
                        if (room <= 0) {
                           if (pass == 1) {
                              missed++;
                           }
                        } else {
                           int takeCount = Math.min(want, fromShulker.method_7947());
                           if (pass == 0) {
                              takeCount = Math.min(takeCount, fromShulker.method_7914());
                           }

                           takeCount = Math.min(takeCount, room);
                           class_1799 give = fromShulker.method_7972();
                           give.method_7939(takeCount);
                           class_1799 leftover = this.addToInventory(give);
                           int moved = takeCount - leftover.method_7947();
                           class_1799 remain = fromShulker.method_7972();
                           remain.method_7934(moved);
                           sbex.method_5447(ix, remain.method_7960() ? class_1799.field_8037 : remain);
                           if (moved > 0 && pass == 0) {
                              extracted++;
                           }

                           if (leftover.method_7947() > 0 && pass == 1) {
                              missed++;
                           }

                           if (moved > 0) {
                              if (++pulls >= maxPulls) {
                                 break label79;
                              }
                           }
                        }
                     }
                  }
               }
            }

            sbex.method_5431();
            this.extractedTotal += extracted;
            this.missedTotal += missed;
            this.equippedTotal = this.equippedTotal + this.equipBetterArmor();
            return;
         }
      }
   }

   private double needScore(class_1799 st) {
      int want = this.wantFor(st);
      if (want <= 0) {
         return 0.0;
      } else {
         int target = Math.max(1, this.targetFor(st));
         double deficit = Math.min(1.0, (double)want / target);
         double weight = this.classWeight(st);
         return weight * (0.5 + deficit);
      }
   }

   private double classWeight(class_1799 st) {
      class_1792 item = st.method_7909();
      boolean hurt = this.bot.method_6032() < this.bot.method_6063() * 0.5;
      if (ArmorEvaluator.isArmor(st)) {
         class_1304 slot = ArmorEvaluator.getSlot(st);
         boolean wornGone = slot != null && !this.isServiceable(this.bot.method_6118(slot));
         return wornGone ? 10.0 : 1.0;
      } else if (item == class_1802.field_8833) {
         return this.isServiceable(this.bot.method_6118(class_1304.field_6174))
               && !this.bot.method_6118(class_1304.field_6174).method_31574(class_1802.field_8833)
            ? 1.0
            : (this.countServiceableElytra() == 0 ? 10.0 : 1.0);
      } else if (isWeaponLike(st)) {
         return this.countServiceableWeaponsLike(st) == 0 ? 10.0 : 1.5;
      } else if (item == class_1802.field_8255) {
         return this.countUsableShields() == 0 ? 8.0 : 1.5;
      } else if (!isHealingItem(st)) {
         if (item == class_1802.field_8288) {
            return this.countInInventory(class_1802.field_8288) == 0 ? 10.0 : 6.0;
         } else if (item == class_1802.field_8466 || this.isShulkerBox(st)) {
            return 7.0;
         } else if (item == class_1802.field_8634
            || item == class_1802.field_8639
            || item == class_1802.field_8786
            || item == class_1802.field_49098
            || st.method_31573(class_3489.field_18317)
            || isBuildingBlock(st)) {
            return 5.0;
         } else if (item == class_1802.field_8301 || item == class_1802.field_8281 || item == class_1802.field_23141 || item == class_1802.field_8801) {
            return 5.0;
         } else if (item == class_1802.field_8069 || isRailItem(item)) {
            return 5.0;
         } else if (item == class_1802.field_8287) {
            return 5.0;
         } else if (item == class_1802.field_8436 || item == class_1802.field_8150 || item == class_1802.field_8574) {
            return hurt ? 8.0 : 3.0;
         } else if (st.method_57826(class_9334.field_50075)) {
            return 4.0;
         } else {
            return item == class_1802.field_8705 ? 3.0 : 2.0;
         }
      } else {
         return this.healingCharges() != 0 && !hurt ? 8.0 : 10.0;
      }
   }

   public static boolean isRestockWorthy(class_1799 st) {
      if (st.method_7960()) {
         return false;
      } else {
         class_1792 item = st.method_7909();
         if (isHealingItem(st)) {
            return true;
         } else if (isWeaponLike(st)) {
            return true;
         } else if (ArmorEvaluator.isArmor(st)) {
            return true;
         } else if (isBuildingBlock(st)) {
            return true;
         } else if (isRailItem(item)) {
            return true;
         } else if (st.method_31573(class_3489.field_18317)) {
            return true;
         } else if (st.method_31573(class_3489.field_42614)) {
            return true;
         } else if (st.method_57826(class_9334.field_50075)) {
            return true;
         } else {
            return KitPotion.getKitName(st) != null
               ? true
               : item == class_1802.field_8288
                  || item == class_1802.field_8634
                  || item == class_1802.field_8639
                  || item == class_1802.field_8786
                  || item == class_1802.field_49098
                  || item == class_1802.field_8287
                  || item == class_1802.field_8301
                  || item == class_1802.field_8281
                  || item == class_1802.field_23141
                  || item == class_1802.field_8801
                  || item == class_1802.field_8069
                  || item == class_1802.field_8833
                  || item == class_1802.field_8255
                  || item == class_1802.field_8466
                  || item == class_1802.field_8436
                  || item == class_1802.field_8150
                  || item == class_1802.field_8574
                  || item == class_1802.field_8705
                  || item == class_1802.field_8103
                  || item == class_1802.field_8550
                  || item == class_1802.field_8233
                  || item == class_1802.field_49821
                  || item == class_1802.field_8815
                  || item == class_1802.field_8884
                  || item == class_1802.field_8868
                  || item == class_1802.field_20417
                  || item == class_1802.field_8543
                  || item == class_1802.field_8803
                  || item == class_1802.field_8814
                  || item == class_1802.field_8626
                  || item == class_1802.field_8121
                  || isShulkerBoxItem(st);
         }
      }
   }

   public static boolean isShulkerBoxItem(class_1799 st) {
      return st.method_7909() instanceof class_1747 bi && bi.method_7711() instanceof class_2480;
   }

   private static boolean isHealingItem(class_1799 st) {
      class_1792 item = st.method_7909();
      return item == class_1802.field_8463 || item == class_1802.field_8367 || item == class_1802.field_8071;
   }

   private int healingCharges() {
      class_1661 inv = this.bot.method_31548();
      int n = 0;

      for (int i = 0; i < inv.method_5439(); i++) {
         class_1799 st = inv.method_5438(i);
         if (!st.method_7960() && isHealingItem(st)) {
            n += st.method_7947();
         }
      }

      return n;
   }

   private int countServiceableElytra() {
      int n = this.isServiceable(this.bot.method_6118(class_1304.field_6174))
            && this.bot.method_6118(class_1304.field_6174).method_31574(class_1802.field_8833)
         ? 1
         : 0;
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < inv.method_5439(); i++) {
         class_1799 st = inv.method_5438(i);
         if (st.method_31574(class_1802.field_8833) && this.isServiceable(st)) {
            n++;
         }
      }

      return n;
   }

   private static boolean isBuildingBlock(class_1799 st) {
      class_1792 item = st.method_7909();
      return st.method_31573(class_3489.field_15537)
         || item == class_1802.field_20412
         || item == class_1802.field_8831
         || item == class_1802.field_20399
         || item == class_1802.field_8328
         || item == class_1802.field_20391;
   }

   private int wantFor(class_1799 st) {
      if (ArmorEvaluator.isArmor(st)) {
         class_1304 slot = ArmorEvaluator.getSlot(st);
         if (slot == null) {
            return 0;
         } else {
            class_1799 worn = this.bot.method_6118(slot);
            int have = this.isServiceable(worn) ? 1 : 0;
            have += this.countCarriedServiceableArmorFor(slot);
            int want = Math.max(0, this.gearTarget(st, 2) - have);
            if (want == 0 && !isNearlyBroken(st) && !this.canMendInstead(worn) && ArmorEvaluator.score(st) > this.bestHeldArmorScore(slot)) {
               want = 1;
            }

            return want;
         }
      } else if (isWeaponLike(st)) {
         return Math.max(0, this.gearTarget(st, 2) - this.countServiceableWeaponsLike(st));
      } else {
         return st.method_31574(class_1802.field_8255)
            ? Math.max(0, this.carryTarget(st) - this.countUsableShields())
            : this.carryTarget(st) - this.countHeldLike(st);
      }
   }

   private int targetFor(class_1799 st) {
      if (ArmorEvaluator.isArmor(st)) {
         return this.gearTarget(st, 2);
      } else {
         return isWeaponLike(st) ? this.gearTarget(st, 2) : this.carryTarget(st);
      }
   }

   private int gearTarget(class_1799 st, int builtIn) {
      TeamManager.BotTeam team = TeamManager.getTeamForBot(this.botName);
      int override = RestockPlan.carryTarget(team == null ? null : team.getName(), st);
      return override > 0 ? override : builtIn;
   }

   private double bestHeldArmorScore(class_1304 slot) {
      class_1799 worn = this.bot.method_6118(slot);
      double best = worn.method_7960() ? Double.NEGATIVE_INFINITY : ArmorEvaluator.score(worn);
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 36; i++) {
         class_1799 held = inv.method_5438(i);
         if (!held.method_7960() && ArmorEvaluator.getSlot(held) == slot && !isNearlyBroken(held)) {
            best = Math.max(best, ArmorEvaluator.score(held));
         }
      }

      return best;
   }

   private static boolean isWeaponLike(class_1799 st) {
      class_1792 item = st.method_7909();
      return st.method_31573(class_3489.field_42611)
         || st.method_31573(class_3489.field_42612)
         || st.method_31573(class_3489.field_63257)
         || item == class_1802.field_49814
         || item == class_1802.field_8547
         || item == class_1802.field_8102
         || item == class_1802.field_8399;
   }

   private static boolean sameWeaponType(class_1799 a, class_1799 b) {
      if (a.method_31573(class_3489.field_42611)) {
         return b.method_31573(class_3489.field_42611);
      } else if (a.method_31573(class_3489.field_42612)) {
         return b.method_31573(class_3489.field_42612);
      } else {
         return a.method_31573(class_3489.field_63257) ? b.method_31573(class_3489.field_63257) : a.method_7909() == b.method_7909();
      }
   }

   private int countServiceableWeaponsLike(class_1799 st) {
      int n = 0;
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 41; i++) {
         class_1799 held = inv.method_5438(i);
         if (!held.method_7960() && isWeaponLike(held) && sameWeaponType(st, held) && this.isServiceable(held)) {
            n++;
         }
      }

      return n;
   }

   private int countCarriedServiceableArmorFor(class_1304 slot) {
      int n = 0;
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 36; i++) {
         class_1799 held = inv.method_5438(i);
         if (!held.method_7960() && ArmorEvaluator.isArmor(held) && ArmorEvaluator.getSlot(held) == slot && this.isServiceable(held)) {
            n++;
         }
      }

      return n;
   }

   private int equipBetterArmor() {
      if (InvisibleSuitUp.holdsArmour(this.bot)) {
         return 0;
      } else {
         int changed = 0;
         class_1661 inv = this.bot.method_31548();

         for (class_1304 slot : new class_1304[]{class_1304.field_6169, class_1304.field_6174, class_1304.field_6172, class_1304.field_6166}) {
            class_1799 worn = this.bot.method_6118(slot);
            if (!this.canMendInstead(worn)) {
               int bestIdx = -1;

               for (int i = 0; i < 36; i++) {
                  class_1799 cand = inv.method_5438(i);
                  if (!cand.method_7960()
                     && ArmorEvaluator.isArmor(cand)
                     && ArmorEvaluator.getSlot(cand) == slot
                     && !isNearlyBroken(cand)
                     && (worn.method_7960() || isNearlyBroken(worn) || !(ArmorEvaluator.score(cand) <= ArmorEvaluator.score(worn)))
                     && (bestIdx < 0 || !(ArmorEvaluator.score(cand) <= ArmorEvaluator.score(inv.method_5438(bestIdx))))) {
                     bestIdx = i;
                  }
               }

               if (bestIdx >= 0) {
                  class_1799 better = inv.method_5438(bestIdx).method_7972();
                  inv.method_5447(bestIdx, worn.method_7960() ? class_1799.field_8037 : worn.method_7972());
                  this.bot.method_5673(slot, better);
                  changed++;
               }
            }
         }

         return changed;
      }
   }

   private boolean canMendInstead(class_1799 worn) {
      return !worn.method_7960() && EnchantmentUtils.hasEnchantAtLeast(worn, "mending", 1) && this.countInInventory(class_1802.field_8287) > 0;
   }

   private static boolean isWornOut(class_1799 st) {
      if (st.method_7960()) {
         return true;
      } else {
         return st.method_7963() && st.method_7936() > 0 ? st.method_7919() >= st.method_7936() * 0.7 : false;
      }
   }

   private boolean isServiceable(class_1799 st) {
      return !st.method_7960() && (!isWornOut(st) || this.canMendInstead(st));
   }

   private static boolean isNearlyBroken(class_1799 st) {
      if (st.method_7960()) {
         return true;
      } else {
         return st.method_7963() && st.method_7936() > 0 ? st.method_7919() >= st.method_7936() * 9 / 10 : false;
      }
   }

   private void recoverPlacedBox() {
      if (this.placedPos != null) {
         class_3218 sbe = this.bot.method_51469();
         if (sbe instanceof class_3218) {
            if (!(sbe.method_8321(this.placedPos) instanceof class_2627 sbex)) {
               this.releasePlacedClaim();
               this.placedPos = null;
               this.placedShulker = class_1799.field_8037;
               return;
            }

            class_1799 rebuilt = this.placedShulker.method_7960() ? new class_1799(class_1802.field_8545) : this.placedShulker.method_7972();
            List<class_1799> leftover = new ArrayList<>(27);

            for (int i = 0; i < 27; i++) {
               leftover.add(sbex.method_5438(i).method_7972());
               sbex.method_5447(i, class_1799.field_8037);
            }

            rebuilt.method_57379(class_9334.field_49622, class_9288.method_57493(leftover));
            sbex.method_5431();
            rebuilt.method_7939(1);
            sbe.method_8652(this.placedPos, class_2246.field_10124.method_9564(), 3);
            if (this.bot.method_29504()) {
               McCompat.drop(this.bot, rebuilt, false);
            } else {
               class_1799 overflow = this.addToInventory(rebuilt);
               if (!overflow.method_7960()) {
                  McCompat.drop(this.bot, overflow, false);
               }
            }

            this.releasePlacedClaim();
            VexLog.detail(LOGGER, "[Restock] {} mined shulker back up at {}", this.botName, this.placedPos);
            this.placedPos = null;
            this.placedShulker = class_1799.field_8037;
            return;
         }
      }

      this.releasePlacedClaim();
      this.placedPos = null;
   }

   private void lookAtPlaced() {
      if (this.placedPos != null) {
         double tx = this.placedPos.method_10263() + 0.5;
         double ty = this.placedPos.method_10264() + 0.5;
         double tz = this.placedPos.method_10260() + 0.5;
         double dx = tx - this.bot.method_23317();
         double dy = ty - this.bot.method_23320();
         double dz = tz - this.bot.method_23321();
         double horiz = Math.sqrt(dx * dx + dz * dz);
         float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
         float pitch = (float)(-Math.toDegrees(Math.atan2(dy, horiz)));
         this.bot.method_36456(yaw);
         this.bot.field_6241 = yaw;
         this.bot.method_36457(pitch);
      }
   }

   private RestockController.Supply itemSupply(String key, BooleanSupplier relevant, int lowAt, Predicate<class_1799> matches, class_1792... items) {
      return new RestockController.Supply(key, relevant, () -> this.sumInInventory(items), lowAt, matches, items, false, null);
   }

   private int sumInInventory(class_1792[] items) {
      int n = 0;

      for (class_1792 item : items) {
         n += this.countInInventory(item);
      }

      return n;
   }

   private List<RestockController.Supply> buildSupplies() {
      List<RestockController.Supply> s = new ArrayList<>();
      s.add(new RestockController.Supply("food", null, this::countFood, 2, st -> st.method_57826(class_9334.field_50075), null, true, null));
      s.add(new RestockController.Supply("arrows", this::hasBowInHotbar, this::countArrows, 4, st -> st.method_31573(class_3489.field_18317), null, true, null));
      s.add(this.itemSupply("ender_pearl", null, 2, st -> st.method_31574(class_1802.field_8634), class_1802.field_8634));
      s.add(this.itemSupply("totem", null, 1, st -> st.method_31574(class_1802.field_8288), class_1802.field_8288));
      s.add(
         this.itemSupply(
            "throw_potion",
            null,
            2,
            st -> st.method_31574(class_1802.field_8436) || st.method_31574(class_1802.field_8150),
            class_1802.field_8436,
            class_1802.field_8150
         )
      );
      s.add(this.itemSupply("water_bucket", null, 1, st -> st.method_31574(class_1802.field_8705), class_1802.field_8705));
      s.add(this.itemSupply("wind_charge", null, 2, st -> st.method_31574(class_1802.field_49098), class_1802.field_49098));
      s.add(this.itemSupply("cobweb", null, 2, st -> st.method_31574(class_1802.field_8786), class_1802.field_8786));
      s.add(this.itemSupply("end_crystal", null, 2, st -> st.method_31574(class_1802.field_8301), class_1802.field_8301));
      s.add(this.itemSupply("respawn_anchor", null, 1, st -> st.method_31574(class_1802.field_23141), class_1802.field_23141));
      s.add(
         new RestockController.Supply(
            "carts",
            () -> vexbot.EffectiveSettings.of(this.botName).useCarting(),
            () -> Math.min(this.countInInventory(class_1802.field_8069), this.countRailsInInventory()),
            3,
            st -> st.method_31574(class_1802.field_8069) || isRailItem(st.method_7909()),
            null,
            true,
            new class_1792[]{class_1802.field_8069}
         )
      );
      s.add(new RestockController.Supply("armor", null, this::countWornArmor, 4, ArmorEvaluator::isArmor, null, false, null));
      s.add(
         new RestockController.Supply(
            "weapon",
            null,
            this::countWeapons,
            1,
            st -> st.method_31573(class_3489.field_42611)
               || st.method_31573(class_3489.field_42612)
               || st.method_31573(class_3489.field_63257)
               || st.method_31574(class_1802.field_49814)
               || st.method_31574(class_1802.field_8547),
            null,
            true,
            null
         )
      );
      s.add(
         new RestockController.Supply(
            "shield", null, this::countUsableShields, 1, st -> st.method_31574(class_1802.field_8255), null, true, new class_1792[]{class_1802.field_8255}
         )
      );
      s.add(this.itemSupply("rockets", this::hasElytra, 2, st -> st.method_31574(class_1802.field_8639), class_1802.field_8639));
      s.add(this.itemSupply("obsidian", null, 2, st -> st.method_31574(class_1802.field_8281), class_1802.field_8281));
      s.add(this.itemSupply("glowstone", null, 2, st -> st.method_31574(class_1802.field_8801), class_1802.field_8801));
      s.add(
         new RestockController.Supply(
            "blocks",
            null,
            this::countBuildingBlocks,
            8,
            st -> st.method_31573(class_3489.field_15537)
               || st.method_31574(class_1802.field_20412)
               || st.method_31574(class_1802.field_8831)
               || st.method_31574(class_1802.field_20399)
               || st.method_31574(class_1802.field_8281),
            null,
            true,
            null
         )
      );
      s.add(this.itemSupply("xp_bottle", null, 4, st -> st.method_31574(class_1802.field_8287), class_1802.field_8287));
      s.add(
         this.itemSupply(
            "gapple",
            null,
            2,
            st -> st.method_31574(class_1802.field_8463) || st.method_31574(class_1802.field_8367),
            class_1802.field_8463,
            class_1802.field_8367
         )
      );
      return s;
   }

   private static boolean isRelevant(RestockController.Supply s) {
      return s.relevant() == null || s.relevant().getAsBoolean();
   }

   private int count(RestockController.Supply s) {
      return s.items() != null ? this.sumInInventory(s.items()) : s.count().getAsInt();
   }

   private boolean stockedNow(RestockController.Supply s) {
      if (s.carried()) {
         if (this.tallySize == 0) {
            return false;
         }

         if (s.needs() != null && !this.anyTallied(s.needs())) {
            return false;
         }
      }

      return this.count(s) >= s.lowAt();
   }

   private boolean anyTallied(class_1792[] items) {
      for (class_1792 item : items) {
         for (int j = 0; j < this.tallySize; j++) {
            if (this.tallyItems[j] == item) {
               return true;
            }
         }
      }

      return false;
   }

   private int countBuildingBlocks() {
      int n = 0;

      for (int i = 0; i < 36; i++) {
         class_1799 st = this.stackAt(i);
         if (!st.method_7960()
            && (
               st.method_31573(class_3489.field_15537)
                  || st.method_31574(class_1802.field_20412)
                  || st.method_31574(class_1802.field_8831)
                  || st.method_31574(class_1802.field_20399)
                  || st.method_31574(class_1802.field_8281)
            )) {
            n += st.method_7947();
         }
      }

      return n;
   }

   private int countWornArmor() {
      int n = 0;

      for (class_1304 slot : new class_1304[]{class_1304.field_6169, class_1304.field_6174, class_1304.field_6172, class_1304.field_6166}) {
         class_1799 worn = this.bot.method_6118(slot);
         if (this.isServiceable(worn)) {
            n++;
         }
      }

      return n;
   }

   private int countUsableShields() {
      int n = 0;

      for (int i = 0; i < 36; i++) {
         class_1799 st = this.stackAt(i);
         if (st.method_31574(class_1802.field_8255) && this.isServiceable(st)) {
            n++;
         }
      }

      class_1799 off = this.bot.method_6079();
      if (off.method_31574(class_1802.field_8255) && this.isServiceable(off)) {
         n++;
      }

      return n;
   }

   private int countWeapons() {
      int n = 0;

      for (int i = 0; i < 36; i++) {
         class_1799 st = this.stackAt(i);
         if (!st.method_7960()
            && this.isServiceable(st)
            && (
               st.method_31573(class_3489.field_42611)
                  || st.method_31573(class_3489.field_42612)
                  || st.method_31573(class_3489.field_63257)
                  || st.method_31574(class_1802.field_49814)
                  || st.method_31574(class_1802.field_8547)
            )) {
            n++;
         }
      }

      return n;
   }

   private boolean hasElytra() {
      return this.bot.method_6118(class_1304.field_6174).method_31574(class_1802.field_8833) ? true : this.countInInventory(class_1802.field_8833) > 0;
   }

   private void updateBaseline() {
      try {
         for (int i = 0; i < this.everStocked.length; i++) {
            if (!this.everStocked[i]) {
               RestockController.Supply s = this.supplies.get(i);
               if (this.tallySize < 0) {
                  this.openCheck();
               }

               if (isRelevant(s) && this.stockedNow(s)) {
                  this.everStocked[i] = true;
               }
            }
         }
      } finally {
         this.tallySize = -1;
      }
   }

   private List<RestockController.Supply> currentLow() {
      List<RestockController.Supply> low = new ArrayList<>();
      this.openCheck();

      try {
         for (int i = 0; i < this.everStocked.length; i++) {
            RestockController.Supply s = this.supplies.get(i);
            if (isRelevant(s) && this.everStocked[i] && this.count(s) < s.lowAt()) {
               low.add(s);
            }
         }
      } finally {
         this.tallySize = -1;
      }

      return low;
   }

   private void openCheck() {
      class_1661 inv = this.bot.method_31548();
      int n = 0;

      for (int i = 0; i < 36; i++) {
         class_1799 st = inv.method_5438(i);
         this.checkStacks[i] = st;
         n = this.tallyAdd(n, st);
      }

      this.tallySize = this.tallyAdd(n, this.bot.method_6079());
   }

   private int tallyAdd(int n, class_1799 st) {
      if (st.method_7960()) {
         return n;
      } else {
         class_1792 item = st.method_7909();

         for (int j = 0; j < n; j++) {
            if (this.tallyItems[j] == item) {
               this.tallyCounts[j] = this.tallyCounts[j] + st.method_7947();
               return n;
            }
         }

         this.tallyItems[n] = item;
         this.tallyCounts[n] = st.method_7947();
         return n + 1;
      }
   }

   private int tallied(class_1792 item) {
      for (int j = 0; j < this.tallySize; j++) {
         if (this.tallyItems[j] == item) {
            return this.tallyCounts[j];
         }
      }

      return 0;
   }

   private class_1799 stackAt(int i) {
      return this.tallySize >= 0 ? this.checkStacks[i] : this.bot.method_31548().method_5438(i);
   }

   private static Set<String> keySet(List<RestockController.Supply> supplies) {
      Set<String> out = new HashSet<>();

      for (RestockController.Supply s : supplies) {
         out.add(s.key());
      }

      return out;
   }

   private double wornArmorScore() {
      double total = 0.0;

      for (class_1304 slot : new class_1304[]{class_1304.field_6169, class_1304.field_6174, class_1304.field_6172, class_1304.field_6166}) {
         class_1799 worn = this.bot.method_6118(slot);
         if (!worn.method_7960()) {
            total += ArmorEvaluator.score(worn);
         }
      }

      return total;
   }

   private List<RestockController.Supply> shulkerUpgrade() {
      if (!Double.isNaN(this.lastUpgradeWornScore) && this.wornArmorScore() == this.lastUpgradeWornScore) {
         return List.of();
      } else {
         class_1661 inv = this.bot.method_31548();
         boolean wantArmor = false;
         boolean wantTotem = false;
         boolean noTotem = this.countInInventory(class_1802.field_8288) == 0;

         for (int i = 0; i < 36 && (!wantArmor || !wantTotem); i++) {
            class_1799 box = inv.method_5438(i);
            if (this.isShulkerBox(box)) {
               class_9288 contents = (class_9288)box.method_58694(class_9334.field_49622);
               if (contents != null) {
                  for (class_1799 st : McCompat.nonEmptyItems(contents)) {
                     if (noTotem && st.method_31574(class_1802.field_8288)) {
                        wantTotem = true;
                     } else if (ArmorEvaluator.isArmor(st)) {
                        class_1304 slot = ArmorEvaluator.getSlot(st);
                        if (slot != null) {
                           class_1799 worn = this.bot.method_6118(slot);
                           double wornScore = worn.method_7960() ? Double.NEGATIVE_INFINITY : ArmorEvaluator.score(worn);
                           if (ArmorEvaluator.score(st) > wornScore) {
                              wantArmor = true;
                           }
                        }
                     }
                  }
               }
            }
         }

         if (!wantArmor && !wantTotem) {
            return List.of();
         } else {
            List<RestockController.Supply> out = new ArrayList<>();

            for (RestockController.Supply s : this.supplies) {
               if (wantArmor && "armor".equals(s.key())) {
                  out.add(s);
               }

               if (wantTotem && "totem".equals(s.key())) {
                  out.add(s);
               }
            }

            if (!out.isEmpty()) {
               VexLog.brief(LOGGER, "[Restock] {} has an upgrade waiting in a carried shulker ({})", this.botName, keySet(out));
            }

            return out;
         }
      }
   }

   private int findShulkerSlot(List<RestockController.Supply> missing) {
      if (missing != null && !missing.isEmpty()) {
         class_1661 inv = this.bot.method_31548();
         if (keySet(missing).contains("armor")) {
            for (int i = 0; i < 36; i++) {
               class_1799 stack = inv.method_5438(i);
               if (this.isShulkerBox(stack) && this.holdsArmorUpgrade(stack)) {
                  return i;
               }
            }
         }

         for (int ix = 0; ix < 36; ix++) {
            class_1799 stack = inv.method_5438(ix);
            if (this.isShulkerBox(stack) && this.shulkerSuppliesAny(stack, missing)) {
               return ix;
            }
         }

         return -1;
      } else {
         return -1;
      }
   }

   private boolean holdsArmorUpgrade(class_1799 shulker) {
      class_9288 contents = (class_9288)shulker.method_58694(class_9334.field_49622);
      if (contents == null) {
         return false;
      } else {
         for (class_1799 st : McCompat.nonEmptyItems(contents)) {
            class_1304 slot = ArmorEvaluator.getSlot(st);
            if (slot != null && !isNearlyBroken(st) && ArmorEvaluator.score(st) > this.bestHeldArmorScore(slot)) {
               return true;
            }
         }

         return false;
      }
   }

   private boolean shulkerSuppliesAny(class_1799 shulker, List<RestockController.Supply> missing) {
      class_9288 contents = (class_9288)shulker.method_58694(class_9334.field_49622);
      if (contents == null) {
         return false;
      } else {
         for (class_1799 s : McCompat.nonEmptyItems(contents)) {
            for (RestockController.Supply sup : missing) {
               if (sup.matches().test(s)) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   private int findKitPotion() {
      for (int i = 0; i < 36; i++) {
         String kitName = KitPotion.getKitName(this.bot.method_31548().method_5438(i));
         if (kitName != null && !this.missingKits.contains(kitName)) {
            return i;
         }
      }

      return -1;
   }

   private boolean useKitPotion(int slot) {
      class_1799 stack = this.bot.method_31548().method_5438(slot);
      String kitName = KitPotion.getKitName(stack);
      if (kitName == null) {
         return false;
      } else if (!KitManager.give(this.server, this.bot, kitName)) {
         this.missingKits.add(kitName);
         LOGGER.warn("[Restock] {} carries a kit potion for '{}' but that kit does not exist — skipping it", this.botName, kitName);
         return false;
      } else {
         VexLog.detail(LOGGER, "[Restock] {} used kit potion '{}' to restock", this.botName, kitName);
         return true;
      }
   }

   private boolean enderRegearEnabled() {
      return vexbot.EffectiveSettings.of(this.botName).enderChestRegear();
   }

   private int findEnderChestSlot() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 36; i++) {
         if (inv.method_5438(i).method_31574(class_1802.field_8466)) {
            return i;
         }
      }

      return -1;
   }

   private int findEnderShulkerSlot(List<RestockController.Supply> missing) {
      if (missing != null && !missing.isEmpty()) {
         class_1730 ec = this.bot.method_7274();

         for (int i = 0; i < ec.method_5439(); i++) {
            class_1799 stack = ec.method_5438(i);
            if (this.isShulkerBox(stack) && this.shulkerSuppliesAny(stack, missing)) {
               return i;
            }
         }

         return -1;
      } else {
         return -1;
      }
   }

   private boolean doPlaceEnderChest() {
      class_3218 chestSlot = this.bot.method_51469();
      if (chestSlot instanceof class_3218) {
         int chestSlotx = this.findEnderChestSlot();
         if (chestSlotx < 0) {
            return false;
         } else {
            class_2338 pos = this.findSidePlacementPos();
            if (pos == null) {
               LOGGER.warn("[Restock] {} — nowhere beside it to put the ender chest", this.botName);
               return false;
            } else {
               class_1799 chestItem = this.bot.method_31548().method_5438(chestSlotx).method_7972();
               chestSlot.method_8652(pos, class_2246.field_10443.method_9564(), 3);
               if (!chestSlot.method_8320(pos).method_27852(class_2246.field_10443)) {
                  return false;
               } else {
                  this.bot.method_31548().method_5447(chestSlotx, class_1799.field_8037);
                  this.placedEnder = chestItem;
                  this.enderPos = pos;
                  WebPlacer.lookAt(this.bot, pos);
                  McCompat.swing(this.bot, class_1268.field_5808);
                  chestSlot.method_8396(null, pos, class_3417.field_14952, class_3419.field_15245, 0.7F, 1.0F);
                  VexLog.detail(LOGGER, "[Restock] {} put its ender chest down at {}", this.botName, pos);
                  return true;
               }
            }
         }
      } else {
         return false;
      }
   }

   private class_2338 findSidePlacementPos() {
      double lx = this.bot.method_5720().field_1352;
      double lz = this.bot.method_5720().field_1350;
      int leftX = (int)Math.round(-lz);
      int leftZ = (int)Math.round(lx);
      int rightX = -leftX;
      int rightZ = -leftZ;

      for (int[] d : new int[][]{{leftX, leftZ}, {rightX, rightZ}}) {
         if (d[0] != 0 || d[1] != 0) {
            class_2338 spot = this.groundedSpot(this.bot.method_24515().method_10069(d[0], 0, d[1]));
            if (spot != null) {
               return spot;
            }
         }
      }

      return this.findPlacementPos();
   }

   private boolean takeShulkerFromEnder() {
      int slot = this.findEnderShulkerSlot(this.activeMissing != null ? this.activeMissing : this.currentLow());
      if (slot < 0) {
         return false;
      } else {
         class_1730 ec = this.bot.method_7274();
         class_1799 box = ec.method_5438(slot).method_7972();
         if (box.method_7960()) {
            return false;
         } else if (!this.bot.method_31548().method_7394(box)) {
            return false;
         } else {
            ec.method_5447(slot, class_1799.field_8037);
            this.enderSlotUsed = slot;
            McCompat.swing(this.bot, class_1268.field_5808);
            VexLog.detail(LOGGER, "[Restock] {} took a shulker out of its ender chest", this.botName);
            return true;
         }
      }
   }

   private boolean enderHasLoose(List<RestockController.Supply> missing) {
      if (missing != null && !missing.isEmpty()) {
         class_1730 ec = this.bot.method_7274();

         for (int i = 0; i < ec.method_5439(); i++) {
            class_1799 stack = ec.method_5438(i);
            if (!stack.method_7960() && !this.isShulkerBox(stack)) {
               for (RestockController.Supply sup : missing) {
                  if (sup.matches().test(stack)) {
                     return true;
                  }
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private int takeLooseFromEnder() {
      List<RestockController.Supply> missing = this.activeMissing != null ? this.activeMissing : this.currentLow();
      if (missing != null && !missing.isEmpty()) {
         class_1730 ec = this.bot.method_7274();
         class_1661 inv = this.bot.method_31548();
         int taken = 0;

         for (int i = 0; i < ec.method_5439(); i++) {
            class_1799 src = ec.method_5438(i);
            if (!src.method_7960() && !this.isShulkerBox(src)) {
               boolean wanted = false;

               for (RestockController.Supply sup : missing) {
                  if (sup.matches().test(src)) {
                     wanted = true;
                     break;
                  }
               }

               if (wanted) {
                  int want = this.wantFor(src);
                  if (want > 0) {
                     class_1799 move = src.method_7972();
                     move.method_7939(Math.min(want, src.method_7947()));
                     int offered = move.method_7947();
                     inv.method_7394(move);
                     int moved = offered - move.method_7947();
                     if (moved > 0) {
                        src.method_7934(moved);
                        if (src.method_7960()) {
                           ec.method_5447(i, class_1799.field_8037);
                        }

                        taken++;
                     }
                  }
               }
            }
         }

         if (taken > 0) {
            McCompat.swing(this.bot, class_1268.field_5808);
            this.equipBetterArmor();
            VexLog.detail(LOGGER, "[Restock] {} took {} loose stack(s) from its ender chest", this.botName, taken);
         }

         return taken;
      } else {
         return 0;
      }
   }

   private void stowShulkerInEnder() {
      class_1730 ec = this.bot.method_7274();
      class_1661 inv = this.bot.method_31548();
      int i = this.returnedBoxSlot;
      this.returnedBoxSlot = -1;
      if (i >= 0 && i < 36) {
         class_1799 stack = inv.method_5438(i);
         if (this.isShulkerBox(stack)) {
            int dest = this.enderSlotUsed >= 0 && ec.method_5438(this.enderSlotUsed).method_7960() ? this.enderSlotUsed : this.firstEmptyEnderSlot(ec);
            if (dest >= 0) {
               ec.method_5447(dest, stack.method_7972());
               inv.method_5447(i, class_1799.field_8037);
               McCompat.swing(this.bot, class_1268.field_5808);
               VexLog.detail(LOGGER, "[Restock] {} put the shulker back in its ender chest", this.botName);
            }
         }
      }
   }

   private int firstEmptyEnderSlot(class_1263 ec) {
      for (int i = 0; i < ec.method_5439(); i++) {
         if (ec.method_5438(i).method_7960()) {
            return i;
         }
      }

      return -1;
   }

   private void mineEnderChest() {
      if (this.enderPos != null) {
         class_3218 back = this.bot.method_51469();
         if (back instanceof class_3218 && back.method_8320(this.enderPos).method_27852(class_2246.field_10443)) {
            WebPlacer.lookAt(this.bot, this.enderPos);
            McCompat.swing(this.bot, class_1268.field_5808);
            back.method_8396(null, this.enderPos, class_3417.field_15206, class_3419.field_15245, 0.7F, 1.0F);
            back.method_8652(this.enderPos, class_2246.field_10124.method_9564(), 3);
            Stats.inc("blocks_mined");
            class_1799 backx = this.placedEnder.method_7960() ? new class_1799(class_1802.field_8466) : this.placedEnder;
            if (this.bot.method_29504() || !this.bot.method_31548().method_7394(backx.method_7972())) {
               McCompat.drop(this.bot, backx.method_7972(), false);
            }

            VexLog.detail(LOGGER, "[Restock] {} took its ender chest back up", this.botName);
         }

         this.enderPos = null;
         this.placedEnder = class_1799.field_8037;
         this.enderSlotUsed = -1;
      }
   }

   private class_2338 findPlacementPos() {
      double dx = this.bot.method_5720().field_1352;
      double dz = this.bot.method_5720().field_1350;
      int offX;
      int offZ;
      if (Math.abs(dx) >= Math.abs(dz)) {
         offX = dx > 0.0 ? 1 : -1;
         offZ = 0;
      } else {
         offX = 0;
         offZ = dz > 0.0 ? 1 : -1;
      }

      int[][] dirs = new int[][]{{offX, offZ}, {offZ, offX}, {-offZ, -offX}, {-offX, -offZ}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}};

      for (int[] d : dirs) {
         if (d[0] != 0 || d[1] != 0) {
            class_2338 col = this.bot.method_24515().method_10069(d[0], 0, d[1]);
            class_2338 spot = this.groundedSpot(col);
            if (spot != null) {
               return spot;
            }
         }
      }

      return null;
   }

   private class_2338 groundedSpot(class_2338 col) {
      for (int dy = 0; dy <= 5; dy++) {
         class_2338 pos = col.method_10087(dy);
         class_2338 below = pos.method_10074();
         if (this.bot.method_51469().method_8320(pos).method_26215()) {
            boolean supported = !this.bot.method_51469().method_8320(below).method_26220(this.bot.method_51469(), below).method_1110();
            if (supported) {
               return pos;
            }
         }
      }

      return null;
   }

   private boolean isShulkerBox(class_1799 stack) {
      return !stack.method_7960() && stack.method_7909() instanceof class_1747 bi && bi.method_7711() instanceof class_2480;
   }

   private int carryTarget(class_1799 st) {
      TeamManager.BotTeam team = TeamManager.getTeamForBot(this.botName);
      int override = RestockPlan.carryTarget(team == null ? null : team.getName(), st);
      return override > 0 ? override : builtInTarget(st);
   }

   public static int builtInTarget(class_1799 st) {
      class_1792 item = st.method_7909();
      if (item == class_1802.field_8288) {
         return 4;
      } else if (item == class_1802.field_8634) {
         return 32;
      } else if (item == class_1802.field_8463 || item == class_1802.field_8367) {
         return 32;
      } else if (item == class_1802.field_8071) {
         return 32;
      } else if (item == class_1802.field_8287) {
         return 64;
      } else if (item == class_1802.field_8639) {
         return 32;
      } else if (item == class_1802.field_49098) {
         return 16;
      } else if (item == class_1802.field_8301) {
         return 16;
      } else if (item == class_1802.field_8281) {
         return 16;
      } else if (item == class_1802.field_8801) {
         return 8;
      } else if (item == class_1802.field_23141) {
         return 2;
      } else if (item == class_1802.field_8786) {
         return 16;
      } else if (item == class_1802.field_8705) {
         return 2;
      } else if (item == class_1802.field_8103 || item == class_1802.field_20417) {
         return 2;
      } else if (item == class_1802.field_8233) {
         return 8;
      } else if (item == class_1802.field_49821) {
         return 8;
      } else if (item == class_1802.field_8815) {
         return 4;
      } else if (item == class_1802.field_8436 || item == class_1802.field_8150) {
         return 6;
      } else if (item == class_1802.field_8069) {
         return 12;
      } else if (isRailItem(item)) {
         return 16;
      } else if (item == class_1802.field_8884) {
         return 1;
      } else if (item == class_1802.field_8255) {
         return 2;
      } else if (item == class_1802.field_8833) {
         return 1;
      } else if (st.method_31573(class_3489.field_42614)) {
         return 1;
      } else if (item == class_1802.field_8868) {
         return 1;
      } else if (st.method_31573(class_3489.field_18317)) {
         return 64;
      } else if (st.method_57826(class_9334.field_50075)) {
         return 32;
      } else if (st.method_31573(class_3489.field_42611)
         || st.method_31573(class_3489.field_42612)
         || st.method_31573(class_3489.field_63257)
         || item == class_1802.field_49814
         || item == class_1802.field_8547
         || item == class_1802.field_8102
         || item == class_1802.field_8399) {
         return 2;
      } else if (ArmorEvaluator.isArmor(st)) {
         return 4;
      } else if (KitPotion.getKitName(st) != null) {
         return 1;
      } else if (item == class_1802.field_8550) {
         return 1;
      } else if (item == class_1802.field_8574) {
         return 4;
      } else if (item == class_1802.field_8543 || item == class_1802.field_8803) {
         return 16;
      } else if (item == class_1802.field_8814 || item == class_1802.field_8626) {
         return 8;
      } else if (item == class_1802.field_8828 || item == class_1802.field_17528) {
         return 4;
      } else if (item == class_1802.field_8121) {
         return 16;
      } else {
         return !st.method_31573(class_3489.field_15537) && item != class_1802.field_20412 && item != class_1802.field_8831 && item != class_1802.field_20399
            ? 8
            : 64;
      }
   }

   private int countHeldLike(class_1799 st) {
      class_1792 item = st.method_7909();
      boolean armour = ArmorEvaluator.isArmor(st);
      boolean weapon = st.method_31573(class_3489.field_42611)
         || st.method_31573(class_3489.field_42612)
         || st.method_31573(class_3489.field_63257)
         || item == class_1802.field_49814
         || item == class_1802.field_8547
         || item == class_1802.field_8102
         || item == class_1802.field_8399;
      int n = 0;
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 41; i++) {
         class_1799 held = inv.method_5438(i);
         if (!held.method_7960()) {
            if (armour) {
               if (ArmorEvaluator.isArmor(held) && this.isServiceable(held)) {
                  n += held.method_7947();
               }
            } else if (weapon) {
               if ((
                     held.method_31573(class_3489.field_42611)
                        || held.method_31573(class_3489.field_42612)
                        || held.method_31573(class_3489.field_63257)
                        || held.method_31574(class_1802.field_49814)
                        || held.method_31574(class_1802.field_8547)
                        || held.method_31574(class_1802.field_8102)
                        || held.method_31574(class_1802.field_8399)
                  )
                  && this.isServiceable(held)) {
                  n += held.method_7947();
               }
            } else if (held.method_31574(item)) {
               n += held.method_7947();
            }
         }
      }

      return n;
   }

   private boolean isNeededItem(class_1799 stack) {
      if (stack.method_7960()) {
         return false;
      } else {
         vexbot.EffectiveSettings es = vexbot.EffectiveSettings.of(this.botName);
         class_1792 item = stack.method_7909();
         if (item == class_1802.field_8466) {
            return true;
         } else if (this.isShulkerBox(stack)) {
            return true;
         } else if (stack.method_57826(class_9334.field_50075)) {
            return true;
         } else if (stack.method_31573(class_3489.field_18317)) {
            return true;
         } else if (item == class_1802.field_49098) {
            return true;
         } else if (item == class_1802.field_8786) {
            return true;
         } else if (item == class_1802.field_8705) {
            return true;
         } else if (item == class_1802.field_8288) {
            return true;
         } else if (item == class_1802.field_8436 || item == class_1802.field_8150) {
            return true;
         } else if (item == class_1802.field_8801) {
            return true;
         } else if (!es.useCarting() || item != class_1802.field_8069 && !isRailItem(item) && item != class_1802.field_8884) {
            if (item == class_1802.field_8301 || item == class_1802.field_8281) {
               return true;
            } else if (item == class_1802.field_23141) {
               return true;
            } else if (item == class_1802.field_8634) {
               return true;
            } else if (item == class_1802.field_8287) {
               return true;
            } else if (item == class_1802.field_49821) {
               return true;
            } else if (item == class_1802.field_8639) {
               return true;
            } else if (item == class_1802.field_8233) {
               return true;
            } else if (stack.method_31573(class_3489.field_42614)) {
               return true;
            } else if (ArmorEvaluator.isArmor(stack)) {
               return true;
            } else if (KitPotion.getKitName(stack) != null) {
               return true;
            } else if (stack.method_31573(class_3489.field_42611) || stack.method_31573(class_3489.field_42612) || stack.method_31573(class_3489.field_63257)) {
               return true;
            } else if (item == class_1802.field_49814 || item == class_1802.field_8547) {
               return true;
            } else if (item == class_1802.field_8102 || item == class_1802.field_8399) {
               return true;
            } else if (item == class_1802.field_8255) {
               return true;
            } else if (item == class_1802.field_8833) {
               return true;
            } else if (item == class_1802.field_20417) {
               return true;
            } else if (item == class_1802.field_8103) {
               return true;
            } else if (item == class_1802.field_8815) {
               return true;
            } else if (item == class_1802.field_8868) {
               return true;
            } else if (item == class_1802.field_8550) {
               return true;
            } else if (item == class_1802.field_8543 || item == class_1802.field_8803) {
               return true;
            } else if (item == class_1802.field_8574) {
               return true;
            } else if (item == class_1802.field_8814) {
               return true;
            } else if (item == class_1802.field_8626) {
               return true;
            } else if (item == class_1802.field_8828) {
               return true;
            } else if (item == class_1802.field_17528) {
               return true;
            } else {
               return item == class_1802.field_8121
                  ? true
                  : stack.method_31573(class_3489.field_15537)
                     || item == class_1802.field_20412
                     || item == class_1802.field_8831
                     || item == class_1802.field_20399;
            }
         } else {
            return true;
         }
      }
   }

   private boolean isUsefulItem(class_1799 stack) {
      if (stack.method_7960()) {
         return true;
      } else if ((ArmorEvaluator.isArmor(stack) || isWeaponLike(stack) || stack.method_31574(class_1802.field_8255))
         && isWornOut(stack)
         && !this.canMendInstead(stack)) {
         return false;
      } else if (this.isNeededItem(stack)) {
         return true;
      } else if (this.isShulkerBox(stack)) {
         return true;
      } else {
         class_1792 item = stack.method_7909();
         if (stack.method_31573(class_3489.field_42611)) {
            return true;
         } else if (stack.method_31573(class_3489.field_42612)) {
            return true;
         } else if (stack.method_31573(class_3489.field_42614)) {
            return true;
         } else if (stack.method_31573(class_3489.field_63257)) {
            return true;
         } else if (item == class_1802.field_8102 || item == class_1802.field_8399) {
            return true;
         } else if (item == class_1802.field_49814 || item == class_1802.field_8547) {
            return true;
         } else if (item == class_1802.field_49821) {
            return true;
         } else if (ArmorEvaluator.isArmor(stack)) {
            return true;
         } else {
            return item == class_1802.field_8255 ? true : item == class_1802.field_8634;
         }
      }
   }

   private boolean hasEnderPearl() {
      return this.countInInventory(class_1802.field_8634) > 0;
   }

   private int countInInventory(class_1792 item) {
      if (this.tallySize >= 0) {
         return this.tallied(item);
      } else {
         int count = 0;

         for (int i = 0; i < 36; i++) {
            class_1799 stack = this.bot.method_31548().method_5438(i);
            if (stack.method_31574(item)) {
               count += stack.method_7947();
            }
         }

         class_1799 off = this.bot.method_6079();
         if (off.method_31574(item)) {
            count += off.method_7947();
         }

         return count;
      }
   }

   private int countRailsInInventory() {
      if (this.tallySize >= 0) {
         return this.tallied(class_1802.field_8129)
            + this.tallied(class_1802.field_8848)
            + this.tallied(class_1802.field_8211)
            + this.tallied(class_1802.field_8655);
      } else {
         int count = 0;

         for (int i = 0; i < 36; i++) {
            class_1799 stack = this.bot.method_31548().method_5438(i);
            if (isRailItem(stack.method_7909())) {
               count += stack.method_7947();
            }
         }

         class_1799 off = this.bot.method_6079();
         if (isRailItem(off.method_7909())) {
            count += off.method_7947();
         }

         return count;
      }
   }

   private static boolean isRailItem(class_1792 item) {
      return item == class_1802.field_8129 || item == class_1802.field_8848 || item == class_1802.field_8211 || item == class_1802.field_8655;
   }

   private int countFood() {
      int count = 0;

      for (int i = 0; i < 36; i++) {
         class_1799 stack = this.stackAt(i);
         if (stack.method_57826(class_9334.field_50075)) {
            count += stack.method_7947();
         }
      }

      class_1799 off = this.bot.method_6079();
      if (off.method_57826(class_9334.field_50075)) {
         count += off.method_7947();
      }

      return count;
   }

   private int countArrows() {
      int count = 0;

      for (int i = 0; i < 36; i++) {
         class_1799 s = this.stackAt(i);
         if (s.method_31573(class_3489.field_18317)) {
            count += s.method_7947();
         }
      }

      class_1799 off = this.bot.method_6079();
      if (off.method_31573(class_3489.field_18317)) {
         count += off.method_7947();
      }

      return count;
   }

   private boolean hasBowInHotbar() {
      for (int i = 0; i < 9; i++) {
         class_1792 item = this.stackAt(i).method_7909();
         if (item == class_1802.field_8102 || item == class_1802.field_8399) {
            return true;
         }
      }

      return false;
   }

   private int freeSlots() {
      class_1661 inv = this.bot.method_31548();
      int n = 0;

      for (int i = 0; i < 36; i++) {
         if (inv.method_5438(i).method_7960()) {
            n++;
         }
      }

      return n;
   }

   private boolean canMergeExisting(class_1799 stack) {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 36; i++) {
         class_1799 existing = inv.method_5438(i);
         if (!existing.method_7960() && class_1799.method_31577(existing, stack) && existing.method_7947() < existing.method_7914()) {
            return true;
         }
      }

      return false;
   }

   private int roomKeepingReserve(class_1799 stack) {
      class_1661 inv = this.bot.method_31548();
      int room = 0;

      for (int i = 0; i < 36; i++) {
         class_1799 existing = inv.method_5438(i);
         if (!existing.method_7960() && class_1799.method_31577(existing, stack)) {
            room += Math.max(0, existing.method_7914() - existing.method_7947());
         }
      }

      return room + Math.max(0, this.freeSlots() - 2) * stack.method_7914();
   }

   private class_1799 addToInventory(class_1799 stack) {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 36 && !stack.method_7960(); i++) {
         class_1799 existing = inv.method_5438(i);
         if (!existing.method_7960() && class_1799.method_31577(existing, stack)) {
            int space = existing.method_7914() - existing.method_7947();
            if (space > 0) {
               int take = Math.min(space, stack.method_7947());
               existing.method_7933(take);
               stack.method_7934(take);
            }
         }
      }

      for (int ix = 0; ix < 36 && !stack.method_7960(); ix++) {
         if (inv.method_5438(ix).method_7960()) {
            inv.method_5447(ix, stack.method_7972());
            return class_1799.field_8037;
         }
      }

      return stack;
   }

   private static enum Phase {
      IDLE,
      PEARL_WAIT,
      ELYTRA_LAUNCH,
      GLIDE_OUT,
      PLACE_ENDER,
      TAKE_SHULKER,
      PLACE,
      OPEN,
      MINE,
      COLLECT,
      STOW_SHULKER,
      MINE_ENDER;
   }

   private record PlacedBox(String owner, class_1937 level) {
   }

   private record Supply(
      String key,
      BooleanSupplier relevant,
      IntSupplier count,
      int lowAt,
      Predicate<class_1799> matches,
      class_1792[] items,
      boolean carried,
      class_1792[] needs
   ) {
   }
}
