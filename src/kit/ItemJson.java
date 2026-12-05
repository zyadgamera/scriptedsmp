package vexbot.kit;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.Base64;
import java.util.Optional;
import net.minecraft.class_1799;
import net.minecraft.class_2487;
import net.minecraft.class_2505;
import net.minecraft.class_2507;
import net.minecraft.class_2509;
import net.minecraft.class_2520;
import net.minecraft.class_6903;
import net.minecraft.server.MinecraftServer;

public final class ItemJson {
   public static final String NBT_KEY = "vexbot:nbt";
   private static final long NBT_LIMIT = 2097152L;

   private ItemJson() {
   }

   public static JsonElement encode(MinecraftServer server, class_1799 stack) {
      if (stack != null && !stack.method_7960()) {
         class_6903<JsonElement> json = server.method_30611().method_57093(JsonOps.INSTANCE);
         JsonElement el = (JsonElement)class_1799.field_24671.encodeStart(json, stack).result().orElse(null);
         if (el != null && el.isJsonObject()) {
            try {
               class_6903<class_2520> nbt = server.method_30611().method_57093(class_2509.field_11560);
               class_2520 tag = (class_2520)class_1799.field_24671.encodeStart(nbt, stack).getOrThrow();
               ByteArrayOutputStream out = new ByteArrayOutputStream(256);
               class_2507.method_10631(tag, new DataOutputStream(out));
               el.getAsJsonObject().addProperty("vexbot:nbt", Base64.getEncoder().encodeToString(out.toByteArray()));
            } catch (Exception var7) {
            }

            return el;
         } else {
            return el;
         }
      } else {
         return null;
      }
   }

   public static class_1799 decode(MinecraftServer server, JsonElement el) {
      if (el != null && !el.isJsonNull()) {
         if (el.isJsonObject()) {
            JsonObject o = el.getAsJsonObject();
            if (o.has("vexbot:nbt") && o.get("vexbot:nbt").isJsonPrimitive()) {
               try {
                  byte[] raw = Base64.getDecoder().decode(o.get("vexbot:nbt").getAsString());
                  class_2520 tag = class_2507.method_10626(new DataInputStream(new ByteArrayInputStream(raw)), class_2505.method_53899(2097152L));
                  if (tag instanceof class_2487) {
                     class_6903<class_2520> nbt = server.method_30611().method_57093(class_2509.field_11560);
                     Optional<class_1799> parsed = class_1799.field_24671.parse(nbt, tag).result();
                     if (parsed.isPresent()) {
                        return parsed.get();
                     }
                  }
               } catch (Exception var7) {
               }
            }

            if (o.has("vexbot:nbt")) {
               o = o.deepCopy();
               o.remove("vexbot:nbt");
               el = o;
            }
         }

         class_6903<JsonElement> json = server.method_30611().method_57093(JsonOps.INSTANCE);
         return class_1799.field_24671.parse(json, el).result().orElse(class_1799.field_8037);
      } else {
         return class_1799.field_8037;
      }
   }
}
