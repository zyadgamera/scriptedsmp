package vexbot.bot.ai;

import net.minecraft.class_1268;
import net.minecraft.class_1309;
import net.minecraft.class_1661;
import net.minecraft.class_1747;
import net.minecraft.class_1799;
import net.minecraft.class_2246;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_2343;
import net.minecraft.class_2346;
import net.minecraft.class_2350;
import net.minecraft.class_243;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3965;
import net.minecraft.server.MinecraftServer;
import vexbot.compat.McCompat;
import vexbot.util.BotCommands;
import vexbot.util.InventoryUtils;

public final class ScaffoldController {
   private static final double TOWER_MIN_DY = 4.0;
   private static final double GOTO_BRIDGE_DONE = 1.2;
   private static final double GOTO_TOWER_MIN_DY = 1.5;
   private boolean goto_;
   private static final double LAUNCH_VY = 0.7;
   private static final double START_MAX_HORIZ = 8.0;
   private static final double DONE_DY = 0.5;
   private static final double BRIDGE_DONE_HORIZ = 3.0;
   private static final float GOD_PITCH = 73.0F;
   private static final float MOONWALK_PITCH = 70.0F;
   private static final float MOONWALK_YAW_OFF = 50.0F;
   private static final double EARLY_PLACE_FRAC = 0.55;
   private static final int GOD_RESET_EVERY = 8;
   private static final int MOONWALK_RESET_EVERY = 10;
   private int blocksSincePlaceReset = 0;
   private static final double EDGE_PLACE_FRAC = 0.45;
   private static final int STUCK_TICKS = 80;
   private static final int ABORT_COOLDOWN = 100;
   private final class_3222 bot;
   private final MinecraftServer server;
   private final String botName;
   private boolean active = false;
   private ScaffoldController.Mode mode = ScaffoldController.Mode.TOWER;
   private boolean targetLaunched = false;
   private class_2338 supportPos = null;
   private double bestY = Double.NEGATIVE_INFINITY;
   private double bestHoriz = Double.POSITIVE_INFINITY;
   private int ticksWithoutProgress = 0;
   private int placeCooldown = 0;
   private int cooldown = 0;

   private double towerMinDy() {
      return this.goto_ ? 1.5 : vexbot.EffectiveSettings.of(this.bot.method_5820()).buildUpMinHeight();
   }

   private double bridgeDone() {
      return this.goto_ ? 1.2 : 3.0;
   }

