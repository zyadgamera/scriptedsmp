package vexbot.tierlab;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpClient.Version;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.GZIPOutputStream;
import net.minecraft.class_11406;
import net.minecraft.class_11407;
import net.minecraft.class_11416;
import net.minecraft.class_11417;
import net.minecraft.class_11419;
import net.minecraft.class_11424;
import net.minecraft.class_11426;
import net.minecraft.class_11432;
import net.minecraft.class_11435;
import net.minecraft.class_11442;
import net.minecraft.class_11444;
import net.minecraft.class_11519;
import net.minecraft.class_11520;
import net.minecraft.class_11521;
import net.minecraft.class_11524;
import net.minecraft.class_1297;
import net.minecraft.class_1303;
import net.minecraft.class_1542;
import net.minecraft.class_155;
import net.minecraft.class_1657;
import net.minecraft.class_1676;
import net.minecraft.class_1937;
import net.minecraft.class_2338;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_2487;
import net.minecraft.class_2561;
import net.minecraft.class_2680;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_5218;
import net.minecraft.class_5894;
import net.minecraft.class_5903;
import net.minecraft.class_5904;
import net.minecraft.class_5905;
import net.minecraft.class_6880;
import net.minecraft.class_11442.class_11443;
import net.minecraft.class_11444.class_11508;
import net.minecraft.class_2338.class_2339;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vexbot.bot.BotManager;
import vexbot.dialog.SettingsDialog;
import vexbot.fakeplayer.bot.BotPlayer;
import vexbot.i18n.VexText;
import vexbot.platform.Platform;

