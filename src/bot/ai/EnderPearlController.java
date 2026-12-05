package vexbot.bot.ai;

import net.minecraft.class_1268;
import net.minecraft.class_1309;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3486;
import net.minecraft.class_3959;
import net.minecraft.class_239.class_240;
import net.minecraft.class_3959.class_242;
import net.minecraft.class_3959.class_3960;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vexbot.util.BotCommands;
import vexbot.util.InventoryUtils;
import vexbot.util.VexLog;

public final class EnderPearlController {
   private static final Logger LOGGER = LoggerFactory.getLogger("VexBot-Pearl");
   private static final float THROW_PITCH = -22.0F;
   private static final int COOLDOWN_TICKS = 120;
   private static final int OFFENSIVE_COOLDOWN_TICKS = 44;
   private static final int POST_LAND_WEB_BLOCK_TICKS = 20;
   private static final int PEARL_FLIGHT_MAX_TICKS = 60;
   private static final int JUMP_QUEUE_MAX_TICKS = 4;
   private static final double JUMP_BOOST_MIN_DIST = 20.0;
   private static final int CHAIN_MIN_ELAPSED = 20;
   private static final int CHAIN_MAX_ELAPSED = 90;
   private static final double CHAIN_THREAT_DIST = 9.0;
   private static final int LEAD_MAX_TICKS = 25;
   private static final double LEAD_TRUST = 0.85;
   private static final float[] ESCAPE_YAWS = new float[]{0.0F, 25.0F, -25.0F, 50.0F, -50.0F};
   private static final float[] ESCAPE_PITCHES = new float[]{-22.0F, -30.0F, -14.0F};
   private static final double ESCAPE_MIN_DIST = 5.0;
   private final class_3222 bot;
   private final MinecraftServer server;
   private final String botName;
   private int cooldownLeft = 0;
   private int offensiveCooldownLeft = 0;
   private boolean chainUsed = false;
   private int pendingTicks = 0;
   private class_1309 pendingEntity = null;
   private boolean pendingToward = false;
   private boolean offensivePearlInFlight = false;
   private int postLandWebBlock = 0;
   private int flightTicks = 0;
   private class_243 prevBotPos = null;
   private final DiveLead lead = new DiveLead();
   private int noShotTicks = 0;
   private static final int NO_SHOT_RETRY_TICKS = 8;
   private static final int DROP_IN_MAX_TICKS = 60;
   private int dropInTicks = 0;
   private int dropInLastTick = -10;

