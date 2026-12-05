package vexbot.util;

import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.UUID;
import net.minecraft.class_1282;
import net.minecraft.class_1297;
import net.minecraft.class_1511;
import net.minecraft.class_1541;
import net.minecraft.class_243;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3959;
import net.minecraft.class_3959.class_242;
import net.minecraft.class_3959.class_3960;
import net.minecraft.server.MinecraftServer;
import vexbot.team.TeamManager;
import vexbot.tierlab.TierLab;

public final class ExplosionRules {
   private static final double NOTE_RADIUS = 12.0;
   private static final int MAX_NOTES = 256;
   private static final ArrayDeque<ExplosionRules.Note> NOTES = new ArrayDeque<>();
   private static final int STRIKE_TICKS = 600;
   private static final double STRIKE_RADIUS = 96.0;
   private static final double AIM_RANGE = 256.0;
   private static final ArrayDeque<ExplosionRules.Strike> STRIKES = new ArrayDeque<>();

   private ExplosionRules() {
   }

   public static synchronized void noteStrike(class_3222 player) {
      MinecraftServer server = vexbot.VexBot.SERVER;
      if (server != null) {
         class_3218 tick = player.method_51469();
         if (tick instanceof class_3218) {
            int var7 = server.method_3780();

            while (!STRIKES.isEmpty() && STRIKES.peekFirst().tick() < var7 - 600) {
               STRIKES.removeFirst();
            }

            if (STRIKES.size() >= 256) {
               STRIKES.removeFirst();
            }

            class_243 eye = player.method_33571();
            class_243 end = eye.method_1019(player.method_5828(1.0F).method_1021(256.0));
            class_243 hit = tick.method_17742(new class_3959(eye, end, class_3960.field_17559, class_242.field_1348, player)).method_17784();
            STRIKES.addLast(
               new ExplosionRules.Strike(player.method_5667(), tick, player.method_23317(), player.method_23321(), hit.field_1352, hit.field_1350, var7)
            );
            return;
         }
      }
   }

   public static synchronized void note(class_3222 player, class_243 pos) {
      MinecraftServer server = vexbot.VexBot.SERVER;
      if (server != null) {
         class_3218 tick = player.method_51469();
         if (tick instanceof class_3218) {
            int var5 = server.method_3780();

            while (!NOTES.isEmpty() && NOTES.peekFirst().tick() < var5 - 1) {
               NOTES.removeFirst();
            }

            if (NOTES.size() >= 256) {
               NOTES.removeFirst();
            }

            NOTES.addLast(new ExplosionRules.Note(player.method_5667(), tick, pos, var5));
            return;
         }
      }
   }

   public static boolean blocksAllowed(class_3218 level, class_243 center, class_1297 direct, class_1297 indirect, class_1282 source) {
      if (TierLab.active(level.method_8503())) {
         return false;
      } else if (allEnabled()) {
         return true;
      } else {
         class_3222 actor = actor(level, center, direct, indirect, source);
         return actor == null || allowedFor(actor);
      }
   }

   public static boolean allowedFor(class_3222 player) {
      TeamManager.BotTeam team = TeamManager.getTeamForMember(player.method_5820());
      return team != null ? team.doBlockExplosion : vexbot.BotSettings.doBlockExplosion;
   }

   private static boolean allEnabled() {
      if (!vexbot.BotSettings.doBlockExplosion) {
         return false;
      } else {
         for (TeamManager.BotTeam t : TeamManager.allTeams()) {
            if (!t.doBlockExplosion) {
               return false;
            }
         }

         return true;
      }
   }

   private static class_3222 actor(class_3218 level, class_243 center, class_1297 direct, class_1297 indirect, class_1282 source) {
      if (indirect instanceof class_3222 p) {
         return p;
      } else if (source != null && source.method_5529() instanceof class_3222 p) {
         return p;
      } else {
         if (direct instanceof class_1541 tnt && tnt.method_6970() == null) {
            class_3222 striker = striker(level, center, tnt.field_6012);
            if (striker != null) {
               return striker;
            }
         }

         return direct != null && !(direct instanceof class_1511) ? null : noted(level, center);
      }
   }

   private static synchronized class_3222 striker(class_3218 level, class_243 center, int age) {
      MinecraftServer server = vexbot.VexBot.SERVER;
      if (server != null && !STRIKES.isEmpty()) {
         int spawned = server.method_3780() - age;
         ExplosionRules.Strike best = null;
         double bestD = 9216.0;

         for (ExplosionRules.Strike s : STRIKES) {
            if (s.level() == level && s.tick() <= spawned + 1 && spawned - s.tick() <= 600) {
               double dh = sq(center.field_1352 - s.hx()) + sq(center.field_1350 - s.hz());
               double dc = sq(center.field_1352 - s.cx()) + sq(center.field_1350 - s.cz());
               double d = Math.min(dh, dc);
               if (d <= bestD) {
                  bestD = d;
                  best = s;
               }
            }
         }

         return best == null ? null : server.method_3760().method_14602(best.player());
      } else {
         return null;
      }
   }

   private static double sq(double v) {
      return v * v;
   }

   private static synchronized class_3222 noted(class_3218 level, class_243 center) {
      MinecraftServer server = vexbot.VexBot.SERVER;
      if (server == null) {
         return null;
      } else {
         int tick = server.method_3780();
         ExplosionRules.Note best = null;
         double bestD = 144.0;
         Iterator<ExplosionRules.Note> it = NOTES.descendingIterator();

         while (it.hasNext()) {
            ExplosionRules.Note n = it.next();
            if (n.tick() >= tick - 1 && n.level() == level) {
               double d = n.pos().method_1025(center);
               if (d <= bestD) {
                  bestD = d;
                  best = n;
               }
            }
         }

         return best == null ? null : server.method_3760().method_14602(best.player());
      }
   }

   private record Note(UUID player, class_3218 level, class_243 pos, int tick) {
   }

   private record Strike(UUID player, class_3218 level, double cx, double cz, double hx, double hz, int tick) {
   }
}
