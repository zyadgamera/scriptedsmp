package vexbot.bot.ai;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.class_1268;
import net.minecraft.class_1293;
import net.minecraft.class_1294;
import net.minecraft.class_1657;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_243;
import net.minecraft.class_3222;
import net.minecraft.class_3902;
import net.minecraft.class_9334;

public final class StunSlamDummy {
   private static final double DIVE_HEIGHT_MIN = 3.0;
   private static final double DIVE_HORIZ_SQR = 12.25;
   private static final double HOLD_HORIZ_SQR = 20.25;
   private static final double LAND_HEIGHT = 0.5;
   private static final double SCAN_RANGE_SQR = 100.0;
   private static final Map<UUID, UUID> HOLDING = new ConcurrentHashMap<>();

   private StunSlamDummy() {
   }

   public static void tick(class_3222 bot) {
      class_243 dm = bot.method_18798();
      if (dm.field_1352 != 0.0 || dm.field_1350 != 0.0) {
         bot.method_18800(0.0, Math.min(0.0, dm.field_1351), 0.0);
      }

      bot.method_5728(false);
      class_1799 off = bot.method_6079();
      if (!off.method_31574(class_1802.field_8255)) {
         class_1799 shield = new class_1799(class_1802.field_8255);
         shield.method_57379(class_9334.field_49630, class_3902.field_17274);
         bot.method_31548().method_5447(40, shield);
      }

      if (!bot.method_6059(class_1294.field_5907)) {
         bot.method_6092(new class_1293(class_1294.field_5907, -1, 4, false, false));
      }

      class_1657 threat = resolveThreat(bot);
      if (threat != null) {
         lookAt(bot, threat);
      }

      if (!bot.method_7357().method_7904(bot.method_6079())) {
         if (!bot.method_6115() || bot.method_6058() != class_1268.field_5810) {
            bot.method_6019(class_1268.field_5810);
         }
      }
   }

   private static class_1657 resolveThreat(class_3222 bot) {
      UUID held = HOLDING.get(bot.method_5667());
      if (held != null) {
         class_1657 var4 = bot.method_51469().method_18470(held);
         class_1657 p = var4 instanceof class_1657 ? var4 : null;
         if (p != null && stillDescending(bot, p)) {
            return p;
         }

         HOLDING.remove(bot.method_5667());
      }

      class_1657 fresh = findDiveThreat(bot);
      if (fresh != null) {
         HOLDING.put(bot.method_5667(), fresh.method_5667());
      }

      return fresh;
   }

   private static boolean stillDescending(class_3222 bot, class_1657 p) {
      if (p.method_5805() && !p.method_7325()) {
         double dx = p.method_23317() - bot.method_23317();
         double dz = p.method_23321() - bot.method_23321();
         if (dx * dx + dz * dz > 20.25) {
            return false;
         } else if (!carriesMaceOrSpear(p)) {
            return false;
         } else {
            boolean atGround = p.method_24828() || p.method_23318() - bot.method_23318() <= 0.5;
            return !atGround;
         }
      } else {
         return false;
      }
   }

   private static class_1657 findDiveThreat(class_3222 bot) {
      class_1657 best = null;
      double bestSqr = 100.0;

      for (class_1657 p : bot.method_51469().method_18456()) {
         if (p != bot && p.method_5805() && !p.method_7325()) {
            double sqr = p.method_5858(bot);
            if (!(sqr > bestSqr) && !(p.method_23318() - bot.method_23318() < 3.0)) {
               double dx = p.method_23317() - bot.method_23317();
               double dz = p.method_23321() - bot.method_23321();
               if (!(dx * dx + dz * dz > 12.25) && !(p.method_18798().field_1351 >= -0.08) && carriesMaceOrSpear(p)) {
                  bestSqr = sqr;
                  best = p;
               }
            }
         }
      }

      return best;
   }

   public static boolean carriesMaceOrSpear(class_1657 p) {
      for (int i = 0; i < 36; i++) {
         if (isMaceOrSpear(p.method_31548().method_5438(i))) {
            return true;
         }
      }

      return isMaceOrSpear(p.method_6079()) || isMaceOrSpear(p.method_6047());
   }

   public static boolean isMaceOrSpear(class_1799 s) {
      return s.method_31574(class_1802.field_49814) || s.method_57826(class_9334.field_63631);
   }

   private static void lookAt(class_3222 bot, class_1657 p) {
      double dx = p.method_23317() - bot.method_33571().field_1352;
      double dy = p.method_23318() + p.method_17682() * 0.5 - bot.method_33571().field_1351;
      double dz = p.method_23321() - bot.method_33571().field_1350;
      double horiz = Math.sqrt(dx * dx + dz * dz);
      float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
      float pitch = (float)(-Math.toDegrees(Math.atan2(dy, horiz)));
      bot.method_36456(yaw);
      bot.method_36457(pitch);
      bot.field_6241 = yaw;
      bot.field_6283 = yaw;
   }
}
