package vexbot.util;

import net.minecraft.class_3222;
import vexbot.compat.McCompat;
import vexbot.fakeplayer.bot.BotPlayer;

public final class BotIdentity {
   private BotIdentity() {
   }

   public static boolean isBot(class_3222 p) {
      return p instanceof BotPlayer || McCompat.tags(p).contains("vexbot");
   }
}
