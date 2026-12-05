package vexbot.fakeplayer.bot;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.StreamSupport;
import net.minecraft.class_1268;
import net.minecraft.class_1294;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_1316;
import net.minecraft.class_1533;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_238;
import net.minecraft.class_239;
import net.minecraft.class_241;
import net.minecraft.class_243;
import net.minecraft.class_265;
import net.minecraft.class_2680;
import net.minecraft.class_2735;
import net.minecraft.class_2846;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3532;
import net.minecraft.class_3726;
import net.minecraft.class_3965;
import net.minecraft.class_3966;
import net.minecraft.class_5134;
import net.minecraft.class_9334;
import net.minecraft.class_1269.class_9860;
import net.minecraft.class_1269.class_9861;
import net.minecraft.class_2183.class_2184;
import net.minecraft.class_2350.class_2351;
import net.minecraft.class_239.class_240;
import net.minecraft.class_2846.class_2847;
import vexbot.compat.McCompat;
import vexbot.fakeplayer.util.RayTrace;
import vexbot.platform.Internals;
import vexbot.util.HeadMotion;
import vexbot.util.WebDetect;

public class BotPlayerActionPack {
   public final class_3222 player;
   private final Map<BotPlayerActionPack.ActionType, BotPlayerActionPack.Action> actions = new EnumMap<>(BotPlayerActionPack.ActionType.class);
   private static final BotPlayerActionPack.ActionType[] ACTION_TYPES = BotPlayerActionPack.ActionType.values();
   private class_2338 currentBlock;
   private int blockHitDelay;
   private boolean isHittingBlock;
   private float curBlockDamageMP;
   public boolean autoJump = false;
   private int autoJumpTime;
   private boolean sneaking;
   private boolean sprinting;
   private float forward;
   private float strafing;
   private float appliedForward;
   private float appliedStrafing;
   private static final float MOVE_ACCEL = 0.22F;
   private static final float MOVE_DECEL = 0.8F;
   private long lastJumpOnceTick = -100L;
   private boolean jumping;
   private int vehicleJumpOverrideTicks = 0;
   private boolean clearJumpNextTick = false;
   private int jumpChargeAmount = 0;
   private int itemUseCooldown;
   private final List<BotPlayerActionPack.DelayedAction> pendingActions = new ArrayList<>();
   private BotPlayerActionPack.LookInterpolation lookInterpolation;
   private float speedScale = 1.0F;

   public BotPlayerActionPack(class_3222 playerIn) {
      this.player = playerIn;
      this.stopAll();
   }

   public void copyFrom(BotPlayerActionPack other) {
      this.actions.putAll(other.actions);
      this.currentBlock = other.currentBlock;
      this.blockHitDelay = other.blockHitDelay;
      this.isHittingBlock = other.isHittingBlock;
      this.curBlockDamageMP = other.curBlockDamageMP;
      this.sneaking = other.sneaking;
      this.sprinting = other.sprinting;
      this.forward = other.forward;
      this.strafing = other.strafing;
      this.appliedForward = other.appliedForward;
      this.appliedStrafing = other.appliedStrafing;
      this.itemUseCooldown = other.itemUseCooldown;
   }

   public BotPlayerActionPack start(BotPlayerActionPack.ActionType type, BotPlayerActionPack.Action action) {
      if (action.isContinuous) {
         BotPlayerActionPack.Action curent = this.actions.get(type);
         if (curent != null) {
            return this;
         }
      }

      BotPlayerActionPack.Action previous = this.actions.remove(type);
      if (previous != null) {
         type.stop(this.player, previous);
      }

      this.actions.put(type, action);
      return this;
   }

   public BotPlayerActionPack stop(BotPlayerActionPack.ActionType type) {
      BotPlayerActionPack.Action action = this.actions.remove(type);
      if (action != null) {
         action.ticksRemaining = -1;
         type.stop(this.player, action);
      }

      if (type == BotPlayerActionPack.ActionType.USE) {
         this.itemUseCooldown = 0;
         this.player.method_6075();
      }

      return this;
   }

   public BotPlayerActionPack setSneaking(boolean doSneak) {
      this.sneaking = doSneak;
      this.player.method_5660(doSneak);
      return this;
   }

   public BotPlayerActionPack setSprinting(boolean doSprint) {
      this.sprinting = doSprint;
      this.player.method_5728(doSprint);
      return this;
   }

   public BotPlayerActionPack setForward(float value) {
      this.forward = value;
      return this;
   }

   public BotPlayerActionPack setSpeedScale(float value) {
      this.speedScale = Math.max(0.1F, Math.min(1.0F, value));
      return this;
   }

   public BotPlayerActionPack setStrafing(float value) {
      this.strafing = value;
      return this;
   }

   public float getForward() {
      return this.forward;
   }

