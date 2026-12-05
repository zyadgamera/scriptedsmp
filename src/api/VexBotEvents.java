package vexbot.api;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.class_3222;

public final class VexBotEvents {
   private static final List<VexBotEvents.PlayerDeathListener> DEATH = new CopyOnWriteArrayList<>();

   private VexBotEvents() {
   }

   public static void registerDeathListener(VexBotEvents.PlayerDeathListener l) {
      if (l != null) {
         DEATH.add(l);
      }
   }

   public static void fireDeath(class_3222 victim, class_3222 killer) {
      for (VexBotEvents.PlayerDeathListener l : DEATH) {
         try {
            l.onDeath(victim, killer);
         } catch (Throwable var5) {
            vexbot.VexBot.LOGGER.error("[VexBot] add-on death listener crashed: {}", var5.toString());
         }
      }
   }

   @FunctionalInterface
   public interface PlayerDeathListener {
      void onDeath(class_3222 var1, class_3222 var2);
   }
}
