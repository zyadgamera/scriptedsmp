package vexbot.kit;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map.Entry;
import java.util.stream.Stream;
import net.minecraft.class_1661;
import net.minecraft.class_1730;
import net.minecraft.class_1799;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;

public final class KitManager {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final int KIT_SIZE = 41;
   private static final int ENDER_SIZE = 27;
   private static final String ENDER_KEY = "ender";

   private KitManager() {
   }

   public static String sanitize(String name) {
      return name.replaceAll("[^a-zA-Z0-9_\\-]", "_");
   }

   private static Path kitDir(MinecraftServer server) {
      Path dir = server.method_3831().resolve("vexbot_kits");

      try {
         Files.createDirectories(dir);
      } catch (IOException var3) {
      }

      return dir;
   }

   private static Path kitFile(MinecraftServer server, String name) {
      return kitDir(server).resolve(sanitize(name) + ".json");
   }

   private static Path iconFile(MinecraftServer server, String name) {
      return kitDir(server).resolve(sanitize(name) + ".icon.json");
   }

   public static void save(MinecraftServer server, class_3222 player, String name, boolean withEnder) {
      class_1661 inv = player.method_31548();
      JsonObject root = new JsonObject();

      for (int i = 0; i < 41; i++) {
         class_1799 stack = inv.method_5438(i);
         if (!stack.method_7960()) {
            JsonElement el = ItemJson.encode(server, stack);
            if (el != null) {
               root.add(String.valueOf(i), el);
            }
         }
      }

      if (withEnder) {
         JsonObject ender = new JsonObject();
         class_1730 ec = player.method_7274();

         for (int ix = 0; ix < Math.min(27, ec.method_5439()); ix++) {
            class_1799 stack = ec.method_5438(ix);
            if (!stack.method_7960()) {
               JsonElement el = ItemJson.encode(server, stack);
               if (el != null) {
                  ender.add(String.valueOf(ix), el);
               }
            }
         }

         root.add("ender", ender);
      }

      try {
         Files.writeString(kitFile(server, name), GSON.toJson(root));
      } catch (IOException var11) {
         vexbot.VexBot.LOGGER.error("[VexBot] Failed to save kit '{}'", name, var11);
      }
   }

   public static class_1799[] load(MinecraftServer server, String name) {
      Path file = kitFile(server, name);
      if (!Files.exists(file)) {
         return null;
      } else {
         class_1799[] stacks = new class_1799[41];
         Arrays.fill(stacks, class_1799.field_8037);

         try {
            JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();

            for (Entry<String, JsonElement> entry : root.entrySet()) {
               int slot;
               try {
                  slot = Integer.parseInt(entry.getKey());
               } catch (NumberFormatException var9) {
                  continue;
               }

               if (slot >= 0 && slot < 41) {
                  stacks[slot] = ItemJson.decode(server, entry.getValue());
               }
            }

            return stacks;
         } catch (IllegalStateException | JsonParseException | IOException var10) {
            vexbot.VexBot.LOGGER.error("[VexBot] Failed to load kit '{}'", name, var10);
            return null;
         }
      }
   }

   public static class_1799[] loadEnder(MinecraftServer server, String name) {
      Path file = kitFile(server, name);
      if (!Files.exists(file)) {
         return null;
      } else {
         try {
            JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            if (root.has("ender") && root.get("ender").isJsonObject()) {
               class_1799[] stacks = new class_1799[27];
               Arrays.fill(stacks, class_1799.field_8037);

               for (Entry<String, JsonElement> entry : root.getAsJsonObject("ender").entrySet()) {
                  int slot;
                  try {
                     slot = Integer.parseInt(entry.getKey());
                  } catch (NumberFormatException var9) {
                     continue;
                  }

                  if (slot >= 0 && slot < 27) {
                     stacks[slot] = ItemJson.decode(server, entry.getValue());
                  }
               }

               return stacks;
            } else {
               return null;
            }
         } catch (IllegalStateException | JsonParseException | IOException var10) {
            vexbot.VexBot.LOGGER.error("[VexBot] Failed to load ender chest of kit '{}'", name, var10);
            return null;
         }
      }
   }

