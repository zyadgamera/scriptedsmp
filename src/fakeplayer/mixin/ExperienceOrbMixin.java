package vexbot.fakeplayer.mixin;

import net.minecraft.class_1297;
import net.minecraft.class_1299;
import net.minecraft.class_1303;
import net.minecraft.class_1657;
import net.minecraft.class_1937;
import net.minecraft.class_3222;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({class_1303.class})
public abstract class ExperienceOrbMixin extends class_1297 {
   @Shadow
   private int field_27009;

   public ExperienceOrbMixin(class_1299<?> type, class_1937 world) {
      super(type, world);
   }

   @Shadow
   protected abstract int method_35051(class_3222 var1, int var2);

   @Shadow
   public abstract int method_5919();

   @Inject(
      method = {"method_5694"},
      at = {@At("HEAD")}
   )
   private void addXP(class_1657 player, CallbackInfo ci) {
   }
}
