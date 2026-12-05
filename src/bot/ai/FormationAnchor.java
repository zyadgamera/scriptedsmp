package vexbot.bot.ai;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.class_1309;
import net.minecraft.class_243;

public final class FormationAnchor {
   private static final double MOVING_SPEED_SQR = 0.0025;
   private static final double RE_ANCHOR_DIST_SQR = 64.0;
   private static final long STALE_AFTER_TICKS = 40L;
   private static final Map<UUID, FormationAnchor.Anchor> ANCHORS = new ConcurrentHashMap<>();

   private FormationAnchor() {
   }

   public static FormationAnchor.Anchored of(class_1309 leader, long gameTime) {
      UUID key = leader.method_5667();
      FormationAnchor.Anchor prev = ANCHORS.get(key);
      boolean moving = leader.method_60478().method_37268() > 0.0025;
      boolean jumped = prev != null && prev.pos.method_1025(leader.method_73189()) > 64.0;
      boolean stale = prev != null && gameTime - prev.lastSeen > 40L;
      if (prev != null && !moving && !jumped && !stale) {
         ANCHORS.put(key, new FormationAnchor.Anchor(prev.pos, prev.yaw, gameTime));
         return new FormationAnchor.Anchored(prev.pos, prev.yaw, false);
      } else {
         FormationAnchor.Anchor now = new FormationAnchor.Anchor(leader.method_73189(), leader.field_6283, gameTime);
         ANCHORS.put(key, now);
         return new FormationAnchor.Anchored(now.pos, now.yaw, true);
      }
   }

   public static void forget(UUID leaderId) {
      if (leaderId != null) {
         ANCHORS.remove(leaderId);
      }
   }

   private record Anchor(class_243 pos, float yaw, long lastSeen) {
   }

   public record Anchored(class_243 pos, float yaw, boolean moving) {
   }
}
