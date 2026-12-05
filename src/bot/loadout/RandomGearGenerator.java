package vexbot.bot.loadout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.class_1263;
import net.minecraft.class_1304;
import net.minecraft.class_1661;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1887;
import net.minecraft.class_1893;
import net.minecraft.class_1935;
import net.minecraft.class_3222;
import net.minecraft.class_5321;
import net.minecraft.class_6880;
import net.minecraft.class_7924;
import net.minecraft.class_9279;
import net.minecraft.class_9334;
import net.minecraft.class_7225.class_7226;
import net.minecraft.class_7225.class_7874;
import vexbot.i18n.VexText;
import vexbot.team.TeamManager;

public final class RandomGearGenerator {
   private static final Random RNG = new Random();
   private static final int[] TIER_W = new int[]{12, 14, 46, 22, 6};
   private static final String[] TIER_KEY = new String[]{"allowleather", "allowcopper", "allowiron", "allowdiamond", "allownetherite"};
   private static final class_1792[][] ARMOR_T = new class_1792[][]{
      {class_1802.field_8267, class_1802.field_8577, class_1802.field_8570, class_1802.field_8370},
      {class_1802.field_61343, class_1802.field_61344, class_1802.field_61345, class_1802.field_61346},
      {class_1802.field_8743, class_1802.field_8523, class_1802.field_8396, class_1802.field_8660},
      {class_1802.field_8805, class_1802.field_8058, class_1802.field_8348, class_1802.field_8285},
      {class_1802.field_22027, class_1802.field_22028, class_1802.field_22029, class_1802.field_22030}
   };
   private static final class_1792[] SWORD_T = new class_1792[]{
      class_1802.field_8091, class_1802.field_61338, class_1802.field_8371, class_1802.field_8802, class_1802.field_22022
   };
   private static final class_1792[] AXE_T = new class_1792[]{
      class_1802.field_8406, class_1802.field_61341, class_1802.field_8475, class_1802.field_8556, class_1802.field_22025
   };
   private static final class_1792[] PICK_T = new class_1792[]{
      class_1802.field_8647, class_1802.field_61340, class_1802.field_8403, class_1802.field_8377, class_1802.field_22024
   };
   private static final class_1792[] SHOVEL_T = new class_1792[]{
      class_1802.field_8876, class_1802.field_61339, class_1802.field_8699, class_1802.field_8250, class_1802.field_22023
   };
   private static final int[] OFFHAND_W = new int[]{55, 33, 12};
   private static final class_1792[] FOODS = new class_1792[]{
      class_1802.field_8176,
      class_1802.field_8229,
      class_1802.field_8261,
      class_1802.field_8544,
      class_1802.field_8347,
      class_1802.field_8373,
      class_1802.field_8509,
      class_1802.field_8752,
      class_1802.field_8512,
      class_1802.field_8179,
      class_1802.field_8279,
      class_1802.field_8497,
      class_1802.field_8423,
      class_1802.field_8741,
      class_1802.field_8551,
      class_1802.field_8186,
      class_1802.field_16998,
      class_1802.field_28659,
      class_1802.field_8071,
      class_1802.field_8233
   };
   private static final String[] FOOD_NAMES = new String[]{
      "cooked_beef",
      "bread",
      "cooked_porkchop",
      "cooked_chicken",
      "cooked_mutton",
      "cooked_cod",
      "cooked_salmon",
      "cooked_rabbit",
      "baked_potato",
      "carrot",
      "apple",
      "melon_slice",
      "cookie",
      "pumpkin_pie",
      "dried_kelp",
      "beetroot",
      "sweet_berries",
      "glow_berries",
      "golden_carrot",
      "chorus_fruit"
   };
   private static final int[] FOODS_W = new int[]{24, 20, 14, 14, 8, 8, 8, 5, 10, 6, 6, 6, 5, 5, 6, 4, 5, 3, 6, 2};
   private static final class_1792[] STEWS = new class_1792[]{class_1802.field_8208, class_1802.field_8308, class_1802.field_8515, class_1802.field_8766};
   private static final String[] STEW_NAMES = new String[]{"mushroom_stew", "rabbit_stew", "beetroot_soup", "suspicious_stew"};
   private static final int P_ARMOR_SLOT = 80;
   private static final int P_SWORD = 72;
   private static final int P_AXE = 18;
   private static final int P_PICK = 18;
   private static final int P_SHOVEL = 14;
   private static final int P_MACE = 4;
   private static final int P_TRIDENT = 5;
   private static final int P_BOW = 12;
   private static final int P_XBOW = 10;
   private static final int P_FOOD = 88;
   private static final int P_GAPPLE = 24;
   private static final int P_EGAP = 4;
   private static final int P_PEARLS = 20;
   private static final int P_WEBS = 14;
   private static final int P_WATER = 12;
   private static final int P_BUCKET = 10;
   private static final int P_CRYSTAL = 7;
   private static final int P_ANCHOR = 4;
   private static final int P_WIND = 8;
   private static final int P_ELYTRA = 4;
   private static final int P_CART = 5;
   private static final int P_BLOCKS = 22;
   private static final int P_TOTEM2 = 4;
   private static final int P_SNOW = 6;

