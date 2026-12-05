package vexbot.util;

public final class BotMath {
   private static final double OVERHEAD_MIN_DY = 1.0;
   private static final double OVERHEAD_GAP = 0.6;
   public static final float MAX_BODY_ROT_PER_TICK = 15.0F;

   private BotMath() {
   }

   public static float[] getAngles(double fromX, double fromY, double fromZ, double toX, double toY, double toZ) {
      double dx = toX - fromX;
      double dy = toY - fromY;
      double dz = toZ - fromZ;
      double horizDist = Math.sqrt(dx * dx + dz * dz);
      float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
      float pitch = (float)(-Math.toDegrees(Math.atan2(dy, horizDist)));
      return new float[]{yaw, pitch};
   }

   public static float[] overheadSafeAngles(float currentYaw, double dx, double dy, double dz) {
      double horiz = Math.sqrt(dx * dx + dz * dz);
      if (!(Math.abs(dy) < 1.0) && !(horiz >= Math.max(0.6, Math.abs(dy) * 0.1))) {
         double r = Math.toRadians(currentYaw);
         double ahead = Math.max(0.0, -Math.sin(r) * dx + Math.cos(r) * dz);
         return new float[]{currentYaw, (float)(-Math.toDegrees(Math.atan2(dy, ahead)))};
      } else {
         return new float[]{(float)Math.toDegrees(Math.atan2(-dx, dz)), (float)(-Math.toDegrees(Math.atan2(dy, horiz)))};
      }
   }

   public static float[] diveLookAngles(float currentYaw, double dx, double dy, double dz, boolean steering) {
      if (steering) {
         double horiz = Math.sqrt(dx * dx + dz * dz);
         return new float[]{(float)Math.toDegrees(Math.atan2(-dx, dz)), (float)(-Math.toDegrees(Math.atan2(dy, horiz)))};
      } else {
         return overheadSafeAngles(currentYaw, dx, dy, dz);
      }
   }

   public static float wrapDegrees(float angle) {
      angle %= 360.0F;
      if (angle >= 180.0F) {
         angle -= 360.0F;
      }

      if (angle < -180.0F) {
         angle += 360.0F;
      }

      return angle;
   }

   public static float smoothBodyYaw(float currentYaw, float desiredYaw) {
      float delta = wrapDegrees(desiredYaw - currentYaw);
      if (delta > 15.0F) {
         delta = 15.0F;
      }

      if (delta < -15.0F) {
         delta = -15.0F;
      }

      return currentYaw + delta;
   }

   public static float smoothYawToward(float currentYaw, float desiredYaw, float maxStepDeg) {
      float delta = wrapDegrees(desiredYaw - currentYaw);
      if (delta > maxStepDeg) {
         delta = maxStepDeg;
      }

      if (delta < -maxStepDeg) {
         delta = -maxStepDeg;
      }

      return currentYaw + delta;
   }
}
