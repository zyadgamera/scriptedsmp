package vexbot.fakeplayer.mixin;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.class_3193;
import net.minecraft.class_3898;
import net.minecraft.class_3898.class_3208;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin({class_3898.class})
public interface ChunkMapAccessor {
   @Accessor("field_18242")
   Int2ObjectMap<class_3208> getEntityMap();

   @Invoker("method_17216")
   class_3193 invokeGetVisibleChunkIfPresent(long var1);
}
