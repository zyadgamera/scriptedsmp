package vexbot.client;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.class_10799;
import net.minecraft.class_1291;
import net.minecraft.class_1293;
import net.minecraft.class_1297;
import net.minecraft.class_1306;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_3222;
import net.minecraft.class_329;
import net.minecraft.class_332;
import net.minecraft.class_9779;
import net.minecraft.server.MinecraftServer;
import vexbot.fakeplayer.bot.BotPlayer;

public final class BotPovHud {
   private static final class_2960 HOTBAR = class_2960.method_60656("hud/hotbar");
   private static final class_2960 HOTBAR_SELECTION = class_2960.method_60656("hud/hotbar_selection");
   private static final class_2960 OFFHAND_LEFT = class_2960.method_60656("hud/hotbar_offhand_left");
   private static final class_2960 OFFHAND_RIGHT = class_2960.method_60656("hud/hotbar_offhand_right");
   private static final class_2960 HEART_CONTAINER = class_2960.method_60656("hud/heart/container");
   private static final class_2960 HEART_FULL = class_2960.method_60656("hud/heart/full");
   private static final class_2960 HEART_HALF = class_2960.method_60656("hud/heart/half");
   private static final class_2960 ABSORB_FULL = class_2960.method_60656("hud/heart/absorbing_full");
   private static final class_2960 ABSORB_HALF = class_2960.method_60656("hud/heart/absorbing_half");
   private static final class_2960 FOOD_EMPTY = class_2960.method_60656("hud/food_empty");
   private static final class_2960 FOOD_HALF = class_2960.method_60656("hud/food_half");
   private static final class_2960 FOOD_FULL = class_2960.method_60656("hud/food_full");
   private static final class_2960 ARMOR_EMPTY = class_2960.method_60656("hud/armor_empty");
   private static final class_2960 ARMOR_HALF = class_2960.method_60656("hud/armor_half");
   private static final class_2960 ARMOR_FULL = class_2960.method_60656("hud/armor_full");
   private static final class_2960 EFFECT_BG = class_2960.method_60656("hud/effect_background");
   private static final class_2960 EFFECT_BG_AMBIENT = class_2960.method_60656("hud/effect_background_ambient");

   private BotPovHud() {
   }

   public static void register() {
      HudRenderCallback.EVENT.register(BotPovHud::onHudRender);
   }

   private static void onHudRender(class_332 g, class_9779 delta) {
      class_310 mc = class_310.method_1551();
      if (mc.field_1724 == null) {
         BotPovRecorder.onNotSpectating();
      } else {
         class_1297 cam = mc.method_1560();
         if (cam != null && cam != mc.field_1724) {
            MinecraftServer server = mc.method_1576();
            if (server == null) {
               BotPovRecorder.onNotSpectating();
            } else {
               class_3222 bot = server.method_3760().method_14602(cam.method_5667());
               if (!(bot instanceof BotPlayer)) {
                  BotPovRecorder.onNotSpectating();
               } else {
                  drawForBot(g, mc, bot);
               }
            }
         } else {
            BotPovRecorder.onNotSpectating();
         }
      }
   }

   public static void drawForBot(class_332 g, class_310 mc, class_3222 bot) {
      int sw = g.method_51421();
      int sh = g.method_51443();
      int cx = sw / 2;
      drawHotbar(g, mc, bot, cx, sh);
      drawVitals(g, bot, cx, sh);
      drawEffects(g, bot, sw);
   }

   private static void drawHotbar(class_332 g, class_310 mc, class_3222 bot, int cx, int sh) {
      class_1661 inv = bot.method_31548();
      int selected = inv.method_67532();
      int x = cx - 91;
      int y = sh - 22;
      g.method_52706(class_10799.field_56883, HOTBAR, x, y, 182, 22);
      g.method_52706(class_10799.field_56883, HOTBAR_SELECTION, x - 1 + selected * 20, y - 1, 24, 23);
      class_1799 off = bot.method_6079();
      class_1306 offArm = bot.method_6068().method_5928();
      boolean offLeft = offArm == class_1306.field_6182;
      if (!off.method_7960()) {
         if (offLeft) {
            g.method_52706(class_10799.field_56883, OFFHAND_LEFT, x - 29, sh - 23, 29, 24);
         } else {
            g.method_52706(class_10799.field_56883, OFFHAND_RIGHT, x + 182, sh - 23, 29, 24);
         }
      }

      for (int i = 0; i < 9; i++) {
         class_1799 st = inv.method_5438(i);
         if (!st.method_7960()) {
            int ix = x + 3 + i * 20;
            int iy = y + 3;
            g.method_51427(st, ix, iy);
            g.method_51431(mc.field_1772, st, ix, iy);
         }
      }

      if (!off.method_7960()) {
         int ox = offLeft ? x - 29 + 3 : x + 182 + 3;
         int oy = sh - 23 + 3;
         g.method_51427(off, ox, oy);
         g.method_51431(mc.field_1772, off, ox, oy);
      }
   }

