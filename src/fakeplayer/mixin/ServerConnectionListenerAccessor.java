package vexbot.fakeplayer.mixin;

import io.netty.channel.ChannelFuture;
import java.util.List;
import net.minecraft.class_3242;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({class_3242.class})
public interface ServerConnectionListenerAccessor {
   @Accessor("field_14106")
   List<ChannelFuture> vexbot$channels();
}
