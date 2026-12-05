package vexbot.bot.ai;

import java.util.ArrayDeque;
import net.minecraft.class_1309;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1937;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_3222;
import net.minecraft.class_3486;
import net.minecraft.server.MinecraftServer;
import vexbot.util.BotCommands;
import vexbot.util.BrainLanes;
import vexbot.util.InventoryUtils;

public final class TunnelController {
   private static final double MAX_DIST = 14.0;
   private static final int BLOCKED_TRIGGER_TICKS = 30;
   private static final int PER_BLOCK_TIMEOUT = 100;
   private static final int STUCK_TICKS = 140;
   private static final int WALK_TICKS = 10;
   private static final int ABORT_COOLDOWN = 120;
   private static final double MELEE_REACH = 3.5;
   private final class_3222 bot;
   private final MinecraftServer server;
   private final String botName;
   private boolean active = false;
   private TunnelController.Mode mode = TunnelController.Mode.MINING;
   private final ArrayDeque<class_2338> cells = new ArrayDeque<>();
   private boolean stepUp = false;
   private int cellTicks = 0;
   private int walkTicks = 0;
   private int blockedTicks = 0;
   private final BrainLanes.Slot sightSlot = new BrainLanes.Slot();
   private boolean sightBlocked;
   private double bestDist = Double.POSITIVE_INFINITY;
   private int noProgress = 0;
   private int cooldown = 0;
   private static final int STUCK_TICKS_FOR_PEARL = 16;
   private double bestTriggerDist = Double.POSITIVE_INFINITY;

