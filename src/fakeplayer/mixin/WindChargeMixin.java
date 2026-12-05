package vexbot.fakeplayer.mixin;

import net.minecraft.class_8956;
import net.minecraft.class_1937.class_7867;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin({class_8956.class})
public abstract class WindChargeMixin {
   @ModifyArg(
      method = {"method_55055"},
      require = 0,
      expect = 0,
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_1937;method_8454(Lnet/minecraft/class_1297;Lnet/minecraft/class_1282;Lnet/minecraft/class_5362;DDDFZLnet/minecraft/class_1937$class_7867;Lnet/minecraft/class_2394;Lnet/minecraft/class_2394;Lnet/minecraft/class_6012;Lnet/minecraft/class_6880;)V"
      ),
      index = 8
   )
   private class_7867 windChargeNoTrigger(class_7867 original) {
      return original;
   }
}
