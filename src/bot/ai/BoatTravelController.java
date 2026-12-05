package vexbot.bot.ai;

import java.util.List;
import net.minecraft.class_10255;
import net.minecraft.class_1268;
import net.minecraft.class_1309;
import net.minecraft.class_1542;
import net.minecraft.class_1661;
import net.minecraft.class_1749;
import net.minecraft.class_1799;
import net.minecraft.class_2338;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_3222;
import net.minecraft.class_3486;
import net.minecraft.class_3532;
import net.minecraft.server.MinecraftServer;
import vexbot.compat.McCompat;
import vexbot.util.BotCommands;
import vexbot.util.InventoryUtils;

public final class BoatTravelController {
   private static final double MIN_DIST = 6.0;
   private static final double MAX_DIST = 32.0;
   private static final double MAX_DY = 2.5;
   private static final int WATER_SAMPLES = 5;
   private static final double ARRIVE_DIST = 3.5;
   private static final double LEAD_ARRIVE = 2.0;
   private static final double BOAT_SPEED = 0.35;
   private static final int MAX_LEAD_TICKS = 40;
   private static final double LEAD_EXTRA = 1.5;
   private static final int DRIVE_STUCK_TICKS = 80;
   private static final int MOUNT_TIMEOUT = 20;
   private static final int PICKUP_TIMEOUT = 20;
   private static final double FIGHT_FIRST = 4.5;
   private static final int ABORT_COOLDOWN = 200;
   private static final int DONE_COOLDOWN = 60;
   private final class_3222 bot;
   private final MinecraftServer server;
   private final String botName;
   private BoatTravelController.Phase phase = null;
   private class_10255 boat = null;
   private int phaseTicks = 0;
   private int cooldown = 0;
   private double bestDist = Double.POSITIVE_INFINITY;
   private int noProgress = 0;
   private class_243 breakPos = null;
   private class_243 lastTargetPos = null;
   private class_243 targetVel = class_243.field_1353;

