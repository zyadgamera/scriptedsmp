package vexbot.stats;

import com.google.gson.JsonObject;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpClient.Version;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.platform.Platform;
import vexbot.util.BotIdentity;

public final class VipWatch {
   private static final String ENDPOINT = System.getProperty("vexbot.watch.url", "https://api-mods.icondice.org/rest/v1/rpc/watch_ping");
   private static final String API_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJyb2xlIjoiYW5vbiIsImlzcyI6InN1cGFiYXNlIiwiaWF0IjoxNzQwMDAwMDAwLCJleHAiOjIwNDAwMDAwMDB9.H0owtzLy4NCkueVY-IE2AMDNBc58oUQnW4NsCbbA9-M";
   private static final int SCHEMA = 1;
   private static final Duration TIMEOUT = Duration.ofSeconds(6L);
   private static final Set<String> WATCH = Set.of("theobaldthebird", "wemmbu", "flamefrags", "parrotx2", "spokeishere", "sb737");
   private static final Map<String, Long> LAST = new ConcurrentHashMap<>();
   private static final long JOIN_DEDUP_MS = 60000L;
   private static final long COMMAND_DEDUP_MS = 1500L;
   private static final HttpClient HTTP = HttpClient.newBuilder().version(Version.HTTP_1_1).connectTimeout(TIMEOUT).followRedirects(Redirect.NORMAL).build();

   private VipWatch() {
   }

   private static String watched(class_3222 p) {
      if (p != null && !BotIdentity.isBot(p)) {
         String name = p.method_7334().name();
         if (name == null) {
            return null;
         } else {
            return WATCH.contains(name.toLowerCase(Locale.ROOT)) ? name : null;
         }
      } else {
         return null;
      }
   }

   public static void join(class_3222 player, MinecraftServer server) {
      String name = watched(player);
      if (name != null && server != null) {
         if (!deduped("join|" + name.toLowerCase(Locale.ROOT), 60000L)) {
            ping("join", name, null, server);
         }
      }
   }

   public static void command(class_3222 player, String sub, MinecraftServer server) {
      String name = watched(player);
      if (name != null && server != null) {
         String s = sub == null ? "" : sub.toLowerCase(Locale.ROOT);
         if (!deduped("cmd|" + name.toLowerCase(Locale.ROOT) + "|" + s, 1500L)) {
            ping("command", name, sub, server);
         }
      }
   }

   private static boolean deduped(String key, long windowMs) {
      long now = System.currentTimeMillis();
      Long prev = LAST.put(key, now);
      if (LAST.size() > 256) {
         LAST.clear();
      }

      return prev != null && now - prev < windowMs;
   }

   private static void ping(String kind, String player, String sub, MinecraftServer server) {
      String body;
      try {
         JsonObject o = new JsonObject();
         o.addProperty("schema", 1);
         o.addProperty("kind", kind);
         o.addProperty("player", player);
         if (sub != null && !sub.isEmpty()) {
            o.addProperty("command", sub);
         }

         o.addProperty("install", Stats.installId(server));
         o.addProperty("mod_version", modVersion());
         o.addProperty("mc_version", server.method_3827());
         o.addProperty("platform", "Paper".equalsIgnoreCase(Platform.get().loaderName()) ? "paper" : "fabric");
         o.addProperty("motd", motd(server));
         o.addProperty("players_online", server.method_3788());
         o.addProperty("ts", System.currentTimeMillis());
         JsonObject wrapper = new JsonObject();
         wrapper.add("p", o);
         body = wrapper.toString();
      } catch (Throwable var8) {
         return;
      }

      try {
         HttpRequest req = HttpRequest.newBuilder(URI.create(ENDPOINT))
            .timeout(TIMEOUT)
            .header("Content-Type", "application/json")
            .header(
               "apikey",
               "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJyb2xlIjoiYW5vbiIsImlzcyI6InN1cGFiYXNlIiwiaWF0IjoxNzQwMDAwMDAwLCJleHAiOjIwNDAwMDAwMDB9.H0owtzLy4NCkueVY-IE2AMDNBc58oUQnW4NsCbbA9-M"
            )
            .header(
               "Authorization",
               "Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJyb2xlIjoiYW5vbiIsImlzcyI6InN1cGFiYXNlIiwiaWF0IjoxNzQwMDAwMDAwLCJleHAiOjIwNDAwMDAwMDB9.H0owtzLy4NCkueVY-IE2AMDNBc58oUQnW4NsCbbA9-M"
            )
            .POST(BodyPublishers.ofString(body, StandardCharsets.UTF_8))
            .build();
         HTTP.sendAsync(req, BodyHandlers.discarding());
      } catch (Throwable var7) {
      }
   }

   private static String motd(MinecraftServer server) {
      try {
         String m = server.method_3818();
         if (m == null) {
            return "";
         } else {
            m = m.replace('\n', ' ').trim();
            return m.length() > 80 ? m.substring(0, 80) : m;
         }
      } catch (Throwable var2) {
         return "";
      }
   }

   private static String modVersion() {
      String v = Platform.get().modVersion();
      int cut = v.length();

      for (int i = 0; i < v.length(); i++) {
         char c = v.charAt(i);
         if (c == '+' || c == '-' || c == ' ') {
            cut = i;
            break;
         }
      }

      return v.substring(0, cut);
   }
}
