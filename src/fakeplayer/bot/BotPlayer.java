package vexbot.fakeplayer.bot;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.ProfileLookupCallback;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.class_10192;
import net.minecraft.class_10264;
import net.minecraft.class_10707;
import net.minecraft.class_11352;
import net.minecraft.class_11368;
import net.minecraft.class_11372;
import net.minecraft.class_11560;
import net.minecraft.class_12017;
import net.minecraft.class_124;
import net.minecraft.class_1268;
import net.minecraft.class_1282;
import net.minecraft.class_1294;
import net.minecraft.class_1297;
import net.minecraft.class_1304;
import net.minecraft.class_1306;
import net.minecraft.class_1309;
import net.minecraft.class_1313;
import net.minecraft.class_1320;
import net.minecraft.class_1322;
import net.minecraft.class_1324;
import net.minecraft.class_1657;
import net.minecraft.class_1686;
import net.minecraft.class_1702;
import net.minecraft.class_1703;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1934;
import net.minecraft.class_1937;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_247;
import net.minecraft.class_2561;
import net.minecraft.class_2588;
import net.minecraft.class_259;
import net.minecraft.class_2598;
import net.minecraft.class_2680;
import net.minecraft.class_2703;
import net.minecraft.class_2726;
import net.minecraft.class_2799;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3321;
import net.minecraft.class_3324;
import net.minecraft.class_3486;
import net.minecraft.class_3532;
import net.minecraft.class_3738;
import net.minecraft.class_3857;
import net.minecraft.class_4050;
import net.minecraft.class_4844;
import net.minecraft.class_5134;
import net.minecraft.class_5321;
import net.minecraft.class_5454;
import net.minecraft.class_6880;
import net.minecraft.class_7828;
import net.minecraft.class_8103;
import net.minecraft.class_8111;
import net.minecraft.class_8791;
import net.minecraft.class_8792;
import net.minecraft.class_8942;
import net.minecraft.class_9296;
import net.minecraft.class_9334;
import net.minecraft.class_9812;
import net.minecraft.class_2338.class_2339;
import net.minecraft.class_2350.class_2351;
import net.minecraft.class_2350.class_2352;
import net.minecraft.class_2799.class_2800;
import net.minecraft.class_3222.class_10766;
import net.minecraft.class_5217.class_12064;
import net.minecraft.server.MinecraftServer;
import org.jspecify.annotations.NonNull;
import vexbot.bot.BotManager;
import vexbot.bot.InventoryWatcher;
import vexbot.compat.CompatServerPlayer;
import vexbot.compat.LuckPermsCompat;
import vexbot.compat.McCompat;
import vexbot.fakeplayer.bot.connection.BotClientConnection;
import vexbot.fakeplayer.bot.pathing.PathSettings;
import vexbot.i18n.VexText;
import vexbot.nick.NickManager;
import vexbot.perf.BotGrid;
import vexbot.platform.Internals;
import vexbot.platform.Platform;
import vexbot.stats.Stats;
import vexbot.util.BrainLanes;
import vexbot.util.EquipmentSync;
import vexbot.util.MeleeWeaponGuard;
import vexbot.util.ViewerRefresh;
import vexbot.util.WebDetect;

public class BotPlayer extends CompatServerPlayer {
   private static final Set<String> spawning = ConcurrentHashMap.newKeySet();
   public int ping = 0;
   private final List<BotPlayer.DelayedKnockback> pendingKnockbacks = new ArrayList<>();
   private final List<BotPlayer.DelayedExplosionKB> pendingExplosionKB = new ArrayList<>();
   private long shieldDisabledTick = -1L;
   public Runnable fixStartingPosition = () -> {};
   public boolean isAShadow;
   public class_243 spawnPos;
   private class_5321<class_1937> spawnDimension;
   public double spawnYaw;
   public boolean botJoining = false;
   public long gridCell;
   public long gridTick = Long.MIN_VALUE;
   private static int botsJoining = 0;
   private boolean inventoryScreenOpen;
   private BotPathing pathFollower;
   private final PathSettings pathSettings = new PathSettings();
   private static final Map<String, String[]> pendingSkins = new ConcurrentHashMap<>();
   private static final ExecutorService UUID_LOOKUP = Executors.newFixedThreadPool(4, r -> {
      Thread t = new Thread(r, "VexBot UUID lookup");
      t.setDaemon(true);
      return t;
   });
   private static final Map<String, Long> NO_ACCOUNT = new ConcurrentHashMap<>();
   private static final long NO_ACCOUNT_DAYS = 30L;
   private static volatile boolean noAccountLoaded;
   private static volatile long noAccountSavedAt;
   private static final Map<String, UUID> KNOWN = new ConcurrentHashMap<>();
   private static final Map<String, Long> KNOWN_DAY = new ConcurrentHashMap<>();
   private static final Map<String, List<CompletableFuture<UUID>>> PENDING = new LinkedHashMap<>();
   private static boolean batchScheduled;
   private static final long BATCH_GATHER_MS = 50L;
   private static final int BATCH_MAX = 10;
   private static volatile long refusedUntil;
   private static volatile long refusedPause = 60000L;
   private static final long LOOKUP_WAIT_MS = 1500L;
   private static final int FAST_LOOKUP_MAX = 20;
   private static final AtomicInteger FAST_SKINS = new AtomicInteger();
   private static final long SKIN_WAIT_MS = 2000L;
   private static final Map<UUID, GameProfile> SKINS = new ConcurrentHashMap<>();
   private static final double PLAYER_TRANSMIT_RANGE = 6.0E7;
   public static final byte SKIN_CAPE = 1;
   public static final byte SKIN_JACKET = 2;
   public static final byte SKIN_LEFT_SLEEVE = 4;
   public static final byte SKIN_RIGHT_SLEEVE = 8;
   public static final byte SKIN_LEFT_PANT = 16;
   public static final byte SKIN_RIGHT_PANT = 32;
   public static final byte SKIN_HAT = 64;
   private double fitX = Double.NaN;
   private double fitY;
   private double fitZ;
   private final EnumMap<class_4050, Boolean> fitMemo = new EnumMap<>(class_4050.class);
   private final BrainLanes.Slot fitSlot = new BrainLanes.Slot();
   private double sufX = Double.NaN;
   private double sufY;
   private double sufZ;
   private double sufH;
   private boolean sufLast;
   private final BrainLanes.Slot sufSlot = new BrainLanes.Slot();
   private long losTick = -1L;
   private int losTarget;
   private double losX;
   private double losY;
   private double losZ;
   private double losTx;
   private double losTy;
   private double losTz;
   private boolean losResult;
   private static final class_1304[] BODY_SLOTS = new class_1304[]{class_1304.field_6174, class_1304.field_6172, class_1304.field_6166};
   private final class_1799[] wornOk = new class_1799[BODY_SLOTS.length];
   private long shieldRaisedAt;
   private static final int LAVA_DROP_CHECK = 4;
   private long shieldDroppedAt = -1L;
   private static final boolean DEBUG_HURT = Boolean.getBoolean("vexbot.debugHurt");

   public static boolean isAnyBotJoining() {
      return botsJoining > 0;
   }

   public PathSettings getPathSettings() {
      return this.pathSettings;
   }

   public void setPathFollower(BotPathing follower) {
      if (this.pathFollower != null) {
         this.pathFollower.stop();
      }

      this.pathFollower = follower;
   }

   public BotPathing getPathFollower() {
      return this.pathFollower;
   }

   public void clearPathFollower() {
      if (this.pathFollower != null) {
         this.pathFollower.stop();
         this.pathFollower = null;
      }
   }

   public boolean isScreenOpen() {
      return this.inventoryScreenOpen || this.field_7512 != this.field_7498;
   }

   public boolean isContainerOpen() {
      return this.field_7512 != this.field_7498;
   }

