package vexbot.fakeplayer.bot;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.nick.NickManager;
import vexbot.platform.Platform;

public final class LateSkins {
   private static final String PROFILES_HOST = System.getProperty("minecraft.api.profiles.host", "https://api.mojang.com");
   private static final String SESSION_HOST = System.getProperty("minecraft.api.session.host", "https://sessionserver.mojang.com");
   private static final long ID_GAP_MS = 1000L;
   private static final long SKIN_GAP_MIN_MS = 350L;
   private static final long SKIN_GAP_MAX_MS = 2000L;
   private static final long PAUSE_MIN_MS = 30000L;
   private static final long PAUSE_MAX_MS = 120000L;
   private static final long SWEEP_MS = 15000L;
   private static final long KEEP_DAYS = 30L;
   private static final int KEEP_MAX = 5000;
   private static final Map<String, String[]> SKINS = new ConcurrentHashMap<>();
   private static volatile boolean loaded;
   private static volatile boolean dirty;
   private static volatile long savedAt;
   private static final Map<String, String> WAITING = new LinkedHashMap<>();
   private static final ArrayDeque<String> NEED_SKIN = new ArrayDeque<>();
   private static final Map<String, UUID> IDS = new ConcurrentHashMap<>();
   private static final Set<String> NO_SKIN = ConcurrentHashMap.newKeySet();
   private static Thread worker;
   private static volatile MinecraftServer server;
   private static long skinGap = 350L;
   private static long pause = 30000L;
   private static int doneSinceLog;
   private static int successes;
   private static long lastProgress;

   private LateSkins() {
   }

   static GameProfile withRemembered(GameProfile profile) {
      if (profile != null && profile.name() != null && !hasTextures(profile)) {
         load();
         String[] skin = SKINS.get(profile.name().toLowerCase(Locale.ROOT));
         if (skin == null) {
            return profile;
         } else {
            try {
               return BotPlayer.withTextures(profile, skin[0], skin[1]);
            } catch (Throwable var3) {
               return profile;
            }
         }
      } else {
         return profile;
      }
   }

   static boolean has(String name) {
      load();
      return name != null && SKINS.containsKey(name.toLowerCase(Locale.ROOT));
   }

   static void remember(String name, GameProfile resolved) {
      if (name != null && resolved != null) {
         Iterator var2 = resolved.properties().get("textures").iterator();
         if (var2.hasNext()) {
            Property p = (Property)var2.next();
            put(name.toLowerCase(Locale.ROOT), p.value(), p.signature());
         }
      }
   }

   static void joined(MinecraftServer srv, BotPlayer bot) {
      try {
         if (hasTextures(bot.method_7334())) {
            return;
         }

         String name = bot.method_7334().name();
         String key = name.toLowerCase(Locale.ROOT);
         if (BotPlayer.knownNoAccount(key) || NO_SKIN.contains(key)) {
            return;
         }

         server = srv;
         synchronized (WAITING) {
            if (WAITING.putIfAbsent(key, name) != null) {
               return;
            }

            if (worker == null) {
               worker = new Thread(LateSkins::run, "VexBot Skins");
               worker.setDaemon(true);
               worker.start();
            }

            WAITING.notifyAll();
         }
      } catch (Throwable var7) {
         vexbot.VexBot.LOGGER.debug("[VexBot] skin queue: {}", var7.toString());
      }
   }

   static boolean hasTextures(GameProfile profile) {
      return profile != null && !profile.properties().get("textures").isEmpty();
   }

   public static int waiting() {
      synchronized (WAITING) {
         return WAITING.size();
      }
   }

   private static void run() {
      long lastIds = 0L;
      long lastSkin = 0L;
      long lastSweep = System.currentTimeMillis();

      while (true) {
         try {
            List<String> idBatch = new ArrayList<>();
            String skinKey = null;
            if (System.currentTimeMillis() - lastSweep >= 15000L) {
               lastSweep = System.currentTimeMillis();
               MinecraftServer srv = server;
               if (srv != null && srv.method_3806()) {
                  srv.execute(() -> sweep(srv));
               }
            }

            synchronized (WAITING) {
               if (WAITING.isEmpty()) {
                  if (doneSinceLog > 0) {
                     vexbot.VexBot.LOGGER.info("[VexBot] Skins: the last {} waiting bot skin(s) are on.", doneSinceLog);
                     doneSinceLog = 0;
                  }

                  save(true);
                  WAITING.wait(15000L);
                  continue;
               }

               long now = System.currentTimeMillis();
               if (!NEED_SKIN.isEmpty() && now - lastSkin >= skinGap) {
                  skinKey = NEED_SKIN.poll();
               } else if (now - lastIds >= 1000L) {
                  for (String key : WAITING.keySet()) {
                     if (!IDS.containsKey(key)) {
                        UUID id = BotPlayer.knownId(key);
                        if (id != null) {
                           IDS.put(key, id);
                           NEED_SKIN.add(key);
                        } else {
                           idBatch.add(key);
                           if (idBatch.size() == 10) {
                              break;
                           }
                        }
                     }
                  }
               }
            }

            if (skinKey != null) {
               lastSkin = System.currentTimeMillis();
               if (!fetchSkin(skinKey)) {
                  slowDown(skinKey, null);
               }
            } else if (!idBatch.isEmpty()) {
               lastIds = System.currentTimeMillis();
               if (!fetchIds(idBatch)) {
                  slowDown(null, idBatch);
               }
            } else {
               Thread.sleep(50L);
            }
         } catch (InterruptedException var17) {
            return;
         } catch (Throwable var18) {
            vexbot.VexBot.LOGGER.debug("[VexBot] skin queue: {}", var18.toString());

            try {
               Thread.sleep(5000L);
            } catch (InterruptedException var15) {
               return;
            }
         }
      }
   }