   private RandomGearGenerator() {
   }

   public static String[] foodNames() {
      String[] all = new String[FOOD_NAMES.length + STEW_NAMES.length];
      System.arraycopy(FOOD_NAMES, 0, all, 0, FOOD_NAMES.length);
      System.arraycopy(STEW_NAMES, 0, all, FOOD_NAMES.length, STEW_NAMES.length);
      return all;
   }

   public static void apply(class_3222 who) {
      apply(who, RNG);
   }

   public static void apply(class_3222 who, Random rng) {
      RandomGearConfig cfg = configFor(who);
      class_1661 inv = who.method_31548();
      inv.method_5448();
      class_7226<class_1887> ench = who.method_51469().method_30349().method_30530(class_7924.field_41265);
      boolean doEnch = cfg.allow("allowenchants");
      boolean[] tierOk = new boolean[5];
      int[] tw = (int[])TIER_W.clone();
      int tierSum = 0;

      for (int i = 0; i < 5; i++) {
         tierOk[i] = cfg.allow(TIER_KEY[i]);
         if (!tierOk[i]) {
            tw[i] = 0;
         } else {
            tierSum += tw[i];
         }
      }

      boolean anyTier = tierSum > 0;
      int tier = anyTier ? weighted(rng, tw) : 0;
      if (anyTier) {
         class_1304[] slots = new class_1304[]{class_1304.field_6169, class_1304.field_6174, class_1304.field_6172, class_1304.field_6166};

         for (int s = 0; s < 4; s++) {
            if (chance(rng, 80)) {
               int at = driftDown(tier, rng, 18, tierOk);
               class_1799 piece = new class_1799(ARMOR_T[at][s]);
               if (doEnch) {
                  enchantArmor(ench, piece, rng, tier, s == 3);
               }

               who.method_5673(slots[s], piece);
            }
         }
      }

      List<class_1799> hotbar = new ArrayList<>();
      List<class_1799> storage = new ArrayList<>();
      if (anyTier) {
         if (chance(rng, 72)) {
            hotbar.add(weapon(ench, SWORD_T[driftDown(tier, rng, 20, tierOk)], rng, tier, doEnch));
         }

         if (chance(rng, 18)) {
            hotbar.add(weapon(ench, AXE_T[driftDown(tier, rng, 20, tierOk)], rng, tier, doEnch));
         }

         if (cfg.allow("allowtools") && chance(rng, 18)) {
            hotbar.add(tool(ench, PICK_T[driftDown(tier, rng, 25, tierOk)], rng, tier, doEnch));
         }

         if (cfg.allow("allowtools") && chance(rng, 14)) {
            hotbar.add(tool(ench, SHOVEL_T[driftDown(tier, rng, 25, tierOk)], rng, tier, doEnch));
         }
      }

      boolean ranged = false;
      if (cfg.allow("allowmace") && chance(rng, 4)) {
         hotbar.add(new class_1799(class_1802.field_49814));
      }

      if (cfg.allow("allowtrident") && chance(rng, 5)) {
         hotbar.add(new class_1799(class_1802.field_8547));
      }

      if (cfg.allow("allowbow") && chance(rng, 12)) {
         hotbar.add(bow(ench, class_1802.field_8102, rng, tier, doEnch));
         ranged = true;
      }

      if (cfg.allow("allowcrossbow") && chance(rng, 10)) {
         hotbar.add(crossbow(ench, class_1802.field_8399, rng, tier, doEnch));
         ranged = true;
      }

      if (ranged && cfg.allow("allowarrows")) {
         hotbar.add(new class_1799(class_1802.field_8107, 8 + rng.nextInt(24)));
      }

      class_1799 offhand = class_1799.field_8037;
      switch (weighted(rng, OFFHAND_W)) {
         case 1:
            if (cfg.allow("allowshields")) {
               offhand = new class_1799(class_1802.field_8255);
            }
            break;
         case 2:
            if (cfg.allow("allowtotems")) {
               offhand = new class_1799(class_1802.field_8288);
            }
      }

      if (chance(rng, 88)) {
         class_1799 f = food(rng, cfg);
         if (!f.method_7960()) {
            hotbar.add(f);
         }
      }

      if (cfg.allow("allowgapples") && chance(rng, 24)) {
         hotbar.add(new class_1799(class_1802.field_8463, 1 + rng.nextInt(4)));
      }

      if (cfg.allow("allowegaps") && chance(rng, 4)) {
         hotbar.add(new class_1799(class_1802.field_8367, 1 + rng.nextInt(2)));
      }

      if (cfg.allow("allowpearls") && chance(rng, 20)) {
         hotbar.add(new class_1799(class_1802.field_8634, 1 + rng.nextInt(8)));
      }

      if (cfg.allow("allowwebs") && chance(rng, 14)) {
         hotbar.add(new class_1799(class_1802.field_8786, 4 + rng.nextInt(5)));
      }

      if (cfg.allow("allowbuckets") && chance(rng, 12)) {
         hotbar.add(new class_1799(class_1802.field_8705));
      }

      if (cfg.allow("allowbuckets") && chance(rng, 10)) {
         hotbar.add(new class_1799(class_1802.field_8550));
      }

      if (cfg.allow("allowcrystals") && chance(rng, 7)) {
         hotbar.add(new class_1799(class_1802.field_8301, 8 + rng.nextInt(16)));
         storage.add(new class_1799(class_1802.field_8281, 16 + rng.nextInt(16)));
      }

      if (cfg.allow("allowanchors") && chance(rng, 4)) {
         hotbar.add(new class_1799(class_1802.field_23141, 2 + rng.nextInt(5)));
         storage.add(new class_1799(class_1802.field_8801, 16 + rng.nextInt(16)));
      }

      if (cfg.allow("allowwindcharges") && chance(rng, 8)) {
         hotbar.add(new class_1799(class_1802.field_49098, 16 + rng.nextInt(32)));
      }

      if (cfg.allow("allowelytra") && chance(rng, 4)) {
         storage.add(new class_1799(class_1802.field_8833));
         hotbar.add(new class_1799(class_1802.field_8639, 16 + rng.nextInt(32)));
      }

      if (cfg.allow("allowcarts") && chance(rng, 5)) {
         hotbar.add(new class_1799(class_1802.field_8129, 16 + rng.nextInt(32)));
         addMany(storage, class_1802.field_8069, 3 + rng.nextInt(4));
         hotbar.add(new class_1799(class_1802.field_8884));
      }

      if (cfg.allow("allowblocks") && chance(rng, 22)) {
         storage.add(new class_1799(class_1802.field_20412, 16 + rng.nextInt(48)));
      }

      if (cfg.allow("allowtotems") && chance(rng, 4)) {
         storage.add(new class_1799(class_1802.field_8288));
      }

      if (cfg.allow("allowsnowballs") && chance(rng, 6)) {
         hotbar.add(new class_1799(class_1802.field_8543, 8 + rng.nextInt(8)));
      }

      int hi = 0;

      for (class_1799 sx : hotbar) {
         if (sx != null && !sx.method_7960()) {
            if (hi < 9) {
               inv.method_5447(hi++, sx);
            } else {
               storage.add(sx);
            }
         }
      }

      int si = 9;

      for (class_1799 sxx : storage) {
         if (sxx != null && !sxx.method_7960()) {
            if (si > 35) {
               break;
            }

            inv.method_5447(si++, sxx);
         }
      }

      if (!offhand.method_7960()) {
         who.method_5673(class_1304.field_6171, offhand);
      }
   }

