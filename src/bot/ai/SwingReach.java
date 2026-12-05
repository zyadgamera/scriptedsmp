package vexbot.bot.ai;

import java.util.Random;

final class SwingReach {
   private static final double STEP = 0.1;
   private final Random rng = new Random();
   private double current = -1.0;
   private float lastCharge = 0.0F;

   void tick(float charge, double maxReach, int flips) {
      if (this.current < 0.0 || charge < this.lastCharge) {
         this.resample(maxReach, flips);
      }

      this.lastCharge = charge;
   }

   private void resample(double maxReach, int flips) {
      if (flips <= 0) {
         this.current = maxReach;
      } else {
         int hits = 0;

         for (int i = 0; i < flips; i++) {
            if (this.rng.nextBoolean()) {
               hits++;
            }
         }

         double min = Math.max(0.5, maxReach - flips * 0.1);
         this.current = Math.min(maxReach, min + hits * 0.1);
      }
   }

   double get(double maxReach) {
      return this.current < 0.0 ? maxReach : Math.min(this.current, maxReach);
   }
}
