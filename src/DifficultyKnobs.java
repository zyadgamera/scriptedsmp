package vexbot;

import java.util.List;
import java.util.Locale;
import java.util.function.ToDoubleFunction;

public final class DifficultyKnobs {
   public static final List<vexbot.DifficultyKnobs.Knob> ALL = List.of(
      new vexbot.DifficultyKnobs.Knob(
         "misschance", "Miss chance", "How often its aim lands off the head. Higher is sloppier.", "%", 5.0, 25.0, 0.0, 100.0, p -> p.missChance * 100.0
      ),
      new vexbot.DifficultyKnobs.Knob(
         "accuracy",
         "Technique accuracy",
         "How reliably it lands advanced techniques like crits and combos.",
         "%",
         5.0,
         25.0,
         0.0,
         100.0,
         p -> p.accuracy * 100.0
      ),
      new vexbot.DifficultyKnobs.Knob(
         "clutch", "Clutch accuracy", "How often a water-bucket clutch succeeds.", "%", 5.0, 25.0, 0.0, 100.0, p -> p.clutchAccuracy * 100.0
      ),
      new vexbot.DifficultyKnobs.Knob(
         "reaction",
         "Reaction time",
         "General reaction delay before it responds to what you do.",
         " ms",
         50.0,
         250.0,
         0.0,
         2000.0,
         p -> p.reactionMinTicks * 50.0
      ),
      new vexbot.DifficultyKnobs.Knob(
         "shielddisablespeed",
         "Shield-break reaction",
         "How long it takes to react and axe your shield.",
         " ms",
         50.0,
         250.0,
         0.0,
         3000.0,
         p -> p.shieldReactionMs
      ),
      new vexbot.DifficultyKnobs.Knob(
         "shieldcharge",
         "Shield-break charge",
         "Axe charge it waits for before swinging at your shield.",
         "%",
         5.0,
         25.0,
         0.0,
         100.0,
         p -> p.shieldDisableCharge * 100.0
      ),
      new vexbot.DifficultyKnobs.Knob("strafe", "Strafe width", "How wide it circles you while fighting.", "°", 5.0, 15.0, 0.0, 90.0, p -> p.strafeAngle),
      new vexbot.DifficultyKnobs.Knob(
         "crittiming",
         "Crit timing",
         "How close to perfect its critical-hit timing is. 100 is optimal.",
         "%",
         5.0,
         25.0,
         0.0,
         100.0,
         p -> (1.0 + p.critThreshold / 0.15) * 100.0
      ),
      new vexbot.DifficultyKnobs.Knob(
         "anchorspeed", "Anchor place interval", "Ticks between respawn-anchor placements.", " ticks", 1.0, 5.0, 1.0, 100.0, p -> p.anchorIntervalTicks
      ),
      new vexbot.DifficultyKnobs.Knob(
         "stunslam", "Stun-slam chance", "Chance to follow an axe shield-break with a mace smash.", "%", 5.0, 25.0, 0.0, 100.0, p -> p.stunSlamChance
      ),
      new vexbot.DifficultyKnobs.Knob(
         "potspeed", "Potion throw gap", "Seconds between splash-potion throws.", " s", 0.05, 0.5, 0.05, 5.0, p -> p.potIntervalSeconds
      ),
      new vexbot.DifficultyKnobs.Knob(
         "webdrainspeed",
         "Web-drain reaction",
         "Seconds before it scoops up the water you use to escape a web.",
         " s",
         0.1,
         0.5,
         0.0,
         5.0,
         p -> p.webDrainDelaySeconds
      ),
      new vexbot.DifficultyKnobs.Knob(
         "webescapespeed", "Web-escape delay", "Seconds before it starts escaping a web itself.", " s", 0.1, 0.5, 0.0, 5.0, p -> p.webEscapeDelaySeconds
      ),
      new vexbot.DifficultyKnobs.Knob(
         "reachflips", "Reach flips", "How often it gives up full reach. 0 means always full reach.", "", 1.0, 3.0, 0.0, 10.0, p -> p.reachFlips
      ),
      new vexbot.DifficultyKnobs.Knob(
         "cartskip", "Cart skip chance", "Share of cart opportunities it lets pass.", "%", 5.0, 25.0, 0.0, 100.0, p -> p.cartSkipChance
      ),
      new vexbot.DifficultyKnobs.Knob("cartspeed", "Cart cooldown", "Ticks between TNT minecarts.", " ticks", 1.0, 5.0, 1.0, 100.0, p -> p.cartCooldownTicks),
      new vexbot.DifficultyKnobs.Knob(
         "instacart",
         "Insta-cart share",
         "Share of flame-bow carts done as insta-carts; the rest are pre-rails or pre-carts.",
         "%",
         5.0,
         25.0,
         0.0,
         100.0,
         p -> p.instaCartChance
      ),
      new vexbot.DifficultyKnobs.Knob(
         "crystalspeed", "Crystal cooldown", "Ticks between end crystals.", " ticks", 1.0, 5.0, 0.0, 100.0, p -> p.crystalCooldownTicks
      ),
      new vexbot.DifficultyKnobs.Knob(
         "anchorgap", "Anchor cooldown", "Ticks between respawn anchors.", " ticks", 1.0, 5.0, 1.0, 100.0, p -> p.anchorCooldownTicks
      ),
      new vexbot.DifficultyKnobs.Knob(
         "elytramace", "Elytra-mace skill", "Elytra-mace level from 1 (easy) to 5 (full strength).", "", 1.0, 1.0, 1.0, 5.0, p -> p.elytraMaceLevel
      ),
      new vexbot.DifficultyKnobs.Knob(
         "crystalpvp",
         "Crystal PvP skill",
         "Crystal and anchor PvP level from 1 (easy) to 5 (full strength): seat choice, missed breaks, duds, hesitation.",
         "",
         1.0,
         1.0,
         1.0,
         5.0,
         p -> p.crystalPvpLevel
      )
   );

