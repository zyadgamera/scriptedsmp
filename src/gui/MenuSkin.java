package vexbot.gui;

import net.minecraft.class_2561;
import net.minecraft.class_3222;
import vexbot.i18n.VexText;

public final class MenuSkin {
   private MenuSkin() {
   }

   public static String label(String teamName) {
      return teamName == null ? "Settings" : "Settings: " + teamName;
   }

   public static class_2561 title(class_3222 viewer, String teamName) {
      return VexText.literal(label(teamName));
   }
}
