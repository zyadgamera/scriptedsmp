package vexbot.gui;

import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;

public final class AdvancedTeamSettingsMenu {
   private AdvancedTeamSettingsMenu() {
   }

   public static void open(class_3222 viewer, MinecraftServer server, String teamName) {
      TeamSettingsMenu.openBattleOrders(viewer, teamName);
   }
}
