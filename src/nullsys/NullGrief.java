package vexbot.nullsys;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.class_1268;
import net.minecraft.class_1541;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_243;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3965;
import net.minecraft.server.MinecraftServer;
import vexbot.bot.BotManager;
import vexbot.march.TeamMine;
import vexbot.team.TeamManager;
import vexbot.util.BotCommands;
import vexbot.util.InventoryUtils;

public final class NullGrief {
   private static final double PLACE_REACH = 4.2;
   private static final int FIRE_SEARCH = 12;
   private static final int MIN_FIRES = 5;
   private static final int MAX_FIRES = 10;
   private static final int LINE_MAX = 16;
   private static final int LINE_MIN = 4;
   private static final int SHIELD_RANGE = 10;
   private static final int BRACE_FUSE = 25;
   private static final int RETREAT_MIN = 8;
   private static final int LAY_STALL_TICKS = 40;
   private static final int MAX_LIGHT_TRIES = 5;
   private static final int FIRE_STALL_TICKS = 60;
   private static final int MAX_FIRE_GIVEUPS = 6;
   private static final class_2350[] FIRE_FACES = new class_2350[]{
      class_2350.field_11036, class_2350.field_11043, class_2350.field_11034, class_2350.field_11035, class_2350.field_11039
   };
   private static final int REJOIN_TICKS = 200;
   private static final Map<String, NullGrief.Job> JOBS = new LinkedHashMap<>();
   static final boolean DEBUG = Boolean.getBoolean("vexbot.nulldebug");
   private static long tick;
   public static final int NO_SUCH_TEAM = -1;

   private NullGrief() {
   }

   private static String key(String s) {
      return s == null ? "" : s.toLowerCase(Locale.ROOT);
   }

   public static int start(MinecraftServer server, String teamName, int seconds, int tnt, boolean setFire) {
      String team = TeamManager.canonicalName(teamName);
      if (team != null && TeamManager.exists(team)) {
         TeamMine.stop(team);
         stop(server, team);
         NullGrief.Job job = new NullGrief.Job(team, tick + seconds * 20L, tnt, setFire);
         JOBS.put(key(team), job);
         refreshRoster(server, job);
         int roster = job.griefers.size();
         if (roster == 0) {
            JOBS.remove(key(team));
            vexbot.VexBot.LOGGER.info("[VexBot] [Grief] team '{}' has no bot online to grief with.", team);
            return 0;
         } else {
            vexbot.VexBot.LOGGER
               .info("[VexBot] [Grief] team '{}' griefing for {}s with {} TNT each (fires: {}), roster {}.", new Object[]{team, seconds, tnt, setFire, roster});
            return roster;
         }
      } else {
         return -1;
      }
   }

   public static int stop(MinecraftServer server, String teamName) {
      NullGrief.Job job = JOBS.remove(key(TeamManager.canonicalName(teamName) == null ? teamName : TeamManager.canonicalName(teamName)));
      if (job == null) {
         return 0;
      } else {
         int n = job.griefers.size();

         for (NullGrief.Griefer g : new ArrayList<>(job.griefers.values())) {
            release(server, job, g);
         }

         return n;
      }
   }