   public EnderPearlController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
      this.botName = bot.method_5820();
   }

   public boolean isThrowPending() {
      return this.pendingEntity != null;
   }

   public boolean tryThrow(class_1309 threat) {
      if (this.pendingEntity != null) {
         return false;
      } else if (this.pearlOnItemCooldown()) {
         return false;
      } else {
         if (this.cooldownLeft > 0) {
            int elapsed = 120 - this.cooldownLeft;
            boolean chased = !this.chainUsed && elapsed >= 20 && elapsed <= 90 && threat != null && threat.method_5805() && this.bot.method_5739(threat) <= 9.0;
            if (!chased) {
               return false;
            }

            this.chainUsed = true;
            VexLog.detail(LOGGER, "[Pearl] {} double-pearls — {} chased through the first", this.botName, threat.method_5477().getString());
         }

         if (this.findInInventory() < 0) {
            return false;
         } else {
            this.cooldownLeft = 120;
            if (this.bot.method_24828()) {
               BotCommands.jumpOnce(this.server, this.botName);
               this.pendingEntity = threat;
               this.pendingToward = false;
               this.pendingTicks = 4;
               return true;
            } else {
               return this.fireEscape(threat);
            }
         }
      }
   }

   public boolean tryThrowToward(class_1309 target) {
      if (this.pendingEntity != null) {
         return false;
      } else if (this.pearlOnItemCooldown()) {
         return false;
      } else if (this.offensiveCooldownLeft > 0) {
         return false;
      } else if (target == null || !target.method_5805()) {
         return false;
      } else if (!this.bot.method_24828()) {
         return false;
      } else if (!target.method_24828()) {
         return false;
      } else if (this.findInInventory() < 0) {
         return false;
      } else if (this.noShotTicks > 0) {
         return false;
      } else if (this.aimAt(target) == null) {
         this.noShotTicks = 8;
         return false;
      } else {
         this.offensiveCooldownLeft = 44;
         if (this.bot.method_24828() && this.bot.method_5739(target) >= 20.0) {
            BotCommands.jumpOnce(this.server, this.botName);
            this.pendingEntity = target;
            this.pendingToward = true;
            this.pendingTicks = 4;
            return true;
         } else {
            return this.fireOffensive(target);
         }
      }
   }

   private boolean fireEscape(class_1309 threat) {
      double dx = this.bot.method_23317() - threat.method_23317();
      double dz = this.bot.method_23321() - threat.method_23321();
      double len = Math.sqrt(dx * dx + dz * dz);
      if (len < 0.01) {
         dx = 1.0;
         dz = 0.0;
      } else {
         dx /= len;
         dz /= len;
      }

      float away = (float)Math.toDegrees(Math.atan2(-dx, dz));
      float bestYaw = away;
      float bestPitch = -22.0F;
      double best = -1.0;

      for (float off : ESCAPE_YAWS) {
         for (float pitch : ESCAPE_PITCHES) {
            float yaw = away + off;
            class_243 at = PearlAim.landing(this.bot, yaw, pitch);
            if (at != null && !(at.method_1022(this.bot.method_73189()) < 5.0)) {
               class_2338 cell = class_2338.method_49638(at);
               class_3218 lvl = this.bot.method_51469();
               if (!lvl.method_8316(cell).method_15767(class_3486.field_15518) && !lvl.method_8316(cell.method_10074()).method_15767(class_3486.field_15518)) {
                  double fromThreat = at.method_1022(threat.method_73189());
                  if (fromThreat > best) {
                     best = fromThreat;
                     bestYaw = yaw;
                     bestPitch = pitch;
                  }
               }
            }
         }
      }

      if (best < 0.0) {
         return false;
      } else {
         this.bot.method_36456(bestYaw);
         this.bot.method_36457(bestPitch);
         this.bot.field_6241 = bestYaw;
         if (!this.useHeldPearl()) {
            return false;
         } else {
            VexLog.detail(LOGGER, "[Pearl] {} threw ender pearl away from {}", this.botName, threat.method_5477().getString());
            return true;
         }
      }
   }

   private boolean fireOffensive(class_1309 target) {
      PearlAim.Shot shot = this.aimAt(target);
      if (shot == null) {
         return false;
      } else {
         this.bot.method_36456(shot.yaw());
         this.bot.method_36457(shot.pitch());
         this.bot.field_6241 = shot.yaw();
         if (!this.useHeldPearl()) {
            return false;
         } else {
            this.offensivePearlInFlight = true;
            this.flightTicks = 0;
            this.prevBotPos = this.bot.method_73189();
            VexLog.detail(LOGGER, "[Pearl] {} pearled TOWARD {} ({} ticks of flight)", this.botName, target.method_5477().getString(), shot.ticks());
            return true;
         }
      }
   }

   private PearlAim.Shot aimAt(class_1309 target) {
      class_243 base = new class_243(target.method_23317(), target.method_23318() + 0.4, target.method_23321());
      PearlAim.Shot shot = PearlAim.solve(this.bot, base);
      if (shot == null) {
         return null;
      } else {
         class_243 v = this.lead.track(target);
         if (target.method_24828() && !(Math.sqrt(v.field_1352 * v.field_1352 + v.field_1350 * v.field_1350) <= 0.06)) {
            for (int i = 0; i < 2; i++) {
               double t = Math.min(shot.ticks(), 25) * 0.85;
               PearlAim.Shot led = PearlAim.solve(this.bot, base.method_1031(v.field_1352 * t, 0.0, v.field_1350 * t));
               if (led == null) {
                  break;
               }

               shot = led;
            }

            return shot;
         } else {
            return shot;
         }
      }
   }

   public boolean tickDropIn(class_1309 target) {
      if (target != null && target.method_5805() && target.method_24828()) {
         double hx = Math.floor(target.method_23317()) + 0.5 - this.bot.method_23317();
         double hz = Math.floor(target.method_23321()) + 0.5 - this.bot.method_23321();
         double h = Math.sqrt(hx * hx + hz * hz);
         if (this.bot.method_23318() - target.method_23318() < 2.0 || h > 2.5) {
            return this.endDropIn();
         } else if (!this.bot.method_24828() && this.dropInTicks == 0) {
            return this.endDropIn();
         } else if (this.pendingEntity == null && !this.pearlOnItemCooldown() && this.offensiveCooldownLeft <= 0 && this.findInInventory() >= 0) {
            if (++this.dropInTicks > 60) {
               this.offensiveCooldownLeft = 44;
               return this.endDropIn();
            } else {
               this.dropInLastTick = this.bot.field_6012;
               this.bot.method_5660(true);
               if (this.bot.method_24828() && this.clearDownTo(target)) {
                  BotCommands.stopMoving(this.server, this.botName);
                  this.bot.method_36457(90.0F);
                  if (this.useHeldPearl()) {
                     this.offensiveCooldownLeft = 44;
                     this.offensivePearlInFlight = true;
                     this.flightTicks = 0;
                     this.prevBotPos = this.bot.method_73189();
                     VexLog.detail(LOGGER, "[Pearl] {} dropped a pearl down onto {}", this.botName, target.method_5477().getString());
                  }

                  this.endDropIn();
                  return true;
               } else {
                  float yaw = (float)Math.toDegrees(Math.atan2(-hx, hz));
                  this.bot.method_36456(yaw);
                  this.bot.field_6241 = yaw;
                  this.bot.method_36457(60.0F);
                  BotCommands.setMovement(this.server, this.botName, 0.5F, 0.0F);
                  return true;
               }
            }
         } else {
            return this.endDropIn();
         }
      } else {
         return this.endDropIn();
      }
   }

   private boolean clearDownTo(class_1309 target) {
      double dx = target.method_23317() - this.bot.method_23317();
      double dz = target.method_23321() - this.bot.method_23321();
      if (dx * dx + dz * dz > 0.81) {
         return false;
      } else {
         class_243 from = new class_243(this.bot.method_23317(), this.bot.method_23320() - 0.1, this.bot.method_23321());
         class_243 to = new class_243(this.bot.method_23317(), target.method_23318() + 0.3, this.bot.method_23321());
         return this.bot.method_51469().method_17742(new class_3959(from, to, class_3960.field_17558, class_242.field_1348, this.bot)).method_17783()
            == class_240.field_1333;
      }
   }

   private boolean endDropIn() {
      if (this.dropInTicks > 0) {
         this.bot.method_5660(false);
         BotCommands.stopMoving(this.server, this.botName);
      }

      this.dropInTicks = 0;
      return false;
   }

   private boolean useHeldPearl() {
      int pearlSlot = this.findInInventory();
      if (pearlSlot < 0) {
         return false;
      } else {
         pearlSlot = this.moveToHotbar(pearlSlot);
         InventoryUtils.select(this.bot.method_31548(), pearlSlot);
         class_1799 stack = this.bot.method_31548().method_5438(pearlSlot);
         if (!stack.method_31574(class_1802.field_8634)) {
            return false;
         } else {
            try {
               return this.bot.field_13974.method_14256(this.bot, this.bot.method_51469(), stack, class_1268.field_5808).method_23665();
            } catch (Exception var4) {
               LOGGER.warn("[Pearl] {} throw failed: {}", this.botName, var4.getMessage());
               return false;
            }
         }
      }
   }

   private boolean pearlOnItemCooldown() {
      return this.bot.method_7357().method_7904(new class_1799(class_1802.field_8634));
   }

   public void tickPearlState(class_1309 target) {
      if (target != null && target.method_5805()) {
         this.lead.track(target);
      }

      if (this.cooldownLeft > 0 && --this.cooldownLeft == 0) {
         this.chainUsed = false;
      }

      if (this.offensiveCooldownLeft > 0) {
         this.offensiveCooldownLeft--;
      }

      if (this.noShotTicks > 0) {
         this.noShotTicks--;
      }

      if (this.dropInTicks > 0 && this.bot.field_6012 - this.dropInLastTick > 1) {
         this.endDropIn();
      }

      if (this.pendingEntity != null) {
         this.pendingTicks--;
         boolean rising = !this.bot.method_24828() && this.bot.method_18798().field_1351 > 0.05;
         if (rising || this.pendingTicks <= 0) {
            class_1309 e = this.pendingEntity;
            boolean toward = this.pendingToward;
            this.pendingEntity = null;
            if (e != null && e.method_5805()) {
               if (toward) {
                  this.fireOffensive(e);
               } else {
                  this.fireEscape(e);
               }
            }
         }
      }

      if (this.postLandWebBlock > 0) {
         this.postLandWebBlock--;
      }

      if (this.offensivePearlInFlight) {
         this.flightTicks++;
         class_243 now = this.bot.method_73189();
         boolean teleported = this.prevBotPos != null && now.method_1022(this.prevBotPos) > 3.0;
         if (teleported || this.flightTicks >= 60) {
            this.offensivePearlInFlight = false;
            this.postLandWebBlock = 20;
         }

         this.prevBotPos = now;
      }
   }

   public boolean suppressesWebs() {
      return this.offensivePearlInFlight || this.postLandWebBlock > 0;
   }

   private int findInInventory() {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 9; i++) {
         if (inv.method_5438(i).method_31574(class_1802.field_8634)) {
            return i;
         }
      }

      for (int ix = 9; ix < 36; ix++) {
         if (inv.method_5438(ix).method_31574(class_1802.field_8634)) {
            return ix;
         }
      }

      return -1;
   }

   private int moveToHotbar(int slot) {
      return InventoryUtils.moveToHotbarSafe(this.bot.method_31548(), slot);
   }
}
