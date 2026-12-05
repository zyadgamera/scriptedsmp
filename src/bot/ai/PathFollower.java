package vexbot.bot.ai;

import java.util.function.BiPredicate;
import net.minecraft.class_1268;
import net.minecraft.class_1297;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1937;
import net.minecraft.class_2246;
import net.minecraft.class_2323;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_243;
import net.minecraft.class_265;
import net.minecraft.class_2680;
import net.minecraft.class_2741;
import net.minecraft.class_2756;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3417;
import net.minecraft.class_3419;
import net.minecraft.class_3481;
import net.minecraft.class_3486;
import net.minecraft.class_3532;
import net.minecraft.class_3965;
import net.minecraft.class_5712;
import net.minecraft.class_2338.class_2339;
import net.minecraft.class_2350.class_2351;
import net.minecraft.server.MinecraftServer;
import vexbot.compat.McCompat;
import vexbot.fakeplayer.bot.pathing.MovementHelper;
import vexbot.nav.VexNav;
import vexbot.util.BotCommands;
import vexbot.util.BotMath;
import vexbot.util.DoorOpener;
import vexbot.util.InventoryUtils;
import vexbot.util.NearbyBlocks;

public final class PathFollower {
   private static final float MAX_TURN_PER_TICK = 50.0F;
   private static final double DOOR_PROBE = 1.1;
   private static final int REACT_STUCK_TICKS = 6;
   private static final double AT_GOAL_DIST = 0.6;
   private static final int REACT_ESCAPE_TICKS = 30;
   private static final int SIDE_PROBE_LEN = 10;
   private static final double AVOID_PROGRESS = 3.0;
   private static final int AVOID_COMMIT_MAX = 300;
   private static final double PROGRESS_EPS = 0.35;
   private static final double GOAL_RESET_DIST = 3.0;
   private static final double WEB_PROBE = 3.5;
   private static final double LAVA_PROBE = 4.5;
   private static final double REACT_KNOCKBACK_VEL = 0.6;
   private static final int SWIM_LOW_AIR = 80;
   private final class_3222 bot;
   private final MinecraftServer server;
   private final String botName;
   private final LocalPlanner planner;
   private final WaterExit waterExit;
   private class_243 lastPos = null;
   private int reactiveStuckTicks = 0;
   private int reactiveAvoidDir = 0;
   private int reactiveAvoidTicks = 0;
   private double avoidStartGoalDist = Double.MAX_VALUE;
   private int avoidCommitTicks = 0;
   private boolean avoidHazard = false;
   private double bestGoalDist = Double.MAX_VALUE;
   private class_243 bestGoalRef = null;
   private int reactiveJumpCd = 0;
   private int windChargeCd = 0;
   private int reactiveKnockTicks = 0;
   private boolean chasing = false;
   private boolean wasSwimming = false;
   private int buttonPressCd = 0;
   private int noRouteTicks;
   private class_243 airTarget;
   private int airTicks;
   private static final int AIR_COMMIT_TICKS = 25;
   private boolean careful;
   private boolean runUp;
   private boolean edgeCrouch;
   private boolean mayBuild;
   private ScaffoldController builder;
   private static final int LOW_AIR = 80;

   public PathFollower(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
      this.botName = bot.method_5820();
      this.planner = new LocalPlanner(bot);
      this.waterExit = new WaterExit(bot, server, this.botName);
   }

   public void preferNav(boolean on) {
      this.planner.preferNav(on);
   }

   private class_243 towerSpot(class_243 goal, class_243 botPos) {
      class_3218 level = this.bot.method_51469();
      int gx = class_3532.method_15357(goal.field_1352);
      int gz = class_3532.method_15357(goal.field_1350);
      int y = class_3532.method_15357(botPos.field_1351 + 0.01);
      int[][] cells = new int[][]{{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}};
      class_243 best = null;
      double bestD = Double.MAX_VALUE;

      for (int[] o : cells) {
         class_2338 feet = new class_2338(gx + o[0], y, gz + o[1]);
         boolean free = level.method_8320(feet).method_26220(level, feet).method_1110()
            && level.method_8320(feet.method_10084()).method_26220(level, feet.method_10084()).method_1110()
            && !level.method_8320(feet.method_10074()).method_26220(level, feet.method_10074()).method_1110();
         if (free) {
            class_243 c = new class_243(feet.method_10263() + 0.5, y, feet.method_10260() + 0.5);
            double d = c.method_1025(botPos);
            if (o[0] == 0 && o[1] == 0) {
               d -= 1000.0;
            }

            if (d < bestD) {
               bestD = d;
               best = c;
            }
         }
      }

      return best != null ? best : goal;
   }

   public boolean careful() {
      return this.careful;
   }

   public boolean runUp() {
      return this.runUp;
   }

   public void mayBuild(boolean on) {
      this.mayBuild = on;
   }

   public void chase(class_1297 target) {
      this.reactiveChase(target.method_73189(), null);
   }

   public void chase(class_243 goalPos) {
      this.reactiveChase(goalPos, null);
   }

