package vexbot.util;

import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.bot.BotManager;
import vexbot.fakeplayer.bot.BotPlayer;
import vexbot.fakeplayer.bot.BotPlayerActionPack;
import vexbot.platform.Internals;

public final class BotCommands {
   private BotCommands() {
   }

   private static BotPlayerActionPack getActionPack(MinecraftServer server, String name) {
      class_3222 player = BotManager.resolveTrackedBotPlayer(server, name);
      return player != null ? Internals.get().actionPack(player) : null;
   }

   public static void moveForward(MinecraftServer server, String name) {
      if (!vexbot.BotSettings.movementFrozen) {
         BotPlayerActionPack ap = getActionPack(server, name);
         if (ap != null) {
            ap.setForward(1.0F);
         }
      }
   }

   public static void moveBackward(MinecraftServer server, String name) {
      if (!vexbot.BotSettings.movementFrozen) {
         BotPlayerActionPack ap = getActionPack(server, name);
         if (ap != null) {
            ap.setForward(-1.0F);
         }
      }
   }

   public static void moveLeft(MinecraftServer server, String name) {
      if (!vexbot.BotSettings.movementFrozen) {
         BotPlayerActionPack ap = getActionPack(server, name);
         if (ap != null) {
            ap.setStrafing(1.0F);
         }
      }
   }

   public static void moveRight(MinecraftServer server, String name) {
      if (!vexbot.BotSettings.movementFrozen) {
         BotPlayerActionPack ap = getActionPack(server, name);
         if (ap != null) {
            ap.setStrafing(-1.0F);
         }
      }
   }

   public static void setSpeedScale(MinecraftServer server, String name, float scale) {
      BotPlayerActionPack ap = getActionPack(server, name);
      if (ap != null) {
         ap.setSpeedScale(scale);
      }
   }

   public static void setMovement(MinecraftServer server, String name, float forward, float strafe) {
      if (!vexbot.BotSettings.movementFrozen) {
         BotPlayerActionPack ap = getActionPack(server, name);
         if (ap != null) {
            ap.setForward(forward);
            ap.setStrafing(strafe);
         }
      }
   }

   public static void moveToward(MinecraftServer server, class_3222 bot, double dx, double dz) {
      double len = Math.sqrt(dx * dx + dz * dz);
      if (len < 1.0E-6) {
         stopMoving(server, bot.method_5820());
      } else {
         double yaw = Math.toRadians(bot.method_36454());
         double sin = Math.sin(yaw);
         double cos = Math.cos(yaw);
         dx /= len;
         dz /= len;
         setMovement(server, bot.method_5820(), (float)(-sin * dx + cos * dz), (float)(cos * dx + sin * dz));
      }
   }

   public static void stopMoving(MinecraftServer server, String name) {
      BotPlayerActionPack ap = getActionPack(server, name);
      if (ap != null) {
         ap.stopMovement();
      }
   }

   public static void stopMoving(class_3222 bot) {
      if (bot instanceof BotPlayer) {
         Internals.get().actionPack(bot).stopMovement();
      }
   }

   public static void stopLookInterpolation(MinecraftServer server, String name) {
      BotPlayerActionPack ap = getActionPack(server, name);
      if (ap != null) {
         ap.stopInterpolation();
      }
   }

   public static void setSprinting(MinecraftServer server, String name, boolean sprint) {
      if (!vexbot.BotSettings.movementFrozen || !sprint) {
         BotPlayerActionPack ap = getActionPack(server, name);
         if (ap != null) {
            ap.setSprinting(sprint);
         }
      }
   }

   public static void jumpOnce(MinecraftServer server, String name) {
      if (!vexbot.BotSettings.movementFrozen) {
         BotPlayerActionPack ap = getActionPack(server, name);
         if (ap != null) {
            ap.start(BotPlayerActionPack.ActionType.JUMP, BotPlayerActionPack.Action.once());
         }
      }
   }

   public static void attackOnce(MinecraftServer server, String name) {
      BotPlayerActionPack ap = getActionPack(server, name);
      if (ap != null) {
         ap.start(BotPlayerActionPack.ActionType.ATTACK, BotPlayerActionPack.Action.once());
      }
   }

   public static void mineContinuous(MinecraftServer server, String name) {
      BotPlayerActionPack ap = getActionPack(server, name);
      if (ap != null) {
         ap.start(BotPlayerActionPack.ActionType.ATTACK, BotPlayerActionPack.Action.continuous());
      }
   }

   public static void stopMining(MinecraftServer server, String name) {
      BotPlayerActionPack ap = getActionPack(server, name);
      if (ap != null) {
         ap.stop(BotPlayerActionPack.ActionType.ATTACK);
      }
   }

   public static void startUsingItem(MinecraftServer server, String name) {
      BotPlayerActionPack ap = getActionPack(server, name);
      if (ap != null) {
         ap.start(BotPlayerActionPack.ActionType.USE, BotPlayerActionPack.Action.continuous());
      }
   }

   public static void stopUsingItem(MinecraftServer server, String name) {
      BotPlayerActionPack ap = getActionPack(server, name);
      if (ap != null) {
         ap.stop(BotPlayerActionPack.ActionType.USE);
      }
   }
}
