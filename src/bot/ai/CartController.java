package vexbot.bot.ai;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import net.minecraft.class_1268;
import net.minecraft.class_1269;
import net.minecraft.class_1309;
import net.minecraft.class_1661;
import net.minecraft.class_1701;
import net.minecraft.class_1747;
import net.minecraft.class_1764;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1887;
import net.minecraft.class_1937;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_2960;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3481;
import net.minecraft.class_3489;
import net.minecraft.class_3532;
import net.minecraft.class_3959;
import net.minecraft.class_3965;
import net.minecraft.class_5321;
import net.minecraft.class_6880;
import net.minecraft.class_9304;
import net.minecraft.class_9334;
import net.minecraft.class_1269.class_9860;
import net.minecraft.class_1269.class_9861;
import net.minecraft.class_239.class_240;
import net.minecraft.class_3959.class_242;
import net.minecraft.class_3959.class_3960;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vexbot.bot.InventoryWatcher;
import vexbot.compat.McCompat;
import vexbot.util.BotCommands;
import vexbot.util.BrainLanes;
import vexbot.util.InventoryUtils;
import vexbot.util.VexLog;

public final class CartController {
   private static final double CART_MIN_RANGE = 1.5;
   private static final double CART_MAX_RANGE = 20.0;
   private static final double CART_CHASE_RANGE = 30.0;
   private static final double VANILLA_PLACE_REACH = 4.5;
   private static final double CART_TARGET_MAX = 2.5;
   private static final double CART_SELF_MIN = 3.0;
   private static final int COOLDOWN_TICKS = 3;
   private static final int BOW_DRAW_TICKS = 7;
   private static final int BOW_DRAW_MIN = 3;
   private static final int BOW_DRAW_MAX = 12;
   private static final int BOW_SPOTS_FLOWN = 8;
   private static final int BOW_HOLD_MAX = 3;
   private static final double BOW_SETTLE_SPEED = 0.06;
   private static final int BOW_SETTLE_MAX = 10;
   private static final double ARROW_TARGET_MARGIN = 0.3;
   private static final float MIN_HEALTH = 6.0F;
   private static final int MAX_EXECUTE_TICKS = 102;
   private static final int XBOW_POST_FIRE_WAIT = 8;
   private static final int XBOW_LANE_HOLD = 6;
   private static final Logger LOGGER = LoggerFactory.getLogger("VexBot-Cart");
   private static final Random RNG = new Random();
   private final class_3222 bot;
   private final MinecraftServer server;
   private CartController.Phase phase = CartController.Phase.IDLE;
   private int phaseTick = 0;
   private int cooldownLeft = 0;
   private vexbot.BotSettings.CartMode activeType = null;
   private class_2338 railPos = null;
   private class_2338 firePos = null;
   private int prevSlot = 0;
   private int railSlot = -1;
   private int cartSlot = -1;
   private int flameBowSlot = -1;
   private int crossbowSlot = -1;
   private int sincePearl = 9999;
   private int sinceCartMiss = 9999;
   private CartDoctrine.Reason lastReason = CartDoctrine.Reason.NONE;
   private static final int DOUBLE_WINDOW = 20;
   private int doubleWindow = 0;
   private class_2338 doubleFirstRail = null;
   private boolean inDouble = false;
   private class_2338 sideAvoid = null;
   private class_243 lastTargetPos = null;
   private int lastTargetId = -1;
   private boolean sawPrimedEnemyCart = false;
   private final ArrayDeque<UUID> ownCarts = new ArrayDeque<>();
   private boolean offhandCart = false;
   private int cartMissScanTick = 0;
   private boolean instaRetried = false;
   private int bowDraw = 7;
   private int bowHeld = 0;
   private boolean bowSettled = false;
   private int bowArrive = -1;
   private boolean assumeStill = false;
   private int settleWait = 0;
   private class_1309 currentTarget = null;
   private boolean instaRecovery = false;
   private static final float POST_INSTA_MY_HEAL = 12.0F;
   private static final float POST_INSTA_THEIR_HEAL = 10.0F;
   private static final float POST_INSTA_BIG_HIT = 8.0F;
   private static final int POST_INSTA_TTL = 10;
   private CartController.PostInsta postInsta = CartController.PostInsta.NONE;
   private int postInstaTtl = 0;
   private float instaTheirHpAtStart = -1.0F;
   private int lastFiredCrossbowSlot = -1;
   private int flintSlot = -1;
   private boolean isDrawing = false;
   private class_1701 spawnedCart = null;
   private CartController.XStage xStage = CartController.XStage.RAIL;
   private int xStepTicks = 1;
   private int xDue = 0;
   private int xTries = 0;
   private int xWatch = 0;
   private int xShotTick = 0;
   private int xHold = 0;
   private boolean xFireRetried = false;
   private class_2338 railPosLeft = null;
   private class_2338 railPosRight = null;
   private class_1701 spawnedCartLeft = null;
   private class_1701 spawnedCartRight = null;
   private String lastBail = "";
   private static final double INCOMING_CART_RANGE = 9.0;
   private static final int DEFENCE_COOLDOWN = 10;
   private static final int DEFENCE_IDLE_RECHECK = 4;
   private int defenceCooldown = 0;
   private boolean lastAimEarly = false;
   private static final int GRAB_DELAY_TICKS = 6;
   private int pendingGrabDelay = 0;
   private final BrainLanes.Slot cartHotbarSlot = new BrainLanes.Slot();
   private static final double ARROW_HALF = 0.25;
   private static final double ARROW_TALL = 0.5;

   public CartController.PostInsta takePostInstaMove() {
      CartController.PostInsta m = this.postInstaTtl > 0 ? this.postInsta : CartController.PostInsta.NONE;
      this.postInsta = CartController.PostInsta.NONE;
      this.postInstaTtl = 0;
      return m;
   }

   private void decidePostInsta(class_1309 target) {
      boolean wentOff = this.spawnedCart == null || !this.spawnedCart.method_5805() || this.spawnedCart.method_7578();
      if (wentOff && target != null && target.method_5805()) {
         float mine = this.bot.method_6032() + this.bot.method_6067();
         float theirs = target.method_6032() + target.method_6067();
         float dealt = this.instaTheirHpAtStart < 0.0F ? 0.0F : this.instaTheirHpAtStart - theirs;
         CartController.PostInsta m;
         if (mine <= 12.0F) {
            m = CartController.PostInsta.HEAL;
         } else if (!(theirs <= 10.0F) && !(dealt >= 8.0F)) {
            m = CartController.PostInsta.NONE;
         } else {
            m = CartController.PostInsta.SPACE;
         }

         VexLog.detail(
            LOGGER,
            "[Cart] {} after insta: me {} them {} (took {}) -> {}",
            this.bot.method_5820(),
            String.format("%.1f", mine),
            String.format("%.1f", theirs),
            String.format("%.1f", dealt),
            m
         );
         this.postInsta = m;
         this.postInstaTtl = m == CartController.PostInsta.NONE ? 0 : 10;
      }
   }

   public CartController(class_3222 bot, MinecraftServer server) {
      this.bot = bot;
      this.server = server;
   }

   public boolean isExecuting() {
      return this.phase == CartController.Phase.EXECUTING;
   }

   public boolean tick(class_1309 target, double dist) {
      if (this.cooldownLeft > 0) {
         this.cooldownLeft--;
      }

      if (this.defenceCooldown > 0) {
         this.defenceCooldown--;
      }

      if (this.doubleWindow > 0 && --this.doubleWindow == 0) {
         this.doubleFirstRail = null;
      }

      if (this.postInstaTtl > 0 && --this.postInstaTtl == 0) {
         this.postInsta = CartController.PostInsta.NONE;
      }

      this.observeTarget(target, dist);
      if (this.cartHotbarSlot.due(this.bot, 10)) {
         this.ensureCartHotbar();
      }

      this.defendAgainstIncomingCart();

      return switch (this.phase) {
         case IDLE -> this.tickIdle(target, dist);
         case EXECUTING -> this.tickExecuting(target);
      };
   }

   private void observeTarget(class_1309 target, double dist) {
      if (this.sincePearl < 9999) {
         this.sincePearl++;
      }

      if (this.sinceCartMiss < 9999) {
         this.sinceCartMiss++;
      }

      if (target == null) {
         this.lastTargetPos = null;
      } else {
         if (target.method_5628() != this.lastTargetId) {
            this.lastTargetId = target.method_5628();
            this.lastTargetPos = null;
            this.sincePearl = 9999;
            this.sinceCartMiss = 9999;
            this.sawPrimedEnemyCart = false;
         }

         if (this.lastTargetPos != null) {
            double jump = target.method_73189().method_1022(this.lastTargetPos);
            if (jump > 8.0 && dist > 1.5) {
               this.sincePearl = 0;
            }
         }

         this.lastTargetPos = target.method_73189();
         class_3218 primedNear = this.bot.method_51469();
         if (primedNear instanceof class_3218) {
            if (this.cartMissScanTick++ % 5 == 0) {
               boolean primedNearx = !primedNear.method_8390(
                     class_1701.class, target.method_5829().method_1014(6.0), m -> m.method_7578() && !this.ownCarts.contains(m.method_5667())
                  )
                  .isEmpty();
               if (primedNearx) {
                  this.sawPrimedEnemyCart = true;
               } else if (this.sawPrimedEnemyCart) {
                  this.sawPrimedEnemyCart = false;
                  if (this.bot.field_6235 == 0) {
                     this.sinceCartMiss = 0;
                  }
               }
            }
         }
      }
   }

