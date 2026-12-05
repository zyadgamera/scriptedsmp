package vexbot.kit;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map.Entry;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;
import net.minecraft.class_1799;
import net.minecraft.class_2487;
import net.minecraft.class_2499;
import net.minecraft.class_2505;
import net.minecraft.class_2507;
import net.minecraft.class_2509;
import net.minecraft.class_2520;
import net.minecraft.class_6903;
import net.minecraft.class_7225.class_7874;
import net.minecraft.server.MinecraftServer;

public final class KitShareCodec {
   public static final String PREFIX_V3 = "VBK3:";
   public static final String PREFIX_V2 = "VBK2:";
   public static final String PREFIX_V1 = "VBK1:";
   private static final int KIT_SIZE = 41;
   private static final int FORMAT_LIST = 4;
   private static final int BINARY_VERSION_V2 = 2;
   private static final long NBT_LIMIT = 16777216L;
   private static final int ENDER_SIZE = 27;

   private KitShareCodec() {
   }

   public static String encode(MinecraftServer server, String kitName) {
      class_1799[] stacks = KitManager.load(server, kitName);
      if (stacks == null) {
         return null;
      } else {
         class_1799 icon = KitManager.loadIcon(server, kitName);
         class_1799[] ender = KitManager.loadEnder(server, kitName);
         return encode(server.method_30611(), kitName, stacks, icon, ender);
      }
   }

   public static String encode(class_7874 registries, String kitName, class_1799[] stacks, class_1799 icon, class_1799[] ender) {
      try {
         byte[] raw = encodeNbt(registries, kitName, stacks, icon, ender);
         return "VBK3:" + KitShareBase64.encode(compress(raw));
      } catch (Exception var6) {
         return null;
      }
   }

   private static byte[] encodeNbt(class_7874 registries, String name, class_1799[] stacks, class_1799 icon, class_1799[] ender) throws IOException {
      class_6903<class_2520> ops = registries.method_57093(class_2509.field_11560);
      class_2487 root = new class_2487();
      root.method_10582("name", name);
      root.method_10569("format", 4);
      class_2499 items = new class_2499();

      for (int i = 0; i < stacks.length && i < 41; i++) {
         if (!stacks[i].method_7960()) {
            class_2487 entry = new class_2487();
            entry.method_10569("slot", i);
            entry.method_10566("item", (class_2520)class_1799.field_24671.encodeStart(ops, stacks[i]).getOrThrow());
            items.add(entry);
         }
      }

      root.method_10566("items", items);
      if (!icon.method_7960()) {
         root.method_10566("icon", (class_2520)class_1799.field_24671.encodeStart(ops, icon).getOrThrow());
      }

      if (ender != null) {
         class_2499 enderItems = new class_2499();

         for (int ix = 0; ix < ender.length && ix < 27; ix++) {
            if (!ender[ix].method_7960()) {
               class_2487 entry = new class_2487();
               entry.method_10569("slot", ix);
               entry.method_10566("item", (class_2520)class_1799.field_24671.encodeStart(ops, ender[ix]).getOrThrow());
               enderItems.add(entry);
            }
         }

         root.method_10566("ender", enderItems);
      }

      ByteArrayOutputStream out = new ByteArrayOutputStream(512);
      class_2507.method_10631(root, new DataOutputStream(out));
      return out.toByteArray();
   }

   public static KitShareCodec.SharedKit decode(MinecraftServer server, String rawId) {
      if (rawId != null && !rawId.isBlank()) {
         String trimmed = rawId.strip();
         if (trimmed.regionMatches(true, 0, "VBK3:", 0, "VBK3:".length())) {
            return decodeV3(server, trimmed.substring("VBK3:".length()));
         } else if (trimmed.regionMatches(true, 0, "VBK2:", 0, "VBK2:".length())) {
            return decodeV2(server, trimmed.substring("VBK2:".length()));
         } else if (trimmed.regionMatches(true, 0, "VBK1:", 0, "VBK1:".length())) {
            return decodeLegacyV1(server, trimmed.substring("VBK1:".length()));
         } else {
            throw new IllegalArgumentException("Not a VexBot kit ID (expected VBK3:, VBK2:, or VBK1:).");
         }
      } else {
         throw new IllegalArgumentException("Kit ID is empty.");
      }
   }

