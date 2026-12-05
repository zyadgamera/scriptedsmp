package vexbot.util;

import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3898.class_3208;
import vexbot.platform.Internals;

public final class ViewerRefresh {
   private ViewerRefresh() {
   }

   public static void respawnForViewers(class_3222 p) {
      class_3218 tracked = p.method_51469();
      if (tracked instanceof class_3218) {
         class_3208 trackedx = Internals.get().trackedEntity(tracked.method_14178().field_17254, p.method_5628());
         if (trackedx != null) {
            for (class_3222 viewer : tracked.method_8503().method_3760().method_14571()) {
               if (viewer != p) {
                  trackedx.method_18733(viewer);
                  trackedx.method_18736(viewer);
               }
            }
         }
      }
   }
}
