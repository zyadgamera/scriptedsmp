package vexbot.update;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.class_2168;
import net.minecraft.class_2170;
import net.minecraft.class_2561;
import net.minecraft.class_2583;
import net.minecraft.class_3222;
import net.minecraft.class_2558.class_10608;
import net.minecraft.class_2568.class_10613;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vexbot.fakeplayer.bot.BotPlayer;
import vexbot.i18n.VexText;
import vexbot.platform.Platform;

public final class UpdateNotice {
   private static final Logger LOGGER = LoggerFactory.getLogger("VexBot-Update");
   private static final String PROJECT = "vexbot";
   private static final String API = "https://api.modrinth.com/v2/project/vexbot/version";
   private static final long RECHECK_MS = 21600000L;
   private static volatile String newer = null;
   private static final Map<UUID, String> TOLD = new ConcurrentHashMap<>();
   private static volatile boolean started = false;
   private static volatile String loggedFor = null;

   private UpdateNotice() {
   }

   public static void onServerStarted(MinecraftServer server) {
      if (!started) {
         started = true;
         String mc = server.method_3827();
         Thread t = new Thread(() -> loop(mc), "VexBot-UpdateCheck");
         t.setDaemon(true);
         t.start();
      }
   }

   private static void loop(String mc) {
      while (true) {
         try {
            check(mc);
         } catch (Exception var3) {
            LOGGER.debug("[Update] check failed: {}", var3.toString());
         }

         try {
            Thread.sleep(21600000L);
         } catch (InterruptedException var2) {
            return;
         }
      }
   }

   private static void check(String mc) throws Exception {
      String running = base(Platform.get().modVersion());
      String loader = Platform.get().loaderName().toLowerCase(Locale.ROOT);
      String url = "https://api.modrinth.com/v2/project/vexbot/version?loaders=" + enc("[\"" + loader + "\"]") + "&game_versions=" + enc("[\"" + mc + "\"]");
      HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10L)).build();
      HttpRequest req = HttpRequest.newBuilder(URI.create(url))
         .timeout(Duration.ofSeconds(15L))
         .header("User-Agent", "VexBot/" + running + " (update check)")
         .GET()
         .build();
      HttpResponse<String> res = client.send(req, BodyHandlers.ofString());
      if (res.statusCode() == 200) {
         JsonElement root = JsonParser.parseString(res.body());
         if (root.isJsonArray()) {
            String best = null;

            for (JsonElement el : (JsonArray)root) {
               JsonObject v = el.getAsJsonObject();
               String type = v.has("version_type") ? v.get("version_type").getAsString() : "release";
               if (!type.equals("alpha") && (!v.has("status") || v.get("status").getAsString().equals("listed"))) {
                  String num = base(v.get("version_number").getAsString());
                  if (best == null || compare(num, best) > 0) {
                     best = num;
                  }
               }
            }

            if (best != null && compare(best, running) > 0) {
               newer = best;
               if (!best.equals(loggedFor)) {
                  loggedFor = best;
                  LOGGER.info(
                     "[VexBot] A new version of VexBot is out: {} (this server runs {}). Update it on Modrinth: {}",
                     new Object[]{best, running, link(mc, loader)}
                  );
               }
            } else {
               newer = null;
            }
         }
      }
   }

   public static void join(class_3222 player, MinecraftServer server) {
      String version = newer;
      if (version != null && player != null && !(player instanceof BotPlayer)) {
         try {
            class_2168 src = player.method_64396();
            if (server.method_3816() && !class_2170.method_71774(class_2170.field_31839).method_75032(src)) {
               return;
            }

            if (version.equals(TOLD.get(player.method_5667()))) {
               return;
            }

            TOLD.put(player.method_5667(), version);
            String running = base(Platform.get().modVersion());
            String url = link(server.method_3827(), Platform.get().loaderName().toLowerCase(Locale.ROOT));
            server.execute(() -> send(src, version, running, url));
         } catch (RuntimeException var6) {
            LOGGER.debug("[Update] join notice failed: {}", var6.toString());
         }
      }
   }

   private static void send(class_2168 src, String version, String running, String url) {
      src.method_45068(VexText.literal(src, "§8[§6VexBot§8] §eThere's a new version of VexBot: §f" + version + " §7(you have " + running + ")"));
      src.method_45068(VexText.literal(src, "§7Go to Modrinth to update your version:"));
      class_2561 link = VexText.literal(src, "§9§nClick to open VexBot on Modrinth")
         .method_27696(class_2583.field_24360.method_10958(new class_10608(URI.create(url))).method_10949(new class_10613(class_2561.method_43470("§7" + url))));
      src.method_45068(link);
   }

   static String link(String mc, String loader) {
      return "https://modrinth.com/mod/vexbot/versions?g=" + enc(mc) + "&l=" + enc(loader);
   }

   static String base(String v) {
      if (v == null) {
         return "0";
      } else {
         int plus = v.indexOf(43);
         String s = (plus >= 0 ? v.substring(0, plus) : v).trim();
         int dash = s.indexOf(45);
         return dash >= 0 ? s.substring(0, dash) : s;
      }
   }

   static int compare(String a, String b) {
      String[] x = a.split("\\.");
      String[] y = b.split("\\.");

      for (int i = 0; i < Math.max(x.length, y.length); i++) {
         int p = i < x.length ? num(x[i]) : 0;
         int q = i < y.length ? num(y[i]) : 0;
         if (p != q) {
            return Integer.compare(p, q);
         }
      }

      return 0;
   }

   private static int num(String s) {
      try {
         return Integer.parseInt(s.replaceAll("[^0-9].*$", ""));
      } catch (NumberFormatException var2) {
         return 0;
      }
   }

   private static String enc(String s) {
      return URLEncoder.encode(s, StandardCharsets.UTF_8);
   }
}
