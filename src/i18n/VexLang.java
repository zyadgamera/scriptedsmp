package vexbot.i18n;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.CommandNode;
import java.io.Reader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.class_2168;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;

public final class VexLang {
   public static final String ENGLISH = "en";
   public static final Map<String, String> LANGUAGES;
   private static final ThreadLocal<String> CURRENT = new ThreadLocal<>();
   private static final Map<UUID, String> PICKS = new ConcurrentHashMap<>();
   private static final String FILE = "vexbot_languages.json";

   private VexLang() {
   }

   public static String current() {
      String l = CURRENT.get();
      return l == null ? "en" : l;
   }

   public static String of(class_3222 p) {
      if (p == null) {
         return "en";
      } else {
         String pick = PICKS.get(p.method_5667());
         return pick != null ? pick : fromClient(clientLanguage(p));
      }
   }

   public static String of(Object to) {
      if (to instanceof class_3222 sp) {
         return of(sp);
      } else {
         return to instanceof class_2168 src && src.method_9228() instanceof class_3222 sp ? of(sp) : "en";
      }
   }

   public static String fromClient(String mc) {
      if (mc != null && !mc.isEmpty()) {
         String s = mc.toLowerCase(Locale.ROOT);
         String base = s.contains("_") ? s.substring(0, s.indexOf(95)) : s;
         return LANGUAGES.containsKey(base) ? base : "en";
      } else {
         return "en";
      }
   }

   private static String clientLanguage(class_3222 p) {
      try {
         return p.method_53823().comp_1951();
      } catch (Throwable var2) {
         return null;
      }
   }

   public static <T> T call(Object to, Supplier<T> body) {
      String prev = CURRENT.get();
      CURRENT.set(of(to));

      Object var3;
      try {
         var3 = body.get();
      } finally {
         if (prev == null) {
            CURRENT.remove();
         } else {
            CURRENT.set(prev);
         }
      }

      return (T)var3;
   }

   public static void run(Object to, Runnable body) {
      call(to, () -> {
         body.run();
         return null;
      });
   }

   public static void wrapCommands(CommandNode<class_2168> root) {
      try {
         Field f = CommandNode.class.getDeclaredField("command");
         f.setAccessible(true);
         wrap(root, f, Collections.newSetFromMap(new IdentityHashMap<>()));
      } catch (Throwable var2) {
         vexbot.VexBot.LOGGER.warn("[VexBot] Couldn't hook commands for translations, they stay in English: {}", var2.toString());
      }
   }

   private static void wrap(CommandNode<class_2168> node, Field f, Set<Object> seen) throws IllegalAccessException {
      if (seen.add(node)) {
         Command<class_2168> cmd = node.getCommand();
         if (cmd != null && !(cmd instanceof VexLang.Localized)) {
            f.set(node, new VexLang.Localized(cmd));
         }

         for (CommandNode<class_2168> child : node.getChildren()) {
            wrap(child, f, seen);
         }
      }
   }

   public static void setPick(MinecraftServer server, class_3222 p, String code) {
      if (code != null && !code.equalsIgnoreCase("auto")) {
         PICKS.put(p.method_5667(), code.toLowerCase(Locale.ROOT));
      } else {
         PICKS.remove(p.method_5667());
      }

      save(server);
   }

   public static String pick(class_3222 p) {
      return p == null ? null : PICKS.get(p.method_5667());
   }

   public static List<String> codes() {
      return List.copyOf(LANGUAGES.keySet());
   }

   private static Path file(MinecraftServer server) {
      return server.method_3831().resolve("vexbot_languages.json");
   }

   public static void load(MinecraftServer server) {
      PICKS.clear();

      try {
         label80: {
            Path f = file(server);
            if (!Files.exists(f)) {
               return;
            }

            try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
               JsonObject o = (JsonObject)new Gson().fromJson(r, JsonObject.class);
               if (o != null) {
                  for (Entry<String, JsonElement> e : o.entrySet()) {
                     try {
                        String code = e.getValue().getAsString();
                        if (LANGUAGES.containsKey(code)) {
                           PICKS.put(UUID.fromString(e.getKey()), code);
                        }
                     } catch (Exception var8) {
                     }
                  }
                  break label80;
               }
            }

            return;
         }
      } catch (Exception var10) {
         vexbot.VexBot.LOGGER.warn("[VexBot] Couldn't read {}: {}", "vexbot_languages.json", var10.toString());
      }
   }

   private static void save(MinecraftServer server) {
      try {
         JsonObject o = new JsonObject();
         PICKS.forEach((k, v) -> o.addProperty(k.toString(), v));
         Files.writeString(file(server), new Gson().toJson(o), StandardCharsets.UTF_8);
      } catch (Exception var2) {
         vexbot.VexBot.LOGGER.warn("[VexBot] Couldn't save {}: {}", "vexbot_languages.json", var2.toString());
      }
   }

   static {
      Map<String, String> m = new LinkedHashMap<>();
      m.put("en", "English");
      m.put("es", "Español");
      m.put("pt", "Português (Brasil)");
      m.put("fr", "Français");
      m.put("de", "Deutsch");
      m.put("ru", "Русский");
      m.put("zh", "简体中文");
      m.put("hi", "हिन्दी");
      LANGUAGES = Collections.unmodifiableMap(m);
   }

   private record Localized(Command<class_2168> inner) implements Command<class_2168> {
      public int run(CommandContext<class_2168> ctx) throws CommandSyntaxException {
         String prev = VexLang.CURRENT.get();
         VexLang.CURRENT.set(VexLang.of(ctx.getSource()));

         int var3;
         try {
            var3 = this.inner.run(ctx);
         } finally {
            if (prev == null) {
               VexLang.CURRENT.remove();
            } else {
               VexLang.CURRENT.set(prev);
            }
         }

         return var3;
      }
   }
}
