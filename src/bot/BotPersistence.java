package vexbot.bot;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.class_1661;
import net.minecraft.class_1730;
import net.minecraft.class_1799;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.fakeplayer.bot.BotPlayer;
import vexbot.kit.ItemJson;

public final class BotPersistence {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final String FILE = "vexbot_bots.json";
   private static final int SLOTS = 41;
   private static final Map<String, JsonObject> pending = new HashMap<>();

   private BotPersistence() {
   }

   private static Path file(MinecraftServer server) {
      return server.method_3831().resolve("vexbot_bots.json");
   }

   public static void save(MinecraftServer server) {
      pending.clear();
      if (!vexbot.BotSettings.botDontLeave) {
         try {
            Files.deleteIfExists(file(server));
         } catch (IOException var13) {
         }
      } else {
         JsonArray roster = new JsonArray();

         for (String name : BotManager.getBotNames()) {
            class_3222 bot = server.method_3760().method_14566(name);
            if (bot == null) {
               bot = BotManager.trackedBotEntity(name);
            }

            if (bot != null && (bot.method_31481() ? !(bot.method_6032() <= 0.0F) : bot.method_5805()) && bot instanceof BotPlayer) {
               JsonObject o = new JsonObject();
               o.addProperty("name", name);
               o.addProperty("dim", bot.method_51469().method_27983().method_29177().toString());
               o.addProperty("x", bot.method_23317());
               o.addProperty("y", bot.method_23318());
               o.addProperty("z", bot.method_23321());
               o.addProperty("yaw", bot.method_36454());
               o.addProperty("pitch", bot.method_36455());
               o.addProperty("health", bot.method_6032());
               JsonObject inv = new JsonObject();
               class_1661 inventory = bot.method_31548();

               for (int i = 0; i < 41; i++) {
                  class_1799 stack = inventory.method_5438(i);
                  if (!stack.method_7960()) {
                     JsonElement el = ItemJson.encode(server, stack);
                     if (el != null) {
                        inv.add(String.valueOf(i), el);
                     }
                  }
               }

               o.add("inv", inv);
               JsonObject ender = new JsonObject();
               class_1730 ec = bot.method_7274();

               for (int ix = 0; ix < ec.method_5439(); ix++) {
                  class_1799 stack = ec.method_5438(ix);
                  if (!stack.method_7960()) {
                     JsonElement el = ItemJson.encode(server, stack);
                     if (el != null) {
                        ender.add(String.valueOf(ix), el);
                     }
                  }
               }

               o.add("ender", ender);
               roster.add(o);
            }
         }

         try {
            JsonObject root = new JsonObject();
            root.add("bots", roster);
            Files.writeString(file(server), GSON.toJson(root));
            vexbot.VexBot.LOGGER.info("[VexBot] botdontleave: saved {} bot(s) for the next session", roster.size());
         } catch (IOException var14) {
            vexbot.VexBot.LOGGER.error("[VexBot] botdontleave: could not save the bot roster", var14);
         }
      }
   }

   public static void restore(MinecraftServer server) {
      pending.clear();
      Path path = file(server);
      if (Files.exists(path)) {
         if (!vexbot.BotSettings.botDontLeave) {
            try {
               Files.delete(path);
            } catch (IOException var9) {
            }
         } else {
            List<String> queued = new ArrayList<>();

            try {
               JsonObject root = (JsonObject)GSON.fromJson(Files.readString(path), JsonObject.class);
               if (root == null || !root.has("bots")) {
                  return;
               }

               for (JsonElement el : root.getAsJsonArray("bots")) {
                  JsonObject o = el.getAsJsonObject();
                  String name = o.get("name").getAsString();
                  boolean ok = BotManager.queueSpawn(
                     server,
                     name,
                     o.get("x").getAsDouble(),
                     o.get("y").getAsDouble(),
                     o.get("z").getAsDouble(),
                     o.get("yaw").getAsFloat(),
                     o.get("pitch").getAsFloat(),
                     o.get("dim").getAsString()
                  );
                  if (ok) {
                     pending.put(name, o);
                     queued.add(name);
                  }
               }
            } catch (Exception var10) {
               vexbot.VexBot.LOGGER.error("[VexBot] botdontleave: could not read the saved roster", var10);
               return;
            }

            if (!queued.isEmpty()) {
               vexbot.VexBot.LOGGER.info("[VexBot] botdontleave: restoring {} bot(s): {}", queued.size(), String.join(", ", queued));
            }
         }
      }
   }

   public static void onServerTick(MinecraftServer server) {
      if (!pending.isEmpty()) {
         pending.entrySet()
            .removeIf(
               entry -> {
                  if (!BotManager.isTrackedBotName(entry.getKey())) {
                     return true;
                  } else {
                     class_3222 bot = server.method_3760().method_14566(entry.getKey());
                     if (bot == null) {
                        return false;
                     } else if (!(bot instanceof BotPlayer)) {
                        vexbot.VexBot.LOGGER
                           .warn(
                              "[VexBot] botdontleave: '{}' is a real player, not a bot — discarding the saved gear instead of overwriting them.",
                              entry.getKey()
                           );
                        return true;
                     } else {
                        JsonObject o = entry.getValue();
                        class_1661 inv = bot.method_31548();
                        inv.method_5448();
                        if (o.has("inv")) {
                           JsonObject saved = o.getAsJsonObject("inv");

                           for (String key : saved.keySet()) {
                              int slot = Integer.parseInt(key);
                              if (slot >= 0 && slot < 41) {
                                 class_1799 st = ItemJson.decode(server, saved.get(key));
                                 if (!st.method_7960()) {
                                    inv.method_5447(slot, st);
                                 }
                              }
                           }
                        }

                        if (o.has("ender")) {
                           class_1730 ec = bot.method_7274();
                           JsonObject saved = o.getAsJsonObject("ender");

                           for (String keyx : saved.keySet()) {
                              int slot = Integer.parseInt(keyx);
                              if (slot >= 0 && slot < ec.method_5439()) {
                                 class_1799 st = ItemJson.decode(server, saved.get(keyx));
                                 if (!st.method_7960()) {
                                    ec.method_5447(slot, st);
                                 }
                              }
                           }
                        }

                        if (o.has("health")) {
                           float hp = o.get("health").getAsFloat();
                           if (hp > 0.0F) {
                              bot.method_6033(Math.min(hp, bot.method_6063()));
                           }
                        }

                        vexbot.VexBot.LOGGER.info("[VexBot] botdontleave: restored '{}'", entry.getKey());
                        return true;
                     }
                  }
               }
            );
      }
   }
}
