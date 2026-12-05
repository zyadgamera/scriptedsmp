package vexbot.bot.ai;

import net.minecraft.class_1268;
import net.minecraft.class_1309;
import net.minecraft.class_1764;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_3222;
import net.minecraft.class_3532;

public final class RangedController {
   private static final int FULL_DRAW_TICKS = 20;
   private static final int CROSSBOW_LOAD_TICKS = 30;
   private static final float SHOOT_FACING_TOL = 15.0F;
   public static final double MAX_RANGE = 35.0;
   private final class_3222 bot;
   private int drawTicks = 0;
   private boolean isDrawing = false;
   private int loadTicks = 0;
   private int crossbowCooldown = 0;

   public RangedController(class_3222 bot) {
      this.bot = bot;
   }

   public boolean tick(class_1309 target, WeaponSelector.WeaponType type) {
      double dist = this.bot.method_5739(target);
      if (dist > 35.0) {
         this.stopUsing();
         return false;
      } else {
         this.aimAtTarget(target);

         return switch (type) {
            case BOW -> this.tickBow(target);
            case CROSSBOW -> this.tickCrossbow(target);
            default -> false;
         };
      }
   }

   public void reset() {
      this.stopUsing();
   }

   public void cancelDraw() {
      if (this.bot.method_6115() && (this.bot.method_6030().method_31574(class_1802.field_8102) || this.bot.method_6030().method_31574(class_1802.field_8399))) {
         this.bot.method_6021();
      }

      this.isDrawing = false;
      this.drawTicks = 0;
      this.loadTicks = 0;
      this.crossbowCooldown = 0;
   }

   public void tickPreload() {
      class_1799 held = this.bot.method_6047();
      if (held.method_31574(class_1802.field_8399)) {
         if (class_1764.method_7781(held)) {
            if (this.isDrawing && this.bot.method_6115() && this.bot.method_6030().method_31574(class_1802.field_8399)) {
               this.bot.method_6021();
            }

            this.isDrawing = false;
            this.loadTicks = 0;
         } else {
            if (this.isDrawing && !this.bot.method_6115()) {
               this.isDrawing = false;
               this.loadTicks = 0;
            }

            if (!this.isDrawing) {
               this.bot.method_6019(class_1268.field_5808);
               this.isDrawing = true;
               this.loadTicks = 0;
            }

            this.loadTicks++;
            if (this.loadTicks >= 30) {
               this.bot.method_6075();
               this.isDrawing = false;
               this.loadTicks = 0;
            }
         }
      }
   }

   private boolean tickBow(class_1309 target) {
      if (this.isDrawing && (!this.bot.method_6115() || !this.bot.method_6030().method_31574(class_1802.field_8102))) {
         this.isDrawing = false;
         this.drawTicks = 0;
      }

      if (!this.isDrawing) {
         this.bot.method_6019(class_1268.field_5808);
         this.isDrawing = true;
         this.drawTicks = 0;
      }

      this.drawTicks++;
      if (this.drawTicks >= 20 && this.isFacingTarget(target, 15.0F)) {
         this.bot.method_6075();
         this.isDrawing = false;
         this.drawTicks = 0;
      }

      return true;
   }

   private boolean tickCrossbow(class_1309 target) {
      if (this.crossbowCooldown > 0) {
         this.crossbowCooldown--;
         return true;
      } else {
         class_1799 held = CrossbowHelper.selectedStack(this.bot);
         if (!class_1764.method_7781(held)) {
            if (this.isDrawing && !this.bot.method_6115()) {
               this.isDrawing = false;
               this.loadTicks = 0;
            }

            if (!this.isDrawing) {
               this.bot.method_6019(class_1268.field_5808);
               this.isDrawing = true;
               this.loadTicks = 0;
            }

            this.loadTicks++;
            if (this.loadTicks >= 30) {
               this.bot.method_6075();
               this.isDrawing = false;
               this.loadTicks = 0;
            }

            return true;
         } else {
            this.isDrawing = false;
            this.loadTicks = 0;
            if (this.isFacingTarget(target, 15.0F)) {
               if (CrossbowHelper.fireIfCharged(this.bot)) {
                  this.crossbowCooldown = 35;
               } else {
                  CrossbowHelper.clearCharge(this.bot);
               }
            }

            return true;
         }
      }
   }

   private void aimAtTarget(class_1309 target) {
      double eyeX = this.bot.method_33571().field_1352;
      double eyeY = this.bot.method_33571().field_1351;
      double eyeZ = this.bot.method_33571().field_1350;
      double dx = target.method_23317() - eyeX;
      double dz = target.method_23321() - eyeZ;
      double horizDist = Math.sqrt(dx * dx + dz * dz);
      float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
      double flightTime = horizDist / 3.0;
      double gravComp = 0.025 * flightTime * flightTime;
      double adjustedDy = target.method_23320() - eyeY + gravComp;
      float pitch = (float)(-Math.toDegrees(Math.atan2(adjustedDy, horizDist)));
      pitch = class_3532.method_15363(pitch, -90.0F, 90.0F);
      this.bot.method_36456(yaw);
      this.bot.method_36457(pitch);
      this.bot.field_6241 = yaw;
   }

   private boolean isFacingTarget(class_1309 target, float toleranceDeg) {
      double dx = target.method_23317() - this.bot.method_23317();
      double dz = target.method_23321() - this.bot.method_23321();
      float requiredYaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
      return Math.abs(class_3532.method_15393(this.bot.method_36454() - requiredYaw)) < toleranceDeg;
   }

   private void stopUsing() {
      if (this.isDrawing || this.bot.method_6115()) {
         this.bot.method_6021();
      }

      this.isDrawing = false;
      this.drawTicks = 0;
      this.loadTicks = 0;
      this.crossbowCooldown = 0;
   }
}
