package vexbot.bot.ai;

import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.class_1268;
import net.minecraft.class_1269;
import net.minecraft.class_1293;
import net.minecraft.class_1294;
import net.minecraft.class_1304;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1844;
import net.minecraft.class_243;
import net.minecraft.class_3222;
import net.minecraft.class_9334;
import net.minecraft.server.MinecraftServer;
import vexbot.bot.BotManager;
import vexbot.compat.McCompat;
import vexbot.team.TeamManager;
import vexbot.util.InventoryUtils;

public final class BotHide {
   private static final double REVEAL_RANGE = 8.0;
   private static final double VIEW_COS = 0.5;
   private static final int DRINK_TIMEOUT = 60;
   private static final class_1304[] STRIP_ORDER = new class_1304[]{
      class_1304.field_6171, class_1304.field_6173, class_1304.field_6174, class_1304.field_6169, class_1304.field_6172, class_1304.field_6166
   };
   private static final Map<String, BotHide.State> HIDING = new ConcurrentHashMap<>();

   private BotHide() {
   }

   private static String key(String botName) {
      return botName.toLowerCase(Locale.ROOT);
   }

   public static boolean isHiding(String botName) {
      return !HIDING.isEmpty() && HIDING.containsKey(key(botName));
   }

   public static boolean start(class_3222 bot) {
      BotHide.State s = new BotHide.State(bot.method_5628());
      if (bot.method_6059(class_1294.field_5905)) {
         s.stripStep = 0;
      } else if (!drink(bot, s)) {
         s.crouch = true;
      }

      HIDING.put(key(bot.method_5820()), s);
      if (s.crouch) {
         bot.method_5660(true);
      }

      return !s.crouch;
   }

   public static boolean stop(class_3222 bot) {
      BotHide.State s = HIDING.remove(key(bot.method_5820()));
      if (s == null) {
         return false;
      } else {
         if (s.crouch) {
            bot.method_5660(false);
         }

         restoreHand(bot, class_1304.field_6171, s.stowedOff);
         restoreHand(bot, class_1304.field_6173, s.stowedMain);
         s.stowedOff = class_1799.field_8037;
         s.stowedMain = class_1799.field_8037;
         InvisibleSuitUp.comeOut(bot);
         return true;
      }
   }

   public static void tick(class_3222 bot, String botName) {
      if (!HIDING.isEmpty()) {
         BotHide.State s = HIDING.get(key(botName));
         if (s != null) {
            if (s.entityId == bot.method_5628() && bot.method_5805()) {
               if (bot.field_6235 <= 0 && BotManager.getAttackTarget(botName) == null && (bot.field_6012 % 5 != 0 || !seenByEnemy(bot, botName))) {
                  if (!s.drinking) {
                     if (!s.crouch && !bot.method_6059(class_1294.field_5905) && !drink(bot, s)) {
                        s.crouch = true;
                     }

                     if (s.crouch) {
                        bot.method_5660(true);
                     }
                  } else {
                     if (bot.method_6059(class_1294.field_5905)) {
                        s.drinking = false;
                        s.stripStep = 0;
                     } else if (++s.drinkTicks > 60 || !s.thrown && !bot.method_6115()) {
                        s.drinking = false;
                        s.crouch = true;
                     }
                  }
               } else {
                  stop(bot);
               }
            } else {
               HIDING.remove(key(botName));
            }
         }
      }
   }

   public static boolean drinking(String botName) {
      if (HIDING.isEmpty()) {
         return false;
      } else {
         BotHide.State s = HIDING.get(key(botName));
         return s != null && s.drinking;
      }
   }

   public static boolean hidingInvisible(class_3222 bot) {
      if (!HIDING.isEmpty() && bot != null) {
         BotHide.State s = HIDING.get(key(bot.method_5820()));
         return s != null && !s.crouch && s.entityId == bot.method_5628();
      } else {
         return false;
      }
   }

   public static boolean crouching(String botName) {
      if (HIDING.isEmpty()) {
         return false;
      } else {
         BotHide.State s = HIDING.get(key(botName));
         return s != null && s.crouch;
      }
   }

   private static boolean seenByEnemy(class_3222 bot, String botName) {
      vexbot.EffectiveSettings es = vexbot.EffectiveSettings.of(botName);
      boolean teamed = TeamManager.getTeamForBot(botName) != null;
      class_243 eye = bot.method_33571();

      for (class_3222 p : bot.method_51469().method_8503().method_3760().method_14571()) {
         if (p != bot
            && p.method_51469() == bot.method_51469()
            && p.method_5805()
            && !p.method_7325()
            && (!es.ignoreCreative() || !p.method_68878())
            && !(p.method_5858(bot) > 64.0)
            && (!teamed || !TeamManager.isAlliedWithBot(botName, p.method_5820()))
            && (!McCompat.tags(p).contains("vexbot") || es.targetBots() || teamed)) {
            class_243 to = eye.method_1020(p.method_33571()).method_1029();
            if (!(p.method_5828(1.0F).method_1026(to) < 0.5) && p.method_6057(bot)) {
               return true;
            }
         }
      }

      return false;
   }

