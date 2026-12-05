package vexbot.kit;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.class_1291;
import net.minecraft.class_1293;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1842;
import net.minecraft.class_1844;
import net.minecraft.class_1887;
import net.minecraft.class_2378;
import net.minecraft.class_2505;
import net.minecraft.class_2507;
import net.minecraft.class_2509;
import net.minecraft.class_2520;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_6880;
import net.minecraft.class_6903;
import net.minecraft.class_7924;
import net.minecraft.class_8053;
import net.minecraft.class_8054;
import net.minecraft.class_8056;
import net.minecraft.class_9288;
import net.minecraft.class_9304;
import net.minecraft.class_9334;
import net.minecraft.class_6880.class_6883;
import net.minecraft.class_9304.class_9305;
import net.minecraft.server.MinecraftServer;
import vexbot.compat.McCompat;
import vexbot.i18n.VexText;

final class KitCompactCodec {
   static final int VERSION = 3;
   private static final int KIT_SIZE = 41;
   private static final class_2960[] ITEM_DICT = new class_2960[]{
      id("diamond_sword"),
      id("netherite_sword"),
      id("mace"),
      id("diamond_axe"),
      id("netherite_axe"),
      id("diamond_pickaxe"),
      id("netherite_pickaxe"),
      id("diamond_shovel"),
      id("netherite_shovel"),
      id("diamond_helmet"),
      id("diamond_chestplate"),
      id("diamond_leggings"),
      id("diamond_boots"),
      id("netherite_helmet"),
      id("netherite_chestplate"),
      id("netherite_leggings"),
      id("netherite_boots"),
      id("bow"),
      id("crossbow"),
      id("trident"),
      id("shield"),
      id("totem_of_undying"),
      id("golden_apple"),
      id("enchanted_golden_apple"),
      id("ender_pearl"),
      id("wind_charge"),
      id("experience_bottle"),
      id("splash_potion"),
      id("lingering_potion"),
      id("potion"),
      id("cobweb"),
      id("obsidian"),
      id("end_crystal"),
      id("white_shulker_box"),
      id("orange_shulker_box"),
      id("magenta_shulker_box"),
      id("light_blue_shulker_box"),
      id("yellow_shulker_box"),
      id("lime_shulker_box"),
      id("pink_shulker_box"),
      id("gray_shulker_box"),
      id("light_gray_shulker_box"),
      id("cyan_shulker_box"),
      id("purple_shulker_box"),
      id("blue_shulker_box"),
      id("brown_shulker_box"),
      id("green_shulker_box"),
      id("red_shulker_box"),
      id("black_shulker_box"),
      id("elytra"),
      id("firework_rocket"),
      id("arrow"),
      id("spectral_arrow"),
      id("tnt"),
      id("respawn_anchor"),
      id("glowstone"),
      id("crying_obsidian")
   };
   private static final int F_ENCH = 1;
   private static final int F_TRIM = 2;
   private static final int F_POTION = 4;
   private static final int F_CONTAINER = 8;
   private static final int F_DAMAGE = 16;
   private static final int F_NAME = 32;
   private static final int F_FALLBACK = 255;

   private static class_2960 id(String path) {
      return class_2960.method_60655("minecraft", path);
   }

   private KitCompactCodec() {
   }

   static byte[] encode(MinecraftServer server, String kitName, class_1799[] stacks, class_1799 icon) throws IOException {
      ByteArrayOutputStream raw = new ByteArrayOutputStream(256);
      DataOutputStream out = new DataOutputStream(raw);
      out.writeByte(3);
      writeUtf(out, kitName);
      int count = 0;

      for (int i = 0; i < 41 && i < stacks.length; i++) {
         if (!stacks[i].method_7960()) {
            count++;
         }
      }

      out.writeByte(count);

      for (int ix = 0; ix < 41 && ix < stacks.length; ix++) {
         if (!stacks[ix].method_7960()) {
            writeItem(out, server, (byte)ix, stacks[ix]);
         }
      }

      if (!icon.method_7960()) {
         out.writeBoolean(true);
         writeItem(out, server, (byte)-1, icon);
      } else {
         out.writeBoolean(false);
      }

      out.flush();
      return raw.toByteArray();
   }

