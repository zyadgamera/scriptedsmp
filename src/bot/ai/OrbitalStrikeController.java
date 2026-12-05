package vexbot.bot.ai;

import java.util.Locale;
import net.minecraft.class_1268;
import net.minecraft.class_1309;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1937;
import net.minecraft.class_243;
import net.minecraft.class_2487;
import net.minecraft.class_2561;
import net.minecraft.class_3222;
import net.minecraft.class_9279;
import net.minecraft.class_9334;
import net.minecraft.server.MinecraftServer;
import vexbot.compat.McCompat;
import vexbot.util.BotCommands;
import vexbot.util.ExplosionRules;
import vexbot.util.InventoryUtils;

public final class OrbitalStrikeController {
   private static final int CONFIRM_DELAY = 4;
   private static final int CONFIRM_TRIES = 3;
   private static final int SURVIVE_TICKS = 60;
   private static final int COOLDOWN = 200;
   private final class_3222 bot;
   private final MinecraftServer server;
   private final String botName;
   private OrbitalStrikeController.Phase phase = OrbitalStrikeController.Phase.IDLE;
   private int phaseTick = 0;
   private int cooldown = 0;
   private int runTicks = 0;
   private class_243 strikePos = null;
   private OrbitalStrikeController.Kind confirmKind = null;
   private class_1309 confirmTarget = null;
   private int confirmTries = 0;
   private static final int HOLD_TICKS = 4;
   private int holdTicks;
   private OrbitalStrikeController.Kind holdKind;
   private class_1309 holdTarget;