   private static boolean drink(class_3222 bot, BotHide.State s) {
      class_1661 inv = bot.method_31548();
      int slot = -1;
      int thrown = -1;

      for (int i = 0; i < 36 && slot < 0; i++) {
         class_1799 st = inv.method_5438(i);
         if (isInvisibilityPotion(st)) {
            if (st.method_31574(class_1802.field_8574)) {
               slot = i;
            } else if (thrown < 0) {
               thrown = i;
            }
         }
      }

      boolean splash = slot < 0;
      if (splash) {
         slot = thrown;
      }

      if (slot >= 0 && !bot.method_6115()) {
         slot = InventoryUtils.moveToHotbarSafe(inv, slot);
         if (slot < 0) {
            return false;
         } else {
            InventoryUtils.select(inv, slot);
            if (splash) {
               bot.method_36457(90.0F);
               class_1269 result = bot.field_13974.method_14256(bot, bot.method_51469(), inv.method_5438(slot), class_1268.field_5808);
               if (!result.method_23665()) {
                  return false;
               }

               McCompat.swing(bot, class_1268.field_5808);
            } else {
               bot.method_6019(class_1268.field_5808);
            }

            s.drinking = true;
            s.thrown = splash;
            s.drinkTicks = 0;
            return true;
         }
      } else {
         return false;
      }
   }

   private static boolean isInvisibilityPotion(class_1799 stack) {
      if (!stack.method_31574(class_1802.field_8574) && !stack.method_31574(class_1802.field_8436) && !stack.method_31574(class_1802.field_8150)) {
         return false;
      } else {
         class_1844 contents = (class_1844)stack.method_58694(class_9334.field_49651);
         if (contents == null) {
            return false;
         } else {
            for (class_1293 e : contents.method_57397()) {
               if (e.method_5579().equals(class_1294.field_5905)) {
                  return true;
               }
            }

            return false;
         }
      }
   }

   private static void stepStrip(class_3222 bot, BotHide.State s) {
      if (s.stripStep >= 0) {
         if (s.stripTimer-- <= 0) {
            while (s.stripStep < STRIP_ORDER.length) {
               class_1304 slot = STRIP_ORDER[s.stripStep++];
               class_1799 worn = bot.method_6118(slot);
               if (!worn.method_7960()) {
                  int free = freeSlot(bot);
                  if (free < 0) {
                     s.stripStep = -1;
                     return;
                  }

                  if (slot == class_1304.field_6171) {
                     s.stowedOff = worn.method_7972();
                  }

                  if (slot == class_1304.field_6173) {
                     s.stowedMain = worn.method_7972();
                  }

                  bot.method_31548().method_5447(free, worn.method_7972());
                  bot.method_5673(slot, class_1799.field_8037);
                  s.stripTimer = 4 + ThreadLocalRandom.current().nextInt(4);
                  return;
               }
            }

            s.stripStep = -1;
         }
      }
   }

   private static int freeSlot(class_3222 bot) {
      class_1661 inv = bot.method_31548();

      for (int i = 35; i >= 0; i--) {
         if (inv.method_5438(i).method_7960()) {
            return i;
         }
      }

      return -1;
   }

   private static void restoreHand(class_3222 bot, class_1304 slot, class_1799 stowed) {
      if (stowed != null && !stowed.method_7960()) {
         if (bot.method_6118(slot).method_7960()) {
            class_1661 inv = bot.method_31548();

            for (int i = 0; i < 36; i++) {
               if (class_1799.method_31577(inv.method_5438(i), stowed)) {
                  bot.method_5673(slot, inv.method_5438(i).method_7972());
                  inv.method_5447(i, class_1799.field_8037);
                  return;
               }
            }
         }
      }
   }

   public static void serverTick(MinecraftServer server) {
      if (!HIDING.isEmpty()) {
         for (Entry<String, BotHide.State> e : HIDING.entrySet()) {
            BotHide.State s = e.getValue();
            class_3222 bot = BotManager.resolveTrackedBotPlayer(server, e.getKey());
            if (bot != null && bot.method_5628() == s.entityId && bot.method_5805()) {
               if (s.crouch) {
                  bot.method_5660(true);
               }

               stepStrip(bot, s);
            }
         }
      }
   }

   private static final class State {
      final int entityId;
      boolean drinking;
      boolean thrown;
      int drinkTicks;
      boolean crouch;
      int stripStep = -1;
      int stripTimer;
      class_1799 stowedMain = class_1799.field_8037;
      class_1799 stowedOff = class_1799.field_8037;

      State(int entityId) {
         this.entityId = entityId;
      }
   }
}
