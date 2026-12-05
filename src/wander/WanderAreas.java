package vexbot.wander;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.class_2338;
import net.minecraft.class_2398;
import net.minecraft.class_243;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;

public final class WanderAreas {
   public static final int MIN_RADIUS = 3;
   public static final int MAX_RADIUS = 64;
   private static final String FILE = "vexbot_wander.json";
   private static final Map<String, WanderAreas.Area> AREAS = new ConcurrentHashMap<>();
   private static final int GROW_TICKS = 20;
   private static final int HOLD_TICKS = 160;
   private static final List<WanderAreas.Preview> PREVIEWS = new ArrayList<>();

   private WanderAreas() {
   }

   private static String key(String botName) {
      return botName.toLowerCase(Locale.ROOT);
   }

   public static WanderAreas.Area get(String botName) {
      return AREAS.get(key(botName));
   }

   public static void set(MinecraftServer server, String botName, WanderAreas.Area area) {
      AREAS.put(key(botName), area);
      save(server);
   }

   public static boolean clear(MinecraftServer server, String botName) {
      boolean had = AREAS.remove(key(botName)) != null;
      if (had) {
         save(server);
      }

      return had;
   }

   public static void load(MinecraftServer server) {
      AREAS.clear();
      Path p = server.method_3831().resolve("vexbot_wander.json");
      if (Files.exists(p)) {
         try {
            JsonObject root = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();

            for (Entry<String, JsonElement> e : root.entrySet()) {
               JsonObject a = e.getValue().getAsJsonObject();
               AREAS.put(
                  e.getKey(),
                  new WanderAreas.Area(
                     a.get("dim").getAsString(),
                     a.get("x").getAsDouble(),
                     a.get("y").getAsDouble(),
                     a.get("z").getAsDouble(),
                     Math.max(3, Math.min(64, a.get("r").getAsInt()))
                  )
               );
            }
         } catch (Exception var6) {
            vexbot.VexBot.LOGGER.warn("[VexBot] Could not read {}: {}", "vexbot_wander.json", var6.toString());
         }
      }
   }

   private static void save(MinecraftServer server) {
      JsonObject root = new JsonObject();
      AREAS.forEach((name, a) -> {
         JsonObject o = new JsonObject();
         o.addProperty("dim", a.dimension());
         o.addProperty("x", a.x());
         o.addProperty("y", a.y());
         o.addProperty("z", a.z());
         o.addProperty("r", a.radius());
         root.add(name, o);
      });

      try {
         Files.writeString(server.method_3831().resolve("vexbot_wander.json"), root.toString(), StandardCharsets.UTF_8);
      } catch (Exception var3) {
         vexbot.VexBot.LOGGER.warn("[VexBot] Could not write {}: {}", "vexbot_wander.json", var3.toString());
      }
   }

   public static void preview(class_3218 level, class_243 centre, int radius) {
      int points = ringPoints(radius);
      double[] ys = new double[points];

      for (int i = 0; i < points; i++) {
         double a = (Math.PI * 2) * i / points;
         ys[i] = groundY(level, centre.field_1352 + Math.cos(a) * radius, centre.field_1351, centre.field_1350 + Math.sin(a) * radius);
      }

      synchronized (PREVIEWS) {
         PREVIEWS.add(new WanderAreas.Preview(level, centre, radius, ys, level.method_8503().method_3780()));
      }
   }

   private static int ringPoints(int radius) {
      return Math.max(24, Math.min(360, radius * 6));
   }

   private static double groundY(class_3218 level, double x, double y, double z) {
      int bx = (int)Math.floor(x);
      int bz = (int)Math.floor(z);
      int by = (int)Math.floor(y);

      for (int dy = 4; dy >= -8; dy--) {
         class_2338 feet = new class_2338(bx, by + dy, bz);
         if (!level.method_8320(feet.method_10074()).method_26220(level, feet.method_10074()).method_1110()
            && level.method_8320(feet).method_26220(level, feet).method_1110()) {
            return feet.method_10264() + 0.15;
         }
      }

      return y + 0.15;
   }

   public static void tick(MinecraftServer server) {
      int now = server.method_3780();
      if ((now & 3) == 0) {
         synchronized (PREVIEWS) {
            Iterator<WanderAreas.Preview> it = PREVIEWS.iterator();

            while (it.hasNext()) {
               WanderAreas.Preview p = it.next();
               int age = now - p.startTick();
               if (age > 180) {
                  it.remove();
               } else {
                  double frac = Math.min(1.0, age / 20.0);
                  double r = Math.max(0.5, p.radius() * frac);
                  int n = p.ys().length;

                  for (class_3222 viewer : p.level().method_18456()) {
                     if (!(viewer.method_73189().method_1022(p.centre()) > p.radius() + 96)) {
                        for (int i = 0; i < n; i++) {
                           double a = (Math.PI * 2) * i / n;
                           double x = p.centre().field_1352 + Math.cos(a) * r;
                           double z = p.centre().field_1350 + Math.sin(a) * r;
                           double y = frac < 1.0 ? groundY(p.level(), x, p.centre().field_1351, z) : p.ys()[i];
                           p.level().method_14166(viewer, class_2398.field_11211, true, true, x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
                        }

                        if (frac >= 1.0) {
                           p.level()
                              .method_14166(
                                 viewer,
                                 class_2398.field_11211,
                                 true,
                                 true,
                                 p.centre().field_1352,
                                 p.centre().field_1351 + 0.3,
                                 p.centre().field_1350,
                                 3,
                                 0.15,
                                 0.3,
                                 0.15,
                                 0.0
                              );
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public record Area(String dimension, double x, double y, double z, int radius) {
      public class_243 centre() {
         return new class_243(this.x, this.y, this.z);
      }

      public class_2338 centreBlock() {
         return class_2338.method_49637(this.x, this.y, this.z);
      }
   }

   private record Preview(class_3218 level, class_243 centre, int radius, double[] ys, int startTick) {
   }
}
