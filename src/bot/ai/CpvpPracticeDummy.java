package vexbot.bot.ai;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.class_1304;
import net.minecraft.class_1661;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1887;
import net.minecraft.class_1893;
import net.minecraft.class_243;
import net.minecraft.class_3222;
import net.minecraft.class_3902;
import net.minecraft.class_7924;
import net.minecraft.class_9334;
import net.minecraft.class_6880.class_6883;

public final class CpvpPracticeDummy {
   private static final Map<String, double[]> SPOT = new ConcurrentHashMap<>();

   private CpvpPracticeDummy() {
   }

   public static void forget(String name) {
      SPOT.remove(name.toLowerCase(Locale.ROOT));
   }

   public static void tick(class_3222 bot) {
      double[] spot = SPOT.computeIfAbsent(bot.method_5820().toLowerCase(Locale.ROOT), k -> new double[]{bot.method_23317(), bot.method_23321()});
      class_243 dm = bot.method_18798();
      if (dm.field_1352 != 0.0 || dm.field_1350 != 0.0) {
         bot.method_18800(0.0, Math.min(0.0, dm.field_1351), 0.0);
      }

      if (Math.abs(bot.method_23317() - spot[0]) > 0.01 || Math.abs(bot.method_23321() - spot[1]) > 0.01) {
         bot.method_5808(spot[0], bot.method_23318(), spot[1], bot.method_36454(), bot.method_36455());
      }

      bot.method_5728(false);
      if (bot.method_6115()) {
         bot.method_6021();
      }

      class_1661 inv = bot.method_31548();
      if (!inv.method_5438(40).method_31574(class_1802.field_8288)) {
         inv.method_5447(40, new class_1799(class_1802.field_8288));
      }

      if (!bot.method_6047().method_31574(class_1802.field_8288)) {
         inv.method_5447(inv.method_67532(), new class_1799(class_1802.field_8288));
      }

      armour(bot, class_1304.field_6169, class_1802.field_22027);
      armour(bot, class_1304.field_6174, class_1802.field_22028);
      armour(bot, class_1304.field_6172, class_1802.field_22029);
      armour(bot, class_1304.field_6166, class_1802.field_22030);
      bot.method_7344().method_7580(20);
   }

   private static void armour(class_3222 bot, class_1304 slot, class_1792 item) {
      if (bot.method_6118(slot).method_7960()) {
         class_1799 piece = new class_1799(item);
         piece.method_57379(class_9334.field_49630, class_3902.field_17274);
         class_6883<class_1887> prot = bot.method_51469().method_30349().method_30530(class_7924.field_41265).method_46747(class_1893.field_9111);
         piece.method_7978(prot, 4);
         bot.method_5673(slot, piece);
      }
   }
}