   private static KitShareCodec.SharedKit decodeV3(MinecraftServer server, String payload) {
      byte[] raw;
      try {
         raw = decompress(KitShareBase64.decode(payload));
      } catch (IllegalArgumentException var8) {
         throw var8;
      } catch (Exception var9) {
         throw new IllegalArgumentException("Could not read kit ID — it may be incomplete or corrupted.");
      }

      if (raw.length > 0 && (raw[0] & 255) == 10) {
         try {
            return decodeNbt(server, raw);
         } catch (IllegalArgumentException var4) {
            throw var4;
         } catch (Exception var5) {
            throw new IllegalArgumentException("Could not read kit ID — it may be corrupted.");
         }
      } else {
         try {
            return KitCompactCodec.decode(server, raw);
         } catch (IllegalArgumentException var6) {
            throw var6;
         } catch (Exception var7) {
            throw new IllegalArgumentException("Could not read kit ID — it may be incomplete or corrupted.");
         }
      }
   }

   private static KitShareCodec.SharedKit decodeNbt(MinecraftServer server, byte[] raw) throws IOException {
      class_6903<class_2520> ops = server.method_30611().method_57093(class_2509.field_11560);
      if (!(class_2507.method_10626(new DataInputStream(new ByteArrayInputStream(raw)), class_2505.method_53899(16777216L)) instanceof class_2487 root)) {
         throw new IllegalArgumentException("Kit ID data is not a valid kit.");
      } else {
         String name = root.method_68564("name", "imported_kit");
         class_1799[] ender = null;
         if (root.method_10545("ender")) {
            ender = new class_1799[27];

            for (int i = 0; i < 27; i++) {
               ender[i] = class_1799.field_8037;
            }

            for (class_2520 element : root.method_10554("ender").orElse(new class_2499())) {
               if (element instanceof class_2487 entry) {
                  int slot = entry.method_68083("slot", -1);
                  if (slot >= 0 && slot < 27) {
                     class_2520 itemTag = entry.method_10580("item");
                     if (itemTag != null) {
                        ender[slot] = class_1799.field_24671.parse(ops, itemTag).result().orElse(class_1799.field_8037);
                     }
                  }
               }
            }
         }

         class_1799[] stacks = new class_1799[41];

         for (int i = 0; i < 41; i++) {
            stacks[i] = class_1799.field_8037;
         }

         if (root.method_10545("items")) {
            for (class_2520 elementx : root.method_10554("items").orElse(new class_2499())) {
               if (elementx instanceof class_2487 entryx) {
                  int slot = entryx.method_68083("slot", -1);
                  if (slot >= 0 && slot < 41) {
                     class_2520 itemTag = entryx.method_10580("item");
                     if (itemTag != null) {
                        stacks[slot] = class_1799.field_24671.parse(ops, itemTag).result().orElse(class_1799.field_8037);
                     }
                  }
               }
            }
         } else {
            if (!root.method_10545("slots")) {
               throw new IllegalArgumentException("Kit ID is missing inventory data.");
            }

            class_2487 slots = root.method_68568("slots");

            for (String key : slots.method_10541()) {
               int slot;
               try {
                  slot = Integer.parseInt(key);
               } catch (NumberFormatException var14) {
                  continue;
               }

               if (slot >= 0 && slot < 41) {
                  class_2520 itemTag = slots.method_10580(key);
                  if (itemTag != null) {
                     stacks[slot] = class_1799.field_24671.parse(ops, itemTag).result().orElse(class_1799.field_8037);
                  }
               }
            }
         }

         class_1799 icon = class_1799.field_8037;
         if (root.method_10545("icon")) {
            class_2520 iconTag = root.method_10580("icon");
            if (iconTag != null) {
               icon = class_1799.field_24671.parse(ops, iconTag).result().orElse(class_1799.field_8037);
            }
         }

         return new KitShareCodec.SharedKit(name, stacks, icon, ender);
      }
   }

   private static KitShareCodec.SharedKit decodeV2(MinecraftServer server, String payload) {
      try {
         return parseBinaryPayloadV2(server, decompress(KitShareBase64.decode(payload)));
      } catch (IllegalArgumentException var3) {
         throw var3;
      } catch (Exception var4) {
         throw new IllegalArgumentException("Could not read kit ID — it may be incomplete or corrupted.");
      }
   }