   private DifficultyKnobs() {
   }

   public static vexbot.DifficultyKnobs.Knob byId(String id) {
      if (id == null) {
         return null;
      } else {
         String k = id.toLowerCase(Locale.ROOT);

         for (vexbot.DifficultyKnobs.Knob kn : ALL) {
            if (kn.id.equals(k)) {
               return kn;
            }
         }
         return switch (k) {
            case "shieldreaction" -> byId("shielddisablespeed");
            case "webdrain" -> byId("webdrainspeed");
            case "webescape" -> byId("webescapespeed");
            case "elytramacelevel" -> byId("elytramace");
            case "crystal", "crystallevel", "crystalpvplevel", "cpvp" -> byId("crystalpvp");
            default -> null;
         };
      }
   }

   public static String apply(vexbot.DifficultyParams p, String knob, double v) {
      String var4 = knob.toLowerCase(Locale.ROOT);
      switch (var4) {
         case "misschance":
            p.missChance = clamp01(v / 100.0);
            return Math.round(v) + "% off-head";
         case "accuracy":
            p.accuracy = clamp01(v / 100.0);
            return Math.round(v) + "% advanced tech";
         case "clutch":
            p.clutchAccuracy = clamp01(v / 100.0);
            return Math.round(v) + "% water-bucket";
         case "reaction":
            int t = Math.max(0, (int)Math.round(v / 50.0));
            p.reactionMinTicks = t;
            p.reactionMaxTicks = t;
            return Math.round(v) + " ms (" + t + " ticks)";
         case "shielddisablespeed":
         case "shieldreaction":
            p.shieldReactionMs = Math.max(0, (int)Math.round(v));
            return p.shieldReactionMs + " ms to react + disable your shield";
         case "shieldcharge":
            p.shieldDisableCharge = clamp01(v / 100.0);
            return Math.round(v) + "% axe charge to pop shield";
         case "strafe":
            p.strafeAngle = Math.max(0.0, Math.min(90.0, v));
            return Math.round(p.strafeAngle) + "° strafe width";
         case "crittiming":
            double pct = Math.max(0.0, Math.min(100.0, v));
            p.critThreshold = -(1.0 - pct / 100.0) * 0.15;
            return Math.round(pct) + "% crit timing";
         case "anchorspeed":
            p.anchorIntervalTicks = Math.max(1, (int)Math.round(v));
            return p.anchorIntervalTicks + " ticks anchor interval";
         case "stunslam":
            p.stunSlamChance = Math.max(0, Math.min(100, (int)Math.round(v)));
            return p.stunSlamChance + "% stun-slam chance";
         case "potspeed":
            p.potIntervalSeconds = Math.max(0.05, Math.min(5.0, v));
            return p.potIntervalSeconds + " s between potion throws";
         case "webdrainspeed":
         case "webdrain":
            p.webDrainDelaySeconds = Math.max(0.0, Math.min(5.0, v));
            return p.webDrainDelaySeconds + " s to react + scoop escape water";
         case "webescapespeed":
         case "webescape":
            p.webEscapeDelaySeconds = Math.max(0.0, Math.min(5.0, v));
            return p.webEscapeDelaySeconds + " s to start escaping a web";
         case "reachflips":
            p.reachFlips = Math.max(0, Math.min(10, (int)Math.round(v)));
            return p.reachFlips + " reach flips (0 = always full reach)";
         case "cartskip":
            p.cartSkipChance = Math.max(0, Math.min(100, (int)Math.round(v)));
            return p.cartSkipChance + "% of carts skipped";
         case "cartspeed":
            p.cartCooldownTicks = Math.max(1, (int)Math.round(v));
            return p.cartCooldownTicks + " ticks between carts";
         case "instacart":
            p.instaCartChance = Math.max(0, Math.min(100, (int)Math.round(v)));
            return p.instaCartChance + "% of bow carts as insta-carts";
         case "crystalspeed":
            p.crystalCooldownTicks = Math.max(0, (int)Math.round(v));
            return p.crystalCooldownTicks + " ticks between crystals";
         case "anchorgap":
            p.anchorCooldownTicks = Math.max(1, (int)Math.round(v));
            return p.anchorCooldownTicks + " ticks between anchors";
         case "elytramace":
         case "elytramacelevel":
            p.elytraMaceLevel = Math.max(1, Math.min(5, (int)Math.round(v)));
            return "elytra-mace " + levelName(p.elytraMaceLevel) + " (" + p.elytraMaceLevel + "/5)" + (p.elytraMaceLevel == 5 ? " - full strength" : "");
         case "crystalpvp":
         case "crystal":
         case "crystallevel":
         case "crystalpvplevel":
         case "cpvp":
            p.crystalPvpLevel = Math.max(1, Math.min(5, (int)Math.round(v)));
            return "crystal PvP " + levelName(p.crystalPvpLevel) + " (" + p.crystalPvpLevel + "/5)" + (p.crystalPvpLevel == 5 ? " - full strength" : "");
         default:
            return null;
      }
   }

