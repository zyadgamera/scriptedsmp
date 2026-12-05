package vexbot.voice;

import java.net.SocketAddress;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;

public final class JoinAddresses {
   private static final int MAX = 512;
   private static final Map<SocketAddress, String> BY_SOCKET = Collections.synchronizedMap(new LinkedHashMap<SocketAddress, String>(16, 0.75F, false) {
      @Override
      protected boolean removeEldestEntry(Entry<SocketAddress, String> eldest) {
         return this.size() > 512;
      }
   });

   private JoinAddresses() {
   }

   public static void remember(SocketAddress socket, String host, int port) {
      if (socket != null && host != null) {
         int nul = host.indexOf(0);
         if (nul >= 0) {
            host = host.substring(0, nul);
         }

         host = host.strip();
         if (host.endsWith(".")) {
            host = host.substring(0, host.length() - 1);
         }

         if (!host.isEmpty() && port > 0 && port <= 65535) {
            BY_SOCKET.put(socket, hostPort(host, port));
         }
      }
   }

   public static String of(SocketAddress socket) {
      return socket == null ? null : BY_SOCKET.get(socket);
   }

   public static String hostPort(String host, int port) {
      return (host.indexOf(58) >= 0 && !host.startsWith("[") ? "[" + host + "]" : host) + ":" + port;
   }
}
