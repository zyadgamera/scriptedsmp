package vexbot.fakeplayer.bot;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.class_1297;
import net.minecraft.class_2168;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2382;
import net.minecraft.class_2398;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_3218;
import vexbot.fakeplayer.bot.pathing.MovementHelper;
import vexbot.fakeplayer.bot.pathing.PathFinder;
import vexbot.fakeplayer.bot.pathing.PathSettings;
import vexbot.i18n.VexText;
import vexbot.platform.Internals;

public class BotPathing {
   private final BotPlayer bot;
   private final BotPlayerActionPack actionPack;
   private final class_2168 source;
   private final PathSettings settings;
   private List<class_2338> path;
   private class_243 target;
   private int currentIndex;
   private int stuckTime;
   private class_243 lastPos;
   private boolean done;
   private boolean retrying;
   private class_2338 retryTarget;
   private int retryNextIndex;
   private double originalNodeDistance;
   private boolean pendingRecalc;
   private final class_1297 targetEntity;
   private int recalcCd;
   private class_243 lastRecalcTarget;
   private Set<class_2338> debugger;

   public BotPathing(BotPlayer bot, List<class_2338> path, class_243 target, class_2168 source, PathSettings settings) {
      this.bot = bot;
      this.actionPack = Internals.get().actionPack(bot);
      this.path = path;
      this.target = target;
      this.source = source;
      this.settings = settings;
      this.targetEntity = null;
      this.currentIndex = 0;
      this.stuckTime = 0;
      this.lastPos = bot.method_73189();
      this.lastRecalcTarget = target;
      this.initDebugNodes(path);
   }

   public BotPathing(BotPlayer bot, class_1297 targetEntity, class_2168 source, PathSettings settings) {
      this.bot = bot;
      this.actionPack = Internals.get().actionPack(bot);
      this.targetEntity = targetEntity;
      this.target = computeEntityTarget(targetEntity, settings, bot);
      this.source = source;
      this.settings = settings;
      this.currentIndex = 0;
      this.stuckTime = 0;
      this.lastPos = bot.method_73189();
      this.lastRecalcTarget = this.target;
      this.path = PathFinder.findPath(bot.method_51469(), bot.method_24515(), this.target, settings, bot);
      if (this.path == null) {
         this.path = List.of();
      }

      this.initDebugNodes(this.path);
   }

   public void recalcPath() {
      if (!this.done) {
         class_243 currentTarget = this.targetEntity != null ? this.targetEntity.method_73189() : this.target;
         List<class_2338> newPath = PathFinder.findPath(this.bot.method_51469(), this.bot.method_24515(), currentTarget, this.settings, this.bot);
         if (newPath != null && !newPath.isEmpty()) {
            this.path = newPath;
            this.currentIndex = 0;
            this.stuckTime = 0;
            this.initDebugNodes(newPath);
         }
      }
   }

   public void requestRecalc() {
      if (!this.done) {
         this.pendingRecalc = true;
      }
   }

   public void tick() {
      if (!this.done) {
         if (this.pendingRecalc && this.bot.method_24828()) {
            this.pendingRecalc = false;
            this.recalcPath();
         }

         class_243 botPos = this.bot.method_73189();
         if (this.updateTarget(botPos)) {
            this.advanceWaypoints(botPos);
            this.moveTowardGoal(botPos);
            this.tickDebugParticles();
            this.tickStuck(botPos);
         }
      }
   }

   private boolean updateTarget(class_243 botPos) {
      if (this.targetEntity != null) {
         if (this.targetEntity.method_31481()) {
            this.stop();
            this.source.method_9213(VexText.literal(this.bot.method_7334().name() + " lost target entity"));
            return false;
         }

         this.target = computeEntityTarget(this.targetEntity, this.settings, this.bot);
      }

      if (this.isWithinTarget(botPos)) {
         if (this.targetEntity != null && !this.settings.isStopFollowing()) {
            this.actionPack.setForward(0.0F);
            this.actionPack.setStrafing(0.0F);
            this.actionPack.setSprinting(false);
            class_243 eyePos = this.targetEntity.method_33571();
            this.actionPack.lookAt(eyePos);
            this.setVerticalLook(eyePos);
            return false;
         } else {
            this.stop();
            String msg = this.bot.method_7334().name() + " reached target" + (this.targetEntity != null ? " entity" : " position");
            this.source.method_9226(() -> VexText.literal(msg), false);
            return false;
         }
      } else {
         if (this.targetEntity != null) {
            this.tickEntityRecalc();
         } else if (this.currentIndex >= this.path.size()) {
            this.tryRecalcPath();
         }

         return true;
      }
   }

