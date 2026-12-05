package vexbot.effects;

import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_2673;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.api.VexBotEvents;
import vexbot.util.BotIdentity;

public final class WitherDeathEffect {
   private static final int WITHER_SPAWN_EVENT = 1023;
   private static final double NEAR = 32.0;
   private static final double NEAR_SQR = 1024.0;
   private static long lastTick = Long.MIN_VALUE;

   private WitherDeathEffect() {
   }

   public static void register() {
      VexBotEvents.registerDeathListener((victim, killer) -> play(victim));
   }

   private static void play(class_3222 victim) {
      if (vexbot.BotSettings.witherDeathEffect) {
         if (victim != null) {
            class_3218 server = victim.method_51469();
            if (server instanceof class_3218) {
               class_3218 level = server;
               MinecraftServer serverx = server.method_8503();
               if (serverx == null) {
                  return;
               }

               long tick = server.method_75260();
               if (tick == lastTick) {
                  return;
               }

               lastTick = tick;
               class_243 centre = class_243.method_24953(victim.method_24515());

               for (class_3222 p : serverx.method_3760().method_14571()) {
                  if (!BotIdentity.isBot(p)) {
                     class_243 at;
                     if (p.method_51469() == level) {
                        class_243 from = p.method_73189();
                        at = p.method_5707(centre) < 1024.0 ? centre : from.method_1019(centre.method_1020(from).method_1029().method_1021(32.0));
                     } else {
                        at = p.method_73189();
                     }

                     p.field_13987.method_14364(new class_2673(1023, class_2338.method_49638(at), 0, true));
                  }
               }

               return;
            }
         }
      }
   }
}
