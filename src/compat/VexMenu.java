package vexbot.compat;

import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1713;
import net.minecraft.class_3917;
import vexbot.i18n.VexLang;

public abstract class VexMenu extends VexMenuBase {
   private class_1713 current;

   protected VexMenu(class_3917<?> type, int containerId, class_1661 viewer) {
      super(type, containerId, viewer);
   }

   public final void method_7593(int slotId, int button, class_1713 type, class_1657 player) {
      this.current = type;

      try {
         boolean quick = type == class_1713.field_7794;
         VexLang.run(player, () -> this.vexClicked(slotId, button, quick, player));
      } finally {
         this.current = null;
      }
   }

   protected abstract void vexClicked(int var1, int var2, boolean var3, class_1657 var4);

   protected final boolean isPlainClick() {
      return this.current == class_1713.field_7790 || this.current == class_1713.field_7794;
   }

   protected final void vanillaClick(int slotId, int button, class_1657 player) {
      super.method_7593(slotId, button, this.current, player);
   }
}