   public void openInventoryScreen() {
      this.inventoryScreenOpen = true;
   }

   public void closeScreen() {
      if (this.field_7512 != this.field_7498) {
         this.method_7346();
      }

      this.inventoryScreenOpen = false;
   }

   public class_1703 getActiveMenu() {
      if (this.field_7512 != this.field_7498) {
         return this.field_7512;
      } else {
         return this.inventoryScreenOpen ? this.field_7498 : null;
      }
   }

   public static void setPendingSkin(String name, String value, String signature) {
      if (name != null && value != null && !value.isEmpty()) {
         pendingSkins.put(name.toLowerCase(Locale.ROOT), new String[]{value, signature});
      }
   }

   static GameProfile withTextures(GameProfile profile, String value, String signature) {
      Multimap<String, Property> backing = LinkedHashMultimap.create();
      profile.properties().forEach((k, v) -> {
         if (!"textures".equals(k)) {
            backing.put(k, v);
         }
      });
      Property p = signature != null && !signature.isEmpty() ? new Property("textures", value, signature) : new Property("textures", value);
      backing.put("textures", p);
      return new GameProfile(profile.id(), profile.name(), new PropertyMap(backing));
   }

   void wearTextures(String value, String signature) {
      MinecraftServer server = this.method_51469().method_8503();
      if (server != null) {
         Internals.get().setGameProfile(this, withTextures(this.method_7334(), value, signature));
         class_3324 playerList = server.method_3760();
         playerList.method_14581(new class_7828(List.of(this.method_5667())));
         playerList.method_14581(class_2703.method_43886(List.of(this)));
         class_3218 level = this.method_51469();
         level.method_14178().method_18753(this);
         level.method_14178().method_18755(this);
      }
   }

   static boolean knownNoAccount(String key) {
      loadNoAccount();
      return NO_ACCOUNT.containsKey(key);
   }

   static UUID knownId(String key) {
      loadNoAccount();
      return KNOWN.get(key);
   }

   static void rememberId(String key, UUID id) {
      loadNoAccount();
      if (KNOWN.size() < 200000) {
         KNOWN.put(key, id);
         KNOWN_DAY.put(key, LocalDate.now().toEpochDay());
      }

      saveNoAccount(false);
   }

   static void rememberNoAccount(String key) {
      loadNoAccount();
      if (NO_ACCOUNT.size() < 200000) {
         NO_ACCOUNT.put(key, LocalDate.now().toEpochDay());
      }

      saveNoAccount(false);
   }

   private static GameProfile applyPendingSkin(GameProfile profile) {
      if (profile != null && profile.name() != null) {
         String[] skin = pendingSkins.remove(profile.name().toLowerCase(Locale.ROOT));
         if (skin == null) {
            return profile;
         } else {
            try {
               return withTextures(profile, skin[0], skin[1]);
            } catch (Throwable var3) {
               vexbot.VexBot.LOGGER.warn("[VexBot] Couldn't apply custom skin to '{}' — spawning without it: {}", profile.name(), var3.toString());
               return profile;
            }
         }
      } else {
         return profile;
      }
   }

   public static int createFake(
      String username, MinecraftServer server, class_243 pos, double yaw, double pitch, class_5321<class_1937> dimensionId, class_1934 gamemode, boolean flying
   ) {
      return createFake(username, server, pos, yaw, pitch, dimensionId, gamemode, flying, null);
   }

   public static int createFake(
      String username,
      MinecraftServer server,
      class_243 pos,
      double yaw,
      double pitch,
      class_5321<class_1937> dimensionId,
      class_1934 gamemode,
      boolean flying,
      Runnable onNoUuid
   ) {
      class_3218 worldIn = server.method_3847(dimensionId);
      spawning.add(username);
      lookupUuid(server, username).whenCompleteAsync((found, err) -> {
         UUID uuid = err == null ? found : null;
         if (uuid == null) {
            server.method_73550().comp_4407().method_72367(server.method_3816() && server.method_3828());
            uuid = class_4844.method_43344(username);
         }

         if (uuid == null) {
            spawning.remove(username);
            if (onNoUuid != null) {
               onNoUuid.run();
            }
         } else {
            continueSpawn(username, server, worldIn, uuid, pos, yaw, pitch, dimensionId, gamemode, flying);
         }
      }, server);
      return 1;
   }

   private static CompletableFuture<UUID> lookupUuid(MinecraftServer server, String username) {
      loadNoAccount();
      String key = username.toLowerCase(Locale.ROOT);
      if (NO_ACCOUNT.containsKey(key)) {
         return CompletableFuture.completedFuture(null);
      } else {
         UUID known = KNOWN.get(key);
         if (known != null) {
            return CompletableFuture.completedFuture(known);
         } else if (System.currentTimeMillis() < refusedUntil) {
            return CompletableFuture.completedFuture(null);
         } else {
            synchronized (PENDING) {
               if (PENDING.size() >= 20) {
                  return CompletableFuture.completedFuture(null);
               }
            }

            CompletableFuture<UUID> f = new CompletableFuture<>();
            f.completeOnTimeout(null, 1500L, TimeUnit.MILLISECONDS);
            synchronized (PENDING) {
               PENDING.computeIfAbsent(key, k -> new ArrayList<>()).add(f);
               if (!batchScheduled) {
                  batchScheduled = true;
                  CompletableFuture.delayedExecutor(50L, TimeUnit.MILLISECONDS, UUID_LOOKUP).execute(() -> runBatch(server));
               }

               return f;
            }
         }
      }
   }

   private static void runBatch(MinecraftServer server) {
      Map<String, List<CompletableFuture<UUID>>> batch = new LinkedHashMap<>();
      synchronized (PENDING) {
         Iterator<Entry<String, List<CompletableFuture<UUID>>>> it = PENDING.entrySet().iterator();

         while (it.hasNext() && batch.size() < 10) {
            Entry<String, List<CompletableFuture<UUID>>> e = it.next();
            batch.put(e.getKey(), e.getValue());
            it.remove();
         }

         batchScheduled = !PENDING.isEmpty();
         if (batchScheduled) {
            UUID_LOOKUP.execute(() -> runBatch(server));
         }
      }

      final Map<String, UUID> found = new ConcurrentHashMap<>();
      final Set<String> missing = ConcurrentHashMap.newKeySet();
      if (System.currentTimeMillis() < refusedUntil) {
         for (Entry<String, List<CompletableFuture<UUID>>> e : batch.entrySet()) {
            for (CompletableFuture<UUID> f : e.getValue()) {
               f.complete(null);
            }
         }
      } else {
         final AtomicBoolean refused = new AtomicBoolean();

         try {
            server.method_73550().comp_839().findProfilesByNames(batch.keySet().toArray(new String[0]), new ProfileLookupCallback() {
               public void onProfileLookupSucceeded(String name, UUID id) {
                  found.put(name.toLowerCase(Locale.ROOT), id);
               }

               public void onProfileLookupFailed(String name, Exception ex) {
                  if (ex != null && ex.getClass().getSimpleName().equals("ProfileNotFoundException")) {
                     missing.add(name.toLowerCase(Locale.ROOT));
                  } else {
                     refused.set(true);
                  }
               }
            });
         } catch (Throwable var15) {
            vexbot.VexBot.LOGGER.warn("[VexBot] Account lookup for {} name(s) failed: {}", batch.size(), var15.toString());
            refused.set(true);
         }

         long nowMs = System.currentTimeMillis();
         if (refused.get()) {
            if (nowMs >= refusedUntil) {
               long pause = refusedPause;
               refusedUntil = nowMs + pause;
               refusedPause = Math.min(600000L, pause * 2L);
               vexbot.VexBot.LOGGER
                  .warn(
                     "[VexBot] Mojang is refusing name lookups (too many at once). For the next {} s bots spawn without asking for their account skin.",
                     pause / 1000L
                  );
            }
         } else if (!found.isEmpty() || !missing.isEmpty()) {
            refusedPause = 60000L;
         }

         long today = LocalDate.now().toEpochDay();

         for (Entry<String, List<CompletableFuture<UUID>>> e : batch.entrySet()) {
            String key = e.getKey();
            UUID id = found.get(key);
            if (id != null) {
               if (KNOWN.size() < 200000) {
                  KNOWN.put(key, id);
                  KNOWN_DAY.put(key, today);
               }
            } else if (missing.contains(key) && NO_ACCOUNT.size() < 200000) {
               NO_ACCOUNT.put(key, today);
            }

            for (CompletableFuture<UUID> f : e.getValue()) {
               f.complete(id);
            }
         }

         saveNoAccount(false);
      }
   }

