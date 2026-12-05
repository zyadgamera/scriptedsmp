package vexbot.fakeplayer.bot.connection;

import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import net.minecraft.class_2535;
import net.minecraft.class_2547;
import net.minecraft.class_2596;
import net.minecraft.class_2598;
import net.minecraft.class_9127;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import vexbot.platform.Internals;

public class BotClientConnection extends class_2535 {
   private static final String[] VANILLA_HANDLERS = new String[]{
      "timeout", "splitter", "decoder", "prepender", "encoder", "unbundler", "bundler", "packet_handler"
   };

   public BotClientConnection(class_2598 p) {
      super(p);
      Internals.get().setConnectionChannel(this, botChannel());
   }

   private static EmbeddedChannel botChannel() {
      EmbeddedChannel ch = new BotClientConnection.FakeChannel();
      ch.pipeline().addLast("vexbot_sink", new ChannelOutboundHandlerAdapter() {
         public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) {
            ReferenceCountUtil.release(msg);
            promise.trySuccess();
         }
      });

      for (String name : VANILLA_HANDLERS) {
         ch.pipeline().addLast(name, new ChannelDuplexHandler());
      }

      return ch;
   }

   public void method_10757() {
   }

   public void method_52906(@NonNull class_2596<?> packet, @Nullable ChannelFutureListener channelFutureListener, boolean bl) {
   }

   public void method_10768() {
   }

   public void method_52912(@NonNull class_2547 packetListener) {
   }

   public <T extends class_2547> void method_56330(@NonNull class_9127<T> protocolInfo, @NonNull T packetListener) {
   }

   static final class FakeChannel extends EmbeddedChannel {
   }
}