   public float getStrafing() {
      return this.strafing;
   }

   public BotPlayerActionPack look(class_2350 direction) {
      return switch (direction) {
         case field_11043 -> this.look(180.0F, 0.0F);
         case field_11035 -> this.look(0.0F, 0.0F);
         case field_11034 -> this.look(-90.0F, 0.0F);
         case field_11039 -> this.look(90.0F, 0.0F);
         case field_11036 -> this.look(this.player.method_36454(), -90.0F);
         case field_11033 -> this.look(this.player.method_36454(), 90.0F);
         default -> throw new MatchException(null, null);
      };
   }

   public BotPlayerActionPack look(class_241 rotation) {
      return this.look(rotation.field_1342, rotation.field_1343);
   }

   public BotPlayerActionPack look(float yaw, float pitch) {
      this.player.method_36456(yaw % 360.0F);
      this.player.method_36457(class_3532.method_15363(pitch, -90.0F, 90.0F));
      return this;
   }

   public BotPlayerActionPack lookAt(class_243 position) {
      this.player.method_5702(class_2184.field_9851, position);
      return this;
   }

   public BotPlayerActionPack turn(float yaw, float pitch) {
      return this.look(this.player.method_36454() + yaw, this.player.method_36455() + pitch);
   }

   public BotPlayerActionPack lookInterpolated(float targetYaw, float targetPitch, int ticks) {
      if (ticks <= 0) {
         return this.look(targetYaw, targetPitch);
      } else {
         float clampedPitch = class_3532.method_15363(targetPitch, -90.0F, 90.0F);
         this.lookInterpolation = new BotPlayerActionPack.LookInterpolation(
            targetYaw,
            clampedPitch,
            class_3532.method_15393(targetYaw - this.player.method_36454()) / ticks,
            (clampedPitch - this.player.method_36455()) / ticks,
            ticks
         );
         return this;
      }
   }

   public BotPlayerActionPack look(class_2350 direction, int ticks) {
      float targetYaw;
      float targetPitch;
      switch (direction) {
         case field_11043:
            targetYaw = 180.0F;
            targetPitch = 0.0F;
            break;
         case field_11035:
            targetYaw = 0.0F;
            targetPitch = 0.0F;
            break;
         case field_11034:
            targetYaw = -90.0F;
            targetPitch = 0.0F;
            break;
         case field_11039:
            targetYaw = 90.0F;
            targetPitch = 0.0F;
            break;
         case field_11036:
            targetYaw = this.player.method_36454();
            targetPitch = -90.0F;
            break;
         case field_11033:
            targetYaw = this.player.method_36454();
            targetPitch = 90.0F;
            break;
         default:
            return this;
      }

      return this.lookInterpolated(targetYaw, targetPitch, ticks);
   }

   public BotPlayerActionPack look(class_241 rotation, int ticks) {
      return this.lookInterpolated(rotation.field_1342, rotation.field_1343, ticks);
   }

   public BotPlayerActionPack turn(float yaw, float pitch, int ticks) {
      return this.lookInterpolated(this.player.method_36454() + yaw, this.player.method_36455() + pitch, ticks);
   }

   public BotPlayerActionPack lookAt(class_243 position, int ticks) {
      if (ticks <= 0) {
         return this.lookAt(position);
      } else {
         class_243 eye = this.player.method_33571();
         double dx = position.field_1352 - eye.field_1352;
         double dy = position.field_1351 - eye.field_1351;
         double dz = position.field_1350 - eye.field_1350;
         double dist = Math.sqrt(dx * dx + dz * dz);
         float yaw = class_3532.method_15393((float)(class_3532.method_15349(dz, dx) * (180.0 / Math.PI)) - 90.0F);
         float pitch = class_3532.method_15393((float)(-(class_3532.method_15349(dy, dist) * (180.0 / Math.PI))));
         return this.lookInterpolated(yaw, pitch, ticks);
      }
   }

   public void stopInterpolation() {
      this.lookInterpolation = null;
   }

   public BotPlayerActionPack stopMovement() {
      this.setSneaking(false);
      this.setSprinting(false);
      this.forward = 0.0F;
      this.strafing = 0.0F;
      return this;
   }

   public BotPlayerActionPack startOrExtender(BotPlayerActionPack.ActionType type, int ticks) {
      BotPlayerActionPack.Action current = this.actions.get(type);
      if (current != null && current.isContinuous) {
         current.ticksRemaining = ticks;
         return this;
      } else {
         BotPlayerActionPack.Action previous = this.actions.remove(type);
         if (previous != null) {
            type.stop(this.player, previous);
         }

         this.actions.put(type, BotPlayerActionPack.Action.continuous(ticks));
         return this;
      }
   }

