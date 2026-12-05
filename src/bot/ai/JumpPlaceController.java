package vexbot.bot.ai;

import net.minecraft.class_1268;
import net.minecraft.class_1309;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_243;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3532;
import net.minecraft.class_3965;
import net.minecraft.class_2338.class_2339;
import net.minecraft.server.MinecraftServer;
import vexbot.compat.McCompat;
import vexbot.util.BotCommands;
import vexbot.util.InventoryUtils;

public final class JumpPlaceController {
   static final double START_DIST = 20.0;
   static final double STOP_DIST = 7.0;
   private static final int GROUND_SCAN = 6;
   private final class_3222 bot;
   private final MinecraftServer server;
   private final String botName;
   private boolean active = false;
   private boolean placedThisJump = false;

   public JumpPlaceController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
      this.botName = bot.method_5820();
   }

   public void reset() {
      this.active = false;
      this.placedThisJump = false;
   }

   public void tick(class_1309 target, double dist) {
      if (dist > 20.0) {
         this.active = true;
      } else if (dist <= 7.0) {
         this.active = false;
      }

      if (this.active && !this.bot.method_5799() && !this.bot.method_5771() && !this.bot.method_6128() && !this.bot.method_5765()) {
         int slot = this.findBlock();
         if (slot >= 0) {
            if (this.bot.method_24828()) {
               this.placedThisJump = false;
               this.bot.method_5728(true);
               BotCommands.jumpOnce(this.server, this.botName);
            } else if (!this.placedThisJump) {
               class_243 v = this.bot.method_18798();
               if (!(v.field_1351 >= 0.0)) {
                  class_3218 level = this.bot.method_51469();
                  double x = this.bot.method_23317();
                  double y = this.bot.method_23318();
                  double z = this.bot.method_23321();
                  double vx = v.field_1352;
                  double vy = v.field_1351;
                  double vz = v.field_1350;

                  for (int step = 0; step < 4; step++) {
                     double nx = x + vx;
                     double ny = y + vy;
                     double nz = z + vz;
                     class_2338 ground = this.groundBelow(level, nx, y, nz);
                     if (ground == null) {
                        return;
                     }

                     class_2338 place = ground.method_10084();
                     double top = place.method_10264() + 1.0;
                     if (ny < top) {
                        if (y < top) {
                           return;
                        }

                        if (level.method_8320(place).method_45474() && level.method_8316(place).method_15769()) {
                           this.placeOn(level, ground, slot);
                           return;
                        }

                        return;
                     }

                     x = nx;
                     y = ny;
                     z = nz;
                     vx *= 0.91;
                     vz *= 0.91;
                     vy = (vy - 0.08) * 0.98;
                  }
               }
            }
         }
      }
   }

   private class_2338 groundBelow(class_3218 level, double x, double fromY, double z) {
      class_2339 p = new class_2339(class_3532.method_15357(x), class_3532.method_15357(fromY), class_3532.method_15357(z));

      for (int i = 0; i <= 6; i++) {
         p.method_10100(0, -1, 0);
         if (!level.method_8320(p).method_26220(level, p).method_1110()) {
            return p.method_10062();
         }
      }

      return null;
   }

   private void placeOn(class_3218 level, class_2338 ground, int slot) {
      class_1661 inv = this.bot.method_31548();
      class_1268 hand = slot == 40 ? class_1268.field_5810 : class_1268.field_5808;
      int prev = InventoryUtils.selected(inv);
      if (hand == class_1268.field_5808) {
         InventoryUtils.select(inv, InventoryUtils.moveToHotbarSafe(inv, slot));
      }

      class_1799 stack = hand == class_1268.field_5810 ? this.bot.method_6079() : this.bot.method_6047();
      class_243 hit = class_243.method_24953(ground).method_1031(0.0, 0.5, 0.0);
      double dx = hit.field_1352 - this.bot.method_23317();
      double dy = hit.field_1351 - this.bot.method_23320();
      double dz = hit.field_1350 - this.bot.method_23321();
      this.bot.method_36457((float)(-Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)))));
      this.bot.field_13974.method_14262(this.bot, level, stack, hand, new class_3965(hit, class_2350.field_11036, ground, false));
      McCompat.swing(this.bot, hand);
      this.placedThisJump = true;
      if (hand == class_1268.field_5808 && prev >= 0 && prev < 9) {
         InventoryUtils.select(inv, prev);
      }
   }

   private int findBlock() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 36; i++) {
         if (usable(inv.method_5438(i))) {
            return i;
         }
      }

      return usable(this.bot.method_6079()) ? 40 : -1;
   }

   private static boolean usable(class_1799 st) {
      return !ScaffoldController.isPillarBlock(st)
         ? false
         : !st.method_31574(class_1802.field_8281)
            && !st.method_31574(class_1802.field_22421)
            && !st.method_31574(class_1802.field_23141)
            && !st.method_31574(class_1802.field_8801);
   }
}