   public void chase(class_1297 target, class_243 facePos) {
      this.reactiveChase(target.method_73189(), facePos);
   }

   public void chase(class_243 goalPos, class_243 facePos) {
      this.reactiveChase(goalPos, facePos);
   }

   private void reactiveChase(class_243 goalPos, class_243 facePos) {
      if (vexbot.BotSettings.movementFrozen) {
         BotCommands.stopMoving(this.server, this.botName);
      } else {
         this.chasing = true;
         class_1937 level = this.bot.method_51469();
         class_243 botPos = this.bot.method_73189();
         boolean combat = facePos != null;
         if (this.lastPos != null) {
            botPos.method_1022(this.lastPos);
         } else {
            double var10000 = 0.0;
         }

         if (this.reactiveJumpCd > 0) {
            this.reactiveJumpCd--;
         }

         if (this.windChargeCd > 0) {
            this.windChargeCd--;
         }

         if (this.reactiveAvoidTicks > 0) {
            this.reactiveAvoidTicks--;
         }

         class_243 vel = this.bot.method_18798();
         double horizVel = Math.sqrt(vel.field_1352 * vel.field_1352 + vel.field_1350 * vel.field_1350);
         if (horizVel > 0.6 && this.reactiveKnockTicks < 5) {
            this.reactiveKnockTicks++;
            BotCommands.stopMoving(this.server, this.botName);
            this.bot.method_5728(false);
            this.lastPos = botPos;
         } else {
            this.reactiveKnockTicks = 0;
            if (this.mayBuild && !combat) {
               if (this.builder == null) {
                  this.builder = new ScaffoldController(this.bot, this.server);
               }

               double flat = Math.hypot(goalPos.field_1352 - botPos.field_1352, goalPos.field_1350 - botPos.field_1350);
               if (!this.bot.method_5799() && VexNav.noRoute(this.bot, goalPos)) {
                  this.noRouteTicks++;
               } else {
                  this.noRouteTicks = 0;
               }

               boolean noRoute = this.noRouteTicks >= 20;
               boolean above = goalPos.field_1351 - botPos.field_1351 >= 2.0;
               if (this.builder.isActive() || noRoute && (!above || flat <= 1.2)) {
                  if (this.builder.tickTo(goalPos)) {
                     this.lastPos = botPos;
                     return;
                  }
               } else if (noRoute && above && flat <= 6.0) {
                  goalPos = this.towerSpot(goalPos, botPos);
               }
            }

            if (this.airTicks > 0) {
               this.airTicks--;
               if (!this.bot.method_24828() || this.airTicks > 22) {
                  this.steerStrafe(botPos, new class_243(this.airTarget.field_1352, botPos.field_1351, this.airTarget.field_1350), this.airTarget);
                  this.bot.method_5847(this.bot.method_36454());
                  this.lastPos = botPos;
                  return;
               }

               this.airTicks = 0;
            }

            if (this.edgeCrouch) {
               this.bot.method_5660(false);
               this.edgeCrouch = false;
            }

            this.careful = false;
            this.runUp = false;
            class_243 steerPt = this.planner.tick(goalPos, combat);
            if (this.planner.onField() && steerPt != null) {
               this.followField(steerPt, goalPos, facePos, combat);
               this.lastPos = botPos;
            } else if ((!this.bot.method_5799() || this.bot.method_24828() && !this.bot.method_5869()) && (!this.waterExit.active() || this.bot.method_24828())
               )
             {
               NearbyBlocks blocks = new NearbyBlocks(level);
               if (!this.bot.method_5799() && waterAhead(blocks, botPos, goalPos, combat ? 3.0 : 1.2)) {
                  this.swimChase(goalPos, facePos);
                  this.wasSwimming = true;
                  this.lastPos = botPos;
               } else {
                  if (this.wasSwimming) {
                     this.bot.method_5728(false);
                     this.bot.method_6100(false);
                     this.wasSwimming = false;
                  }

                  if (this.bot.method_24828()) {
                     this.waterExit.reset();
                  }

                  if (steerPt != null) {
                     DoorOpener.openAhead(this.bot, steerPt.field_1352 - botPos.field_1352, steerPt.field_1350 - botPos.field_1350);
                  }

                  double dz;
                  double dx;
                  if (steerPt != null) {
                     dx = steerPt.field_1352 - botPos.field_1352;
                     dz = steerPt.field_1350 - botPos.field_1350;
                  } else {
                     dx = goalPos.field_1352 - botPos.field_1352;
                     dz = goalPos.field_1350 - botPos.field_1350;
                  }

                  double horizDist = Math.sqrt(dx * dx + dz * dz);
                  if (horizDist > 0.1) {
                     dx /= horizDist;
                     dz /= horizDist;
                  }

                  double ggx = goalPos.field_1352 - botPos.field_1352;
                  double ggz = goalPos.field_1350 - botPos.field_1350;
                  double goalLen = Math.sqrt(ggx * ggx + ggz * ggz);
                  if (goalLen > 0.1) {
                     ggx /= goalLen;
                     ggz /= goalLen;
                  }

                  if (this.bestGoalRef == null || this.bestGoalRef.method_1022(goalPos) > 3.0) {
                     this.bestGoalRef = goalPos;
                     this.bestGoalDist = goalLen;
                     this.reactiveStuckTicks = 0;
                  }

                  if (this.planner.onField()) {
                     this.bestGoalDist = goalLen;
                     this.reactiveStuckTicks = 0;
                     this.reactiveAvoidTicks = 0;
                  } else if (goalLen < 0.6 && Math.abs(goalPos.field_1351 - botPos.field_1351) < 1.0) {
                     this.reactiveStuckTicks = 0;
                  } else if (goalLen < this.bestGoalDist - 0.35) {
                     this.bestGoalDist = goalLen;
                     this.reactiveStuckTicks = 0;
                  } else if (this.bot.method_24828()) {
                     this.reactiveStuckTicks++;
                  }

                  boolean pressing = this.reactiveStuckTicks > 0;
                  if (this.lastPos != null && pressing && this.reactiveStuckTicks > 6 && this.reactiveAvoidTicks <= 0) {
                     this.planner.invalidate();
                     boolean fresh = this.reactiveAvoidDir == 0;
                     boolean progress = goalLen < this.avoidStartGoalDist - 3.0;
                     boolean expired = this.avoidCommitTicks > 300;
                     if (fresh || progress || expired) {
                        int openL = this.sideOpenness(blocks, botPos, ggx, ggz, 1);
                        int openR = this.sideOpenness(blocks, botPos, ggx, ggz, -1);
                        if (openL != openR) {
                           this.reactiveAvoidDir = openL > openR ? 1 : -1;
                        } else if (expired) {
                           this.reactiveAvoidDir = -this.reactiveAvoidDir;
                        } else if (fresh) {
                           this.reactiveAvoidDir = 1;
                        }

                        this.avoidStartGoalDist = goalLen;
                        this.avoidCommitTicks = 0;
                     }

                     this.avoidHazard = false;
                     this.reactiveAvoidTicks = 30;
                     if (this.reactiveJumpCd <= 0) {
                        BotCommands.jumpOnce(this.server, this.botName);
                        this.reactiveJumpCd = 10;
                     }

                     this.reactiveStuckTicks = 0;
                  }

                  this.lastPos = botPos;
                  if (this.reactiveAvoidTicks > 0) {
                     this.avoidCommitTicks++;
                     boolean frontOpen = !isSolidAt(
                           blocks, class_2338.method_49637(botPos.field_1352 + ggx * 0.6, botPos.field_1351, botPos.field_1350 + ggz * 0.6)
                        )
                        && !isSolidAt(blocks, class_2338.method_49637(botPos.field_1352 + ggx * 0.6, botPos.field_1351 + 1.0, botPos.field_1350 + ggz * 0.6))
                        && !scanAhead(blocks, botPos, ggx, ggz, 3.5, PathFollower::isWebAt)
                        && !scanAhead(blocks, botPos, ggx, ggz, 4.5, PathFollower::isLavaAt);
                     if (!this.bot.field_5976 && frontOpen) {
                        this.reactiveAvoidTicks = 0;
                     } else {
                        double px = this.reactiveAvoidDir > 0 ? -ggz : ggz;
                        double pz = this.reactiveAvoidDir > 0 ? ggx : -ggx;
                        double fwd = this.avoidHazard ? 0.0 : 0.5;
                        dx = ggx * fwd + px;
                        dz = ggz * fwd + pz;
                        double len = Math.sqrt(dx * dx + dz * dz);
                        if (len > 1.0E-6) {
                           dx /= len;
                           dz /= len;
                        }
                     }
                  }

                  class_2338 feetAhead = class_2338.method_49637(botPos.field_1352 + dx * 0.5, botPos.field_1351, botPos.field_1350 + dz * 0.5);
                  class_2338 headAhead = feetAhead.method_10084();
                  class_2338 aboveHead = feetAhead.method_10086(2);
                  boolean blockFeet = isSolidAt(blocks, feetAhead);
                  boolean blockHead = isSolidAt(blocks, headAhead);
                  boolean canJumpUp = blockFeet && !blockHead && !isSolidAt(blocks, aboveHead);
                  boolean isWall = blockFeet && blockHead;
                  class_2338 here = this.bot.method_24515();
                  boolean onLadder = isClimbableAt(blocks, here) || isClimbableAt(blocks, here.method_10084());
                  class_2338 groundFront = class_2338.method_49637(botPos.field_1352 + dx * 1.2, botPos.field_1351 - 1.0, botPos.field_1350 + dz * 1.2);
                  boolean holeAhead = !isSolidAt(blocks, groundFront) && !isSolidAt(blocks, groundFront.method_10074());
                  double goalHoriz = Math.hypot(goalPos.field_1352 - botPos.field_1352, goalPos.field_1350 - botPos.field_1350);
                  boolean webAhead = goalHoriz > 1.6 && scanAhead(blocks, botPos, dx, dz, 3.5, PathFollower::isWebAt);
                  boolean lavaAhead = scanAhead(blocks, botPos, dx, dz, 4.5, PathFollower::isLavaAt);
                  boolean lavaUnder = scanAhead(blocks, botPos.method_1031(0.0, -1.0, 0.0), dx, dz, 1.5, PathFollower::isLavaAt);
                  this.maybeOpenDoorAhead(botPos, new class_243(botPos.field_1352 + dx, botPos.field_1351, botPos.field_1350 + dz));
                  if ((webAhead || lavaAhead) && this.reactiveAvoidTicks <= 0) {
                     int openL = this.sideOpenness(blocks, botPos, ggx, ggz, 1);
                     int openR = this.sideOpenness(blocks, botPos, ggx, ggz, -1);
                     if (openL != openR) {
                        this.reactiveAvoidDir = openL > openR ? 1 : -1;
                     } else if (this.reactiveAvoidDir == 0) {
                        this.reactiveAvoidDir = 1;
                     }

                     this.avoidHazard = true;
                     this.reactiveAvoidTicks = 30;
                     this.avoidStartGoalDist = goalLen;
                     this.avoidCommitTicks = 0;
                  }

                  if (this.bot.method_24828() && this.reactiveJumpCd <= 0 && !webAhead && !lavaAhead && !lavaUnder) {
                     if (canJumpUp) {
                        BotCommands.jumpOnce(this.server, this.botName);
                        this.reactiveJumpCd = 8;
                     } else if (onLadder) {
                        BotCommands.jumpOnce(this.server, this.botName);
                        this.reactiveJumpCd = 5;
                     } else if (holeAhead) {
                        BotCommands.jumpOnce(this.server, this.botName);
                        this.reactiveJumpCd = 12;
                     } else if (isWall && this.reactiveAvoidTicks <= 0) {
                        if (this.tryWindChargeOverWall(feetAhead, goalPos.field_1351 - botPos.field_1351)) {
                           this.reactiveJumpCd = 12;
                        } else {
                           int openL = this.sideOpenness(blocks, botPos, ggx, ggz, 1);
                           int openR = this.sideOpenness(blocks, botPos, ggx, ggz, -1);
                           this.reactiveAvoidDir = openL >= openR ? 1 : -1;
                           this.reactiveAvoidTicks = 30;
                           BotCommands.jumpOnce(this.server, this.botName);
                           this.reactiveJumpCd = 10;
                        }
                     }
                  }

                  if (onLadder) {
                     this.faceMovement(dx, dz, facePos);
                     BotCommands.setMovement(this.server, this.botName, 1.0F, 0.0F);
                     this.bot.method_5728(false);
                  } else if (combat) {
                     class_243 steer = new class_243(botPos.field_1352 + dx, botPos.field_1351, botPos.field_1350 + dz);
                     this.steerStrafe(botPos, steer, facePos);
                  } else {
                     this.faceMovement(dx, dz, null);
                     BotCommands.moveForward(this.server, this.botName);
                  }
               }
            } else {
               this.swimChase(goalPos, facePos);
               this.wasSwimming = true;
               this.lastPos = botPos;
            }
         }
      }
   }

