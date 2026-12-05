package vexbot.bot.ai;

import net.minecraft.class_1268;
import net.minecraft.class_1309;
import net.minecraft.class_1313;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1890;
import net.minecraft.class_243;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3414;
import net.minecraft.class_3417;
import net.minecraft.class_3419;
import net.minecraft.class_3489;
import net.minecraft.class_3532;
import net.minecraft.server.MinecraftServer;
import vexbot.bot.InventoryWatcher;
import vexbot.compat.McCompat;
import vexbot.settings.TechniqueConfig;
import vexbot.util.BotCommands;
import vexbot.util.BotMath;
import vexbot.util.EnchantmentUtils;
import vexbot.util.EquipmentSync;
import vexbot.util.InventoryUtils;
import vexbot.util.StunSlam;
import vexbot.util.VexLog;

public final class TridentMaceController {
   public static final int REQUIRED_RIPTIDE_LEVEL = 3;
   private static final double TRIGGER_RANGE = 28.0;
   private static final double MIN_FALL_DIST = 1.5;
   private static final int COOLDOWN_TICKS = 140;
   private static final int MAX_CHARGE_TICKS = 24;
   private static final int MAX_RIPTIDE_UP_TICKS = 50;
   private static final int MAX_DIVE_TICKS = 45;
   private static final int MAX_SMASH_TICKS = 50;
   private static final int RIPTIDE_UP_COUNT = 2;
   private static final int RIPTIDE_COOLDOWN = 6;
   private static final float UP_PITCH = -89.0F;
   private static final int CHARGE_TICKS = 12;
   private TridentMaceController.Phase phase = TridentMaceController.Phase.IDLE;
   private int phaseTick;
   private int cooldown;
   private int riptidesLeft;
   private int riptideCooldown;
   private int chargeTicks;
   private int tridentSlot = -1;
   private int maceSlot = -1;
   private int prevSlot;
   private final StunSlam stunSlam = new StunSlam();
   private final class_3222 bot;
   private final MinecraftServer server;

