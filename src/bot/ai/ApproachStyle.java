package vexbot.bot.ai;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.class_1309;
import net.minecraft.class_243;

final class ApproachStyle {
   private static final double ARC_BAND = 5.0;
   private static final double WIDE_BAND = 10.0;
   private static final double MAX_LATERAL = 3.0;
   private static final int HOLD_MIN = 20;
   private static final int HOLD_MAX = 50;
   private static final double EASE_PER_TICK = 0.07;
   private static final int PAUSE_CHANCE_IN = 90;
   private static final int PAUSE_MIN = 8;
   private static final int PAUSE_MAX = 20;
   private static final int PAUSE_COOLDOWN = 60;
   private double lateral;
   private double wantLateral;
   private int holdTicks;
   private int pauseTicks;
   private int pauseCooldown;
   private int targetId = -1;

   private void retarget(class_1309 target) {
      if (target.method_5628() != this.targetId) {
         this.targetId = target.method_5628();
         this.lateral = 0.0;
         this.wantLateral = 0.0;
         this.holdTicks = 0;
         this.pauseTicks = 0;
         this.pauseCooldown = 60;
      }
   }

   void tick(double dist, double strafeAngle, boolean targetMoving) {
      double skill = Math.min(1.0, strafeAngle / 50.0);
      if (this.pauseCooldown > 0) {
         this.pauseCooldown--;
      }

      if (this.pauseTicks > 0) {
         this.pauseTicks--;
         if (!targetMoving) {
            this.pauseTicks = 0;
         }
      } else if (this.pauseCooldown == 0 && dist > 5.0 && targetMoving && ThreadLocalRandom.current().nextInt(90) == 0) {
         this.pauseTicks = (int)((8 + ThreadLocalRandom.current().nextInt(13)) * (0.4 + 0.6 * skill));
         this.pauseCooldown = 60;
      }

      if (--this.holdTicks <= 0) {
         this.holdTicks = ThreadLocalRandom.current().nextInt(20, 51);
         double width = 3.0 * skill;
         double mag = width * (0.4 + ThreadLocalRandom.current().nextDouble() * 0.6);
         this.wantLateral = this.lateral >= 0.0 ? -mag : mag;
      }

      this.lateral = this.lateral + Math.signum(this.wantLateral - this.lateral) * Math.min(0.07, Math.abs(this.wantLateral - this.lateral));
   }

   boolean paused() {
      return this.pauseTicks > 0;
   }

   class_243 goal(class_1309 target, class_243 botPos, double dist) {
      this.retarget(target);
      class_243 targetPos = target.method_73189();
      double taper = Math.max(0.0, Math.min(1.0, (dist - 5.0) / 5.0));
      double offset = this.lateral * Math.max(0.45, taper);
      if (Math.abs(offset) < 0.05) {
         return targetPos;
      } else {
         double dx = targetPos.field_1352 - botPos.field_1352;
         double dz = targetPos.field_1350 - botPos.field_1350;
         double len = Math.sqrt(dx * dx + dz * dz);
         return len < 1.0E-4
            ? targetPos
            : new class_243(targetPos.field_1352 + -dz / len * offset, targetPos.field_1351, targetPos.field_1350 + dx / len * offset);
      }
   }

   boolean shouldSprint(double dist, double strafeAngle) {
      if (this.paused()) {
         return false;
      } else {
         double commitAt = 11.0 - Math.min(1.0, strafeAngle / 50.0) * 6.0;
         return dist <= commitAt;
      }
   }

   boolean shouldHop(double dist) {
      return !this.paused() && dist <= 10.0;
   }
}
