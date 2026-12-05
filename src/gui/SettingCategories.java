package vexbot.gui;

import java.util.List;
import java.util.Set;
import vexbot.settings.SettingsCli;

public final class SettingCategories {
   public static final String COMBAT = "Combat";
   public static final String TECHNIQUES = "Techniques";
   public static final String SURVIVAL = "Survival";
   public static final String MOVEMENT = "Movement";
   public static final String SERVER = "Server";
   public static final List<String> ORDER = List.of("Combat", "Techniques", "Survival", "Movement", "Server");
   private static final Set<String> COMBAT_KEYS = Set.of(
      "autotarget",
      "targetplayers",
      "targetbots",
      "targetmobs",
      "revengemode",
      "ignorecreative",
      "chasespread",
      "riptideanywhere",
      "riptidechase",
      "carting",
      "cartdoctrine",
      "attackrange",
      "orbitalstrike",
      "pearlcatch",
      "pearlcatchtype",
      "usebows",
      "strafeincombo",
      "macetotem",
      "speednojump",
      "hitweb",
      "panicweb",
      "usecobwebs",
      "speardash",
      "backstab",
      "stunslam",
      "stunslamchance",
      "webdrain",
      "webdrainchance",
      "jumpresetchance",
      "counterstunchance",
      "shieldmacedive",
      "elytraglide",
      "elytramace",
      "elytraspear"
   );
   private static final Set<String> SURVIVAL_KEYS = Set.of(
      "retreat",
      "retreattohealthreshold",
      "healing",
      "usepotions",
      "offhand",
      "offhandtotemhearts",
      "enderpearl",
      "chorusescape",
      "fireescape",
      "webescape",
      "waterbucketclutch",
      "fastshield",
      "shieldcooldown",
      "equiparmor",
      "enderchestregear",
      "shulkersteal",
      "shulker-regear",
      "pickuploot",
      "lootpackradius",
      "kitpotiondosplash"
   );
   private static final Set<String> MOVEMENT_KEYS = Set.of(
      "bunnyhop", "pearlchasing", "vexnav", "gotomining", "buildup", "buildupminheight", "placeblocksmoving", "bridgemode", "wander", "spread-out"
   );
   private static final Set<String> SERVER_KEYS = Set.of(
      "advancedspawn",
      "spawnspertick",
      "botdontleave",
      "botleaveondeath",
      "botspawnmobs",
      "nametagcolour",
      "tags",
      "voicelines",
      "voicelinedistance",
      "voicelinevolume",
      "silent",
      "botsimulationdistance",
      "botadvancements",
      "botlocatorbar",
      "lagminimizer",
      "botping",
      "doblockexplosion",
      "gamelogs",
      "stats"
   );

   private SettingCategories() {
   }

   public static String section(String category) {
      return "Techniques".equals(category) ? "TECHNIQUES" : "SETTINGS";
   }

   public static String blurb(String category) {
      return switch (category) {
         case "Combat" -> "Reach, targeting, weapons and the chance knobs";
         case "Techniques" -> "Every spear, mace, elytra and pearl technique";
         case "Survival" -> "Healing, escapes, shields, armour and loot";
         case "Movement" -> "Pathing, bridging, jumping and wandering";
         default -> "Spawning, nametags, voice lines and performance";
      };
   }

   public static String of(String key) {
      if (COMBAT_KEYS.contains(key)) {
         return "Combat";
      } else if (SURVIVAL_KEYS.contains(key)) {
         return "Survival";
      } else if (MOVEMENT_KEYS.contains(key)) {
         return "Movement";
      } else if (SERVER_KEYS.contains(key)) {
         return "Server";
      } else {
         return SettingsCli.techniqueCategory(key) != null ? "Techniques" : "Server";
      }
   }
}
