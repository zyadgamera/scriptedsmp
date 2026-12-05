package vexbot.tierlab;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.server.MinecraftServer;

record TierLabArena(class_243 lobby, float lobbyYaw, class_243 player, float playerYaw, class_243 bot, float botYaw, class_2338 start, int[] box) {
   static TierLabArena load(MinecraftServer server) {
      JsonObject o = read(server);
      return o.has("lobby") && o.has("player") && o.has("bot")
         ? new TierLabArena(pos(o, "lobby"), yaw(o, "lobby"), pos(o, "player"), yaw(o, "player"), pos(o, "bot"), yaw(o, "bot"), block(o), box(o))
         : null;
   }

   private static class_2338 block(JsonObject o) {
      if (!o.has("start")) {
         return null;
      } else {
         JsonArray a = o.getAsJsonArray("start");
         return new class_2338(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt());
      }
   }

   private static int[] box(JsonObject o) {
      if (!o.has("box")) {
         return null;
      } else {
         JsonArray a = o.getAsJsonArray("box");
         if (a.size() != 6) {
            return null;
         } else {
            int[] b = new int[6];

            for (int i = 0; i < 6; i++) {
               b[i] = a.get(i).getAsInt();
            }

            for (int i = 0; i < 3; i++) {
               int lo = Math.min(b[i], b[i + 3]);
               int hi = Math.max(b[i], b[i + 3]);
               b[i] = lo;
               b[i + 3] = hi;
            }

            return b;
         }
      }
   }

   static boolean consented(MinecraftServer server, UUID player) {
      JsonObject o = read(server);
      return o.has("consent") && o.getAsJsonObject("consent").has(player.toString());
   }

   static void consent(MinecraftServer server, UUID player) {
      JsonObject o = read(server);
      JsonObject c = o.has("consent") ? o.getAsJsonObject("consent") : new JsonObject();
      c.addProperty(player.toString(), System.currentTimeMillis());
      o.add("consent", c);
      write(server, o);
   }

   private static class_243 pos(JsonObject o, String k) {
      JsonArray a = o.getAsJsonArray(k);
      return new class_243(a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble());
   }

   private static float yaw(JsonObject o, String k) {
      JsonArray a = o.getAsJsonArray(k);
      return a.size() > 3 ? a.get(3).getAsFloat() : 0.0F;
   }

   private static JsonObject read(MinecraftServer server) {
      Path f = TierLab.worldFile(server);

      try {
         if (Files.exists(f)) {
            JsonElement e = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8));
            if (e.isJsonObject()) {
               return e.getAsJsonObject();
            }
         }
      } catch (Exception var3) {
      }

      return new JsonObject();
   }

   private static void write(MinecraftServer server, JsonObject o) {
      try {
         Files.writeString(TierLab.worldFile(server), o.toString(), StandardCharsets.UTF_8);
      } catch (Exception var3) {
      }
   }
}