   public BotPlayerActionPack stopAll() {
      for (BotPlayerActionPack.ActionType type : this.actions.keySet()) {
         type.stop(this.player, this.actions.get(type));
      }

      this.actions.clear();
      this.stopInterpolation();
      if (this.player instanceof BotPlayer bot) {
         bot.clearPathFollower();
      }

      this.appliedForward = 0.0F;
      this.appliedStrafing = 0.0F;
      return this.stopMovement();
   }

   public void onUpdate() {
      HeadMotion.withAim(this.player, this::tickActions);
   }

   private void tickActions() {
      if (this.autoJumpTime > 0) {
         this.autoJumpTime--;
         this.start(BotPlayerActionPack.ActionType.JUMP, BotPlayerActionPack.Action.once());
      }

      if (this.lookInterpolation != null) {
         this.lookInterpolation.ticksRemaining--;
         if (this.lookInterpolation.ticksRemaining == 0) {
            this.look(this.lookInterpolation.targetYaw, this.lookInterpolation.targetPitch);
            this.lookInterpolation = null;
         } else {
            this.player.method_36456(class_3532.method_15393(this.player.method_36454() + this.lookInterpolation.deltaYaw));
            this.player.method_36457(class_3532.method_15363(this.player.method_36455() + this.lookInterpolation.deltaPitch, -90.0F, 90.0F));
         }
      }

      if (!this.pendingActions.isEmpty()) {
         long currentTick = this.player.method_51469().method_8503().method_3780();
         Iterator<BotPlayerActionPack.DelayedAction> it = this.pendingActions.iterator();

         while (it.hasNext()) {
            BotPlayerActionPack.DelayedAction da = it.next();
            if (currentTick >= da.tick()) {
               da.action().run();
               it.remove();
            }
         }
      }

      for (BotPlayerActionPack.ActionType type : ACTION_TYPES) {
         BotPlayerActionPack.Action a = this.actions.get(type);
         if (a != null && a.done) {
            this.actions.remove(type);
         }
      }

      Boolean useAttempt = null;
      Boolean attackAttempt = null;

      for (BotPlayerActionPack.ActionType typex : ACTION_TYPES) {
         BotPlayerActionPack.Action action = this.actions.get(typex);
         if (action != null) {
            if (!Boolean.TRUE.equals(useAttempt) || typex != BotPlayerActionPack.ActionType.ATTACK) {
               Boolean actionStatus = action.tick(this, typex);
               if (actionStatus != null) {
                  if (typex == BotPlayerActionPack.ActionType.USE) {
                     useAttempt = actionStatus;
                  } else if (typex == BotPlayerActionPack.ActionType.ATTACK) {
                     attackAttempt = actionStatus;
                  }
               }
            }

            if (typex == BotPlayerActionPack.ActionType.ATTACK && Boolean.TRUE.equals(attackAttempt) && Boolean.FALSE.equals(useAttempt)) {
               BotPlayerActionPack.Action using = this.actions.get(BotPlayerActionPack.ActionType.USE);
               if (using != null) {
                  using.retry(this, BotPlayerActionPack.ActionType.USE);
               }
            }
         }
      }

      if (this.vehicleJumpOverrideTicks > 0) {
         this.player.method_6100(true);
         this.vehicleJumpOverrideTicks--;
         if (this.vehicleJumpOverrideTicks == 0) {
            this.clearJumpNextTick = true;
         }
      } else if (this.clearJumpNextTick) {
         this.player.method_6100(false);
         this.clearJumpNextTick = false;
      }

      boolean slowUse = this.player.method_6115() && !this.player.method_6030().method_57826(class_9334.field_63632);
      if (slowUse) {
         this.sprinting = false;
         this.player.method_5728(false);
      } else if ((this.forward != 0.0F || this.strafing != 0.0F)
         && !this.player.method_7344().method_75882()
         && !this.player.method_31549().field_7478
         && !this.player.method_5765()) {
         this.player.method_5728(false);
      } else if (this.sprinting) {
         this.player.method_5728(true);
      }

      float vel = this.sneaking ? 0.3F : 1.0F;
      vel *= slowUse ? 0.2F : 1.0F;
      vel *= this.speedScale;
      this.appliedForward = approachInput(this.appliedForward, this.forward);
      this.appliedStrafing = approachInput(this.appliedStrafing, this.strafing);
      if (this.appliedForward != 0.0F || this.player instanceof BotPlayer) {
         this.player.field_6250 = this.appliedForward * vel;
      }

      if (this.appliedStrafing != 0.0F || this.player instanceof BotPlayer) {
         this.player.field_6212 = this.appliedStrafing * vel;
      }

      if (this.player.method_31549().field_7479 && this.player instanceof BotPlayer) {
         double verticalSpeed = 0.15000000000000002;
         class_243 dm = this.player.method_18798();
         if (this.jumping && !this.sneaking) {
            this.player.method_18799(dm.method_1031(0.0, verticalSpeed, 0.0));
         } else if (this.sneaking && !this.jumping) {
            this.player.method_18799(dm.method_1031(0.0, -verticalSpeed, 0.0));
         }

         if (this.jumping && this.actions.get(BotPlayerActionPack.ActionType.JUMP) == null) {
            this.jumping = false;
         }
      }
   }

