package vexbot.bot.ai;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.class_1309;
import net.minecraft.class_243;
import net.minecraft.class_3222;
import vexbot.bot.BotManager;

public final class ChaseSpread {
   static final double FULL_AT = 17.0;
   static final double NONE_AT = 7.0;
   static final double SPACING = 2.2;
   static final int PER_RANK = 12;
   static final double RANK_GAP = 2.5;
   private static final double MAX_FAN_DEG = 90.0;
   private static final Map<UUID, ChaseSpread.Plan> PLANS = new HashMap<>();

   private ChaseSpread() {
   }

   public static class_243 offsetFor(class_3222 bot, class_1309 target, double dist) {
      if (target != null && !(dist <= 7.0)) {
         long tick = bot.method_51469().method_75260();
         ChaseSpread.Plan plan = PLANS.get(target.method_5667());
         if (plan == null || plan.tick() != tick) {
            if (PLANS.size() > 256) {
               PLANS.clear();
            }

            plan = build(target, tick);
            PLANS.put(target.method_5667(), plan);
         }

         double[] slot = plan.slots().get(bot.method_5667());
         if (slot == null) {
            return null;
         } else {
            double scale = Math.min(1.0, (dist - 7.0) / 10.0);
            double px = -plan.fz();
            double pz = plan.fx();
            double ox = (px * slot[0] - plan.fx() * slot[1]) * scale;
            double oz = (pz * slot[0] - plan.fz() * slot[1]) * scale;
            return new class_243(ox, 0.0, oz);
         }
      } else {
         return null;
      }
   }

   private static ChaseSpread.Plan build(class_1309 target, long tick) {
      List<class_3222> chasers = new ArrayList<>();

      for (SwordPvpController ai : BotManager.activeControllers()) {
         class_3222 b = ai.getBot();
         if (ai.getTarget() == target
            && b != null
            && b.method_5805()
            && b.method_51469() == target.method_73183()
            && !ai.holdingStandoff()
            && !(b.method_5739(target) <= 7.0)) {
            chasers.add(b);
         }
      }

      Map<UUID, double[]> slots = new HashMap<>();
      if (chasers.size() < 2) {
         return new ChaseSpread.Plan(tick, 0.0, 1.0, slots);
      } else {
         double minB = Double.MAX_VALUE;
         double maxB = -Double.MAX_VALUE;
         double sumSin = 0.0;
         double sumCos = 0.0;

         for (class_3222 b : chasers) {
            double a = Math.atan2(b.method_23321() - target.method_23321(), b.method_23317() - target.method_23317());
            sumSin += Math.sin(a);
            sumCos += Math.cos(a);
         }

         double mean = Math.atan2(sumSin, sumCos);

         for (class_3222 b : chasers) {
            double a = Math.atan2(b.method_23321() - target.method_23321(), b.method_23317() - target.method_23317());
            double d = Math.toDegrees(Math.atan2(Math.sin(a - mean), Math.cos(a - mean)));
            minB = Math.min(minB, d);
            maxB = Math.max(maxB, d);
         }

         if (maxB - minB > 90.0) {
            return new ChaseSpread.Plan(tick, 0.0, 1.0, slots);
         } else {
            double cx = 0.0;
            double cz = 0.0;

            for (class_3222 b : chasers) {
               cx += b.method_23317();
               cz += b.method_23321();
            }

            cx /= chasers.size();
            cz /= chasers.size();
            double fx = target.method_23317() - cx;
            double fz = target.method_23321() - cz;
            double len = Math.sqrt(fx * fx + fz * fz);
            if (len < 0.001) {
               return new ChaseSpread.Plan(tick, 0.0, 1.0, slots);
            } else {
               fx /= len;
               fz /= len;
               double pxs = -fz;
               double pzs = fx;
               double ccx = cx;
               double ccz = cz;
               chasers.sort(Comparator.comparingDouble(bx -> bx.method_5858(target)));

               for (int r = 0; r * 12 < chasers.size(); r++) {
                  List<class_3222> rank = new ArrayList<>(chasers.subList(r * 12, Math.min(chasers.size(), (r + 1) * 12)));
                  rank.sort(Comparator.comparingDouble(bx -> (bx.method_23317() - ccx) * pxs + (bx.method_23321() - ccz) * pzs));
                  double half = (rank.size() - 1) / 2.0;

                  for (int k = 0; k < rank.size(); k++) {
                     slots.put(rank.get(k).method_5667(), new double[]{(k - half) * 2.2, r * 2.5});
                  }
               }

               return new ChaseSpread.Plan(tick, fx, fz, slots);
            }
         }
      }
   }

   private record Plan(long tick, double fx, double fz, Map<UUID, double[]> slots) {
   }
}