   private void followField(class_243 wp, class_243 goalPos, class_243 facePos, boolean combat) {
      class_243 botPos = this.bot.method_73189();
      DoorOpener.openAhead(this.bot, wp.field_1352 - botPos.field_1352, wp.field_1350 - botPos.field_1350);
      if (!this.bot.method_5799() || this.bot.method_24828() && !this.bot.method_5869()) {
         if (this.wasSwimming) {
            this.bot.method_5728(false);
            this.bot.method_6100(false);
            this.wasSwimming = false;
         }

         double dx = wp.field_1352 - botPos.field_1352;
         double dz = wp.field_1350 - botPos.field_1350;
         double dy = wp.field_1351 - botPos.field_1351;
         double horiz = Math.sqrt(dx * dx + dz * dz);
         if (this.bot.method_6101()) {
            this.bot.method_6100(dy > 0.2);
            if (dy > 0.2 && horiz < 1.0) {
               double cx = Math.floor(botPos.field_1352) + 0.5 - botPos.field_1352;
               double cz = Math.floor(botPos.field_1350) + 0.5 - botPos.field_1350;
               if (cx * cx + cz * cz < 0.01) {
                  BotCommands.stopMoving(this.server, this.botName);
                  return;
               }

               dx = cx;
               dz = cz;
               horiz = Math.sqrt(cx * cx + cz * cz);
            } else if (horiz < 0.2) {
               BotCommands.stopMoving(this.server, this.botName);
               return;
            }
         } else {
            this.bot.method_6100(false);
            if (this.bot.method_24828() && dy > 0.6 && horiz < 1.7 && this.ledgeTop(wp) - botPos.field_1351 > 0.6) {
               BotCommands.jumpOnce(this.server, this.botName);
            }
         }

         if (horiz < 0.05) {
            BotCommands.stopMoving(this.server, this.botName);
         } else {
            int jump = VexNav.nextJump(this.bot, goalPos);
            int gap = VexNav.jumpGap(jump);
            int steps = VexNav.jumpSteps(jump);
            boolean narrow = this.narrowAhead(botPos, dx / horiz, dz / horiz);
            this.careful = (narrow || gap == 1 && steps <= 3) && (gap < 2 || steps > 3);
            this.runUp = gap >= 2 && steps <= 3;
            if (gap >= 2 && steps <= 3) {
               BotCommands.setSprinting(this.server, this.botName, true);
            } else if (narrow || gap == 1 && steps <= 3) {
               BotCommands.setSprinting(this.server, this.botName, false);
            }

            boolean onLedge = wp.field_1351 >= botPos.field_1351 - 0.5 && this.ledgeTop(wp) > wp.field_1351 - 0.6;
            if (!combat && narrow && onLedge && this.bot.method_24828() && (gap <= 0 || steps > 1)) {
               this.bot.method_5660(true);
               this.edgeCrouch = true;
            }

            boolean edge = gap > 0 && steps == 0 && this.bot.method_24828() && horiz > 1.2 && this.edgeAhead(botPos, dx / horiz, dz / horiz);
            if (gap == 1 && steps <= 1 && !edge && this.bot.method_24828() && this.bot.method_18798().method_37267() > 0.24) {
               BotCommands.stopMoving(this.server, this.botName);
            } else {
               if (edge) {
                  BotCommands.jumpOnce(this.server, this.botName);
                  this.airTarget = wp;
                  this.airTicks = 25;
               }

               class_243 target = new class_243(botPos.field_1352 + dx, wp.field_1351, botPos.field_1350 + dz);
               this.steerStrafe(botPos, target, combat ? facePos : wp);
               if (!combat) {
                  this.bot.method_5847(this.bot.method_36454());
               }
            }
         }
      } else {
         this.wasSwimming = true;
         double up = wp.field_1351 - botPos.field_1351;
         double across = Math.hypot(wp.field_1352 - botPos.field_1352, wp.field_1350 - botPos.field_1350);
         if (this.bot.method_5869() && (this.bot.method_5669() < 80 || up > 0.5 && across < 1.2)) {
            if (across > 0.05) {
               this.bot.method_36456((float)Math.toDegrees(Math.atan2(-(wp.field_1352 - botPos.field_1352), wp.field_1350 - botPos.field_1350)));
            }

            this.bot.method_36457(-70.0F);
            this.bot.method_5728(true);
            this.bot.method_6100(true);
            BotCommands.setMovement(this.server, this.botName, across > 0.3 ? 0.6F : 0.0F, 0.0F);
         } else {
            this.swimChase(wp.method_1031(0.0, 0.5, 0.0), facePos);
         }
      }
   }