   public BoatTravelController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
      this.botName = bot.method_5820();
   }

   public boolean isActive() {
      return this.phase != null;
   }

   public void reset() {
      if (this.phase != null) {
         BotCommands.stopMoving(this.server, this.botName);
         if (this.bot.method_5854() instanceof class_10255 b) {
            this.bot.method_5848();
            this.scuttle(b);
         } else if (this.boat != null && this.boat.method_5805()) {
            this.scuttle(this.boat);
         }
      }

      this.phase = null;
      this.boat = null;
      this.phaseTicks = 0;
      this.bestDist = Double.POSITIVE_INFINITY;
      this.noProgress = 0;
      this.breakPos = null;
      this.lastTargetPos = null;
      this.targetVel = class_243.field_1353;
   }

   public boolean tick(class_1309 target, double dist) {
      if (this.cooldown > 0) {
         this.cooldown--;
      }

      if (target != null && target.method_5805()) {
         this.trackTarget(target);
         if (this.phase == null) {
            if (this.cooldown > 0 || dist < 6.0 || dist > 32.0) {
               return false;
            }

            if (Math.abs(target.method_23318() - this.bot.method_23318()) > 2.5) {
               return false;
            }

            if (!this.bot.method_24828() && !this.bot.method_5799()) {
               return false;
            }

            if (this.findBoatItemSlot() < 0) {
               return false;
            }

            if (!this.openWaterToward(target)) {
               return false;
            }

            this.phase = BoatTravelController.Phase.PLACE;
            this.phaseTicks = 0;
         }

         this.phaseTicks++;
         switch (this.phase) {
            case PLACE:
               this.tickPlace(target);
               break;
            case MOUNT:
               this.tickMount();
               break;
            case DRIVE:
               this.tickDrive(target);
               break;
            case BREAK:
               this.tickBreak();
               break;
            case PICKUP:
               this.tickPickup(target);
         }

         return this.phase != null;
      } else {
         this.reset();
         return false;
      }
   }

   private void tickPlace(class_1309 target) {
      BotCommands.stopMoving(this.server, this.botName);
      int slot = this.findBoatItemSlot();
      if (slot < 0) {
         this.abort();
      } else {
         this.faceToward(target.method_73189(), 30.0F);
         class_1268 hand = class_1268.field_5808;
         if (slot == 40) {
            hand = class_1268.field_5810;
         } else {
            class_1661 inv = this.bot.method_31548();
            InventoryUtils.select(inv, InventoryUtils.moveToHotbarSafe(inv, slot));
         }

         class_1799 stack = hand == class_1268.field_5810 ? this.bot.method_6079() : this.bot.method_6047();
         if (stack.method_7909() instanceof class_1749) {
            McCompat.swing(this.bot, hand);
            this.bot.field_13974.method_14256(this.bot, this.bot.method_51469(), stack, hand);
         }

         this.phase = BoatTravelController.Phase.MOUNT;
         this.phaseTicks = 0;
      }
   }

   private void tickMount() {
      class_10255 b = this.nearestEmptyBoat(4.0, this.phaseTicks + 5);
      if (b != null && this.bot.method_5873(b, true, true)) {
         this.boat = b;
         this.phase = BoatTravelController.Phase.DRIVE;
         this.phaseTicks = 0;
         this.bestDist = Double.POSITIVE_INFINITY;
         this.noProgress = 0;
      } else {
         if (this.phaseTicks > 20) {
            this.abort();
         }
      }
   }

   private void tickDrive(class_1309 target) {
      if (this.bot.method_5854() instanceof class_10255 b) {
         this.boat = b;
         double dist = this.bot.method_5739(target);
         if (dist < this.bestDist - 0.25) {
            this.bestDist = dist;
            this.noProgress = 0;
         } else if (++this.noProgress > 80) {
            this.disembark();
            return;
         }

         class_243 lead = this.leadPoint(target, dist);
         double toLead = Math.hypot(lead.field_1352 - b.method_23317(), lead.field_1350 - b.method_23321());
         if (!(dist <= 3.5) && (!(toLead <= 2.0) || !(dist <= 8.0)) && !this.shoreAhead(b, lead)) {
            double dx = lead.field_1352 - b.method_23317();
            double dz = lead.field_1350 - b.method_23321();
            float desiredYaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
            float diff = class_3532.method_15393(desiredYaw - b.method_36454());
            float strafe = diff < -5.0F ? 1.0F : (diff > 5.0F ? -1.0F : 0.0F);
            BotCommands.setMovement(this.server, this.botName, 1.0F, strafe);
            this.faceToward(target.method_73189(), 10.0F);
         } else {
            this.disembark();
         }
      } else {
         this.phase = this.boat != null && this.boat.method_5805() ? BoatTravelController.Phase.BREAK : null;
         if (this.phase == null) {
            this.cooldown = 200;
         }

         this.phaseTicks = 0;
      }
   }

   private void tickBreak() {
      BotCommands.stopMoving(this.server, this.botName);
      if (this.boat != null && this.boat.method_5805()) {
         this.faceToward(this.boat.method_73189(), 25.0F);
         this.breakPos = this.boat.method_73189();
         float dmg = 15.0F;
         int tool = this.findBoatBreakTool();
         if (tool >= 0) {
            class_1661 inv = this.bot.method_31548();
            InventoryUtils.select(inv, InventoryUtils.moveToHotbarSafe(inv, tool));
            dmg = WeaponSelector.getType(inv.method_5438(InventoryUtils.selected(inv))) == WeaponSelector.WeaponType.AXE ? 45.0F : 25.0F;
         }

         if (this.phaseTicks % 4 == 1) {
            McCompat.swing(this.bot, class_1268.field_5808);
            this.boat.method_64397(this.bot.method_51469(), this.bot.method_51469().method_48963().method_48802(this.bot), dmg);
         }

         if (this.phaseTicks > 40) {
            this.boat = null;
            this.finish();
         }
      } else {
         this.phase = BoatTravelController.Phase.PICKUP;
         this.phaseTicks = 0;
      }
   }

   private int findBoatBreakTool() {
      class_1661 inv = this.bot.method_31548();
      int sword = -1;

      for (int i = 0; i < 36; i++) {
         WeaponSelector.WeaponType t = WeaponSelector.getType(inv.method_5438(i));
         if (t == WeaponSelector.WeaponType.AXE) {
            return i;
         }

         if (t == WeaponSelector.WeaponType.SWORD && sword < 0) {
            sword = i;
         }
      }

      return sword;
   }

   private void tickPickup(class_1309 target) {
      class_1542 drop = this.ourBoatDrop();
      if (drop != null && this.phaseTicks <= 20 && !(this.bot.method_5739(target) <= 4.5)) {
         class_243 dpos = drop.method_73189();
         if (this.bot.method_73189().method_1022(dpos) > 1.1) {
            this.faceToward(dpos, 20.0F);
            BotCommands.setMovement(this.server, this.botName, 1.0F, 0.0F);
         } else {
            BotCommands.stopMoving(this.server, this.botName);
         }
      } else {
         this.finish();
      }
   }

   private void disembark() {
      class_10255 b = this.bot.method_5854() instanceof class_10255 vb ? vb : this.boat;
      BotCommands.stopMoving(this.server, this.botName);
      this.bot.method_5848();
      this.boat = b;
      this.phase = BoatTravelController.Phase.BREAK;
      this.phaseTicks = 0;
   }

   private void finish() {
      this.phase = null;
      this.boat = null;
      this.breakPos = null;
      this.cooldown = 60;
      BotCommands.stopMoving(this.server, this.botName);
   }

   private void abort() {
      this.phase = null;
      this.boat = null;
      this.cooldown = 200;
      BotCommands.stopMoving(this.server, this.botName);
   }

   private void scuttle(class_10255 b) {
      try {
         b.method_64397(this.bot.method_51469(), this.bot.method_51469().method_48963().method_48802(this.bot), 100.0F);
      } catch (Throwable var3) {
      }

      this.boat = null;
   }

   private boolean openWaterToward(class_1309 target) {
      double dx = target.method_23317() - this.bot.method_23317();
      double dz = target.method_23321() - this.bot.method_23321();
      double len = Math.sqrt(dx * dx + dz * dz);
      if (len < 0.001) {
         return false;
      } else {
         dx /= len;
         dz /= len;
         int water = 0;

         for (int i = 2; i <= 8; i++) {
            class_2338 p = class_2338.method_49637(this.bot.method_23317() + dx * i, this.bot.method_23318(), this.bot.method_23321() + dz * i);
            if (this.isWaterAt(p) || this.isWaterAt(p.method_10074()) || this.isWaterAt(p.method_10087(2))) {
               water++;
            }
         }

         return water >= 5;
      }
   }

   private boolean shoreAhead(class_10255 b, class_243 toward) {
      double dx = toward.field_1352 - b.method_23317();
      double dz = toward.field_1350 - b.method_23321();
      double len = Math.sqrt(dx * dx + dz * dz);
      if (len < 0.001) {
         return false;
      } else {
         dx /= len;
         dz /= len;
         class_2338 ahead = class_2338.method_49637(b.method_23317() + dx * 2.0, b.method_23318(), b.method_23321() + dz * 2.0);
         boolean landAhead = !this.isWaterAt(ahead)
            && !this.isWaterAt(ahead.method_10074())
            && !this.bot.method_51469().method_8320(ahead.method_10074()).method_26220(this.bot.method_51469(), ahead.method_10074()).method_1110();
         return landAhead || b.field_5976;
      }
   }

   private boolean isWaterAt(class_2338 p) {
      return this.bot.method_51469().method_8316(p).method_15767(class_3486.field_15517);
   }

   private int findBoatItemSlot() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 36; i++) {
         if (inv.method_5438(i).method_7909() instanceof class_1749) {
            return i;
         }
      }

      return this.bot.method_6079().method_7909() instanceof class_1749 ? 40 : -1;
   }

   private class_10255 nearestEmptyBoat(double r, int maxAge) {
      List<class_10255> boats = this.bot
         .method_51469()
         .method_8390(class_10255.class, this.bot.method_5829().method_1014(r), bx -> bx.method_5805() && bx.method_5685().isEmpty() && bx.field_6012 <= maxAge);
      class_10255 best = null;
      double bestD = Double.MAX_VALUE;

      for (class_10255 b : boats) {
         double d = this.bot.method_5858(b);
         if (d < bestD) {
            bestD = d;
            best = b;
         }
      }

      return best;
   }

   private class_1542 ourBoatDrop() {
      if (this.breakPos == null) {
         return null;
      } else {
         List<class_1542> items = this.bot
            .method_51469()
            .method_8390(
               class_1542.class,
               new class_238(this.breakPos, this.breakPos).method_1014(2.0),
               itx -> itx.method_5805() && itx.field_6012 < 60 && itx.method_6983().method_7909() instanceof class_1749
            );
         class_1542 best = null;
         double bestD = Double.MAX_VALUE;

         for (class_1542 it : items) {
            double d = it.method_73189().method_1025(this.breakPos);
            if (d < bestD) {
               bestD = d;
               best = it;
            }
         }

         return best;
      }
   }

   private void trackTarget(class_1309 target) {
      class_243 now = target.method_73189();
      if (this.lastTargetPos != null) {
         class_243 step = now.method_1020(this.lastTargetPos);
         if (step.method_37268() > 4.0) {
            step = class_243.field_1353;
         }

         this.targetVel = this.targetVel.method_1021(0.7).method_1019(step.method_1021(0.3));
      }

      this.lastTargetPos = now;
   }

   private class_243 leadPoint(class_1309 target, double dist) {
      class_243 pos = target.method_73189();
      double vx = this.targetVel.field_1352;
      double vz = this.targetVel.field_1350;
      double speed = Math.sqrt(vx * vx + vz * vz);
      if (speed < 0.03) {
         return pos;
      } else {
         double t = Math.min(40.0, dist / 0.35);
         return new class_243(pos.field_1352 + vx * t + vx / speed * 1.5, pos.field_1351, pos.field_1350 + vz * t + vz / speed * 1.5);
      }
   }

   private void faceToward(class_243 pos, float pitch) {
      double dx = pos.field_1352 - this.bot.method_23317();
      double dz = pos.field_1350 - this.bot.method_23321();
      float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
      this.bot.method_36456(yaw);
      this.bot.field_6241 = yaw;
      this.bot.method_36457(pitch);
   }

   private static enum Phase {
      PLACE,
      MOUNT,
      DRIVE,
      BREAK,
      PICKUP;
   }
}