   public static boolean isGriefing(class_3222 bot) {
      if (bot != null && !JOBS.isEmpty()) {
         String k = key(bot.method_7334().name());

         for (NullGrief.Job job : JOBS.values()) {
            if (job.griefers.containsKey(k)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static void serverTick(MinecraftServer server) {
      tick++;
      if (!JOBS.isEmpty()) {
         for (NullGrief.Job job : new ArrayList<>(JOBS.values())) {
            if (tick >= job.endTick) {
               stop(server, job.team);
            } else {
               standDownFighters(server, job);
               if (tick % 20L == 0L) {
                  refreshRoster(server, job);
               }
            }
         }
      }
   }

   private static void refreshRoster(MinecraftServer server, NullGrief.Job job) {
      TeamManager.BotTeam team = TeamManager.get(job.team);
      if (team != null) {
         for (String name : team.getBotNames()) {
            String k = key(name);
            if (!job.griefers.containsKey(k) && !job.finished.contains(k)) {
               Long when = job.released.get(k);
               if (when == null || tick - when >= 200L) {
                  class_3222 bot = BotManager.resolveTrackedBotPlayer(server, name);
                  if (bot != null) {
                     Integer left = job.leftover.remove(k);
                     NullGrief.Griefer g = new NullGrief.Griefer(name, bot, left != null ? left : job.tnt, left == null && job.setFire);
                     job.released.remove(k);
                     job.griefers.put(k, g);
                     BotCommands.stopMoving(server, name);
                  }
               }
            }
         }
      }
   }

   private static void release(MinecraftServer server, NullGrief.Job job, NullGrief.Griefer g) {
      job.griefers.remove(key(g.name));
      class_3222 bot = BotManager.resolveTrackedBotPlayer(server, g.name);
      if (bot != null) {
         BotCommands.stopMoving(server, g.name);
         if (bot.method_6115()) {
            bot.method_6021();
         }

         class_1661 inv = bot.method_31548();

         for (int slot : new int[]{g.tntSlot, g.fireSlot}) {
            if (slot >= 0) {
               class_1799 in = inv.method_5438(slot);
               if (in.method_31574(class_1802.field_8626) || in.method_31574(class_1802.field_8884)) {
                  inv.method_5447(slot, class_1799.field_8037);
               }

               class_1799 back = g.stash.get(slot);
               if (back != null && !back.method_7960()) {
                  inv.method_5447(slot, back);
               }
            }
         }

         if (g.offhandBefore != null) {
            class_1799 held = bot.method_6079();
            bot.method_6122(class_1268.field_5810, g.offhandBefore);
            g.offhandBefore = null;
            if (held.method_31574(class_1802.field_8255) && g.shieldFrom >= 0) {
               inv.method_5447(g.shieldFrom, held);
            }

            g.shieldFrom = -1;
         }

         if (bot.method_5805()) {
            InventoryUtils.select(inv, g.previousSlot);
         }
      }
   }

   public static boolean tick(class_3222 bot, MinecraftServer server, Consumer<class_243> chase) {
      if (!JOBS.isEmpty() && bot != null) {
         String k = key(bot.method_7334().name());
         NullGrief.Job job = null;
         NullGrief.Griefer g = null;

         for (NullGrief.Job j : JOBS.values()) {
            NullGrief.Griefer cand = j.griefers.get(k);
            if (cand != null) {
               job = j;
               g = cand;
               break;
            }
         }

         if (job == null) {
            return false;
         } else {
            if (DEBUG && tick % 10L == 0L) {
               vexbot.VexBot.LOGGER
                  .info(
                     "[VexBot] [GriefDBG] {} phase={} reserve={} primed={} off={}",
                     new Object[]{
                        bot.method_7334().name(),
                        g.phase,
                        g.reserve,
                        nearestPrimed(bot) == null ? "-" : String.valueOf((int)nearestPrimed(bot).method_5739(bot)),
                        bot.method_6079().method_7960() ? "-" : bot.method_6079().method_7909()
                     }
                  );
            }

            if (g.phase == NullGrief.Phase.DONE) {
               finish(server, job, g);
               return false;
            } else {
               class_3218 var11 = bot.method_51469();
               class_3218 level = var11 instanceof class_3218 ? var11 : null;
               if (level == null) {
                  return false;
               } else {
                  class_1541 live = nearestPrimed(bot);
                  if (live != null && live.method_5739(bot) <= 10.0F) {
                     brace(server, bot, g, live, chase);
                     return true;
                  } else {
                     if (bot.method_6115() && bot.method_6058() == class_1268.field_5810) {
                        bot.method_6021();
                     }
                     return switch (g.phase) {
                        case FIRE -> doFire(server, level, bot, g, chase);
                        case PLACE -> doPlace(server, level, bot, job, g, chase);
                        case LIGHT -> doLight(server, level, bot, g, chase);
                        case RETREAT -> doRetreat(server, bot, g, chase);
                        case DONE -> {
                           finish(server, job, g);
                           yield false;
                        }
                     };
                  }
               }
            }
         }
      } else {
         return false;
      }
   }

   private static void finish(MinecraftServer server, NullGrief.Job job, NullGrief.Griefer g) {
      job.finished.add(key(g.name));
      release(server, job, g);
   }

   private static boolean doFire(MinecraftServer server, class_3218 level, class_3222 bot, NullGrief.Griefer g, Consumer<class_243> chase) {
      if (g.firesLit >= g.firesWanted) {
         g.phase = NullGrief.Phase.PLACE;
         return true;
      } else if (g.fireTarget == null && !pickFireTarget(level, bot, g)) {
         g.phase = NullGrief.Phase.PLACE;
         return true;
      } else {
         class_243 aim = class_243.method_24953(g.fireTarget).method_43206(g.fireFace, 0.5);
         if (bot.method_33571().method_1022(aim) > 4.2) {
            if (++g.fireTicks > 60) {
               g.fireTarget = null;
               g.fireTicks = 0;
               if (++g.fireGiveUps >= 6) {
                  g.phase = NullGrief.Phase.PLACE;
               }

               return true;
            } else {
               chase.accept(aim);
               return true;
            }
         } else {
            g.fireTicks = 0;
            if (!holdFlint(bot, g)) {
               g.phase = NullGrief.Phase.PLACE;
               return true;
            } else {
               BotCommands.stopMoving(server, g.name);
               lookAt(bot, aim);
               class_3965 hit = new class_3965(aim, g.fireFace, g.fireTarget, false);
               bot.field_13974.method_14262(bot, level, bot.method_6047(), class_1268.field_5808, hit);
               g.firesLit++;
               g.fireTarget = null;
               return true;
            }
         }
      }
   }

   private static boolean pickFireTarget(class_3218 level, class_3222 bot, NullGrief.Griefer g) {
      class_2338 at = bot.method_24515();

      for (int tries = 0; tries < 160; tries++) {
         class_2338 p = at.method_10069(
            bot.method_59922().method_43048(25) - 12, bot.method_59922().method_43048(7) - 3, bot.method_59922().method_43048(25) - 12
         );
         if (level.method_8320(p).method_50011()) {
            for (class_2350 d : FIRE_FACES) {
               if (level.method_8320(p.method_10093(d)).method_26215()) {
                  g.fireTarget = p;
                  g.fireFace = d;
                  g.fireTicks = 0;
                  return true;
               }
            }
         }
      }

      return false;
   }

   private static boolean doPlace(MinecraftServer server, class_3218 level, class_3222 bot, NullGrief.Job job, NullGrief.Griefer g, Consumer<class_243> chase) {
      if (g.tntLeft(bot) <= 0) {
         g.phase = NullGrief.Phase.DONE;
         return true;
      } else if (g.line == null && !planLine(level, bot, g)) {
         wander(server, bot, g, chase);
         return true;
      } else if (g.next >= g.line.size()) {
         g.phase = NullGrief.Phase.LIGHT;
         g.lightTries = 0;
         return true;
      } else if (++g.layTicks > 40) {
         g.line = null;
         g.next = 0;
         g.layTicks = 0;
         return true;
      } else {
         class_2338 spot = g.line.get(g.next);
         class_243 aim = class_243.method_24953(spot.method_10074()).method_1031(0.0, 0.5, 0.0);
         if (bot.method_33571().method_1022(aim) > 4.2) {
            chase.accept(aim);
            return true;
         } else if (!holdTnt(bot, g)) {
            g.phase = NullGrief.Phase.DONE;
            return true;
         } else {
            BotCommands.stopMoving(server, g.name);
            lookAt(bot, aim);
            class_3965 hit = new class_3965(aim, class_2350.field_11036, spot.method_10074(), false);
            bot.field_13974.method_14262(bot, level, bot.method_6047(), class_1268.field_5808, hit);
            if (!level.method_8320(spot).method_26215()) {
               g.next++;
               g.layTicks = 0;
            }

            return true;
         }
      }
   }

   private static boolean planLine(class_3218 level, class_3222 bot, NullGrief.Griefer g) {
      int want = Math.min(16, Math.max(4, g.tntLeft(bot)));
      class_2350 dir = class_2350.method_10150(bot.method_36454());
      class_2338 start = bot.method_24515().method_10079(dir, 2);
      List<class_2338> line = new ArrayList<>();

      for (int i = 0; i < want; i++) {
         class_2338 p = start.method_10079(dir, i);
         class_2338 ground = standOn(level, p);
         if (ground == null) {
            break;
         }

         line.add(ground);
      }

      if (line.size() < 4) {
         return false;
      } else {
         g.line = line;
         g.next = 0;
         g.layTicks = 0;
         return true;
      }
   }

   private static class_2338 standOn(class_3218 level, class_2338 p) {
      for (int dy = 2; dy >= -3; dy--) {
         class_2338 at = p.method_10069(0, dy, 0);
         if (level.method_8320(at).method_26215() && !level.method_8320(at.method_10074()).method_26220(level, at.method_10074()).method_1110()) {
            return at;
         }
      }

      return null;
   }

   private static boolean doLight(MinecraftServer server, class_3218 level, class_3222 bot, NullGrief.Griefer g, Consumer<class_243> chase) {
      if (g.line != null && !g.line.isEmpty()) {
         class_2338 first = g.line.get(0);
         if (!level.method_8320(first).method_27852(class_2246.field_10375)) {
            g.line = null;
            g.next = 0;
            g.phase = NullGrief.Phase.PLACE;
            return true;
         } else {
            class_243 aim = class_243.method_24953(first);
            if (bot.method_33571().method_1022(aim) > 4.2) {
               chase.accept(aim);
               return true;
            } else if (!holdFlint(bot, g)) {
               g.phase = NullGrief.Phase.DONE;
               return true;
            } else {
               BotCommands.stopMoving(server, g.name);
               lookAt(bot, aim);
               class_3965 hit = new class_3965(aim, class_2350.field_11036, first, false);
               bot.field_13974.method_14262(bot, level, bot.method_6047(), class_1268.field_5808, hit);
               if (++g.lightTries >= 5 || !level.method_8320(first).method_27852(class_2246.field_10375)) {
                  g.phase = NullGrief.Phase.RETREAT;
               }

               return true;
            }
         }
      } else {
         g.phase = NullGrief.Phase.PLACE;
         return true;
      }
   }

   private static boolean doRetreat(MinecraftServer server, class_3222 bot, NullGrief.Griefer g, Consumer<class_243> chase) {
      class_1541 live = nearestPrimed(bot);
      class_2338 from = g.line != null && !g.line.isEmpty() ? g.line.get(0) : bot.method_24515();
      double away = Math.sqrt(bot.method_5649(from.method_10263() + 0.5, bot.method_23318(), from.method_10260() + 0.5));
      if (live == null && away >= 8.0) {
         g.line = null;
         g.next = 0;
         g.lightTries = 0;
         g.phase = g.tntLeft(bot) > 0 ? NullGrief.Phase.PLACE : NullGrief.Phase.DONE;
         return true;
      } else {
         class_243 here = bot.method_73189();
         class_243 dir = here.method_1020(class_243.method_24953(from)).method_1029();
         if (dir.method_1027() < 1.0E-6) {
            dir = new class_243(1.0, 0.0, 0.0);
         }

         chase.accept(here.method_1019(dir.method_1021(12.0)));
         return true;
      }
   }

   private static void brace(MinecraftServer server, class_3222 bot, NullGrief.Griefer g, class_1541 live, Consumer<class_243> chase) {
      holdShield(bot, g);
      if (!bot.method_6115()) {
         bot.method_6019(class_1268.field_5810);
      }

      if (live.method_6969() <= 25) {
         BotCommands.stopMoving(server, g.name);
         lookAt(bot, live.method_73189());
      } else {
         class_243 here = bot.method_73189();
         class_243 dir = here.method_1020(live.method_73189()).method_1029();
         if (dir.method_1027() < 1.0E-6) {
            dir = new class_243(1.0, 0.0, 0.0);
         }

         chase.accept(here.method_1019(dir.method_1021(10.0)));
      }
   }

   private static void standDownFighters(MinecraftServer server, NullGrief.Job job) {
      for (NullGrief.Griefer g : new ArrayList<>(job.griefers.values())) {
         class_3222 bot = BotManager.resolveTrackedBotPlayer(server, g.name);
         if (bot != null && fighting(bot)) {
            if (DEBUG) {
               vexbot.VexBot.LOGGER.info("[VexBot] [GriefDBG] {} stands down to fight {}", g.name, BotManager.currentTargetName(g.name));
            }

            String k = key(g.name);
            job.released.put(k, tick);
            job.leftover.put(k, g.tntLeft(bot));
            release(server, job, g);
         }
      }
   }

   private static boolean fighting(class_3222 bot) {
      return BotManager.currentTargetName(bot.method_7334().name()) != null;
   }

   private static class_1541 nearestPrimed(class_3222 bot) {
      List<class_1541> near = bot.method_51469().method_18467(class_1541.class, bot.method_5829().method_1014(10.0));
      class_1541 best = null;
      double bestD = Double.MAX_VALUE;

      for (class_1541 t : near) {
         double d = t.method_5858(bot);
         if (d < bestD) {
            bestD = d;
            best = t;
         }
      }

      return best;
   }

   private static boolean holdTnt(class_3222 bot, NullGrief.Griefer g) {
      class_1661 inv = bot.method_31548();
      if (g.tntSlot >= 0 && inv.method_5438(g.tntSlot).method_31574(class_1802.field_8626)) {
         InventoryUtils.select(inv, g.tntSlot);
         return true;
      } else if (g.reserve <= 0) {
         return false;
      } else {
         int slot = claimSlot(bot, g);
         if (slot < 0) {
            return false;
         } else {
            int give = Math.min(g.reserve, class_1802.field_8626.method_7882());
            inv.method_5447(slot, new class_1799(class_1802.field_8626, give));
            g.reserve -= give;
            g.tntSlot = slot;
            InventoryUtils.select(inv, slot);
            return true;
         }
      }
   }

   private static boolean holdFlint(class_3222 bot, NullGrief.Griefer g) {
      class_1661 inv = bot.method_31548();
      if (g.fireSlot >= 0 && inv.method_5438(g.fireSlot).method_31574(class_1802.field_8884)) {
         InventoryUtils.select(inv, g.fireSlot);
         return true;
      } else {
         int slot = claimSlot(bot, g);
         if (slot < 0) {
            return false;
         } else {
            inv.method_5447(slot, new class_1799(class_1802.field_8884));
            g.fireSlot = slot;
            InventoryUtils.select(inv, slot);
            return true;
         }
      }
   }

   private static void holdShield(class_3222 bot, NullGrief.Griefer g) {
      if (!bot.method_6079().method_31574(class_1802.field_8255)) {
         if (g.offhandBefore == null) {
            g.offhandBefore = bot.method_6079().method_7972();
         }

         class_1661 inv = bot.method_31548();

         for (int i = 0; i < 36; i++) {
            if (inv.method_5438(i).method_31574(class_1802.field_8255)) {
               bot.method_6122(class_1268.field_5810, inv.method_5438(i).method_7972());
               inv.method_5447(i, class_1799.field_8037);
               g.shieldFrom = i;
               return;
            }
         }

         bot.method_6122(class_1268.field_5810, new class_1799(class_1802.field_8255));
         g.shieldFrom = -1;
      }
   }

   private static int claimSlot(class_3222 bot, NullGrief.Griefer g) {
      class_1661 inv = bot.method_31548();

      for (int i = 0; i < 9; i++) {
         if (inv.method_5438(i).method_7960() && i != g.tntSlot && i != g.fireSlot) {
            return i;
         }
      }

      for (int ix = 8; ix >= 0; ix--) {
         if (ix != g.tntSlot && ix != g.fireSlot && !InventoryUtils.isProtected(inv.method_5438(ix))) {
            g.stash.put(ix, inv.method_5438(ix).method_7972());
            inv.method_5447(ix, class_1799.field_8037);
            return ix;
         }
      }

      return -1;
   }

   private static void wander(MinecraftServer server, class_3222 bot, NullGrief.Griefer g, Consumer<class_243> chase) {
      class_2350 d = class_2350.method_10139(bot.method_59922().method_43048(4));
      chase.accept(bot.method_73189().method_43206(d, 8 + bot.method_59922().method_43048(8)));
   }

   private static void lookAt(class_3222 bot, class_243 at) {
      class_243 eye = bot.method_33571();
      double dx = at.field_1352 - eye.field_1352;
      double dy = at.field_1351 - eye.field_1351;
      double dz = at.field_1350 - eye.field_1350;
      double flat = Math.sqrt(dx * dx + dz * dz);
      bot.method_36456((float)Math.toDegrees(Math.atan2(-dx, dz)));
      bot.method_36457((float)(-Math.toDegrees(Math.atan2(dy, flat))));
      bot.field_6241 = bot.method_36454();
   }

   private static final class Griefer {
      final String name;
      final int previousSlot;
      NullGrief.Phase phase;
      int reserve;
      final int firesWanted;
      int firesLit;
      int tntSlot = -1;
      int fireSlot = -1;
      final Map<Integer, class_1799> stash = new HashMap<>();
      class_1799 offhandBefore;
      int shieldFrom = -1;
      List<class_2338> line;
      int next;
      int lightTries;
      int layTicks;
      class_2338 fireTarget;
      class_2350 fireFace;
      int fireTicks;
      int fireGiveUps;

      Griefer(String name, class_3222 bot, int tnt, boolean setFire) {
         this.name = name;
         this.previousSlot = InventoryUtils.selected(bot.method_31548());
         this.reserve = tnt;
         this.firesWanted = setFire ? 5 + bot.method_59922().method_43048(6) : 0;
         this.phase = setFire ? NullGrief.Phase.FIRE : NullGrief.Phase.PLACE;
      }

      int tntLeft(class_3222 bot) {
         int inHand = this.tntSlot < 0
            ? 0
            : (
               bot.method_31548().method_5438(this.tntSlot).method_31574(class_1802.field_8626)
                  ? bot.method_31548().method_5438(this.tntSlot).method_7947()
                  : 0
            );
         return this.reserve + inHand;
      }
   }

   private static final class Job {
      final String team;
      final long endTick;
      final int tnt;
      final boolean setFire;
      final Map<String, NullGrief.Griefer> griefers = new LinkedHashMap<>();
      final Set<String> finished = new HashSet<>();
      final Map<String, Long> released = new HashMap<>();
      final Map<String, Integer> leftover = new HashMap<>();

      Job(String team, long endTick, int tnt, boolean setFire) {
         this.team = team;
         this.endTick = endTick;
         this.tnt = tnt;
         this.setFire = setFire;
      }
   }

   private static enum Phase {
      FIRE,
      PLACE,
      LIGHT,
      RETREAT,
      DONE;
   }
}
