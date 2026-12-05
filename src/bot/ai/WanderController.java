package vexbot.bot.ai;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.minecraft.class_1268;
import net.minecraft.class_1937;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.compat.McCompat;
import vexbot.nav.WanderScan;
import vexbot.util.BotCommands;
import vexbot.util.BotMath;
import vexbot.util.DoorOpener;
import vexbot.util.VexLog;
import vexbot.wander.WanderAreas;

public final class WanderController {
   private static final int DEFAULT_RADIUS = 10;
   private static final double LEG_MAX = 32.0;
   private static final double ARRIVE = 1.0;
   private static final int STALL_TICKS = 100;
   private static final double GROUP_RANGE = 24.0;
   private static final Random RNG = new Random();
   private static final Map<String, class_243> WANDERERS = new ConcurrentHashMap<>();
   private static final Map<String, String> PARTNER = new ConcurrentHashMap<>();
   private final class_3222 bot;
   private final MinecraftServer server;
   private final String botName;
   private final String key;
   private class_243 spawnPos;
   private class_1937 spawnLevel;
   private WanderController.State state = WanderController.State.PICK;
   private WanderController.Activity activity;
   private class_243 dest;
   private class_243 lookAt;
   private String kind;
   private boolean brisk;
   private int chillUntil;
   private int goingTicks;
   private int stallTicks;
   private double bestDist;
   private boolean walking;
   private float lookYawTarget;
   private float lookPitchTarget;
   private float lookPitch;
   private int lookReroll;
   private int glanceTicks;
   private int sneakTicks;
   private String glanceAt;
   private String watch;
   private String nearName;
   private int nearCheckTick = -100;
   private boolean active;

