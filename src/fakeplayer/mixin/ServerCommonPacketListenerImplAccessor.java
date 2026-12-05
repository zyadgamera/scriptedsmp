package vexbot.fakeplayer.mixin;

import net.minecraft.class_8609;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({class_8609.class})
public interface ServerCommonPacketListenerImplAccessor {
   @Accessor("field_45019")
   void setLatency(int var1);
}