   private void tickEntityRecalc() {
      this.recalcCd--;
      if (this.recalcCd <= 0 || this.currentIndex >= this.path.size()) {
         this.tryRecalcPath();
         this.recalcCd = 20;
      }
   }

   private void tryRecalcPath() {
      if (this.lastRecalcTarget == null || !(this.lastRecalcTarget.method_1022(this.target) <= 2.0)) {
         List<class_2338> newPath = PathFinder.findPath(this.bot.method_51469(), this.bot.method_24515(), this.target, this.settings, this.bot);
         if (newPath != null && !newPath.isEmpty()) {
            this.path = newPath;
            this.currentIndex = 0;
            this.lastRecalcTarget = this.target;
            this.initDebugNodes(newPath);
         }
      }
   }

   private void advanceWaypoints(class_243 botPos) {
      while (this.currentIndex < this.path.size()) {
         class_2338 wp = this.path.get(this.currentIndex);
         double hDist = PathFinder.closestHDistToBlock(wp, botPos);
         double vDist = Math.abs(botPos.field_1351 - wp.method_10264());
         if (this.settings.isWithinNode(hDist, vDist)) {
            this.spawnDebugReached(wp);
            this.currentIndex++;
            continue;
         }
         break;
      }

      if (this.currentIndex < this.path.size()) {
         for (int i = Math.min(this.path.size() - 1, this.currentIndex + 3); i > this.currentIndex; i--) {
            class_2338 futureWp = this.path.get(i);
            double hDist = PathFinder.closestHDistToBlock(futureWp, botPos);
            double vDist = Math.abs(botPos.field_1351 - futureWp.method_10264());
            if (this.settings.isWithinNode(hDist, vDist)) {
               for (int j = this.currentIndex; j <= i; j++) {
                  this.spawnDebugReached(this.path.get(j));
               }

               this.currentIndex = i + 1;
               break;
            }
         }
      }

      if (this.currentIndex < this.path.size()) {
         for (int ix = this.currentIndex + 1; ix < this.path.size() && ix - this.currentIndex <= 2; ix++) {
            class_2338 candidate = this.path.get(ix);
            if (candidate.method_10264() < botPos.field_1351 - 0.5) {
               double hDist = PathFinder.closestHDistToBlock(candidate, botPos);
               if (hDist < 1.5) {
                  for (int j = this.currentIndex; j < ix; j++) {
                     this.spawnDebugReached(this.path.get(j));
                  }

                  this.currentIndex = ix;
               }
               break;
            }
         }
      }
   }

   private void moveTowardGoal(class_243 botPos) {
      if (this.currentIndex >= this.path.size()) {
         this.finalApproach(botPos);
      } else {
         class_2338 waypoint = this.path.get(this.currentIndex);
         if (isFullySubmerged(this.bot)) {
            this.swimToWaypoint(botPos, waypoint);
         } else if (isWading(this.bot)) {
            this.wadeToWaypoint(waypoint);
         } else {
            this.walkToWaypoint(botPos, waypoint);
         }
      }
   }

   private void swimToWaypoint(class_243 botPos, class_2338 waypoint) {
      class_243 waypointMid = class_243.method_24953(waypoint);
      this.actionPack.lookAt(waypointMid);
      this.setVerticalLook(waypointMid);
      this.actionPack.setForward(1.0F);
      this.actionPack.setStrafing(0.0F);
      this.actionPack.setSprinting(true);
      double dy = waypointMid.field_1351 - botPos.field_1351;
      double hDist = Math.sqrt(horizontalDistanceSq(botPos, waypointMid));
      boolean moreVertical = Math.abs(dy) > hDist;
      if (dy > 0.5) {
         this.bot.method_6100(true);
         if (moreVertical) {
            this.actionPack.setSneaking(false);
         }
      } else if (dy < -0.5) {
         this.bot.method_6100(false);
         if (moreVertical) {
            this.actionPack.setSneaking(true);
         }
      } else {
         this.bot.method_6100(false);
         this.actionPack.setSneaking(false);
      }
   }

