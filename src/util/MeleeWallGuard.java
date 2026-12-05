package vexbot.util;

import net.minecraft.class_1937;
import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_3222;

public final class MeleeWallGuard {
   private static final double PROBE = 0.55;

   private MeleeWallGuard() {
   }

   public static float[] deflect(class_3222 bot, float forward, float strafe) {
      float[] unchanged = new float[]{forward, strafe};
      if (!bot.method_24828()) {
         return unchanged;
      } else if (forward == 0.0F && strafe == 0.0F) {
         return unchanged;
      } else {
         double yaw = Math.toRadians(bot.method_36454());
         double fx = -Math.sin(yaw);
         double fz = Math.cos(yaw);
         double sx = Math.cos(yaw);
         double sz = Math.sin(yaw);
         boolean forwardBlocked = forward != 0.0F && blocked(bot, fx * Math.signum(forward), fz * Math.signum(forward));
         boolean strafeBlocked = strafe != 0.0F && blocked(bot, sx * Math.signum(strafe), sz * Math.signum(strafe));
         return !forwardBlocked && !strafeBlocked ? unchanged : new float[]{forwardBlocked ? 0.0F : forward, strafeBlocked ? 0.0F : strafe};
      }
   }

   private static boolean blocked(class_3222 bot, double dirX, double dirZ) {
      double len = Math.sqrt(dirX * dirX + dirZ * dirZ);
      if (len < 1.0E-4) {
         return false;
      } else {
         double nx = dirX / len * 0.55;
         double nz = dirZ / len * 0.55;
         class_1937 level = bot.method_51469();
         class_243 p = bot.method_73189();
         return solid(level, p.field_1352 + nx, p.field_1351, p.field_1350 + nz) || solid(level, p.field_1352 + nx, p.field_1351 + 1.0, p.field_1350 + nz);
      }
   }

   private static boolean solid(class_1937 level, double x, double y, double z) {
      class_2338 pos = class_2338.method_49637(x, y, z);
      return !level.method_8320(pos).method_26220(level, pos).method_1110();
   }
}
