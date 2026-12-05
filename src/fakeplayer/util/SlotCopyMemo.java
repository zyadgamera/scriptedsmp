package vexbot.fakeplayer.util;

import com.google.common.base.Supplier;
import net.minecraft.class_1799;

public final class SlotCopyMemo implements Supplier<class_1799> {
   private class_1799 source;
   private class_1799 copy;
   private boolean copied;

   public SlotCopyMemo reset(class_1799 source) {
      this.source = source;
      this.copy = null;
      this.copied = false;
      return this;
   }

   public class_1799 get() {
      if (!this.copied) {
         this.copy = this.source.method_7972();
         this.copied = true;
      }

      return this.copy;
   }
}
