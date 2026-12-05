package vexbot.compat;

import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1706;
import net.minecraft.class_1713;
import net.minecraft.class_3914;

public abstract class VexAnvilMenu extends class_1706 {
   protected VexAnvilMenu(int containerId, class_1661 inv, class_3914 access) {
      super(containerId, inv, access);
   }

   public final void method_7593(int slotId, int button, class_1713 type, class_1657 player) {
      boolean plain = type == class_1713.field_7790 || type == class_1713.field_7794;
      if (!this.interceptClick(slotId, plain, player)) {
         super.method_7593(slotId, button, type, player);
      }
   }

   protected abstract boolean interceptClick(int var1, boolean var2, class_1657 var3);
}