public final class TierLab {
   private static final Logger LOGGER = LoggerFactory.getLogger("VexBot-TierLab");
   private static final String ENDPOINT = System.getProperty("vexbot.tierlab.url", "https://api-mods.icondice.org/functions/v1/tierlab");
   private static final String API_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJyb2xlIjoiYW5vbiIsImlzcyI6InN1cGFiYXNlIiwiaWF0IjoxNzQwMDAwMDAwLCJleHAiOjIwNDAwMDAwMDB9.H0owtzLy4NCkueVY-IE2AMDNBc58oUQnW4NsCbbA9-M";
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10L)).version(Version.HTTP_1_1).build();
   static volatile String defaultKit = null;
   static final String[] TIERS = new String[]{"LT5", "HT5", "LT4", "HT4", "LT3", "HT3", "LT2", "HT2", "LT1", "HT1"};
   private static final int FIGHT_MAX_TICKS = 3600;
   private static final int COUNTDOWN_TICKS = 60;
   private static final int SPAWN_WAIT_TICKS = 200;
   private static final String DIALOG_KEY = "vxtl";
   private static final Map<UUID, TierLab.Session> SESSIONS = new ConcurrentHashMap<>();
   private static TierLabArena cachedArena;
   private static MinecraftServer cachedFor;
   private static int cachedAt;
   private static final Map<UUID, Integer> LAST_PRESS = new ConcurrentHashMap<>();
   public static final Platform.InputInterceptor INPUT = new Platform.InputInterceptor() {
      @Override
      public boolean onBlockClick(class_3222 player, class_2338 pos, boolean attack) {
         MinecraftServer server = player.method_51469().method_8503();
         if (server == null) {
            return false;
         } else {
            TierLabArena a = TierLab.arena(server);
            if (a == null) {
               return false;
            } else {
               boolean bot = player instanceof BotPlayer;
               if (a.start() != null && a.start().equals(pos)) {
                  if (!bot) {
                     int now = server.method_3780();
                     Integer last = TierLab.LAST_PRESS.put(player.method_5667(), now);
                     if (last == null || now - last >= 10 || now < last) {
                        TierLab.fight(player);
                     }
                  }

                  return true;
               } else if (!attack) {
                  return false;
               } else if (!bot && player.method_68878()) {
                  return false;
               } else {
                  TierLab.Snapshot snap = TierLab.snapshot;
                  return snap == null || !snap.placedSince(player.method_51469(), pos);
               }
            }
         }
      }
   };
   private static volatile TierLab.Snapshot snapshot;
   private static final String SPIN = "|/-\\";

   private TierLab() {
   }

   static int fight(class_3222 player) {
      MinecraftServer server = player.method_51469().method_8503();
      if (server == null) {
         return 0;
      } else {
         TierLab.Session s = SESSIONS.get(player.method_5667());
         if (s != null) {
            if (s.stage == TierLab.Stage.RATING) {
               openRating(player, s);
               return 1;
            } else {
               say(player, "§8[§6VexBot§8] §7You are already in a fight.");
               return 0;
            }
         } else {
            TierLabArena arena = arena(server);
            if (arena == null) {
               return 0;
            } else {
               for (TierLab.Session other : SESSIONS.values()) {
                  if (other.stage != TierLab.Stage.RATING && other.stage != TierLab.Stage.SENDING) {
                     say(player, "§8[§6VexBot§8] §7The arena is in use. Try again when that fight is over.");
                     return 0;
                  }
               }

               if (!TierLabArena.consented(server, player.method_5667())) {
                  openConsent(player);
                  return 1;
               } else {
                  start(server, player);
                  return 1;
               }
            }
         }
      }
   }

   static TierLabArena arena(MinecraftServer server) {
      int now = server.method_3780();
      if (server != cachedFor || now - cachedAt >= 100 || now < cachedAt) {
         cachedArena = TierLabArena.load(server);
         cachedFor = server;
         cachedAt = now;
      }

      return cachedArena;
   }

   public static boolean active(MinecraftServer server) {
      return server != null && arena(server) != null;
   }

   private static void takeSnapshot(MinecraftServer server, class_3222 player) {
      TierLabArena a = arena(server);
      snapshot = a != null && a.box() != null ? new TierLab.Snapshot(player.method_51469(), a.box()) : null;
   }

   private static void resetArena() {
      TierLab.Snapshot snap = snapshot;
      snapshot = null;
      if (snap != null) {
         try {
            int n = snap.restore();
            if (n > 0) {
               LOGGER.info("[TierLab] arena put back ({} blocks)", n);
            }
         } catch (RuntimeException var2) {
            LOGGER.warn("[TierLab] could not put the arena back", var2);
         }
      }
   }

   private static void start(MinecraftServer server, class_3222 player) {
      TierLab.Session s = new TierLab.Session(player.method_5667(), player.method_5820());
      SESSIONS.put(s.player, s);
      takeSnapshot(server, player);
      JsonObject body = new JsonObject();
      body.addProperty("action", "assign");
      body.addProperty("uuid", s.player.toString());
      body.addProperty("name", s.playerName);
      body.addProperty("mod", Platform.get().modVersion());
      body.addProperty("mc", class_155.method_16673().comp_4025());
      post(body).whenComplete((res, err) -> server.execute(() -> onAssigned(server, s, res, err)));
   }

   private static void onAssigned(MinecraftServer server, TierLab.Session s, JsonObject res, Throwable err) {
      class_3222 player = server.method_3760().method_14602(s.player);
      if (player == null) {
         SESSIONS.remove(s.player);
      } else if (err != null || res == null) {
         SESSIONS.remove(s.player);
         say(player, "§8[§6VexBot§8] §cCould not reach the Tier Lab server. Check your internet and click the note block again.");
         LOGGER.info("[TierLab] assign failed: {}", err == null ? "no answer" : err.toString());
      } else if (res.has("ok") && res.get("ok").getAsBoolean()) {
         s.fightId = res.get("fight_id").getAsLong();
         s.token = res.get("token").getAsString();
         s.base = res.has("base") ? res.get("base").getAsString() : "PERFECT";
         s.overrides = res.has("overrides") && res.get("overrides").isJsonObject() ? res.getAsJsonObject("overrides") : new JsonObject();
         s.kit = res.has("kit") && !res.get("kit").isJsonNull() ? res.get("kit").getAsString() : defaultKit;
         s.fightsLeft = res.has("fights_left") ? res.get("fights_left").getAsInt() : -1;
         spawnBot(server, player, s);
      } else {
         SESSIONS.remove(s.player);
         if (res.has("limit")) {
            long w = res.has("wait_seconds") ? res.get("wait_seconds").getAsLong() : 3600L;
            say(player, "§8[§6VexBot§8] §eThat's all the fights for now. Come back in §f" + w / 3600L + "h " + w % 3600L / 60L + "m§e.");
         } else {
            say(player, "§8[§6VexBot§8] §cThe Tier Lab server said no. Try again in a minute.");
         }
      }
   }

   private static void spawnBot(MinecraftServer server, class_3222 player, TierLab.Session s) {
      TierLabArena arena = TierLabArena.load(server);
      if (arena == null) {
         SESSIONS.remove(s.player);
      } else {
         s.botName = "VexBot";
         if (server.method_3760().method_14566(s.botName) != null) {
            BotManager.kill(server, s.botName);
         }

         vexbot.DifficultyParams p;
         try {
            p = vexbot.DifficultyParams.forPreset(vexbot.BotSettings.Difficulty.valueOf(s.base));
         } catch (IllegalArgumentException var9) {
            p = vexbot.DifficultyParams.forPreset(vexbot.BotSettings.Difficulty.PERFECT);
         }

         for (Entry<String, JsonElement> e : s.overrides.entrySet()) {
            try {
               vexbot.DifficultyKnobs.apply(p, e.getKey(), e.getValue().getAsDouble());
            } catch (RuntimeException var8) {
            }
         }

         vexbot.BotSettings.botDifficulties.put(s.botName, p);
         class_3218 level = player.method_51469();
         class_243 b = arena.bot();
         if (!BotManager.spawn(
            server, s.botName, b.field_1352, b.field_1351, b.field_1350, arena.botYaw(), 0.0F, level.method_27983().method_29177().toString()
         )) {
            SESSIONS.remove(s.player);
            vexbot.BotSettings.botDifficulties.remove(s.botName);
            say(player, "§8[§6VexBot§8] §cThe bot could not spawn. Click the note block again.");
         } else {
            s.stage = TierLab.Stage.SPAWNING;
            s.ticks = 0;
         }
      }
   }

   public static void tick(MinecraftServer server) {
      if (!SESSIONS.isEmpty()) {
         for (TierLab.Session s : SESSIONS.values()) {
            try {
               tick(server, s);
            } catch (RuntimeException var4) {
               LOGGER.warn("[TierLab] tick failed", var4);
            }
         }
      }
   }

   private static void tick(MinecraftServer server, TierLab.Session s) {
      s.ticks++;
      class_3222 player = server.method_3760().method_14602(s.player);
      class_3222 bot = s.botName == null ? null : server.method_3760().method_14566(s.botName);
      if (player == null) {
         if (s.botName != null && bot != null) {
            BotManager.kill(server, s.botName);
         }

         if (s.botName != null) {
            vexbot.BotSettings.botDifficulties.remove(s.botName);
         }

         SESSIONS.remove(s.player);
         if (s.stage != TierLab.Stage.RATING && s.stage != TierLab.Stage.SENDING) {
            resetArena();
         }
      } else {
         switch (s.stage) {
            case ASSIGNING:
               spinner(player, s.ticks, new String[]{"Choosing the right bot", "Choosing the right settings", "Choosing the right difficulty"});
               break;
            case SPAWNING:
               spinner(player, s.ticks, new String[]{"Getting the arena ready"});
               if (bot != null && bot.method_5805()) {
                  TierLabArena arena = TierLabArena.load(server);
                  TierLabKit.give(server, player, s.kit);
                  TierLabKit.give(server, bot, s.kit);
                  player.method_6033(player.method_6063());
                  player.method_7344().method_7580(20);
                  player.method_6012();
                  class_243 pp = arena.player();
                  player.method_48105(player.method_51469(), pp.field_1352, pp.field_1351, pp.field_1350, Set.of(), arena.playerYaw(), 0.0F, true);
                  bot.method_48105(
                     bot.method_51469(), arena.bot().field_1352, arena.bot().field_1351, arena.bot().field_1350, Set.of(), arena.botYaw(), 0.0F, true
                  );
                  s.stage = TierLab.Stage.COUNTDOWN;
                  s.ticks = 0;
               } else if (s.ticks > 200) {
                  end(server, s, player, null);
                  say(player, "§8[§6VexBot§8] §cThe bot never showed up. Click the note block again.");
               }
               break;
            case COUNTDOWN:
               if (s.ticks % 20 == 1) {
                  int n = 3 - s.ticks / 20;
                  title(player, n > 0 ? "§e" + n : "§aFight!", "§7Sword PvP");
               }

               if (s.ticks >= 60) {
                  title(player, "§aFight!", "§7Sword PvP");
                  BotManager.setAttackTarget(s.botName, s.playerName);
                  s.stage = TierLab.Stage.FIGHTING;
                  s.ticks = 0;
               }
               break;
            case FIGHTING:
               s.fightTicks++;
               s.rec.sample(player, bot);
               boolean botDown = bot == null || !bot.method_5805();
               boolean playerDown = !player.method_5805() || player.method_29504();
               if (botDown || playerDown || s.fightTicks >= 3600) {
                  s.winner = botDown && !playerDown ? "player" : (playerDown && !botDown ? "bot" : (s.fightTicks >= 3600 ? "timeout" : "bot"));
                  if (bot != null) {
                     BotManager.kill(server, s.botName);
                  }

                  vexbot.BotSettings.botDifficulties.remove(s.botName);
                  s.stage = TierLab.Stage.ENDED;
                  s.ticks = 0;
               }
               break;
            case ENDED:
               if (!player.method_5805()) {
                  return;
               }

               if (s.ticks < 10) {
                  return;
               }

               resetArena();
               TierLabArena arena = TierLabArena.load(server);
               if (arena != null) {
                  class_243 l = arena.lobby();
                  player.method_48105(player.method_51469(), l.field_1352, l.field_1351, l.field_1350, Set.of(), arena.lobbyYaw(), 0.0F, true);
               }

               player.method_31548().method_5448();
               player.method_6033(player.method_6063());
               title(player, "player".equals(s.winner) ? "§aYou won" : ("bot".equals(s.winner) ? "§cVexBot won" : "§eTime"), "§7Now rate the bot");
               s.stage = TierLab.Stage.RATING;
               s.ticks = 0;
               openRating(player, s);
               break;
            case RATING:
               if (s.ticks % 400 == 0) {
                  say(player, "§8[§6VexBot§8] §7Rate the last fight to finish it: click the note block again.");
               }
               break;
            case SENDING:
               spinner(player, s.ticks, new String[]{"Sending your results"});
         }
      }
   }

   private static void end(MinecraftServer server, TierLab.Session s, class_3222 player, String why) {
      if (s.botName != null) {
         if (server.method_3760().method_14566(s.botName) != null) {
            BotManager.kill(server, s.botName);
         }

         vexbot.BotSettings.botDifficulties.remove(s.botName);
      }

      SESSIONS.remove(s.player);
      if (s.stage != TierLab.Stage.RATING && s.stage != TierLab.Stage.SENDING) {
         resetArena();
      }
   }

   public static void onHit(class_3222 attacker, class_3222 victim, float damage) {
      if (!SESSIONS.isEmpty()) {
         TierLab.Session s = SESSIONS.get(attacker.method_5667());
         if (s == null) {
            s = SESSIONS.get(victim.method_5667());
         }

         if (s != null && s.stage == TierLab.Stage.FIGHTING) {
            boolean byPlayer = attacker.method_5667().equals(s.player);
            boolean crit = !attacker.method_24828() && attacker.method_18798().field_1351 < 0.0 && attacker.field_6017 > 0.0 && !attacker.method_5799();
            s.rec.hit(s.fightTicks, byPlayer, damage, crit, victim.method_6039());
         }
      }
   }

   public static boolean onDialog(class_3222 player, SettingsDialog.Response r) {
      String what = r.text("vxtl");
      if (what == null) {
         return false;
      } else {
         MinecraftServer server = player.method_51469().method_8503();
         if (server == null) {
            return true;
         } else {
            switch (what) {
               case "consent_yes":
                  TierLabArena.consent(server, player.method_5667());
                  closeDialog(player);
                  start(server, player);
                  break;
               case "consent_no":
                  closeDialog(player);
                  say(
                     player,
                     "§8[§6VexBot§8] §7No problem. The fights need the recording, so they stay locked. Click the note block again if you change your mind."
                  );
                  break;
               case "rate":
                  TierLab.Session s = SESSIONS.get(player.method_5667());
                  if (s == null || s.stage != TierLab.Stage.RATING) {
                     closeDialog(player);
                     return true;
                  }

                  String tier = r.text("tier");
                  if (tier == null || !Arrays.asList(TIERS).contains(tier)) {
                     openRating(player, s);
                     return true;
                  }

                  String notes = r.text("notes");
                  closeDialog(player);
                  submit(server, s, tier, notes == null ? "" : notes.trim());
                  break;
               default:
                  closeDialog(player);
            }

            return true;
         }
      }
   }

   private static void openConsent(class_3222 player) {
      List<class_11432> body = List.of(
         text("§eBefore your first fight"),
         text(
            "To help improve VexBot's PvP, every fight here is recorded: your movement and the bot's, both health bars, every hit, and the bot's settings for that fight. After each fight you rate the bot as a tier and can say what would have made it better. That is sent to the VexBot team with your Minecraft name."
         ),
         text("§7The fights only work with the recording. Are you okay with that?")
      );
      List<class_11519> buttons = List.of(button("§aYes, record my fights", "consent_yes", 150), button("§cNo", "consent_no", 150));
      show(player, new class_11426(common("VexBot Tier Lab", body, List.of()), buttons, Optional.empty(), 2));
   }

   private static void openRating(class_3222 player, TierLab.Session s) {
      List<class_11443> entries = new ArrayList<>();
      entries.add(new class_11443("none", Optional.of(class_2561.method_43470("Pick a tier")), true));

      for (int i = TIERS.length - 1; i >= 0; i--) {
         entries.add(new class_11443(TIERS[i], Optional.of(class_2561.method_43470(TIERS[i])), false));
      }

      List<class_11424> inputs = List.of(
         new class_11424("tier", new class_11442(200, entries, class_2561.method_43470("This bot fought like"), true)),
         new class_11424(
            "notes",
            new class_11444(
               300,
               class_2561.method_43470("What would have made this fight better?"),
               true,
               "",
               1000,
               Optional.of(new class_11508(Optional.of(6), Optional.of(90)))
            )
         )
      );
      String result = "player".equals(s.winner) ? "You won." : ("bot".equals(s.winner) ? "VexBot won." : "Time ran out.");
      List<class_11432> body = List.of(text(result + " §7What tier did this bot play at?"), text("§7We trust you to give it an honest tier."));
      List<class_11519> buttons = List.of(button("§aSend", "rate", 150));
      show(player, new class_11426(common("Rate this fight", body, inputs), buttons, Optional.empty(), 1));
   }

   private static void submit(MinecraftServer server, TierLab.Session s, String tier, String notes) {
      s.stage = TierLab.Stage.SENDING;
      s.ticks = 0;
      JsonObject body = new JsonObject();
      body.addProperty("action", "submit");
      body.addProperty("fight_id", s.fightId);
      body.addProperty("token", s.token);
      body.addProperty("winner", s.winner);
      body.addProperty("duration_ticks", s.fightTicks);
      body.add("stats", s.rec.stats(s.winner));
      body.addProperty("recording", gzipBase64(s.rec.track()));
      body.addProperty("tier", tier);
      body.addProperty("notes", notes.length() > 1000 ? notes.substring(0, 1000) : notes);
      post(body)
         .whenComplete(
            (res, err) -> server.execute(
               () -> {
                  SESSIONS.remove(s.player);
                  class_3222 p = server.method_3760().method_14602(s.player);
                  if (p != null) {
                     p.field_13987.method_14364(new class_5894(class_2561.method_43470("")));
                     boolean ok = err == null && res != null && res.has("ok") && res.get("ok").getAsBoolean();
                     if (!ok) {
                        say(p, "§8[§6VexBot§8] §cYour result could not be sent. Sorry, that fight is lost.");
                     } else {
                        say(
                           p,
                           "§8[§6VexBot§8] §aThanks, your result is in."
                              + (
                                 s.fightsLeft > 0
                                    ? " §7Click the note block for the next fight (§f" + s.fightsLeft + "§7 left for now)."
                                    : (s.fightsLeft == 0 ? " §7That was the last fight for now; come back in a few hours." : "")
                              )
                        );
                     }
                  }
               }
            )
         );
   }

   private static CompletableFuture<JsonObject> post(JsonObject body) {
      HttpRequest req = HttpRequest.newBuilder(URI.create(ENDPOINT))
         .timeout(Duration.ofSeconds(30L))
         .header("Content-Type", "application/json")
         .header(
            "apikey",
            "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJyb2xlIjoiYW5vbiIsImlzcyI6InN1cGFiYXNlIiwiaWF0IjoxNzQwMDAwMDAwLCJleHAiOjIwNDAwMDAwMDB9.H0owtzLy4NCkueVY-IE2AMDNBc58oUQnW4NsCbbA9-M"
         )
         .header(
            "Authorization",
            "Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJyb2xlIjoiYW5vbiIsImlzcyI6InN1cGFiYXNlIiwiaWF0IjoxNzQwMDAwMDAwLCJleHAiOjIwNDAwMDAwMDB9.H0owtzLy4NCkueVY-IE2AMDNBc58oUQnW4NsCbbA9-M"
         )
         .POST(BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
         .build();
      return HTTP.sendAsync(req, BodyHandlers.ofString(StandardCharsets.UTF_8)).thenApply(r -> {
         try {
            return JsonParser.parseString(r.body()).getAsJsonObject();
         } catch (RuntimeException var2) {
            return null;
         }
      });
   }

   private static String gzipBase64(String s) {
      try {
         ByteArrayOutputStream out = new ByteArrayOutputStream();

         try (GZIPOutputStream gz = new GZIPOutputStream(out)) {
            gz.write(s.getBytes(StandardCharsets.UTF_8));
         }

         return Base64.getEncoder().encodeToString(out.toByteArray());
      } catch (IOException var7) {
         return "";
      }
   }

   private static void spinner(class_3222 player, int ticks, String[] lines) {
      if (ticks % 2 == 0) {
         String line = lines[ticks / 40 % lines.length];
         String dots = ".".repeat(ticks / 10 % 4);
         player.field_13987.method_14364(new class_5894(VexText.literal("§e" + "|/-\\".charAt(ticks / 2 % 4) + " §f" + line + dots)));
      }
   }

   private static void title(class_3222 player, String big, String small) {
      player.field_13987.method_14364(new class_5905(0, 20, 5));
      player.field_13987.method_14364(new class_5903(VexText.literal(small)));
      player.field_13987.method_14364(new class_5904(VexText.literal(big)));
   }

   static void say(class_3222 player, String msg) {
      player.method_64398(VexText.literal(msg));
   }

   private static class_11432 text(String s) {
      return new class_11435(class_2561.method_43470(s), 300);
   }

   private static class_11519 button(String label, String what, int width) {
      class_2487 extra = new class_2487();
      extra.method_10582("vxtl", what);
      class_11521 action = new class_11524(SettingsDialog.CHANNEL, Optional.of(extra));
      return new class_11519(new class_11416(class_2561.method_43470(label), width), Optional.of(action));
   }

   private static class_11417 common(String title, List<class_11432> body, List<class_11424> inputs) {
      return new class_11417(class_2561.method_43470(title), Optional.empty(), false, false, class_11520.field_60962, body, inputs);
   }

   private static void show(class_3222 player, class_11419 dialog) {
      try {
         player.field_13987.method_14364(new class_11407(class_6880.method_40223(dialog)));
      } catch (Throwable var3) {
         LOGGER.warn("[TierLab] could not show the dialog", var3);
      }
   }

   private static void closeDialog(class_3222 player) {
      player.field_13987.method_14364(class_11406.field_60602);
   }

   static Path worldFile(MinecraftServer server) {
      return server.method_27050(class_5218.field_24188).resolve("vexbot_tierlab.json");
   }

   static final class Session {
      final UUID player;
      final String playerName;
      TierLab.Stage stage = TierLab.Stage.ASSIGNING;
      int ticks = 0;
      long fightId;
      String token;
      String base = "PERFECT";
      JsonObject overrides = new JsonObject();
      String kit;
      int fightsLeft = -1;
      String botName;
      int fightTicks = 0;
      String winner;
      final TierLabRecorder rec = new TierLabRecorder();

      Session(UUID player, String name) {
         this.player = player;
         this.playerName = name;
      }
   }

   private static final class Snapshot {
      final class_3218 level;
      final int x1;
      final int y1;
      final int z1;
      final int x2;
      final int y2;
      final int z2;
      final class_2680[] states;

      Snapshot(class_3218 level, int[] b) {
         this.level = level;
         this.x1 = b[0];
         this.y1 = b[1];
         this.z1 = b[2];
         this.x2 = b[3];
         this.y2 = b[4];
         this.z2 = b[5];
         this.states = new class_2680[(this.x2 - this.x1 + 1) * (this.y2 - this.y1 + 1) * (this.z2 - this.z1 + 1)];
         class_2339 p = new class_2339();
         int i = 0;

         for (int y = this.y1; y <= this.y2; y++) {
            for (int z = this.z1; z <= this.z2; z++) {
               for (int x = this.x1; x <= this.x2; x++) {
                  this.states[i++] = level.method_8320(p.method_10103(x, y, z));
               }
            }
         }
      }

      boolean placedSince(class_1937 l, class_2338 p) {
         if (l == this.level
            && p.method_10263() >= this.x1
            && p.method_10263() <= this.x2
            && p.method_10264() >= this.y1
            && p.method_10264() <= this.y2
            && p.method_10260() >= this.z1
            && p.method_10260() <= this.z2) {
            int i = ((p.method_10264() - this.y1) * (this.z2 - this.z1 + 1) + (p.method_10260() - this.z1)) * (this.x2 - this.x1 + 1)
               + (p.method_10263() - this.x1);
            return this.level.method_8320(p) != this.states[i];
         } else {
            return false;
         }
      }

      int restore() {
         class_2339 p = new class_2339();
         int i = 0;
         int changed = 0;

         for (int y = this.y1; y <= this.y2; y++) {
            for (int z = this.z1; z <= this.z2; z++) {
               for (int x = this.x1; x <= this.x2; x++) {
                  class_2680 want = this.states[i++];
                  if (this.level.method_8320(p.method_10103(x, y, z)) != want) {
                     this.level.method_8652(p, want, 18);
                     changed++;
                  }
               }
            }
         }

         class_238 box = new class_238(this.x1, this.y1, this.z1, this.x2 + 1, this.y2 + 1, this.z2 + 1);

         for (class_1297 e : this.level.method_8333((class_1297)null, box, TierLab.Snapshot::litter)) {
            e.method_31472();
         }

         return changed;
      }

      private static boolean litter(class_1297 e) {
         if (e instanceof class_1657) {
            return false;
         } else if (!(e instanceof class_1542) && !(e instanceof class_1676) && !(e instanceof class_1303)) {
            String type = e.method_5864().method_35050();
            return type.contains("minecart")
               || type.contains("boat")
               || type.contains("raft")
               || type.equals("end_crystal")
               || type.equals("tnt")
               || type.equals("falling_block");
         } else {
            return true;
         }
      }
   }

   static enum Stage {
      ASSIGNING,
      SPAWNING,
      COUNTDOWN,
      FIGHTING,
      ENDED,
      RATING,
      SENDING;
   }
}
