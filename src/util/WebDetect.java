package vexbot.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.class_1297;
import net.minecraft.class_1923;
import net.minecraft.class_1937;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_238;
import net.minecraft.class_239;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_2826;
import net.minecraft.class_3532;
import net.minecraft.class_3959;
import net.minecraft.class_2338.class_2339;
import net.minecraft.class_239.class_240;
import net.minecraft.class_3959.class_242;
import net.minecraft.class_3959.class_3960;
import vexbot.fakeplayer.bot.BotPlayer;

public final class WebDetect {
   private static final Predicate<class_2680> IS_WEB = s -> s.method_27852(class_2246.field_10343);
   private static final double[] HIT_FY = new double[]{0.1, 0.35, 0.6, 0.85, 0.98};
   private static final double[] HIT_FW = new double[]{0.02, 0.5, 0.98};
   private static final double[] AIM_FY = new double[]{0.6, 0.85, 0.35, 0.95, 0.15};
   private static final double[] AIM_FW = new double[]{0.5, 0.2, 0.8};

   private WebDetect() {
   }

   public static boolean touchingWeb(class_1297 entity) {
      return firstWeb(entity) != null;
   }

   public static class_2338 firstWeb(class_1297 entity) {
      if (entity instanceof BotPlayer bp && !bp.stuckInBlock()) {
         return null;
      } else {
         class_1937 level = entity.method_73183();
         class_238 box = entity.method_5829();
         int minX = class_3532.method_15357(box.field_1323);
         int maxX = class_3532.method_15357(box.field_1320);
         int minY = class_3532.method_15357(box.field_1322);
         int maxY = class_3532.method_15357(box.field_1325);
         int minZ = class_3532.method_15357(box.field_1321);
         int maxZ = class_3532.method_15357(box.field_1324);
         if (!sectionsMayHoldWeb(level, minX, minY, minZ, maxX, maxY, maxZ)) {
            return null;
         } else {
            class_2339 pos = new class_2339();

            for (int y = minY; y <= maxY; y++) {
               for (int x = minX; x <= maxX; x++) {
                  for (int z = minZ; z <= maxZ; z++) {
                     pos.method_10103(x, y, z);
                     if (level.method_8320(pos).method_27852(class_2246.field_10343)) {
                        return pos.method_10062();
                     }
                  }
               }
            }

            return null;
         }
      }
   }

   public static boolean webBlocksHit(class_1297 attacker, class_1297 target) {
      class_1937 level = attacker.method_73183();
      class_243 eye = attacker.method_33571();
      class_238 box = target.method_5829();
      int minX = class_3532.method_15357(Math.min(eye.field_1352, box.field_1323));
      int maxX = class_3532.method_15357(Math.max(eye.field_1352, box.field_1320));
      int minY = class_3532.method_15357(Math.min(eye.field_1351, box.field_1322));
      int maxY = class_3532.method_15357(Math.max(eye.field_1351, box.field_1325));
      int minZ = class_3532.method_15357(Math.min(eye.field_1350, box.field_1321));
      int maxZ = class_3532.method_15357(Math.max(eye.field_1350, box.field_1324));
      if (!sectionsMayHoldWeb(level, minX, minY, minZ, maxX, maxY, maxZ)) {
         return false;
      } else {
         List<class_238> webs = null;
         class_2339 pos = new class_2339();

         for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
               for (int z = minZ; z <= maxZ; z++) {
                  pos.method_10103(x, y, z);
                  if (level.method_8320(pos).method_27852(class_2246.field_10343)) {
                     class_238 web = new class_238(pos);
                     if (web.method_1006(eye)) {
                        return true;
                     }

                     if (webs == null) {
                        webs = new ArrayList<>();
                     }

                     webs.add(web);
                  }
               }
            }
         }

         if (webs == null) {
            return false;
         } else {
            class_243 look = eye.method_1019(attacker.method_5828(1.0F).method_1021(eye.method_1022(box.method_1005()) + 2.0));
            Optional<class_243> aimed = box.method_992(eye, look);
            if (aimed.isPresent() && clearOf(webs, eye, aimed.get())) {
               return false;
            } else {
               for (double fy : HIT_FY) {
                  for (double fx : HIT_FW) {
                     for (double fz : HIT_FW) {
                        class_243 p = new class_243(
                           box.field_1323 + box.method_17939() * fx, box.field_1322 + box.method_17940() * fy, box.field_1321 + box.method_17941() * fz
                        );
                        if (clearOf(webs, eye, p)) {
                           return false;
                        }
                     }
                  }
               }

               return true;
            }
         }
      }
   }

   public static class_243 clearAimPoint(class_1297 attacker, class_1297 target) {
      class_1937 level = attacker.method_73183();
      class_243 eye = attacker.method_33571();
      class_238 box = target.method_5829();

      for (double fy : AIM_FY) {
         for (double fx : AIM_FW) {
            for (double fz : AIM_FW) {
               class_243 p = new class_243(
                  box.field_1323 + box.method_17939() * fx, box.field_1322 + box.method_17940() * fy, box.field_1321 + box.method_17941() * fz
               );
               class_239 hit = level.method_17742(new class_3959(eye, p, class_3960.field_17559, class_242.field_1348, attacker));
               if (hit.method_17783() == class_240.field_1333) {
                  return p;
               }
            }
         }
      }

      return null;
   }

   private static boolean clearOf(List<class_238> webs, class_243 from, class_243 to) {
      for (class_238 web : webs) {
         if (web.method_992(from, to).isPresent()) {
            return false;
         }
      }

      return true;
   }

   private static boolean sectionsMayHoldWeb(class_1937 level, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
      if (level.method_27982()) {
         return true;
      } else {
         int lo = Math.max(minY, level.method_31607());
         int hi = Math.min(maxY, level.method_31600());
         if (lo > hi) {
            return false;
         } else {
            int loSection = level.method_31602(lo);
            int hiSection = level.method_31602(hi);

            for (int cx = minX >> 4; cx <= maxX >> 4; cx++) {
               for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
                  if (class_1923.method_76803(cx, cz)) {
                     class_2826[] sections = level.method_8497(cx, cz).method_12006();

                     for (int i = Math.max(0, loSection); i <= Math.min(hiSection, sections.length - 1); i++) {
                        if (sections[i].method_19523(IS_WEB)) {
                           return true;
                        }
                     }
                  }
               }
            }

            return false;
         }
      }
   }
}
