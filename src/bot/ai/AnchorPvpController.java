package vexbot.bot.ai;

import java.util.Random;
import net.minecraft.class_1268;
import net.minecraft.class_1309;
import net.minecraft.class_1661;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1937;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3965;
import net.minecraft.class_2350.class_2353;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vexbot.bot.InventoryWatcher;
import vexbot.compat.McCompat;
import vexbot.util.BotCommands;
import vexbot.util.BotMath;
import vexbot.util.EquipmentSync;
import vexbot.util.InventoryUtils;

public final class AnchorPvpController {
   private static final Logger LOGGER = LoggerFactory.getLogger("VexBot-Anchor");
   private static final double ANCHOR_RANGE = 4.5;
   private static final double ANCHOR_MIN_RANGE = 1.5;
   private static final double PLACE_RANGE = 4.5;
   private static final double ATTACK_REACH = 3.0;
   private static final int COOLDOWN_TICKS = 5;
   private static final int MAX_SESSION_TICKS = 200;
   private static final int CHAIN_MIN = 5;
   private static final int CHAIN_MAX = 8;
   private static final double CHAIN_REACH = 4.5;
   private static final int CHAIN_MAX_DEPTH = 8;
   private static final double CHAIN_BLAST_REACH = 10.0;
   private static final int CHAIN_WALK_LIMIT = 30;
   private final class_3222 bot;
   private final MinecraftServer server;
   private static final int MAX_SPAM_ROUNDS = 8;
   private static final Random RNG = new Random();
   private boolean active = false;
   private int sessionTick = 0;
   private int cooldownLeft = 0;
   private int lastRoundTick = -1000;
   private boolean kbLaunched = false;
   private int prevSlot = 0;
   private AnchorPvpController.Mode mode = AnchorPvpController.Mode.SINGLE;
   private int roundsLeft = 0;
   private int chainX;
   private int chainZ;
   private int chainTopY;
   private int chainWalkTicks = 0;
   private boolean chainEnded = false;
   private int lastDetonate = -10000;
   private class_2338 roundCell = null;
   private boolean roundCharged = false;