   private static void drawVitals(class_332 g, class_3222 bot, int cx, int sh) {
      float health = bot.method_6032();
      float maxHealth = bot.method_6063();
      float absorb = bot.method_6067();
      int food = bot.method_7344().method_7586();
      int armor = bot.method_6096();
      int left = cx - 91;
      int right = cx + 91;
      int healthY = sh - 39;
      drawHearts(g, left, healthY, health, maxHealth, absorb);
      drawHunger(g, right, healthY, food);
      if (armor > 0) {
         drawArmor(g, left, healthY - 10, armor);
      }
   }

   private static void blit(class_332 g, class_2960 s, int x, int y) {
      g.method_52706(class_10799.field_56883, s, x, y, 9, 9);
   }

   private static void drawHearts(class_332 g, int left, int baseY, float health, float maxHealth, float absorb) {
      int redSlots = (int)Math.ceil(maxHealth / 2.0);
      int goldStart = (int)Math.ceil(health / 2.0);
      int goldSlots = (int)Math.ceil(absorb / 2.0);
      int total = Math.min(40, Math.max(redSlots, goldStart + goldSlots));

      for (int i = 0; i < total; i++) {
         heart(g, HEART_CONTAINER, left, baseY, i);
      }

      for (int i = 0; i < redSlots; i++) {
         float v = health - i * 2;
         if (v <= 0.0F) {
            break;
         }

         heart(g, v >= 2.0F ? HEART_FULL : HEART_HALF, left, baseY, i);
      }

      for (int k = 0; k < goldSlots; k++) {
         float v = absorb - k * 2;
         heart(g, v >= 2.0F ? ABSORB_FULL : ABSORB_HALF, left, baseY, goldStart + k);
      }
   }

   private static void heart(class_332 g, class_2960 sprite, int left, int baseY, int slot) {
      int x = left + slot % 10 * 8;
      int y = baseY - slot / 10 * 10;
      blit(g, sprite, x, y);
   }

   private static void drawHunger(class_332 g, int right, int y, int food) {
      for (int i = 0; i < 10; i++) {
         int x = right - i * 8 - 9;
         blit(g, FOOD_EMPTY, x, y);
         if (food >= i * 2 + 2) {
            blit(g, FOOD_FULL, x, y);
         } else if (food == i * 2 + 1) {
            blit(g, FOOD_HALF, x, y);
         }
      }
   }

   private static void drawArmor(class_332 g, int left, int y, int armor) {
      for (int i = 0; i < 10; i++) {
         int x = left + i * 8;
         blit(g, ARMOR_EMPTY, x, y);
         if (armor >= i * 2 + 2) {
            blit(g, ARMOR_FULL, x, y);
         } else if (armor == i * 2 + 1) {
            blit(g, ARMOR_HALF, x, y);
         }
      }
   }

   private static void drawEffects(class_332 g, class_3222 bot, int sw) {
      int beneficial = 0;
      int harmful = 0;

      for (class_1293 inst : bot.method_6026()) {
         if (inst.method_5592()) {
            class_1291 eff = (class_1291)inst.method_5579().comp_349();
            int y = 1;
            int x;
            if (eff.method_5573()) {
               beneficial++;
               x = sw - 25 * beneficial;
            } else {
               harmful++;
               x = sw - 25 * harmful;
               y += 26;
            }

            class_2960 bg = inst.method_5591() ? EFFECT_BG_AMBIENT : EFFECT_BG;
            g.method_52706(class_10799.field_56883, bg, x, y, 24, 24);
            float a = 1.0F;
            if (!inst.method_48559() && inst.method_5584() <= 200) {
               int dur = inst.method_5584();
               a = clamp(dur / 10.0F / 5.0F * 0.5F, 0.0F, 0.5F) + (float)Math.cos(dur * Math.PI / 5.0) * clamp((10 - dur / 20) / 10.0F * 0.25F, 0.0F, 0.25F);
            }

            int color = (int)(a * 255.0F) << 24 | 16777215;
            class_2960 icon = class_329.method_71644(inst.method_5579());
            g.method_52707(class_10799.field_56883, icon, x + 3, y + 3, 18, 18, color);
         }
      }
   }

   private static float clamp(float v, float lo, float hi) {
      return v < lo ? lo : (v > hi ? hi : v);
   }
}