   private void wadeToWaypoint(class_2338 waypoint) {
      class_243 waypointCenter = class_243.method_24955(waypoint);
      this.actionPack.setSneaking(false);
      this.bot.method_6100(false);
      this.actionPack.setForward(1.0F);
      this.actionPack.setStrafing(0.0F);
      this.actionPack.setSprinting(false);
      this.actionPack.lookAt(waypointCenter);
      this.setVerticalLook(waypointCenter);
   }

   private void walkToWaypoint(class_243 botPos, class_2338 waypoint) {
      class_243 waypointCenter = class_243.method_24955(waypoint);
      this.actionPack.setSneaking(false);
      this.bot.method_6100(false);
      class_243 lookHorizontal;
      if (this.currentIndex + 1 < this.path.size()) {
         lookHorizontal = class_243.method_24955((class_2382)this.path.get(this.currentIndex + 1));
      } else {
         lookHorizontal = this.targetEntity != null ? this.targetEntity.method_73189() : this.target;
      }

      class_243 verticalTarget = this.targetEntity != null ? this.targetEntity.method_33571() : waypointCenter;
      this.actionPack.lookAt(new class_243(lookHorizontal.field_1352, verticalTarget.field_1351, lookHorizontal.field_1350));
      this.setVerticalLook(verticalTarget);
      this.applyMoveType(false, botPos, waypoint);
      double dx = waypointCenter.field_1352 - botPos.field_1352;
      double dz = waypointCenter.field_1350 - botPos.field_1350;
      double toWaypointAngle = Math.atan2(-dx, dz);
      double facingAngle = Math.toRadians(this.bot.method_36454());
      double relativeAngle = toWaypointAngle - facingAngle;
      relativeAngle = Math.atan2(Math.sin(relativeAngle), Math.cos(relativeAngle));
      float forward = (float)Math.cos(relativeAngle);
      float strafe = (float)(-Math.sin(relativeAngle));
      this.actionPack.setForward(forward > 0.0F ? forward : 0.0F);
      this.actionPack.setStrafing(strafe);
      if (this.bot.method_24828()) {
         if (waypoint.method_10264() > botPos.field_1351 + 0.5) {
            this.bot.method_6043();
         } else if (this.isParkourJump(botPos, waypoint)) {
            this.actionPack.setSprinting(true);
            this.bot.method_6043();
         } else if (waypoint.method_10264() < botPos.field_1351 - 0.5 && this.settings.getMoveType() == PathSettings.MoveType.SPRINT_JUMP) {
            this.bot.method_6043();
         }
      }
   }

   private void finalApproach(class_243 botPos) {
      class_243 finalLook = this.targetEntity != null ? this.targetEntity.method_33571() : this.target;
      this.actionPack.lookAt(new class_243(this.target.field_1352, finalLook.field_1351, this.target.field_1350));
      this.setVerticalLook(finalLook);
      this.applyMoveType(true, botPos, null);
      this.actionPack.setStrafing(0.0F);
   }

   private void tickStuck(class_243 botPos) {
      if (this.retrying && this.currentIndex > this.retryNextIndex) {
         this.retrying = false;
         this.retryTarget = null;
         this.stuckTime = 0;
         this.settings.setNodeHorizontalDistance(this.originalNodeDistance);
      }

      if (horizontalDistanceSq(botPos, this.lastPos) < 0.001) {
         this.stuckTime++;
         if (this.stuckTime == 50) {
            this.actionPack.start(BotPlayerActionPack.ActionType.JUMP, BotPlayerActionPack.Action.once());
         }

         if (this.stuckTime > 100) {
            if (this.retrying) {
               this.retryTarget = null;
               this.settings.setNodeHorizontalDistance(this.originalNodeDistance);
               this.stop();
               this.source.method_9213(VexText.literal(this.bot.method_7334().name() + " got stuck while pathing"));
               return;
            }

            int prevIndex = Math.max(0, this.currentIndex - 1);
            this.retryTarget = this.path.get(prevIndex);
            this.retryNextIndex = this.currentIndex;
            this.currentIndex = prevIndex;
            this.retrying = true;
            this.stuckTime = 0;
            this.originalNodeDistance = this.settings.getNodeHorizontalDistance();
            this.settings.setNodeHorizontalDistance(this.originalNodeDistance / 2.0);
         }
      } else {
         this.stuckTime = 0;
      }

      this.lastPos = botPos;
   }