   public WanderController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
      this.botName = bot.method_5820();
      this.key = this.botName.toLowerCase(Locale.ROOT);
      this.spawnPos = bot.method_73189();
      this.spawnLevel = bot.method_51469();
   }

   public boolean isWalking() {
      return this.walking;
   }

   public boolean isActive() {
      return this.active;
   }

   public boolean tick(Consumer<class_243> chase) {
      this.walking = false;
      WanderAreas.Area area = this.area();
      if (area == null) {
         this.reset();
         return false;
      } else {
         class_3218 c = this.bot.method_51469();
         if (c instanceof class_3218) {
            this.active = true;
            WANDERERS.put(this.key, this.bot.method_73189());
            DoorOpener.closeBehind(this.bot);
            if (this.sneakTicks > 0 && --this.sneakTicks == 0) {
               this.bot.method_5660(false);
            }

            class_243 cx = area.centre();
            double fromCentre = horiz(this.bot.method_73189(), cx);
            if (fromCentre > area.radius() + 3 && this.state != WanderController.State.GOING) {
               class_243 back = cx.method_1019(this.bot.method_73189().method_1020(cx).method_1029().method_1021(Math.max(1.0, area.radius() * 0.6)));
               this.go(WanderController.Activity.STROLL, new class_243(back.field_1352, cx.field_1351, back.field_1350), null, null);
            }

            switch (this.state) {
               case PICK:
                  this.pick(c, area);
                  break;
               case GOING:
                  this.tickGoing(chase);
                  break;
               case CHILL:
                  this.tickChill();
            }

            return true;
         } else {
            return false;
         }
      }
   }

   public void reset() {
      this.active = false;
      this.state = WanderController.State.PICK;
      this.dest = this.lookAt = null;
      this.walking = false;
      WANDERERS.remove(this.key);
      String p = PARTNER.remove(this.key);
      if (p != null) {
         PARTNER.remove(p, this.key);
      }

      DoorOpener.forget(this.bot);
      if (this.sneakTicks > 0) {
         this.sneakTicks = 0;
         this.bot.method_5660(false);
      }
   }

   private WanderAreas.Area area() {
      WanderAreas.Area set = WanderAreas.get(this.botName);
      if (set != null) {
         return set.dimension().equals(this.bot.method_51469().method_27983().method_29177().toString()) ? set : null;
      } else if (!vexbot.EffectiveSettings.of(this.botName).wanderWhenIdle()) {
         return null;
      } else {
         if (this.bot.method_51469() != this.spawnLevel || horiz(this.bot.method_73189(), this.spawnPos) > 36.0) {
            this.spawnPos = this.bot.method_73189();
            this.spawnLevel = this.bot.method_51469();
         }

         return new WanderAreas.Area(
            this.bot.method_51469().method_27983().method_29177().toString(), this.spawnPos.field_1352, this.spawnPos.field_1351, this.spawnPos.field_1350, 10
         );
      }
   }

   private void pick(class_3218 level, WanderAreas.Area area) {
      WanderScan.Result scan = WanderScan.get(level, area.centreBlock(), area.radius());
      if (scan == null) {
         this.chill(WanderController.Activity.LOOK, 20, null);
      } else {
         String partner = this.findPartner();
         int wStroll = scan.open.isEmpty() ? 0 : 30;
         int wVisit = scan.pois.isEmpty() ? 0 : 25;
         int wIndoor = scan.indoor.isEmpty() ? 0 : 15;
         int wGroup = partner == null ? 0 : 20;
         int wLook = 10;
         int roll = RNG.nextInt(wStroll + wVisit + wIndoor + wGroup + wLook);
         if ((roll = roll - wStroll) < 0) {
            class_2338 p = this.choose(scan.open, area);
            if (p != null) {
               this.go(WanderController.Activity.STROLL, spot(p), null, null);
               return;
            }
         } else if ((roll = roll - wVisit) < 0) {
            WanderScan.Poi poi = this.choosePoi(scan.pois, area);
            if (poi != null) {
               this.go(WanderController.Activity.VISIT, spot(poi.stand()), class_243.method_24953(poi.look()), poi.kind());
               return;
            }
         } else if ((roll = roll - wIndoor) < 0) {
            class_2338 p = this.choose(scan.indoor, area);
            if (p != null) {
               this.go(WanderController.Activity.INDOORS, spot(p), null, null);
               return;
            }
         } else if ((roll = roll - wGroup) < 0 && this.joinGroup(partner)) {
            return;
         }

         this.chill(WanderController.Activity.LOOK, 50 + RNG.nextInt(80), null);
      }
   }

   private class_2338 choose(List<class_2338> spots, WanderAreas.Area area) {
      class_2338 far = null;

      for (int i = 0; i < 12; i++) {
         class_2338 p = spots.get(RNG.nextInt(spots.size()));
         if (!(horiz(class_243.method_24955(p), area.centre()) > area.radius())
            && (this.dest == null || !(class_243.method_24955(p).method_1025(this.dest) < 9.0))) {
            if (horiz(class_243.method_24955(p), this.bot.method_73189()) <= 32.0) {
               return p;
            }

            if (far == null) {
               far = p;
            }
         }
      }

      return far;
   }

   private WanderScan.Poi choosePoi(List<WanderScan.Poi> pois, WanderAreas.Area area) {
      for (int i = 0; i < 12; i++) {
         WanderScan.Poi p = pois.get(RNG.nextInt(pois.size()));
         class_243 at = class_243.method_24955(p.stand());
         if (!(horiz(at, area.centre()) > area.radius())
            && !(horiz(at, this.bot.method_73189()) > 32.0)
            && (this.lookAt == null || !(class_243.method_24953(p.look()).method_1025(this.lookAt) < 4.0))) {
            return p;
         }
      }

      return null;
   }

   private String findPartner() {
      String best = null;
      double bestD = 576.0;

      for (Entry<String, class_243> e : WANDERERS.entrySet()) {
         if (!e.getKey().equals(this.key)) {
            if (this.server.method_3760().method_14566(e.getKey()) == null) {
               WANDERERS.remove(e.getKey());
            } else {
               double d = e.getValue().method_1025(this.bot.method_73189());
               if (d < bestD && d > 4.0) {
                  bestD = d;
                  best = e.getKey();
               }
            }
         }
      }

      return best;
   }

   private boolean joinGroup(String partner) {
      class_3222 other = this.server.method_3760().method_14566(partner);
      if (other != null && other.method_51469() == this.bot.method_51469()) {
         class_243 o = other.method_73189();

         for (int tries = 0; tries < 8; tries++) {
            double a = Math.atan2(this.bot.method_23321() - o.field_1350, this.bot.method_23317() - o.field_1352)
               + (RNG.nextDouble() - 0.5) * (1.2 + tries * 0.6);
            double r = 1.8 + RNG.nextDouble() * 0.9;
            class_243 to = new class_243(o.field_1352 + Math.cos(a) * r, o.field_1351, o.field_1350 + Math.sin(a) * r);
            if (this.safeToStand(class_2338.method_49638(to))) {
               PARTNER.put(this.key, partner);
               PARTNER.put(partner, this.key);
               this.go(WanderController.Activity.GROUP, to, null, null);
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private boolean safeToStand(class_2338 feet) {
      class_3218 level = this.bot.method_51469();
      if (level.method_8320(feet.method_10074()).method_26220(level, feet.method_10074()).method_1110()) {
         return false;
      } else {
         for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
               for (int dy = 0; dy <= 1; dy++) {
                  class_2338 p = feet.method_10069(dx, dy, dz);
                  class_2680 st = level.method_8320(p);
                  if (dx == 0 && dz == 0 && !st.method_26220(level, p).method_1110()) {
                     return false;
                  }

                  if (st.method_27852(class_2246.field_10343)
                     || st.method_27852(class_2246.field_27879)
                     || st.method_27852(class_2246.field_10036)
                     || st.method_27852(class_2246.field_16999)
                     || !st.method_26227().method_15769()) {
                     return false;
                  }
               }
            }
         }

         return true;
      }
   }

   private static class_243 spot(class_2338 p) {
      return new class_243(p.method_10263() + 0.5 + (RNG.nextDouble() - 0.5) * 0.5, p.method_10264(), p.method_10260() + 0.5 + (RNG.nextDouble() - 0.5) * 0.5);
   }

   private void go(WanderController.Activity act, class_243 to, class_243 look, String kind) {
      this.activity = act;
      this.dest = to;
      this.lookAt = look;
      this.kind = kind;
      this.state = WanderController.State.GOING;
      this.goingTicks = this.stallTicks = 0;
      this.bestDist = Double.MAX_VALUE;
      this.brisk = horiz(to, this.bot.method_73189()) > 14.0 && RNG.nextInt(5) == 0;
      VexLog.detail(
         vexbot.VexBot.LOGGER,
         "[Wander] {} -> {} {} ({} blocks{})",
         this.botName,
         act,
         class_2338.method_49638(to).method_23854(),
         Math.round(horiz(to, this.bot.method_73189())),
         kind == null ? "" : ", " + kind
      );
   }

   private void chill(WanderController.Activity act, int ticks, class_243 look) {
      this.activity = act;
      this.state = WanderController.State.CHILL;
      this.chillUntil = this.server.method_3780() + ticks;
      this.lookAt = look;
      this.lookReroll = 0;
      BotCommands.stopMoving(this.server, this.botName);
      this.bot.method_5728(false);
   }

   private void tickGoing(Consumer<class_243> chase) {
      this.goingTicks++;
      double d = horiz(this.bot.method_73189(), this.dest);
      if (d < 1.0 && Math.abs(this.bot.method_23318() - this.dest.field_1351) < 1.6) {
         this.arrive();
      } else {
         if (d < this.bestDist - 0.3) {
            this.bestDist = d;
            this.stallTicks = 0;
         } else if (++this.stallTicks > 100 || this.goingTicks > 1200) {
            VexLog.detail(
               vexbot.VexBot.LOGGER, "[Wander] {} gave up on {} after {} ticks, {} blocks short", this.botName, this.activity, this.goingTicks, Math.round(d)
            );
            this.dest = null;
            this.chill(WanderController.Activity.LOOK, 30 + RNG.nextInt(40), null);
            return;
         }

         this.walking = true;
         chase.accept(this.dest);
         this.bot.method_5728(this.brisk && d > 6.0);
         this.glanceWhileWalking();
      }
   }

   private void arrive() {
      BotCommands.stopMoving(this.server, this.botName);
      this.bot.method_5728(false);
      switch (this.activity) {
         case VISIT:
            if (this.lookAt != null && !"bed".equals(this.kind) && RNG.nextInt(3) > 0) {
               McCompat.swing(this.bot, class_1268.field_5808);
            }

            this.chill(WanderController.Activity.VISIT, "campfire".equals(this.kind) ? 160 + RNG.nextInt(200) : 80 + RNG.nextInt(160), this.lookAt);
            break;
         case INDOORS:
            this.chill(WanderController.Activity.INDOORS, 120 + RNG.nextInt(180), null);
            break;
         case GROUP:
            if (RNG.nextInt(3) == 0) {
               this.bot.method_5660(true);
               this.sneakTicks = 4;
            }

            this.chill(WanderController.Activity.GROUP, 200 + RNG.nextInt(200), null);
            break;
         default:
            this.chill(WanderController.Activity.STROLL, 40 + RNG.nextInt(100), null);
      }
   }

   private void glanceWhileWalking() {
      if (this.glanceTicks > 0) {
         this.glanceTicks--;
         class_3222 p = this.glanceAt == null ? null : this.server.method_3760().method_14566(this.glanceAt);
         if (p != null && p.method_5739(this.bot) < 14.0F) {
            float[] ang = BotMath.getAngles(
               this.bot.method_23317(), this.bot.method_23320(), this.bot.method_23321(), p.method_23317(), p.method_23320(), p.method_23321()
            );
            float rel = BotMath.wrapDegrees(ang[0] - this.bot.method_36454());
            this.bot.method_5847(this.bot.method_36454() + Math.max(-65.0F, Math.min(65.0F, rel)));
            this.bot.method_36457(Math.max(-25.0F, Math.min(25.0F, ang[1])));
            return;
         }

         this.glanceTicks = 0;
      }

      if (RNG.nextInt(90) == 0) {
         class_3222 near = this.nearestPerson(12.0);
         if (near != null) {
            this.glanceAt = near.method_5820();
            this.glanceTicks = 15 + RNG.nextInt(25);
         }
      }

      if (--this.lookReroll <= 0) {
         this.lookReroll = 40 + RNG.nextInt(60);
         this.lookPitchTarget = (RNG.nextFloat() * 2.0F - 1.0F) * 8.0F;
      }

      this.lookPitch = this.lookPitch + (this.lookPitchTarget - this.lookPitch) * 0.08F;
      this.bot.method_36457(this.lookPitch);
   }

   private void tickChill() {
      BotCommands.stopMoving(this.server, this.botName);
      this.bot.method_5728(false);
      if (this.inWebOrSnow()) {
         this.state = WanderController.State.PICK;
      } else if (this.server.method_3780() >= this.chillUntil) {
         this.state = WanderController.State.PICK;
         if (this.activity == WanderController.Activity.GROUP) {
            String p = PARTNER.remove(this.key);
            if (p != null) {
               PARTNER.remove(p, this.key);
            }
         }
      } else {
         if (--this.lookReroll <= 0) {
            this.lookReroll = 40 + RNG.nextInt(70);
            String p = PARTNER.get(this.key);
            class_3222 near = this.nearestPerson(8.0);
            int roll = RNG.nextInt(100);
            if (p != null && roll < 85) {
               this.watch = p;
            } else if (this.lookAt != null && this.activity == WanderController.Activity.VISIT && roll < 75) {
               this.watch = "spot";
            } else if (near != null && roll < 40) {
               this.watch = near.method_5820();
            } else {
               this.watch = null;
               this.lookYawTarget = this.bot.method_36454() + (RNG.nextFloat() * 2.0F - 1.0F) * 70.0F;
               this.lookPitchTarget = (RNG.nextFloat() * 2.0F - 1.0F) * 12.0F;
            }
         }

         class_243 target = null;
         if ("spot".equals(this.watch)) {
            target = this.lookAt;
         } else if (this.watch != null) {
            class_3222 w = this.server.method_3760().method_14566(this.watch);
            if (w != null && w.method_51469() == this.bot.method_51469() && w.method_5739(this.bot) < 10.0F) {
               target = w.method_33571();
            }
         }

         if (target != null) {
            float[] ang = BotMath.getAngles(
               this.bot.method_23317(), this.bot.method_23320(), this.bot.method_23321(), target.field_1352, target.field_1351, target.field_1350
            );
            this.turnToward(ang[0], ang[1], 7.0F);
         } else {
            this.turnToward(this.lookYawTarget, this.lookPitchTarget, 3.0F);
         }
      }
   }

   private void turnToward(float yaw, float pitch, float maxStep) {
      float head = BotMath.smoothYawToward(this.bot.method_5791(), yaw, maxStep);
      this.bot.method_5847(head);
      if (Math.abs(BotMath.wrapDegrees(head - this.bot.method_36454())) > 45.0F) {
         this.bot.method_36456(BotMath.smoothYawToward(this.bot.method_36454(), head, maxStep));
      }

      this.bot.method_5636(this.bot.method_36454());
      this.lookPitch = this.lookPitch + (pitch - this.lookPitch) * 0.12F;
      this.bot.method_36457(this.lookPitch);
   }

   private class_3222 nearestPerson(double range) {
      int now = this.server.method_3780();
      if (now - this.nearCheckTick < 20) {
         class_3222 p = this.nearName == null ? null : this.server.method_3760().method_14566(this.nearName);
         return p != null && p.method_51469() == this.bot.method_51469() && p.method_5739(this.bot) < range ? p : null;
      } else {
         this.nearCheckTick = now;
         class_3222 best = null;
         double bestD = range * range;

         for (class_3222 p : this.bot.method_51469().method_8503().method_3760().method_14571()) {
            if (p != this.bot && p.method_51469() == this.bot.method_51469() && !p.method_7325()) {
               double d = p.method_5858(this.bot);
               if (d < bestD) {
                  bestD = d;
                  best = p;
               }
            }
         }

         this.nearName = best == null ? null : best.method_5820();
         return best;
      }
   }

   private boolean inWebOrSnow() {
      class_238 box = this.bot.method_5829();

      for (class_2338 p : class_2338.method_10097(
         class_2338.method_49637(box.field_1323, box.field_1322, box.field_1321), class_2338.method_49637(box.field_1320, box.field_1325, box.field_1324)
      )) {
         class_2680 st = this.bot.method_51469().method_8320(p);
         if (st.method_27852(class_2246.field_10343) || st.method_27852(class_2246.field_27879)) {
            return true;
         }
      }

      return false;
   }

   private static double horiz(class_243 a, class_243 b) {
      double dx = a.field_1352 - b.field_1352;
      double dz = a.field_1350 - b.field_1350;
      return Math.sqrt(dx * dx + dz * dz);
   }

   private static enum Activity {
      STROLL,
      VISIT,
      INDOORS,
      GROUP,
      LOOK;
   }

   private static enum State {
      PICK,
      GOING,
      CHILL;
   }
}
