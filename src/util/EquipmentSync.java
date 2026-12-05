package vexbot.util;

import net.minecraft.class_3222;
import vexbot.platform.Internals;

public final class EquipmentSync {
   private EquipmentSync() {
   }

   public static void syncNow(class_3222 bot) {
      Internals.get().detectEquipmentUpdates(bot);
   }
}
