package vexbot.bot.ai;

import java.util.UUID;
import net.minecraft.class_1309;
import net.minecraft.class_243;

final class DiveLead {
   static final double MOVING_SPEED = 0.06;
   private static final int MAX_LEAD_TICKS = 20;
   private static final double LEAD_TRUST = 0.85;
   private UUID id;
   private class_243 last;
   private long lastTick;
   private class_243 vel = class_243.field_1353;

   class_243 track(class_1309 t) {
      long now = t.method_73183().method_75260();
      class_243 pos = t.method_73189();
      if (t.method_5667().equals(this.id) && this.last != null) {
         if (now != this.lastTick) {
            long gap = Math.max(1L, now - this.lastTick);
            class_243 step = pos.method_1020(this.last).method_1021(1.0 / gap);
            if (step.method_1027() > 36.0) {
               step = class_243.field_1353;
            }

            this.vel = this.vel.method_1021(0.45).method_1019(step.method_1021(0.55));
            this.last = pos;
            this.lastTick = now;
         }

         return this.vel;
      } else {
         this.id = t.method_5667();
         this.last = pos;
         this.lastTick = now;
         this.vel = class_243.field_1353;
         return this.vel;
      }
   }

   boolean moving(class_1309 t) {
      class_243 v = this.track(t);
      return !t.method_24828() || Math.sqrt(v.field_1352 * v.field_1352 + v.field_1350 * v.field_1350) > 0.06;
   }

   class_243 lead(class_1309 t, int ticks) {
      class_243 v = this.track(t);
      double k = Math.min(Math.max(ticks, 0), 20) * 0.85;
      return new class_243(t.method_23317() + v.field_1352 * k, t.method_23318(), t.method_23321() + v.field_1350 * k);
   }

   static int ticksToDrop(double height, double vy) {
      if (height <= 0.0) {
         return 0;
      } else {
         double y = 0.0;
         double v = vy;

         for (int t = 1; t <= 60; t++) {
            v = (v - 0.08) * 0.98;
            y += v;
            if (-y >= height) {
               return t;
            }
         }

         return 60;
      }
   }

   void reset() {
      this.id = null;
      this.last = null;
      this.vel = class_243.field_1353;
   }
}
