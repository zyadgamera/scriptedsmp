package vexbot.fakeplayer.mixin;

import net.minecraft.class_1297;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({class_1297.class})
public interface EntityAccessor {
   @Accessor("field_44873")
   boolean getOnGroundNoBlocks();

   @Accessor("field_44873")
   void setOnGroundNoBlocks(boolean var1);
}