   public AnchorPvpController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
   }

   public boolean tick(class_1309 target, double dist, boolean chain) {
      if (this.cooldownLeft > 0) {
         this.cooldownLeft--;
         return false;
      } else {
         return this.active ? this.tickActive(target, dist) : this.tickIdle(target, dist, chain);
      }
   }

   public boolean isExecuting() {
      return this.active;
   }

   public boolean isCoolingDown() {
      return !this.active && this.cooldownLeft > 0;
   }

   public boolean takeChainEnded() {
      boolean e = this.chainEnded;
      this.chainEnded = false;
      return e;
   }

   public int lastDetonateTick() {
      return this.lastDetonate;
   }

   public void reset() {
      if (this.active) {
         InventoryUtils.select(this.bot.method_31548(), this.prevSlot);
      }

      this.active = false;
      this.sessionTick = 0;
      this.kbLaunched = false;
      this.lastRoundTick = -1000;
      this.mode = AnchorPvpController.Mode.SINGLE;
      this.roundsLeft = 0;
      this.chainWalkTicks = 0;
      this.chainEnded = false;
      this.roundCell = null;
      this.roundCharged = false;
   }

   private boolean tickIdle(class_1309 target, double dist, boolean chain) {
      if (target == null || !target.method_5805()) {
         return false;
      } else if (!(dist < 1.5) && !(dist > 4.5)) {
         if (this.bot.method_51469().method_27983() == class_1937.field_25180) {
            return false;
         } else {
            class_3218 rounds = this.bot.method_51469();
            if (rounds instanceof class_3218) {
               if (this.findInInventory(class_1802.field_23141) < 0) {
                  return false;
               } else if (this.findInInventory(class_1802.field_8801) < 0) {
                  return false;
               } else if (!this.bot.method_6057(target)) {
                  return false;
               } else if (CrystalSkill.skipSession(this.bot)) {
                  this.cooldownLeft = CrystalSkill.hesitateTicks(this.bot);
                  return false;
               } else {
                  int roundsx = Math.min(
                     Math.min(this.countInInventory(class_1802.field_23141), this.countInInventory(class_1802.field_8801)), CrystalSkill.maxRounds(this.bot)
                  );
                  class_2338 spot = chain ? this.chainStart(rounds, target) : null;
                  if (spot != null) {
                     this.mode = AnchorPvpController.Mode.CHAIN;
                     this.roundsLeft = Math.min(5 + RNG.nextInt(4), roundsx);
                     this.chainX = spot.method_10263();
                     this.chainZ = spot.method_10260();
                     this.chainTopY = target.method_24515().method_10264();
                     this.chainWalkTicks = 0;
                  } else if (roundsx >= 2) {
                     this.mode = AnchorPvpController.Mode.SPAM;
                     this.roundsLeft = Math.min(3 + RNG.nextInt(6), roundsx);
                  } else {
                     this.mode = AnchorPvpController.Mode.SINGLE;
                     this.roundsLeft = 1;
                  }

                  this.prevSlot = this.bot.method_31548().method_67532();
                  this.active = true;
                  this.sessionTick = 0;
                  this.kbLaunched = false;
                  this.lastRoundTick = -1000;
                  LOGGER.info(
                     "[Anchor] {} starting {} mode ({} rounds) at dist={}",
                     new Object[]{this.bot.method_5820(), this.mode, this.roundsLeft, String.format("%.1f", dist)}
                  );
                  return true;
               }
            } else {
               return false;
            }
         }
      } else {
         return false;
      }
   }

   private boolean tickActive(class_1309 target, double dist) {
      this.sessionTick++;
      double abortDist = this.mode == AnchorPvpController.Mode.SINGLE ? 6.5 : 12.0;
      if (target != null
         && target.method_5805()
         && (this.mode == AnchorPvpController.Mode.CHAIN || this.bot.method_6057(target))
         && !(dist > abortDist)
         && this.sessionTick <= 200) {
         class_3218 cell = this.bot.method_51469();
         if (!(cell instanceof class_3218)) {
            this.finish();
            return false;
         } else if (this.mode == AnchorPvpController.Mode.CHAIN) {
            return this.tickChain(cell, target);
         } else {
            this.aimAt(target.method_23317(), target.method_23318() + 0.5, target.method_23321());
            BotCommands.stopMoving(this.server, this.bot.method_5820());
            if (!this.kbLaunched) {
               if (this.bot.method_24828() && dist <= 3.0 && this.bot.method_6057(target)) {
                  this.kbLaunch(target);
               }

               this.kbLaunched = true;
               return true;
            } else {
               class_2338 cellx = this.roundCell;
               if (cellx == null) {
                  if (this.sessionTick - this.lastRoundTick < this.roundGap()) {
                     return true;
                  }

                  if (this.findInInventory(class_1802.field_23141) < 0 || this.findInInventory(class_1802.field_8801) < 0) {
                     this.finish();
                     return false;
                  }

                  cellx = this.mode == AnchorPvpController.Mode.SPAM ? this.findSpamPlacePosition(target) : this.findPlacePosition(target);
                  if (cellx == null) {
                     cellx = this.chainStart(cell, target);
                  }

                  if (cellx == null) {
                     this.finish();
                     return false;
                  }
               }

               AnchorPvpController.Step st = this.stepRound(cell, cellx);
               if (st == AnchorPvpController.Step.FAIL) {
                  this.finish();
                  return false;
               } else {
                  if (st == AnchorPvpController.Step.DONE && --this.roundsLeft <= 0) {
                     this.finish();
                  }

                  return true;
               }
            }
         }
      } else {
         this.finish();
         return false;
      }
   }

   private boolean tickChain(class_3218 sl, class_1309 target) {
      class_243 spot = new class_243(this.chainX + 0.5, this.chainTopY + 0.5, this.chainZ + 0.5);
      if (target.method_73189().method_1022(spot) > 10.0) {
         this.finish();
         return false;
      } else if (this.roundCell != null) {
         BotCommands.stopMoving(this.server, this.bot.method_5820());
         AnchorPvpController.Step st = this.stepRound(sl, this.roundCell);
         if (st == AnchorPvpController.Step.FAIL) {
            this.finish();
            return false;
         } else {
            if (st == AnchorPvpController.Step.DONE && --this.roundsLeft <= 0) {
               this.finish();
            }

            return true;
         }
      } else if (this.sessionTick - this.lastRoundTick < this.roundGap()) {
         BotCommands.stopMoving(this.server, this.bot.method_5820());
         return true;
      } else if (this.findInInventory(class_1802.field_23141) >= 0 && this.findInInventory(class_1802.field_8801) >= 0) {
         class_2338 cell = this.chainCell(sl);
         if (cell == null) {
            this.finish();
            return false;
         } else if (!(this.bot.method_33571().method_1022(class_243.method_24953(cell)) > 4.5) && PlacementRaycasts.canSeePlacement(this.bot, cell)) {
            this.chainWalkTicks = 0;
            BotCommands.stopMoving(this.server, this.bot.method_5820());
            if (this.stepRound(sl, cell) == AnchorPvpController.Step.FAIL) {
               this.finish();
               return false;
            } else {
               return true;
            }
         } else if (++this.chainWalkTicks > 30) {
            this.finish();
            return false;
         } else {
            this.walkToward(class_243.method_24953(cell));
            return true;
         }
      } else {
         this.finish();
         return false;
      }
   }

   private class_2338 chainStart(class_3218 sl, class_1309 target) {
      class_2338 feet = target.method_24515();
      this.chainTopY = feet.method_10264();
      class_2338 best = null;
      double bestScore = Double.MAX_VALUE;

      for (int dx = -1; dx <= 1; dx++) {
         for (int dz = -1; dz <= 1; dz++) {
            if (dx != 0 || dz != 0) {
               class_2338 c = this.columnFloor(sl, feet.method_10263() + dx, feet.method_10260() + dz);
               if (c != null
                  && this.free(sl, c)
                  && !(this.bot.method_33571().method_1022(class_243.method_24953(c)) > 4.5)
                  && PlacementRaycasts.canSeePlacement(this.bot, c)) {
                  double score = (dx != 0 && dz != 0 ? 10.0 : 0.0) + this.bot.method_73189().method_1022(class_243.method_24953(c));
                  if (score < bestScore) {
                     bestScore = score;
                     best = c;
                  }
               }
            }
         }
      }

      return best;
   }

   private class_2338 chainCell(class_3218 sl) {
      class_2338 c = this.columnFloor(sl, this.chainX, this.chainZ);
      if (c != null && this.free(sl, c)) {
         return c;
      } else if (c == null && !sl.method_8320(new class_2338(this.chainX, this.chainTopY, this.chainZ)).method_45474()) {
         return null;
      } else {
         for (class_2350 d : class_2353.field_11062) {
            class_2338 s = this.columnFloor(sl, this.chainX + d.method_10148(), this.chainZ + d.method_10165());
            if (s != null && this.free(sl, s)) {
               return s;
            }
         }

         return null;
      }
   }

   private class_2338 columnFloor(class_3218 sl, int x, int z) {
      for (int y = this.chainTopY; y >= this.chainTopY - 8; y--) {
         class_2338 c = new class_2338(x, y, z);
         class_2680 st = sl.method_8320(c);
         if (st.method_27852(class_2246.field_23152)) {
            return c;
         }

         if (!st.method_45474()) {
            return null;
         }

         class_2338 below = c.method_10074();
         if (sl.method_8320(below).method_26206(sl, below, class_2350.field_11036)) {
            return c;
         }
      }

      return null;
   }

   private boolean free(class_3218 sl, class_2338 c) {
      return sl.method_18467(class_1309.class, new class_238(c)).isEmpty();
   }

   private void walkToward(class_243 p) {
      double dx = p.field_1352 - this.bot.method_23317();
      double dz = p.field_1350 - this.bot.method_23321();
      float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
      this.bot.method_36456(BotMath.smoothBodyYaw(this.bot.method_36454(), yaw));
      this.bot.field_6241 = yaw;
      BotCommands.moveForward(this.server, this.bot.method_5820());
      this.bot.method_5728(true);
   }

   private AnchorPvpController.Step stepRound(class_3218 sl, class_2338 cell) {
      if (CrystalSkill.fumble(this.bot)) {
         return AnchorPvpController.Step.BUSY;
      } else if (this.roundCell != null) {
         if (!sl.method_8320(this.roundCell).method_27852(class_2246.field_23152)) {
            this.roundCell = null;
            return AnchorPvpController.Step.FAIL;
         } else if (!this.roundCharged) {
            if (CrystalSkill.anchorDud(this.bot)) {
               this.roundCharged = true;
               return AnchorPvpController.Step.BUSY;
            } else if (!this.use(sl, class_1802.field_8801, this.roundCell, class_2350.field_11036, class_243.method_24953(this.roundCell))) {
               this.roundCell = null;
               return AnchorPvpController.Step.FAIL;
            } else {
               this.roundCharged = true;
               return AnchorPvpController.Step.BUSY;
            }
         } else {
            int totem = this.findInInventory(class_1802.field_8288);
            this.select(totem >= 0 ? totem : this.nonGlowstoneSlot());
            class_243 hit = class_243.method_24953(this.roundCell);
            this.lookAt(hit);
            this.bot
               .field_13974
               .method_14262(this.bot, sl, this.bot.method_6047(), class_1268.field_5808, new class_3965(hit, class_2350.field_11036, this.roundCell, false));
            McCompat.swing(this.bot, class_1268.field_5808);
            this.roundCell = null;
            this.lastRoundTick = this.sessionTick;
            this.lastDetonate = this.bot.field_6012;
            return AnchorPvpController.Step.DONE;
         }
      } else if (sl.method_8320(cell).method_27852(class_2246.field_23152)
         || this.use(
               sl,
               class_1802.field_23141,
               cell.method_10074(),
               class_2350.field_11036,
               new class_243(cell.method_10263() + 0.5, cell.method_10264(), cell.method_10260() + 0.5)
            )
            && sl.method_8320(cell).method_27852(class_2246.field_23152)) {
         this.roundCell = cell;
         this.roundCharged = false;
         return AnchorPvpController.Step.BUSY;
      } else {
         return AnchorPvpController.Step.FAIL;
      }
   }

   private int roundGap() {
      return Math.max(1, this.getPlaceInterval(vexbot.EffectiveSettings.of(this.bot.method_5820()).difficultyParams()));
   }

   private boolean use(class_3218 sl, class_1792 item, class_2338 on, class_2350 face, class_243 hit) {
      int slot = this.findInInventory(item);
      if (slot < 0) {
         return false;
      } else {
         this.select(slot);
         class_1799 stack = this.bot.method_31548().method_5438(this.bot.method_31548().method_67532());
         if (!stack.method_31574(item)) {
            return false;
         } else {
            this.lookAt(hit);
            this.bot.field_13974.method_14262(this.bot, sl, stack, class_1268.field_5808, new class_3965(hit, face, on, false));
            McCompat.swing(this.bot, class_1268.field_5808);
            return true;
         }
      }
   }

   private void select(int slot) {
      if (slot >= 9) {
         slot = this.ensureHotbar(slot);
      }

      InventoryUtils.select(this.bot.method_31548(), slot);
   }

   private int nonGlowstoneSlot() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 9; i++) {
         if (!inv.method_5438(i).method_31574(class_1802.field_8801)) {
            return i;
         }
      }

      return 0;
   }

   private int anchorCooldown() {
      return Math.max(1, new vexbot.EffectiveSettings(this.bot.method_5820()).difficultyParams().anchorCooldownTicks);
   }

   private class_2338 findPlaceBehindTarget(class_1309 target) {
      class_1937 level = this.bot.method_51469();
      class_243 targetPos = target.method_73189();
      class_243 look = target.method_5720();
      class_243 facing = new class_243(look.field_1352, 0.0, look.field_1350);
      if (facing.method_1027() < 1.0E-4) {
         return null;
      } else {
         facing = facing.method_1029();
         class_2338 best = null;
         double bestScore = 0.3;

         for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
               for (int dy = 0; dy >= -1; dy--) {
                  class_2338 at = class_2338.method_49637(targetPos.field_1352 + dx, targetPos.field_1351 + dy, targetPos.field_1350 + dz);
                  if (this.canPlaceAt(level, at) && !(this.bot.method_73189().method_1022(class_243.method_24953(at)) > 4.5)) {
                     class_243 flat = new class_243(at.method_10263() + 0.5 - targetPos.field_1352, 0.0, at.method_10260() + 0.5 - targetPos.field_1350);
                     if (!(flat.method_1027() < 0.25)) {
                        double score = -flat.method_1029().method_1026(facing);
                        if (!(score <= bestScore)) {
                           bestScore = score;
                           best = at;
                        }
                     }
                  }
               }
            }
         }

         return best;
      }
   }

   private class_2338 findPlacePosition(class_1309 target) {
      class_1937 level = this.bot.method_51469();
      class_243 targetPos = target.method_73189();
      if (target.method_6039()) {
         class_2338 behind = this.findPlaceBehindTarget(target);
         if (behind != null) {
            return behind;
         }
      }

      class_243 dir = targetPos.method_1020(this.bot.method_73189()).method_1029();

      for (double d = 2.0; d <= 4.0; d += 0.5) {
         class_243 cand = this.bot.method_73189().method_1019(dir.method_1021(d));
         class_2338 base = class_2338.method_49637(cand.field_1352, targetPos.field_1351, cand.field_1350);
         if (this.canPlaceAt(level, base)) {
            double distToBot = this.bot.method_73189().method_1022(class_243.method_24953(base));
            if (distToBot <= 4.5) {
               return base;
            }
         }

         base = class_2338.method_49637(cand.field_1352, targetPos.field_1351 - 1.0, cand.field_1350);
         if (this.canPlaceAt(level, base)) {
            double distToBot = this.bot.method_73189().method_1022(class_243.method_24953(base));
            if (distToBot <= 4.5) {
               return base;
            }
         }
      }

      for (int dx = -1; dx <= 1; dx++) {
         for (int dz = -1; dz <= 1; dz++) {
            class_2338 check = class_2338.method_49637(targetPos.field_1352 + dx, targetPos.field_1351, targetPos.field_1350 + dz);
            if (this.canPlaceAt(level, check)) {
               double distToBot = this.bot.method_73189().method_1022(class_243.method_24953(check));
               if (distToBot <= 4.5) {
                  return check;
               }
            }
         }
      }

      return null;
   }

   private class_2338 findSpamPlacePosition(class_1309 target) {
      class_1937 level = this.bot.method_51469();
      class_243 tp = target.method_73189();
      class_2338 above = class_2338.method_49637(tp.field_1352, tp.field_1351 + 2.0, tp.field_1350);
      if (this.canPlaceAt(level, above) && this.bot.method_73189().method_1022(class_243.method_24953(above)) <= 4.5) {
         return above;
      } else {
         class_243 toBot = this.bot.method_73189().method_1020(tp).method_1029();

         for (double d = 1.0; d <= 3.0; d += 0.5) {
            class_243 cand = tp.method_1019(toBot.method_1021(d));
            class_2338 bp = class_2338.method_49637(cand.field_1352, tp.field_1351, cand.field_1350);
            if (this.canPlaceAt(level, bp) && this.bot.method_73189().method_1022(class_243.method_24953(bp)) <= 4.5) {
               return bp;
            }

            bp = class_2338.method_49637(cand.field_1352, tp.field_1351 - 1.0, cand.field_1350);
            if (this.canPlaceAt(level, bp) && this.bot.method_73189().method_1022(class_243.method_24953(bp)) <= 4.5) {
               return bp;
            }
         }

         return this.findPlacePosition(target);
      }
   }

   private int countInInventory(class_1792 item) {
      int count = 0;
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 36; i++) {
         class_1799 s = inv.method_5438(i);
         if (s.method_31574(item)) {
            count += s.method_7947();
         }
      }

      return count;
   }

   private boolean canPlaceAt(class_1937 level, class_2338 pos) {
      if (!PlacementRaycasts.canSeePlacement(this.bot, pos)) {
         return false;
      } else if (!level.method_8320(pos).method_26215()) {
         return false;
      } else if (!level.method_8320(pos.method_10074()).method_26206(level, pos.method_10074(), class_2350.field_11036)) {
         return false;
      } else {
         class_3218 var4 = this.bot.method_51469();
         return var4 instanceof class_3218 ? var4.method_18467(class_1309.class, new class_238(pos).method_1014(0.1)).isEmpty() : true;
      }
   }

   private void kbLaunch(class_1309 target) {
      EquipmentSync.syncNow(this.bot);
      this.bot.method_5728(true);
      this.bot.method_7324(target);
      McCompat.swing(this.bot, class_1268.field_5808);
   }

   private int getPlaceInterval(vexbot.DifficultyParams params) {
      return params.anchorIntervalTicks;
   }

   private void finish() {
      if (this.active) {
         InventoryUtils.select(this.bot.method_31548(), this.prevSlot);
      }

      if (this.active && this.mode == AnchorPvpController.Mode.CHAIN) {
         this.chainEnded = true;
      }

      this.active = false;
      this.cooldownLeft = this.anchorCooldown();
      this.lastRoundTick = -1000;
      this.roundsLeft = 0;
      this.mode = AnchorPvpController.Mode.SINGLE;
      this.chainWalkTicks = 0;
      this.roundCell = null;
      this.roundCharged = false;
   }

   private void aimAt(double x, double y, double z) {
      double dx = x - this.bot.method_33571().field_1352;
      double dy = y - this.bot.method_33571().field_1351;
      double dz = z - this.bot.method_33571().field_1350;
      double horiz = Math.sqrt(dx * dx + dz * dz);
      float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
      float pitch = (float)(-Math.toDegrees(Math.atan2(dy, horiz)));
      this.bot.method_36456(BotMath.smoothBodyYaw(this.bot.method_36454(), yaw));
      this.bot.method_36457(pitch);
      this.bot.field_6241 = yaw;
   }

   private int ensureHotbar(int slot) {
      return InventoryUtils.moveToHotbarSafe(this.bot.method_31548(), slot);
   }

   private int findInInventory(class_1792 item) {
      return InventoryWatcher.find(this.bot, item);
   }

   private void lookAt(class_243 pos) {
      double dx = pos.field_1352 - this.bot.method_33571().field_1352;
      double dy = pos.field_1351 - this.bot.method_33571().field_1351;
      double dz = pos.field_1350 - this.bot.method_33571().field_1350;
      double horiz = Math.sqrt(dx * dx + dz * dz);
      float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
      float pitch = (float)(-Math.toDegrees(Math.atan2(dy, horiz)));
      this.bot.method_36456(BotMath.smoothBodyYaw(this.bot.method_36454(), yaw));
      this.bot.method_36457(pitch);
      this.bot.field_6241 = yaw;
   }

   private static enum Mode {
      SINGLE,
      SPAM,
      CHAIN;
   }

   private static enum Step {
      BUSY,
      DONE,
      FAIL;
   }
}
