package vexbot.bot.ai;

import net.minecraft.class_1294;
import net.minecraft.class_3222;

public final class MaceSmashGates {
   private MaceSmashGates() {
   }

   public static boolean botMayUseSmashFallBonus(class_3222 bot) {
      return !bot.method_6059(class_1294.field_5906);
   }
}
