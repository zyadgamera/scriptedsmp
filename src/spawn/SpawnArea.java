package vexbot.spawn;

import java.util.Locale;
import java.util.Random;
import net.minecraft.class_1937;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_2960;
import net.minecraft.class_3218;
import net.minecraft.class_5321;
import net.minecraft.class_7924;
import net.minecraft.class_2338.class_2339;
import net.minecraft.server.MinecraftServer;

public final class SpawnArea {
   private static final Random RNG = new Random();
   private static final int PLACEMENT_TRIES = 24;

   private SpawnArea() {
   }

   public static boolean isSet() {
      return vexbot.BotSettings.spawnAreaDim != null && !vexbot.BotSettings.spawnAreaDim.isBlank();
   }

   public static void clear() {
      vexbot.BotSettings.spawnAreaDim = null;
   }

   public static void set(String dimensionId, class_243 a, class_243 b) {
      vexbot.BotSettings.spawnAreaDim = dimensionId;
      vexbot.BotSettings.spawnAreaX1 = Math.min(a.field_1352, b.field_1352);
      vexbot.BotSettings.spawnAreaY1 = Math.min(a.field_1351, b.field_1351);
      vexbot.BotSettings.spawnAreaZ1 = Math.min(a.field_1350, b.field_1350);
      vexbot.BotSettings.spawnAreaX2 = Math.max(a.field_1352, b.field_1352);
      vexbot.BotSettings.spawnAreaY2 = Math.max(a.field_1351, b.field_1351);
      vexbot.BotSettings.spawnAreaZ2 = Math.max(a.field_1350, b.field_1350);
   }

   public static String dimensionId() {
      return vexbot.BotSettings.spawnAreaDim;
   }

   public static String describe() {
      return !isSet()
         ? "not set"
         : String.format(
            Locale.ROOT,
            "%.0f %.0f %.0f to %.0f %.0f %.0f in %s",
            vexbot.BotSettings.spawnAreaX1,
            vexbot.BotSettings.spawnAreaY1,
            vexbot.BotSettings.spawnAreaZ1,
            vexbot.BotSettings.spawnAreaX2,
            vexbot.BotSettings.spawnAreaY2,
            vexbot.BotSettings.spawnAreaZ2,
            vexbot.BotSettings.spawnAreaDim
         );
   }

   public static class_3218 level(MinecraftServer server) {
      if (!isSet()) {
         return null;
      } else {
         class_2960 id = class_2960.method_12829(vexbot.BotSettings.spawnAreaDim);
         return id == null ? null : server.method_3847(class_5321.method_29179(class_7924.field_41223, id));
      }
   }

   public static class_243 randomSpot(MinecraftServer server) {
      class_3218 level = level(server);
      if (level == null) {
         return null;
      } else {
         int yTop = (int)Math.floor(vexbot.BotSettings.spawnAreaY2);
         int yBottom = (int)Math.floor(vexbot.BotSettings.spawnAreaY1);

         for (int attempt = 0; attempt < 24; attempt++) {
            double x = lerp(vexbot.BotSettings.spawnAreaX1, vexbot.BotSettings.spawnAreaX2, RNG.nextDouble());
            double z = lerp(vexbot.BotSettings.spawnAreaZ1, vexbot.BotSettings.spawnAreaZ2, RNG.nextDouble());
            class_2339 p = new class_2339();

            for (int y = yTop; y >= yBottom; y--) {
               p.method_10103((int)Math.floor(x), y, (int)Math.floor(z));
               if (standable(level, p)) {
                  return new class_243(Math.floor(x) + 0.5, y, Math.floor(z) + 0.5);
               }
            }
         }

         return new class_243(
            (vexbot.BotSettings.spawnAreaX1 + vexbot.BotSettings.spawnAreaX2) / 2.0,
            vexbot.BotSettings.spawnAreaY2,
            (vexbot.BotSettings.spawnAreaZ1 + vexbot.BotSettings.spawnAreaZ2) / 2.0
         );
      }
   }

   private static boolean standable(class_1937 level, class_2339 p) {
      int x = p.method_10263();
      int y = p.method_10264();
      int z = p.method_10260();
      if (!level.method_8320(p.method_10103(x, y, z)).method_26215()) {
         return false;
      } else if (!level.method_8320(p.method_10103(x, y + 1, z)).method_26215()) {
         return false;
      } else {
         class_2680 below = level.method_8320(p.method_10103(x, y - 1, z));
         p.method_10103(x, y, z);
         return !below.method_26215() && !below.method_51176();
      }
   }

   private static double lerp(double a, double b, double t) {
      return a + (b - a) * t;
   }
}