   public static void applyEnder(class_3222 player, class_1799[] stacks) {
      if (stacks != null) {
         class_1730 ec = player.method_7274();
         int n = Math.min(27, ec.method_5439());

         for (int i = 0; i < n; i++) {
            class_1799 stack = i < stacks.length ? stacks[i] : class_1799.field_8037;
            ec.method_5447(i, stack.method_7960() ? class_1799.field_8037 : stack.method_7972());
         }
      }
   }

   public static void apply(class_3222 player, class_1799[] stacks) {
      class_1661 inv = player.method_31548();
      inv.method_5448();

      for (int i = 0; i < 41; i++) {
         class_1799 stack = i < stacks.length ? stacks[i] : class_1799.field_8037;
         inv.method_5447(i, stack.method_7960() ? class_1799.field_8037 : stack.method_7972());
      }
   }

   public static boolean give(MinecraftServer server, class_3222 target, String name) {
      class_1799[] stacks = load(server, name);
      if (stacks == null) {
         return false;
      } else {
         apply(target, stacks);
         applyEnder(target, loadEnder(server, name));
         return true;
      }
   }

   public static boolean update(MinecraftServer server, class_3222 player, String name, Boolean withEnder) {
      if (!exists(server, name)) {
         return false;
      } else {
         save(server, player, name, withEnder != null ? withEnder : hasEnder(server, name));
         return true;
      }
   }

   public static boolean hasEnder(MinecraftServer server, String name) {
      return loadEnder(server, name) != null;
   }

   public static boolean setEnder(MinecraftServer server, String name, class_3222 from) {
      Path file = kitFile(server, name);
      if (!Files.exists(file)) {
         return false;
      } else {
         try {
            JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            root.remove("ender");
            if (from != null) {
               JsonObject ender = new JsonObject();
               class_1730 ec = from.method_7274();

               for (int i = 0; i < Math.min(27, ec.method_5439()); i++) {
                  class_1799 stack = ec.method_5438(i);
                  if (!stack.method_7960()) {
                     JsonElement el = ItemJson.encode(server, stack);
                     if (el != null) {
                        ender.add(String.valueOf(i), el);
                     }
                  }
               }

               root.add("ender", ender);
            }

            Files.writeString(file, GSON.toJson(root));
            return true;
         } catch (IllegalStateException | JsonParseException | IOException var10) {
            vexbot.VexBot.LOGGER.error("[VexBot] Failed to change the ender chest of kit '{}'", name, var10);
            return false;
         }
      }
   }

   public static boolean delete(MinecraftServer server, String name) {
      try {
         deleteIcon(server, name);
         return Files.deleteIfExists(kitFile(server, name));
      } catch (IOException var3) {
         vexbot.VexBot.LOGGER.error("[VexBot] Failed to delete kit '{}'", name, var3);
         return false;
      }
   }

   public static String rename(MinecraftServer server, String from, String to) {
      String src = sanitize(from);
      String dst = sanitize(to);
      if (dst.isEmpty()) {
         return "That name isn't usable.";
      } else if (!exists(server, src)) {
         return "No kit called '" + from + "'.";
      } else if (exists(server, dst)) {
         return "A kit called '" + to + "' already exists.";
      } else if (src.equalsIgnoreCase(dst)) {
         return "That's already its name.";
      } else {
         Path dir = kitDir(server);

         try {
            Files.move(dir.resolve(src + ".json"), dir.resolve(dst + ".json"));
         } catch (Exception var8) {
            return "Couldn't rename the kit file: " + var8.getMessage();
         }

         try {
            Path icon = dir.resolve(src + ".icon.json");
            if (Files.exists(icon)) {
               Files.move(icon, dir.resolve(dst + ".icon.json"));
            }
         } catch (Exception var7) {
         }

         return null;
      }
   }