   private static float approachInput(float cur, float target) {
      if (cur == target) {
         return target;
      } else {
         float rate = Math.abs(target) > Math.abs(cur) ? 0.22F : 0.8F;
         return cur < target ? Math.min(cur + rate, target) : Math.max(cur - rate, target);
      }
   }

   public void updateAutoJump(float f, float g) {
      if (this.canAutoJump()) {
         class_243 startPos = this.player.method_73189();
         class_243 endPos = startPos.method_1031(f, 0.0, g);
         class_243 movement = new class_243(f, 0.0, g);
         float speed = this.player.method_6029();
         float movementLenSqr = (float)movement.method_1027();
         if (movementLenSqr <= 0.001F) {
            class_241 moveVector = new class_241(this.strafing, this.forward);
            float xInput = speed * moveVector.field_1343;
            float zInput = speed * moveVector.field_1342;
            float sin = class_3532.method_15374(this.player.method_36454() * (float) (Math.PI / 180.0));
            float cos = class_3532.method_15362(this.player.method_36454() * (float) (Math.PI / 180.0));
            movement = new class_243(xInput * cos - zInput * sin, movement.field_1351, zInput * cos + xInput * sin);
            movementLenSqr = (float)movement.method_1027();
            if (movementLenSqr <= 0.001F) {
               return;
            }
         }

         float invLen = class_3532.method_48119(movementLenSqr);
         class_243 movementDir = movement.method_1021(invLen);
         class_243 playerForward = this.player.method_5663();
         float forwardDot = (float)(playerForward.field_1352 * movementDir.field_1352 + playerForward.field_1350 * movementDir.field_1350);
         if (!(forwardDot < -0.15F)) {
            class_3726 collisionContext = class_3726.method_16195(this.player);
            class_2338 blockPos = class_2338.method_49637(this.player.method_23317(), this.player.method_5829().field_1325, this.player.method_23321());
            if (this.player.method_51469().method_8320(blockPos).method_26194(this.player.method_51469(), blockPos, collisionContext).method_1110()) {
               blockPos = blockPos.method_10084();
               if (this.player.method_51469().method_8320(blockPos).method_26194(this.player.method_51469(), blockPos, collisionContext).method_1110()) {
                  float maxStepHeight = 1.2F;
                  if (this.player.method_6059(class_1294.field_5913)) {
                     maxStepHeight += (Objects.requireNonNull(this.player.method_6112(class_1294.field_5913)).method_5578() + 1) * 0.75F;
                  }

                  float probeDistance = Math.max(speed * 7.0F, 1.0F / invLen);
                  class_243 probeEnd = endPos.method_1019(movementDir.method_1021(probeDistance));
                  float bbWidth = this.player.method_17681();
                  float bbHeight = this.player.method_17682();
                  class_238 searchBox = new class_238(startPos, probeEnd.method_1031(0.0, bbHeight, 0.0)).method_1009(bbWidth, 0.0, bbWidth);
                  class_243 raisedStart = startPos.method_1031(0.0, 0.51, 0.0);
                  class_243 raisedEnd = probeEnd.method_1031(0.0, 0.51, 0.0);
                  class_243 side = movementDir.method_1036(new class_243(0.0, 1.0, 0.0));
                  class_243 halfWidth = side.method_1021(bbWidth * 0.5F);
                  class_243 leftStart = raisedStart.method_1020(halfWidth);
                  class_243 leftEnd = raisedEnd.method_1020(halfWidth);
                  class_243 rightStart = raisedStart.method_1019(halfWidth);
                  class_243 rightEnd = raisedEnd.method_1019(halfWidth);
                  Iterable<class_265> collisions = this.player.method_51469().method_8600(this.player, searchBox);
                  Iterator<class_238> iterator = StreamSupport.stream(collisions.spliterator(), false)
                     .flatMap(shape -> shape.method_1090().stream())
                     .iterator();
                  float obstacleTopY = Float.MIN_VALUE;

                  while (iterator.hasNext()) {
                     class_238 hitBox = iterator.next();
                     if (hitBox.method_993(leftStart, leftEnd) || hitBox.method_993(rightStart, rightEnd)) {
                        obstacleTopY = (float)hitBox.field_1325;
                        class_243 center = hitBox.method_1005();
                        class_2338 obstaclePos = class_2338.method_49638(center);

                        for (int u = 1; u < maxStepHeight; u++) {
                           class_2338 abovePos = obstaclePos.method_10086(u);
                           class_265 aboveShape = this.player
                              .method_51469()
                              .method_8320(abovePos)
                              .method_26194(this.player.method_51469(), abovePos, collisionContext);
                           if (!aboveShape.method_1110()) {
                              obstacleTopY = (float)aboveShape.method_1105(class_2351.field_11052) + abovePos.method_10264();
                              if (obstacleTopY - this.player.method_23318() > maxStepHeight) {
                                 return;
                              }
                           }

                           if (u > 1) {
                              blockPos = blockPos.method_10084();
                              if (!this.player
                                 .method_51469()
                                 .method_8320(blockPos)
                                 .method_26194(this.player.method_51469(), blockPos, collisionContext)
                                 .method_1110()) {
                                 return;
                              }
                           }
                        }
                        break;
                     }
                  }

                  if (obstacleTopY != Float.MIN_VALUE) {
                     float stepHeight = (float)(obstacleTopY - this.player.method_23318());
                     if (stepHeight > 0.5F && stepHeight <= maxStepHeight) {
                        this.autoJumpTime = 1;
                     }
                  }
               }
            }
         }
      }
   }