   private boolean isParkourJump(class_243 botPos, class_2338 waypoint) {
      int bx = (int)Math.floor(botPos.field_1352);
      int bz = (int)Math.floor(botPos.field_1350);
      int by = (int)Math.floor(botPos.field_1351);
      int wx = waypoint.method_10263();
      int wz = waypoint.method_10260();
      int wy = waypoint.method_10264();
      if (wy < by) {
         return false;
      } else {
         int dx = wx - bx;
         int dz = wz - bz;
         int dist = Math.abs(dx) + Math.abs(dz);
         if (dist < 2 || dist > 4) {
            return false;
         } else if (dx != 0 && dz != 0) {
            return false;
         } else {
            int stepDx = Integer.compare(dx, 0);
            int stepDz = Integer.compare(dz, 0);
            return !MovementHelper.canWalkOn(this.bot.method_51469(), bx + stepDx, by - 1, bz + stepDz, this.settings);
         }
      }
   }

   private static boolean isFullySubmerged(BotPlayer bot) {
      int feetX = (int)Math.floor(bot.method_23317());
      int feetY = (int)Math.floor(bot.method_23318());
      int feetZ = (int)Math.floor(bot.method_23321());
      int headY = (int)Math.floor(bot.method_23318() + bot.method_5751());
      return isSwimmableBlock(bot, feetX, feetY, feetZ) && isSwimmableBlock(bot, feetX, headY, feetZ);
   }

   private static boolean isWading(BotPlayer bot) {
      int feetX = (int)Math.floor(bot.method_23317());
      int feetY = (int)Math.floor(bot.method_23318());
      int feetZ = (int)Math.floor(bot.method_23321());
      return isSwimmableBlock(bot, feetX, feetY, feetZ);
   }

   private static boolean isSwimmableBlock(BotPlayer bot, int x, int y, int z) {
      class_2338 pos = new class_2338(x, y, z);
      class_2680 state = bot.method_51469().method_8320(pos);
      if (MovementHelper.isWater(bot.method_51469(), x, y, z)) {
         return true;
      } else {
         return !state.method_27852(class_2246.field_9993)
               && !state.method_27852(class_2246.field_10463)
               && !state.method_27852(class_2246.field_10376)
               && !state.method_27852(class_2246.field_10238)
            ? !state.method_26227().method_15769() && state.method_26220(bot.method_51469(), pos).method_1110()
            : true;
      }
   }

   private void setVerticalLook(class_243 lookTarget) {
      class_243 botEye = this.bot.method_33571();
      double dx = lookTarget.field_1352 - botEye.field_1352;
      double dy = lookTarget.field_1351 - botEye.field_1351;
      double dz = lookTarget.field_1350 - botEye.field_1350;
      double hDist = Math.sqrt(dx * dx + dz * dz);
      float pitch = (float)Math.toDegrees(-Math.atan2(dy, hDist));
      this.bot.method_36457(pitch);
   }

   private boolean shouldAllowJump(double hDistSqToTarget, class_2338 currentWaypoint) {
      if (hDistSqToTarget <= 100.0) {
         return false;
      } else if (currentWaypoint != null && this.currentIndex + 1 < this.path.size()) {
         class_2338 nextWaypoint = this.path.get(this.currentIndex + 1);
         return nextWaypoint.method_10264() == currentWaypoint.method_10264();
      } else {
         return true;
      }
   }