   private static Path noAccountFile() {
      return Platform.get().configDir().resolve("vexbot_noaccount.json");
   }

   private static synchronized void loadNoAccount() {
      if (!noAccountLoaded) {
         noAccountLoaded = true;

         try {
            Path f = noAccountFile();
            if (!Files.isRegularFile(f)) {
               return;
            }

            long today = LocalDate.now().toEpochDay();
            JsonObject o = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
            if (!o.has("_v") || o.get("_v").getAsInt() < 2) {
               o = new JsonObject();
            }

            for (Entry<String, JsonElement> e : o.entrySet()) {
               if (!e.getKey().startsWith("_")) {
                  long day = e.getValue().getAsLong();
                  if (today - day < 30L) {
                     NO_ACCOUNT.put(e.getKey(), day);
                  }
               }
            }
         } catch (Exception var10) {
            vexbot.VexBot.LOGGER.warn("[VexBot] Could not read vexbot_noaccount.json: {}", var10.toString());
         }

         try {
            Path fx = nameIdsFile();
            if (!Files.isRegularFile(fx)) {
               return;
            }

            long today = LocalDate.now().toEpochDay();
            JsonObject o = JsonParser.parseString(Files.readString(fx)).getAsJsonObject();

            for (Entry<String, JsonElement> ex : o.entrySet()) {
               JsonArray a = ex.getValue().getAsJsonArray();
               long day = a.get(1).getAsLong();
               if (today - day < 30L) {
                  KNOWN.put(ex.getKey(), UUID.fromString(a.get(0).getAsString()));
                  KNOWN_DAY.put(ex.getKey(), day);
               }
            }
         } catch (Exception var9) {
            vexbot.VexBot.LOGGER.warn("[VexBot] Could not read vexbot_nameids.json: {}", var9.toString());
         }
      }
   }

   private static Path nameIdsFile() {
      return Platform.get().configDir().resolve("vexbot_nameids.json");
   }

   public static synchronized void saveNoAccount(boolean force) {
      long now = System.currentTimeMillis();
      if (noAccountLoaded && (force || now - noAccountSavedAt >= 5000L)) {
         noAccountSavedAt = now;

         try {
            JsonObject o = new JsonObject();
            o.addProperty("_v", 2);
            NO_ACCOUNT.forEach(o::addProperty);
            Files.writeString(noAccountFile(), o.toString());
            JsonObject k = new JsonObject();
            KNOWN.forEach((name, id) -> {
               JsonArray a = new JsonArray();
               a.add(id.toString());
               a.add(KNOWN_DAY.getOrDefault(name, LocalDate.now().toEpochDay()));
               k.add(name, a);
            });
            Files.writeString(nameIdsFile(), k.toString());
         } catch (Exception var5) {
            vexbot.VexBot.LOGGER.warn("[VexBot] Could not write vexbot_noaccount.json: {}", var5.toString());
         }
      }
   }

   private static void continueSpawn(
      String username,
      MinecraftServer server,
      class_3218 worldIn,
      UUID uuid,
      class_243 pos,
      double yaw,
      double pitch,
      class_5321<class_1937> dimensionId,
      class_1934 gamemode,
      boolean flying
   ) {
      UUID skinId = uuid;
      if (hasNonBotPlayerData(server, uuid, username)) {
         uuid = botOnlyUuid(username);
         vexbot.VexBot.LOGGER.info("[VexBot] '{}' is a real player's name here — spawning the bot as {} to keep their save untouched.", username, uuid);
      }

      GameProfile gameprofile = new GameProfile(uuid, username);
      String name = gameprofile.name();
      UUID botId = uuid;
      (LateSkins.has(username) ? CompletableFuture.completedFuture(null) : fetchGameProfile(server, skinId)).whenCompleteAsync((p, t) -> {
         spawning.remove(name);
         GameProfile current;
         if (t == null && p != null && !p.name().isEmpty()) {
            current = new GameProfile(botId, gameprofile.name(), p.properties());
            LateSkins.remember(gameprofile.name(), p);
         } else {
            current = gameprofile;
         }

         GameProfile ready = current;
         BotManager.enqueuePlacement(name, () -> {
            try {
               placeBot(server, worldIn, ready, pos, yaw, pitch, dimensionId, gamemode, flying);
            } catch (Throwable var13x) {
               vexbot.VexBot.LOGGER.error("[VexBot] Failed to place bot '{}': {}", new Object[]{name, var13x.toString(), var13x});
            }
         });
      }, server);
   }

   private static void placeBot(
      MinecraftServer server,
      class_3218 worldIn,
      GameProfile current,
      class_243 pos,
      double yaw,
      double pitch,
      class_5321<class_1937> dimensionId,
      class_1934 gamemode,
      boolean flying
   ) {
      current = applyPendingSkin(current);
      current = LateSkins.withRemembered(current);
      BotPlayer instance = new BotPlayer(server, worldIn, current, class_8791.method_53821(), false);
      instance.fixStartingPosition = () -> instance.method_5808(pos.field_1352, pos.field_1351, pos.field_1350, (float)yaw, (float)pitch);
      LuckPermsCompat.preloadUser(current.id(), current.name());
      instance.botJoining = true;
      botsJoining++;

      try {
         server.method_3760().method_14570(new BotClientConnection(class_2598.field_11941), instance, class_8792.method_53824(current, false));
      } catch (Throwable var16) {
         vexbot.VexBot.LOGGER.warn("[VexBot] A mod's player-join handler errored while spawning bot '{}' — keeping the bot alive.", current.name(), var16);
      } finally {
         instance.botJoining = false;
         if (botsJoining > 0) {
            botsJoining--;
         }
      }

      loadPlayerData(instance);
      instance.method_5848();

      assert worldIn != null;

      instance.method_48105(worldIn, pos.field_1352, pos.field_1351, pos.field_1350, Set.of(), (float)yaw, (float)pitch, true);
      instance.method_38785();
      instance.method_31548().method_5448();
      instance.method_18799(class_243.field_1353);
      instance.method_6033(20.0F);
      instance.method_31482();
      Objects.requireNonNull(instance.method_5996(class_5134.field_47761)).method_6192(0.6F);
      instance.field_13974.method_30118(gamemode);
      instance.spawnPos = pos;
      instance.spawnDimension = dimensionId;
      instance.method_26284(new class_10766(class_12064.method_74895(dimensionId, class_2338.method_49638(pos), (float)yaw, (float)pitch), true), false);
      instance.ping = 0;
      instance.spawnYaw = yaw;
      server.method_3760().method_14589(new class_2726(instance, (byte)(instance.field_6241 * 256.0F / 360.0F)), dimensionId);
      server.method_3760().method_14589(class_10264.method_64558(instance), dimensionId);
      instance.field_6011.method_12778(field_62514, (byte)127);
      instance.method_31549().field_7479 = flying;
      LateSkins.joined(server, instance);
   }