   public void attemptAutoJump() {
      boolean wasAutoJump = this.autoJump;
      this.autoJump = true;
      this.updateAutoJump(0.0F, 0.0F);
      this.autoJump = wasAutoJump;
   }

   private boolean canAutoJump() {
      return this.autoJump
         && this.autoJumpTime <= 0
         && this.player.method_24828()
         && !this.player.method_5765()
         && (this.forward != 0.0F || this.strafing != 0.0F);
   }

   static class_239 getTarget(class_3222 player) {
      double blockReach = player.method_45325(class_5134.field_47758);
      double entityReach = player.method_45325(class_5134.field_47759);
      class_239 hit = RayTrace.rayTrace(player, 1.0F, blockReach, false);
      return hit.method_17783() == class_240.field_1332 ? hit : RayTrace.rayTrace(player, 1.0F, entityReach, false);
   }

   public void setSlot(int slot) {
      this.player.method_31548().method_61496(slot - 1);
      this.player.field_13987.method_14364(new class_2735(slot - 1));
   }

   private static boolean aimPastWeb(class_3222 player, class_3965 blockHit) {
      if (!player.method_51469().method_8320(blockHit.method_17777()).method_27852(class_2246.field_10343)) {
         return false;
      } else {
         double reach = player.method_45325(class_5134.field_47759);
         class_3966 behind = RayTrace.rayTraceEntities(player, 1.0F, reach, reach * reach);
         if (behind != null && behind.method_17782() instanceof class_1309 target) {
            class_243 p = WebDetect.clearAimPoint(player, target);
            if (p == null) {
               return false;
            } else {
               class_243 eye = player.method_33571();
               double dx = p.field_1352 - eye.field_1352;
               double dy = p.field_1351 - eye.field_1351;
               double dz = p.field_1350 - eye.field_1350;
               float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
               float pitch = (float)(-Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
               player.method_36456(yaw);
               player.method_5847(yaw);
               player.method_36457(pitch);
               return true;
            }
         } else {
            return false;
         }
      }
   }

   private static boolean consuming(class_3222 player) {
      if (!player.method_6115()) {
         return false;
      } else {
         class_1799 use = player.method_6030();
         return use.method_57826(class_9334.field_50075) || use.method_31574(class_1802.field_8574);
      }
   }

   private static void handleSpearStab(class_3222 player) {
      if (!(player.method_7261(0.5F) < 1.0F)) {
         player.field_13987.method_12066(new class_2846(class_2847.field_63165, player.method_24515(), player.method_5735()));
         player.method_14234();
      }
   }

   public static class Action {
      public boolean done = false;
      public final int limit;
      public final int interval;
      public final int offset;
      public final class_1268 hand;
      private int count;
      private int next;
      private final boolean isContinuous;
      private int ticksRemaining;

      private Action(int limit, int interval, int offset, boolean continuous, class_1268 hand, int ticksRemaining) {
         this.limit = limit;
         this.interval = interval;
         this.offset = offset;
         this.hand = hand;
         this.next = interval + offset;
         this.isContinuous = continuous;
         this.ticksRemaining = ticksRemaining;
      }

      public static BotPlayerActionPack.Action once() {
         return new BotPlayerActionPack.Action(1, 1, 0, false, null, -1);
      }

      public static BotPlayerActionPack.Action continuous() {
         return new BotPlayerActionPack.Action(-1, 1, 0, true, null, -1);
      }

      public static BotPlayerActionPack.Action continuous(int ticks) {
         return new BotPlayerActionPack.Action(-1, 1, 0, true, null, ticks);
      }

      public static BotPlayerActionPack.Action interval(int interval) {
         return new BotPlayerActionPack.Action(-1, interval, 0, false, null, -1);
      }

      public static BotPlayerActionPack.Action interval(int interval, int ticks) {
         return new BotPlayerActionPack.Action(-1, interval, 0, false, null, ticks);
      }

      public boolean resetMineCheck() {
         return !this.isContinuous || this.ticksRemaining > 0;
      }

      Boolean tick(BotPlayerActionPack actionPack, BotPlayerActionPack.ActionType type) {
         if (this.ticksRemaining > 0) {
            this.ticksRemaining--;
            if (this.ticksRemaining <= 0) {
               type.stop(actionPack.player, this);
               this.done = true;
               return null;
            }
         }

         this.next--;
         Boolean cancel = null;
         if (this.next <= 0) {
            if (this.interval == 1 && !this.isContinuous && (!type.preventSpectator || !actionPack.player.method_7325())) {
               type.inactiveTick(actionPack.player, this);
            }

            if (!type.preventSpectator || !actionPack.player.method_7325()) {
               cancel = type.execute(actionPack.player, this);
            }

            this.count++;
            if (this.count == this.limit) {
               type.stop(actionPack.player, null);
               this.done = true;
               return cancel;
            }

            this.next = this.interval;
         } else if (!type.preventSpectator || !actionPack.player.method_7325()) {
            type.inactiveTick(actionPack.player, this);
         }

         return cancel;
      }

      void retry(BotPlayerActionPack actionPack, BotPlayerActionPack.ActionType type) {
         if (!type.preventSpectator || !actionPack.player.method_7325()) {
            type.execute(actionPack.player, this);
         }

         this.count++;
         if (this.count == this.limit) {
            type.stop(actionPack.player, null);
            this.done = true;
         }
      }
   }

   public static enum ActionType {
      USE(true) {
         @Override
         boolean execute(class_3222 player, BotPlayerActionPack.Action action) {
            BotPlayerActionPack ap = Internals.get().actionPack(player);
            if (ap.itemUseCooldown > 0) {
               ap.itemUseCooldown--;
               return true;
            } else if (player.method_6115()) {
               return true;
            } else {
               class_239 hit = BotPlayerActionPack.getTarget(player);
               if (player instanceof BotPlayer var5) {
                  ;
               }

               return BotPlayerActionPack.ActionType.executeUse(player, hit);
            }
         }

         @Override
         void inactiveTick(class_3222 player, BotPlayerActionPack.Action action) {
            BotPlayerActionPack ap = Internals.get().actionPack(player);
            ap.itemUseCooldown = 0;
            player.method_6075();
         }
      },
      ATTACK(true) {
         @Override
         boolean execute(class_3222 player, BotPlayerActionPack.Action action) {
            if (BotPlayerActionPack.consuming(player)) {
               return false;
            } else {
               class_1799 stack = player.method_6047();
               boolean isSpear = stack.method_57826(class_9334.field_63632);
               if (isSpear) {
                  if (player.method_7261(0.5F) < 1.0F) {
                     return false;
                  } else {
                     if (player instanceof BotPlayer var13) {
                        ;
                     }

                     BotPlayerActionPack.handleSpearStab(player);
                     return true;
                  }
               } else {
                  class_239 hit = BotPlayerActionPack.getTarget(player);
                  if (hit.method_17783() == class_240.field_1332 && BotPlayerActionPack.aimPastWeb(player, (class_3965)hit)) {
                     hit = BotPlayerActionPack.getTarget(player);
                  }

                  switch (hit.method_17783()) {
                     case field_1331:
                        class_1297 target = ((class_3966)hit).method_17782();
                        boolean continuous = action.isContinuous;
                        if (player instanceof BotPlayer var16) {
                           ;
                        }

                        if (!continuous) {
                           player.method_7324(target);
                           McCompat.swing(player, class_1268.field_5808);
                        }

                        player.method_7350();
                        player.method_14234();
                        return true;
                     case field_1332:
                        BotPlayerActionPack ap = Internals.get().actionPack(player);
                        if (ap.blockHitDelay > 0) {
                           ap.blockHitDelay--;
                           return false;
                        } else {
                           class_3965 blockHit = (class_3965)hit;
                           class_2338 pos = blockHit.method_17777();
                           class_2350 side = blockHit.method_17780();
                           if (player.method_21701(player.method_51469(), pos, player.field_13974.method_14257())) {
                              return false;
                           } else {
                              if (ap.currentBlock != null && player.method_51469().method_8320(ap.currentBlock).method_26215()) {
                                 ap.currentBlock = null;
                                 return false;
                              }

                              class_2680 state = player.method_51469().method_8320(pos);
                              boolean blockBroken = false;
                              if (player.field_13974.method_14257().method_8386()) {
                                 player.field_13974.method_14263(pos, class_2847.field_12968, side, player.method_51469().method_31600(), -1);
                                 ap.blockHitDelay = 5;
                                 blockBroken = true;
                              } else if (ap.currentBlock != null && ap.currentBlock.equals(pos)) {
                                 ap.curBlockDamageMP = ap.curBlockDamageMP + state.method_26165(player, player.method_51469(), pos);
                                 if (ap.curBlockDamageMP >= 1.0F) {
                                    player.field_13974.method_14263(pos, class_2847.field_12973, side, player.method_51469().method_31600(), -1);
                                    ap.currentBlock = null;
                                    ap.blockHitDelay = 5;
                                    blockBroken = true;
                                 }

                                 player.method_51469().method_8517(-1, pos, (int)(ap.curBlockDamageMP * 10.0F));
                              } else {
                                 if (ap.currentBlock != null) {
                                    player.field_13974.method_14263(ap.currentBlock, class_2847.field_12971, side, player.method_51469().method_31600(), -1);
                                 }

                                 player.field_13974.method_14263(pos, class_2847.field_12968, side, player.method_51469().method_31600(), -1);
                                 boolean notAir = !state.method_26215();
                                 if (notAir && ap.curBlockDamageMP == 0.0F) {
                                    state.method_26179(player.method_51469(), pos, player);
                                 }

                                 if (notAir && state.method_26165(player, player.method_51469(), pos) >= 1.0F) {
                                    ap.currentBlock = null;
                                    blockBroken = true;
                                 } else {
                                    ap.currentBlock = pos;
                                    ap.curBlockDamageMP = 0.0F;
                                 }
                              }

                              player.method_14234();
                              McCompat.swing(player, class_1268.field_5808);
                              if (action.resetMineCheck() && ap.currentBlock != null) {
                                 player.field_13974.method_14263(ap.currentBlock, class_2847.field_12971, side, player.method_51469().method_31600(), -1);
                                 player.method_51469().method_8517(-1, ap.currentBlock, -1);
                                 ap.currentBlock = null;
                                 ap.curBlockDamageMP = 0.0F;
                              }

                              return blockBroken;
                           }
                        }
                     default:
                        if (!action.isContinuous) {
                           McCompat.swing(player, class_1268.field_5808);
                        }

                        player.method_7350();
                        player.method_14234();
                        return false;
                  }
               }
            }
         }

         @Override
         void stop(class_3222 player, BotPlayerActionPack.Action action) {
            super.stop(player, action);
            BotPlayerActionPack ap = Internals.get().actionPack(player);
            if (ap != null && ap.currentBlock != null) {
               player.field_13974.method_14263(ap.currentBlock, class_2847.field_12971, class_2350.field_11033, player.method_51469().method_31600(), -1);
               player.method_51469().method_8517(-1, ap.currentBlock, -1);
               ap.currentBlock = null;
               ap.curBlockDamageMP = 0.0F;
            }
         }
      },
      JUMP(true) {
         @Override
         boolean execute(class_3222 player, BotPlayerActionPack.Action action) {
            BotPlayerActionPack ap = Internals.get().actionPack(player);
            long currentTick = player.method_51469().method_8503().method_3780();
            if (action.limit == 1) {
               if (player.method_5765()) {
                  if (player.method_5854() instanceof class_1316 jumpVehicle) {
                     jumpVehicle.method_6155(1);
                     jumpVehicle.method_6156();
                     ap.jumpChargeAmount = 0;
                  } else {
                     ap.vehicleJumpOverrideTicks = 2;
                     player.method_6100(true);
                  }
               } else {
                  if (player.method_31549().field_7478 && currentTick - ap.lastJumpOnceTick <= 7L) {
                     player.method_31549().field_7479 = !player.method_31549().field_7479;
                     player.method_7355();
                     ap.lastJumpOnceTick = -100L;
                     return false;
                  }

                  ap.lastJumpOnceTick = currentTick;
                  if (player.method_31549().field_7479) {
                     if (!ap.sneaking && player instanceof BotPlayer) {
                        player.method_18799(player.method_18798().method_1031(0.0, 0.15000000000000002, 0.0));
                     }
                  } else if (player.method_24828()) {
                     player.method_6043();
                  } else if (!player.method_6101() && !player.method_31549().field_7479) {
                     player.method_23668();
                  }
               }
            } else if (player.method_5765()) {
               if (player.method_5854() instanceof class_1316 jumpVehicle) {
                  ap.jumpChargeAmount = Math.min(ap.jumpChargeAmount + 1, 100);
                  jumpVehicle.method_6155(ap.jumpChargeAmount);
               } else if (player.method_31549().field_7479) {
                  ap.jumping = true;
               } else {
                  player.method_6100(true);
               }
            } else if (player.method_31549().field_7479) {
               ap.jumping = true;
            } else {
               player.method_6100(true);
            }

            return false;
         }

         @Override
         void inactiveTick(class_3222 player, BotPlayerActionPack.Action action) {
            BotPlayerActionPack ap = Internals.get().actionPack(player);
            if (ap.vehicleJumpOverrideTicks <= 0) {
               player.method_6100(false);
            }

            ap.jumping = false;
            if (player.method_5854() instanceof class_1316 jumpVehicle) {
               jumpVehicle.method_6156();
               ap.jumpChargeAmount = 0;
            }
         }
      },
      DROP_ITEM(true) {
         @Override
         boolean execute(class_3222 player, BotPlayerActionPack.Action action) {
            player.method_14234();
            player.method_37413(false);
            return false;
         }
      },
      DROP_STACK(true) {
         @Override
         boolean execute(class_3222 player, BotPlayerActionPack.Action action) {
            player.method_14234();
            player.method_37413(true);
            return false;
         }
      },
      SWAP_HANDS(true) {
         @Override
         boolean execute(class_3222 player, BotPlayerActionPack.Action action) {
            player.method_14234();
            class_1799 itemStack_1 = player.method_5998(class_1268.field_5810);
            player.method_6122(class_1268.field_5810, player.method_5998(class_1268.field_5808));
            player.method_6122(class_1268.field_5808, itemStack_1);
            return false;
         }
      },
      SWING(false) {
         @Override
         boolean execute(class_3222 player, BotPlayerActionPack.Action action) {
            class_1268 hand = action.hand == null ? class_1268.field_5808 : action.hand;
            McCompat.swing(player, hand);
            player.method_14234();
            return false;
         }
      };

      public final boolean preventSpectator;

      private static boolean executeUse(class_3222 player, class_239 hit) {
         BotPlayerActionPack ap = Internals.get().actionPack(player);

         for (class_1268 hand : class_1268.values()) {
            switch (hit.method_17783()) {
               case field_1331:
                  player.method_14234();
                  class_3966 entityHit = (class_3966)hit;
                  class_1297 entity = entityHit.method_17782();
                  boolean handWasEmpty = player.method_5998(hand).method_7960();
                  boolean itemFrameEmpty = entity instanceof class_1533 && ((class_1533)entity).method_6940().method_7960();
                  class_243 relativeHitPos = entityHit.method_17784().method_1023(entity.method_23317(), entity.method_23318(), entity.method_23321());
                  if (McCompat.interactAt(entity, player, relativeHitPos, hand).method_23665()) {
                     ap.itemUseCooldown = 3;
                     return true;
                  }

                  if (McCompat.interactOn(player, entity, hand, relativeHitPos).method_23665() && (!handWasEmpty || !itemFrameEmpty)) {
                     ap.itemUseCooldown = 3;
                     return true;
                  }
                  break;
               case field_1332:
                  player.method_14234();
                  class_3218 world = player.method_51469();
                  class_3965 blockHit = (class_3965)hit;
                  class_2338 pos = blockHit.method_17777();
                  class_2350 side = blockHit.method_17780();
                  if (pos.method_10264() < player.method_51469().method_31600() - (side == class_2350.field_11036 ? 1 : 0)
                     && world.method_8505(player, pos)
                     && player.field_13974.method_14262(player, world, player.method_5998(hand), hand, blockHit) instanceof class_9860 success) {
                     if (success.comp_2909() != class_9861.field_52426) {
                        McCompat.swing(player, hand);
                     }

                     ap.itemUseCooldown = 3;
                     return true;
                  }
            }

            class_1799 handItem = player.method_5998(hand);
            if (player.field_13974.method_14256(player, player.method_51469(), handItem, hand).method_23665()) {
               ap.itemUseCooldown = 3;
               return true;
            }
         }

         return false;
      }

      private ActionType(boolean preventSpectator) {
         this.preventSpectator = preventSpectator;
      }

      abstract boolean execute(class_3222 var1, BotPlayerActionPack.Action var2);

      void inactiveTick(class_3222 player, BotPlayerActionPack.Action action) {
      }

      void stop(class_3222 player, BotPlayerActionPack.Action action) {
         this.inactiveTick(player, action);
      }
   }

   private record DelayedAction(long tick, Runnable action) {
   }

   private static class LookInterpolation {
      float targetYaw;
      float targetPitch;
      float deltaYaw;
      float deltaPitch;
      int ticksRemaining;

      LookInterpolation(float targetYaw, float targetPitch, float deltaYaw, float deltaPitch, int ticks) {
         this.targetYaw = targetYaw;
         this.targetPitch = targetPitch;
         this.deltaYaw = deltaYaw;
         this.deltaPitch = deltaPitch;
         this.ticksRemaining = ticks;
      }
   }
}
