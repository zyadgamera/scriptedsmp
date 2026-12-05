package vexbot.bot.ai;

import net.minecraft.class_1268;
import net.minecraft.class_1309;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.util.BotCommands;
import vexbot.util.EnchantmentUtils;
import vexbot.util.InventoryUtils;

public final class RiptideChaseController {
   private static final double START_DIST = 12.0;
   private static final double STOP_DIST = 7.0;
   private static final double MAX_DIST = 96.0;
   private static final int CHARGE_TICKS = 12;
   private static final int MAX_CHARGE = 30;
   private static final float LOFT = 12.0F;
   private static final int COOLDOWN_TICKS = 40;
   private final class_3222 bot;
   private final MinecraftServer server;
   private boolean active;
   private int chargeTicks;
   private int cooldown;
   private int prevSlot = -1;

   public RiptideChaseController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
   }

   public boolean isExecuting() {
      return this.active;
   }

   public boolean tick(class_1309 target, double dist) {
      if (this.cooldown > 0) {
         this.cooldown--;
      }

      if (!this.active) {
         if (this.cooldown > 0 || target == null || !target.method_5805()) {
            return false;
         }

         if (dist < 12.0 || dist > 96.0) {
            return false;
         }

         if (!vexbot.EffectiveSettings.of(this.bot.method_5820()).riptideChase()) {
            return false;
         }

         if (!TridentMaceController.mayRiptide(this.bot)) {
            return false;
         }

         if (dist <= 28.0 && TridentMaceController.hasComboInHotbar(this.bot)) {
            return false;
         }

         if (this.tridentSlot() < 0) {
            return false;
         }

         this.active = true;
         this.chargeTicks = 0;
         this.prevSlot = InventoryUtils.selected(this.bot.method_31548());
      }

      int slot = this.tridentSlot();
      if (target == null || !target.method_5805() || slot < 0 || dist > 96.0) {
         this.stop(false);
         return false;
      } else if (dist < 7.0) {
         this.stop(true);
         return false;
      } else if (TridentMaceController.mayRiptide(this.bot)) {
         InventoryUtils.select(this.bot.method_31548(), slot);
         float[] aim = this.aimAt(target);
         this.bot.method_36456(aim[1]);
         this.bot.field_6241 = aim[1];
         this.bot.method_36457(aim[0]);
         if (this.bot.method_24828()) {
            BotCommands.moveForward(this.server, this.bot.method_5820());
         }

         class_1799 trident = this.bot.method_6047();
         if (!trident.method_31574(class_1802.field_8547)) {
            this.stop(false);
            return false;
         } else {
            if (!this.bot.method_6115()) {
               this.bot.method_6019(class_1268.field_5808);
            }

            this.chargeTicks++;
            if (this.chargeTicks > 30) {
               this.stop(false);
               return false;
            } else {
               if (this.chargeTicks >= 12 && TridentMaceController.launchRiptide(this.bot, trident, aim[0], aim[1])) {
                  this.chargeTicks = 0;
               }

               return true;
            }
         }
      } else if (this.bot.method_24828()) {
         this.stop(true);
         return false;
      } else {
         return true;
      }
   }

   public void reset() {
      if (this.active) {
         this.stop(false);
      }
   }

   private void stop(boolean reached) {
      if (this.bot.method_6115()) {
         this.bot.method_6021();
      }

      if (this.prevSlot >= 0) {
         InventoryUtils.select(this.bot.method_31548(), this.prevSlot);
      }

      this.prevSlot = -1;
      this.active = false;
      this.chargeTicks = 0;
      this.cooldown = reached ? 0 : 40;
   }

   private float[] aimAt(class_1309 target) {
      double dx = target.method_23317() - this.bot.method_23317();
      double dy = target.method_23318() + target.method_17682() * 0.5 - this.bot.method_23320();
      double dz = target.method_23321() - this.bot.method_23321();
      double horiz = Math.sqrt(dx * dx + dz * dz);
      float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
      float pitch = (float)(-Math.toDegrees(Math.atan2(dy, horiz))) - 12.0F;
      return new float[]{Math.max(-60.0F, Math.min(30.0F, pitch)), yaw};
   }

   private int tridentSlot() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 9; i++) {
         class_1799 s = inv.method_5438(i);
         if (s.method_31574(class_1802.field_8547) && EnchantmentUtils.hasEnchantAtLeast(s, "riptide", 1)) {
            return i;
         }
      }

      return -1;
   }
}
