package vexbot.bot.ai;

import net.minecraft.class_1309;
import net.minecraft.class_1542;
import net.minecraft.class_1661;
import net.minecraft.class_1747;
import net.minecraft.class_1799;
import net.minecraft.class_2338;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_2480;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3489;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vexbot.bot.InventoryWatcher;
import vexbot.team.TeamManager;
import vexbot.util.BotCommands;
import vexbot.util.InventoryUtils;
import vexbot.util.VexLog;

public final class ShulkerRaidController {
   private static final Logger LOGGER = LoggerFactory.getLogger("VexBot-ShulkerRaid");
   private static final double NEAR_TARGET = 8.0;
   private static final double MAX_TRAVEL = 24.0;
   private static final double REACH = 4.0;
   private static final float MIN_HEALTH = 12.0F;
   private static final int SCAN_EVERY = 20;
   private static final int APPROACH_TIMEOUT = 100;
   private static final int MINE_TIMEOUT = 200;
   private static final int COLLECT_TICKS = 40;
   private static final double DROP_FALL_REACH = 8.0;
   private static final int COOLDOWN_TICKS = 200;
   private final class_3222 bot;
   private final MinecraftServer server;
   private final String botName;
   private final PathFollower path;
   private ShulkerRaidController.Phase phase = ShulkerRaidController.Phase.IDLE;
   private int phaseTick = 0;
   private int scanTick = 0;
   private int cooldown = 0;
   private class_2338 boxPos = null;
   private int slotBefore = -1;

