package vexbot.bot.ai;

import net.minecraft.class_1268;
import net.minecraft.class_1764;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_3222;
import net.minecraft.class_9278;
import net.minecraft.class_9334;
import vexbot.util.InventoryUtils;

public final class CrossbowHelper {
   public static final int POST_FIRE_COOLDOWN_TICKS = 35;

   private CrossbowHelper() {
   }

   public static class_1799 selectedStack(class_3222 bot) {
      return bot.method_31548().method_5438(InventoryUtils.selected(bot.method_31548()));
   }

   public static boolean isCharged(class_3222 bot) {
      return class_1764.method_7781(selectedStack(bot));
   }

   public static void clearCharge(class_3222 bot) {
      int slot = InventoryUtils.selected(bot.method_31548());
      class_1799 stack = bot.method_31548().method_5438(slot);
      if (stack.method_31574(class_1802.field_8399) && class_1764.method_7781(stack)) {
         class_1799 cleared = stack.method_7972();
         cleared.method_57379(class_9334.field_49649, class_9278.field_49298);
         bot.method_31548().method_5447(slot, cleared);
      }
   }

   public static boolean fireIfCharged(class_3222 bot) {
      class_1799 stack = selectedStack(bot);
      if (stack.method_31574(class_1802.field_8399) && class_1764.method_7781(stack)) {
         bot.field_13974.method_14256(bot, bot.method_51469(), stack, class_1268.field_5808);
         clearCharge(bot);
         return true;
      } else {
         return false;
      }
   }
}
