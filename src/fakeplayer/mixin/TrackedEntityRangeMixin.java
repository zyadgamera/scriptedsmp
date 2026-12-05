package vexbot.fakeplayer.mixin;

import java.util.Collections;
import net.minecraft.class_1297;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(
   targets = {"net/minecraft/class_3898$class_3208"},
   priority = 1001
)
public abstract class TrackedEntityRangeMixin {
   @Redirect(
      method = {"method_22844"},
      require = 0,
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_1297;method_5736()Ljava/lang/Iterable;"
      )
   )
   private Iterable<class_1297> vexbot$noPassengerStream(class_1297 entity) {
      return (Iterable<class_1297>)(entity.method_5685().isEmpty() ? Collections.emptyList() : entity.method_5736());
   }
}
