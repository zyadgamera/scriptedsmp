package vexbot.bot.ai;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.class_3222;

final class ElytraSkill {
   private static final double[] SKIP_LAUNCH = new double[]{0.5, 0.32, 0.25, 0.08, 0.0};
   private static final int[] HESITATE_TICKS = new int[]{70, 55, 45, 30, 0};
   private static final double[] STEER = new double[]{0.35, 0.55, 0.65, 0.85, 1.0};
   private static final double[] DIVE_ERROR = new double[]{1.9, 1.35, 1.0, 0.45, 0.0};
   private static final double[] WHIFF = new double[]{0.28, 0.17, 0.12, 0.04, 0.0};
   private static final double[] CHAIN_CONTINUE = new double[]{0.25, 0.45, 0.6, 0.85, 1.0};

   private ElytraSkill() {
   }

   static int level(class_3222 bot) {
      int lvl = vexbot.EffectiveSettings.of(bot.method_5820()).difficultyParams().elytraMaceLevel;
      return Math.max(1, Math.min(5, lvl));
   }

   private static double roll() {
      return ThreadLocalRandom.current().nextDouble();
   }

   static boolean skipLaunch(class_3222 bot) {
      return roll() < SKIP_LAUNCH[level(bot) - 1];
   }

   static int hesitateTicks(class_3222 bot) {
      return HESITATE_TICKS[level(bot) - 1];
   }

   static double steer(class_3222 bot) {
      return STEER[level(bot) - 1];
   }

   static double[] diveOffset(class_3222 bot) {
      double max = DIVE_ERROR[level(bot) - 1];
      if (max <= 0.0) {
         return new double[]{0.0, 0.0};
      } else {
         double a = roll() * Math.PI * 2.0;
         double r = max * (0.4 + 0.6 * roll());
         return new double[]{Math.cos(a) * r, Math.sin(a) * r};
      }
   }

   static boolean whiff(class_3222 bot) {
      return roll() < WHIFF[level(bot) - 1];
   }

   static boolean continueChain(class_3222 bot) {
      return roll() < CHAIN_CONTINUE[level(bot) - 1];
   }
}
