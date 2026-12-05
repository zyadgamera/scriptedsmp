package vexbot.fakeplayer.mixin;

import com.google.common.base.Supplier;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.class_1703;
import net.minecraft.class_1799;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import vexbot.fakeplayer.util.SlotCopyMemo;

@Mixin({class_1703.class})
public abstract class AbstractContainerMenuMixin {
   @WrapOperation(
      method = {"method_7623"},
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Lcom/google/common/base/Suppliers;memoize(Lcom/google/common/base/Supplier;)Lcom/google/common/base/Supplier;"
      )}
   )
   private Supplier<class_1799> vexbot$reuseSlotCopy(
      Supplier<class_1799> delegate,
      Operation<Supplier<class_1799>> original,
      @Local(ordinal = 0) class_1799 stack,
      @Share("vexbot$slotCopy") LocalRef<SlotCopyMemo> memo
   ) {
      SlotCopyMemo m = (SlotCopyMemo)memo.get();
      if (m == null) {
         m = new SlotCopyMemo();
         memo.set(m);
      }

      return m.reset(stack);
   }
}
