package vexbot.nullsys;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.MinecraftServer;

public final class NullTicks {
   private static final List<NullTicks.Entry> PENDING = new ArrayList<>();
   private static final boolean DEBUG = Boolean.getBoolean("vexbot.nulldebug");
   private static long beats;

   private NullTicks() {
   }

   public static void later(MinecraftServer server, int ticks, Runnable task) {
      long due = server.method_3780() + Math.max(0, ticks);
      synchronized (PENDING) {
         PENDING.add(new NullTicks.Entry(due, task));
      }
   }

   public static void clear() {
      synchronized (PENDING) {
         PENDING.clear();
      }
   }

   public static int pending() {
      synchronized (PENDING) {
         return PENDING.size();
      }
   }

   public static void serverTick(MinecraftServer server) {
      long now = server.method_3780();
      if (DEBUG && ++beats % 40L == 0L) {
         vexbot.VexBot.LOGGER.info("[VexBot] [TicksDBG] beat now={} pending={}", now, pending());
      }

      List<Runnable> due = null;
      synchronized (PENDING) {
         if (PENDING.isEmpty()) {
            return;
         }

         for (int i = PENDING.size() - 1; i >= 0; i--) {
            if (PENDING.get(i).due() <= now) {
               if (due == null) {
                  due = new ArrayList<>();
               }

               due.add(PENDING.remove(i).task());
            }
         }
      }

      if (due != null) {
         if (DEBUG) {
            vexbot.VexBot.LOGGER.info("[VexBot] [TicksDBG] now={} running={} left={}", new Object[]{now, due.size(), pending()});
         }

         for (int ix = due.size() - 1; ix >= 0; ix--) {
            try {
               due.get(ix).run();
            } catch (Throwable var7) {
               vexbot.VexBot.LOGGER.error("[VexBot] a scheduled null task failed", var7);
            }
         }
      }
   }

   private record Entry(long due, Runnable task) {
   }
}
