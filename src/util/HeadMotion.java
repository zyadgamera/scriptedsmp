package vexbot.util;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.class_1802;
import net.minecraft.class_3222;
import vexbot.compat.McCompat;

public final class HeadMotion {
   private static final float YAW_EASE = 0.5F;
   private static final float YAW_MAX = 50.0F;
   private static final float PITCH_EASE = 0.45F;
   private static final float PITCH_MAX = 35.0F;
   private static final float SNAP = 0.8F;
   private static final Map<class_3222, HeadMotion.State> STATES = new WeakHashMap<>();

   private HeadMotion() {
   }

   public static void restore(class_3222 bot) {
      HeadMotion.State s = STATES.get(bot);
      if (s != null) {
         if (bot.method_5791() == s.shownYaw) {
            bot.method_5847(s.aiYaw);
         }

         if (s.pitchShown && bot.method_36455() == s.shownPitch) {
            bot.method_36457(s.aiPitch);
         }
      }
   }

   public static void present(class_3222 bot) {
      HeadMotion.State s = STATES.get(bot);
      float aiYaw = bot.method_5791();
      float aiPitch = bot.method_36455();
      if (s == null) {
         s = new HeadMotion.State();
         s.shownYaw = aiYaw;
         s.shownPitch = aiPitch;
         STATES.put(bot, s);
      }

      s.aiYaw = aiYaw;
      s.aiPitch = aiPitch;
      if (!acting(bot) && !maceDrop(bot)) {
         float d = BotMath.wrapDegrees(aiYaw - s.shownYaw);
         s.shownYaw = Math.abs(d) < 0.8F ? aiYaw : BotMath.wrapDegrees(s.shownYaw + clampStep(d * 0.5F, 50.0F, d));
         bot.method_5847(s.shownYaw);
         if (pitchSteers(bot)) {
            s.shownPitch = aiPitch;
            s.pitchShown = false;
         } else {
            float dp = aiPitch - s.shownPitch;
            s.shownPitch = Math.abs(dp) < 0.8F ? aiPitch : s.shownPitch + clampStep(dp * 0.45F, 35.0F, dp);
            bot.method_36457(s.shownPitch);
            s.pitchShown = true;
         }
      } else {
         s.shownYaw = aiYaw;
         s.shownPitch = aiPitch;
         s.pitchShown = false;
         bot.method_5847(aiYaw);
      }
   }

   public static void withAim(class_3222 bot, Runnable r) {
      HeadMotion.State s = STATES.get(bot);
      if (s == null) {
         r.run();
      } else {
         boolean yaw = bot.method_5791() == s.shownYaw;
         boolean pitch = s.pitchShown && bot.method_36455() == s.shownPitch;
         if (yaw) {
            bot.method_5847(s.aiYaw);
         }

         if (pitch) {
            bot.method_36457(s.aiPitch);
         }

         try {
            r.run();
         } finally {
            if (yaw && bot.method_5791() == s.aiYaw) {
               bot.method_5847(s.shownYaw);
            }

            if (pitch && bot.method_36455() == s.aiPitch) {
               bot.method_36457(s.shownPitch);
            }
         }
      }
   }

   private static float clampStep(float step, float max, float left) {
      float mag = Math.max(1.0F, Math.min(max, Math.abs(step)));
      return Math.copySign(Math.min(mag, Math.abs(left)), left);
   }

   private static boolean acting(class_3222 bot) {
      return McCompat.justSwung(bot) || bot.method_6115();
   }

   private static boolean maceDrop(class_3222 bot) {
      return bot.field_6017 > 1.5 && !bot.method_24828() && !bot.method_6128() && bot.method_6047().method_31574(class_1802.field_49814);
   }

   private static boolean pitchSteers(class_3222 bot) {
      return bot.method_6128() || bot.method_5681() || bot.method_6123() || bot.method_6115() || bot.method_5765() || bot.method_5799();
   }

   private static final class State {
      float aiYaw;
      float aiPitch;
      float shownYaw;
      float shownPitch;
      boolean pitchShown;
   }
}
