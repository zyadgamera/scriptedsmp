package vexbot.fakeplayer.mixin;

import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({class_3222.class})
public interface ServerPlayerAccessor {
   @Accessor("field_13995")
   MinecraftServer getServer();
}