   public static List<class_1799> rollFfaChestContents(class_7874 regs, RandomGearConfig cfg, Random rng) {
      class_7226<class_1887> ench = regs.method_46762(class_7924.field_41265);
      boolean doEnch = cfg.allow("allowenchants");
      boolean[] tierOk = new boolean[5];
      int[] tw = (int[])TIER_W.clone();
      int tierSum = 0;

      for (int i = 0; i < 5; i++) {
         tierOk[i] = cfg.allow(TIER_KEY[i]);
         if (!tierOk[i]) {
            tw[i] = 0;
         } else {
            tierSum += tw[i];
         }
      }

      boolean anyTier = tierSum > 0;
      int tier = anyTier ? weighted(rng, tw) : 0;
      List<class_1799> out = new ArrayList<>();
      if (anyTier) {
         int pieces = chance(rng, 70) ? (chance(rng, 25) ? 2 : 1) : 0;
         class_1304[] var10000 = new class_1304[]{class_1304.field_6169, class_1304.field_6174, class_1304.field_6172, class_1304.field_6166};
         List<Integer> order = new ArrayList<>(List.of(0, 1, 2, 3));
         Collections.shuffle(order, rng);

         for (int k = 0; k < pieces; k++) {
            int s = order.get(k);
            int at = driftDown(tier, rng, 18, tierOk);
            class_1799 piece = new class_1799(ARMOR_T[at][s]);
            if (doEnch) {
               enchantArmor(ench, piece, rng, tier, s == 3);
            }

            out.add(piece);
         }

         if (chance(rng, 65)) {
            class_1792[] pool = chance(rng, 70) ? SWORD_T : AXE_T;
            out.add(weapon(ench, pool[driftDown(tier, rng, 20, tierOk)], rng, tier, doEnch));
         }
      }

      if (cfg.allow("allowgapples") && chance(rng, 60)) {
         out.add(new class_1799(class_1802.field_8463, 2 + rng.nextInt(3)));
      }

      if (cfg.allow("allowegaps") && chance(rng, 8)) {
         out.add(new class_1799(class_1802.field_8367, 1));
      }

      if (chance(rng, 35)) {
         boolean preferBow = chance(rng, 55);
         boolean gotRanged = true;
         if (preferBow && cfg.allow("allowbow")) {
            out.add(bow(ench, class_1802.field_8102, rng, tier, doEnch));
         } else if (cfg.allow("allowcrossbow")) {
            out.add(crossbow(ench, class_1802.field_8399, rng, tier, doEnch));
         } else if (cfg.allow("allowbow")) {
            out.add(bow(ench, class_1802.field_8102, rng, tier, doEnch));
         } else {
            gotRanged = false;
         }

         if (gotRanged && cfg.allow("allowarrows")) {
            out.add(new class_1799(class_1802.field_8107, 8 + rng.nextInt(16)));
         }
      }

      if (cfg.allow("allowblocks") && chance(rng, 55)) {
         out.add(new class_1799(class_1802.field_20412, 16 + rng.nextInt(48)));
      }

      if (chance(rng, 70)) {
         class_1799 f = food(rng, cfg);
         if (!f.method_7960()) {
            out.add(f);
         }
      }

      if (cfg.foodAllowed("cooked_beef") && chance(rng, 40)) {
         out.add(new class_1799(class_1802.field_8176, 3 + rng.nextInt(6)));
      }

      if (cfg.allow("allowpearls") && chance(rng, 25)) {
         out.add(new class_1799(class_1802.field_8634, 1 + rng.nextInt(4)));
      }

      if (cfg.allow("allowwebs") && chance(rng, 18)) {
         out.add(new class_1799(class_1802.field_8786, 3 + rng.nextInt(4)));
      }

      if (cfg.allow("allowtotems") && chance(rng, 12)) {
         out.add(new class_1799(class_1802.field_8288));
      }

      if (cfg.allow("allowbuckets") && chance(rng, 15)) {
         out.add(new class_1799(class_1802.field_8705));
      }

      if (cfg.allow("allowwindcharges") && chance(rng, 12)) {
         out.add(new class_1799(class_1802.field_49098, 4 + rng.nextInt(8)));
      }

      return out;
   }