   public static void saveIcon(MinecraftServer server, String kitName, class_1799 icon) {
      JsonElement el = ItemJson.encode(server, icon);
      if (el != null) {
         try {
            Files.writeString(iconFile(server, kitName), GSON.toJson(el));
         } catch (IOException var5) {
            vexbot.VexBot.LOGGER.error("[VexBot] Failed to save icon for kit '{}'", kitName, var5);
         }
      }
   }

   public static class_1799 loadIcon(MinecraftServer server, String kitName) {
      Path file = iconFile(server, kitName);
      if (!Files.exists(file)) {
         return class_1799.field_8037;
      } else {
         try {
            JsonElement el = JsonParser.parseString(Files.readString(file));
            return ItemJson.decode(server, el);
         } catch (IllegalStateException | JsonParseException | IOException var4) {
            return class_1799.field_8037;
         }
      }
   }

   public static void deleteIcon(MinecraftServer server, String kitName) {
      try {
         Files.deleteIfExists(iconFile(server, kitName));
      } catch (IOException var3) {
      }
   }

   public static List<String> list(MinecraftServer server) {
      Path dir = kitDir(server);

      try {
         List var3;
         try (Stream<Path> s = Files.list(dir)) {
            var3 = s.filter(p -> p.toString().endsWith(".json") && !p.toString().endsWith(".icon.json")).map(p -> {
               String f = p.getFileName().toString();
               return f.substring(0, f.length() - 5);
            }).sorted().toList();
         }

         return var3;
      } catch (IOException var7) {
         return List.of();
      }
   }

   public static boolean exists(MinecraftServer server, String name) {
      return Files.exists(kitFile(server, name));
   }

   public static int countItems(MinecraftServer server, String name) {
      class_1799[] stacks = load(server, name);
      if (stacks == null) {
         return 0;
      } else {
         int n = 0;

         for (class_1799 s : stacks) {
            if (!s.method_7960()) {
               n++;
            }
         }

         return n;
      }
   }

   public static JsonElement encodeStack(MinecraftServer server, class_1799 stack) {
      return stack != null && !stack.method_7960() ? ItemJson.encode(server, stack) : null;
   }

   public static String importShared(MinecraftServer server, KitShareCodec.SharedKit shared) {
      String savedName = uniqueKitName(server, shared.preferredName());
      JsonObject root = new JsonObject();
      class_1799[] stacks = shared.stacks();

      for (int i = 0; i < stacks.length; i++) {
         if (!stacks[i].method_7960()) {
            JsonElement el = ItemJson.encode(server, stacks[i]);
            if (el != null) {
               root.add(String.valueOf(i), el);
            }
         }
      }

      class_1799[] sharedEnder = shared.ender();
      if (sharedEnder != null) {
         JsonObject ender = new JsonObject();

         for (int ix = 0; ix < sharedEnder.length && ix < 27; ix++) {
            if (!sharedEnder[ix].method_7960()) {
               JsonElement el = ItemJson.encode(server, sharedEnder[ix]);
               if (el != null) {
                  ender.add(String.valueOf(ix), el);
               }
            }
         }

         root.add("ender", ender);
      }

      try {
         Files.writeString(kitFile(server, savedName), GSON.toJson(root));
      } catch (IOException var9) {
         vexbot.VexBot.LOGGER.error("[VexBot] Failed to import shared kit '{}'", savedName, var9);
         return null;
      }

      if (!shared.icon().method_7960()) {
         saveIcon(server, savedName, shared.icon());
      }

      return savedName;
   }

   public static String uniqueKitName(MinecraftServer server, String preferred) {
      String base = sanitize(preferred != null && !preferred.isBlank() ? preferred.strip() : "imported_kit");
      if (base.isEmpty()) {
         base = "imported_kit";
      }

      if (!exists(server, base)) {
         return base;
      } else {
         for (int i = 2; i < 1000; i++) {
            String candidate = base + "_" + i;
            if (!exists(server, candidate)) {
               return candidate;
            }
         }

         return base + "_" + System.currentTimeMillis();
      }
   }
}
