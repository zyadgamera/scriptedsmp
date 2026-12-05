package vexbot.util;

import net.minecraft.class_1268;
import net.minecraft.class_1309;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_243;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.compat.McCompat;

public final class SwapEngine {
   private static final double WC_SAFE_RADIUS = 8.0;
   private static final double WC_SAFE_COS = 0.866;

   private SwapEngine() {
   }

   public static void staleSwapAttack(class_3222 bot, int postSlot, class_1309 target) {
      InventoryUtils.select(bot.method_31548(), postSlot);
      bot.method_7324(target);
      McCompat.swing(bot, class_1268.field_5808);
   }

   public static void staleSwapAttackWindowed(class_3222 bot, int postSlot, class_1309 target) {
      MeleeWeaponGuard.allowStaleWindow(bot, 1);
      staleSwapAttack(bot, postSlot, target);
      MeleeWeaponGuard.clearStaleWindow(bot);
   }

   public static void syncedAttack(class_3222 bot, int slot, class_1309 target) {
      InventoryUtils.select(bot.method_31548(), slot);
      EquipmentSync.syncNow(bot);
      bot.method_7324(target);
      McCompat.swing(bot, class_1268.field_5808);
   }

   public static boolean fireWindCharge(class_3222 bot, int wcSlot, float pitch) {
      if (wcSlot >= 0 && wcSlot <= 8) {
         if (bot.method_7357().method_7904(new class_1799(class_1802.field_49098))) {
            return false;
         } else {
            InventoryUtils.select(bot.method_31548(), wcSlot);
            bot.method_36457(pitch);
            class_1799 wc = bot.method_6047();
            if (wc.method_31574(class_1802.field_49098)) {
               class_3218 e = bot.method_51469();
               if (e instanceof class_3218) {
                  class_3218 level = e;
                  if (aimedAtSomeone(bot)) {
                     return false;
                  }

                  try {
                     bot.field_13974.method_14256(bot, level, wc, class_1268.field_5808);
                     return true;
                  } catch (Exception var6) {
                     return false;
                  }
               }
            }

            return false;
         }
      } else {
         return false;
      }
   }

   private static boolean aimedAtSomeone(class_3222 bot) {
      class_243 eye = bot.method_33571();
      class_243 look = bot.method_5828(1.0F).method_1029();

      for (class_1309 e : bot.method_51469().method_18467(class_1309.class, bot.method_5829().method_1014(8.0))) {
         if (e != bot) {
            class_243 to = e.method_5829().method_1005().method_1020(eye);
            double d = to.method_1033();
            if (!(d < 0.1) && !(d > 8.0) && look.method_1026(to.method_1029()) >= 0.866) {
               return true;
            }
         }
      }

      return false;
   }

   public static boolean fireWindChargeSelf(class_3222 bot, int wcSlot, float pitch) {
      if (wcSlot >= 0 && wcSlot <= 8) {
         if (bot.method_7357().method_7904(new class_1799(class_1802.field_49098))) {
            return false;
         } else {
            InventoryUtils.select(bot.method_31548(), wcSlot);
            bot.method_36457(pitch);
            class_1799 wc = bot.method_6047();
            if (wc.method_31574(class_1802.field_49098)) {
               class_3218 e = bot.method_51469();
               if (e instanceof class_3218) {
                  class_3218 level = e;

                  try {
                     bot.field_13974.method_14256(bot, level, wc, class_1268.field_5808);
                     return true;
                  } catch (Exception var6) {
                     return false;
                  }
               }
            }

            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean fireWindChargeDown(class_3222 bot, int wcSlot) {
      return fireWindCharge(bot, wcSlot, 80.0F);
   }

   public static boolean fireWindChargeUp(class_3222 bot, int wcSlot) {
      return fireWindCharge(bot, wcSlot, -90.0F);
   }

   public static boolean throwPearl(class_3222 bot, int pearlSlot) {
      if (pearlSlot >= 0 && pearlSlot <= 8) {
         InventoryUtils.select(bot.method_31548(), pearlSlot);
         class_1799 p = bot.method_6047();
         if (p.method_31574(class_1802.field_8634)) {
            class_3218 e = bot.method_51469();
            if (e instanceof class_3218) {
               class_3218 level = e;

               try {
                  bot.field_13974.method_14256(bot, level, p, class_1268.field_5808);
                  return true;
               } catch (Exception var5) {
                  return false;
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static boolean sameTickJumpAndWc(MinecraftServer server, class_3222 bot, int wcSlot) {
      BotCommands.jumpOnce(server, bot.method_5820());
      return fireWindChargeDown(bot, wcSlot);
   }

   public static boolean crouchBoostFire(class_3222 bot, int wcSlot) {
      bot.method_5660(true);
      return fireWindChargeDown(bot, wcSlot);
   }

   public static void useDown(class_3222 bot, class_1268 hand) {
      bot.method_6019(hand);
   }

   public static void useUp(class_3222 bot) {
      bot.method_6021();
   }
}
