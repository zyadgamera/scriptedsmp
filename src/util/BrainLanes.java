package vexbot.util;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.class_1297;

public final class BrainLanes {
   public static final int MEDIUM = 4;
   public static final int LOW = 10;
   public static final ExecutorService MEDIUM_THREAD = worker("VexBot-Medium", 4);
   public static final ExecutorService LOW_THREAD = worker("VexBot-Low", 1);

   private BrainLanes() {
   }

   private static ExecutorService worker(String name, int priority) {
      return Executors.newSingleThreadExecutor(r -> {
         Thread t = new Thread(r, name);
         t.setDaemon(true);
         t.setPriority(priority);
         return t;
      });
   }

   public static final class Slot {
      private long at = -1000000L;

      public boolean due(class_1297 e, int every) {
         long now = e.method_73183().method_75260();
         if (now == this.at) {
            return false;
         } else if (now - this.at < 2L * every && Math.floorMod(now + e.method_5628(), every) != 0) {
            return false;
         } else {
            this.at = now;
            return true;
         }
      }
   }
}
