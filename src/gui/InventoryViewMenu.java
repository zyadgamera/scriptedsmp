package vexbot.gui;

import java.util.UUID;
import net.minecraft.class_1277;
import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1735;
import net.minecraft.class_1767;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_3222;
import net.minecraft.class_3917;
import net.minecraft.server.MinecraftServer;
import vexbot.compat.McCompat;
import vexbot.compat.VexMenu;
import vexbot.util.EquipmentSync;

public class InventoryViewMenu extends VexMenu {
   private static final int ROWS = 6;
   private static final int GUI_LABEL = 36;
   private static final int GUI_HELMET = 37;
   private static final int GUI_CHEST = 38;
   private static final int GUI_LEGS = 39;
   private static final int GUI_BOOTS = 40;
   private static final int GUI_SEP = 41;
   private static final int GUI_OFFHAND = 42;
   private final class_1277 decor = new class_1277(54);
   private final MinecraftServer server;
   private final UUID targetId;

   private static boolean isDecor(int guiSlot) {
      return guiSlot == 36 || guiSlot == 41 || guiSlot == 43 || guiSlot == 44 || guiSlot >= 45 && guiSlot < 54;
   }

   private static int invIndex(int guiSlot) {
      if (guiSlot >= 0 && guiSlot < 27) {
         return 9 + guiSlot;
      } else if (guiSlot >= 27 && guiSlot < 36) {
         return guiSlot - 27;
      } else {
         return switch (guiSlot) {
            case 37 -> 39;
            case 38 -> 38;
            case 39 -> 37;
            case 40 -> 36;
            default -> -1;
            case 42 -> 40;
         };
      }
   }

   public InventoryViewMenu(int containerId, class_1661 viewerInventory, MinecraftServer server, class_3222 target) {
      super(class_3917.field_17327, containerId, viewerInventory);
      BukkitCompat.setMenuPlayer(this, viewerInventory);
      this.server = server;
      this.targetId = target.method_5667();
      this.buildStaticDecor(target);
      class_1661 targetInv = target.method_31548();

      for (int row = 0; row < 6; row++) {
         for (int col = 0; col < 9; col++) {
            int gui = col + row * 9;
            int x = 8 + col * 18;
            int y = 18 + row * 18;
            int idx = invIndex(gui);
            this.method_7621((class_1735)(idx < 0 ? new KitListMenu.LockedSlot(this.decor, gui, x, y) : new class_1735(targetInv, idx, x, y)));
         }
      }

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            this.method_7621(new class_1735(viewerInventory, col + row * 9 + 9, 8 + col * 18, 103 + row * 18));
         }
      }

      for (int col = 0; col < 9; col++) {
         this.method_7621(new class_1735(viewerInventory, col, 8 + col * 18, 161));
      }
   }

   private void buildStaticDecor(class_3222 target) {
      class_1799 fill = KitListMenu.makeItem(McCompat.pane(class_1767.field_7944), " ");
      String tag = McCompat.tags(target).contains("vexbot") ? " §7(VexBot)" : "";
      this.decor
         .method_5447(
            36,
            KitListMenu.makeItem(
               class_1802.field_8575,
               "§f" + target.method_5477().getString() + tag,
               "§7Live inventory — §aeditable",
               "§7Drop items in or take them out;",
               "§7the bot has them straight away."
            )
         );
      this.decor.method_5447(41, fill.method_7972());
      this.decor.method_5447(43, fill.method_7972());
      this.decor.method_5447(44, fill.method_7972());

      for (int i = 45; i < 54; i++) {
         this.decor.method_5447(i, fill.method_7972());
      }
   }

   private class_3222 target() {
      return this.server.method_3760().method_14602(this.targetId);
   }

   @Override
   protected void vexClicked(int slotId, int button, boolean quickMove, class_1657 player) {
      if (slotId < 0 || slotId >= 54 || !isDecor(slotId)) {
         this.vanillaClick(slotId, button, player);
         this.syncEquipment();
      }
   }

   private void syncEquipment() {
      class_3222 t = this.target();
      if (t != null) {
         EquipmentSync.syncNow(t);
      }
   }

   public class_1799 method_7601(class_1657 player, int index) {
      class_1735 slot = (class_1735)this.field_7761.get(index);
      if (slot == null || !slot.method_7681()) {
         return class_1799.field_8037;
      } else if (index >= 0 && index < 54 && isDecor(index)) {
         return class_1799.field_8037;
      } else {
         class_1799 stack = slot.method_7677();
         class_1799 copy = stack.method_7972();
         int botEnd = 54;
         if (index < botEnd) {
            if (!this.method_7616(stack, botEnd, this.field_7761.size(), true)) {
               return class_1799.field_8037;
            }
         } else if (!this.method_7616(stack, 0, 36, false)) {
            return class_1799.field_8037;
         }

         if (stack.method_7960()) {
            slot.method_7673(class_1799.field_8037);
         } else {
            slot.method_7668();
         }

         this.syncEquipment();
         return copy;
      }
   }

   public boolean method_7597(class_1657 player) {
      class_3222 target = this.target();
      return target != null && target.method_5805();
   }
}
