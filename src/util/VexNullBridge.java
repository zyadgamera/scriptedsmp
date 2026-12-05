package vexbot.util;

import java.lang.reflect.Method;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;

public final class VexNullBridge {
   private static volatile boolean looked;
   private static Method isMining;
   private static Method stopMine;
   private static Method stopGrief;

   private VexNullBridge() {
   }

   private static void lookUp() {
      if (!looked) {
         synchronized (VexNullBridge.class) {
            if (!looked) {
               try {
                  isMining = Class.forName("vexnull.NullMineHooks").getMethod("isMining", class_3222.class);
                  stopMine = method("vexnull.NullMine", "stop");
                  stopGrief = method("vexnull.NullGrief", "stop");
               } catch (Throwable var3) {
                  isMining = null;
               }

               looked = true;
            }
         }
      }
   }

   private static Method method(String cls, String name) {
      try {
         Method m = Class.forName(cls).getDeclaredMethod(name, MinecraftServer.class, String.class);
         m.setAccessible(true);
         return m;
      } catch (Throwable var3) {
         return null;
      }
   }

   public static boolean isMining(class_3222 bot) {
      lookUp();
      if (isMining == null) {
         return false;
      } else {
         try {
            return (Boolean)isMining.invoke(null, bot);
         } catch (Throwable var2) {
            return false;
         }
      }
   }

   public static void stop(MinecraftServer server, String team) {
      lookUp();

      for (Method m : new Method[]{stopMine, stopGrief}) {
         if (m != null) {
            try {
               m.invoke(null, server, team);
            } catch (Throwable var7) {
               vexbot.VexBot.LOGGER
                  .warn("[VexBot] could not stop VexNull's {} for {}: {}", new Object[]{m.getDeclaringClass().getSimpleName(), team, var7.toString()});
            }
         }
      }
   }
}
