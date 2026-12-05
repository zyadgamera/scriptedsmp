package vexbot.bot.ai;

import net.minecraft.class_1268;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1937;
import net.minecraft.class_2338;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.bot.InventoryWatcher;
import vexbot.util.BotCommands;
import vexbot.util.BrainLanes;
import vexbot.util.InventoryUtils;
import vexbot.util.WebDetect;

public final class ChorusEscapeController {
   private static final int BOX_SIDES = 3;
   private static final int EAT_WINDUP = 16;
   private static final int COOLDOWN = 60;
   private final class_3222 bot;
   private final MinecraftServer server;
   private final String botName;
   private boolean eating = false;
   private int eatTicks = 0;
   private int cooldown = 0;
   private final BrainLanes.Slot chorusScan = new BrainLanes.Slot();
   private boolean noChorus;

   public ChorusEscapeController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
      this.botName = bot.method_5820();
   }

   public void reset() {
      if (this.eating && this.bot.method_6115()) {
         this.bot.method_6021();
      }

      this.eating = false;
      this.eatTicks = 0;
   }

   public boolean tick() {
      if (this.cooldown > 0) {
         this.cooldown--;
      }

      if (this.eating) {
         BotCommands.stopMoving(this.server, this.botName);
         if (++this.eatTicks >= 16) {
            class_1799 held = this.bot.method_6047();
            if (held.method_31574(class_1802.field_8233)) {
               try {
                  held.method_7910(this.bot.method_51469(), this.bot);
               } catch (Exception var3) {
                  held.method_7934(1);
               }
            }

            if (this.bot.method_6115()) {
               this.bot.method_6021();
            }

            this.eating = false;
            this.eatTicks = 0;
            this.cooldown = 60;
            return false;
         } else {
            if (!this.bot.method_6115()) {
               this.bot.field_13974.method_14256(this.bot, this.bot.method_51469(), this.bot.method_6047(), class_1268.field_5808);
            }

            return true;
         }
      } else if (this.cooldown > 0) {
         return false;
      } else if (!vexbot.EffectiveSettings.of(this.botName).chorusEscape()) {
         return false;
      } else if (this.noChorus && !this.chorusScan.due(this.bot, 10)) {
         return false;
      } else {
         int slot = this.findChorusSlot();
         this.noChorus = slot < 0;
         if (slot < 0) {
            return false;
         } else if (!this.isTrapped()) {
            return false;
         } else {
            class_1661 inv = this.bot.method_31548();
            InventoryUtils.select(inv, InventoryUtils.moveToHotbarSafe(inv, slot));
            BotCommands.stopMoving(this.server, this.botName);
            if (this.bot.method_6115()) {
               this.bot.method_6021();
            }

            this.bot.field_13974.method_14256(this.bot, this.bot.method_51469(), inv.method_7391(), class_1268.field_5808);
            this.eating = true;
            this.eatTicks = 0;
            return true;
         }
      }
   }

   private boolean isTrapped() {
      class_1937 level = this.bot.method_51469();
      class_2338 feet = this.bot.method_24515();
      if (!WebDetect.touchingWeb(this.bot)) {
         return false;
      } else {
         int blocked = 0;

         for (class_2338 n : new class_2338[]{feet.method_10095(), feet.method_10072(), feet.method_10078(), feet.method_10067()}) {
            if (isSolid(level, n) || isSolid(level, n.method_10084())) {
               blocked++;
            }
         }

         return blocked >= 3;
      }
   }

   private static boolean isSolid(class_1937 level, class_2338 p) {
      return !level.method_8320(p).method_26220(level, p).method_1110();
   }

   private int findChorusSlot() {
      return InventoryWatcher.find(this.bot, class_1802.field_8233);
   }
}