   private boolean edgeAhead(class_243 botPos, double ux, double uz) {
      class_3218 level = this.bot.method_51469();
      class_2338 floor = class_2338.method_49637(botPos.field_1352 + ux * 0.15, botPos.field_1351 - 0.5, botPos.field_1350 + uz * 0.15);
      class_2680 st = level.method_8320(floor);
      return st.method_26220(level, floor).method_1110() || !st.method_26227().method_15769() || st.method_27852(class_2246.field_10092);
   }

   private boolean narrowAhead(class_243 botPos, double ux, double uz) {
      class_3218 level = this.bot.method_51469();
      int y = class_3532.method_15357(botPos.field_1351 - 0.01);

      for (double ahead = 0.0; ahead <= 1.0; ahead++) {
         double ax = botPos.field_1352 + ux * ahead;
         double az = botPos.field_1350 + uz * ahead;

         for (int side = -1; side <= 1; side += 2) {
            class_2338 floor = class_2338.method_49637(ax - uz * side, y, az + ux * side);
            class_2680 st = level.method_8320(floor);
            if (st.method_26220(level, floor).method_1110() || !st.method_26227().method_15769() || st.method_27852(class_2246.field_10092)) {
               return true;
            }
         }
      }

      return false;
   }

   private double ledgeTop(class_243 wp) {
      class_2338 below = class_2338.method_49637(wp.field_1352, wp.field_1351 - 0.5, wp.field_1350);
      class_3218 level = this.bot.method_51469();
      class_265 shape = level.method_8320(below).method_26220(level, below);
      return shape.method_1110() ? wp.field_1351 : below.method_10264() + shape.method_1105(class_2351.field_11052);
   }

