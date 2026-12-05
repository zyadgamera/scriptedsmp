package vexbot.bot.ai;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.class_1294;
import net.minecraft.class_1304;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_3222;
import vexbot.util.VexLog;

public final class InvisibleSuitUp {
   private static final class_1304[] ORDER = new class_1304[]{class_1304.field_6166, class_1304.field_6172, class_1304.field_6169, class_1304.field_6174};
   private static final Map<UUID, InvisibleSuitUp.State> STATES = new ConcurrentHashMap<>();

   private InvisibleSuitUp() {
   }

   public static boolean holdsArmour(class_3222 bot) {
      InvisibleSuitUp.State s = STATES.get(bot.method_5667());
      if (s != null && s.step >= 0) {
         return true;
      } else if (BotHide.hidingInvisible(bot)) {
         return true;
      } else if (!bot.method_6059(class_1294.field_5905)) {
         return false;
      } else {
         return s != null && s.released ? false : wearsNoArmour(bot);
      }
   }

   public static boolean callToArms(class_3222 bot) {
      return start(bot, false);
   }

   public static boolean comeOut(class_3222 bot) {
      return start(bot, true);
   }

   public static void tick(class_3222 bot) {
      UUID id = bot.method_5667();
      InvisibleSuitUp.State s = STATES.get(id);
      if (s != null && s.step < 0 && !bot.method_6059(class_1294.field_5905)) {
         STATES.remove(id);
      } else if (s != null && s.step >= 0) {
         if (s.timer-- <= 0) {
            while (s.step < ORDER.length) {
               class_1304 slot = ORDER[s.step++];
               if (equipBest(bot, slot)) {
                  s.timer = s.fast ? 2 : 4 + ThreadLocalRandom.current().nextInt(4);
                  return;
               }
            }

            s.step = -1;
            s.released = true;
         }
      } else {
         if (bot.field_6235 > 0 && holdsArmour(bot)) {
            start(bot, true);
         }
      }
   }

   private static boolean start(class_3222 bot, boolean fast) {
      if (holdsArmour(bot) && hasArmourToWear(bot)) {
         InvisibleSuitUp.State s = STATES.computeIfAbsent(bot.method_5667(), k -> new InvisibleSuitUp.State());
         if (s.step < 0) {
            s.step = 0;
            s.timer = fast ? 0 : 2 + ThreadLocalRandom.current().nextInt(6);
         }

         s.fast |= fast;
         return true;
      } else {
         return false;
      }
   }

   private static boolean wearsNoArmour(class_3222 bot) {
      for (class_1304 slot : ORDER) {
         if (!bot.method_6118(slot).method_7960()) {
            return false;
         }
      }

      return true;
   }

   private static boolean hasArmourToWear(class_3222 bot) {
      class_1661 inv = bot.method_31548();

      for (int i = 0; i < 36; i++) {
         if (ArmorEvaluator.isArmor(inv.method_5438(i))) {
            return true;
         }
      }

      return false;
   }

   private static boolean equipBest(class_3222 bot, class_1304 slot) {
      class_1661 inv = bot.method_31548();
      class_1799 worn = bot.method_6118(slot);
      int best = -1;
      double bestScore = ArmorEvaluator.score(worn);

      for (int i = 0; i < 36; i++) {
         class_1799 cand = inv.method_5438(i);
         if (ArmorEvaluator.isArmor(cand) && ArmorEvaluator.getSlot(cand) == slot) {
            double sc = ArmorEvaluator.score(cand);
            if (sc > bestScore) {
               bestScore = sc;
               best = i;
            }
         }
      }

      if (best < 0) {
         return false;
      } else {
         class_1799 piece = inv.method_5438(best).method_7972();
         inv.method_5447(best, worn.method_7960() ? class_1799.field_8037 : worn.method_7972());
         bot.method_5673(slot, piece);
         VexLog.detail(vexbot.VexBot.LOGGER, "[VexBot] '{}' suits up: {}", bot.method_5820(), piece.method_7964().getString());
         return true;
      }
   }

   private static final class State {
      int step = -1;
      int timer;
      boolean fast;
      boolean released;
   }
}