   public boolean wantsToChaseForCart(class_1309 target, double dist) {
      if (this.phase != CartController.Phase.IDLE) {
         return false;
      } else if (this.cooldownLeft > 0) {
         return false;
      } else if (target != null && target.method_5805()) {
         if (this.bot.method_6032() < 6.0F) {
            return false;
         } else if (!(dist <= 6.5) && !(dist > 30.0)) {
            vexbot.EffectiveSettings es = vexbot.EffectiveSettings.of(this.bot.method_5820());
            return !es.useCarting()
               ? false
               : this.findRailInInventory() >= 0
                  && this.findInInventory(class_1802.field_8069) >= 0
                  && (this.findFlameBowInHotbar() >= 0 || this.hasAnyCrossbow() && this.hasArrows());
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public void reset() {
      if (this.phase != CartController.Phase.IDLE) {
         InventoryUtils.select(this.bot.method_31548(), this.prevSlot);
         if (this.isDrawing) {
            this.bot.method_6021();
            this.isDrawing = false;
         }
      }

      this.phase = CartController.Phase.IDLE;
      this.phaseTick = 0;
      this.instaRetried = false;
      this.instaRecovery = false;
      this.offhandCart = false;
      this.lastTargetPos = null;
      this.spawnedCart = null;
      this.spawnedCartLeft = null;
      this.spawnedCartRight = null;
      this.clearXbowCartState();
   }

   private boolean aboutToLand() {
      return this.bot.method_18798().field_1351 > 0.1 ? false : !this.bot.method_51469().method_18026(this.bot.method_5829().method_989(0.0, -1.2, 0.0));
   }

   private boolean bail(String reason) {
      int sp = reason.indexOf(32);
      int kindLen = sp < 0 ? reason.length() : sp;
      if (kindLen != this.lastBail.length() || !reason.startsWith(this.lastBail)) {
         this.lastBail = reason.substring(0, kindLen);
         VexLog.detail(LOGGER, "[Cart] {} no cart: {}", this.bot.method_5820(), reason);
      }

      return false;
   }

   private boolean repeatBail(String kind) {
      return this.lastBail.equals(kind);
   }

   private double cartSelfMin() {
      return !CartDoctrine.isGuideDoctrine(this.bot.method_5820()) ? 3.0 : Math.max(3.0, CartDoctrine.selfMinDistance(this.bot, this.lastReason));
   }

   private boolean tickIdle(class_1309 target, double dist) {
      if (target == null || !target.method_5805()) {
         return this.bail("no target");
      } else if (this.cooldownLeft > 0) {
         return this.repeatBail("cooldown") ? false : this.bail(VexLog.detailOn() ? "cooldown " + this.cooldownLeft : "cooldown");
      } else if (this.bot.method_6032() < 6.0F) {
         return this.repeatBail("hp") ? false : this.bail(VexLog.detailOn() ? "hp " + this.bot.method_6032() : "hp");
      } else if (!(dist < 1.5) && !(dist > 20.0)) {
         if (this.findInInventory(class_1802.field_8069) < 0) {
            return this.repeatBail("no") ? false : this.bail("no cart");
         } else if (!this.bot.method_24828() && !this.aboutToLand() && this.doubleWindow == 0) {
            return this.bail("airborne");
         } else {
            vexbot.EffectiveSettings es = vexbot.EffectiveSettings.of(this.bot.method_5820());
            if (!es.useCarting()) {
               return this.bail("carting off");
            } else {
               boolean doubling = this.doubleWindow > 0;
               CartDoctrine.Reason why = doubling && this.lastReason != CartDoctrine.Reason.NONE
                  ? this.lastReason
                  : CartDoctrine.shouldCart(this.bot, target, dist, this.sincePearl, this.sinceCartMiss);
               if (why == CartDoctrine.Reason.NONE) {
                  return this.bail("doctrine");
               } else if (why != CartDoctrine.Reason.RELENTLESS && !CartDoctrine.selfDamageOk(this.bot, target, why)) {
                  return this.bail("selfdamage");
               } else {
                  this.lastReason = why;
                  if (!doubling && why != CartDoctrine.Reason.FINISH && this.skipThisCart()) {
                     this.cooldownLeft = this.cartCooldown();
                     return false;
                  } else {
                     this.railSlot = this.findRailInInventory();
                     this.cartSlot = this.findInInventory(class_1802.field_8069);
                     if (this.railSlot >= 0 && this.cartSlot >= 0) {
                        this.flameBowSlot = this.findFlameBowInHotbar();
                        int chained = this.findChargedCrossbowExcluding(this.lastFiredCrossbowSlot);
                        if (chained < 0) {
                           chained = this.findChargedCrossbowExcluding(-1);
                        }

                        this.crossbowSlot = chained >= 0 ? chained : this.findCrossbowForCart();
                        this.flintSlot = this.findInInventory(class_1802.field_8884);
                        vexbot.BotSettings.CartMode mode = es.cartMode();
                        if (mode == vexbot.BotSettings.CartMode.SMART) {
                           mode = this.pickSmartMode(target, dist);
                        }

                        if (doubling) {
                           mode = vexbot.BotSettings.CartMode.XBOW_CART;
                        }

                        if (!this.hasItemsForType(mode)) {
                           return this.repeatBail("no")
                              ? false
                              : this.bail("no items for " + mode + " bow=" + this.flameBowSlot + " xbow=" + this.crossbowSlot + " flint=" + this.flintSlot);
                        } else if (mode == vexbot.BotSettings.CartMode.XBOW_CART
                           && !class_1764.method_7781(this.bot.method_31548().method_5438(this.crossbowSlot))) {
                           return this.repeatBail("crossbow") ? false : this.bail("crossbow not loaded");
                        } else {
                           this.assumeStill = true;

                           try {
                              if (doubling && this.doubleFirstRail != null) {
                                 this.sideAvoid = this.doubleFirstRail;
                                 this.railPos = this.findPlacementPos(target, mode);
                                 this.sideAvoid = null;
                              } else {
                                 this.railPos = null;
                              }

                              if (this.railPos == null) {
                                 this.railPos = this.findPlacementPos(target, mode);
                              }
                           } finally {
                              this.assumeStill = false;
                              this.sideAvoid = null;
                           }

                           if (this.railPos == null) {
                              return this.bail("no placement spot");
                           } else {
                              if (mode == vexbot.BotSettings.CartMode.XBOW_CART) {
                                 this.firePos = this.scanArrowPath(null);
                                 if (this.firePos == null) {
                                    return this.bail("no fire spot");
                                 }
                              }

                              VexLog.detail(
                                 LOGGER,
                                 "[Cart] {} starting {} cart at dist={} railPos={} because={}",
                                 this.bot.method_5820(),
                                 mode,
                                 String.format("%.1f", dist),
                                 this.railPos,
                                 this.lastReason
                              );
                              this.lastBail = "";
                              this.inDouble = doubling;
                              if (doubling) {
                                 VexLog.detail(
                                    LOGGER,
                                    "[Cart] {} X-Bow double: second cart at {} (first at {})",
                                    this.bot.method_5820(),
                                    this.railPos,
                                    this.doubleFirstRail
                                 );
                                 this.doubleWindow = 0;
                                 this.doubleFirstRail = null;
                              }

                              this.activeType = mode;
                              this.currentTarget = target;
                              this.instaTheirHpAtStart = target.method_6032() + target.method_6067();
                              this.bowHeld = 0;
                              this.bowSettled = false;
                              this.settleWait = 0;
                              this.bowArrive = -1;
                              this.prevSlot = this.bot.method_31548().method_67532();
                              this.phaseTick = 0;
                              this.phase = CartController.Phase.EXECUTING;
                              this.spawnedCart = null;
                              this.isDrawing = false;
                              this.offhandCart = false;
                              this.clearXbowCartState();
                              BotCommands.stopMoving(this.server, this.bot.method_5820());
                              this.bot.method_5728(false);
                              if (mode == vexbot.BotSettings.CartMode.XBOW_CART
                                 && this.bot.method_6115()
                                 && this.bot.method_6030().method_31574(class_1802.field_8399)) {
                                 this.bot.method_6075();
                              }

                              return true;
                           }
                        }
                     } else {
                        return this.repeatBail("no") ? false : this.bail("no rail(" + this.railSlot + ") or cart(" + this.cartSlot + ")");
                     }
                  }
               }
            }
         }
      } else {
         return this.repeatBail("range") ? false : this.bail(VexLog.detailOn() ? "range " + String.format("%.1f", dist) : "range");
      }
   }

   private void backAwayOnceArmed() {
      if (this.spawnedCart != null) {
         if (this.activeType != vexbot.BotSettings.CartMode.XBOW_CART || this.xStage == CartController.XStage.WATCH) {
            BotCommands.moveBackward(this.server, this.bot.method_5820());
         }
      }
   }

   private int cartCooldown() {
      return Math.max(1, vexbot.EffectiveSettings.of(this.bot.method_5820()).difficultyParams().cartCooldownTicks);
   }

   private boolean skipThisCart() {
      int skip = vexbot.EffectiveSettings.of(this.bot.method_5820()).difficultyParams().cartSkipChance;
      return skip > 0 && RNG.nextInt(100) < skip;
   }

   private void defendAgainstIncomingCart() {
      if (this.defenceCooldown <= 0) {
         class_3218 threat = this.bot.method_51469();
         if (threat instanceof class_3218) {
            class_3218 sl = threat;
            class_1701 var12 = null;
            double closest = 9.0;

            for (class_1701 cart : threat.method_18467(class_1701.class, this.bot.method_5829().method_1014(9.0))) {
               if (cart != this.spawnedCart && cart.method_5805()) {
                  double d = cart.method_5739(this.bot);
                  if (!(d > closest)) {
                     class_243 toBot = this.bot.method_73189().method_1020(cart.method_73189());
                     class_243 vel = cart.method_18798();
                     if (!(vel.method_37267() < 0.05) && !(vel.field_1352 * toBot.field_1352 + vel.field_1350 * toBot.field_1350 <= 0.0)) {
                        closest = d;
                        var12 = cart;
                     }
                  }
               }
            }

            if (var12 == null) {
               this.defenceCooldown = 4;
            } else if (this.phase == CartController.Phase.EXECUTING) {
               this.defenceCooldown = 5;
            } else {
               class_243 dir = var12.method_18798().method_1029();
               int blockSlot = this.findSolidBlockInInventory();
               if (blockSlot >= 0) {
                  for (double ahead = 1.0; ahead <= 2.0; ahead++) {
                     class_243 p = var12.method_73189().method_1019(dir.method_1021(ahead));
                     class_2338 at = class_2338.method_49637(p.field_1352, p.field_1351, p.field_1350);
                     if (sl.method_8320(at).method_26215() && !(this.bot.method_73189().method_1022(class_243.method_24953(at)) > 4.5)) {
                        boolean placed = this.placeSolidBlock(blockSlot, at);
                        if (placed) {
                           this.defenceCooldown = 10;
                           return;
                        }
                     }
                  }
               }

               BotCommands.moveBackward(this.server, this.bot.method_5820());
               this.defenceCooldown = 5;
            }
         }
      }
   }

   private int findSolidBlockInInventory() {
      for (int i = 0; i < 36; i++) {
         class_1799 st = this.bot.method_31548().method_5438(i);
         if (!st.method_7960()
            && !isRailStack(st)
            && !st.method_31574(class_1802.field_8069)
            && st.method_7909() instanceof class_1747 bi
            && bi.method_7711().method_9564().method_26216()) {
            return i;
         }
      }

      return -1;
   }

   private boolean placeSolidBlock(int slot, class_2338 at) {
      slot = this.moveToHotbar(slot);
      InventoryUtils.select(this.bot.method_31548(), slot);
      class_1799 st = this.bot.method_31548().method_5438(slot);
      class_243 hitVec = class_243.method_24953(at);
      this.lookAt(hitVec);
      class_3965 hit = new class_3965(hitVec, class_2350.field_11036, at.method_10074(), false);
      class_1269 result = this.bot.field_13974.method_14262(this.bot, this.bot.method_51469(), st, class_1268.field_5808, hit);
      this.swingForPlacement(result);
      return result.method_23665();
   }

   private boolean tickExecuting(class_1309 target) {
      this.phaseTick++;
      if (this.phaseTick <= 102 && target != null && target.method_5805()) {
         this.backAwayOnceArmed();
         if (this.activeType != vexbot.BotSettings.CartMode.XBOW_CART && this.phaseTick == 1 && !this.bowSettled && !this.instaRecovery) {
            class_243 m = this.bot.method_60478();
            boolean moving = !this.bot.method_24828() || Math.hypot(m.field_1352, m.field_1350) > 0.06;
            if (moving && this.settleWait < 10) {
               this.settleWait++;
               this.phaseTick = 0;
               return true;
            }

            class_2338 spot = this.findPlacementPos(target, this.activeType);
            if (spot == null) {
               VexLog.detail(LOGGER, "[Cart] {} bow cart called off: no spot lands from where it stopped", this.bot.method_5820());
               this.abort();
               return false;
            }

            this.railPos = spot;
            this.bowSettled = true;
         }
         return switch (this.activeType) {
            case PRE_CART -> this.execPreCart(target);
            case PRE_RAIL -> this.execPreRail(target);
            case INSTA_CART -> this.execInstaCart(target);
            case XBOW_CART -> this.execXbowCart(target);
            case SMART -> {
               this.abort();
               yield false;
            }
         };
      } else {
         this.abort();
         return false;
      }
   }

   private boolean execPreCart(class_1309 target) {
      int railPlace = 2;
      int cartEquip = 3;
      int cartPlace = 4;
      int switchTick = 5;
      int drawStart = 6;
      int release = drawStart + this.bowDraw;
      int done = release + Math.max(5, this.bowArrive + 2);
      if (this.phaseTick == 1) {
         this.equipRail();
         this.aimAtBlock(this.railPos);
      } else if (this.phaseTick == railPlace) {
         this.aimAtBlock(this.railPos);
         this.placeRail();
      } else if (this.phaseTick == cartEquip) {
         this.equipCart();
         this.aimAtBlock(this.railPos);
      } else if (this.phaseTick == cartPlace) {
         this.aimAtBlock(this.railPos);
         this.spawnCartEntity();
      } else if (this.phaseTick == switchTick) {
         InventoryUtils.select(this.bot.method_31548(), this.flameBowSlot);
         this.aimBowAtCart(this.bowDraw);
      } else if (this.phaseTick == drawStart) {
         this.aimBowAtCart(this.bowDraw);
         this.startBowDraw();
      } else if (this.phaseTick > drawStart && this.phaseTick < release) {
         this.aimBowAtCart(this.bowDraw);
      } else if (this.phaseTick == release) {
         this.aimAndReleaseBow();
      } else if (this.phaseTick == done) {
         this.safetyCheck(target);
         this.finish();
      }

      return true;
   }

   private boolean execPreRail(class_1309 target) {
      int railPlace = 2;
      int switchTick = 3;
      int drawStart = 4;
      int release = drawStart + this.bowDraw;
      int cartEquip = release + 1;
      int cartTick = release + 2;
      int done = release + Math.max(6, this.bowArrive + 2);
      if (this.phaseTick == 1) {
         this.equipRail();
         this.aimAtBlock(this.railPos);
      } else if (this.phaseTick == railPlace) {
         this.aimAtBlock(this.railPos);
         this.placeRail();
      } else if (this.phaseTick == switchTick) {
         InventoryUtils.select(this.bot.method_31548(), this.flameBowSlot);
         this.aimBowAtCart(this.bowDraw);
      } else if (this.phaseTick == drawStart) {
         this.aimBowAtCart(this.bowDraw);
         this.startBowDraw();
      } else if (this.phaseTick > drawStart && this.phaseTick < release) {
         this.aimBowAtCart(this.bowDraw);
      } else if (this.phaseTick == release) {
         this.aimAndReleaseBow();
      } else if (this.phaseTick == cartEquip) {
         this.equipCart();
         this.aimAtBlock(this.railPos);
      } else if (this.phaseTick == cartTick) {
         this.spawnCartEntity();
      } else if (this.phaseTick == done) {
         this.safetyCheck(target);
         this.finish();
      }

      return true;
   }

   private static int bowNotBefore(vexbot.BotSettings.CartMode mode) {
      return switch (mode) {
         case PRE_RAIL -> 4;
         case INSTA_CART -> 6;
         default -> 0;
      };
   }

   private static double bowSpeed(int ticks) {
      double f = ticks / 20.0;
      f = (f * f + f * 2.0) / 3.0;
      return Math.min(1.0, f) * 3.0;
   }

   private class_243 bowArrowStart() {
      return this.bot.method_33571().method_1031(0.0, -0.1, 0.0);
   }

   private static float yawTo(class_243 from, class_243 to) {
      return (float)Math.toDegrees(Math.atan2(-(to.field_1352 - from.field_1352), to.field_1350 - from.field_1350));
   }

   private static class_243 shotVelocity(float yaw, float pitch, double speed) {
      double y = Math.toRadians(yaw);
      double p = Math.toRadians(pitch);
      return new class_243(-Math.sin(y) * Math.cos(p), -Math.sin(p), Math.cos(y) * Math.cos(p)).method_1021(speed);
   }

   private class_243 shooterKick() {
      if (this.assumeStill) {
         return class_243.field_1353;
      } else {
         class_243 m = this.bot.method_60478();
         return new class_243(m.field_1352, this.bot.method_24828() ? 0.0 : m.field_1351, m.field_1350);
      }
   }

   private static class_243 arrowAt(class_243 start, class_243 v0, class_243 u, double dist) {
      class_243 p = start;
      class_243 v = v0;
      double done = 0.0;

      for (int k = 0; k < 40; k++) {
         double step = v.field_1352 * u.field_1352 + v.field_1350 * u.field_1350;
         if (step < 1.0E-4) {
            return null;
         }

         if (done + step >= dist) {
            return p.method_1019(v.method_1021((dist - done) / step));
         }

         done += step;
         p = p.method_1019(v);
         v = new class_243(v.field_1352 * 0.99, v.field_1351 * 0.99 - 0.05, v.field_1350 * 0.99);
      }

      return null;
   }

   private static double reach(class_243 start, float yaw, float pitch, double speed, class_243 kick, class_243 u, double dist) {
      class_243 p = arrowAt(start, shotVelocity(yaw, pitch, speed).method_1019(kick), u, dist);
      return p == null ? -1.0E9 : p.field_1351;
   }

   private static float flatPitch(class_243 start, double y, double speed, class_243 kick, float yaw, class_243 u, double dist) {
      float lo = -80.0F;
      float hi = 60.0F;

      for (int i = 0; i < 30; i++) {
         float a = lo + (hi - lo) / 3.0F;
         float b = hi - (hi - lo) / 3.0F;
         if (reach(start, yaw, a, speed, kick, u, dist) < reach(start, yaw, b, speed, kick, u, dist)) {
            lo = a;
         } else {
            hi = b;
         }
      }

      float up = (lo + hi) * 0.5F;
      float down = 60.0F;
      if (reach(start, yaw, up, speed, kick, u, dist) < y) {
         return Float.NaN;
      } else {
         for (int ix = 0; ix < 24; ix++) {
            float mid = (up + down) * 0.5F;
            if (reach(start, yaw, mid, speed, kick, u, dist) >= y) {
               up = mid;
            } else {
               down = mid;
            }
         }

         return (up + down) * 0.5F;
      }
   }

   private static float[] flatBowAim(class_243 start, class_243 at, double speed, class_243 kick) {
      double dx = at.field_1352 - start.field_1352;
      double dz = at.field_1350 - start.field_1350;
      double dist = Math.hypot(dx, dz);
      if (dist < 0.001) {
         return null;
      } else {
         class_243 u = new class_243(dx / dist, 0.0, dz / dist);
         float yaw = yawTo(start, at);
         float pitch = Float.NaN;

         for (int it = 0; it < 5; it++) {
            pitch = flatPitch(start, at.field_1351, speed, kick, yaw, u, dist);
            if (Float.isNaN(pitch)) {
               return null;
            }

            class_243 p = arrowAt(start, shotVelocity(yaw, pitch, speed).method_1019(kick), u, dist);
            if (p == null) {
               return null;
            }

            double side = (p.field_1352 - at.field_1352) * -u.field_1350 + (p.field_1350 - at.field_1350) * u.field_1352;
            if (Math.abs(side) < 0.02 || kick.method_1027() < 1.0E-8) {
               break;
            }

            yaw -= (float)Math.toDegrees(Math.atan2(side, dist));
         }

         return new float[]{yaw, pitch};
      }
   }

   private float[] workingBowAim(int drawTicks, class_238 cart, class_1309 target, int notBefore) {
      this.lastAimEarly = false;
      class_243 start = this.bowArrowStart();
      class_243 kick = this.shooterKick();
      double speed = bowSpeed(Math.max(1, drawTicks));
      float[] aim = flatBowAim(start, cart.method_1005(), speed, kick);
      if (aim == null) {
         return null;
      } else {
         int k = this.bowArrowTick(start, shotVelocity(aim[0], aim[1], speed).method_1019(kick), cart, target, notBefore);
         if (k >= 0) {
            return aim;
         } else {
            this.lastAimEarly = k == -2;
            return null;
         }
      }
   }

   private int bowArrowTick(class_243 start, class_243 v0, class_238 cart, class_1309 target, int notBefore) {
      class_238 hitBox = cart.method_1014(0.1);
      class_238 blockBox = target == null ? null : target.method_5829().method_1014(0.3);
      class_243 walk = target == null ? class_243.field_1353 : target.method_60478();
      walk = new class_243(walk.field_1352, 0.0, walk.field_1350);
      class_243 p = start;
      class_243 v = v0;
      boolean early = false;

      for (int k = 0; k < 30; k++) {
         class_243 end = p.method_1019(v);
         class_3965 wall = this.bot.method_51469().method_17742(new class_3959(p, end, class_3960.field_17558, class_242.field_1348, this.bot));
         if (wall.method_17783() != class_240.field_1333) {
            end = wall.method_17784();
         }

         double toCart = Double.MAX_VALUE;
         if (k >= notBefore) {
            Optional<class_243> c = hitBox.method_992(p, end);
            if (c.isPresent()) {
               toCart = p.method_1025(c.get());
            }
         } else if (hitBox.method_992(p, end).isPresent()) {
            early = true;
         }

         if (blockBox != null) {
            Optional<class_243> b = blockBox.method_997(walk.method_1021(k + 1)).method_992(p, end);
            if (b.isPresent() && p.method_1025(b.get()) < toCart) {
               return -1;
            }
         }

         if (toCart < Double.MAX_VALUE) {
            return k;
         }

         if (wall.method_17783() != class_240.field_1333) {
            return early ? -2 : -1;
         }

         p = end;
         v = new class_243(v.field_1352 * 0.99, v.field_1351 * 0.99 - 0.05, v.field_1350 * 0.99);
      }

      return early ? -2 : -1;
   }

   private int planBowDraw(class_238 cart, class_1309 target, int notBefore) {
      for (int draw = 3; draw <= 12; draw++) {
         if (this.workingBowAim(draw, cart, target, notBefore) != null) {
            return draw;
         }

         if (this.lastAimEarly) {
            break;
         }
      }

      return 0;
   }

   private boolean aimBowAtCart(int drawTicks) {
      class_238 box = this.cartBox();
      float[] aim = this.workingBowAim(drawTicks, box, this.currentTarget, this.currentNotBefore());
      boolean ok = aim != null;
      if (!ok) {
         aim = flatBowAim(this.bowArrowStart(), box.method_1005(), bowSpeed(Math.max(1, drawTicks)), this.shooterKick());
      }

      if (aim == null) {
         class_243 at = box.method_1005();
         this.aimAt(at.field_1352, at.field_1351, at.field_1350);
         return false;
      } else {
         this.bot.method_36456(aim[0]);
         this.bot.method_36457(aim[1]);
         this.bot.field_6241 = aim[0];
         return ok;
      }
   }

   private int currentNotBefore() {
      if (this.spawnedCart != null && this.spawnedCart.method_5805()) {
         return 0;
      } else {
         return this.activeType == null ? 0 : bowNotBefore(this.activeType);
      }
   }

   private boolean aimAndReleaseBow() {
      int held = this.isDrawing ? this.bot.method_6048() : this.bowDraw;
      boolean ok = this.aimBowAtCart(held);
      if (!ok
         && this.activeType == vexbot.BotSettings.CartMode.INSTA_CART
         && !this.instaRecovery
         && (this.spawnedCart == null || !this.spawnedCart.method_5805())
         && !this.isRailAt(this.railPos)
         && this.currentTarget != null) {
         class_2338 moved = this.bowSpotForDraw(this.currentTarget, held);
         if (moved != null) {
            VexLog.detail(LOGGER, "[Cart] {} insta rail moved {} -> {} (the bot moved while drawing)", this.bot.method_5820(), this.railPos, moved);
            this.railPos = moved;
            ok = this.aimBowAtCart(held);
         }
      }

      if (ok
         || this.bowHeld < 3
         || !this.isDrawing
         || this.activeType != vexbot.BotSettings.CartMode.INSTA_CART && this.activeType != vexbot.BotSettings.CartMode.PRE_RAIL
         || this.spawnedCart != null && this.spawnedCart.method_5805()) {
         if (!ok && this.bowHeld < 3 && this.isDrawing) {
            this.bowHeld++;
            this.bowDraw++;
            VexLog.detail(LOGGER, "[Cart] {} bow shot held a tick: no arc lands from here", this.bot.method_5820());
            return false;
         } else {
            int k = this.bowArrowTick(
               this.bowArrowStart(),
               shotVelocity(this.bot.method_36454(), this.bot.method_36455(), bowSpeed(held)).method_1019(this.shooterKick()),
               this.cartBox(),
               this.currentTarget,
               this.currentNotBefore()
            );
            this.bowArrive = k < 0 ? -1 : k + 1;
            if (vexbot.BotSettings.gameLogs == vexbot.BotSettings.GameLogs.DETAILED) {
               VexLog.detail(
                  LOGGER,
                  "[Cart] {} bow shot {} draw planned={} held={} cart={} pitch={} kick={} arrives tick {}",
                  this.bot.method_5820(),
                  this.activeType,
                  this.bowDraw - this.bowHeld,
                  held,
                  this.spawnedCart != null && this.spawnedCart.method_5805() ? "up" : "not yet",
                  String.format("%.1f", this.bot.method_36455()),
                  String.format("%.2f", this.shooterKick().method_1033()),
                  k
               );
            }

            this.releaseBow();
            return true;
         }
      } else {
         VexLog.detail(LOGGER, "[Cart] {} bow shot called off: no arc lands from here", this.bot.method_5820());
         this.abort();
         return false;
      }
   }

   private boolean execInstaCart(class_1309 target) {
      int drawStart = 2;
      int release = drawStart + this.bowDraw;
      int railEquip = release + 1;
      int railPlace = release + 2;
      int cartEquip = release + 3;
      int cartPlace = release + 4;
      int done = release + Math.max(8, this.bowArrive + 2);
      if (this.phaseTick == 1) {
         InventoryUtils.select(this.bot.method_31548(), this.flameBowSlot);
         this.aimBowAtCart(this.bowDraw);
      } else if (this.phaseTick == drawStart) {
         this.aimBowAtCart(this.bowDraw);
         this.startBowDraw();
      } else if (this.phaseTick > drawStart && this.phaseTick < release) {
         this.aimBowAtCart(this.bowDraw);
      } else if (this.phaseTick == release) {
         this.aimAndReleaseBow();
      } else if (!this.instaRecovery && this.phaseTick == railEquip) {
         this.equipRail();
         this.aimAtBlock(this.railPos);
      } else if (!this.instaRecovery && this.phaseTick == railPlace) {
         this.aimAtBlock(this.railPos);
         this.placeRail();
      } else if (!this.instaRecovery && this.phaseTick == cartEquip) {
         this.equipCart();
         this.aimAtBlock(this.railPos);
      } else if (!this.instaRecovery && this.phaseTick == cartPlace) {
         this.aimAtBlock(this.railPos);
         this.spawnCartEntity();
      } else if (this.phaseTick == done) {
         if (!this.instaRetried
            && this.spawnedCart != null
            && this.spawnedCart.method_5805()
            && !this.spawnedCart.method_7578()
            && this.flameBowSlot >= 0
            && this.hasArrows()) {
            VexLog.detail(
               LOGGER, "[Cart] {} bow shot missed the cart (cart at {}, rail {})", this.bot.method_5820(), this.spawnedCart.method_73189(), this.railPos
            );
            this.instaRetried = true;
            this.phaseTick = 0;
            this.instaRecovery = true;
            int draw = this.planBowDraw(this.spawnedCart.method_5829(), target, 0);
            this.bowDraw = draw > 0 ? draw : 7;
            this.bowHeld = 0;
            this.bowArrive = -1;
            return true;
         }

         this.safetyCheck(target);
         this.decidePostInsta(target);
         this.finish();
      } else if (this.instaRecovery && this.phaseTick == 1) {
         InventoryUtils.select(this.bot.method_31548(), this.flameBowSlot);
         this.aimBowAtCart(this.bowDraw);
      }

      return true;
   }

   private boolean execXbowCart(class_1309 target) {
      if (this.phaseTick == 1) {
         this.xStage = CartController.XStage.RAIL;
         this.xStepTicks = this.xbowStepTicks();
         this.xDue = 1 + this.xStepTicks;
         this.equipRail();
         this.aimAtBlock(this.railPos);
         if (this.xStepTicks > 1) {
            return true;
         }

         this.xDue = 1;
      }

      if (this.phaseTick < this.xDue) {
         this.holdXbowAim();
         return true;
      } else {
         switch (this.xStage) {
            case RAIL:
               this.aimAtBlock(this.railPos);
               this.placeRail();
               if (!this.isRailAt(this.railPos)) {
                  this.xbowRetry("the rail");
               } else {
                  this.equipCart();
                  this.xbowNext(CartController.XStage.CART);
               }
               break;
            case CART:
               this.aimAtBlock(this.railPos);
               this.spawnCartEntity();
               if (this.spawnedCart != null && this.spawnedCart.method_5805()) {
                  this.firePos = this.scanArrowPath(null);
                  if (this.firePos == null) {
                     this.xbowGiveUp("no fire spot once the cart was down");
                  } else {
                     this.equipFlint();
                     this.aimAtBlock(this.firePos);
                     this.xbowNext(CartController.XStage.FIRE);
                  }
               } else {
                  this.xbowRetry("the cart");
               }
               break;
            case FIRE:
               this.aimAtBlock(this.firePos);
               if (!this.isFireAt(this.firePos)) {
                  this.placeFire();
               }

               if (!this.isFireAt(this.firePos)) {
                  class_2338 again = this.scanArrowPath(null);
                  if (again != null) {
                     this.firePos = again;
                  }

                  this.xbowRetry("the fire");
               } else {
                  this.selectCrossbow();
                  this.aimCrossbowAtCart();
                  this.xbowNext(CartController.XStage.SHOOT);
               }
               break;
            case SHOOT:
               this.shootXbow(target);
               break;
            case WATCH:
               this.aimCrossbowAtCart();
               boolean gone = this.spawnedCart == null || !this.spawnedCart.method_5805();
               if (gone || ++this.xWatch >= 8) {
                  VexLog.detail(
                     LOGGER,
                     "[Cart] {} X-Bow: shot on tick {}, cart {} {} ticks later",
                     this.bot.method_5820(),
                     this.xShotTick,
                     gone ? "gone" : "still there",
                     this.phaseTick - this.xShotTick
                  );
                  boolean again = gone && this.wantsDouble(target);
                  class_2338 first = this.railPos;
                  this.finish();
                  if (again) {
                     VexLog.detail(LOGGER, "[Cart] {} X-Bow double armed", this.bot.method_5820());
                     this.cooldownLeft = 0;
                     this.doubleWindow = 20;
                     this.doubleFirstRail = first;
                  }
               }
         }

         return true;
      }
   }

   private boolean wantsDouble(class_1309 target) {
      if (this.inDouble || this.xStepTicks > 2) {
         return false;
      } else if (target == null || !target.method_5805()) {
         return false;
      } else {
         return !vexbot.EffectiveSettings.of(this.bot.method_5820()).useCarting()
            ? false
            : this.findChargedCrossbowExcluding(this.lastFiredCrossbowSlot) >= 0
               && this.findInInventory(class_1802.field_8069) >= 0
               && this.findRailInInventory() >= 0
               && this.findInInventory(class_1802.field_8884) >= 0;
      }
   }

   private static boolean onSideOf(class_2338 first, class_2338 p, class_243 botPos, class_243 targetPos) {
      if (p.equals(first)) {
         return true;
      } else {
         double lx = targetPos.field_1352 - botPos.field_1352;
         double lz = targetPos.field_1350 - botPos.field_1350;
         double a = lx * (first.method_10260() + 0.5 - botPos.field_1350) - lz * (first.method_10263() + 0.5 - botPos.field_1352);
         double b = lx * (p.method_10260() + 0.5 - botPos.field_1350) - lz * (p.method_10263() + 0.5 - botPos.field_1352);
         double len = Math.sqrt(lx * lx + lz * lz);
         if (len < 0.001) {
            return false;
         } else {
            a /= len;
            b /= len;
            return Math.abs(b) < 0.5 ? true : Math.signum(a) == Math.signum(b);
         }
      }
   }

   private int xbowStepTicks() {
      return Math.max(1, Math.min(5, Math.round(this.cartCooldown() / 3.0F)));
   }

   private void xbowNext(CartController.XStage next) {
      this.xStage = next;
      this.xTries = 0;
      this.xDue = this.phaseTick + this.xStepTicks;
   }

   private void xbowRetry(String what) {
      if (++this.xTries > 2) {
         this.xbowGiveUp(what + " would not go down");
      }
   }

   private void xbowGiveUp(String why) {
      VexLog.detail(LOGGER, "[Cart] {} X-Bow dropped: {}", this.bot.method_5820(), why);
      this.abort();
   }

   private void holdXbowAim() {
      switch (this.xStage) {
         case RAIL:
         case CART:
            this.aimAtBlock(this.railPos);
            break;
         case FIRE:
            if (this.firePos != null) {
               this.aimAtBlock(this.firePos);
            }
            break;
         default:
            this.aimCrossbowAtCart();
      }
   }

   private void selectCrossbow() {
      this.crossbowSlot = this.moveToHotbar(this.crossbowSlot);
      InventoryUtils.select(this.bot.method_31548(), this.crossbowSlot);
   }

   private void shootXbow(class_1309 target) {
      if (this.spawnedCart != null && this.spawnedCart.method_5805()) {
         this.selectCrossbow();
         class_1799 held = this.bot.method_6047();
         if (!held.method_31574(class_1802.field_8399) || !class_1764.method_7781(held)) {
            int other = this.findChargedCrossbowExcluding(this.crossbowSlot);
            if (other >= 0 && this.xTries++ <= 0) {
               this.crossbowSlot = other;
               this.selectCrossbow();
               this.xDue = this.phaseTick + 1;
            } else {
               this.xbowGiveUp("no loaded crossbow at the shot");
            }
         } else if (!this.isFireAt(this.firePos) || this.scanArrowPath(this.firePos) == null) {
            class_2338 again = this.xFireRetried ? null : this.scanArrowPath(null);
            if (again == null) {
               this.xbowGiveUp("no flame on the arrow's flight");
            } else {
               this.xFireRetried = true;
               this.firePos = again;
               this.equipFlint();
               this.aimAtBlock(this.firePos);
               this.xStage = CartController.XStage.FIRE;
               this.xTries = 0;
               this.xDue = this.phaseTick + 1;
            }
         } else if (this.xHold < 6 && this.arrowHitsTarget(target, this.cartArrowPoint())) {
            this.xHold++;
            this.aimCrossbowAtCart();
         } else {
            this.aimCrossbowAtCart();
            VexLog.detail(
               LOGGER,
               "[Cart] {} X-Bow shot: rail {}, fire {}, waited {} ticks for a clear shot",
               this.bot.method_5820(),
               this.railPos.method_23854(),
               this.firePos.method_23854(),
               this.xHold
            );
            this.fireCrossbow();
            this.lastFiredCrossbowSlot = this.crossbowSlot;
            this.xShotTick = this.phaseTick;
            this.xStage = CartController.XStage.WATCH;
            this.xWatch = 0;
         }
      } else {
         this.finish();
      }
   }

   private void clearXbowCartState() {
      this.xStage = CartController.XStage.RAIL;
      this.xDue = 0;
      this.xTries = 0;
      this.xWatch = 0;
      this.xShotTick = 0;
      this.xHold = 0;
      this.xFireRetried = false;
   }

   private void equipRail() {
      if (this.railSlot >= 0) {
         this.railSlot = this.moveToHotbar(this.railSlot);
         InventoryUtils.select(this.bot.method_31548(), this.railSlot);
      }
   }

   private void equipCart() {
      if (this.cartSlot >= 0) {
         if (this.countHotbar(class_1802.field_8069) == 0 && this.countInInventoryOf(class_1802.field_8288) == 0) {
            this.offhandCart = true;
         } else {
            this.cartSlot = this.moveToHotbar(this.cartSlot);
            InventoryUtils.select(this.bot.method_31548(), this.cartSlot);
         }
      }
   }

   private void equipFlint() {
      if (this.flintSlot >= 0) {
         this.flintSlot = this.moveToHotbar(this.flintSlot);
         InventoryUtils.select(this.bot.method_31548(), this.flintSlot);
      }
   }

   void ensureCartHotbar() {
      if (this.phase == CartController.Phase.IDLE) {
         if (vexbot.EffectiveSettings.of(this.bot.method_5820()).useCarting()) {
            if (this.countHotbar(class_1802.field_8069) < 2) {
               this.hoistToHotbar(this.findInBag(class_1802.field_8069));
            }

            if (this.countHotbarRails() < 1) {
               this.hoistToHotbar(this.findRailInInventory());
            }
         }
      }
   }

   private int countHotbar(class_1792 item) {
      int n = 0;

      for (int i = 0; i < 9; i++) {
         if (this.bot.method_31548().method_5438(i).method_31574(item)) {
            n++;
         }
      }

      return n;
   }

   private int countHotbarRails() {
      int n = 0;

      for (int i = 0; i < 9; i++) {
         if (isRailStack(this.bot.method_31548().method_5438(i))) {
            n++;
         }
      }

      return n;
   }

   private void hoistToHotbar(int slot) {
      if (slot >= 9) {
         int dest = this.findHotbarDest(true);
         if (dest >= 0) {
            this.swapIntoHotbar(slot, dest);
         }
      }
   }

   private int moveToHotbar(int slot) {
      if (slot < 9) {
         return slot;
      } else {
         if (CartDoctrine.isGuideDoctrine(this.bot.method_5820())) {
            this.pendingGrabDelay = 6;
         }

         return this.swapIntoHotbar(slot, this.findHotbarDest(false));
      }
   }

   private int swapIntoHotbar(int slot, int dest) {
      class_1799 item = this.bot.method_31548().method_5438(slot).method_7972();
      class_1799 old = this.bot.method_31548().method_5438(dest).method_7972();
      this.bot.method_31548().method_5447(dest, item);
      this.bot.method_31548().method_5447(slot, old);
      return dest;
   }

   private int findHotbarDest(boolean strict) {
      class_1661 inv = this.bot.method_31548();

      for (int i = 0; i < 9; i++) {
         if (inv.method_5438(i).method_7960()) {
            return i;
         }
      }

      for (int ix = 8; ix >= 0; ix--) {
         if (!this.isSequenceSlot(ix)) {
            class_1799 s = inv.method_5438(ix);
            if (!InventoryUtils.isProtected(s) && !isRailStack(s) && !s.method_31574(class_1802.field_8069) && !s.method_31574(class_1802.field_8884)) {
               return ix;
            }
         }
      }

      if (strict) {
         return -1;
      } else {
         for (int ixx = 8; ixx >= 0; ixx--) {
            if (!this.isSequenceSlot(ixx)) {
               return ixx;
            }
         }

         return 8;
      }
   }

   private boolean isSequenceSlot(int i) {
      return i == this.railSlot || i == this.cartSlot || i == this.flameBowSlot || i == this.crossbowSlot || i == this.flintSlot || i == this.prevSlot;
   }

   private void placeRail() {
      if (this.canPlaceRail(this.railPos)) {
         if (!(this.bot.method_73189().method_1022(class_243.method_24953(this.railPos)) > 4.5)) {
            this.railSlot = this.moveToHotbar(this.railSlot);
            InventoryUtils.select(this.bot.method_31548(), this.railSlot);
            class_1799 railStack = this.bot.method_31548().method_5438(this.railSlot);
            if (isRailStack(railStack)) {
               class_243 hitVec = new class_243(this.railPos.method_10263() + 0.5, this.railPos.method_10264(), this.railPos.method_10260() + 0.5);
               this.lookAt(hitVec);
               class_3965 hit = new class_3965(hitVec, class_2350.field_11036, this.railPos.method_10074(), false);
               class_1269 result = this.bot.field_13974.method_14262(this.bot, this.bot.method_51469(), railStack, class_1268.field_5808, hit);
               this.swingForPlacement(result);
            }
         }
      }
   }

   private boolean tryOffhandCart(class_3218 sl, class_243 hitVec, class_3965 hit) {
      if (this.bot.method_6079().method_31574(class_1802.field_8288)) {
         return false;
      } else if (this.countInInventoryOf(class_1802.field_8288) > 0) {
         return false;
      } else {
         int source = this.findInInventory(class_1802.field_8069);
         if (source < 0) {
            return false;
         } else if (!OffhandManager.park(this.bot, source, 20)) {
            return false;
         } else {
            class_1799 off = this.bot.method_6079();
            if (!off.method_31574(class_1802.field_8069)) {
               OffhandManager.unpark(this.bot);
               return false;
            } else {
               this.lookAt(hitVec);
               class_1269 r = this.bot.field_13974.method_14262(this.bot, sl, off, class_1268.field_5810, hit);
               this.swingForPlacement(r);
               OffhandManager.unpark(this.bot);
               List<class_1701> near = sl.method_18467(class_1701.class, new class_238(this.railPos).method_1014(1.0));
               if (!near.isEmpty()) {
                  this.spawnedCart = near.get(0);
               }

               this.rememberOwnCart(this.spawnedCart);
               return this.spawnedCart != null;
            }
         }
      }
   }

   private int countInInventoryOf(class_1792 item) {
      int n = 0;

      for (int i = 0; i < 41; i++) {
         if (this.bot.method_31548().method_5438(i).method_31574(item)) {
            n++;
         }
      }

      return n;
   }

   private void spawnCartEntity() {
      class_3218 hitVec0 = this.bot.method_51469();
      if (hitVec0 instanceof class_3218) {
         if (isRailBlock(hitVec0.method_8320(this.railPos))) {
            class_243 hitVec0x = new class_243(this.railPos.method_10263() + 0.5, this.railPos.method_10264() + 0.0625, this.railPos.method_10260() + 0.5);
            class_3965 hit0 = new class_3965(hitVec0x, class_2350.field_11036, this.railPos, false);
            if (!this.offhandCart || !this.tryOffhandCart(hitVec0, hitVec0x, hit0)) {
               this.cartSlot = this.moveToHotbar(this.cartSlot);
               InventoryUtils.select(this.bot.method_31548(), this.cartSlot);
               class_1799 cartStack = this.bot.method_31548().method_5438(this.cartSlot);
               if (cartStack.method_31574(class_1802.field_8069)) {
                  this.lookAt(hitVec0x);
                  class_1269 result = this.bot.field_13974.method_14262(this.bot, hitVec0, cartStack, class_1268.field_5808, hit0);
                  this.swingForPlacement(result);
                  List<class_1701> nearby = hitVec0.method_18467(class_1701.class, new class_238(this.railPos).method_1014(1.0));
                  if (!nearby.isEmpty()) {
                     this.spawnedCart = nearby.get(0);
                  }

                  this.rememberOwnCart(this.spawnedCart);
               }
            }
         }
      }
   }

   private void rememberOwnCart(class_1701 cart) {
      if (cart != null && !this.ownCarts.contains(cart.method_5667())) {
         this.ownCarts.addLast(cart.method_5667());
         if (this.ownCarts.size() > 8) {
            this.ownCarts.removeFirst();
         }
      }
   }

   private void placeFire() {
      if (this.firePos != null && this.flintSlot >= 0) {
         if (this.canPlaceFire(this.firePos)) {
            if (!(this.bot.method_73189().method_1022(class_243.method_24953(this.firePos)) > 4.5)) {
               this.flintSlot = this.moveToHotbar(this.flintSlot);
               InventoryUtils.select(this.bot.method_31548(), this.flintSlot);
               class_1799 flintStack = this.bot.method_31548().method_5438(this.flintSlot);
               if (flintStack.method_31574(class_1802.field_8884)) {
                  class_243 hitVec = new class_243(this.firePos.method_10263() + 0.5, this.firePos.method_10264(), this.firePos.method_10260() + 0.5);
                  this.lookAt(hitVec);
                  class_3965 hit = new class_3965(hitVec, class_2350.field_11036, this.firePos.method_10074(), false);
                  class_1269 result = this.bot.field_13974.method_14262(this.bot, this.bot.method_51469(), flintStack, class_1268.field_5808, hit);
                  this.swingForPlacement(result);
               }
            }
         }
      }
   }

   private void swingForPlacement(class_1269 result) {
      if (result instanceof class_9860 success && success.comp_2909() != class_9861.field_52426) {
         McCompat.swing(this.bot, class_1268.field_5808);
      }
   }

   private void startBowDraw() {
      class_1799 held = this.bot.method_6047();
      if (!held.method_31574(class_1802.field_8102)) {
         LOGGER.warn(
            "[Cart] {} tried to draw but held item is {} (slot {})",
            new Object[]{this.bot.method_5820(), held.method_7909(), InventoryUtils.selected(this.bot.method_31548())}
         );
      } else {
         this.bot.method_6019(class_1268.field_5808);
         this.isDrawing = true;
         VexLog.detail(LOGGER, "[Cart] {} started bow draw (slot {})", this.bot.method_5820(), InventoryUtils.selected(this.bot.method_31548()));
      }
   }

   private void releaseBow() {
      if (this.isDrawing) {
         int useTicks = this.bot.method_6048();
         VexLog.detail(LOGGER, "[Cart] {} releasing bow after {} use-ticks", this.bot.method_5820(), useTicks);
         this.bot.method_6075();
         this.isDrawing = false;
      }
   }

   private void fireCrossbow() {
      CrossbowHelper.fireIfCharged(this.bot);
   }

   private void aimAt(double x, double y, double z) {
      double dx = x - this.bot.method_33571().field_1352;
      double dy = y - this.bot.method_33571().field_1351;
      double dz = z - this.bot.method_33571().field_1350;
      double horiz = Math.sqrt(dx * dx + dz * dz);
      float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
      float pitch = (float)(-Math.toDegrees(Math.atan2(dy, horiz)));
      this.bot.method_36456(yaw);
      this.bot.method_36457(pitch);
      this.bot.field_6241 = yaw;
   }

   private void aimAtBlock(class_2338 pos) {
      this.aimAt(pos.method_10263() + 0.5, pos.method_10264() + 0.5, pos.method_10260() + 0.5);
   }

   private class_243 arrowStart() {
      return this.bot.method_33571().method_1031(0.0, -0.1, 0.0);
   }

   private class_243 cartArrowPoint() {
      return this.spawnedCart != null && this.spawnedCart.method_5805()
         ? this.spawnedCart.method_73189().method_1031(0.0, 0.3, 0.0)
         : railCartPoint(this.railPos);
   }

   private static class_243 railCartPoint(class_2338 rail) {
      return new class_243(rail.method_10263() + 0.5, rail.method_10264() + 0.3625, rail.method_10260() + 0.5);
   }

   private boolean arrowHitsTarget(class_1309 target, class_243 cartPoint) {
      return target != null && target.method_5829().method_1014(0.15).method_992(this.arrowStart(), cartPoint).isPresent();
   }

   private class_238 cartBox() {
      return this.spawnedCart != null && this.spawnedCart.method_5805() ? this.spawnedCart.method_5829() : futureCartBox(this.railPos);
   }

   private static class_238 futureCartBox(class_2338 rail) {
      double x = rail.method_10263() + 0.5;
      double y = rail.method_10264() + 0.0625;
      double z = rail.method_10260() + 0.5;
      return new class_238(x - 0.49, y, z - 0.49, x + 0.49, y + 0.7, z + 0.49);
   }

   private void aimCrossbowAtCart() {
      class_243 p = this.cartArrowPoint();
      this.aimAt(p.field_1352, p.field_1351 + 0.1, p.field_1350);
   }

   private void refreshSpawnedCart() {
      if (this.railPos != null) {
         class_3218 nearby = this.bot.method_51469();
         if (nearby instanceof class_3218) {
            List<class_1701> nearbyx = nearby.method_18467(class_1701.class, new class_238(this.railPos).method_1014(1.5));
            if (!nearbyx.isEmpty()) {
               this.spawnedCart = nearbyx.get(0);
            }

            this.rememberOwnCart(this.spawnedCart);
            return;
         }
      }
   }

   private boolean isRailAt(class_2338 pos) {
      return pos != null && isRailBlock(this.bot.method_51469().method_8320(pos));
   }

   private static boolean isRailBlock(class_2680 state) {
      return state.method_26164(class_3481.field_15463);
   }

   private static boolean isRailStack(class_1799 stack) {
      return stack.method_31574(class_1802.field_8129)
         || stack.method_31574(class_1802.field_8848)
         || stack.method_31574(class_1802.field_8211)
         || stack.method_31574(class_1802.field_8655);
   }

   private boolean isFireAt(class_2338 pos) {
      if (pos == null) {
         return false;
      } else {
         class_2680 state = this.bot.method_51469().method_8320(pos);
         return state.method_27852(class_2246.field_10036) || state.method_27852(class_2246.field_22089);
      }
   }

   private void aimAtCartEntity(class_1701 cart, class_2338 fallback) {
      if (cart != null && cart.method_5805()) {
         this.aimAt(cart.method_23317(), cart.method_23318() + 0.35, cart.method_23321());
      } else {
         this.aimAt(fallback.method_10263() + 0.5, fallback.method_10264() + 0.3, fallback.method_10260() + 0.5);
      }
   }

   private void safetyCheck(class_1309 target) {
      if (this.spawnedCart != null && this.spawnedCart.method_5805()) {
         if (this.spawnedCart.method_7578()) {
            class_243 vel = this.spawnedCart.method_18798();
            double spd = Math.sqrt(vel.field_1352 * vel.field_1352 + vel.field_1350 * vel.field_1350);
            if (spd < 0.3) {
               class_243 dir = target.method_73189().method_1020(this.spawnedCart.method_73189()).method_1029();
               double push = Math.min(1.2, this.spawnedCart.method_5739(target) * 0.25);
               this.spawnedCart.method_18800(dir.field_1352 * push, vel.field_1351, dir.field_1350 * push);
            }
         }
      }
   }

   private void finish() {
      if (this.isDrawing) {
         this.bot.method_6021();
         this.isDrawing = false;
      }

      this.clearXbowCartState();
      InventoryUtils.select(this.bot.method_31548(), this.prevSlot);
      this.phase = CartController.Phase.IDLE;
      this.cooldownLeft = this.cartCooldown() + this.pendingGrabDelay;
      this.pendingGrabDelay = 0;
      this.spawnedCart = null;
      this.instaRetried = false;
      this.instaRecovery = false;
      this.offhandCart = false;
      this.currentTarget = null;
   }

   private void abort() {
      if (this.isDrawing) {
         this.bot.method_6021();
         this.isDrawing = false;
      }

      this.clearXbowCartState();
      InventoryUtils.select(this.bot.method_31548(), this.prevSlot);
      this.phase = CartController.Phase.IDLE;
      this.cooldownLeft = this.cartCooldown() / 2;
      this.spawnedCart = null;
      this.instaRetried = false;
      this.instaRecovery = false;
      this.offhandCart = false;
      this.currentTarget = null;
   }

   private int findInInventory(class_1792 item) {
      return InventoryWatcher.find(this.bot, item);
   }

   private int findInBag(class_1792 item) {
      if (InventoryWatcher.find(this.bot, item) < 0) {
         return -1;
      } else {
         for (int i = 9; i < 36; i++) {
            if (this.bot.method_31548().method_5438(i).method_31574(item)) {
               return i;
            }
         }

         return -1;
      }
   }

   private int findRailInInventory() {
      for (int i = 0; i < 36; i++) {
         if (isRailStack(this.bot.method_31548().method_5438(i))) {
            return i;
         }
      }

      return -1;
   }

   private int countInInventory(class_1792 item) {
      int count = 0;

      for (int i = 0; i < 36; i++) {
         class_1799 stack = this.bot.method_31548().method_5438(i);
         if (stack.method_31574(item)) {
            count += stack.method_7947();
         }
      }

      return count;
   }

   private int countRailsInInventory() {
      int count = 0;

      for (int i = 0; i < 36; i++) {
         class_1799 stack = this.bot.method_31548().method_5438(i);
         if (isRailStack(stack)) {
            count += stack.method_7947();
         }
      }

      return count;
   }

   private int findFlameBowInHotbar() {
      for (int i = 0; i < 9; i++) {
         class_1799 s = this.bot.method_31548().method_5438(i);
         if (s.method_31574(class_1802.field_8102) && this.hasEnchant(s, "flame")) {
            return i;
         }
      }

      for (int ix = 9; ix < 36; ix++) {
         class_1799 s = this.bot.method_31548().method_5438(ix);
         if (s.method_31574(class_1802.field_8102) && this.hasEnchant(s, "flame")) {
            return this.swapIntoHotbar(ix, this.findHotbarDest(false));
         }
      }

      return -1;
   }

   private int findCrossbowForCart() {
      for (int i = 0; i < 9; i++) {
         class_1799 s = this.bot.method_31548().method_5438(i);
         if (s.method_31574(class_1802.field_8399)) {
            return i;
         }
      }

      for (int ix = 9; ix < 36; ix++) {
         class_1799 s = this.bot.method_31548().method_5438(ix);
         if (s.method_31574(class_1802.field_8399)) {
            return this.swapIntoHotbar(ix, this.findHotbarDest(false));
         }
      }

      return -1;
   }

   private boolean hasAnyCrossbow() {
      for (int i = 0; i < 36; i++) {
         if (this.bot.method_31548().method_5438(i).method_31574(class_1802.field_8399)) {
            return true;
         }
      }

      return false;
   }

   private boolean hasArrows() {
      for (int i = 0; i < 36; i++) {
         if (this.bot.method_31548().method_5438(i).method_31573(class_3489.field_18317)) {
            return true;
         }
      }

      return this.bot.method_31548().method_5438(40).method_31573(class_3489.field_18317);
   }

   private boolean hasEnchant(class_1799 stack, String enchantPath) {
      class_9304 enchants = (class_9304)stack.method_58694(class_9334.field_49633);
      if (enchants == null) {
         return false;
      } else {
         for (class_6880<class_1887> h : enchants.method_57534()) {
            String id = h.method_40230().<class_2960>map(class_5321::method_29177).map(loc -> loc.method_12832()).orElse("");
            if (id.equals(enchantPath)) {
               return true;
            }
         }

         return false;
      }
   }

   private boolean hasItemsForType(vexbot.BotSettings.CartMode type) {
      return switch (type) {
         case PRE_CART, PRE_RAIL, INSTA_CART -> this.flameBowSlot >= 0 && this.hasArrows();
         case XBOW_CART -> this.crossbowSlot >= 0 && this.flintSlot >= 0 && this.hasArrows();
         case SMART -> false;
      };
   }

   private class_2338 findPlacementPos(class_1309 target, vexbot.BotSettings.CartMode mode) {
      int flown = 0;

      for (class_2338 p : this.railSpots(target)) {
         if (mode == vexbot.BotSettings.CartMode.XBOW_CART) {
            if (!this.arrowHitsTarget(target, railCartPoint(p))) {
               return p;
            }
         } else {
            if (++flown > 8) {
               break;
            }

            int draw = this.planBowDraw(futureCartBox(p), target, bowNotBefore(mode));
            if (draw > 0) {
               this.bowDraw = draw;
               return p;
            }
         }
      }

      return null;
   }

   private class_2338 bowSpotForDraw(class_1309 target, int draw) {
      int flown = 0;

      for (class_2338 p : this.railSpots(target)) {
         if (++flown > 8) {
            break;
         }

         if (this.workingBowAim(draw, futureCartBox(p), target, bowNotBefore(vexbot.BotSettings.CartMode.INSTA_CART)) != null) {
            return p;
         }
      }

      return null;
   }

   private List<class_2338> railSpots(class_1309 target) {
      class_243 botPos = this.bot.method_73189();
      class_243 targetPos = target.method_73189();
      class_2338 centre = class_2338.method_49637(targetPos.field_1352, targetPos.field_1351, targetPos.field_1350);
      List<class_2338> spots = new ArrayList<>();
      List<Double> near = new ArrayList<>();

      for (int dx = -2; dx <= 2; dx++) {
         for (int dz = -2; dz <= 2; dz++) {
            for (int dy = -1; dy <= 1; dy++) {
               class_2338 p = centre.method_10069(dx, dy, dz);
               if (this.canPlaceRail(p)) {
                  class_243 c = class_243.method_24953(p);
                  double toTarget = targetPos.method_1022(c);
                  double toBot = botPos.method_1022(c);
                  if (!(toTarget > 2.5)
                     && !(toBot < this.cartSelfMin())
                     && !(toBot > 4.5)
                     && (this.sideAvoid == null || !onSideOf(this.sideAvoid, p, botPos, targetPos))
                     && this.canSee(this.bot.method_33571(), c)
                     && this.canSee(c, targetPos.method_1031(0.0, target.method_17682() * 0.5, 0.0))) {
                     int i = 0;

                     while (i < near.size() && near.get(i) <= toTarget) {
                        i++;
                     }

                     spots.add(i, p);
                     near.add(i, toTarget);
                  }
               }
            }
         }
      }

      return spots;
   }

   private boolean canSee(class_243 from, class_243 to) {
      return this.bot.method_51469().method_17742(new class_3959(from, to, class_3960.field_17558, class_242.field_1348, this.bot)).method_17783()
         == class_240.field_1333;
   }

   private class_2338 scanArrowPath(class_2338 want) {
      if (this.railPos == null) {
         return null;
      } else {
         class_243 from = this.arrowStart();
         class_243 at = this.cartArrowPoint();
         class_243 hit = this.cartBox().method_992(from, at).orElse(at);
         double len = from.method_1022(hit);
         if (!(len < 1.0) && this.canSee(from, hit)) {
            double ux = (hit.field_1352 - from.field_1352) / len;
            double uy = (hit.field_1351 - from.field_1351) / len;
            double uz = (hit.field_1350 - from.field_1350) / len;
            class_238 self = this.bot.method_5829().method_1009(0.3, 0.0, 0.3);
            long[] seen = new long[48];
            int seenN = 0;

            for (double d = len; d >= 0.5; d -= 0.1) {
               double x = from.field_1352 + ux * d;
               double y = from.field_1351 + uy * d;
               double z = from.field_1350 + uz * d;
               int x0 = class_3532.method_15357(x - 0.25 + 1.0E-5);
               int x1 = class_3532.method_15357(x + 0.25 - 1.0E-5);
               int y0 = class_3532.method_15357(y + 1.0E-5);
               int y1 = class_3532.method_15357(y + 0.5 - 1.0E-5);
               int z0 = class_3532.method_15357(z - 0.25 + 1.0E-5);
               int z1 = class_3532.method_15357(z + 0.25 - 1.0E-5);
               class_2338 best = null;
               double bestSq = Double.MAX_VALUE;

               for (int cx = x0; cx <= x1; cx++) {
                  for (int cy = y0; cy <= y1; cy++) {
                     for (int cz = z0; cz <= z1; cz++) {
                        if (want != null) {
                           if (want.method_10263() == cx && want.method_10264() == cy && want.method_10260() == cz) {
                              return want;
                           }
                        } else {
                           long key = class_2338.method_10064(cx, cy, cz);
                           boolean old = false;

                           for (int i = 0; i < seenN; i++) {
                              if (seen[i] == key) {
                                 old = true;
                                 break;
                              }
                           }

                           if (!old) {
                              if (seenN < seen.length) {
                                 seen[seenN++] = key;
                              }

                              class_2338 cell = new class_2338(cx, cy, cz);
                              if (this.fireCellOk(cell, self)) {
                                 double sq = at.method_1028(cx + 0.5, cy + 0.5, cz + 0.5);
                                 if (sq < bestSq) {
                                    bestSq = sq;
                                    best = cell;
                                 }
                              }
                           }
                        }
                     }
                  }
               }

               if (best != null) {
                  return best;
               }
            }

            return null;
         } else {
            return null;
         }
      }
   }

   private boolean fireCellOk(class_2338 cell, class_238 self) {
      if (cell.equals(this.railPos)) {
         return false;
      } else if (self.method_1003(
         cell.method_10263(), cell.method_10264(), cell.method_10260(), cell.method_10263() + 1, cell.method_10264() + 1, cell.method_10260() + 1
      )) {
         return false;
      } else if (this.isFireAt(cell)) {
         return true;
      } else {
         return this.bot.method_73189().method_1022(class_243.method_24953(cell)) > 4.25 ? false : this.canPlaceFire(cell);
      }
   }

   private vexbot.BotSettings.CartMode pickSmartMode(class_1309 target, double dist) {
      boolean xbowReady = this.crossbowSlot >= 0 && this.flintSlot >= 0 && this.hasArrows() && this.hasChargedCrossbowInHotbar();
      boolean bowReady = this.flameBowSlot >= 0 && this.hasArrows();
      if (!bowReady) {
         return vexbot.BotSettings.CartMode.XBOW_CART;
      } else if (!xbowReady) {
         return this.bowCart();
      } else {
         return target.method_6032() <= 10.0F ? this.bowCart() : vexbot.BotSettings.CartMode.XBOW_CART;
      }
   }

   private vexbot.BotSettings.CartMode bowCart() {
      int insta = vexbot.EffectiveSettings.of(this.bot.method_5820()).difficultyParams().instaCartChance;
      if (insta < 100 && RNG.nextInt(100) >= insta) {
         return RNG.nextBoolean() ? vexbot.BotSettings.CartMode.PRE_RAIL : vexbot.BotSettings.CartMode.PRE_CART;
      } else {
         return vexbot.BotSettings.CartMode.INSTA_CART;
      }
   }

   private int findChargedCrossbowExcluding(int exclude) {
      for (int i = 0; i < 9; i++) {
         if (i != exclude) {
            class_1799 st = this.bot.method_31548().method_5438(i);
            if (st.method_31574(class_1802.field_8399) && class_1764.method_7781(st)) {
               return i;
            }
         }
      }

      return -1;
   }

   private boolean hasChargedCrossbowInHotbar() {
      for (int i = 0; i < 9; i++) {
         class_1799 s = this.bot.method_31548().method_5438(i);
         if (s.method_31574(class_1802.field_8399) && class_1764.method_7781(s)) {
            return true;
         }
      }

      return false;
   }

   private boolean canPlaceRail(class_2338 pos) {
      class_1937 level = this.bot.method_51469();
      if (!level.method_8320(pos).method_26215()) {
         return false;
      } else {
         class_2338 below = pos.method_10074();
         return level.method_8320(below).method_26206(level, below, class_2350.field_11036);
      }
   }

   private boolean canPlaceFire(class_2338 pos) {
      class_1937 level = this.bot.method_51469();
      if (!level.method_8320(pos).method_26215()) {
         return false;
      } else {
         class_2338 below = pos.method_10074();
         return level.method_8320(below).method_26206(level, below, class_2350.field_11036);
      }
   }

   private boolean execDoubleCart(class_1309 target) {
      int leftCart = 2;
      int leftSwitch = 3;
      int leftDraw = 4;
      int leftRelease = leftDraw + 7;
      int rightRail = leftRelease + 2;
      int rightCart = rightRail + 1;
      int rightSwitch = rightCart + 1;
      int rightDraw = rightSwitch + 1;
      int rightRelease = rightDraw + 7;
      int done = rightRelease + 3;
      if (this.phaseTick == 1) {
         this.aimAtBlock(this.railPosLeft);
         this.placeRailAt(this.railPosLeft);
      } else if (this.phaseTick == leftCart) {
         this.spawnedCartLeft = this.spawnCartEntityAt(this.railPosLeft);
      } else if (this.phaseTick == leftSwitch) {
         InventoryUtils.select(this.bot.method_31548(), this.flameBowSlot);
         this.aimAtCartEntity(this.spawnedCartLeft, this.railPosLeft);
      } else if (this.phaseTick == leftDraw) {
         this.aimAtCartEntity(this.spawnedCartLeft, this.railPosLeft);
         this.startBowDraw();
      } else if (this.phaseTick > leftDraw && this.phaseTick < leftRelease) {
         this.aimAtCartEntity(this.spawnedCartLeft, this.railPosLeft);
      } else if (this.phaseTick == leftRelease) {
         this.aimAtCartEntity(this.spawnedCartLeft, this.railPosLeft);
         this.releaseBow();
      } else if (this.phaseTick == rightRail) {
         this.aimAtBlock(this.railPosRight);
         this.placeRailAt(this.railPosRight);
      } else if (this.phaseTick == rightCart) {
         this.spawnedCartRight = this.spawnCartEntityAt(this.railPosRight);
      } else if (this.phaseTick == rightSwitch) {
         InventoryUtils.select(this.bot.method_31548(), this.flameBowSlot);
         this.aimAtCartEntity(this.spawnedCartRight, this.railPosRight);
      } else if (this.phaseTick == rightDraw) {
         this.aimAtCartEntity(this.spawnedCartRight, this.railPosRight);
         this.startBowDraw();
      } else if (this.phaseTick > rightDraw && this.phaseTick < rightRelease) {
         this.aimAtCartEntity(this.spawnedCartRight, this.railPosRight);
      } else if (this.phaseTick == rightRelease) {
         this.aimAtCartEntity(this.spawnedCartRight, this.railPosRight);
         this.releaseBow();
      } else if (this.phaseTick == done) {
         this.spawnedCart = this.spawnedCartLeft;
         this.safetyCheck(target);
         this.spawnedCart = this.spawnedCartRight;
         this.safetyCheck(target);
         this.spawnedCart = null;
         this.finish();
      }

      return true;
   }

   private boolean findDoubleCartPositions(class_1309 target) {
      class_243 botPos = this.bot.method_73189();
      class_243 targetPos = target.method_73189();
      class_243 dir = new class_243(targetPos.field_1352 - botPos.field_1352, 0.0, targetPos.field_1350 - botPos.field_1350).method_1029();
      double leftX = -dir.field_1350;
      double leftZ = dir.field_1352;
      double rightX = dir.field_1350;
      double rightZ = -dir.field_1352;
      class_1937 level = this.bot.method_51469();
      class_2338 leftCandidate = class_2338.method_49637(targetPos.field_1352 + leftX, targetPos.field_1351, targetPos.field_1350 + leftZ);
      if (!this.canPlaceRail(leftCandidate)) {
         leftCandidate = leftCandidate.method_10074();
         if (!this.canPlaceRail(leftCandidate)) {
            return false;
         }
      }

      class_243 leftCenter = class_243.method_24953(leftCandidate);
      if (targetPos.method_1022(leftCenter) >= botPos.method_1022(leftCenter)) {
         return false;
      } else {
         class_2338 rightCandidate = class_2338.method_49637(targetPos.field_1352 + rightX, targetPos.field_1351, targetPos.field_1350 + rightZ);
         if (!this.canPlaceRail(rightCandidate)) {
            rightCandidate = rightCandidate.method_10074();
            if (!this.canPlaceRail(rightCandidate)) {
               return false;
            }
         }

         class_243 rightCenter = class_243.method_24953(rightCandidate);
         if (targetPos.method_1022(rightCenter) >= botPos.method_1022(rightCenter)) {
            return false;
         } else {
            this.railPosLeft = leftCandidate;
            this.railPosRight = rightCandidate;
            return true;
         }
      }
   }

   private void placeRailAt(class_2338 pos) {
      if (this.canPlaceRail(pos)) {
         if (!(this.bot.method_73189().method_1022(class_243.method_24953(pos)) > 4.5)) {
            this.railSlot = this.findRailInInventory();
            if (this.railSlot >= 0) {
               this.railSlot = this.moveToHotbar(this.railSlot);
               InventoryUtils.select(this.bot.method_31548(), this.railSlot);
               class_1799 railStack = this.bot.method_31548().method_5438(this.railSlot);
               if (isRailStack(railStack)) {
                  class_243 hitVec = new class_243(pos.method_10263() + 0.5, pos.method_10264(), pos.method_10260() + 0.5);
                  this.lookAt(hitVec);
                  class_3965 hit = new class_3965(hitVec, class_2350.field_11036, pos.method_10074(), false);
                  class_1269 result = this.bot.field_13974.method_14262(this.bot, this.bot.method_51469(), railStack, class_1268.field_5808, hit);
                  this.swingForPlacement(result);
                  this.railSlot = this.findRailInInventory();
               }
            }
         }
      }
   }

   private class_1701 spawnCartEntityAt(class_2338 pos) {
      class_3218 cartStack = this.bot.method_51469();
      if (cartStack instanceof class_3218) {
         if (!isRailBlock(cartStack.method_8320(pos))) {
            return null;
         } else {
            this.cartSlot = this.findInInventory(class_1802.field_8069);
            if (this.cartSlot < 0) {
               return null;
            } else {
               this.cartSlot = this.moveToHotbar(this.cartSlot);
               InventoryUtils.select(this.bot.method_31548(), this.cartSlot);
               class_1799 cartStackx = this.bot.method_31548().method_5438(this.cartSlot);
               if (!cartStackx.method_31574(class_1802.field_8069)) {
                  return null;
               } else {
                  class_243 hitVec = new class_243(pos.method_10263() + 0.5, pos.method_10264() + 0.0625, pos.method_10260() + 0.5);
                  this.lookAt(hitVec);
                  class_3965 hit = new class_3965(hitVec, class_2350.field_11036, pos, false);
                  class_1269 result = this.bot.field_13974.method_14262(this.bot, cartStack, cartStackx, class_1268.field_5808, hit);
                  this.swingForPlacement(result);
                  this.cartSlot = this.findInInventory(class_1802.field_8069);
                  List<class_1701> nearby = cartStack.method_18467(class_1701.class, new class_238(pos).method_1014(1.0));
                  return nearby.isEmpty() ? null : nearby.get(0);
               }
            }
         }
      } else {
         return null;
      }
   }

   private void lookAt(class_243 pos) {
      double dx = pos.field_1352 - this.bot.method_33571().field_1352;
      double dy = pos.field_1351 - this.bot.method_33571().field_1351;
      double dz = pos.field_1350 - this.bot.method_33571().field_1350;
      double horiz = Math.sqrt(dx * dx + dz * dz);
      float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
      float pitch = (float)(-Math.toDegrees(Math.atan2(dy, horiz)));
      this.bot.method_36456(yaw);
      this.bot.method_36457(pitch);
      this.bot.field_6241 = yaw;
   }

   private static enum Phase {
      IDLE,
      EXECUTING;
   }

   public static enum PostInsta {
      NONE,
      HEAL,
      SPACE;
   }

   private static enum XStage {
      RAIL,
      CART,
      FIRE,
      SHOOT,
      WATCH;
   }
}