   private void steerStrafe(class_243 botPos, class_243 steer, class_243 facePos) {
      double fdx = facePos.field_1352 - botPos.field_1352;
      double fdz = facePos.field_1350 - botPos.field_1350;
      if (fdx * fdx + fdz * fdz > 1.0E-6) {
         float faceYaw = BotMath.overheadSafeAngles(this.bot.method_36454(), fdx, facePos.field_1351 - botPos.field_1351, fdz)[0];
         this.bot.method_36456(BotMath.smoothYawToward(this.bot.method_36454(), faceYaw, 50.0F));
      }

      this.bot.method_5636(this.bot.method_36454());
      double tdx = steer.field_1352 - botPos.field_1352;
      double tdz = steer.field_1350 - botPos.field_1350;
      double tlen = Math.sqrt(tdx * tdx + tdz * tdz);
      if (tlen < 0.05) {
         BotCommands.stopMoving(this.server, this.botName);
      } else {
         tdx /= tlen;
         tdz /= tlen;
         double yawRad = Math.toRadians(this.bot.method_36454());
         double sin = Math.sin(yawRad);
         double cos = Math.cos(yawRad);
         float forward = (float)(-sin * tdx + cos * tdz);
         float strafe = (float)(cos * tdx + sin * tdz);
         BotCommands.setMovement(this.server, this.botName, forward, strafe);
      }
   }