   static KitShareCodec.SharedKit decode(MinecraftServer server, byte[] raw) throws IOException {
      DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw));
      int version = in.readUnsignedByte();
      if (version != 3) {
         throw new IllegalArgumentException("Unsupported compact kit version: " + version);
      } else {
         String name = readUtf(in);
         int count = in.readUnsignedByte();
         class_1799[] stacks = new class_1799[41];

         for (int i = 0; i < 41; i++) {
            stacks[i] = class_1799.field_8037;
         }

         for (int i = 0; i < count; i++) {
            KitCompactCodec.ItemEntry entry = readItem(in, server);
            if (entry.slot >= 0 && entry.slot < 41) {
               stacks[entry.slot] = entry.stack;
            }
         }

         class_1799 icon = class_1799.field_8037;
         if (in.readBoolean()) {
            icon = readItem(in, server).stack;
         }

         return new KitShareCodec.SharedKit(name, stacks, icon);
      }
   }

   private static void writeItem(DataOutputStream out, MinecraftServer server, byte slot, class_1799 stack) throws IOException {
      out.writeByte(slot);
      class_2378<class_1792> items = server.method_30611().method_30530(class_7924.field_41197);
      int dictIdx = dictIndex(items, stack.method_7909());
      if (dictIdx >= 0) {
         out.writeByte(0);
         out.writeByte(dictIdx);
      } else {
         out.writeByte(1);
         writeVarint(out, items.method_40295().method_10206(items.method_47983(stack.method_7909())));
      }

      writeVarint(out, stack.method_7947());
      if (needsFallback(stack)) {
         out.writeByte(255);
         writeFallbackNbt(out, server, stack);
      } else {
         int flags = 0;
         if (hasEnchants(stack)) {
            flags |= 1;
         }

         if (stack.method_58694(class_9334.field_49607) != null) {
            flags |= 2;
         }

         if (stack.method_58694(class_9334.field_49651) != null) {
            flags |= 4;
         }

         if (stack.method_58694(class_9334.field_49622) != null) {
            flags |= 8;
         }

         if (stack.method_7919() > 0) {
            flags |= 16;
         }

         if (stack.method_58694(class_9334.field_49631) != null) {
            flags |= 32;
         }

         out.writeByte(flags);
         if ((flags & 1) != 0) {
            writeEnchants(out, server, stack);
         }

         if ((flags & 2) != 0) {
            writeTrim(out, server, stack);
         }

         if ((flags & 4) != 0) {
            writePotion(out, server, stack);
         }

         if ((flags & 8) != 0) {
            writeContainer(out, server, stack);
         }

         if ((flags & 16) != 0) {
            writeVarint(out, stack.method_7919());
         }

         if ((flags & 32) != 0) {
            writeUtf(out, ((class_2561)stack.method_58694(class_9334.field_49631)).getString());
         }
      }
   }

   private static KitCompactCodec.ItemEntry readItem(DataInputStream in, MinecraftServer server) throws IOException {
      int slot = in.readUnsignedByte();
      int refType = in.readUnsignedByte();
      class_2378<class_1792> items = server.method_30611().method_30530(class_7924.field_41197);
      class_1792 item;
      if (refType == 0) {
         int idx = in.readUnsignedByte();
         if (idx >= ITEM_DICT.length) {
            throw new IOException("Bad item dict index");
         }

         item = (class_1792)items.method_63535(ITEM_DICT[idx]);
         if (item == null) {
            item = class_1802.field_8162;
         }
      } else {
         int regId = readVarint(in);
         item = items.method_40265(regId).<class_1792>map(class_6880::comp_349).orElse(class_1802.field_8162);
      }

      int count = readVarint(in);
      class_1799 stack = new class_1799(item, count);
      int flags = in.readUnsignedByte();
      if (flags == 255) {
         return new KitCompactCodec.ItemEntry(slot, readFallbackNbt(in, server));
      } else {
         if ((flags & 1) != 0) {
            stack = applyEnchants(in, server, stack);
         }

         if ((flags & 2) != 0) {
            stack = applyTrim(in, server, stack);
         }

         if ((flags & 4) != 0) {
            stack = applyPotion(in, server, stack);
         }

         if ((flags & 8) != 0) {
            stack = applyContainer(in, server, stack);
         }

         if ((flags & 16) != 0) {
            stack.method_7974(readVarint(in));
         }

         if ((flags & 32) != 0) {
            stack.method_57379(class_9334.field_49631, VexText.literal(readUtf(in)));
         }

         return new KitCompactCodec.ItemEntry(slot, stack);
      }
   }

   private static boolean needsFallback(class_1799 stack) {
      if (stack.method_58694(class_9334.field_49619) != null) {
         return true;
      } else if (stack.method_58694(class_9334.field_49606) != null) {
         return true;
      } else if (stack.method_58694(class_9334.field_49616) != null) {
         return true;
      } else {
         return stack.method_58694(class_9334.field_49649) != null ? true : stack.method_58694(class_9334.field_49650) != null;
      }
   }

   private static boolean hasEnchants(class_1799 stack) {
      class_9304 e = (class_9304)stack.method_58694(class_9334.field_49633);
      return e != null && !e.method_57543();
   }

   private static void writeEnchants(DataOutputStream out, MinecraftServer server, class_1799 stack) throws IOException {
      class_2378<class_1887> reg = server.method_30611().method_30530(class_7924.field_41265);
      class_9304 ench = (class_9304)stack.method_58694(class_9334.field_49633);
      List<class_6880<class_1887>> keys = new ArrayList<>(ench.method_57534());
      out.writeByte(keys.size());

      for (class_6880<class_1887> h : keys) {
         writeVarint(out, reg.method_40295().method_10206(h));
         out.writeByte(Math.min(255, ench.method_57536(h)));
      }
   }

   private static class_1799 applyEnchants(DataInputStream in, MinecraftServer server, class_1799 stack) throws IOException {
      class_2378<class_1887> reg = server.method_30611().method_30530(class_7924.field_41265);
      int n = in.readUnsignedByte();
      class_9305 mut = new class_9305((class_9304)stack.method_58695(class_9334.field_49633, class_9304.field_49385));

      for (int i = 0; i < n; i++) {
         int eid = readVarint(in);
         int lvl = in.readUnsignedByte();
         reg.method_40265(eid).ifPresent(h -> mut.method_57547(h, lvl));
      }

      stack.method_57379(class_9334.field_49633, mut.method_57549());
      return stack;
   }

   private static void writeTrim(DataOutputStream out, MinecraftServer server, class_1799 stack) throws IOException {
      class_8053 trim = (class_8053)stack.method_58694(class_9334.field_49607);
      class_2378<class_8056> patterns = server.method_30611().method_30530(class_7924.field_42082);
      class_2378<class_8054> materials = server.method_30611().method_30530(class_7924.field_42083);
      writeVarint(out, patterns.method_40295().method_10206(trim.comp_3180()));
      writeVarint(out, materials.method_40295().method_10206(trim.comp_3179()));
   }

   private static class_1799 applyTrim(DataInputStream in, MinecraftServer server, class_1799 stack) throws IOException {
      class_2378<class_8056> patterns = server.method_30611().method_30530(class_7924.field_42082);
      class_2378<class_8054> materials = server.method_30611().method_30530(class_7924.field_42083);
      int pid = readVarint(in);
      int mid = readVarint(in);
      Optional<class_6883<class_8056>> p = patterns.method_40265(pid);
      Optional<class_6883<class_8054>> m = materials.method_40265(mid);
      if (p.isPresent() && m.isPresent()) {
         stack.method_57379(class_9334.field_49607, new class_8053((class_6880)m.get(), (class_6880)p.get()));
      }

      return stack;
   }

   private static void writePotion(DataOutputStream out, MinecraftServer server, class_1799 stack) throws IOException {
      class_1844 pc = (class_1844)stack.method_58694(class_9334.field_49651);
      class_2378<class_1842> potions = server.method_30611().method_30530(class_7924.field_41215);
      int potionId = -1;
      Optional<class_6880<class_1842>> pot = pc.comp_2378();
      if (pot.isPresent()) {
         potionId = potions.method_40295().method_10206(pot.get());
      }

      writeVarint(out, potionId);
      writeVarint(out, pc.comp_2379().orElse(-1));
      out.writeByte(Math.min(255, pc.comp_2380().size()));
      class_2378<class_1291> effects = server.method_30611().method_30530(class_7924.field_41208);

      for (class_1293 effect : pc.comp_2380()) {
         writeVarint(out, effects.method_40295().method_10206(effect.method_5579()));
         writeVarint(out, effect.method_5578());
         writeVarint(out, effect.method_5584());
      }
   }

   private static class_1799 applyPotion(DataInputStream in, MinecraftServer server, class_1799 stack) throws IOException {
      class_2378<class_1842> potions = server.method_30611().method_30530(class_7924.field_41215);
      class_2378<class_1291> effectReg = server.method_30611().method_30530(class_7924.field_41208);
      int potionId = readVarint(in);
      int color = readVarint(in);
      int n = in.readUnsignedByte();
      List<class_1293> custom = new ArrayList<>();

      for (int i = 0; i < n; i++) {
         int eid = readVarint(in);
         int amp = readVarint(in);
         int dur = readVarint(in);
         effectReg.method_40265(eid).ifPresent(h -> custom.add(new class_1293(h, dur, amp)));
      }

      Optional<class_6880<class_1842>> potHolder = potionId >= 0 ? potions.method_40265(potionId).map(h -> (class_6880<class_1842>)h) : Optional.empty();
      stack.method_57379(class_9334.field_49651, new class_1844(potHolder, color >= 0 ? Optional.of(color) : Optional.empty(), custom, Optional.empty()));
      return stack;
   }

   private static void writeContainer(DataOutputStream out, MinecraftServer server, class_1799 stack) throws IOException {
      class_9288 box = (class_9288)stack.method_58694(class_9334.field_49622);
      List<class_1799> contents = new ArrayList<>();
      if (box != null) {
         for (class_1799 inner : McCompat.nonEmptyItems(box)) {
            contents.add(inner.method_7972());
         }
      }

      out.writeByte(Math.min(255, contents.size()));

      for (class_1799 inner : contents) {
         writeItem(out, server, (byte)0, inner);
      }
   }

   private static class_1799 applyContainer(DataInputStream in, MinecraftServer server, class_1799 stack) throws IOException {
      int n = in.readUnsignedByte();
      List<class_1799> contents = new ArrayList<>();

      for (int i = 0; i < n; i++) {
         contents.add(readItem(in, server).stack);
      }

      stack.method_57379(class_9334.field_49622, class_9288.method_57493(contents));
      return stack;
   }

   private static void writeFallbackNbt(DataOutputStream out, MinecraftServer server, class_1799 stack) throws IOException {
      class_6903<class_2520> ops = class_6903.method_46632(class_2509.field_11560, server.method_30611());
      class_2520 tag = (class_2520)class_1799.field_24671.encodeStart(ops, stack).getOrThrow();
      ByteArrayOutputStream nbt = new ByteArrayOutputStream();
      class_2507.method_10631(tag, new DataOutputStream(nbt));
      writeVarint(out, nbt.size());
      out.write(nbt.toByteArray());
   }

   private static class_1799 readFallbackNbt(DataInputStream in, MinecraftServer server) throws IOException {
      int len = readVarint(in);
      byte[] data = in.readNBytes(len);
      class_2520 tag = class_2507.method_10626(new DataInputStream(new ByteArrayInputStream(data)), class_2505.method_53899(2097152L));
      class_6903<class_2520> ops = class_6903.method_46632(class_2509.field_11560, server.method_30611());
      return class_1799.field_24671.parse(ops, tag).result().orElse(class_1799.field_8037);
   }

   private static int dictIndex(class_2378<class_1792> items, class_1792 item) {
      class_2960 id = items.method_10221(item);
      if (id == null) {
         return -1;
      } else {
         for (int i = 0; i < ITEM_DICT.length; i++) {
            if (ITEM_DICT[i].equals(id)) {
               return i;
            }
         }

         return -1;
      }
   }

   private static void writeVarint(DataOutputStream out, int value) throws IOException {
      while ((value & -128) != 0) {
         out.write(value & 127 | 128);
         value >>>= 7;
      }

      out.write(value);
   }

   private static int readVarint(DataInputStream in) throws IOException {
      int value = 0;
      int shift = 0;

      do {
         int b = in.readUnsignedByte();
         value |= (b & 127) << shift;
         if ((b & 128) == 0) {
            return value;
         }

         shift += 7;
      } while (shift <= 35);

      throw new IOException("Varint too long");
   }

   private static void writeUtf(DataOutputStream out, String s) throws IOException {
      byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
      writeVarint(out, bytes.length);
      out.write(bytes);
   }

   private static String readUtf(DataInputStream in) throws IOException {
      int len = readVarint(in);
      if (len == 0) {
         return "";
      } else if (len > 256) {
         throw new IOException("Name too long");
      } else {
         return new String(in.readNBytes(len), StandardCharsets.UTF_8);
      }
   }

   private record ItemEntry(int slot, class_1799 stack) {
   }
}
