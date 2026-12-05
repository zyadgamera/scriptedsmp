package vexbot.nick;

import net.minecraft.class_2168;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.bot.BotManager;
import vexbot.fakeplayer.bot.BotPlayer;
import vexbot.i18n.VexText;

public final class NickCli {
   private NickCli() {
   }

   public static int nick(class_2168 src, String targetName, String newName, String skinName) {
      class_3222 target = findPlayer(src.method_9211(), targetName);
      if (target == null) {
         src.method_9213(VexText.literal("§cNo online player or bot named '" + targetName + "'"));
         return 0;
      } else if (!newName.matches("[A-Za-z0-9_]{1,16}")) {
         src.method_9213(VexText.literal("§cNick must be 1-16 letters/digits/underscores"));
         return 0;
      } else {
         class_3222 clash = findPlayer(src.method_9211(), newName);
         if ((clash == null || clash == target) && (!BotManager.isTrackedBotName(newName) || newName.equalsIgnoreCase(NickManager.realName(target)))) {
            if (skinName == null) {
               NickManager.apply(target, newName, null);
               src.method_9226(() -> VexText.literal("§a" + targetName + " is now nicked as §f" + newName), true);
               return 1;
            } else {
               src.method_9226(() -> VexText.literal("§7Applying skin '" + skinName + "'… (first use uploads to MineSkin)"), false);
               MinecraftServer server = src.method_9211();
               SkinStorage.getTexture(server, skinName)
                  .whenComplete(
                     (tex, err) -> server.execute(
                        () -> {
                           class_3222 t = findPlayer(server, targetName);
                           if (t != null) {
                              if (err != null) {
                                 String msg = err.getCause() != null ? err.getCause().getMessage() : err.getMessage();
                                 NickManager.apply(t, newName, null);
                                 if (t instanceof BotPlayer bp && skinName.matches("[A-Za-z0-9_]{3,16}") && msg != null && msg.startsWith("No skin")) {
                                    bp.forceLoadSkin(skinName)
                                       .whenComplete(
                                          (ok, e2) -> server.execute(
                                             () -> {
                                                if (Boolean.TRUE.equals(ok)) {
                                                   src.method_9226(
                                                      () -> VexText.literal(
                                                         "§a" + targetName + " is now nicked as §f" + newName + "§a with §f" + skinName + "§a's skin"
                                                      ),
                                                      true
                                                   );
                                                } else {
                                                   src.method_9213(
                                                      VexText.literal(
                                                         "§cNo skin '" + skinName + ".png' and no Minecraft account by that name §7— nicked name only"
                                                      )
                                                   );
                                                }
                                             }
                                          )
                                       );
                                 } else {
                                    src.method_9213(VexText.literal("§c" + msg + " §7— nicking name only"));
                                 }
                              } else {
                                 NickManager.apply(t, newName, tex);
                                 src.method_9226(
                                    () -> VexText.literal("§a" + targetName + " is now nicked as §f" + newName + "§a with skin §f" + skinName), true
                                 );
                              }
                           }
                        }
                     )
                  );
               return 1;
            }
         } else {
            src.method_9213(VexText.literal("§c'" + newName + "' is already another player's or bot's name"));
            return 0;
         }
      }
   }

   public static int stop(class_2168 src, String targetName) {
      class_3222 target = findPlayer(src.method_9211(), targetName);
      if (target == null) {
         src.method_9213(VexText.literal("§cNo online player or bot named '" + targetName + "'"));
         return 0;
      } else if (!NickManager.stop(target)) {
         src.method_9213(VexText.literal("§c" + targetName + " isn't nicked"));
         return 0;
      } else {
         src.method_9226(() -> VexText.literal("§a" + targetName + " is back to their real identity"), true);
         return 1;
      }
   }

   private static class_3222 findPlayer(MinecraftServer server, String name) {
      for (class_3222 p : server.method_3760().method_14571()) {
         if (p.method_7334().name().equalsIgnoreCase(name) || p.method_5820().equalsIgnoreCase(name)) {
            return p;
         }

         String was = NickManager.originalName(p.method_5667());
         if (was != null && was.equalsIgnoreCase(name)) {
            return p;
         }
      }

      return null;
   }
}
