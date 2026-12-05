package vexbot.team;

import net.minecraft.class_1304;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_3222;
import vexbot.bot.ai.ArmorEvaluator;
import vexbot.bot.ai.ItemEvaluator;

public final class BotCombatScoring {
   private static final class_1304[] ARMOR = new class_1304[]{class_1304.field_6169, class_1304.field_6174, class_1304.field_6172, class_1304.field_6166};

   private BotCombatScoring() {
   }

   public static double score(class_3222 bot) {
      if (bot == null) {
         return 0.0;
      } else {
         double total = 0.0;

         for (class_1304 slot : ARMOR) {
            total += ArmorEvaluator.score(bot.method_6118(slot));
         }

         total += ItemEvaluator.scoreWeapon(bot.method_6047());
         class_1799 off = bot.method_6079();
         if (off.method_31574(class_1802.field_8255)) {
            total += ItemEvaluator.scoreShield(off);
         } else {
            total += ItemEvaluator.scoreWeapon(off);
         }

         class_1661 inv = bot.method_31548();

         for (int i = 0; i < inv.method_5439(); i++) {
            class_1799 stack = inv.method_5438(i);
            if (!stack.method_7960()) {
               if (stack.method_31574(class_1802.field_8288)) {
                  total += 6.0;
               } else if (stack.method_31574(class_1802.field_8367)) {
                  total += 4.0;
               } else if (stack.method_31574(class_1802.field_8463)) {
                  total++;
               } else if (stack.method_31574(class_1802.field_49814)) {
                  total += 12.0;
               } else if (stack.method_31574(class_1802.field_8833)) {
                  total += 5.0;
               }
            }
         }

         return total;
      }
   }
}
