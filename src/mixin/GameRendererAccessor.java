package vexbot.mixin;

import net.minecraft.class_11228;
import net.minecraft.class_11246;
import net.minecraft.class_757;
import net.minecraft.class_758;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({class_757.class})
public interface GameRendererAccessor {
   @Accessor("field_59965")
   class_11228 vexbot$guiRenderer();

   @Accessor("field_59966")
   class_11246 vexbot$guiRenderState();

   @Accessor("field_60793")
   class_758 vexbot$fogRenderer();
}