   private static void slowDown(String skinKey, List<String> idBatch) throws InterruptedException {
      synchronized (WAITING) {
         if (skinKey != null && WAITING.containsKey(skinKey)) {
            NEED_SKIN.addFirst(skinKey);
         }
      }

      long wait = pause;
      pause = Math.min(120000L, pause * 2L);
      skinGap = Math.min(2000L, skinGap * 3L / 2L);
      successes = 0;
      vexbot.VexBot.LOGGER.info("[VexBot] Skins: Mojang asked to slow down. {} bot skin(s) still to fetch, carrying on in {} s.", waiting(), wait / 1000L);
      Thread.sleep(wait);
   }

   private static void succeeded() {
      if (++successes >= 20) {
         successes = 0;
         pause = 30000L;
         skinGap = Math.max(350L, skinGap * 4L / 5L);
      }
   }

   private static boolean fetchIds(List<String> keys) {
      try {
         JsonArray body = new JsonArray();
         synchronized (WAITING) {
            for (String k : keys) {
               body.add(WAITING.getOrDefault(k, k));
            }
         }

         HttpURLConnection c = open(PROFILES_HOST + "/minecraft/profile/lookup/bulk/byname");
         c.setRequestMethod("POST");
         c.setDoOutput(true);
         c.setRequestProperty("Content-Type", "application/json");
         c.getOutputStream().write(body.toString().getBytes(StandardCharsets.UTF_8));
         int code = c.getResponseCode();
         if (code != 200) {
            drain(c);
            return false;
         } else {
            InputStreamReader in = new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8);

            JsonElement root;
            try {
               root = JsonParser.parseReader(in);
            } catch (Throwable var12) {
               try {
                  in.close();
               } catch (Throwable var11) {
                  var12.addSuppressed(var11);
               }

               throw var12;
            }

            in.close();
            HashMap var19 = new HashMap();
            if (root.isJsonArray()) {
               for (JsonElement el : root.getAsJsonArray()) {
                  JsonObject o = el.getAsJsonObject();
                  var19.put(o.get("name").getAsString().toLowerCase(Locale.ROOT), dashed(o.get("id").getAsString()));
               }
            }

            synchronized (WAITING) {
               for (String k : keys) {
                  UUID id = (UUID)var19.get(k);
                  if (id != null) {
                     IDS.put(k, id);
                     BotPlayer.rememberId(k, id);
                     if (WAITING.containsKey(k)) {
                        NEED_SKIN.add(k);
                     }
                  } else {
                     BotPlayer.rememberNoAccount(k);
                     WAITING.remove(k);
                  }
               }
            }

            succeeded();
            return true;
         }
      } catch (Exception var15) {
         return false;
      }
   }

   private static boolean fetchSkin(String key) {
      UUID id = IDS.get(key);
      String name;
      synchronized (WAITING) {
         name = WAITING.get(key);
      }

      if (id != null && name != null) {
         try {
            HttpURLConnection c = open(SESSION_HOST + "/session/minecraft/profile/" + id.toString().replace("-", "") + "?unsigned=false");
            int code = c.getResponseCode();
            if (code == 204 || code == 404) {
               drain(c);
               NO_SKIN.add(key);
               done(key);
               return true;
            } else if (code != 200) {
               drain(c);
               return false;
            } else {
               InputStreamReader in = new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8);

               JsonObject o;
               try {
                  o = JsonParser.parseReader(in).getAsJsonObject();
               } catch (Throwable var12) {
                  try {
                     in.close();
                  } catch (Throwable var11) {
                     var12.addSuppressed(var11);
                  }

                  throw var12;
               }

               in.close();
               String var16 = null;
               String signature = null;
               if (o.has("properties")) {
                  for (JsonElement el : o.getAsJsonArray("properties")) {
                     JsonObject p = el.getAsJsonObject();
                     if ("textures".equals(p.get("name").getAsString())) {
                        var16 = p.get("value").getAsString();
                        signature = p.has("signature") ? p.get("signature").getAsString() : null;
                     }
                  }
               }

               if (var16 == null) {
                  NO_SKIN.add(key);
               }

               if (var16 != null) {
                  put(key, var16, signature);
                  String v = var16;
                  String s = signature;
                  MinecraftServer srv = server;
                  if (srv != null) {
                     srv.execute(() -> wear(srv, name, v, s));
                  }
               }

               done(key);
               succeeded();
               return true;
            }
         } catch (Exception var14) {
            return false;
         }
      } else {
         done(key);
         return true;
      }
   }

   private static void done(String key) {
      synchronized (WAITING) {
         WAITING.remove(key);
         doneSinceLog++;
         long now = System.currentTimeMillis();
         if (!WAITING.isEmpty() && now - lastProgress >= 30000L) {
            lastProgress = now;
            vexbot.VexBot.LOGGER.info("[VexBot] Skins: {} more bot skin(s) fetched, {} still to go.", doneSinceLog, WAITING.size());
            doneSinceLog = 0;
         }
      }

      IDS.remove(key);
      save(false);
   }

   private static void wear(MinecraftServer srv, String name, String value, String signature) {
      try {
         if (!(srv.method_3760().method_14566(name) instanceof BotPlayer bot && !bot.method_31481())) {
            return;
         }

         if (hasTextures(bot.method_7334()) || NickManager.isNicked(bot)) {
            return;
         }

         bot.wearTextures(value, signature);
      } catch (Throwable var6) {
         vexbot.VexBot.LOGGER.debug("[VexBot] skin for {}: {}", name, var6.toString());
      }
   }

   private static void sweep(MinecraftServer srv) {
      try {
         int worn = 0;

         for (class_3222 p : new ArrayList(srv.method_3760().method_14571())) {
            if (p instanceof BotPlayer bot && !bot.method_31481() && !hasTextures(bot.method_7334()) && !NickManager.isNicked(bot)) {
               String[] skin = SKINS.get(bot.method_7334().name().toLowerCase(Locale.ROOT));
               if (skin == null) {
                  joined(srv, bot);
               } else if (worn++ < 40) {
                  bot.wearTextures(skin[0], skin[1]);
               }
            }
         }
      } catch (Throwable var6) {
         vexbot.VexBot.LOGGER.debug("[VexBot] skin sweep: {}", var6.toString());
      }
   }

   private static HttpURLConnection open(String url) throws IOException {
      HttpURLConnection c = (HttpURLConnection)URI.create(url).toURL().openConnection();
      c.setConnectTimeout(8000);
      c.setReadTimeout(8000);
      c.setRequestProperty("User-Agent", "VexBot (bot skins)");
      c.setRequestProperty("Accept", "application/json");
      return c;
   }

   private static void drain(HttpURLConnection c) {
      try (InputStream in = c.getErrorStream()) {
         if (in != null) {
            in.readAllBytes();
         }
      } catch (Exception var6) {
      }
   }

   private static UUID dashed(String hex) {
      return hex.contains("-") ? UUID.fromString(hex) : UUID.fromString(hex.replaceFirst("(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})", "$1-$2-$3-$4-$5"));
   }

   private static void put(String key, String value, String signature) {
      load();
      if (value != null && !value.isEmpty() && (SKINS.size() < 5000 || SKINS.containsKey(key))) {
         SKINS.put(key, new String[]{value, signature == null ? "" : signature, Long.toString(LocalDate.now().toEpochDay())});
         dirty = true;
      }
   }

   private static Path file() {
      return Platform.get().configDir().resolve("vexbot_skins.json");
   }

   private static synchronized void load() {
      if (!loaded) {
         loaded = true;

         try {
            Path f = file();
            if (!Files.isRegularFile(f)) {
               return;
            }

            long today = LocalDate.now().toEpochDay();
            JsonObject o = JsonParser.parseString(Files.readString(f)).getAsJsonObject();

            for (Entry<String, JsonElement> e : o.entrySet()) {
               JsonArray a = e.getValue().getAsJsonArray();
               if (today - a.get(2).getAsLong() < 30L) {
                  SKINS.put(e.getKey(), new String[]{a.get(0).getAsString(), a.get(1).getAsString(), a.get(2).getAsString()});
               }
            }
         } catch (Exception var7) {
            vexbot.VexBot.LOGGER.warn("[VexBot] Could not read vexbot_skins.json: {}", var7.toString());
         }
      }
   }

   public static synchronized void save(boolean force) {
      long now = System.currentTimeMillis();
      if (loaded && dirty && (force || now - savedAt >= 20000L)) {
         savedAt = now;
         dirty = false;

         try {
            JsonObject o = new JsonObject();
            SKINS.forEach((name, s) -> {
               JsonArray a = new JsonArray();
               a.add(s[0]);
               a.add(s[1]);
               a.add(Long.parseLong(s[2]));
               o.add(name, a);
            });
            Files.writeString(file(), o.toString());
         } catch (Exception var4) {
            vexbot.VexBot.LOGGER.warn("[VexBot] Could not write vexbot_skins.json: {}", var4.toString());
         }
      }
   }
}
