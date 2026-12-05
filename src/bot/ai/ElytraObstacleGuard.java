package vexbot.bot.ai;

import net.minecraft.class_243;
import net.minecraft.class_3222;
import net.minecraft.class_3532;
import net.minecraft.class_3959;
import net.minecraft.class_3965;
import net.minecraft.class_239.class_240;
import net.minecraft.class_3959.class_242;
import net.minecraft.class_3959.class_3960;

final class ElytraObstacleGuard {
   private static final double MAX_LOOK_AHEAD = 24.0;
   private static final double MIN_LOOK_AHEAD = 6.0;
   private static final int LOOK_AHEAD_TICKS = 16;
   private static final float CLIMB_TRY_PITCH = -35.0F;
   private static final float[] YAW_TRIES = new float[]{18.0F, 34.0F, 52.0F, 74.0F};
   private static final int CRASH_TICKS = 10;
   private static final double CRASH_SPEED = 0.08;
   private static final double HALF_WIDTH = 0.45;

   private ElytraObstacleGuard() {
   }

   static float[] avoid(class_3222 bot, float desiredYaw, float desiredPitch) {
      double reach = lookAhead(bot);
      if (clear(bot, desiredYaw, desiredPitch, reach)) {
         return new float[]{desiredYaw, desiredPitch};
      } else if (clear(bot, desiredYaw, -35.0F, reach)) {
         return new float[]{desiredYaw, -35.0F};
      } else {
         for (float off : YAW_TRIES) {
            for (int side = 0; side < 2; side++) {
               float yaw = class_3532.method_15393(desiredYaw + (side == 0 ? off : -off));
               if (clear(bot, yaw, desiredPitch, reach)) {
                  return new float[]{yaw, desiredPitch};
               }

               if (clear(bot, yaw, -35.0F, reach)) {
                  return new float[]{yaw, -35.0F};
               }
            }
         }

         return new float[]{desiredYaw, -80.0F};
      }
   }

   private static boolean clear(class_3222 bot, float yaw, float pitch, double reach) {
      class_243 from = bot.method_33571();
      class_243 dir = fromAngles(yaw, pitch);
      double len = Math.sqrt(dir.field_1352 * dir.field_1352 + dir.field_1350 * dir.field_1350);
      class_243 side = len < 1.0E-4 ? new class_243(1.0, 0.0, 0.0) : new class_243(-dir.field_1350 / len, 0.0, dir.field_1352 / len);

      for (double off : new double[]{0.0, 0.45, -0.45}) {
         class_243 origin = from.method_1019(side.method_1021(off));
         class_3965 hit = bot.method_51469()
            .method_17742(new class_3959(origin, origin.method_1019(dir.method_1021(reach)), class_3960.field_17558, class_242.field_1348, bot));
         if (hit.method_17783() != class_240.field_1333) {
            return false;
         }
      }

      return true;
   }

   private static double lookAhead(class_3222 bot) {
      class_243 v = bot.method_18798();
      double speed = Math.sqrt(v.field_1352 * v.field_1352 + v.field_1351 * v.field_1351 + v.field_1350 * v.field_1350);
      return class_3532.method_15350(speed * 16.0, 6.0, 24.0);
   }

   private static class_243 fromAngles(float yaw, float pitch) {
      double y = Math.toRadians(yaw);
      double p = Math.toRadians(pitch);
      double cosP = Math.cos(p);
      return new class_243(-Math.sin(y) * cosP, -Math.sin(p), Math.cos(y) * cosP);
   }

   static final class CrashDetector {
      private class_243 lastPos;
      private int stuckTicks;

      void reset() {
         this.lastPos = null;
         this.stuckTicks = 0;
      }

      boolean crashed(class_3222 bot) {
         class_243 pos = bot.method_73189();
         if (this.lastPos == null) {
            this.lastPos = pos;
            return false;
         } else {
            double moved = pos.method_1022(this.lastPos);
            this.lastPos = pos;
            boolean going = moved >= 0.08;
            if (going && !bot.field_5976) {
               this.stuckTicks = 0;
               return false;
            } else {
               return ++this.stuckTicks >= 10;
            }
         }
      }
   }
}