   public OrbitalStrikeController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
      this.botName = bot.method_5820();
   }

   public boolean isActive() {
      return this.phase != OrbitalStrikeController.Phase.SURVIVE || this.phaseTick > 0;
   }

   public void reset() {
      if (this.phase == OrbitalStrikeController.Phase.SURVIVE && this.bot.method_6115()) {
         this.bot.method_6021();
      }

      if (this.phase == OrbitalStrikeController.Phase.RUN) {
         BotCommands.stopMoving(this.server, this.botName);
      }

      this.strikePos = null;
      this.confirmKind = null;
      this.confirmTarget = null;
      this.holdKind = null;
      this.holdTarget = null;
      this.phase = OrbitalStrikeController.Phase.IDLE;
      this.phaseTick = 0;
   }

   public boolean tick(class_1309 target, double dist) {
      if (this.cooldown > 0) {
         this.cooldown--;
      }

      if (this.phase == OrbitalStrikeController.Phase.SURVIVE) {
         return this.tickSurvive();
      } else if (this.phase == OrbitalStrikeController.Phase.RUN) {
         return this.tickRun();
      } else if (this.phase == OrbitalStrikeController.Phase.CONFIRM) {
         return this.tickConfirm();
      } else if (this.phase == OrbitalStrikeController.Phase.HOLD) {
         return this.tickHold();
      } else if (target != null && target.method_5805() && this.cooldown <= 0) {
         int slot = this.findOrbitalRodSlot();
         if (slot < 0) {
            return false;
         } else {
            OrbitalStrikeController.Kind kind = kindOf(this.bot.method_31548().method_5438(slot));
            boolean aim = kind.aimed();
            if (kind.overworldOnly && this.bot.method_51469().method_27983() != class_1937.field_25179) {
               return false;
            } else if (dist < kind.minDist || dist > kind.maxDist) {
               return false;
            } else if (aim && !this.bot.method_6057(target)) {
               return false;
            } else {
               class_1661 inv = this.bot.method_31548();
               InventoryUtils.select(inv, InventoryUtils.moveToHotbarSafe(inv, slot));
               BotCommands.stopMoving(this.server, this.botName);
               this.aimAt(kind, target);
               class_1799 rod = this.bot.method_6047();
               if (rod.method_31574(class_1802.field_8378)) {
                  McCompat.swing(this.bot, class_1268.field_5808);
                  ExplosionRules.noteStrike(this.bot);
                  this.bot.field_13974.method_14256(this.bot, this.bot.method_51469(), rod, class_1268.field_5808);
               }

               this.cooldown = 200;
               if (stillCharged(this.bot.method_6047())) {
                  this.phase = OrbitalStrikeController.Phase.CONFIRM;
                  this.phaseTick = 0;
                  this.confirmKind = kind;
                  this.confirmTarget = target;
                  this.confirmTries = 0;
                  return true;
               } else {
                  return this.afterFire(kind, target);
               }
            }
         }
      } else {
         return false;
      }
   }

   private boolean afterFire(OrbitalStrikeController.Kind kind, class_1309 target) {
      if (kind.aimed()) {
         this.phase = OrbitalStrikeController.Phase.HOLD;
         this.holdTicks = 4;
         this.holdKind = kind;
         this.holdTarget = target;
         return true;
      } else {
         return this.afterHold(kind, target);
      }
   }

   private boolean tickHold() {
      BotCommands.stopMoving(this.server, this.botName);
      if (this.holdTarget != null && this.holdTarget.method_5805()) {
         this.aimAt(this.holdKind, this.holdTarget);
      }

      if (--this.holdTicks > 0) {
         return true;
      } else {
         OrbitalStrikeController.Kind kind = this.holdKind;
         class_1309 target = this.holdTarget;
         this.holdKind = null;
         this.holdTarget = null;
         this.phase = OrbitalStrikeController.Phase.IDLE;
         return target == null ? false : this.afterHold(kind, target);
      }
   }

   private boolean afterHold(OrbitalStrikeController.Kind kind, class_1309 target) {
      boolean aim = kind.aimed();
      if (kind.runTicks > 0) {
         this.phase = OrbitalStrikeController.Phase.RUN;
         this.runTicks = kind.runTicks;
         this.strikePos = target.method_73189();
         return true;
      } else if (aim) {
         return true;
      } else {
         this.phase = OrbitalStrikeController.Phase.SURVIVE;
         this.phaseTick = 0;
         return true;
      }
   }

   private static boolean stillCharged(class_1799 rod) {
      if (orbitalPlusMode(rod) != null) {
         return true;
      } else if (!rod.method_7960() && rod.method_31574(class_1802.field_8378)) {
         class_9279 cd = (class_9279)rod.method_58694(class_9334.field_49628);
         return cd != null && cannonRodName(rod, cd.method_57461()) != null;
      } else {
         return false;
      }
   }

   private boolean tickConfirm() {
      this.phaseTick++;
      BotCommands.stopMoving(this.server, this.botName);
      class_1309 target = this.confirmTarget;
      OrbitalStrikeController.Kind kind = this.confirmKind;
      class_1799 rod = this.bot.method_6047();
      if (target == null || kind == null || !target.method_5805()) {
         this.phase = OrbitalStrikeController.Phase.IDLE;
         this.confirmKind = null;
         this.confirmTarget = null;
         return false;
      } else if (!stillCharged(rod)) {
         this.phase = OrbitalStrikeController.Phase.IDLE;
         this.confirmKind = null;
         this.confirmTarget = null;
         return this.afterFire(kind, target);
      } else {
         this.aimAt(kind, target);
         if (this.phaseTick % 4 != 0) {
            return true;
         } else if (this.confirmTries++ >= 3) {
            this.phase = OrbitalStrikeController.Phase.IDLE;
            this.confirmKind = null;
            this.confirmTarget = null;
            return false;
         } else {
            McCompat.swing(this.bot, class_1268.field_5808);
            ExplosionRules.noteStrike(this.bot);
            this.bot.field_13974.method_14256(this.bot, this.bot.method_51469(), rod, class_1268.field_5808);
            return true;
         }
      }
   }

   private boolean tickSurvive() {
      this.phaseTick++;
      BotCommands.stopMoving(this.server, this.botName);
      this.bot.method_5728(false);
      int shieldSlot = this.findShieldSlot();
      if (shieldSlot >= 0) {
         class_1661 inv = this.bot.method_31548();
         InventoryUtils.select(inv, InventoryUtils.moveToHotbarSafe(inv, shieldSlot));
         this.bot.method_36457(90.0F);
         this.bot.field_6241 = this.bot.method_36454();
         if (!this.bot.method_6115()) {
            this.bot.method_6019(class_1268.field_5808);
         }
      }

      if (this.phaseTick >= 60) {
         if (this.bot.method_6115()) {
            this.bot.method_6021();
         }

         this.phase = OrbitalStrikeController.Phase.IDLE;
         this.phaseTick = 0;
         return false;
      } else {
         return true;
      }
   }

   private boolean tickRun() {
      if (--this.runTicks > 0 && this.strikePos != null) {
         double dx = this.bot.method_23317() - this.strikePos.field_1352;
         double dz = this.bot.method_23321() - this.strikePos.field_1350;
         float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
         this.bot.method_36456(yaw);
         this.bot.field_6241 = yaw;
         this.bot.method_36457(0.0F);
         this.bot.method_5728(true);
         BotCommands.setMovement(this.server, this.botName, 1.0F, 0.0F);
         return true;
      } else {
         BotCommands.stopMoving(this.server, this.botName);
         this.phase = OrbitalStrikeController.Phase.IDLE;
         this.strikePos = null;
         return false;
      }
   }

   private int findOrbitalRodSlot() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 36; i++) {
         if (isOrbitalRod(inv.method_5438(i))) {
            return i;
         }
      }

      return -1;
   }

   public static boolean isOrbitalRod(class_1799 st) {
      if (!st.method_7960() && st.method_31574(class_1802.field_8378)) {
         class_9279 cd = (class_9279)st.method_58694(class_9334.field_49628);
         if (cd == null) {
            return false;
         } else {
            class_2487 t = cd.method_57461();
            if (cannonRodName(st, t) != null) {
               return true;
            } else if (orbitalPlusMode(t) != null) {
               return true;
            } else {
               for (String k : t.method_10541()) {
                  String lk = k.toLowerCase(Locale.ROOT);
                  if (lk.startsWith("stab") || lk.startsWith("nuke") || lk.startsWith("c_nuke")) {
                     return true;
                  }
               }

               return false;
            }
         }
      } else {
         return false;
      }
   }

   private static String cannonRodName(class_1799 st, class_2487 t) {
      if (!t.method_10545("Orbital_Cannon") && !t.method_10545("wolf_cannon")) {
         return null;
      } else {
         class_2561 name = (class_2561)st.method_58694(class_9334.field_49631);
         if (name == null) {
            return null;
         } else {
            String var3 = name.getString();

            return switch (var3) {
               case "Nuke Shot", "Stab Shot", "Law-Nuke Shot", "Wither Nuke Shot", "Arrow Shot", "Wolf Rod" -> name.getString();
               default -> null;
            };
         }
      }
   }

   private static String orbitalPlusMode(class_1799 st) {
      if (!st.method_7960() && st.method_31574(class_1802.field_8378)) {
         class_9279 cd = (class_9279)st.method_58694(class_9334.field_49628);
         return cd == null ? null : orbitalPlusMode(cd.method_57461());
      } else {
         return null;
      }
   }

   private static String orbitalPlusMode(class_2487 t) {
      String mode = t.method_68564("OrbitalMode", "");

      return switch (mode) {
         case "stab", "nuke", "railgun", "wolf" -> mode;
         default -> null;
      };
   }

   private static OrbitalStrikeController.Kind kindOf(class_1799 st) {
      class_9279 cd = (class_9279)st.method_58694(class_9334.field_49628);
      class_2487 t = cd == null ? new class_2487() : cd.method_57461();
      String plus = orbitalPlusMode(t);
      if (plus != null) {
         return switch (plus) {
            case "nuke" -> OrbitalStrikeController.Kind.OPLUS_NUKE;
            case "stab" -> OrbitalStrikeController.Kind.OPLUS_STAB;
            case "railgun" -> OrbitalStrikeController.Kind.OPLUS_RAILGUN;
            default -> OrbitalStrikeController.Kind.OPLUS_WOLF;
         };
      } else {
         String cannon = cannonRodName(st, t);
         if (cannon != null) {
            return switch (cannon) {
               case "Stab Shot" -> OrbitalStrikeController.Kind.STAB;
               case "Wither Nuke Shot" -> OrbitalStrikeController.Kind.WITHER_NUKE;
               case "Arrow Shot" -> OrbitalStrikeController.Kind.ARROW;
               case "Wolf Rod" -> OrbitalStrikeController.Kind.WOLF;
               default -> OrbitalStrikeController.Kind.NUKE;
            };
         } else {
            return isAimRod(st) ? OrbitalStrikeController.Kind.STEPAN_AIM : OrbitalStrikeController.Kind.STEPAN_SELF;
         }
      }
   }

   private static boolean isAimRod(class_1799 st) {
      class_9279 cd = (class_9279)st.method_58694(class_9334.field_49628);
      if (cd == null) {
         return false;
      } else {
         for (String k : cd.method_57461().method_10541()) {
            if (k.toLowerCase(Locale.ROOT).contains("aim")) {
               return true;
            }
         }

         return false;
      }
   }

   private int findShieldSlot() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 36; i++) {
         if (inv.method_5438(i).method_31574(class_1802.field_8255)) {
            return i;
         }
      }

      return -1;
   }

   private void aimAt(OrbitalStrikeController.Kind kind, class_1309 target) {
      if (kind.atEntity()) {
         this.faceEntity(target);
      } else if (kind.aimed()) {
         this.faceGroundAt(target);
      } else {
         this.faceCastForward();
      }
   }

   private void faceEntity(class_1309 target) {
      double dx = target.method_23317() - this.bot.method_23317();
      double dy = target.method_23320() - this.bot.method_23320();
      double dz = target.method_23321() - this.bot.method_23321();
      double horiz = Math.sqrt(dx * dx + dz * dz);
      this.bot.method_36456((float)Math.toDegrees(Math.atan2(-dx, dz)));
      this.bot.method_36457((float)(-Math.toDegrees(Math.atan2(dy, Math.max(horiz, 0.001)))));
      this.bot.field_6241 = this.bot.method_36454();
   }

   private void faceGroundAt(class_1309 target) {
      double dx = target.method_23317() - this.bot.method_23317();
      double dy = target.method_23318() - 0.1 - this.bot.method_23320();
      double dz = target.method_23321() - this.bot.method_23321();
      double horiz = Math.sqrt(dx * dx + dz * dz);
      this.bot.method_36456((float)Math.toDegrees(Math.atan2(-dx, dz)));
      this.bot.method_36457((float)(-Math.toDegrees(Math.atan2(dy, Math.max(horiz, 0.001)))));
      this.bot.field_6241 = this.bot.method_36454();
   }

   private void faceCastForward() {
      this.bot.method_36457(0.0F);
      this.bot.field_6241 = this.bot.method_36454();
   }

   private static enum Kind {
      STEPAN_AIM(0.0, 40.0, 0, false),
      STEPAN_SELF(0.0, 10.0, 0, false),
      NUKE(32.0, 64.0, 110, true),
      WITHER_NUKE(32.0, 64.0, 80, false),
      STAB(12.0, 64.0, 40, true),
      ARROW(6.0, 48.0, 0, true),
      WOLF(6.0, 48.0, 0, true),
      OPLUS_NUKE(48.0, 96.0, 100, false),
      OPLUS_STAB(12.0, 96.0, 40, false),
      OPLUS_RAILGUN(8.0, 64.0, 0, false),
      OPLUS_WOLF(0.0, 24.0, 0, false);

      final double minDist;
      final double maxDist;
      final int runTicks;
      final boolean overworldOnly;

      private Kind(double minDist, double maxDist, int runTicks, boolean overworldOnly) {
         this.minDist = minDist;
         this.maxDist = maxDist;
         this.runTicks = runTicks;
         this.overworldOnly = overworldOnly;
      }

      boolean aimed() {
         return this != STEPAN_SELF;
      }

      boolean atEntity() {
         return this == OPLUS_RAILGUN;
      }
   }

   private static enum Phase {
      IDLE,
      CASTING,
      CONFIRM,
      HOLD,
      SURVIVE,
      RUN;
   }
}