   private static CompletableFuture<GameProfile> fetchGameProfile(MinecraftServer server, UUID name) {
      if (name.version() == 3) {
         return CompletableFuture.completedFuture(null);
      } else {
         GameProfile known = SKINS.get(name);
         if (known != null) {
            return CompletableFuture.completedFuture(known);
         } else if (FAST_SKINS.get() >= 20) {
            return CompletableFuture.completedFuture(null);
         } else {
            FAST_SKINS.incrementAndGet();
            class_9296 resolvableProfile = class_9296.method_73312(name);
            CompletableFuture<GameProfile> skin = resolvableProfile.method_73306(server.method_73550().comp_4624())
               .whenComplete((p, t) -> FAST_SKINS.decrementAndGet())
               .thenApply(p -> {
                  if (p != null && !p.name().isEmpty() && !p.properties().isEmpty() && SKINS.size() < 5000) {
                     SKINS.put(name, p);
                  }

                  return (GameProfile)p;
               });
            return skin.toCompletableFuture().copy().completeOnTimeout(null, 2000L, TimeUnit.MILLISECONDS);
         }
      }
   }

   private static UUID botOnlyUuid(String username) {
      return UUID.nameUUIDFromBytes(("VexBotBot:" + username.toLowerCase(Locale.ROOT)).getBytes(StandardCharsets.UTF_8));
   }

   private static boolean hasNonBotPlayerData(MinecraftServer server, UUID uuid, String username) {
      try {
         return server.method_3760().method_14600(new class_11560(uuid, username)).map(tag -> !tag.method_10545("botPlayerPing")).orElse(false);
      } catch (Throwable var4) {
         return false;
      }
   }

   private static void loadPlayerData(BotPlayer player) {
      player.method_51469()
         .method_8503()
         .method_3760()
         .method_14600(player.method_72498())
         .map(tag -> class_11352.method_71417(class_8942.field_60348, player.method_56673(), tag))
         .ifPresent(valueInput -> {
            player.method_5651(valueInput);
            player.method_64131(valueInput);
            player.method_64125(valueInput);
         });
   }

   public void copycat(class_3222 otherPlayer) {
      BotPlayerActionPack srcPack = Internals.get().actionPack(otherPlayer);
      if (srcPack != null) {
         BotPlayerActionPack dstPack = Internals.get().actionPack(this);
         if (dstPack != null) {
            dstPack.copyFrom(srcPack);
            this.method_31548().method_5448();

            for (int i = 0; i < otherPlayer.method_31548().method_5439(); i++) {
               this.method_31548().method_5447(i, otherPlayer.method_31548().method_5438(i).method_7972());
            }

            this.field_7498.method_34252();
         }
      }
   }

   public static BotPlayer respawnFake(MinecraftServer server, class_3218 level, GameProfile profile, class_8791 cli) {
      return new BotPlayer(server, level, profile, cli, false);
   }

   public static boolean isSpawningPlayer(String username) {
      return spawning.contains(username);
   }

   private BotPlayer(MinecraftServer server, class_3218 worldIn, GameProfile profile, class_8791 cli, boolean shadow) {
      super(server, worldIn, profile, cli);
      this.isAShadow = shadow;
      applyLocatorBar(this);
      InventoryWatcher.install(this);
   }

   public static void applyLocatorBar(class_3222 bot) {
      class_1324 range = bot.method_5996(class_5134.field_59672);
      if (range != null) {
         double want = vexbot.BotSettings.botLocatorBar ? 6.0E7 : 0.0;
         if (range.method_6201() != want) {
            range.method_6192(want);
         }
      }
   }

   public void toggleSkinPart(byte mask) {
      byte current = (Byte)this.field_6011.method_12789(field_62514);
      this.field_6011.method_12778(field_62514, (byte)(current ^ mask));
   }

   public boolean isSkinPartEnabled(byte mask) {
      return ((Byte)this.field_6011.method_12789(field_62514) & mask) != 0;
   }

   public CompletableFuture<Boolean> forceLoadSkin() {
      return this.forceLoadSkin(this.method_5667());
   }

   public CompletableFuture<Boolean> forceLoadSkin(String name) {
      MinecraftServer server = this.method_51469().method_8503();
      return CompletableFuture.<UUID>supplyAsync(() -> {
         server.method_73550().comp_4407().method_72367(false);
         UUID uuid = class_3321.method_14546(server, name);
         if (uuid == null) {
            server.method_73550().comp_4407().method_72367(server.method_3816() && server.method_3828());
            uuid = class_4844.method_43344(name);
         }

         return uuid;
      }).thenCompose(uuid -> uuid == null ? CompletableFuture.completedFuture(false) : this.forceLoadSkin(uuid));
   }

   public CompletableFuture<Boolean> forceLoadSkin(UUID skinUUID) {
      MinecraftServer server = this.method_51469().method_8503();
      String uuidStr = skinUUID.toString().replace("-", "");
      return CompletableFuture.<JsonObject>supplyAsync(
            () -> {
               try {
                  HttpURLConnection connection = (HttpURLConnection)URI.create(
                        "https://sessionserver.mojang.com/session/minecraft/profile/" + uuidStr + "?unsigned=false"
                     )
                     .toURL()
                     .openConnection();
                  connection.setConnectTimeout(5000);
                  connection.setReadTimeout(5000);
                  if (connection.getResponseCode() != 200) {
                     return null;
                  } else {
                     JsonObject var3x;
                     try (InputStreamReader reader = new InputStreamReader(connection.getInputStream())) {
                        var3x = JsonParser.parseReader(reader).getAsJsonObject();
                     }

                     return var3x;
                  }
               } catch (Exception var7) {
                  return null;
               }
            }
         )
         .thenApplyAsync(json -> {
            if (json == null) {
               return false;
            } else {
               Builder<String, Property> builder = ImmutableMultimap.builder();
               JsonArray properties = json.getAsJsonArray("properties");
               if (properties != null) {
                  for (JsonElement element : properties) {
                     JsonObject prop = element.getAsJsonObject();
                     String propName = prop.get("name").getAsString();
                     String value = prop.get("value").getAsString();
                     String signature = prop.has("signature") ? prop.get("signature").getAsString() : null;
                     builder.put(propName, new Property(propName, value, signature));
                  }
               }

               String botName = this.method_7334().name();
               GameProfile newProfile = new GameProfile(this.method_5667(), botName, new PropertyMap(builder.build()));
               Internals.get().setGameProfile(this, newProfile);
               class_3324 playerList = server.method_3760();
               playerList.method_14581(new class_7828(List.of(this.method_5667())));
               playerList.method_14581(class_2703.method_43886(List.of(this)));
               class_3218 level = this.method_51469();
               level.method_14178().method_18753(this);
               level.method_14178().method_18755(this);
               return true;
            }
         }, server);
   }

   public void setMainHand(class_1306 arm) {
      this.field_6011.method_12778(field_62513, arm);
   }

   @NonNull
   public class_243 method_63563() {
      BotPlayerActionPack ap = Internals.get().actionPack(this);
      float forward = ap.getForward();
      float strafing = ap.getStrafing();
      if (forward == 0.0F && strafing == 0.0F) {
         return class_243.field_1353;
      } else {
         float yawRad = this.method_36454() * (float) (Math.PI / 180.0);
         double sin = Math.sin(yawRad);
         double cos = Math.cos(yawRad);
         return new class_243(strafing * cos - forward * sin, 0.0, forward * cos + strafing * sin);
      }
   }

   public void method_5784(@NonNull class_1313 moverType, @NonNull class_243 vec3) {
      double oldX = this.method_23317();
      double oldZ = this.method_23321();
      super.method_5784(moverType, vec3);
      BotGrid.moved(this);
      float movedX = (float)(this.method_23317() - oldX);
      float movedZ = (float)(this.method_23321() - oldZ);
      Internals.get().actionPack(this).updateAutoJump(movedX, movedZ);
   }

