package vexbot.path;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.class_243;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.util.BotCommands;

public final class PathWalker {
   private static final double ARRIVE = 1.6;
   private static final double VERTICAL_ARRIVE = 2.0;
   private static final int STUCK_TICKS = 200;
   private static final Map<String, PathWalker.Assignment> ASSIGNED = new HashMap<>();

   private PathWalker() {
   }

   private static String key(String botName) {
      return botName.toLowerCase(Locale.ROOT);
   }

   public static void assign(String botName, String pathName, int startIndex) {
      ASSIGNED.put(key(botName), new PathWalker.Assignment(pathName, startIndex, 1, 0, false));
   }

   public static void clear(String botName) {
      ASSIGNED.remove(key(botName));
   }

   public static boolean isWalking(String botName) {
      return ASSIGNED.containsKey(key(botName));
   }

   public static String pathOf(String botName) {
      PathWalker.Assignment a = ASSIGNED.get(key(botName));
      return a == null ? null : a.pathName;
   }

   public static boolean tick(class_3222 bot, MinecraftServer server, Consumer<class_243> chase) {
      String botName = bot.method_5820();
      PathWalker.Assignment a = ASSIGNED.get(key(botName));
      if (a != null && !a.done) {
         BotPath path = PathManager.get(a.pathName);
         if (path != null && path.size() != 0) {
            if (!bot.method_51469().method_27983().method_29177().toString().equals(path.dimension)) {
               return false;
            } else {
               int clamped = Math.max(0, Math.min(a.index, path.size() - 1));
               if (clamped != a.index) {
                  a = new PathWalker.Assignment(a.pathName, clamped, a.dir, 0, false);
                  ASSIGNED.put(key(botName), a);
               }

               class_243 goal = path.pointAt(a.index);
               if (goal == null) {
                  ASSIGNED.remove(key(botName));
                  return false;
               } else {
                  if (arrived(bot.method_73189(), goal)) {
                     PathWalker.Assignment next = advance(path, a);
                     ASSIGNED.put(key(botName), next);
                     if (next.done) {
                        BotCommands.stopMoving(server, botName);
                        return true;
                     }

                     goal = path.pointAt(next.index);
                     if (goal == null) {
                        return true;
                     }
                  } else {
                     if (a.ticksOnPoint > 200) {
                        PathWalker.Assignment nextx = advance(path, a);
                        ASSIGNED.put(key(botName), nextx);
                        return true;
                     }

                     ASSIGNED.put(key(botName), new PathWalker.Assignment(a.pathName, a.index, a.dir, a.ticksOnPoint + 1, false));
                  }

                  chase.accept(goal);
                  applyWalkStyle(bot, server, botName, path.walk);
                  return true;
               }
            }
         } else {
            ASSIGNED.remove(key(botName));
            return false;
         }
      } else {
         return false;
      }
   }

   private static boolean arrived(class_243 at, class_243 goal) {
      double dx = goal.field_1352 - at.field_1352;
      double dz = goal.field_1350 - at.field_1350;
      return dx * dx + dz * dz <= 2.5600000000000005 && Math.abs(goal.field_1351 - at.field_1351) <= 2.0;
   }

   private static PathWalker.Assignment advance(BotPath path, PathWalker.Assignment a) {
      int last = path.size() - 1;
      int dir = path.mode == BotPath.Mode.PINGPONG ? a.dir : 1;
      int i = a.index + dir;
      switch (path.mode) {
         case LOOP:
            if (i > last) {
               i = 0;
            }

            if (i < 0) {
               i = last;
            }
            break;
         case PINGPONG:
            if (i > last) {
               dir = -1;
               i = Math.max(0, last - 1);
            } else if (i < 0) {
               dir = 1;
               i = Math.min(last, 1);
            }
            break;
         case ONCE:
            if (i > last || i < 0) {
               return new PathWalker.Assignment(a.pathName, a.index, dir, 0, true);
            }
      }

      return new PathWalker.Assignment(a.pathName, i, dir, 0, false);
   }

   private static void applyWalkStyle(class_3222 bot, MinecraftServer server, String botName, BotPath.Walk walk) {
      switch (walk) {
         case WALK:
            bot.method_5728(false);
            break;
         case SPRINT:
            bot.method_5728(true);
            break;
         case BUNNYHOP:
            bot.method_5728(true);
            if (bot.method_24828()) {
               BotCommands.jumpOnce(server, botName);
            }
      }
   }

   private record Assignment(String pathName, int index, int dir, int ticksOnPoint, boolean done) {
   }
}