   public static String step(vexbot.DifficultyParams p, vexbot.DifficultyKnobs.Knob k, boolean up, boolean big) {
      double cur = k.get.applyAsDouble(p);
      double d = big ? k.bigStep : k.step;
      double next = Math.max(k.min, Math.min(k.max, cur + (up ? d : -d)));
      return apply(p, k.id, next);
   }

   public static String levelName(int lvl) {
      return switch (Math.max(1, Math.min(5, lvl))) {
         case 1 -> "easy";
         case 2 -> "medium";
         case 3 -> "hard";
         case 4 -> "expert";
         default -> "professional";
      };
   }

   private static double clamp01(double v) {
      return v < 0.0 ? 0.0 : (v > 1.0 ? 1.0 : v);
   }

   public record Knob(
      String id,
      String label,
      String description,
      String unit,
      double step,
      double bigStep,
      double min,
      double max,
      ToDoubleFunction<vexbot.DifficultyParams> get
   ) {
      public String shown(vexbot.DifficultyParams p) {
         double v = this.get.applyAsDouble(p);
         if (!this.id.equals("elytramace") && !this.id.equals("crystalpvp")) {
            boolean whole = this.step >= 1.0 && this.bigStep >= 1.0;
            return (whole ? String.valueOf(Math.round(v)) : String.format(Locale.ROOT, "%.2f", v)) + this.unit;
         } else {
            return vexbot.DifficultyKnobs.levelName((int)Math.round(v)) + " (" + Math.round(v) + "/5)";
         }
      }
   }
}
