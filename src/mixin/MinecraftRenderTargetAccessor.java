package vexbot.mixin;

import net.minecraft.class_1297;
import net.minecraft.class_276;
import net.minecraft.class_310;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({class_310.class})
public interface MinecraftRenderTargetAccessor {
   @Mutable
   @Accessor("field_1689")
   void vexbot$setMainRenderTarget(class_276 var1);

   @Accessor("field_1719")
   void vexbot$setCameraEntity(class_1297 var1);
}
