package vexbot.gui;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.class_1661;
import net.minecraft.class_1703;

final class BukkitCompat {
   private BukkitCompat() {
   }

   static void setMenuPlayer(class_1703 menu, class_1661 playerInventory) {
      try {
         Method getBukkitEntity = playerInventory.field_7546.getClass().getMethod("getBukkitEntity");
         Object craftPlayer = getBukkitEntity.invoke(playerInventory.field_7546);
         Field playerField = class_1703.class.getDeclaredField("player");
         playerField.setAccessible(true);
         playerField.set(menu, craftPlayer);
      } catch (Exception var5) {
      }
   }
}
