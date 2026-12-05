package vexbot.extensions;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.minecraft.class_2168;
import net.minecraft.class_2170;
import net.minecraft.class_2561;
import net.minecraft.class_2583;
import net.minecraft.class_3222;
import net.minecraft.class_2558.class_10608;
import net.minecraft.class_2568.class_10613;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vexbot.fakeplayer.bot.BotPlayer;
import vexbot.i18n.VexText;
import vexbot.platform.Platform;

public final class ExtensionNotice {
   private static final Logger LOGGER = LoggerFactory.getLogger("VexBot-Extensions");
   public static final String ARTICLE_URL = "https://mods.icondice.org/vexbot/articles/combat-extensions";
   private static final Set<UUID> TOLD = ConcurrentHashMap.newKeySet();
   private static volatile List<String> installed = null;

   private ExtensionNotice() {
   }

   public static void invalidate() {
      installed = null;
   }

   public static void join(class_3222 player, MinecraftServer server) {
      if (player != null && !(player instanceof BotPlayer)) {
         try {
            if (!class_2170.method_71774(class_2170.field_31839).method_75032(player.method_64396())) {
               return;
            }

            if (TOLD.contains(player.method_5667())) {
               return;
            }

            List<String> names = installed();
            if (names.isEmpty()) {
               return;
            }

            TOLD.add(player.method_5667());
            class_2168 src = player.method_64396();
            String list = String.join(", ", names);
            server.execute(() -> {
               src.method_45068(VexText.literal(src, "§8[§6VexBot§8] §7Extensions installed: §f" + list));
               send(src);
            });
         } catch (RuntimeException var5) {
            LOGGER.debug("[Extensions] join notice failed: {}", var5.toString());
         }
      }
   }

   public static void send(class_2168 src) {
      src.method_45068(VexText.literal(src, "§8[§6VexBot§8] §eExtensions that change combat or movement are not recommended."));
      src.method_45068(
         VexText.literal(
            src, "§7VexBot's PvP systems work together: changing one usually breaks the others, and a faster version usually makes the bots fight worse."
         )
      );
      src.method_45068(VexText.literal(src, "§7We wrote an article on the VexBot website that explains why:"));
      class_2561 link = VexText.literal(src, "§9§nClick to read it")
         .method_27696(
            class_2583.field_24360
               .method_10958(new class_10608(URI.create("https://mods.icondice.org/vexbot/articles/combat-extensions")))
               .method_10949(new class_10613(class_2561.method_43470("§7https://mods.icondice.org/vexbot/articles/combat-extensions")))
         );
      src.method_45068(link);
   }

   public static List<String> installed() {
      List<String> cached = installed;
      if (cached != null) {
         return cached;
      } else {
         List<String> found = new ArrayList<>();

         try {
            Path dir = Platform.get().extensionsDir();
            if (Files.isDirectory(dir)) {
               try (DirectoryStream<Path> jars = Files.newDirectoryStream(dir, "*.jar")) {
                  for (Path jar : jars) {
                     String name = extensionName(jar);
                     if (name != null) {
                        found.add(name);
                     }
                  }
               }
            }
         } catch (Exception var9) {
            LOGGER.debug("[Extensions] scan failed: {}", var9.toString());
         }

         found.sort(String.CASE_INSENSITIVE_ORDER);
         installed = List.copyOf(found);
         return installed;
      }
   }

   private static String extensionName(Path jar) {
      try {
         String var22;
         try (ZipFile zip = new ZipFile(jar.toFile())) {
            String fabric = read(zip, "fabric.mod.json");
            if (fabric != null) {
               JsonObject o = JsonParser.parseString(fabric).getAsJsonObject();
               String id = o.has("id") ? o.get("id").getAsString() : "";
               if (id.equalsIgnoreCase("vexbot")) {
                  return null;
               }

               if (!mentions(o, "depends") && !mentions(o, "recommends")) {
                  return null;
               }

               return o.has("name") ? o.get("name").getAsString() : id;
            }

            String yml = read(zip, "plugin.yml");
            if (yml == null) {
               yml = read(zip, "paper-plugin.yml");
            }

            if (yml == null) {
               return null;
            }

            String name = null;
            boolean dependsOnUs = false;
            boolean inDepend = false;

            for (String line : yml.split("\n")) {
               String t = line.trim();
               String low = t.toLowerCase(Locale.ROOT);
               boolean topKey = !line.startsWith(" ") && !line.startsWith("\t") && !t.startsWith("-");
               if (topKey) {
                  inDepend = low.startsWith("depend:") || low.startsWith("softdepend:");
               }

               if (topKey && low.startsWith("name:")) {
                  name = t.substring(5).trim().replace("'", "").replace("\"", "");
               }

               if (inDepend && low.contains("vexbot")) {
                  dependsOnUs = true;
               }
            }

            if (name == null || name.equalsIgnoreCase("VexBot") || !dependsOnUs) {
               return null;
            }

            var22 = name;
         }

         return var22;
      } catch (Exception var16) {
         LOGGER.debug("[Extensions] could not read {}: {}", jar.getFileName(), var16.toString());
         return null;
      }
   }

   private static boolean mentions(JsonObject o, String key) {
      if (!o.has(key)) {
         return false;
      } else {
         JsonElement e = o.get(key);
         return e.isJsonObject() && e.getAsJsonObject().has("vexbot");
      }
   }

   private static String read(ZipFile zip, String entry) throws IOException {
      ZipEntry e = zip.getEntry(entry);
      if (e != null && e.getSize() <= 262144L) {
         String var4;
         try (InputStream in = zip.getInputStream(e)) {
            var4 = new String(in.readAllBytes(), StandardCharsets.UTF_8);
         }

         return var4;
      } else {
         return null;
      }
   }
}