   public static class_1799 makeLootChestItem() {
      class_1799 chest = new class_1799(class_1802.field_8106);
      chest.method_57379(class_9334.field_49641, true);
      chest.method_57379(class_9334.field_49631, VexText.literal("§dRandom Loot Chest"));
      class_9279.method_57452(class_9334.field_49628, chest, tag -> tag.method_10556("VexBotLootChest", true));
      return chest;
   }

   public static void populateFfaChest(class_1263 container, class_7874 regs, RandomGearConfig cfg, Random rng) {
      List<class_1799> loot = rollFfaChestContents(regs, cfg, rng);
      int size = container.method_5439();
      List<Integer> slots = new ArrayList<>();

      for (int i = 0; i < size; i++) {
         slots.add(i);
      }

      Collections.shuffle(slots, rng);
      int si = 0;

      for (class_1799 st : loot) {
         if (st != null && !st.method_7960() && si < slots.size()) {
            container.method_5447(slots.get(si++), st);
         }
      }

      container.method_5431();
   }

   private static RandomGearConfig configFor(class_3222 who) {
      String name = who.method_5477().getString();
      TeamManager.BotTeam t = TeamManager.getTeamForBot(name);
      if (t == null) {
         t = TeamManager.getTeamForMember(name);
      }

      return t != null ? t.randomGearConfig.layeredOn(vexbot.BotSettings.randomGearConfig) : vexbot.BotSettings.randomGearConfig;
   }

