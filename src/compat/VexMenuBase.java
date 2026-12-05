package vexbot.compat;

import net.minecraft.class_1661;
import net.minecraft.class_1703;
import net.minecraft.class_3917;

public abstract class VexMenuBase extends class_1703 {
   protected final class_1661 viewer;

   protected VexMenuBase(class_3917<?> type, int containerId, class_1661 viewer) {
      super(type, containerId);
      this.viewer = viewer;
   }
}
