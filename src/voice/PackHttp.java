package vexbot.voice;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.platform.Internals;

public final class PackHttp {
   static final String PATH = "/vexbot-voice/";
   private static final Map<String, Function<String, byte[]>> ROUTES = new ConcurrentHashMap<>();
   private static final String ACCEPT = "vexbot_voice_accept";
   private static final String SNIFF = "vexbot_voice_http";
   private static final byte[] GET = "GET ".getBytes(StandardCharsets.US_ASCII);
   private static final int MAX_REQUEST = 16384;
   private static volatile ServerSocket local;

   public static void route(String prefix, Function<String, byte[]> provider) {
      if (prefix != null && provider != null) {
         ROUTES.put(prefix, provider);
      }
   }

   private PackHttp() {
   }

   public static void install(MinecraftServer server) {
      List<ChannelFuture> channels = Internals.get().serverChannels(server);
      List<ChannelFuture> copy;
      synchronized (channels) {
         copy = new ArrayList<>(channels);
      }

      for (ChannelFuture f : copy) {
         Channel ch = f.channel();
         if (ch != null && ch.isOpen() && ch.pipeline().get("vexbot_voice_accept") == null) {
            try {
               ch.pipeline().addFirst("vexbot_voice_accept", new PackHttp.AcceptHook());
            } catch (IllegalArgumentException var7) {
            }
         }
      }
   }

   static String url(class_3222 player, String sha1, String override) {
      return urlFor(player, "/vexbot-voice/", sha1 + ".zip", override);
   }

   public static String urlFor(class_3222 player, String prefix, String name, String override) {
      String hostPort;
      if (override != null && !override.isBlank()) {
         hostPort = override.strip();
      } else if (!(player.field_13987.method_48107() instanceof InetSocketAddress)) {
         int port = localPort();
         if (port < 0) {
            return null;
         }

         hostPort = "127.0.0.1:" + port;
      } else {
         hostPort = Internals.get().joinAddress(player);
      }

      return hostPort == null ? null : "http://" + hostPort + prefix + name;
   }

   static void stop() {
      ServerSocket s = local;
      local = null;
      if (s != null) {
         try {
            s.close();
         } catch (IOException var2) {
         }
      }
   }

   private static synchronized int localPort() {
      ServerSocket s = local;
      if (s != null && !s.isClosed()) {
         return s.getLocalPort();
      } else {
         try {
            s = new ServerSocket(0, 8, InetAddress.getLoopbackAddress());
         } catch (IOException var3) {
            vexbot.VexBot.LOGGER.warn("[VexBot] Could not open a local socket for the voice-line pack: {}", var3.toString());
            return -1;
         }

         local = s;
         Thread t = new Thread(() -> serveLocal(s), "VexBot voice-line pack");
         t.setDaemon(true);
         t.start();
         return s.getLocalPort();
      }
   }

   private static void serveLocal(ServerSocket server) {
      while (!server.isClosed()) {
         try (Socket c = server.accept()) {
            c.setSoTimeout(5000);
            InputStream in = c.getInputStream();
            StringBuilder head = new StringBuilder();

            int b;
            while (head.length() < 16384 && (b = in.read()) >= 0) {
               head.append((char)b);
               if (head.length() >= 4 && head.substring(head.length() - 4).equals("\r\n\r\n")) {
                  break;
               }
            }

            int eol = head.indexOf("\r\n");
            if (eol >= 0) {
               byte[][] reply = reply(head.substring(0, eol));
               OutputStream out = c.getOutputStream();
               out.write(reply[0]);
               out.write(reply[1]);
               out.flush();
            }
         } catch (IOException var10) {
            if (server.isClosed()) {
               return;
            }
         }
      }
   }

   private static byte[][] reply(String requestLine) {
      String[] parts = requestLine.split(" ");
      String path = parts.length > 1 ? parts[1] : "";
      int q = path.indexOf(63);
      if (q >= 0) {
         path = path.substring(0, q);
      }

      byte[] body = path.startsWith("/vexbot-voice/") ? VoiceLines.packBytes(path.substring("/vexbot-voice/".length())) : null;
      if (body == null) {
         for (Entry<String, Function<String, byte[]>> e : ROUTES.entrySet()) {
            if (path.startsWith(e.getKey())) {
               body = e.getValue().apply(path.substring(e.getKey().length()));
               break;
            }
         }
      }

      String status = body != null ? "200 OK" : "404 Not Found";
      if (body == null) {
         body = "Not found\n".getBytes(StandardCharsets.US_ASCII);
      }

      byte[] head = ("HTTP/1.1 "
            + status
            + "\r\nContent-Type: "
            + (status.startsWith("200") ? "application/zip" : "text/plain")
            + "\r\nContent-Length: "
            + body.length
            + "\r\nCache-Control: no-cache\r\nConnection: close\r\n\r\n")
         .getBytes(StandardCharsets.US_ASCII);
      return new byte[][]{head, body};
   }

   private static final class AcceptHook extends ChannelInboundHandlerAdapter {
      public void channelRead(ChannelHandlerContext ctx, Object msg) {
         if (msg instanceof Channel child) {
            try {
               child.pipeline().addFirst("vexbot_voice_http", new PackHttp.Sniffer());
            } catch (RuntimeException var5) {
               vexbot.VexBot.LOGGER.debug("[VexBot] voice pack hook skipped a connection: {}", var5.toString());
            }
         }

         ctx.fireChannelRead(msg);
      }
   }

   private static final class Sniffer extends ChannelInboundHandlerAdapter {
      private ByteBuf seen;

      public void channelRead(ChannelHandlerContext ctx, Object msg) {
         if (msg instanceof ByteBuf in) {
            if (this.seen == null) {
               this.seen = ctx.alloc().buffer(Math.max(64, in.readableBytes()));
            }

            this.seen.writeBytes(in);
            in.release();
            int n = this.seen.readableBytes();

            for (int i = 0; i < Math.min(PackHttp.GET.length, n); i++) {
               if (this.seen.getByte(this.seen.readerIndex() + i) != PackHttp.GET[i]) {
                  ByteBuf b = this.seen;
                  this.seen = null;
                  this.passOn(ctx, b);
                  return;
               }
            }

            if (n >= PackHttp.GET.length) {
               String request = this.seen.toString(this.seen.readerIndex(), n, StandardCharsets.ISO_8859_1);
               int end = request.indexOf("\r\n\r\n");
               if (end < 0) {
                  if (n > 16384) {
                     ctx.close();
                  }
               } else {
                  this.seen.release();
                  this.seen = null;
                  if (ctx.pipeline().get("timeout") != null) {
                     ctx.pipeline().remove("timeout");
                  }

                  byte[][] reply = PackHttp.reply(request.substring(0, request.indexOf("\r\n")));
                  ctx.write(Unpooled.wrappedBuffer(reply[0]));
                  ctx.writeAndFlush(Unpooled.wrappedBuffer(reply[1])).addListener(ChannelFutureListener.CLOSE);
               }
            }
         } else {
            this.passOn(ctx, msg);
         }
      }

      private void passOn(ChannelHandlerContext ctx, Object msg) {
         ctx.pipeline().remove(this);
         ctx.fireChannelRead(msg);
      }

      public void handlerRemoved(ChannelHandlerContext ctx) {
         if (this.seen != null) {
            this.seen.release();
            this.seen = null;
         }
      }
   }
}
