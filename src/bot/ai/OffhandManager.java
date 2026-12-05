package vexbot.bot.ai;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.class_1661;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_3222;
import vexbot.util.BrainLanes;
import vexbot.voice.VoiceLines;
import vexbot.when.WhenTriggers;

public final class OffhandManager {
   private static final int OFFHAND_SLOT = 40;
   private final class_3222 bot;
   private static final Map<UUID, long[]> PARKS = new ConcurrentHashMap<>();
   private boolean hadTotemLastTick = false;
   private int totemRegrabDelay = 0;
   private long lastTotemTick = Long.MIN_VALUE;
   private final BrainLanes.Slot totemScanSlot = new BrainLanes.Slot();
   private boolean noTotemInBag;
   private final BrainLanes.Slot shieldScanSlot = new BrainLanes.Slot();
   private boolean noShieldInBag;

   public OffhandManager(class_3222 bot) {
      this.bot = bot;
   }

   public static boolean park(class_3222 bot, int sourceSlot, int ticks) {
      if (bot.method_6032() <= 10.0F) {
         return false;
      } else if (sourceSlot >= 0 && sourceSlot <= 35) {
         if (PARKS.containsKey(bot.method_5667())) {
            return false;
         } else {
            class_1661 inv = bot.method_31548();
            if (inv.method_5438(sourceSlot).method_7960()) {
               return false;
            } else {
               swap(inv, sourceSlot, 40);
               PARKS.put(bot.method_5667(), new long[]{sourceSlot, bot.method_51469().method_75260() + ticks});
               return true;
            }
         }
      } else {
         return false;
      }
   }

   public static void unpark(class_3222 bot) {
      long[] park = PARKS.remove(bot.method_5667());
      if (park != null) {
         swap(bot.method_31548(), (int)park[0], 40);
      }
   }

   public static boolean isParked(class_3222 bot) {
      return PARKS.containsKey(bot.method_5667());
   }

   private boolean parkActive() {
      long[] park = PARKS.get(this.bot.method_5667());
      if (park == null) {
         return false;
      } else if (this.bot.method_51469().method_75260() > park[1]) {
         unpark(this.bot);
         return false;
      } else {
         return true;
      }
   }

   public boolean tickTotem() {
      if (BotHide.hidingInvisible(this.bot)) {
         return false;
      } else if (this.parkActive()) {
         return true;
      } else {
         long now = this.bot.method_51469().method_75260();
         if (now == this.lastTotemTick) {
            return this.hasTotemInOffhand();
         } else {
            this.lastTotemTick = now;
            class_1661 inv = this.bot.method_31548();
            class_1799 offhand = inv.method_5438(40);
            boolean hasTotem = offhand.method_31574(class_1802.field_8288);
            if (this.hadTotemLastTick && !hasTotem) {
               VoiceLines.say(this.bot, VoiceLines.Event.TOTEM_POP);
               WhenTriggers.totemPop(this.bot);
               this.totemRegrabDelay = this.reactionTicks();
            }

            this.hadTotemLastTick = hasTotem;
            if (hasTotem) {
               return true;
            } else if (this.totemRegrabDelay > 0) {
               this.totemRegrabDelay--;
               return false;
            } else if (this.noTotemInBag && !this.totemScanSlot.due(this.bot, 10)) {
               return false;
            } else {
               int totemIdx = this.findInMainInventory(class_1802.field_8288);
               this.noTotemInBag = totemIdx == -1;
               if (totemIdx != -1) {
                  swap(inv, totemIdx, 40);
                  this.hadTotemLastTick = true;
                  return true;
               } else {
                  return false;
               }
            }
         }
      }
   }

   private int reactionTicks() {
      vexbot.DifficultyParams p = vexbot.EffectiveSettings.of(this.bot.method_5820()).difficultyParams();
      int lo = Math.max(0, p.reactionMinTicks);
      int hi = Math.max(lo, p.reactionMaxTicks);
      return lo == hi ? lo : lo + this.bot.method_59922().method_43048(hi - lo + 1);
   }

   public void tick() {
      if (!this.parkActive()) {
         this.tick(false);
      }
   }

   public void tick(boolean preferShield) {
      if (!this.parkActive()) {
         if (!BotHide.hidingInvisible(this.bot)) {
            class_1661 inv = this.bot.method_31548();
            class_1799 offhand = inv.method_5438(40);
            if (!preferShield || !this.ensureShieldOffhand()) {
               if (!this.tickTotem()) {
                  if (!preferShield) {
                     offhand = inv.method_5438(40);
                     int bestShieldIdx = this.findBestShieldInMainInventory();
                     if (bestShieldIdx != -1
                        && (
                           !offhand.method_31574(class_1802.field_8255)
                              || ItemEvaluator.scoreShield(inv.method_5438(bestShieldIdx)) > ItemEvaluator.scoreShield(offhand)
                        )) {
                        swap(inv, bestShieldIdx, 40);
                     }
                  }
               }
            }
         }
      }
   }

   public boolean ensureShieldOffhand() {
      if (BotHide.hidingInvisible(this.bot)) {
         return false;
      } else {
         class_1661 inv = this.bot.method_31548();
         class_1799 offhand = inv.method_5438(40);
         if (!this.shieldScanSlot.due(this.bot, 10)) {
            if (offhand.method_31574(class_1802.field_8255)) {
               this.hadTotemLastTick = false;
               return true;
            }

            if (this.noShieldInBag) {
               return false;
            }
         }

         int bestShieldIdx = this.findBestShieldInMainInventory();
         this.noShieldInBag = bestShieldIdx == -1;
         if (offhand.method_31574(class_1802.field_8255)) {
            if (bestShieldIdx != -1 && ItemEvaluator.scoreShield(inv.method_5438(bestShieldIdx)) > ItemEvaluator.scoreShield(offhand)) {
               swap(inv, bestShieldIdx, 40);
            }

            this.hadTotemLastTick = false;
            return true;
         } else if (bestShieldIdx != -1) {
            swap(inv, bestShieldIdx, 40);
            this.hadTotemLastTick = false;
            return true;
         } else {
            return false;
         }
      }
   }

   public boolean hasShieldAvailable() {
      return this.bot.method_31548().method_5438(40).method_31574(class_1802.field_8255) ? true : this.findBestShieldInMainInventory() != -1;
   }

   public boolean hasShieldInOffhand() {
      return this.bot.method_31548().method_5438(40).method_31574(class_1802.field_8255);
   }

   public boolean hasTotemInOffhand() {
      return this.bot.method_31548().method_5438(40).method_31574(class_1802.field_8288);
   }

   private int findInMainInventory(class_1792 item) {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 36; i++) {
         if (inv.method_5438(i).method_31574(item)) {
            return i;
         }
      }

      return -1;
   }

   private int findBestShieldInMainInventory() {
      class_1661 inv = this.bot.method_31548();
      int bestIdx = -1;
      double bestScore = -1.0;

      for (int i = 0; i < 36; i++) {
         class_1799 stack = inv.method_5438(i);
         if (ItemEvaluator.isShield(stack)) {
            double s = ItemEvaluator.scoreShield(stack);
            if (s > bestScore) {
               bestScore = s;
               bestIdx = i;
            }
         }
      }

      return bestIdx;
   }

   private static void swap(class_1661 inv, int slotA, int slotB) {
      class_1799 a = inv.method_5438(slotA).method_7972();
      class_1799 b = inv.method_5438(slotB).method_7972();
      inv.method_5447(slotA, b);
      inv.method_5447(slotB, a);
   }
}
