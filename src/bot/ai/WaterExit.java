package vexbot.bot.ai;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.class_1268;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1937;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_265;
import net.minecraft.class_2680;
import net.minecraft.class_3222;
import net.minecraft.class_3486;
import net.minecraft.class_3532;
import net.minecraft.class_3965;
import net.minecraft.class_2350.class_2351;
import net.minecraft.class_2350.class_2353;
import net.minecraft.server.MinecraftServer;
import vexbot.compat.McCompat;
import vexbot.util.BotCommands;
import vexbot.util.InventoryUtils;

final class WaterExit {
   private static final int SEARCH_RADIUS = 12;
   private static final double MAX_DETOUR = 8.0;
   static final double CLIMBABLE_LIP = 0.6;
   private static final int STUCK_TRIGGER = 10;
   private static final int EXIT_TIMEOUT = 300;
   private static final int DIG_TIMEOUT = 200;
   private static final float HAND_HARDNESS = 1.0F;
   private final class_3222 bot;
   private final MinecraftServer server;
   private final String botName;
   private class_243 exit;
   private int exitTicks;
   private class_2338 dig;
   private class_2338 digColumn;
   private int digTicks;
   private int stuck;
   private int cooldown;
   private class_243 steerTo;
   private boolean busy;

   WaterExit(class_3222 bot, MinecraftServer server, String botName) {
      this.bot = bot;
      this.server = server;
      this.botName = botName;
   }

   class_243 steerTo() {
      return this.steerTo;
   }

   boolean busy() {
      return this.busy;
   }

   boolean active() {
      return this.exit != null || this.dig != null;
   }

   void reset() {
      if (this.dig != null) {
         BotCommands.stopMining(this.server, this.botName);
      }

      this.exit = null;
      this.dig = null;
      this.digColumn = null;
      this.stuck = 0;
      this.steerTo = null;
      this.busy = false;
   }

   void pause() {
      if (this.dig != null) {
         BotCommands.stopMining(this.server, this.botName);
      }
   }

   void tick(class_1937 level, class_243 pos, class_243 goal, double surface) {
      this.steerTo = null;
      this.busy = false;
      if (this.cooldown > 0) {
         this.cooldown--;
      }

      int sy = class_3532.method_15357(surface - 0.01);
      if (this.dig != null) {
         this.tickDig(level, sy);
      } else {
         if (this.exit != null) {
            class_2338 land = class_2338.method_49637(this.exit.field_1352, this.exit.field_1351 - 0.5, this.exit.field_1350);
            if (++this.exitTicks <= 300 && !Double.isNaN(landTop(level, land, surface))) {
               this.steerTo = this.exit;
               return;
            }

            this.exit = null;
            this.cooldown = 60;
         }

         float yaw = this.bot.method_36454();
         if (!highBankAhead(level, pos, yaw, surface)) {
            this.stuck = 0;
         } else {
            if (this.bot.field_5976) {
               this.stuck++;
            } else if (this.stuck > 0) {
               this.stuck--;
            }

            if (this.stuck >= 10 && this.cooldown <= 0) {
               this.stuck = 0;
               class_243 low = this.findLowExit(level, pos, goal, surface, sy, false);
               if (low != null) {
                  this.setExit(low);
               } else {
                  class_2338 step = this.placeStep(level, pos, yaw, sy);
                  if (step != null) {
                     this.setExit(new class_243(step.method_10263() + 0.5, step.method_10264() + 1.0, step.method_10260() + 0.5));
                  } else {
                     if (vexbot.BotSettings.gotoMining) {
                        class_2338 column = ahead(pos, yaw, sy);
                        class_2338 lip = column.method_10084();
                        if (solid(level, lip) && this.canDig(level, lip)) {
                           this.digColumn = column;
                           this.dig = lip;
                           this.digTicks = 0;
                           this.tickDig(level, sy);
                           return;
                        }
                     }

                     class_243 far = this.findLowExit(level, pos, goal, surface, sy, true);
                     if (far != null) {
                        this.setExit(far);
                     } else {
                        this.cooldown = 100;
                     }
                  }
               }
            }
         }
      }
   }

   private void setExit(class_243 top) {
      this.exit = top;
      this.exitTicks = 0;
      this.steerTo = top;
   }

