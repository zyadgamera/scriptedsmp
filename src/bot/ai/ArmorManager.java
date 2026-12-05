package vexbot.bot.ai;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.class_1304;
import net.minecraft.class_1542;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_238;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.util.EnchantmentUtils;
import vexbot.util.VexLog;

public final class ArmorManager {
   private static final double SCAN_RANGE = 16.0;
   private static final int DROP_SCAN_INTERVAL = 10;
   private int dropScanTick = 10;
   private static final double MIN_GAIN = 0.5;
   private final class_3222 bot;
   private final PathFollower path;
   private class_1542 targetItem = null;
   private static final int MAX_CHASE_TICKS = 200;
   private static final int MAX_IGNORED = 32;
   private int chaseTicks = 0;
   private final Set<UUID> ignoredDrops = new HashSet<>();

   public ArmorManager(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.path = new PathFollower(bot, server);
   }

   public void equipFromInventory() {
      if (vexbot.EffectiveSettings.of(this.bot.method_5820()).equipArmor()) {
         class_1661 inv = this.bot.method_31548();
         if (InvisibleSuitUp.holdsArmour(this.bot)) {
            this.equipBestWeapon();
         } else {
            if (this.bot.method_5799()) {
               this.equipTurtleShell(inv);
            }

            for (int i = 0; i < 36; i++) {
               class_1799 stack = inv.method_5438(i);
               if (ArmorEvaluator.isArmor(stack)) {
                  class_1304 slot = ArmorEvaluator.getSlot(stack);
                  if (slot != null) {
                     class_1799 current = this.bot.method_6118(slot);
                     if ((slot != class_1304.field_6169 || !this.bot.method_5799() || !current.method_31574(class_1802.field_8090))
                        && ArmorEvaluator.score(stack) > ArmorEvaluator.score(current)) {
                        class_1799 old = current.method_7972();
                        this.bot.method_5673(slot, stack.method_7972());
                        inv.method_5447(i, old);
                        VexLog.detail(
                           vexbot.VexBot.LOGGER,
                           "[VexBot] '{}' equipped {} (score {}) over {} (score {})",
                           this.bot.method_5820(),
                           stack.method_7964().getString(),
                           String.format("%.1f", ArmorEvaluator.score(stack)),
                           current.method_7960() ? "nothing" : current.method_7964().getString(),
                           String.format("%.1f", ArmorEvaluator.score(current))
                        );
                     }
                  }
               }
            }

            this.equipBestWeapon();
         }
      }
   }

   private void equipTurtleShell(class_1661 inv) {
      class_1799 currentHelmet = this.bot.method_6118(class_1304.field_6169);
      if (!currentHelmet.method_31574(class_1802.field_8090)) {
         for (int i = 0; i < 36; i++) {
            class_1799 stack = inv.method_5438(i);
            if (stack.method_31574(class_1802.field_8090)) {
               this.bot.method_5673(class_1304.field_6169, stack.method_7972());
               inv.method_5447(i, currentHelmet.method_7972());
               VexLog.detail(vexbot.VexBot.LOGGER, "[VexBot] '{}' equipped Turtle Shell for water breathing.", this.bot.method_5820());
               return;
            }
         }
      }
   }

   private void equipBestWeapon() {
      class_1661 inv = this.bot.method_31548();
      int bestSlot = -1;
      double bestScore = 0.0;

      for (int i = 0; i < 36; i++) {
         double s = ItemEvaluator.scoreWeapon(inv.method_5438(i));
         if (s > bestScore) {
            bestScore = s;
            bestSlot = i;
         }
      }

      if (bestSlot >= 0) {
         if (bestSlot >= 9) {
            int destSlot = -1;
            double destScore = Double.MAX_VALUE;

            for (int ix = 0; ix < 9; ix++) {
               class_1799 stack = inv.method_5438(ix);
               if (!isComboCritical(stack)) {
                  double s = ItemEvaluator.scoreWeapon(stack);
                  if (s < destScore) {
                     destScore = s;
                     destSlot = ix;
                  }
               }
            }

            if (destSlot >= 0) {
               if (!(bestScore <= destScore)) {
                  class_1799 candidate = inv.method_5438(bestSlot).method_7972();
                  class_1799 displaced = inv.method_5438(destSlot).method_7972();
                  inv.method_5447(destSlot, candidate);
                  inv.method_5447(bestSlot, displaced);
                  VexLog.detail(
                     vexbot.VexBot.LOGGER,
                     "[VexBot] '{}' pulled best weapon {} to the hotbar (score {})",
                     this.bot.method_5820(),
                     candidate.method_7964().getString(),
                     String.format("%.1f", bestScore)
                  );
               }
            }
         }
      }
   }

   private static boolean isComboCritical(class_1799 stack) {
      if (stack.method_7960()) {
         return false;
      } else {
         return !stack.method_31574(class_1802.field_49814)
               && !stack.method_31574(class_1802.field_8102)
               && !stack.method_31574(class_1802.field_8399)
               && !stack.method_31574(class_1802.field_8833)
               && !stack.method_31574(class_1802.field_8547)
            ? EnchantmentUtils.hasEnchantAtLeast(stack, "lunge", 3)
            : true;
      }
   }

   public boolean tickNavigation() {
      if (!vexbot.EffectiveSettings.of(this.bot.method_5820()).pickupLoot()) {
         this.targetItem = null;
         this.path.reset();
         return false;
      } else {
         if (this.targetItem != null && (this.targetItem.method_31481() || !this.targetItem.method_5805())) {
            this.targetItem = null;
         }

         if (++this.dropScanTick >= 10) {
            this.dropScanTick = 0;
            class_1542 best = this.findBestDrop();
            if (best != this.targetItem) {
               this.chaseTicks = 0;
            }

            this.targetItem = best;
         }

         if (this.targetItem == null) {
            this.chaseTicks = 0;
            this.path.reset();
            return false;
         } else if (++this.chaseTicks > 200) {
            if (this.ignoredDrops.size() >= 32) {
               this.ignoredDrops.clear();
            }

            this.ignoredDrops.add(this.targetItem.method_5667());
            this.targetItem = null;
            this.chaseTicks = 0;
            this.path.reset();
            return false;
         } else {
            this.path.chase(this.targetItem);
            return true;
         }
      }
   }

   public void resetNavigation() {
      this.targetItem = null;
      this.chaseTicks = 0;
      this.path.reset();
   }

   private class_1542 findBestDrop() {
      if (this.bot.method_31548().method_7376() < 0) {
         return null;
      } else {
         class_238 box = this.bot.method_5829().method_1014(16.0);
         class_1542 best = null;
         double bestGain = 0.5;

         for (class_1542 ie : this.bot.method_51469().method_18467(class_1542.class, box)) {
            if (!ie.method_31481() && !this.ignoredDrops.contains(ie.method_5667())) {
               class_1799 stack = ie.method_6983();
               if (ArmorEvaluator.isArmor(stack)) {
                  class_1304 slot = ArmorEvaluator.getSlot(stack);
                  if (slot != null) {
                     double gain = ArmorEvaluator.score(stack) - ArmorEvaluator.score(this.bot.method_6118(slot));
                     if (gain > bestGain) {
                        bestGain = gain;
                        best = ie;
                     }
                  }
               }
            }
         }

         return best;
      }
   }
}
