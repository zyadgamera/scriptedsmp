package vexbot.nick;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.class_2703;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3324;
import net.minecraft.class_7828;
import net.minecraft.server.MinecraftServer;
import vexbot.bot.BotManager;
import vexbot.platform.Internals;
import vexbot.util.ViewerRefresh;

public final class NickManager {
   private static final Map<UUID, NickManager.Nick> ORIGINALS = new ConcurrentHashMap<>();
   private static final Map<String, UUID> BY_NICK = new ConcurrentHashMap<>();
   private static final AtomicInteger VERSION = new AtomicInteger();

   private NickManager() {
   }

   public static int version() {
      return VERSION.get();
   }

   private static boolean current(class_3222 p, NickManager.Nick n) {
      return n != null && n.nickName().equals(p.method_7334().name());
   }

   public static boolean isNicked(class_3222 p) {
      return current(p, ORIGINALS.get(p.method_5667()));
   }

   public static boolean anyNicked() {
      return !ORIGINALS.isEmpty();
   }

   public static String realName(class_3222 p) {
      NickManager.Nick n = ORIGINALS.get(p.method_5667());
      return current(p, n) ? n.original().name() : p.method_5820();
   }

   public static String realNameOf(String name) {
      if (name != null && !BY_NICK.isEmpty()) {
         UUID id = BY_NICK.get(name.toLowerCase(Locale.ROOT));
         if (id == null) {
            return name;
         } else {
            MinecraftServer server = vexbot.VexBot.SERVER;
            class_3222 p = server != null ? server.method_3760().method_14602(id) : null;
            NickManager.Nick n = ORIGINALS.get(id);
            if (p == null || !current(p, n) || !n.nickName().equalsIgnoreCase(name)) {
               return name;
            } else {
               return BotManager.isTrackedBotName(name) ? name : n.original().name();
            }
         }
      } else {
         return name;
      }
   }

   private static void unindex(UUID id, NickManager.Nick n) {
      if (n != null) {
         BY_NICK.remove(n.nickName().toLowerCase(Locale.ROOT), id);
      }
   }

   public static void apply(class_3222 p, String newName, String[] skinTex) {
      NickManager.Nick prev = ORIGINALS.get(p.method_5667());
      GameProfile original = current(p, prev) ? prev.original() : p.method_7334();
      unindex(p.method_5667(), prev);
      ORIGINALS.put(p.method_5667(), new NickManager.Nick(original, newName));
      BY_NICK.put(newName.toLowerCase(Locale.ROOT), p.method_5667());
      GameProfile cur = p.method_7334();
      Multimap<String, Property> backing = LinkedHashMultimap.create();
      cur.properties().forEach((k, v) -> {
         if (skinTex == null || !"textures".equals(k)) {
            backing.put(k, v);
         }
      });
      if (skinTex != null) {
         backing.put("textures", new Property("textures", skinTex[0], skinTex[1]));
      }

      GameProfile nicked = new GameProfile(cur.id(), newName, new PropertyMap(backing));
      Internals.get().setGameProfile(p, nicked);
      VERSION.incrementAndGet();
      refresh(p);
   }

   public static boolean stop(class_3222 p) {
      NickManager.Nick n = ORIGINALS.remove(p.method_5667());
      unindex(p.method_5667(), n);
      VERSION.incrementAndGet();
      if (!current(p, n)) {
         return false;
      } else {
         Internals.get().setGameProfile(p, n.original());
         VERSION.incrementAndGet();
         refresh(p);
         return true;
      }
   }

   public static String originalName(UUID id) {
      NickManager.Nick n = ORIGINALS.get(id);
      return n == null ? null : n.original().name();
   }

   public static void forget(UUID id) {
      unindex(id, ORIGINALS.remove(id));
      VERSION.incrementAndGet();
   }

   private static void refresh(class_3222 p) {
      class_3218 level = p.method_51469();
      class_3324 playerList = level.method_8503().method_3760();
      playerList.method_14581(new class_7828(List.of(p.method_5667())));
      playerList.method_14581(class_2703.method_43886(List.of(p)));
      ViewerRefresh.respawnForViewers(p);
   }

   private record Nick(GameProfile original, String nickName) {
   }
}
