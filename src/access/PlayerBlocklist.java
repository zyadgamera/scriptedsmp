package vexbot.access;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import net.minecraft.class_2168;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;

public final class PlayerBlocklist {
   public static final String URL = "https://mods.icondice.org/vexbot-extensions/vexbot-blocked.json";
   private static final Path CACHE = Path.of("config", "vexbot-blocked.json");
   private static final Set<String> BUILT_IN = Set.of();
   private static final int REFRESH_TICKS = 36000;
   private static volatile Set<String> names = BUILT_IN;
   private static boolean cacheLoaded;
   private static int ticks;

   private PlayerBlocklist() {
   }

   public static boolean isBlocked(String name) {
      loadCache();
      return name != null && names.contains(name.toLowerCase(Locale.ROOT));
   }

   public static boolean isBlocked(class_2168 src) {
      class_3222 p = src.method_44023();
      return p != null && isBlocked(p.method_7334().name());
   }

   public static boolean isVexBotCommand(String line) {
      if (line == null) {
         return false;
      } else {
         String s = line.strip().toLowerCase(Locale.ROOT);
         if (s.startsWith("/")) {
            s = s.substring(1);
         }

         if (s.startsWith("vexbot:")) {
            s = s.substring(7);
         }

         return s.equals("vexbot") || s.startsWith("vexbot ");
      }
   }

   public static String refusal(String name) {
      return "[VexBot] §c" + name + " can't run VexBot commands.";
   }

   public static void onServerStarted(MinecraftServer server) {
      refreshAsync();
   }

   public static void tick(MinecraftServer server) {
      if (++ticks >= 36000) {
         ticks = 0;
         refreshAsync();
      }
   }

   private static synchronized void loadCache() {
      if (!cacheLoaded) {
         cacheLoaded = true;

         try {
            if (Files.isRegularFile(CACHE)) {
               names = parse(Files.readString(CACHE));
            }
         } catch (Exception var1) {
         }
      }
   }

   private static void refreshAsync() {
      loadCache();
      HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10L)).followRedirects(Redirect.NORMAL).build();
      HttpRequest req = HttpRequest.newBuilder(URI.create("https://mods.icondice.org/vexbot-extensions/vexbot-blocked.json"))
         .timeout(Duration.ofSeconds(15L))
         .header("User-Agent", "VexBot")
         .GET()
         .build();
      http.sendAsync(req, BodyHandlers.ofString()).thenAccept(res -> {
         if (res.statusCode() == 200) {
            try {
               Set<String> fresh = parse(res.body());
               names = fresh;
               Files.createDirectories(CACHE.getParent());
               Files.writeString(CACHE, res.body());
            } catch (Exception var2) {
               vexbot.VexBot.LOGGER.debug("[VexBot] block list not updated: {}", var2.toString());
            }
         }
      }).exceptionally(t -> null);
   }

   private static Set<String> parse(String json) {
      JsonElement root = JsonParser.parseString(json);
      JsonArray arr = root.isJsonArray() ? root.getAsJsonArray() : ((JsonObject)root).getAsJsonArray("players");
      HashSet<String> out = new HashSet<>();

      for (JsonElement e : arr) {
         out.add(e.getAsString().strip().toLowerCase(Locale.ROOT));
      }

      return Set.copyOf(out);
   }
}
