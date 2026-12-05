package vexbot.util;

import net.minecraft.class_1268;
import net.minecraft.class_1324;
import net.minecraft.class_2960;
import net.minecraft.class_3222;
import net.minecraft.class_5134;
import net.minecraft.class_9334;

public final class UseSlowdown {
   private static final class_2960 SPEED_ID = class_2960.method_60656("vexbot_use_slow");

   private UseSlowdown() {
   }

   public static void tick(class_3222 bot) {
      if (bot != null) {
         class_1324 attr = bot.method_5996(class_5134.field_23719);
         if (attr != null) {
            attr.method_6200(SPEED_ID);
            boolean using = bot.method_6115() && bot.method_6058() == class_1268.field_5808 && !bot.method_6030().method_57826(class_9334.field_63632);
            if (using) {
               bot.method_5728(false);
            }
         }
      }
   }

   public static void clear(class_3222 bot) {
      if (bot != null) {
         class_1324 attr = bot.method_5996(class_5134.field_23719);
         if (attr != null) {
            attr.method_6200(SPEED_ID);
         }
      }
   }
}