   private static boolean waterAhead(NearbyBlocks blocks, class_243 from, class_243 goal, double minDist) {
      double dx = goal.field_1352 - from.field_1352;
      double dz = goal.field_1350 - from.field_1350;
      double d = Math.sqrt(dx * dx + dz * dz);
      if (d < minDist) {
         return false;
      } else {
         dx /= d;
         dz /= d;
         int fy = class_3532.method_15357(from.field_1351);

         for (double step = 0.8; step <= 2.0; step += 0.6) {
            int x = class_3532.method_15357(from.field_1352 + dx * step);
            int z = class_3532.method_15357(from.field_1350 + dz * step);
            class_2338 feet = new class_2338(x, fy, z);
            if (blocks.solid(feet)) {
               return false;
            }

            for (int y = fy; y >= fy - 3; y--) {
               class_2338 p = new class_2338(x, y, z);
               if (blocks.fluid(p).method_15767(class_3486.field_15518)) {
                  return false;
               }

               if (MovementHelper.isWater(blocks.level(), x, y, z)) {
                  return true;
               }

               if (y < fy && blocks.solid(p)) {
                  break;
               }
            }
         }

         return false;
      }
   }

   private void swimChase(class_243 goalPos, class_243 facePos) {
      class_1937 level = this.bot.method_51469();
      class_243 botPos = this.bot.method_73189();
      boolean combat = facePos != null;
      boolean inWater = this.bot.method_5799() && (!this.bot.method_24828() || this.bot.method_5869());
      boolean lowAir = this.bot.method_5869() && this.bot.method_5669() < 80;
      boolean afloat = inWater || !this.bot.method_5799() && !this.bot.method_24828() && this.waterExit.active();
      double surface = waterSurfaceY(level, botPos);
      boolean goalOnLand = !Double.isNaN(surface) && goalPos.field_1351 >= surface - 0.6;
      class_243 exitPt = null;
      if (afloat && goalOnLand) {
         this.waterExit.tick(level, botPos, goalPos, surface);
         if (this.waterExit.busy()) {
            return;
         }

         exitPt = this.waterExit.steerTo();
      }

      class_243 aim = exitPt != null ? exitPt : (combat ? facePos : goalPos);
      double dx = aim.field_1352 - botPos.field_1352;
      double dz = aim.field_1350 - botPos.field_1350;
      double horiz = Math.sqrt(dx * dx + dz * dz);
      if (horiz > 1.0E-4) {
         float wantYaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
         float yaw = BotMath.smoothYawToward(this.bot.method_36454(), wantYaw, 50.0F);
         this.bot.method_36456(yaw);
         this.bot.method_5636(yaw);
         this.bot.method_5847(yaw);
      }

      if (afloat && goalOnLand && bankAhead(level, botPos, this.bot.method_36454(), surface)) {
         this.bot.method_5728(false);
         BotCommands.setMovement(this.server, this.botName, 1.0F, 0.0F);
         this.bot.method_6100(true);
      } else {
         this.bot.method_5728(true);
         BotCommands.setMovement(this.server, this.botName, 1.0F, 0.0F);
         if (!inWater) {
            this.bot.method_6100(false);
         } else if (lowAir) {
            this.bot.method_36457(-70.0F);
            this.bot.method_6100(!this.bot.method_5681());
         } else {
            this.bot.method_6100(false);
            if (!this.bot.method_5681() && !this.bot.method_5869()) {
               class_243 v = this.bot.method_18798();
               if (v.field_1351 > -0.12) {
                  this.bot.method_18800(v.field_1352, v.field_1351 - 0.04, v.field_1350);
               }
            }

            if (!combat) {
               double aimY = goalOnLand ? surface - 0.5 : goalPos.field_1351;
               double dyEye = aimY - this.bot.method_23320();
               float wantPitch = (float)(-Math.toDegrees(Math.atan2(dyEye, Math.max(horiz, 1.0))));
               if (this.bot.field_5976) {
                  wantPitch = -45.0F;
               }

               this.bot.method_36457(Math.max(-85.0F, Math.min(85.0F, wantPitch)));
            }
         }
      }
   }

