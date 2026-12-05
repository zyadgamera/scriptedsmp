package vexbot.voice;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import net.minecraft.class_2720;
import net.minecraft.class_2960;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3414;
import net.minecraft.class_3419;
import net.minecraft.class_6880;
import net.minecraft.class_9053;
import net.minecraft.server.MinecraftServer;
import vexbot.api.VexBotEvents;
import vexbot.i18n.VexText;
import vexbot.team.TeamManager;
import vexbot.util.BotIdentity;

public final class VoiceLines {
   private static final String FILE = "vexbot_voicelines.json";
   private static final String FOLDER = "vexbot_voicelines";
   private static final UUID PACK_ID = UUID.nameUUIDFromBytes("vexbot:voicelines".getBytes(StandardCharsets.UTF_8));
   private static final Random RNG = new Random();
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
   private static final String HELP = "How often bots play a voice line. The clips are your own audio files in the vexbot_voicelines folder, one subfolder per moment (spawn, fight, kill, death, totem_pop, heal). chance = how often a bot speaks (0 to 1), chances = per-moment overrides, cooldownSeconds = how long a bot waits before speaking again (kills, deaths and totem pops ignore it). packAddress: leave it empty unless players can't download the clips from the address they join with (behind a proxy); then the host:port that reaches this server's game port. After editing: /vexbot voicelines reload";
   private static final Map<VoiceLines.Event, Double> CHANCE = new EnumMap<>(VoiceLines.Event.class);
   private static volatile double defaultChance = 0.5;
   private static volatile long cooldownMs = 8000L;
   private static volatile String packAddress = "";
   private static final Map<String, Long> LAST = new ConcurrentHashMap<>();
   private static volatile VoicePack.Built pack;
   private static volatile boolean building;
   private static final Map<UUID, String> OFFERED = new ConcurrentHashMap<>();
   private static final ExecutorService BUILDER = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "VexBot voice lines");
      t.setDaemon(true);
      return t;
   });
   private static final String README = "VexBot voice lines\n\nPut your own audio clips in these folders. When it happens, the bot plays one of them at random:\n  spawn      the bot spawns\n  fight      it starts a fight\n  kill       it gets a kill\n  death      it dies\n  totem_pop  it pops a totem\n  heal       it starts healing\n\nClips must be .ogg (Ogg Vorbis). Mono clips get quieter with distance; stereo ones don't.\nOther formats (.mp3, .wav, ...) work only if ffmpeg is installed on the server, which converts them.\n\nThen: /vexbot settings voicelines on, and /vexbot voicelines reload after adding or removing clips.\nPlayers are offered a small resource pack with the clips when they join (or right after a reload) and hear them\nonce they accept it. It is a server pack: it is not listed in the Resource Packs menu.\nNothing is offered while voice lines are off, and they are off until you turn them on.\nHow far away they are heard: /vexbot settings voicelinedistance <blocks> (default 48).\nHow loud: /vexbot settings voicelinevolume <percent> (default 100).\nHow often bots speak: vexbot_voicelines.json, next to this folder.\n";

   public static String packAddress() {
      return packAddress;
   }

   private VoiceLines() {
   }

   public static Path path(MinecraftServer server) {
      return server.method_3831().resolve("vexbot_voicelines.json");
   }

   public static Path folder(MinecraftServer server) {
      return server.method_3831().resolve("vexbot_voicelines");
   }

   public static void load(MinecraftServer server) {
      OFFERED.clear();
      reload(server, status -> vexbot.VexBot.LOGGER.info("[VexBot] {}", status.replaceAll("§.", "")));
   }

   public static void reload(MinecraftServer server, Consumer<String> done) {
      readConfig(server);
      Path dir = folder(server);
      ensureFolders(dir);
      int distance = vexbot.BotSettings.voiceLineDistance;
      building = true;
      BUILDER.execute(() -> {
         String failure = null;

         VoicePack.Built built;
         try {
            built = VoicePack.build(dir, distance);
         } catch (Exception var8) {
            vexbot.VexBot.LOGGER.warn("[VexBot] Could not read the voice line clips: {}", var8.toString());
            built = null;
            failure = var8.toString();
         }

         VoicePack.Built b = built;
         String error = failure;
         if (b != null && b.sha1() != null) {
            vexbot.VexBot.LOGGER.info("[VexBot] Voice line pack: {} clip(s), {} KB, sha1 {}", new Object[]{b.total(), b.zip().length / 1024, b.sha1()});
         }

         server.execute(() -> {
            if (b != null) {
               pack = b;
            }

            building = false;
            if (done != null) {
               done.accept(error != null ? "§cCould not read the voice line clips: " + error : status(b));
            }
         });
      });
   }

   private static String status(VoicePack.Built b) {
      StringBuilder s = new StringBuilder();
      if (b.total() == 0) {
         s.append("No voice line clips yet. Put .ogg files in §e")
            .append("vexbot_voicelines")
            .append("/spawn§r, §efight§r, §ekill§r, §edeath§r, §etotem_pop§r or §eheal§r, then §e/vexbot voicelines reload§r.");
      } else {
         s.append("Loaded §e").append(b.total()).append("§r voice line clip(s): ").append(counts(b)).append('.');
      }

      for (String note : b.notes()) {
         s.append("\n§7- ").append(note);
      }

      if (b.total() > 0 && !enabledAnywhere()) {
         s.append("\n§eVoice lines are off, so nobody is offered the clips yet: §e/vexbot settings voicelines on§r.");
      } else if (b.total() > 0) {
         s.append("\n§7Players are asked to accept the clips as a resource pack (it isn't in the Resource Packs menu).");
      }

      return s.toString();
   }

   private static String counts(VoicePack.Built b) {
      StringBuilder s = new StringBuilder();

      for (VoiceLines.Event e : VoiceLines.Event.values()) {
         if (s.length() > 0) {
            s.append(", ");
         }

         s.append(e.key).append(' ').append(b.counts().getOrDefault(e, 0));
      }

      return s.toString();
   }

   public static String describe(MinecraftServer server) {
      VoicePack.Built b = pack;
      int total = b == null ? 0 : b.total();
      return "[VexBot] Voice lines are §e"
         + (vexbot.BotSettings.voiceLines ? "on" : "off")
         + "§r globally (teams have their own: §e/vexbot team <team> settings voicelines on§r). "
         + (
            total == 0
               ? "No clips yet: put .ogg files in §evexbot_voicelines/<spawn|fight|kill|death|totem_pop|heal>§r."
               : "§e" + total + "§r clip(s): " + counts(b) + "."
         )
         + " Heard up to §e"
         + vexbot.BotSettings.voiceLineDistance
         + "§r blocks away at §e"
         + vexbot.BotSettings.voiceLineVolume
         + "%§r. After adding or removing clips, §e/vexbot voicelines reload§r.";
   }

   public static void say(class_3222 bot, VoiceLines.Event event) {
      if (bot != null && BotIdentity.isBot(bot)) {
         String name = bot.method_5820();
         if (vexbot.EffectiveSettings.of(name).voiceLines()) {
            VoicePack.Built b = pack;
            int clips = b == null ? 0 : b.counts().getOrDefault(event, 0);
            if (clips != 0 && vexbot.BotSettings.voiceLineVolume > 0) {
               class_3218 who = bot.method_51469();
               if (who instanceof class_3218) {
                  String var13 = name.toLowerCase(Locale.ROOT);
                  long now = System.currentTimeMillis();
                  boolean always = event == VoiceLines.Event.KILL || event == VoiceLines.Event.DEATH || event == VoiceLines.Event.TOTEM_POP;
                  Long last = LAST.get(var13);
                  if (always || last == null || now - last >= cooldownMs) {
                     if (!(RNG.nextDouble() >= CHANCE.getOrDefault(event, defaultChance))) {
                        LAST.put(var13, now);
                        class_6880<class_3414> sound = class_6880.method_40223(
                           class_3414.method_47909(class_2960.method_60655("vexbot_voice", event.key + "." + RNG.nextInt(clips)), b.distance())
                        );
                        float volume = vexbot.BotSettings.voiceLineVolume / 100.0F;
                        if (event == VoiceLines.Event.DEATH) {
                           who.method_8465(
                              null, bot.method_23317(), bot.method_23320(), bot.method_23321(), sound, class_3419.field_15246, volume, 1.0F, RNG.nextLong()
                           );
                        } else {
                           who.method_8449(null, bot, sound, class_3419.field_15246, volume, 1.0F, RNG.nextLong());
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public static void registerDeathHook() {
      VexBotEvents.registerDeathListener((victim, killer) -> {
         if (killer != null && killer != victim) {
            say(killer, VoiceLines.Event.KILL);
         }

         say(victim, VoiceLines.Event.DEATH);
      });
   }

   public static void forget(String botName) {
      if (botName != null) {
         LAST.remove(botName.toLowerCase(Locale.ROOT));
      }
   }

   public static void serverTick(MinecraftServer server) {
      if (server.method_3780() % 20 == 0) {
         VoicePack.Built b = pack;
         if (b != null && b.distance() != vexbot.BotSettings.voiceLineDistance && !building) {
            reload(server, null);
         }

         if (b != null && b.sha1() != null) {
            if (enabledAnywhere()) {
               PackHttp.install(server);

               for (class_3222 p : server.method_3760().method_14571()) {
                  if (!BotIdentity.isBot(p) && !b.sha1().equals(OFFERED.get(p.method_5667()))) {
                     OFFERED.put(p.method_5667(), b.sha1());
                     String url = PackHttp.url(p, b.sha1(), packAddress);
                     if (url == null) {
                        vexbot.VexBot.LOGGER
                           .warn("[VexBot] No address to offer {} the voice line clips at; set packAddress in {}", p.method_5820(), "vexbot_voicelines.json");
                     } else {
                        p.field_13987
                           .method_14364(
                              new class_2720(PACK_ID, url, b.sha1(), false, Optional.of(VexText.literal("VexBot voice lines: lets you hear the bots talk.")))
                           );
                     }
                  }
               }

               OFFERED.keySet().removeIf(id -> server.method_3760().method_14602(id) == null);
            }
         } else {
            if (!OFFERED.isEmpty()) {
               withdraw(server);
            }
         }
      }
   }

   private static void withdraw(MinecraftServer server) {
      for (UUID id : OFFERED.keySet()) {
         class_3222 p = server.method_3760().method_14602(id);
         if (p != null) {
            p.field_13987.method_14364(new class_9053(Optional.of(PACK_ID)));
         }
      }

      OFFERED.clear();
   }

   private static boolean enabledAnywhere() {
      if (vexbot.BotSettings.voiceLines) {
         return true;
      } else {
         for (TeamManager.BotTeam t : TeamManager.allTeams()) {
            if (t.voiceLines) {
               return true;
            }
         }

         return false;
      }
   }

   static byte[] packBytes(String name) {
      VoicePack.Built b = pack;
      return b != null && b.sha1() != null && name != null && name.equals(b.sha1() + ".zip") ? b.zip() : null;
   }

   public static void stop() {
      PackHttp.stop();
   }

   private static void readConfig(MinecraftServer server) {
      Path p = path(server);

      try {
         if (!Files.exists(p)) {
            Files.writeString(p, GSON.toJson(defaults()) + "\n", StandardCharsets.UTF_8);
         }

         JsonObject root = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
         if (root.has("lines")) {
            Files.copy(p, p.resolveSibling("vexbot_voicelines.json.chat-lines.bak"), StandardCopyOption.REPLACE_EXISTING);
            JsonObject migrated = defaults();

            for (String k : new String[]{"chance", "cooldownSeconds", "chances", "packAddress"}) {
               if (root.has(k)) {
                  migrated.add(k, root.get(k));
               }
            }

            root = migrated;
            Files.writeString(p, GSON.toJson(migrated) + "\n", StandardCharsets.UTF_8);
         }

         CHANCE.clear();
         defaultChance = root.has("chance") ? clamp(root.get("chance").getAsDouble()) : 0.5;
         cooldownMs = (long)(Math.max(0.0, root.has("cooldownSeconds") ? root.get("cooldownSeconds").getAsDouble() : 8.0) * 1000.0);
         JsonObject chances = root.has("chances") && root.get("chances").isJsonObject() ? root.getAsJsonObject("chances") : new JsonObject();

         for (VoiceLines.Event e : VoiceLines.Event.values()) {
            if (chances.has(e.key)) {
               CHANCE.put(e, clamp(chances.get(e.key).getAsDouble()));
            }
         }

         packAddress = root.has("packAddress") && root.get("packAddress").isJsonPrimitive() ? root.get("packAddress").getAsString().strip() : "";
      } catch (Exception var8) {
         vexbot.VexBot.LOGGER.warn("[VexBot] Could not read {}: {}", p, var8.toString());
      }
   }

   private static JsonObject defaults() {
      JsonObject root = new JsonObject();
      root.addProperty(
         "_help",
         "How often bots play a voice line. The clips are your own audio files in the vexbot_voicelines folder, one subfolder per moment (spawn, fight, kill, death, totem_pop, heal). chance = how often a bot speaks (0 to 1), chances = per-moment overrides, cooldownSeconds = how long a bot waits before speaking again (kills, deaths and totem pops ignore it). packAddress: leave it empty unless players can't download the clips from the address they join with (behind a proxy); then the host:port that reaches this server's game port. After editing: /vexbot voicelines reload"
      );
      root.addProperty("chance", 0.5);
      root.addProperty("cooldownSeconds", 8);
      JsonObject chances = new JsonObject();
      chances.addProperty("kill", 0.8);
      chances.addProperty("death", 0.6);
      chances.addProperty("totem_pop", 0.7);
      root.add("chances", chances);
      root.addProperty("packAddress", "");
      return root;
   }

   private static void ensureFolders(Path dir) {
      try {
         for (VoiceLines.Event e : VoiceLines.Event.values()) {
            Files.createDirectories(dir.resolve(e.key));
         }

         Path readme = dir.resolve("README.txt");
         if (!Files.exists(readme)
            || Files.readString(readme, StandardCharsets.UTF_8).startsWith("VexBot voice lines\n")
               && !Files.readString(readme, StandardCharsets.UTF_8)
                  .equals(
                     "VexBot voice lines\n\nPut your own audio clips in these folders. When it happens, the bot plays one of them at random:\n  spawn      the bot spawns\n  fight      it starts a fight\n  kill       it gets a kill\n  death      it dies\n  totem_pop  it pops a totem\n  heal       it starts healing\n\nClips must be .ogg (Ogg Vorbis). Mono clips get quieter with distance; stereo ones don't.\nOther formats (.mp3, .wav, ...) work only if ffmpeg is installed on the server, which converts them.\n\nThen: /vexbot settings voicelines on, and /vexbot voicelines reload after adding or removing clips.\nPlayers are offered a small resource pack with the clips when they join (or right after a reload) and hear them\nonce they accept it. It is a server pack: it is not listed in the Resource Packs menu.\nNothing is offered while voice lines are off, and they are off until you turn them on.\nHow far away they are heard: /vexbot settings voicelinedistance <blocks> (default 48).\nHow loud: /vexbot settings voicelinevolume <percent> (default 100).\nHow often bots speak: vexbot_voicelines.json, next to this folder.\n"
                  )) {
            Files.writeString(
               readme,
               "VexBot voice lines\n\nPut your own audio clips in these folders. When it happens, the bot plays one of them at random:\n  spawn      the bot spawns\n  fight      it starts a fight\n  kill       it gets a kill\n  death      it dies\n  totem_pop  it pops a totem\n  heal       it starts healing\n\nClips must be .ogg (Ogg Vorbis). Mono clips get quieter with distance; stereo ones don't.\nOther formats (.mp3, .wav, ...) work only if ffmpeg is installed on the server, which converts them.\n\nThen: /vexbot settings voicelines on, and /vexbot voicelines reload after adding or removing clips.\nPlayers are offered a small resource pack with the clips when they join (or right after a reload) and hear them\nonce they accept it. It is a server pack: it is not listed in the Resource Packs menu.\nNothing is offered while voice lines are off, and they are off until you turn them on.\nHow far away they are heard: /vexbot settings voicelinedistance <blocks> (default 48).\nHow loud: /vexbot settings voicelinevolume <percent> (default 100).\nHow often bots speak: vexbot_voicelines.json, next to this folder.\n",
               StandardCharsets.UTF_8
            );
         }
      } catch (Exception var5) {
         vexbot.VexBot.LOGGER.warn("[VexBot] Could not create {}: {}", dir, var5.toString());
      }
   }

   private static double clamp(double v) {
      return Math.max(0.0, Math.min(1.0, v));
   }

   public static enum Event {
      SPAWN("spawn"),
      FIGHT("fight"),
      KILL("kill"),
      DEATH("death"),
      TOTEM_POP("totem_pop"),
      HEAL("heal");

      public final String key;

      private Event(String key) {
         this.key = key;
      }
   }
}
