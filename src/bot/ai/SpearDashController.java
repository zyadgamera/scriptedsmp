package vexbot.bot.ai;

import net.minecraft.class_12125;
import net.minecraft.class_1304;
import net.minecraft.class_1309;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1937;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2680;
import net.minecraft.class_3222;
import net.minecraft.class_9334;
import net.minecraft.class_2338.class_2339;
import net.minecraft.server.MinecraftServer;
import vexbot.util.BotCommands;
import vexbot.util.EnchantmentUtils;
import vexbot.util.InventoryUtils;

public final class SpearDashController {
   private static final double START_DIST = 9.0;
   private static final double STOP_DIST = 5.0;
   private static final double MAX_DIST = 64.0;
   private static final double MAX_DY = 3.0;
   private static final int SPEAR_OUT_TICKS = 3;
   private static final float CHARGE = 0.9F;
   private static final int LANE_BLOCKS = 6;
   private static final int COOLDOWN_TICKS = 40;
   private static final int DUD_COOLDOWN_TICKS = 300;
   private final class_3222 bot;
   private final MinecraftServer server;
   private boolean active;
   private int spearOut;
   private int cooldown;
   private int prevSlot = -1;
   private int duds;
   private double speedBeforeDash = -1.0;

   public SpearDashController(class_3222 bot, MinecraftServer server) {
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

         if (dist < 9.0 || dist > 64.0) {
            return false;
         }

         if (!this.usable(target)) {
            return false;
         }

         if (!vexbot.EffectiveSettings.of(this.bot.method_5820()).techniques().spearDash) {
            return false;
         }

         if (this.spearSlot() < 0 || this.hasSpearMaceKit()) {
            return false;
         }

         if (!this.laneClear(target)) {
            return false;
         }

         this.active = true;
         this.spearOut = 0;
         this.duds = 0;
         this.speedBeforeDash = -1.0;
         this.prevSlot = InventoryUtils.selected(this.bot.method_31548());
      }