   private static int rollQuality(Random rng, int tier) {
      int good = 14 + tier * 4;
      int r = rng.nextInt(100);
      if (r < good) {
         return 2;
      } else {
         return r < good + 40 ? 1 : 0;
      }
   }

   private static class_1799 weapon(class_7226<class_1887> ench, class_1792 item, Random rng, int tier, boolean doEnch) {
      class_1799 s = new class_1799(item);
      int q = doEnch ? rollQuality(rng, tier) : 0;
      if (q > 0) {
         boolean good = q == 2;
         ench(ench, s, class_1893.field_9118, good ? 3 + rng.nextInt(3) : 1 + rng.nextInt(2));
         if (chance(rng, good ? 75 : 40)) {
            ench(ench, s, class_1893.field_9119, good ? 3 : 1 + rng.nextInt(2));
         }

         if (good && chance(rng, 45)) {
            ench(ench, s, class_1893.field_9124, 1 + rng.nextInt(2));
         }

         if (chance(rng, 25)) {
            ench(ench, s, class_1893.field_9121, good ? 2 : 1);
         }
      }

      return s;
   }

   private static class_1799 tool(class_7226<class_1887> ench, class_1792 item, Random rng, int tier, boolean doEnch) {
      class_1799 s = new class_1799(item);
      int q = doEnch ? rollQuality(rng, tier) : 0;
      if (q > 0) {
         boolean good = q == 2;
         ench(ench, s, class_1893.field_9131, good ? 4 + rng.nextInt(2) : 1 + rng.nextInt(3));
         if (chance(rng, good ? 70 : 35)) {
            ench(ench, s, class_1893.field_9119, good ? 3 : 1 + rng.nextInt(2));
         }
      }

      return s;
   }

   private static class_1799 bow(class_7226<class_1887> ench, class_1792 item, Random rng, int tier, boolean doEnch) {
      class_1799 s = new class_1799(item);
      int q = doEnch ? rollQuality(rng, tier) : 0;
      if (q > 0) {
         boolean good = q == 2;
         ench(ench, s, class_1893.field_9103, good ? 3 + rng.nextInt(3) : 1 + rng.nextInt(2));
         if (good && chance(rng, 30)) {
            ench(ench, s, class_1893.field_9126, 1);
         }

         if (chance(rng, 20)) {
            ench(ench, s, class_1893.field_9116, good ? 2 : 1);
         }

         if (chance(rng, good ? 60 : 30)) {
            ench(ench, s, class_1893.field_9119, good ? 3 : 1 + rng.nextInt(2));
         }
      }

      return s;
   }

