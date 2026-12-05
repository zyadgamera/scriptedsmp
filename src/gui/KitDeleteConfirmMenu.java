package vexbot.gui;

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
import vexbot.i18n.VexText;
import vexbot.kit.KitManager;

public class KitDeleteConfirmMenu extends VexMenu {
   private static final int SLOT_LEFT = 11;
   private static final int SLOT_CENTER = 13;
   private static final int SLOT_RIGHT = 15;
   private final class_1277 container = new class_1277(27);
   private final MinecraftServer server;
   private final String kitName;
   private boolean finalStep = false;

   public KitDeleteConfirmMenu(int containerId, class_1661 playerInventory, MinecraftServer server, String kitName) {
      super(class_3917.field_17326, containerId, playerInventory);
      BukkitCompat.setMenuPlayer(this, playerInventory);
      this.server = server;
      this.kitName = kitName;
      this.refresh();

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            this.method_7621(new KitListMenu.LockedSlot(this.container, col + row * 9, 8 + col * 18, 18 + row * 18));
         }
      }

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            this.method_7621(new class_1735(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
         }
      }

      for (int col = 0; col < 9; col++) {
         this.method_7621(new class_1735(playerInventory, col, 8 + col * 18, 142));
      }
   }

   private void refresh() {
      class_1799 filler = KitListMenu.makeItem(McCompat.pane(class_1767.field_7944), " ");

      for (int i = 0; i < 27; i++) {
         this.container.method_5447(i, filler.method_7972());
      }

      if (!this.finalStep) {
         this.container
            .method_5447(
               13,
               KitListMenu.makeItem(
                  class_1802.field_8106, "§e§l" + this.kitName, "§7Contains §f" + KitManager.countItems(this.server, this.kitName) + "§7 item(s)"
               )
            );
         this.container.method_5447(11, KitListMenu.makeItem(McCompat.pane(class_1767.field_7961), "§aCancel", "§7Keep this kit."));
         this.container
            .method_5447(
               15,
               KitListMenu.makeItem(McCompat.pane(class_1767.field_7964), "§cDelete", "§7Are you sure you want to", "§7delete kit §e" + this.kitName + "§7?")
            );
      } else {
         this.container.method_5447(13, KitListMenu.makeItem(class_1802.field_8077, "§c§l⚠ Cannot be undone!", "§4Deleting: §e" + this.kitName));
         this.container.method_5447(15, KitListMenu.makeItem(McCompat.pane(class_1767.field_7961), "§aNo, go back", "§7Kit will not be deleted."));
         this.container.method_5447(11, KitListMenu.makeItem(McCompat.pane(class_1767.field_7964), "§c§lYes, delete forever!", "§4This cannot be undone!"));
      }
   }

   @Override
   protected void vexClicked(int slotId, int button, boolean quickMove, class_1657 player) {
      if (!this.finalStep) {
         if (slotId == 15) {
            this.finalStep = true;
            this.refresh();
            this.method_34252();
         } else if (slotId == 11) {
            player.method_7346();
         }
      } else if (slotId == 11) {
         KitManager.delete(this.server, this.kitName);
         player.method_7346();
         if (player instanceof class_3222 sp) {
            sp.method_64398(VexText.literal(sp, "§a[VexBot] Kit '§e" + this.kitName + "§a' has been deleted."));
         }
      } else if (slotId == 15) {
         player.method_7346();
      }

      this.vanillaClick(slotId, button, player);
   }

   public boolean method_7597(class_1657 player) {
      return true;
   }

   public class_1799 method_7601(class_1657 player, int index) {
      return class_1799.field_8037;
   }
}
