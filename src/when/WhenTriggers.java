package vexbot.when;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.class_2168;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.api.VexBotEvents;
import vexbot.bot.BotManager;
import vexbot.compat.McCompat;
import vexbot.nick.NickManager;
import vexbot.team.TeamManager;

public final class WhenTriggers {
   private static final List<WhenTriggers.Trigger> TRIGGERS = new CopyOnWriteArrayList<>();
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final int MAX_DEPTH = 3;
   private static final int MAX_RUNS_PER_TICK = 64;
   private static int nextId = 1;
   private static int depth;
   private static int runsTick = -1;
   private static int runsThisTick;

   private WhenTriggers() {
   }

   public static void register() {
      VexBotEvents.registerDeathListener(WhenTriggers::onDeath);
   }

   private static void onDeath(class_3222 victim, class_3222 killer) {
      if (!TRIGGERS.isEmpty()) {
         boolean bot = McCompat.tags(victim).contains("vexbot");
         fire(WhenTriggers.Event.DEATH, victim, victim, killer, null);
         fire(bot ? WhenTriggers.Event.BOTDEATH : WhenTriggers.Event.PLAYERDEATH, victim, victim, killer, null);
         if (killer != null && killer != victim) {
            fire(WhenTriggers.Event.KILL, killer, victim, killer, null);
         }

         if (bot) {
            TeamManager.BotTeam team = TeamManager.getTeamForMember(NickManager.realName(victim));
            if (team != null && noneAlive(victim, team)) {
               fire(WhenTriggers.Event.TEAMWIPED, victim, victim, killer, team.getName());
            }
         }
      }
   }

   public static void totemPop(class_3222 bot) {
      if (!TRIGGERS.isEmpty()) {
         fire(WhenTriggers.Event.TOTEMPOP, bot, bot, null, null);
      }
   }

   public static void botSpawn(class_3222 bot) {
      if (!TRIGGERS.isEmpty()) {
         fire(WhenTriggers.Event.BOTSPAWN, bot, bot, null, null);
      }
   }

   private static boolean noneAlive(class_3222 dying, TeamManager.BotTeam team) {
      MinecraftServer server = dying.method_51469().method_8503();

      for (String name : team.getBotNames()) {
         class_3222 p = BotManager.resolvePlayerOrBotByName(server, name);
         if (p != null && p != dying && p.method_5805()) {
            return false;
         }
      }

      return true;
   }

   private static void fire(WhenTriggers.Event event, class_3222 subject, class_3222 victim, class_3222 killer, String teamName) {
      MinecraftServer server = subject.method_51469().method_8503();
      if (server != null && depth < 3) {
         String name = NickManager.realName(subject);
         if (teamName == null) {
            TeamManager.BotTeam t = TeamManager.getTeamForMember(name);
            teamName = t == null ? "" : t.getName();
         }

         for (WhenTriggers.Trigger t : TRIGGERS) {
            if (t.event() == event
               && (t.who() == null || t.who().equalsIgnoreCase(name) || t.who().equalsIgnoreCase(subject.method_5820()) || t.who().equalsIgnoreCase(teamName))) {
               if (server.method_3780() != runsTick) {
                  runsTick = server.method_3780();
                  runsThisTick = 0;
               }

               if (++runsThisTick > 64) {
                  return;
               }

               String cmd = t.command()
                  .replace("{player}", name)
                  .replace("{victim}", victim == null ? "" : victim.method_5820())
                  .replace("{killer}", killer == null ? "" : killer.method_5820())
                  .replace("{team}", teamName)
                  .replace("{x}", Integer.toString(subject.method_31477()))
                  .replace("{y}", Integer.toString(subject.method_31478()))
                  .replace("{z}", Integer.toString(subject.method_31479()));
               class_2168 src = server.method_3739().method_9217().method_9227(subject.method_51469()).method_9208(subject.method_73189());
               depth++;

               try {
                  server.method_3734().method_9235().execute(cmd, src);
               } catch (Exception var15) {
                  vexbot.VexBot.LOGGER.warn("[VexBot] when #{} ({}) failed: {} - {}", new Object[]{t.id(), event.id(), cmd, var15.getMessage()});
               } finally {
                  depth--;
               }
            }
         }
      }
   }

