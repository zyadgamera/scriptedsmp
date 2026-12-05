package vexbot.util;

import java.util.function.Predicate;
import net.minecraft.class_1268;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1937;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_3222;
import net.minecraft.class_3489;
import net.minecraft.class_3965;
import vexbot.bot.InventoryWatcher;
import vexbot.compat.McCompat;
import vexbot.stats.Stats;

public final class WebPlacer {
   private WebPlacer() {
   }

   public static int equipWeb(class_3222 bot) {
      class_1661 inv = bot.method_31548();

      for (int i = 0; i < 9; i++) {
         if (inv.method_5438(i).method_31574(class_1802.field_8786)) {
            return i;
         }
      }

      for (int ix = 9; ix < 36; ix++) {
         if (inv.method_5438(ix).method_31574(class_1802.field_8786)) {
            return InventoryUtils.moveToHotbarSafe(inv, ix);
         }
      }

      return -1;
   }

   public static boolean hasWeb(class_3222 bot) {
      return InventoryWatcher.find(bot, class_1802.field_8786) >= 0;
   }

   public static boolean open(class_1937 level, class_2338 pos) {
      class_2680 s = level.method_8320(pos);
      return s.method_26215() || s.method_45474() && s.method_26227().method_15769();
   }

   public static boolean placeAt(class_3222 bot, class_2338 pos) {
      class_1937 level = bot.method_51469();
      class_1799 web = bot.method_6047();
      if (web.method_31574(class_1802.field_8786) && open(level, pos)) {
         lookAt(bot, pos);
         class_243 hitVec = class_243.method_24953(pos);
         class_3965 hit = new class_3965(hitVec, class_2350.field_11036, pos, false);
         bot.field_13974.method_14262(bot, level, web, class_1268.field_5808, hit);
         McCompat.swing(bot, class_1268.field_5808);
         boolean placed = level.method_8320(pos).method_27852(class_2246.field_10343);
         if (placed) {
            Stats.inc("webs_placed");
         }

         return placed;
      } else {
         return false;
      }
   }

   public static void lookAt(class_3222 bot, class_2338 pos) {
      double dx = pos.method_10263() + 0.5 - bot.method_23317();
      double dy = pos.method_10264() + 0.5 - bot.method_23320();
      double dz = pos.method_10260() + 0.5 - bot.method_23321();
      double horiz = Math.sqrt(dx * dx + dz * dz);
      float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
      float pitch = (float)(-Math.toDegrees(Math.atan2(dy, horiz)));
      bot.method_36456(yaw);
      bot.method_36457(pitch);
      bot.field_6241 = yaw;
   }

   public static int equipWebCutter(class_3222 bot) {
      class_1661 inv = bot.method_31548();
      int slot = findIn(bot, s -> s.method_31574(class_1802.field_8868));
      if (slot < 0) {
         slot = findIn(bot, s -> s.method_31573(class_3489.field_42611));
      }

      if (slot < 0) {
         return -1;
      } else {
         slot = slot >= 9 ? InventoryUtils.moveToHotbarSafe(inv, slot) : slot;
         InventoryUtils.select(inv, slot);
         return slot;
      }
   }

   public static boolean hasShears(class_3222 bot) {
      return findIn(bot, s -> s.method_31574(class_1802.field_8868)) >= 0;
   }

   private static int findIn(class_3222 bot, Predicate<class_1799> match) {
      class_1661 inv = bot.method_31548();

      for (int i = 0; i < 9; i++) {
         if (match.test(inv.method_5438(i))) {
            return i;
         }
      }

      for (int ix = 9; ix < 36; ix++) {
         if (match.test(inv.method_5438(ix))) {
            return ix;
         }
      }

      return -1;
   }
}