   private static KitShareCodec.SharedKit decodeLegacyV1(MinecraftServer server, String payload) {
      String clean = payload.replaceAll("\\s+", "");

      try {
         JsonObject root = JsonParser.parseString(new String(decompress(KitShareBase64.decodeLegacy(clean)), StandardCharsets.UTF_8)).getAsJsonObject();
         if (root.has("slots") && root.get("slots").isJsonObject()) {
            String name = root.has("name") ? root.get("name").getAsString() : "imported_kit";
            JsonElement iconEl = root.has("icon") ? root.get("icon") : null;
            class_1799[] stacks = jsonSlotsToStacks(server, root.getAsJsonObject("slots"));
            class_1799 icon = jsonToStack(server, iconEl);
            return new KitShareCodec.SharedKit(name, stacks, icon);
         } else {
            throw new IllegalArgumentException("Kit ID is missing inventory data.");
         }
      } catch (IllegalArgumentException var8) {
         throw var8;
      } catch (Exception var9) {
         throw new IllegalArgumentException("Could not read legacy kit ID.");
      }
   }

   private static KitShareCodec.SharedKit parseBinaryPayloadV2(MinecraftServer server, byte[] raw) throws IOException {
      DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw));
      int version = in.readUnsignedByte();
      if (version != 2) {
         throw new IllegalArgumentException("Unsupported kit binary version: " + version);
      } else {
         String name = readUtf(in);
         int count = in.readUnsignedByte();
         class_1799[] stacks = new class_1799[41];

         for (int i = 0; i < 41; i++) {
            stacks[i] = class_1799.field_8037;
         }

         for (int i = 0; i < count; i++) {
            int slot = in.readUnsignedByte();
            int len = in.readInt();
            byte[] nbt = in.readNBytes(len);
            if (slot < 41) {
               stacks[slot] = nbtToStack(server, nbt);
            }
         }

         class_1799 icon = class_1799.field_8037;
         if (in.readBoolean()) {
            int len = in.readInt();
            icon = nbtToStack(server, in.readNBytes(len));
         }

         return new KitShareCodec.SharedKit(name, stacks, icon);
      }
   }

   private static class_1799 nbtToStack(MinecraftServer server, byte[] data) throws IOException {
      if (data.length == 0) {
         return class_1799.field_8037;
      } else {
         class_2520 tag = class_2507.method_10626(new DataInputStream(new ByteArrayInputStream(data)), class_2505.method_53899(2097152L));
         class_6903<class_2520> ops = server.method_30611().method_57093(class_2509.field_11560);
         return class_1799.field_24671.parse(ops, tag).result().orElse(class_1799.field_8037);
      }
   }

   private static class_1799[] jsonSlotsToStacks(MinecraftServer server, JsonObject slots) {
      class_1799[] stacks = new class_1799[41];

      for (int i = 0; i < 41; i++) {
         stacks[i] = class_1799.field_8037;
      }

      class_6903<JsonElement> ops = server.method_30611().method_57093(JsonOps.INSTANCE);

      for (Entry<String, JsonElement> entry : slots.entrySet()) {
         int slot;
         try {
            slot = Integer.parseInt(entry.getKey());
         } catch (NumberFormatException var8) {
            continue;
         }

         if (slot >= 0 && slot < 41) {
            stacks[slot] = class_1799.field_24671.parse(ops, entry.getValue()).result().orElse(class_1799.field_8037);
         }
      }

      return stacks;
   }

   private static class_1799 jsonToStack(MinecraftServer server, JsonElement el) {
      if (el == null) {
         return class_1799.field_8037;
      } else {
         class_6903<JsonElement> ops = server.method_30611().method_57093(JsonOps.INSTANCE);
         return class_1799.field_24671.parse(ops, el).result().orElse(class_1799.field_8037);
      }
   }

   private static byte[] compress(byte[] input) throws IOException {
      ByteArrayOutputStream out = new ByteArrayOutputStream(input.length / 2);
      Deflater deflater = new Deflater(9);

      try (DeflaterOutputStream def = new DeflaterOutputStream(out, deflater)) {
         def.write(input);
      } finally {
         deflater.end();
      }

      return out.toByteArray();
   }

   private static byte[] decompress(byte[] input) throws IOException {
      InflaterInputStream inf = new InflaterInputStream(new ByteArrayInputStream(input));
      return inf.readAllBytes();
   }

   private static String readUtf(DataInputStream in) throws IOException {
      int len = in.readUnsignedShort();
      return len == 0 ? "" : new String(in.readNBytes(len), StandardCharsets.UTF_8);
   }

   public record SharedKit(String preferredName, class_1799[] stacks, class_1799 icon, class_1799[] ender) {
      public SharedKit(String preferredName, class_1799[] stacks, class_1799 icon) {
         this(preferredName, stacks, icon, null);
      }
   }
}
