package vexbot.bot.ai;

import net.minecraft.class_1268;
import net.minecraft.class_1309;
import net.minecraft.class_1661;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1937;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_243;
import net.minecraft.class_3222;
import net.minecraft.class_3965;
import net.minecraft.server.MinecraftServer;
import vexbot.compat.McCompat;
import vexbot.util.BotCommands;
import vexbot.util.InventoryUtils;
import vexbot.util.WebPlacer;

public final class BubbleWebController {
   private static final int PLACE_WINDUP = 2;
   private static final float HEAL_TARGET_HP = 16.0F;
   private static final int HEAL_MAX_TICKS = 120;
   private static final int PEARL_MAX_TICKS = 40;
   private static final int COOLDOWN = 200;
   private static final int PLACE_FAIL_CAP = 20;
   private final class_3222 bot;
   private final MinecraftServer server;
   private final String botName;
   private BubbleWebController.Phase phase = BubbleWebController.Phase.IDLE;
   private int phaseTick = 0;
   private int placeFails = 0;
   private int cooldown = 0;
   private int prevSlot = -1;

   public BubbleWebController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
      this.botName = bot.method_5820();
   }

   public boolean isActive() {
      return this.phase != BubbleWebController.Phase.IDLE;
   }

   public boolean canStart() {
      return this.cooldown == 0
         && this.phase == BubbleWebController.Phase.IDLE
         && this.bot.method_24828()
         && this.countItem(class_1802.field_8786) >= 2
         && this.countItem(class_1802.field_8634) >= 1;
   }

   public boolean tick(class_1309 target, HealingController healingController, EnderPearlController enderPearlController) {
      if (this.cooldown > 0) {
         this.cooldown--;
      }

      if (this.phase == BubbleWebController.Phase.IDLE) {
         if (!this.canStart()) {
            return false;
         }

         this.prevSlot = InventoryUtils.selected(this.bot.method_31548());
         this.phase = BubbleWebController.Phase.FEET;
         this.phaseTick = 0;
      }

      BotCommands.stopMoving(this.server, this.botName);
      switch (this.phase) {
         case FEET:
            return this.tickPlace(this.bot.method_24515(), BubbleWebController.Phase.HEAD);
         case HEAD:
            return this.tickPlace(this.bot.method_24515().method_10084(), BubbleWebController.Phase.HEAL);
         case HEAL:
            if (target != null && target.method_5805() && this.boxIntact()) {
               boolean healed = healingController.tick(true, target, false);
               boolean full = this.bot.method_6032() >= 16.0F;
               if (!full && (healed || this.phaseTick <= 8) && this.phaseTick < 120) {
                  this.phaseTick++;
                  return true;
               } else {
                  healingController.abortHealing();
                  this.advance(BubbleWebController.Phase.PEARL);
                  return true;
               }
            } else {
               healingController.abortHealing();
               this.advance(BubbleWebController.Phase.PEARL);
               return true;
            }
         case PEARL:
            if (target != null && target.method_5805() && enderPearlController.tryThrow(target)) {
               this.finish();
               return false;
            } else {
               if (target != null && target.method_5805() && ++this.phaseTick < 40) {
                  return true;
               }

               this.finish();
               return false;
            }
         default:
            return false;
      }
   }

   private boolean tickPlace(class_2338 pos, BubbleWebController.Phase next) {
      class_1937 level = this.bot.method_51469();
      if (level.method_8320(pos).method_27852(class_2246.field_10343)) {
         this.advance(next);
         return true;
      } else {
         int slot = this.equipCobweb();
         if (slot < 0) {
            this.finish();
            return false;
         } else {
            InventoryUtils.select(this.bot.method_31548(), slot);
            this.lookAt(pos);
            if (this.phaseTick < 2) {
               this.phaseTick++;
               return true;
            } else {
               this.placeWebAt(pos, slot);
               if (level.method_8320(pos).method_27852(class_2246.field_10343)) {
                  this.advance(next);
               } else if (++this.placeFails >= 20) {
                  this.finish();
               }

               return this.phase != BubbleWebController.Phase.IDLE;
            }
         }
      }
   }

   private void placeWebAt(class_2338 pos, int slot) {
      class_1937 level = this.bot.method_51469();
      class_1799 web = this.bot.method_31548().method_5438(slot);
      if (web.method_31574(class_1802.field_8786) && WebPlacer.open(level, pos)) {
         class_2338 clicked = pos.method_10074();
         class_243 hitVec = new class_243(pos.method_10263() + 0.5, pos.method_10264(), pos.method_10260() + 0.5);
         class_3965 hit = new class_3965(hitVec, class_2350.field_11036, clicked, false);
         this.bot.field_13974.method_14262(this.bot, level, web, class_1268.field_5808, hit);
         McCompat.swing(this.bot, class_1268.field_5808);
      }
   }

   private boolean boxIntact() {
      class_1937 level = this.bot.method_51469();
      class_2338 feet = this.bot.method_24515();
      return level.method_8320(feet).method_27852(class_2246.field_10343) && level.method_8320(feet.method_10084()).method_27852(class_2246.field_10343);
   }

   private int equipCobweb() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 36; i++) {
         if (inv.method_5438(i).method_31574(class_1802.field_8786)) {
            return InventoryUtils.moveToHotbarSafe(inv, i);
         }
      }

      return -1;
   }

   private int countItem(class_1792 item) {
      int n = 0;
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 36; i++) {
         if (inv.method_5438(i).method_31574(item)) {
            n += inv.method_5438(i).method_7947();
         }
      }

      return n;
   }

   private void lookAt(class_2338 pos) {
      double dx = pos.method_10263() + 0.5 - this.bot.method_33571().field_1352;
      double dy = pos.method_10264() + 0.5 - this.bot.method_33571().field_1351;
      double dz = pos.method_10260() + 0.5 - this.bot.method_33571().field_1350;
      double horiz = Math.sqrt(dx * dx + dz * dz);
      this.bot.method_36456((float)Math.toDegrees(Math.atan2(-dx, dz)));
      this.bot.method_36457((float)(-Math.toDegrees(Math.atan2(dy, horiz))));
      this.bot.field_6241 = this.bot.method_36454();
   }

   private void advance(BubbleWebController.Phase next) {
      this.phase = next;
      this.phaseTick = 0;
      this.placeFails = 0;
   }

   private void finish() {
      if (this.prevSlot >= 0 && this.prevSlot < 9) {
         InventoryUtils.select(this.bot.method_31548(), this.prevSlot);
      }

      this.phase = BubbleWebController.Phase.IDLE;
      this.phaseTick = 0;
      this.placeFails = 0;
      this.prevSlot = -1;
      this.cooldown = 200;
   }

   public void reset() {
      if (this.bot.method_6115()) {
         this.bot.method_6021();
      }

      this.phase = BubbleWebController.Phase.IDLE;
      this.phaseTick = 0;
      this.placeFails = 0;
      this.prevSlot = -1;
   }

   private static enum Phase {
      IDLE,
      FEET,
      HEAD,
      HEAL,
      PEARL;
   }
}