   public ShulkerRaidController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
      this.botName = bot.method_5820();
      this.path = new PathFollower(bot, server);
   }

   public boolean isExecuting() {
      return this.phase != ShulkerRaidController.Phase.IDLE;
   }

   public boolean tick(class_1309 target) {
      if (this.cooldown > 0) {
         this.cooldown--;
      }

      if (this.phase != ShulkerRaidController.Phase.IDLE) {
         return this.tickRaid();
      } else if (this.cooldown > 0) {
         return false;
      } else if (target == null || !target.method_5805()) {
         return false;
      } else if (!vexbot.EffectiveSettings.of(this.botName).shulkerSteal()) {
         return false;
      } else if (this.bot.method_6032() < 12.0F) {
         return false;
      } else if (this.findPickaxe() < 0) {
         return false;
      } else if (++this.scanTick < 20) {
         return false;
      } else {
         this.scanTick = 0;
         class_2338 found = this.findEnemyShulker(target);
         if (found == null) {
            return false;
         } else {
            this.boxPos = found;
            this.phase = ShulkerRaidController.Phase.APPROACH;
            this.phaseTick = 0;
            this.slotBefore = InventoryUtils.selected(this.bot.method_31548());
            VexLog.detail(LOGGER, "[ShulkerRaid] {} going for {}'s shulker at {}", this.botName, target.method_5477().getString(), this.boxPos);
            return true;
         }
      }
   }

   public void reset() {
      if (this.phase != ShulkerRaidController.Phase.IDLE) {
         BotCommands.stopMining(this.server, this.botName);
         this.restoreSlot();
         this.path.reset();
      }

      this.phase = ShulkerRaidController.Phase.IDLE;
      this.phaseTick = 0;
      this.boxPos = null;
   }

   private boolean tickRaid() {
      this.phaseTick++;
      if (this.phase != ShulkerRaidController.Phase.COLLECT && !this.isShulkerAt(this.boxPos)) {
         VexLog.detail(LOGGER, "[ShulkerRaid] {} lost the box (owner recovered it)", this.botName);
         this.finish();
         return false;
      } else {
         switch (this.phase) {
            case APPROACH:
               if (this.phaseTick > 100) {
                  this.finish();
                  return false;
               }

               double dist = Math.sqrt(this.bot.method_5707(class_243.method_24953(this.boxPos)));
               if (dist <= 4.0) {
                  this.beginMining();
                  this.phase = ShulkerRaidController.Phase.MINE;
                  this.phaseTick = 0;
               } else {
                  this.path.chase(class_243.method_24953(this.boxPos));
               }
               break;
            case MINE:
               if (this.phaseTick > 200) {
                  this.finish();
                  return false;
               }

               this.lookAtBox();
               if (!this.isShulkerAt(this.boxPos)) {
                  BotCommands.stopMining(this.server, this.botName);
                  this.phase = ShulkerRaidController.Phase.COLLECT;
                  this.phaseTick = 0;
               }
               break;
            case COLLECT:
               if (this.collectDrop()) {
                  this.finish();
                  return false;
               }

               if (this.phaseTick >= 40) {
                  this.finish();
                  return false;
               }
               break;
            default:
               this.finish();
               return false;
         }

         return true;
      }
   }

   private void beginMining() {
      class_1661 inv = this.bot.method_31548();
      int pick = this.findPickaxe();
      if (pick >= 0) {
         pick = InventoryUtils.moveToHotbarSafe(inv, pick);
         InventoryUtils.select(inv, pick);
      }

      this.path.reset();
      BotCommands.stopMoving(this.server, this.botName);
      this.lookAtBox();
      BotCommands.mineContinuous(this.server, this.botName);
   }

   private boolean collectDrop() {
      if (this.boxPos != null) {
         class_3218 area = this.bot.method_51469();
         if (area instanceof class_3218) {
            class_238 var8 = new class_238(this.boxPos).method_1014(3.0).method_1012(0.0, -8.0, 0.0);
            boolean got = false;

            for (class_1542 ie : area.method_18467(class_1542.class, var8)) {
               class_1799 st = ie.method_6983();
               if (isShulkerBox(st)) {
                  class_1799 overflow = this.addToInventory(st.method_7972());
                  if (overflow.method_7960()) {
                     ie.method_31472();
                     got = true;
                     VexLog.brief(LOGGER, "[ShulkerRaid] {} stole the shulker", this.botName);
                  } else {
                     ie.method_6979(overflow);
                  }
               }
            }

            return got;
         }
      }

      return false;
   }

   private void finish() {
      BotCommands.stopMining(this.server, this.botName);
      this.restoreSlot();
      this.path.reset();
      this.phase = ShulkerRaidController.Phase.IDLE;
      this.phaseTick = 0;
      this.boxPos = null;
      this.cooldown = 200;
   }

   private class_2338 findEnemyShulker(class_1309 target) {
      class_3218 c = this.bot.method_51469();
      if (!(c instanceof class_3218)) {
         return null;
      } else {
         class_3218 sl = c;
         class_2338 var13 = target.method_24515();
         byte r = 8;
         class_2338 best = null;
         double bestDist = Double.MAX_VALUE;

         for (class_2338 p : class_2338.method_10097(var13.method_10069(-r, -3, -r), var13.method_10069(r, 3, r))) {
            if (sl.method_8320(p).method_26204() instanceof class_2480) {
               String owner = RestockController.placedBoxOwner(sl, p);
               if (owner == null || !owner.equals(this.botName) && !TeamManager.isAlliedWithBot(this.botName, owner)) {
                  double d = this.bot.method_5707(class_243.method_24953(p));
                  if (!(d > 576.0) && d < bestDist) {
                     bestDist = d;
                     best = p.method_10062();
                  }
               }
            }
         }

         return best;
      }
   }

   private boolean isShulkerAt(class_2338 pos) {
      return pos != null && this.bot.method_51469().method_8320(pos).method_26204() instanceof class_2480;
   }

   private static boolean isShulkerBox(class_1799 st) {
      return !st.method_7960() && st.method_7909() instanceof class_1747 bi && bi.method_7711() instanceof class_2480;
   }

   private int findPickaxe() {
      return InventoryWatcher.find(this.bot, class_3489.field_42614);
   }

   private void lookAtBox() {
      if (this.boxPos != null) {
         class_243 t = class_243.method_24953(this.boxPos);
         class_243 e = this.bot.method_33571();
         double dx = t.field_1352 - e.field_1352;
         double dy = t.field_1351 - e.field_1351;
         double dz = t.field_1350 - e.field_1350;
         double horiz = Math.sqrt(dx * dx + dz * dz);
         float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
         float pitch = (float)(-Math.toDegrees(Math.atan2(dy, horiz)));
         this.bot.method_36456(yaw);
         this.bot.method_36457(pitch);
         this.bot.field_6241 = yaw;
      }
   }

   private void restoreSlot() {
      if (this.slotBefore >= 0 && this.slotBefore < 9) {
         InventoryUtils.select(this.bot.method_31548(), this.slotBefore);
      }

      this.slotBefore = -1;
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
      APPROACH,
      MINE,
      COLLECT;
   }
}
