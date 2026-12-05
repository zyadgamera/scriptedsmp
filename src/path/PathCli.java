package vexbot.path;

import java.util.List;
import java.util.Locale;
import net.minecraft.class_2168;
import net.minecraft.class_2398;
import net.minecraft.class_243;
import net.minecraft.class_3218;
import vexbot.i18n.VexText;

public final class PathCli {
   private static final double LINE_STEP = 0.4;

   private PathCli() {
   }

   private static void ok(class_2168 src, String msg) {
      src.method_9226(() -> VexText.literal("[VexBot] " + msg), false);
   }

   private static int fail(class_2168 src, String msg) {
      src.method_9213(VexText.literal("[VexBot] " + msg));
      return 0;
   }

   private static void persist(class_2168 src) {
      if (src.method_9211() != null) {
         PathManager.save(src.method_9211());
      }
   }

   public static int create(class_2168 src, String name) {
      if (PathManager.exists(name)) {
         return fail(src, "A path called §e" + name + "§r already exists.");
      } else {
         String dim = src.method_9225().method_27983().method_29177().toString();
         BotPath p = PathManager.create(name, dim);
         p.points.add(src.method_9222());
         persist(src);
         ok(
            src,
            "Created path §e"
               + name
               + "§r with its first point where you are standing. §7Walk somewhere and run §f/vexbot path add "
               + name
               + "§7 to add the next one."
         );
         return 1;
      }
   }

   public static int add(class_2168 src, String name) {
      BotPath p = PathManager.get(name);
      if (p == null) {
         return fail(src, "No path called §e" + name + "§r.");
      } else {
         String dim = src.method_9225().method_27983().method_29177().toString();
         if (!dim.equals(p.dimension)) {
            return fail(src, "That path is in §e" + p.dimension + "§r — a path cannot cross dimensions.");
         } else {
            p.points.add(src.method_9222());
            persist(src);
            ok(src, "Point §f" + p.size() + "§r added to §e" + name + "§r.");
            return 1;
         }
      }
   }

   public static int removePoint(class_2168 src, String name, int index) {
      BotPath p = PathManager.get(name);
      if (p == null) {
         return fail(src, "No path called §e" + name + "§r.");
      } else if (index >= 1 && index <= p.size()) {
         p.points.remove(index - 1);
         persist(src);
         ok(src, "Removed point §f" + index + "§r; §e" + name + "§r now has §f" + p.size() + "§r.");
         return 1;
      } else {
         return fail(src, "§e" + name + "§r has points 1–" + p.size() + ".");
      }
   }

   public static int delete(class_2168 src, String name) {
      if (!PathManager.delete(name)) {
         return fail(src, "No path called §e" + name + "§r.");
      } else {
         persist(src);
         ok(src, "Deleted path §e" + name + "§r.");
         return 1;
      }
   }

   public static int list(class_2168 src) {
      List<BotPath> all = PathManager.all();
      if (all.isEmpty()) {
         ok(src, "No paths yet. §7Make one with §f/vexbot path create <name>§7.");
         return 1;
      } else {
         ok(src, "Paths:");

         for (BotPath p : all) {
            src.method_9226(
               () -> VexText.literal(
                  "  §e"
                     + p.name
                     + "§r §7— "
                     + p.size()
                     + " points, "
                     + String.format("%.0f", p.length())
                     + " blocks, "
                     + p.mode.name().toLowerCase()
                     + ", "
                     + p.walk.name().toLowerCase()
               ),
               false
            );
         }

         return 1;
      }
   }

   public static int info(class_2168 src, String name) {
      BotPath p = PathManager.get(name);
      if (p == null) {
         return fail(src, "No path called §e" + name + "§r.");
      } else {
         ok(
            src,
            "§e"
               + p.name
               + "§r — §f"
               + p.size()
               + "§r points, §f"
               + String.format("%.0f", p.length())
               + "§r blocks, mode §f"
               + p.mode.name().toLowerCase()
               + "§r, walk §f"
               + p.walk.name().toLowerCase()
               + "§r, in §f"
               + p.dimension
         );
         int i = 1;

         for (class_243 v : p.points) {
            int n = i++;
            src.method_9226(() -> VexText.literal(String.format("  §7%d.§r %.1f %.1f %.1f", n, v.field_1352, v.field_1351, v.field_1350)), false);
         }

         return 1;
      }
   }

