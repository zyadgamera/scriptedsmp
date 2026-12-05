package vexbot.bot.perf;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_1309;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.compat.McCompat;

public final class BotAiTierResolver {
   private static final double SLEEP_DIST = 48.0;
   private static final double LIGHT_DIST = 40.0;
   private static final double NEARBY_PLAYER = 90.0;
   private static final double AIR_CHASE_DIST = 50.0;
   private static final ArrayList<class_3222> UNTAGGED = new ArrayList<>();
   private static MinecraftServer untaggedServer;
   private static int untaggedTick = -1;
   private static int untaggedSize = -1;
   private static class_3222 untaggedLast;
   private static boolean untaggedBuilt;

   private BotAiTierResolver() {
   }

   public static BotAiTier resolve(class_3222 bot, class_1309 target, double dist, boolean macePvpActive, boolean specialPvpExecuting) {
      if (macePvpActive || specialPvpExecuting) {
         return BotAiTier.FULL;
      } else if (target == null) {
         return humanWithin(bot, 90.0) ? BotAiTier.LIGHT : BotAiTier.SLEEP;
      } else if (isAirborneTarget(bot, target) && dist <= 50.0) {
         return BotAiTier.FULL;
      } else if (dist > 48.0) {
         return BotAiTier.SLEEP;
      } else {
         return dist > 40.0 ? BotAiTier.LIGHT : BotAiTier.FULL;
      }
   }

   private static boolean isAirborneTarget(class_3222 bot, class_1309 target) {
      if (target.method_24828()) {
         return false;
      } else if (target.method_6128()) {
         return true;
      } else {
         return target.method_6123() ? true : target.method_23318() - bot.method_23318() > 4.0;
      }
   }

   private static boolean humanWithin(class_3222 bot, double range) {
      MinecraftServer server = bot.method_51469().method_8503();
      if (server == null) {
         return false;
      } else {
         String self = bot.method_5820();

         for (class_3222 p : untaggedPlayers(server)) {
            if (!McCompat.tags(p).contains("vexbot")
               && p.method_51469() == bot.method_51469()
               && p.method_5805()
               && !p.method_7325()
               && !p.method_5820().equals(self)
               && !(bot.method_5739(p) > range)) {
               return true;
            }
         }

         return false;
      }
   }

   private static List<class_3222> untaggedPlayers(MinecraftServer server) {
      List<class_3222> players = server.method_3760().method_14571();
      if (!server.method_18854()) {
         return players;
      } else {
         int size = players.size();
         class_3222 last = size == 0 ? null : players.get(size - 1);
         int tick = server.method_3780();
         if (server == untaggedServer && tick == untaggedTick && size == untaggedSize && last == untaggedLast) {
            if (!untaggedBuilt) {
               for (class_3222 p : players) {
                  if (!McCompat.tags(p).contains("vexbot")) {
                     UNTAGGED.add(p);
                  }
               }

               untaggedBuilt = true;
            }

            return UNTAGGED;
         } else {
            untaggedServer = server;
            untaggedTick = tick;
            untaggedSize = size;
            untaggedLast = last;
            untaggedBuilt = false;
            UNTAGGED.clear();
            return players;
         }
      }
   }
}