   public TridentMaceController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
   }

   public boolean tick(class_1309 target, double dist) {
      if (this.cooldown > 0) {
         this.cooldown--;
      }

      if (this.riptideCooldown > 0) {
         this.riptideCooldown--;
      }
      return switch (this.phase) {
         case IDLE -> this.tickIdle(target, dist);
         case CHARGING -> this.tickCharging();
         case RIPTIDE_UP -> this.tickRiptideUp(target);
         case RIPTIDE_DIVE -> this.tickRiptideDive(target);
         case SMASHING -> this.tickSmashing(target);
      };
   }

   public boolean isExecuting() {
      return this.phase != TridentMaceController.Phase.IDLE;
   }

   public void reset() {
      if (this.phase != TridentMaceController.Phase.IDLE && this.bot.method_24828()) {
         this.abort();
      }
   }

   public static boolean hasComboInHotbar(class_3222 bot) {
      return findRiptideTridentSlot(bot) >= 0 && findMaceSlot(bot) >= 0;
   }

   public static boolean canAttempt(class_3222 bot) {
      return !hasComboInHotbar(bot) ? false : mayRiptide(bot);
   }

   private boolean tickIdle(class_1309 target, double dist) {
      if (target == null || !target.method_5805()) {
         return false;
      } else if (this.cooldown > 0) {
         return false;
      } else if (dist > 28.0) {
         return false;
      } else if (!this.bot.method_24828()) {
         return false;
      } else if (!mayRiptide(this.bot)) {
         return false;
      } else {
         this.tridentSlot = findRiptideTridentSlot(this.bot);
         this.maceSlot = findMaceSlot(this.bot);
         if (this.tridentSlot < 0 || this.maceSlot < 0) {
            return false;
         } else if (!vexbot.EffectiveSettings.of(this.bot.method_5820()).roll()) {
            return false;
         } else {
            this.prevSlot = InventoryUtils.selected(this.bot.method_31548());
            this.riptidesLeft = 2;
            this.chargeTicks = 0;
            this.enterPhase(TridentMaceController.Phase.CHARGING);
            return true;
         }
      }
   }

   private boolean tickCharging() {
      this.phaseTick++;
      if (!this.comboItemsPresent()) {
         this.abort();
         return false;
      } else if (this.phaseTick > 24) {
         this.abort();
         return false;
      } else {
         BotCommands.stopMoving(this.server, this.bot.method_5820());
         this.bot.method_5728(false);
         InventoryUtils.select(this.bot.method_31548(), this.tridentSlot);
         this.bot.method_36457(-89.0F);
         this.bot.field_6241 = this.bot.method_36454();
         class_1799 trident = this.bot.method_6047();
         if (!trident.method_31574(class_1802.field_8547)) {
            this.abort();
            return false;
         } else {
            if (!this.bot.method_6115()) {
               this.bot.method_6019(class_1268.field_5808);
            }

            this.chargeTicks++;
            if (this.chargeTicks >= 12) {
               this.enterPhase(TridentMaceController.Phase.RIPTIDE_UP);
            }

            return true;
         }
      }
   }

   private boolean tickRiptideUp(class_1309 target) {
      this.phaseTick++;
      if (target == null || !target.method_5805()) {
         this.abort();
         return false;
      } else if (!this.comboItemsPresent()) {
         this.abort();
         return false;
      } else if (this.phaseTick > 50) {
         this.chargeTicks = 0;
         this.enterPhase(TridentMaceController.Phase.RIPTIDE_DIVE);
         return true;
      } else {
         InventoryUtils.select(this.bot.method_31548(), this.tridentSlot);
         this.bot.method_36457(-89.0F);
         this.bot.field_6241 = this.bot.method_36454();
         if (this.riptidesLeft <= 0) {
            this.chargeTicks = 0;
            this.enterPhase(TridentMaceController.Phase.RIPTIDE_DIVE);
            return true;
         } else if (this.riptideCooldown > 0) {
            return true;
         } else {
            if (this.fireRiptide(-89.0F, this.bot.method_36454())) {
               this.riptidesLeft--;
               this.riptideCooldown = 6;
            }

            return true;
         }
      }
   }

   private boolean tickRiptideDive(class_1309 target) {
      this.phaseTick++;
      if (target == null || !target.method_5805()) {
         this.abort();
         return false;
      } else if (!this.comboItemsPresent()) {
         this.abort();
         return false;
      } else if (this.phaseTick > 45) {
         InventoryUtils.select(this.bot.method_31548(), this.maceSlot);
         this.enterPhase(TridentMaceController.Phase.SMASHING);
         return true;
      } else {
         this.faceTowardTarget(target, true);
         InventoryUtils.select(this.bot.method_31548(), this.tridentSlot);
         if (this.riptideCooldown <= 0 && mayRiptide(this.bot) && this.fireRiptide(this.bot.method_36455(), this.bot.method_36454())) {
            this.riptideCooldown = 6;
            InventoryUtils.select(this.bot.method_31548(), this.maceSlot);
            this.enterPhase(TridentMaceController.Phase.SMASHING);
         }

         return true;
      }
   }

   private boolean tickSmashing(class_1309 target) {
      this.phaseTick++;
      if (target == null || !target.method_5805()) {
         this.abort();
         return false;
      } else if (!this.comboItemsPresent()) {
         this.abort();
         return false;
      } else if (this.phaseTick > 50) {
         this.abort();
         return false;
      } else {
         InventoryUtils.select(this.bot.method_31548(), this.maceSlot);
         this.faceTowardTarget(target, false);
         this.driftToward(target);
         double dist = this.bot.method_5739(target);
         boolean inRange = dist <= vexbot.EffectiveSettings.of(this.bot.method_5820()).attackRange();
         boolean hasFall = this.bot.field_6017 > 1.5 && MaceSmashGates.botMayUseSmashFallBonus(this.bot);
         boolean landed = this.bot.method_24828() && this.phaseTick > 3;
         if (inRange && hasFall) {
            if (this.bot.method_6057(target)) {
               this.bot.method_5728(true);
               vexbot.EffectiveSettings ssEffs = vexbot.EffectiveSettings.of(this.bot.method_5820());
               TechniqueConfig ssCfg = ssEffs.techniques();
               StunSlam.Result ssRes = this.stunSlam.tick(this.bot, target, this.findAxeSlot(), this.maceSlot, ssCfg.stunSlamVariant, ssCfg.stunSlam, ssEffs);
               if (ssRes == StunSlam.Result.HOLD) {
                  return true;
               } else {
                  if (ssRes != StunSlam.Result.SMASHED) {
                     InventoryUtils.select(this.bot.method_31548(), this.maceSlot);
                     EquipmentSync.syncNow(this.bot);
                     this.bot.method_7324(target);
                     McCompat.swing(this.bot, class_1268.field_5808);
                  }

                  this.abort();
                  this.cooldown = 140;
                  return true;
               }
            } else if (landed) {
               this.abort();
               return false;
            } else {
               return true;
            }
         } else if (landed) {
            this.abort();
            return false;
         } else {
            return true;
         }
      }
   }

   private boolean fireRiptide(float pitch, float yaw) {
      if (!mayRiptide(this.bot)) {
         return false;
      } else {
         this.bot.method_36456(yaw);
         this.bot.method_36457(pitch);
         this.bot.field_6241 = yaw;
         InventoryUtils.select(this.bot.method_31548(), this.tridentSlot);
         class_1799 stack = this.bot.method_6047();
         if (!stack.method_31574(class_1802.field_8547)) {
            return false;
         } else {
            if (!this.bot.method_6115()) {
               this.bot.method_6019(class_1268.field_5808);
            }

            this.chargeTicks++;
            if (this.chargeTicks < 12) {
               return false;
            } else {
               boolean launched = launchRiptide(this.bot, stack, pitch, yaw);
               if (launched) {
                  this.chargeTicks = 0;
               }

               return launched;
            }
         }
      }
   }

   static boolean launchRiptide(class_3222 bot, class_1799 stack, float pitch, float yaw) {
      class_3218 strength = bot.method_51469();
      if (strength instanceof class_3218) {
         float strengthx = class_1890.method_60123(stack, bot);
         if (strengthx <= 0.0F) {
            int level3 = EnchantmentUtils.getEnchantLevel(stack, "riptide");
            if (level3 <= 0) {
               return false;
            }

            strengthx = 1.5F + 0.75F * (level3 - 1);
         }

         float k = -class_3532.method_15374(yaw * (float) (Math.PI / 180.0)) * class_3532.method_15362(pitch * (float) (Math.PI / 180.0));
         float l = -class_3532.method_15374(pitch * (float) (Math.PI / 180.0));
         float m = class_3532.method_15362(yaw * (float) (Math.PI / 180.0)) * class_3532.method_15362(pitch * (float) (Math.PI / 180.0));
         float n = class_3532.method_15355(k * k + l * l + m * m);
         if (n < 1.0E-4F) {
            return false;
         } else {
            k *= strengthx / n;
            l *= strengthx / n;
            m *= strengthx / n;
            class_243 before = bot.method_18798();
            bot.method_18799(before.method_1031(k, l, m));
            bot.field_64356 = true;
            McCompat.markVelocityDirty(bot);
            VexLog.detail(
               vexbot.VexBot.LOGGER,
               "[TridentMace] {} LAUNCH strength={} pitch={} yaw={} delta {} -> {}",
               bot.method_5820(),
               strengthx,
               pitch,
               yaw,
               before,
               bot.method_18798()
            );
            bot.method_40126(20, 8.0F, stack);
            if (bot.method_24828()) {
               bot.method_5784(class_1313.field_6308, new class_243(0.0, 1.1999999, 0.0));
            }

            strength.method_43129(null, bot, (class_3414)class_3417.field_14717.comp_349(), class_3419.field_15248, 1.0F, 1.0F);
            bot.method_6021();
            return true;
         }
      } else {
         return false;
      }
   }

   static boolean mayRiptide(class_3222 bot) {
      vexbot.EffectiveSettings es = vexbot.EffectiveSettings.of(bot.method_5820());
      return es.riptideAnywhere()
         ? true
         : bot.method_5799() || bot.method_5721() || bot.method_51469() != null && bot.method_51469().method_8520(bot.method_24515());
   }

   private void faceTowardTarget(class_1309 target, boolean steering) {
      float[] look = BotMath.diveLookAngles(
         this.bot.method_36454(),
         target.method_23317() - this.bot.method_33571().field_1352,
         target.method_23318() + target.method_17682() * 0.35 - this.bot.method_23320(),
         target.method_23321() - this.bot.method_33571().field_1350,
         steering
      );
      float yaw = look[0];
      float pitch = look[1];
      this.bot.method_36456(yaw);
      this.bot.method_36457(pitch);
      this.bot.field_6241 = yaw;
   }

   private void driftToward(class_1309 target) {
      String name = this.bot.method_5820();
      double dist = this.bot.method_5739(target);
      if (dist > 1.5) {
         BotCommands.moveToward(this.server, this.bot, target.method_23317() - this.bot.method_23317(), target.method_23321() - this.bot.method_23321());
         this.bot.method_5728(dist > 3.0);
      } else {
         BotCommands.stopMoving(this.server, name);
         this.bot.method_5728(false);
      }
   }

   private boolean comboItemsPresent() {
      return findRiptideTridentSlot(this.bot) >= 0 && findMaceSlot(this.bot) >= 0;
   }

   private void enterPhase(TridentMaceController.Phase next) {
      VexLog.detail(
         vexbot.VexBot.LOGGER,
         "[TridentMace] {} phase {} -> {} (chargeTicks={}, riptidesLeft={}, onGround={})",
         this.bot.method_5820(),
         this.phase,
         next,
         this.chargeTicks,
         this.riptidesLeft,
         this.bot.method_24828()
      );
      this.phase = next;
      this.phaseTick = 0;
   }

   private void abort() {
      if (this.bot.method_6115()) {
         this.bot.method_6075();
      }

      InventoryUtils.select(this.bot.method_31548(), this.prevSlot);
      this.cooldown = 70;
      this.riptidesLeft = 0;
      this.riptideCooldown = 0;
      this.chargeTicks = 0;
      this.enterPhase(TridentMaceController.Phase.IDLE);
   }

   private int findAxeSlot() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 9; i++) {
         if (inv.method_5438(i).method_31573(class_3489.field_42612)) {
            return i;
         }
      }

      return -1;
   }

   private static int findRiptideTridentSlot(class_3222 bot) {
      int first = InventoryWatcher.find(bot, class_1802.field_8547);
      if (first >= 0 && first < 9) {
         class_1661 inv = bot.method_31548();

         for (int i = 0; i < 9; i++) {
            class_1799 s = inv.method_5438(i);
            if (s.method_31574(class_1802.field_8547) && EnchantmentUtils.hasEnchantAtLeast(s, "riptide", 3)) {
               return i;
            }
         }

         return -1;
      } else {
         return -1;
      }
   }

   private static int findMaceSlot(class_3222 bot) {
      class_1661 inv = bot.method_31548();

      for (int i = 0; i < 9; i++) {
         if (inv.method_5438(i).method_31574(class_1802.field_49814)) {
            return i;
         }
      }

      return -1;
   }

   private static enum Phase {
      IDLE,
      CHARGING,
      RIPTIDE_UP,
      RIPTIDE_DIVE,
      SMASHING;
   }
}