   public ScaffoldController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
      this.botName = bot.method_5820();
   }

   public boolean isActive() {
      return this.active;
   }

   public void reset() {
      if (this.active) {
         this.bot.method_5660(false);
         BotCommands.stopMoving(this.server, this.botName);
      }

      this.active = false;
      this.supportPos = null;
      this.bestY = Double.NEGATIVE_INFINITY;
      this.bestHoriz = Double.POSITIVE_INFINITY;
      this.ticksWithoutProgress = 0;
      this.placeCooldown = 0;
      this.targetLaunched = false;
   }

   public boolean tick(class_1309 target) {
      if (this.cooldown > 0) {
         this.cooldown--;
      }

      if (this.placeCooldown > 0) {
         this.placeCooldown--;
      }

      if (target != null && target.method_5805()) {
         if (target.method_18798().field_1351 > 0.7 && !target.method_6128()) {
            this.targetLaunched = true;
         }

         this.goto_ = false;
         if (target.method_23318() - this.bot.method_23318() < this.towerMinDy()) {
            this.targetLaunched = false;
         }

         return this.build(target.method_73189());
      } else {
         this.reset();
         return false;
      }
   }

   public boolean tickTo(class_243 spot) {
      if (this.cooldown > 0) {
         this.cooldown--;
      }

      if (this.placeCooldown > 0) {
         this.placeCooldown--;
      }

      this.targetLaunched = false;
      this.goto_ = true;
      return this.build(spot);
   }

   private boolean build(class_243 target) {
      double dy = target.field_1351 - this.bot.method_23318();
      double horiz = Math.hypot(target.field_1352 - this.bot.method_23317(), target.field_1350 - this.bot.method_23321());
      if (!this.active) {
         if (this.cooldown > 0 || this.findBlock() == null) {
            return false;
         }

         if (dy >= this.towerMinDy() && horiz <= 8.0 && !this.targetLaunched) {
            this.mode = ScaffoldController.Mode.TOWER;
         } else {
            if (!(dy >= -1.5)
               || !(dy < this.towerMinDy())
               || !(horiz > this.bridgeDone())
               || !(horiz <= 8.0)
               || !this.bot.method_24828()
               || !this.gapTowards(target)) {
               return false;
            }

            this.mode = ScaffoldController.Mode.BRIDGE;
         }

         this.active = true;
         this.supportPos = null;
         this.bestY = this.bot.method_23318();
         this.bestHoriz = horiz;
         this.ticksWithoutProgress = 0;
      }

      if (this.findBlock() != null && !(horiz > 14.0)) {
         if (this.mode == ScaffoldController.Mode.BRIDGE && dy >= this.towerMinDy()) {
            this.mode = ScaffoldController.Mode.TOWER;
            this.supportPos = null;
            this.bestY = this.bot.method_23318();
            this.ticksWithoutProgress = 0;
         } else if (this.mode == ScaffoldController.Mode.TOWER && dy <= 0.5 && this.bot.method_24828()) {
            if (horiz <= this.bridgeDone()) {
               this.reset();
               return false;
            }

            this.mode = ScaffoldController.Mode.BRIDGE;
            this.bot.method_5660(false);
            this.bestHoriz = horiz;
            this.ticksWithoutProgress = 0;
         }

         return this.mode == ScaffoldController.Mode.TOWER ? this.tickTower() : this.tickBridge(target, horiz);
      } else {
         this.abort();
         return false;
      }
   }

   private boolean tickTower() {
      ScaffoldController.BlockSlot blocks = this.findBlock();
      if (this.bot.method_23318() > this.bestY + 0.5) {
         this.bestY = this.bot.method_23318();
         this.ticksWithoutProgress = 0;
      } else if (++this.ticksWithoutProgress > 80) {
         this.abort();
         return false;
      }

      BotCommands.stopMoving(this.server, this.botName);
      BotCommands.setSprinting(this.server, this.botName, false);
      this.bot.method_36457(90.0F);
      this.bot.field_6241 = this.bot.method_36454();
      this.holdBlock(blocks);
      class_243 vel = this.bot.method_18798();
      this.bot.method_18800(vel.field_1352 * 0.4, vel.field_1351, vel.field_1350 * 0.4);
      if (this.bot.method_24828()) {
         this.supportPos = this.bot.method_24515().method_10074();
         BotCommands.jumpOnce(this.server, this.botName);
         return true;
      } else {
         if (this.supportPos != null && this.bot.method_23318() >= this.supportPos.method_10264() + 2.0) {
            class_2338 placePos = this.supportPos.method_10084();
            class_3218 level = this.bot.method_51469();
            if (level.method_8320(placePos).method_45474() && !level.method_8320(this.supportPos).method_26215()) {
               class_243 hitVec = class_243.method_24953(this.supportPos).method_1031(0.0, 0.5, 0.0);
               class_3965 hit = new class_3965(hitVec, class_2350.field_11036, this.supportPos, false);
               this.bot.field_13974.method_14262(this.bot, level, blocks.stack(this.bot), blocks.hand, hit);
               McCompat.swing(this.bot, blocks.hand);
               this.supportPos = null;
            }
         }

         return true;
      }
   }

   private boolean tickBridge(class_243 target, double horiz) {
      if (horiz <= this.bridgeDone()) {
         this.reset();
         return false;
      } else {
         ScaffoldController.BlockSlot blocks = this.findBlock();
         if (horiz < this.bestHoriz - 0.25) {
            this.bestHoriz = horiz;
            this.ticksWithoutProgress = 0;
         } else if (++this.ticksWithoutProgress > 80) {
            this.abort();
            return false;
         }

         double tx = target.field_1352 - this.bot.method_23317();
         double tz = target.field_1350 - this.bot.method_23321();
         vexbot.BotSettings.BridgeMode mode = vexbot.EffectiveSettings.of(this.botName).bridgeMode();
         float awayYaw = (float)Math.toDegrees(Math.atan2(tx, -tz));
         float towardYaw = awayYaw + 180.0F;
         this.holdBlock(blocks);
         switch (mode) {
            case GOD:
               this.bot.method_36456(towardYaw);
               this.bot.field_6241 = towardYaw;
               this.bot.method_36457(73.0F);
               BotCommands.setSprinting(this.server, this.botName, true);
               BotCommands.setMovement(this.server, this.botName, 0.9F, 0.0F);
               break;
            case MOONWALK:
               float sideYaw = towardYaw + 50.0F;
               this.bot.method_36456(sideYaw);
               this.bot.field_6241 = sideYaw;
               this.bot.method_36457(70.0F);
               BotCommands.setSprinting(this.server, this.botName, false);
               BotCommands.setMovement(this.server, this.botName, 0.55F, 0.75F);
               break;
            default:
               this.bot.method_36456(awayYaw);
               this.bot.field_6241 = awayYaw;
               this.bot.method_36457(76.0F);
               BotCommands.setSprinting(this.server, this.botName, false);
               BotCommands.setMovement(this.server, this.botName, -0.8F, 0.0F);
         }

         if (!this.bot.method_24828()) {
            return true;
         } else {
            class_2338 support = this.bot.method_23312();
            class_3218 level = this.bot.method_51469();
            if (level.method_8320(support).method_26215()) {
               return true;
            } else {
               class_2350 step = Math.abs(tx) >= Math.abs(tz)
                  ? (tx > 0.0 ? class_2350.field_11034 : class_2350.field_11039)
                  : (tz > 0.0 ? class_2350.field_11035 : class_2350.field_11043);
               class_2338 next = support.method_10093(step);
               if (level.method_8320(next).method_45474()) {
                  boolean crouchBridge = mode == vexbot.BotSettings.BridgeMode.NINJA;
                  this.bot.method_5660(crouchBridge);

                  double toEdge = switch (step) {
                     case field_11043 -> this.bot.method_23321() - support.method_10260();
                     case field_11035 -> support.method_10260() + 1 - this.bot.method_23321();
                     case field_11039 -> this.bot.method_23317() - support.method_10263();
                     default -> support.method_10263() + 1 - this.bot.method_23317();
                  };
                  double placeFrac = crouchBridge ? 0.45 : 0.55;
                  if (toEdge <= placeFrac && this.placeCooldown == 0) {
                     class_243 hitVec = class_243.method_24953(support).method_1031(step.method_10148() * 0.5, 0.0, step.method_10165() * 0.5);
                     class_3965 hit = new class_3965(hitVec, step, support, false);
                     this.bot.field_13974.method_14262(this.bot, level, blocks.stack(this.bot), blocks.hand, hit);
                     McCompat.swing(this.bot, blocks.hand);
                     this.placeCooldown = crouchBridge ? 3 : 2;
                     int resetEvery = mode == vexbot.BotSettings.BridgeMode.GOD ? 8 : (mode == vexbot.BotSettings.BridgeMode.MOONWALK ? 10 : 0);
                     if (resetEvery > 0 && ++this.blocksSincePlaceReset >= resetEvery) {
                        this.blocksSincePlaceReset = 0;
                        if (this.bot.method_24828()) {
                           BotCommands.jumpOnce(this.server, this.botName);
                        }
                     }
                  }
               } else {
                  this.bot.method_5660(false);
               }

               return true;
            }
         }
      }
   }

   private boolean gapTowards(class_243 target) {
      double tx = target.field_1352 - this.bot.method_23317();
      double tz = target.field_1350 - this.bot.method_23321();
      class_2350 step = Math.abs(tx) >= Math.abs(tz)
         ? (tx > 0.0 ? class_2350.field_11034 : class_2350.field_11039)
         : (tz > 0.0 ? class_2350.field_11035 : class_2350.field_11043);
      class_2338 next = this.bot.method_23312().method_10093(step);
      class_3218 level = this.bot.method_51469();
      return level.method_8320(next).method_45474() && level.method_8320(next.method_10074()).method_45474();
   }

   private void abort() {
      this.blocksSincePlaceReset = 0;
      this.reset();
      this.cooldown = 100;
   }

   private ScaffoldController.BlockSlot findBlock() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 36; i++) {
         if (isPillarBlock(inv.method_5438(i))) {
            return new ScaffoldController.BlockSlot(i, class_1268.field_5808);
         }
      }

      return isPillarBlock(this.bot.method_6079()) ? new ScaffoldController.BlockSlot(40, class_1268.field_5810) : null;
   }

   static boolean isPillarBlock(class_1799 stack) {
      if (!stack.method_7960() && stack.method_7909() instanceof class_1747 bi) {
         class_2248 block = bi.method_7711();
         if (block instanceof class_2343) {
            return false;
         } else if (block instanceof class_2346) {
            return false;
         } else {
            return block != class_2246.field_10029
                  && block != class_2246.field_10092
                  && block != class_2246.field_10375
                  && block != class_2246.field_10030
                  && block != class_2246.field_21211
               ? McCompat.blocksMotion(block.method_9564())
               : false;
         }
      } else {
         return false;
      }
   }

   private void holdBlock(ScaffoldController.BlockSlot blocks) {
      if (blocks.hand != class_1268.field_5810) {
         class_1661 inv = this.bot.method_31548();
         int slot = InventoryUtils.moveToHotbarSafe(inv, blocks.slot);
         InventoryUtils.select(inv, slot);
      }
   }

   private record BlockSlot(int slot, class_1268 hand) {
      class_1799 stack(class_3222 bot) {
         return this.hand == class_1268.field_5810 ? bot.method_6079() : bot.method_6047();
      }
   }

   private static enum Mode {
      TOWER,
      BRIDGE;
   }
}
