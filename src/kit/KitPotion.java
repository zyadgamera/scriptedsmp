package vexbot.kit;

import java.util.List;
import java.util.Optional;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1844;
import net.minecraft.class_2487;
import net.minecraft.class_2583;
import net.minecraft.class_9279;
import net.minecraft.class_9290;
import net.minecraft.class_9334;
import vexbot.i18n.VexText;

public final class KitPotion {
   private static final String TAG_KEY = "vexbot_kit";
   private static final int COLOR = 10170623;

   private KitPotion() {
   }

   public static class_1799 create(String kitName) {
      class_1799 stack = new class_1799(class_1802.field_8436);
      stack.method_57379(class_9334.field_49651, new class_1844(Optional.empty(), Optional.of(10170623), List.of(), Optional.empty()));
      stack.method_57379(class_9334.field_49641, true);
      stack.method_57379(class_9334.field_49631, VexText.literal("§5" + kitName + " Kit").method_10862(class_2583.field_24360.method_10978(false)));
      stack.method_57379(
         class_9334.field_49632,
         new class_9290(
            List.of(
               VexText.literal("§7Right-click to instantly restock").method_10862(class_2583.field_24360.method_10978(false)),
               VexText.literal("§7your inventory with the §e" + kitName + " §7kit.").method_10862(class_2583.field_24360.method_10978(false)),
               VexText.literal("§8[VexBot Kit Potion]").method_10862(class_2583.field_24360.method_10978(false))
            )
         )
      );
      class_2487 tag = new class_2487();
      tag.method_10582("vexbot_kit", kitName);
      stack.method_57379(class_9334.field_49628, class_9279.method_57456(tag));
      return stack;
   }

   public static String getKitName(class_1799 stack) {
      if (!stack.method_7960() && stack.method_31574(class_1802.field_8436)) {
         class_9279 data = (class_9279)stack.method_58694(class_9334.field_49628);
         if (data == null) {
            return null;
         } else {
            String name = data.method_57461().method_10558("vexbot_kit").orElse("");
            return name.isEmpty() ? null : name;
         }
      } else {
         return null;
      }
   }
}