   private static double waterSurfaceY(class_1937 level, class_243 pos) {
      int x = class_3532.method_15357(pos.field_1352);
      int z = class_3532.method_15357(pos.field_1350);
      int y = class_3532.method_15357(pos.field_1351);
      class_2339 p = new class_2339(x, y - 1, z);
      int found = Integer.MIN_VALUE;

      for (int yy = y - 1; yy <= y + 2; yy++) {
         p.method_33098(yy);
         if (level.method_8316(p).method_15767(class_3486.field_15517)) {
            found = yy;
            break;
         }
      }

      if (found == Integer.MIN_VALUE) {
         return Double.NaN;
      } else {
         int top = found;

         for (int i = 0; i < 24; i++) {
            p.method_33098(top + 1);
            if (!level.method_8316(p).method_15767(class_3486.field_15517)) {
               break;
            }

            top++;
         }

         p.method_33098(top);
         return top + level.method_8316(p).method_15763(level, p);
      }
   }

   private static boolean bankAhead(class_1937 level, class_243 pos, float yaw, double surface) {
      double rad = Math.toRadians(yaw);
      double fx = -Math.sin(rad);
      double fz = Math.cos(rad);
      int sy = class_3532.method_15357(surface - 0.01);

      for (double step = 0.7; step <= 1.31; step += 0.6) {
         int x = class_3532.method_15357(pos.field_1352 + fx * step);
         int z = class_3532.method_15357(pos.field_1350 + fz * step);
         double top = WaterExit.landTop(level, new class_2338(x, sy, z), surface);
         if (!Double.isNaN(top)) {
            return top - surface <= 0.6;
         }
      }

      return false;
   }

   private void faceMovement(double dx, double dz, class_243 facePos) {
      if (dx * dx + dz * dz > 1.0E-6) {
         float wantYaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
         float smoothed = BotMath.smoothYawToward(this.bot.method_36454(), wantYaw, 50.0F);
         this.bot.method_36456(smoothed);
         if (facePos == null) {
            this.bot.method_5847(smoothed);
         }
      }

      this.bot.method_5636(this.bot.method_5791());
   }

   private int sideOpenness(NearbyBlocks blocks, class_243 botPos, double gx, double gz, int sign) {
      double px = sign > 0 ? -gz : gz;
      double pz = sign > 0 ? gx : -gx;
      double hx = gx * 0.5 + px;
      double hz = gz * 0.5 + pz;
      double len = Math.sqrt(hx * hx + hz * hz);
      if (len > 1.0E-6) {
         hx /= len;
         hz /= len;
      }

      int open = 0;

      for (int d = 1; d <= 10; d++) {
         class_2338 f = class_2338.method_49637(botPos.field_1352 + hx * d, botPos.field_1351, botPos.field_1350 + hz * d);
         if (isSolidAt(blocks, f)
            || isSolidAt(blocks, f.method_10084())
            || isWebAt(blocks, f)
            || isWebAt(blocks, f.method_10084())
            || isLavaAt(blocks, f)
            || isLavaAt(blocks, f.method_10074())
            || !isSolidAt(blocks, f.method_10074()) && !isSolidAt(blocks, f.method_10074().method_10074())) {
            break;
         }

         open++;
      }

      return open;
   }

   private static boolean scanAhead(NearbyBlocks blocks, class_243 botPos, double dx, double dz, double reach, BiPredicate<NearbyBlocks, class_2338> test) {
      for (double d = 0.5; d <= reach + 1.0E-9; d++) {
         class_2338 f = class_2338.method_49637(botPos.field_1352 + dx * d, botPos.field_1351, botPos.field_1350 + dz * d);
         if (test.test(blocks, f) || test.test(blocks, f.method_10084())) {
            return true;
         }
      }

      return false;
   }

   private static boolean isWebAt(NearbyBlocks blocks, class_2338 pos) {
      return blocks.state(pos).method_27852(class_2246.field_10343);
   }

   private static boolean isLavaAt(NearbyBlocks blocks, class_2338 pos) {
      return blocks.fluid(pos).method_15767(class_3486.field_15518);
   }

   private static boolean isSolidAt(NearbyBlocks blocks, class_2338 pos) {
      return blocks.solid(pos);
   }

   private boolean tryWindChargeOverWall(class_2338 wallFeet, double goalDy) {
      if (this.windChargeCd > 0 || goalDy < 2.0) {
         return false;
      } else if (!this.bot.method_24828()) {
         return false;
      } else {
         int wcSlot = this.findWindChargeHotbarSlot();
         if (wcSlot < 0) {
            return false;
         } else {
            int prev = this.bot.method_31548().method_67532();
            InventoryUtils.select(this.bot.method_31548(), wcSlot);
            this.bot.method_36457(80.0F);
            BotCommands.jumpOnce(this.server, this.botName);
            class_1799 wc = this.bot.method_6047();
            if (wc.method_31574(class_1802.field_49098)) {
               class_3218 var8 = this.bot.method_51469();
               if (var8 instanceof class_3218) {
                  wc.method_7913(var8, this.bot, class_1268.field_5808);
               }
            }

            InventoryUtils.select(this.bot.method_31548(), prev);
            this.windChargeCd = 40;
            return true;
         }
      }
   }

