package vexbot.gui;

import java.util.UUID;
import net.minecraft.class_1263;
import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1735;
import net.minecraft.class_1799;
import net.minecraft.class_2561;
import net.minecraft.class_3222;
import net.minecraft.class_3917;
import net.minecraft.server.MinecraftServer;
import vexbot.compat.VexMenuBase;
import vexbot.i18n.VexText;

public class EnderChestViewMenu extends VexMenuBase {
   private static final int ROWS = 3;
   private final UUID targetId;
   private final String targetName;
   private final MinecraftServer server;
   private final class_1263 ender;

   public EnderChestViewMenu(int containerId, class_1661 viewerInventory, class_3222 target) {
      super(class_3917.field_17326, containerId, viewerInventory);
      BukkitCompat.setMenuPlayer(this, viewerInventory);
      this.targetId = target.method_5667();
      this.targetName = target.method_7334().name();
      this.server = target.method_51469().method_8503();
      this.ender = target.method_7274();

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            this.method_7621(new class_1735(this.ender, col + row * 9, 8 + col * 18, 18 + row * 18));
         }
      }

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            this.method_7621(new class_1735(viewerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
         }
      }

      for (int col = 0; col < 9; col++) {
         this.method_7621(new class_1735(viewerInventory, col, 8 + col * 18, 142));
      }
   }

   public String targetName() {
      return this.targetName;
   }

   public boolean method_7597(class_1657 player) {
      if (this.server == null) {
         return false;
      } else {
         class_3222 t = this.server.method_3760().method_14602(this.targetId);
         return t != null && !t.method_31481() && t.method_7274() == this.ender;
      }
   }

   public class_1799 method_7601(class_1657 player, int index) {
      class_1735 slot = (class_1735)this.field_7761.get(index);
      if (slot != null && slot.method_7681()) {
         class_1799 stack = slot.method_7677();
         class_1799 copy = stack.method_7972();
         int chestEnd = 27;
         if (index < chestEnd) {
            if (!this.method_7616(stack, chestEnd, this.field_7761.size(), true)) {
               return class_1799.field_8037;
            }
         } else if (!this.method_7616(stack, 0, chestEnd, false)) {
            return class_1799.field_8037;
         }

         if (stack.method_7960()) {
            slot.method_7673(class_1799.field_8037);
         } else {
            slot.method_7668();
         }

         return copy;
      } else {
         return class_1799.field_8037;
      }
   }

   public static class_2561 title(String name) {
      return VexText.literal("Ender chest: " + name);
   }
}