   public void method_7318() {
      if (!this.method_6113() && !this.method_7325() && !this.method_5765()) {
         class_4050 wanted = this.method_5681()
            ? class_4050.field_18079
            : (
               this.method_6128()
                  ? class_4050.field_18077
                  : (
                     this.method_6123()
                        ? class_4050.field_18080
                        : (this.method_5715() && !this.method_31549().field_7479 ? class_4050.field_18081 : class_4050.field_18076)
                  )
            );
         if (this.method_52558(wanted)) {
            this.method_18380(wanted);
         } else if (this.method_52558(class_4050.field_18079)) {
            this.method_18380(this.method_52558(class_4050.field_18081) ? class_4050.field_18081 : class_4050.field_18079);
         }
      } else {
         super.method_7318();
      }
   }

   protected boolean method_52558(@NonNull class_4050 pose) {
      double x = this.method_23317();
      double y = this.method_23318();
      double z = this.method_23321();
      double mx = x - this.fitX;
      double my = y - this.fitY;
      double mz = z - this.fitZ;
      if (!(mx * mx + my * my + mz * mz < 0.25) || this.fitSlot.due(this, 4)) {
         this.fitMemo.clear();
         this.fitX = x;
         this.fitY = y;
         this.fitZ = z;
      }

      Boolean known = this.fitMemo.get(pose);
      if (known != null) {
         return known;
      } else {
         boolean fits = this.fitsNow(pose);
         this.fitMemo.put(pose, fits);
         return fits;
      }
   }

   private boolean fitsNow(class_4050 pose) {
      if (BotCollisionSweep.ENABLED) {
         class_238 box = this.method_18377(pose).method_30757(this.method_73189()).method_1011(1.0E-7);
         class_3218 level = this.method_51469();
         int sweep = BotCollisionSweep.sweep(level, this, box, false);
         if (sweep != 2) {
            return sweep == 0 && level.method_76792(this, box) && level.method_76793(this, box);
         }
      }

      return super.method_52558(pose);
   }

   protected void method_51703(boolean onGround, class_243 movement) {
      if (onGround && BotCollisionSweep.ENABLED) {
         class_238 box = this.method_5829();
         class_238 feet = new class_238(box.field_1323, box.field_1322 - 1.0E-6, box.field_1321, box.field_1320, box.field_1322, box.field_1324);
         Optional<class_2338> support = BotCollisionSweep.supportingBlock(this.method_51469(), this, feet);
         if (support == null) {
            super.method_51703(true, movement);
         } else {
            Internals internals = Internals.get();
            if (support.isPresent() || internals.onGroundNoBlocks(this)) {
               this.field_44784 = support;
            } else if (movement != null) {
               class_238 moved = feet.method_989(-movement.field_1352, 0.0, -movement.field_1350);
               support = BotCollisionSweep.supportingBlock(this.method_51469(), this, moved);
               if (support == null) {
                  support = this.method_51469().method_51718(this, moved);
               }

               this.field_44784 = support;
            }

            internals.setOnGroundNoBlocks(this, support.isEmpty());
         }
      } else {
         super.method_51703(onGround, movement);
      }
   }