   public static int mode(class_2168 src, String name, String modeRaw) {
      BotPath p = PathManager.get(name);
      if (p == null) {
         return fail(src, "No path called §e" + name + "§r.");
      } else {
         try {
            p.mode = BotPath.Mode.valueOf(modeRaw.toUpperCase(Locale.ROOT));
         } catch (IllegalArgumentException var5) {
            return fail(src, "Mode is §eonce§r, §eloop§r or §epingpong§r.");
         }

         persist(src);
         ok(src, "§e" + name + "§r is now §f" + p.mode.name().toLowerCase() + "§r.");
         return 1;
      }
   }

   public static int walk(class_2168 src, String name, String walkRaw) {
      BotPath p = PathManager.get(name);
      if (p == null) {
         return fail(src, "No path called §e" + name + "§r.");
      } else {
         try {
            p.walk = BotPath.Walk.valueOf(walkRaw.toUpperCase(Locale.ROOT));
         } catch (IllegalArgumentException var5) {
            return fail(src, "Walk type is §ewalk§r, §esprint§r or §ebunnyhop§r.");
         }

         persist(src);
         ok(src, "Bots on §e" + name + "§r now §f" + p.walk.name().toLowerCase() + "§r.");
         return 1;
      }
   }

   public static int show(class_2168 src, String name) {
      BotPath p = PathManager.get(name);
      if (p == null) {
         return fail(src, "No path called §e" + name + "§r.");
      } else {
         class_3218 segments = src.method_9225();
         if (!(segments instanceof class_3218)) {
            return fail(src, "Not in a world.");
         } else {
            class_3218 lvl = segments;
            if (p.size() == 0) {
               return fail(src, "§e" + name + "§r has no points yet.");
            } else {
               for (class_243 v : p.points) {
                  lvl.method_65096(class_2398.field_11211, v.field_1352, v.field_1351 + 0.4, v.field_1350, 6, 0.15, 0.25, 0.15, 0.0);
               }

               int segmentsx = p.mode == BotPath.Mode.LOOP && p.size() > 2 ? p.size() : p.size() - 1;

               for (int i = 0; i < segmentsx; i++) {
                  class_243 a = p.points.get(i);
                  class_243 b = p.points.get((i + 1) % p.size());
                  double len = a.method_1022(b);

                  for (double d = 0.0; d < len; d += 0.4) {
                     class_243 at = a.method_1019(b.method_1020(a).method_1029().method_1021(d));
                     lvl.method_65096(class_2398.field_29643, at.field_1352, at.field_1351 + 0.3, at.field_1350, 1, 0.0, 0.0, 0.0, 0.0);
                  }
               }

               ok(src, "Showing §e" + name + "§r — §f" + p.size() + "§r points" + (p.mode == BotPath.Mode.LOOP ? " §7(closed loop)" : ""));
               return 1;
            }
         }
      }
   }

   public static void assign(class_2168 src, String pathName, String botName) {
      if (!PathManager.exists(pathName)) {
         fail(src, "No path called §e" + pathName + "§r.");
      } else {
         PathWalker.assign(botName, pathName, 0);
         ok(src, "§f" + botName + "§r is now walking §e" + pathName + "§r.");
      }
   }

   public static void stop(class_2168 src, String botName) {
      if (!PathWalker.isWalking(botName)) {
         ok(src, "§f" + botName + "§r was not on a path.");
      } else {
         PathWalker.clear(botName);
         ok(src, "§f" + botName + "§r stopped walking its path.");
      }
   }

   public static void spread(class_2168 src, String pathName, String botName, int ordinal, int total) {
      BotPath p = PathManager.get(pathName);
      if (p == null) {
         fail(src, "No path called §e" + pathName + "§r.");
      } else if (p.size() == 0) {
         fail(src, "§e" + pathName + "§r has no points.");
      } else {
         int start = total <= 1 ? 0 : (int)Math.round((double)ordinal * p.size() / total) % p.size();
         PathWalker.assign(botName, pathName, start);
         ok(src, "§f" + botName + "§r joined §e" + pathName + "§r at point §f" + (start + 1) + "§r.");
      }
   }
}
