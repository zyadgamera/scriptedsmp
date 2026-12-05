package vexbot.util;

import net.minecraft.class_3695;

public final class MainThreadProfiler {
   private static volatile MainThreadProfiler.Active active;

   private MainThreadProfiler() {
   }

   public static void started(class_3695 filler) {
      active = new MainThreadProfiler.Active(Thread.currentThread(), filler);
   }

   public static void stopped() {
      MainThreadProfiler.Active a = active;
      if (a != null && a.thread == Thread.currentThread()) {
         active = null;
      }
   }

   public static class_3695 current() {
      MainThreadProfiler.Active a = active;
      return a != null && a.thread == Thread.currentThread() ? a.filler : null;
   }

   private record Active(Thread thread, class_3695 filler) {
   }
}
