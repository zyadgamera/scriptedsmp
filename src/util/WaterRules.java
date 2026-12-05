package vexbot.util;

import net.minecraft.class_12206;
import net.minecraft.class_1937;
import net.minecraft.class_2338;

public final class WaterRules {
   private WaterRules() {
   }

   public static boolean evaporates(class_1937 level, class_2338 pos) {
      return Boolean.TRUE.equals(level.method_75728().method_75697(class_12206.field_63755, pos));
   }
}
