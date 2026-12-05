package vexbot.fakeplayer.bot.connection;

import java.lang.StackWalker.StackFrame;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.class_10182;
import net.minecraft.class_2535;
import net.minecraft.class_2561;
import net.minecraft.class_2709;
import net.minecraft.class_3222;
import net.minecraft.class_3244;
import net.minecraft.class_8792;
import net.minecraft.class_9812;
import net.minecraft.server.MinecraftServer;
import org.jspecify.annotations.NonNull;
import vexbot.fakeplayer.bot.BotPlayer;

public class BotPlayerNetHandler extends class_3244 {
   private static final Set<String> IGNORED_KICKS = ConcurrentHashMap.newKeySet();

   public BotPlayerNetHandler(MinecraftServer server, class_2535 connection, class_3222 player, class_8792 cookie) {
      super(server, connection, player, cookie);
   }

   public void method_10839(@NonNull class_9812 details) {
      if (!(this.field_14140 instanceof BotPlayer) || this.field_45012.method_3760().method_14571().contains(this.field_14140)) {
         super.method_10839(details);
      }
   }

   public void method_52396(@NonNull class_2561 message) {
      if (this.field_14140 instanceof BotPlayer bot) {
         if (bot.botJoining) {
            vexbot.VexBot.LOGGER
               .info(
                  "[VexBot] Ignored a join-time disconnect for bot '{}' (reason: {}) — a client-required mod tried to kick it; keeping the bot.",
                  bot.method_7334().name(),
                  message.getString()
               );
         } else {
            String caller = kickCaller();
            if (!trustedKicker(caller)) {
               if (IGNORED_KICKS.add(bot.method_7334().name() + "|" + message.getString())) {
                  vexbot.VexBot.LOGGER
                     .info(
                        "[VexBot] Ignored a disconnect for bot '{}' from {} (reason: {}) — bots have no client for mods to talk to; keeping the bot.",
                        new Object[]{bot.method_7334().name(), caller, message.getString()}
                     );
               }
            } else {
               bot.botPlayerDisconnect(message);
            }
         }
      } else {
         super.method_52396(message);
      }
   }

   private static String kickCaller() {
      return StackWalker.getInstance()
         .walk(frames -> frames.map(StackFrame::getClassName).filter(c -> !c.equals(BotPlayerNetHandler.class.getName())).findFirst().orElse(""));
   }

   private static boolean trustedKicker(String caller) {
      return caller.startsWith("net.minecraft.") || caller.startsWith("com.mojang.") || caller.startsWith("vexbot.");
   }

   public boolean method_76685() {
      return this.field_14140 instanceof BotPlayer || super.method_76685();
   }

   public void method_76687() {
      if (!(this.field_14140 instanceof BotPlayer)) {
         super.method_76687();
      }
   }

   public void method_14360(@NonNull class_10182 pos, @NonNull Set<class_2709> relatives) {
      super.method_14360(pos, relatives);
      if (this.field_14140.method_51469().method_18470(this.field_14140.method_5667()) != null) {
         this.method_14372();
         this.field_14140.method_51469().method_14178().method_14096(this.field_14140);
      }

      BotPlayer botPlayer = (BotPlayer)this.field_14140;
      if (botPlayer.getPathFollower() != null) {
         botPlayer.getPathFollower().requestRecalc();
      }
   }
}
