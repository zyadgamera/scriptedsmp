package vexbot.bot.ai;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.class_243;
import net.minecraft.class_3222;
import net.minecraft.class_3532;
import net.minecraft.server.MinecraftServer;
import vexbot.fakeplayer.bot.BotPlayer;
import vexbot.util.BotMath;

final class IdleHumanizer {
   private static final double ATTEND_RANGE = 16.0;
   private static final float OUT_OF_RANGE_SQ = 257.0F;
   private static final float MAX_YAW_STEP = 14.0F;
   private static final float MAX_PITCH_STEP = 9.0F;
   private static final float EASE = 0.35F;
   private final class_3222 bot;
   private final MinecraftServer server;
   private final String botName;
   private float goalYaw;
   private float goalPitch;
   private boolean hasGoal = false;
   private int holdTicks = 0;
   private boolean glancing = false;
   private UUID attending = null;
   private static MinecraftServer scanServer;
   private static int scanTick = Integer.MIN_VALUE;
   private static int scanSize;
   private static class_3222[] scanPlayers = new class_3222[0];
   private static double[] scanX = new double[0];
   private static double[] scanY = new double[0];
   private static double[] scanZ = new double[0];
   private static boolean[] scanBot = new boolean[0];

   IdleHumanizer(class_3222 bot, MinecraftServer server, String botName) {
      this.bot = bot;
      this.server = server;
      this.botName = botName;
   }

   void tick(int tickCount) {
      if (this.bot.field_6235 <= 0) {
         this.pickGaze(this.nearestPerson());
         this.easeHead();
      }
   }

   private static void scanEveryone(MinecraftServer server) {
      List<class_3222> players = server.method_3760().method_14571();
      int n = players.size();
      if (scanPlayers.length < n) {
         int cap = Math.max(n, scanPlayers.length * 2);
         scanPlayers = new class_3222[cap];
         scanX = new double[cap];
         scanY = new double[cap];
         scanZ = new double[cap];
         scanBot = new boolean[cap];
      } else if (scanSize > n) {
         Arrays.fill(scanPlayers, n, scanSize, null);
      }

      for (int i = 0; i < n; i++) {
         class_3222 p = players.get(i);
         scanPlayers[i] = p;
         scanX[i] = p.method_23317();
         scanY[i] = p.method_23318();
         scanZ[i] = p.method_23321();
         scanBot[i] = p instanceof BotPlayer;
      }

      scanSize = n;
      scanServer = server;
      scanTick = server.method_3780();
   }

   private class_3222 nearestPerson() {
      if (scanServer != this.server || scanTick != this.server.method_3780()) {
         scanEveryone(this.server);
      }

      double bx = this.bot.method_23317();
      double by = this.bot.method_23318();
      double bz = this.bot.method_23321();
      class_3222 best = null;
      double bestScore = Double.MAX_VALUE;

      for (int i = 0; i < scanSize; i++) {
         float f = (float)(bx - scanX[i]);
         float g = (float)(by - scanY[i]);
         float h = (float)(bz - scanZ[i]);
         float sq = f * f + g * g + h * h;
         if (!(sq > 257.0F)) {
            double d = class_3532.method_15355(sq);
            if (!(d > 16.0)) {
               double score = scanBot[i] ? d + 4.0 : d;
               if (!(score >= bestScore)) {
                  class_3222 p = scanPlayers[i];
                  if (p != this.bot
                     && p.method_5805()
                     && !p.method_7325()
                     && p.method_51469() == this.bot.method_51469()
                     && !p.method_5820().equals(this.botName)) {
                     bestScore = score;
                     best = p;
                  }
               }
            }
         }
      }

      return best;
   }

   private void pickGaze(class_3222 near) {
      ThreadLocalRandom r = ThreadLocalRandom.current();
      if (this.holdTicks > 0) {
         this.holdTicks--;
      }

      if (near != null) {
         if (!near.method_5667().equals(this.attending)) {
            this.attending = near.method_5667();
            this.glancing = false;
            this.holdTicks = 60 + r.nextInt(120);
         }

         if (this.holdTicks <= 0) {
            if (this.glancing) {
               this.glancing = false;
               this.holdTicks = 60 + r.nextInt(140);
            } else {
               this.glancing = true;
               this.holdTicks = 15 + r.nextInt(30);
               this.goalYaw = this.bot.method_5791() + (r.nextBoolean() ? 1 : -1) * (float)r.nextDouble(25.0, 80.0);
               this.goalPitch = (float)r.nextDouble(-5.0, 25.0);
               this.hasGoal = true;
            }
         }

         if (!this.glancing) {
            this.setGoalAt(new class_243(near.method_23317(), near.method_23320(), near.method_23321()));
         }
      } else {
         this.attending = null;
         this.glancing = false;
         if (this.holdTicks <= 0 || !this.hasGoal) {
            this.goalYaw = this.bot.method_5791() + (float)r.nextDouble(-70.0, 70.0);
            this.goalPitch = (float)r.nextDouble(-8.0, 22.0);
            this.hasGoal = true;
            this.holdTicks = 40 + r.nextInt(100);
         }
      }
   }

   private void setGoalAt(class_243 p) {
      class_243 eye = this.bot.method_33571();
      float[] a = BotMath.getAngles(eye.field_1352, eye.field_1351, eye.field_1350, p.field_1352, p.field_1351, p.field_1350);
      this.goalYaw = a[0];
      this.goalPitch = a[1];
      this.hasGoal = true;
   }

   private void easeHead() {
      if (this.hasGoal) {
         ThreadLocalRandom r = ThreadLocalRandom.current();
         float yaw = this.bot.method_5791();
         float pitch = this.bot.method_36455();
         float dy = BotMath.wrapDegrees(this.goalYaw - yaw);
         float dp = this.goalPitch - pitch;
         float stepY = Math.abs(dy) < 0.4F ? 0.0F : Math.min(14.0F, Math.max(0.4F, Math.abs(dy) * 0.35F));
         float stepP = Math.abs(dp) < 0.3F ? 0.0F : Math.min(9.0F, Math.max(0.3F, Math.abs(dp) * 0.35F));
         yaw += Math.signum(dy) * stepY;
         pitch += Math.signum(dp) * stepP;
         if (r.nextInt(7) == 0) {
            yaw += (float)r.nextDouble(-0.25, 0.25);
            pitch += (float)r.nextDouble(-0.15, 0.15);
         }

         yaw = BotMath.wrapDegrees(yaw);
         pitch = Math.max(-90.0F, Math.min(90.0F, pitch));
         this.bot.method_36456(yaw);
         this.bot.method_5847(yaw);
         float off = BotMath.wrapDegrees(yaw - this.bot.field_6283);
         if (off > 50.0F) {
            this.bot.method_5636(yaw - 50.0F);
         }

         if (off < -50.0F) {
            this.bot.method_5636(yaw + 50.0F);
         }

         this.bot.method_36457(pitch);
      }
   }
}
