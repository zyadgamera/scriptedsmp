package vexbot.util;

import com.mojang.datafixers.util.Pair;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.class_1304;
import net.minecraft.class_1799;
import net.minecraft.class_2744;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;

public final class HeldShow {
   private static final Map<class_3222, HeldShow.Shown> ACTIVE = new WeakHashMap<>();

   private HeldShow() {
   }

   public static void show(class_3222 bot, class_1799 item, int ticks) {
      if (!item.method_7960()) {
         class_3218 s = bot.method_51469();
         if (s instanceof class_3218) {
            HeldShow.Shown sx = ACTIVE.computeIfAbsent(bot, k -> new HeldShow.Shown());
            sx.shown = item.method_7972();
            sx.real = bot.method_6047();
            sx.until = s.method_8503().method_3780() + ticks;
            send(bot, sx.shown);
            return;
         }
      }
   }

   public static void tick(MinecraftServer server) {
      if (!ACTIVE.isEmpty()) {
         long now = server.method_3780();
         Iterator<Entry<class_3222, HeldShow.Shown>> it = ACTIVE.entrySet().iterator();

         while (it.hasNext()) {
            Entry<class_3222, HeldShow.Shown> e = it.next();
            class_3222 bot = e.getKey();
            HeldShow.Shown s = e.getValue();
            if (!bot.method_31481() && bot.method_5805()) {
               if (now < s.until && bot.method_6047() == s.real) {
                  send(bot, s.shown);
               } else {
                  send(bot, bot.method_6047());
                  it.remove();
               }
            } else {
               it.remove();
            }
         }
      }
   }

   private static void send(class_3222 bot, class_1799 stack) {
      class_3218 var3 = bot.method_51469();
      if (var3 instanceof class_3218) {
         var3.method_14178().method_18754(bot, new class_2744(bot.method_5628(), List.of(Pair.of(class_1304.field_6173, stack.method_7972()))));
      }
   }

   private static final class Shown {
      class_1799 shown;
      class_1799 real;
      long until;
   }
}