   public boolean method_5757() {
      if (!BotCollisionSweep.ENABLED) {
         return super.method_5757();
      } else if (!this.method_6113() && !this.field_5960) {
         float width = this.method_17681() * 0.8F;
         class_238 eyes = class_238.method_30048(this.method_33571(), width, 1.0E-6, width);
         int minX = class_3532.method_15357(eyes.field_1323);
         int minY = class_3532.method_15357(eyes.field_1322);
         int minZ = class_3532.method_15357(eyes.field_1321);
         int maxX = class_3532.method_15357(eyes.field_1320);
         int maxY = class_3532.method_15357(eyes.field_1325);
         int maxZ = class_3532.method_15357(eyes.field_1324);
         class_2339 pos = new class_2339();

         for (int z = minZ; z <= maxZ; z++) {
            for (int y = minY; y <= maxY; y++) {
               for (int x = minX; x <= maxX; x++) {
                  pos.method_10103(x, y, z);
                  class_2680 state = this.method_51469().method_8320(pos);
                  if (!state.method_26215()
                     && state.method_26228(this.method_51469(), pos)
                     && class_259.method_1074(
                        state.method_26220(this.method_51469(), pos).method_66507(pos), class_259.method_1078(eyes), class_247.field_16896
                     )) {
                     return true;
                  }
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   @NonNull
   public Iterable<class_1297> method_5736() {
      return (Iterable<class_1297>)(this.method_5685().isEmpty() ? Collections.emptyList() : super.method_5736());
   }

   public void method_6116(@NonNull class_1304 slot, @NonNull class_1799 previous, @NonNull class_1799 stack) {
      if (!this.method_6115()) {
         super.method_6116(slot, previous, stack);
      }
   }

   public void method_5768(@NonNull class_3218 level) {
      this.kill(VexText.literal("Killed"));
   }

   public void method_7324(@NonNull class_1297 target) {
      if (target instanceof class_1309) {
         MeleeWeaponGuard.ensureWeapon(this);
      }

      if (!(target instanceof class_1309)
         || !this.method_6047().method_57826(class_9334.field_50075) && !this.method_6047().method_31574(class_1802.field_8574)) {
         if (!(target instanceof class_1309) || !WebDetect.webBlocksHit(this, target)) {
            super.method_7324(target);
         }
      }
   }

   public void botPlayerDisconnect(class_2561 reason) {
      this.method_51469()
         .method_8503()
         .method_63588(new class_3738(this.method_51469().method_8503().method_3780(), () -> this.field_13987.method_10839(new class_9812(reason))));
   }

   public void kill(class_2561 reason) {
      this.shakeOff();
      if (reason.method_10851() instanceof class_2588 text && text.method_11022().equals("multiplayer.disconnect.duplicate_login")) {
         this.field_13987.method_10839(new class_9812(reason));
      } else {
         this.method_64397(this.method_51469(), this.method_51469().method_48963().method_48829(), Float.MAX_VALUE);
      }
   }

   public boolean method_6057(@NonNull class_1297 entity) {
      long now = this.method_51469().method_75260();
      double ey = this.method_23320();
      double ty = entity.method_23320();
      if (now == this.losTick
         && entity.method_5628() == this.losTarget
         && this.method_23317() == this.losX
         && ey == this.losY
         && this.method_23321() == this.losZ
         && entity.method_23317() == this.losTx
         && ty == this.losTy
         && entity.method_23321() == this.losTz) {
         return this.losResult;
      } else {
         boolean r = super.method_6057(entity);
         this.losTick = now;
         this.losTarget = entity.method_5628();
         this.losX = this.method_23317();
         this.losY = ey;
         this.losZ = this.method_23321();
         this.losTx = entity.method_23317();
         this.losTy = ty;
         this.losTz = entity.method_23321();
         this.losResult = r;
         return r;
      }
   }

   private void evictUnwearable() {
      for (int i = 0; i < BODY_SLOTS.length; i++) {
         class_1304 s = BODY_SLOTS[i];
         class_1799 st = this.method_6118(s);
         if (st.method_7960()) {
            this.wornOk[i] = null;
         } else if (st != this.wornOk[i]) {
            class_10192 eq = (class_10192)st.method_58694(class_9334.field_54196);
            if (eq != null && eq.comp_3174() == s) {
               this.wornOk[i] = st;
            } else {
               this.wornOk[i] = null;
               class_1799 out = st.method_7972();
               this.method_5673(s, class_1799.field_8037);
               this.method_31548().method_7394(out);
               if (!out.method_7960()) {
                  McCompat.drop(this, out, false);
               }
            }
         }
      }
   }

   public int shieldUpTicks() {
      return this.method_6115() && this.method_6030().method_57826(class_9334.field_56396)
         ? (int)Math.min(2147483647L, this.method_51469().method_75260() - this.shieldRaisedAt)
         : 0;
   }

   public boolean stuckInBlock() {
      return this.field_17046.method_1027() > 1.0E-7;
   }

   public Set<class_12017<?>> method_74538() {
      return Set.of();
   }

   public void method_5728(boolean sprinting) {
      if (sprinting == this.method_5624()) {
         class_1324 speed = this.method_5996(class_5134.field_23719);
         class_1322 mod = Internals.get().sprintSpeedModifier();
         if (speed != null && mod != null) {
            class_1322 current = speed.method_6199(mod.comp_2447());
            if (sprinting ? mod.equals(current) : current == null) {
               return;
            }
         }
      }

      super.method_5728(sprinting);
   }

   protected class_243 method_18796(class_243 movement, class_1313 type) {
      movement = super.method_18796(movement, type);
      if (type != class_1313.field_6308 && type != class_1313.field_6305) {
         return movement;
      } else if (this.method_24828() && !(movement.field_1351 > 0.0) && !this.method_5771()) {
         double x = movement.field_1352;
         double z = movement.field_1350;
         if (!(x * x + z * z < 1.0E-8) && this.lavaNear(x, z)) {
            double step = 0.05;

            while (x != 0.0 && this.intoLava(x, 0.0)) {
               x = Math.abs(x) < 0.05 ? 0.0 : x - Math.copySign(0.05, x);
            }

            while (z != 0.0 && this.intoLava(0.0, z)) {
               z = Math.abs(z) < 0.05 ? 0.0 : z - Math.copySign(0.05, z);
            }

            while (x != 0.0 && z != 0.0 && this.intoLava(x, z)) {
               x = Math.abs(x) < 0.05 ? 0.0 : x - Math.copySign(0.05, x);
               z = Math.abs(z) < 0.05 ? 0.0 : z - Math.copySign(0.05, z);
            }

            return new class_243(x, movement.field_1351, z);
         } else {
            return movement;
         }
      } else {
         return movement;
      }
   }

   private boolean lavaNear(double dx, double dz) {
      class_238 bb = this.method_5829().method_989(dx, 0.0, dz);
      class_3218 level = this.method_51469();
      class_2339 pos = new class_2339();
      int top = class_3532.method_15357(bb.field_1325 - 1.0E-6);
      int feet = class_3532.method_15357(bb.field_1322 + 1.0E-6);

      for (int bx = class_3532.method_15357(bb.field_1323); bx <= class_3532.method_15357(bb.field_1320 - 1.0E-6); bx++) {
         for (int bz = class_3532.method_15357(bb.field_1321); bz <= class_3532.method_15357(bb.field_1324 - 1.0E-6); bz++) {
            for (int by = top; by >= feet - 4; by--) {
               class_2680 st = level.method_8320(pos.method_10103(bx, by, bz));
               if (st.method_26227().method_15767(class_3486.field_15518)) {
                  return true;
               }

               if (by < feet && !st.method_26220(level, pos).method_1110()) {
                  break;
               }
            }
         }
      }

      return false;
   }

   public void method_6043() {
      if (!this.method_24828() || this.method_5771() || !this.jumpLandsInLava()) {
         super.method_6043();
      }
   }

   private boolean jumpLandsInLava() {
      class_243 v = this.method_18798();
      double vx = v.field_1352;
      double vz = v.field_1350;
      float yaw = this.method_36454() * (float) (Math.PI / 180.0);
      double sin = class_3532.method_15374(yaw);
      double cos = class_3532.method_15362(yaw);
      if (this.method_5624()) {
         vx += -sin * 0.2;
         vz += cos * 0.2;
      }

      double ix = this.field_6212;
      double iz = this.field_6250;
      double in = Math.sqrt(ix * ix + iz * iz);
      double ax = 0.0;
      double az = 0.0;
      if (in > 1.0E-4) {
         double accel = (this.method_5624() ? 0.026 : 0.02) / Math.max(1.0, in);
         ix *= accel;
         iz *= accel;
         ax = ix * cos - iz * sin;
         az = iz * cos + ix * sin;
      }

      double px = 0.0;
      double pz = 0.0;
      double py = 0.0;
      double vy = this.method_6106();

      for (int t = 0; t < 40; t++) {
         vx += ax;
         vz += az;
         px += vx;
         pz += vz;
         py += vy;
         if (t > 0 && py <= 0.0) {
            break;
         }

         vx *= 0.91;
         vz *= 0.91;
         vy = (vy - 0.08) * 0.98;
      }

      return px * px + pz * pz < 0.01 ? false : this.lavaNear(px, pz) && this.intoLava(px, pz);
   }

   private boolean intoLava(double dx, double dz) {
      class_238 bb = this.method_5829().method_989(dx, 0.0, dz);
      class_3218 level = this.method_51469();
      class_2339 pos = new class_2339();
      int top = class_3532.method_15357(bb.field_1325 - 1.0E-6);
      int feet = class_3532.method_15357(bb.field_1322 + 1.0E-6);
      boolean supported = !level.method_8587(
         this, new class_238(bb.field_1323, bb.field_1322 - this.method_49476() - 1.0E-5, bb.field_1321, bb.field_1320, bb.field_1322, bb.field_1324)
      );

      for (int bx = class_3532.method_15357(bb.field_1323); bx <= class_3532.method_15357(bb.field_1320 - 1.0E-6); bx++) {
         for (int bz = class_3532.method_15357(bb.field_1321); bz <= class_3532.method_15357(bb.field_1324 - 1.0E-6); bz++) {
            for (int by = top; by >= feet - 4; by--) {
               class_2680 st = level.method_8320(pos.method_10103(bx, by, bz));
               boolean lava = st.method_26227().method_15767(class_3486.field_15518);
               if (lava && (by >= feet || !supported)) {
                  return true;
               }

               if (by < feet && !st.method_26220(level, pos).method_1110()) {
                  break;
               }
            }
         }
      }

      return false;
   }

   public void method_6019(@NonNull class_1268 hand) {
      class_1799 stack = this.method_5998(hand);
      if (!stack.method_57826(class_9334.field_56396) || !this.method_7357().method_7904(stack)) {
         boolean wasUsing = this.method_6115();
         if (!wasUsing) {
            EquipmentSync.syncNow(this);
         }

         super.method_6019(hand);
         if (!wasUsing && this.method_6115()) {
            this.field_6011.method_49743(field_6257, (Byte)this.field_6011.method_12789(field_6257), true);
            long now = this.method_51469().method_75260();
            if (this.shieldDroppedAt != now || !this.method_6030().method_57826(class_9334.field_56396)) {
               this.shieldRaisedAt = now;
            }
         }
      }
   }

   public void method_6021() {
      if (this.method_6115() && this.method_6030().method_57826(class_9334.field_56396)) {
         this.shieldDroppedAt = this.method_51469().method_75260();
      }

      super.method_6021();
   }

   public void method_5773() {
      if (this.method_51469().method_8503().method_3780() % 10 == Math.floorMod(this.method_5628(), 10)) {
         this.field_13987.method_14372();
         this.method_51469().method_14178().method_14096(this);
      }

      this.field_7512.method_34256();
      if (this.method_6115()) {
         class_1799 use = this.method_6030();
         if (use.method_57826(class_9334.field_56396) && this.method_7357().method_7904(use)) {
            this.method_6021();
         }
      }

      this.evictUnwearable();

      try {
         double startX = this.method_23317();
         double startY = this.method_23318();
         double startZ = this.method_23321();
         super.method_5773();
         if (!this.field_5960 && this.cornerColumnsSuffocate()) {
            this.moveTowardsClosestSpace(this.method_23317() - this.method_17681() * 0.35, this.method_23321() + this.method_17681() * 0.35);
            this.moveTowardsClosestSpace(this.method_23317() - this.method_17681() * 0.35, this.method_23321() - this.method_17681() * 0.35);
            this.moveTowardsClosestSpace(this.method_23317() + this.method_17681() * 0.35, this.method_23321() - this.method_17681() * 0.35);
            this.moveTowardsClosestSpace(this.method_23317() + this.method_17681() * 0.35, this.method_23321() + this.method_17681() * 0.35);
         }

         this.method_14226();
         this.processPendingKBs();
         if (this.pathFollower != null) {
            this.pathFollower.tick();
            if (this.pathFollower.isDone()) {
               this.pathFollower = null;
            }
         }

         class_243 movement = new class_243(this.method_23317() - startX, this.method_23318() - startY, this.method_23321() - startZ);
         this.method_52208(movement);
         if (movement.method_1027() > 1.0E-5F) {
            this.method_14234();
         }
      } catch (NullPointerException var8) {
      }
   }

   private void moveTowardsClosestSpace(double x, double z) {
      class_2338 pos = class_2338.method_49637(x, this.method_23318(), z);
      if (this.suffocatesAt(pos)) {
         double xd = x - pos.method_10263();
         double zd = z - pos.method_10260();
         class_2350 dir = null;
         double closest = Double.MAX_VALUE;

         for (class_2350 direction : new class_2350[]{class_2350.field_11039, class_2350.field_11034, class_2350.field_11043, class_2350.field_11035}) {
            double axisDistance = direction.method_10166().method_10172(xd, 0.0, zd);
            double distanceToEdge = direction.method_10171() == class_2352.field_11056 ? 1.0 - axisDistance : axisDistance;
            if (distanceToEdge < closest && !this.suffocatesAt(pos.method_10093(direction))) {
               closest = distanceToEdge;
               dir = direction;
            }
         }

         if (dir != null) {
            class_243 oldMovement = this.method_18798();
            if (dir.method_10166() == class_2351.field_11048) {
               this.method_18800(0.1 * dir.method_10148(), oldMovement.field_1351, oldMovement.field_1350);
            } else {
               this.method_18800(oldMovement.field_1352, oldMovement.field_1351, 0.1 * dir.method_10165());
            }
         }
      }
   }

   private boolean cornerColumnsSuffocate() {
      double x = this.method_23317();
      double y = this.method_23318();
      double z = this.method_23321();
      double h = this.method_17682();
      double mx = x - this.sufX;
      double my = y - this.sufY;
      double mz = z - this.sufZ;
      if (!this.sufLast && h == this.sufH && mx * mx + my * my + mz * mz < 4.0 && !this.sufSlot.due(this, 4)) {
         return false;
      } else {
         this.sufX = x;
         this.sufY = y;
         this.sufZ = z;
         this.sufH = h;
         this.sufLast = this.cornerColumnsSuffocateNow();
         return this.sufLast;
      }
   }

   private boolean cornerColumnsSuffocateNow() {
      double r = this.method_17681() * 0.35;
      class_238 boundingBox = this.method_5829();
      class_238 area = new class_238(
            class_3532.method_15357(this.method_23317() - r),
            boundingBox.field_1322,
            class_3532.method_15357(this.method_23321() - r),
            class_3532.method_15357(this.method_23317() + r) + 1.0,
            boundingBox.field_1325,
            class_3532.method_15357(this.method_23321() + r) + 1.0
         )
         .method_1011(1.0E-7);
      if (BotCollisionSweep.ENABLED) {
         int sweep = BotCollisionSweep.sweep(this.method_51469(), this, area, true);
         if (sweep != 2) {
            return sweep == 1;
         }
      }

      return this.method_51469().method_39454(this, area);
   }

   protected void method_52540(class_6880<class_1320> attribute) {
      super.method_52540(attribute);
      if (attribute.method_55838(class_5134.field_59673) && this.method_70674() && this.method_6127().method_26852(class_5134.field_59673) <= 0.0) {
         this.method_51469().method_70636().method_70646(this);
      }
   }

   private boolean suffocatesAt(class_2338 pos) {
      class_238 boundingBox = this.method_5829();
      class_238 testArea = new class_238(
            pos.method_10263(), boundingBox.field_1322, pos.method_10260(), pos.method_10263() + 1.0, boundingBox.field_1325, pos.method_10260() + 1.0
         )
         .method_1011(1.0E-7);
      return this.method_51469().method_39454(this, testArea);
   }

   private void processPendingKBs() {
      long currentTick = this.method_51469().method_8503().method_3780();
      if (!this.pendingKnockbacks.isEmpty()) {
         this.pendingKnockbacks.removeIf(kb -> {
            if (currentTick >= kb.tick()) {
               this.applyKnockbackWithScale(kb.strength(), kb.x(), kb.z(), kb.horizontalScale());
               return true;
            } else {
               return false;
            }
         });
      }

      if (!this.pendingExplosionKB.isEmpty()) {
         this.pendingExplosionKB.removeIf(dp -> {
            if (currentTick >= dp.tick()) {
               super.method_60491(dp.explosionKB());
               return true;
            } else {
               return false;
            }
         });
      }
   }

   public void delayedExplosionKB(class_243 vec3) {
      int delayTicks = this.delayTicks(2);
      if (delayTicks <= 0) {
         super.method_60491(vec3);
      } else {
         long executeAt = this.method_51469().method_8503().method_3780() + delayTicks;
         this.pendingExplosionKB.add(new BotPlayer.DelayedExplosionKB(executeAt, vec3));
      }
   }

   protected void method_5785() {
   }

   @Override
   protected void vexKnockback(double strength, double x, double z) {
      if (!this.method_31549().field_7480) {
         this.superKnockback(strength, x, z);
         if (this.pathFollower != null && !this.pathFollower.isDone()) {
            this.pathFollower.recalcPath();
         }
      }
   }

   private void scaledKnockback(double strength, double x, double z, double horizontalScale) {
      int delayTicks = this.delayTicks(2);
      if (delayTicks <= 0) {
         this.applyKnockbackWithScale(strength, x, z, horizontalScale);
      } else {
         long executeAt = this.method_51469().method_8503().method_3780() + delayTicks;
         this.pendingKnockbacks.add(new BotPlayer.DelayedKnockback(executeAt, strength, x, z, horizontalScale));
      }

      if (this.pathFollower != null && !this.pathFollower.isDone()) {
         this.pathFollower.recalcPath();
      }
   }

   private void applyKnockbackWithScale(double strength, double x, double z, double horizontalScale) {
      if (horizontalScale >= 1.0) {
         this.superKnockback(strength, x, z);
      } else {
         double d = strength * (1.0 - this.method_45325(class_5134.field_23718));
         if (!(d <= 0.0)) {
            this.field_64356 = true;

            while (x * x + z * z < 1.0E-5F) {
               x = (this.field_5974.method_43058() - this.field_5974.method_43058()) * 0.01;
               z = (this.field_5974.method_43058() - this.field_5974.method_43058()) * 0.01;
            }

            class_243 dir = new class_243(x, 0.0, z).method_1029().method_1021(d * horizontalScale);
            class_243 vel = this.method_18798();
            this.method_18800(
               vel.field_1352 / 2.0 - dir.field_1352,
               this.method_24828() ? Math.min(0.4, vel.field_1351 / 2.0 + d) : vel.field_1351,
               vel.field_1350 / 2.0 - dir.field_1350
            );
         }
      }
   }

   public int delayTicks(int p2tMultiplier) {
      int pingToTicks = 25;
      int remainder = this.ping % (pingToTicks * p2tMultiplier);
      if (remainder == 0) {
         return this.ping / pingToTicks;
      } else {
         int random = ThreadLocalRandom.current().nextInt(pingToTicks);
         return random < remainder ? this.ping / pingToTicks + 1 : this.ping / pingToTicks;
      }
   }

   public boolean method_64397(@NonNull class_3218 serverLevel, @NonNull class_1282 damageSource, float finalDamage) {
      if ((this.field_13974.method_14257() == class_1934.field_9220 || this.field_13974.method_14257() == class_1934.field_9219)
         && damageSource != this.method_51469().method_48963().method_48829()) {
         return false;
      } else if (damageSource.method_5526() instanceof class_3857 && !(damageSource.method_5526() instanceof class_1686)) {
         return false;
      } else if (!this.method_5679(serverLevel, damageSource)) {
         if (this.method_29504()) {
            return false;
         } else if (damageSource.method_48789(class_8103.field_42246) && this.method_6059(class_1294.field_5918)) {
            return false;
         } else if (damageSource.method_48789(class_8103.field_42249)) {
            float hpBefore = this.statsHpBefore(damageSource);
            boolean hurt = super.method_64397(serverLevel, damageSource, finalDamage);
            if (!"Fabric".equals(Platform.get().loaderName())) {
               this.statsDamageDealt(hpBefore);
            }

            return hurt;
         } else {
            if (this.method_6113()) {
               this.method_18400();
            }

            float hpBefore = this.statsHpBefore(damageSource);
            boolean hurt = this.vexHurtServer(serverLevel, damageSource, finalDamage);
            this.statsDamageDealt(hpBefore);
            if (this.pathFollower != null) {
               this.pathFollower.requestRecalc();
            }

            return hurt;
         }
      } else {
         if (DEBUG_HURT) {
            vexbot.VexBot.LOGGER
               .info(
                  "[VexBot-hurt] {} refused {}: changingDimension={} clientLoaded={} creativeOrSpectator={} invulnerableFlag={}",
                  new Object[]{
                     this.method_5820(),
                     damageSource.method_5525(),
                     this.method_14208(),
                     this.field_13987.method_76685(),
                     this.method_68878() || this.method_7325(),
                     this.method_5655()
                  }
               );
         }

         return false;
      }
   }

   private float statsHpBefore(class_1282 damageSource) {
      if (!Stats.enabled()) {
         return -1.0F;
      } else {
         return damageSource.method_5529() instanceof BotPlayer && damageSource.method_5529() != this ? this.method_6032() + this.method_6067() : -1.0F;
      }
   }

   private void statsDamageDealt(float hpBefore) {
      if (!(hpBefore < 0.0F)) {
         float lost = hpBefore - this.method_6032() - this.method_6067();
         if (lost > 0.0F) {
            Stats.add("damage_dealt", Math.round(lost));
         }
      }
   }

   private void shakeOff() {
      if (this.method_5854() instanceof class_1657) {
         this.method_5848();
      }

      for (class_1297 passenger : this.method_5736()) {
         if (passenger instanceof class_1657) {
            passenger.method_5848();
         }
      }
   }

   public void method_6078(@NonNull class_1282 cause) {
      if (!cause.method_49708(class_8111.field_42347)) {
      }

      this.shakeOff();
      super.method_6078(cause);
      MinecraftServer server = Objects.requireNonNull(this.method_51469().method_8503());
      String name = NickManager.realName(this);
      if (new vexbot.EffectiveSettings(name).botLeaveOnDeath()) {
         BotManager.releaseTrackedBot(server, name);
         server.method_63588(
            new class_3738(
               server.method_3780() + 1,
               () -> {
                  try {
                     if (!server.method_3760().method_14571().contains(this)) {
                        return;
                     }

                     server.method_3760()
                        .method_43514(
                           class_2561.method_43469("multiplayer.player.left", new Object[]{this.method_5476()}).method_27692(class_124.field_1054), false
                        );
                     server.method_3760().method_14611(this);
                  } catch (Throwable var4) {
                     vexbot.VexBot.LOGGER.warn("[VexBot] Error removing dead bot '{}': {}", name, var4.getMessage());
                  }
               }
            )
         );
      } else {
         server.method_63588(new class_3738(server.method_3780() + 1, () -> {
            try {
               this.reviveInPlace();
            } catch (Throwable var2x) {
               vexbot.VexBot.LOGGER.warn("[VexBot] Could not revive bot '{}': {}", this.method_7334().name(), var2x.getMessage());
            }
         }));
      }
   }

   private void reviveInPlace() {
      this.method_6033(this.method_6063());
      this.field_7493 = new class_1702();
      this.method_14252(0);
      this.method_14228(0);
      this.method_6012();
      this.method_20803(0);
      this.method_38785();
      this.method_18799(class_243.field_1353);
      this.method_5855(this.method_5748());
      this.method_6073(0.0F);
      this.field_6213 = 0;
      this.field_6235 = 0;
      this.field_6254 = 0;
      if (this.method_31481()) {
         this.method_31482();
      }

      this.method_5848();
      Internals.get().clearRespawnWait(this);
      class_3218 spawnLevel = this.method_51469();
      class_3218 level = spawnLevel instanceof class_3218 ? spawnLevel : null;
      if (level != null) {
         MinecraftServer server = level.method_8503();
         if (this.spawnPos != null && this.spawnDimension != null) {
            spawnLevel = server.method_3847(this.spawnDimension);
            if (spawnLevel != null) {
               level = spawnLevel;
            }
         }

         class_243 where = this.respawnOrWorldSpawn(level);
         this.method_48105(level, where.field_1352, where.field_1351, where.field_1350, Set.of(), this.method_36454(), this.method_36455(), true);
         server.method_3760().method_14589(class_10264.method_64558(this), level.method_27983());
         ViewerRefresh.respawnForViewers(this);
         if (this.pathFollower != null) {
            this.pathFollower.requestRecalc();
         }

         vexbot.VexBot.LOGGER.info("[VexBot] '{}' respawned in place (botleaveondeath off).", this.method_7334().name());
      }
   }

   private class_243 respawnOrWorldSpawn(class_3218 level) {
      return this.spawnPos != null ? this.spawnPos : this.method_73189();
   }

   @NonNull
   public String method_14209() {
      return "127.0.0.1";
   }

   public boolean method_39426() {
      return true;
   }

   public boolean method_5679(@NonNull class_3218 serverLevel, @NonNull class_1282 damageSource) {
      return super.method_5679(serverLevel, damageSource) || this.method_14208() && !damageSource.method_49708(class_8111.field_52432);
   }

   public void method_60594() {
      this.field_13969 = true;
   }

   public class_3222 method_61275(@NonNull class_5454 serverLevel) {
      super.method_61275(serverLevel);
      if (this.field_13989) {
         class_2799 p = new class_2799(class_2800.field_12774);
         this.field_13987.method_12068(p);
      }

      if (this.field_13987.field_14140.method_14208()) {
         this.field_13987.field_14140.method_14240();
      }

      return this.field_13987.field_14140;
   }

   public void method_5652(@NonNull class_11372 output) {
      super.method_5652(output);
      output.method_71465("botPlayerPing", this.ping);
   }

   public void method_5749(@NonNull class_11368 input) {
      super.method_5749(input);
      this.ping = input.method_71424("botPlayerPing", 0);
   }

   @Override
   protected void vexBlockUsingItem(class_3218 serverLevel, class_1309 livingEntity) {
      class_1799 itemStack = this.method_62821();
      class_10707 blocksAttacks = itemStack != null ? (class_10707)itemStack.method_58694(class_9334.field_56396) : null;
      float f = livingEntity.method_67125();
      if (f > 0.0F && blocksAttacks != null) {
         Internals.get().disableBlocking(blocksAttacks, serverLevel, this, f, itemStack, livingEntity);
         this.shieldDisabledTick = serverLevel.method_8503().method_3780();
      }
   }

   private record DelayedExplosionKB(long tick, class_243 explosionKB) {
   }

   private record DelayedKnockback(long tick, double strength, double x, double z, double horizontalScale) {
   }
}
