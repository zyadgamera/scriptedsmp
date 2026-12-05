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
import net.minecraft.class_747;
import net.minecraft.server.MinecraftServer;
import vexbot.compat.McCompat;
import vexbot.compat.VexMenu;
import vexbot.i18n.VexText;
import vexbot.kit.KitManager;

public class KitPreviewMenu extends VexMenu {
   private static final int ROWS = 6;
   private static final int SLOT_BACK = 49;
   private static final int GUI_LABEL = 36;
   private static final int GUI_HELMET = 37;
   private static final int GUI_CHEST = 38;
   private static final int GUI_LEGS = 39;
   private static final int GUI_BOOTS = 40;
   private static final int GUI_SEP = 41;
   private static final int GUI_OFFHAND = 42;
   private final class_1277 container = new class_1277(54);
   private final MinecraftServer server;
   private final String kitName;
   private final int returnPage;

   public KitPreviewMenu(int containerId, class_1661 playerInventory, MinecraftServer server, String kitName, int returnPage) {
      super(class_3917.field_17327, containerId, playerInventory);
      BukkitCompat.setMenuPlayer(this, playerInventory);
      this.server = server;
      this.kitName = kitName;
      this.returnPage = returnPage;
      this.buildPreview();

      for (int row = 0; row < 6; row++) {
         for (int col = 0; col < 9; col++) {
            this.method_7621(new KitListMenu.LockedSlot(this.container, col + row * 9, 8 + col * 18, 18 + row * 18));
         }
      }

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            this.method_7621(new class_1735(playerInventory, col + row * 9 + 9, 8 + col * 18, 103 + row * 18));
         }
      }

      for (int col = 0; col < 9; col++) {
         this.method_7621(new class_1735(playerInventory, col, 8 + col * 18, 161));
      }
   }

   private void buildPreview() {
      class_1799[] kit = KitManager.load(this.server, this.kitName);
      class_1799 fill = KitListMenu.makeItem(McCompat.pane(class_1767.field_7944), " ");
      if (kit == null) {
         for (int i = 0; i < 54; i++) {
            this.container.method_5447(i, fill.method_7972());
         }

         this.container.method_5447(49, makeBack());
      } else {
         for (int i = 0; i < 27; i++) {
            this.container.method_5447(i, kit[9 + i].method_7972());
         }

         for (int i = 0; i < 9; i++) {
            this.container.method_5447(27 + i, kit[i].method_7972());
         }

         this.container.method_5447(36, KitListMenu.makeItem(McCompat.pane(class_1767.field_7944), "§7Armor & Offhand"));
         this.container
            .method_5447(37, kit[39].method_7960() ? KitListMenu.makeItem(McCompat.pane(class_1767.field_7944), "§8(no helmet)") : kit[39].method_7972());
         this.container
            .method_5447(38, kit[38].method_7960() ? KitListMenu.makeItem(McCompat.pane(class_1767.field_7944), "§8(no chestplate)") : kit[38].method_7972());
         this.container
            .method_5447(39, kit[37].method_7960() ? KitListMenu.makeItem(McCompat.pane(class_1767.field_7944), "§8(no leggings)") : kit[37].method_7972());
         this.container
            .method_5447(40, kit[36].method_7960() ? KitListMenu.makeItem(McCompat.pane(class_1767.field_7944), "§8(no boots)") : kit[36].method_7972());
         this.container.method_5447(41, fill.method_7972());
         this.container
            .method_5447(42, kit[40].method_7960() ? KitListMenu.makeItem(McCompat.pane(class_1767.field_7944), "§8(no offhand)") : kit[40].method_7972());
         this.container.method_5447(43, fill.method_7972());
         this.container.method_5447(44, fill.method_7972());

         for (int i = 45; i < 54; i++) {
            this.container.method_5447(i, fill.method_7972());
         }

         this.container.method_5447(49, makeBack());
      }
   }

   private static class_1799 makeBack() {
      return KitListMenu.makeItem(class_1802.field_8107, "§f« Back to Kits", "§7Return to the kit list.");
   }

   @Override
   protected void vexClicked(int slotId, int button, boolean quickMove, class_1657 player) {
      if (slotId == 49 && player instanceof class_3222 sp) {
         sp.method_17355(
            new class_747((id, inv, p) -> new KitListMenu(id, inv, this.server, KitListMenu.Mode.GIVE, this.returnPage), VexText.literal("Give a Kit"))
         );
      } else {
         this.vanillaClick(slotId, button, player);
      }
   }

   public boolean method_7597(class_1657 player) {
      return true;
   }

   public class_1799 method_7601(class_1657 player, int index) {
      return class_1799.field_8037;
   }
}
