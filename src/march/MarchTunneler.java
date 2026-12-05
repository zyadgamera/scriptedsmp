package vexbot.march;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1937;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.util.BotCommands;
import vexbot.util.InventoryUtils;

final class MarchTunneler {
   private static final double DIAGONAL_RATIO = 0.4;
   private static final int BLOCKED_TRIGGER_TICKS = 20;
   private static final double PROGRESS_EPS = 0.35;
   private static final int PER_BLOCK_TIMEOUT = 200;
   private static final int WALK_TICKS = 10;
   private static final int STUCK_TICKS = 400;
   private static final int REPLAN_COOLDOWN = 40;
   private static final int ABORT_COOLDOWN = 100;
   private final class_3222 bot;
   private final MinecraftServer server;
   private final String botName;
   private boolean active = false;
   private MarchTunneler.Mode mode = MarchTunneler.Mode.MINING;
   private final ArrayDeque<class_2338> cells = new ArrayDeque<>();
   private final Set<class_2338> required = new HashSet<>();
   private boolean stepUp = false;
   private int cellTicks = 0;
   private int walkTicks = 0;
   private int blockedTicks = 0;
   private int cooldown = 0;
   private int noProgress = 0;
   private double lastDist = Double.POSITIVE_INFINITY;
   private double bestApproach = Double.POSITIVE_INFINITY;
   private double bestDist = Double.POSITIVE_INFINITY;
   private static final float HAND_MINABLE_HARDNESS = 1.0F;

   MarchTunneler(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
      this.botName = bot.method_5820();
   }

   boolean isActive() {
      return this.active;
   }

   boolean isFor(class_3222 p) {
      return this.bot == p;
   }

   void reset() {
      if (this.active) {
         BotCommands.stopMining(this.server, this.botName);
         BotCommands.stopMoving(this.server, this.botName);
      }

      this.active = false;
      this.cells.clear();
      this.required.clear();
      this.cellTicks = this.walkTicks = this.blockedTicks = this.noProgress = 0;
      this.lastDist = this.bestDist = this.bestApproach = Double.POSITIVE_INFINITY;
   }

   boolean tick(class_243 dest, double destDist) {
      if (this.cooldown > 0) {
         this.cooldown--;
      }

      double digDist = this.bot.method_73189().method_1022(dest);
      if (!this.active) {
         if (destDist < this.bestApproach - 0.35) {
            this.bestApproach = destDist;
            this.blockedTicks = 0;
         } else if (this.bot.method_24828()) {
            this.blockedTicks++;
         }

         this.lastDist = destDist;
         if (this.cooldown > 0 || this.blockedTicks < 20) {
            return false;
         }

         if (!this.planStep(dest)) {
            this.blockedTicks = 0;
            return false;
         }

         this.active = true;
         this.mode = MarchTunneler.Mode.MINING;
         this.bestDist = digDist;
         this.noProgress = 0;
      }

      if (digDist < this.bestDist - 0.5) {
         this.bestDist = digDist;
         this.noProgress = 0;
      } else if (++this.noProgress > 400) {
         this.abort();
         return false;
      }

      return this.mode == MarchTunneler.Mode.MINING ? this.tickMining(dest) : this.tickWalking(dest);
   }

   private boolean tickMining(class_243 dest) {
      class_1937 level;
      for (level = this.bot.method_51469(); !this.cells.isEmpty() && !this.needsMining(level, this.cells.peekFirst()); this.cellTicks = 0) {
         this.cells.pollFirst();
      }

      if (this.cells.isEmpty()) {
         BotCommands.stopMining(this.server, this.botName);
         this.mode = MarchTunneler.Mode.WALKING;
         this.walkTicks = 0;
         return true;
      } else {
         class_2338 cell = this.cells.peekFirst();
         class_2680 state = level.method_8320(cell);
         if (state.method_26214(level, cell) < 0.0F) {
            this.abort();
            return false;
         } else if (!this.canBreak(level, cell)) {
            this.abort();
            return false;
         } else {
            BotCommands.stopMoving(this.server, this.botName);
            this.bot.method_5728(false);
            class_1661 inv = this.bot.method_31548();
            int toolSlot = this.bestToolSlot(state);
            if (toolSlot >= 0) {
               InventoryUtils.select(inv, InventoryUtils.moveToHotbarSafe(inv, toolSlot));
            }

            this.faceBlock(cell);
            BotCommands.mineContinuous(this.server, this.botName);
            if (++this.cellTicks > 200) {
               this.abort();
               return false;
            } else {
               return true;
            }
         }
      }
   }

   private boolean tickWalking(class_243 dest) {
      this.faceGoal(dest);
      BotCommands.setMovement(this.server, this.botName, 1.0F, 0.0F);
      if (this.stepUp && this.bot.method_24828()) {
         BotCommands.jumpOnce(this.server, this.botName);
      }

      if (++this.walkTicks >= 10) {
         BotCommands.stopMoving(this.server, this.botName);
         if (!this.planStep(dest)) {
            this.reset();
            this.cooldown = 40;
            return false;
         }

         this.mode = MarchTunneler.Mode.MINING;
      }

      return true;
   }

