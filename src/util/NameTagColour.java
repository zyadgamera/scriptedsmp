package vexbot.util;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.class_124;
import net.minecraft.class_2561;
import net.minecraft.class_268;
import net.minecraft.class_269;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.compat.McCompat;
import vexbot.i18n.VexText;

public final class NameTagColour {
   private static final String TEAM_PREFIX = "vexbot_c_";
   private static final String TAG_TEAM_PREFIX = "vexbot_t_";
   private static final Map<String, class_124> NAMES = new LinkedHashMap<>();
   public static final String NONE = "none";

   private NameTagColour() {
   }

   private static boolean ours(class_268 t) {
      return t.method_1197().startsWith("vexbot_c_") || t.method_1197().startsWith("vexbot_t_");
   }

   public static String[] suggestions() {
      String[] out = new String[NAMES.size() + 1];
      out[0] = "none";
      int i = 1;

      for (String k : NAMES.keySet()) {
         out[i++] = k;
      }

      return out;
   }

   public static String parse(String raw) {
      String v = raw.toLowerCase(Locale.ROOT).trim().replace(' ', '_').replace("-", "_");
      if (v.equals("none") || v.equals("off") || v.equals("clear") || v.equals("default")) {
         return "none";
      } else if (!NAMES.containsKey(v)) {
         throw new IllegalArgumentException("Unknown colour '§e" + raw + "§r'. Run §e/vexbot settings nametagcolour§r for the list.");
      } else {
         return v;
      }
   }

   public static class_124 formatting(String colourName) {
      return NAMES.get(colourName);
   }

   public static void apply(MinecraftServer server, class_3222 player, String colourName) {
      apply(server, player, colourName, null);
   }

   public static void apply(MinecraftServer server, class_3222 player, String colourName, NameTagColour.Tag tag) {
      if (server != null && player != null) {
         class_269 board = server.method_3845();
         String entry = player.method_5820();
         boolean noColour = colourName == null || "none".equals(colourName);
         class_124 fmt = noColour ? null : NAMES.get(colourName);
         if (fmt == null) {
            noColour = true;
         }

         if (tag == null && noColour) {
            class_268 current = board.method_1164(entry);
            if (current != null && ours(current)) {
               board.method_1157(entry, current);
            }
         } else {
            String teamName = tag == null
               ? "vexbot_c_" + colourName
               : "vexbot_t_" + tag.name().toLowerCase(Locale.ROOT) + "_" + (noColour ? "none" : colourName);
            class_268 team = board.method_1153(teamName);
            if (team == null) {
               team = board.method_1171(teamName);
               team.method_1143(false);
            }

            if (fmt != null && !McCompat.teamColourIs(team, fmt)) {
               McCompat.setTeamColour(team, fmt);
            }

            McCompat.setTeamPrefix(
               team, tag == null ? class_2561.method_43473() : VexText.literal(tag.label + " ").method_27695(new class_124[]{class_124.field_1067, tag.colour})
            );
            class_268 current = board.method_1164(entry);
            if (current == null || current == team || ours(current)) {
               if (current != team) {
                  board.method_1172(entry, team);
               }
            }
         }
      }
   }

   static {
      NAMES.put("black", class_124.field_1074);
      NAMES.put("dark_blue", class_124.field_1058);
      NAMES.put("dark_green", class_124.field_1077);
      NAMES.put("dark_aqua", class_124.field_1062);
      NAMES.put("dark_red", class_124.field_1079);
      NAMES.put("dark_purple", class_124.field_1064);
      NAMES.put("gold", class_124.field_1065);
      NAMES.put("gray", class_124.field_1080);
      NAMES.put("dark_gray", class_124.field_1063);
      NAMES.put("blue", class_124.field_1078);
      NAMES.put("green", class_124.field_1060);
      NAMES.put("aqua", class_124.field_1075);
      NAMES.put("red", class_124.field_1061);
      NAMES.put("light_purple", class_124.field_1076);
      NAMES.put("yellow", class_124.field_1054);
      NAMES.put("white", class_124.field_1068);
      NAMES.put("grey", class_124.field_1080);
      NAMES.put("dark_grey", class_124.field_1063);
      NAMES.put("silver", class_124.field_1080);
      NAMES.put("charcoal", class_124.field_1063);
      NAMES.put("crimson", class_124.field_1079);
      NAMES.put("maroon", class_124.field_1079);
      NAMES.put("blood", class_124.field_1079);
      NAMES.put("scarlet", class_124.field_1061);
      NAMES.put("salmon", class_124.field_1061);
      NAMES.put("coral", class_124.field_1061);
      NAMES.put("pink", class_124.field_1076);
      NAMES.put("magenta", class_124.field_1076);
      NAMES.put("rose", class_124.field_1076);
      NAMES.put("violet", class_124.field_1064);
      NAMES.put("purple", class_124.field_1064);
      NAMES.put("indigo", class_124.field_1064);
      NAMES.put("plum", class_124.field_1064);
      NAMES.put("lavender", class_124.field_1076);
      NAMES.put("navy", class_124.field_1058);
      NAMES.put("midnight", class_124.field_1058);
      NAMES.put("royal", class_124.field_1078);
      NAMES.put("sky", class_124.field_1075);
      NAMES.put("cyan", class_124.field_1075);
      NAMES.put("turquoise", class_124.field_1075);
      NAMES.put("teal", class_124.field_1062);
      NAMES.put("ocean", class_124.field_1062);
      NAMES.put("lime", class_124.field_1060);
      NAMES.put("mint", class_124.field_1060);
      NAMES.put("emerald", class_124.field_1077);
      NAMES.put("forest", class_124.field_1077);
      NAMES.put("olive", class_124.field_1077);
      NAMES.put("amber", class_124.field_1065);
      NAMES.put("orange", class_124.field_1065);
      NAMES.put("bronze", class_124.field_1065);
      NAMES.put("brown", class_124.field_1065);
      NAMES.put("sand", class_124.field_1054);
      NAMES.put("cream", class_124.field_1054);
      NAMES.put("lemon", class_124.field_1054);
      NAMES.put("snow", class_124.field_1068);
      NAMES.put("ivory", class_124.field_1068);
      NAMES.put("ghost", class_124.field_1068);
      NAMES.put("void", class_124.field_1074);
      NAMES.put("obsidian", class_124.field_1074);
   }

   public static enum Tag {
      BOT("BOT", class_124.field_1075),
      DEV("DEV", class_124.field_1054);

      public final String label;
      public final class_124 colour;

      private Tag(String label, class_124 colour) {
         this.label = label;
         this.colour = colour;
      }
   }
}
