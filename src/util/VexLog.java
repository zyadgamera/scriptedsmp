package vexbot.util;

import org.slf4j.Logger;

public final class VexLog {
   private VexLog() {
   }

   public static void detail(Logger log, String fmt, Object... args) {
      if (vexbot.BotSettings.gameLogs == vexbot.BotSettings.GameLogs.DETAILED) {
         log.info(fmt, args);
      }
   }

   public static boolean detailOn() {
      return vexbot.BotSettings.gameLogs == vexbot.BotSettings.GameLogs.DETAILED;
   }

   public static void brief(Logger log, String fmt, Object... args) {
      if (vexbot.BotSettings.gameLogs != vexbot.BotSettings.GameLogs.SIMPLE) {
         log.info(fmt, args);
      }
   }

   public static void always(Logger log, String fmt, Object... args) {
      log.info(fmt, args);
   }
}