   private static class_1799 crossbow(class_7226<class_1887> ench, class_1792 item, Random rng, int tier, boolean doEnch) {
      class_1799 s = new class_1799(item);
      int q = doEnch ? rollQuality(rng, tier) : 0;
      if (q > 0) {
         boolean good = q == 2;
         ench(ench, s, class_1893.field_9098, good ? 2 + rng.nextInt(2) : 1);
         if (chance(rng, 50)) {
            ench(ench, s, class_1893.field_9108, 1);
         } else if (chance(rng, good ? 60 : 35)) {
            ench(ench, s, class_1893.field_9132, good ? 2 + rng.nextInt(3) : 1);
         }

         if (chance(rng, good ? 60 : 30)) {
            ench(ench, s, class_1893.field_9119, good ? 3 : 1 + rng.nextInt(2));
         }
      }

      return s;
   }

   private static void enchantArmor(class_7226<class_1887> ench, class_1799 s, Random rng, int tier, boolean boots) {
      int q = rollQuality(rng, tier);
      if (q != 0) {
         boolean good = q == 2;
         ench(ench, s, class_1893.field_9111, good ? 3 + rng.nextInt(2) : 1 + rng.nextInt(2));
         if (chance(rng, good ? 70 : 35)) {
            ench(ench, s, class_1893.field_9119, good ? 3 : 1 + rng.nextInt(2));
         }

         if (boots && chance(rng, 50)) {
            ench(ench, s, class_1893.field_9129, good ? 3 + rng.nextInt(2) : 1 + rng.nextInt(2));
         }
      }
   }

   private static void ench(class_7226<class_1887> lookup, class_1799 stack, class_5321<class_1887> key, int level) {
      class_6880<class_1887> h = lookup.method_46747(key);
      if (((class_1887)h.comp_349()).method_8192(stack)) {
         stack.method_7978(h, level);
      }
   }

   private static int driftDown(int tier, Random rng, int downPct, boolean[] tierOk) {
      return tier > 0 && tierOk[tier - 1] && chance(rng, downPct) ? tier - 1 : tier;
   }

   private static boolean chance(Random rng, int percent) {
      return rng.nextInt(100) < percent;
   }

   private static void addMany(List<class_1799> list, class_1792 item, int n) {
      for (int k = 0; k < n; k++) {
         list.add(new class_1799(item));
      }
   }

   private static class_1799 food(Random rng, RandomGearConfig cfg) {
      if (chance(rng, 8)) {
         List<class_1792> stews = new ArrayList<>();

         for (int i = 0; i < STEWS.length; i++) {
            if (cfg.foodAllowed(STEW_NAMES[i])) {
               stews.add(STEWS[i]);
            }
         }

         if (!stews.isEmpty()) {
            return new class_1799((class_1935)stews.get(rng.nextInt(stews.size())));
         }
      }

      int sum = 0;

      for (int ix = 0; ix < FOODS.length; ix++) {
         if (cfg.foodAllowed(FOOD_NAMES[ix])) {
            sum += FOODS_W[ix];
         }
      }

      if (sum <= 0) {
         return class_1799.field_8037;
      } else {
         int r = rng.nextInt(sum);

         for (int ixx = 0; ixx < FOODS.length; ixx++) {
            if (cfg.foodAllowed(FOOD_NAMES[ixx])) {
               r -= FOODS_W[ixx];
               if (r < 0) {
                  return new class_1799(FOODS[ixx], 3 + rng.nextInt(13));
               }
            }
         }

         return class_1799.field_8037;
      }
   }

   private static int weighted(Random rng, int[] weights) {
      int sum = 0;

      for (int w : weights) {
         sum += w;
      }

      if (sum <= 0) {
         return 0;
      } else {
         int r = rng.nextInt(sum);

         for (int i = 0; i < weights.length; i++) {
            r -= weights[i];
            if (r < 0) {
               return i;
            }
         }

         return weights.length - 1;
      }
   }
}
