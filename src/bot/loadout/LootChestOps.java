package vexbot.bot.loadout;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.class_1263;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2586;
import net.minecraft.class_2680;
import net.minecraft.class_2818;
import net.minecraft.class_3218;
import net.minecraft.class_4076;

public final class LootChestOps {
   public static final int MAX_RADIUS = 128;

   private LootChestOps() {
   }

   public static int replaceNearby(class_3218 level, class_2338 centre, int radius) {
      int r = Math.max(1, Math.min(128, radius));
      Random rng = new Random();
      List<class_2338> found = new ArrayList<>();
      int minCx = class_4076.method_18675(centre.method_10263() - r);
      int maxCx = class_4076.method_18675(centre.method_10263() + r);
      int minCz = class_4076.method_18675(centre.method_10260() - r);
      int maxCz = class_4076.method_18675(centre.method_10260() + r);

      for (int cx = minCx; cx <= maxCx; cx++) {
         for (int cz = minCz; cz <= maxCz; cz++) {
            class_2818 chunk = level.method_14178().method_21730(cx, cz);
            if (chunk != null) {
               for (class_2586 be : chunk.method_12214().values()) {
                  class_2338 p = be.method_11016();
                  if (Math.abs(p.method_10263() - centre.method_10263()) <= r
                     && Math.abs(p.method_10264() - centre.method_10264()) <= r
                     && Math.abs(p.method_10260() - centre.method_10260()) <= r) {
                     class_2680 st = be.method_11010();
                     if (st.method_27852(class_2246.field_10034) || st.method_27852(class_2246.field_10380)) {
                        found.add(p.method_10062());
                     }
                  }
               }
            }
         }
      }

      int done = 0;

      for (class_2338 p : found) {
         if (level.method_8321(p) instanceof class_1263 c) {
            c.method_5448();
            RandomGearGenerator.populateFfaChest(c, level.method_30349(), vexbot.BotSettings.randomChestLootConfig, rng);
            c.method_5431();
            done++;
         }
      }

      return done;
   }
}
