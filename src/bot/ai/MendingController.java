package vexbot.bot.ai;

import net.minecraft.class_1268;
import net.minecraft.class_1304;
import net.minecraft.class_1309;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.bot.InventoryWatcher;
import vexbot.compat.McCompat;
import vexbot.util.BotCommands;
import vexbot.util.EnchantmentUtils;
import vexbot.util.InventoryUtils;
import vexbot.util.LedgeGuard;

public final class MendingController {
   private static final float LOW_DURABILITY_FRACTION = 0.15F;
   private static final float REPAIRED_FRACTION = 0.9F;
   private static final float CRITICAL_FRACTION = 0.08F;
   private static final float THROW_PITCH = 78.0F;
   private static final float THROW_PITCH_STATIONARY = 90.0F;
   private static final int SAFE_WALK_DROP = 2;
   private static final int WINDUP_TICKS = 3;
   private static final int THROW_INTERVAL = 2;
   private int throwCooldown = 0;
   private static final class_1304[] ARMOR_SLOTS = new class_1304[]{class_1304.field_6169, class_1304.field_6174, class_1304.field_6172, class_1304.field_6166};
   private final class_3222 bot;
   private final MinecraftServer server;
   private final String botName;
   private boolean isMending = false;

   public MendingController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
      this.botName = bot.method_5820();
   }

   public boolean tick(class_1309 threat) {
      if (!this.needsMending()) {
         this.stopMending();
         return false;
      } else {
         int slot = this.findBottleSlot();
         if (slot < 0) {
            this.stopMending();
            return false;
         } else {
            boolean entering = !this.isMending;
            this.isMending = true;
            class_1661 inv = this.bot.method_31548();
            slot = InventoryUtils.moveToHotbarSafe(inv, slot);
            InventoryUtils.select(inv, slot);
            if (threat != null && threat.method_5805()) {
               double ax = this.bot.method_23317() - threat.method_23317();
               double az = this.bot.method_23321() - threat.method_23321();
               if (ax * ax + az * az > 1.0E-4) {
                  this.bot.method_36456((float)Math.toDegrees(Math.atan2(-ax, az)));
               }
            }

            double lookX = -Math.sin(Math.toRadians(this.bot.method_36454()));
            double lookZ = Math.cos(Math.toRadians(this.bot.method_36454()));
            boolean canAdvance = !LedgeGuard.wouldFallDangerously(this.bot, lookX, lookZ, 2);
            this.bot.method_5660(false);
            this.bot.method_36457(canAdvance ? 78.0F : 90.0F);
            this.bot.field_6241 = this.bot.method_36454();
            if (canAdvance) {
               BotCommands.moveForward(this.server, this.botName);
               BotCommands.setSprinting(this.server, this.botName, false);
            } else {
               BotCommands.stopMoving(this.server, this.botName);
            }

            if (entering) {
               this.throwCooldown = 3;
            }

            if (this.throwCooldown > 0) {
               this.throwCooldown--;
               return true;
            } else {
               if (inv.method_5438(slot).method_31574(class_1802.field_8287)) {
                  McCompat.swing(this.bot, class_1268.field_5808);
                  this.bot.field_13974.method_14256(this.bot, this.bot.method_51469(), inv.method_5438(slot), class_1268.field_5808);
               }

               this.throwCooldown = 2;
               return true;
            }
         }
      }
   }

   public boolean isMending() {
      return this.isMending;
   }

   public void abortMending() {
      this.stopMending();
   }

   private void stopMending() {
      if (this.isMending) {
         this.bot.method_5660(false);
         BotCommands.stopMoving(this.server, this.botName);
      }

      this.isMending = false;
      this.throwCooldown = 0;
   }

   public boolean hasCriticalPiece() {
      for (class_1304 armorSlot : ARMOR_SLOTS) {
         class_1799 piece = this.bot.method_6118(armorSlot);
         if (!piece.method_7960()) {
            int maxDamage = piece.method_7936();
            if (maxDamage > 0) {
               int remaining = maxDamage - piece.method_7919();
               if (!((float)remaining / maxDamage > 0.08F) && EnchantmentUtils.hasEnchantAtLeast(piece, "mending", 1)) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   public boolean wantsToMend() {
      return this.findBottleSlot() >= 0 && this.needsMending();
   }

   private boolean needsMending() {
      float threshold = this.isMending ? 0.9F : 0.15F;

      for (class_1304 armorSlot : ARMOR_SLOTS) {
         class_1799 piece = this.bot.method_6118(armorSlot);
         if (!piece.method_7960()) {
            int maxDamage = piece.method_7936();
            if (maxDamage > 0) {
               int remaining = maxDamage - piece.method_7919();
               if (!((float)remaining / maxDamage > threshold) && EnchantmentUtils.hasEnchantAtLeast(piece, "mending", 1)) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   private int findBottleSlot() {
      return InventoryWatcher.find(this.bot, class_1802.field_8287);
   }
}