      int spear = this.spearSlot();
      if (target == null || !target.method_5805() || spear < 0 || dist > 64.0) {
         this.stop(40);
         return false;
      } else if (dist < 5.0) {
         this.stop(0);
         return false;
      } else if (!this.usable(target)) {
         this.stop(40);
         return false;
      } else {
         if (this.speedBeforeDash >= 0.0) {
            double now = this.bot.method_18798().method_37267();
            this.duds = now < this.speedBeforeDash + 0.3 ? this.duds + 1 : 0;
            this.speedBeforeDash = -1.0;
            if (this.duds >= 2) {
               this.stop(300);
               return false;
            }
         }

         double dx = target.method_23317() - this.bot.method_23317();
         double dz = target.method_23321() - this.bot.method_23321();
         float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
         this.bot.method_36456(yaw);
         this.bot.field_6241 = yaw;
         this.bot.method_36457(0.0F);
         BotCommands.moveForward(this.server, this.bot.method_5820());
         BotCommands.setSprinting(this.server, this.bot.method_5820(), true);
         this.bot.method_5728(true);
         class_1661 inv = this.bot.method_31548();
         if (this.spearOut > 0) {
            if (--this.spearOut == 0) {
               InventoryUtils.select(inv, this.handSlot(spear));
            }

            return true;
         } else {
            int hand = this.handSlot(spear);
            if (InventoryUtils.selected(inv) != hand) {
               InventoryUtils.select(inv, hand);
               return true;
            } else if (!this.bot.method_24828() || this.bot.method_7261(0.5F) < 0.9F) {
               return true;
            } else if (!this.laneClear(target)) {
               this.stop(40);
               return false;
            } else {
               class_1799 stack = inv.method_5438(spear);
               class_12125 pw = (class_12125)stack.method_58694(class_9334.field_63631);
               if (pw == null) {
                  this.stop(40);
                  return false;
               } else {
                  this.speedBeforeDash = this.bot.method_18798().method_37267();
                  InventoryUtils.select(inv, spear);
                  pw.method_75242(this.bot, class_1304.field_6173);
                  this.spearOut = 3;
                  return true;
               }
            }
         }
      }
   }

   public void reset() {
      if (this.active) {
         this.stop(0);
      }
   }

   private void stop(int cooldownTicks) {
      if (this.prevSlot >= 0) {
         InventoryUtils.select(this.bot.method_31548(), this.prevSlot);
      }

      this.prevSlot = -1;
      this.active = false;
      this.spearOut = 0;
      this.speedBeforeDash = -1.0;
      this.cooldown = cooldownTicks;
   }

   private boolean usable(class_1309 target) {
      if (!this.bot.method_5799() && !this.bot.method_5771() && !this.bot.method_6128() && !this.bot.method_5765() && !this.bot.method_6115()) {
         return Math.abs(target.method_23318() - this.bot.method_23318()) > 3.0 ? false : this.bot.method_6057(target);
      } else {
         return false;
      }
   }

   private boolean laneClear(class_1309 target) {
      class_1937 level = this.bot.method_51469();
      double dx = target.method_23317() - this.bot.method_23317();
      double dz = target.method_23321() - this.bot.method_23321();
      double len = Math.sqrt(dx * dx + dz * dz);
      if (len < 0.001) {
         return false;
      } else {
         dx /= len;
         dz /= len;
         int steps = (int)Math.min(6.0, Math.floor(len));
         int y = (int)Math.floor(this.bot.method_23318() + 0.01);
         class_2339 p = new class_2339();
         int i = 1;

         while (i <= steps) {
            int x = (int)Math.floor(this.bot.method_23317() + dx * i);
            int z = (int)Math.floor(this.bot.method_23321() + dz * i);
            if (open(level, p.method_10103(x, y, z)) && open(level, p.method_10103(x, y + 1, z))) {
               class_2680 floor = level.method_8320(p.method_10103(x, y - 1, z));
               if (floor.method_26220(level, p).method_1110()) {
                  class_2680 lower = level.method_8320(p.method_10103(x, y - 2, z));
                  if (lower.method_26220(level, p).method_1110() || !lower.method_26227().method_15769()) {
                     return false;
                  }
               }

               if (floor.method_26227().method_15769() && !floor.method_27852(class_2246.field_10092) && !floor.method_27852(class_2246.field_17350)) {
                  i++;
                  continue;
               }

               return false;
            }

            return false;
         }

         return true;
      }
   }

   private static boolean open(class_1937 level, class_2338 p) {
      class_2680 state = level.method_8320(p);
      return state.method_26220(level, p).method_1110()
         && state.method_26227().method_15769()
         && !state.method_27852(class_2246.field_10036)
         && !state.method_27852(class_2246.field_10343)
         && !state.method_27852(class_2246.field_16999);
   }

   private int spearSlot() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 9; i++) {
         class_1799 s = inv.method_5438(i);
         if (s.method_57826(class_9334.field_63631) && !s.method_31574(class_1802.field_49814) && EnchantmentUtils.hasEnchantAtLeast(s, "lunge", 1)) {
            return i;
         }
      }

      return -1;
   }

   private int handSlot(int spear) {
      class_1661 inv = this.bot.method_31548();
      int plain = -1;

      for (int i = 0; i < 9; i++) {
         if (i != spear) {
            class_1799 s = inv.method_5438(i);
            if (s.method_7960()) {
               return i;
            }

            if (plain < 0
               && !s.method_57826(class_9334.field_55878)
               && !s.method_57826(class_9334.field_50077)
               && !s.method_57826(class_9334.field_63631)
               && !s.method_57826(class_9334.field_63632)) {
               plain = i;
            }
         }
      }

      if (plain >= 0) {
         return plain;
      } else {
         return this.prevSlot >= 0 && this.prevSlot != spear ? this.prevSlot : (spear + 1) % 9;
      }
   }

   private boolean hasSpearMaceKit() {
      class_1661 inv = this.bot.method_31548();
      boolean mace = false;
      boolean charge = false;

      for (int i = 0; i < 9; i++) {
         class_1799 s = inv.method_5438(i);
         if (s.method_31574(class_1802.field_49814)) {
            mace = true;
         } else if (s.method_31574(class_1802.field_49098)) {
            charge = true;
         }
      }

      return mace && charge;
   }
}
