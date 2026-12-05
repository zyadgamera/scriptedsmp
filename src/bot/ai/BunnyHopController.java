package vexbot.bot.ai;

import java.util.Random;
import net.minecraft.class_1293;
import net.minecraft.class_1294;
import net.minecraft.class_1937;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3486;
import net.minecraft.class_3532;
import net.minecraft.class_9334;
import net.minecraft.class_2338.class_2339;
import net.minecraft.server.MinecraftServer;
import vexbot.util.BotCommands;

public final class BunnyHopController {
   private static final Random RNG = new Random();
   private static final int MAX_HOP_DELAY = 4;
   private static final double SKIP_CHANCE = 0.18;
   private final class_3222 bot;
   private final MinecraftServer server;
   private boolean wasAirborne = false;
   private int groundTicks = 0;
   private int nextHopDelay = 0;
   private boolean skipThisHop = false;
   private static final double HOP_REACH = 4.5;
   private static final double HOP_SIDE = 0.8;

   public BunnyHopController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
   }

   private void startHopCycle() {
      this.groundTicks = 0;
      this.nextHopDelay = RNG.nextInt(5);
      this.skipThisHop = RNG.nextDouble() < 0.18;
   }

   public static boolean runsInsteadOfHopping(class_3222 bot) {
      if (!vexbot.EffectiveSettings.of(bot.method_5820()).speedNoJump()) {
         return false;
      } else {
         class_1293 speed = bot.method_6112(class_1294.field_5904);
         return speed != null && speed.method_5578() >= 1;
      }
   }

   public static boolean landingSafe(class_3222 bot) {
      class_243 v = bot.method_18798();
      double dx = v.field_1352;
      double dz = v.field_1350;
      double len = Math.sqrt(dx * dx + dz * dz);
      if (len < 0.05) {
         float yaw = bot.method_36454() * (float) (Math.PI / 180.0);
         dx = -class_3532.method_15374(yaw);
         dz = class_3532.method_15362(yaw);
         len = 1.0;
      }

      return landingSafe(bot, 4.5, dx / len, dz / len, 0.8);
   }

   public static boolean landingSafe(class_3222 bot, double reach, double dx, double dz, double sideMargin) {
      class_3218 level = bot.method_51469();
      class_2339 pos = new class_2339();
      int y = class_3532.method_15357(bot.method_23318() + 0.01);

      for (double d = 0.5; d <= reach + 1.0E-9; d += 0.5) {
         double px = bot.method_23317() + dx * d;
         double pz = bot.method_23321() + dz * d;

         for (int side = -1; side <= 1; side++) {
            int x = class_3532.method_15357(px - dz * side * sideMargin);
            int z = class_3532.method_15357(pz + dx * side * sideMargin);
            if (!plainColumn(level, pos, x, y, z)) {
               return false;
            }
         }
      }

      return true;
   }

   private static boolean plainColumn(class_1937 level, class_2339 pos, int x, int y, int z) {
      for (int dy = -1; dy <= 2; dy++) {
         if (harmful(level.method_8320(pos.method_10103(x, y + dy, z)))) {
            return false;
         }
      }

      if (!solid(level, pos.method_10103(x, y - 1, z)) && !solid(level, pos.method_10103(x, y, z))) {
         pos.method_10103(x, y - 2, z);
         return solid(level, pos) && !harmful(level.method_8320(pos));
      } else {
         return true;
      }
   }

   private static boolean solid(class_1937 level, class_2338 pos) {
      return !level.method_8320(pos).method_26220(level, pos).method_1110();
   }

   private static boolean harmful(class_2680 st) {
      return st.method_26227().method_15767(class_3486.field_15518)
         ? true
         : st.method_27852(class_2246.field_10036)
            || st.method_27852(class_2246.field_22089)
            || st.method_27852(class_2246.field_10092)
            || st.method_27852(class_2246.field_17350)
            || st.method_27852(class_2246.field_23860)
            || st.method_27852(class_2246.field_10029)
            || st.method_27852(class_2246.field_10343)
            || st.method_27852(class_2246.field_16999)
            || st.method_27852(class_2246.field_27879)
            || st.method_27852(class_2246.field_10606);
   }

   public void tick(boolean smartAllowed) {
      if (!this.bot.method_6115() || this.bot.method_6047().method_57826(class_9334.field_63632)) {
         boolean shouldHop = switch (vexbot.EffectiveSettings.of(this.bot.method_5820()).bunnyHopMode()) {
            case OFF -> false;
            case ON -> true;
            case SMART -> smartAllowed;
         };
         if (runsInsteadOfHopping(this.bot)) {
            shouldHop = false;
         }

         if (!this.bot.method_24828()) {
            this.wasAirborne = true;
         } else {
            if (this.wasAirborne) {
               this.wasAirborne = false;
               this.startHopCycle();
            }

            this.groundTicks++;
            if (this.groundTicks >= this.nextHopDelay) {
               if (shouldHop && this.bot.method_5624() && !this.skipThisHop && landingSafe(this.bot)) {
                  BotCommands.jumpOnce(this.server, this.bot.method_5820());
               } else {
                  this.startHopCycle();
               }
            }
         }
      }
   }
}