   static double landTop(class_1937 level, class_2338 column, double surface) {
      int sy = class_3532.method_15357(surface - 0.01);

      for (int y = sy; y <= sy + 1; y++) {
         class_2338 b = new class_2338(column.method_10263(), y, column.method_10260());
         if (!level.method_8316(b).method_15767(class_3486.field_15517)) {
            class_265 shape = level.method_8320(b).method_26220(level, b);
            if (!shape.method_1110() && free(level, b.method_10084()) && free(level, b.method_10086(2))) {
               return y + shape.method_1105(class_2351.field_11052);
            }
         }
      }

      return Double.NaN;
   }

   static boolean highBankAhead(class_1937 level, class_243 pos, float yaw, double surface) {
      double rad = Math.toRadians(yaw);
      double fx = -Math.sin(rad);
      double fz = Math.cos(rad);
      int sy = class_3532.method_15357(surface - 0.01);

      for (double step = 0.7; step <= 1.31; step += 0.6) {
         int x = class_3532.method_15357(pos.field_1352 + fx * step);
         int z = class_3532.method_15357(pos.field_1350 + fz * step);
         class_2338 lip = new class_2338(x, sy + 1, z);
         if (solid(level, lip)) {
            double top = landTop(level, new class_2338(x, sy, z), surface);
            return Double.isNaN(top) || top - surface > 0.6;
         }
      }

      return false;
   }

   private class_243 findLowExit(class_1937 level, class_243 pos, class_243 goal, double surface, int sy, boolean anyDetour) {
      class_2338 start = new class_2338(class_3532.method_15357(pos.field_1352), sy, class_3532.method_15357(pos.field_1350));
      Map<class_2338, Integer> dist = new HashMap<>();
      ArrayDeque<class_2338> queue = new ArrayDeque<>();
      dist.put(start, 0);
      queue.add(start);
      class_2338 best = null;
      double bestTop = 0.0;
      double bestScore = Double.MAX_VALUE;

      while (!queue.isEmpty()) {
         class_2338 p = queue.poll();
         int d = dist.get(p);

         for (class_2350 dir : class_2353.field_11062) {
            class_2338 n = p.method_10093(dir);
            if (Math.abs(n.method_10263() - start.method_10263()) <= 12 && Math.abs(n.method_10260() - start.method_10260()) <= 12 && !dist.containsKey(n)) {
               if (level.method_8316(n).method_15767(class_3486.field_15517) && free(level, n.method_10084())) {
                  dist.put(n, d + 1);
                  queue.add(n);
               } else {
                  double top = landTop(level, n, surface);
                  if (!Double.isNaN(top) && !(top - surface > 0.6)) {
                     double gx = goal.field_1352 - (n.method_10263() + 0.5);
                     double gz = goal.field_1350 - (n.method_10260() + 0.5);
                     double score = d + 1 + Math.sqrt(gx * gx + gz * gz);
                     if (score < bestScore) {
                        bestScore = score;
                        best = n;
                        bestTop = top;
                     }
                  }
               }
            }
         }
      }

      double sx = goal.field_1352 - pos.field_1352;
      double sz = goal.field_1350 - pos.field_1350;
      return best != null && (anyDetour || !(bestScore > Math.sqrt(sx * sx + sz * sz) + 8.0))
         ? new class_243(best.method_10263() + 0.5, bestTop, best.method_10260() + 0.5)
         : null;
   }

   private class_2338 placeStep(class_1937 level, class_243 pos, float yaw, int sy) {
      int slot = this.blockSlot();
      if (slot < 0) {
         return null;
      } else {
         class_2350 toBank = class_2350.method_10150(yaw);
         class_2338 here = new class_2338(class_3532.method_15357(pos.field_1352), sy, class_3532.method_15357(pos.field_1350));
         class_238 body = this.bot.method_5829();

         for (class_2350 side : new class_2350[]{toBank.method_10170(), toBank.method_10160()}) {
            class_2338 cell = here.method_10093(side);
            if (level.method_8320(cell).method_45474()
               && !new class_238(cell).method_994(body)
               && free(level, cell.method_10084())
               && free(level, cell.method_10086(2))) {
               class_2338 click;
               class_2350 face;
               if (solid(level, cell.method_10093(toBank))) {
                  click = cell.method_10093(toBank);
                  face = toBank.method_10153();
               } else {
                  if (!solid(level, cell.method_10074())) {
                     continue;
                  }

                  click = cell.method_10074();
                  face = class_2350.field_11036;
               }

               class_1268 hand = slot == 40 ? class_1268.field_5810 : class_1268.field_5808;
               if (hand == class_1268.field_5808) {
                  class_1661 inv = this.bot.method_31548();
                  InventoryUtils.select(inv, InventoryUtils.moveToHotbarSafe(inv, slot));
               }

               class_1799 stack = hand == class_1268.field_5810 ? this.bot.method_6079() : this.bot.method_6047();
               class_243 hitVec = class_243.method_24953(click).method_1031(face.method_10148() * 0.5, face.method_10164() * 0.5, face.method_10165() * 0.5);
               this.faceBlock(click);
               this.bot.field_13974.method_14262(this.bot, level, stack, hand, new class_3965(hitVec, face, click, false));
               McCompat.swing(this.bot, hand);
               if (solid(level, cell)) {
                  return cell;
               }
            }
         }

         return null;
      }
   }