   private int findWindChargeHotbarSlot() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 9; i++) {
         if (inv.method_5438(i).method_31574(class_1802.field_49098)) {
            return i;
         }
      }

      return -1;
   }

   private static boolean isClimbableAt(NearbyBlocks blocks, class_2338 pos) {
      return blocks.state(pos).method_26164(class_3481.field_22414);
   }

   public boolean hasPath() {
      return this.chasing;
   }

   public boolean isSwimNav() {
      return this.wasSwimming;
   }

   public void reset() {
      this.chasing = false;
      this.runUp = false;
      this.lastPos = null;
      this.reactiveStuckTicks = 0;
      this.reactiveAvoidTicks = 0;
      this.reactiveAvoidDir = 0;
      this.avoidStartGoalDist = Double.MAX_VALUE;
      this.avoidCommitTicks = 0;
      this.avoidHazard = false;
      this.bestGoalDist = Double.MAX_VALUE;
      this.bestGoalRef = null;
      this.reactiveJumpCd = 0;
      this.windChargeCd = 0;
      this.reactiveKnockTicks = 0;
      if (this.wasSwimming) {
         this.bot.method_6100(false);
      }

      this.wasSwimming = false;
      this.waterExit.pause();
      this.planner.reset();
      BotCommands.stopMoving(this.bot);
   }

   private void maybeOpenDoorAhead(class_243 botPos, class_243 steer) {
      if (vexbot.BotSettings.openDoors) {
         if (this.buttonPressCd > 0) {
            this.buttonPressCd--;
         }

         class_1937 level = this.bot.method_51469();
         int fy = (int)Math.floor(botPos.field_1351 + 0.1);
         this.openDoorAt(level, class_2338.method_49637(botPos.field_1352, fy, botPos.field_1350));
         double dx = steer.field_1352 - botPos.field_1352;
         double dz = steer.field_1350 - botPos.field_1350;
         double horiz = Math.sqrt(dx * dx + dz * dz);
         if (horiz > 0.01) {
            double ax = botPos.field_1352 + dx / horiz * 1.1;
            double az = botPos.field_1350 + dz / horiz * 1.1;
            this.openDoorAt(level, class_2338.method_49637(ax, fy, az));
         }
      }
   }

   private void openDoorAt(class_1937 level, class_2338 pos) {
      class_2680 st = level.method_8320(pos);
      if (st.method_26204() instanceof class_2323 door) {
         if (st.method_28498(class_2323.field_10945) && !(Boolean)st.method_11654(class_2323.field_10945)) {
            class_2338 lower = st.method_11654(class_2323.field_10946) == class_2756.field_12609 ? pos.method_10074() : pos;
            class_2680 lowerSt = level.method_8320(lower);
            if (lowerSt.method_26204() instanceof class_2323
               && lowerSt.method_28498(class_2323.field_10945)
               && !(Boolean)lowerSt.method_11654(class_2323.field_10945)) {
               if (!door.method_51169().comp_1471()) {
                  this.pressButtonNear(level, lower);
               } else {
                  level.method_8652(lower, (class_2680)lowerSt.method_11657(class_2323.field_10945, true), 10);
                  class_2680 upperSt = level.method_8320(lower.method_10084());
                  if (upperSt.method_26204() instanceof class_2323 && upperSt.method_28498(class_2323.field_10945)) {
                     level.method_8652(lower.method_10084(), (class_2680)upperSt.method_11657(class_2323.field_10945, true), 10);
                  }

                  level.method_8396(null, lower, class_3417.field_14664, class_3419.field_15245, 1.0F, 1.0F);
                  level.method_33596(this.bot, class_5712.field_28168, lower);
               }
            }
         }
      }
   }

   private void pressButtonNear(class_1937 level, class_2338 doorLower) {
      if (this.buttonPressCd <= 0) {
         class_2338 best = null;
         double bestSqr = 25.0;
         class_243 eye = this.bot.method_33571();

         for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -1; dy <= 2; dy++) {
               for (int dz = -2; dz <= 2; dz++) {
                  class_2338 cand = doorLower.method_10069(dx, dy, dz);
                  class_2680 cs = level.method_8320(cand);
                  if (cs.method_26164(class_3481.field_15493)) {
                     if (cs.method_28498(class_2741.field_12484) && (Boolean)cs.method_11654(class_2741.field_12484)) {
                        return;
                     }

                     double sqr = eye.method_1025(class_243.method_24953(cand));
                     if (sqr < bestSqr) {
                        bestSqr = sqr;
                        best = cand;
                     }
                  }
               }
            }
         }

         if (best != null) {
            class_2680 btn = level.method_8320(best);
            btn.method_55781(level, this.bot, new class_3965(class_243.method_24953(best), class_2350.field_11036, best, false));
            McCompat.swing(this.bot, class_1268.field_5808);
            this.buttonPressCd = 20;
         }
      }
   }
}