   private boolean planStep(class_243 dest) {
      class_1937 level = this.bot.method_51469();
      class_2338 feet = this.bot.method_24515();
      double dx = dest.field_1352 - this.bot.method_23317();
      double dz = dest.field_1350 - this.bot.method_23321();
      double dy = dest.field_1351 - this.bot.method_23318();
      this.stepUp = dy > 1.5;
      boolean stepDown = dy < -0.9;
      class_2350 major = Math.abs(dx) >= Math.abs(dz)
         ? (dx > 0.0 ? class_2350.field_11034 : class_2350.field_11039)
         : (dz > 0.0 ? class_2350.field_11035 : class_2350.field_11043);
      class_2350 minor = Math.abs(dx) >= Math.abs(dz)
         ? (dz > 0.0 ? class_2350.field_11035 : class_2350.field_11043)
         : (dx > 0.0 ? class_2350.field_11034 : class_2350.field_11039);
      double major0 = Math.max(Math.abs(dx), Math.abs(dz));
      double minor0 = Math.min(Math.abs(dx), Math.abs(dz));
      boolean diagonal = major0 > 0.001 && minor0 / major0 >= 0.4;
      class_2338 ahead = diagonal ? feet.method_10093(major).method_10093(minor) : feet.method_10093(major);
      class_2350 wide = diagonal ? major.method_10153() : minor;
      this.cells.clear();
      this.required.clear();
      if (this.stepUp) {
         this.addRequired(level, feet.method_10086(2));
         this.addRequired(level, ahead.method_10086(1));
         this.addRequired(level, ahead.method_10086(2));
         this.addOptional(level, ahead.method_10093(wide).method_10086(1));
         this.addOptional(level, ahead.method_10093(wide).method_10086(2));
      } else if (stepDown) {
         this.addRequired(level, ahead.method_10086(1));
         this.addRequired(level, ahead);
         this.addRequired(level, ahead.method_10074());
         this.addOptional(level, ahead.method_10093(wide));
         this.addOptional(level, ahead.method_10093(wide).method_10086(1));
         this.addOptional(level, ahead.method_10093(wide).method_10074());
      } else {
         this.addRequired(level, ahead.method_10086(1));
         this.addRequired(level, ahead);
         this.addOptional(level, ahead.method_10093(wide));
         this.addOptional(level, ahead.method_10093(wide).method_10086(1));
      }

      boolean sinkStraight = stepDown && (major0 < 3.0 || Math.abs(dy) > major0);
      if (sinkStraight) {
         this.cells.clear();
         this.required.clear();
         this.addRequired(level, feet.method_10074());
         this.addOptional(level, feet.method_10074().method_10093(major));
      }

      if (diagonal && !sinkStraight) {
         this.addRequired(level, feet.method_10093(major));
         this.addRequired(level, feet.method_10093(major).method_10086(1));
         this.addRequired(level, feet.method_10093(minor));
         this.addRequired(level, feet.method_10093(minor).method_10086(1));
      }

      this.cellTicks = 0;
      if (this.cells.isEmpty()) {
         return false;
      } else {
         this.cells.removeIf(cx -> !this.required.contains(cx) && !this.canMine(level, cx));

         for (class_2338 c : this.required) {
            if (!this.canMine(level, c)) {
               return false;
            }
         }

         return !this.cells.isEmpty();
      }
   }

   private boolean canMine(class_1937 level, class_2338 p) {
      return this.canBreak(level, p);
   }

   private void addRequired(class_1937 level, class_2338 p) {
      if (this.needsMining(level, p)) {
         this.cells.addLast(p);
         this.required.add(p);
      }
   }

   private void addOptional(class_1937 level, class_2338 p) {
      if (this.needsMining(level, p)) {
         this.cells.addLast(p);
      }
   }

   private boolean needsMining(class_1937 level, class_2338 p) {
      class_2680 s = level.method_8320(p);
      return !s.method_26215() && !s.method_26220(level, p).method_1110();
   }

   private boolean canBreak(class_1937 level, class_2338 p) {
      class_2680 st = level.method_8320(p);
      float hardness = st.method_26214(level, p);
      if (hardness < 0.0F) {
         return false;
      } else {
         return this.bestToolSlot(st) >= 0 ? true : hardness <= 1.0F;
      }
   }

   private int bestToolSlot(class_2680 state) {
      class_1661 inv = this.bot.method_31548();
      int best = -1;
      float bestSpeed = 1.0F;

      for (int i = 0; i < 36; i++) {
         class_1799 st = inv.method_5438(i);
         if (!st.method_7960()) {
            float sp = st.method_7924(state);
            if (sp > bestSpeed) {
               bestSpeed = sp;
               best = i;
            }
         }
      }

      return best;
   }

   private void abort() {
      this.reset();
      this.cooldown = 100;
   }

   private void faceBlock(class_2338 p) {
      class_243 c = class_243.method_24953(p);
      double dx = c.field_1352 - this.bot.method_33571().field_1352;
      double dy = c.field_1351 - this.bot.method_23320();
      double dz = c.field_1350 - this.bot.method_33571().field_1350;
      double horiz = Math.sqrt(dx * dx + dz * dz);
      this.bot.method_36456((float)Math.toDegrees(Math.atan2(-dx, dz)));
      this.bot.method_36457((float)(-Math.toDegrees(Math.atan2(dy, Math.max(horiz, 0.001)))));
      this.bot.field_6241 = this.bot.method_36454();
   }

   private void faceGoal(class_243 dest) {
      double dx = dest.field_1352 - this.bot.method_23317();
      double dz = dest.field_1350 - this.bot.method_23321();
      float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
      this.bot.method_36456(yaw);
      this.bot.field_6241 = yaw;
      this.bot.method_36457(0.0F);
   }

   private static enum Mode {
      MINING,
      WALKING;
   }
}