   private int blockSlot() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 36; i++) {
         if (ScaffoldController.isPillarBlock(inv.method_5438(i))) {
            return i;
         }
      }

      return ScaffoldController.isPillarBlock(this.bot.method_6079()) ? 40 : -1;
   }

   private void tickDig(class_1937 level, int sy) {
      this.busy = true;
      if (!solid(level, this.dig)) {
         BotCommands.stopMining(this.server, this.botName);
         class_2338 over = this.dig.method_10084();
         if (this.dig.method_10264() != this.digColumn.method_10264() + 1 || !solid(level, over) || !this.canDig(level, over)) {
            this.dig = null;
            this.busy = false;
            this.setExit(new class_243(this.digColumn.method_10263() + 0.5, this.digColumn.method_10264() + 1.0, this.digColumn.method_10260() + 0.5));
            return;
         }

         this.dig = over;
         this.digTicks = 0;
      }

      if (++this.digTicks <= 200 && this.canDig(level, this.dig)) {
         BotCommands.stopMoving(this.server, this.botName);
         this.bot.method_5728(false);
         this.bot.method_6100(this.bot.method_5869());
         class_243 v = this.bot.method_18798();
         this.bot.method_18800(0.0, v.field_1351, 0.0);
         int tool = this.toolSlot(level.method_8320(this.dig));
         if (tool >= 0) {
            class_1661 inv = this.bot.method_31548();
            InventoryUtils.select(inv, InventoryUtils.moveToHotbarSafe(inv, tool));
         }

         this.faceBlock(this.dig);
         BotCommands.mineContinuous(this.server, this.botName);
      } else {
         BotCommands.stopMining(this.server, this.botName);
         this.dig = null;
         this.busy = false;
         this.cooldown = 200;
      }
   }

   private boolean canDig(class_1937 level, class_2338 p) {
      class_2680 st = level.method_8320(p);
      float hardness = st.method_26214(level, p);
      return !(hardness < 0.0F) && !st.method_31709() ? this.toolSlot(st) >= 0 || hardness <= 1.0F : false;
   }

   private int toolSlot(class_2680 state) {
      class_1661 inv = this.bot.method_31548();
      int best = -1;
      float bestSpeed = 1.0F;

      for (int i = 0; i < 36; i++) {
         class_1799 s = inv.method_5438(i);
         if (!s.method_7960()) {
            float sp = s.method_7924(state);
            if (sp > bestSpeed) {
               bestSpeed = sp;
               best = i;
            }
         }
      }

      return best;
   }

   private static class_2338 ahead(class_243 pos, float yaw, int sy) {
      double rad = Math.toRadians(yaw);
      return new class_2338(class_3532.method_15357(pos.field_1352 - Math.sin(rad) * 0.9), sy, class_3532.method_15357(pos.field_1350 + Math.cos(rad) * 0.9));
   }

   private void faceBlock(class_2338 p) {
      class_243 c = class_243.method_24953(p);
      double dx = c.field_1352 - this.bot.method_23317();
      double dy = c.field_1351 - this.bot.method_23320();
      double dz = c.field_1350 - this.bot.method_23321();
      double horiz = Math.sqrt(dx * dx + dz * dz);
      this.bot.method_36456((float)Math.toDegrees(Math.atan2(-dx, dz)));
      this.bot.method_36457((float)(-Math.toDegrees(Math.atan2(dy, Math.max(horiz, 0.001)))));
      this.bot.field_6241 = this.bot.method_36454();
   }

   private static boolean solid(class_1937 level, class_2338 p) {
      return !level.method_8320(p).method_26220(level, p).method_1110();
   }

   private static boolean free(class_1937 level, class_2338 p) {
      return level.method_8320(p).method_26220(level, p).method_1110();
   }
}
