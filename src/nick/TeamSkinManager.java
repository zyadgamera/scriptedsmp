package vexbot.nick;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.class_2703;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3324;
import net.minecraft.class_7828;
import net.minecraft.class_3898.class_3208;
import net.minecraft.server.MinecraftServer;
import vexbot.bot.BotManager;
import vexbot.platform.Internals;
import vexbot.team.TeamManager;

public final class TeamSkinManager {
   private static final int CHECK_INTERVAL = 40;
   private static final Map<String, String[]> TEXTURES = new ConcurrentHashMap<>();
   private static final Map<String, Boolean> RESOLVING = new ConcurrentHashMap<>();
   private static final Map<String, long[]> FAILED = new ConcurrentHashMap<>();
   private static final long RETRY_MIN_MS = 60000L;
   private static final long RETRY_MAX_MS = 1800000L;
   private static final Map<UUID, String> DRESSED = new ConcurrentHashMap<>();
   private static int tickCounter = 0;

   private TeamSkinManager() {
   }

   private static String key(String s) {
      return s.toLowerCase(Locale.ROOT);
   }

   public static void warm(MinecraftServer server, String skinName) {
      if (skinName != null && !skinName.isBlank()) {
         FAILED.remove(key(skinName));
         resolve(server, skinName);
      }
   }

   private static void resolve(MinecraftServer server, String skinName) {
      String k = key(skinName);
      if (RESOLVING.putIfAbsent(k, Boolean.TRUE) == null) {
         SkinStorage.getTexture(server, "vexbot_teamskins", skinName)
            .whenComplete(
               (tex, err) -> {
                  RESOLVING.remove(k);
                  if (err == null && tex != null) {
                     FAILED.remove(k);
                     TEXTURES.put(k, tex);
                     vexbot.VexBot.LOGGER.info("[VexBot] Team skin '{}' ready", skinName);
                  } else {
                     Throwable cause = err == null ? null : (err.getCause() != null ? err.getCause() : err);
                     long now = System.currentTimeMillis();
                     long[] next = FAILED.compute(k, (kk, prev) -> {
                        long delay = prev == null ? 60000L : Math.min(prev[1] * 2L, 1800000L);
                        return new long[]{now + delay, delay};
                     });
                     vexbot.VexBot.LOGGER
                        .warn(
                           "[VexBot] Team skin '{}' could not be loaded: {} (retrying in {}s)",
                           new Object[]{skinName, cause == null ? "unknown error" : cause.getMessage(), next[1] / 1000L}
                        );
                  }
               }
            );
      }
   }

   private static boolean backingOff(String skinName) {
      long[] f = FAILED.get(key(skinName));
      return f != null && System.currentTimeMillis() < f[0];
   }

   public static int wearing(MinecraftServer server, TeamManager.BotTeam team) {
      String[] tex = team.teamSkin == null ? null : TEXTURES.get(key(team.teamSkin));
      if (tex == null) {
         return 0;
      } else {
         int n = 0;

         for (class_3222 bot : botsOf(server, team)) {
            if (tex[0].equals(currentTexture(bot))) {
               n++;
            }
         }

         return n;
      }
   }

   public static int online(MinecraftServer server, TeamManager.BotTeam team) {
      return botsOf(server, team).size();
   }

   public static boolean isReady(String skinName) {
      return skinName != null && TEXTURES.containsKey(key(skinName));
   }

   public static void revert(MinecraftServer server, TeamManager.BotTeam team) {
      for (class_3222 bot : botsOf(server, team)) {
         DRESSED.remove(bot.method_5667());
         if (currentTexture(bot) != null) {
            applyTexture(bot, null);
         }
      }
   }

   public static void onServerTick(MinecraftServer server) {
      if (++tickCounter >= 40) {
         tickCounter = 0;
         Set<UUID> uniformed = new HashSet<>();

         for (TeamManager.BotTeam team : TeamManager.allTeams()) {
            String skin = team.teamSkin;
            if (skin != null && !skin.isBlank()) {
               List<class_3222> bots = botsOf(server, team);

               for (class_3222 bot : bots) {
                  uniformed.add(bot.method_5667());
               }

               String[] tex = TEXTURES.get(key(skin));
               if (tex != null) {
                  for (class_3222 bot : bots) {
                     if (!NickManager.isNicked(bot) && !tex[0].equals(currentTexture(bot))) {
                        applyTexture(bot, tex);
                        DRESSED.put(bot.method_5667(), tex[0]);
                     }
                  }
               } else if (!backingOff(skin)) {
                  resolve(server, skin);
               }
            }
         }

         Iterator<Entry<UUID, String>> it = DRESSED.entrySet().iterator();

         while (it.hasNext()) {
            Entry<UUID, String> e = it.next();
            if (!uniformed.contains(e.getKey())) {
               it.remove();
               class_3222 botx = server.method_3760().method_14602(e.getKey());
               if (botx != null && e.getValue().equals(currentTexture(botx))) {
                  applyTexture(botx, null);
               }
            }
         }
      }
   }

   private static String currentTexture(class_3222 p) {
      Iterator var1 = p.method_7334().properties().get("textures").iterator();
      if (var1.hasNext()) {
         Property prop = (Property)var1.next();
         return prop.value();
      } else {
         return null;
      }
   }

   private static void applyTexture(class_3222 p, String[] tex) {
      GameProfile cur = p.method_7334();
      Multimap<String, Property> backing = LinkedHashMultimap.create();
      cur.properties().forEach((k, v) -> {
         if (!"textures".equals(k)) {
            backing.put(k, v);
         }
      });
      if (tex != null) {
         Property prop = tex[1] != null && !tex[1].isEmpty() ? new Property("textures", tex[0], tex[1]) : new Property("textures", tex[0]);
         backing.put("textures", prop);
      }

      Internals.get().setGameProfile(p, new GameProfile(cur.id(), cur.name(), new PropertyMap(backing)));
      refresh(p);
   }

   private static void refresh(class_3222 p) {
      class_3218 level = p.method_51469();
      class_3324 playerList = level.method_8503().method_3760();
      playerList.method_14581(new class_7828(List.of(p.method_5667())));
      playerList.method_14581(class_2703.method_43886(List.of(p)));
      class_3208 tracked = Internals.get().trackedEntity(level.method_14178().field_17254, p.method_5628());
      if (tracked != null) {
         for (class_3222 viewer : playerList.method_14571()) {
            if (viewer != p) {
               tracked.method_18733(viewer);
               tracked.method_18736(viewer);
            }
         }
      }
   }

   private static List<class_3222> botsOf(MinecraftServer server, TeamManager.BotTeam team) {
      List<class_3222> out = new ArrayList<>();

      for (String name : team.getBotNames()) {
         class_3222 p = server.method_3760().method_14566(name);
         if (p == null) {
            p = BotManager.resolveTrackedBotPlayer(server, name);
         }

         if (p != null) {
            out.add(p);
         }
      }

      return out;
   }
}
