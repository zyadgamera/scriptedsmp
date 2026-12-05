package vexbot.fakeplayer.bot.pathing;

import net.minecraft.class_1937;
import net.minecraft.class_2246;
import net.minecraft.class_2258;
import net.minecraft.class_2338;
import net.minecraft.class_2680;
import net.minecraft.class_3610;
import net.minecraft.class_3612;

public final class MovementHelper {
   private MovementHelper() {
   }

   public static boolean isPassable(class_1937 level, int x, int y, int z, PathSettings settings) {
      class_2338 pos = new class_2338(x, y, z);
      class_2680 state = level.method_8320(pos);
      return !state.method_26220(level, pos).method_1110() ? false : settings.isNotAvoided(state.method_26204());
   }

   public static boolean canWalkOn(class_1937 level, int x, int y, int z, PathSettings settings) {
      class_2338 pos = new class_2338(x, y, z);
      class_2680 state = level.method_8320(pos);
      return state.method_26220(level, pos).method_1110() ? false : settings.isNotAvoided(state.method_26204());
   }

   public static boolean isWalkable(class_1937 level, int x, int y, int z, PathSettings settings) {
      if (!isPassable(level, x, y, z, settings)) {
         return false;
      } else {
         return !isPassable(level, x, y + 1, z, settings) ? false : canWalkOn(level, x, y - 1, z, settings);
      }
   }

   public static boolean isWater(class_1937 level, int x, int y, int z) {
      return isWater(level.method_8320(new class_2338(x, y, z)));
   }

   public static boolean isWater(class_2680 state) {
      class_3610 fluid = state.method_26227();
      return fluid.method_39360(class_3612.field_15910) || fluid.method_39360(class_3612.field_15909) || state.method_27852(class_2246.field_10422);
   }

   public static boolean isBubbleColumn(class_1937 level, int x, int y, int z) {
      return isBubbleColumn(level.method_8320(new class_2338(x, y, z)));
   }

   public static boolean isBubbleColumn(class_2680 state) {
      return state.method_27852(class_2246.field_10422);
   }

   public static boolean isBubbleColumnUp(class_1937 level, int x, int y, int z) {
      return isBubbleColumnUp(level.method_8320(new class_2338(x, y, z)));
   }

   public static boolean isBubbleColumnUp(class_2680 state) {
      return state.method_27852(class_2246.field_10422) && !(Boolean)state.method_11654(class_2258.field_10680);
   }

   public static boolean isBubbleColumnDown(class_1937 level, int x, int y, int z) {
      return isBubbleColumnDown(level.method_8320(new class_2338(x, y, z)));
   }

   public static boolean isBubbleColumnDown(class_2680 state) {
      return state.method_27852(class_2246.field_10422) && (Boolean)state.method_11654(class_2258.field_10680);
   }

   public static boolean canSwimThrough(class_1937 level, int x, int y, int z) {
      class_2338 pos = new class_2338(x, y, z);
      class_2680 state = level.method_8320(pos);
      return state.method_26220(level, pos).method_1110() && isWater(level, x, y, z);
   }

   public static int getBubbleColumnHeight(class_1937 level, int x, int y, int z, boolean goingUp) {
      int count = 0;
      int dy = goingUp ? 1 : -1;

      for (int cy = y; isBubbleColumn(level, x, cy, z); cy += dy) {
         count++;
      }

      return count;
   }
}
