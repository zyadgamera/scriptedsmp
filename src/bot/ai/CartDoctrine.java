package vexbot.bot.ai;

import net.minecraft.class_1309;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_3222;

public final class CartDoctrine {
   public static final float EXCHANGE_EXIT_HP = 14.0F;
   public static final float ENTER_EXCHANGE_HP = 18.0F;
   private static final float GAP_WORTH_CARTING = 4.0F;
   private static final float FINISH_HP = 8.0F;
   private static final double MELEE_RANGE = 3.6;

   private CartDoctrine() {
   }

   public static boolean isGuideDoctrine(String botName) {
      return vexbot.EffectiveSettings.of(botName).cartDoctrine() == vexbot.BotSettings.CartDoctrine.GUIDE;
   }

   public static CartDoctrine.Reason shouldCart(class_3222 bot, class_1309 target, double dist, int sinceTargetPearled, int sinceTargetCartMiss) {
      if (target == null || !target.method_5805()) {
         return CartDoctrine.Reason.NONE;
      } else if (!isGuideDoctrine(bot.method_5820())) {
         return CartDoctrine.Reason.RELENTLESS;
      } else {
         float myHp = bot.method_6032() + bot.method_6067();
         float theirHp = target.method_6032() + target.method_6067();
         if (theirHp <= 8.0F) {
            return CartDoctrine.Reason.FINISH;
         } else if (sinceTargetPearled <= 40) {
            return CartDoctrine.Reason.PUNISH_PEARL;
         } else if (sinceTargetCartMiss <= 30) {
            return CartDoctrine.Reason.PUNISH_MISS;
         } else if (myHp < 18.0F && myHp <= theirHp) {
            return CartDoctrine.Reason.NONE;
         } else if (dist <= 3.6 && myHp - theirHp < 4.0F) {
            return CartDoctrine.Reason.NONE;
         } else {
            return myHp + 4.0F >= theirHp ? CartDoctrine.Reason.OPEN_GAP : CartDoctrine.Reason.NONE;
         }
      }
   }

   public static boolean selfDamageOk(class_3222 bot, class_1309 target, CartDoctrine.Reason why) {
      float myHp = bot.method_6032() + bot.method_6067();
      return why == CartDoctrine.Reason.FINISH && hasTotem(bot) ? myHp >= 6.0F : myHp >= 12.0F;
   }

   public static double selfMinDistance(class_3222 bot) {
      float myHp = bot.method_6032() + bot.method_6067();
      if (myHp >= 18.0F) {
         return 3.0;
      } else {
         return myHp >= 12.0F ? 4.0 : 5.0;
      }
   }

   public static double selfMinDistance(class_3222 bot, CartDoctrine.Reason why) {
      double d = selfMinDistance(bot);
      return why == CartDoctrine.Reason.FINISH ? Math.min(4.25, d) : d;
   }

   public static boolean isFinishWindow(class_3222 bot, class_1309 target) {
      return target != null && target.method_5805() ? target.method_6032() + target.method_6067() <= 8.0F && hasTotem(bot) : false;
   }

   private static boolean hasTotem(class_3222 bot) {
      class_1799 off = bot.method_6079();
      return off != null && off.method_31574(class_1802.field_8288);
   }

   public static enum Reason {
      FINISH,
      OPEN_GAP,
      PUNISH_PEARL,
      PUNISH_MISS,
      RELENTLESS,
      NONE;
   }
}
