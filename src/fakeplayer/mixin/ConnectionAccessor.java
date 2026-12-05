package vexbot.fakeplayer.mixin;

import io.netty.channel.Channel;
import net.minecraft.class_2535;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import vexbot.fakeplayer.bot.connection.ClientConnectionInterface;

@Mixin({class_2535.class})
public interface ConnectionAccessor extends ClientConnectionInterface {
   @Accessor("field_11651")
   @Override
   void setChannel(Channel var1);
}