   public static WhenTriggers.Trigger add(MinecraftServer server, WhenTriggers.Event event, String who, String command) {
      String cmd = command.strip();
      if (cmd.startsWith("/")) {
         cmd = cmd.substring(1);
      }

      WhenTriggers.Trigger t = new WhenTriggers.Trigger(nextId++, event, who, cmd);
      TRIGGERS.add(t);
      save(server);
      return t;
   }

   public static boolean remove(MinecraftServer server, int id) {
      boolean removed = TRIGGERS.removeIf(t -> t.id() == id);
      if (removed) {
         save(server);
      }

      return removed;
   }

   public static int clear(MinecraftServer server) {
      int n = TRIGGERS.size();
      TRIGGERS.clear();
      save(server);
      return n;
   }

   public static List<WhenTriggers.Trigger> list() {
      return new ArrayList<>(TRIGGERS);
   }

   private static Path file(MinecraftServer server) {
      return server.method_3831().resolve("vexbot_when.json");
   }

   public static void load(MinecraftServer server) {
      TRIGGERS.clear();
      nextId = 1;
      Path f = file(server);
      if (Files.exists(f)) {
         try {
            JsonElement root = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8));

            for (JsonElement el : root.getAsJsonArray()) {
               JsonObject o = el.getAsJsonObject();
               WhenTriggers.Event e = WhenTriggers.Event.parse(o.get("event").getAsString());
               if (e != null) {
                  int id = o.get("id").getAsInt();
                  String who = o.has("who") && !o.get("who").isJsonNull() ? o.get("who").getAsString() : null;
                  TRIGGERS.add(new WhenTriggers.Trigger(id, e, who, o.get("command").getAsString()));
                  nextId = Math.max(nextId, id + 1);
               }
            }
         } catch (Exception var9) {
            vexbot.VexBot.LOGGER.warn("[VexBot] could not read {}: {}", f, var9.toString());
         }
      }
   }

   private static void save(MinecraftServer server) {
      JsonArray arr = new JsonArray();

      for (WhenTriggers.Trigger t : TRIGGERS) {
         JsonObject o = new JsonObject();
         o.addProperty("id", t.id());
         o.addProperty("event", t.event().id());
         if (t.who() != null) {
            o.addProperty("who", t.who());
         }

         o.addProperty("command", t.command());
         arr.add(o);
      }

      Path f = file(server);

      try {
         Path tmp = f.resolveSibling(f.getFileName() + ".tmp");
         Files.writeString(tmp, GSON.toJson(arr), StandardCharsets.UTF_8);
         Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING);
      } catch (Exception var5) {
         vexbot.VexBot.LOGGER.warn("[VexBot] could not save {}: {}", f, var5.toString());
      }
   }

   public static enum Event {
      DEATH("anyone dies"),
      BOTDEATH("a bot dies"),
      PLAYERDEATH("a real player dies"),
      KILL("someone kills someone ({player} is the killer)"),
      TOTEMPOP("a bot pops a totem"),
      BOTSPAWN("a bot spawns"),
      TEAMWIPED("the last living bot of a team dies");

      public final String help;

      private Event(String help) {
         this.help = help;
      }

      public String id() {
         return this.name().toLowerCase(Locale.ROOT);
      }

      public static WhenTriggers.Event parse(String s) {
         for (WhenTriggers.Event e : values()) {
            if (e.id().equalsIgnoreCase(s)) {
               return e;
            }
         }

         return null;
      }
   }

   public record Trigger(int id, WhenTriggers.Event event, String who, String command) {
   }
}
