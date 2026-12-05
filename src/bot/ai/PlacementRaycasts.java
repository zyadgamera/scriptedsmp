package vexbot.bot.ai;

import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3959;
import net.minecraft.class_3965;
import net.minecraft.class_239.class_240;
import net.minecraft.class_3959.class_242;
import net.minecraft.class_3959.class_3960;

public final class PlacementRaycasts {
   private PlacementRaycasts() {
   }

   public static boolean canSeePlacement(class_3222 bot, class_2338 pos) {
      class_3218 from = bot.method_51469();
      if (from instanceof class_3218) {
         class_243 var7 = bot.method_33571();
         class_243 to = class_243.method_24953(pos);
         class_3965 hit = from.method_17742(new class_3959(var7, to, class_3960.field_17558, class_242.field_1348, bot));
         if (hit.method_17783() != class_240.field_1332) {
            return true;
         } else {
            class_2338 blocked = hit.method_17777();
            return blocked.equals(pos) || blocked.equals(pos.method_10074());
         }
      } else {
         return false;
      }
   }
}