   public TunnelController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
      this.botName = bot.method_5820();
   }

   public boolean isActive() {
      return this.active;
   }

   public boolean stuck() {
      return !this.active && this.blockedTicks >= 16;
   }

   public void reset() {
      if (this.active) {
         BotCommands.stopMining(this.server, this.botName);
         BotCommands.stopMoving(this.server, this.botName);
      }

      this.active = false;
      this.cells.clear();
      this.cellTicks = 0;
      this.walkTicks = 0;
      this.blockedTicks = 0;
      this.bestDist = Double.POSITIVE_INFINITY;
      this.noProgress = 0;
   }

   public boolean tick(class_1309 target, double dist) {
      if (this.cooldown > 0) {
         this.cooldown--;
      }

      if (target != null && target.method_5805()) {
         if (!this.active) {
            boolean below = target.method_23318() - this.bot.method_23318() < -1.5 && this.horizontal(target) <= 3.0 && dist > 3.5;
            if (dist <= 14.0 && !below && this.sightSlot.due(this.bot, 4)) {
               this.sightBlocked = !this.bot.method_6057(target);
            }

            boolean walled = dist <= 14.0 && (below || this.sightBlocked);
            if (walled && dist > this.bestTriggerDist - 0.25) {
               this.blockedTicks++;
            } else {
               this.blockedTicks = 0;
               this.bestTriggerDist = dist;
            }

            if (!walled) {
               this.bestTriggerDist = Double.POSITIVE_INFINITY;
            }

            if (this.cooldown > 0 || this.blockedTicks < 30) {
               return false;
            }

            if (!this.bot.method_24828()) {
               return false;
            }

            if (!this.planStep(target)) {
               this.blockedTicks = 0;
               return false;
            }

            this.active = true;
            this.mode = TunnelController.Mode.MINING;
            this.bestDist = dist;
            this.noProgress = 0;
         }

         if (this.bot.method_6057(target) && dist <= 4.0 && (dist <= 3.5 || target.method_23318() - this.bot.method_23318() >= -1.5)) {
            this.reset();
            return false;
         } else if (dist > 20.0) {
            this.abort();
            return false;
         } else {
            if (dist < this.bestDist - 0.3) {
               this.bestDist = dist;
               this.noProgress = 0;
            } else if (++this.noProgress > 140) {
               this.abort();
               return false;
            }

            return this.mode == TunnelController.Mode.MINING ? this.tickMining(target) : this.tickWalking(target);
         }
      } else {
         this.reset();
         return false;
      }
   }

   private boolean tickMining(class_1309 target) {
      class_1937 level;
      for (level = this.bot.method_51469(); !this.cells.isEmpty() && !this.needsMining(level, this.cells.peekFirst()); this.cellTicks = 0) {
         this.cells.pollFirst();
      }

      if (this.cells.isEmpty()) {
         BotCommands.stopMining(this.server, this.botName);
         this.mode = TunnelController.Mode.WALKING;
         this.walkTicks = 0;
         return true;
      } else {
         class_2338 cell = this.cells.peekFirst();
         class_2680 state = level.method_8320(cell);
         if (state.method_26214(level, cell) < 0.0F) {
            this.abort();
            return false;
         } else {
            int toolSlot = this.bestToolSlot(state);
            if (toolSlot < 0) {
               this.abort();
               return false;
            } else {
               BotCommands.stopMoving(this.server, this.botName);
               this.bot.method_5728(false);
               class_1661 inv = this.bot.method_31548();
               InventoryUtils.select(inv, InventoryUtils.moveToHotbarSafe(inv, toolSlot));
               this.faceBlock(cell);
               BotCommands.mineContinuous(this.server, this.botName);
               if (++this.cellTicks > 100) {
                  this.abort();
                  return false;
               } else {
                  return true;
               }
            }
         }
      }
   }

   private boolean tickWalking(class_1309 target) {
      this.faceStepDirection(target);
      BotCommands.setMovement(this.server, this.botName, 1.0F, 0.0F);
      if (this.stepUp && this.bot.method_24828()) {
         BotCommands.jumpOnce(this.server, this.botName);
      }

      if (++this.walkTicks >= 10) {
         BotCommands.stopMoving(this.server, this.botName);
         if (!this.planStep(target)) {
            if (this.bot.method_6057(target)) {
               this.reset();
               return false;
            }

            this.abort();
            return false;
         }

         this.mode = TunnelController.Mode.MINING;
      }

      return true;
   }

   private boolean planStep(class_1309 target) {
      class_1937 level = this.bot.method_51469();
      class_2338 feet = this.bot.method_24515();
      double tx = target.method_23317() - this.bot.method_23317();
      double tz = target.method_23321() - this.bot.method_23321();
      double dy = target.method_23318() - this.bot.method_23318();
      class_2350 dir = Math.abs(tx) >= Math.abs(tz)
         ? (tx > 0.0 ? class_2350.field_11034 : class_2350.field_11039)
         : (tz > 0.0 ? class_2350.field_11035 : class_2350.field_11043);
      boolean up = dy > 1.5;
      boolean down = dy < -1.5;
      this.stepUp = up;
      this.cells.clear();
      if (up) {
         this.addIfMinable(level, feet.method_10086(2));
         this.addIfMinable(level, feet.method_10093(dir).method_10086(1));
         this.addIfMinable(level, feet.method_10093(dir).method_10086(2));
      } else if (down) {
         boolean straight = this.horizontal(target) < 1.5;
         class_2338 drop = straight ? feet.method_10074() : feet.method_10093(dir).method_10074();
         if (lavaAt(level, drop) || lavaAt(level, drop.method_10074())) {
            return false;
         }

         if (!straight) {
            this.addIfMinable(level, feet.method_10093(dir).method_10086(1));
            this.addIfMinable(level, feet.method_10093(dir));
         }

         this.addIfMinable(level, drop);
      } else {
         this.addIfMinable(level, feet.method_10093(dir).method_10086(1));
         this.addIfMinable(level, feet.method_10093(dir));
      }

      this.cellTicks = 0;
      if (this.cells.isEmpty()) {
         return false;
      } else {
         for (class_2338 c : this.cells) {
            class_2680 s = level.method_8320(c);
            if (s.method_26214(level, c) < 0.0F) {
               return false;
            }

            if (this.bestToolSlot(s) < 0) {
               return false;
            }
         }

         return true;
      }
   }

   private double horizontal(class_1309 target) {
      double dx = target.method_23317() - this.bot.method_23317();
      double dz = target.method_23321() - this.bot.method_23321();
      return Math.sqrt(dx * dx + dz * dz);
   }

   private static boolean lavaAt(class_1937 level, class_2338 p) {
      return level.method_8316(p).method_15767(class_3486.field_15518);
   }

   private void addIfMinable(class_1937 level, class_2338 p) {
      if (this.needsMining(level, p)) {
         this.cells.addLast(p);
      }
   }

   private boolean needsMining(class_1937 level, class_2338 p) {
      class_2680 s = level.method_8320(p);
      return !s.method_26215() && !s.method_26220(level, p).method_1110();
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
      this.cooldown = 120;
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

   private void faceStepDirection(class_1309 target) {
      double dx = target.method_23317() - this.bot.method_23317();
      double dz = target.method_23321() - this.bot.method_23321();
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