   private void applyMoveType(boolean finalApproach, class_243 botPos, class_2338 currentWaypoint) {
      if (finalApproach) {
         this.actionPack.setForward(1.0F);
         this.actionPack.setSprinting(false);
      } else {
         double hDistSq = horizontalDistanceSq(botPos, this.target);
         boolean nearTarget = hDistSq <= 25.0;
         boolean closeRange = hDistSq <= 100.0;
         switch (this.settings.getMoveType()) {
            case WALK:
               this.actionPack.setForward(1.0F);
               this.actionPack.setSprinting(false);
               this.actionPack.autoJump = false;
               break;
            case SPRINT:
               this.actionPack.setForward(1.0F);
               this.actionPack.setSprinting(!nearTarget);
               this.actionPack.autoJump = false;
               break;
            case SPRINT_JUMP:
               this.actionPack.setForward(1.0F);
               this.actionPack.setSprinting(!nearTarget);
               if (closeRange) {
                  this.actionPack.autoJump = true;
               } else {
                  this.actionPack.autoJump = false;
                  if (this.bot.method_24828() && this.shouldAllowJump(hDistSq, currentWaypoint)) {
                     this.bot.method_6043();
                  }
               }
         }
      }
   }

   private boolean isWithinTarget(class_243 botPos) {
      double hDist = Math.sqrt(horizontalDistanceSq(botPos, this.target));
      double vDist = Math.abs(botPos.field_1351 - this.target.field_1351);
      return this.settings.isWithinTarget(hDist, vDist);
   }

   private static class_243 computeEntityTarget(class_1297 entity, PathSettings settings, BotPlayer bot) {
      if (settings.getMaxVerticalDistance() < 0.0) {
         class_2338 start = entity.method_24515();
         class_3218 level = bot.method_51469();

         for (int dy = 0; dy <= 64; dy++) {
            class_2338 check = start.method_10087(dy);
            class_2680 state = level.method_8320(check);
            if (!state.method_26220(level, check).method_1110()) {
               return class_243.method_24955(check.method_10084());
            }
         }
      }

      return entity.method_73189();
   }

   private void initDebugNodes(List<class_2338> pathNodes) {
      if (!this.settings.isDebug()) {
         this.debugger = null;
      } else {
         if (this.debugger == null) {
            this.debugger = new LinkedHashSet<>();
         } else {
            this.debugger.clear();
         }

         if (pathNodes != null) {
            this.debugger.addAll(pathNodes);
         }
      }
   }

   private void tickDebugParticles() {
      if (this.debugger != null && !this.debugger.isEmpty()) {
         class_3218 serverLevel = this.bot.method_51469();

         for (class_2338 pos : this.debugger) {
            serverLevel.method_65096(
               class_2398.field_29643, pos.method_10263() + 0.5, pos.method_10264() + 0.25, pos.method_10260() + 0.5, 1, 0.0, 0.0, 0.0, 0.0
            );
         }

         if (this.retryTarget != null) {
            serverLevel.method_65096(
               class_2398.field_11211,
               this.retryTarget.method_10263() + 0.5,
               this.retryTarget.method_10264() + 0.25,
               this.retryTarget.method_10260() + 0.5,
               1,
               0.0,
               0.0,
               0.0,
               0.0
            );
         }
      }
   }

   private void spawnDebugReached(class_2338 pos) {
      if (this.debugger != null && this.debugger.remove(pos)) {
         class_3218 serverLevel = this.bot.method_51469();
         serverLevel.method_65096(class_2398.field_29642, pos.method_10263() + 0.5, pos.method_10264() + 0.5, pos.method_10260() + 0.5, 5, 0.2, 0.5, 0.2, 0.0);
      }
   }

   public void stop() {
      if (!this.done) {
         this.done = true;
         if (this.debugger != null) {
            this.debugger.clear();
         }

         this.actionPack.setForward(0.0F);
         this.actionPack.setStrafing(0.0F);
         this.actionPack.setSprinting(false);
         this.actionPack.setSneaking(false);
         this.actionPack.autoJump = false;
         this.bot.method_6100(false);
      }
   }

   public boolean isDone() {
      return this.done;
   }

   public class_1297 getTargetEntity() {
      return this.targetEntity;
   }

   public class_243 getTarget() {
      return this.target;
   }

   public boolean isEntityMode() {
      return this.targetEntity != null;
   }

   private static double horizontalDistanceSq(class_243 botPos, class_243 target) {
      double dx = botPos.field_1352 - target.field_1352;
      double dz = botPos.field_1350 - target.field_1350;
      return dx * dx + dz * dz;
   }
}
